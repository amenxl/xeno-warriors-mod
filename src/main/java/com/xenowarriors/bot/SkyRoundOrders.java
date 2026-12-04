package com.xenowarriors.bot;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.compat.SkyTechRounds;
import com.xenowarriors.compat.TaczGuns;
import com.xenowarriors.item.AmmoBeltItem;
import com.xenowarriors.network.RequestsPacket;
import com.xenowarriors.party.Bonds;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Sky Rounds from the Gov's people: Yuri and Technica (bond {@link #BOND}+) turn {@link #BATCH} of your plain rounds
 * into Sky Rounds - no Sky Crystals needed (Gov supplies) - but it takes them {@link #MINUTES} minutes. Asked for in the
 * phone's Requests app; the kind is the gun in your hand's (or the first rounds in your bag). Each works on one order
 * at a time; done, the rounds come to you (into an Ammo Belt if you carry one).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SkyRoundOrders {
    private SkyRoundOrders() {}

    public static final CharacterType[] MAKERS = {CharacterType.YURI, CharacterType.TECHNICA};
    public static final int BOND = 50, BATCH = 32, MINUTES = 6;
    public static final String PREFIX = "sky:";
    private static final String ROOT = "xw_sky_orders";

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT); }
    private static void save(Player p, CompoundTag r) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        pers.put(ROOT, r);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    /** The plain kind of rounds an order would be for: the gun in your hand's, or the first plain rounds in your bag. */
    static ItemStack kind(ServerPlayer p) {
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack g = p.getItemInHand(h);
            if (TaczGuns.isGun(g)) { ItemStack k = TaczGuns.ammoFor(g, 1); if (!k.isEmpty()) return k; }
        }
        for (ItemStack s : p.getInventory().items) if (AmmoBeltItem.isAmmo(s) && !SkyTechRounds.isSky(s)) return s.copyWithCount(1);
        return ItemStack.EMPTY;
    }

    /** Plain rounds of this kind you have (bag and belts). */
    static int have(ServerPlayer p, ItemStack kind) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (ItemStack.isSameItemSameTags(s, kind)) n += s.getCount();
        for (ItemStack b : AmmoBeltItem.belts(p)) n += AmmoBeltItem.count(b, kind);
        return n;
    }

    static void take(ServerPlayer p, ItemStack kind, int n) {
        for (ItemStack s : p.getInventory().items) {
            if (n <= 0) return;
            if (!ItemStack.isSameItemSameTags(s, kind)) continue;
            int t = Math.min(n, s.getCount()); s.shrink(t); n -= t;
        }
        for (ItemStack b : AmmoBeltItem.belts(p)) {
            if (n <= 0) return;
            for (ItemStack out : AmmoBeltItem.extract(b, kind, n)) n -= out.getCount();
        }
    }

    public static boolean open(ServerPlayer p, CharacterType t) { return Bonds.level(p, t.getId()) >= BOND; }

    /** The app's entries (makers you're close enough to): ask, or how long the order still takes. */
    static List<RequestsPacket.Entry> entries(ServerPlayer p) {
        List<RequestsPacket.Entry> l = new ArrayList<>();
        CompoundTag r = root(p);
        long now = p.server.overworld().getGameTime();
        ItemStack kind = kind(p);
        for (CharacterType t : MAKERS) {
            if (!open(p, t)) continue;
            String nm = t.getDisplayName().getString();
            CompoundTag o = r.getCompound(t.getId());
            if (o.contains("until")) {
                ItemStack k = ItemStack.of(o.getCompound("kind"));
                l.add(new RequestsPacket.Entry(PREFIX + t.getId(), t.getId(), nm + ": making your Sky Rounds", SkyTechRounds.make(k.copyWithCount(1)), o.getInt("n"), 0,
                        0, Math.max(0, (int) Math.ceil((o.getLong("until") - now) / 1200.0))));
            } else l.add(new RequestsPacket.Entry(PREFIX + t.getId(), t.getId(), nm + ": make Sky Rounds", kind.isEmpty() ? ItemStack.EMPTY : SkyTechRounds.make(kind.copy()), BATCH, 0,
                    kind.isEmpty() ? 0 : have(p, kind), -1));
        }
        return l;
    }

    /** (Tests) orders taken and delivered. */
    public static int ordered, delivered;

    /** Asking one of them ("sky:yuri"): takes the rounds, starts the order. */
    static boolean serve(ServerPlayer p, String key) {
        CharacterType t = CharacterType.byId(key.substring(PREFIX.length()));
        if (t == null || !java.util.Arrays.asList(MAKERS).contains(t)) return false;
        String nm = t.getDisplayName().getString();
        if (!open(p, t)) { p.displayClientMessage(Component.literal(nm + " only makes Sky Rounds for close friends (bond " + BOND + ")").withStyle(ChatFormatting.RED), true); return false; }
        CompoundTag r = root(p);
        if (r.getCompound(t.getId()).contains("until")) { p.displayClientMessage(Component.literal(nm + "'s still working on your last order").withStyle(ChatFormatting.GRAY), true); return false; }
        ItemStack kind = kind(p);
        if (kind.isEmpty()) { p.displayClientMessage(Component.literal("Hold a gun (or carry its rounds) so " + nm + " knows which rounds").withStyle(ChatFormatting.RED), true); return false; }
        if (have(p, kind) < BATCH) { p.displayClientMessage(Component.literal(nm + " needs " + BATCH + " of your rounds to work on").withStyle(ChatFormatting.RED), true); return false; }
        take(p, kind, BATCH);
        CompoundTag o = new CompoundTag();
        o.put("kind", kind.copyWithCount(1).save(new CompoundTag()));
        o.putInt("n", BATCH);
        o.putLong("until", p.server.overworld().getGameTime() + MINUTES * 1200L);
        r.put(t.getId(), o);
        save(p, r);
        ordered++;
        p.sendSystemMessage(Component.literal(nm + ": \"Leave it with me - your Sky Rounds will be ready in about " + MINUTES + " minutes.\"").withStyle(st -> st.withColor(t.getColor() & 0xFFFFFF)));
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.7F, 1.2F);
        BotItemRequests.open(p);
        return true;
    }

    /** Finished orders come to you. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 17) return;
        deliver(p, false);
    }

    /** Hands over every finished order (all of them with {@code now}: tests). */
    public static int deliver(ServerPlayer p, boolean now) {
        CompoundTag r = root(p);
        if (r.isEmpty()) return 0;
        long t = p.server.overworld().getGameTime();
        int n = 0;
        for (String k : new ArrayList<>(r.getAllKeys())) {
            CompoundTag o = r.getCompound(k);
            if (!o.contains("until") || (!now && t < o.getLong("until"))) continue;
            ItemStack sky = SkyTechRounds.make(ItemStack.of(o.getCompound("kind")).copyWithCount(Math.max(1, o.getInt("n"))));
            r.remove(k);
            if (sky.isEmpty()) continue;
            int c = sky.getCount();
            AmmoBeltItem.stow(p, sky);
            if (!sky.isEmpty() && !p.getInventory().add(sky)) p.drop(sky, false);
            n += c; delivered += c;
            CharacterType ct = CharacterType.byId(k);
            String nm = ct == null ? k : ct.getDisplayName().getString();
            p.sendSystemMessage(Component.literal(nm + " finished your " + c + " Sky Rounds!").withStyle(ChatFormatting.AQUA));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
        }
        save(p, r);
        return n;
    }
}
