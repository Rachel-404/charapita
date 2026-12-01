package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.motivomerma;

@Repository
public interface motivomermaRepository extends JpaRepository<motivomerma, Integer> {

    boolean existsByDescripcionIgnoreCase(String descripcion);

    boolean existsByDescripcionIgnoreCaseAndIdmotivoNot(String descripcion, int idmotivo);
}
