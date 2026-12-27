package com.xenowarriors.you;

import com.xenowarriors.character.CharacterManager;
import com.xenowarriors.character.CharacterType;
import com.xenowarriors.character.ModCapabilities;
import com.xenowarriors.character.PlayerCharacter;
import com.xenowarriors.character.Race;
import com.xenowarriors.ka.Element;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.YouActionPacket;
import com.xenowarriors.network.YouSlotsPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The server side of the You slots screen: listing, playing, creating and deleting a player's You characters. */
public final class YouSlots {
    private YouSlots() {}

    /** (Tests) a fixed wing roll for new Demons / Artificial Demons: true = wings (null = random). */
    public static Boolean testWings;

    /** Each one's own Dragon Ball look (hair, race, colours), for its picture in the menus. */
    public static void sendDmzLooks(ServerPlayer p, PlayerCharacter d) {
        if (net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) for (int i = 0; i < YouSlot.SLOTS; i++) {
            String k = PlayerCharacter.key(CharacterType.YOU, i);
            if (!d.youSlots[i].exists() || com.xenowarriors.compat.DmzPerCharacter.isLive(p, k)) continue;
            var saved = com.xenowarriors.compat.DmzPerCharacter.saved(p, k);
            ModNetwork.sendToPlayer(new com.xenowarriors.network.YouDmzLookPacket(i, saved == null ? new net.minecraft.nbt.CompoundTag() : saved.getCompound("Character").copy()), p);
        }
    }

