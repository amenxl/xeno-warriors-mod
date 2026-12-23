package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.ka.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spell crystals (the user: "a section in the Kingdom Hearts equipment menu where you have to put elemental crystals in
 * to use the spells"): every Kingdom Keys / Re:Mind spell has an element, and casting it needs that element's crystal
 * set in your Spell Crystals (one each, per character) - unless the character is of that element already (a Fire
 * character casts Fire freely). The elements the mod already has use its Element Crystals; the spells' own kinds that
 * had none get new crystals: Healing, Barrier, Time and Spirit. Bots set the crystals they're given themselves, and
 * pass a spare to another of your bots that lacks it.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KhCrystals {
    private KhCrystals() {}

    public static final String ROOT = "xw_kh_crystals";

    // ------------------------------------------------------------------ the new crystals
    public static final RegistryObject<Item> HEALING = reg("healing_crystal"), BARRIER = reg("barrier_crystal"), TIME = reg("time_crystal"), SPIRIT = reg("spirit_crystal");
    private static RegistryObject<Item> reg(String id) { return com.xenowarriors.item.ModItems.ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE))); }
    public static void init() {}

    /** The kinds: an Element id, or one of the new ones. In the order shown. */
    public static final String[] KINDS = {"fire", "ice", "lightning", "water", "wind", "earth", "gravity", "light", "shadow", "void", "sound", "healing", "barrier", "time", "spirit"};
    public static final Map<String, String> SPELL = new LinkedHashMap<>();
    static {
        String[][] m = {{"magic_fire", "fire"}, {"magic_blizzard", "ice"}, {"magic_thunder", "lightning"}, {"magic_water", "water"}, {"magic_aero", "wind"},
                {"magic_gravity", "gravity"}, {"magic_magnet", "gravity"}, {"magic_cure", "healing"}, {"magic_reflect", "barrier"}, {"magic_stop", "time"},
                {"magic_auto-life", "healing"}, {"magic_balloon", "water"}, {"magic_berserk", "spirit"}, {"magic_comet", "earth"}, {"magic_death", "shadow"},
                {"magic_dispel", "barrier"}, {"magic_drain", "shadow"}, {"magic_esuna", "healing"}, {"magic_faith", "spirit"}, {"magic_haste", "time"},
                {"magic_holy", "light"}, {"magic_osmose", "shadow"}, {"magic_regen", "healing"}, {"magic_ruin", "void"}, {"magic_silence", "sound"},
                {"magic_slow", "time"}, {"magic_ultima", "void"}, {"magic_warp", "time"}};
        for (String[] e : m) SPELL.put(e[0], e[1]);
    }

    /** A spell's kind ("kingdomkeys:magic_fire" -> "fire"; null: none known - it needs nothing). */
    public static String kindOf(String spell) {
        if (spell == null) return null;
        int i = spell.indexOf(':');
        return SPELL.get(i >= 0 ? spell.substring(i + 1) : spell);
    }

    public static String title(String kind) { return kind.isEmpty() ? "" : Character.toUpperCase(kind.charAt(0)) + kind.substring(1); }

    public static int colour(String kind) {
        Element el = Element.byId(kind);
        if (el != null) return el.color;
        return switch (kind) { case "healing" -> 0x6AE88A; case "barrier" -> 0xA8E0FF; case "time" -> 0xE8D070; default -> 0xF070C0; };
    }

    /** That kind's crystal (an Element Crystal of its element, or one of the new ones). */
    public static ItemStack crystal(String kind) {
        Element el = Element.byId(kind);
        if (el != null) return com.xenowarriors.you.YouItems.crystal(el);
        Item it = switch (kind) { case "healing" -> HEALING.get(); case "barrier" -> BARRIER.get(); case "time" -> TIME.get(); default -> SPIRIT.get(); };
        return new ItemStack(it);
    }

    /** The kind of crystal this is (null: not one). */
    public static String kindOfItem(ItemStack s) {
        if (s.isEmpty()) return null;
        if (s.is(com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get())) { Element el = com.xenowarriors.you.YouItems.element(s); return el == null ? null : el.id(); }
        if (s.is(HEALING.get())) return "healing";
        if (s.is(BARRIER.get())) return "barrier";
        if (s.is(TIME.get())) return "time";
        if (s.is(SPIRIT.get())) return "spirit";
        return null;
    }

    // ------------------------------------------------------------------ who has what (per character)

    static CompoundTag root(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag d = pers.getCompound(ROOT);
        pers.put(ROOT, d);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        return d;
    }

    static CompoundTag of(Player owner, String charKey) {
        CompoundTag r = root(owner), c = r.getCompound(charKey);
        r.put(charKey, c);
        return c;
    }

    public static boolean slotted(Player owner, String charKey, String kind) { return of(owner, charKey).getBoolean(kind); }

    /** The elements a character is of (their own: no crystal needed). */
    public static List<String> ownKinds(Player owner, String charKey) {
        List<String> out = new ArrayList<>();
        var t = com.xenowarriors.character.PlayerCharacter.typeOfKey(charKey);
        if (t == com.xenowarriors.character.CharacterType.YOU) {
            var s = owner instanceof ServerPlayer sp ? com.xenowarriors.bot.PartyBots.ownSlot(sp, charKey) : null;
            if (s != null) { if (s.element != null) out.add(s.element.id()); if (s.element2 != null) out.add(s.element2.id()); }
        } else if (t != null) for (Element e : com.xenowarriors.compat.BulletInfuser.ofCharacter(t.getId())) out.add(e.id());
        return out;
    }

    /** Can this character cast this spell (no kind, their own element, or its crystal set)? */
    public static boolean allowed(Player owner, String charKey, String spell) {
        String k = kindOf(spell);
        return k == null || ownKinds(owner, charKey).contains(k) || slotted(owner, charKey, k);
    }

    public static String key(Player p) { return p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse(""); }

    /** (Tests) casts refused for want of a crystal; crystals bots set and passed on. */
    public static int refused, botSet, botPassed;

    /** Checked before a Kingdom Keys spell is cast (Magic.onUse, mixin KkMagicMixin; and our skill slots): false stops it. */
    public static boolean mayCast(Player p, String spell) {
        if (!(p instanceof ServerPlayer sp) || sp instanceof net.minecraftforge.common.util.FakePlayer) return true;
        if (sp.isCreative() || allowed(sp, key(sp), spell)) return true;
        refused++;
        String k = kindOf(spell);
        sp.displayClientMessage(Component.literal("Needs a " + title(k) + " Crystal in your Spell Crystals (Kingdom Hearts equipment)").withStyle(ChatFormatting.RED), true);
        return false;
    }

    // ------------------------------------------------------------------ setting / taking out (from the screen)

    /** Sets the crystal of this kind from their inventory (or takes it out if set). True if something changed. */
    public static boolean toggle(ServerPlayer p, String kind) {
        String key = key(p);
        CompoundTag c = of(p, key);
        if (c.getBoolean(kind)) {
            c.remove(kind);
            ItemStack back = crystal(kind);
            if (!p.getInventory().add(back)) p.drop(back, false);
            return true;
        }
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (kind.equals(kindOfItem(s))) { s.shrink(1); c.putBoolean(kind, true); return true; }
        }
        p.displayClientMessage(Component.literal("You have no " + title(kind) + " Crystal").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    public static CompoundTag state(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        String key = key(p);
        CompoundTag c = of(p, key);
        List<String> own = ownKinds(p, key);
        for (String k : KINDS) {
            int have = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (k.equals(kindOfItem(p.getInventory().getItem(i)))) have += p.getInventory().getItem(i).getCount();
            t.putInt(k, (c.getBoolean(k) ? 1 : 0) | (own.contains(k) ? 2 : 0) | (have << 2));
        }
        return t;
    }

    // ------------------------------------------------------------------ bots: set their own, pass spares on

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 100 != 63) return;
        List<PartyBotEntity> bots = new ArrayList<>(com.xenowarriors.bot.PartyBots.bots(p));
        bots.removeIf(b -> b.storyAlly() || b.journey());                        // (what they carry is a copy, or the Journey's: a crystal out of nothing)
        if (bots.isEmpty()) return;
        for (PartyBotEntity b : bots) {
            var inv = b.inventory;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                String k = kindOfItem(s);
                if (k == null) continue;
                String key = b.charKey();
                if (!slotted(p, key, k) && !ownKinds(p, key).contains(k)) { s.shrink(1); of(p, key).putBoolean(k, true); botSet++; continue; }
                // a spare: to another of your bots that lacks it
                for (PartyBotEntity o : bots) {
                    if (o == b || slotted(p, o.charKey(), k) || ownKinds(p, o.charKey()).contains(k)) continue;
                    s.shrink(1);
                    of(p, o.charKey()).putBoolean(k, true);
                    botPassed++;
                    p.displayClientMessage(Component.literal("").append(b.label()).append(" gave ").append(o.label()).append(" a " + title(k) + " Crystal").withStyle(ChatFormatting.AQUA), true);
                    break;
                }
            }
        }
    }
}
