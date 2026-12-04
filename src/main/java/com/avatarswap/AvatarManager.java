package com.avatarswap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class AvatarManager {
    public static final String[] BUILT_IN = {"alien", "alien2", "alien3"};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("avatarswap");
    private static final Path SKINS = DIR.resolve("skins");
    private static final Path CONFIG = DIR.resolve("config.json");

    public static class Config {
        /** style applied to everyone without a personal entry: "none", "random", "alien", or a file name */
        public String all = "none";
        /** lowercase player name -> style */
        public Map<String, String> players = new HashMap<>();
        /** favorite pickaxe look: "none", wooden, stone, copper, iron, golden, diamond, netherite */
        public String pickaxe = "none";
    }

    private static Config config = new Config();
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    private AvatarManager() {}

    public static void init() {
        try {
            Files.createDirectories(SKINS);
            if (Files.exists(CONFIG)) {
                Config c = GSON.fromJson(Files.readString(CONFIG), Config.class);
                if (c != null) config = c;
                if (config.players == null) config.players = new HashMap<>();
            }
        } catch (Exception e) {
            AvatarSwapClient.LOGGER.error("Could not load config", e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(DIR);
            Files.writeString(CONFIG, GSON.toJson(config));
        } catch (Exception e) {
            AvatarSwapClient.LOGGER.error("Could not save config", e);
        }
    }

    public static Config config() { return config; }

    public static final String[] PICKAXES = {"none", "wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};

    /** The item to draw in place of any pickaxe you hold, or null for normal. */
    public static net.minecraft.world.item.Item pickaxeItem() {
        String p = config.pickaxe == null ? "none" : config.pickaxe;
        return switch (p) {
            case "wooden" -> net.minecraft.world.item.Items.WOODEN_PICKAXE;
            case "stone" -> net.minecraft.world.item.Items.STONE_PICKAXE;
            case "copper" -> net.minecraft.world.item.Items.COPPER_PICKAXE;
            case "iron" -> net.minecraft.world.item.Items.IRON_PICKAXE;
            case "golden" -> net.minecraft.world.item.Items.GOLDEN_PICKAXE;
            case "diamond" -> net.minecraft.world.item.Items.DIAMOND_PICKAXE;
            case "netherite" -> net.minecraft.world.item.Items.NETHERITE_PICKAXE;
            default -> null;
        };
    }

    /** Returns the texture to show for this player, or null to leave them alone. */
    public static Identifier textureFor(String playerName) {
        String style = config.players.get(playerName.toLowerCase(Locale.ROOT));
        if (style == null) style = config.all;
        if (style == null || style.equalsIgnoreCase("none")) return null;

        if (style.equalsIgnoreCase("random")) {
            List<String> pool = new ArrayList<>(Arrays.asList(BUILT_IN));
            pool.addAll(listCustom());
            // stable per player so they don't flicker between skins
            style = pool.get(Math.floorMod(playerName.toLowerCase(Locale.ROOT).hashCode(), pool.size()));
        }
        return resolve(style);
    }

    public static List<String> listCustom() {
        List<String> out = new ArrayList<>();
        try (var s = Files.list(SKINS)) {
            s.filter(p -> p.toString().endsWith(".png"))
             .forEach(p -> out.add(p.getFileName().toString().replace(".png", "")));
        } catch (Exception ignored) {}
        Collections.sort(out);
        return out;
    }

    public static boolean exists(String style) {
        for (String b : BUILT_IN) if (b.equalsIgnoreCase(style)) return true;
        return style.equalsIgnoreCase("random") || style.equalsIgnoreCase("none")
                || Files.exists(SKINS.resolve(style + ".png"));
    }

    public static void clearCache() { CACHE.clear(); }

    private static Identifier resolve(String style) {
        String key = style.toLowerCase(Locale.ROOT);
        if (CACHE.containsKey(key)) return CACHE.get(key);

        Identifier id = null;
        for (String b : BUILT_IN) {
            if (b.equals(key)) {
                id = Identifier.fromNamespaceAndPath("avatarswap", "textures/skins/" + b + ".png");
            }
        }
        if (id == null) {
            Path file = SKINS.resolve(style + ".png");
            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    NativeImage img = NativeImage.read(in);
                    id = Identifier.fromNamespaceAndPath("avatarswap", "custom/" + key.replaceAll("[^a-z0-9_.-]", "_"));
                    Minecraft.getInstance().getTextureManager()
                            .register(id, new DynamicTexture(() -> "avatarswap " + key, img));
                } catch (Exception e) {
                    AvatarSwapClient.LOGGER.error("Bad skin file {}", file, e);
                }
            }
        }
        CACHE.put(key, id);
        return id;
    }
}