    public static void send(ServerPlayer p, boolean open) {
        PlayerCharacter d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).orElse(null);
        if (d == null) return;
        sendDmzLooks(p, d);
        int[] lv = new int[YouSlot.SLOTS];
        for (int i = 0; i < lv.length; i++) {
            if (!d.youSlots[i].exists()) continue;
            String k = PlayerCharacter.key(CharacterType.YOU, i);
            int[] s = d.getType() == CharacterType.YOU && d.youSlot == i ? d.statLevel : d.charStats.getCompound(k).getIntArray("lv");
            int sum = 0; for (int v : s) sum += v;
            lv[i] = com.xenowarriors.stats.Stats.fromStats(sum);
        }
        ModNetwork.sendToPlayer(new YouSlotsPacket(d.youSlots, lv, d.getType() == CharacterType.YOU ? d.youSlot : -1, open, CharacterGear.looks(p).toArray(new String[0])), p);
    }

    /** "Mikiko (Origins 1)" for a look id. */
    public static String lookName(String look) {
        CharacterType t = CharacterGear.ownerOf(look);
        if (t == null) return look;
        String[] keys = t.outfitKeys(), names = t.outfitNames();
        for (int i = 0; i < keys.length; i++) {
            String id = keys[i].isEmpty() ? t.getId() : t.getId() + "_" + keys[i];
            if (id.equals(look)) return t.getDisplayName().getString() + (i < names.length ? " (" + names[i] + ")" : "");
        }
        return t.getDisplayName().getString();
    }

    /** (Tests) tails / wings set. */
    public static int featuresSet;

    public static void act(ServerPlayer p, int action, int slot, YouSlot data) {
        PlayerCharacter d = p.getCapability(ModCapabilities.PLAYER_CHARACTER).orElse(null);
        if (d == null) return;
        if (action == YouActionPacket.OPEN) { send(p, true); return; }
        if ((action == YouActionPacket.IDLE || action == YouActionPacket.DMZ_LOOK || action == YouActionPacket.DMZ_HAIR) && slot < 0 && d.getType() == CharacterType.YOU) slot = d.youSlot;   // (Character Customization: the one you're playing)
        if (slot < 0 || slot >= YouSlot.SLOTS) return;
        String blocked = action == YouActionPacket.SKIN || action == YouActionPacket.DMZ_LOOK || action == YouActionPacket.COLOUR || action == YouActionPacket.IDLE || action == YouActionPacket.FEATURES || action == YouActionPacket.LOOK ? null : (action == YouActionPacket.PLAY || action == YouActionPacket.CREATE) && d.getType() != CharacterType.NONE ? CharacterManager.switchBlocked(p) : com.xenowarriors.journey.Journey.inRun(p) ? "You can't switch characters on a Journey" : null;
        if (blocked != null) {
            p.displayClientMessage(Component.literal(blocked).withStyle(ChatFormatting.RED), true);
            return;
        }
        switch (action) {
            case YouActionPacket.PLAY -> {
                if (d.getType() == CharacterType.YOU && d.youSlot == slot) { send(p, false); return; }   // already playing it (re-picking used to reset every cooldown)
                String key = com.xenowarriors.character.PlayerCharacter.key(CharacterType.YOU, slot);
                if (com.xenowarriors.story.BonusSends.away(p, key)) { p.displayClientMessage(Component.literal(d.youSlots[slot].name + " is away: " + com.xenowarriors.story.BonusSends.label(p, key)).withStyle(ChatFormatting.RED), true); return; }
                if (!CharacterManager.setYou(p, slot)) { if (!d.youSlots[slot].exists()) p.displayClientMessage(Component.literal("That slot is empty").withStyle(ChatFormatting.RED), true); }
                else send(p, false);
            }
            case YouActionPacket.CREATE -> {
                if (data == null) return;
                String why = check(p, d, slot, data);
                if (why != null) { p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), false); send(p, true); return; }
                YouSlot s = d.youSlots[slot];
                s.name = data.name.trim(); s.race = data.race; s.element = data.element;
                s.form = data.race == Race.SKYLANDER ? (data.form == YouSlot.FORM_SOLAR ? YouSlot.FORM_SOLAR : YouSlot.FORM_LUNAR) : YouSlot.FORM_NONE;
                s.humanForm = false;
                s.skin = YouSkins.usable(p.server, data.skin) ? data.skin : "";
                s.colour = YouSlot.validColour(data.colour);
                // only some demons are born with wings (1 in 5); a Rebringer starts with no one's blood
                s.wingless = data.race == Race.DEMON && !(testWings != null ? testWings : p.getRandom().nextFloat() < 0.2F);
                s.blood = ""; s.bloodAt = 0;
                s.dkind = Math.max(0, Math.min(2, data.dkind)); s.dface = YouSlot.validFace(data.dface); s.deye = YouSlot.validEye(data.deye); s.deyeCol = YouSlot.validColour(data.deyeCol);   // (a Distortion's kind and look)
                s.dBody = YouSlot.validColour(data.dBody); s.dArms = YouSlot.validColour(data.dArms); s.dLegs = YouSlot.validColour(data.dLegs);
                s.dHair = Math.max(0, Math.min(YouSlot.HAIRS.length - 1, data.dHair)); s.dHairColour = YouSlot.validColour(data.dHairColour);
                s.dBodyTex = YouSlot.validBodyTex(data.dBodyTex); s.dArmTex = YouSlot.validArmTex(data.dArmTex);
                s.dmzHair = data.race == Race.DISTORTION && data.dmzHair;
                s.possessing = ""; s.possEl = null; s.possLook = ""; s.dform = 0;
                d.charStats.remove(PlayerCharacter.key(CharacterType.YOU, slot));
                d.loadouts.remove(PlayerCharacter.key(CharacterType.YOU, slot));
                forgetSaves(p, PlayerCharacter.key(CharacterType.YOU, slot));
                var dk = com.xenowarriors.distortion.Distortion.kind(s);
                p.sendSystemMessage(Component.literal(dk != null ? "Created " + s.name + ", a " + dk.title + (dk == com.xenowarriors.distortion.Distortion.Kind.CASTER ? " of " + s.element.title() : "") + "."
                        : "Created " + s.name + ", a " + s.race.title + " of " + s.element.title() + ".").withStyle(st -> st.withColor(s.color())));
                CharacterManager.setYou(p, slot);
                send(p, false);
            }
            case YouActionPacket.SKIN -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                if (!YouSkins.usable(p.server, data.skin)) { p.displayClientMessage(Component.literal("That skin couldn't be used").withStyle(ChatFormatting.RED), true); return; }
                s.skin = data.skin;
                p.displayClientMessage(Component.literal(s.name + " now wears " + YouSkins.describe(s.skin) + ".").withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.COLOUR -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                s.colour = YouSlot.validColour(data.colour);
                p.displayClientMessage(Component.literal(s.name + (s.colour < 0 ? " has their element's colour again" : " has a new colour")).withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.LOOK -> {                                         // a character's outfit you were given, as a look ("" off)
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                String look = data.look == null ? "" : data.look;
                if (!look.isEmpty() && !CharacterGear.looks(p).contains(look)) { p.displayClientMessage(Component.literal("You haven't been given that outfit").withStyle(ChatFormatting.RED), true); return; }
                s.look = look;
                p.displayClientMessage(Component.literal(look.isEmpty() ? s.name + " wears their own look again" : s.name + " now looks like " + lookName(look)).withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.FEATURES -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null || !s.styleable()) return;
                if (s.featuresSet && s.restyles <= 0) {
                    p.displayClientMessage(Component.literal(s.name + "'s " + (s.foxTail() ? "tail" : "wings") + " are set - wish on the Dragon Balls to change them again").withStyle(ChatFormatting.RED), false);
                    send(p, true);
                    return;
                }
                if (s.foxTail()) { s.tail = Math.floorMod(data.tail, YouSlot.TAILS.length); s.tailColour = YouSlot.validColour(data.tailColour); s.tipColour = YouSlot.validColour(data.tipColour); }
                if (s.skyWings()) { s.wings = YouSlot.validWings(data.wings); s.wingL = YouSlot.validColour(data.wingL); s.wingR = YouSlot.validColour(data.wingR); }
                if (s.featuresSet) s.restyles--;
                s.featuresSet = true;
                featuresSet++;
                p.displayClientMessage(Component.literal(s.name + "'s " + (s.foxTail() ? "tail" : "wings") + " are set" + (s.restyles > 0 ? " (" + s.restyles + " wish" + (s.restyles == 1 ? "" : "es") + " left to change them)" : "")).withStyle(st -> st.withColor(s.color())), false);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.IDLE -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                String id = data.idle == null ? "" : data.idle;
                if (!YouIdles.allowed(p, slot, id)) {
                    p.displayClientMessage(Component.literal("Get your bond with them to " + YouIdles.NEED + " to use their idle").withStyle(ChatFormatting.RED), true);
                    return;
                }
                s.idle = id;
                p.displayClientMessage(Component.literal(id.isEmpty() ? s.name + " has no borrowed idle now"
                        : s.name + " now idles like " + CharacterType.byId(id).getDisplayName().getString()).withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.DMZ_LOOK -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) { p.displayClientMessage(Component.literal("That needs DragonMineZ").withStyle(ChatFormatting.RED), true); return; }
                s.dmzLook = data.dmzLook;
                p.displayClientMessage(Component.literal(s.name + (s.dmzLook ? " now looks like their DragonMineZ character - style them in DragonMineZ's customization" : " has their Xeno Warriors look again")).withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.DMZ_HAIR -> {
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null) return;
                if (!net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) { p.displayClientMessage(Component.literal("That needs DragonMineZ").withStyle(ChatFormatting.RED), true); return; }
                s.dmzHair = data.dmzHair;
                p.displayClientMessage(Component.literal(s.name + (s.dmzHair ? " shows their DragonMineZ hair - style it in DragonMineZ's customization" : "'s DragonMineZ hair is hidden")).withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.DLOOK -> {                                        // a Distortion's look: face, body / arms / legs colours, hair
                YouSlot s = d.youSlots[slot];
                if (!s.exists() || data == null || !s.distortion()) return;
                s.dface = YouSlot.validFace(data.dface); s.deye = YouSlot.validEye(data.deye); s.deyeCol = YouSlot.validColour(data.deyeCol);
                s.dBody = YouSlot.validColour(data.dBody); s.dArms = YouSlot.validColour(data.dArms); s.dLegs = YouSlot.validColour(data.dLegs);
                s.dHair = Math.max(0, Math.min(YouSlot.HAIRS.length - 1, data.dHair)); s.dHairColour = YouSlot.validColour(data.dHairColour);
                s.dBodyTex = YouSlot.validBodyTex(data.dBodyTex); s.dArmTex = YouSlot.validArmTex(data.dArmTex);
                s.dmzHair = data.dmzHair && net.minecraftforge.fml.ModList.get().isLoaded("dragonminez");   // (its Dragon Ball hair instead of the preset)
                p.displayClientMessage(Component.literal(s.name + "'s look is saved.").withStyle(st -> st.withColor(s.color())), true);
                CharacterManager.syncToTrackingAndSelf(p);
                send(p, true);
            }
            case YouActionPacket.DELETE -> {
                if (!d.youSlots[slot].exists()) return;
                if (d.getType() == CharacterType.YOU && d.youSlot == slot) {
                    p.displayClientMessage(Component.literal("Switch to another character before deleting this one").withStyle(ChatFormatting.RED), true);
                    return;
                }
                String key = PlayerCharacter.key(CharacterType.YOU, slot);
                if (com.xenowarriors.bot.PartyBots.bots(p).stream().anyMatch(b -> b.charKey().equals(key))) {
                    p.displayClientMessage(Component.literal(d.youSlots[slot].name + " is your bot teammate right now - dismiss them first").withStyle(ChatFormatting.RED), true);
                    return;
                }
                String name = d.youSlots[slot].name;
                d.youSlots[slot] = new YouSlot();
                d.charStats.remove(PlayerCharacter.key(CharacterType.YOU, slot));
                d.loadouts.remove(PlayerCharacter.key(CharacterType.YOU, slot));
                forgetSaves(p, PlayerCharacter.key(CharacterType.YOU, slot));
                p.sendSystemMessage(Component.literal(name + " was deleted.").withStyle(ChatFormatting.GRAY));
                send(p, true);
            }
            default -> {}
        }
    }

    /** Why a creation isn't allowed, or null. */
    /** Nothing of an old character in this slot carries over to the next one (its things are handed to you). */
    private static void forgetSaves(ServerPlayer p, String key) {
        com.xenowarriors.character.CharacterInventories.forget(p, key);
        com.xenowarriors.faction.Reputation.forget(p, key);
        com.xenowarriors.compat.DmzPerCharacter.forget(p, key);
    }

    private static String check(ServerPlayer p, PlayerCharacter d, int slot, YouSlot data) {
        if (d.youSlots[slot].exists()) return "That slot already has a character - delete it first";
        if (!YouSlot.validName(data.name.trim())) return "Names are 2-16 letters, numbers, spaces, ' - or _";
        boolean ok = false; for (Race r : Race.CREATABLE) if (r == data.race) ok = true;
        if (data.race == Race.DISTORTION) {                                    // (the Distortions section: Season 3)
            if (!com.xenowarriors.character.Seasons.unlocked(p.server, com.xenowarriors.distortion.Distortion.SEASON)) return "Distortions are Season 3 content";
            ok = true;
        }
        if (!ok) return "That isn't a race you can create";
        if (data.race == Race.ANGEL && !p.isCreative()) return "Angels are creative mode only for now";
        boolean el = false; for (Element e : data.race.elements()) if (e == data.element) el = true;
        if (!el) return "A " + data.race.title + " can't have the " + data.element.title() + " element";
        for (YouSlot s : d.youSlots) if (s.exists() && s.name.equalsIgnoreCase(data.name.trim())) return "You already have a character called " + s.name;
        return null;
    }
}
