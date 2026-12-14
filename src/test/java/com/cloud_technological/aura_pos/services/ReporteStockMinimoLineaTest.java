package com.cloud_technological.aura_pos.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.cloud_technological.aura_pos.dto.inventario.ReporteStockMinimoLineaDto;

class ReporteStockMinimoLineaTest {

    private static ReporteStockMinimoLineaDto linea(String stock, String minimo) {
        ReporteStockMinimoLineaDto l = new ReporteStockMinimoLineaDto();
        l.setStockActual(new BigDecimal(stock));
        l.setStockMinimo(new BigDecimal(minimo));
        l.setCosto(new BigDecimal("1000"));
        l.setIvaPorcentaje(new BigDecimal("19"));
        return l;
    }

    @Test
    void bajoElMinimoDiceCuantoFaltaYCuantoCuesta() {
        ReporteStockMinimoLineaDto l = linea("2", "10");
        assertTrue(l.isBajoMinimo());
        assertEquals(0, new BigDecimal("8").compareTo(l.getFaltante()));
        assertEquals(0, new BigDecimal("9520").compareTo(l.getCostoReposicion()));
    }

    @Test
    void justoEnElMinimoAvisaPeroNoFalta() {
        ReporteStockMinimoLineaDto l = linea("10", "10");
        assertTrue(l.isBajoMinimo());
        assertEquals(0, l.getFaltante().signum());
    }

    @Test
    void sinMinimoConfiguradoNoEsStockBajo() {
        assertFalse(linea("0", "0").isBajoMinimo());
    }
}
