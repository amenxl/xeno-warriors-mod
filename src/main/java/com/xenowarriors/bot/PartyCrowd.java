package com.xenowarriors.bot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Everyone else at a party or picnic (BotPartyTime, BotPicnic): friendly people and animals close by join in - a party
 * hat each, hopping about near the middle - and every one there makes the bond grow a bit more (+10% each, up to +50%).
 * When party crashers (or any enemy) come for the guests, the crowd goes for them too - people and animals alike.
 * And near the end, the bots grab the food you left in the barrels / the picnic basket.
 */
public final class PartyCrowd {
    private PartyCrowd() {}

    public static final double JOIN_RANGE = 16;
    public static final int MAX_JOIN = 12;
    public static final float BOND_EACH = 0.1F, BOND_MAX = 0.5F;
    /** The bots go for the leftover food this long before the end. */
    public static final int GRAB_BEFORE = 20 * 20;

    private static final Map<UUID, Set<UUID>> JOINED = new HashMap<>();
    private static final Map<UUID, Long> HIT_AT = new HashMap<>();
    private static final Set<UUID> GRABBED = new HashSet<>();
    /** (Tests) */
    public static int joined, defended, grabbed;

    /** A friendly person or animal that would join in (not a monster, not a tamed pet off fighting, not anyone's bot). */
    static boolean friendly(LivingEntity e) {
        if (e instanceof Enemy || e instanceof Player || e instanceof PartyBotEntity || !e.isAlive()) return false;
        if (e instanceof Mob m && (m.isNoAi() || m.getTarget() instanceof Player)) return false;
        if (e.getTags().contains(com.xenowarriors.story.StoryRun.NPC_TAG)) return false;
        return e instanceof com.xenowarriors.npc.HumanNpcEntity h && !h.fighter() || e instanceof AbstractVillager || e instanceof Animal;
    }

