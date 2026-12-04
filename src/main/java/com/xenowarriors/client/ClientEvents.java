package com.xenowarriors.client;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.UseSkillPacket;
import com.xenowarriors.client.screen.CharacterSelectScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean senseHeld;     // the Karma Sensing key, last tick
    private static boolean pendingSelectScreen = false;

    private ClientEvents() {}

    public static void requestSelectScreen() {
        pendingSelectScreen = true;
    }

    /** Wait until the world has finished loading before showing the screen. */
    /** Swinging the Hekublade at the air still cuts whatever's close in front (the server checks the arc). */
    @SubscribeEvent
    public static void onLeftClickEmpty(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty event) {
        if (com.xenowarriors.mikiko.Hekublade.isBlade(event.getEntity().getMainHandItem())) {
            ModNetwork.sendToServer(new com.xenowarriors.network.BladeSwingPacket());
        }
    }

    private static int slotBeforeKeys = -1;

    /** The ultimate key was pressed and may still be held (its charge: skill.UltCharge). */

    private static boolean ultHeld;
    private static boolean lockWasDown;
    /** The skill slot whose Dragon Ball technique is being charged (its key held), or -1. */
    private static int dbHeld = -1;
    /** (Tests) lock-on key presses acted on. */
    public static int lockToggles;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.START) {
            slotBeforeKeys = mc.player != null ? mc.player.getInventory().selected : -1;
            return;
        }
        WindEffects.tick(mc);
        limitRhalixFlight(mc);
        sleepCamera(mc);

        // skill keys (Ctrl + 1-5): holding Control, the number keys don't change the hotbar slot
        if (mc.player != null && slotBeforeKeys >= 0 && ClientCharacterData.getLocal() != CharacterType.NONE
                && ModKeyMappings.ctrlHeld() && mc.player.getInventory().selected != slotBeforeKeys) {
            mc.player.getInventory().selected = slotBeforeKeys;
        }
        for (int slot = 0; slot < ModKeyMappings.SKILLS.length; slot++) {
            while (ModKeyMappings.SKILLS[slot].consumeClick()) {
                if (XenoCutscene.frozenTarget()) { XenoCutscene.counter(slot); continue; }   // caught in a Xeno Blast: fight back
                if (mc.player != null && ClientCharacterData.getLocal() != CharacterType.NONE && !UltimateCutscene.active()
                        && slot < com.xenowarriors.compat.DbSkills.SLOTS && com.xenowarriors.compat.DbSkills.CLIENT[slot] != null) {   // a Dragon Ball technique in this slot
                    var t = LockOn.target();
                    ModNetwork.sendToServer(new com.xenowarriors.network.DbSlotPacket(com.xenowarriors.network.DbSlotPacket.START, slot, "", t == null ? -1 : t.getId()));
                    dbHeld = slot;
                    continue;
                }
                if (mc.player != null && ClientCharacterData.getLocal() != CharacterType.NONE && !UltimateCutscene.active()) {
                    ModNetwork.sendToServer(new UseSkillPacket(slot));
                    if (slot == com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT) ultHeld = true;
                }
            }
        }

        // a Dragon Ball ki attack charges while its key is held: let go, it fires
        if (dbHeld >= 0 && !ModKeyMappings.SKILLS[dbHeld].isDown()) {
            dbHeld = -1;
            ModNetwork.sendToServer(new com.xenowarriors.network.DbSlotPacket(com.xenowarriors.network.DbSlotPacket.RELEASE, 0, "", -1));
        }

        // the ultimate charges while its key is held: tell the server when it's let go
        if (ultHeld && !ModKeyMappings.SKILLS[com.xenowarriors.skill.SkillManager.ULTIMATE_SLOT].isDown()) {
            ultHeld = false;
            ModNetwork.sendToServer(new UseSkillPacket(com.xenowarriors.skill.UltCharge.RELEASE));
        }

        while (ModKeyMappings.SUPER_ULT.consumeClick()) {
            if (XenoCutscene.frozenTarget()) { XenoCutscene.counter(com.xenowarriors.skill.SkillManager.SUPER_SLOT); continue; }   // Xeno Blast back: clash
            if (mc.player != null && ClientCharacterData.getLocal() != CharacterType.NONE && !UltimateCutscene.active())
                ModNetwork.sendToServer(new UseSkillPacket(com.xenowarriors.skill.SkillManager.SUPER_SLOT));
        }
        // Lock-on: by the key being held down, not only by its clicks - other mods use the same key (TACZ's refit info,
        // DragonMineZ's lock-on, Nightfall's...) and Forge gives a key's click to only one of them, so with some weapons
        // in hand (a gun, ...) ours never got it. Held-down state goes to every mapping on the key.
        boolean lockDown = mc.screen == null && ModKeyMappings.LOCK_ON.isDown(), lockClicked = false;
        while (ModKeyMappings.LOCK_ON.consumeClick()) lockClicked = true;
        if ((lockDown && !lockWasDown) || (lockClicked && !lockDown && !lockWasDown)) { LockOn.toggle(); lockToggles++; }   // (a tap too quick to be seen held)
        lockWasDown = lockDown;
        TransformKeyClient.keyTick(mc);                                         // (tap: transform; hold: the toggle wheel)
        TransformKeyClient.ensureKnown(mc);
        while (ModKeyMappings.STATS_MENU.consumeClick()) {
            if (mc.player != null && mc.screen == null) PlayerStatsScreen.open();
        }
        // Karma Sensing: press to sense; keep holding to focus (wider and wider, until you let go or run out of Focus)
        while (ModKeyMappings.KARMA_SENSE.consumeClick()) {}
        boolean senseDown = mc.player != null && mc.screen == null && ModKeyMappings.KARMA_SENSE.isDown()
                && ClientCharacterData.getLocal() != CharacterType.NONE && !UltimateCutscene.active();
        if (senseDown && !senseHeld) ModNetwork.sendToServer(new com.xenowarriors.network.KarmaSensePacket(ClientSettings.senseFriendly(), true, mc.options.getEffectiveRenderDistance()));
        else if (!senseDown && senseHeld) ModNetwork.sendToServer(new com.xenowarriors.network.KarmaSensePacket(false, false, 0));
        senseHeld = senseDown;
        while (ModKeyMappings.SUMMON_BLADE.consumeClick()) { }      // (tap vs hold: BladeChannelClient)
        if (!UltimateCutscene.active()) com.xenowarriors.client.mikiko.BladeChannelClient.keyTick(mc);

        while (ModKeyMappings.HEKUBLADE_REALM.consumeClick()) {
            if (mc.player != null) com.xenowarriors.network.ModNetwork.sendToServer(new com.xenowarriors.network.RealmKeyPacket());
        }
        while (ModKeyMappings.TOGGLE_HOOD.consumeClick()) {
            if (mc.player != null && com.xenowarriors.client.mikiko.HoodClient.hooded(mc.player))
                com.xenowarriors.network.ModNetwork.sendToServer(new com.xenowarriors.network.HoodTogglePacket(
                        !com.xenowarriors.client.mikiko.HoodClient.wantsUp(mc.player)));
        }
        while (ModKeyMappings.TOGGLE_WINGS.consumeClick()) {
            if (mc.player != null && ClientCharacterData.winged(mc.player) && !UltimateCutscene.active()) {
                ModNetwork.sendToServer(new com.xenowarriors.network.ToggleWingsPacket());
            }
        }

        if (!pendingSelectScreen) return;
        if (mc.player != null && mc.level != null && mc.screen == null) {
            pendingSelectScreen = false;
            mc.setScreen(new CharacterSelectScreen());
        }
    }

    private static final java.util.Set<Integer> SQUISHED = ClientReset.perLifeSet(new java.util.HashSet<>());
    /** (tests) how many times someone was drawn squished. */
    public static int squishedDraws;

    /** (a mob Epic Fight draws itself, at normal priority: squished before it does - see PoseGuard.otherModDraws) */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void onRenderLivingPreEarly(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (com.xenowarriors.client.PoseGuard.otherModDraws.test(event.getEntity())) onRenderLivingPre(event);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPreDone(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() && SQUISHED.remove(event.getEntity().getId())) com.xenowarriors.client.PoseGuard.pop(event.getPoseStack());
    }

    /** Gravity Compress squashes its target flat and makes it shake. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onRenderLivingPre(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
        net.minecraft.world.entity.LivingEntity e = event.getEntity();
        if (SQUISHED.contains(e.getId())) return;                            // (already squished, early)
        float s = ClientSkillState.squish(e.getId());
        if (s <= 0F) return;
        float t = e.tickCount + event.getPartialTick();
        var pose = event.getPoseStack();
        com.xenowarriors.client.PoseGuard.push(pose);
        pose.translate(Math.sin(t * 5.1) * 0.035 * s, 0, Math.cos(t * 4.3) * 0.035 * s);
        pose.scale(1F + 0.14F * s, 1F - 0.24F * s, 1F + 0.14F * s);
        SQUISHED.add(e.getId());
        squishedDraws++;
    }

    @SubscribeEvent
    public static void onRenderLivingPost(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
        if (SQUISHED.remove(event.getEntity().getId())) com.xenowarriors.client.PoseGuard.pop(event.getPoseStack());
    }

    private static boolean warnedCeiling;

    /** Rhalix's wings only take him so high: no rising past the cap, and a gentle push back down above it. */
    private static net.minecraft.client.CameraType cameraBeforeSleep;

    /** Going to bed switches to third person (so you can see the sleeping animation), and back on waking up. */
    private static void sleepCamera(Minecraft mc) {
        var p = mc.player;
        boolean sleeping = p != null && p.isSleeping() && ClientCharacterData.getLocal() != CharacterType.NONE;
        if (sleeping && cameraBeforeSleep == null) {
            cameraBeforeSleep = mc.options.getCameraType();
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        } else if (!sleeping && cameraBeforeSleep != null) {
            mc.options.setCameraType(cameraBeforeSleep);
            cameraBeforeSleep = null;
        }
    }

    private static void limitRhalixFlight(Minecraft mc) {
        var p = mc.player;
        if (p == null || !p.getAbilities().flying || !ClientCharacterData.winged(p) || p.isCreative() || p.isSpectator()
                || UltimateCutscene.active()) {
            warnedCeiling = false;
            return;
        }
        double h = com.xenowarriors.character.RhalixFlight.heightAboveGround(p);
        double max = com.xenowarriors.character.RhalixFlight.maxHeight(p);
        if (h >= max) {
            var v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.min(v.y, 0), v.z);       // can't climb any higher (but never knocked down)
            if (!warnedCeiling) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("You can only fly " + Math.round(max)
                        + " blocks high for now - level up to fly higher!").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                warnedCeiling = true;
            }
        } else if (h < max - 3) {
            warnedCeiling = false;
        }
    }

    /** Netsu: Mikiko is wreathed in his own flames - no burning overlay covering his screen. */
    @SubscribeEvent
    public static void onScreenEffect(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == net.minecraftforge.client.event.RenderBlockScreenEffectEvent.OverlayType.FIRE
                && ClientSkillState.netsuActive(event.getPlayer().getId())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        pendingSelectScreen = false;
        ClientCharacterData.clear();
        com.xenowarriors.client.you.YouClient.clear();
        ClientSkillState.clear();
        FlightTracker.clear();
        com.xenowarriors.client.journey.JourneyClient.state = new net.minecraft.nbt.CompoundTag();
    }
}
