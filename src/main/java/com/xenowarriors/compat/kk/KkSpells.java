package com.xenowarriors.compat.kk;

import com.xenowarriors.skill.Skill;
import com.xenowarriors.skill.SkillPool;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kingdom Keys' spells as Xeno Warriors skills (the user: "KH spells as skills in Character Customization"): every
 * spell you've learned in Kingdom Keys (Fire, Blizzard, Thunder, Cure... and Re:Mind's) is added to the end of your
 * skill list, in the order you learned them (so a slot keeps its skill when you learn another), to put in a slot
 * like any skill. It casts at your Kingdom Keys level of that spell (Fire, Fira, Firaga...), aimed at whoever you're
 * locked on to. Its Karma cost is the spell's MP, more for the quick ones ({@link KkMerge#spamMult}); its cooldown is
 * the spell's.
 */
public final class KkSpells {
    private KkSpells() {}

    private static final Map<String, Spell> SPELLS = new ConcurrentHashMap<>();
    private static final Map<String, List<SkillPool.Entry>> POOLS = new ConcurrentHashMap<>();
    /** (Tests) spells cast through a skill slot. */
    public static int cast;

    /** The spells they know, in the order they learned them (names like "kingdomkeys:magic_fire"). */
    @SuppressWarnings("unchecked")
    public static List<String> known(Player p) {
        Object m = Kk.call(Kk.cap(p), "getMagicsMap", new Class<?>[0]);
        if (!(m instanceof Map<?, ?> map) || map.isEmpty()) return List.of();
        List<String> l = new ArrayList<>();
        for (Object k : map.keySet()) if (k instanceof String s && magic(s) != null) l.add(s);
        return l;
    }

    /** Their skill list with their Kingdom Keys spells on the end (the same list when they know none). */
    public static List<SkillPool.Entry> with(Player p, List<SkillPool.Entry> base) {
        if (!Kk.loaded()) return base;
        List<String> k = known(p);
        if (k.isEmpty()) return base;
        String key = System.identityHashCode(base) + ":" + base.size() + ":" + String.join(",", k);
        return POOLS.computeIfAbsent(key, x -> {
            if (POOLS.size() > 256) POOLS.clear();
            List<SkillPool.Entry> l = new ArrayList<>(base);
            for (String s : k) l.add(new SkillPool.Entry(spell(s), 0, 1));
            return Collections.unmodifiableList(l);
        });
    }

    public static Spell spell(String name) { return SPELLS.computeIfAbsent(name, Spell::new); }

    /** Whether a skill id is one of these. */
    public static boolean is(String skillId) { return skillId != null && skillId.startsWith(Spell.PREFIX); }

    // ------------------------------------------------------------------ Kingdom Keys' Magic, through reflection

    private static Object registry() {
        try {
            return ((java.util.function.Supplier<?>) Class.forName("online.kingdomkeys.kingdomkeys.magic.ModMagic").getField("registry").get(null)).get();
        } catch (Throwable t) { return null; }
    }

    /** Its Magic object (null: not a spell, or Kingdom Keys missing). */
    static Object magic(String name) {
        Object reg = registry();
        if (reg == null) return null;
        try { return reg.getClass().getMethod("getValue", ResourceLocation.class).invoke(reg, new ResourceLocation(name)); }
        catch (Throwable t) { return null; }
    }

    static Object invoke(Object o, String m, Class<?>[] types, Object... args) {
        if (o == null) return null;
        try {
            Method mm = o.getClass().getMethod(m, types);
            return mm.invoke(o, args);
        } catch (Throwable t) { return null; }
    }

    /** Their level of this spell (0 = the first: Fire; 1 = Fira...). */
    public static int level(Player p, String name) {
        Object o = Kk.call(Kk.cap(p), "getMagicLevel", new Class<?>[]{ResourceLocation.class}, new ResourceLocation(name));
        return o instanceof Number n ? n.intValue() : 0;
    }

    public static final class Spell implements Skill {
        static final String PREFIX = "kk_";
        final String name, id;

        Spell(String name) {
            this.name = name;
            ResourceLocation rl = new ResourceLocation(name);
            this.id = PREFIX + (rl.getNamespace().equals(Kk.MOD) ? "" : rl.getNamespace() + "_") + rl.getPath();
        }

        public String magicName() { return name; }
        @Override public String getId() { return id; }

        private int cooldownAt(int level) {
            Object data = invoke(magic(name), "getMagicData", new Class<?>[0]);
            Object cd = invoke(data, "getCooldown", new Class<?>[]{int.class}, level);
            return cd instanceof Number n ? Math.max(5, n.intValue()) : 20;
        }

        private float costAt(Player p, int level) {
            Object c = invoke(magic(name), "getCost", new Class<?>[]{int.class, Player.class}, level, p);
            return c instanceof Number n ? n.floatValue() : 10F;
        }

        @Override public int getCooldownTicks() { return cooldownAt(0); }
        @Override public int getCooldownTicks(ServerPlayer p) { return cooldownAt(level(p, name)); }

        @Override public int getKarmaCost() { return 10; }

        /** The spell's MP as Karma: more for the quick ones; "all of it" spells (Cure: 300 MP) take what you can hold. */
        @Override public int getKarmaCost(ServerPlayer p) {
            int lv = level(p, name);
            float c = costAt(p, lv) * KkMerge.spamMult(cooldownAt(lv));
            return Math.round(Math.min(c, com.xenowarriors.karma.Karma.max(p)));
        }

        /** (Its cost is already the spell's own: no tier scaling on top.) */
        @Override public boolean unscaled(ServerPlayer p) { return true; }

        @Override public Component getName() {
            Object k = invoke(magic(name), "getTranslationKey", new Class<?>[0]);
            return k instanceof String s ? Component.translatable(s) : Component.literal(new ResourceLocation(name).getPath());
        }

        @Override public boolean use(ServerPlayer p) {
            Object m = magic(name);
            if (m == null || !known(p).contains(name)) {
                p.displayClientMessage(Component.literal("You haven't learned that spell").withStyle(net.minecraft.ChatFormatting.GRAY), true);
                return false;
            }
            if (!KhCrystals.mayCast(p, name)) return false;                          // (its element's crystal, unless you're of that element)
            LivingEntity target = com.xenowarriors.toggle.Passives.locked(p, 40);
            int lv = level(p, name);
            try {
                m.getClass().getMethod("onUse", Player.class, Player.class, int.class, LivingEntity.class).invoke(m, p, p, lv, target);
            } catch (Throwable t) {
                com.xenowarriors.XenoWarriors.LOGGER.warn("Kingdom Keys compat: casting {} failed ({})", name, t.toString());
                return false;
            }
            KkMerge.paid(p);                                                           // (its MP: the skill's Karma cost already paid it)
            cast++;
            return true;
        }
    }
}
