package com.avatarswap;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class AvatarSwapClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("avatarswap");

    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        AvatarManager.init();

        // Right Shift opens the menu (rebindable in Controls)
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("avatarswap", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.avatarswap.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                if (mc.screen == null) mc.setScreenAndShow(new AvatarScreen());
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("avatar")
                // /avatar all <style>   (alien, alien2, alien3, random, none, or your file name)
                .then(literal("all").then(argument("style", StringArgumentType.word()).executes(c -> {
                    String style = StringArgumentType.getString(c, "style");
                    if (!AvatarManager.exists(style)) return unknown(c.getSource(), style);
                    AvatarManager.config().all = style.toLowerCase(Locale.ROOT);
                    AvatarManager.save();
                    msg(c.getSource(), "Everyone now shows as: " + style);
                    return 1;
                })))
                // /avatar set <player> <style>
                .then(literal("set").then(argument("player", StringArgumentType.word())
                    .then(argument("style", StringArgumentType.word()).executes(c -> {
                        String p = StringArgumentType.getString(c, "player");
                        String style = StringArgumentType.getString(c, "style");
                        if (!AvatarManager.exists(style)) return unknown(c.getSource(), style);
                        AvatarManager.config().players.put(p.toLowerCase(Locale.ROOT), style.toLowerCase(Locale.ROOT));
                        AvatarManager.save();
                        msg(c.getSource(), p + " now shows as: " + style);
                        return 1;
                    }))))
                // /avatar clear <player>
                .then(literal("clear").then(argument("player", StringArgumentType.word()).executes(c -> {
                    String p = StringArgumentType.getString(c, "player");
                    AvatarManager.config().players.remove(p.toLowerCase(Locale.ROOT));
                    AvatarManager.save();
                    msg(c.getSource(), p + " reset.");
                    return 1;
                })))
                // /avatar reset  -> everyone back to normal
                .then(literal("reset").executes(c -> {
                    AvatarManager.config().all = "none";
                    AvatarManager.config().players.clear();
                    AvatarManager.save();
                    msg(c.getSource(), "All avatars reset.");
                    return 1;
                }))
                // /avatar reload -> re-read skin PNGs after you drop new ones in
                .then(literal("reload").executes(c -> {
                    AvatarManager.clearCache();
                    AvatarManager.init();
                    msg(c.getSource(), "Reloaded.");
                    return 1;
                }))
                // /avatar list
                .then(literal("list").executes(c -> {
                    msg(c.getSource(), "Built-in: alien, alien2, alien3, random, none");
                    msg(c.getSource(), "Your skins: " + AvatarManager.listCustom());
                    return 1;
                }))
            ));
    }

    private static int unknown(FabricClientCommandSource s, String style) {
        msg(s, "Unknown style '" + style + "'. Use /avatar list.");
        return 0;
    }

    private static void msg(FabricClientCommandSource s, String text) {
        s.sendFeedback(Component.literal("[AvatarSwap] " + text));
    }
}
