package com.charapita.sistema.entity;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "vw_alertas_stock")
public class vwalertasstock {
    @Id
    @Column(name = "idproducto")
    private Integer idproducto;
    @Column(name = "producto")
    private String producto;
    @Column(name = "stockactual")
    private Integer stockactual;
    @Column(name = "stockminimo")
    private Integer stockminimo;

    public vwalertasstock() {
    }

    public Integer getIdproducto() {
        return idproducto;
    }

    public String getProducto() {
        return producto;
    }

    public Integer getStockactual() {
        return stockactual;
    }

    public Integer getStockminimo() {
        return stockminimo;
    }
}
