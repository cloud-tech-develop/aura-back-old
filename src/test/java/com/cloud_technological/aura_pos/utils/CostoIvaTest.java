package com.cloud_technological.aura_pos.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class CostoIvaTest {

    @Test
    void sumaElIvaDelProducto() {
        assertEquals(new BigDecimal("11900.00"), CostoIva.conIva(new BigDecimal("10000"), new BigDecimal("19")));
    }

    @Test
    void sinTarifaQuedaIgual() {
        assertEquals(new BigDecimal("10000.00"), CostoIva.conIva(new BigDecimal("10000"), null));
    }

    @Test
    void sinCostoNoInventaUno() {
        assertNull(CostoIva.conIva(null, new BigDecimal("19")));
    }
}