    /**
     * Every second of a party/picnic: the crowd (joining in, hopping, going for anyone who comes for the guests). Returns
     * the crowd's entities (for the hats).
     */
    static List<LivingEntity> tick(ServerPlayer o, BlockPos center, List<LivingEntity> guests) {
        ServerLevel l = o.serverLevel();
        Vec3 c = Vec3.atBottomCenterOf(center);
        Set<UUID> set = JOINED.computeIfAbsent(o.getUUID(), k -> new HashSet<>());
        List<LivingEntity> crowd = new ArrayList<>();
        for (UUID id : new ArrayList<>(set)) {
            if (l.getEntity(id) instanceof LivingEntity e && e.isAlive() && e.position().distanceTo(c) < JOIN_RANGE * 2) crowd.add(e);
            else set.remove(id);
        }
        List<LivingEntity> near = new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(JOIN_RANGE), PartyCrowd::friendly));
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, o.getBoundingBox().inflate(JOIN_RANGE), PartyCrowd::friendly)) if (!near.contains(e)) near.add(e);   // (around the host too)
        if (set.size() < MAX_JOIN) for (LivingEntity e : near) {
            if (set.size() >= MAX_JOIN) break;
            if (set.add(e.getUUID())) {
                crowd.add(e); joined++;
                l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 5, 0.3, 0.2, 0.3, 0);
                if (e instanceof com.xenowarriors.npc.HumanNpcEntity || e instanceof AbstractVillager)
                    o.displayClientMessage(Component.literal(e.getName().getString() + " joins the party!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
        // anyone coming for the guests (party crashers or not): the crowd goes for them
        List<LivingEntity> everyone = new ArrayList<>(guests); everyone.addAll(crowd); everyone.add(o);
        List<Mob> trouble = l.getEntitiesOfClass(Mob.class, new AABB(center).inflate(24), m -> m.isAlive() && m instanceof Enemy
                && (m.getTags().contains(BotPartyTime.CRASHER) || m.getTarget() != null && everyone.contains(m.getTarget())));
        long now = l.getGameTime();
        for (LivingEntity e : crowd) {
            if (!(e instanceof PathfinderMob pm)) continue;
            Mob foe = null; double best = 16 * 16;
            for (Mob m : trouble) { double d = m.distanceToSqr(e); if (d < best) { best = d; foe = m; } }
            if (foe != null) {
                pm.getNavigation().moveTo(foe, 1.35);
                pm.getLookControl().setLookAt(foe);
                if (best < 2.2 * 2.2 && now - HIT_AT.getOrDefault(e.getUUID(), 0L) >= 20) {
                    HIT_AT.put(e.getUUID(), now);
                    var at = e.getAttribute(Attributes.ATTACK_DAMAGE);
                    float dmg = at != null ? (float) Math.max(2.0, at.getValue()) : 2F;
                    foe.hurt(e.damageSources().mobAttack(e), dmg);
                    foe.knockback(0.4, e.getX() - foe.getX(), e.getZ() - foe.getZ());
                    e.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    defended++;
                }
                continue;
            }
            // the fun: near the middle, hopping about
            if (pm.position().distanceTo(c) > 6) { if (pm.getNavigation().isDone()) pm.getNavigation().moveTo(c.x + (l.random.nextDouble() - 0.5) * 6, c.y, c.z + (l.random.nextDouble() - 0.5) * 6, 1.0); }
            else if (pm.onGround() && l.random.nextInt(3) == 0) {
                pm.getJumpControl().jump();
                pm.setDeltaMovement(pm.getDeltaMovement().add(0, 0.42, 0));
                pm.getLookControl().setLookAt(c.x, c.y + 1, c.z);
            }
        }
        return crowd;
    }

    /** The bond multiplier for the crowd at this host's party/picnic. */
    static float bondMult(ServerPlayer o) {
        Set<UUID> s = JOINED.get(o.getUUID());
        return 1F + Math.min(BOND_MAX, BOND_EACH * (s == null ? 0 : s.size()));
    }

    static int size(ServerPlayer o) { Set<UUID> s = JOINED.get(o.getUUID()); return s == null ? 0 : s.size(); }

    /** The party's over: the crowd goes back to what it was doing. */
    static void over(ServerPlayer o) {
        Set<UUID> s = JOINED.remove(o.getUUID());
        if (s != null) for (UUID id : s) HIT_AT.remove(id);
        GRABBED.remove(o.getUUID());
    }

    /**
     * Near the end: the bots go to the barrels / basket and take the food you left there (into their own bags) - once.
     * Returns true when they've taken it.
     */
    static void grabFood(ServerPlayer o, List<BlockPos> stores, List<LivingEntity> guests, long left) {
        if (left > GRAB_BEFORE || stores.isEmpty()) return;
        List<PartyBotEntity> bots = new ArrayList<>();
        for (LivingEntity g : guests) if (g instanceof PartyBotEntity b && !b.downed()) bots.add(b);
        if (bots.isEmpty()) return;
        ServerLevel l = o.serverLevel();
        boolean done = GRABBED.contains(o.getUUID());
        if (done) return;
        // on their way: each bot heads for a store
        boolean near = false;
        for (int i = 0; i < bots.size(); i++) {
            PartyBotEntity b = bots.get(i);
            BlockPos s = stores.get(i % stores.size());
            if (b.position().distanceTo(Vec3.atCenterOf(s)) > 2.5) { if (b.getNavigation().isDone()) b.getNavigation().moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 1.15); }
            else near = true;
        }
        if (!near && left > GRAB_BEFORE / 2) return;                          // (give them a moment to get there)
        GRABBED.add(o.getUUID());
        int got = 0, k = 0;
        for (BlockPos s : stores) {
            if (!(l.getBlockEntity(s) instanceof net.minecraft.world.Container box)) continue;
            for (int i = 0; i < box.getContainerSize(); i++) {
                ItemStack st = box.getItem(i);
                if (st.isEmpty() || !st.isEdible()) continue;
                PartyBotEntity b = bots.get(k++ % bots.size());
                ItemStack left2 = b.inventory.addItem(st.copy());
                box.setItem(i, left2);
                got += st.getCount() - left2.getCount();
                b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            box.setChanged();
        }
        if (got > 0) {
            grabbed += got;
            o.displayClientMessage(Component.literal("Your bots grab the leftover food before it goes to waste! (" + got + ")").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    public static void serverReset() { JOINED.clear(); HIT_AT.clear(); GRABBED.clear(); }
}
