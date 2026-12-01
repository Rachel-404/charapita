package com.charapita.sistema.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.merma;

@Repository
public interface mermaRepository extends JpaRepository<merma, Integer> {

    List<merma> findByProductoIdproductoOrderByFechahoraDesc(Integer idproducto);

    List<merma> findTop10ByOrderByFechahoraDesc();

    @Query("SELECT m FROM merma m WHERE (:desde IS NULL OR m.fechahora >= :desde) AND (:hasta IS NULL OR m.fechahora <= :hasta)")
    List<merma> buscarPorRangoFecha(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
