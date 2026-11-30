package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ingresoproduccion")
public class ingresoproduccion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idingreso")
    private int idingreso;
    @Column(name = "dni_responsable")
    private String dni_responsable;
    @Column(name = "nombre_responsable")
    private String nombre_responsable;
    @Column(name = "detalle")
    private String detalle;
    
    public int getIdingreso() {
        return idingreso;
    }
    public void setIdingreso(int idingreso) {
        this.idingreso = idingreso;
    }
    public String getDni_responsable() {
        return dni_responsable;
    }
    public void setDni_responsable(String dni_responsable) {
        this.dni_responsable = dni_responsable;
    }
    public String getNombre_responsable() {
        return nombre_responsable;
    }
    public void setNombre_responsable(String nombre_responsable) {
        this.nombre_responsable = nombre_responsable;
    }
    public String getDetalle() {
        return detalle;
    }
    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
    @Override
    public String toString() {
        return "ingresoproduccion [idingreso=" + idingreso + ", dni_responsable=" + dni_responsable
                + ", nombre_responsable=" + nombre_responsable + ", detalle=" + detalle + "]";
    }
    
}
