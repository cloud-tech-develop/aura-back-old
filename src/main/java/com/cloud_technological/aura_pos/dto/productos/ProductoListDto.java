package com.cloud_technological.aura_pos.dto.productos;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.utils.CostoIva;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductoListDto {
    private Long id;
    private String sku;
    private String nombre;
    private BigDecimal costo;
    private BigDecimal precio;
    private BigDecimal precio2;
    private BigDecimal precio3;
    private BigDecimal ivaPorcentaje;
    private String tipoProducto;
    private String usoProducto;
    private String clasificacion;
    /** Lo usa la pantalla de etiquetas para saber si el producto ya tiene código impreso. */
    private String codigoBarras;
    private String categoriaNombre;

    /** Costo con el IVA del producto ({@code costo} va sin IVA). */
    public BigDecimal getCostoConIva() {
        return CostoIva.conIva(costo, ivaPorcentaje);
    }
}
