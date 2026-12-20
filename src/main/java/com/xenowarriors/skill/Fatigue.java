package com.xenowarriors.skill;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fatigue, and the two Cooldown Change abilities.
 * <ul>
 * <li>Fatigue: a middle click skill used {@link #USES} times inside {@link #WINDOW} ticks (20 s) is worn out - it rests
 * {@link #REST} ticks (15 s) whatever its tier (even tier 10, with almost no cooldown). A barrage's single shots count
 * for a fraction of a use ({@link #SHOT_WEIGHT}).</li>
 * <li>Middle Click Cooldown Change (an ability): when your middle click skill goes on a cooldown of 10 s or more, or is
 * fatigued, the middle click switches to the strongest other one you have that's ready. It doesn't switch back by
 * itself when the first is ready again - only when this one tires out or goes on a long cooldown in turn.</li>
 * <li>Ultimate Cooldown Change (an ability): used, your ultimate keeps its cooldown and the ultimate slot switches to
 * the strongest other ultimate you have that's ready.</li>
 * </ul>
 * "Strongest": the most damage a use (as the skills menu measures it), else its stated damage.
 */
public final class Fatigue {
    private Fatigue() {}

    public static final int USES = 8, WINDOW = 20 * 20, REST = 15 * 20, LONG = 10 * 20;
    public static final float SHOT_WEIGHT = 0.15F;
    /** player -> skill id -> {time, weight} of recent uses */
    private static final Map<UUID, Map<String, ArrayDeque<float[]>>> USED = new HashMap<>();
    /** player -> ultimate id -> its cooldown's end (ultimates put away by Ultimate Cooldown Change keep theirs here) */
    private static final Map<UUID, Map<String, Long>> ULT_CD = new HashMap<>();
    /** (Tests) fatigued, middle click swaps, ultimate swaps. */
    public static int fatigued, midSwaps, ultSwaps;

    /** A middle click skill went off: counted - true if that wore it out (it rests now). */
    public static boolean used(ServerPlayer p, Skill s) {
        long now = p.level().getGameTime();
        ArrayDeque<float[]> q = USED.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).computeIfAbsent(s.getId(), k -> new ArrayDeque<>());
        q.add(new float[]{now, s.unscaled(p) ? SHOT_WEIGHT : 1F});
        while (!q.isEmpty() && now - (long) q.peekFirst()[0] > WINDOW) q.pollFirst();
        float sum = 0;
        for (float[] u : q) sum += u[1];
        if (sum < USES) return false;
        q.clear();
        fatigued++;
        long left = SkillManager.freeCooldownLeft(p, s);
        if (left < REST) SkillManager.setFreeCooldown(p, s, REST);
        p.displayClientMessage(Component.literal(s.getName().getString() + " is fatigued - it rests " + REST / 20 + " s").withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /** How strong a skill is, for picking the next one: its measured damage a use, else its stated damage. */
    static float power(ServerPlayer p, Skill s) {
        float m = SkillDamage.avgFor(p, s.getId());
        return m > 0 ? m : Math.max(0F, s.baseDamage());
    }

    /** After the middle click skill went off: tired out or on a long cooldown - with the ability, on to the next one. */
    public static void afterMiddle(ServerPlayer p, Skill s, boolean tired) {
        if (com.xenowarriors.apl.Apl.live(p, com.xenowarriors.apl.Apl.Ability.MID_SWAP) <= 0) return;
        if (!tired && SkillManager.freeCooldownLeft(p, s) < LONG) return;
        Skill best = null;
        float bestPow = -1;
        var type = com.xenowarriors.character.ModCapabilities.getType(p);
        List<String> ids = com.xenowarriors.toggle.Toggles.rlChoices(type);
        for (SkillPool.Entry en : SkillPool.of(p)) {
            Skill c = en.skill();
            if (c.getId().equals(s.getId()) || !ids.contains(c.getId())) continue;
            if (!SkillPool.available(en, com.xenowarriors.stats.Stats.characterLevel(p), p.isCreative(), com.xenowarriors.character.Seasons.highest(p.server))) continue;
            if (SkillManager.freeCooldownLeft(p, c) > 0) continue;
            float pw = power(p, c);
            if (pw > bestPow) { bestPow = pw; best = c; }
        }
        if (best == null) return;
        com.xenowarriors.toggle.Toggles.setRl(p, best.getId());
        midSwaps++;
        p.displayClientMessage(Component.literal("Middle click: " + best.getName().getString() + " (" + s.getName().getString() + (tired ? " is fatigued)" : " is cooling down)")).withStyle(ChatFormatting.AQUA), true);
    }

    /** The ultimate went off with this cooldown: with the ability, it keeps that cooldown and the next ready ultimate takes its place. */
    public static void afterUltimate(ServerPlayer p, Skill used, int cooldown) {
        if (cooldown < LONG || com.xenowarriors.apl.Apl.live(p, com.xenowarriors.apl.Apl.Ability.ULT_SWAP) <= 0) return;
        long now = p.level().getGameTime();
        Map<String, Long> cds = ULT_CD.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        cds.put(used.getId(), now + cooldown);
        List<SkillPool.Entry> l = SkillPool.ultimates(p);
        int level = com.xenowarriors.stats.Stats.characterLevel(p), season = com.xenowarriors.character.Seasons.highest(p.server);
        int best = -1;
        float bestPow = -1;
        for (int i = 0; i < l.size(); i++) {
            Skill c = l.get(i).skill();
            if (c.getId().equals(used.getId()) || !SkillPool.available(l.get(i), level, p.isCreative(), season)) continue;
            if (cds.getOrDefault(c.getId(), 0L) > now) continue;
            float pw = power(p, c);
            if (pw > bestPow) { bestPow = pw; best = i; }
        }
        if (best < 0) return;
        int pick = best;
        var type = com.xenowarriors.character.ModCapabilities.getType(p);
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> {
            d.setUltChoice(type, pick);
            d.cooldownEnd[SkillManager.ULTIMATE_SLOT] = now;                    // (the new one's ready - the one used keeps its cooldown here)
            com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.SkillCooldownPacket(SkillManager.ULTIMATE_SLOT, 0, 0), p);
        });
        SkillManager.syncLoadout(p);
        ultSwaps++;
        p.displayClientMessage(Component.literal("Ultimate: " + l.get(pick).skill().getName().getString() + " (" + used.getName().getString() + " is cooling down)").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** An ultimate put away by the ability: how long it still rests (0 ready). Picking it again by hand brings that back. */
    public static long ultLeft(ServerPlayer p, String id) {
        Map<String, Long> m = ULT_CD.get(p.getUUID());
        return m == null ? 0 : Math.max(0, m.getOrDefault(id, 0L) - p.level().getGameTime());
    }

    public static void forget(UUID id) { USED.remove(id); ULT_CD.remove(id); }
}
