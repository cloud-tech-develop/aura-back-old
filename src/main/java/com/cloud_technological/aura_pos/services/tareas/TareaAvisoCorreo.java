package com.cloud_technological.aura_pos.services.tareas;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.TareaDetalle;
import com.cloud_technological.aura_pos.entity.TerceroEntity;
import com.cloud_technological.aura_pos.entity.UsuarioEntity;
import com.cloud_technological.aura_pos.event.TareaAsignadaEvent;
import com.cloud_technological.aura_pos.repositories.tareas.TareaQueryRepository;
import com.cloud_technological.aura_pos.repositories.users.UsuarioJPARepository;
import com.cloud_technological.aura_pos.services.correo.CorreoService;
import com.cloud_technological.aura_pos.services.correo.CorreoUsuario;
import com.cloud_technological.aura_pos.services.correo.ResendClient;

import lombok.RequiredArgsConstructor;

/**
 * Correo al asignado cuando una tarea queda en sus manos (asignada, reasignada o
 * reabierta). Corre después del commit y en otro hilo: la pantalla no espera a
 * Resend y un fallo del correo nunca deshace la tarea (queda en el log y en
 * correo_envio). La campana sigue avisando aunque el correo no salga.
 */
@Component
@RequiredArgsConstructor
public class TareaAvisoCorreo {

    private static final Logger log = LoggerFactory.getLogger(TareaAvisoCorreo.class);
    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TareaQueryRepository query;
    private final UsuarioJPARepository usuarioRepo;
    private final CorreoService correos;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    /**
     * Envía el aviso; nunca lanza. Sin transacción propia: el tercero del usuario es
     * EAGER y enviarSistema guarda el registro del correo en la suya.
     */
    @Async("correoExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alAsignar(TareaAsignadaEvent e) {
        try {
            TareaDetalle t = query.detalle(e.tareaId(), e.empresaId(), LocalDate.now(ZONA));
            // Quien se la asigna (o se la reabre) a sí mismo no necesita correo.
            if (t == null || Objects.equals(t.getAsignadoA(), e.quienId())) return;
            UsuarioEntity asignado = usuarioRepo.findById(t.getAsignadoA().intValue()).orElse(null);
            if (asignado == null || !Boolean.TRUE.equals(asignado.getActivo())) return;
            String destino = CorreoUsuario.de(asignado);
            if (destino == null) {
                log.info("Tarea {}: el usuario {} no tiene correo; solo queda el aviso de la campana",
                        t.getId(), asignado.getId());
                return;
            }
            String quien = e.quienId() != null
                    ? usuarioRepo.findById(e.quienId().intValue()).map(TareaAvisoCorreo::nombre).orElse(null)
                    : null;
            if (quien == null) quien = t.getAsignadoPorNombre();

            boolean reabierta = TareaAsignadaEvent.REABIERTA.equals(e.motivo());
            String asunto = (reabierta ? "Tarea reabierta: " : "Nueva tarea: ") + t.getTitulo();
            ResendClient.Resultado r = correos.enviarSistema(e.empresaId(), CorreoService.TAREA, t.getId(), destino,
                    recortar(asunto, 150), mensaje(t, e, quien, nombre(asignado)), asunto, "Ver la tarea",
                    frontendUrl + "/tareas/mis-tareas?tareaId=" + t.getId(),
                    e.quienId() != null ? e.quienId().intValue() : null);
            if (!r.ok()) log.warn("Correo de la tarea {} no enviado: {}", t.getId(), r.error());
        } catch (Exception ex) {
            log.warn("Correo de la tarea {} falló: {}", e.tareaId(), ex.getMessage());
        }
    }

    /** Texto del correo (los saltos de línea los respeta la plantilla). */
    static String mensaje(TareaDetalle t, TareaAsignadaEvent e, String quien, String para) {
        StringBuilder m = new StringBuilder("Hola ").append(para).append(",\n\n");
        switch (e.motivo()) {
            case TareaAsignadaEvent.REABIERTA -> m.append(quien).append(" reabrió una tarea que tienes asignada:");
            case TareaAsignadaEvent.REASIGNADA -> m.append(quien).append(" te pasó una tarea:");
            default -> m.append(quien).append(" te asignó una tarea:");
        }
        m.append("\n\n").append(t.getTitulo()).append("\n\n");
        m.append("Prioridad: ").append(prioridad(t.getPrioridad())).append('\n');
        m.append("Fecha límite: ")
                .append(t.getFechaLimite() != null ? t.getFechaLimite().format(FECHA) : "sin fecha límite").append('\n');
        if (Boolean.TRUE.equals(t.getRequiereRevision())) {
            m.append("Al terminarla, ").append(t.getAsignadoPorNombre()).append(" la revisa.\n");
        }
        if (e.nota() != null && !e.nota().isBlank()) {
            m.append("\nPor qué se reabrió: ").append(e.nota().trim()).append('\n');
        }
        if (t.getDescripcion() != null && !t.getDescripcion().isBlank()) {
            m.append('\n').append(t.getDescripcion().trim()).append('\n');
        }
        m.append("\nÁbrela en Aura para empezarla; también la verás en la campana de notificaciones.");
        return m.toString();
    }

    private static String prioridad(String p) {
        if ("ALTA".equals(p)) return "alta";
        if ("BAJA".equals(p)) return "baja";
        return "normal";
    }

    /** Nombre visible del usuario: el de su tercero o, si no tiene, su usuario. */
    private static String nombre(UsuarioEntity u) {
        TerceroEntity t = u.getTercero();
        if (t != null) {
            String n = ((t.getNombres() == null ? "" : t.getNombres()) + " "
                    + (t.getApellidos() == null ? "" : t.getApellidos())).trim();
            if (!n.isEmpty()) return n;
            if (t.getRazonSocial() != null && !t.getRazonSocial().isBlank()) return t.getRazonSocial().trim();
        }
        return u.getUsername();
    }

    private static String recortar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
