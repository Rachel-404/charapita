-- ============================================================================
-- Migración v1 (Idempotente) - Esquema Alineado con Entidades JPA
-- Sistema de Ventas Charapita S.A.C. (MySQL)
-- ============================================================================

-- 1. Corregir tipos de stock y cantidad de VARCHAR a INT NOT NULL
ALTER TABLE inventario
    MODIFY COLUMN stockactual INT NOT NULL DEFAULT 0,
    MODIFY COLUMN stockminimo INT NOT NULL DEFAULT 0;

ALTER TABLE detalleventa
    MODIFY COLUMN cantidad INT NOT NULL;

-- 2. Agregar SKU único al catálogo de productos (idempotente)
SET @col_prod_sku := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'producto' AND COLUMN_NAME = 'sku'
);
SET @sql_prod_sku := IF(@col_prod_sku = 0, 'ALTER TABLE producto ADD COLUMN sku VARCHAR(50) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_prod_sku; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @uq_prod_sku := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'producto' AND CONSTRAINT_NAME = 'uq_producto_sku'
);
SET @sql_uq_sku := IF(@uq_prod_sku = 0, 'ALTER TABLE producto ADD CONSTRAINT uq_producto_sku UNIQUE (sku)', 'SELECT 1');
PREPARE stmt FROM @sql_uq_sku; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. Descuentos (UC-006) antes de referenciar FK desde venta
CREATE TABLE IF NOT EXISTS descuento (
    iddescuento INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    porcentaje DECIMAL(5, 2) NOT NULL,
    estado TINYINT(1) NOT NULL DEFAULT 1
);

-- 4. Tabla para soporte de múltiples métodos de pago por venta
CREATE TABLE IF NOT EXISTS venta_pago (
    id_venta_pago INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    idmetodo INT NOT NULL,
    monto DECIMAL(10, 2) NOT NULL,
    codigo_operacion VARCHAR(100) NULL,
    CONSTRAINT fk_ventapago_venta FOREIGN KEY (idventa) REFERENCES venta(idventa),
    CONSTRAINT fk_ventapago_metodo FOREIGN KEY (idmetodo) REFERENCES metodopago(idmetodo)
);

SET @col_vp_cod := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta_pago' AND COLUMN_NAME = 'codigo_operacion'
);
SET @sql_vp_cod := IF(@col_vp_cod = 0, 'ALTER TABLE venta_pago ADD COLUMN codigo_operacion VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_vp_cod; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. Ciclo de vida, motivo de anulación, descuentos, totales netos y unicidad de nro_pedido en venta
SET @col_v_est := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND COLUMN_NAME = 'estado_venta'
);
SET @sql_v_est := IF(@col_v_est = 0,
    "ALTER TABLE venta ADD COLUMN estado_venta ENUM('EN_PROCESO', 'COMPLETADA', 'ANULADA') NOT NULL DEFAULT 'EN_PROCESO'",
    'SELECT 1');
PREPARE stmt FROM @sql_v_est; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_v_mot := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND COLUMN_NAME = 'motivo_anulacion'
);
SET @sql_v_mot := IF(@col_v_mot = 0, 'ALTER TABLE venta ADD COLUMN motivo_anulacion VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_v_mot; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_v_desc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND COLUMN_NAME = 'id_descuento'
);
SET @sql_v_desc := IF(@col_v_desc = 0, 'ALTER TABLE venta ADD COLUMN id_descuento INT NULL', 'SELECT 1');
PREPARE stmt FROM @sql_v_desc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_v_mdesc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND COLUMN_NAME = 'monto_descuento'
);
SET @sql_v_mdesc := IF(@col_v_mdesc = 0, 'ALTER TABLE venta ADD COLUMN monto_descuento DECIMAL(10, 2) NOT NULL DEFAULT 0.00', 'SELECT 1');
PREPARE stmt FROM @sql_v_mdesc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_v_tneto := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND COLUMN_NAME = 'total_neto'
);
SET @sql_v_tneto := IF(@col_v_tneto = 0, 'ALTER TABLE venta ADD COLUMN total_neto DECIMAL(10, 2) NOT NULL DEFAULT 0.00', 'SELECT 1');
PREPARE stmt FROM @sql_v_tneto; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @fk_v_desc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND CONSTRAINT_NAME = 'fk_venta_descuento'
);
SET @sql_fk_v_desc := IF(@fk_v_desc = 0,
    'ALTER TABLE venta ADD CONSTRAINT fk_venta_descuento FOREIGN KEY (id_descuento) REFERENCES descuento(iddescuento)',
    'SELECT 1');
