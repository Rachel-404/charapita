package com.charapita.sistema.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.Region;

@Repository
public interface RegionRepository extends JpaRepository<Region, Integer> {
}
