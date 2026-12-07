package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nobody falls forever (or dies in the void) in the story's places or the side missions' arenas: drop well below the
 * floor - or take void damage there - and you're put back where you should be (the mission's place, your race's or
 * drive's checkpoint, the arena's floor), unhurt.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class FallSafety {
    private FallSafety() {}

    /** (Tests) */
    public static int caught;

    static boolean covered(ServerPlayer p) {
        return SideArenas.is(p.level()) || p.level().dimension() == com.xenowarriors.tower.Tower.LEVEL && StoryScenes.inArea(p);
    }

    /** Fallen this far under the floor (blocks). */
    static final int DROP = 12;

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 5 != 2 || p.isSpectator() || !covered(p)) return;
        int floor = SideArenas.is(p.level()) ? SideArenas.Y : StoryScenes.Y;
        if (p.getY() < floor - DROP) rescue(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) || !covered(p)) return;
        e.setCanceled(true);
        rescue(p);
    }

    /** Back where they should be. */
    public static void rescue(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 to = null;
        if (StoryVehicles.busy(p)) { StoryVehicles.toCheckpoint(StoryVehicles.of(p), p); caught++; return; }   // (a drive / flight: its checkpoint)
        StoryRun.Run r = StoryRun.runOf(p);
        if (r != null && r.place != null && l.dimension() == com.xenowarriors.tower.Tower.LEVEL) to = StoryScenes.entry(r.slot, r.place, 0);
        if (to == null && StoryRaces.busy(p)) {
            var c = StoryRaces.courseForTest(p);
            if (c != null) to = c.checkpoint(p);
        }
        if (to == null && SideArenas.is(l)) {                                            // a side mission's arena: its floor, in the middle
            int slot = (int) Math.round(p.getX() / SideArenas.SPACING);
            BlockPos c = SideArenas.center(slot);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            to = new Vec3(c.getX() + 0.5, Math.max(y, SideArenas.Y + 1), c.getZ() + 0.5);
        }
        if (to == null) {                                                                // somewhere in the story's area: the nearest place's floor
            BlockPos at = BlockPos.containing(p.getX(), StoryScenes.Y + 1, p.getZ());
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            to = y > l.getMinBuildHeight() + 1 ? new Vec3(p.getX(), y, p.getZ()) : null;
            if (to == null && r != null) to = StoryScenes.entry(r.slot, r.place, 0);
            if (to == null) { StoryRun.sendHome(p); caught++; return; }
        }
        if (p.isPassenger()) p.stopRiding();
        p.teleportTo(l, to.x, to.y, to.z, p.getYRot(), 0F);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        caught++;
        p.displayClientMessage(Component.literal("Caught you - back where you should be!").withStyle(ChatFormatting.AQUA), true);
    }
}
