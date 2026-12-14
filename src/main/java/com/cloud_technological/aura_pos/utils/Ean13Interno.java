package com.cloud_technological.aura_pos.utils;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Códigos EAN-13 de uso interno, para productos que no traen código del proveedor.
 *
 * <p>Los que empiezan por 2 son de circulación restringida: GS1 no se los asigna
 * a nadie. Se usa el prefijo 201 y no el 200, que es el de los códigos que Aura
 * generaba antes a partir del id del producto: así un código nuevo nunca repite
 * uno de esos, aunque ya se haya quitado del sistema y siga pegado en un estante.
 */
public final class Ean13Interno {

    private static final String PREFIJO = "201";
    private static final int LIMITE = 1_000_000_000;

    private Ean13Interno() {
    }

    /**
     * Un código al azar. No sale del id del producto a propósito: si saliera de
     * ahí, quitar el código y generar otro devolvería el mismo.
     */
    public static String nuevo() {
        String base = PREFIJO + String.format("%09d", ThreadLocalRandom.current().nextInt(LIMITE));
        return base + digitoControl(base);
    }

    /** Dígito de control de los primeros 12 dígitos. */
    static int digitoControl(String doceDigitos) {
        int suma = 0;
        for (int i = 0; i < doceDigitos.length(); i++) {
            suma += Character.getNumericValue(doceDigitos.charAt(i)) * (i % 2 == 0 ? 1 : 3);
        }
        return (10 - (suma % 10)) % 10;
    }
}
