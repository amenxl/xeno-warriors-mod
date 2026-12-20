package com.xenowarriors.bot;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.xenowarriors.XenoWarriors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Bot teammates craft themselves better gear and fix what they have - on their own.
 *
 * <p>Every few seconds out of a fight a bot looks through its bag against the game's real crafting recipes for armour,
 * swords, axes and pickaxes better than the best it has (worn, in hand or in the bag). Rules:
 * <ul>
 *   <li>Recipes that fit a 2x2 grid it can always make; 3x3 ones need a crafting table - one in its bag, or a placed
 *   one within {@value #STATION_RANGE} blocks of it (or it makes its own from planks/a log).</li>
 *   <li>Repairs: worn armour or its best weapon/tool under 25% durability. Two damaged copies of the same unenchanted
 *   item combine (the crafting-grid repair: both durabilities plus 5%). Otherwise, with an anvil (in its bag or within
 *   {@value #STATION_RANGE} blocks) and the item's repair material, each material mends a quarter, enchantments kept.</li>
 * </ul>
 * When it can do one it just does it (only when it's safe and its bag isn't full) and tells you what it made. When it's
 * exactly one item short (or only missing the table/anvil) it asks you for that item - but only when you actually have
 * one on you ([Give 1 &amp; craft] / [No thanks]); otherwise it says nothing and goes to get it itself (ore it can mine:
 * see {@link #gatherTarget}) or drops the idea. Each idea has a cooldown, and a "No thanks" is remembered for a while.
 */
@Mod.EventBusSubscriber(modid = XenoWarriors.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BotCrafting {
    private BotCrafting() {}

    public static final int STATION_RANGE = 6;
    /** How often a bot looks (ticks), how long the same idea stays quiet after it was mentioned, after a "No thanks", and how long an offer stands. */
    public static final int CHECK_EVERY = 100, REPEAT_COOLDOWN = 5 * 60 * 20, DECLINE_COOLDOWN = 20 * 60 * 20, OFFER_TICKS = 30 * 20, REPAIR_COOLDOWN = 15 * 60 * 20;
    /** A repair is only suggested once it's this worn (under 25% durability left). */
    public static final float REPAIR_AT = 0.75F;

    /** What a bot could do: craft (a recipe), or repair (an item in a slot). */
    public static final class Idea {
        public final String kind;              // "craft", "repair_combine", "repair_anvil"
        public final ResourceLocation recipe;  // craft
        public final ItemStack result;         // what it makes (craft), or the item to fix (repair)
        public final int missing;              // 0 = can do it now, 1 = one short
        public final Component missingWhat;    // what it's short of (when missing == 1)
        public final ItemStack missingItem;    // the item it's short of (EMPTY for a crafting table/anvil block)
        public final float gain;               // how much better (for picking the best idea)
        final int slot;                        // repair: the bag slot (or -1 - 6 for gear, see GEAR)
        final int material;                    // repair: how many materials it uses
        int token;
        public boolean makesTable;             // craft: it makes itself a crafting table first (none about)
        public boolean fromBase;               // craft: some of what it needs is in the chests at your base (it takes it out first)
        Idea(String kind, ResourceLocation recipe, ItemStack result, int missing, Component missingWhat, ItemStack missingItem, float gain, int slot, int material) {
            this.kind = kind; this.recipe = recipe; this.result = result; this.missing = missing; this.missingWhat = missingWhat; this.missingItem = missingItem;
            this.gain = gain; this.slot = slot; this.material = material;
        }
        String key() { return kind + ":" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(result.getItem()) + ":" + missing; }
    }

    private static final Map<UUID, Idea> OFFERS = new HashMap<>();
    private static final Map<UUID, Long> OFFER_UNTIL = new HashMap<>();
    /** owner + character -> idea key -> quiet until (game time). */
    private static final Map<String, Map<String, Long>> QUIET = new HashMap<>();
    private static int nextToken = 1;

    /** Waiting for its owner's answer to an offer (its bag stays as it is meanwhile - see BotBags). */
    static boolean offering(PartyBotEntity b) {
        Long until = OFFER_UNTIL.get(b.getUUID());
        return OFFERS.containsKey(b.getUUID()) && until != null && until > b.level().getGameTime();
    }

    private static Map<String, Long> quiet(PartyBotEntity b) { return QUIET.computeIfAbsent(b.ownerId() + "/" + b.charKey(), k -> new HashMap<>()); }

    // ---------------------------------------------------------------- the periodic look

    /** From the bot's tick (every second): every CHECK_EVERY ticks, out of a fight, a look through its bag. */
    public static void tick(PartyBotEntity b) {
        if (b.tickCount % CHECK_EVERY != 0 || b.downed() || b.journey() || b.sparring() || b.getTarget() != null || b.isNoAi()) return;
        ServerPlayer o = b.owner();
        if (o == null || o.level() != b.level() || o.distanceToSqr(b) > 32 * 32) return;
        if (b.getLastHurtByMobTimestamp() > 0 && b.tickCount - b.getLastHurtByMobTimestamp() < 200) return;   // (just been in a fight)
        String danger = BotErrands.danger(b);                                   // (never crafts or asks in a fight or in danger: enemies about, hurt, in lava, the owner fighting...)
        if (danger != null) { if (b.tickCount % 400 == 0) PartyBots.testLog(b, "craft: no offers now - " + danger); b.offersHeld++; return; }
        long now = b.level().getGameTime();
        Long until = OFFER_UNTIL.get(b.getUUID());
        if (until != null && until > now) return;                              // (asked you for an item: waiting for an answer)
        log(b, "periodic look at tick " + b.tickCount);
        if (missionCraft(b, o) != null) return;                                 // (something a Dragon Ball mission needs, from what's in its bag)
        if (radarCraft(b, o) != null) return;                                   // (a Dragon Radar of its own, if it has the parts)
        if (BotRequests.inMenu(o)) return;                                      // (no asking you while you're in a menu)
        suggest(b, o, false);
    }

    /** Crafts this recipe from its bag (making itself a table first for a 3x3 one if it must). The result, or null if it can't. */
    public static ItemStack craftRecipe(PartyBotEntity b, ResourceLocation id) {
        if (!(b.level() instanceof ServerLevel s)) return null;
        var opt = s.getRecipeManager().byKey(id);
        if (opt.isEmpty() || !(opt.get() instanceof CraftingRecipe r)) return null;
        List<Ingredient> ing = new ArrayList<>();
        for (Ingredient x : r.getIngredients()) if (!x.isEmpty()) ing.add(x);
        if (!match(b.inventory, ing, null).isEmpty()) return null;
        return craft(b, new Idea("craft", id, r.getResultItem(s.registryAccess()).copy(), 0, null, ItemStack.EMPTY, 1F, -1, 0));
    }

    /** (tests) mission items crafted, and how many of those needed a part made first. */
    public static int missionCrafts, missionParts;
    /** (tests) what the missions want, instead of asking DragonMineZ. */
    public static java.util.Set<String> testWanted;
    /** What a bot keeps of an ingot / gem / dust it might want for its own gear later (it only spends what's over). */
    public static final int KEEP_METAL = 8;
    /** Repair material it keeps for each worn piece of its own gear. */
    public static final int KEEP_REPAIR = 4;

    /**
     * With DragonMineZ: an item a Dragon Ball mission still wants (yours or a teammate bot's) that it can craft from its
     * spare materials - what's left over after what it keeps for itself (see {@link #keep}) - making a part first if it
     * has to (gete scrap into an ingot, redstone into a block...). It goes in the party's Mission Bag, where it counts for
     * the mission (its own bag only if the Mission Bag is full). Returns what it made, or null.
     */
    public static ItemStack missionCraft(PartyBotEntity b, ServerPlayer o) {
        if (!(b.level() instanceof ServerLevel s) || o == null || !net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return null;
        java.util.Set<String> wanted = testWanted != null ? testWanted : com.xenowarriors.compat.DmzBotQuests.wantedItems(o);
        if (wanted.isEmpty()) return null;
        boolean[] part = {false};
        ItemStack made = craftSpare(b, s, wanted, keep(b), part);
        if (made == null) return null;
        ItemStack left = com.xenowarriors.compat.MissionBag.on() ? com.xenowarriors.compat.MissionBag.add(o, made.copy()) : made.copy();
        if (!left.isEmpty()) put(b, left);
        missionCrafts++;
        if (part[0]) missionParts++;
        o.sendSystemMessage(Component.literal("").append(b.label()).append(" had spare materials: crafted ").append(made.getHoverName())
                .append(made.getCount() > 1 ? " x" + made.getCount() : "").append(" for a Dragon Ball mission and put it in the ")
                .append(left.isEmpty() ? "Mission Bag." : "bag (the Mission Bag is full).").withStyle(ChatFormatting.AQUA));
        log(b, "mission craft " + BotErrands.id(made) + (part[0] ? " (made a part first)" : ""));
        return made;
    }

    /**
     * What a bot keeps for itself - never spent on missions: food, potions, arrows and its spare gear (all of it); some of
     * each ingot, gem and dust; the material that mends its worn gear; and what its next gear upgrade takes.
     */
    public static Map<Item, Integer> keep(PartyBotEntity b) {
        Map<Item, Integer> k = new HashMap<>();
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {
            ItemStack st = b.inventory.getItem(i);
            if (st.isEmpty()) continue;
            Item it = st.getItem();
            if (st.isEdible() || it instanceof PotionItem || it instanceof ArrowItem || st.isDamageableItem() || it instanceof ArmorItem
                    || it == Items.TOTEM_OF_UNDYING || it == Items.ENDER_PEARL || it instanceof BlockItem bi && bi.getBlock() == Blocks.CRAFTING_TABLE)
                k.put(it, Integer.MAX_VALUE);
            else if (st.is(net.minecraftforge.common.Tags.Items.INGOTS) || st.is(net.minecraftforge.common.Tags.Items.GEMS) || st.is(net.minecraftforge.common.Tags.Items.DUSTS))
                k.merge(it, KEEP_METAL, Math::max);
        }
        for (EquipmentSlot sl : GEAR) {                                          // (mending its own gear)
            ItemStack g = b.getItemBySlot(sl);
            Ingredient rep = g.isEmpty() || !g.isDamageableItem() ? null : repairIngredient(g);
            if (rep == null) continue;
            for (int i = 0; i < b.inventory.getContainerSize(); i++) if (rep.test(b.inventory.getItem(i))) k.merge(b.inventory.getItem(i).getItem(), KEEP_REPAIR, Math::max);
        }
        if (b.level() instanceof ServerLevel s) for (Idea idea : ideas(b)) {      // (its next upgrade)
            if (!idea.kind.equals("craft") || idea.recipe == null) continue;
            var r = s.getRecipeManager().byKey(idea.recipe).orElse(null);
            if (!(r instanceof CraftingRecipe cr)) continue;
            Map<Item, Integer> per = new HashMap<>();
            for (Ingredient x : cr.getIngredients()) {
                if (x.isEmpty()) continue;
                for (int i = 0; i < b.inventory.getContainerSize(); i++) if (x.test(b.inventory.getItem(i))) { per.merge(b.inventory.getItem(i).getItem(), 1, Integer::sum); break; }
            }
            for (var e : per.entrySet()) k.merge(e.getKey(), e.getValue(), Integer::sum);
        }
        return k;
    }

    /**
     * Crafts one of the wanted items from what's over what it keeps, making one missing part first if it has to. The
     * bag ends up as it would after the crafting (the kept things untouched); returns the item made (not stored), or null.
     */
    private static ItemStack craftSpare(PartyBotEntity b, ServerLevel s, java.util.Set<String> wanted, Map<Item, Integer> keep, boolean[] part) {
        int n = b.inventory.getContainerSize();
        // the spare view: its bag minus what it keeps (taken from the last stacks of each kind first)
        SimpleContainer spare = copyOf(b.inventory);
        int[] kept = new int[n];
        Map<Item, Integer> toKeep = new HashMap<>(keep);
        for (int i = n - 1; i >= 0; i--) {
            ItemStack st = spare.getItem(i);
            if (st.isEmpty()) continue;
            Item kind = st.getItem();                                           // (before shrinking: an emptied stack is air)
            int want = toKeep.getOrDefault(kind, 0);
            if (want <= 0) continue;
            int t = Math.min(want, st.getCount());
            kept[i] = t; st.shrink(t);
            if (st.isEmpty()) spare.setItem(i, ItemStack.EMPTY);
            toKeep.put(kind, want == Integer.MAX_VALUE ? want : want - t);
        }
        boolean table = hasStation(b, Items.CRAFTING_TABLE, Blocks.CRAFTING_TABLE);
        if (!table && !tableStuff(spare)) {                                    // (a table's worth of the planks / a log it keeps: it gets the table back)
            for (int i = 0; i < n; i++) {
                if (kept[i] <= 0) continue;
                ItemStack k = b.inventory.getItem(i);
                boolean plank = k.is(net.minecraft.tags.ItemTags.PLANKS), log = k.is(net.minecraft.tags.ItemTags.LOGS);
                if (!plank && !log) continue;
                int give = Math.min(kept[i], plank ? 4 : 1);
                kept[i] -= give;
                ItemStack cur = spare.getItem(i);
                if (cur.isEmpty()) spare.setItem(i, k.copyWithCount(give)); else cur.grow(give);
                if (tableStuff(spare)) break;
            }
        }
        List<CraftingRecipe> all = s.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (CraftingRecipe r : all) {
            if (r.isSpecial()) continue;
            ItemStack res;
            try { res = r.getResultItem(s.registryAccess()); } catch (Throwable t) { continue; }
            if (res.isEmpty() || !wanted.contains(String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(res.getItem())))) continue;
            List<Ingredient> ing = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) if (!i.isEmpty()) ing.add(i);
            if (ing.isEmpty()) continue;
            SimpleContainer sim = copyOf(spare);
            boolean usedTable = table;
            List<Ingredient> missing = match(sim, ing, null);
            boolean madePart = false;
            if (!missing.isEmpty()) {                                           // one part short: make it from spare materials first
                if (missing.size() > 4) continue;
                boolean ok = true;
                for (Ingredient need : missing) {
                    CraftingRecipe pr = partRecipe(s, all, sim, need, wanted);
                    if (pr == null) { ok = false; break; }
                    if (!pr.canCraftInDimensions(2, 2) && !usedTable) { if (!makeTable(sim)) { ok = false; break; } usedTable = true; }
                    List<Ingredient> pi = new ArrayList<>();
                    for (Ingredient x : pr.getIngredients()) if (!x.isEmpty()) pi.add(x);
                    List<ItemStack> rem = new ArrayList<>();
                    if (!match(sim, pi, rem).isEmpty()) { ok = false; break; }
                    rem.add(pr.getResultItem(s.registryAccess()).copy());
                    for (ItemStack x : rem) if (!sim.addItem(x).isEmpty()) { ok = false; break; }
                    if (!ok) break;
                    madePart = true;
                }
                if (!ok || !match(sim, ing, null).isEmpty()) continue;
            }
            if (!r.canCraftInDimensions(2, 2) && !usedTable) { if (!makeTable(sim) || !match(sim, ing, null).isEmpty()) continue; usedTable = true; }
            List<ItemStack> back = new ArrayList<>();
            if (!match(sim, ing, back).isEmpty()) continue;
            for (ItemStack x : back) sim.addItem(x);
            // it works: the bag becomes what's left of the spare view, plus what it kept
            ItemStack[] before = new ItemStack[n];
            for (int i = 0; i < n; i++) before[i] = b.inventory.getItem(i).copy();
            for (int i = 0; i < n; i++) b.inventory.setItem(i, sim.getItem(i));
            for (int i = 0; i < n; i++) if (kept[i] > 0) {
                ItemStack kb = before[i].copyWithCount(kept[i]), cur = b.inventory.getItem(i);
                if (cur.isEmpty()) b.inventory.setItem(i, kb);
                else if (ItemStack.isSameItemSameTags(cur, kb) && cur.getCount() + kb.getCount() <= cur.getMaxStackSize()) cur.grow(kb.getCount());
                else put(b, kb);
            }
            ItemStack made = res.copy();
            made.onCraftedBy(b.level(), PartyBots.standIn(b), made.getCount());
            b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (usedTable && !table) b.tablesMade++;
            part[0] = madePart;
            return made;
        }
        return null;
    }

    /** Enough to make a crafting table from: 4 planks, or a log. */
    private static boolean tableStuff(net.minecraft.world.Container inv) {
        int planks = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(net.minecraft.tags.ItemTags.LOGS)) return true;
            if (st.is(net.minecraft.tags.ItemTags.PLANKS)) planks += st.getCount();
        }
        return planks >= 4;
    }

    /** A recipe for a part that fills this ingredient (not one of the wanted items itself), from what's in {@code inv}. */
    private static CraftingRecipe partRecipe(ServerLevel s, List<CraftingRecipe> all, net.minecraft.world.Container inv, Ingredient need, java.util.Set<String> wanted) {
        for (CraftingRecipe pr : all) {
            if (pr.isSpecial()) continue;
            ItemStack out;
            try { out = pr.getResultItem(s.registryAccess()); } catch (Throwable t) { continue; }
            if (out.isEmpty() || !need.test(out)) continue;
            List<Ingredient> pi = new ArrayList<>();
            for (Ingredient x : pr.getIngredients()) if (!x.isEmpty()) pi.add(x);
            if (pi.isEmpty()) continue;
            boolean loop = false;                                                  // (not undoing a block back into what it's made of to make the block again)
            for (Ingredient x : pi) if (x.test(new ItemStack(out.getItem()))) loop = true;
            if (loop) continue;
            if (match(inv, pi, null).isEmpty()) return pr;
        }
        return null;
    }

    /** (tests) Dragon Radars crafted. */
    public static int radarCrafts;
    private static final java.util.Set<String> RADAR_IDS = java.util.Set.of("dragonminez:dball_radar", "dragonminez:namekdball_radar", "dragonminez:fused_dball_radar");

    /**
     * With DragonMineZ: a bot without a Dragon Radar that has what one takes in its bag makes itself one (then it can
     * ask to go looking for the Dragon Balls - OffDuty). Returns the radar, or null.
     */
    public static ItemStack radarCraft(PartyBotEntity b, ServerPlayer o) {
        if (!(b.level() instanceof ServerLevel) || o == null || !net.minecraftforge.fml.ModList.get().isLoaded("dragonminez")) return null;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) if (com.xenowarriors.compat.DmzBotRadar.isRadar(b.inventory.getItem(i))) return null;
        ItemStack made = craftOneOf(b, RADAR_IDS);
        if (made == null) return null;
        put(b, made.copy());
        radarCrafts++;
        o.sendSystemMessage(Component.literal("").append(b.label()).append(" made a ").append(made.getHoverName()).append(" from what was in their bag!").withStyle(ChatFormatting.GOLD));
        log(b, "radar craft " + BotErrands.id(made));
        return made;
    }

    /** Crafts one of these items (by id) from its bag if it can - the leftovers stay in its bag. The item made (not stored), or null. */
    private static ItemStack craftOneOf(PartyBotEntity b, java.util.Set<String> wanted) {
        if (!(b.level() instanceof ServerLevel s)) return null;
        boolean table = hasStation(b, Items.CRAFTING_TABLE, Blocks.CRAFTING_TABLE);
        SimpleContainer stock = null;
        boolean stockRead = false;
        for (CraftingRecipe r : s.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (r.isSpecial()) continue;
            ItemStack res;
            try { res = r.getResultItem(s.registryAccess()); } catch (Throwable t) { continue; }
            if (res.isEmpty() || !wanted.contains(String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(res.getItem())))) continue;
            List<Ingredient> ing = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) if (!i.isEmpty()) ing.add(i);
            if (ing.isEmpty()) continue;
            if (!match(b.inventory, ing, null).isEmpty()) {                       // short: the chests at your base, if it's there
                if (!stockRead) { stockRead = true; stock = baseStock(b); }
                if (stock == null || !match(stock, ing, null).isEmpty() || !takeFromBase(b, ing)) continue;
            }
            if (!r.canCraftInDimensions(2, 2) && !table) {                        // (a 3x3 one: its own table from planks or a log, if that still leaves enough)
                SimpleContainer copy = copyOf(b.inventory);
                if (!makeTable(copy) || !match(copy, ing, null).isEmpty() || !makeTable(b.inventory)) continue;
                b.tablesMade++;
            }
            List<ItemStack> back = new ArrayList<>();
            if (!match(b.inventory, ing, back).isEmpty()) continue;
            ItemStack made = res.copy();
            made.onCraftedBy(b.level(), PartyBots.standIn(b), made.getCount());
            for (ItemStack x : back) put(b, x);
            b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            return made;
        }
        return null;
    }

    /** You closed its bag: a look right away (cooldowns still apply). */
    public static void bagClosed(PartyBotEntity b, ServerPlayer o) {
        if (b.downed() || b.journey() || b.sparring() || b.getTarget() != null || BotErrands.danger(b) != null) return;
        Long until = OFFER_UNTIL.get(b.getUUID());
        if (until != null && until > b.level().getGameTime()) return;
        suggest(b, o, false);
    }

    /**
     * Look now: the best idea that isn't on cooldown. One it can do now it simply does; one it's an item short of it
     * asks the owner for - only if the owner has that item on them (ideas for items they don't have are skipped
     * silently). force: ignore cooldowns (tests). Returns the idea acted on, or null.
     */
    public static Idea suggest(PartyBotEntity b, ServerPlayer o, boolean force) {
        long now = b.level().getGameTime();
        List<Idea> ideas = ideas(b);
        Map<String, Long> q = quiet(b);
        q.values().removeIf(t -> t <= now);
        Idea pick = null;
        int skipped = 0;
        for (Idea i : ideas) {
            if (!force && q.getOrDefault(i.key(), 0L) > now) continue;
            if (i.missing > 0 && (i.missingItem.isEmpty() || o == null || !ownerHas(o, i.missingItem))) { skipped++; continue; }   // (you don't have it: no asking)
            if (pick == null || i.missing < pick.missing || i.missing == pick.missing && i.gain > pick.gain) pick = i;
        }
        if (skipped > 0) log(b, "not asking for " + skipped + " idea(s) - the owner doesn't have the item");
        if (pick == null) return null;
        q.put(pick.key(), now + REPEAT_COOLDOWN);
        if (!pick.kind.equals("craft")) {                                        // repairs: much rarer - once in 15 minutes per item
            String item = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(pick.result.getItem()));
            for (String k : new String[]{"repair_combine", "repair_anvil"}) for (int m = 0; m <= 1; m++) q.put(k + ":" + item + ":" + m, now + REPAIR_COOLDOWN);
        }
        if (pick.missing == 0) {                                                 // it can: no asking, it just does it
            log(b, "auto " + pick.key());
            do_(b, o, pick, true);
        } else tell(b, o, pick);
        return pick;
    }

    /** Everything it could do now, or with one more item. */
    public static List<Idea> ideas(PartyBotEntity b) {
        List<Idea> out = new ArrayList<>();
        if (!(b.level() instanceof ServerLevel s)) return out;
        boolean table = hasStation(b, Items.CRAFTING_TABLE, Blocks.CRAFTING_TABLE);
        boolean full = freeSlots(b.inventory) == 0;                             // (a full bag: nothing new made - it would only end up on the ground)
        SimpleContainer stock = null;                                           // (its bag and the chests at your base, together - looked at only if it's short)
        boolean stockRead = false;
        for (CraftingRecipe r : full ? List.<CraftingRecipe>of() : candidates(s)) {
            ItemStack res = r.getResultItem(s.registryAccess());
            float gain = gain(b, res);
            if (gain <= 0F) continue;
            List<Ingredient> ing = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) if (!i.isEmpty()) ing.add(i);
            if (ing.isEmpty()) continue;
            List<Ingredient> missing = match(b.inventory, ing, null);
            boolean fromBase = false;
            if (!missing.isEmpty()) {                                           // short: maybe the chests at your base have it
                if (!stockRead) { stockRead = true; stock = baseStock(b); }
                if (stock != null && match(stock, ing, null).isEmpty() && freeSlots(b.inventory) >= missing.size()) { missing = List.of(); fromBase = true; }
            }
            boolean big = !r.canCraftInDimensions(2, 2), selfTable = false;
            if (big && !table && missing.isEmpty()) {                            // no table about: it can make its own from its planks or a log, if that still leaves it enough
                SimpleContainer copy = copyOf(b.inventory);
                if (makeTable(copy) && match(copy, ing, null).isEmpty()) selfTable = true;
            }
            int short_ = missing.size() + (big && !table && !selfTable ? 1 : 0);
            if (short_ > 1) continue;
            Component what = null; ItemStack whatItem = ItemStack.EMPTY;
            if (!missing.isEmpty()) { whatItem = firstItem(missing.get(0)); what = whatItem.getHoverName(); }
            else if (big && !table && !selfTable) { whatItem = new ItemStack(Items.CRAFTING_TABLE); what = Component.literal("a crafting table (in its bag or close by)"); }
            Idea idea = new Idea("craft", r.getId(), res.copy(), short_, what, whatItem, gain, -1, 0);
            idea.makesTable = selfTable;
            idea.fromBase = fromBase;
            out.add(idea);
        }
        repairs(b, out);
        return out;
    }

    private static ItemStack firstItem(Ingredient i) {
        ItemStack[] items = i.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1);
    }

    /** Crafting recipes that make armour, swords, axes or pickaxes (cached per recipe reload). */
    private static List<CraftingRecipe> cache;
    private static Object cacheFor;

    private static List<CraftingRecipe> candidates(ServerLevel s) {
        var rm = s.getRecipeManager();
        if (cache != null && cacheFor == rm && !cache.isEmpty() && rm.byKey(cache.get(0).getId()).orElse(null) == cache.get(0)) return cache;
        List<CraftingRecipe> l = new ArrayList<>();
        for (CraftingRecipe r : rm.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (r.isSpecial()) continue;
            ItemStack res;
            try { res = r.getResultItem(s.registryAccess()); } catch (Throwable t) { continue; }
            if (res.isEmpty()) continue;
            Item it = res.getItem();
            if (it instanceof ArmorItem || it instanceof SwordItem || it instanceof AxeItem || it instanceof PickaxeItem || moddedWeapon(res)) l.add(r);
        }
        cache = l; cacheFor = rm;
        return l;
    }

    /**
     * Other mods' weapons that aren't plain swords or axes (Simply Swords, Epic Fight add-ons' greatswords, spears,
     * daggers, gauntlets...): a tiered item, or anything with an attack-damage bonus in the main hand.
     */
    static boolean moddedWeapon(ItemStack res) {
        Item it = res.getItem();
        if (it instanceof TieredItem && !(it instanceof HoeItem) && !(it instanceof ShovelItem)) return true;
        try {
            for (var m : res.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))
                if (m.getAmount() >= 2.0) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    // ---------------------------------------------------------------- what's "better"

    private static float armourScore(ItemStack s) {
        return s.getItem() instanceof ArmorItem a ? a.getDefense() * 10F + a.getToughness() + a.getMaterial().getEnchantmentValue() * 0.01F : -1F;
    }

    private static final BlockState STONE = Blocks.STONE.defaultBlockState(), LOG = Blocks.OAK_LOG.defaultBlockState();

    /** Everything it has: worn, in hand, offhand and its bag. */
    private static List<ItemStack> owned(PartyBotEntity b) {
        List<ItemStack> l = new ArrayList<>();
        for (EquipmentSlot es : EquipmentSlot.values()) l.add(b.getItemBySlot(es));
        for (int i = 0; i < b.inventory.getContainerSize(); i++) l.add(b.inventory.getItem(i));
        return l;
    }

    /** How much better this would be than the best of its kind it already has (0 or less: not better). */
    static float gain(PartyBotEntity b, ItemStack res) {
        Item it = res.getItem();
        float best = -1F, mine;
        if (it instanceof ArmorItem a) {
            mine = armourScore(res);
            for (ItemStack s : owned(b)) if (s.getItem() instanceof ArmorItem o && o.getEquipmentSlot() == a.getEquipmentSlot()) best = Math.max(best, armourScore(s));
        } else if (it instanceof PickaxeItem) {
            mine = BotGear.toolScore(res, STONE);
            for (ItemStack s : owned(b)) if (s.getItem() instanceof PickaxeItem) best = Math.max(best, BotGear.toolScore(s, STONE));
        } else if (it instanceof AxeItem && !(it instanceof SwordItem)) {
            mine = BotGear.toolScore(res, LOG);
            for (ItemStack s : owned(b)) if (s.getItem() instanceof AxeItem) best = Math.max(best, BotGear.toolScore(s, LOG));
            float w = BotGear.weaponScore(b, res), bw = 0F;                    // (an axe can be its best weapon too)
            for (ItemStack s : owned(b)) bw = Math.max(bw, BotGear.weaponScore(b, s));
            if (best >= 0F && mine <= best && w <= bw) return 0F;
            return best < 0F ? Math.max(1F, mine) : Math.max(mine - best, w - bw);
        } else {
            mine = BotGear.weaponScore(b, res);
            for (ItemStack s : owned(b)) best = Math.max(best, BotGear.weaponScore(b, s));
            if (best < 0F) best = 0F;
        }
        if (best < 0F) return Math.max(1F, mine);                               // (nothing of that kind yet)
        return mine - best;
    }

    // ---------------------------------------------------------------- ingredients

    /** Matches ingredients to its bag (taking them if take is set). Returns the ones it doesn't have. */
    private static List<Ingredient> match(net.minecraft.world.Container inv, List<Ingredient> ing, List<ItemStack> take) {
        int n = inv.getContainerSize();
        int[] left = new int[n];
        for (int i = 0; i < n; i++) left[i] = inv.getItem(i).getCount();
        // ingredients that accept fewer kinds first (so a "any planks" doesn't eat the only oak for an oak-only slot)
        List<Ingredient> order = new ArrayList<>(ing);
        order.sort(Comparator.comparingInt(x -> x.getItems().length));
        List<Ingredient> missing = new ArrayList<>();
        int[] used = new int[n];
        for (Ingredient x : order) {
            int found = -1;
            for (int i = 0; i < n; i++) if (left[i] > 0 && x.test(inv.getItem(i))) { found = i; break; }
            if (found < 0) { missing.add(x); continue; }
            left[found]--; used[found]++;
        }
        if (take != null && missing.isEmpty()) {
            for (int i = 0; i < n; i++) if (used[i] > 0) {
                ItemStack s = inv.getItem(i);
                ItemStack rem = s.hasCraftingRemainingItem() ? s.getCraftingRemainingItem().copyWithCount(used[i]) : ItemStack.EMPTY;
                s.shrink(used[i]);
                if (s.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
                if (!rem.isEmpty()) take.add(rem);                            // (buckets and the like come back)
            }
        }
        return missing;
    }

    static int freeSlots(net.minecraft.world.Container inv) { int n = 0; for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).isEmpty()) n++; return n; }

    private static SimpleContainer copyOf(net.minecraft.world.Container inv) {
        SimpleContainer c = new SimpleContainer(inv.getContainerSize());
        for (int i = 0; i < inv.getContainerSize(); i++) c.setItem(i, inv.getItem(i).copy());
        return c;
    }

    /** Makes a crafting table in this bag, as a player would: 4 planks (any kind), or a log (its 4 planks). False if it has neither. */
    static boolean makeTable(net.minecraft.world.Container inv) {
        int planks = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(net.minecraft.tags.ItemTags.PLANKS)) planks += inv.getItem(i).getCount();
        if (planks >= 4) {
            int need = 4;
            for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.is(net.minecraft.tags.ItemTags.PLANKS)) continue;
                int t = Math.min(need, s.getCount()); s.shrink(t); need -= t;
                if (s.isEmpty()) inv.setItem(i, ItemStack.EMPTY);
            }
        } else {
            int log = -1;
            for (int i = 0; i < inv.getContainerSize() && log < 0; i++) if (inv.getItem(i).is(net.minecraft.tags.ItemTags.LOGS_THAT_BURN) || inv.getItem(i).is(net.minecraft.tags.ItemTags.LOGS)) log = i;
            if (log < 0) return false;
            inv.getItem(log).shrink(1);
            if (inv.getItem(log).isEmpty()) inv.setItem(log, ItemStack.EMPTY);
        }
        ItemStack table = new ItemStack(Items.CRAFTING_TABLE);
        for (int i = 0; i < inv.getContainerSize() && !table.isEmpty(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) { inv.setItem(i, table); table = ItemStack.EMPTY; }
            else if (s.is(Items.CRAFTING_TABLE) && s.getCount() < s.getMaxStackSize()) { s.grow(1); table = ItemStack.EMPTY; }
        }
        return table.isEmpty();
    }

    // ---------------------------------------------------------------- 6. getting what it's short of itself

    /** Raw ore it would have to smelt for this ingot (counts toward what it has). */
    private static Item rawFor(Item ingot) {
        return ingot == Items.IRON_INGOT ? Items.RAW_IRON : ingot == Items.GOLD_INGOT ? Items.RAW_GOLD : ingot == Items.COPPER_INGOT ? Items.RAW_COPPER : null;
    }

    /** The ore that gives this (iron ore for iron ingots, diamond ore for diamonds...), or null. */
    private static net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> oreFor(Item it) {
        if (it == Items.IRON_INGOT || it == Items.RAW_IRON) return net.minecraftforge.common.Tags.Blocks.ORES_IRON;
        if (it == Items.GOLD_INGOT || it == Items.RAW_GOLD) return net.minecraftforge.common.Tags.Blocks.ORES_GOLD;
        if (it == Items.COPPER_INGOT || it == Items.RAW_COPPER) return net.minecraftforge.common.Tags.Blocks.ORES_COPPER;
        if (it == Items.DIAMOND) return net.minecraftforge.common.Tags.Blocks.ORES_DIAMOND;
        if (it == Items.EMERALD) return net.minecraftforge.common.Tags.Blocks.ORES_EMERALD;
        if (it == Items.COAL) return net.minecraftforge.common.Tags.Blocks.ORES_COAL;
        return null;
    }

    /** What it's going for: an upgrade 1-3 of one ore's worth short (counting raw ore it already has to smell), and how many. */
    public record Need(ResourceLocation recipe, ItemStack result, Item item, net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> ore, int more) {}

    public static Need shortfall(PartyBotEntity b) {
        if (!(b.level() instanceof ServerLevel s) || freeSlots(b.inventory) == 0) return null;
        boolean table = hasStation(b, Items.CRAFTING_TABLE, Blocks.CRAFTING_TABLE) || makeTable(copyOf(b.inventory));
        Need best = null; float bestGain = 0F;
        for (CraftingRecipe r : candidates(s)) {
            if (!r.canCraftInDimensions(2, 2) && !table) continue;
            ItemStack res = r.getResultItem(s.registryAccess());
            float gain = gain(b, res);
            if (gain <= 0F) continue;
            List<Ingredient> ing = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) if (!i.isEmpty()) ing.add(i);
            List<Ingredient> missing = match(b.inventory, ing, null);
            if (missing.isEmpty() || missing.size() > 3) continue;
            Item kind = null; boolean same = true;
            for (Ingredient m : missing) {
                Item k = null;
                for (ItemStack x : m.getItems()) if (oreFor(x.getItem()) != null) { k = x.getItem(); break; }
                if (k == null || kind != null && k != kind) { same = false; break; }
                kind = k;
            }
            if (!same || kind == null) continue;
            Item raw = rawFor(kind);
            int more = missing.size() - (raw == null ? 0 : b.inventory.countItem(raw));   // (raw ore in its bag only wants a furnace)
            if (more <= 0) continue;
            if (best == null || more < best.more() || more == best.more() && gain > bestGain) { best = new Need(r.getId(), res.copy(), kind, oreFor(kind), more); bestGain = gain; }
        }
        return best;
    }

    /**
     * Out of a fight, not in mining mode: the nearest exposed ore of what it's short of for an upgrade, within 10 blocks
     * of it and 16 of its owner, if it has a pickaxe that gets the ore out. Null: nothing to go for.
     */
    public static BlockPos gatherTarget(PartyBotEntity b, ServerPlayer o) {
        if (b.actMode() == PartyBotEntity.MINING || b.journey() || b.isPassenger() || BotErrands.danger(b) != null || !com.xenowarriors.modes.ModeRules.canGrief(b.level())) return null;
        Need need = shortfall(b);
        if (need == null) return null;
        BlockPos c = b.blockPosition(), best = null; double bd = 1e9;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -5, -10), c.offset(10, 5, 10))) {
            BlockState st = b.level().getBlockState(p);
            if (!st.is(need.ore()) || p.distSqr(o.blockPosition()) > 16 * 16 || b.unreachable(p) || !PartyBots.exposed(b, p)) continue;
            double d = p.distSqr(c);
            if (d < bd && hasToolFor(b, st)) { bd = d; best = p.immutable(); }
        }
        if (best != null) PartyBots.testLog(b, "gather: short " + need.more() + " " + BotErrands.id(new ItemStack(need.item())) + " for " + BotErrands.id(need.result()) + " - mining the ore at " + best.toShortString());
        return best;
    }

    private static boolean hasToolFor(PartyBotEntity b, BlockState st) {
        if (b.getMainHandItem().isCorrectToolForDrops(st)) return true;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).isCorrectToolForDrops(st)) return true;
        return com.xenowarriors.stats.HandMining.botCanHarvest(b, st);     // (or bare hands with a high enough Mining level)
    }

    /** A crafting table / anvil in its bag, or placed near it. */
    static boolean hasStation(PartyBotEntity b, Item item, net.minecraft.world.level.block.Block... blocks) {
        for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).is(item)) return true;
        BlockPos c = b.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-STATION_RANGE, -3, -STATION_RANGE), c.offset(STATION_RANGE, 3, STATION_RANGE))) {
            BlockState st = b.level().getBlockState(p);
            for (var bl : blocks) if (st.is(bl)) return true;
        }
        return false;
    }

    private static boolean anvil(PartyBotEntity b) {
        boolean bag = false;
        for (int i = 0; i < b.inventory.getContainerSize(); i++) if (b.inventory.getItem(i).is(net.minecraft.tags.ItemTags.ANVIL)) bag = true;
        return bag || hasStation(b, Items.ANVIL, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL);
    }

    // ---------------------------------------------------------------- repairs

    /** Gear slots it repairs: armour and its hand (the bag's best weapon/tool too, by bag slot). */
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private static ItemStack at(PartyBotEntity b, int slot) { return slot < 0 ? b.getItemBySlot(GEAR[-slot - 1]) : b.inventory.getItem(slot); }

    private static boolean worn(ItemStack s) { return s.isDamageableItem() && s.isDamaged() && s.getDamageValue() >= s.getMaxDamage() * REPAIR_AT; }

    private static void repairs(PartyBotEntity b, List<Idea> out) {
        List<Integer> slots = new ArrayList<>();
        for (int g = 0; g < GEAR.length; g++) slots.add(-g - 1);
        for (int i = 0; i < b.inventory.getContainerSize(); i++) {          // tools and weapons in its bag
            Item it = b.inventory.getItem(i).getItem();
            if (it instanceof TieredItem || it instanceof ArmorItem || it instanceof ShieldItem || it instanceof BowItem) slots.add(i);
        }
        boolean anvil = anvil(b);
        Set<Item> seen = new HashSet<>();
        for (int slot : slots) {
            ItemStack s = at(b, slot);
            if (!worn(s) || !seen.add(s.getItem())) continue;
            // two of the same: combine (only when neither is enchanted - the grid repair would lose them)
            if (!s.isEnchanted()) {
                for (int j = 0; j < b.inventory.getContainerSize(); j++) {
                    ItemStack o = b.inventory.getItem(j);
                    if (j == slot || !o.is(s.getItem()) || !o.isDamaged() || o.isEnchanted()) continue;
                    out.add(new Idea("repair_combine", null, s.copy(), 0, null, ItemStack.EMPTY, 50F + s.getDamageValue(), slot, j));
                    break;
                }
                if (out.stream().anyMatch(i -> i.slot == slot && i.kind.equals("repair_combine"))) continue;
            }
            // the anvil: its repair material, a quarter each
            ItemStack mat = ItemStack.EMPTY;
            int have = 0;
            Ingredient rep = repairIngredient(s);
            if (rep == null) continue;
            for (int j = 0; j < b.inventory.getContainerSize(); j++) if (j != slot && rep.test(b.inventory.getItem(j))) { have += b.inventory.getItem(j).getCount(); mat = b.inventory.getItem(j); }
            int need = Math.max(1, Math.min(4, (int) Math.ceil(s.getDamageValue() / (s.getMaxDamage() / 4F))));
            int use = Math.min(need, have);
            if (use > 0 && anvil) out.add(new Idea("repair_anvil", null, s.copy(), 0, null, ItemStack.EMPTY, 40F + s.getDamageValue(), slot, use));
            else if (use > 0) out.add(new Idea("repair_anvil", null, s.copy(), 1, Component.literal("an anvil (in its bag or close by)"), new ItemStack(Items.ANVIL), 40F, slot, use));
            else if (anvil) {
                ItemStack m = firstItem(rep);
                if (!m.isEmpty()) out.add(new Idea("repair_anvil", null, s.copy(), 1, m.getHoverName(), m, 30F, slot, 1));
            }
        }
    }

    /** The material that repairs this item at an anvil (iron for iron, diamond for diamond...), or null. */
    private static Ingredient repairIngredient(ItemStack s) {
        Item it = s.getItem();
        if (it instanceof TieredItem t) return t.getTier().getRepairIngredient();
        if (it instanceof ArmorItem a) return a.getMaterial().getRepairIngredient();
        if (it instanceof ShieldItem) return Ingredient.of(net.minecraft.tags.ItemTags.PLANKS);
        return null;
    }

    // ---------------------------------------------------------------- asking the owner

    private static String verb(Idea i) { return i.kind.equals("craft") ? "craft" : "repair"; }

    /** One short of something the owner has on them: asks for it ([Give 1 & ...] / [No thanks]). */
    private static void tell(PartyBotEntity b, ServerPlayer o, Idea i) {
        if (o == null || i.missingItem.isEmpty() || !ownerHas(o, i.missingItem)) return;
        Component what = i.result.getHoverName();
        MutableComponent msg = Component.literal("").append(b.label()).withStyle(ChatFormatting.AQUA);
        msg.append(Component.literal(" needs one more: ").withStyle(ChatFormatting.WHITE)).append(Component.empty().append(i.missingWhat).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" to " + verb(i) + " ").withStyle(ChatFormatting.WHITE)).append(Component.empty().append(what).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(". ").withStyle(ChatFormatting.WHITE));
        i.token = nextToken++;
        OFFERS.put(b.getUUID(), i);
        OFFER_UNTIL.put(b.getUUID(), b.level().getGameTime() + OFFER_TICKS);
        requests++;
        msg.append(button("[Give 1 & " + verb(i) + "]", "/xenobot give " + b.getId() + " " + i.token, ChatFormatting.GREEN)).append(Component.literal(" "))
                .append(button("[No thanks]", "/xenobot nocraft " + b.getId() + " " + i.token, ChatFormatting.RED));
        BotRequests.send(o, new com.xenowarriors.network.RequestPopupPacket(b.shownName() + " is one short",
                "Give 1 " + i.missingWhat.getString() + " so they can " + verb(i) + " " + what.getString() + "?", "/xenobot give " + b.getId() + " " + i.token,
                "/xenobot nocraft " + b.getId() + " " + i.token, OFFER_TICKS, 0xFFFFD24A));
        o.sendSystemMessage(msg);
        o.level().playSound(null, o.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
        log(b, "request " + i.key() + " short=" + i.missingWhat.getString() + " token=" + i.token);
    }

    /** (Tests) how many item requests bots have sent their owners since the game started. */
    public static int requests;

    static boolean ownerHas(ServerPlayer o, ItemStack s) {
        for (int i = 0; i < o.getInventory().getContainerSize(); i++) if (ItemStack.isSameItem(o.getInventory().getItem(i), s)) return true;
        return false;
    }

    private static MutableComponent button(String text, String command, ChatFormatting color) {
        return Component.literal(text).withStyle(s -> s.withColor(color).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    private static void log(PartyBotEntity b, String s) {
        if (System.getenv("XW_UITEST") != null) XenoWarriors.LOGGER.info("XW-TEST botgear craft {} {}", b.charKey(), s);
    }

    // ---------------------------------------------------------------- the answer

    private static PartyBotEntity offerBot(ServerPlayer p, int botId, int token, boolean quietIfStale) {
        if (!(p.serverLevel().getEntity(botId) instanceof PartyBotEntity b) || !p.getUUID().equals(b.ownerId())) return null;
        Idea i = OFFERS.get(b.getUUID());
        if (i == null || i.token != token) {
            if (!quietIfStale) p.displayClientMessage(Component.literal("That offer's gone.").withStyle(ChatFormatting.GRAY), true);
            return null;
        }
        return b;
    }

    /** [No thanks]: not again for a while. */
    public static void decline(ServerPlayer p, int botId, int token) {
        PartyBotEntity b = offerBot(p, botId, token, true);
        if (b == null) return;
        Idea i = OFFERS.remove(b.getUUID());
        OFFER_UNTIL.remove(b.getUUID());
        quiet(b).put(i.key(), b.level().getGameTime() + DECLINE_COOLDOWN);
        if (i.missing == 0) quiet(b).put(i.kind + ":" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i.result.getItem()) + ":1", b.level().getGameTime() + DECLINE_COOLDOWN);
        else quiet(b).put(i.kind + ":" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i.result.getItem()) + ":0", b.level().getGameTime() + DECLINE_COOLDOWN / 4);
        p.displayClientMessage(Component.literal("OK - ").append(b.label()).append(" won't ask about that for a while.").withStyle(ChatFormatting.GRAY), true);
        log(b, "declined " + i.key());
    }

    /** [Give 1 & craft]: one of the item from you, then the craft. */
    public static void give(ServerPlayer p, int botId, int token) {
        PartyBotEntity b = offerBot(p, botId, token, false);
        if (b == null) return;
        Idea i = OFFERS.get(b.getUUID());
        if (i.missingItem.isEmpty()) return;
        for (int s = 0; s < p.getInventory().getContainerSize(); s++) {
            ItemStack st = p.getInventory().getItem(s);
            if (!ItemStack.isSameItem(st, i.missingItem)) continue;
            ItemStack one = st.split(1);
            ItemStack left = b.inventory.addItem(one);
            if (!left.isEmpty()) { p.getInventory().add(left); p.displayClientMessage(Component.literal("").append(b.label()).append("'s bag is full.").withStyle(ChatFormatting.RED), true); return; }
            log(b, "given 1 " + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(one.getItem()));
            Idea now = null;
            for (Idea x : ideas(b)) if (x.missing == 0 && x.kind.equals(i.kind) && ItemStack.isSameItem(x.result, i.result)) { now = x; break; }
            if (now == null) { OFFERS.remove(b.getUUID()); OFFER_UNTIL.remove(b.getUUID()); p.displayClientMessage(Component.literal("").append(b.label()).append(" still can't make it.").withStyle(ChatFormatting.GRAY), true); return; }
            do_(b, p, now, false);
            return;
        }
        p.displayClientMessage(Component.literal("You don't have one.").withStyle(ChatFormatting.GRAY), true);
    }

    /** [Craft] / [Repair]. */
    public static void confirm(ServerPlayer p, int botId, int token) {
        PartyBotEntity b = offerBot(p, botId, token, false);
        if (b == null) return;
        Idea i = OFFERS.get(b.getUUID());
        if (i.missing != 0) { give(p, botId, token); return; }   // (only item requests are offered now - crafting itself needs no OK)
        do_(b, p, i, false);
    }

    /** Makes/repairs it. auto: it decided by itself (no "doesn't have what it takes" grumble if the bag changed). p may be null. */
    private static void do_(PartyBotEntity b, ServerPlayer p, Idea i, boolean auto) {
        OFFERS.remove(b.getUUID());
        OFFER_UNTIL.remove(b.getUUID());
        if (b.downed()) { if (p != null && !auto) p.displayClientMessage(Component.literal("").append(b.label()).append(" is down right now.").withStyle(ChatFormatting.RED), true); return; }
        ItemStack made = switch (i.kind) {
            case "craft" -> craft(b, i);
            case "repair_combine" -> combine(b, i);
            default -> anvilRepair(b, i);
        };
        if (made == null || made.isEmpty()) {
            if (p != null && !auto) p.displayClientMessage(Component.literal("").append(b.label()).append(" doesn't have what it takes any more.").withStyle(ChatFormatting.GRAY), true);
            log(b, "failed " + i.key());
            return;
        }
        if (i.kind.equals("craft")) b.autoCrafted++;
        b.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        b.level().playSound(null, b.blockPosition(), i.kind.equals("craft") ? SoundEvents.VILLAGER_WORK_TOOLSMITH : SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.7F, 1.1F);
        if (made.getItem() instanceof ArmorItem) PartyBots.wearBestArmour(b);
        boolean wearing = false;
        for (EquipmentSlot es : EquipmentSlot.values()) if (b.getItemBySlot(es) == made || ItemStack.isSameItemSameTags(b.getItemBySlot(es), made) && es.getType() == EquipmentSlot.Type.ARMOR) wearing = true;
        if (p != null) p.sendSystemMessage(Component.literal("").append(b.label()).append(i.kind.equals("craft") ? " crafted " : " repaired ").append(made.getHoverName())
                .append(wearing ? " and put it on." : ".").withStyle(ChatFormatting.AQUA));
        log(b, "done " + i.key() + " auto=" + auto + " wearing=" + wearing + " chest=" + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(b.getItemBySlot(EquipmentSlot.CHEST).getItem()));
    }

    private static ItemStack craft(PartyBotEntity b, Idea i) {
        if (!(b.level() instanceof ServerLevel s)) return null;
        var opt = s.getRecipeManager().byKey(i.recipe);
        if (opt.isEmpty() || !(opt.get() instanceof CraftingRecipe r)) return null;
        if (freeSlots(b.inventory) == 0 && !b.inventory.canAddItem(r.getResultItem(s.registryAccess()))) return null;   // (a full bag: nothing more made)
        List<Ingredient> ing = new ArrayList<>();
        for (Ingredient x : r.getIngredients()) if (!x.isEmpty()) ing.add(x);
        if (i.fromBase && !takeFromBase(b, ing)) return null;                   // (what it's short of: out of the chests at your base first)
        if (!r.canCraftInDimensions(2, 2) && !hasStation(b, Items.CRAFTING_TABLE, Blocks.CRAFTING_TABLE)) {
            SimpleContainer copy = copyOf(b.inventory);                          // its own table first (none about) - if that leaves it enough
            if (!makeTable(copy) || !match(copy, ing, null).isEmpty() || !makeTable(b.inventory)) return null;
            b.tablesMade++;
            ServerPlayer o = b.owner();
            if (o != null) o.sendSystemMessage(Component.literal("").append(b.label()).append(" made themselves a crafting table.").withStyle(ChatFormatting.GRAY));
            log(b, "made a crafting table");
            PartyBots.testLog(b, "made itself a crafting table for " + BotErrands.id(i.result));
        }
        List<ItemStack> back = new ArrayList<>();
        if (!match(b.inventory, ing, back).isEmpty()) return null;
        ItemStack res = r.getResultItem(s.registryAccess()).copy();
        res.onCraftedBy(b.level(), PartyBots.standIn(b), res.getCount());
        for (ItemStack x : back) put(b, x);
        put(b, res);
        return res;
    }

    // ---------------------------------------------------------------- the chests at your base

    /** How far round a bot it looks for chests at your base. */
    public static final int BASE_REACH = 32;
    /** (Tests) things crafted with something from the chests at your base, and items taken out of them for it. */
    public static int baseCrafts, baseTaken;

    /**
     * The chests (chests, barrels, Home Chests) at your base within {@value #BASE_REACH} blocks of the bot - only when it's
     * standing in your base (a Home Chest's area), and only ones inside it.
     */
    static List<net.minecraft.world.Container> baseChests(PartyBotEntity b) {
        List<net.minecraft.world.Container> out = new ArrayList<>();
        ServerPlayer o = b.owner();
        if (o == null || !(b.level() instanceof ServerLevel l)) return out;
        var base = com.xenowarriors.home.HomeBases.at(l, b.blockPosition());
        if (base == null || !o.getUUID().equals(base.owner())) return out;
        int cx = b.blockPosition().getX() >> 4, cz = b.blockPosition().getZ() >> 4, r = BASE_REACH >> 4;
        for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) {
            if (!l.hasChunk(x, z)) continue;
            for (var be : l.getChunk(x, z).getBlockEntities().values()) {
                if (!(be instanceof net.minecraft.world.level.block.entity.ChestBlockEntity || be instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity
                        || be instanceof com.xenowarriors.home.HomeChestBlockEntity) || !(be instanceof net.minecraft.world.Container c)) continue;
                if (be.getBlockPos().distSqr(b.blockPosition()) > BASE_REACH * BASE_REACH) continue;
                var at = com.xenowarriors.home.HomeBases.at(l, be.getBlockPos());
                if (at == null || !base.equals(at)) continue;
                out.add(c);
            }
        }
        return out;
    }

    /** Its bag and the chests at your base, together (copies), or null if there are no chests there. */
    static SimpleContainer baseStock(PartyBotEntity b) {
        List<net.minecraft.world.Container> cs = baseChests(b);
        if (cs.isEmpty()) return null;
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < b.inventory.getContainerSize(); i++) all.add(b.inventory.getItem(i).copy());
        for (var c : cs) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) all.add(c.getItem(i).copy());
        SimpleContainer sc = new SimpleContainer(Math.max(1, all.size()));
        for (int i = 0; i < all.size(); i++) sc.setItem(i, all.get(i));
        return sc;
    }

    /** (Tests) */
    public static boolean takeFromBaseForTest(PartyBotEntity b, List<Ingredient> ing) { return takeFromBase(b, ing); }

    /** Takes what it's short of for these ingredients out of the chests at your base into its bag. True if it has it all now. */
    static boolean takeFromBase(PartyBotEntity b, List<Ingredient> ing) {
        List<Ingredient> missing = match(b.inventory, ing, null);
        if (missing.isEmpty()) return true;
        List<net.minecraft.world.Container> cs = baseChests(b);
        for (Ingredient x : missing) {
            boolean got = false;
            for (var c : cs) {
                for (int i = 0; i < c.getContainerSize() && !got; i++) {
                    ItemStack s = c.getItem(i);
                    if (s.isEmpty() || !x.test(s)) continue;
                    ItemStack one = c.removeItem(i, 1);
                    ItemStack left = b.inventory.addItem(one);
                    if (!left.isEmpty()) { ItemStack back = c.getItem(i); if (back.isEmpty()) c.setItem(i, left); else back.grow(left.getCount()); return false; }
                    c.setChanged();
                    baseTaken++;
                    got = true;
                }
                if (got) break;
            }
            if (!got) return false;
        }
        baseCrafts++;
        PartyBots.testLog(b, "craft: took " + missing.size() + " item(s) from the chests at the base");
        return match(b.inventory, ing, null).isEmpty();
    }

    private static void put(PartyBotEntity b, ItemStack s) {
        ItemStack left = b.inventory.addItem(s);
        if (!left.isEmpty()) { net.minecraft.world.level.block.Block.popResource(b.level(), b.blockPosition(), left); PartyBots.notifyFull(b); }
    }

    private static ItemStack combine(PartyBotEntity b, Idea i) {
        ItemStack a = at(b, i.slot), o = i.material >= 0 && i.material < b.inventory.getContainerSize() ? b.inventory.getItem(i.material) : ItemStack.EMPTY;
        // (the bag may have changed since the offer: never fold an enchanted copy into another - the grid repair loses them)
        if (!a.is(i.result.getItem()) || !o.is(a.getItem()) || i.material == i.slot || a.isEnchanted() || o.isEnchanted() || !o.isDamageableItem()) return null;
        int max = a.getMaxDamage();
        int left = (max - a.getDamageValue()) + (max - o.getDamageValue()) + max * 5 / 100;
        a.setDamageValue(Math.max(0, max - left));
        b.inventory.setItem(i.material, ItemStack.EMPTY);
        return a;
    }

    private static ItemStack anvilRepair(PartyBotEntity b, Idea i) {
        ItemStack a = at(b, i.slot);
        if (!a.is(i.result.getItem()) || !anvil(b)) return null;
        Ingredient rep = repairIngredient(a);
        if (rep == null) return null;
        int use = i.material;
        for (int j = 0; j < b.inventory.getContainerSize() && use > 0; j++) {
            ItemStack m = b.inventory.getItem(j);
            if (j == i.slot || !rep.test(m)) continue;
            int n = Math.min(use, m.getCount());
            m.shrink(n); use -= n;
            if (m.isEmpty()) b.inventory.setItem(j, ItemStack.EMPTY);
        }
        int used = i.material - use;
        if (used <= 0) return null;
        a.setDamageValue(Math.max(0, a.getDamageValue() - used * a.getMaxDamage() / 4));
        return a;
    }

    /** A bot left or went down: its open offer goes. */
    public static void forget(UUID bot) { OFFERS.remove(bot); OFFER_UNTIL.remove(bot); }

    /** Cooldowns are game times of this world: none carry into another save (singleplayer). */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) { OFFERS.clear(); OFFER_UNTIL.clear(); QUIET.clear(); }

    /** (Tests) the open offer's token, or 0. */
    public static int offerToken(PartyBotEntity b) { Idea i = OFFERS.get(b.getUUID()); return i == null ? 0 : i.token; }

    /** (Tests) forget all cooldowns for this bot. */
    public static void clearQuiet(PartyBotEntity b) { quiet(b).clear(); forget(b.getUUID()); }

    // ---------------------------------------------------------------- the commands the buttons run

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("xenobot")
                .then(Commands.literal("craft").then(Commands.argument("bot", IntegerArgumentType.integer()).then(Commands.argument("token", IntegerArgumentType.integer())
                        .executes(c -> { confirm(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), IntegerArgumentType.getInteger(c, "token")); return 1; }))))
                .then(Commands.literal("give").then(Commands.argument("bot", IntegerArgumentType.integer()).then(Commands.argument("token", IntegerArgumentType.integer())
                        .executes(c -> { give(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), IntegerArgumentType.getInteger(c, "token")); return 1; }))))
                .then(Commands.literal("nocraft").then(Commands.argument("bot", IntegerArgumentType.integer()).then(Commands.argument("token", IntegerArgumentType.integer())
                        .executes(c -> { decline(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "bot"), IntegerArgumentType.getInteger(c, "token")); return 1; })))));
    }
}
