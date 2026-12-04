package com.avatarswap;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.*;

/** Right Shift menu. Built only from vanilla buttons so it survives render API changes. */
public class AvatarScreen extends Screen {
    private static final int PER_PAGE = 8;

    private String target = null;   // null = everyone, otherwise a player name
    private int page = 0;

    public AvatarScreen() {
        super(Component.literal("Avatar Swap"));
    }

    private List<String> styles() {
        List<String> l = new ArrayList<>(List.of("none", "random"));
        l.addAll(Arrays.asList(AvatarManager.BUILT_IN));
        l.addAll(AvatarManager.listCustom());
        return l;
    }

    private List<String> targets() {
        List<String> l = new ArrayList<>();
        l.add(null);
        var conn = Minecraft.getInstance().getConnection();
        if (conn != null) {
            Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (PlayerInfo info : conn.getOnlinePlayers()) names.add(info.getProfile().name());
            String me = Minecraft.getInstance().player == null ? "" : Minecraft.getInstance().player.getName().getString();
            names.removeIf(n -> n.equalsIgnoreCase(me));
            l.addAll(names);
        }
        return l;
    }

    private String currentStyle() {
        var c = AvatarManager.config();
        if (target == null) return c.all == null ? "none" : c.all;
        return c.players.get(target.toLowerCase(Locale.ROOT));   // may be null = follows everyone
    }

    private static String pretty(String s) {
        if (s.equals("none")) return "Normal";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private Component label(String text, boolean selected) {
        Component c = Component.literal((selected ? "\u2714 " : "") + text);
        return selected ? c.copy().withStyle(ChatFormatting.GREEN) : c;
    }

    @Override
    protected void init() {
        int leftX = this.width / 2 - 160;
        int rightX = this.width / 2 + 10;
        int w = 150, h = 20, top = 54;

        // ----- left column: who + which avatar
        addRenderableWidget(Button.builder(
                Component.literal("Target: " + (target == null ? "Everyone" : target) + "  (click to change)"),
                b -> {
                    List<String> t = targets();
                    int i = t.indexOf(target);
                    target = t.get((i + 1) % t.size());
                    page = 0;
                    rebuildWidgets();
                }).bounds(leftX, 28, w, h).build());

        List<String> styles = styles();
        int pages = Math.max(1, (styles.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        String cur = currentStyle();

        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= styles.size()) break;
            String style = styles.get(idx);
            addRenderableWidget(Button.builder(label(pretty(style), style.equalsIgnoreCase(cur)), b -> {
                var c = AvatarManager.config();
                if (target == null) c.all = style;
                else c.players.put(target.toLowerCase(Locale.ROOT), style);
                AvatarManager.save();
                rebuildWidgets();
            }).bounds(leftX, top + i * 22, w, h).build());
        }

        int navY = top + PER_PAGE * 22;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            page = (page + pages - 1) % pages; rebuildWidgets();
        }).bounds(leftX, navY, 40, h).build());
        addRenderableWidget(Button.builder(Component.literal("Page " + (page + 1) + "/" + pages), b -> {})
                .bounds(leftX + 44, navY, 62, h).build()).active = false;
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            page = (page + 1) % pages; rebuildWidgets();
        }).bounds(leftX + 110, navY, 40, h).build());

        if (target != null) {
            addRenderableWidget(Button.builder(
                    label("Follow 'Everyone'", currentStyle() == null), b -> {
                AvatarManager.config().players.remove(target.toLowerCase(Locale.ROOT));
                AvatarManager.save();
                rebuildWidgets();
            }).bounds(leftX, navY + 22, w, h).build());
        }

        // ----- right column: favorite pickaxe
        addRenderableWidget(Button.builder(Component.literal("Favorite Pickaxe"), b -> {})
                .bounds(rightX, 28, w, h).build()).active = false;

        String pick = AvatarManager.config().pickaxe == null ? "none" : AvatarManager.config().pickaxe;
        for (int i = 0; i < AvatarManager.PICKAXES.length; i++) {
            String p = AvatarManager.PICKAXES[i];
            addRenderableWidget(Button.builder(
                    label(p.equals("none") ? "Normal (no change)" : pretty(p) + " Pickaxe", p.equals(pick)), b -> {
                AvatarManager.config().pickaxe = p;
                AvatarManager.save();
                rebuildWidgets();
            }).bounds(rightX, top + i * 22, w, h).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(rightX, navY, w, h).build());
    }
}
