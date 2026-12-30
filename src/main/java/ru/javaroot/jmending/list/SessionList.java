package ru.javaroot.jmending.list;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.javaroot.jmending.model.FatigueEntry;
import ru.javaroot.jmending.platform.TaskRunner;
import ru.javaroot.jmending.service.FatigueService;
import ru.javaroot.jmending.service.FeedbackService;
import ru.javaroot.jmending.service.MendService;
import ru.javaroot.jmending.storage.FatigueStorage;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionList implements Listener {

    private final TaskRunner tasks;
    private final FatigueService fatigue;
    private final FatigueStorage storage;
    private final MendService mendService;
    private final FeedbackService feedback;
    private final ConcurrentHashMap<UUID, CompletableFuture<Void>> pendingSaves = new ConcurrentHashMap<>();

    public SessionList(
            TaskRunner tasks,
            FatigueService fatigue,
            FatigueStorage storage,
            MendService mendService,
            FeedbackService feedback
    ) {
        this.tasks = tasks;
        this.fatigue = fatigue;
        this.storage = storage;
        this.mendService = mendService;
        this.feedback = feedback;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        CompletableFuture<Void> pending = pendingSaves.get(playerId);
        tasks.runAsync(() -> {
            if (pending != null) {
                pending.join();
            }
            Map<String, FatigueEntry.Snapshot> loaded = storage.loadPlayer(playerId);
            fatigue.loadPlayer(playerId, loaded);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        mendService.clearPlayer(playerId);
        feedback.clearPlayer(playerId);
        Map<String, FatigueEntry.Snapshot> snapshot = fatigue.snapshotPlayer(playerId, true);
        if (snapshot.isEmpty()) {
            fatigue.evictPlayer(playerId);
            return;
        }
        CompletableFuture<Void> future = new CompletableFuture<>();
        pendingSaves.put(playerId, future);
        tasks.runAsync(() -> {
            try {
                storage.savePlayer(playerId, snapshot);
                fatigue.evictPlayer(playerId);
            } finally {
                pendingSaves.remove(playerId, future);
                future.complete(null);
            }
        });
    }
}
