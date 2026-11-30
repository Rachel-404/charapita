package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.caja;

@Repository
public interface cajaRepository extends JpaRepository<caja, Integer> {

}
