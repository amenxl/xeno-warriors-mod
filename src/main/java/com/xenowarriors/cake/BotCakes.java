package com.xenowarriors.cake;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Bots and cake: now and then a bot with nothing better to do wanders over to a cake that's been set down nearby
 * (a party cake or a plain one) and takes a bite - more often while a party's on.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotCakes {
    private BotCakes() {}

    /** How far it looks for one; how often it thinks of it (seconds), and the chance it goes (a party: higher). */
    public static final int RANGE = 10, THINK = 30;
    public static final float CHANCE = 0.2F, PARTY_CHANCE = 0.5F;
    /** It gives up after this long. */
    static final int GIVE_UP = 20 * 15;

    private record Going(BlockPos cake, long since) {}
    private static final Map<UUID, Going> GOING = new HashMap<>();
    /** (Tests) bites the bots took. */
    public static int botBites;
    /** (Tests) always go. */
    public static boolean always;

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof PartyBotEntity b) || !(b.level() instanceof ServerLevel l) || b.tickCount % 10 != 3) return;
        Going g = GOING.get(b.getUUID());
        if (g != null) {
            if (busy(b) || l.getGameTime() - g.since() > GIVE_UP || !PartyCakeBlock.isCake(l.getBlockState(g.cake()))) { GOING.remove(b.getUUID()); return; }
            Vec3 c = Vec3.atCenterOf(g.cake());
            if (b.position().distanceTo(c) <= 2.0) {
                b.getNavigation().stop();
                b.getLookControl().setLookAt(c.x, c.y, c.z);
                b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                if (PartyCakeBlock.eat(l, g.cake(), b)) botBites++;
                GOING.remove(b.getUUID());
            } else if (b.getNavigation().isDone()) b.getNavigation().moveTo(c.x, g.cake().getY(), c.z, 1.0);
            return;
        }
        if (b.tickCount % (20 * THINK) >= 10 && !always) return;               // (once in a while)
        if (busy(b)) return;
        var o = b.owner();
        boolean party = o != null && (com.xenowarriors.bot.BotPartyTime.active(o) || com.xenowarriors.bot.BotPicnic.active(o));
        if (!always && b.getRandom().nextFloat() >= (party ? PARTY_CHANCE : CHANCE)) return;
        BlockPos at = b.blockPosition(), best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-RANGE, -3, -RANGE), at.offset(RANGE, 3, RANGE))) {
            if (!PartyCakeBlock.isCake(l.getBlockState(p))) continue;
            double d = p.distSqr(at);
            if (d < bd) { bd = d; best = p.immutable(); }
        }
        if (best == null) return;
        GOING.put(b.getUUID(), new Going(best, l.getGameTime()));
        b.getNavigation().moveTo(best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 1.0);
    }

    /** In a fight, down, riding or with you in trouble: no cake now. */
    static boolean busy(PartyBotEntity b) {
        if (b.downed() || b.isPassenger() || b.getTarget() != null && b.getTarget().isAlive()) return true;
        var o = b.owner();
        return o != null && PartyBotEntity.ownerInDanger(o);
    }

    public static void serverReset() { GOING.clear(); }
}
