package com.charapita.sistema.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "vw_catalogo_productos")
public class vwcatalogoproductos {
    @Id
    @Column(name = "idproducto")
    private Integer idproducto;
    @Column(name = "sku")
    private String sku;
    @Column(name = "producto")
    private String producto;
    @Column(name = "precio")
    private BigDecimal precio;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "categoria")
    private String categoria;
    @Column(name = "presentacion")
    private String presentacion;
    @Column(name = "stockactual")
    private Integer stockactual;
    @Column(name = "stockminimo")
    private Integer stockminimo;
    @Column(name = "estado")
    private Boolean estado;

    public vwcatalogoproductos() {
    }

    public Integer getIdproducto() {
        return idproducto;
    }

    public String getSku() {
        return sku;
    }

    public String getProducto() {
        return producto;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getPresentacion() {
        return presentacion;
    }

    public Integer getStockactual() {
        return stockactual;
    }

    public Integer getStockminimo() {
        return stockminimo;
    }

    public Boolean getEstado() {
        return estado;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
