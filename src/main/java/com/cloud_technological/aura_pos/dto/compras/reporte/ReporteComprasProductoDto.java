package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;

import lombok.Getter;
import lombok.Setter;

/** Lo comprado de un producto en el rango, en su unidad base de hoy. */
@Getter
@Setter
public class ReporteComprasProductoDto {
    private Long productoId;
    private String sku;
    private String nombre;
    private String categoria;
    private String unidadAbreviatura;
    private BigDecimal cantidad;
    /** Neto de descuentos, sin IVA ni fletes. */
    private BigDecimal base;
    private BigDecimal iva;
    private BigDecimal total;
    /** base / cantidad; null si lo comprado se devolvió completo. */
    private BigDecimal costoPromedio;
    private BigDecimal costoPromedioConIva;
    /** Precios vigentes por proveedor: de todas las compras, no solo las del rango. */
    private PrecioProveedorProductoDto proveedores;
}
