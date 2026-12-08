package com.xenowarriors;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The mod's messages to a player that used to land in chat show as pop-ups (the left-side news cards, PopupFeed)
 * instead - chat stays for players. Kept in chat: anything with a link or a button to click, command feedback, and
 * very long text. (The client's "news in chat" setting still puts them in chat for whoever wants that.)
 */
public final class ModChat {
    private ModChat() {}

    /** (Tests) messages turned into pop-ups. */
    public static int popped;
    /** Off: everything goes to chat as before. */
    public static boolean enabled = true;
    private static final int MAX = 110, MAX_CARDS = 4;
    private static final StackWalker WALK = StackWalker.getInstance();

    /** Sent by this mod (not a command's reply)? */
    static boolean fromMod() {
        return WALK.walk(s -> {
            boolean mod = false;
            for (var f : (Iterable<StackWalker.StackFrame>) s.limit(14)::iterator) {
                String c = f.getClassName();
                if (c.startsWith("com.mojang.brigadier") || c.equals("net.minecraft.commands.CommandSourceStack")) return false;
                if (c.startsWith("com.xenowarriors.") && !c.startsWith("com.xenowarriors.mixin") && !c.equals(ModChat.class.getName())) mod = true;
            }
            return mod;
        });
    }

    static boolean clickable(Component c) {
        Optional<Boolean> hit = c.visit((Style st, String t) -> st.getClickEvent() != null ? Optional.of(true) : Optional.empty(), Style.EMPTY);
        return hit.isPresent();
    }

    public static boolean toPopup(ServerPlayer p, Component c) {
        if (!enabled || p instanceof net.minecraftforge.common.util.FakePlayer || c == null) return false;
        String text = c.getString().trim();
        if (text.isEmpty() || text.length() > MAX * MAX_CARDS || clickable(c) || !fromMod()) return false;
        var col = c.getStyle().getColor();
        if (col == null) for (Component k : c.getSiblings()) if (k.getStyle().getColor() != null) { col = k.getStyle().getColor(); break; }
        String face = "aqua";
        if (col != null) for (net.minecraft.ChatFormatting f : net.minecraft.ChatFormatting.values()) if (f.isColor() && f.getColor() != null && f.getColor() == col.getValue()) face = f.getName();
        for (String part : split(text))
            com.xenowarriors.network.PopupPacket.send(p, com.xenowarriors.network.PopupPacket.MSG, p.getUUID(), com.xenowarriors.character.ModCapabilities.getType(p).ordinal(), -1, "", part, face);
        popped++;
        return true;
    }

    /** Into pieces of at most {@value #MAX} characters, at spaces. */
    static List<String> split(String t) {
        List<String> out = new ArrayList<>();
        while (t.length() > MAX) {
            int cut = t.lastIndexOf(' ', MAX);
            if (cut < MAX / 2) cut = MAX;
            out.add(t.substring(0, cut).trim());
            t = t.substring(cut).trim();
        }
        if (!t.isEmpty()) out.add(t);
        return out;
    }
}
