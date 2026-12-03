package com.xenowarriors.client;

import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.Race;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Race passives that show on your own screen (Fox Kin's Keen nose). */
public final class RaceClient {
    private RaceClient() {}

    public static final double NOSE = 16;

    /** Playing a Fox Kin (your own; Kaeru, by her blood; a Rebringer of yours with Fox Kin blood). */
    public static boolean foxKin() {
        CharacterType t = ClientCharacterData.getLocal();
        if (t == CharacterType.KAERU) return true;
        if (t != CharacterType.YOU) return Race.of(t) == Race.FOX_KIN;
        int i = com.xenowarriors.client.you.YouClient.current;
        var all = com.xenowarriors.client.you.YouClient.slots;
        var s = i >= 0 && i < all.length ? all[i] : null;
        return s != null && (s.race == Race.FOX_KIN || (s.race == Race.REBRINGER && s.bloodRace() == Race.FOX_KIN));
    }

    /** Keen nose: a living thing near you while you sneak. */
    /** (Tests) as if sneaking (the test can't hold a key down). */
    public static boolean testSneak;

    public static boolean smells(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || e == p || !(p.isShiftKeyDown() || testSneak) || !(e instanceof LivingEntity) || e instanceof ArmorStand || e.isInvisible()) return false;
        if (e.distanceToSqr(p) > NOSE * NOSE) return false;
        return foxKin();
    }
}
