package com.cloud_technological.aura_pos.repositories.compras;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;

/** Comparación de precios entre proveedores a partir de las compras. */
@Repository
public class PrecioProveedorQueryRepository {

    /**
     * Cuántas unidades de hoy vale una unidad de la línea de compra {@code d}.
     * Al "pasar a unidad" un producto, sus compras viejas quedan escritas en la
     * unidad anterior: sin esto, una paca se compararía contra una unidad.
     */
    public static final String JOIN_FACTOR_UNIDAD = """
            LEFT JOIN LATERAL (
                SELECT ROUND(EXP(SUM(LN(cu.factor))), 6) AS n
                  FROM producto_cambio_unidad cu
                 WHERE cu.producto_id = d.producto_id
                   AND cu.ultimo_compra_id >= d.compra_id
                   AND cu.factor > 0
            ) fu ON TRUE
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public PrecioProveedorQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Proveedor más barato y más caro de cada producto comprado por la empresa.
     *
     * <p>De cada proveedor cuenta su última compra, no la más barata de la
     * historia: un precio de hace años ya no lo sostiene. Quedan fuera las
     * anuladas, las notas crédito y las líneas sin valor (bonificaciones), que
     * harían ver como "más barato" a quien regaló una muestra.
     *
     * @return por id de producto; los que no tienen compras no aparecen
     */
    public Map<Long, PrecioProveedorProductoDto> extremosPorProducto(Integer empresaId) {
        String sql = """
                WITH ultimo AS (
                    SELECT DISTINCT ON (d.producto_id, c.proveedor_id)
                           d.producto_id,
                           c.proveedor_id,
                           COALESCE(NULLIF(TRIM(t.razon_social), ''), TRIM(CONCAT_WS(' ', t.nombres, t.apellidos)))
                               AS proveedor_nombre,
                           ROUND(d.subtotal_linea / (d.cantidad * COALESCE(fu.n, 1)), 2) AS precio,
                           ROUND((d.subtotal_linea + COALESCE(d.impuesto_valor, 0))
                                 / (d.cantidad * COALESCE(fu.n, 1)), 2) AS precio_con_iva,
                           c.fecha
                      FROM compra_detalle d
                      JOIN compra c ON c.id = d.compra_id
                      JOIN tercero t ON t.id = c.proveedor_id
                """ + JOIN_FACTOR_UNIDAD + """
                     WHERE c.empresa_id = :empresaId
                       AND c.estado <> 'ANULADA'
                       AND COALESCE(c.tipo_documento, 'FACTURA_COMPRA') <> 'NOTA_CREDITO'
                       AND d.cantidad > 0
                       AND d.subtotal_linea > 0
                     ORDER BY d.producto_id, c.proveedor_id, c.fecha DESC, c.id DESC, d.id DESC
                ), puesto AS (
                    SELECT u.*,
                           COUNT(*)     OVER (PARTITION BY producto_id) AS proveedores,
                           ROW_NUMBER() OVER (PARTITION BY producto_id
                                              ORDER BY precio, fecha DESC, proveedor_id) AS barato,
                           ROW_NUMBER() OVER (PARTITION BY producto_id
                                              ORDER BY precio DESC, fecha, proveedor_id DESC) AS caro
                      FROM ultimo u
                )
                SELECT b.producto_id,
                       b.proveedores,
                       b.proveedor_id     AS barato_proveedor_id,
                       b.proveedor_nombre AS barato_proveedor_nombre,
                       b.precio           AS barato_precio,
                       b.precio_con_iva   AS barato_precio_con_iva,
                       b.fecha::date      AS barato_fecha,
                       a.proveedor_id     AS caro_proveedor_id,
                       a.proveedor_nombre AS caro_proveedor_nombre,
                       a.precio           AS caro_precio,
                       a.precio_con_iva   AS caro_precio_con_iva,
                       a.fecha::date      AS caro_fecha
                  FROM puesto b
                  -- Solo hay "más caro" si alguien de verdad cobra más.
                  LEFT JOIN puesto a ON a.producto_id = b.producto_id AND a.caro = 1 AND a.precio > b.precio
                 WHERE b.barato = 1
                """;
        return jdbc.query(sql, new MapSqlParameterSource("empresaId", empresaId),
                new BeanPropertyRowMapper<>(PrecioProveedorProductoDto.class)).stream()
                .collect(Collectors.toMap(PrecioProveedorProductoDto::getProductoId, Function.identity()));
    }
}
