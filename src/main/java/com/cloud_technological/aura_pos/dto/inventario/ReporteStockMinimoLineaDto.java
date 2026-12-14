package com.cloud_technological.aura_pos.dto.inventario;

import java.math.BigDecimal;

import com.cloud_technological.aura_pos.dto.reportes.PrecioProveedorProductoDto;
import com.cloud_technological.aura_pos.utils.CostoIva;

import lombok.Getter;
import lombok.Setter;

/** Existencia de un producto en una bodega frente a su stock mínimo. */
@Getter
@Setter
public class ReporteStockMinimoLineaDto {
    private Long productoId;
    private String productoNombre;
    private String productoSku;
    private String categoriaNombre;
    private String sucursalNombre;
    private String bodegaNombre;
    private String unidadAbreviatura;
    private BigDecimal stockActual;
    /** 0 = sin mínimo configurado. */
    private BigDecimal stockMinimo;
    private BigDecimal costo;
    private BigDecimal ivaPorcentaje;
    /** Null si el producto no tiene compras. */
    private PrecioProveedorProductoDto proveedores;

    /** Tiene mínimo y ya llegó a él o lo pasó. */
    public boolean isBajoMinimo() {
        return stockMinimo.signum() > 0 && stockActual.compareTo(stockMinimo) <= 0;
    }

    /** Unidades para volver al mínimo; 0 si no falta nada. */
    public BigDecimal getFaltante() {
        return stockMinimo.subtract(stockActual).max(BigDecimal.ZERO);
    }

    public BigDecimal getCostoConIva() {
        return CostoIva.conIva(costo, ivaPorcentaje);
    }

    /** Lo que costaría, con IVA, volver al mínimo. */
    public BigDecimal getCostoReposicion() {
        return getFaltante().multiply(getCostoConIva());
    }
}
