package com.cloud_technological.aura_pos.controllers;

import java.util.List;
import java.util.Map;

import javax.validation.Valid;

import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.GuardarTarea;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Nota;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaFila;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.UsuarioAsignable;
import com.cloud_technological.aura_pos.services.tareas.TareaService;
import com.cloud_technological.aura_pos.utils.ApiResponse;
import com.cloud_technological.aura_pos.utils.PageableDto;
import com.cloud_technological.aura_pos.utils.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * Gestión de tareas, para quien asigna (docs/PLAN_TAREAS.md). Permiso en
 * PermisoRutas: {@code tareas.equipo}. Lo del asignado está en
 * {@link MisTareasController}.
 */
@RestController
@RequestMapping("/api/tareas")
@RequiredArgsConstructor
public class TareaController {

    private final TareaService service;
    private final SecurityUtils securityUtils;

    /**
     * Página de tareas.
     *
     * @param vista ASIGNADAS (las que asigné, por defecto) o TODAS (de la empresa)
     */
    @PostMapping("/page")
    public ResponseEntity<ApiResponse<PageImpl<TareaFila>>> listar(
            @RequestParam(defaultValue = "ASIGNADAS") String vista,
            @RequestBody PageableDto<Map<String, Object>> pageable) {
        return ok(service.listar(vista, pageable, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    /** Usuarios activos a los que se les puede asignar. */
    @GetMapping("/usuarios")
    public ResponseEntity<ApiResponse<List<UsuarioAsignable>>> usuarios() {
        return ok(service.usuariosAsignables(securityUtils.getEmpresaId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TareaDetalle>> obtener(@PathVariable Long id) {
        return ok(service.obtener(id, securityUtils.getEmpresaId(), securityUtils.getUsuarioId(), true));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TareaDetalle>> crear(@Valid @RequestBody GuardarTarea dto) {
        TareaDetalle d = service.crear(dto, securityUtils.getEmpresaId(), securityUtils.getSucursalId(),
                securityUtils.getUsuarioId());
        return new ResponseEntity<>(new ApiResponse<>(HttpStatus.CREATED.value(), "Tarea asignada", false, d),
                HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TareaDetalle>> actualizar(@PathVariable Long id,
            @Valid @RequestBody GuardarTarea dto) {
        return ok(service.actualizar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @PostMapping("/{id}/aprobar")
    public ResponseEntity<ApiResponse<TareaDetalle>> aprobar(@PathVariable Long id,
            @Valid @RequestBody(required = false) Nota dto) {
        return ok(service.aprobar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    /** Devuelve al asignado una tarea en revisión (la acción se revisa como EDITAR: "rechazar"). */
    @PostMapping("/{id}/rechazar")
    public ResponseEntity<ApiResponse<TareaDetalle>> devolver(@PathVariable Long id, @Valid @RequestBody Nota dto) {
        return ok(service.devolver(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<ApiResponse<TareaDetalle>> cancelar(@PathVariable Long id, @Valid @RequestBody Nota dto) {
        return ok(service.cancelar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    /** Reabre una tarea hecha o cancelada (la acción se revisa como EDITAR: "reabrir"). */
    @PostMapping("/{id}/reabrir")
    public ResponseEntity<ApiResponse<TareaDetalle>> reabrir(@PathVariable Long id, @Valid @RequestBody Nota dto) {
        return ok(service.reabrir(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId()));
    }

    @PostMapping("/{id}/notas")
    public ResponseEntity<ApiResponse<TareaDetalle>> comentar(@PathVariable Long id, @Valid @RequestBody Nota dto) {
        return ok(service.comentar(id, dto, securityUtils.getEmpresaId(), securityUtils.getUsuarioId(), true));
    }

    private static <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return new ResponseEntity<>(new ApiResponse<>(HttpStatus.OK.value(), "", false, data), HttpStatus.OK);
    }
}
