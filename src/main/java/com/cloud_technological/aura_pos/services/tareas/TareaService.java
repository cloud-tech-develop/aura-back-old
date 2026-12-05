package com.cloud_technological.aura_pos.services.tareas;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageImpl;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.GuardarTarea;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Nota;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Resumen;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaFila;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaNueva;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.UsuarioAsignable;
import com.cloud_technological.aura_pos.utils.PageableDto;

/**
 * Tareas asignadas a usuarios (docs/PLAN_TAREAS.md). Dos lados:
 * <ul>
 *   <li><b>Quien asigna</b> (submódulo {@code tareas.equipo}): crea, edita, reasigna,
 *       cancela, y aprueba o devuelve las que piden revisión.</li>
 *   <li><b>El asignado</b> (cualquier usuario, sin permiso): ve las suyas, las inicia,
 *       las termina y comenta.</li>
 * </ul>
 */
public interface TareaService {

    // ── Quien asigna ────────────────────────────────────────────────────

    /**
     * Página de tareas para la gestión.
     *
     * @param vista ASIGNADAS (las que asignó el usuario) o TODAS (de la empresa)
     */
    PageImpl<TareaFila> listar(String vista, PageableDto<Map<String, Object>> pageable, Integer empresaId,
            Long usuarioId);

    /** Crea la tarea y la deja PENDIENTE en manos del asignado. */
    TareaDetalle crear(GuardarTarea dto, Integer empresaId, Long sucursalId, Long usuarioId);

    /** Edita una tarea abierta; si cambia el asignado queda REASIGNADA en el historial. */
    TareaDetalle actualizar(Long id, GuardarTarea dto, Integer empresaId, Long usuarioId);

    /** Aprueba una tarea en revisión: queda HECHA. */
    TareaDetalle aprobar(Long id, Nota dto, Integer empresaId, Long usuarioId);

    /** Devuelve una tarea en revisión al asignado con lo que falta (nota obligatoria). */
    TareaDetalle devolver(Long id, Nota dto, Integer empresaId, Long usuarioId);

    /** Cancela una tarea abierta (motivo obligatorio). */
    TareaDetalle cancelar(Long id, Nota dto, Integer empresaId, Long usuarioId);

    /** Reabre una tarea hecha o cancelada: vuelve a PENDIENTE y su progreso arranca de cero (motivo obligatorio). */
    TareaDetalle reabrir(Long id, Nota dto, Integer empresaId, Long usuarioId);

    /** Usuarios activos de la empresa a los que se les puede asignar. */
    List<UsuarioAsignable> usuariosAsignables(Integer empresaId);

    // ── El asignado ─────────────────────────────────────────────────────

    /** Página de las tareas asignadas al usuario. */
    PageImpl<TareaFila> listarMias(PageableDto<Map<String, Object>> pageable, Integer empresaId, Long usuarioId);

    /** Conteos del usuario para la cabecera y la campana. */
    Resumen resumen(Integer empresaId, Long usuarioId);

    /** Tareas que le asignaron al usuario y todavía no abre (aviso de la campana). */
    List<TareaNueva> nuevasSinVer(Integer empresaId, Long usuarioId);

    /**
     * Detalle con historial y las acciones que el usuario puede hacer.
     *
     * @param gestion true si se consulta desde la gestión (quien tiene el submódulo):
     *                ve cualquier tarea de la empresa; false = solo las suyas o las que asignó
     */
    TareaDetalle obtener(Long id, Integer empresaId, Long usuarioId, boolean gestion);

    /** El asignado empieza a trabajarla (PENDIENTE o DEVUELTA → EN_PROCESO). */
    TareaDetalle iniciar(Long id, Integer empresaId, Long usuarioId);

    /** El asignado la termina: EN_REVISION si la pide, si no HECHA. Nota opcional. */
    TareaDetalle terminar(Long id, Nota dto, Integer empresaId, Long usuarioId);

    /** Comentario del asignado o de quien la asignó. */
    TareaDetalle comentar(Long id, Nota dto, Integer empresaId, Long usuarioId, boolean gestion);
}
