package ru.javaroot.jmending.storage;

import ru.javaroot.jmending.config.MainConfig;

import java.io.File;
import java.util.logging.Logger;

public final class StorageBootstrap {

    private StorageBootstrap() {
    }

    public static FatigueStorage create(File dataFolder, MainConfig.StorageSettings settings, Logger logger) {
        if ("mysql".equals(settings.type()) || "mariadb".equals(settings.type())) {
            MysqlFatigueStorage mysql = new MysqlFatigueStorage(settings, logger);
            mysql.init();
            return mysql;
        }
        File dbFile = new File(dataFolder, settings.sqliteFile());
        SqliteFatigueStorage sqlite = new SqliteFatigueStorage(dbFile, logger);
        sqlite.init();
        return sqlite;
    }
}
