package com.charapita.sistema.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Propiedades fiscales de la empresa emisora utilizadas en comprobantes impresos, PDF y XML UBL 2.1.
 */
@Component
public class EmpresaProperties {

    @Value("${app.empresa.ruc:20601234565}")
    private String ruc;

    @Value("${app.empresa.razon-social:CARNES Y AHUMADOS CHARAPITA S.A.C.}")
    private String razonSocial;

    @Value("${app.empresa.nombre-comercial:CHARAPITA S.A.C.}")
    private String nombreComercial;

    @Value("${app.empresa.direccion:JR. TAHUANTINSUYO 500}")
    private String direccion;

    @Value("${app.empresa.ubigeo:220901}")
    private String ubigeo;

    @Value("${app.empresa.distrito:TARAPOTO}")
    private String distrito;

    @Value("${app.empresa.provincia:SAN MARTIN}")
    private String provincia;

    @Value("${app.empresa.departamento:SAN MARTIN}")
    private String departamento;

    @Value("${app.empresa.pais:PE}")
    private String pais;

    @Value("${app.empresa.telefono:042-521234}")
    private String telefono;

    @Value("${app.empresa.correo:ventas@charapita.pe}")
    private String correo;

    public String getRuc() {
        return ruc;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getNombreComercial() {
        return nombreComercial;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getUbigeo() {
        return ubigeo;
    }

    public String getDistrito() {
        return distrito;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getDepartamento() {
        return departamento;
    }

    public String getPais() {
        return pais;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCorreo() {
        return correo;
    }

    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("ruc", ruc);
        map.put("razonSocial", razonSocial);
        map.put("nombreComercial", nombreComercial);
        map.put("direccion", direccion);
        map.put("ubigeo", ubigeo);
        map.put("distrito", distrito);
        map.put("provincia", provincia);
        map.put("departamento", departamento);
        map.put("pais", pais);
        map.put("telefono", telefono);
        map.put("correo", correo);
        return map;
    }
}
