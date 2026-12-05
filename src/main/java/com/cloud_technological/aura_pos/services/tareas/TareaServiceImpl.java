package com.cloud_technological.aura_pos.services.tareas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.GuardarTarea;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Nota;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Resumen;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaFila;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaNueva;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.UsuarioAsignable;
import com.cloud_technological.aura_pos.entity.tareas.TareaEntity;
import com.cloud_technological.aura_pos.entity.tareas.TareaHistorialEntity;
import com.cloud_technological.aura_pos.event.TareaAsignadaEvent;
import com.cloud_technological.aura_pos.mappers.TareaMapper;
import com.cloud_technological.aura_pos.repositories.tareas.TareaHistorialJPARepository;
import com.cloud_technological.aura_pos.repositories.tareas.TareaJPARepository;
import com.cloud_technological.aura_pos.repositories.tareas.TareaQueryRepository;
import com.cloud_technological.aura_pos.utils.GlobalException;
import com.cloud_technological.aura_pos.utils.PageableDto;

import lombok.RequiredArgsConstructor;

/**
 * Implementación de {@link TareaService}. Las reglas de estados viven en
 * {@link ReglasTarea}; aquí se valida quién hace qué y se deja el historial.
 */
@Service
@RequiredArgsConstructor
public class TareaServiceImpl implements TareaService {

    /** La JVM de producción corre en UTC: "hoy" es el de Colombia. */
    private static final ZoneId ZONA = ZoneId.of("America/Bogota");

    private static final String NO_ENCONTRADA = "La tarea no existe";

    private final TareaJPARepository tareaRepo;
    private final TareaHistorialJPARepository historialRepo;
    private final TareaQueryRepository query;
    private final TareaMapper mapper;
    private final ApplicationEventPublisher eventos;

    // ── Quien asigna ────────────────────────────────────────────────────

    @Override
    public PageImpl<TareaFila> listar(String vista, PageableDto<Map<String, Object>> pageable, Integer empresaId,
            Long usuarioId) {
        String v = "TODAS".equalsIgnoreCase(vista) ? "TODAS" : "ASIGNADAS";
        return pagina(v, pageable, empresaId, usuarioId);
    }

    @Override
    @Transactional
    public TareaDetalle crear(GuardarTarea dto, Integer empresaId, Long sucursalId, Long usuarioId) {
        validarAsignado(dto.getAsignadoA(), empresaId);
        validarFechaLimite(dto.getFechaLimite(), null);
        TareaEntity t = new TareaEntity();
        mapper.copiar(dto, t);
        t.setTitulo(dto.getTitulo().trim());
        t.setPrioridad(prioridad(dto.getPrioridad()));
        t.setEmpresaId(empresaId);
        t.setSucursalId(sucursalId);
        t.setAsignadoA(dto.getAsignadoA());
        t.setAsignadoPor(usuarioId);
        t.setEstado(ReglasTarea.PENDIENTE);
        // Quien se la asigna a sí mismo ya la vio: no hay aviso que darle.
        if (Objects.equals(dto.getAsignadoA(), usuarioId)) t.setVistaAt(LocalDateTime.now(ZONA));
        tareaRepo.saveAndFlush(t);
        historial(t, "CREADA", null, ReglasTarea.PENDIENTE, null, usuarioId);
        eventos.publishEvent(new TareaAsignadaEvent(t.getId(), empresaId, usuarioId, TareaAsignadaEvent.ASIGNADA, null));
        return obtener(t.getId(), empresaId, usuarioId, true);
    }

