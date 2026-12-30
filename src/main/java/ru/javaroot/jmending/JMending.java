package ru.javaroot.jmending;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import ru.javaroot.jmending.command.MendCommand;
import ru.javaroot.jmending.config.ConfigMigrator;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.config.Messages;
import ru.javaroot.jmending.hook.PapiHook;
import ru.javaroot.jmending.list.AnvilList;
import ru.javaroot.jmending.list.CatalystDropList;
import ru.javaroot.jmending.list.EntityOriginList;
import ru.javaroot.jmending.list.MendList;
import ru.javaroot.jmending.list.OrbMergeList;
import ru.javaroot.jmending.list.SessionList;
import ru.javaroot.jmending.list.VillagerTradeList;
import ru.javaroot.jmending.model.FatigueEntry;
import ru.javaroot.jmending.platform.TaskRunner;
import ru.javaroot.jmending.service.AnvilService;
import ru.javaroot.jmending.service.CatalystService;
import ru.javaroot.jmending.service.ChunkHeatService;
import ru.javaroot.jmending.service.FatigueService;
import ru.javaroot.jmending.service.FeedbackService;
import ru.javaroot.jmending.service.MendService;
import ru.javaroot.jmending.service.OrbTracker;
import ru.javaroot.jmending.service.RepairAccumulator;
import ru.javaroot.jmending.service.VillagerService;
import ru.javaroot.jmending.storage.FatigueStorage;
import ru.javaroot.jmending.storage.StorageBootstrap;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class JMending extends JavaPlugin {

    private TaskRunner tasks;
    private ConfigMigrator migrator;
    private MainConfig config;
    private Messages messages;
    private FatigueStorage storage;
    private FatigueService fatigue;
    private ChunkHeatService chunkHeat;
    private OrbTracker orbTracker;
    private RepairAccumulator accumulator;
    private MendService mendService;
    private CatalystService catalysts;
    private AnvilService anvil;
    private VillagerService villagers;
    private FeedbackService feedback;
    private EntityOriginList entityOriginList;
    private OrbMergeList orbMergeList;
    private MendList mendList;
    private CatalystDropList catalystDropList;
    private MendCommand mendCommand;
    private PapiHook papiHook;

    @Override
    public void onEnable() {
        this.tasks = new TaskRunner(this);
        this.migrator = new ConfigMigrator(getLogger());
        YamlConfiguration rawConfig = migrator.loadAndMigrate(this, "config.yml");
        YamlConfiguration rawMessages = migrator.loadAndMigrate(this, "messages.yml");
        this.config = new MainConfig(rawConfig);
        this.messages = new Messages(rawMessages);

        this.storage = StorageBootstrap.create(getDataFolder(), config.storage(), getLogger());
        this.fatigue = new FatigueService(config, System::currentTimeMillis);
        this.fatigue.loadGlobal(storage.loadGlobal());
        this.chunkHeat = new ChunkHeatService(config, System::currentTimeMillis);
        this.orbTracker = new OrbTracker(System::currentTimeMillis);
        this.accumulator = new RepairAccumulator();
        this.mendService = new MendService(config, fatigue, accumulator);
        this.catalysts = new CatalystService(this, config);
        this.anvil = new AnvilService(config, catalysts);
        this.villagers = new VillagerService(config);
        this.feedback = new FeedbackService(config, messages, System::currentTimeMillis);

        this.entityOriginList = new EntityOriginList(this, config, orbTracker, chunkHeat);
        this.orbMergeList = new OrbMergeList(
                config,
                entityOriginList.orbSourceKey(),
                entityOriginList.orbMultKey(),
                entityOriginList.orbReasonTagKey()
        );
        this.mendList = new MendList(
                config,
                entityOriginList.orbSourceKey(),
                entityOriginList.orbMultKey(),
                entityOriginList.orbReasonTagKey(),
                mendService,
                feedback
        );
        this.catalystDropList = new CatalystDropList(config, catalysts);

        PluginManager manager = getServer().getPluginManager();
        manager.registerEvents(entityOriginList, this);
        manager.registerEvents(orbMergeList, this);
        manager.registerEvents(mendList, this);
        manager.registerEvents(new SessionList(tasks, fatigue, storage, mendService, feedback), this);
        manager.registerEvents(new AnvilList(anvil, catalysts, tasks), this);
        manager.registerEvents(catalystDropList, this);
        manager.registerEvents(new VillagerTradeList(villagers), this);

        this.mendCommand = new MendCommand(
                messages,
                fatigue,
                mendService,
                feedback,
                catalysts,
                storage,
                tasks,
                this::reloadSettings
        );
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(mendCommand.build("jmend").build(), "Статистика и управление JMending", List.of("mend"));
        });

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.papiHook = new PapiHook(getPluginMeta().getVersion(), mendService, fatigue);
            this.papiHook.register();
        }

        tasks.runAsyncTimer(this::flushDirty, config.autosaveSeconds(), config.autosaveSeconds());
        tasks.runAsyncTimer(this::pruneTransient, 60L, 60L);
    }

    @Override
    public void onDisable() {
        if (papiHook != null) {
            papiHook.unregister();
        }
        if (tasks != null) {
            tasks.cancelAll();
        }
        if (fatigue != null && storage != null) {
            flushDirty();
            storage.close();
        }
        if (orbTracker != null) {
            orbTracker.clear();
        }
        if (chunkHeat != null) {
            chunkHeat.clear();
        }
        if (accumulator != null) {
            accumulator.clear();
        }
    }

    private void reloadSettings() {
        YamlConfiguration rawConfig = migrator.loadAndMigrate(this, "config.yml");
        YamlConfiguration rawMessages = migrator.loadAndMigrate(this, "messages.yml");
        this.config = new MainConfig(rawConfig);
        this.messages = new Messages(rawMessages);
        fatigue.updateConfig(config);
        chunkHeat.updateConfig(config);
        mendService.updateConfig(config);
        catalysts.updateConfig(config);
        anvil.updateConfig(config);
        villagers.updateConfig(config);
        feedback.update(config, messages);
        entityOriginList.updateConfig(config);
        orbMergeList.updateConfig(config);
        mendList.updateConfig(config);
        catalystDropList.updateConfig(config);
        mendCommand.updateMessages(messages);
    }

    private void flushDirty() {
        Map<String, FatigueEntry.Snapshot> globalSnap = fatigue.snapshotGlobal(true);
        if (!globalSnap.isEmpty()) {
            storage.saveGlobal(globalSnap);
            fatigue.markGlobalClean(globalSnap);
        }
        for (UUID playerId : fatigue.loadedPlayers()) {
            Map<String, FatigueEntry.Snapshot> playerSnap = fatigue.snapshotPlayer(playerId, true);
            if (!playerSnap.isEmpty()) {
                storage.savePlayer(playerId, playerSnap);
                fatigue.markPlayerClean(playerId, playerSnap);
            }
        }
    }

    private void pruneTransient() {
        orbTracker.prune();
        chunkHeat.prune();
    }
}
