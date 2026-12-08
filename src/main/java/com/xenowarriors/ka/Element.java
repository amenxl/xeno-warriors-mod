package com.xenowarriors.ka;

/** Elements: the everyday powers. Very common in townsfolk, fairly common in Skylanders, nearly every corrupted soul. */
public enum Element {
    FIRE(0xFF6A1F, 15), WATER(0x3A8DFF, 12), EARTH(0x8B6B3E, 18), ICE(0xA8E8FF, 15), LIGHTNING(0xFFF15A, 18),
    WIND(0xCFFFE8, 12), SOUND(0xE07CFF, 15), LIGHT(0xFFFDE0, 15), CRYSTAL(0x8FD3FF, 18), CLOUD(0xE6E6F0, 14),
    PLANT(0x4CC34C, 15), METAL(0xB8BCC6, 16), SMOKE(0x5A5A5A, 14), SHADOW(0x2A1036, 16), CORRUPTION(0x8A3CC8, 18),
    POISON(0x7ACC2A, 14), VOID(0x120018, 25),
    /** (Rhalix's and Kyrie's elements: a Skylander of yours can be born to them - with the Lunar path and both, Moon Fall.) */
    GRAVITY(0x8A4FD8, 18), MOON(0xD8DEF4, 16);

    public final int color, karma;

    Element(int color, int karma) { this.color = color; this.karma = karma; }

    private final String id = name().toLowerCase(java.util.Locale.ROOT);   // (worked out once: it's looked up for every mob, every tick)

    public String id() { return id; }

    public String title() { return name().charAt(0) + name().substring(1).toLowerCase(); }

    private static final java.util.Map<String, Element> BY_ID = new java.util.HashMap<>();
    static { for (Element e : values()) BY_ID.put(e.id, e); }

    public static Element byId(String id) { return id == null || id.isEmpty() ? null : BY_ID.get(id); }

    public static final Element[] HUMAN = {FIRE, WATER, EARTH, ICE, LIGHTNING, SOUND, PLANT, METAL, SMOKE};
    public static final Element[] SKYLANDER = {WIND, LIGHT, CRYSTAL, CLOUD, ICE, LIGHTNING};
    /** What a Skylander of yours may be born to: theirs, and the royal elements - Gravity and Moon. */
    public static final Element[] SKYLANDER_YOU = {WIND, LIGHT, CRYSTAL, CLOUD, ICE, LIGHTNING, GRAVITY, MOON};
    public static final Element[] CSOUL = {SHADOW, CORRUPTION, POISON, FIRE};
}
