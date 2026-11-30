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
@Table(name = "cliente")
public class cliente {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idcliente")
    private int idcliente;
    @Column(name = "razonsocial")
    private String razonsocial;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "apellido")
    private String apellido;
    @Column(name = "telefono")
    private String telefono;
    @Column(name = "correo")
    private String correo;
    @Column(name = "nro_documento")
    private String nroDocumento;
    @Column(name = "estado")
    private boolean estado;
    
    @ManyToOne
    @JoinColumn(name="idtipocliente", referencedColumnName="idtipocliente")
    private tipocliente tipocliente;

    public int getIdcliente() {
        return idcliente;
    }

    public void setIdcliente(int idcliente) {
        this.idcliente = idcliente;
    }

    public String getRazonsocial() {
        return razonsocial;
    }

    public void setRazonsocial(String razonsocial) {
        this.razonsocial = razonsocial;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getNro_documento() {
        return nroDocumento;
    }

    public void setNro_documento(String nro_documento) {
        this.nroDocumento = nro_documento;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    public tipocliente getTipocliente() {
        return tipocliente;
    }

    public void setTipocliente(tipocliente tipocliente) {
        this.tipocliente = tipocliente;
    }

    @Override
    public String toString() {
        return "cliente [idcliente=" + idcliente + ", razonsocial=" + razonsocial + ", nombre=" + nombre
                + ", nro_documento=" + nroDocumento + ", estado=" + estado + ", tipocliente=" + tipocliente + "]";
    }

    
}
