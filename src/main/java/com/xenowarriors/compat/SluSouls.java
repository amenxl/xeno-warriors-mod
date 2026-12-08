package com.xenowarriors.compat;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

/**
 * Knight's Souls (the souls mod in the pack, "slu"): right-click one to absorb it - a little XP (sneak: the whole
 * stack); the Nameless King's Soul, a fair bit more. A bot with one in its bag absorbs it by itself: its character's XP (Attack, Defense and Speed, shared).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SluSouls {
    private SluSouls() {}

    /** XP points each soul gives (the bigger souls more). */
    static final Map<String, Integer> XP = Map.of("slu:knight_soul", 8, "slu:knight_soul_2", 16, "slu:knight_soul_3", 30,
            "slu:nameless_king_soul", 150);
    /** Souls only you absorb (a boss's: a bot keeps it for you). */
    static final java.util.Set<String> PLAYER_ONLY = java.util.Set.of("slu:nameless_king_soul");
    /** (Tests) souls absorbed by players, by bots. */
    public static int byPlayers, byBots;

    public static int xp(ItemStack s) {
        if (s.isEmpty()) return 0;
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        return id == null ? 0 : XP.getOrDefault(id.toString(), 0);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        ItemStack s = e.getItemStack();
        int each = xp(s);
        if (each <= 0) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (!(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        int n = p.isShiftKeyDown() ? s.getCount() : 1;
        String name = s.getHoverName().getString();
        p.giveExperiencePoints(each * n);
        if (!p.isCreative()) s.shrink(n);
        byPlayers += n;
        fx(p);
        p.displayClientMessage(Component.literal("Absorbed " + (n == 1 ? "" : n + "x ") + name + ": +" + each * n + " XP").withStyle(ChatFormatting.GREEN), true);
    }

    private static void fx(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel l)) return;
        l.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 12, 0.3, 0.5, 0.3, 0.03);
        l.playSound(null, e.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.8F + l.random.nextFloat() * 0.4F);
    }

    /** Bots absorb theirs (every 10 s). */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 200 != 131) return;
        for (PartyBotEntity b : PartyBots.bots(p)) absorb(b);
    }

    /** A bot absorbs every soul in its bag. True if it had any. */
    public static boolean absorb(PartyBotEntity b) {
        int total = 0, n = 0;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {
            ItemStack s = b.inventory.getItem(i);
            int each = xp(s);
            if (each <= 0 || PLAYER_ONLY.contains(String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem())))) continue;
            total += each * s.getCount();
            n += s.getCount();
            b.inventory.setItem(i, ItemStack.EMPTY);
        }
        if (n == 0) return false;
        float share = total / 3F;
        for (com.xenowarriors.stats.Stat st : new com.xenowarriors.stats.Stat[]{com.xenowarriors.stats.Stat.ATTACK, com.xenowarriors.stats.Stat.DEFENSE, com.xenowarriors.stats.Stat.SPEED})
            PartyBots.addXp(b, st, share);
        byBots += n;
        fx(b);
        return true;
    }
}
