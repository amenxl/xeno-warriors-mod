package com.xenowarriors;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * A world closing clears what was going on in it - side missions, story runs, parties, party games, duels, trials... In
 * single player the game keeps running between worlds, so these used to carry over into the next world you opened
 * (the same player, so a side mission from the old world was still "active" in a new one).
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID)
public final class ServerReset {
    private ServerReset() {}

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        run(com.xenowarriors.story.StorySides::serverReset);
        run(com.xenowarriors.story.BonusQuests::serverReset);
        run(com.xenowarriors.story.StoryRaces::serverReset);
        run(com.xenowarriors.story.StoryRun::serverReset);
        run(com.xenowarriors.story.StoryScenes::serverReset);
        run(com.xenowarriors.story.VehicleTrack::serverReset);
        run(com.xenowarriors.bot.BotPartyTime::serverReset);
        run(com.xenowarriors.bot.BotRainTent::serverReset);
        run(com.xenowarriors.bot.BotPartyGames::serverReset);
        run(com.xenowarriors.game.Rhythm::serverReset);
        run(com.xenowarriors.game.Uno::serverReset);
        run(com.xenowarriors.game.PvpGames::serverReset);
        run(com.xenowarriors.toggle.Stances::serverReset);
        run(com.xenowarriors.bot.BotEndEyes::serverReset);
        run(com.xenowarriors.music.Speakers::serverReset);
        run(com.xenowarriors.story.FrontDesk::serverReset);
        run(com.xenowarriors.skill.ffr.KamatsuNorio::serverReset);
        run(com.xenowarriors.skill.ffr.DiscoDojo::serverReset);
        run(com.xenowarriors.story.MissionBounds::serverReset);
        run(com.xenowarriors.home.HomeBases::serverReset);
        run(com.xenowarriors.soul.SoulSnatches::serverReset);
        run(com.xenowarriors.compat.PartyMissionItems::serverReset);
        run(com.xenowarriors.bot.BotPicnic::serverReset);
        run(com.xenowarriors.bot.PartyCrowd::serverReset);
        run(com.xenowarriors.party.SenzuRevive::serverReset);
        run(com.xenowarriors.party.ReviveCircle::clear);
        run(com.xenowarriors.defense.Defense::serverReset);
        run(com.xenowarriors.compat.DmzBotFoes::serverReset);
        run(com.xenowarriors.cake.BotCakes::serverReset);
        run(com.xenowarriors.bot.BotRps::serverReset);
        run(com.xenowarriors.you.YouAngel::serverReset);
        run(com.xenowarriors.you.BeatboxFans::serverReset);
        run(com.xenowarriors.party.Duels::serverReset);
        run(com.xenowarriors.party.Parties::serverReset);
        run(com.xenowarriors.recarnet.Residents::serverReset);
    }

    private static void run(Runnable r) {
        try { r.run(); } catch (Throwable t) { XenoWarriors.LOGGER.warn("Reset after the world closed", t); }
    }
}
