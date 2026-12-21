package com.xenowarriors.apl;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Ability Points (APL): one for every Character Level a character has gained, each character its own. Spent in
 * Character Customization > Abilities on abilities with ranks (each rank costs more); a reset gives them all back for
 * Money. Your bots of a character use that character's ranks where they can (Revive Range, Quick Reviver, Revive
 * Bubble, Steady Feet). The ones you'd want to switch off are on the Passives tab and the toggle wheel.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Apl {
    private Apl() {}

    public enum Ability {
        REVIVE_RANGE("revive_range", "Revive Range", new int[]{3, 6, 9, 12, 15}, null,
                "You revive teammates from further away", new String[]{"2.7 blocks", "3.1 blocks", "3.6 blocks", "4.0 blocks", "4.5 blocks"}),
        QUICK_REVIVER("quick_reviver", "Quick Reviver", new int[]{5, 10, 15}, null,
                "You revive teammates faster", new String[]{"33% faster", "50% faster", "twice as fast"}),
        REVIVE_BUBBLE("revive_bubble", "Revive Bubble", new int[]{5, 10, 15}, "revive_bubble",
                "When someone revives you, a bubble shields them from hits", new String[]{"3 seconds", "5 seconds", "8 seconds"}),
        SECOND_WIND("second_wind", "Second Wind", new int[]{15, 25, 40}, "second_wind",
                "Downed, you get back up by yourself after 5 seconds", new String[]{"25% health, every 10 minutes", "40% health, every 7 minutes", "60% health, every 5 minutes"}),
        STEADY_FEET("steady_feet", "Steady Feet", new int[]{5, 10, 15}, "steady_feet",
                "Less knockback from hits", new String[]{"20% less", "40% less", "60% less"}),
        AUTO_EAT("auto_eat", "Auto Eat", new int[]{10}, "auto_eat",
                "When you get hungry, eats the food you carry till your hunger bar is completely full", new String[]{"on"}),
        AUTO_POTION("auto_potion", "Auto Potion", new int[]{15, 10}, "auto_potion",
                "Drinks a healing potion you carry when your health is low - and milk when you're poisoned or debuffed", new String[]{"below 35% health", "below the health you pick"}),
        AUTO_BOOST("auto_boost", "Auto Boost", new int[]{10}, "auto_boost",
                "Uses Stat Boosts as soon as you get them - the ones in your Boost Bag too", new String[]{"on"}),
        AUTO_KARMA("auto_karma", "Auto Karma Potion", new int[]{10}, "auto_karma",
                "Drinks a Karma Potion you carry when your Karma runs low", new String[]{"below 25% Karma"}),
        ORB_LUCK("orb_luck", "Orb Luck", new int[]{5, 10, 15}, null,
                "Enemies you beat drop health orbs more often", new String[]{"8% of them (from 5%)", "12% of them", "16% of them"}),
        ORB_MAGNET("orb_magnet", "Orb Magnet", new int[]{5, 10}, "orb_magnet",
                "Orbs dropped by enemies you beat fly straight to you", new String[]{"from up to 12 blocks away", "from up to 24 blocks away"}),
        POD_RECALL("pod_recall", "Pod Recall", new int[]{3, 6, 10, 15, 20}, null,
                "Going down, you're sent straight to the nearest free healing pod from further away (16 blocks without it)", new String[]{"32 blocks", "48 blocks", "64 blocks", "96 blocks", "128 blocks"}),
        KARMA_ORBS("karma_orbs", "Karma Orbs", new int[]{15}, "karma_orbs",
                "Orbs dropped by enemies you beat are Karma orbs: they fill your Karma instead of healing", new String[]{"4% of your max Karma each (a health orb heals 2.5%)"}),
        CRAWL("crawl", "Crawl", new int[]{10, 15}, null,
                "Downed, you can crawl along the ground (no jumping) - to cover, or to your team", new String[]{"at a quarter of walking speed", "at 40% of walking speed"}),
        AUTO_RELOAD("auto_reload", "Auto Reload", new int[]{8}, "auto_reload",
                "Your gun reloads by itself the moment its magazine runs dry - if you're carrying more ammo for it (client/AutoReload)", new String[]{"on"}),
        AUTO_FOX_HEAL("auto_fox_heal", "Auto Fox Heal", new int[]{50}, "auto_fox_heal",
                "Fox Heal goes off by itself when you or a teammate near you is hurt or down - even when it isn't in your skill slots (its usual cooldown and Karma, and it still levels up). Only characters who have Fox Heal",
                new String[]{"under half health, or someone down within 8 blocks"}),
        BULLET_INFUSER("bullet_infuser", "Bullet Element Infuser", new int[]{100}, "bullet_infuser",
                "Your element rides on your bullets: whoever your gun hits gets its effect (fire burns, ice freezes, lightning stuns...). TACZ guns and summoned guns. Costs 6 Karma every infused hit. Only characters with an element",
                new String[]{"on - 6 Karma a hit"}),
        MID_SWAP("mid_swap", "Middle Click Cooldown Change", new int[]{150}, "mid_swap",
                "When your middle click skill goes on a cooldown of 10 seconds or more - or tires out from being spammed - the middle click switches to the strongest other one you have that's ready (it doesn't switch back by itself). Only characters with two or more middle click skills",
                new String[]{"on"}),
        ULT_SWAP("ult_swap", "Ultimate Cooldown Change", new int[]{200}, "ult_swap",
                "Used, your ultimate keeps its cooldown and the ultimate slot switches to the strongest other ultimate you have that's ready. Only characters with two or more ultimates",
                new String[]{"on"}),
        AMMO_SCAVENGER("ammo_scavenger", "Ammo Scavenger", new int[]{5, 10, 15, 25, 40}, null,
                "Enemies you (or your bots) beat now and then drop ammo for a gun you carry - straight into your inventory, a magazine's worth. TACZ guns",
                new String[]{"5% of them", "12% of them", "22% of them", "38% of them", "60% of them"}),
        AUTO_DRIVE("auto_drive", "Auto Drive Recovery", new int[]{12}, null,
                "Uses a Drive Recovery you carry when your Drive gauge runs low (under one gauge - or, in a Drive Form, under a fifth of its gauge). Kingdom Keys",
                new String[]{"on"});

        /** Ammo Scavenger: the chance at each rank (none: never). */
        public static final float[] AMMO_CHANCE = {0F, 0.05F, 0.12F, 0.22F, 0.38F, 0.60F};
        /** Orb Luck: the drop chance at each rank (none: the usual 5%). */
        public static final float[] ORB_CHANCE = {0.05F, 0.08F, 0.12F, 0.16F};
        /** Orb Magnet: how far an orb comes to you from, by rank. */
        public static final double[] MAGNET_RANGE = {0, 12, 24};

        public final String id, title, toggle, what;
        public final int[] costs;
        public final String[] ranks;

        Ability(String id, String title, int[] costs, String toggle, String what, String[] ranks) {
            this.id = id; this.title = title; this.costs = costs; this.toggle = toggle; this.what = what; this.ranks = ranks;
        }

        public int max() { return costs.length; }
        /** APL spent to reach this rank. */
        public int spentTo(int rank) { int s = 0; for (int i = 0; i < rank && i < costs.length; i++) s += costs[i]; return s; }
        public static Ability byId(String id) { for (Ability a : values()) if (a.id.equals(id)) return a; return null; }
    }

    private static final String ROOT = "xw_apl", POTION_AT = "potion_at";
    /** The health % Auto Potion rank 2 can be set to. */
    public static final int[] POTION_CHOICES = {25, 35, 50, 65};
    /** A reset: this much Money, plus this much per APL given back. */
    public static final long RESET_BASE = 500, RESET_PER = 50;

    // ------------------------------------------------------------------ storage (per character, in the player's save)

    private static String key(Player p) {
        return p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key())
                .orElse(com.xenowarriors.character.ModCapabilities.getType(p).getId());
    }

    private static CompoundTag data(Player owner, String charKey, boolean create) {
        CompoundTag pers = owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        CompoundTag me = root.getCompound(charKey);
        if (create) { root.put(charKey, me); pers.put(ROOT, root); owner.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return me;
    }

    /** (Tests) sets a rank of the character this player is playing. */
    public static void setForTest(Player p, Ability a, int rank) { data(p, key(p), true).putInt(a.id, rank); }

    /** Can this character learn it (Auto Fox Heal: only characters who have Fox Heal)? */
    public static boolean availableTo(Player p, Ability a) {
        if (a == Ability.AUTO_DRIVE) return com.xenowarriors.compat.kk.Kk.loaded();
        if (a == Ability.BULLET_INFUSER) return com.xenowarriors.compat.BulletInfuser.hasElement(p);
        if (a == Ability.MID_SWAP) return com.xenowarriors.toggle.Toggles.rlChoices(com.xenowarriors.character.ModCapabilities.getType(p)).size() >= 2;
        if (a == Ability.ULT_SWAP) return com.xenowarriors.skill.SkillPool.ultimates(p).size() >= 2;
        return a != Ability.AUTO_FOX_HEAL || foxHeal(p) != null;
    }

    /** This character's Fox Heal (in its skill list, unlocked), or null. */
    public static com.xenowarriors.skill.Skill foxHeal(Player p) {
        int lvl = p instanceof ServerPlayer sp ? com.xenowarriors.stats.Stats.characterLevel(sp) : 999;
        for (var en : com.xenowarriors.skill.SkillPool.of(p))
            if (en.skill().getId().equals("fox_heal") && (p.isCreative() || com.xenowarriors.skill.SkillPool.unlocked(en, lvl, p.isCreative()))) return en.skill();
        return null;
    }

    /** A rank of the character this player is playing. */
    public static int rank(Player p, Ability a) {
        if (p == null || p instanceof net.minecraftforge.common.util.FakePlayer) return 0;
        return Math.min(a.max(), data(p, key(p), false).getInt(a.id));
    }

    /** A rank of one of the owner's characters (its bot). */
    public static int rankFor(Player owner, String charKey, Ability a) {
        if (owner == null || charKey == null) return 0;
        return Math.min(a.max(), data(owner, charKey, false).getInt(a.id));
    }

    /** Whoever this is (a player, or a bot of one of their characters): its rank. */
    public static int rankOf(LivingEntity e, Ability a) {
        if (e instanceof PartyBotEntity b) return rankFor(b.owner(), b.charKey(), a);
        if (e instanceof Player p) return rank(p, a);
        return 0;
    }

    /** Switched on (the Passives tab / toggle wheel), for those that can be switched. */
    public static boolean on(Player p, Ability a) {
        if (a.toggle == null) return true;
        var e = com.xenowarriors.toggle.Toggles.Entry.byId(a.toggle);
        return e == null || com.xenowarriors.toggle.Toggles.enabled(p, e);
    }

    /** Ranked and switched on. */
    public static int live(Player p, Ability a) { int r = rank(p, a); return r > 0 && on(p, a) ? r : 0; }

    public static int earned(ServerPlayer p) { return Math.max(0, com.xenowarriors.stats.Stats.characterLevel(p) - 1) + com.xenowarriors.compat.kk.KkAp.earnedApl(p); }   // (Kingdom Keys: its accessories' AP)

    public static int spent(Player p) { return spentXw(p) + com.xenowarriors.compat.kk.KkAp.spentApl(p); }   // (Kingdom Keys: the abilities you have on there)

    /** APL in Xeno Warriors' own abilities (what a reset gives back). */
    public static int spentXw(Player p) {
        CompoundTag d = data(p, key(p), false);
        int s = 0;
        for (Ability a : Ability.values()) s += a.spentTo(Math.min(a.max(), d.getInt(a.id)));
        return s;
    }

    public static int available(ServerPlayer p) { return Math.max(0, earned(p) - spent(p)); }

    public static long resetCost(Player p) { int s = spentXw(p); return s == 0 ? 0 : RESET_BASE + RESET_PER * s; }

    public static int potionAt(Player p) {
        int v = data(p, key(p), false).getInt(POTION_AT);
        return v <= 0 ? 35 : v;
    }

    // ------------------------------------------------------------------ actions (the Abilities tab)

    /** Buys the next rank. Returns a message (null = done). */
    public static String buy(ServerPlayer p, Ability a) {
        if (!availableTo(p, a)) return "Only characters who have Fox Heal can learn " + a.title + ".";
        int r = rank(p, a);
        if (r >= a.max()) return a.title + " is at its top rank.";
        int cost = a.costs[r];
        if (available(p) < cost && !p.isCreative()) return "Not enough APL: rank " + (r + 1) + " costs " + cost + " (you have " + available(p) + "). APL comes from leveling up.";
        data(p, key(p), true).putInt(a.id, r + 1);
        bought++;
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        p.displayClientMessage(Component.literal(a.title + " - rank " + (r + 1) + ": " + a.ranks[r]).withStyle(ChatFormatting.AQUA), true);
        if (a.toggle != null) com.xenowarriors.toggle.Toggles.send(p);
        return null;
    }

    /** Gives all of this character's APL back, for Money. */
    public static String reset(ServerPlayer p) {
        int s = spentXw(p);
        if (s == 0) return "Nothing to reset.";
        long cost = resetCost(p);
        if (!p.isCreative() && !com.xenowarriors.economy.Money.take(p, cost)) return "A reset costs " + com.xenowarriors.economy.Money.fmt(cost) + " Money.";
        CompoundTag d = data(p, key(p), true);
        for (Ability a : Ability.values()) d.remove(a.id);
        p.displayClientMessage(Component.literal("Abilities reset: " + s + " APL back" + (p.isCreative() ? "" : " (-" + com.xenowarriors.economy.Money.fmt(cost) + " Money)")).withStyle(ChatFormatting.GOLD), true);
        com.xenowarriors.toggle.Toggles.send(p);
        return null;
    }

    public static void cyclePotion(ServerPlayer p) {
        int cur = potionAt(p), next = POTION_CHOICES[0];
        for (int i = 0; i < POTION_CHOICES.length; i++) if (POTION_CHOICES[i] == cur) next = POTION_CHOICES[(i + 1) % POTION_CHOICES.length];
        data(p, key(p), true).putInt(POTION_AT, next);
    }

    public static void sync(ServerPlayer p) {
        int[] ranks = new int[Ability.values().length];
        for (Ability a : Ability.values()) ranks[a.ordinal()] = availableTo(p, a) ? rank(p, a) : -1;   // (-1: not for this character - not listed)
        ModNetwork.sendToPlayer(new com.xenowarriors.network.AplPacket(com.xenowarriors.network.AplPacket.STATE, -1, earned(p), spent(p), resetCost(p), potionAt(p), ranks), p);
    }

    // ------------------------------------------------------------------ the abilities

    /** Crawl: the Slowness a downed player gets (none of it: 10, can't move at all). */
    public static int downedSlowness(Player p) {
        int r = rank(p, Ability.CRAWL);
        return r >= 2 ? 3 : r == 1 ? 4 : 10;
    }

    /** Revive Range: how close a reviver must be. */
    public static double reviveReach(LivingEntity helper) {
        int r = rankOf(helper, Ability.REVIVE_RANGE);
        return com.xenowarriors.party.ReviveCircle.RADIUS + (r <= 0 ? 0 : new double[]{0.5, 0.9, 1.4, 1.8, 2.3}[r - 1]);
    }

    /** Pod Recall: going down, a free healing pod this close catches you (blocks, by rank). */
    public static final int[] POD_RECALL_RANGE = {16, 32, 48, 64, 96, 128};
    public static int podRecallRange(Player p) { return POD_RECALL_RANGE[Math.min(POD_RECALL_RANGE.length - 1, rank(p, Ability.POD_RECALL))]; }

    /** The furthest any reviver can reach (for the search box). */
    public static final double MAX_REACH = 4.5;

    /** Quick Reviver: revive progress this tick (1 normally). */
    public static int reviveGain(LivingEntity helper, long tick) {
        int r = rankOf(helper, Ability.QUICK_REVIVER);
        if (r <= 0) return 1;
        return switch (r) { case 1 -> tick % 3 == 0 ? 2 : 1; case 2 -> tick % 2 == 0 ? 2 : 1; default -> 2; };
    }

    private static final String BUBBLE = "xw_revive_bubble";

    /** Revive Bubble (the downed one's): the one reviving them is shielded for a while. Called once a revive starts. */
    public static void reviveStarted(LivingEntity downed, LivingEntity helper) {
        int r = downed instanceof Player p ? live(p, Ability.REVIVE_BUBBLE) : rankOf(downed, Ability.REVIVE_BUBBLE);
        if (r <= 0 || helper == null) return;
        int secs = new int[]{3, 5, 8}[r - 1];
        helper.getPersistentData().putLong(BUBBLE, helper.level().getGameTime() + secs * 20L);
        bubbles++;
        helper.level().playSound(null, helper.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.8F);
    }

    public static boolean bubbled(LivingEntity e) { return e.getPersistentData().getLong(BUBBLE) > e.level().getGameTime(); }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide || !bubbled(v) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        e.setCanceled(true);
        blocked++;
        if (v.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.END_ROD, v.getX(), v.getY() + 1, v.getZ(), 6, 0.5, 0.6, 0.5, 0.02);
    }

    /** Steady Feet: less knockback. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKnockback(LivingKnockBackEvent e) {
        LivingEntity v = e.getEntity();
        if (v.level().isClientSide) return;
        int r = v instanceof Player p ? live(p, Ability.STEADY_FEET) : rankOf(v, Ability.STEADY_FEET);
        if (r <= 0) return;
        e.setStrength(e.getStrength() * (1F - 0.2F * r));
        steadied++;
    }

    private static final String WIND = "xw_second_wind_at";

    /** Second Wind: can this downed player get up by themselves now? */
    public static boolean secondWindReady(ServerPlayer p) {
        int r = live(p, Ability.SECOND_WIND);
        if (r <= 0) return false;
        long cd = new long[]{10, 7, 5}[r - 1] * 60 * 20;
        long last = p.getPersistentData().getLong(WIND);
        return last == 0 || p.level().getGameTime() - last >= cd || p.level().getGameTime() < last;
    }

    /** Uses it: the health to get up with (and the cooldown starts). */
    public static float useSecondWind(ServerPlayer p) {
        int r = Math.max(1, rank(p, Ability.SECOND_WIND));
        p.getPersistentData().putLong(WIND, p.level().getGameTime());
        winds++;
        return p.getMaxHealth() * new float[]{0.25F, 0.4F, 0.6F}[r - 1];
    }

    /** Auto Eat, Auto Potion and Auto Boost, once a second. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || p.tickCount % 20 != 7 || !p.isAlive() || p.isSpectator()
                || com.xenowarriors.party.Duels.isKnockedOut(p)) return;
        if (live(p, Ability.AUTO_POTION) > 0) {
            int at = rank(p, Ability.AUTO_POTION) >= 2 ? potionAt(p) : 35;
            if (p.getHealth() < p.getMaxHealth() * at / 100F && p.level().getGameTime() >= p.getPersistentData().getLong("xw_auto_potion_cd")) drinkPotion(p);
            if (p.level().getGameTime() >= p.getPersistentData().getLong("xw_auto_milk_cd")) drinkMilk(p);
        }
        if (live(p, Ability.AUTO_EAT) > 0 && !p.isUsingItem() && com.xenowarriors.distortion.DistortionFood.autoEat(p, () -> eatBest(p))) {}   // (a Spell Caster / Soul: eats for health, with a wait)
        else if (live(p, Ability.AUTO_EAT) > 0 && !p.isUsingItem() && !com.xenowarriors.character.BigHunger.noHunger(p) && hungerLeft(p) >= 6) {
            for (int k = 0; k < 64 && hungerLeft(p) > 0; k++) if (!eatBest(p)) break;   // (eats till the whole bar is full - every layer of it)
        }
        if (live(p, Ability.AUTO_BOOST) > 0) com.xenowarriors.statboost.BoostBag.autoUse(p);
        if (live(p, Ability.AUTO_DRIVE) > 0 && p.level().getGameTime() >= p.getPersistentData().getLong("xw_auto_drive_cd") && com.xenowarriors.compat.kk.KkPotions.driveLow(p)
                && com.xenowarriors.compat.kk.KkPotions.use(p, "DRIVE")) p.getPersistentData().putLong("xw_auto_drive_cd", p.level().getGameTime() + 100);
        if (live(p, Ability.AUTO_FOX_HEAL) > 0) autoFoxHeal(p);
        if (live(p, Ability.AUTO_KARMA) > 0 && !p.isCreative() && p.level().getGameTime() >= p.getPersistentData().getLong("xw_auto_karma_cd")) {
            float max = p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.karmaMax).orElse(com.xenowarriors.karma.Karma.MAX);
            if (com.xenowarriors.karma.Karma.get(p) < max * 0.25F) drinkKarma(p);
        }
    }

    /** (Tests) Fox Heals Auto Fox Heal set off. */
    public static int autoFoxHeals;

    /**
     * Auto Fox Heal: Fox Heal, as if used, when it's ready and someone needs it - a teammate down (a player or a bot)
     * within its 8 blocks, or you or a teammate there under half health. Its own cooldown and Karma (SkillManager.useFree,
     * shared with its slot if it's in one), and it levels up as usual.
     */
    static void autoFoxHeal(ServerPlayer p) {
        com.xenowarriors.skill.Skill s = foxHeal(p);
        if (s == null || p.isSpectator() || com.xenowarriors.skill.SkillManager.freeCooldownLeft(p, s) > 0) return;
        int cost = com.xenowarriors.skill.SkillLevels.costFor(p, s.getId(), s.getKarmaCost(p));
        if (!p.isCreative() && !com.xenowarriors.karma.Karma.has(p, cost)) return;
        boolean need = p.getHealth() < p.getMaxHealth() * 0.5F;
        if (!need) for (ServerPlayer o : p.serverLevel().players())
            if (o != p && o.distanceToSqr(p) <= 8 * 8 && com.xenowarriors.combat.Allies.isAlly(p, o)
                    && (com.xenowarriors.party.Duels.isDowned(o) || o.getHealth() < o.getMaxHealth() * 0.5F)) { need = true; break; }
        if (!need) for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8),
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= 8 * 8 && com.xenowarriors.skill.SkillTargeting.isFriend(p, e)))
            if (e instanceof PartyBotEntity b && b.downed() || e.getHealth() < e.getMaxHealth() * 0.5F) { need = true; break; }
        if (!need) return;
        if (com.xenowarriors.skill.SkillManager.useFree(p, s, 1F)) autoFoxHeals++;
    }

    /** (Tests) Karma Potions drunk by Auto Karma Potion. */
    public static int karmaPotions;

    private static void drinkKarma(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!(s.getItem() instanceof com.xenowarriors.item.KarmaPotionItem)) continue;
            com.xenowarriors.karma.Karma.add(p, com.xenowarriors.item.KarmaPotionItem.RESTORE);
            s.shrink(1);                                                        // (no bottle left over)
            p.getPersistentData().putLong("xw_auto_karma_cd", p.level().getGameTime() + 60);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.3F);
            p.displayClientMessage(Component.literal("Auto Karma Potion: drank a Karma Potion (+" + Math.round(com.xenowarriors.item.KarmaPotionItem.RESTORE) + " Karma)").withStyle(ChatFormatting.AQUA), true);
            karmaPotions++;
            return;
        }
        if (com.xenowarriors.compat.kk.KkPotions.use(p, "MP")) {                    // no Karma Potion: Kingdom Keys' Ethers (MP is Karma)
            p.getPersistentData().putLong("xw_auto_karma_cd", p.level().getGameTime() + 60);
            karmaPotions++;
        }
    }

    /** (Tests) milk drunk by Auto Potion. */
    public static int milks;

    /** The debuffs milk would cure (poison, slowness, weakness, wither...) - not your buffs or forms. */
    static List<MobEffectInstance> curableDebuffs(ServerPlayer p) {
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        List<MobEffectInstance> l = new java.util.ArrayList<>();
        for (MobEffectInstance m : p.getActiveEffects())
            if (m.getEffect().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL && m.isCurativeItem(milk)) l.add(m);
        return l;
    }

    /** Auto Potion: poisoned or debuffed and carrying milk - drinks it (the debuffs go; your buffs and forms stay). */
    static boolean drinkMilk(ServerPlayer p) {
        List<MobEffectInstance> bad = curableDebuffs(p);
        if (bad.isEmpty() || p.isUsingItem()) return false;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(Items.MILK_BUCKET)) continue;
            for (MobEffectInstance m : bad) p.removeEffect(m.getEffect());
            if (!p.isCreative()) {
                s.shrink(1);
                if (s.isEmpty()) inv.setItem(i, new ItemStack(Items.BUCKET)); else com.xenowarriors.item.MilkStacks.giveBucket(p);
            }
            p.getPersistentData().putLong("xw_auto_milk_cd", p.level().getGameTime() + 60);
            p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 1F);
            p.displayClientMessage(Component.literal("Auto Potion: drank milk - debuffs gone").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            milks++;
            return true;
        }
        return false;
    }

    /** (Tests) Auto Potion's milk, now. */
    public static boolean drinkMilkForTest(ServerPlayer p) { return drinkMilk(p); }

    private static boolean healing(ItemStack s) {
        if (!s.is(Items.POTION)) return false;
        for (MobEffectInstance m : PotionUtils.getMobEffects(s))
            if (m.getEffect() == MobEffects.HEAL || m.getEffect() == MobEffects.REGENERATION) return true;
        return false;
    }

    private static void drinkPotion(ServerPlayer p) {
        var inv = p.getInventory();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize() && !any; i++) any = healing(inv.getItem(i));
        if (!any && com.xenowarriors.compat.kk.KkPotions.use(p, "HP")) {       // no healing potion: Kingdom Keys' Potions / Elixirs
            p.getPersistentData().putLong("xw_auto_potion_cd", p.level().getGameTime() + 200);
            potions++;
            return;
        }
        if (!any) {                                                            // no healing potion: a Senzu Bean, then a Healingstone
            String what = com.xenowarriors.compat.HealingStone.senzu(p) ? "ate a Senzu Bean" : com.xenowarriors.compat.HealingStone.autoUse(p) ? "used a Healingstone" : null;
            if (what != null) {
                p.getPersistentData().putLong("xw_auto_potion_cd", p.level().getGameTime() + 100);
                p.displayClientMessage(Component.literal("Auto Potion: " + what).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                potions++;
            }
            return;
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!healing(s)) continue;
            for (MobEffectInstance m : PotionUtils.getMobEffects(s)) {
                if (m.getEffect().isInstantenous()) m.getEffect().applyInstantenousEffect(p, p, p, m.getAmplifier(), 1.0);
                else p.addEffect(new MobEffectInstance(m));
            }
            s.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!inv.add(bottle)) p.drop(bottle, false);
            p.getPersistentData().putLong("xw_auto_potion_cd", p.level().getGameTime() + 200);
            p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 1F);
            p.displayClientMessage(Component.literal("Auto Potion: drank a healing potion").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            potions++;
            return;
        }
    }

    private static boolean badFood(ItemStack s) {
        return s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO) || s.is(Items.PUFFERFISH) || s.is(Items.CHICKEN)
                || s.is(Items.SUSPICIOUS_STEW) || s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE) || s.is(Items.CHORUS_FRUIT);
    }

    /** Food points to go till the whole hunger bar is full (every layer of a big stomach). */
    static int hungerLeft(ServerPlayer p) {
        int max = com.xenowarriors.character.BigHunger.max(p);
        return max > 20 ? max - com.xenowarriors.character.BigHunger.total(p) : 20 - p.getFoodData().getFoodLevel();
    }

    /** Eats one: the biggest meal that fits what's left to fill (a little over is fine), else the smallest there is. */
    private static boolean eatBest(ServerPlayer p) {
        var inv = p.getInventory();
        int need = hungerLeft(p);
        int best = -1, bestFood = 0, small = -1, smallFood = Integer.MAX_VALUE;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            var food = s.getItem().getFoodProperties(s, p);
            if (food == null || badFood(s) || food.getNutrition() <= 0) continue;
            if (food.getNutrition() < smallFood) { small = i; smallFood = food.getNutrition(); }
            if (food.getNutrition() <= bestFood || food.getNutrition() > need + 2) continue;   // (no big meal on a small hunger...)
            best = i; bestFood = food.getNutrition();
        }
        if (best < 0) best = small;                                               // (...unless that's all there is: full is full)
        if (best < 0) return false;
        ItemStack s = inv.getItem(best);
        var fp = s.getItem().getFoodProperties(s, p);
        ItemStack one = s.split(1);
        ItemStack meal = one.copy();
        ItemStack left = one.finishUsingItem(p.level(), p);       // (eats it: food, effects, a bowl back for stews)
        left = net.minecraftforge.event.ForgeEventFactory.onItemUseFinish(p, meal, 0, left);   // (as eating finishes: a big stomach takes it, DragonMineZ's foods do their thing - a senzu restores everything)
        if (!left.isEmpty() && left != one && !inv.add(left)) p.drop(left, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.7F, 1F);
        eaten++;
        return true;
    }

    public static int eatenForTest() { return eaten; }

    /** (Tests) */
    public static int bought, bubbles, blocked, steadied, winds, potions, eaten;

    // ------------------------------------------------------------------ bots spend their own APL

    /**
     * What a bot buys first: the ones that keep it (and you) in the fight, then the orb ones, then the rest. Auto Eat,
     * Auto Potion, Auto Boost and Auto Karma Potion come last - a bot already eats, drinks and uses boosts by itself.
     */
    public static final Ability[] BOT_ORDER = {Ability.SECOND_WIND, Ability.STEADY_FEET, Ability.REVIVE_RANGE, Ability.QUICK_REVIVER, Ability.REVIVE_BUBBLE,
            Ability.ORB_LUCK, Ability.CRAWL, Ability.POD_RECALL, Ability.ORB_MAGNET, Ability.KARMA_ORBS,
            Ability.AUTO_POTION, Ability.AUTO_EAT, Ability.AUTO_BOOST, Ability.AUTO_KARMA, Ability.AUTO_RELOAD};

    /** APL that character has to spend (its level, less what's been spent on it). */
    public static int availableFor(ServerPlayer owner, String charKey) {
        int earned = testEarned >= 0 ? testEarned : Math.max(0, com.xenowarriors.bot.PartyBots.levelFor(owner, charKey) - 1);
        CompoundTag d = data(owner, charKey, false);
        int s = 0;
        for (Ability a : Ability.values()) s += a.spentTo(Math.min(a.max(), d.getInt(a.id)));
        return Math.max(0, earned - s);
    }

    /**
     * A bot spends its character's unspent APL on its own: one rank at a time, round after round down {@link #BOT_ORDER}
     * (so it spreads them over the useful ones before topping any one off) - with enough APL it ends up with every
     * ability at its top rank. Not while you're playing that character yourself (those are yours to pick). Returns
     * what it bought.
     */
    public static List<String> botSpend(PartyBotEntity b) {
        List<String> got = new ArrayList<>();
        ServerPlayer o = b.owner();
        if (o == null || b.charKey() == null || b.charKey().equals(key(o))) return got;
        int left = availableFor(o, b.charKey());
        boolean any = true;
        while (any && left > 0) {
            any = false;
            for (Ability a : BOT_ORDER) {
                CompoundTag d = data(o, b.charKey(), false);
                int r = Math.min(a.max(), d.getInt(a.id));
                if (r >= a.max() || a.costs[r] > left) continue;
                data(o, b.charKey(), true).putInt(a.id, r + 1);
                left -= a.costs[r];
                got.add(a.title + " " + (r + 1));
                botBought++;
                any = true;
            }
        }
        if (!got.isEmpty()) com.xenowarriors.compat.DmzNews.bot(o, b, "Abilities", Component.empty().append(b.character().getDisplayName())
                .append(" spent its APL: " + String.join(", ", got)).withStyle(ChatFormatting.AQUA));
        return got;
    }

    /** (Tests) the APL a character has earned, in place of its level (-1: its level). */
    public static int testEarned = -1;
    /** (Tests) a rank for one of the owner's characters. */
    public static void setForTest(Player owner, String charKey, Ability a, int rank) { data(owner, charKey, true).putInt(a.id, rank); }

    /** (Tests) ranks bots bought; Second Winds, crawls and pod recalls they used. */
    public static int botBought, botWinds, botCrawled, botRecalls;

    @SubscribeEvent
    public static void onBotTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof PartyBotEntity b) || b.level().isClientSide || b.tickCount % 200 != 37 || b.journey()) return;
        botSpend(b);
    }

    private static final String BOT_WIND = "xw_second_wind_at";

    /** Second Wind (a bot's): 5 seconds down, it gets up by itself if it's off cooldown. Returns true if it did. */
    public static boolean botSecondWind(PartyBotEntity b, int downedTicks) {
        if (downedTicks < 100) return false;
        int r = rankOf(b, Ability.SECOND_WIND);
        if (r <= 0) return false;
        long cd = new long[]{10, 7, 5}[r - 1] * 60 * 20, now = b.level().getGameTime();
        long last = b.getPersistentData().getLong(BOT_WIND);
        if (last != 0 && now - last < cd && now >= last) return false;
        b.getPersistentData().putLong(BOT_WIND, now);
        b.getUpBySelf(b.getMaxHealth() * new float[]{0.25F, 0.4F, 0.6F}[r - 1]);
        b.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, false, true));
        if (b.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, b.getX(), b.getY() + 0.5, b.getZ(), 30, 0.5, 0.3, 0.5, 0.08);
        b.level().playSound(null, b.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.4F);
        botWinds++;
        return true;
    }

    /**
     * Crawl (a bot's): down, it crawls along the ground toward you (or whoever's nearest of the party) so you can
     * revive it - at a quarter / 40% of walking speed. Never off an edge or into a drop.
     */
    public static void botCrawl(PartyBotEntity b) {
        int r = rankOf(b, Ability.CRAWL);
        ServerPlayer o = b.owner();
        if (r <= 0 || o == null || o.level() != b.level() || !b.onGround() || b.isInWater()) return;
        double d = o.distanceTo(b);
        if (d < 2.0 || d > 32) return;
        net.minecraft.world.phys.Vec3 dir = o.position().subtract(b.position()).multiply(1, 0, 1).normalize();
        double speed = 0.215 * (r >= 2 ? 0.4 : 0.25);
        net.minecraft.core.BlockPos ahead = net.minecraft.core.BlockPos.containing(b.getX() + dir.x * 0.8, b.getY() - 0.5, b.getZ() + dir.z * 0.8);
        if (b.level().getBlockState(ahead).getCollisionShape(b.level(), ahead).isEmpty()
                && b.level().getBlockState(ahead.below()).getCollisionShape(b.level(), ahead.below()).isEmpty()) return;   // (a drop ahead: stays put)
        b.setDeltaMovement(dir.x * speed, b.getDeltaMovement().y, dir.z * speed);
        b.setYRot((float) (Math.atan2(dir.z, dir.x) * 180 / Math.PI) - 90F); b.yBodyRot = b.getYRot();
        botCrawled++;
    }
}
