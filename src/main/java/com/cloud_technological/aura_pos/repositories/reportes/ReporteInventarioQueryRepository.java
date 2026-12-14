package com.cloud_technological.aura_pos.repositories.reportes;

import java.util.List;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.dto.reportes.ReporteInventarioLineaDto;
import com.cloud_technological.aura_pos.services.permisos.AlcanceSede;

/** Lectura del informe de stock: un producto por fila con la existencia de todas sus bodegas. */
@Repository
public class ReporteInventarioQueryRepository {

    private final NamedParameterJdbcTemplate jdbc;
    private final AlcanceSede alcanceSede;

    public ReporteInventarioQueryRepository(NamedParameterJdbcTemplate jdbc, AlcanceSede alcanceSede) {
        this.jdbc = jdbc;
        this.alcanceSede = alcanceSede;
    }

    /** Productos no eliminados de la empresa; la existencia es de las sedes que el usuario puede ver. */
    public List<ReporteInventarioLineaDto> lineas(Integer empresaId) {
        String sql = """
                SELECT p.id AS producto_id,
                       COALESCE(NULLIF(p.sku, ''), p.codigo_barras) AS sku,
                       p.nombre,
                       c.nombre AS categoria,
                       COALESCE(st.stock, 0) AS stock,
                       COALESCE(p.costo, 0) AS costo,
                       COALESCE(p.precio, 0) AS precio,
                       COALESCE(p.iva_porcentaje, 0) AS iva_porcentaje,
                       COALESCE(p.activo, FALSE) AS activo
                  FROM producto p
                  LEFT JOIN categoria c ON c.id = p.categoria_id
                  LEFT JOIN (
                      SELECT i.producto_id, SUM(i.stock_actual) AS stock
                        FROM inventario i
                        JOIN sucursal s ON s.id = i.sucursal_id
                       WHERE s.empresa_id = :empresaId /*SEDE:i.sucursal_id*/
                       GROUP BY i.producto_id
                  ) st ON st.producto_id = p.id
                 WHERE p.empresa_id = :empresaId
                   AND p.deleted_at IS NULL
                 ORDER BY p.nombre, p.id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource("empresaId", empresaId);
        return jdbc.query(alcanceSede.aplicar(sql, params), params,
                new BeanPropertyRowMapper<>(ReporteInventarioLineaDto.class));
    }
}
