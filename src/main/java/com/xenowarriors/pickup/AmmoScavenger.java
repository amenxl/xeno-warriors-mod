package com.xenowarriors.pickup;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.apl.Apl;
import com.xenowarriors.compat.TaczGuns;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Ammo Scavenger (an APL ability): an enemy you - or your bots or pets - beat sometimes gives you ammo for one of the
 * guns you carry (picked at random among them), a magazine's worth, straight into your inventory. 5% at rank 1 up to
 * 60% at rank 5. Not in VR or a Journey (nothing's real / nothing extra there).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AmmoScavenger {
    private AmmoScavenger() {}

    /** (Tests) rolls that gave ammo; a chance to use instead of the rank's (-1: the rank's). */
    public static int given;
    public static float testChance = -1;

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel l) || dead instanceof Player || !(dead instanceof Enemy) || !TaczGuns.available()) return;
        if (com.xenowarriors.vr.Vr.is(l) || dead.getPersistentData().getBoolean("xw_journey") || dead.getTags().contains("xw_journey")) return;
        ServerPlayer p = com.xenowarriors.collection.Collection.credit(event.getSource().getEntity());
        if (p == null) return;
        int rank = Apl.rank(p, Apl.Ability.AMMO_SCAVENGER);
        float chance = testChance >= 0 ? testChance : Apl.Ability.AMMO_CHANCE[Math.min(rank, Apl.Ability.AMMO_CHANCE.length - 1)];
        if (chance <= 0 || l.random.nextFloat() >= chance) return;
        give(p);
    }

    /** A magazine's worth of ammo for one of the guns this player carries. True if any. */
    public static boolean give(ServerPlayer p) {
        List<ItemStack> guns = new ArrayList<>();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (TaczGuns.isGun(inv.getItem(i))) guns.add(inv.getItem(i));
        if (guns.isEmpty()) return false;
        ItemStack g = guns.get(p.getRandom().nextInt(guns.size()));
        int n = Math.max(1, Math.min(64, TaczGuns.stats(g)[0]));
        ItemStack ammo = TaczGuns.ammoFor(g, n);
        if (ammo.isEmpty()) return false;
        String what = ammo.getCount() + " x " + ammo.getHoverName().getString();
        if (!p.getInventory().add(ammo)) p.drop(ammo, false);
        given++;
        p.displayClientMessage(Component.literal("Ammo Scavenger: +" + what + " for your " + g.getHoverName().getString()).withStyle(ChatFormatting.GOLD), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }
}
