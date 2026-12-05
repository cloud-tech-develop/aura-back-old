-- ╔════════════════════════════════════════════════════════════════════╗
-- ║  V252 — Tareas: cuándo la vio el asignado (docs/PLAN_TAREAS.md)      ║
-- ║                                                                      ║
-- ║  La campana avisa "Te asignaron: …" por cada tarea que el asignado   ║
-- ║  todavía no ha abierto. vista_at se llena al abrirla y se borra al   ║
-- ║  reasignarla. Aditiva e idempotente.                                 ║
-- ╚════════════════════════════════════════════════════════════════════╝

ALTER TABLE tarea ADD COLUMN IF NOT EXISTS vista_at TIMESTAMP;

-- Las que ya se movieron o se asignó uno mismo ya se vieron.
UPDATE tarea SET vista_at = COALESCE(iniciada_at, created_at)
WHERE vista_at IS NULL AND (estado <> 'PENDIENTE' OR asignado_a = asignado_por);
