package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * (Pack test, focus "packefclothes", and the full pack run) Clothes, wings, tails and held weapons in Epic Fight's
 * battle mode - the user's videos: Yuri's and Technica's lab coats as boxes, Kyrie's sleeves and wings floating,
 * the Karma Hoodie puffed up, Mikiko's tail gone, Max's wings and knife, Lexy's claws. For each: from the front out of
 * battle mode (our renderer), then in battle mode standing and in the middle of a swing.
 */
final class PackEfClothesTests {
    private PackEfClothesTests() {}

    private static void battle(boolean on) {
        try {
            var p = yesman.epicfight.client.ClientEngine.getInstance().getPlayerPatch();
            if (p == null) return;
            if (on && !p.isEpicFightMode()) p.toEpicFightMode(true);
            if (!on && p.isEpicFightMode()) p.toVanillaMode(true);
        } catch (Throwable t) { PackTests.log("efclothes: couldn't switch battle mode " + t); }
    }

    @SuppressWarnings("unchecked")
    private static void swing(net.minecraft.server.level.ServerPlayer p) {
        var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
        if (patch == null) return;
        var c = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        if (c == null || c.isEmpty()) return;
        patch.playAnimationSynchronized((yesman.epicfight.api.asset.AssetAccessor<? extends yesman.epicfight.api.animation.types.StaticAnimation>) c.get(0), 0F);
    }

    private record Case(String name, CharacterType who, int outfit, String held, boolean hoodie, boolean summon) {}

