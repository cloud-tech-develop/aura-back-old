package com.cloud_technological.aura_pos.controllers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cloud_technological.aura_pos.dto.inventario.VencimientoLoteDto;
import com.cloud_technological.aura_pos.dto.notificacion.NotificacionDto;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.Resumen;
import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaNueva;
import com.cloud_technological.aura_pos.entity.SolicitudActivacionElectronicaEntity;
import com.cloud_technological.aura_pos.repositories.dashboard.DashboardQueryRepository;
import com.cloud_technological.aura_pos.repositories.firma_contable.ActivacionElectronicaQueryRepository.SolicitudActivacionFila;
import com.cloud_technological.aura_pos.repositories.inventario.LoteQueryRepository;
import com.cloud_technological.aura_pos.services.firma_contable.ActivacionElectronicaService;
import com.cloud_technological.aura_pos.services.nube.NubeEspacioService;
import com.cloud_technological.aura_pos.services.nube.NubeEspacioService.EstadoEspacio;
import com.cloud_technological.aura_pos.services.tareas.TareaService;
import com.cloud_technological.aura_pos.utils.ApiResponse;
import com.cloud_technological.aura_pos.utils.SecurityUtils;

/**
 * La campana del topbar. Avisa de inventario (lotes vencidos, por vencer y
 * stock bajo) y de cartera (facturas vencidas y por vencer, acuerdos de pago,
 * promesas y autorizaciones). Se calcula al pedirla; no hay tabla de
 * notificaciones ni estado de leído.
 */
