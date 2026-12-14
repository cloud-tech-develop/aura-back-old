package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.time.LocalDate;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * Reporte de compras de un rango visto por documento, proveedor y producto. Las
 * anuladas no entran y las notas crédito restan (vienen en negativo).
 */
@Getter
@Setter
public class ReporteComprasDto {
    private LocalDate desde;
    private LocalDate hasta;
    private ReporteComprasTotalesDto totales;
    private List<ReporteComprasDocumentoDto> documentos;
    private List<ReporteComprasProveedorDto> proveedores;
    private List<ReporteComprasProductoDto> productos;
}
