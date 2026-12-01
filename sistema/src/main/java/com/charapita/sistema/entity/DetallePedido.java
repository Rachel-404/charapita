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
    @Column(name = "iddetalle_pedido")
    private Integer iddetallePedido;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "idpedido", referencedColumnName = "idpedido", nullable = false)
    private Pedido pedido;

    @ManyToOne
    @JoinColumn(name = "idproducto", referencedColumnName = "idproducto", nullable = false)
    private producto producto;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "precio_u", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioU;

    @Column(name = "importe", nullable = false, precision = 10, scale = 2)
    private BigDecimal importe;

    public Integer getIddetallePedido() { return iddetallePedido; }
    public void setIddetallePedido(Integer iddetallePedido) { this.iddetallePedido = iddetallePedido; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public producto getProducto() { return producto; }
    public void setProducto(producto producto) { this.producto = producto; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioU() { return precioU; }
    public void setPrecioU(BigDecimal precioU) { this.precioU = precioU; }
    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal importe) { this.importe = importe; }
}
