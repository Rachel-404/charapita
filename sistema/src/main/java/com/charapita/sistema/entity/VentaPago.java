package com.charapita.sistema.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "venta_pago")
public class VentaPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta_pago")
    private Integer idVentaPago;

    @ManyToOne
    @JoinColumn(name = "idventa", referencedColumnName = "idventa", nullable = false)
    private venta venta;

    @ManyToOne
    @JoinColumn(name = "idmetodo", referencedColumnName = "idmetodo", nullable = false)
    private metodopago metodopago;

    @Column(name = "monto", nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "codigo_operacion", length = 100)
    private String codigoOperacion;

    public VentaPago() {}

    public Integer getIdVentaPago() {
        return idVentaPago;
    }

    public void setIdVentaPago(Integer idVentaPago) {
        this.idVentaPago = idVentaPago;
    }

    public venta getVenta() {
        return venta;
    }

    public void setVenta(venta venta) {
        this.venta = venta;
    }

    public metodopago getMetodopago() {
        return metodopago;
    }

    public void setMetodopago(metodopago metodopago) {
        this.metodopago = metodopago;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getCodigoOperacion() {
        return codigoOperacion;
    }

    public void setCodigoOperacion(String codigoOperacion) {
        this.codigoOperacion = codigoOperacion;
    }
}
