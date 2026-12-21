package com.xenowarriors.character;

import com.xenowarriors.XenoWarriors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The playable characters. To add one later: add an entry here, add its skin
 * (and optional detail model) to the assets, and add its names to the lang file.
 */
public enum CharacterType {
    NONE("none", 0xFFFFFFFF),
    MIKIKO("mikiko", 0xFFE8801A),
    RHALIX("rhalix", 0xFFA02CD2),
    /** Season 2 content (locked until /xeno season unlock 2). */
    ULTIMA("ultima", 0xFF1FE07A),
    /** Season 2 content: the Hekublade's guardian. */
    KAERU("kaeru", 0xFFE8701C),
    /** The Sky Patrol (season 1 looks). */
    KYRIE("kyrie", 0xFF7A4AD8),
    LEXY("lexy", 0xFF3A4AD0),
    MAX("max", 0xFF9AD2F2),
    SAM("sam", 0xFF2AA890),
    /** Season 3: a demon with wings. Never in a party with Rhalix, and can't come within 400 blocks of him. */
    AIONI("aioni", 0xFFC41E30),
    /** Technica ("Tech"), the Sky Patrol's inventor, on her artificial wings. */
    TECHNICA("technica", 0xFFEC5AA0),
    /** The Disco Dojo brothers. */
    STEVIE("stevie", 0xFF4A2A9A),
    GARRY("garry", 0xFF2AA82A),
    /** Yuri Tenjo: the hacker genius (season 2), Ultima's little sister. */
    YURI("yuri", 0xFF3AD04A),
    /** Zane the Magical Mage (season 3): magic, not karma. */
    ZANE("zane", 0xFF9A4AD8),
    /** The Sky Rebellion: Logan (the old royal knight), Kill (the first demon Skylander), Keita (the leader's sleepy son). */
    LOGAN("logan", 0xFFE8C040),
    KILL("kill", 0xFF6A2A8A),
    KEITA("keita", 0xFF2A3AA0),
    /** Added November 2026: Kyle (C2's modified human), Zack and Kaitlyn (the Akuma Squad (Ai-oni's group)), Chase (the Keeper), Senju (the SR's
     *  leader), and Ava and Persephone (the demon sisters of the Sky Rebellion). */
    KYLE("kyle", 0xFF8A5AE0),
    ZACK("zack", 0xFF7A1E2E),
    KAITLYN("kaitlyn", 0xFFD8B040),
    CHASE("chase", 0xFFC8282E),
    SENJU("senju", 0xFFB89A50),
    AVA("ava", 0xFFE0402A),
    PERSEPHONE("persephone", 0xFF8A3AC8),
    /** A player-made warrior (see you/YouSlot): the player's own skin, a chosen name, race and element. */
    YOU("you", 0xFFC8A0FF),
    /** Kitsune, the Fox Girl: Kitsune's Farm's owner and Mikiko's old trainer (a Fox Kin). Season 5 (/xeno season unlock 5);
     *  starts with very high stats (see PlayerCharacter.switchStats). Last, so nobody's ordinals move. */
    FOX_GIRL("fox_girl", 0xFFD8247E),
    /** The Royal Capital's princesses (Season 2): Athrea (fashion, Athrea Mall, wants to be Queen) and Ranrea (sleepy,
     *  speaks Spanish, in Queen training). Skylanders. After Fox Girl so nobody's ordinals move. */
    ATHREA("athrea", 0xFF8A1A14),
    RANREA("ranrea", 0xFF2A4AD0),
    /** The Royal Skylanders (Dec 2026): Queen Sainea ("Majesty of Elegance", Athrea's mother) and Queen Koixea ("Majesty of
     *  Strength", Ranrea's mother), Season 2; and Demon Barry - playable only once the story's been beaten on Hard. */
    SAINEA("sainea", 0xFF7A1410),
    KOIXEA("koixea", 0xFF2E4AD8),
    DEMON_BARRY("demon_barry", 0xFF2A8A3A),
    /** The original Dragon Ball's Kid Goku and Kid Krillin (with DragonMineZ only): unlocked by finishing its Classic saga.
     *  Drawn in DragonMineZ's own skins (no 3D details), kid-sized; Goku wears his DragonMineZ hair. Last: no ordinals move. */
    KID_GOKU("kid_goku", 0xFFF06818),
    KID_KRILLIN("kid_krillin", 0xFFF2A828);

    /** The characters shown on the selection screen, in order. */
    public static final CharacterType[] PLAYABLE = playable();

