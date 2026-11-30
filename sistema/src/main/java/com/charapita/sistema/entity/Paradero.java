package com.charapita.sistema.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "paradero")
public class Paradero {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idparadero")
    private Integer idparadero;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "telefono", length = 30)
    private String telefono;

    @Column(name = "direccion", length = 255)
    private String direccion;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "paradero_region",
        joinColumns = @JoinColumn(name = "idparadero"),
        inverseJoinColumns = @JoinColumn(name = "idregion")
    )
    private List<Region> regionesCobertura = new ArrayList<>();

    public Integer getIdparadero() { return idparadero; }
    public void setIdparadero(Integer idparadero) { this.idparadero = idparadero; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public List<Region> getRegionesCobertura() { return regionesCobertura; }
    public void setRegionesCobertura(List<Region> regionesCobertura) { this.regionesCobertura = regionesCobertura; }
}
