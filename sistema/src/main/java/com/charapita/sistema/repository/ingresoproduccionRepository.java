package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.ingresoproduccion;

@Repository
public interface ingresoproduccionRepository extends JpaRepository<ingresoproduccion, Integer> {

}
