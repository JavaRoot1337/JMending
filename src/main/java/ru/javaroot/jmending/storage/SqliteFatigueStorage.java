package ru.javaroot.jmending.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import ru.javaroot.jmending.model.FatigueEntry;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SqliteFatigueStorage implements FatigueStorage {

    private final HikariDataSource dataSource;
    private final Logger logger;

    public SqliteFatigueStorage(File dbFile, Logger logger) {
        this.logger = logger;
        File parent = dbFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("JMending-SQLite");
        hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
        hikari.setMaximumPoolSize(1);
        hikari.setConnectionInitSql("PRAGMA journal_mode=WAL; PRAGMA busy_timeout=5000; PRAGMA synchronous=NORMAL;");
        this.dataSource = new HikariDataSource(hikari);
    }

    @Override
    public void init() {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS jmending_meta (key VARCHAR(64) PRIMARY KEY, value VARCHAR(128) NOT NULL)");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS jmending_player_fatigue (player_uuid VARCHAR(36) NOT NULL, source_key VARCHAR(64) NOT NULL, count DOUBLE NOT NULL, updated_at BIGINT NOT NULL, PRIMARY KEY (player_uuid, source_key))");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_jmending_pf_updated ON jmending_player_fatigue (updated_at)");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS jmending_global_fatigue (source_key VARCHAR(64) PRIMARY KEY, count DOUBLE NOT NULL, updated_at BIGINT NOT NULL)");
            try (PreparedStatement meta = conn.prepareStatement("INSERT OR IGNORE INTO jmending_meta (key, value) VALUES (?, ?)")) {
                meta.setString(1, "schema_version");
                meta.setString(2, "1");
                meta.executeUpdate();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Не удалось инициализировать SQLite хранилище", ex);
        }
    }

    @Override
    public Map<String, FatigueEntry.Snapshot> loadPlayer(UUID playerId) {
        Map<String, FatigueEntry.Snapshot> out = new HashMap<>();
        String sql = "SELECT source_key, count, updated_at FROM jmending_player_fatigue WHERE player_uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, playerId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getString(1), new FatigueEntry.Snapshot(rs.getDouble(2), rs.getLong(3), false));
                }
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка загрузки усталости игрока из SQLite", ex);
        }
        return out;
    }

    @Override
    public void savePlayer(UUID playerId, Map<String, FatigueEntry.Snapshot> entries) {
        if (entries.isEmpty()) {
            return;
        }
        String upsert = "INSERT INTO jmending_player_fatigue (player_uuid, source_key, count, updated_at) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT(player_uuid, source_key) DO UPDATE SET count = excluded.count, updated_at = excluded.updated_at";
        String delete = "DELETE FROM jmending_player_fatigue WHERE player_uuid = ? AND source_key = ?";
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement up = conn.prepareStatement(upsert); PreparedStatement del = conn.prepareStatement(delete)) {
                String uuidText = playerId.toString();
                for (Map.Entry<String, FatigueEntry.Snapshot> item : entries.entrySet()) {
                    FatigueEntry.Snapshot snap = item.getValue();
                    if (snap.count() <= 0.01) {
                        del.setString(1, uuidText);
                        del.setString(2, item.getKey());
                        del.addBatch();
                    } else {
                        up.setString(1, uuidText);
                        up.setString(2, item.getKey());
                        up.setDouble(3, snap.count());
                        up.setLong(4, snap.updatedAtMs());
                        up.addBatch();
                    }
                }
                del.executeBatch();
                up.executeBatch();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка сохранения усталости игрока в SQLite", ex);
        }
    }

    @Override
    public Map<String, FatigueEntry.Snapshot> loadGlobal() {
        Map<String, FatigueEntry.Snapshot> out = new HashMap<>();
        String sql = "SELECT source_key, count, updated_at FROM jmending_global_fatigue";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.put(rs.getString(1), new FatigueEntry.Snapshot(rs.getDouble(2), rs.getLong(3), false));
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка загрузки глобальной усталости из SQLite", ex);
        }
        return out;
    }

    @Override
    public void saveGlobal(Map<String, FatigueEntry.Snapshot> entries) {
        if (entries.isEmpty()) {
            return;
        }
        String upsert = "INSERT INTO jmending_global_fatigue (source_key, count, updated_at) VALUES (?, ?, ?) "
                + "ON CONFLICT(source_key) DO UPDATE SET count = excluded.count, updated_at = excluded.updated_at";
        String delete = "DELETE FROM jmending_global_fatigue WHERE source_key = ?";
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement up = conn.prepareStatement(upsert); PreparedStatement del = conn.prepareStatement(delete)) {
                for (Map.Entry<String, FatigueEntry.Snapshot> item : entries.entrySet()) {
                    FatigueEntry.Snapshot snap = item.getValue();
                    if (snap.count() <= 0.01) {
                        del.setString(1, item.getKey());
                        del.addBatch();
                    } else {
                        up.setString(1, item.getKey());
                        up.setDouble(2, snap.count());
                        up.setLong(3, snap.updatedAtMs());
                        up.addBatch();
                    }
                }
                del.executeBatch();
                up.executeBatch();
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка сохранения глобальной усталости в SQLite", ex);
        }
    }

    @Override
    public void deletePlayer(UUID playerId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM jmending_player_fatigue WHERE player_uuid = ?")) {
            ps.setString(1, playerId.toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка сброса усталости игрока в SQLite", ex);
        }
    }

    @Override
    public void deleteAll() {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM jmending_player_fatigue");
            stmt.executeUpdate("DELETE FROM jmending_global_fatigue");
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Ошибка очистки таблицы усталости в SQLite", ex);
        }
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
