package com.xenowarriors.skill;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.skill.mikiko.*;
import com.xenowarriors.skill.rhalix.*;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Every skill a character can learn. A player equips 4 of their unlocked skills (slots 1-4) plus the ultimate (slot 5).
 * Skills unlock at a Character Level; the first four are known from the start (and are the default loadout).
 */
public final class SkillPool {
    /** season = the story season it comes from (1 always on; 2/3 need /xeno season unlock). */
    /**
     * hideAt: from this level the entry is replaced by a stronger one (the next tier of the same skill, unlocking at
     * that level) - hidden from the list, and a slot it's in moves up to the new one. 0 = never.
     */
    public record Entry(Skill skill, int unlockLevel, int season, int hideAt) {
        Entry(Skill skill, int unlockLevel) { this(skill, unlockLevel, 1, 0); }
        public Entry(Skill skill, int unlockLevel, int season) { this(skill, unlockLevel, season, 0); }
    }

    /** Replaced by its next tier (at this level; in creative the top tier shows). */
    public static boolean hidden(Entry e, int level, boolean creative) { return e.hideAt() > 0 && (creative || level >= e.hideAt()); }

    /** The list a player sees: the menu's skills, without tiers that were replaced. */
    public static List<Integer> menuIndices(CharacterType t, List<Entry> pool, int level, boolean creative) {
        List<Integer> l = new java.util.ArrayList<>();
        for (int i : menuIndices(t, pool)) if (!hidden(pool.get(i), level, creative)) l.add(i);
        return l;
    }

    /** Where a replaced tier went: the entry of the same skill that unlocks when it hides (or itself). */
    public static int upgraded(List<Entry> pool, int index, int level, boolean creative) {
        for (int guard = 0; guard < 8 && index >= 0 && index < pool.size(); guard++) {
            Entry e = pool.get(index);
            if (!hidden(e, level, creative)) return index;
            int next = -1;
            for (int j = 0; j < pool.size(); j++)
                if (j != index && pool.get(j).skill().getId().equals(e.skill().getId()) && pool.get(j).unlockLevel() == e.hideAt()) { next = j; break; }
            if (next < 0)                                                       // (a duplicate hidden for good: to the copy that's kept)
                for (int j = 0; j < pool.size(); j++)
                    if (j != index && same(pool.get(j), e) && !hidden(pool.get(j), level, creative)) { next = j; break; }
            if (next < 0) return index;
            index = next;
        }
        return index;
    }

    /** The same skill (id and name - Kitsune's tiers share an id, but not a name). */
    static boolean same(Entry a, Entry b) {
        return a.skill().getId().equals(b.skill().getId()) && a.skill().getName().getString().equals(b.skill().getName().getString());
    }

    /**
     * A made character's list with each skill only once: where two entries are the same skill (a Rebringer's Focus was
     * both its fourth starter and a Lv 5 skill; a path or an awakening could add one its race already had), the one that
     * unlocks first stays and the other is hidden for good (hideAt 1) - kept in the list, so saved loadouts don't shift.
     */
    public static List<Entry> withoutDuplicates(List<Entry> pool) {
        List<Entry> out = new java.util.ArrayList<>(pool);
        for (int i = 0; i < out.size(); i++) {
            Entry e = out.get(i);
            if (e.hideAt() > 0) continue;                                       // (tiers: they hide themselves)
            int keep = i;
            for (int j = 0; j < out.size(); j++)
                if (j != i && out.get(j).hideAt() == 0 && same(out.get(j), e) && out.get(j).unlockLevel() < out.get(keep).unlockLevel()) keep = j;
            if (keep != i) { out.set(i, new Entry(e.skill(), e.unlockLevel(), e.season(), 1)); dupesHidden++; continue; }
            for (int j = i + 1; j < out.size(); j++)                             // (same level: the first one stays)
                if (out.get(j).hideAt() == 0 && same(out.get(j), e) && out.get(j).unlockLevel() == e.unlockLevel()) {
                    out.set(j, new Entry(out.get(j).skill(), out.get(j).unlockLevel(), out.get(j).season(), 1)); dupesHidden++;
                }
        }
        return out;
    }

    /** (Tests) duplicate entries hidden. */
    public static int dupesHidden;