    /** (focus "packefhood") just the hoodies and Kaeru's tail. */
    static void hoods(Minecraft mc, List<Step> l) {
        for (Case c : new Case[]{new Case("kyrie_hoodie", CharacterType.KYRIE, 0, "minecraft:iron_sword", true, false),
                new Case("kyrie_srhoodie", CharacterType.KYRIE, 0, "minecraft:iron_sword", true, false),
                new Case("keita_hoodie", CharacterType.KEITA, 0, "minecraft:iron_sword", true, false),
                new Case("keita_srhoodie", CharacterType.KEITA, 0, "minecraft:iron_sword", true, false),
                new Case("kaeru", CharacterType.KAERU, 0, "minecraft:iron_sword", false, false),
                new Case("mikiko_dmzgi", CharacterType.MIKIKO, 0, "minecraft:iron_sword", false, false)}) one(mc, l, c);
        l.add(new Step(null, () -> PackTests.log("efhood: DragonMineZ outfit pieces on Epic Fight's body " + com.xenowarriors.client.compat.epicfight.ArmorPatchedLayer.giDrawn), 2));
        l.add(new Step(null, () -> PackTests.log("efhood: hoodie trims drawn " + com.xenowarriors.client.compat.epicfight.ArmorPatchedLayer.trims
                + ", other renderers given the empty hoodie texture " + com.xenowarriors.item.HoodieItem.emptied), 2));
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON);
            PackTests.server(p -> { p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY); PackTests.clear(p); }); }, 10));
    }

    /** (focus "packefcoats") Technica's and Yuri's lab coats through Epic Fight's attacks: the skirt in two flaps swinging with the legs. */
    static void coats(Minecraft mc, List<Step> l) {
        int[] sk = new int[1];
        l.add(new Step(null, () -> sk[0] = com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.skirtDraws, 1));
        for (Case c : new Case[]{new Case("technica", CharacterType.TECHNICA, 0, "minecraft:iron_sword", false, false),
                new Case("technica_fists", CharacterType.TECHNICA, 0, null, false, false),
                new Case("yuri", CharacterType.YURI, 0, "minecraft:iron_sword", false, false),
                new Case("yuri_fists", CharacterType.YURI, 0, null, false, false)}) {
            one(mc, l, c);
            for (int k = 0; k < 3; k++) {                                       // (more of the swing: a frame every few ticks)
                l.add(new Step(null, () -> PackTests.server(PackEfClothesTests::swing), 5));
                l.add(new Step("pack_efcoat_" + c.name + "_" + k, () -> {}, 3));
            }
        }
        l.add(new Step(null, () -> PackTests.check("efcoats: a long lab coat's skirt swings in two flaps with the legs",
                com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.skirtDraws > sk[0],
                "skirt draws " + (com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.skirtDraws - sk[0]) + " rig " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.lastRig
                + " cuts " + com.xenowarriors.client.compat.epicfight.CoatSkirt.DEBUG), 2));
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON);
            PackTests.server(p -> PackTests.clear(p)); }, 10));
    }

    static void build(Minecraft mc, List<Step> l) {
        Case[] cases = {
                new Case("yuri", CharacterType.YURI, 0, "minecraft:iron_sword", false, false),
                new Case("technica", CharacterType.TECHNICA, 0, "minecraft:iron_sword", false, false),
                new Case("kyrie_s2", CharacterType.KYRIE, 1, null, false, true),
                new Case("keita_hoodie", CharacterType.KEITA, 0, "minecraft:iron_sword", true, false),
                new Case("max", CharacterType.MAX, 0, null, false, true),
                new Case("lexy", CharacterType.LEXY, 0, null, false, true),
                new Case("mikiko_tail", CharacterType.MIKIKO, 1, "minecraft:iron_sword", false, false),
                new Case("rhalix", CharacterType.RHALIX, 0, "minecraft:iron_sword", false, false),
                new Case("sam", CharacterType.SAM, 0, null, false, true),
                new Case("logan", CharacterType.LOGAN, 0, null, false, true),
                new Case("kaeru", CharacterType.KAERU, 0, "minecraft:iron_sword", false, false),
                new Case("kaeru_fists", CharacterType.KAERU, 0, null, false, false),
                new Case("kyrie_hoodie", CharacterType.KYRIE, 0, "minecraft:iron_sword", true, false),
                new Case("kyrie_srhoodie", CharacterType.KYRIE, 0, "minecraft:iron_sword", true, false)};
        for (Case c : cases) one(mc, l, c);
        // which wing is which (the user: one of Sam's / Max's wings hangs straight down), and Kaeru's bare skin
        l.add(new Step(null, () -> com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.WING_TEST = 1, 1));
        one(mc, l, new Case("sam_noright", CharacterType.SAM, 0, null, false, true));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.WING_TEST = 2, 1));
        one(mc, l, new Case("sam_noleft", CharacterType.SAM, 0, null, false, true));
        l.add(new Step(null, () -> { com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.WING_TEST = 0;
            com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.SKIN_ONLY = true; }, 1));
        one(mc, l, new Case("kaeru_skin", CharacterType.KAERU, 0, "minecraft:iron_sword", false, false));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.SKIN_ONLY = false, 1));
        // the old way (baked into one skinned mesh), for comparison
        l.add(new Step(null, () -> com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.RIGID = false, 1));
        one(mc, l, new Case("yuri_oldbake", CharacterType.YURI, 0, "minecraft:iron_sword", false, false));
        l.add(new Step(null, () -> com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.RIGID = true, 1));
        l.add(new Step(null, () -> PackTests.check("efclothes: clothes drawn as rigid pieces on Epic Fight's bones, tail on its hip bone",
                com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.rigDraws > 0 && com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.tailDraws > 0,
                "rig draws " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.rigDraws + ", tail draws " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.tailDraws
                        + ", armor pieces " + com.xenowarriors.client.compat.epicfight.ArmorPatchedLayer.drawn), 2));
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON);
            com.xenowarriors.network.ModNetwork.sendToServer(new com.xenowarriors.network.SetOutfitPacket(0));
            PackTests.server(p -> { p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY); PackTests.clear(p); }); }, 10));
    }

    private static void one(Minecraft mc, List<Step> l, Case c) {
        l.add(new Step(null, () -> { battle(false); UiTest.character(c.who); }, 30));
        l.add(new Step(null, () -> {
            com.xenowarriors.network.ModNetwork.sendToServer(new com.xenowarriors.network.SetOutfitPacket(c.outfit));
            PackTests.server(p -> {
                PackTests.arena(p); PackTests.clear(p);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.getInventory().selected = 0;
                var it = c.held == null ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(c.held));
                p.getInventory().setItem(0, it == null ? ItemStack.EMPTY : new ItemStack(it));
                p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                ItemStack chest = !c.hoodie ? ItemStack.EMPTY : new ItemStack(c.name.contains("srhoodie")
                        ? com.xenowarriors.item.ModItems.SR_HOODIE.get() : com.xenowarriors.item.ModItems.KARMA_HOODIE.get());
                if (c.name.contains("dmzgi")) {                                    // (a DragonMineZ gi top and pants)
                    for (var it2 : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues()) {
                        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it2);
                        if (key == null || !key.getNamespace().equals("dragonminez") || !(it2 instanceof net.minecraft.world.item.ArmorItem a) || !key.getPath().contains("gi")) continue;
                        if (a.getEquipmentSlot() == EquipmentSlot.CHEST && chest.isEmpty()) chest = new ItemStack(it2);
                        if (a.getEquipmentSlot() == EquipmentSlot.LEGS && p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(it2));
                    }
                    PackTests.log("efclothes dmzgi: wearing " + chest + " / " + p.getItemBySlot(EquipmentSlot.LEGS));
                } else p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.CHEST, chest);
                if (c.summon) com.xenowarriors.forms.SignatureWeapons.toggle(p);
                p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0);
            });
        }, 25));
        l.add(new Step(null, () -> { mc.options.hideGui = true; mc.setScreen(null); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }, 15));
        l.add(new Step("pack_efclothes_" + c.name + "_vanilla", () -> PackTests.log("efclothes " + c.name + " vanilla: held " + mc.player.getMainHandItem()
                + " / " + mc.player.getOffhandItem() + ", " + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player)), 3));
        l.add(new Step(null, () -> battle(true), 30));
        l.add(new Step(null, () -> { com.xenowarriors.client.render.CharacterDetailLayer.renders = 0;
            com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.DEBUG_PIECES = new StringBuilder(); }, 3));
        l.add(new Step("pack_efclothes_" + c.name + "_battle", () -> PackTests.log("efclothes " + c.name + " battle: "
                + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player) + " wings " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.lastWings
                + " rig " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.lastRig
                + " vanilla detail layer runs " + com.xenowarriors.client.render.CharacterDetailLayer.renders
                + " pieces " + com.xenowarriors.client.compat.epicfight.DetailPatchedLayer.DEBUG_PIECES), 3));
        l.add(new Step(null, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), 12));
        l.add(new Step("pack_efclothes_" + c.name + "_back", () -> {}, 3));
        l.add(new Step(null, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); PackTests.server(PackEfClothesTests::swing); }, 6));
        l.add(new Step("pack_efclothes_" + c.name + "_swing", () -> PackTests.log("efclothes " + c.name + " swing: "
                + com.xenowarriors.client.compat.epicfight.EpicFightCompat.debugDraw(mc.player)), 20));
        if (c.summon) l.add(new Step(null, () -> PackTests.server(p -> com.xenowarriors.forms.SignatureWeapons.toggle(p)), 5));
    }

    /**
     * (focus "packefhit", and the full pack run) Do the characters' battle-mode punches land? (the user: Mikiko couldn't
     * hit anybody.) A still zombie stands in front; the first moves of each combo are played; its health is read.
     */
    private static final StringBuilder HURTS = new StringBuilder();
    private static String WHO_CANCELS = "";
    private static boolean listening;

    private static void listen() {
        if (listening) return;
        listening = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.living.LivingHurtEvent e) -> {
            if (e.getEntity().getTags().contains("xw_efhit") && HURTS.length() < 1500)
                HURTS.append(String.format(java.util.Locale.ROOT, "[in %.2f %s %s", e.getAmount(), e.getSource().getMsgId(), e.getSource().getClass().getSimpleName()));
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.event.entity.living.LivingHurtEvent e) -> {
            if (e.getEntity().getTags().contains("xw_efhit") && HURTS.length() < 1500) HURTS.append(String.format(java.util.Locale.ROOT, " out %.2f] ", e.getAmount()));
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
            if (e.getEntity().getTags().contains("xw_efhit") && HURTS.length() < 1500)
                HURTS.append(String.format(java.util.Locale.ROOT, "{attack %.2f %s by %s", e.getAmount(), e.getSource().getMsgId(), e.getSource().getEntity()));
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, (net.minecraftforge.event.entity.living.LivingAttackEvent e) -> {
            if (e.getEntity().getTags().contains("xw_efhit") && HURTS.length() < 1500) HURTS.append(" cancelled=" + e.isCanceled() + "} ");
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, (net.minecraftforge.event.entity.player.AttackEntityEvent e) -> {
            if (e.getTarget().getTags().contains("xw_efhit") && HURTS.length() < 1500) HURTS.append("<vanilla attack");
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, true, (net.minecraftforge.event.entity.player.AttackEntityEvent e) -> {
            if (e.getTarget().getTags().contains("xw_efhit") && HURTS.length() < 1500) {
                HURTS.append(" cancelled=" + e.isCanceled());
                if (e.isCanceled() && WHO_CANCELS.isEmpty()) {
                    // replay the event through each listener in turn to find which one cancels it
                    try {
                        var probe = new net.minecraftforge.event.entity.player.AttackEntityEvent(e.getEntity(), e.getTarget());
                        var bf = net.minecraftforge.common.MinecraftForge.EVENT_BUS.getClass().getDeclaredField("busID");
                        bf.setAccessible(true);
                        var listeners = probe.getListenerList().getListeners(bf.getInt(net.minecraftforge.common.MinecraftForge.EVENT_BUS));
                        for (var li : listeners) {
                            boolean before = probe.isCanceled();
                            try { li.invoke(probe); } catch (Throwable ignored) {}
                            if (!before && probe.isCanceled()) { WHO_CANCELS = String.valueOf(li); break; }
                        }
                        if (WHO_CANCELS.isEmpty()) WHO_CANCELS = "no single listener (" + listeners.length + " listeners)";
                    } catch (Throwable t) { WHO_CANCELS = "probe failed " + t; }
                }
                HURTS.append("> ");
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.event.entity.living.LivingDamageEvent e) -> {
            if (e.getEntity().getTags().contains("xw_efhit") && HURTS.length() < 1500) HURTS.append(String.format(java.util.Locale.ROOT, "(dmg %.2f) ", e.getAmount()));
        });
    }

    private static String attackInfo(net.minecraft.server.level.ServerPlayer p) {
        var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (a == null) return "none";
        StringBuilder b = new StringBuilder(String.format(java.util.Locale.ROOT, "%.2f (base %.2f)", a.getValue(), a.getBaseValue()));
        for (var m : a.getModifiers()) b.append(String.format(java.util.Locale.ROOT, " [%s %s %.2f]", m.getName(), m.getOperation(), m.getAmount()));
        b.append(" strength scale ").append(p.getAttackStrengthScale(0.5F));
        return b.toString();
    }

    static void hits(Minecraft mc, List<Step> l) {
        l.add(new Step(null, PackEfClothesTests::listen, 1));
        // (who, what's in hand, the move their battle-mode combo must start with - the user's picks)
        record Case(CharacterType who, java.util.function.Supplier<ItemStack> held, String first) {}
        List<Case> cases = List.of(
                new Case(CharacterType.MIKIKO, () -> ItemStack.EMPTY, "fist_auto1"),
                new Case(CharacterType.RHALIX, () -> ItemStack.EMPTY, "enderblaster_onehand_auto_1"),
                new Case(CharacterType.KAERU, () -> ItemStack.EMPTY, "agony_auto_1"),
                new Case(CharacterType.KYRIE, () -> ItemStack.EMPTY, "iron_fist_auto1"),
                new Case(CharacterType.MIKIKO, () -> new ItemStack(com.xenowarriors.item.ModItems.HEKUBLADE.get()),
                        net.minecraftforge.fml.ModList.get().isLoaded("efn") ? "broadblade_auto1" : ""),   // (the broadblade is Nightfall's: without it, a plain sword)
                new Case(CharacterType.RHALIX, () -> new ItemStack(com.xenowarriors.forms.FormItems.WIRE_SWORD.get()), "arbiters_blade_auto_1"),
                // (the user's video: Sam's bat and a wooden bat seemed to do no damage)
                new Case(CharacterType.SAM, () -> new ItemStack(com.xenowarriors.item.ModItems.SAM_BAT.get()), "torment_auto_1"),
                new Case(CharacterType.SAM, () -> { var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("epicfight_dd", "bat"));
                    return it == null || it == net.minecraft.world.item.Items.AIR ? new ItemStack(net.minecraft.world.item.Items.STICK) : new ItemStack(it); }, ""));
        for (Case cs : cases) {
            CharacterType who = cs.who();
            String tag = who.getId() + (cs.held().get().isEmpty() ? "" : "_" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(cs.held().get().getItem()).getPath());
            float[] hp = {0F, 0F};
            int[] zid = {-1};
            l.add(new Step(null, () -> { UiTest.character(who); }, 30));
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.arena(p); PackTests.clear(p);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.getInventory().selected = 0;
                p.getInventory().setItem(0, cs.held().get());
                p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0; p.setXRot(0);
                var z = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());   // (a husk: it doesn't burn in the sun)
                if (z != null) {
                    z.moveTo(p.getX(), p.getY(), p.getZ() + 1.4, 180F, 0F);
                    z.setNoAi(true);
                    z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
                    z.setHealth(200F);
                    z.addTag("xw_efhit");
                    p.serverLevel().addFreshEntity(z);
                    zid[0] = z.getId(); hp[0] = z.getHealth();
                }
            }), 15));
            // out of battle mode first: real clicks (as the attack key does)
            l.add(new Step(null, () -> { battle(false); mc.setScreen(null); mc.options.setCameraType(CameraType.FIRST_PERSON); }, 25));
            l.add(new Step(null, () -> PackTests.server(p -> { var z = p.serverLevel().getEntity(zid[0]);
                if (z instanceof net.minecraft.world.entity.LivingEntity le) { le.setHealth(le.getMaxHealth()); hp[0] = le.getHealth(); } HURTS.setLength(0); }), 2));
            for (int k = 0; k < 3; k++) l.add(new Step(null, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()), 14));
            l.add(new Step(null, () -> PackTests.server(p -> {
                var z = p.serverLevel().getEntity(zid[0]);
                float now = z instanceof net.minecraft.world.entity.LivingEntity le ? le.getHealth() : -1F;
                PackTests.check("efhit " + tag + ": clicks out of battle mode land", now >= 0F && now < hp[0],
                        "zombie hp " + hp[0] + " -> " + now + ", aiming at " + (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh ? eh.getEntity() : mc.hitResult)
                        + " dummy " + z + " invulnerable " + (z != null && z.isInvulnerable()) + " difficulty " + p.level().getDifficulty() + " gamemode " + p.gameMode.getGameModeForPlayer()
                        + " attack damage " + attackInfo(p) + " cancelled by " + WHO_CANCELS + " hurts " + HURTS);
                HURTS.setLength(0);
                hp[0] = now;
            }), 2));
            l.add(new Step(null, () -> battle(true), 30));
            for (int k = 0; k < 3; k++) l.add(new Step(null, () -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey()), 14));
            l.add(new Step(null, () -> PackTests.server(p -> {
                var z = p.serverLevel().getEntity(zid[0]);
                float now = z instanceof net.minecraft.world.entity.LivingEntity le ? le.getHealth() : -1F;
                PackTests.check("efhit " + tag + ": clicks in battle mode land", now >= 0F && now < hp[0] - 0.4F,
                        "zombie hp " + hp[0] + " -> " + now + " hurts " + HURTS);
                HURTS.setLength(0);
                hp[0] = now;
            }), 2));
            for (int k = 0; k < 3; k++) {
                int kk = k;
                l.add(new Step(null, () -> PackTests.server(p -> {
                    var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
                    if (patch == null) return;
                    var c = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
                    if (c == null || c.size() <= kk) return;
                    p.setYRot(0); p.setYHeadRot(0); p.yBodyRot = 0;
                    var zz = p.serverLevel().getEntity(zid[0]);                         // (the dummy back in front: earlier hits knock it aside)
                    if (zz != null) { zz.teleportTo(p.getX(), p.getY(), p.getZ() + 1.4); zz.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); }
                    patch.playAnimationSynchronized((yesman.epicfight.api.asset.AssetAccessor<? extends yesman.epicfight.api.animation.types.StaticAnimation>) c.get(kk), 0F);
                }), 16));
            }
            l.add(new Step(null, () -> PackTests.server(p -> {
                var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
                Object first = null;
                try { first = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0); } catch (Throwable ignored) {}
                PackTests.check("efhit " + tag + ": fights in the picked style", String.valueOf(first).contains(cs.first()),
                        "combo starts " + first + " (want " + cs.first() + ") missing " + com.xenowarriors.compat.epicfight.WomMoves.MISSING
                        + " fallback " + com.xenowarriors.compat.epicfight.WomMoves.lastFallback + " holding " + p.getMainHandItem() + " as " + com.xenowarriors.character.ModCapabilities.getType(p)
                        + " target assists " + com.xenowarriors.compat.EfTargetAssist.assists + " Kaeru boosts " + com.xenowarriors.compat.FistDamage.boosted);
            }), 1));
            l.add(new Step("pack_efhit_" + tag, () -> PackTests.server(p -> {
                var z = p.serverLevel().getEntity(zid[0]);
                float now = z instanceof net.minecraft.world.entity.LivingEntity le ? le.getHealth() : -1F;
                var patch = yesman.epicfight.world.capabilities.EpicFightCapabilities.getServerPlayerPatch(p);
                Object first = null;
                try { first = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0); } catch (Throwable ignored) {}
                PackTests.check("efhit " + tag + ": battle-mode punches land", now >= 0F && now < hp[0] - 0.4F,
                        "zombie hp " + hp[0] + " -> " + now + " (combo starts " + first + ") hurts " + HURTS);
                if (z != null) z.discard();
            }), 5));
        }
        l.add(new Step(null, () -> { battle(false); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); }, 10));
    }
}
