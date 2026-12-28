package com.xenowarriors.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: a Story menu button or the end of a dialogue. */
public record StoryActionPacket(int action, String arg, int choice) {
    public static final int OPEN = 0, PICK = 1, BEGIN = 2, QUIT = 3, HUB = 4, DONE = 5, START = 6, DIFF = 7, PLAY_AS = 8,
            /** the host moved the scene on to line {@code choice} (everyone else follows) */
            LINE = 9,
            /** a bonus mission: start number {@code choice} (-1: leave the one you're on) */
            BONUS = 10,
            /** a bonus mission: send the characters in {@code arg} (save keys, commas between) on number {@code choice}; call that team back */
            BONUS_SEND = 11, BONUS_RECALL = 12,
            /** start the episode of the character in {@code arg} (story.Episodes) */
            EPISODE = 13,
            /** nothing but the menu's state again */
            SYNC = 14;

    public static void encode(StoryActionPacket m, FriendlyByteBuf b) { b.writeVarInt(m.action); b.writeUtf(m.arg, 256); b.writeVarInt(m.choice); }
    public static StoryActionPacket decode(FriendlyByteBuf b) { return new StoryActionPacket(b.readVarInt(), b.readUtf(256), b.readVarInt()); }

    public static void handle(StoryActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        {
            if (p == null) { ctx.get().setPacketHandled(true); return; }
            switch (m.action) {
                case OPEN -> com.xenowarriors.story.StoryRun.openMenu(p);
                case PICK -> com.xenowarriors.story.Story.pick(p, m.arg);
                case BEGIN -> com.xenowarriors.story.StoryRun.begin(p);
                case QUIT -> com.xenowarriors.story.StoryRun.quit(p, "You left the story mission");
                case HUB -> com.xenowarriors.story.StoryRun.visitHub(p, m.arg);
                case DONE -> com.xenowarriors.story.StoryRun.dialogueDone(p, m.arg, m.choice);
                case DIFF -> com.xenowarriors.story.Story.setDifficulty(p, m.choice());
                case PLAY_AS -> com.xenowarriors.story.StoryRun.pickForMission(p, m.arg);
                case LINE -> { com.xenowarriors.story.StoryRun.hostLine(p, m.arg, m.choice); ctx.get().setPacketHandled(true); return; }   // (no sync needed: just the line)
                case BONUS -> { if (m.choice < 0) com.xenowarriors.story.BonusQuests.quit(p); else com.xenowarriors.story.BonusQuests.start(p, m.choice); }
                case BONUS_SEND -> com.xenowarriors.story.BonusSends.send(p, m.choice, java.util.Arrays.stream(m.arg.split(",")).filter(s -> !s.isEmpty()).toList());
                case BONUS_RECALL -> com.xenowarriors.story.BonusSends.recall(p, m.choice);
                case EPISODE -> com.xenowarriors.story.Episodes.start(p, m.arg);
                case START -> { if (!com.xenowarriors.story.Story.active(p)) com.xenowarriors.story.Story.start(p); }
                default -> {}
            }
            com.xenowarriors.story.Story.sync(p);
        }
        ctx.get().setPacketHandled(true);
    }
}
