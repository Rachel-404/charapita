package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "presentacion")
public class presentacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idpresentacion")
    private int idpresentacion;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "estado")
    private boolean estado;

    
    public int getIdpresentacion() {
        return idpresentacion;
    }
    public void setIdpresentacion(int idpresentacion) {
        this.idpresentacion = idpresentacion;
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
    @Override
    public String toString() {
        return "presentacion [idpresentacion=" + idpresentacion + ", descripcion=" + descripcion + ", estado=" + estado
                + "]";
    }
        
}
