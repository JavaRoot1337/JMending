package ru.javaroot.jmending.list;

import com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import ru.javaroot.jmending.config.MainConfig;
import ru.javaroot.jmending.model.SourceKey;
import ru.javaroot.jmending.service.OrbTracker;

public final class OrbMergeList implements Listener {

    private final NamespacedKey orbSourceKey;
    private final NamespacedKey orbMultKey;
    private final NamespacedKey orbReasonTagKey;
    private volatile MainConfig config;

    public OrbMergeList(
            MainConfig config,
            NamespacedKey orbSourceKey,
            NamespacedKey orbMultKey,
            NamespacedKey orbReasonTagKey
    ) {
        this.config = config;
        this.orbSourceKey = orbSourceKey;
        this.orbMultKey = orbMultKey;
        this.orbReasonTagKey = orbReasonTagKey;
    }

    public void updateConfig(MainConfig config) {
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOrbMerge(ExperienceOrbMergeEvent event) {
        ExperienceOrb target = event.getMergeTarget();
        ExperienceOrb source = event.getMergeSource();
        PersistentDataContainer targetPdc = target.getPersistentDataContainer();
        PersistentDataContainer sourcePdc = source.getPersistentDataContainer();

        String targetKey = readString(targetPdc, orbSourceKey, SourceKey.UNKNOWN);
        String sourceKey = readString(sourcePdc, orbSourceKey, SourceKey.UNKNOWN);
        double targetMult = readDouble(targetPdc, orbMultKey, 1.0);
        double sourceMult = readDouble(sourcePdc, orbMultKey, 1.0);
        String targetTag = readString(targetPdc, orbReasonTagKey, "normal");
        String sourceTag = readString(sourcePdc, orbReasonTagKey, "normal");

        double mergedMult = OrbTracker.mergeMultiplier(
                target.getExperience(),
                targetMult,
                source.getExperience(),
                sourceMult,
                config.mergeStrategy()
        );
        String mergedKey = OrbTracker.mergeSourceKey(targetKey, targetMult, sourceKey, sourceMult);
        String mergedTag = sourceMult < targetMult ? sourceTag : targetTag;

        targetPdc.set(orbSourceKey, PersistentDataType.STRING, mergedKey);
        targetPdc.set(orbMultKey, PersistentDataType.DOUBLE, mergedMult);
        targetPdc.set(orbReasonTagKey, PersistentDataType.STRING, mergedTag);
    }

    private static String readString(PersistentDataContainer pdc, NamespacedKey key, String fallback) {
        String value = pdc.get(key, PersistentDataType.STRING);
        return value == null ? fallback : value;
    }

    private static double readDouble(PersistentDataContainer pdc, NamespacedKey key, double fallback) {
        Double value = pdc.get(key, PersistentDataType.DOUBLE);
        return value == null || !Double.isFinite(value) ? fallback : value;
    }
}
