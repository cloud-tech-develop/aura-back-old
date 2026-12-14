package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/** Lo comprado a un proveedor en el rango, con las devoluciones restadas. */
@Getter
@Setter
public class ReporteComprasProveedorDto {
    private Long proveedorId;
    private String proveedorNombre;
    private String proveedorDocumento;
    private int compras;
    private int notasCredito;
    private BigDecimal base = BigDecimal.ZERO;
    private BigDecimal iva = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal retenciones = BigDecimal.ZERO;
    private BigDecimal neto = BigDecimal.ZERO;
    /** Porcentaje del total comprado en el rango (0–100). */
    private BigDecimal participacion = BigDecimal.ZERO;
    private LocalDateTime ultimaCompra;
}
