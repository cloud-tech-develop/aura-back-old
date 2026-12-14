package com.cloud_technological.aura_pos.services;

import java.util.List;

import com.cloud_technological.aura_pos.dto.inventario.ReporteStockMinimoLineaDto;

/** Reporte de existencias frente al stock mínimo, para saber qué reponer. */
public interface ReporteStockMinimoService {

    /**
     * Existencias por bodega con su mínimo, lo que falta y quién lo vende más barato.
     *
     * @param sucursalId sede; null = todas las que el usuario puede ver
     * @param bodegaId   bodega; null = todas
     */
    List<ReporteStockMinimoLineaDto> generar(Integer empresaId, Long sucursalId, Long bodegaId);
}
