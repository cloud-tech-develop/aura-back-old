-- V251 — Tareas asignadas a usuarios (docs/PLAN_TAREAS.md, T1).
--
-- Un usuario le asigna a otro una tarea (actualizar stock con una compra, una nota
-- contable…). La revisión del que asigna es opcional POR TAREA (requiere_revision).
-- La tabla hija lleva empresa_id y cuelga de una tarea de SU MISMA empresa
-- (llave foránea compuesta id + empresa_id). Idempotente.

-- ── Tarea ───────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tarea (
    id                  BIGSERIAL     PRIMARY KEY,
    empresa_id          INT           NOT NULL REFERENCES empresa(id),
    sucursal_id         BIGINT,
    titulo              VARCHAR(150)  NOT NULL,
    descripcion         TEXT,
    prioridad           VARCHAR(10)   NOT NULL DEFAULT 'NORMAL',
    estado              VARCHAR(15)   NOT NULL DEFAULT 'PENDIENTE',
    requiere_revision   BOOLEAN       NOT NULL DEFAULT false,
    asignado_a          BIGINT        NOT NULL REFERENCES usuario(id),
    asignado_por        BIGINT        NOT NULL REFERENCES usuario(id),
    fecha_limite        DATE,
    iniciada_at         TIMESTAMP,
    entregada_at        TIMESTAMP,
    cerrada_at          TIMESTAMP,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP,
    CONSTRAINT uq_tarea_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT ck_tarea_estado CHECK (estado IN ('PENDIENTE', 'EN_PROCESO', 'EN_REVISION',
        'DEVUELTA', 'HECHA', 'CANCELADA')),
    CONSTRAINT ck_tarea_prioridad CHECK (prioridad IN ('BAJA', 'NORMAL', 'ALTA'))
);

CREATE INDEX IF NOT EXISTS idx_tarea_asignado ON tarea (empresa_id, asignado_a, estado);
CREATE INDEX IF NOT EXISTS idx_tarea_asignador ON tarea (empresa_id, asignado_por, estado);

-- ── Historial: cambios de estado, notas, reasignaciones y ediciones ─────
CREATE TABLE IF NOT EXISTS tarea_historial (
    id                BIGSERIAL     PRIMARY KEY,
    empresa_id        INT           NOT NULL,
    tarea_id          BIGINT        NOT NULL,
    tipo              VARCHAR(12)   NOT NULL CHECK (tipo IN ('CREADA', 'ESTADO', 'NOTA', 'REASIGNADA', 'EDITADA')),
    estado_anterior   VARCHAR(15),
    estado_nuevo      VARCHAR(15),
    nota              VARCHAR(1000),
    usuario_id        BIGINT,
    created_at        TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT fk_tarea_historial_tarea FOREIGN KEY (tarea_id, empresa_id)
        REFERENCES tarea (id, empresa_id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_tarea_historial_tarea ON tarea_historial (tarea_id, created_at);
