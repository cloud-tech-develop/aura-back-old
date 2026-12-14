package com.cloud_technological.aura_pos.services;

import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasFiltroDto;

/** Reporte de compras (vive en el módulo Compras, no en Reportes). */
public interface ReporteComprasService {

    /**
     * Compras del rango por documento, proveedor y producto, con sus totales.
     *
     * @param filtro rango, proveedor y sede; null = mes en curso
     */
    ReporteComprasDto generar(ReporteComprasFiltroDto filtro, Integer empresaId);
}