    /**
     * A loadout holding the same skill twice (it had both copies equipped): the second slot gets another skill that's
     * theirs and not equipped yet (null: nothing to change).
     */
    public static int[] withoutRepeats(CharacterType t, List<Entry> pool, int[] loadout, int level, boolean creative, int season) {
        if (loadout == null) return null;
        int[] out = loadout.clone();
        boolean changed = false;
        for (int i = 0; i < out.length; i++) {
            if (out[i] < 0 || out[i] >= pool.size()) continue;
            boolean repeat = false;
            for (int k = 0; k < i; k++) if (out[k] >= 0 && out[k] < pool.size() && same(pool.get(out[k]), pool.get(out[i]))) { repeat = true; break; }
            if (!repeat) continue;
            for (int c : menuIndices(t, pool, level, creative)) {
                Entry e = pool.get(c);
                if (!available(e, level, creative, season) || transformOnly(e)) continue;
                boolean taken = false;
                for (int k = 0; k < out.length; k++) if (out[k] >= 0 && out[k] < pool.size() && same(pool.get(out[k]), e)) { taken = true; break; }
                if (taken) continue;
                out[i] = c; changed = true; break;
            }
        }
        return changed ? out : null;
    }

    /** A loadout with each replaced tier moved up to its new one (null: nothing changed). */
    public static int[] upgradeLoadout(List<Entry> pool, int[] loadout, int level, boolean creative) {
        if (loadout == null) return null;
        int[] out = loadout.clone();
        boolean changed = false;
        for (int i = 0; i < out.length; i++) {
            int u = upgraded(pool, out[i], level, creative);
            if (u != out[i]) { out[i] = u; changed = true; }
        }
        return changed ? out : null;
    }

    private static final Map<CharacterType, List<Entry>> POOL = new EnumMap<>(CharacterType.class);
    private static final Map<CharacterType, Skill> ULTIMATE = new EnumMap<>(CharacterType.class);
    /** Characters with more than one ultimate to choose from (index 0 = the default one, the same as ULTIMATE). */
    private static final Map<CharacterType, List<Entry>> ULTIMATES = new EnumMap<>(CharacterType.class);

