package com.xenowarriors.distortion;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterManager;
import com.xenowarriors.npc.HumanNpcEntity;
import com.xenowarriors.stats.Stat;
import com.xenowarriors.stats.Stats;
import com.xenowarriors.you.You;
import com.xenowarriors.you.YouSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.xenowarriors.ka.Element;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

/**
 * A Corrupted Soul possessing someone (its Possess skill): a person - any time, if they're weak enough (half health or
 * less, or no stronger than you) - or, from Character Level {@value Distortion#POSSESS_LEVEL}, a party member's bot you've
 * bonded with ({@value #BOND} or more). It slips into their body: you look like them (red eyes), their bot or the person
 * is gone into you until it ends, and you have their powers - their element (or a show character's own skills) - and
 * their stats on top of yours: a share of them at first (Possess's level: 25% rising to 100%), and from its Tier 2 both
 * together, multiplied (x{@value #MULTIPLY}). It ends when you use Possess again, die (in story mode: when the mission
 * fails instead), or stop being a Corrupted Soul. Out of a body, the person or the bot comes back beside you.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Possession {
    private Possession() {}

    public static final int BOND = 75;
    public static final float MULTIPLY = 1.5F;
    private static final String KEY = "xw_possession", STASH = "xw_poss_bot";
    /** (Tests) possessions started and ended. */
    public static int starts, ends;

    private static CompoundTag root(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }

    private static CompoundTag data(Player p) { return root(p).getCompound(KEY); }

    private static void putData(Player p, CompoundTag d) {
        CompoundTag r = root(p);
        if (d == null) r.remove(KEY); else r.put(KEY, d);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, r);
    }

    public static boolean active(Player p) { YouSlot s = You.slot(p); return s != null && !s.possessing.isEmpty(); }

    /** Why this one can't be possessed (null: it can). */
    public static String why(ServerPlayer p, LivingEntity t) {
        if (Distortion.kind(You.slot(p)) != Distortion.Kind.SOUL) return "Only a Corrupted Soul can possess someone";
        if (t == null || !t.isAlive()) return "Look at someone to possess them";
        if (t instanceof PartyBotEntity b) {
            if (!p.getUUID().equals(b.ownerId())) return "Only your own party members";
            if (b.downed() || b.journey()) return "Not now";
            if (!p.isCreative() && Stats.characterLevel(p) < Distortion.POSSESS_LEVEL) return "Possessing a party member unlocks at Character Level " + Distortion.POSSESS_LEVEL;
            if (!p.isCreative() && com.xenowarriors.party.Bonds.level(p, b.charKey()) < BOND) return "Your bond with them isn't strong enough (" + BOND + " needed)";
            if (Distortion.mikiko(b)) return "Mikiko carries every distortion - he can't be possessed";
            return null;
        }
        if (t instanceof HumanNpcEntity h) {
            if (com.xenowarriors.shop.Shopkeepers.is(h) || com.xenowarriors.shop.AuroraTraders.is(h) || com.xenowarriors.journey.JourneyGuide.is(h) || h.isInvulnerable()
                    || h.getTags().stream().anyMatch(tg -> tg.startsWith("xw_story")))
                return "Their mind is too guarded";
            boolean weak = h.getHealth() <= h.getMaxHealth() * 0.5F || com.xenowarriors.scaling.EnemyScaling.level(h) <= Stats.characterLevel(p);
            return weak || p.isCreative() ? null : "They're too strong - weaken them first";
        }
        return "You can possess people, and party members you're bonded with";
    }

    public static boolean start(ServerPlayer p, LivingEntity t) {
        YouSlot s = You.slot(p);
        if (s == null || why(p, t) != null) return false;
        letGo(p);
        CompoundTag d = new CompoundTag();
        int[] st = new int[Stat.values().length];
        String name;
        if (t instanceof PartyBotEntity b) {
            for (Stat x : Stat.values()) st[x.ordinal()] = PartyBots.statLevel(b, x);
            name = b.shownName();
            d.putString("kind", "bot");
            d.putString("key", b.charKey());
            if (b.ownCharacter() && b.you() != null) {
                YouSlot bs = b.you();
                s.possEl = Distortion.kind(bs) == null || Distortion.kind(bs) == Distortion.Kind.CASTER ? bs.element : null;
                s.possLook = "skin:" + bs.skin;
            } else {
                Element[] els = com.xenowarriors.compat.BulletInfuser.ofCharacter(b.character().getId());   // (a show character: its element, and its own skills - DistortionSkills)
                s.possEl = els.length > 0 ? els[0] : null;
                s.possLook = "char:" + b.character().getId();
            }
            s.possessing = "bot:" + b.charKey();
            PartyBots.stashOne(p, b, STASH);
        } else {
            HumanNpcEntity h = (HumanNpcEntity) t;
            int lv = Math.max(1, com.xenowarriors.scaling.EnemyScaling.level(h));
            java.util.Arrays.fill(st, lv);
            name = h.getName().getString();
            CompoundTag nbt = h.saveWithoutId(new CompoundTag());
            var id = ForgeRegistries.ENTITY_TYPES.getKey(h.getType());
            if (id == null) return false;
            nbt.putString("id", id.toString());
            d.putString("kind", "npc");
            d.put("npc", nbt);
            s.possEl = com.xenowarriors.ka.Elements.of(h);
            s.possLook = "npc:" + h.look();
            s.possessing = "npc:" + name;
            h.discard();
        }
        d.putIntArray("stats", st);
        d.putString("name", name);
        putData(p, d);
        starts++;
        ServerLevel l = p.serverLevel();
        l.sendParticles(new DustParticleOptions(new Vector3f(0.05F, 0.02F, 0.08F), 2F), t.getX(), t.getY() + 1, t.getZ(), 50, 0.4, 0.8, 0.4, 0);
        l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
        l.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2F, 0.6F);
        p.teleportTo(t.getX(), t.getY(), t.getZ());
        p.displayClientMessage(Component.literal("You possess " + name + " - their body, their power").withStyle(ChatFormatting.DARK_RED), true);
        refresh(p);
        return true;
    }

    /** Out of the body: the person or the bot comes back beside you. */
    public static void end(ServerPlayer p, String why) {
        YouSlot s = You.slot(p);
        CompoundTag d = data(p);
        if (s == null || s.possessing.isEmpty()) { if (!d.isEmpty()) putData(p, null); return; }
        s.possessing = ""; s.possEl = null; s.possLook = "";
        putData(p, null);
        ends++;
        release(p, d);
        p.level().playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1F, 1.2F);
        if (why != null) p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.GRAY), true);
        refresh(p);
    }

    /** Someone another of your Corrupted Souls was still in comes back first: they were lost for good when a second one possessed somebody. */
    private static void letGo(ServerPlayer p) {
        CompoundTag d = data(p);
        if (d.isEmpty()) return;
        p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(c -> {
            for (YouSlot o : c.youSlots) if (o != null && !o.possessing.isEmpty()) { o.possessing = ""; o.possEl = null; o.possLook = ""; }
        });
        putData(p, null);
        release(p, d);
    }

    /** The person or the bot, back beside them. */
    private static void release(ServerPlayer p, CompoundTag d) {
        if ("bot".equals(d.getString("kind"))) PartyBots.unstash(p, STASH, null);
        else if (d.contains("npc")) {
            ServerLevel l = p.serverLevel();
            EntityType.create(d.getCompound("npc"), l).ifPresent(e -> {
                e.moveTo(p.getX() + 1, p.getY(), p.getZ() + 1, p.getYRot(), 0);
                if (e instanceof LivingEntity le) le.setHealth(Math.max(1F, le.getHealth()));
                l.addFreshEntity(e);
                l.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
            });
        }
    }

    private static void refresh(ServerPlayer p) {
        Stats.reapply(p);
        CharacterManager.syncToTrackingAndSelf(p);
        com.xenowarriors.skill.SkillManager.syncLoadout(p);
        com.xenowarriors.toggle.Toggles.send(p);
    }

    /** Extra stat levels from the body it's in (0 when it isn't possessing anyone). */
    public static int bonus(Entity e, Stat stat) {
        if (!(e instanceof ServerPlayer p) || !active(p)) return 0;
        int[] st = data(p).getIntArray("stats");
        int theirs = stat.ordinal() < st.length ? st[stat.ordinal()] : 0, yours = Stats.level(p, stat);
        int a = Math.max(1, com.xenowarriors.skill.SkillLevels.abilityLevel(p, DistortionSkills.Possess.ID));
        if (a > 10) return Math.round((yours + theirs) * MULTIPLY) - yours;           // (its Tier 2 and up: both, multiplied)
        float share = 0.25F + 0.75F * (Math.min(a, 10) - 1) / 9F;
        return Math.round(theirs * share);
    }

    /** Who it's in (for messages), or "". */
    public static String inside(Player p) { return data(p).getString("name"); }

    /** Dying throws it out of the body - but not on a story mission (there, failing the mission does). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || !active(p) || com.xenowarriors.story.StoryRun.inRun(p)) return;
        end(p, "You died - your soul was torn out of their body");
    }

    /** Every 2 seconds: not a Corrupted Soul any more (switched character, levels reset...) - it ends. */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
        YouSlot s = You.slot(p);
        if (s != null && !s.possessing.isEmpty() && Distortion.kind(s) != Distortion.Kind.SOUL) end(p, null);
        else if (!data(p).isEmpty() && p.isAlive() && p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(c -> {
            for (YouSlot o : c.youSlots) if (o != null && !o.possessing.isEmpty()) return false;
            return true;
        }).orElse(false)) letGo(p);                                              // (the Soul that was in them was deleted or remade: they come back)
    }

    /** A story mission failed: out of the body. */
    public static void storyFailed(ServerPlayer p) { if (active(p)) end(p, "The mission failed - you're thrown out of their body"); }
}
