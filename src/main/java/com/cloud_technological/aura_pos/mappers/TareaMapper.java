package com.cloud_technological.aura_pos.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.cloud_technological.aura_pos.dto.tareas.TareaDtos.GuardarTarea;
import com.cloud_technological.aura_pos.entity.tareas.TareaEntity;

/**
 * Tareas: formulario → entidad. Las salidas se leen con el QueryRepository.
 */
@Mapper(componentModel = "spring")
public interface TareaMapper {

    /**
     * Datos editables del formulario. Prioridad y asignado los pone el servicio ya
     * validados (la reasignación queda en el historial); estado y fechas los maneja él.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "empresaId", ignore = true)
    @Mapping(target = "sucursalId", ignore = true)
    @Mapping(target = "prioridad", ignore = true)
    @Mapping(target = "estado", ignore = true)
    @Mapping(target = "asignadoA", ignore = true)
    @Mapping(target = "asignadoPor", ignore = true)
    @Mapping(target = "iniciadaAt", ignore = true)
    @Mapping(target = "entregadaAt", ignore = true)
    @Mapping(target = "cerradaAt", ignore = true)
    @Mapping(target = "vistaAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "requiereRevision", expression = "java(Boolean.TRUE.equals(dto.getRequiereRevision()))")
    void copiar(GuardarTarea dto, @MappingTarget TareaEntity tarea);
}
