package com.xenowarriors.gov;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.economy.Money;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;
import java.util.function.Supplier;

/**
 * The Government Supply Terminal (Aurora plaza, and in Government facilities): Government gear for Money.
 * The terminal face-scans you: Government people (Ultima, Technica, Yuri, Max) get 20% off; Mikiko is wanted by
 * Aurora's Government, so the terminal raises the alarm unless his face is hidden by a hood; anyone already wanted
 * for a facility break-in is refused.
 */
public final class GovShop {
    /** season: the story season it's from (2/3 stay off the shelf until /xeno season unlock). */
    /** need: the Government standing it takes to buy it (UNFRIENDLY = anyone they serve). */
    public record Offer(String name, String desc, long price, Supplier<ItemStack> make, int season, com.xenowarriors.faction.Reputation.Tier need) {
        public Offer(String name, String desc, long price, Supplier<ItemStack> make, int season) { this(name, desc, price, make, season, com.xenowarriors.faction.Reputation.Tier.UNFRIENDLY); }
        public Offer(String name, String desc, long price, Supplier<ItemStack> make) { this(name, desc, price, make, 1); }
    }

    /** The standing tier behind a discount the terminal shows (the client only gets the discount). */
    public static com.xenowarriors.faction.Reputation.Tier tierOf(int discount) {
        return discount >= 30 ? com.xenowarriors.faction.Reputation.Tier.REVERED : discount >= 20 ? com.xenowarriors.faction.Reputation.Tier.HONORED
                : discount >= 10 ? com.xenowarriors.faction.Reputation.Tier.FRIENDLY : discount >= 0 ? com.xenowarriors.faction.Reputation.Tier.NEUTRAL
                : com.xenowarriors.faction.Reputation.Tier.UNFRIENDLY;
    }

