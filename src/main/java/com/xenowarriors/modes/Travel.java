package com.xenowarriors.modes;

import net.minecraft.server.level.ServerPlayer;

/**
 * Going off somewhere else from where you are - a story mission, a side mission (in person or by phone), a race, a
 * Journey, the Home keys: one set of rules for all of them. Some places hold you: the Tower, VR, the Hekublade Realm,
 * a Journey, a sealed arena, a duel, being down. Others only hold you in survival: inside Aurora City and inside a Room
 * (a creative player may go - nothing ever says so).
 */
public final class Travel {
    private Travel() {}

    /** (Tests) times someone was held where they were. */
    public static int held;

    /** Why they can't go off somewhere else from here (null: they can). */
    public static String why(ServerPlayer p) {
        String w = why0(p);
        if (w != null) held++;
        return w;
    }

    private static String why0(ServerPlayer p) {
        if (com.xenowarriors.party.Duels.cantAct(p)) return "Not while you're down";
        if (com.xenowarriors.party.Duels.inDuel(p)) return "Not in the middle of a duel";
        if (com.xenowarriors.journey.Journey.inLobbyOrRun(p)) return "Not during a Journey";
        if (com.xenowarriors.tower.Tower.is(p.level()) && !inHub(p)) return "Not in the Tower";   // (the story's own world: from a hub visit you may go)
        if (com.xenowarriors.vr.Vr.inVr(p)) return "Not in VR";
        if (com.xenowarriors.mikiko.HekubladeRealm.inRealm(p)) return "Not from the Hekublade Realm";
        if (com.xenowarriors.gov.ArenaLock.sealed(p)) return "The arena's sealed - you can't leave";
        if (com.xenowarriors.story.BonusQuests.in(p)) return "Not during a bonus mission";
        if (p.isCreative() || p.isSpectator()) return null;
        if (com.xenowarriors.room.RoomTech.is(p.level()) || com.xenowarriors.room.RoomTech.inAnyRoom(p)) return "Not from inside a Room";
        if (com.xenowarriors.recarnet.Recarnet.inAurora(p.level(), p.blockPosition())) return "Not from inside Aurora City";
        return null;
    }

    /** On a story hub visit (it's in the story's own world - the Tower's dimension). */
    static boolean inHub(ServerPlayer p) {
        com.xenowarriors.story.StoryRun.Run r = com.xenowarriors.story.StoryRun.runOf(p);
        return r != null && r.hub;
    }
}
