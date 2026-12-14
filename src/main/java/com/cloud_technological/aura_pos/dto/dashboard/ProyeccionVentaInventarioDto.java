package com.cloud_technological.aura_pos.dto.dashboard;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

/**
 * Qué entraría si se vendiera todo lo que hay hoy en bodega al Precio 1. Sin
 * IVA, igual que el costo: el impuesto no es plata del negocio.
 */
@Getter
@Setter
public class ProyeccionVentaInventarioDto {
    private BigDecimal valorVenta;
    /** Valor de venta menos el costo de esos mismos productos. */
    private BigDecimal ganancia;
    /** Con existencias pero sin precio: no suman en la proyección. */
    private Integer productosSinPrecio;
}
