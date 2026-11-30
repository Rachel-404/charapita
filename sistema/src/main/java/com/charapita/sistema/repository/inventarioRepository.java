package com.charapita.sistema.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.charapita.sistema.entity.inventario;

import jakarta.transaction.Transactional;

@Repository
public interface inventarioRepository extends JpaRepository<inventario, Integer> {

    Optional<inventario> findByProductoIdproducto(Integer idproducto);

    @Modifying
    @Transactional
    @Query("UPDATE inventario i SET i.stockactual = i.stockactual - :cant WHERE i.producto.idproducto = :idProd AND i.stockactual >= :cant")
    int descontarStockAtomico(@Param("idProd") Integer idProd, @Param("cant") Integer cant);

    @Modifying
    @Transactional
    @Query("UPDATE inventario i SET i.stockactual = i.stockactual + :cant WHERE i.producto.idproducto = :idProd")
    int reponerStockAtomico(@Param("idProd") Integer idProd, @Param("cant") Integer cant);
}
