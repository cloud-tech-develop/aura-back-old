package com.cloud_technological.aura_pos.services.tareas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.event.TareaAsignadaEvent;

/** Texto del correo de aviso de tareas. */
class TareaAvisoCorreoTest {

    private static TareaDetalle tarea() {
        TareaDetalle t = new TareaDetalle();
        t.setId(8L);
        t.setTitulo("Registrar las compras");
        t.setPrioridad("ALTA");
        t.setFechaLimite(LocalDate.of(2026, 12, 12));
        t.setRequiereRevision(true);
        t.setAsignadoPorNombre("Camilo");
        t.setDescripcion("Las de diciembre");
        return t;
    }

    @Test
    void asignada() {
        String m = TareaAvisoCorreo.mensaje(tarea(),
                new TareaAsignadaEvent(8L, 1, 2L, TareaAsignadaEvent.ASIGNADA, null), "Camilo", "Jota");
        assertTrue(m.startsWith("Hola Jota,"));
        assertTrue(m.contains("Camilo te asignó una tarea:"));
        assertTrue(m.contains("Registrar las compras"));
        assertTrue(m.contains("Prioridad: alta"));
        assertTrue(m.contains("Fecha límite: 12/12/2026"));
        assertTrue(m.contains("Camilo la revisa"));
        assertTrue(m.contains("Las de diciembre"));
        assertFalse(m.contains("Por qué se reabrió"));
    }

    @Test
    void reabiertaLlevaElMotivoYSinFecha() {
        TareaDetalle t = tarea();
        t.setFechaLimite(null);
        t.setRequiereRevision(false);
        String m = TareaAvisoCorreo.mensaje(t,
                new TareaAsignadaEvent(8L, 1, 2L, TareaAsignadaEvent.REABIERTA, "Faltó una factura"), "Camilo", "Jota");
        assertTrue(m.contains("Camilo reabrió una tarea que tienes asignada:"));
        assertTrue(m.contains("Por qué se reabrió: Faltó una factura"));
        assertTrue(m.contains("Fecha límite: sin fecha límite"));
        assertFalse(m.contains("la revisa"));
    }
}
