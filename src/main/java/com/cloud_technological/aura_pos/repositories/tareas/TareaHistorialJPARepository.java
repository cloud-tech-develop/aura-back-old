package com.cloud_technological.aura_pos.repositories.tareas;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cloud_technological.aura_pos.entity.tareas.TareaHistorialEntity;

/** Solo findById/save/delete: las consultas van en {@link TareaQueryRepository}. */
@Repository
public interface TareaHistorialJPARepository extends JpaRepository<TareaHistorialEntity, Long> {
}
