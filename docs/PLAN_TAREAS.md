# Plan: Tareas asignadas a usuarios

Un usuario le asigna a otro una tarea (actualizar el stock con una compra, una nota
contable, un conteo…). El asignado la ve en **Mis tareas** y en la campana, la
empieza, la termina y comenta; quien la asignó la revisa si la tarea lo pide.

## Decisiones (usuario, 2026-12-05)

- Se asigna a un **usuario** (quien entra al sistema), no al empleado de nómina.
- La **revisión es opcional por tarea** (`requiere_revision`): sin revisión la tarea
  queda HECHA al terminarla; con revisión pasa a EN_REVISION y quien asigna la
  aprueba o la devuelve con un comentario.

## Estados

```
PENDIENTE ─empezar─▶ EN_PROCESO ─terminar─▶ EN_REVISION ─aprobar─▶ HECHA
    └────────terminar (sin revisión) ─────────────────────────────▶ HECHA
DEVUELTA ◀─devolver (nota obligatoria)─ EN_REVISION
DEVUELTA ─empezar/terminar─▶ …
cualquiera abierta ─cancelar (motivo obligatorio)─▶ CANCELADA
```

Vencida = fecha límite pasada y la tarea sigue en manos del asignado
(PENDIENTE, EN_PROCESO, DEVUELTA). Reasignar una tarea EN_PROCESO la vuelve PENDIENTE.

## Permisos

| Ruta | Quién | Regla |
|---|---|---|
| `/api/mis-tareas/**` | cualquier usuario | libre en PermisoRutas; el servicio solo deja ver/mover las propias (404 si no) |
| `/api/tareas/**` | quien asigna | submódulo `tareas.equipo` (módulo propio, como Servicio técnico) (VER listar, CREAR crear/comentar, EDITAR editar/aprobar/rechazar/reabrir, ANULAR cancelar) |

Menú: "Mis tareas" es un ítem `libre` (lo ve todo usuario); "Tareas del equipo" usa `tareas.equipo`.

## Fases

| Fase | Alcance | Estado |
|---|---|---|
| **T1 – Núcleo** | V251 (`tarea`, `tarea_historial`), API, Mis tareas / Tareas, ficha con historial y comentarios, campana | **Hecha local 2026-12-05, sin commit** |
| T2 – Tareas vinculadas | catálogo de acciones (registrar compra, ajuste/conteo, nota contable, conciliación, cierre de caja); "Ir a hacerlo" abre la pantalla con `?tareaId=` y el documento guardado queda como evidencia | pendiente de aprobar |
| T3 – Adjuntos | adjuntos a la tarea (nube privada) | pendiente |
| T4 – Recurrentes y correo | correo al asignar/reasignar/reabrir HECHO 2026-12-05 (TareaAvisoCorreo, AFTER_COMMIT + correoExecutor, tipo correo_envio TAREA); falta: tareas que se repiten (scheduler) | correo hecho; recurrentes pendiente |
| T5 – Indicadores | cumplimiento por usuario, vencidas, tiempo de cierre | pendiente |

## T1 — archivos

- Back: `V251__tareas.sql` (+ Laravel `000251_tareas.php`), `entity/tareas/*`,
  `repositories/tareas/*`, `services/tareas/{ReglasTarea,TareaService,TareaServiceImpl}`,
  `mappers/TareaMapper`, `controllers/{TareaController,MisTareasController}`,
  `dto/tareas/TareaDtos`, campana en `NotificacionController.agregarTareas`,
  `PermisoRutas`, `docs/sql/menu_modulo_tareas.sql`, prueba `ReglasTareaTest`.
- Front: `core/models/tarea.model.ts`, `core/services/tarea.service.ts`,
  `features/tareas/**` (lista única por modo, ficha y formulario), ruta `/tareas`,
  ítems del menú y flag `libre` en `SidebarMenuItem`.

## Para producción

1. Laravel `000251` (aditiva, idempotente).
2. `docs/sql/menu_modulo_tareas.sql` y reiniciar el back (cache de permisos 5 min).
3. Asignar `tareas.equipo` a los perfiles que deban asignar (los de acceso total ya lo tienen).
4. Actualizar `appData` de `ngsw-config.json` con la novedad.