    private static CharacterType[] playable() {
        CharacterType[] base = {MIKIKO, RHALIX, ULTIMA, KAERU, KYRIE, LEXY, MAX, SAM, TECHNICA, STEVIE, GARRY, AIONI, YURI, ZANE, LOGAN, KILL, KEITA, AVA, PERSEPHONE, SENJU, KYLE, ZACK, KAITLYN, CHASE, FOX_GIRL, ATHREA, RANREA, SAINEA, KOIXEA, DEMON_BARRY};
        boolean dmz;
        try { dmz = net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez"); } catch (Throwable t) { dmz = false; }
        if (!dmz) return base;                                                     // (the kids are drawn in DragonMineZ's skins)
        CharacterType[] all = java.util.Arrays.copyOf(base, base.length + 2);
        all[base.length] = KID_GOKU; all[base.length + 1] = KID_KRILLIN;
        return all;
    }

    /** Kid Goku or Kid Krillin: DragonMineZ's skins, kid-sized, no 3D details. */
    public boolean kid() { return this == KID_GOKU || this == KID_KRILLIN; }

    /** The story season a character comes from (2/3 stay locked until unlocked). */
    /** Skylanders: they have wings and can fly (H puts the wings away). */
    public boolean skylander() { return this == RHALIX || this == KYRIE || this == LEXY || this == MAX || this == SAM || this == AIONI || this == LOGAN || this == KILL || this == KEITA || this == SENJU || this == ATHREA || this == RANREA || this == SAINEA || this == KOIXEA || this == DEMON_BARRY; }   // (Technica gets her artificial wings later in the show)   // (Ai-oni flies on her demon wings)

    /** The Sky Patrol members (for team synergy). */
    public boolean skyPatrol() { return this == LEXY || this == MAX || this == SAM || this == TECHNICA; }

    /** Their race (see Race). */
    public Race race() { return Race.of(this); }

    public int season() { return this == FOX_GIRL ? 5 : this == AIONI || this == ZANE || this == CHASE || this == SENJU ? 3 : this == ULTIMA || this == KAERU || this == YURI || this == KYLE || this == ZACK || this == KAITLYN || this == ATHREA || this == RANREA || this == SAINEA || this == KOIXEA || this == DEMON_BARRY ? 2 : 1; }

    private final String id;
    private final int color;
    private final ResourceLocation skin;
    private final ResourceLocation detailTexture;
    private final ResourceLocation faceTexture;

    CharacterType(String id, int color) {
        this.id = id;
        this.color = color;
        this.skin = id.startsWith("kid_") ? new ResourceLocation("dragonminez", "textures/entity/sagas/saga_" + id + ".png") : XenoWarriors.id("textures/entity/character/" + id + ".png");
        this.detailTexture = XenoWarriors.id("textures/entity/character/" + id + "_details.png");
        this.faceTexture = XenoWarriors.id("textures/entity/character/" + id + "_face.png");
    }

    /** Outfits: display names and texture/model suffixes ("" = the normal look). */
    public String[] outfitNames() {
        return switch (this) {
            case MIKIKO -> new String[]{"Recarnet 1", "Origins 1", "Origins 2", "Recarnet Season 3", "Recarnet Season 3 (Variant 2)", "School Uniform"};
            case RHALIX -> new String[]{"Recarnet 1", "Origins 1", "Origins 2", "Recarnet Season 3"};
            case YURI -> new String[]{"Default", "C1 PJs"};
            case ULTIMA -> new String[]{"Default", "Aniri (Flashback)"};
            case KYRIE -> new String[]{"Default", "Season 2"};
            case LEXY -> new String[]{"Default", "Season 2 (SR)", "Season 3"};                      // ("s3fused": Persephone Fusion's look - a transformation, see formOutfit)
            case MAX -> new String[]{"Default", "Royal Capital", "Season 3", "Government", "Year 90"};
            case SAM -> new String[]{"Default", "Royal Capital", "Season 3", "Year 90"};
            case AVA, PERSEPHONE -> new String[]{"Sky Rebellion", "Casual"};
            case CHASE -> new String[]{"Keeper", "Navy Cap"};
            case FOX_GIRL -> new String[]{"Kitsune", "Sakura", "First Landing"};
            case KAERU -> new String[]{"Default", "Year 95 (before the fox blood)"};
            case LOGAN -> new String[]{"Default", "Royal Guard (Year 90)"};
            case SENJU -> new String[]{"Default", "Keeper"};
            case ZANE -> new String[]{"Default", "School Uniform", "Season 3"};
            case KYLE -> new String[]{"Head of C2", "Government Armor"};
            case TECHNICA -> new String[]{"Default", "Government", "Kyle's Control (Skylander)"};
            case STEVIE, GARRY -> new String[]{"Default", "Season 3"};
            case KID_GOKU -> new String[]{"Turtle School Gi", "Blue Gi", "Blue & White"};
            case KID_KRILLIN -> new String[]{"Orin Temple", "Turtle School Gi"};
            default -> new String[]{"Default"};
        };
    }

    /** The season an outfit is from (Season 2/3 outfits stay locked until /xeno season unlock 2 or 3). */
    public int outfitSeason(int outfit) {
        String[] keys = outfitKeys();
        if (outfit <= 0 || outfit >= keys.length) return 1;
        String k = keys[outfit];
        if (k.startsWith("s3")) return 3;                          // (the Royal Capital disguises are Season 1: Max and Sam's first trip there with Kyrie)
        if (k.equals("c1pjs") || k.startsWith("s2") || k.equals("gov") || k.equals("y90") || k.equals("young") || k.equals("landing") || k.equals("guard") || k.equals("keeper")) return 2;   // (the Government outfits: Season 2)
        return 1;
    }

    public String[] outfitKeys() {
        return switch (this) {
            case MIKIKO -> new String[]{"", "origins1", "origins2", "s3", "s3b", "school"};   // (school: the Elementalist School)
            case RHALIX -> new String[]{"", "origins1", "origins2", "s3"};
            case YURI -> new String[]{"", "c1pjs"};
            case ULTIMA -> new String[]{"", "aniri"};                            // (Aniri Tenjo, before the Government made him Ultima: the flashbacks)
            case KYRIE -> new String[]{"", "s2"};
            case LEXY -> new String[]{"", "s2", "s3", "s3fused"};                              // (with the Sky Rebellion: the hood, the scarf-mask, red eyes)
            case MAX -> new String[]{"", "royal", "s3", "gov", "y90"};           // (gov: working for the Government; y90: Year 90, Sky Patrol Recarnet)
            case SAM -> new String[]{"", "royal", "s3", "y90"};
            case AVA, PERSEPHONE -> new String[]{"", "casual", "demon"};
            case CHASE -> new String[]{"", "cap"};
            case FOX_GIRL -> new String[]{"", "sakura", "landing"};                 // (landing: when she first came to Recarnet and met Kaeru)
            case KAERU -> new String[]{"", "young"};
            case LOGAN -> new String[]{"", "guard"};
            case SENJU -> new String[]{"", "keeper"};
            case ZANE -> new String[]{"", "school", "s3"};
            case KYLE -> new String[]{"", "gov"};                             // (hunting Yuri and the Tenjo family)
            case TECHNICA -> new String[]{"", "gov", "s2kyle"};              // (gov: with Kyle hunting the Tenjo family; s2kyle: under his control, a Skylander)
            case STEVIE, GARRY -> new String[]{"", "s3"};                    // ("demon": Demon Form's look - not picked as an outfit, see formOutfit)
            case KID_GOKU -> new String[]{"", "blue", "start"};
            case KID_KRILLIN -> new String[]{"", "turtle"};
            default -> new String[]{""};
        };
    }

    /** The look a form puts on (Ava and Persephone's Demon Form): its outfit number, past the ones you can pick; 0 = none. */
    public int formOutfit() {
        String[] k = outfitKeys();
        for (int i = outfitNames().length; i < k.length; i++) if (k[i].equals("demon") || k[i].equals("s3fused")) return i;
        return 0;
    }

    public String getId() { return id; }
    public int getColor() { return color; }
    public ResourceLocation getSkin() { return skin; }

    /** The skin for this outfit (the kids': DragonMineZ's own Kid Goku / Kid Krillin skins - their 2nd and 3rd are "_1", "_2"). */
    public ResourceLocation skinFor(int outfit) {
        String[] k = outfitKeys();
        if (outfit <= 0 || outfit >= k.length) return skin;
        if (kid()) return new ResourceLocation("dragonminez", "textures/entity/sagas/saga_" + id + "_" + outfit + ".png");
        return XenoWarriors.id("textures/entity/character/" + id + "_" + k[outfit] + ".png");
    }
    public ResourceLocation getDetailTexture() { return detailTexture; }
    public ResourceLocation getFaceTexture() { return faceTexture; }

    public Component getDisplayName() { return Component.translatable("character.xenowarriors." + id); }
    public Component getFullName() { return Component.translatable("character.xenowarriors." + id + ".full_name"); }
    public Component getTitle() { return Component.translatable("character.xenowarriors." + id + ".title"); }
    public Component getElements() { return Component.translatable("character.xenowarriors." + id + ".elements"); }

    public static CharacterType byId(String id) {
        for (CharacterType type : values()) {
            if (type.id.equals(id)) return type;
        }
        return NONE;
    }
}
