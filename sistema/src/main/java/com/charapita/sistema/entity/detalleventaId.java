package com.charapita.sistema.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Embeddable;

@Embeddable
public class detalleventaId implements Serializable {

    private Integer idproducto;
    private Integer idventa;

    // Constructor vacío obligatorio
    public detalleventaId() {}

    public detalleventaId(Integer idproducto, Integer idventa) {
        this.idproducto = idproducto;
        this.idventa = idventa;
    }

    // Getters y Setters
    public Integer getIdproducto() { return idproducto; }
    public void setIdproducto(Integer idproducto) { this.idproducto = idproducto; }

    public Integer getIdventa() { return idventa; }
    public void setIdventa(Integer idventa) { this.idventa = idventa; }

    // Métodos EQUALS y HASHCODE obligatorios para JPA
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        detalleventaId that = (detalleventaId) o;
        return Objects.equals(idproducto, that.idproducto) && Objects.equals(idventa, that.idventa);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idproducto, idventa);
    }
}