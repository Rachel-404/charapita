-- ============================================================================
-- Remediación de Constraints, Tipos Faltantes y Datos Semilla (MySQL)
-- Sistema de Ventas Charapita S.A.C.
-- ============================================================================

-- 1. Asegurar restricciones UNIQUE críticas
ALTER TABLE usuario
    ADD CONSTRAINT uq_usuario_correo UNIQUE (correo),
    ADD CONSTRAINT uq_usuario_dni UNIQUE (dni);

ALTER TABLE cliente
    ADD CONSTRAINT uq_cliente_nro_documento UNIQUE (nro_documento);

-- 2. Estandarizar cantidades de merma y detalleingreso a INT NOT NULL
ALTER TABLE merma
    MODIFY COLUMN cantidad INT NOT NULL;

ALTER TABLE detalleingreso
    MODIFY COLUMN cantidad INT NOT NULL;

-- 3. Índice adicional en producto.sku (RNF-04)
CREATE INDEX idx_producto_sku ON producto (sku);

-- 4. Datos semilla: Permisos y 6 Roles oficiales (RF / UC)
INSERT IGNORE INTO permiso (idpermiso, nombre, estado) VALUES (1, 'ACCESO_TOTAL', 1);

INSERT IGNORE INTO rol (idrol, nombre, estado, idpermiso) VALUES
    (1, 'ADMINISTRADOR', 1, 1),
    (2, 'SUPERVISOR',    1, 1),
    (3, 'CAJERO',        1, 1),
    (4, 'VENDEDOR',      1, 1),
    (5, 'ALMACENERO',    1, 1),
    (6, 'CONTADOR',      1, 1);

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
