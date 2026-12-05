-- ╔════════════════════════════════════════════════════════════════════╗
-- ║  Menú: módulo Tareas (docs/PLAN_TAREAS.md)                           ║
-- ║                                                                      ║
-- ║  Módulo propio `tareas` (como Tesorería) con el submódulo `equipo`   ║
-- ║  = asignar, revisar y cancelar (igual que el `codigo` en             ║
-- ║  sidebar.config.ts y PermisoRutas). "Mis tareas" NO necesita         ║
-- ║  permiso: todo usuario ve las suyas.                                 ║
-- ║  Requiere V251. Idempotente: se puede correr varias veces.           ║
-- ╚════════════════════════════════════════════════════════════════════╝

-- 1) Módulo (los ids de modulos son fijos en el catálogo: se toma el siguiente).
INSERT INTO modulos (id, nombre, codigo, descripcion, activo, orden, created_at, updated_at)
SELECT (SELECT COALESCE(MAX(id), 0) + 1 FROM modulos), 'Tareas', 'tareas',
       'Tareas asignadas a los usuarios de la empresa, con fecha límite y revisión opcional',
       true, (SELECT COALESCE(MAX(orden), 0) + 1 FROM modulos), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM modulos WHERE codigo = 'tareas');

SELECT setval(pg_get_serial_sequence('modulos', 'id'), (SELECT MAX(id) FROM modulos))
WHERE pg_get_serial_sequence('modulos', 'id') IS NOT NULL;

-- 2) Submódulo.
INSERT INTO submodulos (modulo_id, nombre, codigo, descripcion, activo, orden, created_at, updated_at)
SELECT m.id, 'Tareas del equipo', 'equipo',
       'Asignar tareas, revisarlas, devolverlas y cancelarlas', true, 1, NOW(), NOW()
FROM modulos m
WHERE m.codigo = 'tareas'
  AND NOT EXISTS (SELECT 1 FROM submodulos s WHERE s.modulo_id = m.id AND s.codigo = 'equipo');

-- 3) Activación: para toda empresa con el módulo Principal activo.
INSERT INTO empresa_modulo (empresa_id, modulo_id, activo, created_at, updated_at)
SELECT DISTINCT em.empresa_id, t.id, true, NOW(), NOW()
FROM modulos p
JOIN empresa_modulo em ON em.modulo_id = p.id AND em.activo = true
JOIN modulos t ON t.codigo = 'tareas'
WHERE LOWER(p.codigo) = 'principal'
  AND NOT EXISTS (SELECT 1 FROM empresa_modulo x WHERE x.empresa_id = em.empresa_id AND x.modulo_id = t.id);

INSERT INTO empresa_submodulo (empresa_id, submodulo_id, activo, created_at, updated_at)
SELECT em.empresa_id, s.id, true, NOW(), NOW()
FROM modulos t
JOIN submodulos s ON s.modulo_id = t.id AND s.codigo = 'equipo'
JOIN empresa_modulo em ON em.modulo_id = t.id AND em.activo = true
WHERE t.codigo = 'tareas'
  AND NOT EXISTS (SELECT 1 FROM empresa_submodulo es WHERE es.empresa_id = em.empresa_id AND es.submodulo_id = s.id);

-- 4) Si quedó el submódulo viejo principal.tareas (solo existió en bases de
--    desarrollo), sus permisos pasan al nuevo y se borra.
INSERT INTO perfil_permiso (perfil_id, submodulo_id, ver, crear, editar, anular)
SELECT pp.perfil_id, nuevo.id, pp.ver, pp.crear, pp.editar, pp.anular
FROM submodulos viejo
JOIN modulos p ON p.id = viejo.modulo_id AND LOWER(p.codigo) = 'principal'
JOIN perfil_permiso pp ON pp.submodulo_id = viejo.id
JOIN submodulos nuevo ON nuevo.codigo = 'equipo'
JOIN modulos t ON t.id = nuevo.modulo_id AND t.codigo = 'tareas'
WHERE viejo.codigo = 'tareas'
ON CONFLICT (perfil_id, submodulo_id) DO NOTHING;

INSERT INTO usuario_permiso (usuario_id, submodulo_id, ver, crear, editar, anular, created_by, created_at, updated_at)
SELECT up.usuario_id, nuevo.id, up.ver, up.crear, up.editar, up.anular, up.created_by, NOW(), NOW()
FROM submodulos viejo
JOIN modulos p ON p.id = viejo.modulo_id AND LOWER(p.codigo) = 'principal'
JOIN usuario_permiso up ON up.submodulo_id = viejo.id
JOIN submodulos nuevo ON nuevo.codigo = 'equipo'
JOIN modulos t ON t.id = nuevo.modulo_id AND t.codigo = 'tareas'
WHERE viejo.codigo = 'tareas'
ON CONFLICT (usuario_id, submodulo_id) DO NOTHING;

DELETE FROM empresa_submodulo es
USING submodulos viejo JOIN modulos p ON p.id = viejo.modulo_id
WHERE es.submodulo_id = viejo.id AND viejo.codigo = 'tareas' AND LOWER(p.codigo) = 'principal';

DELETE FROM submodulos viejo
USING modulos p
WHERE p.id = viejo.modulo_id AND viejo.codigo = 'tareas' AND LOWER(p.codigo) = 'principal';

-- 5) Perfiles: los de acceso total (Administrador) ya lo tienen. Los demás NO
--    reciben nada: el administrador de cada empresa decide quién puede asignar.
