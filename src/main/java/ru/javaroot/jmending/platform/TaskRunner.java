package ru.javaroot.jmending.platform;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;

public final class TaskRunner {

    private final JavaPlugin plug;

    public TaskRunner(JavaPlugin plug) {
        this.plug = plug;
    }

    public void runAsync(Runnable action) {
        Bukkit.getAsyncScheduler().runNow(plug, task -> action.run());
    }

    public ScheduledTask runAsyncTimer(Runnable action, long initialSeconds, long periodSeconds) {
        return Bukkit.getAsyncScheduler().runAtFixedRate(
                plug,
                task -> action.run(),
                initialSeconds,
                periodSeconds,
                TimeUnit.SECONDS
        );
    }

    public void runGlobal(Runnable action) {
        Bukkit.getGlobalRegionScheduler().run(plug, task -> action.run());
    }

    public void runAtEntity(Entity entity, Runnable action) {
        entity.getScheduler().run(plug, task -> action.run(), null);
    }

    public void runAtEntityLater(Entity entity, Runnable action, long delayTicks) {
        entity.getScheduler().runDelayed(plug, task -> action.run(), null, Math.max(1L, delayTicks));
    }

    public void runAtLocation(Location location, Runnable action) {
        Bukkit.getRegionScheduler().run(plug, location, task -> action.run());
    }

    public void cancelAll() {
        Bukkit.getAsyncScheduler().cancelTasks(plug);
        Bukkit.getGlobalRegionScheduler().cancelTasks(plug);
    }
}
