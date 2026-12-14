package com.cloud_technological.aura_pos.dto.productos;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.utils.CostoIva;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductoTableDto {
    private Long id;
    private String sku;
    private String nombre;
    private String codigoBarras;
    private String categoriaNombre;
    private String marcaNombre;
    private String tipoProducto;
    private String usoProducto;
    /** PRODUCTO | SERVICIO | GASTO | DOTACION | ACTIVO_FIJO | INTANGIBLE | DIFERIDO (V185). */
    private String clasificacion;
    private BigDecimal precio;
    private BigDecimal costo;
    private Boolean activo;
    private BigDecimal ivaPorcentaje;
    /** El precio trae el IVA adentro: la utilidad se calcula sobre la base. */
    private Boolean ivaIncluido;
    /** Abreviatura de la unidad de inventario (kg, und): rotula la conversión de las presentaciones. */
    private String unidadAbreviatura;
    private Boolean manejaLotes;
    private Boolean manejaSerial;
    /** Existencia en la sede que se está mirando (params.sucursalId); null sin sede. */
    private BigDecimal stockSede;
    private long totalRows;

    /** Costo con el IVA del producto ({@code costo} va sin IVA). */
    public BigDecimal getCostoConIva() {
        return CostoIva.conIva(costo, ivaPorcentaje);
    }
}
