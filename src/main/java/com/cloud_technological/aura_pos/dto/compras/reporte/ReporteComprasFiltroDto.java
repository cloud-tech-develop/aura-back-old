package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/** Filtros del reporte de compras. Sin fechas: del primer día del mes a hoy. */
@Getter
@Setter
public class ReporteComprasFiltroDto {
    private LocalDate desde;
    private LocalDate hasta;
    private Long proveedorId;
    private Long sucursalId;
}
