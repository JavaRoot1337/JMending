package ru.javaroot.jmending.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.javaroot.jmending.config.Messages;
import ru.javaroot.jmending.model.MendResult;
import ru.javaroot.jmending.platform.TaskRunner;
import ru.javaroot.jmending.service.CatalystService;
import ru.javaroot.jmending.service.FatigueService;
import ru.javaroot.jmending.service.FeedbackService;
import ru.javaroot.jmending.service.MendService;
import ru.javaroot.jmending.storage.FatigueStorage;
import ru.javaroot.jmending.text.TextFormatter;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class MendCommand {

    private final FatigueService fatigue;
    private final MendService mendService;
    private final FeedbackService feedback;
    private final CatalystService catalysts;
    private final FatigueStorage storage;
    private final TaskRunner tasks;
    private final Runnable reloadAction;
    private volatile Messages messages;

    public MendCommand(
            Messages messages,
            FatigueService fatigue,
            MendService mendService,
            FeedbackService feedback,
            CatalystService catalysts,
            FatigueStorage storage,
            TaskRunner tasks,
            Runnable reloadAction
    ) {
        this.messages = messages;
        this.fatigue = fatigue;
        this.mendService = mendService;
        this.feedback = feedback;
        this.catalysts = catalysts;
        this.storage = storage;
        this.tasks = tasks;
        this.reloadAction = reloadAction;
    }

    public void updateMessages(Messages messages) {
        this.messages = messages;
    }

    public LiteralArgumentBuilder<CommandSourceStack> build(String name) {
        return Commands.literal(name)
                .requires(source -> source.getSender().hasPermission("jmending.use"))
                .executes(ctx -> showStats(ctx.getSource().getSender()))
                .then(Commands.literal("top")
                        .requires(source -> source.getSender().hasPermission("jmending.admin"))
                        .executes(ctx -> showTop(ctx.getSource().getSender())))
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("jmending.admin"))
                        .executes(ctx -> reload(ctx.getSource().getSender())))
                .then(Commands.literal("reset")
                        .requires(source -> source.getSender().hasPermission("jmending.admin"))
                        .then(Commands.argument("target", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
                                    if ("all".startsWith(rem)) {
                                        builder.suggest("all");
                                    }
                                    for (Player player : Bukkit.getOnlinePlayers()) {
                                        if (player.getName().toLowerCase(Locale.ROOT).startsWith(rem)) {
                                            builder.suggest(player.getName());
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> reset(
                                        ctx.getSource().getSender(),
                                        StringArgumentType.getString(ctx, "target"),
                                        null
                                ))
                                .then(Commands.argument("source", StringArgumentType.word())
                                        .executes(ctx -> reset(
                                                ctx.getSource().getSender(),
                                                StringArgumentType.getString(ctx, "target"),
                                                StringArgumentType.getString(ctx, "source")
                                        )))))
                .then(Commands.literal("give")
                        .requires(source -> source.getSender().hasPermission("jmending.admin"))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
                                    for (Player player : Bukkit.getOnlinePlayers()) {
                                        if (player.getName().toLowerCase(Locale.ROOT).startsWith(rem)) {
                                            builder.suggest(player.getName());
                                        }
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> give(
                                        ctx.getSource().getSender(),
                                        StringArgumentType.getString(ctx, "player"),
                                        1
                                ))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> give(
                                                ctx.getSource().getSender(),
                                                StringArgumentType.getString(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "amount")
                                        )))));
    }

    private int showStats(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextFormatter.format(messages.onlyPlayers));
            return Command.SINGLE_SUCCESS;
        }
        List<FatigueService.SourceStatus> statuses = fatigue.playerStatuses(player.getUniqueId());
        MendResult last = mendService.lastResult(player.getUniqueId());
        sender.sendMessage(TextFormatter.format(messages.statsHeader));
        if (last != null) {
            sender.sendMessage(TextFormatter.format(
                    messages.statsLast,
                    "source", feedback.prettySource(last.sourceKey()),
                    "percent", String.valueOf(last.percent())
            ));
        }
        if (statuses.isEmpty()) {
            sender.sendMessage(TextFormatter.format(messages.statsEmpty));
            return Command.SINGLE_SUCCESS;
        }
        int shown = Math.min(8, statuses.size());
        for (int i = 0; i < shown; i++) {
            FatigueService.SourceStatus status = statuses.get(i);
            sender.sendMessage(TextFormatter.format(
                    messages.statsLine,
                    "source", feedback.prettySource(status.sourceKey()),
                    "percent", String.valueOf(status.percent()),
                    "count", String.format(Locale.ROOT, "%.1f", status.count())
            ));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int showTop(CommandSender sender) {
        List<FatigueService.SourceStatus> top = fatigue.topGlobal(10);
        sender.sendMessage(TextFormatter.format(messages.topHeader));
        if (top.isEmpty()) {
            sender.sendMessage(TextFormatter.format(messages.topEmpty));
            return Command.SINGLE_SUCCESS;
        }
        for (FatigueService.SourceStatus status : top) {
            sender.sendMessage(TextFormatter.format(
                    messages.topLine,
                    "source", feedback.prettySource(status.sourceKey()),
                    "percent", String.valueOf(status.percent()),
                    "count", String.format(Locale.ROOT, "%.1f", status.count())
            ));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int reset(CommandSender sender, String targetName, String sourceKey) {
        if ("all".equalsIgnoreCase(targetName)) {
            fatigue.resetAll(sourceKey);
            if (sourceKey == null) {
                tasks.runAsync(storage::deleteAll);
            }
            sender.sendMessage(TextFormatter.format(messages.resetAll));
            return Command.SINGLE_SUCCESS;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            sender.sendMessage(TextFormatter.format(messages.playerNotFound));
            return Command.SINGLE_SUCCESS;
        }
        UUID id = target.getUniqueId();
        fatigue.resetPlayer(id, sourceKey);
        if (sourceKey == null) {
            tasks.runAsync(() -> storage.deletePlayer(id));
        }
        sender.sendMessage(TextFormatter.format(messages.resetPlayer, "player", target.getName()));
        return Command.SINGLE_SUCCESS;
    }

    private int give(CommandSender sender, String playerName, int amount) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null) {
            sender.sendMessage(TextFormatter.format(messages.playerNotFound));
            return Command.SINGLE_SUCCESS;
        }
        tasks.runAtEntity(target, () -> {
            ItemStack item = catalysts.create(amount);
            Map<Integer, ItemStack> overflow = target.getInventory().addItem(item);
            for (ItemStack extra : overflow.values()) {
                target.getWorld().dropItemNaturally(target.getLocation(), extra);
            }
            target.sendMessage(TextFormatter.format(messages.receiveCatalyst, "amount", String.valueOf(amount)));
        });
        sender.sendMessage(TextFormatter.format(
                messages.giveCatalyst,
                "player", target.getName(),
                "amount", String.valueOf(amount)
        ));
        return Command.SINGLE_SUCCESS;
    }

    private int reload(CommandSender sender) {
        reloadAction.run();
        sender.sendMessage(TextFormatter.format(messages.reloaded));
        return Command.SINGLE_SUCCESS;
    }
}
