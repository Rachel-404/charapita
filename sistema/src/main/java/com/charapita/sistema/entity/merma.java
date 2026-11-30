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
@Table(name = "merma")
public class merma {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idmerma")
    private int idmerma;
    @Column(name = "fechahora")
    private LocalDateTime fechahora;
    @Column(name = "cantidad")
    private Integer cantidad;

    @ManyToOne
    @JoinColumn(name="idmotivo", referencedColumnName="idmotivo")
    private motivomerma motivomerma;

    @ManyToOne
    @JoinColumn(name="idproducto", referencedColumnName="idproducto")
    private producto producto;

    public int getIdmerma() {
        return idmerma;
    }

    public void setIdmerma(int idmerma) {
        this.idmerma = idmerma;
    }

    public LocalDateTime getFechahora() {
        return fechahora;
    }

    public void setFechahora(LocalDateTime fechahora) {
        this.fechahora = fechahora;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public producto getProducto() {
        return producto;
    }

    public void setProducto(producto producto) {
        this.producto = producto;
    }

    public motivomerma getMotivomerma() {
        return motivomerma;
    }

    public void setMotivomerma(motivomerma motivomerma) {
        this.motivomerma = motivomerma;
    }

    @Override
    public String toString() {
        return "merma [idmerma=" + idmerma + ", fechahora=" + fechahora + ", cantidad=" + cantidad + ", producto="
                + producto + ", motivomerma=" + motivomerma + "]";
    }
    
}
