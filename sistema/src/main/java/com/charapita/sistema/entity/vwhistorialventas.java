package com.charapita.sistema.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "vw_historial_ventas")
public class vwhistorialventas {
    @Id
    @Column(name = "idventa")
    private Integer idVenta;
    
    @Column(name = "fecha")
    private LocalDateTime fecha;
    
    @Column(name = "nro_pedido")
    private String nroPedido; 
    
    @Column(name = "cliente")
    private String cliente;
    
    @Column(name = "documento_cliente")
    private String documentoCliente;
    
    @Column(name = "cajero")
    private String cajero;
    
    @Column(name = "tipo_comprobante")
    private String tipoComprobante;
    
    @Column(name = "metodo_pago")
    private String metodoPago;
    
    @Column(name = "total_venta")
    private BigDecimal totalVenta;

    public vwhistorialventas() {}

    public Integer getIdVenta() {
        return idVenta;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getNroPedido() {
        return nroPedido;
    }

    public String getCliente() {
        return cliente;
    }

    public String getDocumentoCliente() {
        return documentoCliente;
    }

    public String getCajero() {
        return cajero;
    }

    public String getTipoComprobante() {
        return tipoComprobante;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public BigDecimal getTotalVenta() {
        return totalVenta;
    }
    
    
}
