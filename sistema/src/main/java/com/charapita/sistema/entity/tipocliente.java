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
    @Override
    public String toString() {
        return "tipocliente [idtipocliente=" + idtipocliente + ", nombre=" + nombre + "]";
    }
    
}
