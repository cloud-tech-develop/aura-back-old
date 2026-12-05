package com.cloud_technological.aura_pos.entity.tareas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tarea que un usuario le asigna a otro (V251). */
@Entity
@Table(name = "tarea")
@Getter
@Setter
@NoArgsConstructor
public class TareaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false, updatable = false)
    private Integer empresaId;

    @Column(name = "sucursal_id")
    private Long sucursalId;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    /** BAJA, NORMAL o ALTA. */
    @Column(nullable = false, length = 10)
    private String prioridad = "NORMAL";

    /** Ver {@code ReglasTarea}. */
    @Column(nullable = false, length = 15)
    private String estado = "PENDIENTE";

    /** Si es true, al terminarla pasa a EN_REVISION y quien la asignó la aprueba o la devuelve. */
    @Column(name = "requiere_revision", nullable = false)
    private Boolean requiereRevision = false;

    @Column(name = "asignado_a", nullable = false)
    private Long asignadoA;

    @Column(name = "asignado_por", nullable = false, updatable = false)
    private Long asignadoPor;

    @Column(name = "fecha_limite")
    private LocalDate fechaLimite;

    @Column(name = "iniciada_at")
    private LocalDateTime iniciadaAt;

    /** Cuándo el asignado la terminó (entregó). */
    @Column(name = "entregada_at")
    private LocalDateTime entregadaAt;

    /** Cuándo quedó HECHA o CANCELADA. */
    @Column(name = "cerrada_at")
    private LocalDateTime cerradaAt;

    /** Cuándo la abrió el asignado; null = la campana le avisa que es nueva. */
    @Column(name = "vista_at")
    private LocalDateTime vistaAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    void alCrear() {
        if (createdAt == null) createdAt = LocalDateTime.now(ZoneId.of("America/Bogota"));
    }

    @PreUpdate
    void alActualizar() {
        updatedAt = LocalDateTime.now(ZoneId.of("America/Bogota"));
    }
}
