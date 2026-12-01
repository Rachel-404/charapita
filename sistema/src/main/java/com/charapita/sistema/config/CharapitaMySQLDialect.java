package com.charapita.sistema.config;

import org.hibernate.dialect.MySQLDialect;
import org.hibernate.dialect.lock.internal.MariaDBLockingSupport;
import org.hibernate.dialect.lock.spi.LockingSupport;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;

/**
 * Dialecto MySQL/MariaDB compatible con MariaDB 10.4+ y MySQL 8+:
 * conserva JDBC getGeneratedKeys (sin INSERT...RETURNING de MariaDB 10.5+)
 * y evita "FOR UPDATE OF <alias>" incompatible con MariaDB < 10.5 / MySQL < 8.
 */
public class CharapitaMySQLDialect extends MySQLDialect {

    private static final LockingSupport LOCKING_SUPPORT = new MariaDBLockingSupport(false, false, false);

    public CharapitaMySQLDialect() {
        super();
    }

    public CharapitaMySQLDialect(DialectResolutionInfo info) {
        super(info);
    }

    @Override
    protected boolean supportsAliasLocks() {
        return false;
    }

    @Override
    protected boolean supportsForShare() {
        return false;
    }

    @Override
    public LockingSupport getLockingSupport() {
        return LOCKING_SUPPORT;
    }
}
