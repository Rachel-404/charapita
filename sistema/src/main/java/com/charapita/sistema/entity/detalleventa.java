package com.charapita.sistema.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "detalleventa")
public class detalleventa {

    @EmbeddedId
    private detalleventaId id = new detalleventaId();

    // RELACIÓN 1: Con la tabla producto
    @ManyToOne
    @MapsId("idproducto") // Vincula con el atributo 'idproducto' de detalleventaId
    @JoinColumn(name = "idproducto")
    private producto producto;

    // RELACIÓN 2: Con la tabla venta
    @ManyToOne
    @MapsId("idventa") // Vincula con el atributo 'idventa' de detalleventaId
    @JoinColumn(name = "idventa")
    private venta venta;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    // Usamos BigDecimal para datos monetarios (DECIMAL en SQL)
    @Column(name = "precio_u", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioU;

    @Column(name = "importe", nullable = false, precision = 10, scale = 2)
    private BigDecimal importe;


    // --- CONSTRUCTOR ---
    public detalleventa() {}

    // --- GETTERS Y SETTERS ---

    public detalleventaId getId() {
        return id;
    }


    public void setId(detalleventaId id) {
        this.id = id;
    }


    public producto getProducto() {
        return producto;
    }


    public void setProducto(producto producto) {
        this.producto = producto;
    }


    public venta getVenta() {
        return venta;
    }


    public void setVenta(venta venta) {
        this.venta = venta;
    }


    public Integer getCantidad() {
        return cantidad;
    }


    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }


    public BigDecimal getPrecioU() {
        return precioU;
    }


    public void setPrecioU(BigDecimal precioU) {
        this.precioU = precioU;
    }


    public BigDecimal getImporte() {
        return importe;
    }


    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    @Override
    public String toString() {
        return "detalleventa [id=" + id + ", producto=" + producto + ", venta=" + venta + ", cantidad=" + cantidad
                + ", precioU=" + precioU + ", importe=" + importe + "]";
    }

    
    
}