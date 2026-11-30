package com.charapita.sistema.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "detalleingreso")
public class detalleingreso {

    @EmbeddedId
    private detalleingresoId id = new detalleingresoId();

    // RELACIÓN 1: Con la tabla ingresoproduccion
    @ManyToOne
    @MapsId("idingreso") // Vincula con el atributo 'idingreso' de detalleingresoId
    @JoinColumn(name = "idingreso")
    private ingresoproduccion ingresoproduccion;

    // RELACIÓN 2: Con la tabla producto
    @ManyToOne
    @MapsId("idproducto") // Vincula con el atributo 'idproducto' de detalleingresoId
    @JoinColumn(name = "idproducto")
    private producto producto;

    @Column(name = "nro_lote", nullable = false, length = 20)
    private String nroLote;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "fecha_vencimiento", nullable = false, length = 8)
    private String fechaVencimiento;

    // --- CONSTRUCTORES ---
    public detalleingreso() {
    }

    // --- GETTERS Y SETTERS ---
    public detalleingresoId getId() {
        return id;
    }

    public void setId(detalleingresoId id) {
        this.id = id;
    }

    public ingresoproduccion getIngresoproduccion() {
        return ingresoproduccion;
    }

    public void setIngresoproduccion(ingresoproduccion ingresoproduccion) {
        this.ingresoproduccion = ingresoproduccion;
    }

    public producto getProducto() {
        return producto;
    }

    public void setProducto(producto producto) {
        this.producto = producto;
    }

    public String getNroLote() {
        return nroLote;
    }

    public void setNroLote(String nroLote) {
        this.nroLote = nroLote;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(String fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

}