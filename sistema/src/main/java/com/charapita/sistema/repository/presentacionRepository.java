package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.presentacion;

@Repository
public interface presentacionRepository extends JpaRepository<presentacion, Integer> {

    boolean existsByDescripcionIgnoreCase(String descripcion);

    boolean existsByDescripcionIgnoreCaseAndIdpresentacionNot(String descripcion, int idpresentacion);
}
