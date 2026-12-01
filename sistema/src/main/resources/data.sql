-- ============================================================================
-- Datos Semilla Idempotentes - Sistema de Ventas Charapita S.A.C. (MySQL)
-- ============================================================================

INSERT IGNORE INTO rol (idrol, nombre, estado) VALUES
    (1, 'ADMINISTRADOR', 1),
    (2, 'SUPERVISOR',    1),
    (3, 'CAJERO',        1),
    (4, 'VENDEDOR',      1),
    (5, 'ALMACENERO',    1),
    (6, 'CONTADOR',      1);

INSERT IGNORE INTO metodopago (idmetodo, nombre, estado) VALUES
    (1, 'Efectivo',      1),
    (2, 'Transferencia', 1),
    (3, 'Yape',          1),
    (4, 'Plin',          1);

INSERT IGNORE INTO tipocomprobante (idtipo, nombre, estado) VALUES
    (1, 'Boleta',  1),
    (2, 'Factura', 1);

INSERT IGNORE INTO caja (idcaja, nombre, estado) VALUES
    (1, 'Caja Principal 01',  1),
    (2, 'Caja Secundaria 02', 1),
    (3, 'Caja Delivery',      1);

INSERT IGNORE INTO tipocliente (idtipocliente, nombre, estado) VALUES
    (1, 'Persona Natural',  1),
    (2, 'Persona Jurídica', 1);

INSERT IGNORE INTO categoria (idcategoria, nombre, descripcion, estado) VALUES
    (1, 'Ahumados',      'Carnes ahumadas tradicionales',     1),
    (2, 'Embutidos',     'Chorizos y embutidos artesanales',  1),
    (3, 'Carnes Frescas','Cortes seleccionados',              1);

INSERT IGNORE INTO presentacion (idpresentacion, descripcion, estado) VALUES
    (1, 'Kilogramo (Kg)', 1),
    (2, 'Paquete 500g',   1),
    (3, 'Unidad',         1);

INSERT IGNORE INTO motivomerma (idmotivo, descripcion, estado) VALUES
    (1, 'Vencimiento',           1),
    (2, 'Daño en Almacén',       1),
    (3, 'Merma de Corte',        1),
    (4, 'Devolución Defectuosa', 1);

INSERT IGNORE INTO descuento (iddescuento, nombre, porcentaje, estado) VALUES
    (1, 'Cliente Frecuente 5%', 5.00,  1),
    (2, 'Mayorista 10%',        10.00, 1);

INSERT IGNORE INTO region (idregion, nombre) VALUES
    (1, 'San Martín'),
    (2, 'Loreto'),
    (3, 'Ucayali'),
    (4, 'Lima');

INSERT IGNORE INTO paradero (idparadero, nombre, telefono, direccion) VALUES
    (1, 'Terminal Terrestre Tarapoto', '042-521100', 'Av. Salaverry 1200'),
    (2, 'Agencia Morales',             '042-523300', 'Jr. Perú 450');

INSERT IGNORE INTO paradero_region (idparadero, idregion) VALUES
    (1, 1),
    (1, 2),
    (1, 3),
    (2, 1),
    (2, 4);

INSERT IGNORE INTO producto (idproducto, sku, nombre, precio, descripcion, estado, idcategoria, idpresentacion) VALUES
    (1, 'SKU-CEC-001', 'Cecina Ahumada',   48.00, 'Cecina de cerdo ahumada artesanal', 1, 1, 1),
    (2, 'SKU-CHO-001', 'Chorizo Regional', 32.00, 'Chorizo artesanal amazónico',       1, 2, 2),
    (3, 'SKU-COS-001', 'Costilla Ahumada', 42.00, 'Costilla de cerdo ahumada',         1, 1, 1);

INSERT IGNORE INTO inventario (idinventario, idproducto, stockactual, stockminimo) VALUES
    (1, 1, 50, 10),
    (2, 2, 40, 10),
    (3, 3, 35, 10);

INSERT IGNORE INTO cliente (idcliente, razonsocial, nombre, apellido, telefono, correo, nro_documento, estado, idtipocliente) VALUES
    (1, 'Cliente General', 'Cliente', 'General', '999999999', 'cliente@charapita.pe', '10000001', 1, 1);
