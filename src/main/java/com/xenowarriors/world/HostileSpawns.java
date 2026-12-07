package com.xenowarriors.world;

import com.xenowarriors.XenoWarriors;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A calmer Overworld (the user: far too many hostile mobs in the day across the whole pack - and less lag): natural
 * spawns of every mod's hostile mobs are cut - by a lot in the daytime, a little at night - and there's a cap on how
 * many hostile mobs can be around one spot. Spawners, spawn eggs, commands, structures and the mod's own events
 * (raids, missions, bosses) aren't touched; nor are other dimensions.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class HostileSpawns {
    private HostileSpawns() {}

    /** The share of natural hostile spawns kept: daytime in the open, daytime underground (caves stay a little more dangerous), night. */
    public static final float DAY_OPEN = 0.25F, DAY_UNDER = 0.6F, NIGHT = 0.75F;
    /** No new one where this many hostile mobs are already within 48 blocks: day (open / underground), night. */
    public static final int CAP_DAY_OPEN = 6, CAP_DAY_UNDER = 12, CAP_NIGHT = 20;
    /** (Tests) spawns let through / stopped. */
    public static int kept, cut;

    public static boolean hostile(Mob m) { return m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER; }

    public static float keep(boolean day, boolean open) { return !day ? NIGHT : open ? DAY_OPEN : DAY_UNDER; }
    public static int cap(boolean day, boolean open) { return !day ? CAP_NIGHT : open ? CAP_DAY_OPEN : CAP_DAY_UNDER; }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn e) {
        if (e.isSpawnCancelled() || e.getSpawnType() != MobSpawnType.NATURAL) return;
        Mob m = e.getEntity();
        if (m.level().dimension() != Level.OVERWORLD || !hostile(m)) return;
        var lv = e.getLevel();
        boolean day = m.level().isDay(), open = lv.canSeeSky(m.blockPosition());
        float keep = keep(day, open);
        int cap = cap(day, open);
        if (m.getRandom().nextFloat() >= keep
                || lv.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(48), HostileSpawns::hostile).size() >= cap) {
            e.setSpawnCancelled(true); cut++; return;
        }
        kept++;
    }
}
