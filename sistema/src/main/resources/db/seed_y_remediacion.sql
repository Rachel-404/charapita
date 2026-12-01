-- ============================================================================
-- Remediación Idempotente de Constraints, Tipos Faltantes y Datos Semilla (MySQL)
-- Sistema de Ventas Charapita S.A.C.
-- ============================================================================

-- 1. Asegurar restricciones UNIQUE críticas (idempotente)
SET @uq_uc := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND CONSTRAINT_NAME = 'uq_usuario_correo'
);
SET @sql_uq_uc := IF(@uq_uc = 0, 'ALTER TABLE usuario ADD CONSTRAINT uq_usuario_correo UNIQUE (correo)', 'SELECT 1');
PREPARE stmt FROM @sql_uq_uc; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @uq_ud := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND CONSTRAINT_NAME = 'uq_usuario_dni'
);
SET @sql_uq_ud := IF(@uq_ud = 0, 'ALTER TABLE usuario ADD CONSTRAINT uq_usuario_dni UNIQUE (dni)', 'SELECT 1');
PREPARE stmt FROM @sql_uq_ud; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @uq_cd := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cliente' AND CONSTRAINT_NAME = 'uq_cliente_nro_documento'
);
SET @sql_uq_cd := IF(@uq_cd = 0, 'ALTER TABLE cliente ADD CONSTRAINT uq_cliente_nro_documento UNIQUE (nro_documento)', 'SELECT 1');
PREPARE stmt FROM @sql_uq_cd; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. Estandarizar cantidades de merma y detalleingreso a INT NOT NULL
ALTER TABLE merma
    MODIFY COLUMN cantidad INT NOT NULL;

ALTER TABLE detalleingreso
    MODIFY COLUMN cantidad INT NOT NULL;

-- 3. Índice adicional en producto.sku (RNF-04, idempotente)
SET @idx_ps := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'producto' AND INDEX_NAME = 'idx_producto_sku'
);
SET @sql_idx_ps := IF(@idx_ps = 0, 'CREATE INDEX idx_producto_sku ON producto (sku)', 'SELECT 1');
PREPARE stmt FROM @sql_idx_ps; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. Datos semilla: 6 Roles oficiales (RF / UC)
INSERT IGNORE INTO rol (idrol, nombre, estado) VALUES
    (1, 'ADMINISTRADOR', 1),
    (2, 'SUPERVISOR',    1),
    (3, 'CAJERO',        1),
    (4, 'VENDEDOR',      1),
    (5, 'ALMACENERO',    1),
    (6, 'CONTADOR',      1);

-- 5. Métodos de pago activos (RF-08 / RF-09)
INSERT IGNORE INTO metodopago (idmetodo, nombre, estado) VALUES
    (1, 'Efectivo',      1),
    (2, 'Transferencia', 1),
    (3, 'Yape',          1),
    (4, 'Plin',          1);

-- 6. Tipos de comprobante (RF-15 / RF-16)
INSERT IGNORE INTO tipocomprobante (idtipo, nombre, estado) VALUES
    (1, 'Boleta',  1),
    (2, 'Factura', 1);

-- 7. Cajas físicas iniciales (RF-12)
INSERT IGNORE INTO caja (idcaja, nombre, estado) VALUES
    (1, 'Caja Principal 01', 1),
    (2, 'Caja Secundaria 02', 1),
    (3, 'Caja Delivery', 1);
