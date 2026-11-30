package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "direccion_cliente")
public class DireccionCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "iddireccion")
    private Integer iddireccion;

    @ManyToOne
    @JoinColumn(name = "idcliente", referencedColumnName = "idcliente", nullable = false)
    private cliente cliente;

    @ManyToOne
    @JoinColumn(name = "idregion", referencedColumnName = "idregion", nullable = false)
    private Region region;

    @Column(name = "direccion_detallada", nullable = false, length = 255)
    private String direccionDetallada;

    public Integer getIddireccion() { return iddireccion; }
    public void setIddireccion(Integer iddireccion) { this.iddireccion = iddireccion; }
    public cliente getCliente() { return cliente; }
    public void setCliente(cliente cliente) { this.cliente = cliente; }
    public Region getRegion() { return region; }
    public void setRegion(Region region) { this.region = region; }
    public String getDireccionDetallada() { return direccionDetallada; }
    public void setDireccionDetallada(String direccionDetallada) { this.direccionDetallada = direccionDetallada; }
}
