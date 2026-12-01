package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipocliente")
public class tipocliente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idtipocliente")
    private int idtipocliente;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "estado")
    private boolean estado = true;
    public int getIdtipocliente() {
        return idtipocliente;
    }
    public void setIdtipocliente(int idtipocliente) {
        this.idtipocliente = idtipocliente;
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
        return "tipocliente [idtipocliente=" + idtipocliente + ", nombre=" + nombre + "]";
    }
    
}
