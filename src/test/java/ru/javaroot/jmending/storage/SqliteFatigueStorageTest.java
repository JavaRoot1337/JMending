package ru.javaroot.jmending.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.javaroot.jmending.model.FatigueEntry;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteFatigueStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void persistsPlayerAndGlobalFatigueAcrossRestart() {
        Path dbFile = tempDir.resolve("jmending.db");
        UUID player = UUID.randomUUID();
        Logger logger = Logger.getLogger("JMendingTest");

        try (SqliteFatigueStorage first = new SqliteFatigueStorage(dbFile.toFile(), logger)) {
            first.init();
            first.savePlayer(player, Map.of(
                    "ENTITY:ENDERMAN", new FatigueEntry.Snapshot(45.5, 1000L, true),
                    "FURNACE", new FatigueEntry.Snapshot(0.0, 1000L, true)
            ));
            first.saveGlobal(Map.of(
                    "ENTITY:ENDERMAN", new FatigueEntry.Snapshot(150.0, 2000L, true)
            ));
        }

        try (SqliteFatigueStorage second = new SqliteFatigueStorage(dbFile.toFile(), logger)) {
            second.init();
            Map<String, FatigueEntry.Snapshot> loadedPlayer = second.loadPlayer(player);
            assertEquals(1, loadedPlayer.size());
            assertEquals(45.5, loadedPlayer.get("ENTITY:ENDERMAN").count(), 1e-6);
            assertEquals(1000L, loadedPlayer.get("ENTITY:ENDERMAN").updatedAtMs());

            Map<String, FatigueEntry.Snapshot> loadedGlobal = second.loadGlobal();
            assertEquals(150.0, loadedGlobal.get("ENTITY:ENDERMAN").count(), 1e-6);

            second.deletePlayer(player);
            assertTrue(second.loadPlayer(player).isEmpty());
        }
    }
}
