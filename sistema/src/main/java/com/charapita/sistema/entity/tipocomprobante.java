package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipocomprobante")
public class tipocomprobante {
    @Id
    @Column(name = "idtipo")
    private int idtipo;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "estado")
    private boolean estado;
    
    public int getIdtipo() {
        return idtipo;
    }
    public void setIdtipo(int idtipo) {
        this.idtipo = idtipo;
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
        return "tipocomprobante [idtipo=" + idtipo + ", nombre=" + nombre + ", estado=" + estado + "]";
    }
    
}
