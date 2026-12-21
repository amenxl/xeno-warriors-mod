package com.xenowarriors.network;

import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.karma.Karma;
import com.xenowarriors.party.Parties;
import com.xenowarriors.stats.Stats;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Client -> server: "show me everyone's levels and stats" (the M menu). */
public record PlayerStatsRequestPacket() {
    public static void encode(PlayerStatsRequestPacket m, FriendlyByteBuf buf) {}

    public static PlayerStatsRequestPacket decode(FriendlyByteBuf buf) {
        return new PlayerStatsRequestPacket();
    }

    public static void handle(PlayerStatsRequestPacket m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender == null) return;
        List<PlayerStatsPacket.Entry> list = new ArrayList<>();
        for (ServerPlayer p : sender.server.getPlayerList().getPlayers()) {
            int[] lv = p.getCapability(ModCapabilities.PLAYER_CHARACTER).map(d -> d.statLevel.clone()).orElse(new int[3]);
            list.add(new PlayerStatsPacket.Entry(p.getGameProfile().getName(), ModCapabilities.getType(p).getId(),
                    Stats.characterLevel(p), lv[0], lv[1], lv[2], Karma.get(p), p.getHealth(), p.getMaxHealth(),
                    p == sender, Parties.sameParty(p, sender) && p != sender, com.xenowarriors.karma.KarmaLevel.of(p)));
        }
        // you first, then your party, then everyone else by level
        list.sort((a, b) -> a.self() != b.self() ? (a.self() ? -1 : 1)
                : a.party() != b.party() ? (a.party() ? -1 : 1) : Integer.compare(b.level(), a.level()));
        var d = sender.getCapability(ModCapabilities.PLAYER_CHARACTER).resolve().orElse(null);
        float[] xp = new float[3];
        if (d != null) {
            for (com.xenowarriors.stats.Stat s : com.xenowarriors.stats.Stat.values()) {
                int i = s.ordinal();
                xp[i] = d.statLevel[i] >= com.xenowarriors.stats.Stat.MAX_LEVEL ? 1F : Math.min(1F, d.statXp[i] / s.needed(d.statLevel[i]));
            }
        }
        int uses = com.xenowarriors.karma.KarmaSensing.uses(sender);
        int pets = d == null ? 0 : d.pets.size() + d.wingPets.size();
        PlayerStatsPacket.Me me = new PlayerStatsPacket.Me(xp[0], xp[1], xp[2],
                (int) Math.round(com.xenowarriors.karma.KarmaSensing.radius(uses)), com.xenowarriors.karma.KarmaSensing.duration(uses) / 20,
                uses, d == null ? 0 : d.sealed.size(), com.xenowarriors.mikiko.HekubladeRealm.inRealm(sender),
                com.xenowarriors.mikiko.HekubladeRealm.isPrisoner(sender), pets, d == null ? 0 : d.flightTicks / 1200,
                com.xenowarriors.stats.Mining.level(sender), com.xenowarriors.stats.Mining.progress(sender),
                d == null ? 1 : d.bladeLevel, com.xenowarriors.mikiko.BladeLevel.progress(sender),
                d == null ? 0 : Math.max(0, d.realmTicks < 0 ? com.xenowarriors.mikiko.BladeLevel.maxTicks(d.bladeLevel) : d.realmTicks),
                d == null ? 0 : com.xenowarriors.mikiko.BladeLevel.maxTicks(d.bladeLevel),
                d == null ? 0 : (int) Math.max(0, d.realmCooldownUntil - sender.server.overworld().getGameTime()),
                com.xenowarriors.stats.Crafting.craftLevel(sender), com.xenowarriors.stats.Crafting.craftProgress(sender),
                com.xenowarriors.stats.Crafting.smeltLevel(sender), com.xenowarriors.stats.Crafting.smeltProgress(sender),
                com.xenowarriors.stats.Appetite.level(sender), com.xenowarriors.stats.Appetite.progress(sender),
                com.xenowarriors.stats.Building.level(sender), com.xenowarriors.stats.Building.progress(sender), idleBonds(sender, d),
                com.xenowarriors.stats.KarmaPower.level(sender), com.xenowarriors.stats.KarmaPower.progress(sender), elementDamage(sender), modLevels(sender));
        ModNetwork.sendToPlayer(new PlayerStatsPacket(list, me), sender);
    }

    /** Kingdom Keys' level (and the Karma Level it adds) and stats, DragonMineZ's share of the Karma Level: label|value pairs. */
    static String modLevels(net.minecraft.server.level.ServerPlayer p) {
        StringBuilder b = new StringBuilder();
        long[] sh = com.xenowarriors.karma.KarmaLevel.shares(p);
        if (com.xenowarriors.compat.kk.Kk.loaded() && com.xenowarriors.compat.kk.Kk.cap(p) != null) {
            b.append("KH Level|Lv ").append(com.xenowarriors.compat.kk.Kk.level(p)).append(" (+").append(com.xenowarriors.karma.KarmaLevel.fmt(sh[0])).append(" Karma Lv)");
            b.append("|KH Str / Mag / Def|").append(com.xenowarriors.compat.kk.Kk.strength(p, true)).append(" / ").append(com.xenowarriors.compat.kk.Kk.magic(p, true))
                    .append(" / ").append(com.xenowarriors.compat.kk.Kk.defense(p, true));
            b.append("|KH AP|").append(com.xenowarriors.compat.kk.Kk.maxAp(p));
        }
        if (net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) {
            if (b.length() > 0) b.append('|');
            b.append("Dragon Ball|x").append(String.format(java.util.Locale.ROOT, "%.2f", com.xenowarriors.karma.KarmaLevel.dmz(p)))
                    .append(" (+").append(com.xenowarriors.karma.KarmaLevel.fmt(sh[1])).append(" Karma Lv)");
        }
        return b.length() > 500 ? b.substring(0, 500) : b.toString();
    }

    /** Element Damage from Element Crystals (attuned): its element and its second, each "+X% (N crystals)"; empty for a show character. */
    static String elementDamage(net.minecraft.server.level.ServerPlayer p) {
        var s = com.xenowarriors.you.You.slot(p);
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (var el : new com.xenowarriors.ka.Element[]{s.element, s.element2}) {
            if (el == null) continue;
            int n = com.xenowarriors.you.YouAttune.level(p, el);
            if (b.length() > 0) b.append("|");
            b.append(el.title()).append(" +").append(n * com.xenowarriors.you.YouAttune.PER).append("% (").append(n).append("/").append(com.xenowarriors.you.YouAttune.MAX).append(" crystals)");
        }
        return b.toString();
    }

    /** Your made character's bonds with the characters whose idles it can borrow (zeros for a show character). */
    private static int[] idleBonds(net.minecraft.server.level.ServerPlayer p, com.xenowarriors.character.PlayerCharacter d) {
        var owners = com.xenowarriors.you.YouIdles.OWNERS;
        int[] out = new int[owners.length];
        if (d == null || d.getType() != com.xenowarriors.character.CharacterType.YOU) return out;
        for (int i = 0; i < owners.length; i++) out[i] = com.xenowarriors.you.YouIdles.bond(p, d.youSlot, owners[i]);
        return out;
    }
}
