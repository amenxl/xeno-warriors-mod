package com.xenowarriors.client;

import com.xenowarriors.character.CharacterType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Character previews (the select screen, Journey, the YOU screens) draw the local player as another character. They
 * used to carry over everything the player had on right now - their armor, what's in their hands, the swing, walk,
 * Epic Fight animation and whatever idle the current character was doing - so every character in the list wore your
 * armor and did your current character's animation. While a preview is drawn the player's armor and hands are emptied
 * (put straight back afterwards; nothing is sent anywhere) and the model is set to a clean standing pose with that
 * character's own idle.
 */
public final class PreviewPose {
    private static ItemStack[] saved;          // armor 0-3, main hand, off hand
    private static int savedSlot = -1;
    private static float attack, attackO;
    private static boolean swinging;
    /** Kingdom Keys: the Drive Form the player was in (its look is taken off previews too), or null */
    private static String drive;
    /** (tests) what the last preview frame looked like: items left on, poses applied. */
    public static int lastItemsOn = -1;
    public static String lastIdle = "";

    private PreviewPose() {}

    /** Empties the local player's armor and hands for the preview. */
    static void strip() {
        Player p = Minecraft.getInstance().player;
        if (p == null || saved != null) return;
        Inventory inv = p.getInventory();
        saved = new ItemStack[6];
        for (int i = 0; i < 4; i++) { saved[i] = inv.armor.get(i); inv.armor.set(i, ItemStack.EMPTY); }
        savedSlot = inv.selected;
        boolean keepBlade = false;                                                  // (your own character in the menu holding a Keyblade: it stays - their Keyblade pose)
        if (Inventory.isHotbarSlot(savedSlot) && com.xenowarriors.compat.kk.Kk.loaded() && com.xenowarriors.compat.kk.Kk.isKeyblade(inv.items.get(savedSlot))
                && p instanceof net.minecraft.client.player.AbstractClientPlayer cp && ClientCharacterData.previewType() == ClientCharacterData.realType(cp) && ClientCharacterData.previewType() != CharacterType.NONE) keepBlade = true;
        if (Inventory.isHotbarSlot(savedSlot) && !keepBlade) { saved[4] = inv.items.get(savedSlot); inv.items.set(savedSlot, ItemStack.EMPTY); }
        saved[5] = inv.offhand.get(0); inv.offhand.set(0, ItemStack.EMPTY);
        attack = p.attackAnim; attackO = p.oAttackAnim; swinging = p.swinging;
        p.attackAnim = 0F; p.oAttackAnim = 0F; p.swinging = false;
        // (every character in the select screen wore your Drive Form: Kingdom Keys draws it off the player's own data)
        if (com.xenowarriors.compat.kk.Kk.loaded() && com.xenowarriors.compat.kk.Kk.inDrive(p)) {
            drive = com.xenowarriors.compat.kk.Kk.drive(p);
            com.xenowarriors.compat.kk.Kk.call(com.xenowarriors.compat.kk.Kk.cap(p), "setActiveDriveForm", new Class<?>[]{String.class}, "kingdomkeys:none");
        }
        int on = 0;
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values())
            if (!p.getItemBySlot(s).isEmpty()) on++;
        lastItemsOn = on;
    }

    /** Puts everything back exactly as it was. */
    static void restore() {
        Player p = Minecraft.getInstance().player;
        ItemStack[] s = saved;
        saved = null;
        if (p == null || s == null) return;
        Inventory inv = p.getInventory();
        for (int i = 0; i < 4; i++) inv.armor.set(i, s[i]);
        if (s[4] != null && Inventory.isHotbarSlot(savedSlot)) inv.items.set(savedSlot, s[4]);
        inv.offhand.set(0, s[5]);
        p.attackAnim = attack; p.oAttackAnim = attackO; p.swinging = swinging;
        if (drive != null) {
            com.xenowarriors.compat.kk.Kk.call(com.xenowarriors.compat.kk.Kk.cap(p), "setActiveDriveForm", new Class<?>[]{String.class}, drive);
            drive = null;
        }
    }

    /**
     * A clean standing pose (no walk, swing, crouch, ride or held-item arms left over from the player's real state)
     * plus the previewed character's own idle. The head keeps following the mouse.
     */
    public static void apply(HumanoidModel<?> m, Player p, float age) {
        m.crouching = false;
        m.riding = false;
        m.body.setPos(0F, 0F, 0F); m.body.setRotation(0F, 0F, 0F);
        m.head.setPos(0F, 0F, 0F); m.head.zRot = 0F;
        m.hat.copyFrom(m.head);
        m.rightArm.setPos(-5F, 2F, 0F); m.leftArm.setPos(5F, 2F, 0F);
        m.rightLeg.setPos(-1.9F, 12F, 0.1F); m.leftLeg.setPos(1.9F, 12F, 0.1F);
        m.rightLeg.setRotation(0F, 0F, 0F); m.leftLeg.setRotation(0F, 0F, 0F);
        // vanilla's resting arm sway
        float sway = Mth.cos(age * 0.09F) * 0.05F + 0.05F, lift = Mth.sin(age * 0.067F) * 0.05F;
        m.rightArm.setRotation(lift, 0F, sway);
        m.leftArm.setRotation(-lift, 0F, -sway);
        CharacterType t = p instanceof net.minecraft.client.player.AbstractClientPlayer cp ? ClientCharacterData.get(cp) : CharacterType.NONE;
        String idle = "stand";
        if (com.xenowarriors.compat.kk.Kk.loaded() && com.xenowarriors.compat.kk.Kk.isKeyblade(p.getMainHandItem())) {
            idle = "keyblade_" + keybladePose(m, t, age);
        } else if (t == CharacterType.RHALIX && !ClientCharacterData.standStill) {
            // Rhalix stands with his arms folded
            float breathe = Mth.sin(age * 0.08F) * 0.02F;
            m.rightArm.setRotation(-0.95F + breathe, -0.62F, 0.12F);
            m.leftArm.setRotation(-1.05F + breathe, 0.62F, -0.12F);
            idle = "fold";
        } else {
            // everyone else: a slow breath
            m.body.xRot = Mth.sin(age * 0.05F) * 0.012F;
        }
        lastIdle = t.name() + ":" + idle;
    }

    /** (Tests) the last Keyblade pose drawn in a menu ("" none). */
    public static String lastKeyblade = "";

    /** In a menu (the stats screen, the inventory): holding a Keyblade, they stand in their character's Keyblade pose. */
    public static void menuKeyblade(HumanoidModel<?> m, Player p, float age) {
        if (!com.xenowarriors.compat.kk.Kk.loaded() || !com.xenowarriors.compat.kk.Kk.isKeyblade(p.getMainHandItem())) return;
        CharacterType t = p instanceof net.minecraft.client.player.AbstractClientPlayer cp ? ClientCharacterData.get(cp) : CharacterType.NONE;
        if (t == CharacterType.NONE) return;
        lastKeyblade = t.name() + ":" + keybladePose(m, t, age);
    }

    /** (Kingdom Keys) Each character's way of standing with a Keyblade in the menu. */
    public static final String[] KEYBLADE_POSES = {"ready", "shoulder", "point", "planted", "reverse"};

    static int keybladeStyle(CharacterType t) {
        return switch (t) {
            case MIKIKO, SAM, STEVIE, GARRY, FOX_GIRL, KID_GOKU -> 0;       // Sora's ready stance
            case RHALIX, MAX, ZACK, KAITLYN, AVA, CHASE -> 1;                // over the shoulder
            case KYRIE, ZANE, TECHNICA, ATHREA, RANREA, KYLE -> 2;           // pointed at you
            case LOGAN, ULTIMA, SENJU, SAINEA, KOIXEA, KEITA -> 3;           // planted, both hands on it
            case KILL, AIONI, LEXY, PERSEPHONE, DEMON_BARRY, YURI -> 4;      // held low, reversed
            default -> Math.floorMod(t.ordinal(), KEYBLADE_POSES.length);
        };
    }

    /** Poses the model with a Keyblade in hand (its character's style); returns the style's name. */
    static String keybladePose(HumanoidModel<?> m, CharacterType t, float age) {
        float b = Mth.sin(age * 0.08F) * 0.03F;
        int style = keybladeStyle(t);
        switch (style) {
            case 0 -> { m.rightArm.setRotation(-0.85F + b, -0.35F, 0.25F); m.leftArm.setRotation(-0.55F + b, 0.45F, -0.1F);
                m.rightLeg.setRotation(-0.12F, 0F, 0.08F); m.leftLeg.setRotation(0.16F, 0F, -0.08F); m.body.xRot = 0.06F; }
            case 1 -> { m.rightArm.setRotation(-2.65F + b, -0.45F, 0.05F); m.leftArm.setRotation(-0.1F, 0F, -0.45F); m.head.yRot += 0.15F; }
            case 2 -> { m.rightArm.setRotation(-1.5F + b, 0.08F, 0F); m.leftArm.setRotation(0.35F, 0F, -0.2F); m.body.xRot = 0.03F;
                m.rightLeg.setRotation(-0.1F, 0F, 0.05F); m.leftLeg.setRotation(0.12F, 0F, -0.05F); }
            case 3 -> { m.rightArm.setRotation(-0.42F + b, -0.32F, 0F); m.leftArm.setRotation(-0.42F + b, 0.38F, 0F); m.head.xRot += 0.12F;
                m.rightLeg.setRotation(0F, 0F, 0.07F); m.leftLeg.setRotation(0F, 0F, -0.07F); }
            default -> { m.rightArm.setRotation(-0.3F + b, 0.55F, 0.35F); m.leftArm.setRotation(-0.2F, 0F, -0.25F); m.body.xRot = 0.04F; m.head.yRot -= 0.1F; }
        }
        m.hat.copyFrom(m.head);
        return KEYBLADE_POSES[style];
    }
}
