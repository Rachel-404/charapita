-- ============================================================================
-- Migración v1 - Prioridad 2: Integridad Transaccional, Stock, Ventas y Caja
-- Sistema de Ventas Charapita S.A.C. (MySQL)
-- ============================================================================

-- 1. Corregir tipos de stock y cantidad de VARCHAR a INT NOT NULL
ALTER TABLE inventario
    MODIFY COLUMN stockactual INT NOT NULL DEFAULT 0,
    MODIFY COLUMN stockminimo INT NOT NULL DEFAULT 0;

ALTER TABLE detalleventa
    MODIFY COLUMN cantidad INT NOT NULL;

-- 2. Agregar SKU único al catálogo de productos
ALTER TABLE producto
    ADD COLUMN sku VARCHAR(50) NULL,
    ADD CONSTRAINT uq_producto_sku UNIQUE (sku);

-- 3. Crear tabla para soporte de múltiples métodos de pago por venta
CREATE TABLE IF NOT EXISTS venta_pago (
    id_venta_pago INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    idmetodo INT NOT NULL,
    monto DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_ventapago_venta FOREIGN KEY (idventa) REFERENCES venta(idventa),
    CONSTRAINT fk_ventapago_metodo FOREIGN KEY (idmetodo) REFERENCES metodopago(idmetodo)
);

-- 4. Agregar estado de ciclo de vida y motivo de anulación a venta
ALTER TABLE venta
    ADD COLUMN estado_venta ENUM('EN_PROCESO', 'COMPLETADA', 'ANULADA') NOT NULL DEFAULT 'EN_PROCESO',
    ADD COLUMN motivo_anulacion VARCHAR(255) NULL;

-- 5. Agregar monto teórico para auditoría de cierre y egresos por anulación en caja
ALTER TABLE movimientocaja
    ADD COLUMN monto_teorico DECIMAL(10, 2) NULL;

-- ============================================================================
-- Migración v1 (Continuación) - Prioridad 3 y 4: Clientes, Pedidos, Auditoría,
-- Comprobantes Electrónicos e Índices de Rendimiento
-- ============================================================================

-- 6. Completar campos de cliente (apellido, telefono, correo y estado condicional)
ALTER TABLE cliente
    ADD COLUMN apellido VARCHAR(100) NULL,
    ADD COLUMN telefono VARCHAR(20) NULL,
    ADD COLUMN correo VARCHAR(150) NULL;

SET @col_estado_exists := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cliente'
      AND COLUMN_NAME = 'estado'
);
SET @sql_add_estado := IF(
    @col_estado_exists = 0,
    'ALTER TABLE cliente ADD COLUMN estado TINYINT(1) NOT NULL DEFAULT 1',
    'SELECT 1'
);
PREPARE stmt_estado FROM @sql_add_estado;
EXECUTE stmt_estado;
DEALLOCATE PREPARE stmt_estado;

-- 7. Módulo de Pedidos y Detalle de Pedido
CREATE TABLE IF NOT EXISTS pedido (
    idpedido INT AUTO_INCREMENT PRIMARY KEY,
    idcliente INT NOT NULL,
    idusuario INT NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('PENDIENTE', 'EN_PREPARACION', 'LISTO', 'ENTREGADO', 'CANCELADO') NOT NULL DEFAULT 'PENDIENTE',
    tipo_entrega VARCHAR(30) NOT NULL DEFAULT 'RECOJO',
    estado_pago VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    tracking_code VARCHAR(100) NULL,
    nombre_region VARCHAR(100) NULL,
    nombre_paradero VARCHAR(120) NULL,
    direccion_detallada VARCHAR(255) NULL,
    descuento DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    observacion VARCHAR(255) NULL,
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
    CONSTRAINT fk_detpedido_pedido FOREIGN KEY (idpedido) REFERENCES pedido(idpedido),
    CONSTRAINT fk_detpedido_producto FOREIGN KEY (idproducto) REFERENCES producto(idproducto)
);

-- 8. Auditoría de ajustes manuales de inventario
CREATE TABLE IF NOT EXISTS auditoria_inventario (
    id_auditoria INT AUTO_INCREMENT PRIMARY KEY,
    idinventario INT NOT NULL,
    idusuario INT NOT NULL,
    tipo_ajuste ENUM('INCREMENTO', 'DECREMENTO') NOT NULL,
    cantidad INT NOT NULL,
    stock_anterior INT NOT NULL,
    stock_nuevo INT NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audinv_inventario FOREIGN KEY (idinventario) REFERENCES inventario(idinventario),
    CONSTRAINT fk_audinv_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

-- 9. Comprobantes electrónicos (Factura / Boleta con series y correlativos independientes)
CREATE TABLE IF NOT EXISTS comprobante_electronico (
    id_comprobante INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    tipo ENUM('FACTURA', 'BOLETA') NOT NULL,
    serie VARCHAR(10) NOT NULL,
    correlativo INT NOT NULL,
    documento_receptor VARCHAR(20) NULL,
    razon_social_receptor VARCHAR(150) NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    igv DECIMAL(10, 2) NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_comprobante_serie_correlativo UNIQUE (serie, correlativo),
    CONSTRAINT fk_comprobante_venta FOREIGN KEY (idventa) REFERENCES venta(idventa)
);

-- 10. Índices de rendimiento (RNF-02)
CREATE INDEX idx_venta_fecha ON venta (fecha);
CREATE INDEX idx_venta_estado_venta ON venta (estado_venta);
CREATE INDEX idx_cliente_nro_documento ON cliente (nro_documento);

-- 11. Descuentos (UC-006) y Logística / Regiones / Paraderos (UC-024)
CREATE TABLE IF NOT EXISTS descuento (
    iddescuento INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    porcentaje DECIMAL(5, 2) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS region (
    idregion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE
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

-- =============================================================================
-- 10. TABLA ACCION (REFERENCIADA POR PERMISO -> ROL)
-- =============================================================================
CREATE TABLE IF NOT EXISTS accion (
    idaccion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);
