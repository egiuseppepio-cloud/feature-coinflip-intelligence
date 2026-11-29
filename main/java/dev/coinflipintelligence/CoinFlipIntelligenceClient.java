package dev.coinflipintelligence;

import dev.coinflipintelligence.command.CoinFlipCommands;
import dev.coinflipintelligence.runtime.CoinFlipRuntime;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class CoinFlipIntelligenceClient implements ClientModInitializer {
    public static final String MOD_ID = "coinflip_intelligence";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static CoinFlipRuntime runtime;

    @Override
    public void onInitializeClient() {
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve("coinflip-intelligence");
        try {
            runtime = new CoinFlipRuntime(configDir);
        } catch (Exception exception) {
            LOGGER.error("Unable to initialize local storage", exception);
            runtime = CoinFlipRuntime.inMemoryFallback();
        }

        CoinFlipRuntime active = runtime;
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> active.onMessage(message.getString(), "game"));
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, boundChatType, timestamp) ->
                active.onMessage(message.getString(), "chat"));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> active.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> active.onDisconnect());
        ClientTickEvents.END_CLIENT_TICK.register(active::onTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                CoinFlipCommands.register(dispatcher, active));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(MOD_ID, "intelligence_hud"),
                (graphics, deltaTracker) -> {
                    if (!active.isHudVisible()) return;
                    Minecraft client = Minecraft.getInstance();
                    graphics.fill(6, 6, 236, 58, 0xA9000000);
                    graphics.outline(6, 6, 230, 52, 0xFF68758A);
                    graphics.text(client.font, "CoinFlip Intelligence | Minecraft 26.1", 13, 12, 0xFFFFFFFF, true);
                    graphics.text(client.font, active.hudSummary(), 13, 25, 0xFFE2E8F0, true);
                    graphics.text(client.font, active.hudPrediction(), 13, 38, 0xFFFFD166, true);
                }
        );
        LOGGER.info("CoinFlip Intelligence initialized for Minecraft 26.1");
    }
}
