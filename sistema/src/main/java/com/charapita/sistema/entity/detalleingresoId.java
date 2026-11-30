package com.charapita.sistema.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Embeddable;

@Embeddable
public class detalleingresoId implements Serializable {

    private Integer idingreso;
    private Integer idproducto;

    // Constructor vacío (Obligatorio para JPA)
    public detalleingresoId() {}

    public detalleingresoId(Integer idingreso, Integer idproducto) {
        this.idingreso = idingreso;
        this.idproducto = idproducto;
    }

    // Getters y Setters
    public Integer getIdingreso() { return idingreso; }
    public void setIdingreso(Integer idingreso) { this.idingreso = idingreso; }

    public Integer getIdproducto() { return idproducto; }
    public void setIdproducto(Integer idproducto) { this.idproducto = idproducto; }

    // Métodos EQUALS y HASHCODE (Obligatorios para que JPA compare las llaves correctamente)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        detalleingresoId that = (detalleingresoId) o;
        return Objects.equals(idingreso, that.idingreso) && Objects.equals(idproducto, that.idproducto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idingreso, idproducto);
    }
}