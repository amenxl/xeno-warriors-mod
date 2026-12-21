package com.xenowarriors.toggle;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.TogglesPacket;
import com.xenowarriors.skill.FormMastery;
import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillManager;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * A character's transformations, buffs and passive skills in one place:
 * <ul>
 *   <li>the toggle wheel (hold the transform key) - transform, light / put out a buff, switch a passive on or off;</li>
 *   <li>Character Customization > Passives - turn each one on or off for good, and see its level and mastery;</li>
 *   <li>the right+left click skill (hold right click, tap left click): one move per character, picked in
 *       Character Customization > R+L Click - Mikiko's Fire Blitz or Dance Kick, Rhalix's Bang. It stops a block,
 *       and its cooldown is a fifth shorter than from a slot.</li>
 * </ul>
 * True Empathy is a passive now: switched on, Mikiko copies the moves he sees and reads attacks coming at him by
 * himself (Karma each time); overusing it (three times inside 90 seconds) strains him - and switches it off.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Toggles {
    private Toggles() {}

    /**
     * TRANSFORM: the transform key / wheel. BUFF: lit and put out from the wheel. PASSIVE: switched on / off from the wheel,
     * starts off. AUTO: works by itself, switched on / off only in Character Customization (starts on). TRACK: the wheel
     * opens Kaeru's scent picker.
     */
    public enum Kind { TRANSFORM("Transformation"), BUFF("Buff"), PASSIVE("Passive"), AUTO("Passive"), TRACK("Tracking");
        public final String title; Kind(String t) { title = t; } }

    public enum Entry {
        FOX_KING("fox_king", "Fox King", Kind.TRANSFORM, 0xFFB347),
        // Mikiko's C-soul form (Season 2): from the wheel - the transform key stays Fox King
        DARK_MODE("dark_mode", "Dark Mode", Kind.TRANSFORM, 0x9A1A28),
        FUSION("persephone_fusion", "Persephone Fusion", Kind.TRANSFORM, 0x7A1EA8),
        DEMONS_REMNANTS("demons_remnants", "Demon's Remnants", Kind.TRANSFORM, 0xC0303A),
        // Rhalix's (Season 2): the transform key once it's unlocked (sneak + tap: Demon's Remnants)
        LUNAR_FORM("lunar_form", "Lunar Form", Kind.TRANSFORM, 0xC8D8FF),
        DEVIL_UNLEASHED("devil_unleashed", "Devil Unleashed", Kind.TRANSFORM, 0x8A1A2A),
        PERSEPHONE("persephone", "Persephone", Kind.TRANSFORM, 0xE04A8A),
        DEMON_FORM("demon_form", "Demon Form", Kind.TRANSFORM, 0xC0202A),
        HEAVENLY_DEMON("heavenly_demon", "Heavenly Demon", Kind.TRANSFORM, 0xE8D8A0),
        MODIFICATION_SURGE("modification_surge", "Modification Surge", Kind.BUFF, 0x8A5AE0),
        // Chase's: nobody can lock on to him, and his Karma can't be sensed or read (starts on)
        HIDDEN_WILL("hidden_will", "Hidden Will", Kind.PASSIVE, 0xC8282E, true),
        NETSU("netsu", "Netsu", Kind.BUFF, 0xFF6A1A),
        TRUE_EMPATHY("true_empathy", "True Empathy", Kind.PASSIVE, 0xC890FF),
        LIVING_WEAPON("living_weapon", "Living Weapon", Kind.TRANSFORM, 0x1FE07A),
        ATTACK_PREDICTION("attack_prediction", "Attack Prediction", Kind.PASSIVE, 0x7AF0D0),
        LUNAR_MIND("lunar_mind", "Lunar Mind", Kind.AUTO, 0x9AD2F2),
        GRAVITY_BOOTS("gravity_boots", "Gravity Boots", Kind.AUTO, 0x9A4AE0),
        VISOR_SCAN("visor_scan", "Visor Scan", Kind.AUTO, 0xEC5AA0),
        RESCUE_PLATFORM("rescue_platform", "Rescue Platform", Kind.AUTO, 0xFFD24A),
        SCENT_TRACK("scent_track", "Scent Tracking", Kind.TRACK, 0xE8701C),
        // a Modified Human's Government mods, for good (switched on / off on the wheel; they start on)
        MOD_SPEED("mod_speed", "Speed Mod", Kind.PASSIVE, 0x4FB3E8, true),
        MOD_JUMP("mod_jump", "Jump Boosters", Kind.PASSIVE, 0x4FB3E8, true),
        MOD_SCANNER("mod_scanner", "Scanner Eye", Kind.PASSIVE, 0x4FB3E8, true),
        MOD_PLATING("mod_plating", "Armor Plating", Kind.PASSIVE, 0x4FB3E8, true),
        // a Devil's: your Karma can't be read or sensed (starts on)
        KARMA_MASK("karma_mask", "Karma Mask", Kind.PASSIVE, 0x6A1020, true),
        // a second element's: the first Bolt casts the second element (starts off)
        SWAP_ELEMENT("swap_element", "Bolt: second element", Kind.PASSIVE, 0xC8A0FF),
        // abilities bought with APL (apl.Apl): there once bought, on until switched off
        REVIVE_BUBBLE("revive_bubble", "Revive Bubble", Kind.PASSIVE, 0x7AD8FF, true),
        SECOND_WIND("second_wind", "Second Wind", Kind.PASSIVE, 0x8AF0A0, true),
        STEADY_FEET("steady_feet", "Steady Feet", Kind.PASSIVE, 0xC8A070, true),
        AUTO_EAT("auto_eat", "Auto Eat", Kind.PASSIVE, 0xF0B060, true),
        AUTO_POTION("auto_potion", "Auto Potion", Kind.PASSIVE, 0xE060C0, true),
        AUTO_BOOST("auto_boost", "Auto Boost", Kind.PASSIVE, 0x60D8A0, true),
        AUTO_KARMA("auto_karma", "Auto Karma Potion", Kind.PASSIVE, 0x50B8FF, true),
        ORB_MAGNET("orb_magnet", "Orb Magnet", Kind.PASSIVE, 0xFF7090, true),
        KARMA_ORBS("karma_orbs", "Karma Orbs", Kind.PASSIVE, 0x60A8FF, true),
        AUTO_RELOAD("auto_reload", "Auto Reload", Kind.PASSIVE, 0xD0B070, true),
        AUTO_FOX_HEAL("auto_fox_heal", "Auto Fox Heal", Kind.PASSIVE, 0xFF9A3A, true),
        BULLET_INFUSER("bullet_infuser", "Bullet Element Infuser", Kind.PASSIVE, 0xFF5AD2, true),
        MID_SWAP("mid_swap", "Middle Click Cooldown Change", Kind.PASSIVE, 0x5AD2FF, true),
        ULT_SWAP("ult_swap", "Ultimate Cooldown Change", Kind.PASSIVE, 0xD25AFF, true),
        // passive forms (Stances): the skills that only boosted you - switched on, a lighter boost stays up for a Karma upkeep
        MANIFEST_GREATNESS("manifest_greatness", "Manifest Greatness", Kind.PASSIVE, 0xE03A2A),
        BOXING_STANCE("boxing_stance", "Boxing Stance", Kind.PASSIVE, 0xC890FF),
        WAR_CRY("war_cry", "War Cry", Kind.PASSIVE, 0xFFB030),
        ROYAL_GUARD("royal_guard", "Royal Guard", Kind.PASSIVE, 0xE8C860),
        MANA_BARRIER("mana_barrier", "Mana Barrier", Kind.PASSIVE, 0xB080FF),
        TOUGH_BODY("tough_body", "Tough Body", Kind.PASSIVE, 0xC04040),
        BLOOD_FRENZY("blood_frenzy", "Blood Frenzy", Kind.PASSIVE, 0x9A1010),
        SHOPPING_SPREE("shopping_spree", "Shopping Spree", Kind.PASSIVE, 0xF070A0),
        OVERRIDE("override", "Override", Kind.PASSIVE, 0x8A5AE0),
        OVERCLOCK("you_overclock", "Overclock", Kind.PASSIVE, 0x4FB3E8),
        // your own Skylander's / Angel's forms (you/YouSkyForms): the transform key - tap your own path's, sneak + tap the other
        YOU_LUNAR("you_lunar", "Lunar Form", Kind.TRANSFORM, 0xC8D8FF),
        YOU_SOLAR("you_solar", "Solar Form", Kind.TRANSFORM, 0xFFC040),
        // a made Distortion's (distortion.DistortionForms): its kind's transformation, and a Vessel's Muscle Memory
        WHITE_SKIN("white_skin", "White Skin", Kind.TRANSFORM, 0xE8E8F0),
        STATE_OF_MIND("state_of_mind", "State of Mind", Kind.TRANSFORM, 0xA060FF),
        DEMON_CLAW("demon_claw", "Demon Claw", Kind.TRANSFORM, 0xD0202A),
        MUSCLE_MEMORY("muscle_memory", "Muscle Memory", Kind.PASSIVE, 0x9AD0E8);

        /** Shown on the toggle wheel (the automatic ones only in Character Customization). */
        public boolean wheel() { return kind != Kind.AUTO; }

        public final String id, title;
        public final Kind kind;
        public final int color;
        /** A passive that starts switched on. */
        public final boolean startsOn;
        Entry(String id, String title, Kind kind, int color) { this(id, title, kind, color, false); }
        Entry(String id, String title, Kind kind, int color, boolean startsOn) { this.id = id; this.title = title; this.kind = kind; this.color = color; this.startsOn = startsOn; }

        /** On until switched off. */
        public boolean defaultOn() { return kind != Kind.PASSIVE || startsOn; }

        public static Entry byId(String id) { for (Entry e : values()) if (e.id.equals(id)) return e; return null; }
    }

    /** The right+left click skills each character can pick from (skill ids). */
    public static List<String> rlChoices(CharacterType t) {
        return switch (t) {
            case MIKIKO -> List.of("fire_blitz", "dance_kick");
            case RHALIX -> List.of("bang");
            case KYRIE -> List.of("gravity_fetch");
            case MAX -> List.of("wind_of_sorrow");
            case SAM -> List.of("batter_up", "clear_space");
            case TECHNICA -> List.of("explosive_rounds", "gravity_rounds");
            case KAERU -> List.of("sound_burst");
            case ULTIMA -> List.of("energy_blast");
            case ZANE -> List.of("fire_spell", "thunder_spell", "broom_smack");
            case YURI -> List.of("elevator_hack", "virus_upload");
            case STEVIE, GARRY -> List.of("karma_blast", "disco_kick");
            case KYLE -> List.of("snap_shot", "will_break_click");
            case ZACK -> List.of("knife_throw", "shadow_slash_click");
            case KAITLYN -> List.of("dark_karma_burst_click", "taunt");
            case CHASE -> List.of("begone_click", "sword_draw");
            case SENJU -> List.of("fathers_blade_click", "demon_glare");
            case AVA -> List.of("haymaker", "red_slash_click");
            case PERSEPHONE -> List.of("shadow_voice_click");
            case FOX_GIRL -> List.of("fox_palm");
            case ATHREA -> List.of("fashion_police");
            case RANREA -> List.of("ada");
            case SAINEA -> List.of("curtsy_step");
            case KOIXEA -> List.of("queens_roar");
            case DEMON_BARRY -> List.of("dagger_throw");                      // (its own move: Kitsune Attack stays in her slots)
            case YOU -> List.of("you_strike", "karma_blast", "you_bolt");      // (custom characters: Karma Strike, Karma Blast, their element's Bolt - Firebolt for fire)
            default -> List.of();
        };
    }

    public static final float RL_COOLDOWN = 0.3F;   // (the middle click skill: under a third of its usual cooldown - was half, before that 80%)
    /** A Dragon Ball technique on the middle click: "db:" + its DragonMineZ id (its cooldown is DragonMineZ's own, unchanged). */
    public static final String DB = "db:";
    private static final String ROOT = "xw_toggles", RL = "xw_rl_skill";

    /** This player's entries (by who they're playing), and the APL abilities they've bought for that character. */
    public static List<Entry> of(Player p) {
        List<Entry> l = new ArrayList<>(base(p));
        for (com.xenowarriors.apl.Apl.Ability a : com.xenowarriors.apl.Apl.Ability.values())
            if (a.toggle != null && com.xenowarriors.apl.Apl.rank(p, a) > 0) { Entry e = Entry.byId(a.toggle); if (e != null) l.add(e); }
        return l;
    }

    private static List<Entry> base(Player p) {
        CharacterType t = ModCapabilities.getType(p);
        if (t == CharacterType.YOU) {
            var s = com.xenowarriors.you.You.slot(p);
            if (s == null) return List.of();
            List<Entry> l = new ArrayList<>();
            if (s.demon()) l.add(Entry.DEVIL_UNLEASHED);
            for (SkillPool.Entry en : SkillPool.of(p)) {                           // (Skylanders, Angels: their Lunar / Solar forms)
                if (en.skill().getId().equals(Entry.YOU_LUNAR.id) && !l.contains(Entry.YOU_LUNAR)) l.add(Entry.YOU_LUNAR);
                if (en.skill().getId().equals(Entry.YOU_SOLAR.id) && !l.contains(Entry.YOU_SOLAR)) l.add(Entry.YOU_SOLAR);
            }
            if (s.devil) l.add(Entry.KARMA_MASK);
            if (s.element2 != null) l.add(Entry.SWAP_ELEMENT);
            if (s.race == com.xenowarriors.character.Race.REBRINGER) l.add(Entry.TRUE_EMPATHY);   // (Rebringers: Xeno's echo - like Mikiko and Kaeru)
            if (s.path == com.xenowarriors.you.YouSlot.PATH_MODIFIED) { l.add(Entry.MOD_SPEED); l.add(Entry.MOD_JUMP); l.add(Entry.MOD_SCANNER); l.add(Entry.MOD_PLATING); }
            var dk = com.xenowarriors.distortion.Distortion.kind(s);             // (a made Distortion: its kind's form; a Vessel's Muscle Memory)
            if (dk != null) {
                l.add(com.xenowarriors.distortion.DistortionForms.entry(com.xenowarriors.distortion.DistortionForms.formOf(dk)));
                if (dk == com.xenowarriors.distortion.Distortion.Kind.VESSEL) l.add(Entry.MUSCLE_MEMORY);
            }
            l.addAll(Stances.in(SkillPool.of(p)));                               // (their passive forms: Overclock)
            return l;
        }
        return of(t);
    }

    /** A character's entries (its bot gets the same ones). */
    public static List<Entry> of(CharacterType t) {
        List<Entry> st = Stances.in(SkillPool.of(t));                           // (its passive forms: the skills that only boosted it)
        if (st.isEmpty()) return own(t);
        List<Entry> l = new ArrayList<>(own(t));
        l.addAll(st);
        return l;
    }

    private static List<Entry> own(CharacterType t) {
        return switch (t) {
            case MIKIKO -> List.of(Entry.FOX_KING, Entry.DARK_MODE, Entry.NETSU, Entry.TRUE_EMPATHY);
            case RHALIX -> List.of(Entry.DEMONS_REMNANTS, Entry.LUNAR_FORM);
            case ULTIMA -> List.of(Entry.LIVING_WEAPON, Entry.ATTACK_PREDICTION);
            case MAX -> List.of(Entry.LUNAR_MIND);
            case TECHNICA -> List.of(Entry.GRAVITY_BOOTS, Entry.VISOR_SCAN, Entry.RESCUE_PLATFORM);
            case KAERU -> List.of(Entry.SCENT_TRACK, Entry.TRUE_EMPATHY);
            case KILL -> List.of(Entry.DEVIL_UNLEASHED);
            case LEXY -> List.of(Entry.PERSEPHONE, Entry.FUSION);
            case ZACK, KAITLYN, AVA, PERSEPHONE -> List.of(Entry.DEMON_FORM);
            case SENJU -> List.of(Entry.HEAVENLY_DEMON);
            case KYLE -> List.of(Entry.MODIFICATION_SURGE);
            case CHASE -> List.of(Entry.HIDDEN_WILL);
            default -> List.of();
        };
    }

    /** The owner's settings for one character (read only: nothing is written for a character they never touched). */
    private static CompoundTag settingsFor(Player owner, CharacterType t) {
        return owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(com.xenowarriors.character.PlayerCharacter.key(t, 0));
    }

    /** That character's bot: the owner's on / off for it (what they set in Character Customization or on the wheel). */
    public static boolean enabledFor(Player owner, CharacterType t, Entry e) {
        if (owner == null) return e.defaultOn();
        CompoundTag me = settingsFor(owner, t);
        return me.contains(e.id) ? me.getBoolean(e.id) : e.defaultOn();
    }

    /** (Tests) sets the owner's on / off for a character they're not playing. */
    public static void setForTest(Player owner, CharacterType t, Entry e, boolean on) {
        CompoundTag pers = owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        String k = com.xenowarriors.character.PlayerCharacter.key(t, 0);
        CompoundTag me = root.getCompound(k);
        me.putBoolean(e.id, on);
        root.put(k, me); pers.put(ROOT, root); owner.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    /** That character's bot: the right+left click skill the owner picked for it ("" = none). */
    public static String rlSkillFor(Player owner, CharacterType t) {
        List<String> ok = rlChoices(t);
        if (ok.isEmpty()) return "";
        String id = owner == null ? "" : settingsFor(owner, t).getString(RL);
        return ok.contains(id) ? id : id.equals("-") ? "" : ok.get(0);
    }

    private static String charKey(Player p) {
        return p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse(ModCapabilities.getType(p).getId());
    }

    private static CompoundTag mine(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        CompoundTag me = root.getCompound(charKey(p));
        root.put(charKey(p), me); pers.put(ROOT, root); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
        return me;
    }

    /** On: a transformation / buff may be used; a passive is running. Passives start off, the rest on. */
    public static boolean enabled(Player p, Entry e) {
        CompoundTag me = mine(p);
        return me.contains(e.id) ? me.getBoolean(e.id) : e.defaultOn();   // (passives start off - but a Modified Human's mods and a Devil's mask; the automatic ones, transformations and buffs on)
    }

    public static void setEnabled(ServerPlayer p, Entry e, boolean on) {
        if (on && unavailable(p, e) != null) { p.displayClientMessage(Component.literal(unavailable(p, e)).withStyle(ChatFormatting.RED), true); return; }
        mine(p).putBoolean(e.id, on);
        p.displayClientMessage(Component.literal(e.title + (on ? (e.kind == Kind.PASSIVE ? " - on" : " - enabled") : (e.kind == Kind.PASSIVE ? " - off" : " - disabled")))
                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
        if (!on && e == Entry.NETSU && com.xenowarriors.mikiko.Netsu.active(p)) com.xenowarriors.mikiko.Netsu.stop(p);
    }

    /** Why it can't be had yet (a skill not unlocked / a locked season), or null. */
    public static String unavailable(ServerPlayer p, Entry e) {
        if (e == Entry.WHITE_SKIN || e == Entry.STATE_OF_MIND || e == Entry.DEMON_CLAW)   // (a made Distortion's form: its level)
            return com.xenowarriors.distortion.DistortionForms.why(p, e == Entry.WHITE_SKIN ? 1 : e == Entry.STATE_OF_MIND ? 2 : 3);
        if (e == Entry.MUSCLE_MEMORY) return com.xenowarriors.distortion.DistortionForms.muscleWhy(p);
        int modAt = com.xenowarriors.you.YouPaths.modLevel(e);                  // (a Modified Human gets one mod every 10 levels from 20)
        if (modAt > 0 && !p.isCreative() && com.xenowarriors.stats.Stats.characterLevel(p) < modAt) return "Unlocks at Character Level " + modAt;
        Skill s = skill(p, e);
        if (s == null) return null;
        if (e == Entry.TRUE_EMPATHY && !inPool(p, e.id) && !p.isCreative() && com.xenowarriors.stats.Stats.characterLevel(p) < EMPATHY_LEVEL)
            return "Unlocks at Character Level " + EMPATHY_LEVEL;
        for (SkillPool.Entry en : SkillPool.of(p)) if (en.skill().getId().equals(s.getId())) {
            if (com.xenowarriors.character.Seasons.highest(p.server) < en.season()) return "Season " + en.season() + " content";
            if (!SkillPool.unlocked(en, com.xenowarriors.stats.Stats.characterLevel(p), p.isCreative())) return "Unlocks at Character Level " + en.unlockLevel();
        }
        return null;
    }

    /** The skill behind a buff / passive (null for a transformation). */
    static Skill skill(Player p, Entry e) {
        String id = e.kind == Kind.TRANSFORM && e != Entry.LIVING_WEAPON && e != Entry.DARK_MODE && e != Entry.FUSION && e != Entry.YOU_LUNAR && e != Entry.YOU_SOLAR
                || e == Entry.LUNAR_FORM ? null : e.id;
        if (id == null) return null;
        for (SkillPool.Entry en : SkillPool.of(p)) if (en.skill().getId().equals(id)) return en.skill();
        if (e == Entry.TRUE_EMPATHY) return EMPATHY;                                 // (Kaeru and Rebringers: the passive, not a slot skill)
        return null;
    }

    /** True Empathy for those who have it only as a passive (Kaeru, Rebringers), from {@link #EMPATHY_LEVEL} like Mikiko. */
    public static final Skill EMPATHY = new com.xenowarriors.skill.mikiko.TrueEmpathySkill();
    public static final int EMPATHY_LEVEL = 75;

    /** In someone's skill pool (Mikiko's: its own unlock level), or theirs only as a passive. */
    private static boolean inPool(Player p, String id) {
        for (SkillPool.Entry en : SkillPool.of(p)) if (en.skill().getId().equals(id)) return true;
        return false;
    }

    public static boolean active(ServerPlayer p, Entry e) {
        return switch (e) {
            case FOX_KING -> com.xenowarriors.mikiko.FoxKing.active(p);
            case DARK_MODE -> com.xenowarriors.mikiko.DarkMode.on(p);
            case FUSION -> com.xenowarriors.skill.sp.SpState.fusion(p);
            case DEMONS_REMNANTS -> com.xenowarriors.rhalix.DemonsRemnants.active(p);
            case LUNAR_FORM -> com.xenowarriors.lunar.LunarForm.active(p);
            case YOU_LUNAR -> com.xenowarriors.you.YouSkyForms.on(p, true);
            case YOU_SOLAR -> com.xenowarriors.you.YouSkyForms.on(p, false);
            case WHITE_SKIN -> com.xenowarriors.distortion.DistortionForms.on(p, 1);
            case STATE_OF_MIND -> com.xenowarriors.distortion.DistortionForms.on(p, 2);
            case DEMON_CLAW -> com.xenowarriors.distortion.DistortionForms.on(p, 3);
            case DEVIL_UNLEASHED, PERSEPHONE, DEMON_FORM, HEAVENLY_DEMON -> com.xenowarriors.skill.UltForms.activeNow(p);
            case MODIFICATION_SURGE -> com.xenowarriors.skill.nc.NcSkills.surge(p);
            case NETSU -> com.xenowarriors.mikiko.Netsu.active(p);
            case LIVING_WEAPON -> p.getPersistentData().getLong(com.xenowarriors.skill.ultima.LivingWeaponSkill.UNTIL) > p.level().getGameTime();
            case LUNAR_MIND -> enabled(p, e) && com.xenowarriors.skill.sp.MaxSkills.night(p);
            case SCENT_TRACK -> Passives.tracking(p);
            default -> enabled(p, e);
        };
    }

    /** Mastery 0-100 (transformations), or the skill's progress to its next level (buffs, passives). */
    public static float mastery(ServerPlayer p, Entry e) {
        return switch (e) {
            case FOX_KING -> com.xenowarriors.mikiko.FoxKing.mastery(p);
            case DEMONS_REMNANTS -> FormMastery.get(p, FormMastery.DEMON);
            case DEVIL_UNLEASHED -> FormMastery.get(p, FormMastery.DEVIL);
            case PERSEPHONE -> FormMastery.get(p, FormMastery.PERSEPHONE);
            case LIVING_WEAPON -> FormMastery.get(p, FormMastery.LIVING);
            case DEMON_FORM, HEAVENLY_DEMON -> FormMastery.get(p, e.id);
            case YOU_LUNAR, YOU_SOLAR -> {                                          // (its path's mastery - YouAngel)
                var ys = com.xenowarriors.you.You.slot(p);
                yield ys == null ? 0F : Math.min(100F, (e == Entry.YOU_LUNAR ? ys.lunarM : ys.solarM) * 100F / com.xenowarriors.you.YouAngel.MASTERY);
            }
            default -> { Skill s = skill(p, e); yield s == null ? 0F : com.xenowarriors.skill.SkillLevels.progress(p, s.getId()) * 100F; }
        };
    }

    /** Level: a buff's / passive's ability level; a transformation's mastery tier (1, 2 at 25, 3 at 50, 4 at 75, 5 mastered). */
    public static int level(ServerPlayer p, Entry e) {
        var apl = com.xenowarriors.apl.Apl.Ability.byId(e.id);
        if (apl != null) return com.xenowarriors.apl.Apl.rank(p, apl);
        if (e.kind == Kind.TRANSFORM) { float m = mastery(p, e); return m >= 100 ? 5 : m >= 75 ? 4 : m >= 50 ? 3 : m >= 25 ? 2 : 1; }
        Skill s = skill(p, e);
        return s == null ? 1 : com.xenowarriors.skill.SkillLevels.abilityLevel(p, s.getId());   // (tier and level together: Tier 2 Lv 3 = 13)
    }

    /** The transformation this character's transform key uses (null: none of these). */
    public static Entry transformOf(Player p) {
        for (Entry e : of(p)) if (e.kind == Kind.TRANSFORM && e != Entry.DARK_MODE && e != Entry.FUSION && e != Entry.LUNAR_FORM
                && e != Entry.YOU_LUNAR && e != Entry.YOU_SOLAR) return e;
        return null;
    }

    /** The transform key: refused (with a message) when that transformation is switched off. */
    public static boolean transformAllowed(ServerPlayer p) {
        Entry e = transformOf(p);
        if (e == null || enabled(p, e)) return true;
        p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** From the toggle wheel: transform, light / put out a buff, or switch a passive on / off. */
    public static void use(ServerPlayer p, Entry e) {
        if (!of(p).contains(e)) return;
        switch (e.kind) {
            case TRANSFORM -> {
                if (!active(p, e)) com.xenowarriors.compat.kk.KkMerge.beforeTransform(p);   // (Kingdom Keys: a Drive Form ends first - one at a time)
                if (e == Entry.YOU_LUNAR || e == Entry.YOU_SOLAR) {                  // (your own Skylander's / Angel's: in, across, or back out)
                    com.xenowarriors.you.YouSkyForms.toggle(p, e == Entry.YOU_LUNAR);
                    break;
                }
                if (e == Entry.WHITE_SKIN || e == Entry.STATE_OF_MIND || e == Entry.DEMON_CLAW) {   // (a made Distortion's: in or out)
                    com.xenowarriors.distortion.DistortionForms.toggle(p, e == Entry.WHITE_SKIN ? 1 : e == Entry.STATE_OF_MIND ? 2 : 3);
                    break;
                }
                if (e == Entry.LUNAR_FORM) {                                         // (Rhalix's: its own toggle)
                    if (!enabled(p, e)) { p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
                    com.xenowarriors.lunar.LunarForm.toggle(p);
                    break;
                }
                if (e == Entry.DARK_MODE) {                                          // (its own: not the transform key's Fox King)
                    if (!enabled(p, e)) { p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
                    String why = unavailable(p, e);
                    if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
                    com.xenowarriors.mikiko.DarkMode.toggle(p);
                    break;
                }
                if (e == Entry.FUSION) {                                             // (Lexy's own: not the transform key's Persephone takeover)
                    if (!enabled(p, e)) { p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
                    String why = unavailable(p, e);
                    if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
                    Skill s = skill(p, e);
                    if (s == null) return;
                    if (!com.xenowarriors.skill.sp.SpState.fusion(p) && !p.isCreative()) {
                        long now = p.level().getGameTime(), ready = p.getPersistentData().getLong("xw_fusion_ready");
                        if (now < ready) { p.displayClientMessage(Component.literal("Persephone Fusion: " + (ready - now) / 20 + "s").withStyle(ChatFormatting.GRAY), true); return; }
                        if (!com.xenowarriors.karma.Karma.trySpend(p, s.getKarmaCost())) { p.displayClientMessage(Component.literal("Not enough Karma").withStyle(ChatFormatting.RED), true); return; }
                        p.getPersistentData().putLong("xw_fusion_ready", now + com.xenowarriors.skill.sp.LexySkills.PersephoneFusion.TICKS + s.getCooldownTicks());
                    }
                    s.use(p);
                    break;
                }
                if (!enabled(p, e)) { transformAllowed(p); return; }
                com.xenowarriors.network.FoxKingTogglePacket.press(p);              // (same as tapping the transform key)
            }
            case BUFF -> {
                if (!enabled(p, e)) { p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
                String why = unavailable(p, e);
                if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
                Skill s = skill(p, e);
                if (s != null) SkillManager.useFree(p, s, 1F);                       // (lit again: puts it out - its recast)
            }
            case PASSIVE, AUTO -> setEnabled(p, e, !enabled(p, e));
            case TRACK -> {
                if (!enabled(p, e)) { p.displayClientMessage(Component.literal(e.title + " is turned off (Character Customization > Passives)").withStyle(ChatFormatting.GRAY), true); return; }
                String why = unavailable(p, e);
                if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true); return; }
                Passives.openScent(p);
            }
        }
        send(p);
    }

    // ------------------------------------------------------------------ the right+left click skill

    public static String rlSkill(Player p) {
        String id = mine(p).getString(RL);
        if (id.startsWith(DB) && com.xenowarriors.compat.DbSkills.find(p, id.substring(DB.length())) != null) return id;   // (a Dragon Ball technique, still known)
        List<String> ok = rlChoices(ModCapabilities.getType(p));
        if (ok.isEmpty()) return "";
        return ok.contains(id) ? id : id.equals("-") ? "" : ok.get(0);           // (the first one by default; "-" = none)
    }

    public static void setRl(ServerPlayer p, String id) {
        boolean db = id.startsWith(DB) && com.xenowarriors.compat.DbSkills.find(p, id.substring(DB.length())) != null;
        if (!id.isEmpty() && !db && !rlChoices(ModCapabilities.getType(p)).contains(id)) return;
        mine(p).putString(RL, id.isEmpty() ? "-" : id);
        send(p);
    }

    /** Hold right click, tap left click: the right+left click skill (stops a block). */
    public static void useRl(ServerPlayer p) { useRl(p, false); }

    /** {@code held}: the middle click still held down (sent again every few ticks) - only a skill that fires while held (holdFire) goes again. */
    public static void useRl(ServerPlayer p, boolean held) {
        String id = rlSkill(p);
        if (id.isEmpty()) return;
        if (held && id.startsWith(DB)) return;
        if (com.xenowarriors.item.Guns.isGun(p.getMainHandItem()) || com.xenowarriors.item.Guns.isGun(p.getOffhandItem())) return;   // (a gun: right click aims, left click shoots)
        if (id.startsWith(DB)) {                                                 // (a Dragon Ball technique: DragonMineZ casts it - its own ki cost and cooldown)
            if (p.isUsingItem()) p.stopUsingItem();
            com.xenowarriors.compat.DbSkills.startId(p, id.substring(DB.length()), -1);
            return;
        }
        Skill s = null;
        for (SkillPool.Entry en : SkillPool.of(p)) if (en.skill().getId().equals(id)) {
            if (com.xenowarriors.character.Seasons.highest(p.server) < en.season()) { p.displayClientMessage(Component.literal("Season " + en.season() + " content is locked").withStyle(ChatFormatting.RED), true); return; }
            if (!SkillPool.unlocked(en, com.xenowarriors.stats.Stats.characterLevel(p), p.isCreative())) { p.displayClientMessage(Component.literal("Unlocks at Character Level " + en.unlockLevel()).withStyle(ChatFormatting.RED), true); return; }
            s = en.skill();
        }
        if (s == null) return;
        if (held && (!s.holdFire(p) || SkillManager.freeCooldownLeft(p, s) > 0)) return;   // (held: only one that keeps firing - and no "cooldown" message every few ticks)
        if (p.isUsingItem()) p.stopUsingItem();                                  // (no more blocking)
        if (SkillManager.useFree(p, s, RL_COOLDOWN)) {
            boolean tired = com.xenowarriors.skill.Fatigue.used(p, s);           // (spammed: it tires out - any tier)
            com.xenowarriors.skill.Fatigue.afterMiddle(p, s, tired);              // (Middle Click Cooldown Change: on to the next one)
        }
    }

    // ------------------------------------------------------------------ what the screens get

    public static void send(ServerPlayer p) {
        if (p instanceof FakePlayer) return;
        List<TogglesPacket.Row> rows = new ArrayList<>();
        for (Entry e : of(p)) {
            String why = unavailable(p, e);
            rows.add(new TogglesPacket.Row(e.id, e.title, e.kind.ordinal(), e.color, why == null ? "" : why, enabled(p, e), active(p, e), level(p, e), mastery(p, e)));
        }
        if (com.xenowarriors.compat.kk.Kk.loaded()) rows.addAll(com.xenowarriors.compat.kk.KkDrive.rows(p));   // (Kingdom Keys: its Drive Forms on the wheel too)
        List<TogglesPacket.Rl> rl = new ArrayList<>();
        for (String id : rlChoices(ModCapabilities.getType(p))) {
            String why = "";
            int cd = 0;
            for (SkillPool.Entry en : SkillPool.of(p)) if (en.skill().getId().equals(id)) {
                if (com.xenowarriors.character.Seasons.highest(p.server) < en.season()) why = "Season " + en.season() + " content";
                else if (!SkillPool.unlocked(en, com.xenowarriors.stats.Stats.characterLevel(p), p.isCreative())) why = "Unlocks at Lv " + en.unlockLevel();
                cd = Math.round(com.xenowarriors.skill.SkillLevels.cooldownFor(p, id, en.skill().getCooldownTicks()) * RL_COOLDOWN);
                rl.add(new TogglesPacket.Rl(id, en.skill().getName().getString(), why, cd, com.xenowarriors.skill.SkillLevels.costFor(p, id, en.skill().getKarmaCost(p))));
            }
        }
        for (var t : com.xenowarriors.compat.DbSkills.learned(p))                // (the Dragon Ball techniques they've learned - with DragonMineZ)
            rl.add(new TogglesPacket.Rl(DB + t.id(), t.name(), "", com.xenowarriors.compat.DbSkills.cooldownTicks(p, t.id()), 0));
        ModNetwork.sendToPlayer(new TogglesPacket(rows, rl, rlSkill(p)), p);
    }

    // ------------------------------------------------------------------ True Empathy, the passive

    public static final int EMPATHY_GAP = 25 * 20;
    private static final String EMPATHY_NEXT = "xw_empathy_passive_next";

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p instanceof FakePlayer || p.tickCount % 10 != 5) return;
        if (!base(p).contains(Entry.TRUE_EMPATHY) || !enabled(p, Entry.TRUE_EMPATHY)) return;   // (Mikiko, Kaeru, Rebringers)
        if (unavailable(p, Entry.TRUE_EMPATHY) != null) { mine(p).putBoolean(Entry.TRUE_EMPATHY.id, false); return; }
        if (!p.isAlive() || com.xenowarriors.party.Duels.cantAct(p)) return;
        long now = p.level().getGameTime();
        if (now < p.getPersistentData().getLong(EMPATHY_NEXT)) return;
        Object[] seen = SkillManager.WITNESSED.get(p.getUUID());
        boolean copy = seen != null && now - (long) seen[1] < 20 * 20;
        boolean threat = !copy && !p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(6),
                m -> m.isAlive() && m.getTarget() == p).isEmpty();
        if (!copy && !threat) return;
        Skill s = skill(p, Entry.TRUE_EMPATHY);
        if (s == null) return;
        int cost = com.xenowarriors.skill.SkillLevels.costFor(p, s.getId(), s.getKarmaCost(p));
        if (!com.xenowarriors.karma.Karma.has(p, cost)) return;                  // (quietly waits for Karma)
        if (!s.use(p)) return;
        if (!p.isCreative()) com.xenowarriors.karma.Karma.add(p, -cost);
        com.xenowarriors.skill.SkillLevels.used(p, s);
        p.getPersistentData().putLong(EMPATHY_NEXT, now + EMPATHY_GAP);
        if (com.xenowarriors.skill.mikiko.TrueEmpathySkill.overused(p)) {        // pushed too far: it switches itself off
            mine(p).putBoolean(Entry.TRUE_EMPATHY.id, false);
            p.displayClientMessage(Component.literal("True Empathy overused - it switched itself off. Let him rest a while.").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            send(p);
        }
    }
}
