package com.cloud_technological.aura_pos.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasDto;
import com.cloud_technological.aura_pos.dto.compras.reporte.ReporteComprasFiltroDto;
import com.cloud_technological.aura_pos.services.ReporteComprasService;
import com.cloud_technological.aura_pos.utils.ApiResponse;
import com.cloud_technological.aura_pos.utils.SecurityUtils;

/**
 * Reporte de compras. Cuelga de {@code /api/compras} a propósito: usa el permiso
 * de Compras y no necesita un submódulo propio en Reportes.
 */
@RestController
@RequestMapping("/api/compras/reporte")
public class ReporteComprasController {

    private final ReporteComprasService reporteComprasService;
    private final SecurityUtils securityUtils;

    public ReporteComprasController(ReporteComprasService reporteComprasService, SecurityUtils securityUtils) {
        this.reporteComprasService = reporteComprasService;
        this.securityUtils = securityUtils;
    }

    /** Compras del rango por documento, proveedor y producto. */
    @PostMapping("/consultar")
    public ResponseEntity<ApiResponse<ReporteComprasDto>> consultar(@RequestBody ReporteComprasFiltroDto filtro) {
        ReporteComprasDto result = reporteComprasService.generar(filtro, securityUtils.getEmpresaId());
        return ResponseEntity.ok(new ApiResponse<>(HttpStatus.OK.value(), "OK", false, result));
    }
}
