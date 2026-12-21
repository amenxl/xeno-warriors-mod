package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * A Corrupted Soul's Dark Blade (DistortionSkills.DarkBlade): summoned, not made - it can't be dropped or kept by anyone
 * else, never wears out, and fades if its Soul puts it away, dies, or isn't a Corrupted Soul any more.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DarkBladeItem extends SwordItem {
    public static final float DAMAGE = 9F;
    public static final String OWNER = "xw_dark_owner";

    public DarkBladeItem(Properties p) { super(Tiers.NETHERITE, 5, -2.3F, p.stacksTo(1).fireResistant()); }

    @Override public boolean isDamageable(ItemStack s) { return false; }

    public static ItemStack make(ServerPlayer p) {
        ItemStack st = new ItemStack(DistortionItems.DARK_BLADE.get());
        st.getOrCreateTag().putUUID(OWNER, p.getUUID());
        return st;
    }

    /** Puts its Soul's Dark Blade away (wherever it is in the inventory). True if there was one. */
    public static boolean unsummon(ServerPlayer p) {
        boolean any = false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).getItem() instanceof DarkBladeItem) { inv.setItem(i, ItemStack.EMPTY); any = true; }
        if (any) p.displayClientMessage(Component.literal("The Dark Blade sinks back into your soul").withStyle(ChatFormatting.DARK_GRAY), true);
        return any;
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean held) {
        if (level.isClientSide || !(e instanceof ServerPlayer p) || e.tickCount % 20 != 0) return;
        boolean mine = st.hasTag() && st.getTag().hasUUID(OWNER) && st.getTag().getUUID(OWNER).equals(p.getUUID());
        if (!mine || Distortion.kind(com.xenowarriors.you.You.slot(p)) != Distortion.Kind.SOUL) st.setCount(0);   // (not its Soul's: it fades)
    }

    @Override
    public void appendHoverText(ItemStack st, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Drawn from the distortions in a Corrupted Soul").withStyle(ChatFormatting.DARK_RED));
        tip.add(Component.literal("Summoned: it can't be dropped").withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        if (e.getEntity().getItem().getItem() instanceof DarkBladeItem) { e.getEntity().discard(); e.setCanceled(true); }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Player) e.getDrops().removeIf(ie -> ie.getItem().getItem() instanceof DarkBladeItem);
    }
}
