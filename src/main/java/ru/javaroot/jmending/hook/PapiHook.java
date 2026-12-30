package ru.javaroot.jmending.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.service.FatigueService;
import ru.javaroot.jmending.service.MendService;

import java.util.Locale;
import java.util.UUID;

public final class PapiHook extends PlaceholderExpansion {

    private final String version;
    private final MendService mendService;
    private final FatigueService fatigue;

    public PapiHook(String version, MendService mendService, FatigueService fatigue) {
        this.version = version;
        this.mendService = mendService;
        this.fatigue = fatigue;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "jmending";
    }

    @Override
    public @NotNull String getAuthor() {
        return "JavaRoot";
    }

    @Override
    public @NotNull String getVersion() {
        return version;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String lower = params.toLowerCase(Locale.ROOT);
        if (lower.equals("last_mult")) {
            if (player == null) {
                return "100";
            }
            MendResult last = mendService.lastResult(player.getUniqueId());
            return last == null ? "100" : String.valueOf(last.percent());
        }
        if (lower.startsWith("fatigue_")) {
            if (player == null) {
                return "100";
            }
            String source = params.substring(8);
            UUID id = player.getUniqueId();
            return String.valueOf((int) Math.round(fatigue.playerMultiplier(id, source) * 100.0));
        }
        if (lower.startsWith("global_")) {
            String source = params.substring(7);
            return String.valueOf((int) Math.round(fatigue.globalMultiplier(source) * 100.0));
        }
        return null;
    }
}
