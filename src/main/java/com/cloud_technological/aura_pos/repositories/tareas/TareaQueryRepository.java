package com.cloud_technological.aura_pos.repositories.tareas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.HistorialDto;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Resumen;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaFila;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaNueva;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.UsuarioAsignable;

import lombok.RequiredArgsConstructor;

/**
 * Consultas de tareas. Todas filtran por la empresa del token: una tarea de otra
 * empresa simplemente no aparece (el servicio responde 404).
 *
 * <p>Cuidado: los RowMapper son por nombre de columna; una columna nueva en el
 * SELECT que no exista en el DTO no viaja, sin error.
 */
@Repository
@RequiredArgsConstructor
public class TareaQueryRepository {

    /** Nombre visible de un usuario; {@code %1$s} = alias del usuario, {@code %2$s} = alias de su tercero. */
    private static final String NOMBRE_USUARIO = """
        COALESCE(NULLIF(TRIM(COALESCE(%2$s.nombres, '') || ' ' || COALESCE(%2$s.apellidos, '')), ''),
                 NULLIF(TRIM(COALESCE(%2$s.razon_social, '')), ''), %1$s.username)""";

    /** Estados en manos del asignado (los que vencen). */
    private static final String EN_MANOS = "('PENDIENTE','EN_PROCESO','DEVUELTA')";

    private static final String COLUMNAS = """
        t.id, t.titulo, t.prioridad, t.estado, t.requiere_revision,
        t.asignado_a, %s AS asignado_nombre,
        t.asignado_por, %s AS asignado_por_nombre,
        t.fecha_limite,
        (t.fecha_limite IS NOT NULL AND t.fecha_limite < :hoy AND t.estado IN %s) AS vencida,
        t.created_at, t.vista_at, t.iniciada_at, t.entregada_at, t.cerrada_at
        """.formatted(NOMBRE_USUARIO.formatted("ua", "ta"), NOMBRE_USUARIO.formatted("up", "tp"), EN_MANOS);

    private static final String DESDE = """
        FROM tarea t
        JOIN usuario ua ON ua.id = t.asignado_a
        LEFT JOIN tercero ta ON ta.id = ua.tercero_id
        JOIN usuario up ON up.id = t.asignado_por
        LEFT JOIN tercero tp ON tp.id = up.tercero_id
        WHERE t.empresa_id = :empresaId
        """;

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * Página de tareas.
     *
     * @param vista MIAS (asignadas a mí), ASIGNADAS (asignadas por mí) o TODAS (de la empresa)
     * @param filtro estado (ABIERTAS, POR_REVISAR, VENCIDAS o un estado), asignadoA, prioridad
     */
    public PageImpl<TareaFila> listar(String vista, int page, int size, String search, Map<String, Object> filtro,
            Integer empresaId, Long usuarioId, LocalDate hoy) {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS)
                .append(", COUNT(*) OVER() AS total_rows ").append(DESDE);
        MapSqlParameterSource p = new MapSqlParameterSource("empresaId", empresaId)
                .addValue("hoy", hoy).addValue("usuarioId", usuarioId);

        if ("MIAS".equals(vista)) sql.append(" AND t.asignado_a = :usuarioId ");
        else if ("ASIGNADAS".equals(vista)) sql.append(" AND t.asignado_por = :usuarioId ");

