package com.charapita.sistema.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "venta")
public class venta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idventa")
    private int idventa;
    @Column(name = "nro_pedido", unique = true, length = 50)
    private String nro_pedido;
    @Column(name="direccion")
    private String direccion;
    @Column(name="fecha")
    private String fecha;
    @Column(name="estado")
    private boolean estado;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_venta", nullable = false)
    private EstadoVenta estadoVenta = EstadoVenta.EN_PROCESO;
    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @ManyToOne
    @JoinColumn(name = "id_descuento", referencedColumnName = "iddescuento")
    private Descuento descuento;

    @Column(name = "monto_descuento", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoDescuento = BigDecimal.ZERO;

    @Column(name = "total_neto", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalNeto = BigDecimal.ZERO;
    
    @ManyToOne
    @JoinColumn(name="idcliente", referencedColumnName="idcliente")
    private cliente cliente;

    @ManyToOne
    @JoinColumn(name="idusuario", referencedColumnName="idusuario")
    private usuario usuario;

    @ManyToOne
    @JoinColumn(name="idtipocomprob", referencedColumnName="idtipo")
    private tipocomprobante tipocomprobante;

    @ManyToOne
    @JoinColumn(name="idmetodo", referencedColumnName="idmetodo")
    private metodopago metodopago;

    public int getIdventa() {
        return idventa;
    }

    public void setIdventa(int idventa) {
        this.idventa = idventa;
    }

    public String getNro_pedido() {
        return nro_pedido;
    }

    public void setNro_pedido(String nro_pedido) {
        this.nro_pedido = nro_pedido;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public EstadoVenta getEstadoVenta() {
        return estadoVenta;
    }

    public void setEstadoVenta(EstadoVenta estadoVenta) {
        this.estadoVenta = estadoVenta;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public Descuento getDescuento() {
        return descuento;
    }

    public void setDescuento(Descuento descuento) {
        this.descuento = descuento;
    }

    public BigDecimal getMontoDescuento() {
        return montoDescuento;
    }

    public void setMontoDescuento(BigDecimal montoDescuento) {
        this.montoDescuento = montoDescuento;
    }

    public BigDecimal getTotalNeto() {
        return totalNeto;
    }

    public void setTotalNeto(BigDecimal totalNeto) {
        this.totalNeto = totalNeto;
    }

    public cliente getCliente() {
        return cliente;
    }

    public void setCliente(cliente cliente) {
        this.cliente = cliente;
    }

    public usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(usuario usuario) {
        this.usuario = usuario;
    }

    public tipocomprobante getTipocomprobante() {
        return tipocomprobante;
    }

    public void setTipocomprobante(tipocomprobante tipocomprobante) {
        this.tipocomprobante = tipocomprobante;
    }

    public metodopago getMetodopago() {
        return metodopago;
    }

    public void setMetodopago(metodopago metodopago) {
        this.metodopago = metodopago;
    }

    @Override
    public String toString() {
        return "venta [idventa=" + idventa + ", nro_pedido=" + nro_pedido + ", direccion=" + direccion + ", fecha="
                + fecha + ", estado=" + estado + ", cliente=" + cliente + ", usuario=" + usuario + ", tipocomprobante="
                + tipocomprobante + ", metodopago=" + metodopago + "]";
    }

    
}
