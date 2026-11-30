package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.tipocliente;

@Repository
public interface tipoclienteRepository extends JpaRepository<tipocliente, Integer> {

}
