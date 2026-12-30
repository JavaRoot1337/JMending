package ru.javaroot.jmending.service;

import org.bukkit.entity.Player;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.config.Messages;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.text.TextFormatter;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class FeedbackService {

    private final ConcurrentHashMap<UUID, Long> lastSent = new ConcurrentHashMap<>();
    private final LongSupplier clock;
    private volatile MainConfig config;
    private volatile Messages messages;

    public FeedbackService(MainConfig config, Messages messages, LongSupplier clock) {
        this.config = config;
        this.messages = messages;
        this.clock = clock;
    }

    public void update(MainConfig config, Messages messages) {
        this.config = config;
        this.messages = messages;
    }

    public void notifyMend(Player player, MendResult result) {
        MainConfig.FeedbackSettings settings = config.feedback();
        if (!settings.actionbarEnabled()) {
            return;
        }
        boolean weak = result.finalMultiplier() < settings.warnBelowMultiplier();
        boolean boost = result.finalMultiplier() > 1.05;
        if (!weak && !boost) {
            return;
        }
        long now = clock.getAsLong();
        UUID id = player.getUniqueId();
        Long previous = lastSent.get(id);
        if (previous != null && now - previous < settings.throttleMs()) {
            return;
        }
        lastSent.put(id, now);
        String sourceName = prettySource(result.sourceKey());
        if (weak) {
            player.sendActionBar(TextFormatter.format(
                    messages.actionbarWeak,
                    "source", sourceName,
                    "percent", String.valueOf(result.percent()),
                    "reason", localizedReason(result.reasonTag())
            ));
        } else {
            player.sendActionBar(TextFormatter.format(
                    messages.actionbarBoost,
                    "source", sourceName,
                    "percent", String.valueOf(result.percent())
            ));
        }
    }

    public void clearPlayer(UUID playerId) {
        lastSent.remove(playerId);
    }

    public String prettySource(String sourceKey) {
        if (sourceKey == null) {
            return "OTHER";
        }
        if (sourceKey.startsWith("ENTITY:")) {
            return sourceKey.substring(7).toLowerCase().replace('_', ' ');
        }
        return sourceKey.toLowerCase().replace('_', ' ');
    }

    private String localizedReason(String tag) {
        if (tag == null) {
            return messages.reasonSource;
        }
        return switch (tag) {
            case "crowd" -> messages.reasonCrowd;
            case "hotspot" -> messages.reasonHotspot;
            case "fatigue" -> messages.reasonFatigue;
            default -> messages.reasonSource;
        };
    }
}
