package com.cloud_technological.aura_pos.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Costo con IVA de un producto. {@code producto.costo} es el promedio de las
 * compras sin IVA; esto es lo que vale ponerlo en la bodega pagando el impuesto.
 */
public final class CostoIva {

    private static final int DECIMALES = 2;
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private CostoIva() {
    }

    /**
     * @param costo         costo sin IVA; null devuelve null
     * @param ivaPorcentaje tarifa (19, 5, 0); null se toma como 0
     * @return costo × (1 + iva/100), a dos decimales
     */
    public static BigDecimal conIva(BigDecimal costo, BigDecimal ivaPorcentaje) {
        if (costo == null) return null;
        BigDecimal iva = ivaPorcentaje != null ? ivaPorcentaje : BigDecimal.ZERO;
        return costo.multiply(CIEN.add(iva)).divide(CIEN, DECIMALES, RoundingMode.HALF_UP);
    }
}
