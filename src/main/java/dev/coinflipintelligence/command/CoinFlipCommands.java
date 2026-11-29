package dev.coinflipintelligence.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.coinflipintelligence.runtime.CoinFlipRuntime;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

public final class CoinFlipCommands {
    private static final String ROOT = "coinflipintel";

    private CoinFlipCommands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CoinFlipRuntime runtime) {
        dispatcher.register(ClientCommands.literal(ROOT)
                .executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                            "CoinFlip Intelligence 26.1 | /coinflipintel stats | /coinflipintel prediction | /coinflipintel plugin | /coinflipintel history | /coinflipintel hud | /coinflipintel export | /coinflipintel reset | /coinflipintel players | /coinflipintel player <nickname>"));
                    return 1;
                })
                .then(ClientCommands.literal("stats").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.statsSummary()));
                    return 1;
                }))
                .then(ClientCommands.literal("players").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.playersSummary()));
                    return 1;
                }))
                .then(ClientCommands.literal("player")
                        .then(ClientCommands.argument("nickname", StringArgumentType.word()).executes(context -> {
                            String nickname = StringArgumentType.getString(context, "nickname");
                            context.getSource().sendFeedback(Component.literal(runtime.playerStreakSummary(nickname)));
                            return 1;
                        })))
                .then(ClientCommands.literal("prediction").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.createPrediction()));
                    return 1;
                }))
                .then(ClientCommands.literal("plugin").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.pluginSummary()));
                    return 1;
                }))
                .then(ClientCommands.literal("history").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.historySummary()));
                    return 1;
                }))
                .then(ClientCommands.literal("hud").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                            "HUD " + (runtime.toggleHud() ? "attivo" : "nascosto") + "."));
                    return 1;
                }))
                .then(ClientCommands.literal("export").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.exportData()));
                    return 1;
                }))
                .then(ClientCommands.literal("reset").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(runtime.resetData()));
                    return 1;
                }))
        );
    }
}
