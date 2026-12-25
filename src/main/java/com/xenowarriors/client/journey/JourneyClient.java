package com.xenowarriors.client.journey;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.JourneyActionPacket;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.journey.JourneyRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/** The client's copy of the Journey state (sent whole by the server whenever it changes). */
public final class JourneyClient {
    private JourneyClient() {}

    public static CompoundTag state = new CompoundTag();
    private static final java.util.Map<CompoundTag, com.xenowarriors.you.YouSlot> HEADS = com.xenowarriors.client.ClientReset.track(new java.util.HashMap<>());

    public static boolean active() { return state.getBoolean("active"); }
    public static int phase() { return state.getInt("phase"); }

    /**
     * A member and their picks. Picks are codes: a show character's ordinal, or Journey.OWN + the slot of one of that
     * member's own created characters ("own" has those characters' names, colours, skins and races).
     */
    public record Member(int index, String name, boolean me, boolean ready, boolean out, int active, int score, List<Integer> picks, List<Integer> chosen,
                         CompoundTag hp, CompoundTag own, ListTag mine) {
        public static boolean isOwn(int code) { return code >= com.xenowarriors.journey.Journey.OWN; }
        private CompoundTag ownTag(int code) {
            if (own.contains(String.valueOf(code))) return own.getCompound(String.valueOf(code));
            for (int i = 0; i < mine.size(); i++) if (com.xenowarriors.journey.Journey.OWN + mine.getCompound(i).getInt("slot") == code) return mine.getCompound(i);
            return new CompoundTag();
        }
        public CharacterType type(int code) { return isOwn(code) ? CharacterType.YOU : JourneyClient.type(code); }
        public String name(int code) { if (!isOwn(code)) return type(code).getDisplayName().getString(); String n = ownTag(code).getString("name"); return n.isEmpty() ? "Your character" : n; }
        public int color(int code) { return isOwn(code) ? ownTag(code).getInt("color") & 0xFFFFFF : type(code).getColor() & 0xFFFFFF; }
        public com.xenowarriors.character.Race race(int code) {
            if (!isOwn(code)) return type(code).race();
            var v = com.xenowarriors.character.Race.values(); int r = ownTag(code).getInt("race");
            return r >= 0 && r < v.length ? v[r] : com.xenowarriors.character.Race.HUMAN;
        }
        public boolean fits(JourneyRules.Rule rule, int code) { return isOwn(code) ? rule.fitsOwn(race(code)) : rule.fits(type(code)); }
        /** A character's health in the run (0 = down, -1 = not in the party). */
        public float hp(int code) { String k = String.valueOf(code); return hp.contains(k) ? hp.getFloat(k) : -1F; }
        /** What the shop's "who" is for this character. */
        public int who(int code) { return index * com.xenowarriors.journey.Journey.WHO + code; }
        /** Their head: a show character as you, your own character in its skin. */
        public void face(GuiGraphics g, int code, int x, int y, int size) {
            if (!isOwn(code)) { JourneyScreen.face(g, type(code), x, y, size); return; }
            com.xenowarriors.client.you.YouSlotsScreen.face(g, x, y, size, color(code), HEADS.computeIfAbsent(ownTag(code).getCompound("look"), com.xenowarriors.you.YouSlot::load), me ? code - com.xenowarriors.journey.Journey.OWN : com.xenowarriors.client.compat.DmzSlotLooks.NEW);
        }
        /** Your own created characters you could bring (the lobby, for you only). */
        public List<CompoundTag> mineList() { List<CompoundTag> l = new ArrayList<>(); for (int i = 0; i < mine.size(); i++) l.add(mine.getCompound(i)); return l; }
    }

    public static List<Member> members() {
        List<Member> out = new ArrayList<>();
        ListTag l = state.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompound(i);
            out.add(new Member(i, t.getString("name"), t.getBoolean("me"), t.getBoolean("ready"), t.getBoolean("out"), t.getInt("active"), t.getInt("score"),
                    ints(t.getIntArray("picks")), ints(t.getIntArray("chosen")), t.getCompound("hp"), t.getCompound("own"), t.getList("mine", Tag.TAG_COMPOUND)));
        }
        return out;
    }

    public static Member me() { for (Member m : members()) if (m.me()) return m; return null; }
    public static Member partner() { for (Member m : members()) if (!m.me()) return m; return null; }

    public static CharacterType type(int i) { CharacterType[] v = CharacterType.values(); return i >= 0 && i < v.length ? v[i] : CharacterType.NONE; }
    private static List<Integer> ints(int[] a) { List<Integer> l = new ArrayList<>(); for (int i : a) l.add(i); return l; }

    public static void act(int action, int a, int b) { ModNetwork.sendToServer(new JourneyActionPacket(action, a, b)); }

    public static void receive(CompoundTag t, int open) {
        state = t;
        Minecraft mc = Minecraft.getInstance();
        if (!active()) { if (mc.screen instanceof JourneyScreen) mc.setScreen(null); return; }
        switch (open) {
            case 1 -> mc.setScreen(new JourneyLobbyScreen());
            case 2 -> mc.setScreen(new JourneyTeamScreen());
            case 3 -> mc.setScreen(new JourneyMenuScreen(false));
            case 4 -> mc.setScreen(new JourneyMenuScreen(true));
            default -> {
                // a screen that no longer fits what's happening closes
                if (mc.screen instanceof JourneyLobbyScreen && phase() != 0) mc.setScreen(null);
                if (mc.screen instanceof JourneyTeamScreen && phase() != 2) mc.setScreen(null);
            }
        }
    }
}
