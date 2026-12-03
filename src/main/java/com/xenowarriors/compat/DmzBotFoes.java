package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * A bot's own DragonMineZ mission target (what starting its mission summoned, or the story fighter that came for it):
 * the enemy goes for that bot, and the bot goes for it - kept up while both are about (each second: the enemy back on
 * the bot if it turned to someone else, the bot back on it once it isn't busy with something going for you or itself).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DmzBotFoes {
    private DmzBotFoes() {}

    static final String TAG = "xw_mission_bot";
    /** They stay paired while this close. */
    static final double RANGE = 64;

    /** enemy uuid -> (enemy, its bot) */
    private record Pair(Mob foe, PartyBotEntity bot) {}
    private static final Map<UUID, Pair> PAIRS = new HashMap<>();
    /** While a bot's mission is summoning its enemies: they're claimed for it as they join the world. */
    private static PartyBotEntity capturing;
    /** (Tests) */
    public static int claimed;

    static void capture(PartyBotEntity b) { capturing = b; }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (capturing == null || e.getLevel().isClientSide || e.isCanceled()) return;
        if (e.getEntity() instanceof Mob m && !(m instanceof PartyBotEntity) && !(m instanceof Player)) claim(capturing, m);
    }

    /** This enemy is the bot's: they go for each other. */
    public static void claim(PartyBotEntity b, LivingEntity e) {
        if (b == null || !(e instanceof Mob m) || !b.isAlive()) return;
        m.getPersistentData().putUUID(TAG, b.getUUID());
        PAIRS.put(m.getUUID(), new Pair(m, b));
        claimed++;
        if (m.isAddedToWorld() || m.level().getEntity(m.getId()) == m) { m.setTarget(b); if (!b.downed()) b.setTarget(m); }
    }

    /** (Tests) the bot this enemy is paired with. */
    public static PartyBotEntity botOf(LivingEntity e) { Pair p = PAIRS.get(e.getUUID()); return p == null ? null : p.bot(); }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || PAIRS.isEmpty() || ev.getServer().getTickCount() % 20 != 0) return;
        for (Iterator<Pair> it = PAIRS.values().iterator(); it.hasNext(); ) {
            Pair p = it.next();
            Mob foe = p.foe(); PartyBotEntity b = p.bot();
            if (foe.isRemoved() || !foe.isAlive() || b.isRemoved() || !b.isAlive()) { it.remove(); continue; }
            if (!(foe.level() instanceof ServerLevel) || foe.level() != b.level() || foe.distanceToSqr(b) > RANGE * RANGE) continue;
            if (!b.downed() && foe.getTarget() != b) foe.setTarget(b);           // (back on its bot - unless the bot's down: then whoever's there)
            if (b.downed() || b.getTarget() == foe) continue;
            LivingEntity cur = b.getTarget();
            var o = b.owner();
            boolean busy = cur != null && cur.isAlive() && cur instanceof Mob cm && (cm.getTarget() == o || cm.getTarget() == b);   // (fighting something that's after you or it)
            if (!busy) b.setTarget(foe);
        }
    }

    public static void serverReset() { PAIRS.clear(); capturing = null; }
}
