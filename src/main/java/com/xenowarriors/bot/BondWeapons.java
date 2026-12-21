package com.xenowarriors.bot;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Their weapon, at max bond: at bond {@link #BOND} with a character, their bot's menu has "Their weapon" - they give you
 * a copy of their signature weapon (enchanted: Sharpness V, Unbreaking III, Mending), once per character. Not Rhalix or
 * Mikiko (their weapons are theirs alone). Someone without a signature weapon gives you what they fight with (whatever
 * weapon they hold), or tells you they fight barehanded.
 */
public final class BondWeapons {
    private BondWeapons() {}

    public static final int BOND = 100;
    private static final String GIVEN = "xw_bond_weapons";
    /** (Tests) weapons handed out. */
    public static int given;

    /** Their signature weapon(s) (empty: none of their own). */
    public static List<Item> weaponsOf(CharacterType t) {
        List<Item> l = new ArrayList<>();
        switch (t) {
            case SAM -> l.add(ModItems.SAM_BAT.get());
            case MAX -> l.add(ModItems.MAX_KNIFE.get());
            case KYRIE -> l.add(ModItems.KYRIE_RAPIER.get());
            case LEXY -> l.add(ModItems.LEXY_CLAWS.get());
            case ZANE -> { l.add(ModItems.ZANE_BROOM.get()); l.add(ModItems.MAGICAL_ORB.get()); }   // (and his Magical Orb)
            case LOGAN -> l.add(ModItems.LOGAN_BLADE.get());
            case KEITA -> l.add(ModItems.KEITA_BLADE.get());
            case SENJU -> l.add(ModItems.SENJU_BLADE.get());
            case CHASE -> { l.add(ModItems.ASH_TO_ASH.get()); l.add(ModItems.DUST_TO_DUST.get()); }
            case GARRY -> l.add(ModItems.MICROPHONE.get());
            case ZACK -> l.add(ModItems.ZACK_KNIFE.get());
            case KAITLYN -> l.add(ModItems.KAITLYN_AXE.get());
            case AIONI -> l.add(ModItems.AIONI_GUITAR.get());
            case DEMON_BARRY -> l.add(ModItems.BARRY_GLOVE_BLADE.get());
            default -> {}
        }
        return l;
    }

    /** Whether you can ask this character at all (everyone but Rhalix and Mikiko, and the show's characters only). */
    public static boolean offers(CharacterType t) { return t != CharacterType.RHALIX && t != CharacterType.MIKIKO && t != CharacterType.YOU && t != CharacterType.NONE; }

    private static CompoundTag keep(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static boolean had(Player p, CharacterType t) { return keep(p).getCompound(GIVEN).getBoolean(t.getId()); }

    /** You ask this bot (its menu) for its weapon. */
    public static void ask(ServerPlayer p, PartyBotEntity b) {
        CharacterType t = b.character();
        Component who = b.label();
        if (!offers(t)) {
            p.displayClientMessage(Component.empty().append(who).append(": \"" + (t == CharacterType.RHALIX || t == CharacterType.MIKIKO ? "Sorry - this one stays with me." : "I don't have one to give.") + "\"").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        int bond = com.xenowarriors.party.Bonds.level(p, b.charKey());
        if (bond < BOND) { p.displayClientMessage(Component.empty().append(who).append(": \"My weapon? Only to someone I'd trust with my life.\" (bond " + bond + "/" + BOND + ")").withStyle(ChatFormatting.GRAY), false); return; }
        if (had(p, t) && t == CharacterType.ZANE && !keep(p).getCompound(GIVEN).getBoolean("zane_orb")) {   // (his broom from before the orb was added: the orb now)
            ItemStack orb = new ItemStack(ModItems.MAGICAL_ORB.get());
            if (!p.getInventory().add(orb)) p.drop(orb, false);
            CompoundTag g = keep(p).getCompound(GIVEN); g.putBoolean("zane_orb", true); keep(p).put(GIVEN, g);
            given++;
            p.sendSystemMessage(Component.empty().append(who).append(": \"Here - my Magical Orb. It holds the spells of the past mages. Take good care of it.\"").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (had(p, t)) { p.displayClientMessage(Component.empty().append(who).append(": \"You've already got mine - take care of it.\"").withStyle(ChatFormatting.AQUA), false); return; }
        List<ItemStack> gifts = new ArrayList<>();
        for (Item i : weaponsOf(t)) gifts.add(new ItemStack(i));
        if (gifts.isEmpty()) {                                                         // no signature weapon: what they fight with
            ItemStack h = b.getMainHandItem();
            if (!h.isEmpty() && (h.getItem() instanceof net.minecraft.world.item.SwordItem || h.getItem() instanceof net.minecraft.world.item.AxeItem
                    || h.getItem() instanceof net.minecraft.world.item.TridentItem || com.xenowarriors.compat.TaczGuns.isGun(h))) gifts.add(h.copyWithCount(1));
        }
        if (gifts.isEmpty()) { p.displayClientMessage(Component.empty().append(who).append(": \"I fight with these.\" (they hold up their fists - no weapon to give)").withStyle(ChatFormatting.GRAY), false); return; }
        for (ItemStack s : gifts) {
            if (s.isDamageableItem()) {
                s.enchant(Enchantments.SHARPNESS, 5); s.enchant(Enchantments.UNBREAKING, 3); s.enchant(Enchantments.MENDING, 1);
            }
            s.getOrCreateTagElement("display");
            var lore = new net.minecraft.nbt.ListTag();
            lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal("A gift from " + t.getDisplayName().getString() + " (bond " + BOND + ")").withStyle(ChatFormatting.GOLD))));
            s.getOrCreateTagElement("display").put("Lore", lore);
            if (!p.getInventory().add(s)) p.drop(s, false);
        }
        CompoundTag g = keep(p).getCompound(GIVEN); g.putBoolean(t.getId(), true);
        if (t == CharacterType.ZANE) g.putBoolean("zane_orb", true);
        keep(p).put(GIVEN, g);
        given++;
        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0.2);
        p.sendSystemMessage(Component.empty().append(who).append(": \"Here. My weapon" + (gifts.size() > 1 ? "s" : "") + " - I trust you with " + (gifts.size() > 1 ? "them" : "it") + ".\"").withStyle(ChatFormatting.GOLD));
    }

    /** (Tests) */
    public static void forgetForTest(ServerPlayer p, CharacterType t) { CompoundTag g = keep(p).getCompound(GIVEN); g.remove(t.getId()); if (t == CharacterType.ZANE) g.remove("zane_orb"); keep(p).put(GIVEN, g); }
}
