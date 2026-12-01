-- ============================================================================
-- Esquema Idempotente Limpio - Sistema de Ventas Charapita S.A.C. (MySQL)
-- Alineado 100% con todas las entidades JPA y vistas del sistema
-- ============================================================================

CREATE TABLE IF NOT EXISTS rol (
    idrol INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uq_rol_nombre (nombre)
);

CREATE TABLE IF NOT EXISTS usuario (
    idusuario INT AUTO_INCREMENT PRIMARY KEY,
    dni INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    direccion VARCHAR(255) NULL,
    correo VARCHAR(150) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    estado INT NOT NULL DEFAULT 1,
    ultimo_acceso DATETIME NULL,
    eliminado TINYINT(1) NOT NULL DEFAULT 0,
    idrol INT NOT NULL,
    UNIQUE KEY uq_usuario_dni (dni),
    UNIQUE KEY uq_usuario_correo (correo),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (idrol) REFERENCES rol(idrol)
);

CREATE TABLE IF NOT EXISTS historial_acceso (
    idhistorial INT AUTO_INCREMENT PRIMARY KEY,
    idusuario INT NOT NULL,
    fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    navegador VARCHAR(255) NOT NULL,
    CONSTRAINT fk_histacc_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

CREATE TABLE IF NOT EXISTS categoria (
    idcategoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS presentacion (
    idpresentacion INT AUTO_INCREMENT PRIMARY KEY,
    descripcion VARCHAR(150) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS producto (
    idproducto INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(50) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    precio DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    descripcion VARCHAR(255) NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1,
    idcategoria INT NULL,
    idpresentacion INT NULL,
    UNIQUE KEY uq_producto_sku (sku),
    INDEX idx_producto_sku (sku),
    CONSTRAINT fk_producto_categoria FOREIGN KEY (idcategoria) REFERENCES categoria(idcategoria),
    CONSTRAINT fk_producto_presentacion FOREIGN KEY (idpresentacion) REFERENCES presentacion(idpresentacion)
);

CREATE TABLE IF NOT EXISTS inventario (
    idinventario INT AUTO_INCREMENT PRIMARY KEY,
    idproducto INT NOT NULL,
    stockactual INT NOT NULL DEFAULT 0,
    stockminimo INT NOT NULL DEFAULT 0,
    UNIQUE KEY uq_inventario_producto (idproducto),
    CONSTRAINT fk_inventario_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto)
);

CREATE TABLE IF NOT EXISTS auditoria_inventario (
    id_auditoria INT AUTO_INCREMENT PRIMARY KEY,
    idinventario INT NOT NULL,
    idusuario INT NOT NULL,
    tipo_ajuste VARCHAR(30) NOT NULL,
    cantidad INT NOT NULL,
    stock_anterior INT NOT NULL,
    stock_nuevo INT NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audinv_inventario FOREIGN KEY (idinventario) REFERENCES inventario(idinventario),
    CONSTRAINT fk_audinv_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

CREATE TABLE IF NOT EXISTS ingresoproduccion (
    idingreso INT AUTO_INCREMENT PRIMARY KEY,
    dni_responsable VARCHAR(20) NULL,
    nombre_responsable VARCHAR(150) NULL,
    detalle VARCHAR(255) NULL
);

CREATE TABLE IF NOT EXISTS detalleingreso (
    idingreso INT NOT NULL,
    idproducto INT NOT NULL,
    nro_lote VARCHAR(20) NOT NULL,
    cantidad INT NOT NULL,
    fecha_vencimiento VARCHAR(10) NOT NULL,
    PRIMARY KEY (idingreso, idproducto),
    CONSTRAINT fk_deting_ingreso FOREIGN KEY (idingreso) REFERENCES ingresoproduccion(idingreso),
    CONSTRAINT fk_deting_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto)
);

CREATE TABLE IF NOT EXISTS motivomerma (
    idmotivo INT AUTO_INCREMENT PRIMARY KEY,
    descripcion VARCHAR(150) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS merma (
    idmerma INT AUTO_INCREMENT PRIMARY KEY,
    fechahora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cantidad INT NOT NULL,
    idmotivo INT NOT NULL,
    idproducto INT NOT NULL,
    CONSTRAINT fk_merma_motivo FOREIGN KEY (idmotivo) REFERENCES motivomerma(idmotivo),
    CONSTRAINT fk_merma_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto)
);

CREATE TABLE IF NOT EXISTS tipocliente (
    idtipocliente INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS cliente (
    idcliente INT AUTO_INCREMENT PRIMARY KEY,
    razonsocial VARCHAR(200) NULL,
    nombre VARCHAR(150) NULL,
    apellido VARCHAR(100) NULL,
    telefono VARCHAR(20) NULL,
    correo VARCHAR(150) NULL,
    nro_documento VARCHAR(20) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1,
    idtipocliente INT NOT NULL,
    UNIQUE KEY uq_cliente_nro_documento (nro_documento),
    INDEX idx_cliente_nro_documento (nro_documento),
    CONSTRAINT fk_cliente_tipo FOREIGN KEY (idtipocliente) REFERENCES tipocliente(idtipocliente)
);

CREATE TABLE IF NOT EXISTS caja (
    idcaja INT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS movimientocaja (
    idmovimiento INT AUTO_INCREMENT PRIMARY KEY,
    fh_apertura DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    montoinicial DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    fh_cierre DATETIME NULL,
    montofinal DECIMAL(10, 2) NULL,
    diferencia DECIMAL(10, 2) NULL,
    monto_teorico DECIMAL(10, 2) NULL,
    idcaja INT NOT NULL,
    idusuario INT NOT NULL,
    CONSTRAINT fk_movcaja_caja FOREIGN KEY (idcaja) REFERENCES caja(idcaja),
    CONSTRAINT fk_movcaja_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

CREATE TABLE IF NOT EXISTS metodopago (
    idmetodo INT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS tipocomprobante (
    idtipo INT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS descuento (
    iddescuento INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    porcentaje DECIMAL(5, 2) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS venta (
    idventa INT AUTO_INCREMENT PRIMARY KEY,
    nro_pedido VARCHAR(50) NULL,
    direccion VARCHAR(255) NULL,
    fecha VARCHAR(25) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1,
    estado_venta VARCHAR(30) NOT NULL DEFAULT 'EN_PROCESO',
    motivo_anulacion VARCHAR(255) NULL,
    id_descuento INT NULL,
    monto_descuento DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_neto DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    idcliente INT NULL,
    idusuario INT NOT NULL,
    idtipocomprob INT NOT NULL,
    idmetodo INT NOT NULL,
    UNIQUE KEY uq_venta_nro_pedido (nro_pedido),
    INDEX idx_venta_fecha (fecha),
    INDEX idx_venta_estado_venta (estado_venta),
    CONSTRAINT fk_venta_descuento FOREIGN KEY (id_descuento) REFERENCES descuento(iddescuento),
    CONSTRAINT fk_venta_cliente FOREIGN KEY (idcliente) REFERENCES cliente(idcliente),
    CONSTRAINT fk_venta_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario),
    CONSTRAINT fk_venta_tipocomprob FOREIGN KEY (idtipocomprob) REFERENCES tipocomprobante(idtipo),
    CONSTRAINT fk_venta_metodo FOREIGN KEY (idmetodo) REFERENCES metodopago(idmetodo)
);

CREATE TABLE IF NOT EXISTS detalleventa (
    idproducto INT NOT NULL,
    idventa INT NOT NULL,
    cantidad INT NOT NULL,
    precio_u DECIMAL(10, 2) NOT NULL,
    importe DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (idproducto, idventa),
    CONSTRAINT fk_detventa_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto),
    CONSTRAINT fk_detventa_venta FOREIGN KEY (idventa) REFERENCES venta(idventa)
);

CREATE TABLE IF NOT EXISTS venta_pago (
    id_venta_pago INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    idmetodo INT NOT NULL,
    monto DECIMAL(10, 2) NOT NULL,
    codigo_operacion VARCHAR(100) NULL,
    CONSTRAINT fk_ventapago_venta FOREIGN KEY (idventa) REFERENCES venta(idventa),
    CONSTRAINT fk_ventapago_metodo FOREIGN KEY (idmetodo) REFERENCES metodopago(idmetodo)
);

CREATE TABLE IF NOT EXISTS comprobante_electronico (
    id_comprobante INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    serie VARCHAR(10) NOT NULL,
    correlativo INT NOT NULL,
    documento_receptor VARCHAR(20) NULL,
    razon_social_receptor VARCHAR(150) NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    igv DECIMAL(10, 2) NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_comprobante_idventa (idventa),
    UNIQUE KEY uq_comprobante_serie_correlativo (serie, correlativo),
    CONSTRAINT fk_comprobante_venta FOREIGN KEY (idventa) REFERENCES venta(idventa)
);

CREATE TABLE IF NOT EXISTS region (
    idregion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    UNIQUE KEY uq_region_nombre (nombre)
);

CREATE TABLE IF NOT EXISTS paradero (
    idparadero INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    telefono VARCHAR(30) NULL,
    direccion VARCHAR(255) NULL
);

CREATE TABLE IF NOT EXISTS paradero_region (
    idparadero INT NOT NULL,
    idregion INT NOT NULL,
    PRIMARY KEY (idparadero, idregion),
    CONSTRAINT fk_pr_paradero FOREIGN KEY (idparadero) REFERENCES paradero(idparadero) ON DELETE CASCADE,
    CONSTRAINT fk_pr_region FOREIGN KEY (idregion) REFERENCES region(idregion) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS direccion_cliente (
    iddireccion INT AUTO_INCREMENT PRIMARY KEY,
    idcliente INT NOT NULL,
    idregion INT NOT NULL,
    direccion_detallada VARCHAR(255) NOT NULL,
    CONSTRAINT fk_dir_cliente FOREIGN KEY (idcliente) REFERENCES cliente(idcliente),
    CONSTRAINT fk_dir_region FOREIGN KEY (idregion) REFERENCES region(idregion)
);

CREATE TABLE IF NOT EXISTS pedido (
    idpedido INT AUTO_INCREMENT PRIMARY KEY,
    idcliente INT NOT NULL,
    idusuario INT NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(30) NOT NULL DEFAULT 'PENDIENTE',
    tipo_entrega VARCHAR(30) NOT NULL DEFAULT 'RECOJO',
    estado_pago VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    tracking_code VARCHAR(100) NULL,
    nombre_region VARCHAR(100) NULL,
    nombre_paradero VARCHAR(120) NULL,
    direccion_detallada VARCHAR(255) NULL,
    descuento DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    observacion VARCHAR(255) NULL,
    motivo_cancelacion VARCHAR(255) NULL,
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (idcliente) REFERENCES cliente(idcliente),
    CONSTRAINT fk_pedido_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

CREATE TABLE IF NOT EXISTS detalle_pedido (
    iddetalle_pedido INT AUTO_INCREMENT PRIMARY KEY,
    idpedido INT NOT NULL,
    idproducto INT NOT NULL,
    cantidad INT NOT NULL,
    precio_u DECIMAL(10, 2) NOT NULL,
    importe DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_detpedido_pedido FOREIGN KEY (idpedido) REFERENCES pedido(idpedido) ON DELETE CASCADE,
    CONSTRAINT fk_detpedido_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto)
);

CREATE OR REPLACE VIEW vw_catalogo_productos AS
SELECT
    p.idproducto,
    p.sku,
    p.nombre AS producto,
    p.precio,
    p.descripcion,
    c.nombre AS categoria,
    pr.descripcion AS presentacion,
    COALESCE(i.stockactual, 0) AS stockactual,
    COALESCE(i.stockminimo, 0) AS stockminimo,
    p.estado
FROM producto p
LEFT JOIN categoria c ON p.idcategoria = c.idcategoria
LEFT JOIN presentacion pr ON p.idpresentacion = pr.idpresentacion
LEFT JOIN inventario i ON p.idproducto = i.idproducto;
