package com.cloud_technological.aura_pos.services.tareas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class ReglasTareaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 5);

    @Test
    void seIniciaPendienteODevuelta() {
        assertNull(ReglasTarea.motivoNoIniciar(ReglasTarea.PENDIENTE));
        assertNull(ReglasTarea.motivoNoIniciar(ReglasTarea.DEVUELTA));
        assertNotNull(ReglasTarea.motivoNoIniciar(ReglasTarea.EN_PROCESO));
        assertNotNull(ReglasTarea.motivoNoIniciar(ReglasTarea.EN_REVISION));
        assertNotNull(ReglasTarea.motivoNoIniciar(ReglasTarea.HECHA));
    }

    @Test
    void seTerminaSoloEnManosDelAsignado() {
        assertNull(ReglasTarea.motivoNoTerminar(ReglasTarea.PENDIENTE));
        assertNull(ReglasTarea.motivoNoTerminar(ReglasTarea.EN_PROCESO));
        assertNull(ReglasTarea.motivoNoTerminar(ReglasTarea.DEVUELTA));
        assertNotNull(ReglasTarea.motivoNoTerminar(ReglasTarea.EN_REVISION));
        assertNotNull(ReglasTarea.motivoNoTerminar(ReglasTarea.CANCELADA));
    }

    @Test
    void laRevisionEsPorTarea() {
        assertEquals(ReglasTarea.EN_REVISION, ReglasTarea.estadoAlTerminar(true));
        assertEquals(ReglasTarea.HECHA, ReglasTarea.estadoAlTerminar(false));
    }

    @Test
    void devolverExigeNotaYEstarEnRevision() {
        assertNull(ReglasTarea.motivoNoRevisar(ReglasTarea.EN_REVISION, false, null));
        assertNotNull(ReglasTarea.motivoNoRevisar(ReglasTarea.EN_REVISION, true, " "));
        assertNull(ReglasTarea.motivoNoRevisar(ReglasTarea.EN_REVISION, true, "Falta la factura"));
        assertNotNull(ReglasTarea.motivoNoRevisar(ReglasTarea.EN_PROCESO, false, null));
    }

    @Test
    void cancelarExigeMotivoYNoFinal() {
        assertNotNull(ReglasTarea.motivoNoCancelar(ReglasTarea.PENDIENTE, ""));
        assertNull(ReglasTarea.motivoNoCancelar(ReglasTarea.EN_REVISION, "Ya no se necesita"));
        assertNotNull(ReglasTarea.motivoNoCancelar(ReglasTarea.HECHA, "x"));
    }

    @Test
    void venceSoloEnManosDelAsignado() {
        LocalDate ayer = HOY.minusDays(1);
        assertTrue(ReglasTarea.vencida(ReglasTarea.PENDIENTE, ayer, HOY));
        assertTrue(ReglasTarea.vencida(ReglasTarea.DEVUELTA, ayer, HOY));
        assertFalse(ReglasTarea.vencida(ReglasTarea.EN_REVISION, ayer, HOY));
        assertFalse(ReglasTarea.vencida(ReglasTarea.PENDIENTE, HOY, HOY));
        assertFalse(ReglasTarea.vencida(ReglasTarea.PENDIENTE, null, HOY));
    }

    @Test
    void prioridad() {
        assertEquals("NORMAL", ReglasTarea.normalizarPrioridad(null));
        assertEquals("ALTA", ReglasTarea.normalizarPrioridad(" alta "));
        assertNull(ReglasTarea.normalizarPrioridad("URGENTISIMA"));
    }

    @Test
    void accionesSegunQuienConsulta() {
        assertEquals(List.of("INICIAR", "TERMINAR"), TareaServiceImpl.acciones(ReglasTarea.PENDIENTE, true, false));
        assertEquals(List.of("APROBAR", "DEVOLVER", "EDITAR", "CANCELAR"),
                TareaServiceImpl.acciones(ReglasTarea.EN_REVISION, false, true));
        // Cerrada: el asignado ya no hace nada; quien gestiona solo puede reabrirla.
        assertEquals(List.of("REABRIR"), TareaServiceImpl.acciones(ReglasTarea.HECHA, true, true));
        assertEquals(List.of("REABRIR"), TareaServiceImpl.acciones(ReglasTarea.CANCELADA, false, true));
        assertEquals(List.of(), TareaServiceImpl.acciones(ReglasTarea.HECHA, true, false));
    }

    @Test
    void reabrirSoloLoCerradoYConMotivo() {
        assertNull(ReglasTarea.motivoNoReabrir(ReglasTarea.HECHA, "Faltó una factura"));
        assertNull(ReglasTarea.motivoNoReabrir(ReglasTarea.CANCELADA, "Sí se necesita"));
        assertNotNull(ReglasTarea.motivoNoReabrir(ReglasTarea.HECHA, "  "));
        assertNotNull(ReglasTarea.motivoNoReabrir(ReglasTarea.EN_PROCESO, "x"));
        assertNotNull(ReglasTarea.motivoNoReabrir(ReglasTarea.EN_REVISION, "x"));
    }
}