    @Override
    @Transactional
    public TareaDetalle actualizar(Long id, GuardarTarea dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        rechazarSi(ReglasTarea.motivoNoEditar(t.getEstado()));
        validarFechaLimite(dto.getFechaLimite(), t.getFechaLimite());
        Long anterior = t.getAsignadoA();
        boolean reasignada = !Objects.equals(anterior, dto.getAsignadoA());
        if (reasignada) validarAsignado(dto.getAsignadoA(), empresaId);

        mapper.copiar(dto, t);
        t.setTitulo(dto.getTitulo().trim());
        t.setPrioridad(prioridad(dto.getPrioridad()));
        t.setAsignadoA(dto.getAsignadoA());
        // El nuevo responsable debe recibir el aviso de que se la asignaron.
        if (reasignada) t.setVistaAt(null);
        // Si ya estaba en revisión y le quitan la revisión, no puede quedar esperando a nadie.
        if (ReglasTarea.EN_REVISION.equals(t.getEstado()) && !Boolean.TRUE.equals(t.getRequiereRevision())) {
            cambiarEstado(t, ReglasTarea.HECHA, "Se quitó la revisión: queda hecha", usuarioId);
        }
        tareaRepo.saveAndFlush(t);
        if (reasignada) {
            // El nuevo responsable la recibe desde cero.
            if (ReglasTarea.EN_PROCESO.equals(t.getEstado())) {
                cambiarEstado(t, ReglasTarea.PENDIENTE, null, usuarioId);
                tareaRepo.saveAndFlush(t);
            }
            historial(t, "REASIGNADA", null, null, null, usuarioId);
            eventos.publishEvent(new TareaAsignadaEvent(t.getId(), empresaId, usuarioId, TareaAsignadaEvent.REASIGNADA, null));
        } else {
            historial(t, "EDITADA", null, null, null, usuarioId);
        }
        return obtener(id, empresaId, usuarioId, true);
    }

    @Override
    @Transactional
    public TareaDetalle aprobar(Long id, Nota dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        rechazarSi(ReglasTarea.motivoNoRevisar(t.getEstado(), false, nota(dto)));
        cambiarEstado(t, ReglasTarea.HECHA, nota(dto), usuarioId);
        tareaRepo.saveAndFlush(t);
        return obtener(id, empresaId, usuarioId, true);
    }

    @Override
    @Transactional
    public TareaDetalle devolver(Long id, Nota dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        rechazarSi(ReglasTarea.motivoNoRevisar(t.getEstado(), true, nota(dto)));
        t.setEntregadaAt(null);
        cambiarEstado(t, ReglasTarea.DEVUELTA, nota(dto), usuarioId);
        tareaRepo.saveAndFlush(t);
        return obtener(id, empresaId, usuarioId, true);
    }

    @Override
    @Transactional
    public TareaDetalle cancelar(Long id, Nota dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        rechazarSi(ReglasTarea.motivoNoCancelar(t.getEstado(), nota(dto)));
        cambiarEstado(t, ReglasTarea.CANCELADA, nota(dto), usuarioId);
        tareaRepo.saveAndFlush(t);
        return obtener(id, empresaId, usuarioId, true);
    }

    @Override
    @Transactional
    public TareaDetalle reabrir(Long id, Nota dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        rechazarSi(ReglasTarea.motivoNoReabrir(t.getEstado(), nota(dto)));
        // Vuelve a empezar: el progreso arranca de cero y el asignado la recibe
        // como nueva en la campana. Lo anterior queda en el historial.
        t.setVistaAt(null);
        t.setIniciadaAt(null);
        t.setEntregadaAt(null);
        t.setCerradaAt(null);
        cambiarEstado(t, ReglasTarea.PENDIENTE, nota(dto), usuarioId);
        tareaRepo.saveAndFlush(t);
        eventos.publishEvent(new TareaAsignadaEvent(t.getId(), empresaId, usuarioId, TareaAsignadaEvent.REABIERTA, nota(dto)));
        return obtener(id, empresaId, usuarioId, true);
    }

    @Override
    public List<UsuarioAsignable> usuariosAsignables(Integer empresaId) {
        return query.usuariosAsignables(empresaId);
    }

    // ── El asignado ─────────────────────────────────────────────────────

