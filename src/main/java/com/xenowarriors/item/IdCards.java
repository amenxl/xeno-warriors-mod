package com.xenowarriors.item;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

/**
 * Sky IDs and Gov IDs (the user's ID cards, Dec 2026). A Skylander shows a Sky ID to get into the Royal Capital; a
 * Government character with a Gov ID can walk round a Government facility - open its things, pass its guards - without
 * setting off the alarm. Use one to look at it: your character's own card, if they have one.
 */
public final class IdCards {
    private IdCards() {}

    /** The ID card pictures there are (textures/gui/titlecard/id_<key>.png). */
    static final Map<CharacterType, String> SKY = Map.of(CharacterType.RHALIX, "id_rhalix", CharacterType.MAX, "id_max", CharacterType.SAM, "id_sam",
            CharacterType.KOIXEA, "id_koixea", CharacterType.SAINEA, "id_sainea");
    static final Map<CharacterType, String> GOV = Map.of(CharacterType.KYLE, "id_kyle");

    /** The Government's own people: Kyle, Yuri, Technica, Max (Sintrie) - and Ultima. */
    public static boolean govPerson(CharacterType t) {
        return t == CharacterType.KYLE || t == CharacterType.YURI || t == CharacterType.TECHNICA || t == CharacterType.MAX || t == CharacterType.ULTIMA;
    }

    public static boolean holds(Player p, Item id) {
        for (ItemStack s : p.getInventory().items) if (s.is(id)) return true;
        return p.getOffhandItem().is(id);
    }

    /** A Government character with their Gov ID on them: the facility's staff let them be. */
    public static boolean govCleared(Player p) {
        return p != null && govPerson(ModCapabilities.getType(p)) && holds(p, ModItems.GOV_ID.get());
    }

    /** Shows this player their own card (true), if their character has one of this kind. */
    public static boolean show(ServerPlayer p, boolean gov) {
        String card = (gov ? GOV : SKY).get(ModCapabilities.getType(p));
        if (card == null) return false;
        com.xenowarriors.network.ModNetwork.sendToPlayer(new com.xenowarriors.network.TitleCardPacket(card), p);
        return true;
    }

    /** The Sky ID / Gov ID item. */
    public static class IdItem extends Item {
        final boolean gov;

        public IdItem(boolean gov, Properties p) { super(p); this.gov = gov; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            if (p instanceof ServerPlayer sp && !show(sp, gov))
                sp.displayClientMessage(Component.literal((gov ? "Gov ID" : "Sky ID") + " - " + ModCapabilities.getType(sp).getDisplayName().getString()
                        + (gov ? ", Government staff" : ", Section 1")).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> tip, TooltipFlag f) {
            tip.add(Component.literal(gov ? "Government staff pass: walk a facility without setting off the alarm" : "Residency & travel pass: Royal Capital, Section 1").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal(gov ? "(Government characters: Kyle, Yuri, Technica, Max, Ultima)" : "(Skylanders: the Royal Guard lets you in)").withStyle(ChatFormatting.DARK_GRAY));
            tip.add(Component.literal("Use it to look at it").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
