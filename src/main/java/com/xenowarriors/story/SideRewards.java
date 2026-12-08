package com.xenowarriors.story;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What finishing some side missions teaches a character of your own (you.YouLearn). */
final class SideRewards {
    private SideRewards() {}

    /** Garry's and Stevie's rap practice: both done, and they teach your own character Kamatsu Norio Style of Life (their master's). */
    static void completed(ServerPlayer p, StoryDefs.Side d) {
        if (!d.rap() || com.xenowarriors.you.You.slot(p) == null) return;
        boolean garry = StorySides.doneOnce(p, "garry:rap"), stevie = StorySides.doneOnce(p, "stevie:rap");
        if (garry && stevie) com.xenowarriors.you.YouLearn.teach(p, com.xenowarriors.you.YouLearn.STYLE_OF_LIFE, "Kamatsu Norio Style of Life", "Garry and Stevie");
        else p.sendSystemMessage(Component.literal("Finish " + (garry ? "Stevie" : "Garry") + "'s rap practice too, and the brothers will teach you their master's Kamatsu Norio Style of Life.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
