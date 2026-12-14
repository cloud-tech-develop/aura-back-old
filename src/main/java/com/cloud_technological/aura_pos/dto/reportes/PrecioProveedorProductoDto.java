package com.cloud_technological.aura_pos.dto.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * Qué proveedor vende más barato y cuál más caro un producto, comparando el
 * ÚLTIMO precio de cada uno. Precios por unidad base, netos de descuento.
 */
@Getter
@Setter
public class PrecioProveedorProductoDto {
    private Long productoId;
    /** A cuántos proveedores se les ha comprado. Con uno solo no hay "más caro". */
    private Integer proveedores;

    private Long baratoProveedorId;
    private String baratoProveedorNombre;
    /** Sin IVA. */
    private BigDecimal baratoPrecio;
    private BigDecimal baratoPrecioConIva;
    private LocalDate baratoFecha;

    private Long caroProveedorId;
    private String caroProveedorNombre;
    /** Sin IVA. */
    private BigDecimal caroPrecio;
    private BigDecimal caroPrecioConIva;
    private LocalDate caroFecha;
}
