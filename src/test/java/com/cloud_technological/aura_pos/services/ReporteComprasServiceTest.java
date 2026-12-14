package com.cloud_technological.aura_pos.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDocumentoDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasFiltroDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasProveedorDto;
import com.cloud_technological.aura_pos.repositories.compras.PrecioProveedorQueryRepository;
import com.cloud_technological.aura_pos.repositories.compras.ReporteComprasQueryRepository;
import com.cloud_technological.aura_pos.services.implementations.ReporteComprasServiceImpl;
import com.cloud_technological.aura_pos.utils.GlobalException;

class ReporteComprasServiceTest {

    private static final int EMPRESA = 1;

    private final ReporteComprasQueryRepository query = mock(ReporteComprasQueryRepository.class);
    private final ReporteComprasService service =
            new ReporteComprasServiceImpl(query, mock(PrecioProveedorQueryRepository.class));

    private static ReporteComprasDocumentoDto doc(long proveedorId, String tipo, String base, String iva) {
        ReporteComprasDocumentoDto d = new ReporteComprasDocumentoDto();
        d.setProveedorId(proveedorId);
        d.setProveedorNombre("Proveedor " + proveedorId);
        d.setTipoDocumento(tipo);
        d.setFecha(LocalDateTime.of(2026, 12, 1, 10, 0));
        d.setBase(new BigDecimal(base));
        d.setIva(new BigDecimal(iva));
        d.setDescuento(BigDecimal.ZERO);
        d.setFletes(BigDecimal.ZERO);
        d.setRetenciones(BigDecimal.ZERO);
        d.setTotal(d.getBase().add(d.getIva()));
        d.setNeto(d.getTotal());
        return d;
    }

    @Test
    void laNotaCreditoRestaYLosProveedoresCuadranConElTotal() {
        when(query.documentos(eq(EMPRESA), any())).thenReturn(List.of(
                doc(1, "FACTURA_COMPRA", "1000", "190"),
                doc(2, "FACTURA_COMPRA", "3000", "570"),
                doc(1, "NOTA_CREDITO", "-500", "-95")));

        ReporteComprasDto r = service.generar(null, EMPRESA);

        assertEquals(2, r.getTotales().getCompras());
        assertEquals(1, r.getTotales().getNotasCredito());
        assertEquals(new BigDecimal("595"), r.getTotales().getValorNotasCredito());
        assertEquals(new BigDecimal("4165"), r.getTotales().getTotal());

        assertEquals(2L, r.getProveedores().get(0).getProveedorId());
        BigDecimal suma = r.getProveedores().stream().map(ReporteComprasProveedorDto::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(r.getTotales().getTotal(), suma);
    }

    @Test
    void rangoAlRevesNoConsulta() {
        ReporteComprasFiltroDto f = new ReporteComprasFiltroDto();
        f.setDesde(LocalDate.of(2026, 12, 10));
        f.setHasta(LocalDate.of(2026, 12, 1));
        assertThrows(GlobalException.class, () -> service.generar(f, EMPRESA));
    }
}
