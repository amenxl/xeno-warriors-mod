package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Maxed spells keep growing (the plan: "right-clicking a spell that's already maxed keeps adding a little damage,
 * with no limit, and the bonus is shown"): using a spell's item when that spell is already at its top level uses it up
 * for +{@link #STEP_PCT}% damage on that spell, again and again. Kept per player (spells are shared between your
 * characters); the total shows each time, and in the Guide.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkSpellBonus {
    private KkSpellBonus() {}

    public static final int STEP_PCT = 3;
    private static final String KEY = "xw_kk_spell_bonus";
    /** (Tests) extra levels taken, hits boosted. */
    public static int taken, boosted;

    static CompoundTag all(Player p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(Player.PERSISTED_NBT_TAG)) pd.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag keep = pd.getCompound(Player.PERSISTED_NBT_TAG);
        if (!keep.contains(KEY)) keep.put(KEY, new CompoundTag());
        return keep.getCompound(KEY);
    }

    /** Extra uses on this spell past its top level. */
    public static int extra(Player p, String magic) { return all(p).getInt(magic); }

    /** This spell's item's magic ("kingdomkeys:fire"), or null if it isn't one. */
    static String magicOf(net.minecraft.world.item.ItemStack s) {
        if (s.isEmpty() || !s.getItem().getClass().getName().endsWith("MagicSpellItem")) return null;
        try {
            var f = s.getItem().getClass().getDeclaredField("magic");
            f.setAccessible(true);
            Object v = f.get(s.getItem());
            return v instanceof String m && !m.isEmpty() ? m : null;   // (as Kingdom Keys keys its magics map)
        } catch (Throwable t) { return null; }
    }

    static int maxLevel(String magic) {
        try {
            @SuppressWarnings("unchecked")
            var reg = ((java.util.function.Supplier<net.minecraftforge.registries.IForgeRegistry<?>>) Class.forName("online.kingdomkeys.kingdomkeys.magic.ModMagic").getField("registry").get(null)).get();
            Object m = reg.getValue(new ResourceLocation(magic));
            return m == null ? -1 : (Integer) m.getClass().getMethod("getMaxLevel").invoke(m);
        } catch (Throwable t) { return -1; }
    }

    /** Spells that do no damage: healing, shields, helping and hindering ones. */
    static boolean harmless(String magic) {
        String m = magic.substring(magic.indexOf(':') + 1).replaceFirst("^magic_", "");
        return java.util.Set.of("cure", "reflect", "esuna", "haste", "slow", "berserk", "auto_life", "autolife", "faith", "warp", "silence", "blind", "osmose", "dispel").contains(m);
    }

    /** Uses a maxed spell's item for extra damage. True if it did. */
    public static boolean overcharge(ServerPlayer p, net.minecraft.world.item.ItemStack stack) {
        String magic = magicOf(stack);
        if (magic == null || !Kk.loaded()) return false;
        Object cap = Kk.cap(p);
        int max = maxLevel(magic);
        if (cap == null || max < 0) return false;
        int lv = Kk.i(Kk.call(cap, "getMagicLevel", new Class<?>[]{ResourceLocation.class}, new ResourceLocation(magic)));
        boolean known = Boolean.TRUE.equals(Kk.call(Kk.call(cap, "getMagicsMap", new Class<?>[0]), "containsKey", new Class<?>[]{Object.class}, magic));
        if (!known || lv < max) return false;                                   // (not maxed yet: Kingdom Keys levels it as usual)
        if (harmless(magic)) {                                                  // (nothing to add to: the item isn't used up)
            p.displayClientMessage(Component.literal("That spell is at its best already - it does no damage to add to").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        CompoundTag t = all(p);
        int n = t.getInt(magic) + 1;
        t.putInt(magic, n);
        stack.shrink(1);
        taken++;
        String name = stack.getHoverName().getString().replaceFirst("(?i)^spell ?", "");
        p.displayClientMessage(Component.literal(name + " grows stronger: +" + n * STEP_PCT + "% damage (no limit)").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || magicOf(e.getItemStack()) == null) return;
        if (overcharge(p, e.getItemStack())) { e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME); }
    }

    /** The spell a Kingdom Keys spell entity is ("entity_thunderbolt" -> "kingdomkeys:magic_thunder", as its magics map calls it), or null. */
    static String magicOfEntity(net.minecraft.world.entity.Entity d) {
        if (d == null) return null;
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(d.getType());
        if (id == null || !(id.getNamespace().equals(Kk.MOD) || id.getNamespace().equals(Kk.REMIND))) return null;
        String path = id.getPath().replaceFirst("^entity_", "");
        return id.getNamespace() + ":magic_" + family(path);
    }

    /** A spell's stronger casts are entities of their own (Fire: fira, firaga, firaza...) - all of them are that spell. */
    static String family(String path) {
        for (String[] f : new String[][]{{"fir", "fire"}, {"blizz", "blizzard"}, {"water", "water"}, {"thund", "thunder"}, {"magne", "magnet"}, {"gravi", "gravity"}, {"balloon", "balloon"}})
            if (path.startsWith(f[0]) && !path.contains("trail")) return f[1];
        return path;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)                             // (after XW's own stats, which set the amount anew)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        String magic = magicOfEntity(e.getSource().getDirectEntity());
        if (magic == null) {                                                    // (Aero and Stop have no entity of their own: known by their kind of damage)
            var type = e.getSource().typeHolder().unwrapKey().map(k -> k.location()).orElse(null);
            if (type != null && type.getNamespace().equals(Kk.MOD)) magic = type.getPath().equals("air") ? Kk.MOD + ":magic_aero" : type.getPath().equals("stop") ? Kk.MOD + ":magic_stop" : null;
        }
        if (magic == null) return;
        int n = extra(p, magic);
        if (n <= 0) return;
        e.setAmount(e.getAmount() * (1F + n * STEP_PCT / 100F));
        boosted++;
    }
}
