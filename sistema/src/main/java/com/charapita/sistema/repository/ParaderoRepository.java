package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.Paradero;

@Repository
public interface ParaderoRepository extends JpaRepository<Paradero, Integer> {
}
