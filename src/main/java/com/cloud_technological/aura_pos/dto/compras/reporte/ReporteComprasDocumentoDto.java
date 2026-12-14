package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/** Un documento de compra del reporte. Las notas crédito vienen en negativo. */
@Getter
@Setter
public class ReporteComprasDocumentoDto {
    private Long id;
    private LocalDateTime fecha;
    private String tipoDocumento;
    private String numeroCompra;
    private Long proveedorId;
    private String proveedorNombre;
    private String proveedorDocumento;
    private String sucursalNombre;
    private String formaPago;
    /** Neto de descuentos, sin IVA ni fletes. */
    private BigDecimal base;
    private BigDecimal descuento;
    private BigDecimal iva;
    private BigDecimal fletes;
    private BigDecimal total;
    private BigDecimal retenciones;
    private BigDecimal neto;
}