        String estado = texto(filtro, "estado");
        if ("ABIERTAS".equals(estado)) {
            sql.append(" AND t.estado NOT IN ('HECHA','CANCELADA') ");
        } else if ("VENCIDAS".equals(estado)) {
            sql.append(" AND t.fecha_limite < :hoy AND t.estado IN " + EN_MANOS);
        } else if (estado != null) {
            sql.append(" AND t.estado = :estado ");
            p.addValue("estado", estado);
        }
        String asignado = texto(filtro, "asignadoA");
        if (asignado != null) {
            sql.append(" AND t.asignado_a = :asignadoA ");
            p.addValue("asignadoA", Long.valueOf(asignado));
        }
        String prioridad = texto(filtro, "prioridad");
        if (prioridad != null) {
            sql.append(" AND t.prioridad = :prioridad ");
            p.addValue("prioridad", prioridad);
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(t.titulo) LIKE :q OR LOWER(COALESCE(t.descripcion, '')) LIKE :q) ");
            p.addValue("q", "%" + search.trim().toLowerCase() + "%");
        }
        // Primero lo que hay que atender: abiertas, vencidas, prioridad alta, fecha más cercana.
        sql.append("""
             ORDER BY CASE WHEN t.estado IN ('HECHA','CANCELADA') THEN 1 ELSE 0 END,
                      CASE WHEN t.fecha_limite < :hoy AND t.estado IN %s THEN 0 ELSE 1 END,
                      CASE t.prioridad WHEN 'ALTA' THEN 0 WHEN 'NORMAL' THEN 1 ELSE 2 END,
                      t.fecha_limite NULLS LAST, t.id DESC
             LIMIT :size OFFSET :offset
            """.formatted(EN_MANOS));
        p.addValue("size", size).addValue("offset", page * size);

        List<TareaFila> filas = jdbc.query(sql.toString(), p, new BeanPropertyRowMapper<>(TareaFila.class));
        long total = filas.isEmpty() ? 0 : filas.get(0).getTotalRows();
        return new PageImpl<>(filas, PageRequest.of(page, size), total);
    }

    /** Cabecera de una tarea de la empresa; null si no existe en ella. */
    public TareaDetalle detalle(Long id, Integer empresaId, LocalDate hoy) {
        String sql = "SELECT " + COLUMNAS + ", t.descripcion " + DESDE + " AND t.id = :id";
        MapSqlParameterSource p = new MapSqlParameterSource("empresaId", empresaId).addValue("hoy", hoy).addValue("id", id);
        try {
            return jdbc.queryForObject(sql, p, new BeanPropertyRowMapper<>(TareaDetalle.class));
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    /** Historial de la tarea, del más viejo al más nuevo. */
    public List<HistorialDto> historial(Long tareaId, Integer empresaId) {
        String sql = """
            SELECT h.id, h.tipo, h.estado_anterior, h.estado_nuevo, h.nota, h.usuario_id,
                   CASE WHEN u.id IS NULL THEN NULL ELSE %s END AS usuario_nombre, h.created_at
            FROM tarea_historial h
            LEFT JOIN usuario u ON u.id = h.usuario_id
            LEFT JOIN tercero ut ON ut.id = u.tercero_id
            WHERE h.tarea_id = :tareaId AND h.empresa_id = :empresaId
            ORDER BY h.created_at, h.id
            """.formatted(NOMBRE_USUARIO.formatted("u", "ut"));
        return jdbc.query(sql, new MapSqlParameterSource("tareaId", tareaId).addValue("empresaId", empresaId),
                new BeanPropertyRowMapper<>(HistorialDto.class));
    }

    /** Conteos del usuario: las suyas y las que le toca revisar. */
    public Resumen resumen(Integer empresaId, Long usuarioId, LocalDate hoy) {
        String sql = """
            SELECT
              COUNT(*) FILTER (WHERE t.asignado_a = :usuarioId AND t.estado IN %1$s)::int AS abiertas,
              COUNT(*) FILTER (WHERE t.asignado_a = :usuarioId AND t.estado IN %1$s
                               AND t.fecha_limite < :hoy)::int AS vencidas,
              COUNT(*) FILTER (WHERE t.asignado_a = :usuarioId AND t.estado = 'DEVUELTA')::int AS devueltas,
              COUNT(*) FILTER (WHERE t.asignado_a = :usuarioId AND t.estado = 'EN_REVISION')::int AS en_revision,
              COUNT(*) FILTER (WHERE t.asignado_por = :usuarioId AND t.estado = 'EN_REVISION')::int AS por_revisar
            FROM tarea t
            WHERE t.empresa_id = :empresaId
              AND (t.asignado_a = :usuarioId OR t.asignado_por = :usuarioId)
              AND t.estado NOT IN ('HECHA','CANCELADA')
            """.formatted(EN_MANOS);
        MapSqlParameterSource p = new MapSqlParameterSource("empresaId", empresaId)
                .addValue("usuarioId", usuarioId).addValue("hoy", hoy);
        return jdbc.queryForObject(sql, p, new BeanPropertyRowMapper<>(Resumen.class));
    }

    /**
     * Tareas que le asignaron al usuario y todavía no abre, las más recientes
     * primero. Las que se asignó él mismo no cuentan.
     */
    public List<TareaNueva> nuevasSinVer(Integer empresaId, Long usuarioId) {
        String sql = """
            SELECT t.id, t.titulo, t.prioridad, %s AS asignado_por_nombre
            FROM tarea t
            JOIN usuario up ON up.id = t.asignado_por
            LEFT JOIN tercero tp ON tp.id = up.tercero_id
            WHERE t.empresa_id = :empresaId AND t.asignado_a = :usuarioId
              AND t.asignado_por <> t.asignado_a
              AND t.vista_at IS NULL AND t.estado = 'PENDIENTE'
            ORDER BY t.created_at DESC, t.id DESC
            """.formatted(NOMBRE_USUARIO.formatted("up", "tp"));
        return jdbc.query(sql, new MapSqlParameterSource("empresaId", empresaId).addValue("usuarioId", usuarioId),
                new BeanPropertyRowMapper<>(TareaNueva.class));
    }

    /** El asignado abrió la tarea: deja de salir como nueva en la campana. */
    public void marcarVista(Long tareaId, Integer empresaId, LocalDateTime ahora) {
        jdbc.update("UPDATE tarea SET vista_at = :ahora WHERE id = :id AND empresa_id = :empresaId AND vista_at IS NULL",
                new MapSqlParameterSource("id", tareaId).addValue("empresaId", empresaId).addValue("ahora", ahora));
    }

    /** Usuarios activos de la empresa a los que se les puede asignar. */
    public List<UsuarioAsignable> usuariosAsignables(Integer empresaId) {
        String sql = """
            SELECT u.id, %s AS nombre, u.username, pf.nombre AS cargo
            FROM usuario u
            LEFT JOIN tercero ut ON ut.id = u.tercero_id
            LEFT JOIN perfil pf ON pf.id = u.perfil_id
            WHERE u.empresa_id = :empresaId AND u.activo = true
            ORDER BY 2
            """.formatted(NOMBRE_USUARIO.formatted("u", "ut"));
        return jdbc.query(sql, new MapSqlParameterSource("empresaId", empresaId),
                new BeanPropertyRowMapper<>(UsuarioAsignable.class));
    }

    /** ¿El usuario existe, está activo y es de la empresa? */
    public boolean usuarioActivoDeEmpresa(Long usuarioId, Integer empresaId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuario WHERE id = :id AND empresa_id = :empresaId AND activo = true",
                new MapSqlParameterSource("id", usuarioId).addValue("empresaId", empresaId), Integer.class);
        return n != null && n > 0;
    }

    private static String texto(Map<String, Object> filtro, String clave) {
        if (filtro == null) return null;
        Object v = filtro.get(clave);
        return v == null || v.toString().isBlank() ? null : v.toString().trim();
    }
}
