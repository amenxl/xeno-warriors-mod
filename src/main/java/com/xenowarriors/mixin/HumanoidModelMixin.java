package com.xenowarriors.mixin;

import com.xenowarriors.client.SkillAnimations;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds skill poses (Kishi cast, Earth Wave stomp) on top of the normal player animation. This runs at the end of
 * HumanoidModel.setupAnim, so PlayerModel still copies the pose onto the sleeves and pants
 * afterwards, and armor and the 3D details copy it from the player model.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    /** The game never resets the head's/body's roll, so tilts added by our animations would pile up frame after
     *  frame (the head slowly spinning round). Start every frame from upright. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void xenowarriors$resetRoll(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                        float netHeadYaw, float headPitch, CallbackInfo ci) {
        if ((Object) this instanceof PlayerModel<?> && entity instanceof Player) {
            HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
            m.head.zRot = 0F;
            m.hat.zRot = 0F;
            m.body.zRot = 0F;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void xenowarriors$skillPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                        float netHeadYaw, float headPitch, CallbackInfo ci) {
        Object self = this;
        // a character preview (select screen, Journey, YOU): that character standing in its own idle - nothing
        // carried over from what the player is doing right now
        if (com.xenowarriors.client.FirstPersonHead.inGui && com.xenowarriors.client.ClientCharacterData.isPreviewing()
                && com.xenowarriors.client.portrait.PortraitPoses.active == null && entity instanceof Player pp) {
            com.xenowarriors.client.PreviewPose.apply((HumanoidModel<?>) self, pp, ageInTicks);
            return;
        }
        // drawn in a menu (the inventory's preview, say): a plain standing pose, so held items and shields sit in the
        // hands - unless the screen asked for a pose of its own (portraits, the M menu, the select screen)
        boolean plainGui = com.xenowarriors.client.FirstPersonHead.inGui && com.xenowarriors.client.portrait.PortraitPoses.active == null
                && !com.xenowarriors.client.ClientCharacterData.isPreviewing()
                || com.xenowarriors.client.FirstPersonHead.inGui && com.xenowarriors.client.ClientCharacterData.standStill;   // head-shot cards
        if (plainGui) {
            if (com.xenowarriors.client.YouPortrait.shooting) neutral((HumanoidModel<?>) self);   // (a portrait picture: standing straight, looking ahead - nothing mid-move)
            else if (entity instanceof Player kp && !com.xenowarriors.client.ClientCharacterData.standStill) com.xenowarriors.client.PreviewPose.menuKeyblade((HumanoidModel<?>) self, kp, ageInTicks);   // (Kingdom Keys: a Keyblade in hand - their Keyblade pose)
            return;
        }
        if (self instanceof PlayerModel<?> && entity instanceof Player) {
            if (!SkillAnimations.apply((HumanoidModel<?>) self, entity, ageInTicks)) {
                com.xenowarriors.client.mikiko.MikikoAnimations.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.RhalixWingsClient.applyBody((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.RhalixCombatAnim.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.RhalixCombatAnim.foldArms((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                if (com.xenowarriors.client.ClientCharacterData.get((net.minecraft.client.player.AbstractClientPlayer) entity)
                        == com.xenowarriors.character.CharacterType.RHALIX) {
                    com.xenowarriors.client.RhalixHungerClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                    com.xenowarriors.client.RhalixBookIdle.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                } else if (com.xenowarriors.client.IdleBorrow.borrows((Player) entity, com.xenowarriors.character.CharacterType.RHALIX))
                    com.xenowarriors.client.RhalixBookIdle.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // (a made character borrowing his idle)
                com.xenowarriors.client.YuriLaptopIdle.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.GarryBeatbox.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.KeitaDoze.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.KaeruStretch.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.ShowIdles.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // (idles for everyone who had none)
                com.xenowarriors.client.JumpAnimations.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.party.PartyClient.applyPose((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.FoxRun.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.mikiko.BladeChannelClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.mikiko.CombatStance.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.KarmaFocusClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.ArrowPullClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.RainIdle.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.mikiko.HoodClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.mikiko.RopeBladeClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.forms.FormsFx.pose((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // weapon forms: guns, wires, umbrella
                com.xenowarriors.client.ChargePose.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.ClimbPose.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.SurfPose.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.BlockPose.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.UltimaAnim.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.HurtFlinch.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // Mikiko's / Rhalix's own getting-hurt flinch
                com.xenowarriors.client.PhoneClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.kaeru.KaeruClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);
                com.xenowarriors.client.party.ReviveClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);    // reviving someone: hand held out to them
                com.xenowarriors.client.DodgeClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);    // weaving out of a bullet's way
                com.xenowarriors.client.party.PartyClient.applyPose((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // (again, last: knocked out beats every stance above)
                com.xenowarriors.client.SenzuClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // eating a Senzu Bean, then up and ready
                com.xenowarriors.client.HangClient.apply((HumanoidModel<?>) self, (Player) entity, ageInTicks);   // hanging from a flying bot's hand / holding you
            }
        }
        // poses anyone can strike (clashing, KAs, elements, working...), players and NPCs alike
        com.xenowarriors.client.combo.ComboAnim.apply((HumanoidModel<?>) self, entity, ageInTicks);   // universal combo swings
        com.xenowarriors.client.EntityPoses.apply((HumanoidModel<?>) self, entity, ageInTicks);
        com.xenowarriors.client.vehicle.VehicleRiderPose.apply((HumanoidModel<?>) self, entity, ageInTicks);   // riding on top / hanging on
        com.xenowarriors.client.portrait.PortraitPoses.apply((HumanoidModel<?>) self, entity);   // portrait hero pose (wins)
        com.xenowarriors.client.NeckClamp.apply((HumanoidModel<?>) self, entity);   // (last: no head tipped past what a neck can do)
    }

    /** Standing straight, arms down, looking straight ahead. */
    private static void neutral(HumanoidModel<?> m) {
        for (var part : new net.minecraft.client.model.geom.ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) { part.xRot = 0F; part.yRot = 0F; part.zRot = 0F; }
        m.head.y = 0F; m.body.y = 0F; m.body.z = 0F;
        m.rightArm.y = 2F; m.leftArm.y = 2F; m.rightArm.z = 0F; m.leftArm.z = 0F;
        m.rightArm.zRot = 0.05F; m.leftArm.zRot = -0.05F;
        m.rightLeg.y = 12F; m.leftLeg.y = 12F; m.rightLeg.z = 0.1F; m.leftLeg.z = 0.1F;
        m.hat.copyFrom(m.head);
    }
}
