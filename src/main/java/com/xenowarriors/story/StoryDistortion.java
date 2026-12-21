package com.xenowarriors.story;

import com.xenowarriors.distortion.Distortion;
import com.xenowarriors.distortion.Possession;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/**
 * Story mode with a made Distortion in the party: now and then (once a mission, each line only once) someone in the
 * scene remarks on it - a Vessel's claws, a Spell Caster's twisted Karma, a Corrupted Soul (or the body it's wearing).
 * Not in the flashbacks.
 */
final class StoryDistortion {
    private StoryDistortion() {}

    /** (Tests) lines shown. */
    static int shown;

    private static final Map<Distortion.Kind, List<String>> LINES = Map.of(
            Distortion.Kind.VESSEL, List.of(
                    "Is that... a Vessel? {name}, you're with us, right? Keep those claws pointed at them.",
                    "I've seen Vessels tear through walls. Glad you're on our side, {name}.",
                    "{name}, try not to break anything you don't have to. ...Okay, break that."),
            Distortion.Kind.CASTER, List.of(
                    "{name}, I can feel your Karma bending the air. A Spell Caster on our side - that's new.",
                    "The way your element hums, {name}... it's like a Distortion learned to think.",
                    "Just aim those spells at the enemy, {name}. Please."),
            Distortion.Kind.SOUL, List.of(
                    "{name}... you feel like one of those C-souls. Just don't go possessing any of us, okay?",
                    "A Corrupted Soul that talks back. Mikiko would have a lot to say about you, {name}.",
                    "Stay where I can see you, {name}. Souls like you make my skin crawl."));

    static StoryDefs.Line line(MinecraftServer s, StoryRun.Run r, List<StoryDefs.Line> sceneLines) {
        if (r.path == null || StoryNamesakes.FLASHBACKS.contains(r.path)) return null;
        String speaker = null, shownAs = null;
        for (StoryDefs.Line l : sceneLines) if (l.s() != null && !l.s().equals("narrator")) { speaker = l.s(); shownAs = l.n(); break; }
        if (speaker == null) return null;
        for (ServerPlayer p : StoryRun.players(s, r)) {
            Distortion.Kind k = Distortion.kind(com.xenowarriors.you.You.slot(p));
            if (k == null) continue;
            String name = StoryRun.nameOf(p).trim();
            if (Possession.active(p)) {
                String flag = "dist:possessed:" + Possession.inside(p);
                if (!Story.flag(p, flag)) {
                    Story.setFlag(p, flag);
                    shown++;
                    return mk(speaker, shownAs, "Wait... " + Possession.inside(p) + "? No - something else is looking out of those red eyes. {name}, is that you in there?", name);
                }
            }
            List<String> ls = LINES.get(k);
            for (int i = 0; i < ls.size(); i++) {
                String flag = "dist:" + k.name() + ":" + i;
                if (Story.flag(p, flag)) continue;
                Story.setFlag(p, flag);
                shown++;
                return mk(speaker, shownAs, ls.get(i), name);
            }
        }
        return null;
    }

    private static StoryDefs.Line mk(String speaker, String shownAs, String text, String name) {
        return new StoryDefs.Line(speaker, shownAs, text.replace("{name}", name), Map.of(), null, null, List.of());
    }
}
