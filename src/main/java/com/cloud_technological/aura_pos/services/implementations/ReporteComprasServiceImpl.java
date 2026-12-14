package com.cloud_technological.aura_pos.services.implementations;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDocumentoDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasFiltroDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasProductoDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasProveedorDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasTotalesDto;
import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;
import com.cloud_technological.aura_pos.repositories.compras.PrecioProveedorQueryRepository;
import com.cloud_technological.aura_pos.repositories.compras.ReporteComprasQueryRepository;
import com.cloud_technological.aura_pos.services.ReporteComprasService;
import com.cloud_technological.aura_pos.utils.GlobalException;

/**
 * Arma el reporte de compras. Los totales y el resumen por proveedor salen de
 * los mismos documentos que se listan: así las vistas siempre cuadran.
 */
@Service
public class ReporteComprasServiceImpl implements ReporteComprasService {

    private static final String TIPO_NOTA_CREDITO = "NOTA_CREDITO";
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final ReporteComprasQueryRepository queryRepo;
    private final PrecioProveedorQueryRepository preciosRepo;

    public ReporteComprasServiceImpl(ReporteComprasQueryRepository queryRepo,
            PrecioProveedorQueryRepository preciosRepo) {
        this.queryRepo = queryRepo;
        this.preciosRepo = preciosRepo;
    }

    @Override
    public ReporteComprasDto generar(ReporteComprasFiltroDto filtro, Integer empresaId) {
        ReporteComprasFiltroDto f = conRango(filtro);
        List<ReporteComprasDocumentoDto> documentos = queryRepo.documentos(empresaId, f);
        ReporteComprasTotalesDto totales = totalizar(documentos);

        ReporteComprasDto r = new ReporteComprasDto();
        r.setDesde(f.getDesde());
        r.setHasta(f.getHasta());
        r.setTotales(totales);
        r.setDocumentos(documentos);
        r.setProveedores(porProveedor(documentos, totales.getTotal()));
        r.setProductos(productos(empresaId, f));
        return r;
    }

    private List<ReporteComprasProductoDto> productos(Integer empresaId, ReporteComprasFiltroDto f) {
        List<ReporteComprasProductoDto> productos = queryRepo.productos(empresaId, f);
        if (productos.isEmpty()) return productos;
        Map<Long, PrecioProveedorProductoDto> precios = preciosRepo.extremosPorProducto(empresaId);
        productos.forEach(p -> p.setProveedores(precios.get(p.getProductoId())));
        return productos;
    }

    /** Rango por defecto (mes en curso) y validación de que no venga al revés. */
    private static ReporteComprasFiltroDto conRango(ReporteComprasFiltroDto filtro) {
        ReporteComprasFiltroDto f = new ReporteComprasFiltroDto();
        LocalDate hasta = filtro != null && filtro.getHasta() != null ? filtro.getHasta() : LocalDate.now();
        LocalDate desde = filtro != null && filtro.getDesde() != null ? filtro.getDesde() : hasta.withDayOfMonth(1);
        if (desde.isAfter(hasta)) {
            throw new GlobalException(HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser posterior a la final");
        }
        f.setDesde(desde);
        f.setHasta(hasta);
        f.setProveedorId(filtro != null ? filtro.getProveedorId() : null);
        f.setSucursalId(filtro != null ? filtro.getSucursalId() : null);
        return f;
    }

    private static ReporteComprasTotalesDto totalizar(List<ReporteComprasDocumentoDto> documentos) {
        ReporteComprasTotalesDto t = new ReporteComprasTotalesDto();
        for (ReporteComprasDocumentoDto d : documentos) {
            if (esNotaCredito(d)) {
                t.setNotasCredito(t.getNotasCredito() + 1);
                t.setValorNotasCredito(t.getValorNotasCredito().add(d.getTotal().abs()));
            } else {
                t.setCompras(t.getCompras() + 1);
            }
            t.setBase(t.getBase().add(d.getBase()));
            t.setDescuento(t.getDescuento().add(d.getDescuento()));
            t.setIva(t.getIva().add(d.getIva()));
            t.setFletes(t.getFletes().add(d.getFletes()));
            t.setTotal(t.getTotal().add(d.getTotal()));
            t.setRetenciones(t.getRetenciones().add(d.getRetenciones()));
            t.setNeto(t.getNeto().add(d.getNeto()));
        }
        return t;
    }

    /** Agrupa por proveedor, del que más se le compró al que menos. */
    private static List<ReporteComprasProveedorDto> porProveedor(List<ReporteComprasDocumentoDto> documentos,
            BigDecimal totalGeneral) {
        Map<Long, ReporteComprasProveedorDto> grupos = new LinkedHashMap<>();
        for (ReporteComprasDocumentoDto d : documentos) {
            ReporteComprasProveedorDto p = grupos.computeIfAbsent(d.getProveedorId(), id -> nuevoProveedor(d));
            if (esNotaCredito(d)) {
                p.setNotasCredito(p.getNotasCredito() + 1);
            } else {
                p.setCompras(p.getCompras() + 1);
                if (p.getUltimaCompra() == null || d.getFecha().isAfter(p.getUltimaCompra())) {
                    p.setUltimaCompra(d.getFecha());
                }
            }
            p.setBase(p.getBase().add(d.getBase()));
            p.setIva(p.getIva().add(d.getIva()));
            p.setTotal(p.getTotal().add(d.getTotal()));
            p.setRetenciones(p.getRetenciones().add(d.getRetenciones()));
            p.setNeto(p.getNeto().add(d.getNeto()));
        }
        List<ReporteComprasProveedorDto> lista = new ArrayList<>(grupos.values());
        if (totalGeneral.signum() > 0) {
            lista.forEach(p -> p.setParticipacion(
                    p.getTotal().multiply(CIEN).divide(totalGeneral, 2, RoundingMode.HALF_UP)));
        }
        lista.sort(Comparator.comparing(ReporteComprasProveedorDto::getTotal).reversed());
        return lista;
    }

    private static ReporteComprasProveedorDto nuevoProveedor(ReporteComprasDocumentoDto d) {
        ReporteComprasProveedorDto p = new ReporteComprasProveedorDto();
        p.setProveedorId(d.getProveedorId());
        p.setProveedorNombre(d.getProveedorNombre());
        p.setProveedorDocumento(d.getProveedorDocumento());
        return p;
    }

    private static boolean esNotaCredito(ReporteComprasDocumentoDto d) {
        return TIPO_NOTA_CREDITO.equalsIgnoreCase(d.getTipoDocumento());
    }
}
