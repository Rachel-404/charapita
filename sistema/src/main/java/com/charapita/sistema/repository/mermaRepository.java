package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.merma;

@Repository
public interface mermaRepository extends JpaRepository<merma, Integer> {

}
