package com.charapita.sistema.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.rol;

@Repository
public interface rolRepository extends JpaRepository<rol, Integer> {
    Optional<rol> findByNombreIgnoreCase(String nombre);
}
