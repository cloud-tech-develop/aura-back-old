package com.cloud_technological.aura_pos.dto.reportes;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.utils.CostoIva;

import lombok.Getter;
import lombok.Setter;

/** Una fila del informe de stock: existencia, costo, precio y quién lo vende más barato. */
@Getter
@Setter
public class ReporteInventarioLineaDto {
    private Long productoId;
    private String sku;
    private String nombre;
    private String categoria;
    private BigDecimal stock;
    private BigDecimal costo;
    private BigDecimal precio;
    private BigDecimal ivaPorcentaje;
    private Boolean activo;
    /** Null si el producto no tiene compras. */
    private PrecioProveedorProductoDto proveedores;

    /** Costo promedio con el IVA del producto. */
    public BigDecimal getCostoConIva() {
        return CostoIva.conIva(costo, ivaPorcentaje);
    }
}
