package com.cloud_technological.aura_pos.event;

/**
 * Una tarea quedó en manos de alguien que debe enterarse: se la asignaron, se la
 * reasignaron o se la reabrieron. Se publica dentro de la transacción y el correo
 * sale después del commit (TareaCorreoListener).
 *
 * @param tareaId   la tarea
 * @param empresaId su empresa
 * @param quienId   el usuario que hizo el cambio (si es el mismo asignado, no se avisa)
 * @param motivo    ASIGNADA, REASIGNADA o REABIERTA
 * @param nota      motivo escrito al reabrirla; null en los demás casos
 */
public record TareaAsignadaEvent(Long tareaId, Integer empresaId, Long quienId, String motivo, String nota) {

    public static final String ASIGNADA = "ASIGNADA";
    public static final String REASIGNADA = "REASIGNADA";
    public static final String REABIERTA = "REABIERTA";
}
