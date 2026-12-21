package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.stats.Stats;
import com.xenowarriors.you.You;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * What made Distortions eat: only a Vessel gets hungry. A Spell Caster or a Corrupted Soul never does - food just heals
 * it (a heart for every 2 points of food; Auto Eat eats for health then, at most once every {@value #AUTO_GAP_S} seconds).
 * Every Distortion can eat corrupted shards (right-click) for XP: a quarter level in every stat. (Corrupted Souls eat
 * Skylander wings too, like Mikiko: item.SkylanderWingsItem.)
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DistortionFood {
    private DistortionFood() {}

    public static final int AUTO_GAP_S = 8;
    public static final float SHARD_XP = 0.25F;
    private static final String AUTO_CD = "xw_dist_auto_eat";
    /** (Tests) */
    public static int heals, shards;

    /** A Spell Caster or Corrupted Soul: no hunger, food heals. */
    public static boolean healsFromFood(Player p) {
        Distortion.Kind k = Distortion.kind(You.slot(p));
        return k == Distortion.Kind.CASTER || k == Distortion.Kind.SOUL;
    }

    /** Food eaten: health instead of a full stomach. */
    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !healsFromFood(p)) return;
        ItemStack st = e.getItem();
        var food = st.getItem().getFoodProperties(st, p);
        if (food == null || food.getNutrition() <= 0 || st.getItem() instanceof com.xenowarriors.item.SkylanderWingsItem) return;
        p.heal(food.getNutrition());
        heals++;
        if (p.level() instanceof ServerLevel l)
            l.sendParticles(new DustParticleOptions(new Vector3f(0.45F, 0.1F, 0.6F), 1F), p.getX(), p.getY() + 1, p.getZ(), 8, 0.3, 0.4, 0.3, 0);
    }

    /** Auto Eat for one that doesn't get hungry: eats for health when it's under 70%, not too often. True if it's this kind. */
    public static boolean autoEat(ServerPlayer p, java.util.function.BooleanSupplier eat) {
        if (!healsFromFood(p)) return false;
        long now = p.level().getGameTime();
        if (p.getHealth() < p.getMaxHealth() * 0.7F && now >= p.getPersistentData().getLong(AUTO_CD) && eat.getAsBoolean())
            p.getPersistentData().putLong(AUTO_CD, now + AUTO_GAP_S * 20L);
        return true;
    }

    /** A corrupted shard, right-clicked by a Distortion: eaten, for XP. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        ItemStack st = e.getItemStack();
        if (st.getItem() != com.xenowarriors.item.ModItems.CORRUPTED_SHARD.get() || Distortion.kind(You.slot(e.getEntity())) == null) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (!p.getAbilities().instabuild) st.shrink(1);
        for (Stat s : Stat.values()) Stats.addXp(p, s, SHARD_XP * s.needed(Stats.level(p, s)));
        shards++;
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 0.7F);
        p.displayClientMessage(Component.literal("You eat the corrupted shard - its distortion feeds yours (XP in every stat)").withStyle(ChatFormatting.DARK_PURPLE), true);
    }
}
