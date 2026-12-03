package com.xenowarriors.client;

import com.xenowarriors.party.SenzuRevive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Eating a Senzu Bean instead of going down: on one knee, hand to the mouth, chewing - then a jump up, landing in a
 * fighting stance (fists up). For players and bots (their stand-in player has its own uuid).
 */
public final class SenzuClient {
    private SenzuClient() {}

    private static final Map<UUID, Long> START = ClientReset.perLife(new HashMap<>());

    public static void start(int id) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity e = level.getEntity(id);
        if (e == null) return;
        UUID key = e instanceof com.xenowarriors.bot.PartyBotEntity b ? com.xenowarriors.client.bot.BotAvatar.uuidFor(b) : e.getUUID();
        START.put(key, level.getGameTime());
        com.xenowarriors.client.party.PartyClient.setKnockedOut(key, 0);           // (not lying there any more: eating)
        if (e instanceof com.xenowarriors.bot.PartyBotEntity) com.xenowarriors.client.party.PartyClient.setKnockedOut(e.getUUID(), 0);
    }

    /** Ticks into it (with the partial tick), or -1 when not eating / jumping up. */
    static float time(Player p) {
        Long s = START.get(p.getUUID());
        var level = Minecraft.getInstance().level;
        if (s == null || level == null) return -1;
        float t = level.getGameTime() - s + Minecraft.getInstance().getFrameTime();
        if (t > SenzuRevive.EAT + SenzuRevive.READY + 2 || t < -2) { START.remove(p.getUUID()); return -1; }
        return Math.max(0, t);
    }

    public static boolean active(Player p) { return time(p) >= 0; }

    private static float smooth(float x) { x = Mth.clamp(x, 0F, 1F); return x * x * (3F - 2F * x); }

    public static void apply(HumanoidModel<?> m, Player p, float age) {
        float t = time(p);
        if (t < 0) return;
        boolean right = p.getMainArm() == HumanoidArm.RIGHT;
        var main = right ? m.rightArm : m.leftArm;
        var off = right ? m.leftArm : m.rightArm;
        float side = right ? 1F : -1F;
        if (t < SenzuRevive.EAT) {                                              // on one knee, the bean to the mouth, chewing
            float in = smooth(t / 4F);
            float chew = Mth.sin(t * 1.6F) * 0.08F;
            m.body.xRot = 0.25F * in;
            m.rightLeg.xRot = -1.05F * in; m.rightLeg.yRot = 0F; m.rightLeg.zRot = 0.05F;
            m.leftLeg.xRot = 1.2F * in; m.leftLeg.yRot = 0F; m.leftLeg.zRot = -0.05F;
            main.xRot = Mth.lerp(in, main.xRot, -2.05F); main.yRot = -0.55F * side; main.zRot = 0F;   // (hand at the mouth)
            off.xRot = -0.7F * in; off.yRot = 0.35F * side; off.zRot = 0.1F * side;                  // (the other on the knee)
            m.head.xRot = 0.15F + chew; m.head.yRot = 0F; m.head.zRot = 0F;
            LimbBend.extraElbows(p, right ? -1.2F * in : 0F, right ? 0F : -1.2F * in);
        } else {                                                                // up and ready: fists up, feet apart
            float u = smooth((t - SenzuRevive.EAT) / 4F) * smooth((SenzuRevive.EAT + SenzuRevive.READY - t) / 4F);
            m.body.xRot = Mth.lerp(u, m.body.xRot, 0.08F);
            m.rightArm.xRot = Mth.lerp(u, m.rightArm.xRot, -1.25F); m.rightArm.yRot = Mth.lerp(u, m.rightArm.yRot, -0.35F); m.rightArm.zRot = Mth.lerp(u, m.rightArm.zRot, 0.1F);
            m.leftArm.xRot = Mth.lerp(u, m.leftArm.xRot, -1.45F); m.leftArm.yRot = Mth.lerp(u, m.leftArm.yRot, 0.45F); m.leftArm.zRot = Mth.lerp(u, m.leftArm.zRot, -0.1F);
            m.rightLeg.zRot = Mth.lerp(u, m.rightLeg.zRot, 0.16F); m.leftLeg.zRot = Mth.lerp(u, m.leftLeg.zRot, -0.16F);
            m.head.xRot = Mth.lerp(u, m.head.xRot, -0.05F);
            LimbBend.extraElbows(p, -1.3F * u, -1.3F * u);
        }
        m.hat.copyFrom(m.head);
    }
}
