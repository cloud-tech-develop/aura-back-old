package com.cloud_technological.aura_pos.controllers;

import java.util.Map;

import javax.validation.Valid;

import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Nota;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Resumen;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaFila;
import com.cloud_technological.aura_pos.services.tareas.TareaService;
import com.cloud_technological.aura_pos.utils.ApiResponse;
import com.cloud_technological.aura_pos.utils.PageableDto;
import com.cloud_technological.aura_pos.utils.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * Las tareas del usuario de la sesión (docs/PLAN_TAREAS.md). Ruta libre en
 * PermisoRutas: cualquier usuario ve y mueve SOLO las suyas; el servicio lo revisa.
 */
@RestController
@RequestMapping("/api/mis-tareas")
@RequiredArgsConstructor
public class MisTareasController {

    private final TareaService service;
    private final SecurityUtils securityUtils;

    @PostMapping("/page")
    public ResponseEntity<ApiResponse<PageImpl<TareaFila>>> listar(
            @RequestBody PageableDto<Map<String, Object>> pageable) {
        return ok(service.listarMias(pageable, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    /** Conteos para la cabecera de Mis tareas. */
    @GetMapping("/resumen")
    public ResponseEntity<ApiResponse<Resumen>> resumen() {
        return ok(service.resumen(securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TareaDetalle>> obtener(@PathVariable Long id) {
        return ok(service.obtener(id, securityUtils.getEmpresaId(), securityUtils.getUsuarioId(), false));
    }

    @PostMapping("/{id}/iniciar")
    public ResponseEntity<ApiResponse<TareaDetalle>> iniciar(@PathVariable Long id) {
        return ok(service.iniciar(id, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @PostMapping("/{id}/terminar")
    public ResponseEntity<ApiResponse<TareaDetalle>> terminar(@PathVariable Long id,
            @Valid @RequestBody(required = false) Nota dto) {
        return ok(service.terminar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @PostMapping("/{id}/notas")
    public ResponseEntity<ApiResponse<TareaDetalle>> comentar(@PathVariable Long id, @Valid @RequestBody Nota dto) {
        return ok(service.comentar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId(), false));
    }

    private static <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return new ResponseEntity<>(new ApiResponse<>(HttpStatus.OK.value(), "", false, data), HttpStatus.OK);
    }
}
