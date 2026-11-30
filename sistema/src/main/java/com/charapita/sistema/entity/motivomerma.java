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
    @Override
    public String toString() {
        return "motivomerma [idmotivo=" + idmotivo + ", descripcion=" + descripcion + "]";
    }
    
}
