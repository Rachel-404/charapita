package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "motivomerma")
public class motivomerma {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idmotivo")
    private int idmotivo;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "estado")
    private boolean estado = true;
    public int getIdmotivo() {
        return idmotivo;
    }
    public void setIdmotivo(int idmotivo) {
        this.idmotivo = idmotivo;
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
        return "motivomerma [idmotivo=" + idmotivo + ", descripcion=" + descripcion + "]";
    }
    
}
