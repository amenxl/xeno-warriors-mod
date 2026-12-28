package com.xenowarriors.story;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.combat.SkillContext;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * Character episodes: a short mission of their own for each of the show's characters (data/xenowarriors/story/episodes.json),
 * played as them. Each opens with a high bond with them (or by having levelled them up yourself), story mode on or off,
 * and the first time you finish one their ultimates hit harder for good - when you play them, and as your bot.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Episodes {
    private Episodes() {}

    /** What opens an episode: this bond with them, or them at this level. */
    public static final int BOND = 50, LEVEL = 20;
    /** Their ultimates' damage once their episode's done. */
    public static final float PERK = 1.2F;
    /** (Tests) ultimate hits made stronger. */
    public static int boosted;

    public static StoryDefs.Mission of(String ch) {
        StoryDefs.Path pd = StoryDefs.path(StoryDefs.EPISODES);
        if (pd != null) for (StoryDefs.Mission m : pd.missions()) if (m.id().equals(ch)) return m;
        return null;
    }

    public static boolean done(Player p, String ch) { return Story.episodes(p).contains(ch); }

    /** Why this character's episode can't be played yet (null: it can). Karma Level aside. */
    public static String why(ServerPlayer p, String ch) { return why(p, ch, p.isCreative()); }

    private static String why(ServerPlayer p, String ch, boolean creative) {
        CharacterType t = CharacterType.byId(ch);
        if (of(ch) == null || t == CharacterType.NONE) return "No episode";
        if (!com.xenowarriors.character.Seasons.unlocked(p.server, t.season())) return "Season " + t.season() + " is locked";
        if (Story.active(p) && !Story.finished(p) && !Story.met(p, ch) && !Story.unlocked(p).contains(ch)) return "Story mode: you haven't met them yet";
        if (done(p, ch) || creative) return null;
        int bond = Story.bond(p, t), lv = PartyBots.levelFor(p, ch);
        if (bond < BOND && lv < LEVEL) return "Needs bond " + BOND + " with them (now " + bond + "), or them at Level " + LEVEL + " (now " + lv + ")";
        return null;
    }

    /** What they'd say about it when you talk to them (null: not open, or done already). */
    static String offer(ServerPlayer p, String ch) {
        StoryDefs.Mission m = of(ch);
        return m == null || done(p, ch) || why(p, ch, false) != null ? null : "Their episode: \"" + m.title() + "\" - " + m.desc();
    }

    public static void start(ServerPlayer p, String ch) {
        StoryDefs.Mission m = of(ch);
        String no = why(p, ch);
        if (m == null || no != null) { p.displayClientMessage(Component.literal(no == null ? "No episode" : no).withStyle(ChatFormatting.RED), true); return; }
        if (BonusQuests.in(p) || StorySides.inSide(p)) { p.displayClientMessage(Component.literal("Finish the mission you're on first").withStyle(ChatFormatting.RED), true); return; }
        StoryRun.beginEpisode(p, m);
    }

    /** Finished: the first time, their ultimates are stronger from now on. */
    static void finished(ServerPlayer p, StoryDefs.Mission m) {
        if (done(p, m.id())) return;
        Story.episodeDone(p, m.id());
        String n = CharacterType.byId(m.id()).getDisplayName().getString();
        p.sendSystemMessage(Component.literal(n + "'s episode complete - their ultimates do " + Math.round((PERK - 1) * 100) + "% more damage from now on, when you play them and as your bot!").withStyle(ChatFormatting.GOLD));
    }

    /** The reward: an ultimate of theirs, used by you as them or by your bot of them. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        if (!SkillContext.active() || !(SkillContext.caster() instanceof net.minecraft.world.entity.LivingEntity c) || e.getEntity() == c) return;
        String id = SkillContext.skill();
        if (id == null) return;
        PartyBotEntity b = PartyBots.botOf(c);
        ServerPlayer o = b != null ? b.owner() : c instanceof ServerPlayer sp && !(sp instanceof net.minecraftforge.common.util.FakePlayer) ? sp : null;
        CharacterType t = b != null ? b.character() : o != null ? ModCapabilities.getType(o) : CharacterType.NONE;
        if (o == null || t == CharacterType.NONE || t == CharacterType.YOU || !done(o, t.getId())) return;
        for (SkillPool.Entry u : SkillPool.ultimates(t)) if (u.skill().getId().equals(id)) { e.setAmount(e.getAmount() * PERK); boosted++; return; }
    }

    /** Into the Story menu's state. */
    static void state(ServerPlayer p, CompoundTag t) {
        StoryDefs.Path pd = StoryDefs.path(StoryDefs.EPISODES);
        ListTag l = new ListTag();
        Set<String> done = Story.episodes(p);
        if (pd != null) for (StoryDefs.Mission m : pd.missions()) {
            CharacterType c = CharacterType.byId(m.id());
            if (!com.xenowarriors.character.Seasons.unlocked(p.server, c.season())) continue;   // (not even listed)
            CompoundTag e = new CompoundTag();
            String why = why(p, m.id());
            e.putString("id", m.id()); e.putString("title", m.title()); e.putString("desc", m.desc() == null ? "" : m.desc());
            e.putString("why", why == null ? "" : why); e.putBoolean("done", done.contains(m.id()));
            e.putInt("karma", Story.karmaFor(p, m)); e.putInt("foeLv", Story.avgFoeLevel(p, m)); e.putInt("money", m.money());
            l.add(e);
        }
        t.put("eps", l);
    }

    /** (Tests) */
    public static void finishForTest(ServerPlayer p, String ch) { StoryDefs.Mission m = of(ch); if (m != null) finished(p, m); }
}
