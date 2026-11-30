package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.categoria;

@Repository
public interface categoriaRepository extends JpaRepository<categoria, Integer> {

}