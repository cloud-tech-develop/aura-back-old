package com.cloud_technological.aura_pos.dto.compras.reporte;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

/** Totales del reporte de compras, ya con las devoluciones restadas. */
@Getter
@Setter
public class ReporteComprasTotalesDto {
    /** Documentos de compra, sin contar las notas crédito. */
    private int compras;
    private int notasCredito;
    /** Valor de las notas crédito, en positivo. */
    private BigDecimal valorNotasCredito = BigDecimal.ZERO;
    /** Neto de descuentos, sin IVA ni fletes. */
    private BigDecimal base = BigDecimal.ZERO;
    private BigDecimal descuento = BigDecimal.ZERO;
    private BigDecimal iva = BigDecimal.ZERO;
    private BigDecimal fletes = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal retenciones = BigDecimal.ZERO;
    /** Total menos retenciones: lo que se le paga al proveedor. */
    private BigDecimal neto = BigDecimal.ZERO;
}
