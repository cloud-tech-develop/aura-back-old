package com.cloud_technological.aura_pos.services.correo;

import java.util.regex.Pattern;

import com.cloud_technological.aura_pos.entity.TerceroEntity;
import com.cloud_technological.aura_pos.entity.UsuarioEntity;

/** A qué correo se le escribe a un usuario del sistema. */
public final class CorreoUsuario {

    private static final Pattern CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private CorreoUsuario() {
    }

    /**
     * El usuario si es un correo; si no, el correo de su tercero (email o el de
     * facturación). Null si no tiene ninguno.
     */
    public static String de(UsuarioEntity u) {
        if (u == null) return null;
        if (esCorreo(u.getUsername())) return u.getUsername().trim();
        TerceroEntity t = u.getTercero();
        if (t == null) return null;
        if (esCorreo(t.getEmail())) return t.getEmail().trim();
        if (esCorreo(t.getEmailFe())) return t.getEmailFe().trim();
        return null;
    }

    public static boolean esCorreo(String v) {
        return v != null && CORREO.matcher(v.trim()).matches();
    }
}
