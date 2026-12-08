package com.xenowarriors.bot;

import com.xenowarriors.XenoWarriors;
import com.xenowarriors.network.ModNetwork;
import com.xenowarriors.network.RequestsPacket;
import com.xenowarriors.party.Bonds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * The phone's Requests app: your bots ask you for things (one request each at a time). Bring the items, open the app and
 * press Give: they're taken out of your inventory and handed over - and used up right away (they never land in the
 * bot's bag, so they can't be taken back out and given again). Each request grows your bond with that character - the
 * big ones a lot - and then that character waits a while (longer after a bigger one) before asking for something new.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotItemRequests {
    private BotItemRequests() {}

    static final String KEY = "xw_requests";
    /** The tiers: Small, Medium, Big, Huge. */
    public static final String[] TIER = {"Small", "Medium", "Big", "Huge"};
    /** Bond levels a finished request is worth (bond XP for that many levels, from where you are now). */
    public static final int[] BOND_LEVELS = {2, 4, 6, 8};
    /** Handing a request to a bot: the bond you need with it, and how long it takes them (minutes, by tier). */
    public static final int HANDOFF_BOND = 30;
    public static final int[] HELP_MIN = {2, 4, 6, 10};
    /** (Tests) requests bots took on, and got done. */
    public static int handedOff, helped;
    /** The wait before that character asks again, by tier (minutes). */
    public static final int[] COOLDOWN_MIN = {10, 20, 45, 90};
    /** Declining one: a short wait before they ask for something else (minutes). */
    public static final int DECLINE_MIN = 5;
    /** How often (ticks) a bot out with you thinks of asking, and the chance it does. */
    static final int THINK = 20 * 30; static final float ASK = 0.35F;
    /** At most this many open requests at once. */
    public static final int MAX_OPEN = 6;

    record Want(Item item, int n) {}
    static final Want[][] POOL = {
            {new Want(Items.BREAD, 8), new Want(Items.COOKED_BEEF, 8), new Want(Items.ARROW, 32), new Want(Items.TORCH, 32), new Want(Items.OAK_LOG, 32),
             new Want(Items.APPLE, 6), new Want(Items.COOKED_CHICKEN, 8), new Want(Items.COAL, 16), new Want(Items.STRING, 12), new Want(Items.LEATHER, 8),
             new Want(Items.WHEAT, 24), new Want(Items.SUGAR_CANE, 16)},
            {new Want(Items.IRON_INGOT, 12), new Want(Items.GOLD_INGOT, 8), new Want(Items.REDSTONE, 32), new Want(Items.LAPIS_LAZULI, 24), new Want(Items.BOOK, 8),
             new Want(Items.GLOWSTONE_DUST, 16), new Want(Items.GOLDEN_CARROT, 8), new Want(Items.ENDER_PEARL, 4), new Want(Items.SLIME_BALL, 8), new Want(Items.EMERALD, 6),
             new Want(Items.CAKE, 1), new Want(Items.COPPER_INGOT, 32)},
            {new Want(Items.DIAMOND, 5), new Want(Items.GOLDEN_APPLE, 3), new Want(Items.BLAZE_ROD, 8), new Want(Items.OBSIDIAN, 16), new Want(Items.ENDER_PEARL, 12),
             new Want(Items.AMETHYST_SHARD, 24), new Want(Items.EMERALD, 24), new Want(Items.EXPERIENCE_BOTTLE, 16), new Want(Items.GHAST_TEAR, 3)},
            {new Want(Items.DIAMOND, 16), new Want(Items.NETHERITE_INGOT, 1), new Want(Items.TOTEM_OF_UNDYING, 1), new Want(Items.ENCHANTED_GOLDEN_APPLE, 1),
             new Want(Items.NETHERITE_SCRAP, 4), new Want(Items.DIAMOND_BLOCK, 3), new Want(Items.HEART_OF_THE_SEA, 1), new Want(Items.ELYTRA, 1)}
    };

    /** (Tests) */
    public static int fulfilled, asked;

    private static CompoundTag root(Player p) {
        CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!pers.contains(KEY)) { pers.put(KEY, new CompoundTag()); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
        return pers.getCompound(KEY);
    }

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    /** A tier for this bond: the closer you are, the bigger the things they'll ask you for. */
    static int rollTier(ServerPlayer p, int bond) {
        float r = p.getRandom().nextFloat();
        float huge = 0.04F + bond * 0.0011F, big = 0.12F + bond * 0.0015F, med = 0.32F;
        if (r < huge) return 3;
        if (r < huge + big) return 2;
        if (r < huge + big + med) return 1;
        return 0;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 100 == 13) helpers(p);
        if (p.tickCount % THINK != 0) return;
        think(p, false);
    }

    /** Each bot out with you that isn't waiting may ask for something. */
    static void think(ServerPlayer p, boolean always) {
        CompoundTag r = root(p);
        int open = 0;
        for (String k : r.getAllKeys()) if (r.getCompound(k).getBoolean("open")) open++;
        long t = now(p);
        for (PartyBotEntity b : PartyBots.bots(p)) {
            if (open >= MAX_OPEN) return;
            if (b.downed() || b.getTags().contains(com.xenowarriors.story.StoryRun.BOT_TAG)) continue;
            String key = b.charKey();
            CompoundTag q = r.getCompound(key);
            if (q.getBoolean("open") || t < q.getLong("until")) continue;
            if (!always && p.getRandom().nextFloat() >= ASK) continue;
            int tier = rollTier(p, Bonds.level(p, key));
            Want w = POOL[tier][p.getRandom().nextInt(POOL[tier].length)];
            CompoundTag n = new CompoundTag();
            if (b.character() == com.xenowarriors.character.CharacterType.ZANE && ZaneCrystals.season(p) && p.getRandom().nextFloat() < ZaneCrystals.CRYSTAL_ASK) {
                tier = 2;                                                        // (Zane: crystals - the ones the Spell Casters drop)
                w = new Want(com.xenowarriors.you.YouItems.ELEMENT_CRYSTAL.get(), 1 + p.getRandom().nextInt(3));
                n.putString("el", ZaneCrystals.requestElement(p).id());
            }
            n.putBoolean("open", true);
            n.putString("item", ForgeRegistries.ITEMS.getKey(w.item()).toString());
            n.putInt("n", w.n());
            n.putInt("tier", tier);
            n.putString("type", b.character().getId());
            n.putString("name", b.label().getString());
            r.put(key, n);
            open++; asked++;
            p.displayClientMessage(Component.literal("📋 " + b.label().getString() + " has a " + TIER[tier].toLowerCase() + " request for you (Phone > Requests)")
                    .withStyle(tier >= 2 ? ChatFormatting.GOLD : ChatFormatting.AQUA), false);
            if (com.xenowarriors.item.PhoneSettings.alerts(p) && com.xenowarriors.item.PhoneSettings.get(p, com.xenowarriors.item.PhoneSettings.VOLUME) > 0)   // (phone Settings: request alerts on, not silent - in your ringtone's sound)
                p.playNotifySound(com.xenowarriors.item.PhoneSettings.tone(p).sound(), SoundSource.PLAYERS,
                        0.6F * (com.xenowarriors.item.PhoneSettings.VOLUME_MULT[com.xenowarriors.item.PhoneSettings.get(p, com.xenowarriors.item.PhoneSettings.VOLUME)]), 1.4F);
        }
    }

    private static Item item(CompoundTag q) {
        Item i = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(q.getString("item")));
        return i == null ? Items.AIR : i;
    }

    /** Plain stacks of it (not renamed or enchanted: your own special things are never taken) - an Element Crystal: of that element. */
    public static boolean plain(ItemStack s, Item i, com.xenowarriors.ka.Element el) {
        return s.is(i) && !s.hasCustomHoverName() && !s.isEnchanted() && (el == null || com.xenowarriors.you.YouItems.element(s) == el);
    }

    public static int have(ServerPlayer p, Item i) { return have(p, i, null); }

    public static int have(ServerPlayer p, Item i, com.xenowarriors.ka.Element el) {
        int c = 0;
        for (ItemStack s : p.getInventory().items) if (plain(s, i, el)) c += s.getCount();
        for (ItemStack s : p.getInventory().offhand) if (plain(s, i, el)) c += s.getCount();
        return c + com.xenowarriors.compat.MissionBag.count(p, s -> plain(s, i, el));   // (the party's Mission Bag counts as yours)
    }

    /** What your open requests are still short of: {item, element (or null), how many more, who asked}. */
    public static List<Object[]> shortfalls(ServerPlayer p) {
        List<Object[]> out = new ArrayList<>();
        CompoundTag r = root(p);
        for (String k : r.getAllKeys()) {
            CompoundTag q = r.getCompound(k);
            if (!q.getBoolean("open")) continue;
            Item i = item(q);
            if (i == Items.AIR) continue;
            int gap = q.getInt("n") - have(p, i, el(q));
            if (gap > 0) out.add(new Object[]{i, el(q), gap, q.getString("name") + "'s request"});
        }
        return out;
    }

    /** Takes n of it out of the inventory (plain stacks only). */
    static void take(ServerPlayer p, Item i, com.xenowarriors.ka.Element el, int n) {
        int left = n;
        for (List<ItemStack> list : List.of(p.getInventory().items, p.getInventory().offhand))
            for (ItemStack s : list) {
                if (left <= 0) break;
                if (!plain(s, i, el)) continue;
                int t = Math.min(left, s.getCount());
                s.shrink(t); left -= t;
            }
        if (left > 0) com.xenowarriors.compat.MissionBag.take(p, s -> plain(s, i, el), left);   // (the rest from the Mission Bag)
        p.getInventory().setChanged();
        p.containerMenu.broadcastChanges();
    }

    private static com.xenowarriors.ka.Element el(CompoundTag q) { return com.xenowarriors.ka.Element.byId(q.getString("el")); }

    private static ItemStack shown(CompoundTag q) { var e = el(q); return e != null ? com.xenowarriors.you.YouItems.crystal(e) : new ItemStack(item(q)); }

    /** The app's list: open requests first, then who's waiting and for how long. */
    public static void open(ServerPlayer p) {
        CompoundTag r = root(p);
        long t = now(p);
        List<RequestsPacket.Entry> out = new ArrayList<>(ZaneCrystals.entries(p)), waiting = new ArrayList<>();
        out.addAll(SkyRoundOrders.entries(p));                                    // (Yuri / Technica: Sky Rounds)   // (Zane's crystal work first, when it's open to you)
        for (String k : r.getAllKeys()) {
            CompoundTag q = r.getCompound(k);
            if (q.getBoolean("open")) {
                Item i = item(q);
                if (q.contains("helper")) {                                          // (a bot's on it: no buttons, when it'll be done)
                    int m = (int) Math.max(1, (q.getLong("helpDone") - t) / 1200 + 1);
                    out.add(new RequestsPacket.Entry(k, q.getString("type"), q.getString("name") + " - " + q.getString("helperName") + " is on it (~" + m + "m)", shown(q), q.getInt("n"), q.getInt("tier"), -1, -1));
                } else out.add(new RequestsPacket.Entry(k, q.getString("type"), q.getString("name"), shown(q), q.getInt("n"), q.getInt("tier"), have(p, i, el(q)), -1));
            } else if (t < q.getLong("until") && !q.getString("name").isEmpty()) {
                waiting.add(new RequestsPacket.Entry(k, q.getString("type"), q.getString("name"), ItemStack.EMPTY, 0, 0, 0, (int) Math.ceil((q.getLong("until") - t) / 1200.0)));
            }
        }
        out.addAll(waiting);
        out.addAll(com.xenowarriors.faction.FactionRequests.entries(p));          // (the factions' requests)
        ModNetwork.sendToPlayer(new RequestsPacket(out), p);
    }

    /** Give: takes the items from your inventory, hands them over (used up at once) and grows the bond. */
    public static boolean fulfill(ServerPlayer p, String key) {
        if (key.startsWith(SkyRoundOrders.PREFIX)) return SkyRoundOrders.serve(p, key);   // (Sky Rounds from Yuri / Technica)
        if (key.startsWith("zane:")) return ZaneCrystals.serve(p, key);          // (Zane's crystal work)
        CompoundTag r = root(p);
        CompoundTag q = r.getCompound(key);
        if (!q.getBoolean("open")) return false;
        Item i = item(q);
        int n = q.getInt("n"), tier = Math.max(0, Math.min(3, q.getInt("tier")));
        if (i == Items.AIR || have(p, i, el(q)) < n) {
            p.displayClientMessage(Component.literal("You don't have enough yet").withStyle(ChatFormatting.RED), true);
            open(p);
            return false;
        }
        take(p, i, el(q), n);
        // bond: that many levels' worth from where you are now
        int lv = Bonds.level(p, key);
        float xp = 0;
        for (int k = 0; k < BOND_LEVELS[tier]; k++) xp += Bonds.needed(Math.min(Bonds.MAX - 1, lv + k));
        Bonds.addXp(p, key, xp);
        q.putBoolean("open", false);
        q.putLong("until", now(p) + COOLDOWN_MIN[tier] * 1200L);
        r.put(key, q);
        fulfilled++;
        String name = q.getString("name");
        PartyBotEntity bot = null;
        for (PartyBotEntity b : PartyBots.bots(p)) if (b.charKey().equals(key)) bot = b;
        if (bot != null && bot.level() instanceof net.minecraft.server.level.ServerLevel l) {
            bot.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            bot.getLookControl().setLookAt(p);
            l.sendParticles(ParticleTypes.HEART, bot.getX(), bot.getY() + bot.getBbHeight() + 0.3, bot.getZ(), 4 + tier * 3, 0.4, 0.3, 0.4, 0);
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), tier >= 2 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.1F);
        p.displayClientMessage(Component.literal("✔ " + name + " got " + n + " " + shown(q).getHoverName().getString() + " - thank you! (bond +" + BOND_LEVELS[tier] + " level" + (BOND_LEVELS[tier] > 1 ? "s" : "") + "' worth)")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        open(p);
        return true;
    }

    /** The bot you're closest to (bond {@value #HANDOFF_BOND}+) who isn't the one asking - null if nobody. */
    public static PartyBotEntity helperFor(ServerPlayer p, String key) {
        PartyBotEntity best = null;
        int bestBond = HANDOFF_BOND - 1;
        for (PartyBotEntity b : PartyBots.bots(p)) {
            if (b.charKey().equals(key) || b.downed() || b.journey()) continue;
            int bond = Bonds.level(p, b.charKey());
            if (bond > bestBond) { best = b; bestBond = bond; }
        }
        return best;
    }

    /** From the app: a bot you're close to takes the request on and gets it done for you (in a few minutes). */
    public static boolean handOff(ServerPlayer p, String key) {
        CompoundTag r = root(p);
        CompoundTag q = r.getCompound(key);
        if (!q.getBoolean("open") || q.contains("helper")) return false;
        PartyBotEntity b = helperFor(p, key);
        if (b == null) {
            p.displayClientMessage(Component.literal("None of your bots is close enough to you for that (bond " + HANDOFF_BOND + "+)").withStyle(ChatFormatting.RED), true);
            open(p);
            return false;
        }
        int tier = Math.max(0, Math.min(3, q.getInt("tier")));
        q.putString("helper", b.charKey());
        q.putString("helperName", b.label().getString());
        q.putLong("helpDone", now(p) + HELP_MIN[tier] * 1200L);
        r.put(key, q);
        handedOff++;
        p.displayClientMessage(Component.empty().append(b.label()).append(" takes on " + q.getString("name") + "'s request - back in about " + HELP_MIN[tier] + " min.").withStyle(ChatFormatting.AQUA), false);
        open(p);
        return true;
    }

    /** Bots that took on a request: done when their time's up. The bond is split - half to you, half to them. */
    static void helpers(ServerPlayer p) {
        CompoundTag r = root(p);
        long t = now(p);
        for (String k : new ArrayList<>(r.getAllKeys())) {
            CompoundTag q = r.getCompound(k);
            if (!q.getBoolean("open") || !q.contains("helper") || t < q.getLong("helpDone")) continue;
            int tier = Math.max(0, Math.min(3, q.getInt("tier")));
            int lv = Bonds.level(p, k);
            float xp = 0;
            for (int i = 0; i < BOND_LEVELS[tier]; i++) xp += Bonds.needed(Math.min(Bonds.MAX - 1, lv + i));
            Bonds.addXp(p, k, xp / 2F);                                          // (your half)
            String helper = q.getString("helper");
            for (PartyBotEntity b : PartyBots.bots(p)) if (b.charKey().equals(helper)) Bonds.addXp(b, k, xp / 2F);   // (and the bot's)
            q.putBoolean("open", false);
            q.remove("helper");
            q.putLong("until", t + COOLDOWN_MIN[tier] * 1200L);
            r.put(k, q);
            helped++; fulfilled++;
            p.displayClientMessage(Component.literal("\u2714 " + q.getString("helperName") + " got " + q.getString("name") + "'s request done for you - you both got closer to them (the bond split in half).")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** (Tests) a bot's request finishes now. */
    public static void helpNowForTest(ServerPlayer p, String key) { CompoundTag q = root(p).getCompound(key); q.putLong("helpDone", 0); root(p).put(key, q); helpers(p); }

    /** Not this one: they'll think of something else in a bit. */
    public static void decline(ServerPlayer p, String key) {
        CompoundTag r = root(p);
        CompoundTag q = r.getCompound(key);
        if (!q.getBoolean("open")) return;
        q.putBoolean("open", false);
        q.putLong("until", now(p) + DECLINE_MIN * 1200L);
        r.put(key, q);
        open(p);
    }

    // ---------------------------------------------------------------- tests

    /** (Tests) a request from this bot now: this tier, this item and count. */
    public static void askForTest(ServerPlayer p, PartyBotEntity b, int tier, Item i, int n) { askForTest(p, b, tier, i, n, null); }

    public static void askForTest(ServerPlayer p, PartyBotEntity b, int tier, Item i, int n, com.xenowarriors.ka.Element el) {
        CompoundTag n2 = new CompoundTag();
        if (el != null) n2.putString("el", el.id());
        n2.putBoolean("open", true);
        n2.putString("item", ForgeRegistries.ITEMS.getKey(i).toString());
        n2.putInt("n", n); n2.putInt("tier", tier);
        n2.putString("type", b.character().getId()); n2.putString("name", b.label().getString());
        root(p).put(b.charKey(), n2);
    }
    public static boolean openForTest(ServerPlayer p, String key) { return root(p).getCompound(key).getBoolean("open"); }
    public static long waitForTest(ServerPlayer p, String key) { return root(p).getCompound(key).getLong("until") - now(p); }
    public static void clearForTest(ServerPlayer p) { CompoundTag pers = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); pers.remove(KEY); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, pers); }
    public static void thinkForTest(ServerPlayer p) { think(p, true); }
}
