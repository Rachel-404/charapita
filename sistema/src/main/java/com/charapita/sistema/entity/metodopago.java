package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "metodopago")
public class metodopago {
    @Id
    @Column(name = "idmetodo")
    private int idmetodo;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "estado")
    private boolean estado;
    public int getIdmetodo() {
        return idmetodo;
    }
    public void setIdmetodo(int idmetodo) {
        this.idmetodo = idmetodo;
    }
    public String getNombre() {
        return nombre;
    }
    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
    public boolean isEstado() {
        return estado;
    }
    public void setEstado(boolean estado) {
        this.estado = estado;
    }
    @Override
    public String toString() {
        return "metodopago [idmetodo=" + idmetodo + ", nombre=" + nombre + ", estado=" + estado + "]";
    }

}
