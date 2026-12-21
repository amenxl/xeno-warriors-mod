package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.stats.Stat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A story mission's awards: who did the most damage to its enemies (MVP - MVB when it's a bot), who took the most hits
 * from them, and who healed teammates the most (healing skills and revives). At the end each award gives bonus XP
 * (spread over Attack, Defense and Speed): more for a harder mission, a harder difficulty, and a bigger party.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryAwards {
    private StoryAwards() {}

    /** XP on harder difficulties (Story, Normal, Hard, Very Hard, Xeno) - for everything earned in a mission and its awards. */
    public static final float[] DIFF_XP = {1.0F, 1.25F, 1.6F, 2.0F, 3.0F};
    /** An award's XP: this much per mission level, before difficulty and party size; MVP x3, the others x2. */
    public static final float PER_LEVEL = 15F, MVP = 3F, OTHER = 2F;
    /** A revive counts as this much healing. */
    public static final float REVIVE_HEAL = 10F;

    /** One mission's tally: entity uuid -> amount; names for the summary. */
    static final class Tally {
        final Map<UUID, Float> dealt = new HashMap<>(), taken = new HashMap<>(), healed = new HashMap<>();
        final Map<UUID, Entity> who = new LinkedHashMap<>();
    }

    private static final Map<UUID, Tally> TALLY = new HashMap<>();             // run host -> tally
    /** (Tests) the last mission's awards: award -> name. */
    public static final Map<String, String> LAST = new LinkedHashMap<>();
    public static float lastXp;

    static void start(UUID host) { TALLY.put(host, new Tally()); }
    static void drop(UUID host) { TALLY.remove(host); }

    /** One of the run's own (a player on it, or one of their bots - not the story's allies): its run, or null. */
    private static StoryRun.Run teamRun(Entity e) {
        if (e instanceof ServerPlayer p) return StoryRun.runOf(p);
        if (e instanceof PartyBotEntity b && !b.getTags().contains(StoryRun.BOT_TAG) && b.owner() != null) return StoryRun.runOf(b.owner());
        return null;
    }

    private static Tally tally(StoryRun.Run r) { return r == null ? null : TALLY.get(r.host); }

    private static void add(Map<UUID, Float> m, Tally t, Entity e, float v) {
        if (v <= 0) return;
        m.merge(e.getUUID(), v, Float::sum);
        t.who.put(e.getUUID(), e);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        LivingEntity hit = e.getEntity();
        if (hit.level().isClientSide || e.getAmount() <= 0) return;
        Entity src = e.getSource().getEntity();
        float amount = Math.min(e.getAmount(), hit.getHealth());
        if (hit.getTags().contains(StoryRun.FOE_TAG)) {                         // damage dealt to the mission's enemies
            StoryRun.Run r = teamRun(src);
            Tally t = tally(r);
            if (t != null && hit.getPersistentData().getString("xw_story_run").equals(r.host.toString())) add(t.dealt, t, src, amount);
        } else if (src != null && src.getTags().contains(StoryRun.FOE_TAG)) {   // hits taken from them
            StoryRun.Run r = teamRun(hit);
            Tally t = tally(r);
            if (t != null) add(t.taken, t, hit, amount);
        }
    }

    /** Healing a teammate with a skill. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent e) {
        if (e.getEntity().level().isClientSide || e.getAmount() <= 0 || !com.xenowarriors.combat.SkillContext.active()) return;
        Entity healer = com.xenowarriors.combat.SkillContext.caster();
        LivingEntity got = e.getEntity();
        if (healer == null || healer == got) return;
        StoryRun.Run r = teamRun(healer);
        if (r == null || teamRun(got) != r) return;
        Tally t = tally(r);
        if (t != null) add(t.healed, t, healer, Math.min(e.getAmount(), got.getMaxHealth() - got.getHealth()));
    }

    /** Someone on a mission got a teammate back up. */
    public static void revived(LivingEntity downed, LivingEntity by) {
        if (by == null || downed == by) return;
        StoryRun.Run r = teamRun(by);
        if (r == null || teamRun(downed) != r) return;
        Tally t = tally(r);
        if (t != null) add(t.healed, t, by, REVIVE_HEAL);
    }

    /** XP a mission earns on this difficulty. */
    public static float diffXp(ServerPlayer p) {
        StoryRun.Run r = StoryRun.runOf(p);
        return r == null ? 1F : DIFF_XP[Math.max(0, Math.min(DIFF_XP.length - 1, r.diff))];
    }

    /** The mission's over (won): the awards, their XP, and a summary for everyone on it. */
    static void award(MinecraftServer s, StoryRun.Run r) {
        for (ServerPlayer p : StoryRun.players(s, r)) com.xenowarriors.compat.kk.KhMaterials.storyReward(p, r.diff);   // (Kingdom Keys: materials, better on harder difficulties)
        Tally t = TALLY.remove(r.host);
        LAST.clear(); lastXp = 0;
        if (t == null) return;
        int players = StoryRun.players(s, r).size();
        int bots = 0;
        for (Entity e : t.who.values()) if (e instanceof PartyBotEntity) bots++;
        float size = 1F + 0.5F * Math.max(0, players - 1) + 0.25F * bots;      // (a bigger party: a bigger bonus)
        float base = PER_LEVEL * Math.max(1, r.mission == null ? 1 : r.mission.lvl()) * size;   // (the difficulty's XP comes on top, as for all story XP)
        java.util.List<MutableComponent> lines = new java.util.ArrayList<>();
        give(t, t.dealt, "MVP", "MVB", "most damage", base * MVP, lines);
        give(t, t.taken, "Most Damage Taken", "Most Damage Taken", "damage taken", base * OTHER, lines);
        give(t, t.healed, "Best Healer", "Best Healer", "healed", base * OTHER, lines);
        if (lines.isEmpty()) return;
        for (ServerPlayer p : StoryRun.players(s, r)) {
            p.sendSystemMessage(Component.literal("— Mission awards —").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            for (MutableComponent c : lines) p.sendSystemMessage(c);
        }
    }

    private static void give(Tally t, Map<UUID, Float> m, String title, String botTitle, String what, float xp, java.util.List<MutableComponent> lines) {
        UUID best = null; float most = 0;
        for (var e : m.entrySet()) if (e.getValue() > most) { most = e.getValue(); best = e.getKey(); }
        if (best == null) return;
        Entity e = t.who.get(best);
        if (e == null || !e.isAlive() && !(e instanceof ServerPlayer)) return;
        boolean bot = e instanceof PartyBotEntity;
        String name = bot ? ((PartyBotEntity) e).label().getString() : e instanceof ServerPlayer sp0 ? StoryRun.nameOf(sp0) : e.getName().getString();
        int each = Math.round(xp / 3F);
        float shown = each * 3 * (e instanceof ServerPlayer sp ? diffXp(sp) : e instanceof PartyBotEntity pb && pb.owner() != null ? diffXp(pb.owner()) : 1F);
        if (e instanceof ServerPlayer p) {
            for (Stat st : Stat.values()) com.xenowarriors.stats.Stats.addXp(p, st, each);
            p.displayClientMessage(Component.literal((bot ? botTitle : title) + "! +" + Math.round(shown) + " XP").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        } else if (bot) {
            for (Stat st : Stat.values()) com.xenowarriors.bot.PartyBots.addXp((PartyBotEntity) e, st, each);
        }
        String label = bot ? botTitle : title;
        LAST.put(label, name);
        lastXp += shown;
        lines.add(Component.literal("★ " + label + ": ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(name + (bot ? " (bot)" : "")).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" - " + Math.round(most) + " " + what + "  +" + Math.round(shown) + " XP").withStyle(ChatFormatting.GRAY)));
    }

    /** (Tests) hands out the awards for this host's run now. */
    public static void awardForTest(ServerPlayer host) { StoryRun.Run r = StoryRun.runOf(host); if (r != null) award(host.server, r); }

    /** (Tests) adds to a run's tally directly. */
    public static void addForTest(ServerPlayer host, Entity who, String kind, float v) {
        StoryRun.Run r = StoryRun.runOf(host);
        Tally t = tally(r);
        if (t == null) return;
        add(kind.equals("dealt") ? t.dealt : kind.equals("taken") ? t.taken : t.healed, t, who, v);
    }
}
