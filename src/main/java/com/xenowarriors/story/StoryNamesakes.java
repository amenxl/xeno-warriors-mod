package com.xenowarriors.story;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Easter eggs: a player whose character is named like someone in the story (their own warrior's name, or their player
 * name) gets reactions in story mode - the namesake themselves when they're in the scene, or someone who knows them.
 * One a mission, at its first scene with someone to react, and each line only once per player. {name} is their name.
 */
public final class StoryNamesakes {
    private StoryNamesakes() {}

    /** One name's reactions: by the namesake (speaker id {@code self}), and by others (speaker id -> line). */
    record Egg(String self, List<String> selfLines, Map<String, String> others) {}

    static final Map<String, Egg> EGGS = new LinkedHashMap<>();
    /** other spellings -> the name in EGGS */
    static final Map<String, String> ALIASES = new LinkedHashMap<>();

    private static void egg(String name, String self, String[] selfLines, String... others) {
        Map<String, String> o = new LinkedHashMap<>();
        for (int i = 0; i + 1 < others.length; i += 2) o.put(others[i], others[i + 1]);
        EGGS.put(name, new Egg(self, selfLines == null ? List.of() : List.of(selfLines), o));
    }

    static {
        egg("rhalix", "rhalix", new String[]{
                "Rhalix? ...That's MY name. Then you'd better be a good one. Nobody drags this name through the mud on my watch.",
                "Two Rhalixes on one team. Max, don't even start."},
                "max", "Captain, there's two of you now. I'm calling this one Rhalix Junior.",
                "sam", "Wait, which Rhalix is the captain?! ...Okay, the one with the wings. Got it.",
                "kyrie", "Wonderful. Another Rhalix. The first one was plenty.");
        egg("mikiko", "mikiko", new String[]{
                "Mikiko? Hey, you got a girl's name too! Welcome to the club. We Manifest Greatness around here.",
                "Someone else named Mikiko. Okay. Just don't eat my snacks."},
                "fox_girl", "Two Mikikos on my farm. Lord help my crops.",
                "rhalix", "Mikiko? Like... our Mikiko? You're not going to eat the whole fridge too, are you?",
                "zane", "Yo, Mikiko, your name twin's here!");
        egg("max", "max", new String[]{
                "...Max. You picked Max. Good choice. Nobody asks questions about a name like Max.",
                "Another Max? Kyrie's going to start calling you Maxine too, you know."},
                "kyrie", "Max, there's another one of you. Maxine the Second, then.",
                "technica", "Another Max? Sorry. I'm already married to one.",
                "rhalix", "Max, you've got a namesake. Try not to give each other ideas.");
        egg("sintrie", "max", new String[]{
                "(Quietly) ...Where did you hear that name? Nobody calls me that. Not anymore."},
                "kyle", "Sintrie? Ha. Now THAT's a name I didn't expect on a stranger.");
        egg("sam", "sam", new String[]{
                "Your name's Sam?! There's only room for ONE Detective Sam! ...Okay, fine. You can be my partner.",
                "Two Sams! Double the head-beating!"},
                "rhalix", "Sam, you've got a twin. Please don't teach them anything.",
                "max", "Great. Two of them. Hide the apple juice.");
        egg("dylan", "sam", new String[]{
                "D-Dylan?! How do you - I mean. Cool name. Never heard it before. Nope. Not once."});
        egg("kyrie", "kyrie", new String[]{
                "Kyrie? You took a Royal's name. ...At least make it look fashionable.",
                "There can only be one Kyrie. ...But I'll allow it. This once."},
                "max", "Another Kyrie. This one's not going to throw me in jail without milk, right?",
                "rhalix", "Kyrie, look. You've got a fan.");
        egg("lexy", "lexy", new String[]{
                "Oh! We have the same name... (Happy) That's kind of nice, actually.",
                "Lexy? Me too! ...Sorry. I don't know why I got so excited."},
                "max", "Lexy number two. Let's not lose this one for two weeks, Captain.",
                "rhalix", "Another Lexy. I'm keeping an eye on both of you.");
        egg("persephone", "persephone", new String[]{
                "My name? ...Cute. Are you a demon too?",
                "Persephone? Heh. Ava's going to love you."},
                "ava", "Persephone, look! They named themselves after you! ...Can we keep them?");
        egg("ava", "ava", new String[]{
                "Ava?! You're named after ME? (Happy) This is the best day ever!",
                "Two Avas! Persephone, we have to keep this one!"},
                "persephone", "...Your name's Ava. Okay. Then I'll protect you too.",
                "kill", "...Don't say that name so loud around here.");
        egg("ultima", "ultima", new String[]{
                "Ultima. You chose MY name. ...Bold. Let's see if you can keep up with it.",
                "My chip says your name is Ultima. My chip says that's a mistake."},
                "yuri", "Ultima?! That's big bro's name! ...Okay, you can be little bro. Or little sis!",
                "kyle", "Ultima? Project names aren't for civilians. ...Marvelous, though.",
                "mikiko", "Ultima? Dude. I've seen what the real one does. Change it.");
        egg("aniri", "ultima", new String[]{
                "...Aniri. Nobody's called me that since the Tenjo house."},
                "yuri", "A-Aniri? That's... that's big bro's real name. (Quietly) God loves us.");
        egg("yuri", "yuri", new String[]{
                "Yuri? Like me?! Do you also lose your keys every five minutes? ...Where ARE my keys?",
                "Another Yuri! Quick, what's two thousand times four hundred and six? ...Kidding. Mostly."},
                "ultima", "Yuri? ...You're nothing like my little sister. But fine.",
                "technica", "Another Yuri? Please tell me you're not building a bomb too.");
        egg("minta", null, null,
                "yuri", "Minta...? That was my big sister's name. (Small voice) She'd have liked you.",
                "ultima", "...Minta. Don't wear that name lightly.",
                "kyle", "Minta. I remember a Minta. ...Never mind.");
        egg("kyle", "kyle", new String[]{
                "Kyle? How marvelous. Someone with taste in names. Let's keep working together.",
                "My name? Interesting. I'll be watching your numbers very closely."},
                "technica", "Your name's Kyle? ...I'm keeping my eye on you.",
                "zack", "Kyle. Of course it's Kyle. Do NOT touch me.",
                "sam", "Kyle?! Like the evil Gov guy?! I'm watching you!");
        egg("technica", "technica", new String[]{
                "Technica? (smiles) Good taste. Just don't let anyone put a chip on you.",
                "Another Tech. ...Don't tell Max. He'll get confused."},
                "max", "Technica? That's my wife's name. You don't get to have it. ...Fine. You can have it.",
                "kyle", "Two Technicas. Marvelous. Double the data.");
        egg("zane", "zane", new String[]{
                "Zane?! No way, you got my name! Are you a rapper too? I CHALLENGE YOU.",
                "Another Zane. The Mana's mine though. Get your own."},
                "mikiko", "Zane? Ha! Another one. This one better not lose a rap battle too.",
                "fox_girl", "Two Zanes. Somebody hide the broom.");
        egg("kaeru", "kaeru", new String[]{
                "Kaeru? That's me! ...Senpai, there are two of me now!",
                "My name! You can't have it! ...Okay. You can borrow it."},
                "mikiko", "Kaeru? Okay, which one of you is in my sword right now?",
                "fox_girl", "Kaeru... You'd better have a good nose to go with that name.");
        egg("kitsune", "fox_girl", new String[]{
                "Kitsune? You named yourself after me? Then you work on my farm. Starting now.",
                "Hmph. A Kitsune with no tail. ...I know the feeling."},
                "mikiko", "Kitsune?! Like MY Kitsune? Nope. Not cool. ...Okay, it's kind of cool.");
        egg("zack", "zack", new String[]{
                "Zack. Cool name. Don't make it look bad.",
                "Another Zack? Kaitlyn, don't."},
                "kaitlyn", "Zack, there's another you! Hehe! I'll tell Zack about you. ...Wait.",
                "aioni", "Two Zacks. Then train twice as hard.");
        egg("kaitlyn", "kaitlyn", new String[]{
                "Kaitlyn? Hehe! You're fun already!",
                "My name! Zack, look! I have a twin!"},
                "zack", "Kaitlyn...? You'd better be nice. That's my girl's name.");
        egg("garry", "garry", new String[]{
                "Garry?! That's what's good! Green Garry salutes you! (beatboxes)",
                "Another Garry? Nah, there's only one beatbox in this town. ...Okay. Two."},
                "stevie", "Two Garrys?! I challenge BOTH of you! To a rap off!");
        egg("stevie", "stevie", new String[]{
                "Purple Stevie, meet... Stevie! Okay, you do the rest of the intro.",
                "Stevie? Fun name, yo. I challenge you to a rap off!"},
                "garry", "Stevie number two. Who let him cook!");
        egg("keita", "keita", new String[]{
                "Keita? Hehe. I like this one. ...zzz.",
                "Mm? Another me. Good. You take watch... zzz."},
                "logan", "Another Keita. Wake up. Both of you.",
                "kill", "Two Keitas and neither of them awake.");
        egg("logan", "logan", new String[]{
                "Logan? (Confident) A strong name. You'd better earn it.",
                "Another Logan. The Capital only needs one, but... fine."},
                "keita", "Mm? Two Logans? ...Wake me when you're done arguing. ...zzz.");
        egg("kill", "kill", new String[]{
                "...Kill? That's not even my real name. Weird pick.",
                "You named yourself Kill? ...Fine. You're not the weakest. That's still me. Don't tell anyone."},
                "logan", "A second Kill. The leader will love this.");
        egg("senju", "senju", new String[]{
                "Senju. You took my name. You'd better be stronger than it.",
                "...Another Senju. Rhalix still owes me a battle. You'll do in the meantime."},
                "chase", "Senju? ...Hm. You've got big shoes to fill.");
        egg("chase", "chase", new String[]{
                "Chase. ...If I ever see you fighting another Keeper with that name, you're dead.",
                "Hm. A name like mine. Don't waste it."},
                "senju", "Chase? Don't let the real one hear you say that.");
        egg("hannah", "hannah", new String[]{
                "H-Hannah? That's my name! Is... is that allowed?"},
                "sam", "HANNAH? No way! That's the soldier lady's name!");
        egg("athrea", "athrea", new String[]{
                "Athrea? Same as always, sis. ...Wait. You're not my sis."},
                "kyrie", "Athrea? Another sister? Mother never mentioned this.");
        egg("ranrea", "ranrea", new String[]{
                "Ranrea? A Royal's name. Bold choice. Wear it well."},
                "athrea", "Ranrea? ...Then don't you dare get knocked down like the other one.");
        egg("aioni", "aioni", new String[]{
                "Ai Oni. A demon's name. Then train like one."},
                "zack", "Ai Oni? Master's name? ...You've got guts.");
        egg("gracie", "gracie", new String[]{
                "Gracie? Ooh! Let's make you a cross necklace too!"},
                "euphoria", "Another Gracie! Now we have TWO.");
        egg("euphoria", "euphoria", new String[]{
                "Euphoria? Same as me! You look so cute!"},
                "gracie", "Euphoria number two! This day keeps getting better.");
        ALIASES.put("ai oni", "aioni"); ALIASES.put("ai-oni", "aioni");
        ALIASES.put("fox girl", "kitsune"); ALIASES.put("dylan midori", "dylan");
        ALIASES.put("rhalix murasaki", "rhalix"); ALIASES.put("yuri tenjo", "yuri"); ALIASES.put("minta tenjo", "minta"); ALIASES.put("aniri tenjo", "aniri");
        ALIASES.put("detective sam", "sam"); ALIASES.put("maxine", "max"); ALIASES.put("tech", "technica");
    }

