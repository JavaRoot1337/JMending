package ru.javaroot.jmending.storage;

import ru.javaroot.jmending.model.FatigueEntry;

import java.util.Map;
import java.util.UUID;

public interface FatigueStorage extends AutoCloseable {

    void init();

    Map<String, FatigueEntry.Snapshot> loadPlayer(UUID playerId);

    void savePlayer(UUID playerId, Map<String, FatigueEntry.Snapshot> entries);

    Map<String, FatigueEntry.Snapshot> loadGlobal();

    void saveGlobal(Map<String, FatigueEntry.Snapshot> entries);

    void deletePlayer(UUID playerId);

    void deleteAll();

    @Override
    void close();
}
