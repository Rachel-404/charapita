package com.charapita.sistema.entity;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "detalle_pedido")
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "iddetalle")
    private Integer iddetallePedido;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "idpedido", referencedColumnName = "idpedido", nullable = true)
    private Pedido pedido;

    @ManyToOne
    @JoinColumn(name = "idproducto", referencedColumnName = "idproducto", nullable = true)
    private producto producto;

    @Column(name = "cantidad")
    private Integer cantidad;

    @Column(name = "precio_u", precision = 38, scale = 2)
    private BigDecimal precioU;

    @Column(name = "importe", precision = 38, scale = 2)
    private BigDecimal importe;

    @Column(name = "precio_unitario", precision = 38, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "subtotal", precision = 38, scale = 2)
    private BigDecimal subtotal;

    public Integer getIddetallePedido() { return iddetallePedido; }
    public void setIddetallePedido(Integer iddetallePedido) { this.iddetallePedido = iddetallePedido; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public producto getProducto() { return producto; }
    public void setProducto(producto producto) { this.producto = producto; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioU() { return precioU != null ? precioU : precioUnitario; }
    public void setPrecioU(BigDecimal precioU) {
        this.precioU = precioU;
        this.precioUnitario = precioU;
    }
    public BigDecimal getImporte() { return importe != null ? importe : subtotal; }
    public void setImporte(BigDecimal importe) {
        this.importe = importe;
        this.subtotal = importe;
    }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