PREPARE stmt FROM @sql_fk_v_desc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Normalizar nro_pedido vacíos/nulos legacy antes de crear restricción UNIQUE
ALTER TABLE venta MODIFY COLUMN nro_pedido VARCHAR(50) NULL;
UPDATE venta SET nro_pedido = CONCAT('TKT-LEG-', idventa) WHERE nro_pedido IS NULL OR TRIM(nro_pedido) = '';

SET @uq_v_nro := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND CONSTRAINT_NAME = 'uq_venta_nro_pedido'
);
SET @sql_uq_v_nro := IF(@uq_v_nro = 0, 'ALTER TABLE venta ADD CONSTRAINT uq_venta_nro_pedido UNIQUE (nro_pedido)', 'SELECT 1');
PREPARE stmt FROM @sql_uq_v_nro; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. Monto teórico para auditoría de cierre en caja
SET @col_mc_teo := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'movimientocaja' AND COLUMN_NAME = 'monto_teorico'
);
SET @sql_mc_teo := IF(@col_mc_teo = 0, 'ALTER TABLE movimientocaja ADD COLUMN monto_teorico DECIMAL(10, 2) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_mc_teo; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. Completar campos de cliente (apellido, telefono, correo y estado condicional)
SET @col_cli_ape := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND COLUMN_NAME = 'apellido'
);
SET @sql_cli_ape := IF(@col_cli_ape = 0, 'ALTER TABLE cliente ADD COLUMN apellido VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_cli_ape; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_cli_tel := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND COLUMN_NAME = 'telefono'
);
SET @sql_cli_tel := IF(@col_cli_tel = 0, 'ALTER TABLE cliente ADD COLUMN telefono VARCHAR(20) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_cli_tel; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_cli_cor := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND COLUMN_NAME = 'correo'
);
SET @sql_cli_cor := IF(@col_cli_cor = 0, 'ALTER TABLE cliente ADD COLUMN correo VARCHAR(150) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_cli_cor; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_cli_est := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND COLUMN_NAME = 'estado'
);
SET @sql_cli_est := IF(@col_cli_est = 0, 'ALTER TABLE cliente ADD COLUMN estado TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE stmt FROM @sql_cli_est; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 8. Módulo de Pedidos y Detalle de Pedido (alineado 100% con Pedido.java y DetallePedido.java)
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
    motivo_cancelacion VARCHAR(255) NULL,
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (idcliente) REFERENCES cliente(idcliente),
    CONSTRAINT fk_pedido_usuario FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);

-- Remediación idempotente si existía una tabla pedido previa con direccion_envio o estado COMPLETADO
SET @col_ped_dir_old := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'direccion_envio'
);
SET @col_ped_dir_new := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'direccion_detallada'
);
SET @sql_ped_dir := IF(@col_ped_dir_old > 0 AND @col_ped_dir_new = 0,
    'ALTER TABLE pedido CHANGE COLUMN direccion_envio direccion_detallada VARCHAR(255) NULL',
    IF(@col_ped_dir_new = 0, 'ALTER TABLE pedido ADD COLUMN direccion_detallada VARCHAR(255) NULL', 'SELECT 1'));
PREPARE stmt FROM @sql_ped_dir; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_ped_reg := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'nombre_region'
);
SET @sql_ped_reg := IF(@col_ped_reg = 0, 'ALTER TABLE pedido ADD COLUMN nombre_region VARCHAR(100) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_ped_reg; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_ped_par := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'nombre_paradero'
);
SET @sql_ped_par := IF(@col_ped_par = 0, 'ALTER TABLE pedido ADD COLUMN nombre_paradero VARCHAR(120) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_ped_par; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_ped_desc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'descuento'
);
SET @sql_ped_desc := IF(@col_ped_desc = 0, 'ALTER TABLE pedido ADD COLUMN descuento DECIMAL(10, 2) NOT NULL DEFAULT 0.00', 'SELECT 1');
PREPARE stmt FROM @sql_ped_desc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_ped_obs := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'observacion'
);
SET @sql_ped_obs := IF(@col_ped_obs = 0, 'ALTER TABLE pedido ADD COLUMN observacion VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_ped_obs; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_ped_mcanc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedido' AND COLUMN_NAME = 'motivo_cancelacion'
);
SET @sql_ped_mcanc := IF(@col_ped_mcanc = 0, 'ALTER TABLE pedido ADD COLUMN motivo_cancelacion VARCHAR(255) NULL', 'SELECT 1');
PREPARE stmt FROM @sql_ped_mcanc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE pedido SET estado = 'ENTREGADO' WHERE estado = 'COMPLETADO';
ALTER TABLE pedido
    MODIFY COLUMN estado ENUM('PENDIENTE', 'EN_PREPARACION', 'LISTO', 'ENTREGADO', 'CANCELADO') NOT NULL DEFAULT 'PENDIENTE';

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

