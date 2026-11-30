package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.metodopago;

@Repository
public interface metodopagoRepository extends JpaRepository<metodopago, Integer> {

}
