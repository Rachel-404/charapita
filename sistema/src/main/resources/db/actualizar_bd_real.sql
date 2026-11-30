-- =============================================================================
-- ACTUALIZACIÓN SEGURA PARA BD REAL: carnes_ahumados (MariaDB / MySQL)
-- Solo agrega columnas y tablas faltantes sin modificar ni borrar datos reales.
-- =============================================================================

USE carnes_ahumados;

-- 1. Columnas faltantes en tablas existentes
ALTER TABLE producto
    ADD COLUMN IF NOT EXISTS sku VARCHAR(50) NULL UNIQUE;

ALTER TABLE cliente
    ADD COLUMN IF NOT EXISTS apellido VARCHAR(100) NULL;

ALTER TABLE venta
    ADD COLUMN IF NOT EXISTS estado_venta VARCHAR(20) NOT NULL DEFAULT 'COMPLETADA',
    ADD COLUMN IF NOT EXISTS motivo_anulacion VARCHAR(255) NULL;

ALTER TABLE movimientocaja
    ADD COLUMN IF NOT EXISTS monto_teorico DECIMAL(10,2) NULL;

-- 2. Tablas faltantes para pagos múltiples, comprobantes y auditoría de stock
CREATE TABLE IF NOT EXISTS venta_pago (
    idventapago INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL,
    idmetodo INT NOT NULL,
    monto DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_vp_venta FOREIGN KEY (idventa) REFERENCES venta(idventa),
    CONSTRAINT fk_vp_metodo FOREIGN KEY (idmetodo) REFERENCES metodopago(idmetodo)
);

CREATE TABLE IF NOT EXISTS comprobante_electronico (
    idcomprobante INT AUTO_INCREMENT PRIMARY KEY,
    idventa INT NOT NULL UNIQUE,
    tipo_comprobante VARCHAR(20) NOT NULL,
    serie VARCHAR(10) NOT NULL,
    correlativo INT NOT NULL,
    nro_documento_cliente VARCHAR(15) NULL,
    razon_social_cliente VARCHAR(150) NULL,
    subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    igv DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_comp_serie_correlativo (serie, correlativo),
    CONSTRAINT fk_comp_venta FOREIGN KEY (idventa) REFERENCES venta(idventa)
);

CREATE TABLE IF NOT EXISTS auditoria_inventario (
    idauditoria INT AUTO_INCREMENT PRIMARY KEY,
    idinventario INT NOT NULL,
    idusuario INT NULL,
    tipo_ajuste VARCHAR(20) NOT NULL,
    cantidad INT NOT NULL,
    stock_anterior INT NOT NULL,
    stock_nuevo INT NOT NULL,
    motivo VARCHAR(255) NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_aud_inv FOREIGN KEY (idinventario) REFERENCES inventario(idinventario),
    CONSTRAINT fk_aud_usu FOREIGN KEY (idusuario) REFERENCES usuario(idusuario)
);
