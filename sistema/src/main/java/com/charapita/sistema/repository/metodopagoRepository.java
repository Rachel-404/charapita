package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.metodopago;

@Repository
public interface metodopagoRepository extends JpaRepository<metodopago, Integer> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdmetodoNot(String nombre, int idmetodo);

    @Query("SELECT COALESCE(MAX(m.idmetodo), 0) FROM metodopago m")
    int obtenerMaxId();
}
