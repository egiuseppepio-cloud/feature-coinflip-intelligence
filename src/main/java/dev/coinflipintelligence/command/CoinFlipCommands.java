package dev.coinflipintelligence.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.coinflipintelligence.runtime.CoinFlipRuntime;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

public final class CoinFlipCommands {
    private CoinFlipCommands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CoinFlipRuntime runtime) {
        dispatcher.register(ClientCommandManager.literal("cf")
                .executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                            "CoinFlip Intelligence 26.1 | /cf stats | /cf prediction | /cf plugin | /cf history | /cf hud | /cf export | /cf reset"));
                    return 1;
                })
                .then(ClientCommandManager.literal("stats").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.statsSummary()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("prediction").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.createPrediction()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("plugin").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.pluginSummary()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("history").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.historySummary()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("hud").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                            "HUD " + (runtime.toggleHud() ? "attivo" : "nascosto") + "."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("export").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.exportData()));
                    return 1;
                }))
                .then(ClientCommandManager.literal("reset").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.resetData()));
                    return 1;
                }))
        );
    }
}
