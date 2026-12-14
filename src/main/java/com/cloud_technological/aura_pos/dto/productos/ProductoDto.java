package com.cloud_technological.aura_pos.dto.productos;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.utils.CostoIva;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductoDto {
    private Long id;
    private Integer empresaId;
    private Long categoriaId;
    private String categoriaNombre;
    private Long marcaId;
    private String marcaNombre;
    private Long unidadMedidaBaseId;
    private String unidadMedidaNombre;
    private String sku;
    private String codigoBarras;
    private String nombre;
    private String descripcion;
    private String imagenUrl;
    private String tipoProducto;
    private String usoProducto;
    /** PRODUCTO | SERVICIO | GASTO | DOTACION | ACTIVO_FIJO | INTANGIBLE | DIFERIDO (V185). */
    private String clasificacion;
    private Boolean manejaInventario;
    private Boolean manejaLotes;
    private Boolean manejaSerial;
    private Integer mesesGarantia;
    private Boolean permitirStockNegativo;
    private BigDecimal costo;
    private BigDecimal precio;
    private BigDecimal precio2;
    private BigDecimal precio3;
    private BigDecimal ivaPorcentaje;
    private Boolean ivaIncluido;
    private BigDecimal impoconsumo;
    private Boolean activo;
    private Boolean visibleEnPos;
    private Boolean vendePorUnidad;
    private Long categoriaContableId;
    private Long cuentaIngresoId;
    private Long cuentaCostoId;
    private Long cuentaInventarioId;

    /** Costo con el IVA del producto ({@code costo} va sin IVA). */
    public BigDecimal getCostoConIva() {
        return CostoIva.conIva(costo, ivaPorcentaje);
    }
}
