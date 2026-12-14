package com.cloud_technological.aura_pos.repositories.inventario;

import java.util.List;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.dto.inventario.ReporteStockMinimoLineaDto;
import com.cloud_technological.aura_pos.services.permisos.AlcanceSede;

/** Existencias por bodega con su mínimo. Respeta las sedes que el usuario puede ver. */
@Repository
public class ReporteStockMinimoQueryRepository {

    private final NamedParameterJdbcTemplate jdbc;
    private final AlcanceSede alcanceSede;

    public ReporteStockMinimoQueryRepository(NamedParameterJdbcTemplate jdbc, AlcanceSede alcanceSede) {
        this.jdbc = jdbc;
        this.alcanceSede = alcanceSede;
    }

    /** @param sucursalId null = todas; @param bodegaId null = todas */
    public List<ReporteStockMinimoLineaDto> lineas(Integer empresaId, Long sucursalId, Long bodegaId) {
        String sql = """
                SELECT p.id AS producto_id,
                       p.nombre AS producto_nombre,
                       COALESCE(NULLIF(p.sku, ''), p.codigo_barras) AS producto_sku,
                       c.nombre AS categoria_nombre,
                       s.nombre AS sucursal_nombre,
                       b.nombre AS bodega_nombre,
                       um.abreviatura AS unidad_abreviatura,
                       COALESCE(i.stock_actual, 0) AS stock_actual,
                       COALESCE(i.stock_minimo, 0) AS stock_minimo,
                       COALESCE(p.costo, 0) AS costo,
                       COALESCE(p.iva_porcentaje, 0) AS iva_porcentaje
                  FROM inventario i
                  JOIN sucursal s ON s.id = i.sucursal_id
                  JOIN producto p ON p.id = i.producto_id
                  LEFT JOIN bodega b ON b.id = i.bodega_id
                  LEFT JOIN categoria c ON c.id = p.categoria_id
                  LEFT JOIN unidad_medida um ON um.id = p.unidad_medida_base_id
                 WHERE s.empresa_id = :empresaId /*SEDE:i.sucursal_id*/
                   AND p.deleted_at IS NULL
                   AND p.activo = TRUE
                   AND (CAST(:sucursalId AS BIGINT) IS NULL OR i.sucursal_id = :sucursalId)
                   AND (CAST(:bodegaId AS BIGINT) IS NULL OR i.bodega_id = :bodegaId)
                 ORDER BY p.nombre, s.nombre, b.nombre
                """;
        MapSqlParameterSource params = new MapSqlParameterSource("empresaId", empresaId)
                .addValue("sucursalId", sucursalId)
                .addValue("bodegaId", bodegaId);
        return jdbc.query(alcanceSede.aplicar(sql, params), params,
                new BeanPropertyRowMapper<>(ReporteStockMinimoLineaDto.class));
    }
}
