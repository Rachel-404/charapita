package com.charapita.sistema.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "producto")
public class producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idproducto")
    private int idproducto;
    @Column(name = "sku", length = 50, unique = true)
    private String sku;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "precio", precision = 10, scale = 2)
    private BigDecimal precio;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "estado")
    private boolean estado;

    @ManyToOne
    @JoinColumn(name="idcategoria", referencedColumnName="idcategoria")
    private categoria categoria;

    @ManyToOne
    @JoinColumn(name="idpresentacion", referencedColumnName="idpresentacion")
    private presentacion presentacion;

    public int getIdproducto() {
        return idproducto;
    }

    public void setIdproducto(int idproducto) {
        this.idproducto = idproducto;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(categoria categoria) {
        this.categoria = categoria;
    }

    public presentacion getPresentacion() {
        return presentacion;
    }

    public void setPresentacion(presentacion presentacion) {
        this.presentacion = presentacion;
    }

    @Override
    public String toString() {
        return "producto [idproducto=" + idproducto + ", nombre=" + nombre + ", precio=" + precio + ", descripcion="
                + descripcion + ", estado=" + estado + ", categoria=" + categoria + ", presentacion=" + presentacion
                + "]";
    }
    
    
}
