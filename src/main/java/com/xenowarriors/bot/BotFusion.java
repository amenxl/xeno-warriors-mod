package com.xenowarriors.bot;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.compat.DmzFusion;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.RequestPopupPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Bots fusing in a hard fight (the user, Dec 2026; with DragonMineZ). When a challenging battle is on - a boss or
 * something far stronger than your bots, a crowd of enemies on the party, or someone on your side badly hurt - your
 * bot teammates that can fuse do:
 * <ul>
 *   <li>(Potara earrings: a pair is enough for two; single ones, one each)</li>
 *   <li>one that can fuse with you (DmzFusion: Potara earrings in its bag or the Fusion Dance, bond 30+) asks you on a
 *       card - Fuse and you're fused (as with its menu's Fuse button);</li>
 *   <li>otherwise two of them that are near each other fuse with each other: both know the Fusion Dance, or they have
 *       a Potara earring each - one with a spare gives the other one first. The fused bot is the first of them, much
 *       stronger (Potara: twice the health and strength, the Dance: x1.6), with the fusion's name; the other is put
 *       away (kept in your save) and steps back out when it ends - after DragonMineZ's fusion time, if the fused bot
 *       goes down, or when you leave;</li>
 *   <li>and any time, a bot with a spare earring gives one to a teammate that has none (so they can fuse).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotFusion {
    private BotFusion() {}

    /** Where the fused bot's partner waits (in its owner's saved data) - a crash or logout never loses it. */
    static final String STASH = "xw_botfused";
    /** Between asking you to fuse, and between bot fusions (ticks). */
    public static final long ASK_GAP = 20 * 120, FUSE_GAP = 20 * 60;
    /** How close two bots must be to fuse with each other. */
    public static final double FUSE_RANGE = 12;
    private static final UUID HP = UUID.fromString("7b1e2c40-3d5a-4f6b-8c7d-1e2f3a4b5c61"), ATK = UUID.fromString("7b1e2c40-3d5a-4f6b-8c7d-1e2f3a4b5c62"),
            ARM = UUID.fromString("7b1e2c40-3d5a-4f6b-8c7d-1e2f3a4b5c63");

    /** A fused bot: who's inside it and till when. */
    record Fused(UUID owner, String partner, String type, String name, long until) {}
    private static final Map<UUID, Fused> FUSED = new HashMap<>();
    private static final Map<UUID, Long> NEXT_ASK = new HashMap<>(), NEXT_FUSE = new HashMap<>();
    /** (Tests) asks sent, bot fusions, earrings given, fusions over. */
    public static int asked, fusions, given, ended;

    public static boolean fused(PartyBotEntity b) { return FUSED.containsKey(b.getUUID()); }

    // ---------------------------------------------------------------- a hard fight?

    /** A challenging battle for this player's party right now. */
    public static boolean challenging(ServerPlayer o) {
        List<PartyBotEntity> bots = PartyBots.bots(o);
        float strongest = o.getMaxHealth();
        for (PartyBotEntity b : bots) strongest = Math.max(strongest, b.getMaxHealth());
        Set<LivingEntity> foes = new HashSet<>();
        boolean hurt = false;
        for (LivingEntity side : side(o, bots)) {
            if (side.getHealth() < side.getMaxHealth() * 0.35F && side.getLastHurtByMob() != null && side.tickCount - side.getLastHurtByMobTimestamp() < 200) hurt = true;
            if (side instanceof Mob m && m.getTarget() != null && m.getTarget().isAlive()) foes.add(m.getTarget());
        }
        for (Mob m : o.serverLevel().getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(24), m -> m.isAlive() && m instanceof Enemy && m.getTarget() != null)) {
            LivingEntity t = m.getTarget();
            if (t == o || t instanceof PartyBotEntity pb && o.getUUID().equals(pb.ownerId())) foes.add(m);
        }
        if (foes.isEmpty()) return false;
        if (hurt || foes.size() >= 5) return true;
        for (LivingEntity f : foes) if (boss(f) || f.getMaxHealth() >= strongest * 3F) return true;
        return false;
    }

    private static List<LivingEntity> side(ServerPlayer o, List<PartyBotEntity> bots) {
        List<LivingEntity> l = new ArrayList<>(bots);
        l.add(o);
        return l;
    }

    static boolean boss(LivingEntity e) {
        return e instanceof net.minecraft.world.entity.boss.wither.WitherBoss || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || e.getTags().contains("xw_story_boss") || e.getMaxHealth() >= 300F;
    }

    /** Free to fuse: on the team, up, not in a spar, not a story / Journey copy, not fused already. */
    static boolean free(PartyBotEntity b) {
        return b.isAlive() && !b.downed() && !b.sparring() && !b.journey() && !b.storyAlly() && !b.possessed() && !fused(b)
                && !b.getTags().contains(com.xenowarriors.story.StoryRun.BOT_TAG) && !b.getTags().contains(com.xenowarriors.story.StoryRun.NPC_TAG);
    }

    // ---------------------------------------------------------------- every two seconds

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer o) || o instanceof FakePlayer || o.tickCount % 40 != 7) return;
        long now = o.level().getGameTime();
        endDue(o, now);
        if (!DmzFusion.available()) return;
        List<PartyBotEntity> bots = new ArrayList<>();
        for (PartyBotEntity b : PartyBots.bots(o)) if (free(b)) bots.add(b);
        if (bots.isEmpty()) return;
        shareEarrings(o, bots);
        if (!challenging(o)) return;
        // with you: a bot that can, asks
        if (!DmzFusion.fused(o) && now >= NEXT_ASK.getOrDefault(o.getUUID(), 0L)) {
            for (PartyBotEntity b : bots) {
                if (DmzFusion.whyNot(o, b) != null) continue;
                ask(o, b);
                NEXT_ASK.put(o.getUUID(), now + ASK_GAP);
                return;
            }
        }
        // with each other
        if (now < NEXT_FUSE.getOrDefault(o.getUUID(), 0L) || bots.size() < 2) return;
        for (int i = 0; i < bots.size(); i++) for (int j = i + 1; j < bots.size(); j++) {
            PartyBotEntity a = bots.get(i), b = bots.get(j);
            if (a.distanceTo(b) > FUSE_RANGE) continue;
            if (com.xenowarriors.party.Bonds.level(o, a) < DmzFusion.NEED_BOND || com.xenowarriors.party.Bonds.level(o, b) < DmzFusion.NEED_BOND) continue;
            String type = DmzFusion.knowsDance(a) && DmzFusion.knowsDance(b) ? DmzFusion.DANCE
                    : DmzFusion.earrings(a) + DmzFusion.earrings(b) >= 2 ? DmzFusion.POTARA : null;
            if (type == null) continue;
            fuse(o, a, b, type);
            NEXT_FUSE.put(o.getUUID(), now + FUSE_GAP);
            return;
        }
    }

    // ---------------------------------------------------------------- asking you

    static void ask(ServerPlayer o, PartyBotEntity b) {
        asked++;
        String name = b.character().getDisplayName().getString();
        String yes = "/xenobotfuse yes " + b.getId(), no = "/xenobotfuse no " + b.getId();
        ModNetwork.sendToPlayer(new RequestPopupPacket(name + " wants to fuse with you!", "This fight's tough - " + (DmzFusion.POTARA.equals(DmzFusion.kind(b)) ? "they've got Potara earrings" : "they know the Fusion Dance") + ". Fuse?",
                yes, no, 20 * 12, 0xFFFFD23A), o);                                // (straight to you: a fight doesn't call this one off)
        o.displayClientMessage(Component.literal(name + " wants to fuse with you!").withStyle(ChatFormatting.GOLD), true);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("xenobotfuse")
                .then(Commands.literal("yes").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), true))))
                .then(Commands.literal("no").then(Commands.argument("bot", IntegerArgumentType.integer()).executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), false)))));
    }

    private static int answer(ServerPlayer p, int id, boolean yes) {
        RequestPopupPacket.dismiss(p, "/xenobotfuse yes " + id);
        if (!yes || !(p.level().getEntity(id) instanceof PartyBotEntity b) || !p.getUUID().equals(b.ownerId()) || !free(b)) return 0;
        return DmzFusion.fuse(p, b) ? 1 : 0;
    }

    // ---------------------------------------------------------------- earrings

    /** A bot with a spare Potara earring gives one to a teammate that has none. */
    static void shareEarrings(ServerPlayer o, List<PartyBotEntity> bots) {
        for (PartyBotEntity from : bots) {
            if (DmzFusion.earrings(from) < 2) continue;
            for (PartyBotEntity to : bots) {
                if (to == from || DmzFusion.earrings(to) > 0 || to.distanceTo(from) > 16) continue;
                if (give(o, from, to)) return;
            }
        }
    }

    static boolean give(ServerPlayer o, PartyBotEntity from, PartyBotEntity to) {
        ItemStack ear = DmzFusion.takeEarring(from, false);                     // (a single one: a pair can't be split)
        if (ear.isEmpty()) return false;
        ItemStack left = to.inventory.addItem(ear);
        if (!left.isEmpty()) { from.inventory.addItem(left); return false; }  // (no room: it keeps it)
        given++;
        from.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        o.displayClientMessage(Component.literal(from.character().getDisplayName().getString() + " gave " + to.character().getDisplayName().getString() + " a Potara earring - now they can fuse.").withStyle(ChatFormatting.YELLOW), false);
        return true;
    }

    // ---------------------------------------------------------------- two bots fused

    static String fusionName(PartyBotEntity a, PartyBotEntity b) {
        String look = com.xenowarriors.compat.FusionLooks.lookFor(a.character().getId(), b.character().getId());
        if (look != null && com.xenowarriors.compat.FusionLooks.NAMES.containsKey(look)) return com.xenowarriors.compat.FusionLooks.NAMES.get(look);
        String x = a.character().getDisplayName().getString(), y = b.character().getDisplayName().getString();
        String head = x.substring(0, Math.max(1, (x.length() + 1) / 2)), tail = y.substring(y.length() / 2);
        return head + tail.toLowerCase(Locale.ROOT);
    }

    static void fuse(ServerPlayer o, PartyBotEntity a, PartyBotEntity b, String type) {
        if (DmzFusion.POTARA.equals(type)) {
            // (DragonMineZ's rule: Potara earrings are used up) - a pair does for both; else one each (the one with two gives one first)
            if (!DmzFusion.takeEarring(a, true).isEmpty() || !DmzFusion.takeEarring(b, true).isEmpty()) { /* a pair */ }
            else {
                if (DmzFusion.earrings(a) == 0 && !give(o, b, a)) return;
                if (DmzFusion.earrings(b) == 0 && !give(o, a, b)) return;
                if (DmzFusion.takeEarring(a, false).isEmpty() | DmzFusion.takeEarring(b, false).isEmpty()) return;
            }
        }
        String name = fusionName(a, b);
        ServerLevel l = o.serverLevel();
        l.sendParticles(ParticleTypes.FLASH, (a.getX() + b.getX()) / 2, a.getY() + 1, (a.getZ() + b.getZ()) / 2, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.END_ROD, (a.getX() + b.getX()) / 2, a.getY() + 1, (a.getZ() + b.getZ()) / 2, 40, .6, .8, .6, .08);
        l.playSound(null, a.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 1F, 1.2F);
        String partner = b.charKey();
        PartyBots.stashOne(o, b, STASH);                                              // (the partner waits in your save till it ends)
        boolean potara = DmzFusion.POTARA.equals(type);
        double boost = potara ? 1.0 : 0.6;
        mod(a.getAttribute(Attributes.MAX_HEALTH), HP, boost);
        mod(a.getAttribute(Attributes.ATTACK_DAMAGE), ATK, boost);
        mod(a.getAttribute(Attributes.ARMOR), ARM, 0.5);
        a.setHealth(a.getMaxHealth());
        a.setCustomName(Component.literal(name).withStyle(ChatFormatting.GOLD));
        a.setCustomNameVisible(true);
        a.setGlowingTag(true);
        long until = o.level().getGameTime() + DmzFusion.durationTicks();
        FUSED.put(a.getUUID(), new Fused(o.getUUID(), partner, type, name, until));
        fusions++;
        o.sendSystemMessage(Component.literal(a.character().getDisplayName().getString() + " and " + com.xenowarriors.character.PlayerCharacter.typeOfKey(partner).getDisplayName().getString()
                + (potara ? " put on the Potara earrings" : " do the Fusion Dance") + " - they're " + name + " (" + DmzFusion.durationTicks() / 20 + " s)!").withStyle(ChatFormatting.GOLD));
    }

    private static void mod(AttributeInstance at, UUID id, double amount) {
        if (at == null) return;
        at.removeModifier(id);
        at.addTransientModifier(new AttributeModifier(id, "Fusion", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    /** The fusion's over: the fused bot back to itself, its partner steps out beside it. */
    static void unfuse(ServerPlayer o, PartyBotEntity a, String why) {
        Fused f = FUSED.remove(a.getUUID());
        if (f == null) return;
        for (var at : new AttributeInstance[]{a.getAttribute(Attributes.MAX_HEALTH), a.getAttribute(Attributes.ATTACK_DAMAGE), a.getAttribute(Attributes.ARMOR)})
            if (at != null) { at.removeModifier(HP); at.removeModifier(ATK); at.removeModifier(ARM); }
        if (a.getHealth() > a.getMaxHealth()) a.setHealth(a.getMaxHealth());
        a.setCustomName(null);
        a.setCustomNameVisible(false);
        a.setGlowingTag(false);
        ended++;
        if (o != null) {
            PartyBots.unstash(o, STASH, null);
            if (a.isAlive() && a.level() == o.level()) for (PartyBotEntity b : PartyBots.bots(o))
                if (b != a && b.charKey().equals(f.partner())) b.teleportTo(a.getX() + 1, a.getY(), a.getZ());
            o.displayClientMessage(Component.literal(f.name() + " splits back into two" + (why == null ? "." : " - " + why + ".")).withStyle(ChatFormatting.GRAY), false);
            if (a.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.END_ROD, a.getX(), a.getY() + 1, a.getZ(), 25, .5, .7, .5, .06);
        }
    }

    /** Fusions run out; a fused bot gone or down splits. */
    static void endDue(ServerPlayer o, long now) {
        if (FUSED.isEmpty()) return;
        for (Map.Entry<UUID, Fused> en : new ArrayList<>(FUSED.entrySet())) {
            if (!en.getValue().owner().equals(o.getUUID())) continue;
            PartyBotEntity ent = findBot(o, en.getKey());
            if (ent == null) { FUSED.remove(en.getKey()); PartyBots.unstash(o, STASH, null); ended++; continue; }   // (it's gone: its partner's back anyway)
            if (ent.downed()) unfuse(o, ent, "it went down");
            else if (now >= en.getValue().until()) unfuse(o, ent, "the fusion ran out");
        }
    }

    private static PartyBotEntity findBot(ServerPlayer o, UUID id) {
        for (PartyBotEntity b : PartyBots.bots(o)) if (b.getUUID().equals(id)) return b;
        return null;
    }

    /** Leaving: every fusion of yours ends first (its partner's saved with the rest of your team). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer o) || o instanceof FakePlayer) return;
        for (PartyBotEntity b : new ArrayList<>(PartyBots.bots(o))) if (fused(b)) unfuse(o, b, null);
        NEXT_ASK.remove(o.getUUID()); NEXT_FUSE.remove(o.getUUID());
    }

    /** Back after a crash mid-fusion: the partner steps out. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer o && !(o instanceof FakePlayer))
            com.xenowarriors.skill.ServerScheduler.later(60, () -> { if (!o.hasDisconnected()) PartyBots.unstash(o, STASH, null); });
    }

    /** (Tests) fuse these two now / end it. */
    public static void fuseForTest(ServerPlayer o, PartyBotEntity a, PartyBotEntity b, String type) { fuse(o, a, b, type); }
    public static void unfuseForTest(ServerPlayer o, PartyBotEntity a) { unfuse(o, a, "test"); }
}