    static {
        POOL.put(CharacterType.MIKIKO, List.of(
                new Entry(new HekubladeScatterSkill(), 0), new Entry(new KitsuneSkill(), 0),
                new Entry(new NetsuSkill(), 0), new Entry(new FireBlitzSkill(), 0),
                new Entry(new DanceKickSkill(), 15, 3), new Entry(new NetsuBurstSkill(), 30, 2),
                new Entry(new ManifestGreatnessSkill(), 50, 1), new Entry(new TrueEmpathySkill(), 75, 3),
                new Entry(new com.xenowarriors.soul.SoulSplitterSkill(), 10, 2),
                new Entry(new com.xenowarriors.skill.mikiko.DarkModeSkill(), 20, 2),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));   // (Season 2: C-soul Dark mode - appended so saved loadouts don't shift)
        Skill blazing = new BlazingWindSkill();
        ULTIMATE.put(CharacterType.MIKIKO, blazing);
        // a second ultimate to pick for the ultimate slot, once he's strong enough
        ULTIMATES.put(CharacterType.MIKIKO, List.of(new Entry(blazing, 0), new Entry(new HekubladeRainSkill(), HekubladeRainSkill.UNLOCK_LEVEL)));
        POOL.put(CharacterType.RHALIX, List.of(
                new Entry(new KishiSkill(), 0), new Entry(new EarthWaveSkill(), 0),
                new Entry(new GravityCompressSkill(), 0), new Entry(new BangSkill(), 0),
                new Entry(new com.xenowarriors.skill.rhalix.MoonReflectSkill(), 25, 2), new Entry(new KaReleaseSkill(), 60, 3),
                new Entry(new com.xenowarriors.soul.SoulSplitterSkill(), 10, 2),
                new Entry(new JudgmentAbsorptionSkill(), JudgmentAbsorptionSkill.UNLOCK_LEVEL),   // (Season 1; added last so saved loadout numbers stay put)
                new Entry(new com.xenowarriors.skill.nc.NcSkills.SoulSnatch(), 0)));          // (his execution from the show, like Chase's; added last too)
        ULTIMATE.put(CharacterType.RHALIX, new GravityBarrageSkill());
        POOL.put(CharacterType.ULTIMA, List.of(
                new Entry(new com.xenowarriors.skill.ultima.AttackPredictionSkill(), 0, 2), new Entry(new com.xenowarriors.skill.ultima.EnergyBlastSkill(), 0, 2),
                new Entry(new com.xenowarriors.skill.ultima.LivingWeaponSkill(), 0, 2), new Entry(new com.xenowarriors.skill.ultima.OutputSurgeSkill(), 0, 2),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.ULTIMA, new com.xenowarriors.skill.ultima.FullOutputBeamSkill());
        POOL.put(CharacterType.KAERU, List.of(
                new Entry(new HekubladeScatterSkill(), 0, 2), new Entry(new com.xenowarriors.skill.kaeru.SoundBurstSkill(), 0, 2),
                new Entry(new com.xenowarriors.skill.kaeru.HekubarrierSkill(), 0, 2), new Entry(new com.xenowarriors.skill.kaeru.FoxHealSkill(), 0, 2),
                new Entry(new com.xenowarriors.soul.SoulSplitterSkill(), 0, 2), new Entry(new com.xenowarriors.skill.kaeru.ScentTrackSkill(), 15, 2),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.KAERU, new com.xenowarriors.skill.kaeru.HekubeatsFinaleSkill());
        // the Sky Patrol (season 1)
        POOL.put(CharacterType.KYRIE, List.of(
                new Entry(new com.xenowarriors.skill.sp.KyrieSkills.RapierThrust(), 0), new Entry(new KishiSkill(), 0),
                new Entry(new com.xenowarriors.skill.sp.KyrieSkills.GravityFetch(), 0), new Entry(new com.xenowarriors.skill.sp.KyrieSkills.BulletStop(), 0),
                new Entry(new com.xenowarriors.skill.sp.KyrieSkills.BoxingStance(), 15), new Entry(new com.xenowarriors.skill.sp.KyrieSkills.NoMilk(), 30)));
        ULTIMATE.put(CharacterType.KYRIE, new com.xenowarriors.skill.sp.KyrieSkills.RoyalGravity());
        POOL.put(CharacterType.LEXY, List.of(
                new Entry(new com.xenowarriors.skill.sp.LexySkills.FreakPunch(), 0), new Entry(new com.xenowarriors.skill.sp.LexySkills.TableBreaker(), 0),
                new Entry(new com.xenowarriors.skill.sp.LexySkills.KarmaSurge(), 0), new Entry(new com.xenowarriors.skill.sp.LexySkills.WingRush(), 0),
                new Entry(new com.xenowarriors.skill.sp.LexySkills.IronGrip(), 20),
                new Entry(new com.xenowarriors.skill.sp.LexySkills.PersephoneFusion(), 0, 3)));   // (Season 3: her transformation - the toggle wheel, not a slot)
        ULTIMATE.put(CharacterType.LEXY, new com.xenowarriors.skill.sp.LexySkills.MaynayaCrash());   // (Persephone is her transformation now: UltForms)
        POOL.put(CharacterType.MAX, List.of(
                new Entry(new com.xenowarriors.skill.sp.MaxSkills.DaggerFlurry(), 0), new Entry(new com.xenowarriors.skill.sp.MaxSkills.WindOfSorrow(), 0),
                new Entry(new com.xenowarriors.skill.sp.MaxSkills.WindWall(), 0), new Entry(new com.xenowarriors.skill.sp.MaxSkills.LunarMind(), 0),
                new Entry(new com.xenowarriors.skill.sp.MaxSkills.RapidVampireSlice(), 30)));
        ULTIMATE.put(CharacterType.MAX, new com.xenowarriors.skill.sp.MaxSkills.MoonlitGale());
        POOL.put(CharacterType.SAM, List.of(
                new Entry(new com.xenowarriors.skill.sp.SamSkills.BatterUp(), 0), new Entry(new com.xenowarriors.skill.sp.SamSkills.ClearSpace(), 0, 3),
                new Entry(new com.xenowarriors.skill.sp.SamSkills.TickingTimeBomb(), 0), new Entry(new com.xenowarriors.skill.sp.SamSkills.KnockoutMode(), 0),
                new Entry(new com.xenowarriors.skill.sp.SamSkills.BatterShoot(), 20)));
        ULTIMATE.put(CharacterType.SAM, new com.xenowarriors.skill.sp.SamSkills.PsychoticTimeBomb());
        POOL.put(CharacterType.TECHNICA, List.of(
                new Entry(new com.xenowarriors.skill.sp.TechSkills.ExplosiveRounds(), 0), new Entry(new com.xenowarriors.skill.sp.TechSkills.GravityRounds(), 0),
                new Entry(new com.xenowarriors.skill.sp.TechSkills.GravityBoots(), 0), new Entry(new com.xenowarriors.skill.sp.TechSkills.VisorScan(), 0),
                new Entry(new com.xenowarriors.skill.sp.TechSkills.WingCloak(), 15), new Entry(new com.xenowarriors.skill.sp.TechSkills.RescuePlatform(), 30)));
        ULTIMATE.put(CharacterType.TECHNICA, new com.xenowarriors.skill.sp.TechSkills.TechBarrage());
        POOL.put(CharacterType.STEVIE, List.of(
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.KarmaBlast(0x6A4AE0), 0), new Entry(new com.xenowarriors.skill.sp.DojoSkills.WarCry(), 0),
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.GoodKarma(), 0), new Entry(new com.xenowarriors.skill.sp.DojoSkills.DiscoKick(), 0),
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.BarThief(), 15),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.STEVIE, new com.xenowarriors.skill.sp.DojoSkills.BrotherBlast(0x6A4AE0));
        POOL.put(CharacterType.GARRY, List.of(
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.KarmaBlast(0x3AD83A), 0), new Entry(new com.xenowarriors.skill.sp.DojoSkills.WarCry(), 0),
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.BodySlam(), 0), new Entry(new com.xenowarriors.skill.sp.DojoSkills.DiscoKick(), 0),
                new Entry(new com.xenowarriors.skill.sp.DojoSkills.FreestyleBars(), 15),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.GARRY, new com.xenowarriors.skill.sp.DojoSkills.BrotherBlast(0x3AD83A));
        POOL.put(CharacterType.YURI, List.of(
                new Entry(new com.xenowarriors.skill.ffr.YuriSkills.CameraHack(), 0, 2), new Entry(new com.xenowarriors.skill.ffr.YuriSkills.Firewall(), 0, 2),
                new Entry(new com.xenowarriors.skill.ffr.YuriSkills.ElevatorHack(), 0, 2), new Entry(new com.xenowarriors.skill.ffr.YuriSkills.TenjoMedical(), 0, 2),
                new Entry(new com.xenowarriors.skill.ffr.YuriSkills.VirusUpload(), 20, 2),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.YURI, new com.xenowarriors.skill.ffr.YuriSkills.OpenSkyGround());
        POOL.put(CharacterType.ZANE, List.of(
                new Entry(new com.xenowarriors.skill.ffr.ZaneSkills.FireSpell(), 0, 3), new Entry(new com.xenowarriors.skill.ffr.ZaneSkills.IceSpell(), 0, 3),
                new Entry(new com.xenowarriors.skill.ffr.ZaneSkills.ThunderSpell(), 0, 3), new Entry(new com.xenowarriors.skill.ffr.ZaneSkills.BroomSmack(), 0, 3),
                new Entry(new com.xenowarriors.skill.ffr.ZaneSkills.ManaBarrier(), 20, 3),
                new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio(), 0, 3)   // (the Freedom Fighters: Kamatsu Norio Style of Life, Season 3)
                ));
        ULTIMATE.put(CharacterType.ZANE, new com.xenowarriors.skill.ffr.ZaneSkills.PastMages());
        POOL.put(CharacterType.LOGAN, List.of(
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.ThunderFlash(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.KnightCharge(), 0),
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.RoyalGuard(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.PortalEscape(), 0)));
        ULTIMATE.put(CharacterType.LOGAN, new com.xenowarriors.skill.ffr.SrSkills.ThunderJudgement());
        POOL.put(CharacterType.KILL, List.of(
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.Impale(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.DevilDash(), 0),
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.PlayWeak(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.DevilFlame(), 0)));
        ULTIMATE.put(CharacterType.KILL, new com.xenowarriors.skill.ffr.SrSkills.HellclawRend());   // (Devil Unleashed is his transformation now: UltForms)
        POOL.put(CharacterType.KEITA, List.of(
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.LightsOut(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.Kneel(), 0),
                new Entry(new com.xenowarriors.skill.ffr.SrSkills.LazySlash(), 0), new Entry(new com.xenowarriors.skill.ffr.SrSkills.PowerNap(), 0)));
        ULTIMATE.put(CharacterType.KEITA, new com.xenowarriors.skill.ffr.SrSkills.MassCut());
        // the November 2026 seven (skill/nc/NcSkills): four skills first (the default loadout), then their right+left click moves
        POOL.put(CharacterType.KYLE, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.WillBreak(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.KylePhone(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Interrogation(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.C2Serum(), 0, 2),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.OverrideSkill(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.ModificationSurge(), 0, 2),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.SnapShot(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.WillBreak()), 0, 2)));
        ULTIMATE.put(CharacterType.KYLE, new com.xenowarriors.skill.nc.NcSkills.WeaponOfWill());
        POOL.put(CharacterType.ZACK, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.ShadowSlash(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Vanish(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.PortalStep(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.AssassinsTakedown(), 0, 2),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.KnifeThrow(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.ShadowSlash()), 0, 2)));
        ULTIMATE.put(CharacterType.ZACK, new com.xenowarriors.skill.nc.NcSkills.PortalAmbush());
        POOL.put(CharacterType.KAITLYN, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.FakeCry(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.DarkKarmaBurst(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.DemonClaw(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.WalkieTalkie(), 0, 2),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.DarkKarmaBurst()), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Taunt(), 0, 2)));
        ULTIMATE.put(CharacterType.KAITLYN, new com.xenowarriors.skill.nc.NcSkills.DarkKarmaOverload());
        POOL.put(CharacterType.CHASE, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.TwinBlade(), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.SoulSnatch(), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.Begone(), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.KeepersStep(), 0, 3),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.Begone()), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.SwordDraw(), 0, 3)));
        ULTIMATE.put(CharacterType.CHASE, new com.xenowarriors.skill.nc.NcSkills.KeepersJudgement());
        POOL.put(CharacterType.FOX_GIRL, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.KitsuneAttack(), 0, 5), new Entry(new com.xenowarriors.skill.nc.NcSkills.KitsuneThrow(), 0, 5), new Entry(new com.xenowarriors.skill.nc.NcSkills.BossOrders(), 0, 5), new Entry(new com.xenowarriors.skill.nc.NcSkills.FoxStep(), 0, 5),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.FoxPalm(), 0, 5)));
        ULTIMATE.put(CharacterType.FOX_GIRL, new com.xenowarriors.skill.nc.NcSkills.KitsuneTier3());
        POOL.put(CharacterType.ATHREA, List.of(                                  // (Fashion Police is her middle click: not in her slots)
                new Entry(new com.xenowarriors.skill.nc.NcSkills.RunwayStrut(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.ShoppingSpree(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.RoyalDecree(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.FashionPolice(), 0, 2)));
        ULTIMATE.put(CharacterType.ATHREA, new com.xenowarriors.skill.nc.NcSkills.GrandOpening());
        POOL.put(CharacterType.RANREA, List.of(                                  // (¡Ada! is her middle click: not in her slots)
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Siesta(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.ComerDormir(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.DreamKick(), 0, 2), new Entry(new com.xenowarriors.skill.nc.NcSkills.Ada(), 0, 2)));
        ULTIMATE.put(CharacterType.RANREA, new com.xenowarriors.skill.nc.NcSkills.SuenoReal());
        POOL.put(CharacterType.SAINEA, List.of(                                  // (Curtsy Step is her middle click: not in her slots)
                new Entry(new com.xenowarriors.skill.nc.RoyalSkills.ParasolThrust(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.PetalWaltz(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.CommonersBegone(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.ElegantGuard(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.CurtsyStep(), 0, 2)));
        ULTIMATE.put(CharacterType.SAINEA, new com.xenowarriors.skill.nc.RoyalSkills.MajestyOfElegance());
        POOL.put(CharacterType.KOIXEA, List.of(                                  // (Queen's Roar is her middle click)
                new Entry(new com.xenowarriors.skill.nc.RoyalSkills.RoyalHaymaker(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.QuakeSlam(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.Fuerza(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.IronEmbrace(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.QueensRoar(), 0, 2)));
        ULTIMATE.put(CharacterType.KOIXEA, new com.xenowarriors.skill.nc.RoyalSkills.MajestyOfStrength());
        POOL.put(CharacterType.DEMON_BARRY, List.of(                             // (Dagger Throw is his middle click)
                new Entry(new com.xenowarriors.skill.nc.RoyalSkills.TwinFlurry(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.ShadowPounce(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.HornCharge(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.BloodFrenzy(), 0, 2), new Entry(new com.xenowarriors.skill.nc.RoyalSkills.DaggerThrow(), 0, 2)));
        ULTIMATE.put(CharacterType.DEMON_BARRY, new com.xenowarriors.skill.nc.RoyalSkills.DemonUnbound());
        POOL.put(CharacterType.KID_GOKU, List.of(                                // (the original Dragon Ball; DragonMineZ's techniques come on top)
                new Entry(new com.xenowarriors.skill.kid.KidSkills.Kamehameha(), 0), new Entry(new com.xenowarriors.skill.kid.KidSkills.PowerPole(), 0),
                new Entry(new com.xenowarriors.skill.kid.KidSkills.RockPaperScissors(), 0), new Entry(new com.xenowarriors.skill.kid.KidSkills.Nimbus(), 0)));
        ULTIMATE.put(CharacterType.KID_GOKU, new com.xenowarriors.skill.kid.KidSkills.FullKamehameha());
        POOL.put(CharacterType.KID_KRILLIN, List.of(
                new Entry(new com.xenowarriors.skill.kid.KidSkills.Kamehameha(), 0), new Entry(new com.xenowarriors.skill.kid.KidSkills.DestructoDisc(), 0),
                new Entry(new com.xenowarriors.skill.kid.KidSkills.SolarFlare(), 0), new Entry(new com.xenowarriors.skill.kid.KidSkills.Afterimage(), 0)));
        ULTIMATE.put(CharacterType.KID_KRILLIN, new com.xenowarriors.skill.kid.KidSkills.ScatteringKamehameha());
        POOL.put(CharacterType.SENJU, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.FathersBlade(), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.WingGust(), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.DemonGrant(), 0, 3), new Entry(new com.xenowarriors.you.YouDevil.SelfSplit(), 0, 3),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.FathersBlade()), 0, 3), new Entry(new com.xenowarriors.skill.nc.NcSkills.DemonGlare(), 0, 3)));
        ULTIMATE.put(CharacterType.SENJU, new com.xenowarriors.skill.nc.NcSkills.RebellionsEnd());
        POOL.put(CharacterType.AVA, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.CageFighter(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.RedSlash(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.ToughBody(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.GroundPound(), 0),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Haymaker(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.RedSlash()), 0)));
        ULTIMATE.put(CharacterType.AVA, new com.xenowarriors.skill.nc.NcSkills.AvaUnleashed());
        POOL.put(CharacterType.PERSEPHONE, List.of(
                new Entry(new com.xenowarriors.skill.nc.NcSkills.ShadowVoice(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.ProtectAva(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.DarkBind(), 0), new Entry(new com.xenowarriors.skill.nc.NcSkills.ShadowStep(), 0),
                new Entry(new com.xenowarriors.skill.nc.NcSkills.Click(new com.xenowarriors.skill.nc.NcSkills.ShadowVoice()), 0)));
        ULTIMATE.put(CharacterType.PERSEPHONE, new com.xenowarriors.skill.nc.NcSkills.SistersVengeance());
        // the Freedom Fighters (everyone with Kamatsu Norio Style of Life): Endless Style of Life to pick at Lv 500 (Season 3) - after the rest, so a picked ultimate keeps its number
        for (CharacterType t : CharacterType.values()) {
            List<Entry> pool = POOL.get(t);
            if (pool == null || pool.stream().noneMatch(e -> e.skill().getId().equals(com.xenowarriors.skill.ffr.KamatsuNorio.ID))) continue;
            List<Entry> ults = new java.util.ArrayList<>(ULTIMATES.containsKey(t) ? ULTIMATES.get(t) : ULTIMATE.containsKey(t) ? List.of(new Entry(ULTIMATE.get(t), 0)) : List.of());
            if (ults.isEmpty()) continue;
            ults.add(new Entry(new com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate(), com.xenowarriors.skill.ffr.KamatsuNorio.Ultimate.FF_LEVEL, 3));
            ULTIMATES.put(t, List.copyOf(ults));
        }
    }

    private SkillPool() {}

    public static List<Entry> of(CharacterType type) { return POOL.getOrDefault(type, List.of()); }

    public static Skill ultimate(CharacterType type) { return ULTIMATE.get(type); }

    public static Entry entry(CharacterType type, int index) {
        List<Entry> l = of(type);
        return index >= 0 && index < l.size() ? l.get(index) : null;
    }

    // ---- by player: a You character's pool comes from their race and element (works on both sides)

    public static List<Entry> of(net.minecraft.world.entity.player.Player p) {
        var s = com.xenowarriors.you.You.slot(p);
        return com.xenowarriors.compat.kk.KkSpells.with(p, s != null ? com.xenowarriors.you.YouSkills.pool(s) : com.xenowarriors.skill.ffr.DiscoTraining.with(p, typeOf(p), of(typeOf(p))));   // (Kingdom Keys: the spells they've learned, on the end)
    }

    private static CharacterType typeOf(net.minecraft.world.entity.player.Player p) {
        return p.level().isClientSide ? com.xenowarriors.you.You.clientType.apply(p) : com.xenowarriors.character.ModCapabilities.getType(p);
    }

    public static Skill ultimate(net.minecraft.world.entity.player.Player p) {
        var s = com.xenowarriors.you.You.slot(p);
        return s != null ? com.xenowarriors.you.YouSkills.ultimate(s) : ultimate(typeOf(p));
    }

    public static Entry entry(net.minecraft.world.entity.player.Player p, int index) {
        List<Entry> l = of(p);
        return index >= 0 && index < l.size() ? l.get(index) : null;
    }

    // ---- ultimates: some characters can pick another one for the ultimate slot (it unlocks at a Character Level).
    //      A loadout array may carry the chosen one as a 5th number (0 or missing = the default ultimate).

    /** The ultimates this character can choose between (just the one for most). */
    public static List<Entry> ultimates(CharacterType type) {
        List<Entry> l = ULTIMATES.get(type);
        if (l != null) return l;
        Skill u = ultimate(type);
        return u == null ? List.of() : List.of(new Entry(u, 0));
    }

    public static List<Entry> ultimates(net.minecraft.world.entity.player.Player p) {
        var s = com.xenowarriors.you.You.slot(p);
        if (s != null) return com.xenowarriors.you.YouSkills.ultimates(s);   // (their usual one, then the element ultimates)
        return ultimates(typeOf(p));
    }

    /** The ultimate picked in this loadout (its 5th number), else the default one. */
    public static Skill ultimate(CharacterType type, int[] loadout) {
        List<Entry> l = ultimates(type);
        int c = loadout != null && loadout.length > SkillManager.ULTIMATE_SLOT ? loadout[SkillManager.ULTIMATE_SLOT] : 0;
        return c > 0 && c < l.size() ? l.get(c).skill() : ultimate(type);
    }

    public static Skill ultimate(net.minecraft.world.entity.player.Player p, int[] loadout) {
        List<Entry> l = ultimates(p);
        int c = loadout != null && loadout.length > SkillManager.ULTIMATE_SLOT ? loadout[SkillManager.ULTIMATE_SLOT] : 0;
        return c > 0 && c < l.size() ? l.get(c).skill() : ultimate(p);
    }

    /** A 4-skill loadout with the chosen ultimate added as its 5th number. */
    public static int[] withUltimate(int[] loadout, int ultimate) {
        int[] out = java.util.Arrays.copyOf(loadout, SkillManager.ULTIMATE_SLOT + 1);
        out[SkillManager.ULTIMATE_SLOT] = Math.max(0, ultimate);
        return out;
    }

    public static Skill inSlot(net.minecraft.world.entity.player.Player p, int[] loadout, int slot) {
        if (slot == SkillManager.ULTIMATE_SLOT) return ultimate(p, loadout);
        if (loadout == null || slot < 0 || slot >= loadout.length) return null;
        Skill db = com.xenowarriors.compat.DbSkills.skill(p, slot);             // (a Dragon Ball technique put over this slot)
        if (db != null) return db;
        Entry e = entry(p, loadout[slot]);
        return e == null || rlOnly(typeOf(p), e) ? null : e.skill();
    }

    public static int[] defaultLoadout() { return new int[]{0, 1, 2, 3}; }

    /**
     * A middle-click skill: not in the skill menu or the slots (Character Customization > Middle Click), so nobody has
     * the same skill twice - that counts a slot skill whose click copy ("..._click") is a middle-click choice, and made
     * characters' starters (Karma Strike, Karma Blast, Bolt) too. Their slots stay empty until they learn more (the user's pick).
     */
    public static boolean rlOnly(CharacterType t, Entry e) {
        if (e == null) return false;
        var ok = com.xenowarriors.toggle.Toggles.rlChoices(t);
        String id = e.skill().getId();
        return ok.contains(id) || ok.contains(id + "_click") || TRANSFORM_ONLY.contains(id);
    }

    /** Skills that are a transformation now (Character Customization > Transformations / the wheel), never in a slot. */
    public static final java.util.Set<String> TRANSFORM_ONLY = java.util.Set.of("dark_mode", "persephone_fusion",
            // passive forms now (toggle wheel / Character Customization > Passives - toggle.Stances)
            "manifest_greatness", "boxing_stance", "war_cry", "royal_guard", "mana_barrier", "tough_body", "blood_frenzy", "shopping_spree", "override", "you_overclock",
            // Mikiko's Netsu: a buff from the wheel now (Character Customization > Passives), not a slot skill
            "netsu",
            // transformations now (the transform key / wheel - you/YouSkyForms)
            "you_lunar", "you_solar");

    public static boolean transformOnly(Entry e) {
        return e != null && TRANSFORM_ONLY.contains(e.skill().getId());
    }

    /** Pool indices the skill menu shows for this character (everything but the right+left click skills). */
    public static List<Integer> menuIndices(CharacterType t, List<Entry> pool) {
        List<Integer> l = new java.util.ArrayList<>();
        for (int i = 0; i < pool.size(); i++) if (!rlOnly(t, pool.get(i))) l.add(i);
        return l;
    }

    /** The first four skills that go in slots (right+left click ones skipped); -1 = an empty slot. */
    public static int[] defaultLoadout(CharacterType t) { return clean(t, new int[]{-1, -1, -1, -1}); }

    /**
     * A loadout without the right+left click skills: each one's slot gets the next skill that isn't equipped yet (one
     * known from the start first), or stays empty (-1).
     */
    public static int[] clean(CharacterType t, int[] l) {
        int[] out = l.clone();
        List<Entry> pool = of(t);
        for (int s = 0; s < out.length; s++) {
            Entry e = out[s] >= 0 && out[s] < pool.size() ? pool.get(out[s]) : null;
            if (e != null && !rlOnly(t, e)) continue;
            out[s] = -1;
            int best = -1;                                                       // (the next free skill: Season 1 first, then the earliest unlock)
            for (int i = 0; i < pool.size(); i++) {
                if (rlOnly(t, pool.get(i))) continue;
                boolean used = false;
                for (int k = 0; k < out.length; k++) if (out[k] == i) used = true;
                if (used) continue;
                if (best < 0 || pool.get(i).season() < pool.get(best).season()
                        || pool.get(i).season() == pool.get(best).season() && pool.get(i).unlockLevel() < pool.get(best).unlockLevel()) best = i;
            }
            out[s] = best;
        }
        return out;
    }

    /** The skill in a slot for this loadout (slot 4 = ultimate). */
    public static Skill inSlot(CharacterType type, int[] loadout, int slot) {
        if (slot == SkillManager.ULTIMATE_SLOT) return ultimate(type, loadout);
        if (loadout == null || slot < 0 || slot >= loadout.length) return null;
        Entry e = entry(type, loadout[slot]);
        return e == null || rlOnly(type, e) ? null : e.skill();
    }

    public static boolean unlocked(Entry e, int level, boolean creative) {
        return creative || level >= e.unlockLevel();
    }

    /** Unlocked by level (or creative) AND its story season is unlocked in this world. */
    public static boolean available(Entry e, int level, boolean creative, int season) {
        return season >= e.season() && unlocked(e, level, creative);
    }
}