@lombok.extern.slf4j.Slf4j
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    @Autowired
    private LoteQueryRepository loteQueryRepository;

    @Autowired
    private DashboardQueryRepository dashboardQueryRepository;

    @Autowired
    private SecurityUtils securityUtils;

    @Autowired
    private com.cloud_technological.aura_pos.services.permisos.AutorizacionService autorizacionService;

    @Autowired
    private com.cloud_technological.aura_pos.repositories.cartera.AgendaCobroQueryRepository agendaCobroRepository;

    @Autowired
    private com.cloud_technological.aura_pos.services.implementations.PromesaPagoService promesaPagoService;

    @Autowired
    private com.cloud_technological.aura_pos.services.implementations.SolicitudCreditoService solicitudCreditoService;

    @Autowired
    private com.cloud_technological.aura_pos.services.implementations.AcuerdoPagoService acuerdoPagoService;

    @Autowired
    private com.cloud_technological.aura_pos.repositories.cartera.AcuerdoPagoQueryRepository acuerdoPagoQueryRepository;

    /** Una factura o cuota que vence dentro de estos días ya aparece en la campana. */
    private static final int DIAS_AVISO_VENCIMIENTO = 3;

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificacionDto>>> listar() {
        Integer empresaId = securityUtils.getEmpresaId();
        List<NotificacionDto> notificaciones = new ArrayList<>();

        List<VencimientoLoteDto> vencimientos = loteQueryRepository.vencimientos(empresaId, null, null);
        List<VencimientoLoteDto> vencidos = vencimientos.stream()
                .filter(v -> v.getDiasParaVencer() != null && v.getDiasParaVencer() < 0).toList();
        List<VencimientoLoteDto> porVencer = vencimientos.stream()
                .filter(v -> v.getDiasParaVencer() != null && v.getDiasParaVencer() >= 0).toList();

        if (!vencidos.isEmpty()) {
            notificaciones.add(new NotificacionDto("LOTES_VENCIDOS", "danger",
                    vencidos.size() == 1 ? "1 lote vencido" : vencidos.size() + " lotes vencidos",
                    "Hay mercancía vencida en inventario: dala de baja para que no se venda ni descuadre el stock.",
                    vencidos.size(), sumarCosto(vencidos), "/inventario/lotes", "Dar de baja ahora"));
        }
        if (!porVencer.isEmpty()) {
            notificaciones.add(new NotificacionDto("LOTES_POR_VENCER", "warn",
                    porVencer.size() == 1 ? "1 lote por vencer" : porVencer.size() + " lotes por vencer",
                    "Véndelos primero o trasládalos antes de que venzan.",
                    porVencer.size(), sumarCosto(porVencer), "/inventario/lotes", "Ver vencimientos"));
        }
        int stockBajo = dashboardQueryRepository.stockBajo(empresaId).size();
        if (stockBajo > 0) {
            notificaciones.add(new NotificacionDto("STOCK_BAJO", "info",
                    stockBajo == 1 ? "1 producto con stock bajo" : stockBajo + " productos con stock bajo",
                    "Están por debajo de su stock mínimo.",
                    stockBajo, null, "/inventario/stock", "Revisar inventario"));
        }
        try {
            agregarTareas(empresaId, notificaciones);
        } catch (Exception e) {
            log.warn("Campana: no se pudieron leer las tareas: {}", e.getMessage());
        }
        agregarCartera(empresaId, notificaciones);
        try {
            agregarFirmaContable(empresaId, notificaciones);
        } catch (Exception e) {
            log.warn("Campana: no se pudieron leer las solicitudes de firma contable: {}", e.getMessage());
        }
        try {
            agregarNube(empresaId, notificaciones);
        } catch (Exception e) {
            log.warn("Campana: no se pudo leer el espacio de la nube: {}", e.getMessage());
        }
                return new ResponseEntity<>(new ApiResponse<>(HttpStatus.OK.value(), "", false, notificaciones), HttpStatus.OK);
    }

    @Autowired
    private TareaService tareaService;

    /**
     * Tareas del usuario de la sesión (docs/PLAN_TAREAS.md): las suyas vencidas,
     * devueltas y abiertas, y las que asignó y esperan su revisión. Van primero.
     */
    private void agregarTareas(Integer empresaId, List<NotificacionDto> notificaciones) {
        Long usuarioId = securityUtils.getUsuarioId();
        if (empresaId == null || usuarioId == null) return;
        Resumen r = tareaService.resumen(empresaId, usuarioId);
        List<NotificacionDto> tareas = new ArrayList<>();
        if (r.getVencidas() > 0) {
            tareas.add(new NotificacionDto("TAREAS_VENCIDAS", "danger",
                    r.getVencidas() == 1 ? "1 tarea vencida" : r.getVencidas() + " tareas vencidas",
                    "Ya pasó la fecha límite y siguen sin terminar.",
                    r.getVencidas(), null, "/tareas/mis-tareas", "Ver mis tareas"));
        }
        if (r.getDevueltas() > 0) {
            tareas.add(new NotificacionDto("TAREAS_DEVUELTAS", "warn",
                    r.getDevueltas() == 1 ? "Te devolvieron 1 tarea" : "Te devolvieron " + r.getDevueltas() + " tareas",
                    "Revisa el comentario de quien la asignó y vuelve a entregarla.",
                    r.getDevueltas(), null, "/tareas/mis-tareas", "Ver qué falta"));
        }
        // Recién asignadas que no ha abierto: una por una (las 3 más recientes) o agrupadas.
        List<TareaNueva> nuevas = tareaService.nuevasSinVer(empresaId, usuarioId);
        if (nuevas.size() <= 3) {
            for (TareaNueva n : nuevas) {
                tareas.add(new NotificacionDto("TAREA_NUEVA", "ALTA".equals(n.getPrioridad()) ? "warn" : "info",
                        "Te asignaron: " + n.getTitulo(),
                        "De " + n.getAsignadoPorNombre() + ". Ábrela para verla completa.",
                        1, null, "/tareas/mis-tareas?tareaId=" + n.getId(), "Ver tarea"));
            }
        } else {
            tareas.add(new NotificacionDto("TAREA_NUEVA", "info",
                    "Te asignaron " + nuevas.size() + " tareas nuevas",
                    "Todavía no las has abierto.",
                    nuevas.size(), null, "/tareas/mis-tareas", "Ver mis tareas"));
        }
        // Las nuevas ya tienen su aviso; las vencidas y devueltas también.
        int otrasAbiertas = Math.max(0, r.getAbiertas() - r.getVencidas() - r.getDevueltas() - nuevas.size());
        if (otrasAbiertas > 0) {
            tareas.add(new NotificacionDto("TAREAS_PENDIENTES", "info",
                    otrasAbiertas == 1 ? "Tienes 1 tarea pendiente" : "Tienes " + otrasAbiertas + " tareas pendientes",
                    "Tareas que te asignaron y están por hacer.",
                    otrasAbiertas, null, "/tareas/mis-tareas", "Ver mis tareas"));
        }
        if (r.getPorRevisar() > 0) {
            tareas.add(new NotificacionDto("TAREAS_POR_REVISAR", "warn",
                    r.getPorRevisar() == 1 ? "1 tarea espera tu revisión" : r.getPorRevisar() + " tareas esperan tu revisión",
                    "Las terminaron: apruébalas o devuélvelas con lo que falta.",
                    r.getPorRevisar(), null, "/tareas/asignadas", "Revisar"));
        }
        notificaciones.addAll(0, tareas);
    }

    @Autowired
    private com.cloud_technological.aura_pos.repositories.firma_contable.FirmaContableQueryRepository firmaQuery;

    @Autowired
    private ActivacionElectronicaService activacionElectronica;

    /**
     * Firma contable (docs/PLAN_FIRMA_CONTABLE.md §9), solo para administradores de la
     * empresa de la sesión: la firma ve las solicitudes de clientes que esperan respuesta;
     * el cliente ve durante 7 días si su solicitud fue aceptada o rechazada.
     */
    private void agregarFirmaContable(Integer empresaId, List<NotificacionDto> notificaciones) {
        String rol = securityUtils.getRol();
        if (empresaId == null || securityUtils.getVinculoId() != null || rol == null
                || !(rol.equalsIgnoreCase("ADMIN") || rol.equalsIgnoreCase("SUPER_ADMIN"))) return;
        var pendientes = firmaQuery.solicitudesPendientesDeLaFirma(empresaId);
        if (!pendientes.isEmpty()) {
            notificaciones.add(0, new NotificacionDto("SOLICITUDES_FIRMA", "warn",
                    pendientes.size() == 1 ? "1 empresa quiere que le lleve la contabilidad"
                            : pendientes.size() + " empresas quieren que les lleve la contabilidad",
                    "Revise la solicitud y acéptela o recházela.",
                    pendientes.size(), null, "/firma/clientes", "Responder"));
        }
        agregarActivacionesElectronicas(empresaId, notificaciones);
        var ultima = firmaQuery.ultimaSolicitudDelCliente(empresaId);
        if (ultima != null && ultima.respondidoAt() != null
                && ultima.respondidoAt().isAfter(java.time.LocalDateTime.now().minusDays(7))
                && ("ACEPTADA".equals(ultima.estado()) || "RECHAZADA".equals(ultima.estado()))) {
            boolean acepto = "ACEPTADA".equals(ultima.estado());
            notificaciones.add(new NotificacionDto("RESPUESTA_FIRMA", acepto ? "info" : "warn",
                    ultima.firmaNombre() + (acepto ? " aceptó llevarle la contabilidad" : " rechazó su solicitud"),
                    acepto ? "Ya puede trabajar con su firma contable."
                            : ultima.motivo() != null ? "Motivo: " + ultima.motivo() : "Puede solicitar otra firma.",
                    1, null, "/admin/usuarios", "Ver"));
        }
    }

    @Autowired
    private NubeEspacioService nubeEspacio;

    /**
     * Nube de documentos, solo para administradores: espacio casi lleno o lleno
     * (para que borren o pidan más) y la respuesta de Aura a su solicitud.
     */
    private void agregarNube(Integer empresaId, List<NotificacionDto> notificaciones) {
        String rol = securityUtils.getRol();
        if (empresaId == null || rol == null
                || !(rol.equalsIgnoreCase("ADMIN") || rol.equalsIgnoreCase("SUPER_ADMIN"))) return;
        EstadoEspacio e = nubeEspacio.estado(empresaId);
        var s = e.solicitud();
        boolean pendiente = s != null && "PENDIENTE".equals(s.estado());
        if ("LLENO".equals(e.aviso()) || "95".equals(e.aviso())) {
            boolean lleno = "LLENO".equals(e.aviso());
            notificaciones.add(new NotificacionDto("NUBE_ESPACIO", lleno ? "danger" : "warn",
                    lleno ? "La nube de documentos está llena" : "La nube de documentos está al " + e.porcentaje() + " %",
                    pendiente ? "Tu solicitud de más espacio está en revisión."
                            : "Borra archivos y vacía la papelera, o solicita más espacio (tiene costo).",
                    1, null, "/documentos", pendiente ? "Ver" : "Liberar espacio"));
        }
        if (s != null && !pendiente && s.atendidoAt() != null
                && s.atendidoAt().isAfter(LocalDateTime.now().minusDays(7))) {
            boolean aprobada = "APROBADA".equals(s.estado());
            notificaciones.add(new NotificacionDto("NUBE_SOLICITUD", aprobada ? "info" : "warn",
                    aprobada ? "Tu nube ahora tiene " + s.cuotaSolicitadaMb() + " MB"
                            : "Aura rechazó la solicitud de más espacio",
                    aprobada ? "Aura aprobó tu solicitud de más espacio."
                            : s.observacion() != null ? "Motivo: " + s.observacion() : "Comunícate con Aura.",
                    1, null, "/documentos", "Ver"));
        }
    }

    /**
     * La firma ve durante 7 días qué solicitudes de activación electrónica de sus
     * gestionados respondió Aura (docs/PLAN_FIRMA_CONTABLE.md §10).
     */
    private void agregarActivacionesElectronicas(Integer firmaId, List<NotificacionDto> notificaciones) {
        for (SolicitudActivacionFila s : activacionElectronica.respondidasALaFirma(firmaId, 7)) {
            boolean atendida = SolicitudActivacionElectronicaEntity.ATENDIDA.equals(s.estado());
            notificaciones.add(new NotificacionDto("ACTIVACION_ELECTRONICA", atendida ? "info" : "warn",
                    atendida ? "Documentos electrónicos activos: " + s.clienteNombre()
                            : "Aura rechazó la activación de " + s.clienteNombre(),
                    atendida ? "Entre al cliente y complete en Mi perfil la resolución y los rangos de numeración."
                            : s.motivo() != null ? "Motivo: " + s.motivo() : "Revise la solicitud y vuelva a enviarla.",
                    1, null, "/firma/clientes", "Ver cliente"));
        }
    }

    /**
     * Solo quien ve la cartera: autorizaciones pendientes, facturas vencidas y por
     * vencer, acuerdos de pago incumplidos y cuotas por vencer, y promesas.
     */
    private void agregarCartera(Integer empresaId, List<NotificacionDto> notificaciones) {
        agregarAutorizacionesDescuento(empresaId, notificaciones);
        String rol = securityUtils.getRol();
        if (rol == null || !(rol.equalsIgnoreCase("ADMIN") || rol.equalsIgnoreCase("SUPER_ADMIN"))) return;
        try {
            int solicitudes = solicitudCreditoService.pendientes(empresaId);
            if (solicitudes > 0) {
                notificaciones.add(0, new NotificacionDto("SOLICITUDES_CREDITO", "danger",
                        solicitudes == 1 ? "1 autorización de crédito pendiente" : solicitudes + " autorizaciones de crédito pendientes",
                        "Un cajero está esperando para cerrar una venta que pasa el cupo del cliente.",
                        solicitudes, null, "/cartera", "Responder"));
            }
            promesaPagoService.evaluar(empresaId, null);
            // Cada bloque por su lado: si uno falla, los demás siguen avisando.
            try {
                agregarVencimientos(empresaId, notificaciones);
            } catch (Exception e) {
                log.warn("Campana: no se pudieron leer los vencimientos de cartera: {}", e.getMessage());
            }
            try {
                agregarAcuerdos(empresaId, notificaciones);
            } catch (Exception e) {
                log.warn("Campana: no se pudieron evaluar los acuerdos de pago: {}", e.getMessage());
            }
            var incumplidas = agendaCobroRepository.promesasIncumplidas(empresaId);
            if (!incumplidas.isEmpty()) {
                BigDecimal monto = incumplidas.stream()
                        .map(p -> p.getMontoPrometido().subtract(p.getMontoPagado()).max(BigDecimal.ZERO))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                notificaciones.add(new NotificacionDto("PROMESAS_INCUMPLIDAS", "warn",
                        incumplidas.size() == 1 ? "1 promesa de pago incumplida" : incumplidas.size() + " promesas de pago incumplidas",
                        "Los clientes no pagaron lo que prometieron y nadie los ha vuelto a contactar.",
                        incumplidas.size(), monto, "/cartera", "Cobrar ahora"));
            }
            var hoy = agendaCobroRepository.promesasHoy(empresaId);
            if (!hoy.isEmpty()) {
                BigDecimal monto = hoy.stream()
                        .map(p -> p.getMontoPrometido().subtract(p.getMontoPagado()).max(BigDecimal.ZERO))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                notificaciones.add(new NotificacionDto("PROMESAS_HOY", "info",
                        hoy.size() == 1 ? "1 cliente prometió pagar hoy" : hoy.size() + " clientes prometieron pagar hoy",
                        "Confirma el pago o recuérdales antes de que cierre el día.",
                        hoy.size(), monto, "/cartera", "Ver agenda"));
            }
        } catch (Exception e) {
            // La campana no se cae por cartera: el inventario sigue avisando.
        }
    }

    /**
     * Solicitudes de descuento que esperan aprobación remota (PLAN_PERMISOS P8). Solo
     * las ve quien puede autorizar; el servicio devuelve vacío a los demás.
     */
    private void agregarAutorizacionesDescuento(Integer empresaId, List<NotificacionDto> notificaciones) {
        try {
            Long usuario = securityUtils.getUsuarioId();
            if (usuario == null) return;
            int n = autorizacionService.pendientes(usuario.intValue(), empresaId).size();
            if (n > 0) {
                notificaciones.add(0, new NotificacionDto("AUTORIZACIONES_DESCUENTO", "danger",
                        n == 1 ? "1 descuento esperando autorización" : n + " descuentos esperando autorización",
                        "Un cajero o vendedor pasó su límite y espera su aprobación para terminar la venta.",
                        n, null, "/autorizaciones", "Responder"));
            }
        } catch (Exception e) {
            log.warn("Campana: no se pudieron leer las solicitudes de descuento: {}", e.getMessage());
        }
    }

    /** Facturas fuera de acuerdos: las vencidas (danger) y las que vencen en los próximos días (warn). */
    private void agregarVencimientos(Integer empresaId, List<NotificacionDto> notificaciones) {
        var r = agendaCobroRepository.resumenVencimientos(empresaId, DIAS_AVISO_VENCIMIENTO);
        int vencidas = entero(r.get("vencidas"));
        if (vencidas > 0) {
            int clientes = entero(r.get("clientes_vencidas"));
            notificaciones.add(new NotificacionDto("FACTURAS_VENCIDAS", "danger",
                    vencidas == 1 ? "1 factura vencida" : vencidas + " facturas vencidas",
                    (clientes == 1 ? "Un cliente tiene" : clientes + " clientes tienen")
                            + " saldo vencido sin pagar. Gestiona el cobro antes de que envejezca.",
                    vencidas, (BigDecimal) r.get("valor_vencidas"), "/cartera", "Ver vencidas"));
        }
        int porVencer = entero(r.get("por_vencer"));
        if (porVencer > 0) {
            int hoy = entero(r.get("vencen_hoy"));
            String mensaje = hoy > 0
                    ? (hoy == 1 ? "1 vence hoy" : hoy + " vencen hoy") + "; el resto en los próximos " + DIAS_AVISO_VENCIMIENTO + " días."
                    : "Vencen en los próximos " + DIAS_AVISO_VENCIMIENTO + " días: recuérdales a los clientes.";
            notificaciones.add(new NotificacionDto("FACTURAS_POR_VENCER", "warn",
                    porVencer == 1 ? "1 factura por vencer" : porVencer + " facturas por vencer",
                    mensaje, porVencer, (BigDecimal) r.get("valor_por_vencer"), "/cartera", "Ver agenda"));
        }
    }

    private void agregarAcuerdos(Integer empresaId, List<NotificacionDto> notificaciones) {
        acuerdoPagoService.evaluar(empresaId, null, null);
        var incumplidos = acuerdoPagoQueryRepository.resumenIncumplidos(empresaId);
        int n = entero(incumplidos.get("cantidad"));
        if (n > 0) {
            notificaciones.add(new NotificacionDto("ACUERDOS_INCUMPLIDOS", "danger",
                    n == 1 ? "1 acuerdo de pago incumplido" : n + " acuerdos de pago incumplidos",
                    "Tienen cuotas vencidas sin pagar, ya pasados los días de gracia.",
                    n, (BigDecimal) incumplidos.get("valor"), "/cartera", "Ver acuerdos"));
        }
        var cuotas = acuerdoPagoQueryRepository.resumenCuotasPorVencer(empresaId, DIAS_AVISO_VENCIMIENTO);
        int c = entero(cuotas.get("cantidad"));
        if (c > 0) {
            notificaciones.add(new NotificacionDto("CUOTAS_POR_VENCER", "warn",
                    c == 1 ? "1 cuota de acuerdo por vencer" : c + " cuotas de acuerdos por vencer",
                    "Vencen hoy o en los próximos " + DIAS_AVISO_VENCIMIENTO + " días, o están en días de gracia.",
                    c, (BigDecimal) cuotas.get("valor"), "/cartera", "Ver acuerdos"));
        }
    }

    private static int entero(Object v) {
        return v instanceof Number n ? n.intValue() : 0;
    }

    private BigDecimal sumarCosto(List<VencimientoLoteDto> lotes) {
        return lotes.stream().map(v -> v.getValorCosto() != null ? v.getValorCosto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
