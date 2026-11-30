package com.charapita.sistema.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "historial_acceso")
public class historial_acceso {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idhistorial;

    @ManyToOne
    @JoinColumn(name = "idusuario", nullable = false)
    private usuario usuario;
    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDateTime fechaIngreso;
    @Column(name = "navegador", nullable = false)
    private String navegador;

    // Constructor automático para registrar rápido
    public historial_acceso() {}
    
    public historial_acceso(usuario usuario, String navegador) {
        this.usuario = usuario;
        this.fechaIngreso = LocalDateTime.now();
        this.navegador = navegador;
    }

    public Integer getIdhistorial() {
        return idhistorial;
    }

    public void setIdhistorial(Integer idhistorial) {
        this.idhistorial = idhistorial;
    }

    public usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(usuario usuario) {
        this.usuario = usuario;
    }

    public LocalDateTime getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDateTime fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public String getNavegador() {
        return navegador;
    }

    public void setNavegador(String navegador) {
        this.navegador = navegador;
    }

    @Override
    public String toString() {
        return "historial_acceso [idhistorial=" + idhistorial + ", usuario=" + usuario + ", fechaIngreso="
                + fechaIngreso + ", navegador=" + navegador + "]";
    }
    

}