    public static final List<Offer> OFFERS = List.of(
            new Offer("Aurora Medicine", "Slows the Aurora virus", 150, () -> new ItemStack(com.xenowarriors.item.ModItems.AURORA_MEDICINE.get()), 2),   // (the virus is Season 2)
            new Offer("Med Pack", "Strong healing", 100, () -> PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.STRONG_HEALING)),
            new Offer("Data Shard", "Ultima's Data", 120, () -> new ItemStack(com.xenowarriors.item.ModItems.DATA_SHARD.get())),
            new Offer("Speed Mod", "Human mod: Speed II, 10 min", 400, () -> new ItemStack(GovItems.SPEED_MOD.get())),
            new Offer("Jump Boosters", "Human mod: big jumps, soft landings, 10 min", 400, () -> new ItemStack(GovItems.JUMP_MOD.get())),
            new Offer("Scanner Eye", "Human mod: see enemies through walls, 10 min", 450, () -> new ItemStack(GovItems.SCANNER_MOD.get())),
            new Offer("Armor Plating", "Human mod: Resistance + extra hearts, 10 min", 500, () -> new ItemStack(GovItems.PLATING_MOD.get())),
            new Offer("Karma Scanner", "Visor: Karma Levels of anyone you look at (overloads above 50,000)", 600, () -> new ItemStack(GovItems.KARMA_SCANNER.get())),
            new Offer("Mod Chip", "Government tech part", 250, () -> new ItemStack(com.xenowarriors.item.ModItems.MOD_CHIP.get())),
            new Offer("Facility Map", "Finds the nearest Gov facility", 300, () -> new ItemStack(com.xenowarriors.item.ModItems.FACILITY_MAP.get())),
            new Offer("Gov Keycard", "Opens a facility vault", 2500, () -> new ItemStack(GovItems.KEYCARD.get())),
            new Offer("Healing Pod", "The facility pod, for your base", 8000, () -> new ItemStack(com.xenowarriors.item.ModItems.HEALING_POD.get())),
            // the stronger Karma Scanners: for people the Government trusts (added at the end so older offer numbers stay put)
            new Offer("Advanced Karma Scanner", "Visor: overloads above 5,000,000, reads 64 blocks out", 6000,
                    () -> new ItemStack(GovItems.ADVANCED_KARMA_SCANNER.get()), 1, com.xenowarriors.faction.Reputation.Tier.FRIENDLY),
            new Offer("Elite Karma Scanner", "Visor: overloads above 500,000,000, reads 96 blocks out", 40000,
                    () -> new ItemStack(GovItems.ELITE_KARMA_SCANNER.get()), 1, com.xenowarriors.faction.Reputation.Tier.HONORED),
            new Offer("Omni Karma Scanner", "Visor: NO LIMIT - reads any Karma Level, never breaks, 128 blocks", 250000,
                    () -> new ItemStack(GovItems.OMNI_KARMA_SCANNER.get()), 1, com.xenowarriors.faction.Reputation.Tier.REVERED),
            new Offer("Gov ID", "Staff pass: Government characters walk a facility without the alarm", 1500, () -> new ItemStack(com.xenowarriors.item.ModItems.GOV_ID.get())),
            new Offer("Reclining Healing Pod", "The pod you lie back in, for your base", 8000, () -> new ItemStack(com.xenowarriors.item.ModItems.HEALING_POD_RECLINE.get())));

    /** Can this player buy this offer with their Government standing? (creative: always) */
    public static boolean standingOk(ServerPlayer p, Offer o) {
        return p.isCreative() || com.xenowarriors.faction.Reputation.tier(p, com.xenowarriors.faction.Faction.GOV).atLeast(o.need());
    }

    private GovShop() {}

    public static boolean govSide(CharacterType t) {
        return t == CharacterType.ULTIMA || t == CharacterType.TECHNICA || t == CharacterType.YURI || t == CharacterType.MAX;
    }

    /** A hood (Karma hoodie, SR hoodie, Fox PJs hood) or any helmet hides your face from the scanner. */
    static boolean faceHidden(ServerPlayer p) {
        return !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    static boolean hoodie(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(com.xenowarriors.item.ModItems.KARMA_HOODIE.get()) || chest.is(com.xenowarriors.item.ModItems.SR_HOODIE.get());
    }

    /** Percent off from your Government standing (negative = a surcharge). */
    public static int discount(ServerPlayer p) {
        Integer c = com.xenowarriors.faction.Reputation.priceChange(p, com.xenowarriors.faction.Faction.GOV);
        return c == null ? 0 : -c;
    }

    public static long price(ServerPlayer p, Offer o) { return o.price * (100 - discount(p)) / 100; }

    /** null if they can shop; otherwise why not (and the alarm may go off). */
    private static String refuse(ServerPlayer p) {
        if (GovFacilities.wanted(p)) return "WANTED - service refused. Guards have been notified.";
        if (com.xenowarriors.faction.Reputation.priceChange(p, com.xenowarriors.faction.Faction.GOV) == null) return "Service refused - the Government considers you hostile.";
        if (ModCapabilities.getType(p) == CharacterType.MIKIKO && !faceHidden(p) && !hoodie(p) && !p.isCreative()) {
            GovFacilities.makeWanted(p, "were face-scanned at a Gov terminal");
            return "FACE SCAN: AmenXL Mikiko - WANTED BY THE GOVERNMENT OF AURORA. Guards have been notified.";
        }
        return null;
    }

    private static final String AT = "xw_gov_terminal";

    /** Opened from a terminal at `pos` (buying only works near it). */
    public static void open(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        p.getPersistentData().remove(AT_TRADER);
        p.getPersistentData().putLong(AT, pos.asLong());
        open(p);
    }

    private static final String AT_TRADER = "xw_gov_trader";

    /** Opened from an Aurora Trader out in a village (they count as a terminal while you're beside them). */
    public static void openAtTrader(ServerPlayer p, com.xenowarriors.npc.HumanNpcEntity t) {
        p.getPersistentData().remove(AT);
        p.getPersistentData().putInt(AT_TRADER, t.getId());
        open(p);
    }

    private static boolean atTerminal(ServerPlayer p) {
        if (p.getPersistentData().contains(AT_TRADER) && p.level().getEntity(p.getPersistentData().getInt(AT_TRADER)) instanceof com.xenowarriors.npc.HumanNpcEntity t
                && com.xenowarriors.shop.AuroraTraders.is(t) && t.isAlive() && t.distanceToSqr(p) < 7 * 7) return true;
        if (!p.getPersistentData().contains(AT)) return false;
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.of(p.getPersistentData().getLong(AT));
        return p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 7 * 7 && p.level().getBlockState(pos).is(GovItems.TERMINAL.get());
    }

    /** C2 Procedures (YouPaths): only at a terminal, and only for people the terminal would serve. */
    public static boolean atTerminalForC2(ServerPlayer p) { return atTerminal(p) && refuse(p) == null; }

    public static void open(ServerPlayer p) {
        String no = refuse(p);
        if (no != null) {
            p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1F, 0.5F);
            return;
        }
        ModNetwork.sendToPlayer(new com.xenowarriors.network.GovShopPacket(Money.get(p), discount(p), -1), p);
    }

    public static void buy(ServerPlayer p, int idx) {
        if (idx < 0 || idx >= OFFERS.size() || !atTerminal(p)) return;
        if (refuse(p) != null) { open(p); return; }
        Offer o = OFFERS.get(idx);
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, o.season())) {
            p.displayClientMessage(Component.literal("Season " + o.season() + " content - locked (/xeno season unlock " + o.season() + ")").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!standingOk(p, o)) {
            p.displayClientMessage(Component.literal("Restricted - needs " + o.need().title + " standing with the Government").withStyle(ChatFormatting.RED), true);
            return;
        }
        long cost = price(p, o);
        if (!p.isCreative() && !Money.take(p, cost)) {
            p.displayClientMessage(Component.literal("Card declined - you need " + Money.fmt(cost) + " Money.").withStyle(ChatFormatting.RED), true);
            return;
        }
        ItemStack it = o.make.get();
        if (!p.addItem(it)) p.drop(it, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8F, 1.6F);
        p.displayClientMessage(Component.literal("Purchased: " + o.name).withStyle(ChatFormatting.AQUA), true);
        if (p.getRandom().nextInt(2) == 0) com.xenowarriors.faction.RepRules.GOV_BUY.apply(p);
        open(p);
    }
}