    /** The story name a player's name matches ("Sam", "sam", "Sam Midori" -> "sam"), or null. */
    static String match(String name) {
        if (name == null) return null;
        String n = name.trim().toLowerCase(Locale.ROOT).replace('_', ' ');
        if (n.isEmpty()) return null;
        if (ALIASES.containsKey(n)) return ALIASES.get(n);
        if (EGGS.containsKey(n)) return n;
        int sp = n.indexOf(' ');                                                       // (a first name: "Sam Midori")
        if (sp > 0) {
            String first = n.substring(0, sp);
            if (ALIASES.containsKey(first)) return ALIASES.get(first);
            if (EGGS.containsKey(first)) return first;
        }
        return null;
    }

    /** Storylines set in the past (Year 90-95): no reactions there. */
    static final java.util.Set<String> FLASHBACKS = java.util.Set.of("past", "gov", "s2_demons");

    /** Your namesake's bond with you: bond XP with them counts this much more, and this many levels when they first notice. */
    public static final float BOND_MULT = 1.25F;
    public static final int BOND_GIFT = 5;

    /** The story character a player's named after (their id: "sam", "fox_girl"...), or null. */
    public static String namesakeOf(ServerPlayer p) {
        String key = match(StoryRun.nameOf(p));
        Egg e = key == null ? null : EGGS.get(key);
        return e == null ? null : e.self();
    }

