package com.xenowarriors.compat.kk;

import com.xenowarriors.XenoWarriors;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * With Kingdom Keys: Keyblade wielders out in the world (the plan: "very rare corrupted souls that wield Keyblades and
 * sometimes use Drive Forms" and "Keyblade-wielder NPCs, Skylanders and humans").
 * <ul>
 *   <li><b>Keyblade Souls</b>: 1 corrupted soul in {@link #SOUL_ODDS} carries a Keyblade - four times the health, harder
 *   hits. Brought below half health, it may Drive (half the time): a golden burst, then faster and stronger for 15 s.
 *   Its Keyblade drops now and then (10%).</li>
 *   <li><b>Keyblade wielders</b>: 1 fighting townsperson or Skylander in {@link #NPC_ODDS} carries a Keyblade instead
 *   of their weapon (it drops rarely, 5%).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KkWielders {
    private KkWielders() {}

    public static final int SOUL_ODDS = 100, NPC_ODDS = 30;
    private static final String TAG = "xw_kk_wield", SOUL = "xw_keyblade_soul", DROVE = "xw_keyblade_drove";
    private static final UUID HP = UUID.fromString("3c9e1a52-6b7d-4e18-9f21-7a0d5c4b3e01"), DMG = UUID.fromString("3c9e1a52-6b7d-4e18-9f21-7a0d5c4b3e02");
    /** (Tests) souls and people armed, Drives. A forced roll (null = random). */
    public static int souls, people, drives;
    public static Boolean testRoll;

    private static List<net.minecraft.world.item.Item> blades;

    /** Every Keyblade Kingdom Keys has (not its Organization weapons). */
    static List<net.minecraft.world.item.Item> blades() {
        if (blades == null) {
            blades = new ArrayList<>();
            for (var it : ForgeRegistries.ITEMS) {
                var id = ForgeRegistries.ITEMS.getKey(it);
                if (id == null || !id.getNamespace().equals(Kk.MOD)) continue;
                if (it.getClass().getName().endsWith(".KeybladeItem")) blades.add(it);
            }
        }
        return blades;
    }

    public static boolean keybladeSoul(LivingEntity e) { return e.getPersistentData().getBoolean(SOUL); }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !Kk.loaded() || !(e.getEntity() instanceof Mob m)) return;
        boolean soul = m instanceof com.xenowarriors.corrupted.CorruptedSoulEntity;
        boolean person = (m instanceof com.xenowarriors.npc.HumanNpcEntity h && h.fighter() && !h.possessed() && !com.xenowarriors.npc.Seedlings.trader(h))
                || m instanceof com.xenowarriors.npc.SkylanderEntity;
        if (!soul && !person || soul && m.hasCustomName()) return;              // (a soul with a name is somebody's boss: it keeps its health and name; story people: HumanNpcEntity.makeStoryFighter)
        if (m.getPersistentData().getBoolean(TAG)) return;
        m.getPersistentData().putBoolean(TAG, true);
        boolean roll = testRoll != null ? testRoll : m.getRandom().nextInt(soul ? SOUL_ODDS : NPC_ODDS) == 0;
        if (!roll || blades().isEmpty()) return;
        arm(m, soul);
    }

    /** Gives one a Keyblade (a soul: a Keyblade Soul). */
    public static void arm(Mob m, boolean soul) {
        if (blades().isEmpty()) return;
        m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(blades().get(m.getRandom().nextInt(blades().size()))));
        m.setDropChance(EquipmentSlot.MAINHAND, soul ? 0.10F : 0.05F);
        var dmg = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null && dmg.getModifier(DMG) == null) dmg.addPermanentModifier(new AttributeModifier(DMG, "Keyblade", soul ? 4 : 3, AttributeModifier.Operation.ADDITION));
        if (soul) {
            m.getPersistentData().putBoolean(SOUL, true);
            var hp = m.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null && hp.getModifier(HP) == null) hp.addPermanentModifier(new AttributeModifier(HP, "Keyblade Soul", 3.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            m.setHealth(m.getMaxHealth());
            m.setCustomName(Component.literal("Keyblade Soul"));
            souls++;
        } else people++;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity m = e.getEntity();
        if (m.level().isClientSide || !keybladeSoul(m) || m.getPersistentData().getBoolean(DROVE)) return;
        if (m.getHealth() - e.getAmount() > m.getMaxHealth() / 2F) return;
        m.getPersistentData().putBoolean(DROVE, true);                       // (one chance a fight)
        if (testRoll == null && m.getRandom().nextBoolean()) return;
        drive(m);
    }

    /** A Keyblade Soul's Drive: a golden burst, then faster and stronger for 15 s. */
    public static void drive(LivingEntity m) {
        m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
        m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
        m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
        if (m.level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 0.6, m.getZ(), 40, 0.4, 0.5, 0.4, 0.15);
            l.sendParticles(ParticleTypes.FLASH, m.getX(), m.getY() + 0.6, m.getZ(), 1, 0, 0, 0, 0);
            l.playSound(null, m.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1F, 1.3F);
        }
        drives++;
    }
}
