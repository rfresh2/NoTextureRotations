package com.ntr;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.ntr.config.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class NoTextureRotations implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("NoTextureRotations");
    public static final ConfigHandler config = getConfigHandler();
    public static final SecureRandom secureRandom = new SecureRandom();
    public static final int randomOffsetBound = 1_000_000;
    public static final LoadingCache<Long, Integer> randomOffsetByChunkCache = CacheBuilder.newBuilder()
        .maximumSize(1000)
        .build(CacheLoader.from(NoTextureRotations::generateStableRandomOffset));
    public static final ThreadLocal<Boolean> inClientLevelTick = ThreadLocal.withInitial(() -> false);

    public static int generateStableRandomOffset() {
        return secureRandom.nextInt(-randomOffsetBound, randomOffsetBound);
    }

    @Override
    public void onInitializeClient() {
        config.load();
        if (config.getConfig().mode == null) {
            // can happen if the file contained an unknown mode string for whatever reason
            config.getConfig().mode = Config.Mode.NO_ROTATIONS;
        }
        ClientTickEvents.START_WORLD_TICK.register(level -> inClientLevelTick.set(true));
        ClientTickEvents.END_WORLD_TICK.register(level -> inClientLevelTick.set(false));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("ntr:toggleTextureRotations").executes(c -> {
                config.getConfig().disableTextureRotations = !config.getConfig().disableTextureRotations;
                Minecraft.getInstance().levelRenderer.allChanged();
                c.getSource().sendFeedback(Component.translatable(
                    "ntr.command.response",
                    Component.translatable("ntr.command.toggleTextureRotations",
                        config.getConfig().disableTextureRotations
                            ? Component.translatable("ntr.command.disabled")
                            : Component.translatable("ntr.command.enabled")))
                );
                return 1;
            }));
            dispatcher.register(literal("ntr:toggleOffsets").executes(c -> {
                config.getConfig().disableOffsets = !config.getConfig().disableOffsets;
                Minecraft.getInstance().levelRenderer.allChanged();
                c.getSource().sendFeedback(Component.translatable(
                    "ntr.command.response",
                    Component.translatable("ntr.command.toggleOffsets",
                        config.getConfig().disableOffsets
                            ? Component.translatable("ntr.command.disabled")
                            : Component.translatable("ntr.command.enabled")))
                );
                return 1;
            }));
        });
    }

    private static ConfigHandler getConfigHandler() {
        return YACLConfigHelper.isYACLPresent()
            ? new YACLConfigHandler()
            : new GSONConfigHandler();
    }
}
