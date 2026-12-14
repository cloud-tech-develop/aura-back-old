package com.cloud_technological.aura_pos.repositories.compras;

import java.util.List;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDocumentoDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasFiltroDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasProductoDto;
import com.cloud_technological.aura_pos.services.permisos.AlcanceSede;

/** Lecturas del reporte de compras. Respeta las sedes que el usuario puede ver. */
@Repository
public class ReporteComprasQueryRepository {

    /** Compras vigentes del rango; las notas crédito entran y restan por venir en negativo. */
    private static final String FILTRO = """
             WHERE c.empresa_id = :empresaId
               AND c.estado <> 'ANULADA'
               AND c.fecha >= CAST(:desde AS DATE)
               AND c.fecha < CAST(:hasta AS DATE) + 1
               AND (CAST(:proveedorId AS BIGINT) IS NULL OR c.proveedor_id = :proveedorId)
               AND (CAST(:sucursalId AS BIGINT) IS NULL OR c.sucursal_id = :sucursalId)
               /*SEDE:c.sucursal_id*/
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AlcanceSede alcanceSede;

    public ReporteComprasQueryRepository(NamedParameterJdbcTemplate jdbc, AlcanceSede alcanceSede) {
        this.jdbc = jdbc;
        this.alcanceSede = alcanceSede;
    }

    /** Documentos del rango, del más reciente al más antiguo. */
    public List<ReporteComprasDocumentoDto> documentos(Integer empresaId, ReporteComprasFiltroDto filtro) {
        String sql = """
                SELECT c.id,
                       c.fecha,
                       COALESCE(c.tipo_documento, 'FACTURA_COMPRA') AS tipo_documento,
                       c.numero_compra,
                       c.proveedor_id,
                       COALESCE(NULLIF(TRIM(t.razon_social), ''), TRIM(CONCAT_WS(' ', t.nombres, t.apellidos)))
                           AS proveedor_nombre,
                       t.numero_documento AS proveedor_documento,
                       s.nombre AS sucursal_nombre,
                       c.forma_pago,
                       COALESCE(c.subtotal, 0) - COALESCE(c.descuento_total, 0) AS base,
                       COALESCE(c.descuento_total, 0) AS descuento,
                       COALESCE(c.impuestos_total, 0) AS iva,
                       COALESCE(c.fletes, 0) AS fletes,
                       COALESCE(c.total, 0) AS total,
                       COALESCE(c.total_retenciones, 0) AS retenciones,
                       COALESCE(c.total, 0) - COALESCE(c.total_retenciones, 0) AS neto
                  FROM compra c
                  JOIN tercero t ON t.id = c.proveedor_id
                  JOIN sucursal s ON s.id = c.sucursal_id
                """ + FILTRO + " ORDER BY c.fecha DESC, c.id DESC";
        MapSqlParameterSource params = params(empresaId, filtro);
        return jdbc.query(alcanceSede.aplicar(sql, params), params,
                new BeanPropertyRowMapper<>(ReporteComprasDocumentoDto.class));
    }

    /** Productos comprados en el rango, del que más plata se llevó al que menos. */
    public List<ReporteComprasProductoDto> productos(Integer empresaId, ReporteComprasFiltroDto filtro) {
        String sql = """
                SELECT x.*,
                       CASE WHEN x.cantidad > 0 THEN ROUND(x.base / x.cantidad, 2) END AS costo_promedio,
                       CASE WHEN x.cantidad > 0 THEN ROUND(x.total / x.cantidad, 2) END AS costo_promedio_con_iva
                  FROM (
                    SELECT p.id AS producto_id,
                           COALESCE(NULLIF(p.sku, ''), p.codigo_barras) AS sku,
                           p.nombre,
                           cat.nombre AS categoria,
                           um.abreviatura AS unidad_abreviatura,
                           SUM(d.cantidad * COALESCE(fu.n, 1)) AS cantidad,
                           SUM(COALESCE(d.subtotal_linea, 0)) AS base,
                           SUM(COALESCE(d.impuesto_valor, 0)) AS iva,
                           SUM(COALESCE(d.subtotal_linea, 0) + COALESCE(d.impuesto_valor, 0)) AS total
                      FROM compra_detalle d
                      JOIN compra c ON c.id = d.compra_id
                      JOIN producto p ON p.id = d.producto_id
                      LEFT JOIN categoria cat ON cat.id = p.categoria_id
                      LEFT JOIN unidad_medida um ON um.id = p.unidad_medida_base_id
                """ + PrecioProveedorQueryRepository.JOIN_FACTOR_UNIDAD + FILTRO + """
                     GROUP BY p.id, p.sku, p.codigo_barras, p.nombre, cat.nombre, um.abreviatura
                  ) x
                 ORDER BY x.total DESC, x.nombre
                """;
        MapSqlParameterSource params = params(empresaId, filtro);
        return jdbc.query(alcanceSede.aplicar(sql, params), params,
                new BeanPropertyRowMapper<>(ReporteComprasProductoDto.class));
    }

    private static MapSqlParameterSource params(Integer empresaId, ReporteComprasFiltroDto f) {
        return new MapSqlParameterSource("empresaId", empresaId)
                .addValue("desde", f.getDesde())
                .addValue("hasta", f.getHasta())
                .addValue("proveedorId", f.getProveedorId())
                .addValue("sucursalId", f.getSucursalId());
    }
}
