package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.forms.Form;
import com.xenowarriors.forms.FormGunItem;
import com.xenowarriors.forms.WeaponForms;
import com.xenowarriors.vehicle.VehicleEntity;
import com.xenowarriors.vehicle.VehicleKind;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;

/** Focus "packseatgun": a summoned gun's shots do the same damage on foot and from a vehicle's seat; which listener takes them away when they don't. */
final class PackSeatGunTests {
    private PackSeatGunTests() {}

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        float[] lost = new float[4];
        VehicleEntity[] v = new VehicleEntity[1];
        for (boolean creative : new boolean[]{true, false}) {
            int o = creative ? 0 : 2;
            l.add(new Step(null, () -> PackTests.server(p -> {
                PackTests.arena(p); PackTests.clear(p);
                p.setGameMode(creative ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0F, 0F);
                p.getInventory().clearContent();
                com.xenowarriors.character.Seasons.set(p.server, 3);
                p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).ifPresent(d -> { d.bladeLevel = 60; });
                com.xenowarriors.compat.GunLevel.setLevel(p, 50);
                TransformTests.makeDmz(p, "human", 40); com.xenowarriors.compat.DmzPerCharacter.markCreatedForTest(p);
                boolean ok = WeaponForms.summon(p, Form.PISTOL, false);
                PackTests.log("seat gun: summoned " + ok + " style " + WeaponForms.style(p) + " unlocked " + WeaponForms.unlocked(p, Form.PISTOL) + " playing " + com.xenowarriors.character.ModCapabilities.getType(p) + " holding " + p.getMainHandItem());
            }), 40));
            l.add(new Step(null, () -> PackTests.server(p -> { if (!(p.getMainHandItem().getItem() instanceof FormGunItem)) WeaponForms.summon(p, Form.PISTOL, false); lost[o] = shots(p, (creative ? "creative" : "survival") + " on foot"); }), 20));
            l.add(new Step(null, () -> PackTests.server(p -> {
                v[0] = com.xenowarriors.vehicle.Vehicles.TYPES.get(VehicleKind.CAR).get().create(p.serverLevel());
                if (v[0] == null) return;
                v[0].moveTo(p.getX(), p.getY(), p.getZ(), 0F, 0F);
                p.serverLevel().addFreshEntity(v[0]);
                p.startRiding(v[0], true);
            }), 40));
            l.add(new Step(null, () -> PackTests.server(p -> {
                if (!(p.getMainHandItem().getItem() instanceof FormGunItem)) WeaponForms.summon(p, Form.PISTOL, false);
                lost[o + 1] = shots(p, (creative ? "creative" : "survival") + " in the car");
                PackTests.check("summoned gun: hurts from the driver's seat as on foot (" + (creative ? "creative" : "survival") + ")", p.isPassenger() && lost[o] > 0 && lost[o + 1] > lost[o] * 0.5F, "riding " + p.isPassenger() + " on foot " + lost[o] + " in the car " + lost[o + 1]);
                p.stopRiding();
                if (v[0] != null) v[0].discard();
            }), 20));
        }
        l.add(new Step(null, () -> PackTests.log("done"), 5));
    }

    private static float shots(ServerPlayer p, String how) {
        var h = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
        if (h == null || !(p.getMainHandItem().getItem() instanceof FormGunItem gun)) { PackTests.log("seat gun " + how + ": holding " + p.getMainHandItem()); return -1; }
        h.moveTo(p.getX(), p.getY(), p.getZ() + 8, 180F, 0F);
        h.setNoAi(true); h.setPersistenceRequired();
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); h.setHealth(1000);
        p.serverLevel().addFreshEntity(h);
        float hp = h.getHealth();
        int hits0 = WeaponForms.HITS;
        double dy = h.getY() + 1 - p.getEyeY();
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, 8));
        p.setYRot(0F); p.setXRot(pitch);
        int n = gun.fire(p, p.getMainHandItem(), true, 0F, pitch, 0F);
        float lost = hp - h.getHealth();
        PackTests.log("seat gun " + how + ": fire -> " + n + " hits " + (WeaponForms.HITS - hits0) + " lost " + lost + " canTarget " + com.xenowarriors.skill.SkillTargeting.canTarget(p, h) + " hp " + h.getHealth() + "/" + h.getMaxHealth());
        if (lost <= 0) {
            var src = p.damageSources().playerAttack(p);
            walk(how, new LivingAttackEvent(h, src, 10F));
            walk(how, new LivingHurtEvent(h, src, 10F));
            walk(how, new LivingDamageEvent(h, src, 10F));
        }
        if (lost <= 0) {
            h.invulnerableTime = 0;
            boolean gen = h.hurt(p.damageSources().generic(), 10F); float g1 = h.getHealth();
            h.invulnerableTime = 0;
            boolean magic = h.hurt(p.damageSources().indirectMagic(p, p), 10F); float g2 = h.getHealth();
            h.invulnerableTime = 0;
            var held = p.getMainHandItem().copy(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            boolean bare = h.hurt(p.damageSources().playerAttack(p), 10F); float g3 = h.getHealth();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
            PackTests.log("seat gun " + how + ": 10 generic " + gen + " -> " + g1 + ", 10 magic " + magic + " -> " + g2 + ", 10 as a punch, nothing held " + bare + " -> " + g3 + ", absorption " + h.getAbsorptionAmount());
        }
        h.discard();
        return lost;
    }

    /** Runs an event's listeners one at a time: who cancels it, who changes its amount. */
    private static void walk(String how, LivingEvent e) {
        try {
            for (var x : e.getListenerList().getListeners(bus())) {
                float a = amount(e); boolean c = e.isCanceled();
                x.invoke(e);
                if (e.isCanceled() != c || amount(e) != a) PackTests.log("seat gun " + how + " " + e.getClass().getSimpleName() + ": " + x + " cancelled " + c + " -> " + e.isCanceled() + ", amount " + a + " -> " + amount(e));
            }
        } catch (Throwable t) { PackTests.log("seat gun walk: " + t); }
    }

    /** The Forge bus's number (an event's listeners are kept per bus). */
    private static int bus() throws Exception {
        var f = net.minecraftforge.eventbus.EventBus.class.getDeclaredField("busID");
        f.setAccessible(true);
        return f.getInt(net.minecraftforge.common.MinecraftForge.EVENT_BUS);
    }

    private static float amount(LivingEvent e) {
        return e instanceof LivingAttackEvent a ? a.getAmount() : e instanceof LivingHurtEvent h ? h.getAmount() : e instanceof LivingDamageEvent d ? d.getAmount() : 0;
    }
}
