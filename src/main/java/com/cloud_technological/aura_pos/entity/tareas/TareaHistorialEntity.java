package com.cloud_technological.aura_pos.entity.tareas;

import java.time.LocalDateTime;
import java.time.ZoneId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Creación, cambio de estado, nota, reasignación o edición de una tarea; solo se inserta (V251). */
@Entity
@Table(name = "tarea_historial")
@Getter
@Setter
@NoArgsConstructor
public class TareaHistorialEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empresa_id", nullable = false, updatable = false)
    private Integer empresaId;

    @Column(name = "tarea_id", nullable = false, updatable = false)
    private Long tareaId;

    /** CREADA, ESTADO, NOTA, REASIGNADA o EDITADA. */
    @Column(nullable = false, length = 12, updatable = false)
    private String tipo;

    @Column(name = "estado_anterior", length = 15, updatable = false)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", length = 15, updatable = false)
    private String estadoNuevo;

    @Column(length = 1000, updatable = false)
    private String nota;

    @Column(name = "usuario_id", updatable = false)
    private Long usuarioId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void alCrear() {
        if (createdAt == null) createdAt = LocalDateTime.now(ZoneId.of("America/Bogota"));
    }
}
