package com.cloud_technological.aura_pos.services.tareas;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Reglas puras de la tarea (sin base de datos, se prueban solas): estados,
 * quién puede moverla y vencimiento.
 *
 * <pre>
 * PENDIENTE ─iniciar─▶ EN_PROCESO ─terminar─▶ EN_REVISION ─aprobar─▶ HECHA
 *     │                    ▲                       │
 *     └──terminar──────────┼──────▶ (sin revisión) HECHA
 *                          └──iniciar── DEVUELTA ◀─devolver─┘
 * cualquiera abierta ─cancelar─▶ CANCELADA
 * HECHA o CANCELADA ─reabrir─▶ PENDIENTE (empieza de nuevo, motivo obligatorio)
 * </pre>
 */
public final class ReglasTarea {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String EN_PROCESO = "EN_PROCESO";
    public static final String EN_REVISION = "EN_REVISION";
    public static final String DEVUELTA = "DEVUELTA";
    public static final String HECHA = "HECHA";
    public static final String CANCELADA = "CANCELADA";

    public static final Set<String> FINALES = Set.of(HECHA, CANCELADA);

    /** Estados en los que la tarea está en manos del asignado (cuentan para vencer). */
    public static final Set<String> EN_MANOS_DEL_ASIGNADO = Set.of(PENDIENTE, EN_PROCESO, DEVUELTA);

    public static final List<String> PRIORIDADES = List.of("BAJA", "NORMAL", "ALTA");

    private ReglasTarea() {
    }

    /** ¿Ya no cambia de estado ni se edita? */
    public static boolean esFinal(String estado) {
        return FINALES.contains(estado);
    }

    /** Motivo por el que el asignado no puede iniciarla; null si puede. */
    public static String motivoNoIniciar(String estado) {
        if (PENDIENTE.equals(estado) || DEVUELTA.equals(estado)) return null;
        if (EN_PROCESO.equals(estado)) return "La tarea ya está en proceso";
        return "La tarea está " + nombre(estado) + " y no se puede iniciar";
    }

    /** Motivo por el que el asignado no puede terminarla; null si puede. */
    public static String motivoNoTerminar(String estado) {
        if (EN_MANOS_DEL_ASIGNADO.contains(estado)) return null;
        return "La tarea está " + nombre(estado) + " y no se puede terminar";
    }

    /** Estado al que pasa al terminarla: a revisión solo si la tarea la pide. */
    public static String estadoAlTerminar(boolean requiereRevision) {
        return requiereRevision ? EN_REVISION : HECHA;
    }

    /** Motivo por el que quien asigna no puede aprobarla o devolverla; null si puede. */
    public static String motivoNoRevisar(String estado, boolean devolver, String nota) {
        if (!EN_REVISION.equals(estado)) return "Solo se revisa una tarea entregada para revisión";
        if (devolver && (nota == null || nota.isBlank())) return "Escriba qué falta para devolverla";
        return null;
    }

    /** Motivo por el que no se puede cancelar; null si se puede. */
    public static String motivoNoCancelar(String estado, String motivo) {
        if (esFinal(estado)) return "La tarea está " + nombre(estado) + " y ya no se puede cancelar";
        if (motivo == null || motivo.isBlank()) return "Escriba el motivo de la cancelación";
        return null;
    }

    /** Motivo por el que no se puede reabrir; null si se puede. Solo se reabre lo cerrado. */
    public static String motivoNoReabrir(String estado, String motivo) {
        if (!esFinal(estado)) return "La tarea está " + nombre(estado) + ": solo se reabre una tarea hecha o cancelada";
        if (motivo == null || motivo.isBlank()) return "Escriba por qué la reabre";
        return null;
    }

    /** Motivo por el que no se puede editar; null si se puede. */
    public static String motivoNoEditar(String estado) {
        return esFinal(estado) ? "La tarea está " + nombre(estado) + " y ya no se edita" : null;
    }

    /** Vencida: tiene fecha límite pasada y sigue en manos del asignado. */
    public static boolean vencida(String estado, LocalDate fechaLimite, LocalDate hoy) {
        return fechaLimite != null && fechaLimite.isBefore(hoy) && EN_MANOS_DEL_ASIGNADO.contains(estado);
    }

    /** Prioridad válida en mayúsculas; NORMAL si viene vacía. Null si no es válida. */
    public static String normalizarPrioridad(String prioridad) {
        if (prioridad == null || prioridad.isBlank()) return "NORMAL";
        String p = prioridad.trim().toUpperCase();
        return PRIORIDADES.contains(p) ? p : null;
    }

    /** Nombre del estado para los mensajes. */
    public static String nombre(String estado) {
        if (estado == null) return "sin estado";
        return switch (estado) {
            case PENDIENTE -> "pendiente";
            case EN_PROCESO -> "en proceso";
            case EN_REVISION -> "en revisión";
            case DEVUELTA -> "devuelta";
            case HECHA -> "hecha";
            case CANCELADA -> "cancelada";
            default -> estado.toLowerCase();
        };
    }
}
