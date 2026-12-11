package com.xenowarriors.client.party;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.PartySyncPacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Client side of parties and battles: party members, the right-click menu, and knocked-out players. */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PartyClient {
    private static List<PartySyncPacket.Member> members = List.of();
    private static final Map<UUID, Long> KNOCKED = com.xenowarriors.client.ClientReset.track(new HashMap<>());     // player -> game time they get up
    private static CameraType cameraBefore;

    private PartyClient() {}

    public static void setMembers(List<PartySyncPacket.Member> list) {
        com.xenowarriors.client.PopupFeed.party(list);
        members = list;
    }

    private static int limit = 4;
    public static void setLimit(int n) { limit = Math.max(1, n); }
    /** How many can be in a party in this world (players and bots), as the server last said. */
    public static int limit() { return limit; }

    public static List<PartySyncPacket.Member> members() {
        return members;
    }

    public static boolean inMyParty(UUID id) {
        for (var m : members) if (m.id().equals(id)) return true;
        return false;
    }

    public static boolean amLeader() {
        Minecraft mc = Minecraft.getInstance();
        for (var m : members) if (mc.player != null && m.id().equals(mc.player.getUUID())) return m.leader();
        return false;
    }

    public static void setKnockedOut(UUID player, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (ticks <= 0 || mc.level == null) KNOCKED.remove(player);
        else KNOCKED.put(player, mc.level.getGameTime() + ticks);
    }

    /** Knocked out or downed - till the time the server said they'd be up (and a little): a lost "up again" can't leave you down for good. */
    public static boolean knockedOut(Player p) {
        Long until = KNOCKED.get(p.getUUID());
        if (until == null) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getGameTime() > until + 60) { KNOCKED.remove(p.getUUID()); return false; }
        return true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        members = List.of();
        KNOCKED.clear();
        com.xenowarriors.client.PopupFeed.reset();
    }

    /** Right-click another player (empty hand): the party / battle menu. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide || !(event.getTarget() instanceof Player target) || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!event.getItemStack().isEmpty() || event.getEntity().isShiftKeyDown()) return;
        Minecraft.getInstance().setScreen(new PlayerActionScreen(target.getUUID(), target.getName().getString()));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        KNOCKED.values().removeIf(t -> now > t + 40);
        // dazed: little stars circling the head of anyone knocked out
        for (Player p : com.xenowarriors.client.bot.BotAvatars.players(mc.level)) {
            if (!knockedOut(p) || p.tickCount % 3 != 0) continue;
            Vec3 head = headPos(p);
            double a = p.tickCount * 0.35;
            for (int i = 0; i < 3; i++) {
                double b = a + i * Math.PI * 2 / 3;
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, head.x + Math.cos(b) * 0.35, head.y + 0.35, head.z + Math.sin(b) * 0.35, 0, 0, 0);
            }
        }
        // down in water: they float up and stay at the top (bots do the same on the server)
        if (mc.player != null && knockedOut(mc.player) && mc.player.isInWater()) {
            var v = mc.player.getDeltaMovement();
            double h = mc.player.getFluidHeight(net.minecraft.tags.FluidTags.WATER);
            if (h > FLOAT_DEPTH) mc.player.setDeltaMovement(v.x * 0.8, Math.min(0.12, v.y + 0.05), v.z * 0.8);
            else mc.player.setDeltaMovement(v.x * 0.8, Math.max(v.y, -0.005) * 0.5, v.z * 0.8);
            floated++;
        }
        // third person while you're knocked out, so you can see yourself lying there
        boolean ko = mc.player != null && knockedOut(mc.player);
        if (ko && cameraBefore == null) {
            cameraBefore = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!ko && cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }

    /** Knocked out or downed: no walking, jumping or crouching. */
    @SubscribeEvent
    public static void onMoveInput(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
        if (!knockedOut(event.getEntity())) return;
        var in = event.getInput();
        in.jumping = false;
        in.shiftKeyDown = false;
        if (canCrawl()) { event.getEntity().setSprinting(false); return; }         // (Crawl, an APL ability: slowly along the ground)
        in.forwardImpulse = 0F;
        in.leftImpulse = 0F;
        in.up = in.down = in.left = in.right = false;
    }

    /** ...and no attacking, using items or picking blocks. */
    @SubscribeEvent
    public static void onInteractKey(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && knockedOut(mc.player)) {
            if (event.isAttack()) com.xenowarriors.client.AttackCheck.took("knocked out / downed");
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /** Lying on his back: the head ends up behind where he stood. */
    private static Vec3 headPos(Player p) {
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        return p.position().add(fwd.scale(-1.5)).add(0, 0.2, 0);
    }

    private static final Set<Integer> LAID = com.xenowarriors.client.ClientReset.trackAll(new HashSet<>());

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        if (!knockedOut(p)) return;
        // your own body seen from inside it (DragonMineZ's first-person body): the camera doesn't lie down with it
        if (p instanceof net.minecraft.client.player.AbstractClientPlayer cp && com.xenowarriors.client.FirstPersonHead.noWholeBody(cp)) return;
        PoseStack pose = event.getPoseStack();
        com.xenowarriors.client.PoseGuard.push(pose);
        LAID.add(p.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
        if (crawling(p)) {                                                      // crawling: face down, head first
            pose.translate(0, 0.25, 0);
            pose.mulPose(Axis.of(new org.joml.Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw))).rotationDegrees(-90F));
            return;
        }
        if (leaning(p)) { pose.translate(0, shortBlade(p.getMainHandItem()) ? -0.5 : -0.42, 0); return; }   // (a blade in hand: down on one knee, leaning on it)
        // fall back onto his back: rotate about his right-hand axis
        pose.translate(0, 0.15, 0);
        pose.mulPose(Axis.of(new org.joml.Vector3f(-Mth.cos(yaw), 0, -Mth.sin(yaw))).rotationDegrees(90F));
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (LAID.remove(event.getEntity().getId())) com.xenowarriors.client.PoseGuard.pop(event.getPoseStack());
    }

    /** Down in water: pushed up while deeper than this (the top of the water about their chest). */
    static final double FLOAT_DEPTH = 0.6;
    /** (Tests) ticks spent floating up. */
    public static int floated;
    /** (Tests) as if this player had the Crawl ability. */
    public static boolean testCrawl;

    /** You (the local player) have Crawl: you can move while down. */
    public static boolean canCrawl() {
        if (testCrawl) return true;
        var r = com.xenowarriors.network.AplPacket.CLIENT.ranks();
        int i = com.xenowarriors.apl.Apl.Ability.CRAWL.ordinal();
        return i < r.length && r[i] > 0;
    }

    /** Down and moving along: crawling, face down. */
    public static boolean crawling(Player p) { return knockedOut(p) && p.walkAnimation.speed() > 0.04F; }

    /** A short blade (a dagger, a knife): too short to lean on - kneel and drive it into the ground instead. */
    public static boolean shortBlade(net.minecraft.world.item.ItemStack it) {
        if (it.isEmpty()) return false;
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem());
        String id = key == null ? "" : key.getPath();
        for (String w : new String[]{"dagger", "knife", "kunai", "tanto", "dirk", "shiv", "stiletto", "sai", "shank", "kukri", "karambit"}) if (id.contains(w)) return true;
        try {                                                                   // (Epic Fight knows what kind of weapon it is)
            var cap = yesman.epicfight.world.capabilities.EpicFightCapabilities.getItemStackCapability(it);
            if (cap != null && cap.getWeaponCategory() == yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories.DAGGER) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    /** Which way to turn the held blade (degrees, in the hand), so it points into the ground, set by the pose each frame. */
    private static final Map<Integer, Float> BLADE = com.xenowarriors.client.ClientReset.track(new HashMap<>());
    /** (Tests) a blade turn to use instead (NaN: the worked-out one). */
    public static float testBladeSign = 1F;

    /** For the held-item layer: this entity's main-hand blade turn right now, or 0. */
    public static float bladeTurn(net.minecraft.world.entity.LivingEntity e) { Float f = BLADE.get(e.getId()); return f == null ? 0F : f; }

    /** Turns the main-hand blade so it points along {@code want} (radians: 0 straight ahead of the body, +pi/2 down, -pi/2 up) with the arm at {@code armX}. */
    private static void blade(Player p, float armX, float want) {
        // a held blade points out of the fist, "forward" of the arm; turning the arm by armX turns it as much
        float turn = want - armX;                                               // (the arm hanging, the blade points ahead: 0)
        BLADE.put(p.getId(), (float) -Math.toDegrees(turn) * testBladeSign);
    }

    /** Limp, arms flung out. */
    /** A blade in hand while knocked out: down on one knee, leaning on it - not lying flat, and never a fighting stance. */
    public static boolean leaning(Player p) {
        var it = p.getMainHandItem();
        if (it.isEmpty()) return false;
        if (it.getItem() instanceof net.minecraft.world.item.SwordItem || it.getItem() instanceof net.minecraft.world.item.AxeItem || it.getItem() instanceof net.minecraft.world.item.TridentItem) return true;
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem());
        String id = key == null ? "" : key.getPath();
        return id.contains("sword") || id.contains("blade") || id.contains("katana") || id.contains("saber") || id.contains("scythe") || id.contains("spear");
    }

    public static void applyPose(HumanoidModel<?> m, Player p, float age) {
        if (age == 0F || !knockedOut(p)) { BLADE.remove(p.getId()); return; }
        BLADE.remove(p.getId());
        boolean right = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        var main = right ? m.rightArm : m.leftArm;
        var off = right ? m.leftArm : m.rightArm;
        if (crawling(p)) {                                                      // face down, pulling along: arms reaching ahead in turn, legs pushing
            float ph = p.walkAnimation.position() * 0.55F;
            float s = Mth.sin(ph), c = Mth.cos(ph);
            m.body.xRot = 0F;
            m.head.xRot = -1.15F; m.head.yRot = s * 0.12F; m.head.zRot = 0F;       // (looking ahead, where they're going)
            m.rightLeg.xRot = s * 0.32F; m.leftLeg.xRot = -s * 0.32F;
            m.rightLeg.yRot = 0F; m.leftLeg.yRot = 0F;
            m.rightLeg.zRot = 0.1F; m.leftLeg.zRot = -0.1F;
            if (leaning(p)) {                                                   // a blade in hand: driven into the ground ahead, then pulled on
                main.xRot = -2.55F - 0.4F * c; main.yRot = right ? -0.12F : 0.12F; main.zRot = 0F;
                off.xRot = -2.35F + 0.55F * s; off.yRot = right ? 0.25F : -0.25F; off.zRot = right ? -0.15F * c : 0.15F * c;
                blade(p, main.xRot, -0.35F);                                  // (face down, the body's front is the ground: into it, a little ahead)
            } else {
                m.rightArm.xRot = -2.5F + 0.55F * s; m.leftArm.xRot = -2.5F - 0.55F * s;
                m.rightArm.yRot = -0.2F; m.leftArm.yRot = 0.2F;
                m.rightArm.zRot = 0.12F * c; m.leftArm.zRot = -0.12F * c;
            }
            return;
        }
        if (leaning(p) && shortBlade(p.getMainHandItem())) {                    // a dagger: too short to lean on - down on one knee, hunched, driving it into the ground
            m.body.xRot = 0.55F;
            m.rightLeg.xRot = -1.2F; m.rightLeg.yRot = 0F; m.rightLeg.zRot = 0.05F;
            m.leftLeg.xRot = 1.25F; m.leftLeg.yRot = 0F; m.leftLeg.zRot = -0.05F;
            main.xRot = -0.42F; main.yRot = right ? 0.05F : -0.05F; main.zRot = 0F;     // (the dagger hand down at the ground, ahead of the knee)
            off.xRot = -0.75F; off.yRot = right ? -0.35F : 0.35F; off.zRot = right ? 0.1F : -0.1F;   // (the other hand on the raised knee)
            m.head.xRot = 0.7F + Mth.sin(age * 0.06F) * 0.06F; m.head.yRot = 0F; m.head.zRot = 0F;
            blade(p, main.xRot, (float) Math.PI * 0.46F);                     // (straight down into the ground)
            return;
        }
        if (leaning(p)) {                                                       // on one knee, the blade planted ahead, head hanging
            m.body.xRot = 0.32F;
            m.rightLeg.xRot = -1.05F; m.rightLeg.yRot = 0F; m.rightLeg.zRot = 0.05F;      // (front leg: foot planted ahead)
            m.leftLeg.xRot = 1.2F; m.leftLeg.yRot = 0F; m.leftLeg.zRot = -0.05F;         // (back leg: knee on the ground)
            m.rightArm.xRot = -0.95F; m.rightArm.yRot = 0.1F; m.rightArm.zRot = 0F;       // (both hands on the hilt, the blade down in front)
            m.leftArm.xRot = -0.85F; m.leftArm.yRot = -0.45F; m.leftArm.zRot = 0F;
            blade(p, main.xRot, (float) Math.PI * 0.4F);                      // (the point in the ground ahead of the knee)
            m.head.xRot = 0.55F + Mth.sin(age * 0.06F) * 0.06F;                            // (too dazed to look up)
            m.head.yRot = 0F; m.head.zRot = 0F;
            return;
        }
        m.rightArm.xRot = 0.1F;
        m.rightArm.yRot = 0F;
        m.rightArm.zRot = 1.25F;
        m.leftArm.xRot = 0.1F;
        m.leftArm.yRot = 0F;
        m.leftArm.zRot = -1.1F;
        m.rightLeg.xRot = 0F;
        m.rightLeg.zRot = 0.18F;
        m.leftLeg.xRot = 0.05F;
        m.leftLeg.zRot = -0.12F;
        m.head.xRot = 0F;
        m.head.yRot = 0.5F + Mth.sin(age * 0.08F) * 0.15F;      // head lolling
        m.head.zRot = 0F;
        m.body.xRot = 0F;
    }
}
