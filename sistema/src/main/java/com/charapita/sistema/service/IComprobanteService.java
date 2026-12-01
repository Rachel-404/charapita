package com.charapita.sistema.service;

import java.util.List;

import com.charapita.sistema.entity.ComprobanteElectronico;
import com.charapita.sistema.entity.TipoComprobanteDoc;

public interface IComprobanteService {
    ComprobanteElectronico emitir(Integer idVenta, TipoComprobanteDoc tipo, String documentoReceptor, String razonSocialReceptor);

    List<ComprobanteElectronico> buscarPorVenta(Integer idVenta);

    ComprobanteElectronico buscarPorId(Integer idComprobante);

    byte[] generarXmlUbl(Integer idComprobante);

    byte[] generarPdfA4(Integer idComprobante);

    void enviarPorCorreo(Integer idComprobante, String correoDestino);
}