    /** (Tests) eggs shown. */
    public static int shown;

    /**
     * This scene's Easter egg line for the run, or null: a player named like someone in the story, and the namesake (or
     * someone who knows them) speaking in this scene, with a line that player hasn't had yet.
     */
    static StoryDefs.Line line(MinecraftServer s, StoryRun.Run r, List<StoryDefs.Line> sceneLines) {
        if (r.path == null || FLASHBACKS.contains(r.path)) return null;              // (not in the flashbacks: they don't know what's coming yet)
        List<String> speakers = new ArrayList<>();
        Map<String, String> shownAs = new LinkedHashMap<>();                         // (who they're called in this scene: Ultima's "Aniri Tenjo" in the past)
        for (StoryDefs.Line l : sceneLines) if (l.s() != null) {
            String sp = l.s();
            if (l.n() != null) shownAs.putIfAbsent(sp, l.n());
            if (!speakers.contains(sp)) speakers.add(sp);
            String body = StoryRun.bodyOf(sp), soul = StoryRun.soulOf(sp);
            if (!speakers.contains(body)) speakers.add(body);
            if (!speakers.contains(soul)) speakers.add(soul);
        }
        for (ServerPlayer p : StoryRun.players(s, r)) {
            String key = match(StoryRun.nameOf(p));
            if (key == null) continue;
            Egg e = EGGS.get(key);
            String name = StoryRun.nameOf(p).trim();
            // the namesake, if they're talking in this scene
            if (e.self() != null && speakers.contains(e.self())) {
                for (int k = 0; k < e.selfLines().size(); k++) {
                    String flag = "egg:" + key + ":" + e.self() + ":" + k;
                    if (Story.flag(p, flag)) continue;
                    Story.setFlag(p, flag);
                    shown++;
                    if (k == 0) {                                                // (the first time they notice: a head start on your bond)
                        com.xenowarriors.party.Bonds.set(p, e.self(), com.xenowarriors.party.Bonds.level(p, e.self()) + BOND_GIFT, 0F);
                        p.displayClientMessage(net.minecraft.network.chat.Component.literal("Same name! Bond with "
                                + com.xenowarriors.character.CharacterType.byId(e.self()).getDisplayName().getString() + " +" + BOND_GIFT
                                + " (and it grows 25% faster)").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), false);
                    }
                    return mk(e.self(), shownAs.get(e.self()), e.selfLines().get(k), name);
                }
            }
            // someone who knows them
            for (var o : e.others().entrySet()) {
                if (!speakers.contains(o.getKey())) continue;
                String flag = "egg:" + key + ":" + o.getKey();
                if (Story.flag(p, flag)) continue;
                Story.setFlag(p, flag);
                shown++;
                return mk(o.getKey(), shownAs.get(o.getKey()), o.getValue(), name);
            }
        }
        return null;
    }

    private static StoryDefs.Line mk(String speaker, String shownAs, String text, String name) {
        return new StoryDefs.Line(speaker, shownAs, text.replace("{name}", name), Map.of(), null, null, List.of());
    }
}
