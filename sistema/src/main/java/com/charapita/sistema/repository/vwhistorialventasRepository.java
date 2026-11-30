package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.vwhistorialventas;

@Repository
public interface vwhistorialventasRepository extends JpaRepository<vwhistorialventas, Integer>{

}
