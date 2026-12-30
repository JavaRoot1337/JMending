package ru.javaroot.jmending.config;

import org.bukkit.configuration.file.FileConfiguration;

public final class Messages {

    public final String actionbarWeak;
    public final String actionbarBoost;
    public final String statsHeader;
    public final String statsLine;
    public final String statsEmpty;
    public final String statsLast;
    public final String topHeader;
    public final String topLine;
    public final String topEmpty;
    public final String resetPlayer;
    public final String resetAll;
    public final String giveCatalyst;
    public final String receiveCatalyst;
    public final String reloaded;
    public final String noPermission;
    public final String playerNotFound;
    public final String usage;
    public final String onlyPlayers;
    public final String reasonCrowd;
    public final String reasonHotspot;
    public final String reasonFatigue;
    public final String reasonSource;

    public Messages(FileConfiguration raw) {
        this.actionbarWeak = raw.getString("actionbar.weak", "&7Починка ослаблена: &f%source% &7- &c%percent%% &7(%reason%)");
        this.actionbarBoost = raw.getString("actionbar.boost", "&7Усиленная починка: &f%source% &7- &a%percent%%");
        this.statsHeader = raw.getString("stats.header", "&fТекущая починка по источникам:");
        this.statsLine = raw.getString("stats.line", "&7- &f%source%&7: &e%percent%% &7(усталость: %count%)");
        this.statsEmpty = raw.getString("stats.empty", "&7Все источники сейчас на &a100%&7.");
        this.statsLast = raw.getString("stats.last", "&7Последнее срабатывание: &f%source% &7- &e%percent%%");
        this.topHeader = raw.getString("top.header", "&fСамые выжженные источники:");
        this.topLine = raw.getString("top.line", "&7- &f%source%&7: &c%percent%% &7(счётчик: %count%)");
        this.topEmpty = raw.getString("top.empty", "&7Глобальной усталости пока нет.");
        this.resetPlayer = raw.getString("admin.reset-player", "&aУсталость игрока &f%player% &aсброшена.");
        this.resetAll = raw.getString("admin.reset-all", "&aВся усталость сброшена.");
        this.giveCatalyst = raw.getString("admin.give-catalyst", "&aВыдано &f%amount% &aядер починки игроку &f%player%&a.");
        this.receiveCatalyst = raw.getString("admin.receive-catalyst", "&aПолучено &f%amount% &aядер починки.");
        this.reloaded = raw.getString("admin.reloaded", "&aКонфиг JMending перезагружен.");
        this.noPermission = raw.getString("errors.no-permission", "&cНедостаточно прав.");
        this.playerNotFound = raw.getString("errors.player-not-found", "&cИгрок не найден в сети.");
        this.onlyPlayers = raw.getString("errors.only-players", "&cКоманда доступна только игроку.");
        this.usage = raw.getString("errors.usage", "&7Использование: &f/jmend [top|reset|give|reload]");
        this.reasonCrowd = raw.getString("reasons.crowd", "ферма/толпа");
        this.reasonHotspot = raw.getString("reasons.hotspot", "выжженный чанк");
        this.reasonFatigue = raw.getString("reasons.fatigue", "усталость");
        this.reasonSource = raw.getString("reasons.source", "слабый источник");
    }
}
