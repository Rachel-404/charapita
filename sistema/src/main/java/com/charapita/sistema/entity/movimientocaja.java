package com.charapita.sistema.entity;

import java.math.BigDecimal;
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
@Table(name = "movimientocaja")
public class movimientocaja {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idmovimiento")
    private int idmovimiento;
    @Column(name = "fh_apertura")
    private LocalDateTime fh_apertura;
    @Column(name = "montoinicial")
    private BigDecimal montoinicial;
    @Column(name = "fh_cierre")
    private LocalDateTime fh_cierre;
    @Column(name = "montofinal")
    private BigDecimal montofinal;
    @Column(name = "diferencia")
    private BigDecimal diferencia;
    @Column(name = "monto_teorico", precision = 10, scale = 2)
    private BigDecimal montoTeorico;

    @ManyToOne
    @JoinColumn(name="idcaja", referencedColumnName="idcaja")
    private caja caja;

    @ManyToOne
    @JoinColumn(name="idusuario", referencedColumnName="idusuario")
    private usuario usuario;

    public int getIdmovimiento() {
        return idmovimiento;
    }

    public void setIdmovimiento(int idmovimiento) {
        this.idmovimiento = idmovimiento;
    }

    public LocalDateTime getFh_apertura() {
        return fh_apertura;
    }

    public void setFh_apertura(LocalDateTime fh_apertura) {
        this.fh_apertura = fh_apertura;
    }

    public BigDecimal getMontoinicial() {
        return montoinicial;
    }

    public void setMontoinicial(BigDecimal montoinicial) {
        this.montoinicial = montoinicial;
    }

    public LocalDateTime getFh_cierre() {
        return fh_cierre;
    }

    public void setFh_cierre(LocalDateTime fh_cierre) {
        this.fh_cierre = fh_cierre;
    }

    public BigDecimal getMontofinal() {
        return montofinal;
    }

    public void setMontofinal(BigDecimal montofinal) {
        this.montofinal = montofinal;
    }

    public BigDecimal getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(BigDecimal diferencia) {
        this.diferencia = diferencia;
    }

    public BigDecimal getMontoTeorico() {
        return montoTeorico;
    }

    public void setMontoTeorico(BigDecimal montoTeorico) {
        this.montoTeorico = montoTeorico;
    }

    public caja getCaja() {
        return caja;
    }

    public void setCaja(caja caja) {
        this.caja = caja;
    }

    public usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(usuario usuario) {
        this.usuario = usuario;
    }

    @Override
    public String toString() {
        return "movimientocaja [idmovimiento=" + idmovimiento + ", fh_apertura=" + fh_apertura + ", montoinicial="
                + montoinicial + ", fh_cierre=" + fh_cierre + ", montofinal=" + montofinal + ", diferencia="
                + diferencia + ", caja=" + caja + ", usuario=" + usuario + "]";
    }
    
    
}
