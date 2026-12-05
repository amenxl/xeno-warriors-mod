package com.xenowarriors.item;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.compat.TaczGuns;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * The Ammo Belt: holds the gun mod's (TACZ) rounds - up to {@link #CAPACITY} of them, any kinds. Worn as pants or just
 * carried, the rounds you pick up go straight into it. Holding a gun, it keeps a magazine or so of that gun's rounds
 * loose in your bag so reloading works as always (topped up from the belt as you use them). Right-click: puts your
 * loose rounds in; sneak + right-click: takes a stack out (a different kind each time). Never wears out or breaks, and
 * doesn't burn.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class AmmoBeltItem extends ArmorItem {
    /** The first belt's capacity (each tier holds more - see {@link Tier}). */
    public static final int CAPACITY = 10000;

    /**
     * The belts, each upgraded from the one before (BeltUpgradeRecipe - the rounds inside come along):
     * Ammo Belt 10,000 rounds; Heavy 100,000; Armored 500,000 with real armor; the Sky Ammo Belt 9,000,000 with armor
     * as good as diamond pants and more.
     */
    public enum Tier {
        BASIC("ammo_belt", "Ammo Belt", 10_000, 2, 0F, 0F, net.minecraft.world.item.Rarity.COMMON),
        HEAVY("heavy_ammo_belt", "Heavy Ammo Belt", 100_000, 4, 0F, 0F, net.minecraft.world.item.Rarity.UNCOMMON),
        ARMORED("armored_ammo_belt", "Armored Ammo Belt", 500_000, 7, 2F, 0.05F, net.minecraft.world.item.Rarity.RARE),
        SKY("sky_ammo_belt", "Sky Ammo Belt", 9_000_000, 8, 3F, 0.1F, net.minecraft.world.item.Rarity.EPIC);
        public final String id, title;
        public final int capacity, defense;
        public final float toughness, knockback;
        public final net.minecraft.world.item.Rarity rarity;
        public final ArmorMaterial material;
        Tier(String id, String title, int capacity, int defense, float toughness, float knockback, net.minecraft.world.item.Rarity rarity) {
            this.id = id; this.title = title; this.capacity = capacity; this.defense = defense; this.toughness = toughness; this.knockback = knockback; this.rarity = rarity;
            this.material = new ArmorMaterial() {                              // (no durability at all: never damaged, never breaks)
                @Override public int getDurabilityForType(Type type) { return 0; }
                @Override public int getDefenseForType(Type type) { return defense; }
                @Override public int getEnchantmentValue() { return 10; }
                @Override public SoundEvent getEquipSound() { return defense >= 7 ? SoundEvents.ARMOR_EQUIP_NETHERITE : defense >= 4 ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_LEATHER; }
                @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
                @Override public String getName() { return "xenowarriors:" + id; }
                @Override public float getToughness() { return toughness; }
                @Override public float getKnockbackResistance() { return knockback; }
            };
        }
        public Tier next() { return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null; }
    }

    /** (Old name) the first belt's material. */
    public static final ArmorMaterial BELT = Tier.BASIC.material;

    private final Tier tier;

    public AmmoBeltItem(Properties props) { this(Tier.BASIC, props); }

    public AmmoBeltItem(Tier tier, Properties props) {
        super(tier.material, Type.LEGGINGS, props.stacksTo(1).fireResistant().rarity(tier.rarity));
        this.tier = tier;
    }

    public Tier tier() { return tier; }

    /** How many rounds this belt holds. */
    public static int capacity(ItemStack belt) { return belt.getItem() instanceof AmmoBeltItem a ? a.tier.capacity : CAPACITY; }

    @Override public boolean isDamageable(ItemStack stack) { return false; }
    @Override public <T extends net.minecraft.world.entity.LivingEntity> int damageItem(ItemStack stack, int amount, T entity, java.util.function.Consumer<T> onBroken) { return 0; }

    // ---------------------------------------------------------------- what's a round

    private static Class<?> iammo;
    private static boolean noTacz;

    /** One of the gun mod's rounds (not an ammo box). */
    public static boolean isAmmo(ItemStack s) {
        if (s.isEmpty() || noTacz) return false;
        try {
            if (iammo == null) iammo = Class.forName("com.tacz.guns.api.item.IAmmo");
            return iammo.isInstance(s.getItem());
        } catch (Throwable t) { noTacz = true; return false; }
    }

    // ---------------------------------------------------------------- what's in it

    private static final String LIST = "xw_ammo", ITEM = "item", COUNT = "n", NEXT = "xw_ammo_next";

    private static ListTag list(ItemStack belt) { return belt.getOrCreateTag().getList(LIST, Tag.TAG_COMPOUND); }

    /** Rounds in it, all kinds. */
    public static int total(ItemStack belt) {
        if (!belt.hasTag()) return 0;
        int n = 0;
        for (Tag t : list(belt)) n += ((CompoundTag) t).getInt(COUNT);
        return n;
    }

    /** Rounds of this kind in it. */
    public static int count(ItemStack belt, ItemStack kind) {
        if (!belt.hasTag()) return 0;
        for (Tag t : list(belt)) {
            CompoundTag c = (CompoundTag) t;
            if (ItemStack.isSameItemSameTags(ItemStack.of(c.getCompound(ITEM)), kind)) return c.getInt(COUNT);
        }
        return 0;
    }

    /** Its kinds and how many of each (the kind as a one-round stack). */
    public static List<java.util.Map.Entry<ItemStack, Integer>> contents(ItemStack belt) {
        List<java.util.Map.Entry<ItemStack, Integer>> l = new ArrayList<>();
        if (!belt.hasTag()) return l;
        for (Tag t : list(belt)) {
            CompoundTag c = (CompoundTag) t;
            ItemStack k = ItemStack.of(c.getCompound(ITEM));
            if (!k.isEmpty() && c.getInt(COUNT) > 0) l.add(java.util.Map.entry(k, c.getInt(COUNT)));
        }
        return l;
    }

    /** Puts up to all of {@code s} in (shrinks it by what went in); returns how many went in. */
    public static int insert(ItemStack belt, ItemStack s) {
        if (!isAmmo(s)) return 0;
        int room = capacity(belt) - total(belt), n = Math.min(room, s.getCount());
        if (n <= 0) return 0;
        ListTag l = list(belt);
        CompoundTag found = null;
        for (Tag t : l) if (ItemStack.isSameItemSameTags(ItemStack.of(((CompoundTag) t).getCompound(ITEM)), s)) { found = (CompoundTag) t; break; }
        if (found == null) {
            found = new CompoundTag();
            found.put(ITEM, s.copyWithCount(1).save(new CompoundTag()));
            found.putInt(COUNT, 0);
            l.add(found);
        }
        found.putInt(COUNT, found.getInt(COUNT) + n);
        belt.getOrCreateTag().put(LIST, l);
        s.shrink(n);
        return n;
    }

    /** Takes up to {@code n} rounds of this kind out (as stacks no bigger than the kind's own). */
    public static List<ItemStack> extract(ItemStack belt, ItemStack kind, int n) {
        List<ItemStack> out = new ArrayList<>();
        if (!belt.hasTag() || n <= 0) return out;
        ListTag l = list(belt);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            ItemStack k = ItemStack.of(c.getCompound(ITEM));
            if (!ItemStack.isSameItemSameTags(k, kind)) continue;
            int take = Math.min(n, c.getInt(COUNT));
            c.putInt(COUNT, c.getInt(COUNT) - take);
            if (c.getInt(COUNT) <= 0) l.remove(i);
            belt.getOrCreateTag().put(LIST, l);
            int max = Math.max(1, k.getMaxStackSize());
            while (take > 0) { int m = Math.min(max, take); out.add(k.copyWithCount(m)); take -= m; }
            break;
        }
        return out;
    }

    // ---------------------------------------------------------------- where the belts are

    /** The player's belts: the one worn as pants first, then any in the bag (and off hand). */
    public static List<ItemStack> belts(Player p) {
        List<ItemStack> l = new ArrayList<>();
        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        if (legs.getItem() instanceof AmmoBeltItem) l.add(legs);
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof AmmoBeltItem) l.add(s);
        for (ItemStack s : p.getInventory().offhand) if (s.getItem() instanceof AmmoBeltItem) l.add(s);
        return l;
    }

    /** Loose rounds of this kind in the bag (not in a belt), Sky Rounds of it too. */
    static int loose(Player p, ItemStack kind) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (com.xenowarriors.compat.SkyTechRounds.sameKind(s, kind)) n += s.getCount();
        for (ItemStack s : p.getInventory().offhand) if (com.xenowarriors.compat.SkyTechRounds.sameKind(s, kind)) n += s.getCount();
        return n;
    }

    /** The rounds the gun in your hand takes (one), and how many to keep loose for it (a magazine, at least 1); null if none. */
    static Object[] heldGunNeed(Player p) {
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack g = p.getItemInHand(h);
            if (!TaczGuns.isGun(g)) continue;
            ItemStack kind = TaczGuns.ammoFor(g, 1);
            if (kind.isEmpty()) continue;
            return new Object[]{kind, Math.max(1, TaczGuns.stats(g)[0])};
        }
        return null;
    }

    /** Puts rounds into the player's belts; returns how many went in (shrinks {@code s}). */
    public static int stow(Player p, ItemStack s) {
        int n = 0;
        for (ItemStack b : belts(p)) { if (s.isEmpty()) break; n += insert(b, s); }
        return n;
    }

    // ---------------------------------------------------------------- picking up, and keeping your gun fed

    /** (Tests) rounds stowed on pick-up, rounds fed out to the bag. */
    public static int pickedUp, fed;

    /** Rounds you pick up go into a belt - but a magazine's worth for the gun in your hand stays loose. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPickup(EntityItemPickupEvent e) {
        Player p = e.getEntity();
        ItemEntity ie = e.getItem();
        if (p.level().isClientSide || e.isCanceled() || ie.hasPickUpDelay()) return;
        ItemStack s = ie.getItem();
        if (!isAmmo(s) || belts(p).isEmpty()) return;
        int keep = 0;
        Object[] need = heldGunNeed(p);
        if (need != null && com.xenowarriors.compat.SkyTechRounds.sameKind(s, (ItemStack) need[0])) keep = Math.max(0, (int) need[1] - loose(p, s));
        int before = s.getCount();
        ItemStack toBelt = s.copyWithCount(Math.max(0, before - keep));
        int in = stow(p, toBelt);
        if (in <= 0) return;
        pickedUp += in;
        p.take(ie, in);
        s.shrink(in);                                 // (in place: the rest is picked up as usual)
        if (s.isEmpty()) { ie.discard(); e.setCanceled(true); }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.35F, 1.6F);
    }

    /** Holding a gun: keeps a magazine of its rounds loose in your bag (from the belt; its Sky Rounds first) so it reloads as always. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 4 || p.isSpectator()) return;
        feed(p);
    }

    /** One top-up (see onTick). Returns rounds moved out. */
    public static int feed(ServerPlayer p) {
        Object[] need = heldGunNeed(p);
        if (need == null) return 0;
        List<ItemStack> belts = belts(p);
        if (belts.isEmpty()) return 0;
        ItemStack kind = (ItemStack) need[0];
        int want = (int) need[1] - loose(p, kind), moved = 0;
        for (ItemStack k : new ItemStack[]{com.xenowarriors.compat.SkyTechRounds.make(kind), kind})   // (its Sky Rounds first)
        for (ItemStack b : belts) {
            if (want <= 0) break;
            for (ItemStack out : extract(b, k, want)) {
                int c = out.getCount();
                if (!p.getInventory().add(out)) { int back = out.getCount(); insert(b, out); c -= back; want = 0; }   // (bag full: the rest goes back)
                else want -= c;
                moved += c;
            }
        }
        if (moved > 0) { fed += moved; p.getInventory().setChanged(); }
        return moved;
    }

    // ---------------------------------------------------------------- using it

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack belt = p.getItemInHand(hand);
        if (!p.isShiftKeyDown()) {
            // put your loose rounds in (the gun in your hand gets its magazine back out next moment)
            if (level.isClientSide) return InteractionResultHolder.success(belt);
            int in = 0;
            for (ItemStack s : p.getInventory().items) if (isAmmo(s)) in += insert(belt, s);
            for (ItemStack s : p.getInventory().offhand) if (isAmmo(s)) in += insert(belt, s);
            if (in > 0) {
                p.displayClientMessage(Component.literal(tier.title + ": +" + in + " rounds (" + String.format("%,d", total(belt)) + "/" + String.format("%,d", capacity(belt)) + ")").withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.6F, 1.3F);
            } else p.displayClientMessage(Component.literal(total(belt) >= capacity(belt) ? "The " + tier.title + " is full" : "No loose rounds to put in").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.consume(belt);
        }
        // sneak: take a stack out (each time the next kind)
        if (level.isClientSide) return InteractionResultHolder.success(belt);
        var c = contents(belt);
        if (c.isEmpty()) { p.displayClientMessage(Component.literal("The Ammo Belt is empty").withStyle(ChatFormatting.GRAY), true); return InteractionResultHolder.consume(belt); }
        int i = Math.floorMod(belt.getOrCreateTag().getInt(NEXT), c.size());
        belt.getOrCreateTag().putInt(NEXT, i + 1);
        ItemStack kind = c.get(i).getKey();
        int n = 0;
        for (ItemStack out : extract(belt, kind, kind.getMaxStackSize())) {
            n += out.getCount();
            if (!p.getInventory().add(out)) p.drop(out, false);
        }
        p.displayClientMessage(Component.literal("Took out " + n + " ").append(kind.getHoverName()).withStyle(ChatFormatting.GOLD), true);
        level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.6F, 0.9F);
        return InteractionResultHolder.consume(belt);
    }

    @Override public boolean isFoil(ItemStack stack) { return tier == Tier.SKY; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Rounds: " + String.format("%,d", total(stack)) + " / " + String.format("%,d", capacity(stack))).withStyle(ChatFormatting.GOLD));
        var c = contents(stack);
        int shown = 0;
        for (var en : c) {
            if (shown++ >= 8) { tip.add(Component.literal("  ...and " + (c.size() - 8) + " more kinds").withStyle(ChatFormatting.DARK_GRAY)); break; }
            tip.add(Component.literal("  " + en.getValue() + " x ").append(en.getKey().getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        tip.add(Component.literal("Wear it as pants or just carry it: rounds you pick up go in").withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("Holding a gun keeps a magazine of its rounds in your bag").withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("Right-click: put rounds in - Sneak + right-click: take some out").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Never breaks").withStyle(ChatFormatting.DARK_GRAY));
        Tier nx = tier.next();
        if (nx != null) tip.add(Component.literal("Upgrade to the " + nx.title + " (" + String.format("%,d", nx.capacity) + " rounds): this belt in the middle of a crafting table, "
                + BeltUpgradeRecipe.needs(nx) + " - the rounds come along").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