    @Override
    public PageImpl<TareaFila> listarMias(PageableDto<Map<String, Object>> pageable, Integer empresaId,
            Long usuarioId) {
        return pagina("MIAS", pageable, empresaId, usuarioId);
    }

    @Override
    public Resumen resumen(Integer empresaId, Long usuarioId) {
        return query.resumen(empresaId, usuarioId, hoy());
    }

    @Override
    public List<TareaNueva> nuevasSinVer(Integer empresaId, Long usuarioId) {
        return query.nuevasSinVer(empresaId, usuarioId);
    }

    @Override
    public TareaDetalle obtener(Long id, Integer empresaId, Long usuarioId, boolean gestion) {
        TareaDetalle d = query.detalle(id, empresaId, hoy());
        if (d == null) throw new GlobalException(HttpStatus.NOT_FOUND, NO_ENCONTRADA);
        boolean esAsignado = Objects.equals(d.getAsignadoA(), usuarioId);
        boolean esQuienAsigno = Objects.equals(d.getAsignadoPor(), usuarioId);
        // Sin el submódulo solo se ven las propias: otra tarea de la empresa "no existe".
        if (!gestion && !esAsignado && !esQuienAsigno) throw new GlobalException(HttpStatus.NOT_FOUND, NO_ENCONTRADA);
        // La abrió el asignado: deja de avisarse como nueva en la campana.
        if (esAsignado) query.marcarVista(id, empresaId, LocalDateTime.now(ZONA));
        d.setAcciones(acciones(d.getEstado(), esAsignado, gestion));
        d.setHistorial(query.historial(id, empresaId));
        return d;
    }

    @Override
    @Transactional
    public TareaDetalle iniciar(Long id, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargarDelAsignado(id, empresaId, usuarioId);
        rechazarSi(ReglasTarea.motivoNoIniciar(t.getEstado()));
        if (t.getIniciadaAt() == null) t.setIniciadaAt(LocalDateTime.now(ZONA));
        cambiarEstado(t, ReglasTarea.EN_PROCESO, null, usuarioId);
        tareaRepo.saveAndFlush(t);
        return obtener(id, empresaId, usuarioId, false);
    }

    @Override
    @Transactional
    public TareaDetalle terminar(Long id, Nota dto, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargarDelAsignado(id, empresaId, usuarioId);
        rechazarSi(ReglasTarea.motivoNoTerminar(t.getEstado()));
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        if (t.getIniciadaAt() == null) t.setIniciadaAt(ahora);
        t.setEntregadaAt(ahora);
        cambiarEstado(t, ReglasTarea.estadoAlTerminar(Boolean.TRUE.equals(t.getRequiereRevision())), nota(dto),
                usuarioId);
        tareaRepo.saveAndFlush(t);
        return obtener(id, empresaId, usuarioId, false);
    }

    @Override
    @Transactional
    public TareaDetalle comentar(Long id, Nota dto, Integer empresaId, Long usuarioId, boolean gestion) {
        TareaEntity t = cargar(id, empresaId);
        boolean propia = Objects.equals(t.getAsignadoA(), usuarioId) || Objects.equals(t.getAsignadoPor(), usuarioId);
        if (!gestion && !propia) throw new GlobalException(HttpStatus.NOT_FOUND, NO_ENCONTRADA);
        String nota = nota(dto);
        if (nota == null) throw new GlobalException(HttpStatus.BAD_REQUEST, "Escriba el comentario");
        historial(t, "NOTA", null, null, nota, usuarioId);
        return obtener(id, empresaId, usuarioId, gestion);
    }

    // ── Apoyo ───────────────────────────────────────────────────────────

    private PageImpl<TareaFila> pagina(String vista, PageableDto<Map<String, Object>> pageable, Integer empresaId,
            Long usuarioId) {
        int page = pageable.getPage() != null ? pageable.getPage().intValue() : 0;
        int size = pageable.getRows() != null ? pageable.getRows().intValue() : 10;
        return query.listar(vista, page, size, pageable.getSearch(), pageable.getParams(), empresaId, usuarioId, hoy());
    }

