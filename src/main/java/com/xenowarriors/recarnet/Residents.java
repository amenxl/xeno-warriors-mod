package com.xenowarriors.recarnet;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.bot.BotEntities;
import com.xenowarriors.bot.PartyBotEntity;
import com.xenowarriors.bot.PartyBots;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.npc.HumanNpcEntity;
import com.xenowarriors.npc.ModNpcs;
import com.xenowarriors.story.BonusSends;
import com.xenowarriors.story.StoryRun;
import com.xenowarriors.story.StorySides;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * The show's people at home in the Recarnet: Fox Girl behind her counter at Kitsune's Farm, Yuri at her laptop in her
 * HQ, the Sky Patrol in their hideout, the brothers at the Disco Dojo, the princesses and Queens in the palace, Gale at
 * his hotel's front desk. Talk to them for their side missions and their episode. Someone who's on a player's team (or
 * being played, or away on a bonus mission) isn't there. They come and go with whoever's close by, and are never saved.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Residents {
    private Residents() {}

    public static final String TAG = "xw_resident";
    /** How near a player has to be for them to be there, and how far before they're gone again. */
    private static final double NEAR = 48, FAR = 72;

    /** who: a character's id, or "npc:<look>" with {@code name}; season: only from that season on. */
    public record Resident(String who, String name, String place, int season, int x, int y, int z, float yaw, String... lines) {}

    private static final int FX = Recarnet.VILLAGE_X + 32, FZ = Recarnet.VILLAGE_Z, FY = Recarnet.VILLAGE_Y + 1;      // (the farm's corner)
    private static final int HX = AuroraLandmarks.YURI_X, HZ = AuroraLandmarks.YURI_Z, HY = Recarnet.BASE_Y - 24;     // (Yuri's HQ)
    private static final int GX = AuroraLandmarks.HOTEL_CX * AuroraCityFeature.CELL + 27, GZ = AuroraLandmarks.HOTEL_CZ * AuroraCityFeature.CELL + 27;
    private static final int SX = SpHideoutIsland.X, SY = SpHideoutIsland.TOP + 1, SZ = SpHideoutIsland.Z;

    public static final List<Resident> ALL = List.of(
            // Kitsune's Farm
            new Resident("fox_girl", null, "Kitsune's Farm", 1, FX + 11, FY, FZ + 12, 180F, "Welcome to Kitsune's Farm. If you break it, you bought it.", "Mikiko's on shift. He thinks I don't know when he sneaks out.", "Tomatoes are fresh. So are the pitchforks."),
            new Resident("mikiko", null, "Kitsune's Farm", 1, FX + 11, FY, FZ + 24, 180F, "Oh, hey! I'm working! ...Okay, I'm on break. Don't tell Fox Girl!", "Have you seen the fields? I cut all that grass myself!", "I'm getting stronger every day. Wanna spar later?"),
            new Resident("zane", null, "Kitsune's Farm", 3, FX + 51, FY, FZ + 18, 180F, "Behold! Zane the Magical Mage... is on barn duty.", "The cow looked at me funny. I think she knows magic.", "One day they'll write books about me. Today I'm shovelling."),
            new Resident("kaeru", null, "Kitsune's Farm", 2, FX + 21, FY, FZ + 16, 90F, "Four thousand nine hundred and... you made me lose count!", "Master says rest is training too. I'm very good at it. I think.", "I'm guarding the farm. The farm hasn't thanked me yet."),
            new Resident("chase", null, "Kitsune's Farm", 3, FX + 30, FY, FZ + 32, 180F, "...", "Mind the rows.", "It's quiet today. Good."),
            // Yuri's HQ
            new Resident("yuri", null, "Yuri's HQ", 2, HX - 8, HY, HZ, 90F, "You found the hatch. Congratulations. Don't touch anything.", "The VR console's on the other side. Try not to break my copy of my brother.", "I can see every camera in Aurora from here. You have sauce on your shirt."),
            new Resident("ultima", null, "Yuri's HQ", 2, HX + 9, HY, HZ, 90F, "I'm resting. My sister's orders.", "Fight the copy. It's at twenty percent. You'll live.", "You're stronger than last time. I scanned you."),
            // the Disco Dojo (Komatsu Norio's there already: skill.ffr.DiscoDojo)
            new Resident("garry", null, "The Disco Dojo", 1, Recarnet.VILLAGE_X - 50, FY, Recarnet.VILLAGE_Z + 17, 0F, "Yo! Green Garry in the building!", "Master Matsu says I've got rhythm. Stevie says I've got something else.", "You dance? No? You will."),
            new Resident("stevie", null, "The Disco Dojo", 1, Recarnet.VILLAGE_X - 42, FY, Recarnet.VILLAGE_Z + 17, 0F, "Purple Stevie! Say it back!", "I counted the floor tiles once. There's one of them.", "Garry's bars are all mine, yo. Ask anybody. Don't ask Garry."),
            // Gale's Hotel
            new Resident("npc:gale", "Gale Manchester Aurora", "Gale's Hotel", 2, GX, Recarnet.BASE_Y + 1, GZ + 9, 180F, "Hohohoho! Welcome to the Gale Empire! Wipe your feet.", "The elevator is perfectly safe. It hasn't left the building in weeks.", "I'm going to be President, you know. Do take a flyer."),
            // the Sky Patrol's hideout (the Royal Capital, after Season 2)
            new Resident("rhalix", null, "Sky Patrol Hideout", 2, SX, SY, SZ - 9, 0F, "Good, you're here. Something's always going on.", "Being King is mostly paperwork. I'd rather be on patrol.", "Rest while you can. I don't, but you should."),
            new Resident("sam", null, "Sky Patrol Hideout", 2, SX + 6, SY, SZ + 1, 90F, "I BOUGHT this place! Me! Sam Midori!", "Detective Sam is off duty. Unless there's a case. Is there a case?", "Let's beat some heads! Later. I'm eating."),
            new Resident("max", null, "Sky Patrol Hideout", 2, SX - 5, SY, SZ + 2, 270F, "(cough) ...Hey.", "Tech's working on something. If it beeps, duck.", "Take a seat. Not that one. That one's mine."),
            new Resident("technica", null, "Sky Patrol Hideout", 2, SX + 8, SY, SZ - 3, 90F, "Don't stand there! That's where it explodes!", "Mushroom pizza and a deadline. This is the life.", "I beat Sintrie at that game forty times in a row. He says it's rigged. It is."),
            new Resident("kyrie", null, "Sky Patrol Hideout", 2, SX - 3, SY, SZ + 6, 180F, "A Queen may visit her friends. Don't make it strange.", "Rhalix hasn't slept. Again. I'm going to throw him at a bed.", "You may speak normally to me. Please do."),
            // the palace's throne room
            new Resident("athrea", null, "The Royal Palace", 2, -5, 253, -14, 180F, "You walked in here wearing THAT?", "My mall's open till sunset. You need it.", "I'd make an excellent Queen. Ask anyone. Ask me."),
            new Resident("ranrea", null, "The Royal Palace", 2, 5, 253, -14, 180F, "...zz. Hm? Hola.", "Queen training is very hard. I've slept through all of it.", "Five more minutes. Then I'll be royal."),
            new Resident("sainea", null, "The Royal Palace", 2, -6, 254, -24, 0F, "Stand up straight. You're in a palace.", "Elegance is a weapon. Mine happens to open into a parasol.", "My daughter tells me you're useful. We'll see."),
            new Resident("koixea", null, "The Royal Palace", 2, 6, 254, -24, 0F, "Welcome, welcome! Have you eaten?", "Strength isn't loud, little one. It just doesn't move.", "Ranrea is asleep somewhere, isn't she."));

    /** Who's there now (their place in ALL -> the entity). */
    private static final Map<Integer, UUID> HERE = new HashMap<>();
    /** The next line each says. */
    private static final int[] SAID = new int[ALL.size()];
    /** (Tests) */
    public static int spawned, talks;

    // ------------------------------------------------------------------ coming and going

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || !Recarnet.is(l) || l.getGameTime() % 20 != 9) return;
        if (l.players().isEmpty() && HERE.isEmpty()) return;
        for (int i = 0; i < ALL.size(); i++) {
            Resident r = ALL.get(i);
            Entity en = HERE.containsKey(i) ? l.getEntity(HERE.get(i)) : null;
            double d = nearest(l, r);
            if (en == null || en.isRemoved()) {
                HERE.remove(i);
                if (d > NEAR || !l.isLoaded(new BlockPos(r.x, r.y, r.z)) || !free(l, r)) continue;
                Mob m = make(l, r);
                if (m != null) { HERE.put(i, m.getUUID()); spawned++; }
            } else if (d > FAR || !free(l, r)) {
                l.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, en.getX(), en.getY() + 1, en.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                en.discard();
                HERE.remove(i);
            } else look(l, en, r);
        }
    }

    private static double nearest(ServerLevel l, Resident r) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : l.players()) if (!(p instanceof FakePlayer)) best = Math.min(best, p.distanceToSqr(r.x + 0.5, r.y, r.z + 0.5));
        return Math.sqrt(best);
    }

    /** Their season's in, and nobody has them: not played, not on anyone's team, not sent on a bonus mission. */
    public static boolean free(ServerLevel l, Resident r) {
        if (!com.xenowarriors.character.Seasons.unlocked(l.getServer(), r.season)) return false;
        if (r.who.startsWith("npc:")) return true;
        CharacterType t = CharacterType.byId(r.who);
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            if (ModCapabilities.getType(p) == t || BonusSends.away(p, r.who)) return false;
            for (PartyBotEntity b : PartyBots.bots(p)) if (b.character() == t) return false;
        }
        return true;
    }

    /** They turn to whoever's close - and back to what they were doing after. */
    private static void look(ServerLevel l, Entity en, Resident r) {
        ServerPlayer p = null;
        for (ServerPlayer x : l.players()) if (x.distanceToSqr(en) < 36 && (p == null || x.distanceToSqr(en) < p.distanceToSqr(en))) p = x;
        float yaw = p == null ? r.yaw : (float) Math.toDegrees(Math.atan2(-(p.getX() - en.getX()), p.getZ() - en.getZ()));
        en.setYRot(yaw); en.setYHeadRot(yaw); en.setYBodyRot(yaw);
    }

    /** Standing room at (or right beside) their spot. */
    private static BlockPos spot(ServerLevel l, Resident r) {
        for (int rad = 0; rad <= 3; rad++) for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != rad) continue;
            for (int dy : new int[]{0, 1, -1, 2}) {
                BlockPos q = new BlockPos(r.x + dx, r.y + dy, r.z + dz);
                if (!l.isLoaded(q)) continue;
                if (l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()
                        && l.getFluidState(q).isEmpty() && l.getBlockState(q.below()).isFaceSturdy(l, q.below(), net.minecraft.core.Direction.UP)) return q;
            }
        }
        return null;
    }

    private static Mob make(ServerLevel l, Resident r) {
        BlockPos at = spot(l, r);
        if (at == null) return null;                                             // (their place isn't there - broken down, or not built yet)
        Mob m;
        if (r.who.startsWith("npc:")) {
            HumanNpcEntity h = ModNpcs.HUMAN.get().create(l);
            if (h == null) return null;
            h.setLook(r.who.substring(4));
            h.setCustomName(Component.literal(r.name));
            m = h;
        } else {
            PartyBotEntity b = BotEntities.BOT.get().create(l);
            if (b == null) return null;
            b.setCharacter(CharacterType.byId(r.who));
            m = b;
        }
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.yaw, 0F);
        m.setYHeadRot(r.yaw); m.setYBodyRot(r.yaw);
        m.setNoAi(true); m.setInvulnerable(true); m.setPersistenceRequired();
        m.addTag(TAG);
        m.addTag(StoryRun.NPC_TAG);                                              // (one of the story's people: nobody's bot, left alone by the rest of the mod)
        m.getPersistentData().putString("xw_story_char", r.who);
        l.addFreshEntity(m);
        return m;
    }

    /** Never kept: one read back from a save is from before - its place makes a new one. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && e.getEntity().getTags().contains(TAG)) e.setCanceled(true);
    }

    /** Monsters don't waste their time on them (they can't be hurt). */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && e.getNewTarget().getTags().contains(TAG)) e.setCanceled(true);
    }

    // ------------------------------------------------------------------ talking

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTalk(PlayerInteractEvent.EntityInteract e) {
        if (!e.getTarget().getTags().contains(TAG)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        for (int i = 0; i < ALL.size(); i++) if (e.getTarget().getUUID().equals(HERE.get(i))) { talk(p, i); return; }
    }

    private static void talk(ServerPlayer p, int i) {
        Resident r = ALL.get(i);
        talks++;
        String line = r.lines[SAID[i]++ % r.lines.length];
        if (r.who.startsWith("npc:")) { p.sendSystemMessage(Component.literal(r.name + ": ").withStyle(net.minecraft.ChatFormatting.GOLD).append(Component.literal("\"" + line + "\"").withStyle(net.minecraft.ChatFormatting.WHITE))); return; }
        StorySides.talkAtHome(p, r.who, line);
    }

    // ------------------------------------------------------------------ tests

    /** (Tests) this one, if they're there now. */
    public static Entity hereForTest(ServerLevel l, String who) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).who.equals(who) && HERE.containsKey(i)) return l.getEntity(HERE.get(i));
        return null;
    }
    public static void talkForTest(ServerPlayer p, String who) { for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).who.equals(who)) talk(p, i); }

    /** A new world / server: nobody's anywhere yet. */
    public static void serverReset() { HERE.clear(); }
}
