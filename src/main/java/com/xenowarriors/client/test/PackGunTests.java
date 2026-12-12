package com.xenowarriors.client.test;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.client.UiTest;
import com.xenowarriors.client.UiTest.Step;
import com.xenowarriors.compat.GunLevel;
import com.xenowarriors.compat.TaczGuns;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Gun level with TACZ (focus "packguntacz" - CI loads TACZ for it): bigger magazines (+1% a level, up to 999) and
 * faster reloads (up to 4x); and the Bullet Element Infuser ability.
 */
final class PackGunTests {
    private PackGunTests() {}

    static void build(Minecraft mc, List<Step> l) {
        l.add(new Step(null, () -> UiTest.character(CharacterType.MIKIKO), 40));
        final int[] base = new int[2];
        final int[] n = new int[2];
        final long[] t0 = new long[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            PackTests.check("gun level magazine: 30 rounds at level 1, 60 at 100, 999 at most - a bigger one stays as it is",
                    GunLevel.magazine(30, 1) == 30 && GunLevel.magazine(30, 100) == 60 && GunLevel.magazine(30, 30000) == 999 && GunLevel.magazine(1200, 500) == 1200,
                    GunLevel.magazine(30, 1) + " " + GunLevel.magazine(30, 100) + " " + GunLevel.magazine(30, 30000) + " " + GunLevel.magazine(1200, 500));
            PackTests.check("gun level reload: 2x at 250, 4x at most", Math.abs(GunLevel.reloadSpeed(251) - 2F) < 0.01F && GunLevel.reloadSpeed(30000) == 4F && GunLevel.reloadSpeed(1) == 1F,
                    GunLevel.reloadSpeed(251) + " " + GunLevel.reloadSpeed(30000));
            PackTests.arena(p); PackTests.clear(p);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getInventory().clearContent();
            GunLevel.setLevel(p, 750);
            ItemStack g = TaczGuns.gun("tacz:m4a1", 0);
            int[] st = TaczGuns.stats(g);
            base[0] = st[0]; base[1] = st[1];
            Batch3Tests.hold(p, g);
            for (int i = 0; i < 6; i++) p.getInventory().add(TaczGuns.ammoFor(g, 64));
            PackTests.log("gun: tacz " + TaczGuns.available() + " isGun " + TaczGuns.isGun(g) + " base mag " + st[0] + " empty reload " + st[1] + " ticks");
        }), 40));
        l.add(new Step(null, () -> PackTests.server(p -> {
            ItemStack g = p.getMainHandItem();
            int lvTag = g.hasTag() ? g.getTag().getInt(GunLevel.MAG_LV) : -1;
            int taczMax = taczMax(g);
            PackTests.check("gun level magazine: TACZ's own magazine size grows with the holder's gun level (750: +750%)", lvTag == 750 && taczMax == GunLevel.magazine(base[0], 750) && taczMax > base[0],
                    "tag " + lvTag + " tacz says " + taczMax + " expected " + GunLevel.magazine(base[0], 750) + " (base " + base[0] + ")");
            n[0] = GunLevel.hurried;
            t0[0] = p.serverLevel().getGameTime();
            TaczGuns.reload(p);
        }), 30));      // (an empty m4a1 reload is about 50 ticks: at 4x it's done well inside 30)
        l.add(new Step(null, () -> PackTests.server(p -> {
            int ammo = TaczGuns.ammo(p.getMainHandItem());
            long took = p.serverLevel().getGameTime() - t0[0];
            PackTests.check("gun level reload: at gun level 750 an empty reload is done in about a quarter of the time - to the bigger magazine", ammo == GunLevel.magazine(base[0], 750) && GunLevel.hurried > n[0],
                    "ammo " + ammo + " after " + took + " ticks (normal " + base[1] + ") hurried " + (GunLevel.hurried - n[0]));
        }), 5));
        // the Bullet Element Infuser
        final net.minecraft.world.entity.LivingEntity[] foe = new net.minecraft.world.entity.LivingEntity[1];
        final float[] k = new float[1];
        l.add(new Step(null, () -> PackTests.server(p -> {
            foe[0] = PackTests.husk(p, 0, 4);
            com.xenowarriors.karma.Karma.add(p, 10000F);
            k[0] = com.xenowarriors.karma.Karma.get(p);
            n[1] = com.xenowarriors.compat.BulletInfuser.infused;
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.BULLET_INFUSER, 0);
            com.xenowarriors.compat.BulletInfuser.hit(p, foe[0]);
            boolean without = com.xenowarriors.compat.BulletInfuser.infused == n[1];
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.BULLET_INFUSER, 1);
            com.xenowarriors.compat.BulletInfuser.hit(p, foe[0]);
            boolean with = com.xenowarriors.compat.BulletInfuser.infused == n[1] + 1;
            float paid = k[0] - com.xenowarriors.karma.Karma.get(p);
            com.xenowarriors.compat.BulletInfuser.hit(p, foe[0]);                // (straight after: not again yet - a shotgun's pellets infuse once)
            boolean once = com.xenowarriors.compat.BulletInfuser.infused == n[1] + 1;
            boolean touched = foe[0].isOnFire() || foe[0].getDeltaMovement().lengthSqr() > 0.01;   // (Mikiko: fire or wind)
            PackTests.check("bullet element infuser: only with the ability; your element on the hit (Mikiko: fire or wind); 6 Karma; once per target at a time",
                    without && with && once && touched && Math.abs(paid - com.xenowarriors.compat.BulletInfuser.KARMA) < 0.01F,
                    "without " + without + " with " + with + " once " + once + " touched " + touched + " paid " + paid);
            PackTests.check("bullet element infuser: Mikiko can learn it (fire and wind)", com.xenowarriors.apl.Apl.availableTo(p, com.xenowarriors.apl.Apl.Ability.BULLET_INFUSER)
                    && com.xenowarriors.compat.BulletInfuser.elements(p).length == 2, "elements " + com.xenowarriors.compat.BulletInfuser.elements(p).length);
            com.xenowarriors.apl.Apl.setForTest(p, com.xenowarriors.apl.Apl.Ability.BULLET_INFUSER, 0);
            foe[0].discard();
            p.getInventory().clearContent();
            GunLevel.setLevel(p, 1);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        }), 10));
        l.add(new Step(null, () -> PackTests.log("done"), 5));
    }

    /** What TACZ itself says the held gun's magazine holds (through its own method - with our mixin on it). */
    static int taczMax(ItemStack g) {
        try {
            Object id = Class.forName("com.tacz.guns.api.item.IGun").getMethod("getGunId", ItemStack.class).invoke(g.getItem(), g);
            Object idx = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", net.minecraft.resources.ResourceLocation.class).invoke(null, id);
            if (!(idx instanceof java.util.Optional<?> o) || o.isEmpty()) return -2;
            Object data = o.get().getClass().getMethod("getGunData").invoke(o.get());
            Class<?> u = Class.forName("com.tacz.guns.util.AttachmentDataUtils");
            for (var m : u.getMethods()) if (m.getName().equals("getAmmoCountWithAttachment")) return (int) m.invoke(null, g, data);
            return -3;
        } catch (Throwable t) { PackTests.log("taczMax: " + t); return -1; }
    }
}
