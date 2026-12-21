package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A made Corrupted Soul floats: it can always fly (double-tap jump), as its ball - from Lv 20 it has a body, and
 * flying turns it back into the ball (Distortion.ball). Being something else again takes the flight back (unless
 * another flight is theirs: the wind, wings).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SoulFlight {
    private SoulFlight() {}

    private static final String GRANTED = "xw_soul_flight";
    /** (Tests) ball / body changes. */
    public static int balls;

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 4) return;
        var slot = com.xenowarriors.you.You.slot(p);
        if (slot != null) {                                                    // (its ball or its body: for everyone's screens)
            boolean ball = Distortion.ball(p, com.xenowarriors.stats.Stats.characterLevel(p));
            if (ball != slot.dball) { slot.dball = ball; balls++; com.xenowarriors.character.CharacterManager.syncToTrackingAndSelf(p); }
        }
        if (p.isCreative() || p.isSpectator()) return;
        boolean soul = Distortion.kind(com.xenowarriors.you.You.slot(p)) == Distortion.Kind.SOUL && !Possession.active(p);
        var a = p.getAbilities();
        if (soul) {
            if (!a.mayfly) { a.mayfly = true; p.onUpdateAbilities(); }
            p.getPersistentData().putBoolean(GRANTED, true);
        } else if (p.getPersistentData().getBoolean(GRANTED)) {
            p.getPersistentData().remove(GRANTED);
            if (!com.xenowarriors.mikiko.WindFlight.canFly(p) && !com.xenowarriors.character.RhalixFlight.canFly(p) && !com.xenowarriors.you.You.wings(p)) {
                a.mayfly = false; a.flying = false; p.onUpdateAbilities();
            }
        }
    }
}