    /** Acciones que se le ofrecen a quien consulta. */
    static List<String> acciones(String estado, boolean esAsignado, boolean gestion) {
        List<String> out = new ArrayList<>();
        if (esAsignado) {
            if (ReglasTarea.motivoNoIniciar(estado) == null) out.add("INICIAR");
            if (ReglasTarea.motivoNoTerminar(estado) == null) out.add("TERMINAR");
        }
        if (gestion) {
            if (ReglasTarea.EN_REVISION.equals(estado)) {
                out.add("APROBAR");
                out.add("DEVOLVER");
            }
            if (!ReglasTarea.esFinal(estado)) {
                out.add("EDITAR");
                out.add("CANCELAR");
            } else {
                out.add("REABRIR");
            }
        }
        return out;
    }

    private TareaEntity cargar(Long id, Integer empresaId) {
        return tareaRepo.findById(id)
                .filter(t -> Objects.equals(t.getEmpresaId(), empresaId))
                .orElseThrow(() -> new GlobalException(HttpStatus.NOT_FOUND, NO_ENCONTRADA));
    }

    /** La tarea solo la mueve su asignado; para los demás no existe. */
    private TareaEntity cargarDelAsignado(Long id, Integer empresaId, Long usuarioId) {
        TareaEntity t = cargar(id, empresaId);
        if (!Objects.equals(t.getAsignadoA(), usuarioId)) {
            throw new GlobalException(HttpStatus.FORBIDDEN, "Esta tarea está asignada a otra persona");
        }
        return t;
    }

    private void cambiarEstado(TareaEntity t, String nuevo, String nota, Long usuarioId) {
        String anterior = t.getEstado();
        t.setEstado(nuevo);
        if (ReglasTarea.esFinal(nuevo)) t.setCerradaAt(LocalDateTime.now(ZONA));
        historial(t, "ESTADO", anterior, nuevo, nota, usuarioId);
    }

    private void historial(TareaEntity t, String tipo, String anterior, String nuevo, String nota, Long usuarioId) {
        TareaHistorialEntity h = new TareaHistorialEntity();
        h.setEmpresaId(t.getEmpresaId());
        h.setTareaId(t.getId());
        h.setTipo(tipo);
        h.setEstadoAnterior(anterior);
        h.setEstadoNuevo(nuevo);
        h.setNota(nota);
        h.setUsuarioId(usuarioId);
        h.setCreatedAt(LocalDateTime.now(ZONA));
        historialRepo.save(h);
    }

    private void validarAsignado(Long asignadoA, Integer empresaId) {
        if (asignadoA == null || !query.usuarioActivoDeEmpresa(asignadoA, empresaId)) {
            throw new GlobalException(HttpStatus.BAD_REQUEST, "El usuario asignado no existe o está inactivo");
        }
    }

    /** No se pone una fecha límite que ya pasó (sí se conserva la que ya tenía). */
    private void validarFechaLimite(LocalDate nueva, LocalDate actual) {
        if (nueva != null && nueva.isBefore(hoy()) && !nueva.equals(actual)) {
            throw new GlobalException(HttpStatus.BAD_REQUEST, "La fecha límite no puede ser anterior a hoy");
        }
    }

    private static String prioridad(String valor) {
        String p = ReglasTarea.normalizarPrioridad(valor);
        if (p == null) throw new GlobalException(HttpStatus.BAD_REQUEST, "Prioridad no válida");
        return p;
    }

    private static String nota(Nota dto) {
        if (dto == null || dto.getNota() == null || dto.getNota().isBlank()) return null;
        return dto.getNota().trim();
    }

    private static void rechazarSi(String motivo) {
        if (motivo != null) throw new GlobalException(HttpStatus.BAD_REQUEST, motivo);
    }

    private static LocalDate hoy() {
        return LocalDate.now(ZONA);
    }
}
