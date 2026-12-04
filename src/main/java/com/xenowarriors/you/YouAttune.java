package com.xenowarriors.you;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.ka.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * Element Attunement: using an Element Crystal of an element your own character already has (its own, or its second)
 * attunes it instead - each one +{@link #PER}% damage with that element's skills and ultimates, up to {@link #MAX}
 * crystals (+100%). After that the crystal can't be used for that element any more. Per character, in your save.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YouAttune {
    private YouAttune() {}

    public static final int MAX = 50;
    /** Percent more damage per crystal. */
    public static final int PER = 2;
    private static final String ROOT = "xw_attune";

    private static String key(Player p) { return p.getCapability(com.xenowarriors.character.ModCapabilities.PLAYER_CHARACTER).map(d -> d.key()).orElse(""); }

    public static int level(Player p, Element el) {
        if (el == null) return 0;
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(key(p)).getInt(el.id());
    }

    static void set(Player p, Element el, int n) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = pers.getCompound(ROOT);
        CompoundTag me = root.getCompound(key(p));
        me.putInt(el.id(), Math.max(0, Math.min(MAX, n)));
        root.put(key(p), me);
        pers.put(ROOT, root);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers);
    }

    /** (Tests) */
    public static void setForTest(Player p, Element el, int n) { set(p, el, n); }

    /** The damage multiplier for this element's skills (1 + 2% a crystal). */
    public static float mult(Player p, Element el) { return 1F + level(p, el) * PER / 100F; }

    /** A crystal of an element it already has: the reason it can't attune any more, or null (and with apply: attunes). */
    static String attune(ServerPlayer p, YouSlot s, Element el, boolean apply) {
        int n = level(p, el);
        if (n >= MAX) return s.name + "'s " + el.title() + " is fully attuned (" + MAX + "/" + MAX + ") - no more crystals of it";
        if (!apply) return null;
        set(p, el, n + 1);
        int c = el.color;
        p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.3F), p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.02);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1F, 0.8F + (n + 1) / (float) MAX * 0.8F);
        p.displayClientMessage(Component.literal(s.name + "'s " + el.title() + " attuned " + (n + 1) + "/" + MAX + ": +" + (n + 1) * PER + "% " + el.title() + " damage")
                .withStyle(st -> st.withColor(c)), false);
        attuned++;
        return null;
    }

    /** (Tests) crystals that attuned; hits made stronger. */
    public static int attuned, boosted;

    /** The element a created character's skill uses (null: not an element skill). */
    static Element elementOf(ServerPlayer p, String id) {
        if (id == null || !id.startsWith("you_")) return null;
        YouSlot s = You.slot(p);
        if (s == null) return null;
        return switch (id) {
            case "you_bolt2", "you_wave2" -> s.element2;
            case "you_bolt" -> YouElements.boltElement(p, s.element);
            case "you_wave", "you_storm", "you_nova", "you_eruption", "you_mantle", "you_ult_meteor", "you_ult_prison", "you_ult_dragon", "you_ult_avatar", "you_ult_cataclysm" -> s.element;
            default -> null;
        };
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (e.isCanceled() || !com.xenowarriors.combat.SkillContext.active()) return;
        if (!(com.xenowarriors.combat.SkillContext.caster() instanceof ServerPlayer p) || e.getEntity() == p) return;
        Element el = elementOf(p, com.xenowarriors.combat.SkillContext.skill());
        if (el == null) return;
        float m = mult(p, el);
        if (m <= 1F) return;
        e.setAmount(e.getAmount() * m);
        boosted++;
    }

    /** For the crystal's tooltip / screens. */
    public static Component line(Player p, Element el) {
        int n = level(p, el);
        return Component.literal(el.title() + " attunement: " + n + "/" + MAX + " (+" + n * PER + "%)").withStyle(ChatFormatting.GRAY);
    }
}
