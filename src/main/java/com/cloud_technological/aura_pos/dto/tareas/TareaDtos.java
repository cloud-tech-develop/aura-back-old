package com.cloud_technological.aura_pos.dto.tareas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTOs del módulo Tareas (docs/PLAN_TAREAS.md).
 */
public final class TareaDtos {

    private TareaDtos() {
    }

    // ── Entrada ─────────────────────────────────────────────────────────

    /** Crear o editar una tarea (quien asigna). */
    @Data
    @NoArgsConstructor
    public static class GuardarTarea {
        @NotBlank(message = "Escriba qué hay que hacer")
        @Size(max = 150, message = "El título admite máximo 150 caracteres")
        private String titulo;

        @Size(max = 4000, message = "La descripción admite máximo 4000 caracteres")
        private String descripcion;

        /** BAJA, NORMAL o ALTA; vacío = NORMAL. */
        private String prioridad;

        @NotNull(message = "Elija a quién se le asigna")
        private Long asignadoA;

        private LocalDate fechaLimite;

        /** Si es true, al terminarla queda en revisión de quien la asignó. */
        private Boolean requiereRevision = false;
    }

    /** Nota o comentario; obligatorio u opcional según la acción. */
    @Data
    @NoArgsConstructor
    public static class Nota {
        @Size(max = 1000, message = "La nota admite máximo 1000 caracteres")
        private String nota;
    }

    // ── Salida ──────────────────────────────────────────────────────────

    /** Fila de los listados (Mis tareas y Asignadas). */
    @Data
    @NoArgsConstructor
    public static class TareaFila {
        private Long id;
        private String titulo;
        private String prioridad;
        private String estado;
        private Boolean requiereRevision;
        private Long asignadoA;
        private String asignadoNombre;
        private Long asignadoPor;
        private String asignadoPorNombre;
        private LocalDate fechaLimite;
        private Boolean vencida;
        private LocalDateTime createdAt;
        /** Cuándo la abrió el asignado por primera vez (null = no la ha visto). */
        private LocalDateTime vistaAt;
        private LocalDateTime iniciadaAt;
        private LocalDateTime entregadaAt;
        private LocalDateTime cerradaAt;
        private Long totalRows;
    }

    /** Tarea completa con su historial y lo que el usuario de la sesión puede hacer. */
    @Data
    @NoArgsConstructor
    public static class TareaDetalle {
        private Long id;
        private String titulo;
        private String descripcion;
        private String prioridad;
        private String estado;
        private Boolean requiereRevision;
        private Long asignadoA;
        private String asignadoNombre;
        private Long asignadoPor;
        private String asignadoPorNombre;
        private LocalDate fechaLimite;
        private Boolean vencida;
        /** Cuándo la abrió el asignado por primera vez (null = no la ha visto). */
        private LocalDateTime vistaAt;
        private LocalDateTime iniciadaAt;
        private LocalDateTime entregadaAt;
        private LocalDateTime cerradaAt;
        private LocalDateTime createdAt;
        /** Acciones disponibles para quien consulta: INICIAR, TERMINAR, APROBAR, DEVOLVER, EDITAR, CANCELAR. */
        private List<String> acciones = new ArrayList<>();
        private List<HistorialDto> historial = new ArrayList<>();
    }

    /** Línea del historial. */
    @Data
    @NoArgsConstructor
    public static class HistorialDto {
        private Long id;
        private String tipo;
        private String estadoAnterior;
        private String estadoNuevo;
        private String nota;
        private Long usuarioId;
        private String usuarioNombre;
        private LocalDateTime createdAt;
    }

    /** Usuario activo de la empresa al que se le puede asignar. */
    @Data
    @NoArgsConstructor
    public static class UsuarioAsignable {
        private Long id;
        private String nombre;
        private String username;
        private String cargo;
    }

    /** Conteos para la cabecera y la campana. */
    @Data
    @NoArgsConstructor
    public static class Resumen {
        /** Mías en manos mías (pendientes, en proceso, devueltas). */
        private Integer abiertas = 0;
        private Integer vencidas = 0;
        private Integer devueltas = 0;
        /** Mías entregadas que esperan revisión. */
        private Integer enRevision = 0;
        /** Asignadas por mí que esperan que yo las revise. */
        private Integer porRevisar = 0;
    }

    /** Tarea asignada que el asignado todavía no abre (aviso de la campana). */
    @Data
    @NoArgsConstructor
    public static class TareaNueva {
        private Long id;
        private String titulo;
        private String prioridad;
        private String asignadoPorNombre;
    }
}