SET @col_dp_old := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'detalle_pedido' AND COLUMN_NAME = 'iddetalle'
);
SET @col_dp_new := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'detalle_pedido' AND COLUMN_NAME = 'iddetalle_pedido'
);
SET @sql_dp_pk := IF(@col_dp_old > 0 AND @col_dp_new = 0,
    'ALTER TABLE detalle_pedido CHANGE COLUMN iddetalle iddetalle_pedido INT AUTO_INCREMENT',
    'SELECT 1');
PREPARE stmt FROM @sql_dp_pk; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 9. Auditoría de ajustes manuales de inventario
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

-- 10. Comprobantes electrónicos (un único comprobante por venta y correlativos únicos por serie)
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
    CONSTRAINT uq_comprobante_idventa UNIQUE (idventa),
    CONSTRAINT uq_comprobante_serie_correlativo UNIQUE (serie, correlativo),
    CONSTRAINT fk_comprobante_venta FOREIGN KEY (idventa) REFERENCES venta(idventa)
);

SET @uq_comp_venta := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'comprobante_electronico' AND CONSTRAINT_NAME = 'uq_comprobante_idventa'
);
SET @sql_uq_comp_venta := IF(@uq_comp_venta = 0,
    'ALTER TABLE comprobante_electronico ADD CONSTRAINT uq_comprobante_idventa UNIQUE (idventa)',
    'SELECT 1');
PREPARE stmt FROM @sql_uq_comp_venta; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 11. Logística / Regiones / Paraderos (UC-024)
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

-- 12. Vista oficial de catálogo de productos incluyendo SKU real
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

-- 13. Índices de rendimiento (RNF-04) creados de forma idempotente
SET @idx_vf := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND INDEX_NAME = 'idx_venta_fecha'
);
SET @sql_idx_vf := IF(@idx_vf = 0, 'CREATE INDEX idx_venta_fecha ON venta (fecha)', 'SELECT 1');
PREPARE stmt FROM @sql_idx_vf; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_ve := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'venta' AND INDEX_NAME = 'idx_venta_estado_venta'
);
SET @sql_idx_ve := IF(@idx_ve = 0, 'CREATE INDEX idx_venta_estado_venta ON venta (estado_venta)', 'SELECT 1');
PREPARE stmt FROM @sql_idx_ve; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_cd := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND INDEX_NAME = 'idx_cliente_nro_documento'
);
SET @sql_idx_cd := IF(@idx_cd = 0, 'CREATE INDEX idx_cliente_nro_documento ON cliente (nro_documento)', 'SELECT 1');
PREPARE stmt FROM @sql_idx_cd; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 14. Limpieza de SPs y Triggers heredados (lógica transaccional autónoma en Java)
DROP TRIGGER IF EXISTS TRG_Restar_Stock_Venta;
DROP TRIGGER IF EXISTS TRG_Sumar_Stock_Ingreso;
DROP TRIGGER IF EXISTS TRG_Restar_Stock_Merma;
DROP PROCEDURE IF EXISTS SP_Aperturar_Caja;
DROP PROCEDURE IF EXISTS SP_Cerrar_Caja;
DROP PROCEDURE IF EXISTS SP_Registrar_Venta_Cabecera;

-- 15. Columna estado en catálogos auxiliares (UC-020)
SET @col_mm_est := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'motivomerma' AND COLUMN_NAME = 'estado'
);
SET @sql_mm_est := IF(@col_mm_est = 0, 'ALTER TABLE motivomerma ADD COLUMN estado TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE stmt FROM @sql_mm_est; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_tc_est := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tipocliente' AND COLUMN_NAME = 'estado'
);
SET @sql_tc_est := IF(@col_tc_est = 0, 'ALTER TABLE tipocliente ADD COLUMN estado TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE stmt FROM @sql_tc_est; EXECUTE stmt; DEALLOCATE PREPARE stmt;
