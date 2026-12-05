package com.xenowarriors.mixin.compat;

import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * DragonMineZ's Skills menu (the user's ask, Dec 4 2026): a technique's "Cooldown: 3.0s" line also says how much of it is
 * left while it's cooling down - "Cooldown: 3.0s (1.4s left)" - for its Ki Attacks and Strike Attacks (and evasions).
 * Only that one line changes; everything else on DragonMineZ's screen is its own.
 */
@Pseudo
@Mixin(targets = "com.dragonminez.client.gui.character.SkillsMenuScreen", remap = false)
public abstract class DragonMineZSkillMenuCooldownMixin {
    private static java.lang.reflect.Field xenowarriors$selected;

    @ModifyArg(method = "renderTechniqueDetails", remap = false, require = 0, index = 2,
            at = @At(value = "INVOKE", remap = false, target = "Lcom/dragonminez/client/util/TextUtil;drawStringWithBorder(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private Component xenowarriors$cooldownLeft(Component line) {
        try {
            String label = net.minecraft.client.resources.language.I18n.get("gui.dragonminez.technique.cooldown");
            if (line == null || !line.getString().startsWith(label)) return line;
            if (xenowarriors$selected == null) { xenowarriors$selected = this.getClass().getDeclaredField("selectedSkill"); xenowarriors$selected.setAccessible(true); }
            String id = (String) xenowarriors$selected.get(this);
            var mc = net.minecraft.client.Minecraft.getInstance();
            int left = mc.player == null ? 0 : com.xenowarriors.compat.DbSkills.cooldownLeft(mc.player, id);
            if (left <= 0) return line;
            return line.copy().append(Component.literal(String.format(java.util.Locale.ROOT, " (%.1fs left)", left / 20F)).withStyle(net.minecraft.ChatFormatting.RED));
        } catch (Throwable t) { return line; }
    }
}
