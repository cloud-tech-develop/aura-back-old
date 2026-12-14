package com.cloud_technological.aura_pos.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class Ean13InternoTest {

    @Test
    void digitoDeControlDeUnEanConocido() {
        // 4006381333931: ejemplo clásico de EAN-13.
        assertEquals(1, Ean13Interno.digitoControl("400638133393"));
    }

    @RepeatedTest(20)
    void generaTreceDigitosValidosYDistintos() {
        String codigo = Ean13Interno.nuevo();
        assertTrue(codigo.matches("201\\d{10}"), codigo);
        assertEquals(Ean13Interno.digitoControl(codigo.substring(0, 12)),
                Character.getNumericValue(codigo.charAt(12)));
        assertNotEquals(codigo, Ean13Interno.nuevo());
    }
}
