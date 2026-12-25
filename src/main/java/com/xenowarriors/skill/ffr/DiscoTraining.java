package com.xenowarriors.skill.ffr;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.network.DiscoTrainingPacket;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.PopupPacket;
import com.xenowarriors.network.SkillAnimPacket;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Komatsu Norio's disco training (Season 3): talk to him in his Disco Dojo and dance through his four lessons, one after
 * the other, each harder than the last. Pass them all and Mikiko knows the Dance Kick, whatever his level (it's
 * otherwise a Character Level 15 skill); a Mikiko at Level 15 and up, who has it anyway, gets Komatsu's Encore on it. Any character can take the lessons; how far you are is the player's own.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DiscoTraining {
    private DiscoTraining() {}

    public static final int SEASON = 3;

    /** level: the rhythm game's (1-5); pass: the accuracy needed (%); before / after: what Komatsu says. */
    public record Lesson(String name, String song, int level, int pass, String before, String after) {}

    public static final List<Lesson> LESSONS = List.of(
            new Lesson("Find the Beat", "jigg_in_ya_boots", 1, 50, "Don't think about your feet. Listen first, ya know!", "Ya heard it! The beat's in you now."),
            new Lesson("Get It Going", "party_robot", 2, 60, "Now keep up with it! Get it going!", "That's it! You're moving like you mean it."),
            new Lesson("Words, Not Hands", "lets_get_it_started", 3, 70, "We fight with our words, not our hands. Be sure of every step!", "No doubt in those steps at all. That's good Karma."),
            new Lesson("The Dance Kick", "non_stop", 4, 75, "Last one. My own kick! Show me your soul's in it!", "The Komatsu Norio! Dance Kick! It's yours, ya heard!"));

    /** The client's own copy of how many lessons are passed. */
    public static volatile int clientDone;
    /** (Tests) lessons started; train outside the Dojo. */
    public static int started;
    public static boolean testAnywhere;

    /** Lessons this player has passed (both sides; on a client only its own player's are known). */
    public static int done(Player p) {
        if (p == null || p instanceof FakePlayer) return 0;
        if (p.level().isClientSide) return clientDone;
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> Math.max(0, Math.min(LESSONS.size(), d.discoLessons))).orElse(0);
    }

    /** Every lesson passed: Mikiko has the Dance Kick at any level. */
    public static boolean learned(Player p) { return done(p) >= LESSONS.size(); }

    /** Mikiko's skills, with the Dance Kick from Level 0 once it's been learned here (the same places in the list: loadouts don't shift). */
    public static List<SkillPool.Entry> with(Player p, CharacterType t, List<SkillPool.Entry> pool) {
        if (t != CharacterType.MIKIKO || !learned(p)) return pool;
        List<SkillPool.Entry> l = new ArrayList<>(pool);
        for (int i = 0; i < l.size(); i++) {
            SkillPool.Entry e = l.get(i);
            if (e.skill().getId().equals("dance_kick")) l.set(i, new SkillPool.Entry(e.skill(), 0, e.season(), e.hideAt()));
        }
        return l;
    }

    /** Komatsu's Encore: every lesson passed and a Mikiko of this level (the kick was his already) - it hits harder, and a second flying kick follows. */
    public static final int ENCORE_LEVEL = 15;
    public static final float ENCORE_DAMAGE = 1.3F;

    public static boolean encore(ServerPlayer p) {
        com.xenowarriors.bot.PartyBotEntity b = com.xenowarriors.bot.PartyBots.botOf(p);
        if (b != null) return learned(b.owner()) && b.botLevel() >= ENCORE_LEVEL;    // (your Mikiko bot too)
        return learned(p) && com.xenowarriors.stats.Stats.characterLevel(p) >= ENCORE_LEVEL;
    }

    /** What the lessons added to a move, for its details (client). */
    public static String bonus(String skill) {
        return skill.equals("dance_kick") && clientDone >= LESSONS.size() ? "\nKomatsu's Encore (from Level " + ENCORE_LEVEL + "): 30% more damage, and a second flying kick into the next enemy." : "";
    }

    /** For the locked move's details (Character Customization > Middle Click): the other way to get it. */
    public static String hint(String skill) { return skill.equals("dance_kick") ? "\nOr learn it sooner: Komatsu Norio's lessons at the Disco Dojo (Pine Cone City)." : ""; }

    static boolean seasonOpen(ServerPlayer p) { return com.xenowarriors.character.Seasons.highest(p.server) >= SEASON; }

    static void say(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("Komatsu Norio: ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal("\"" + line + "\"").withStyle(ChatFormatting.WHITE)));
    }

    /** Talking to him: his lessons come up. False: not open in this world yet. */
    static boolean open(ServerPlayer p) {
        if (!seasonOpen(p)) return false;
        int n = done(p);
        say(p, n == 0 ? "You want my kick? Then learn my dance first. Four lessons, ya know!" : n < LESSONS.size() ? "Back for more? Lesson " + (n + 1) + ": " + LESSONS.get(n).name() + "." : "You know it all already! Dance any lesson again, any time.");
        sync(p, true);
        return true;
    }

    /** From the screen: start a lesson ("0".."3") - the next one, or any already passed. */
    public static void start(ServerPlayer p, String arg) {
        int i;
        try { i = Integer.parseInt(arg); } catch (NumberFormatException x) { return; }
        if (i < 0 || i >= LESSONS.size() || i > done(p)) return;
        if (!seasonOpen(p)) { p.displayClientMessage(Component.literal("Season " + SEASON + " content is locked").withStyle(ChatFormatting.RED), true); return; }
        if (!testAnywhere && !DiscoDojo.inside(p)) { p.displayClientMessage(Component.literal("Komatsu's lessons are at the Disco Dojo").withStyle(ChatFormatting.RED), true); return; }
        if (!p.isAlive() || KamatsuNorio.dancing(p) || com.xenowarriors.game.Rhythm.busy(p)) return;
        Lesson ls = LESSONS.get(i);
        say(p, ls.before());
        if (com.xenowarriors.game.Rhythm.startPractice(p, ls.level(), p.getRandom().nextLong(), ls.song(), r -> { if (!r.quit() && p.isAlive()) finish(p, i, r.accuracy() / 10F); })) started++;
    }

    /** A lesson danced to the end, with this accuracy (%). */
    public static void finish(ServerPlayer p, int i, float acc) {
        Lesson ls = LESSONS.get(i);
        int shown = (int) Math.floor(acc);                                       // (never rounded up to a pass)
        boolean pass = acc >= ls.pass();
        p.sendSystemMessage(Component.literal("Lesson " + (i + 1) + " - " + ls.name() + ": " + shown + "% (" + ls.pass() + "% to pass) - ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(pass ? "passed!" : "not yet").withStyle(pass ? ChatFormatting.GREEN : ChatFormatting.RED)));
        if (!pass) {
            say(p, acc >= ls.pass() - 10 ? "So close! One more time!" : "Shake it off and feel the music. Again!");
            sync(p, false);
            return;
        }
        boolean first = i == done(p);
        if (first) p.getCapability(ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> d.discoLessons = i + 1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
        say(p, ls.after());
        sync(p, false);
        if (first && learned(p)) reward(p);
    }

    private static void reward(ServerPlayer p) {
        com.xenowarriors.skill.SkillManager.syncLoadout(p);
        com.xenowarriors.toggle.Toggles.send(p);                                 // (it's a middle click move)
        ModNetwork.sendToTrackingAndSelf(new SkillAnimPacket(p.getId(), SkillAnimPacket.DANCE_KICK, false), p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.1F);
        boolean mikiko = com.xenowarriors.you.You.slot(p) == null && ModCapabilities.getType(p) == CharacterType.MIKIKO;
        boolean encore = mikiko && encore(p);
        String how = mikiko ? "Pick it in Character Customization > Middle Click." : "Play as Mikiko and pick it in Character Customization > Middle Click.";
        String title = encore ? "Komatsu's Encore learned!" : "Dance Kick learned!";
        String what = encore ? "Mikiko's Dance Kick hits 30% harder now, and a second flying kick goes into the next enemy."
                : "Mikiko can use it at any level now, and from Level " + ENCORE_LEVEL + " it gets Komatsu's Encore: more damage and a second flying kick. " + how;
        PopupPacket.send(p, PopupPacket.GOOD, p.getUUID(), ModCapabilities.getType(p).ordinal(), -1, title, encore ? what : "Mikiko can use it at any level now. " + how, "happy");   // (a pop-up takes 160 letters at most: the rest is in the chat line)
        p.sendSystemMessage(Component.literal(title + " ").withStyle(ChatFormatting.GOLD).append(Component.literal(what).withStyle(ChatFormatting.GRAY)));
        if (encore) say(p, "You had the kick already? Then take my Encore. Leave 'em wanting more, ya know!");
    }

    public static void sync(ServerPlayer p, boolean open) { ModNetwork.sendToPlayer(new DiscoTrainingPacket(done(p), open), p); }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p, false); }
}
