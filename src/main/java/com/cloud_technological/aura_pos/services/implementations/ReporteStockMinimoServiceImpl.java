package com.cloud_technological.aura_pos.services.implementations;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.cloud_technological.aura_pos.dto.inventario.ReporteStockMinimoLineaDto;
import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;
import com.cloud_technological.aura_pos.repositories.compras.PrecioProveedorQueryRepository;
import com.cloud_technological.aura_pos.repositories.inventario.ReporteStockMinimoQueryRepository;
import com.cloud_technological.aura_pos.services.ReporteStockMinimoService;

@Service
public class ReporteStockMinimoServiceImpl implements ReporteStockMinimoService {

    private final ReporteStockMinimoQueryRepository queryRepo;
    private final PrecioProveedorQueryRepository preciosRepo;

    public ReporteStockMinimoServiceImpl(ReporteStockMinimoQueryRepository queryRepo,
            PrecioProveedorQueryRepository preciosRepo) {
        this.queryRepo = queryRepo;
        this.preciosRepo = preciosRepo;
    }

    @Override
    public List<ReporteStockMinimoLineaDto> generar(Integer empresaId, Long sucursalId, Long bodegaId) {
        List<ReporteStockMinimoLineaDto> lineas = queryRepo.lineas(empresaId, sucursalId, bodegaId);
        Map<Long, PrecioProveedorProductoDto> precios = preciosRepo.extremosPorProducto(empresaId);
        lineas.forEach(l -> l.setProveedores(precios.get(l.getProductoId())));
        return lineas;
    }
}
