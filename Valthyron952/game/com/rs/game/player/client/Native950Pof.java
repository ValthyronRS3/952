package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Food;
import com.rs.game.player.client.Native950PofData.Muck;
import com.rs.game.player.client.Native950PofData.Species;
import com.rs.game.player.client.Native950PofDialogue.Page;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.game.player.client.Native950PofState.Pen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;

/**
 * Player-owned farm at Manor Farm ([[Player-owned farm]], [[Manor Farm]]): the native routes for its NPCs, locs and
 * items. Pens, troughs, muck, totems, buyers and the tutorial NPCs are the cache's own per-player multi-locs and
 * multi-NPCs, driven by the varbits {@link Native950PofFarm#varbits} computes from the saved state, so every player sees
 * only their own farm (the wiki: "players can only see their own livestock ... not instanced").
 */
public final class Native950Pof {
    private Native950Pof() { }

    /** Test seams: a clock offset and the random source. */
    static long clockOffset;
    static Random random = new Random();
    static long now() { return System.currentTimeMillis() + clockOffset; }
    private static final Object SENT = new Object();
    private static final Map<NPC,Integer> NATIVE_SLOTS = new java.util.IdentityHashMap<>();
    public static final int BARN_LOC = 2091, BARN_VARBIT = 43320, U_BARN_BUILT = 1 << 15;
    /** The Anachronia storm barn (multi-loc 117416, varbit 47446: 0/1 broken [-, Build], 2/3 built [Store]). */
    public static final int ROOT_BARN_LOC = 117416, ROOT_BARN_VARBIT = 47446;
    static final int BUCKET = 1925, INSECT_REPELLENT = 28;

    // ------------------------------------------------------------------ state

    /** The farm, advanced to now (births and full-pen messages are told to the player). */
    static Native950PofState farm(Player p) {
        Native950PofState s = Native950PofState.of(p);
        s.guildRank = Native950PofGuild.rank(p);
        long now = now();
        Native950PofFarm.leagueAnimals = Native950LeagueRelics.animalWrangler(p);
        if (Native950PofFarm.leagueAnimals) for (Native950PofState.Pen pen : s.pens) for (Native950PofState.Animal animal : pen.animals) { animal.health = 100; animal.happiness = 100; }
        try {
            for (Native950PofFarm.Event e : Native950PofFarm.advance(s, now, random))
                p.sendMessage((e.birth ? "<col=dc7302>" : "<col=d11d05>") + e.text + "</col>");
        } finally { Native950PofFarm.leagueAnimals = false; }
        if (s.tutorial >= Native950PofTutorial.DONE) Native950PofFarm.refreshBuyers(s, now, random);
        return s;
    }
    static void commit(Player p, Native950PofState s) { Native950PofState.save(p, s); publish(p, s, false); }

    static boolean atManor(Player p) { return p != null && p.getPlane() == 0 && p.getX() >= 2616 && p.getX() <= 2696 && p.getY() >= 3320 && p.getY() <= 3400; }
    static boolean atRanch(Player p) { return p != null && p.getPlane() == 0 && p.getX() >= 5136 && p.getX() <= 5240 && p.getY() >= 2300 && p.getY() <= 2424; }
    static boolean atFarm(Player p) { return atManor(p) || atRanch(p); }

    /** The final farm tile and current season select its regional song through the session audio owner. */
    static Native950RegionMusicCatalog.Track seasonalMusic(Player p,Native950RegionMusicCatalog.Track fallback){
        if(!atManor(p))return fallback;
        Native950PofState s=Native950PofState.of(p);
        int season=Native950PofGenetics.season(now(),s.has(Native950PofState.U_SEASONALISER)?s.season:0);
        int[] ids={1462,1463,1460,1464};Native950MusicUi.Row row=Native950MusicUi.row(ids[season-1]);
        return new Native950RegionMusicCatalog.Track(row.name,row.id,row.archive);
    }

    /** Session tick hook (every 10 ticks and on a scene rebuild): keep the farm and its client variables current near it. */
    public static void refresh(Player p) {
        if (p == null || !p.isNative950()) return;
        if (!atFarm(p)) { Native950PofGuild.leave(p); return; }
        try {
            Native950PofState s = farm(p);
            Native950PofState.save(p, s);
            publish(p, s, !Boolean.TRUE.equals(p.getTemporaryAttributtes().get(SENT)));
            Native950PofUi.tick(p, s);
            Native950PofGuild.tick(p, s);
        } catch (RuntimeException failure) {
            System.out.println("[Valthyron952] Player-owned farm refresh failed: " + failure);
        }
    }

    static void publish(Player p, Native950PofState s, boolean force) {
        Map<Integer, Integer> values = Native950PofFarm.varbits(s);
        values.put(BARN_VARBIT, s.has(U_BARN_BUILT) ? 2 : 0);
        values.put(ROOT_BARN_VARBIT, s.has(Native950PofState.U_ROOT_BARN_BUILT) ? 2 : s.has(Native950PofState.U_ROOT_BARN) ? 1 : 0);
        values.put(Native950PofFarmhands.CALLIA_VARBIT, Native950PofFarmhands.hired(s, Native950PofFarmhands.CALLIA) ? 1 : 0);
        values.put(Native950PofFarmhands.ADAM_VARBIT, Native950PofFarmhands.trapperState(s, now()));
        TreeSet<Integer> varps = new TreeSet<>();
        for (Map.Entry<Integer, Integer> v : values.entrySet()) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(v.getKey());
            if (p.getVarsManager().updateVarBit(v.getKey(), v.getValue(), false, false) || force) varps.add(d.baseVar);
        }
        for (int varp : varps) p.getVarsManager().forceSendVar(varp, p.getVarsManager().getValue(varp));
        p.getTemporaryAttributtes().put(SENT, Boolean.TRUE);
    }

    // ------------------------------------------------------------------ checked-animal items
    // Checked animals carry per-instance state (charges + UUID), which the ordinary container exchange refuses by design,
    // so they move with these exact-slot helpers; Native950Interactions re-publishes the backpack after every farm action.

    static boolean giveAnimal(Player p, Item item) {
        for (int slot = 0; slot < 28; slot++)
            if (p.getInventory().getItem(slot) == null) { p.getInventory().items.set(slot, item); p.getInventory().refresh(slot); return true; }
        return false;
    }
    static boolean takeSlot(Player p, int slot, Item expected) {
        if (slot < 0 || slot >= 28 || expected == null || p.getInventory().getItem(slot) != expected) return false;
        p.getInventory().items.set(slot, null); p.getInventory().refresh(slot); return true;
    }

    // ------------------------------------------------------------------ beans ([[Beans]])

    static int beansHeld(Player p, Native950PofState s) { return s.beans + p.getInventory().getNumberOf(Native950PofData.BEANS); }
    static boolean spendBeans(Player p, Native950PofState s, int amount) {
        if (amount < 0 || beansHeld(p, s) < amount) return false;
        int fromPouch = Math.min(s.beans, amount), fromPack = amount - fromPouch;
        if (fromPack > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(Native950PofData.BEANS, fromPack)}, new Item[0])) return false;
        s.beans -= fromPouch;
        return true;
    }
    /** Beans go into the farm's currency pouch (the wiki's cap: one million). Returns what fit. */
    static int addBeans(Player p, Native950PofState s, int amount) {
        int room = Native950PofData.BEANS_MAX - s.beans, added = Math.max(0, Math.min(room, amount));
        s.beans += added;
        if (added < amount) p.sendMessage("You cannot hold more than 1,000,000 beans.");
        return added;
    }

    // ------------------------------------------------------------------ objects

    static int penOfLoc(WorldObject o) {
        if (o == null) return -1;
        int pen = Native950PofData.penOfGate(o.getId());
        if (pen >= 0) return pen;
        return -1;
    }

    /** The Manor Farm bank chest once its Farmers' Market unlock is owned (the multi-loc shows 112369 [-, Use, ...]). */
    public static boolean isBankChest(Player p, WorldObject o) {
        return o != null && o.getId() == Native950PofData.BANK_CHEST_LOC && o.getPlane() == 0 && atFarm(p) && farm(p).has(Native950PofState.U_BANK_CHEST);
    }

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (Native950PofAdvertisementUi.accepts(o, option)) return true;
        if (Native950PofTravel.accepts(o, option)) return true;
        if (o == null || o.getPlane() != 0 || !atFarm(p)) return false;
        int id = o.getId();
        if (id == Native950PofData.BANK_CHEST_LOC) return !isBankChest(p, o) && (option == 1 || option == 2);
        if (Native950PofData.penOfGate(id) >= 0) return option == 1 || option == 2;
        if (Native950PofData.penOfTrough(id) >= 0) return option >= 1 && option <= 3;
        if (Native950PofData.spotOfLoc(id) >= 0) return option == 1;
        if (Native950PofData.penOfTotem(id) >= 0) return option == 1 || option == 2;
        if (id == Native950PofData.BREEDING_LOG_LOC) return option == 1;
        if (id == Native950PofData.SEASONALISER_LOC) return option == 1 || option == 2;
        if (id == BARN_LOC || id == ROOT_BARN_LOC) return option == 1 || option == 2;
        if (Native950PofBees.hive(o) >= 0) return option >= 1 && option <= 4;
        if (id == MANURE_MOUND) return option == 1;
        return false;
    }

    public static void useObject(Player p, WorldObject o, int option) {
        if (Native950PofAdvertisementUi.accepts(o, option)) { Native950PofAdvertisementUi.open(p, o); return; }
        if (Native950PofTravel.accepts(o, option)) { Native950PofTravel.use(p, o, option); return; }
        if(o!=null&&o.getId()==Native950PofData.BANK_CHEST_LOC&&option==1){Native950PofBankUi.open(p,o);return;}
        Native950PofState s = farm(p);
        int id = o.getId(), pen;
        if ((pen = Native950PofData.penOfGate(id)) >= 0) {
            if (!s.built(pen)) {
                if (Native950PofData.farmOf(pen) == Native950PofData.ROOT) { if (option == 1 || option == 2) Native950PofRanch.build(p, s, pen); }
                else if (option == 2) build(p, s, pen); else p.sendMessage("This paddock needs building first.");
            }
            else if (option == 1) Native950PofUi.openPen(p, pen, Native950PofUi.TAB_CHECK, 0); // retail Animal Info (interface 90)
            else Native950PofUi.openPen(p, pen, Native950PofUi.TAB_FARMHANDS, 0); // "Check farmhands": the Farmhands tab
        } else if ((pen = Native950PofData.penOfTrough(id)) >= 0) {
            if (!s.built(pen)) p.sendMessage("You need to build this pen first.");
            else if (option == 1) fill(p, s, pen, -1);
            else if (option == 2) troughContents(p, s, pen);
            else removeMush(p, s, pen);
        } else if (Native950PofData.spotOfLoc(id) >= 0) {
            muckOut(p, s, o);
        } else if ((pen = Native950PofData.penOfTotem(id)) >= 0) {
            totem(p, s, pen, option);
        } else if (id == Native950PofData.BREEDING_LOG_LOC) {
            if (p.getInventory().containsItem(Native950PofData.BREEDING_LOG, 1)) p.sendMessage("You already have a breeding log.");
            else if (Native950Skilling.giveItems(p, new Item[]{new Item(Native950PofData.BREEDING_LOG, 1)})) p.sendMessage("You pick up the Manor Farm breeding log.");
            else p.sendMessage("You need a free backpack space.");
        } else if (id == Native950PofData.SEASONALISER_LOC) {
            seasonaliser(p, s, option);
        } else if (id == BARN_LOC) {
            barn(p, s, option);
        } else if (id == ROOT_BARN_LOC) {
            rootBarn(p, s, option);
        } else if (Native950PofBees.hive(o) >= 0) {
            Native950PofBees.use(p, s, Native950PofBees.hive(o), option);
        } else if (id == MANURE_MOUND) {
            p.getActionManager().setAction(new MoundAction(o));
        } else if (id == Native950PofData.BANK_CHEST_LOC) {
            bankChest(p, s, option);
        }
        commit(p, s);
    }

    // ---- the farm's deposit box / bank chest ([[Bank chest (player-owned farm)]])

    /** The deposit box (before the Farmers' Market "Bank Chest" unlock): Deposit-All banks the backpack. The chest's own Use
     *  opens the bank through the native bank route (Native950Interactions); Collect / Load Last Preset are not routed here. */
    static void bankChest(Player p, Native950PofState s, int option) {
        if (s.has(Native950PofState.U_BANK_CHEST)) { p.sendMessage("This deposit box has been upgraded to a bank chest."); return; }
        int before = p.getInventory().getFreeSlots();
        p.getBank().depositAllInventory(false);
        p.sendMessage(p.getInventory().getFreeSlots() > before ? "You deposit your items into your bank." : "You have nothing the deposit box can take.");
    }

    // ---- building pens ([[Player-owned farm#Pens]])

    static void build(Player p, Native950PofState s, int pen) {
        int size = Native950PofData.PEN_SIZE[pen];
        String[] names = {"", "small", "medium", "large"};
        if (s.deeds[size] <= s.builtCount(size)) { p.sendMessage("You need a " + names[size] + " pen deed from the Farmers' Market to build this pen."); return; }
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < Native950PofData.BUILD_CONSTRUCTION[size]) {
            p.sendMessage("You need a Construction level of " + Native950PofData.BUILD_CONSTRUCTION[size] + " to build this pen."); return;
        }
        Item[] cost = null;
        for (int kit : Native950PofData.PEN_KITS[size]) if (p.getInventory().containsItem(kit, 1)) { cost = new Item[]{new Item(kit, 1)}; break; }
        if (cost == null) {
            int plank = -1, nail = -1;
            for (int id : Native950PofData.PLANK_TIERS[size]) if (p.getInventory().getNumberOf(id) >= Native950PofData.BUILD_PLANKS[size]) { plank = id; break; }
            for (int id : Native950PofData.NAIL_TIERS[size]) if (p.getInventory().getNumberOf(id) >= Native950PofData.BUILD_NAILS[size]) { nail = id; break; }
            if (plank < 0 || nail < 0) {
                p.sendMessage("You need " + Native950PofData.BUILD_PLANKS[size] + " " + (size == 1 ? "oak" : size == 2 ? "teak" : "mahogany") + " planks (or better) and "
                        + Native950PofData.BUILD_NAILS[size] + " " + (size == 1 ? "steel" : size == 2 ? "mithril" : "rune") + " nails (or better), or a pen kit, to build this pen.");
                return;
            }
            cost = new Item[]{new Item(plank, Native950PofData.BUILD_PLANKS[size]), new Item(nail, Native950PofData.BUILD_NAILS[size])};
        }
        if (!Native950Skilling.exchange(p, cost, new Item[0])) { p.sendMessage("You cannot build that right now."); return; }
        s.builtMask |= 1 << pen;
        p.getSkills().addXp(Skills.CONSTRUCTION, Native950PofData.BUILD_XP[size]);
        p.setNextAnimation(new Animation(898));
        p.sendMessage("You build the " + Native950PofData.PEN_NAMES[pen] + ".");
    }

    // ---- pens and animals

    static String label(Animal a) {
        Breed b = a.breedDef();
        int ready = a.stage - a.claimed;
        return b.name + (a.shiny && !b.shinyBreed ? " (shiny)" : "") + " - " + (a.female ? "F" : "M") + ", " + Native950PofData.STAGE_NAMES[a.stage]
                + (ready > 0 ? " *" : "");
    }

    static void info(Player p, Animal a) {
        Species s = a.speciesDef();
        int[] body = Native950PofItems.physique(a);
        StringBuilder foods = new StringBuilder();
        for (Food f : s.foods) { if (foods.length() > 0) foods.append(", "); foods.append(f.mush.toLowerCase()); }
        String growth = a.stage >= Native950PofData.ELDER ? "fully grown" : "grows in about " + Math.max(1, (s.stageMillis(a.stage) - a.age) / 60_000L) + " minutes";
        p.sendMessage(Native950PofItems.describe(a) + ".");
        p.sendMessage("Weight " + body[0] + " g, speed " + body[1] + " gallopers, attractiveness " + body[2] + " beauty marks; " + growth
                + "; eats " + (s.id == Native950PofData.CHINCHOMPA ? "any food (variety mush)" : foods) + ".");
    }

    /** Gathers XP and produce for every stage the animal grew since it was last gathered. */
    static boolean gather(Player p, Native950PofState s, int pen, Animal a) {
        if (!s.pens[pen].animals.contains(a)) { p.sendMessage("That animal is no longer in this pen."); return false; }
        if (a.claimed >= a.stage) { p.sendMessage("This animal has nothing to gather until it grows."); return false; }
        Native950PofFarm.Harvest h = Native950PofFarm.harvest(a, random);
        Item[] items = new Item[h.items.size()];
        for (int i = 0; i < items.length; i++) {
            Item it = h.items.get(i);
            int noted = s.has(Native950PofState.U_NOTED) ? noted(it.getId()) : -1;
            items[i] = new Item(noted > 0 ? noted : it.getId(), it.getAmount());
        }
        if (items.length > 0 && !Native950Skilling.giveItems(p, items)) { p.sendMessage("You need more backpack space to gather this animal's produce."); return false; }
        a.claimed = a.stage;
        if (h.xp > 0) { Native950Farming.award(p, -1, h.xp, Native950Farming.XP_GATHER, a.speciesDef().level); Native950PofGuild.animal(p, h.xp); }
        p.setNextAnimation(new Animation(827));
        p.sendMessage("You gather from your " + a.breedDef().name.toLowerCase() + (items.length == 0 ? "." : " and collect its produce."));
        Native950LeagueRelics.wranglerBonus(p, "farm");
        return true;
    }

    static int noted(int id) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null || d.isNoted() || d.isStackable() || d.getCertId() <= 0) return -1;
            ItemDefinitions n = ItemDefinitions.getItemDefinitions(d.getCertId());
            return n != null && n.isNoted() && n.getCertId() == id ? d.getCertId() : -1;
        } catch (RuntimeException none) { return -1; }
    }

    static boolean remove(Player p, Native950PofState s, int pen, Animal a) {
        if (!s.pens[pen].animals.contains(a)) { p.sendMessage("That animal is no longer in this pen."); return false; }
        if (!giveAnimal(p, Native950PofItems.item(a))) { p.sendMessage("You need a free backpack space to take this animal."); return false; }
        s.pens[pen].animals.remove(a);
        if (Native950PofData.breedingPen(pen)) s.pens[pen].fails = 0; // mitigation resets when an animal leaves
        p.sendMessage("You take your " + a.breedDef().name.toLowerCase() + " out of the pen.");
        return true;
    }

    /** Puts the checked animal in backpack {@code slot} into a pen. */
    static boolean addToPen(Player p, Native950PofState s, int pen, int slot) {
        Item item = p.getInventory().getItem(slot);
        Animal a = Native950PofItems.animal(item);
        if (a == null) { p.sendMessage("Only checked animals can go in a pen. Check an unchecked animal first."); return false; }
        Species sp = a.speciesDef();
        if (!s.built(pen)) { p.sendMessage("You need to build this pen first."); return false; }
        if (!Native950PofData.fits(pen, sp)) { p.sendMessage("That animal needs a " + (sp.size == 1 ? "small" : sp.size == 2 ? "medium" : "large") + " pen."); return false; }
        if (p.getSkills().getLevelForXp(Skills.FARMING) < sp.level) { p.sendMessage("You need a Farming level of " + sp.level + " to raise " + sp.plural + "."); return false; }
        int held = s.species(pen);
        if (held != 0 && held != sp.id) { p.sendMessage("You cannot keep different types of animal in the same pen."); return false; }
        if (s.pens[pen].animals.size() >= Native950PofData.PEN_CAPACITY[pen]) { p.sendMessage("This pen is full."); return false; }
        if (!takeSlot(p, slot, item)) { p.sendMessage("You cannot do that right now."); return false; }
        a.nextFeed = now() + Native950PofFarm.HOUR;
        s.pens[pen].animals.add(a);
        if (Native950PofData.breedingPen(pen)) s.pens[pen].fails = 0;
        if (s.pens[pen].food > 0 && s.pens[pen].foodType != null && !sp.eats(s.pens[pen].foodType))
            p.sendMessage("Your " + sp.plural + " will not eat the " + s.pens[pen].foodType.mush.toLowerCase() + " in this trough.");
        p.sendMessage("You put your " + a.breedDef().name.toLowerCase() + " in the " + Native950PofData.PEN_NAMES[pen] + ".");
        return true;
    }

    // ---- troughs ([[Trough]])

    static void fill(Player p, Native950PofState s, int pen, int onlyItem) {
        Pen trough = s.pens[pen];
        int room = 1000 - trough.food;
        if (room <= 0) { p.sendMessage("The trough is full."); return; }
        boolean chinchompas = s.species(pen) == Native950PofData.CHINCHOMPA;
        int added = 0;
        for (int slot = 0; slot < 28 && room > 0; slot++) {
            Item it = p.getInventory().getItem(slot);
            if (it == null || onlyItem >= 0 && it.getId() != onlyItem) continue;
            Food f = Native950PofData.food(it.getId());
            if (f == null) continue;
            Food into = trough.food == 0 && chinchompas ? Food.VARIETY : f;
            if (trough.food > 0 && trough.foodType != into && !(trough.foodType == Food.VARIETY && chinchompas)) {
                if (onlyItem >= 0) { p.sendMessage("The trough already holds " + trough.foodType.mush.toLowerCase() + ". Remove it as mush before adding different food."); return; }
                continue;
            }
            int take = Math.min(room, it.getAmount());
            if (!Native950Skilling.exchangeSlot(p, slot, it.getId(), take, new Item[0])) continue;
            if (trough.food == 0) trough.foodType = into;
            trough.food += take; room -= take; added += take;
        }
        if (added == 0) { p.sendMessage(onlyItem >= 0 ? "Your animals can't eat that." : "You have no suitable food to put in the trough."); return; }
        p.setNextAnimation(new Animation(832));
        Species sp = Native950PofData.species(s.species(pen));
        p.sendMessage("You add " + added + " food to the trough. It now holds " + trough.food + " " + trough.foodType.mush.toLowerCase() + "."
                + (sp != null && !sp.eats(trough.foodType) ? " Your " + sp.plural + " won't eat it." : ""));
    }

    static void troughContents(Player p, Native950PofState s, int pen) {
        Pen t = s.pens[pen];
        int animals = Math.max(1, (int) t.animals.stream().filter(a -> a.stage != Native950PofData.EGG).count());
        p.sendMessage(t.food == 0 ? "The trough is empty." : "The trough contains " + t.food + " " + t.foodType.mush.toLowerCase() + ": enough for about "
                + t.food / animals + " hours for " + animals + (animals == 1 ? " animal." : " animals."));
    }

    static void removeMush(Player p, Native950PofState s, int pen) {
        Pen t = s.pens[pen];
        if (t.food == 0) { p.sendMessage("The trough is empty."); return; }
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(t.foodType.stackedMush(), t.food)})) { p.sendMessage("You need a free backpack space for the mush."); return; }
        p.sendMessage("You remove " + t.food + " " + t.foodType.mush.toLowerCase() + " from the trough.");
        t.food = 0; t.foodType = null;
    }

    // ---- muck ([[Manure (scenery)]])

    static void muckOut(Player p, Native950PofState s, WorldObject o) {
        int spot = Native950PofData.spotOfLoc(o.getId()), pen = Native950PofData.penOfSpot(spot);
        Muck m = s.pens[pen].muck[spot - Native950PofData.MANURE_FIRST[pen]];
        if (m == Muck.NONE) { p.sendMessage("There is nothing to muck out here."); return; }
        if (p.getSkills().getLevelForXp(Skills.FARMING) < m.level) { p.sendMessage("You need a Farming level of " + m.level + " to muck this out."); return; }
        p.getActionManager().setAction(new MuckAction(o, pen, spot - Native950PofData.MANURE_FIRST[pen], m));
    }

    /** Each 3-tick Muck out gives the muck's XP; a pile clears 1 time in 4 (the wiki: "a chance not to deplete"), filling a bucket if carried. */
    static final class MuckAction extends Action {
        final WorldObject object; final int pen, index; final Muck muck; WorldTile origin;
        MuckAction(WorldObject object, int pen, int index, Muck muck) { this.object = object; this.pen = pen; this.index = index; this.muck = muck; }
        @Override public boolean start(Player p) { origin = new WorldTile(p); setActionDelay(p, 2); p.setNextAnimation(new Animation(2273)); return true; }
        @Override public boolean process(Player p) {
            Native950PofState s = Native950PofState.of(p);
            return p.matches(origin) && s.pens[pen].muck[index] == muck && p.withinDistance(object, 2);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            Native950PofState s = Native950PofState.of(p);
            Native950Farming.award(p, -1, muck.xp, Native950Farming.XP_OTHER, muck.level);
            p.setNextAnimation(new Animation(2273));
            if (random.nextInt(4) == 0) {
                if(s.pens[pen].cowMuck[index])s.cowsCleaned=Math.min(Integer.MAX_VALUE-1,s.cowsCleaned)+1;
                s.pens[pen].cowMuck[index]=false;
                s.pens[pen].muck[index] = Muck.NONE; s.mucked++;
                if (muck.bucketProduct > 0 && p.getInventory().containsItem(BUCKET, 1)
                        && Native950Skilling.exchange(p, new Item[]{new Item(BUCKET, 1)}, new Item[]{new Item(muck.bucketProduct, 1)}))
                    p.sendMessage("You muck out the pile and fill a bucket with " + ItemDefinitions.getItemDefinitions(muck.bucketProduct).getName().toLowerCase() + ".");
                else p.sendMessage("You finish mucking out the pile.");
                commit(p, s);
                return -1;
            }
            return Native950Skilling.cadence(3);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ---- manure mound ([[Manure mound]])

    static final int MANURE_MOUND = 112276, RUBBER_DUCK = 34776, HOMEWORK = 34775;
    /** Turning the mound: 2.5 Farming XP every 2.4 seconds (4 ticks), filling urns; a small chance to tire each turn
     *  (1 in 50 here - the wiki gives none) and 1/10,000 each for Mod Dolan's rubber duck and Mod Daze's homework. */
    static final class MoundAction extends Action {
        final WorldObject mound; WorldTile origin;
        MoundAction(WorldObject mound) { this.mound = mound; }
        @Override public boolean start(Player p) { origin = new WorldTile(p); p.sendMessage("You start turning the manure."); setActionDelay(p, 3); p.setNextAnimation(new Animation(2273)); return true; }
        @Override public boolean process(Player p) { return p.matches(origin) && p.withinDistance(mound, 3); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            Native950Farming.award(p, -1, 2.5, Native950Farming.XP_GATHER, 1);
            p.setNextAnimation(new Animation(2273));
            if (random.nextInt(10000) == 0) Native950Skilling.giveItems(p, new Item[]{new Item(RUBBER_DUCK, 1)});
            if (random.nextInt(10000) == 0) Native950Skilling.giveItems(p, new Item[]{new Item(HOMEWORK, 1)});
            if (random.nextInt(50) == 0) { p.sendMessage("You're tired out and stop for a rest."); return -1; }
            return Native950Skilling.cadence(4);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ---- totems ([[Farm totem]], [[Perks (player-owned farm)]])

    static void totem(Player p, Native950PofState s, int pen, int option) {
        Pen t = s.pens[pen];
        if (!s.built(pen)) { p.sendMessage("You need to build this pen first."); return; }
        if (!t.totem) {
            if (option != 1) return;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(Native950PofData.FARM_TOTEM, 1)}, new Item[0])) { p.sendMessage("You need a farm totem from the Farmers' Market."); return; }
            t.totem = true; p.sendMessage("You place a farm totem by the " + Native950PofData.PEN_NAMES[pen] + ".");
        } else if (option == 1) {
            int species = s.species(pen);
            if (species == 0) { p.sendMessage("The totem has no elder animal to draw a perk from."); return; }
            p.sendMessage("Totem perk tier for " + Native950PofData.species(species).plural + ": " + Native950PofFarm.perkTier(s, species, -1) + " (an elder in one totem pen gives tier 1, in two pens tier 2).");
        } else {
            if (!Native950Skilling.giveItems(p, new Item[]{new Item(Native950PofData.FARM_TOTEM, 1)})) { p.sendMessage("You need a free backpack space."); return; }
            t.totem = false; p.sendMessage("You take the farm totem.");
        }
    }

    // ---- seasonaliser ([[Seasonaliser]])

    static void seasonaliser(Player p, Native950PofState s, int option) {
        if (!s.has(Native950PofState.U_SEASONALISER)) { p.sendMessage("You need to buy the seasonaliser wheel from the Farmers' Market to use this."); return; }
        if (option == 2) { p.sendMessage("The farm season is " + Native950PofGenetics.seasonName(Native950PofGenetics.season(now(), s.season)) + (s.season == 0 ? " (natural)." : ".")); return; }
        Native950PofDialogue.open(p, Native950PofDialogue.choose("Set the farm season",
                "Spring", (Runnable) () -> setSeason(p, 1), "Summer", (Runnable) () -> setSeason(p, 2), "Autumn", (Runnable) () -> setSeason(p, 3),
                "Winter", (Runnable) () -> setSeason(p, 4), "Turn off (natural season)", (Runnable) () -> setSeason(p, 0)));
    }
    static void setSeason(Player p, int season) {
        Native950PofState s = farm(p); s.season = season; commit(p, s);
        p.sendMessage(season == 0 ? "You turn the seasonaliser off." : "You set the farm's season to " + Native950PofGenetics.seasonName(season) + ".");
    }

    // ---- storm barn ([[Player-owned farm#Storm barn]])

    /** The Anachronia storm barn: built with 15,000 each of base camp wood, leaves and hides (Construction 60, 5,600 XP; pen
     *  dbrow 3511 materials 1/3/4 x 15,000), then the same shared storage as the Manor Farm barn. */
    static void rootBarn(Player p, Native950PofState s, int option) {
        if (s.has(Native950PofState.U_ROOT_BARN_BUILT)) { Native950PofUi.openStormBarn(p, s); return; }
        if (!s.has(Native950PofState.U_ROOT_BARN)) { p.sendMessage("You need the Anachronia storm barn deeds from Prehistoric Potterington's Farmers' Market."); return; }
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < 60) { p.sendMessage("You need a Construction level of 60 to build the storm barn."); return; }
        if (s.camp[0] < 15_000 || s.camp[2] < 15_000 || s.camp[3] < 15_000) { p.sendMessage("You need 15,000 wood, 15,000 leaves and 15,000 hides in your camp store to build the storm barn."); return; }
        s.camp[0] -= 15_000; s.camp[2] -= 15_000; s.camp[3] -= 15_000;
        s.unlocks |= Native950PofState.U_ROOT_BARN_BUILT; p.getSkills().addXp(Skills.CONSTRUCTION, 5600);
        p.setNextAnimation(new Animation(898));
        p.sendMessage("You build access to your storm barn on Anachronia.");
    }

    static void barn(Player p, Native950PofState s, int option) {
        if (!s.has(U_BARN_BUILT)) {
            if (!s.has(Native950PofState.U_BARN)) { p.sendMessage("You need the storm barn deeds from the Farmers' Market."); return; }
            if (p.getSkills().getLevel(Skills.CONSTRUCTION) < 60) { p.sendMessage("You need a Construction level of 60 to build the storm barn."); return; }
            // [[Storm barn]]: "The large animal pen kit can be used in place of the nails and planks."
            Item[] cost = p.getInventory().containsItem(44154, 1) ? new Item[]{new Item(44154, 1)} : new Item[]{new Item(8782, 20), new Item(4824, 225)};
            if (!Native950Skilling.exchange(p, cost, new Item[0])) { p.sendMessage("You need 20 mahogany planks and 225 rune nails, or a large animal pen kit."); return; }
            s.unlocks |= U_BARN_BUILT; p.getSkills().addXp(Skills.CONSTRUCTION, 2800); p.sendMessage("You build the storm barn."); return;
        }
        Native950PofUi.openStormBarn(p, s); // retail storm barn screen (interface 41)
    }

    /** Pass 1's storm barn menu (kept for tests and as the documented fallback while interface 41 awaits a live check). */
    static void barnMenu(Player p, Native950PofState s) {
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        labels.add("Store an animal from my backpack (" + s.barn.size() + "/" + s.barnCapacity() + ")");
        actions.add(() -> {
            Native950PofState f = farm(p);
            for (int slot = 0; slot < 28; slot++) {
                Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
                if (a == null) continue;
                if (f.barn.size() >= f.barnCapacity()) { p.sendMessage("Your storm barn is full."); return; }
                if (takeSlot(p, slot, p.getInventory().getItem(slot))) { f.barn.add(a); commit(p, f); p.sendMessage("You store your " + a.breedDef().name.toLowerCase() + " in the barn."); return; }
            }
            p.sendMessage("You have no checked animals to store.");
        });
        for (int i = 0; i < s.barn.size(); i++) {
            Animal a = s.barn.get(i);
            labels.add("Take " + label(a));
            actions.add(() -> {
                Native950PofState f = farm(p);
                if (!f.barn.remove(a)) return;
                if (!giveAnimal(p, Native950PofItems.item(a))) { f.barn.add(a); p.sendMessage("You need a free backpack space."); return; }
                commit(p, f);
            });
        }
        labels.add("Close"); actions.add(() -> { });
        Native950PofDialogue.open(p, Native950PofDialogue.options("Storm barn", labels, actions));
    }

    // ------------------------------------------------------------------ item on object

    public static boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (o == null || !atFarm(p)) return false;
        int id = o.getId();
        if (Native950PofData.penOfGate(id) >= 0) return Native950PofData.isChecked(itemId) || Native950PofData.isUnchecked(itemId);
        if (Native950PofData.penOfTrough(id) >= 0) return Native950PofData.food(itemId) != null;
        if (Native950PofData.penOfTotem(id) >= 0) return itemId == Native950PofData.FARM_TOTEM;
        if (Native950PofBees.hive(o) >= 0) return Native950PofBees.flowerIndex(itemId) >= 0;
        if (id == BARN_LOC || id == ROOT_BARN_LOC) return Native950PofData.isChecked(itemId);
        return false;
    }

    public static void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        Native950PofState s = farm(p);
        int pen;
        if ((pen = Native950PofData.penOfGate(o.getId())) >= 0) {
            if (Native950PofData.isUnchecked(itemId)) p.sendMessage("You need to check that animal before it can go in a pen.");
            else addToPen(p, s, pen, slot);
        } else if ((pen = Native950PofData.penOfTrough(o.getId())) >= 0) {
            if (!s.built(pen)) p.sendMessage("You need to build this pen first."); else fill(p, s, pen, itemId);
        } else if ((pen = Native950PofData.penOfTotem(o.getId())) >= 0) totem(p, s, pen, 1);
        else if (Native950PofBees.hive(o) >= 0) { Native950PofBees.Hive hive = s.hives[Native950PofBees.hive(o)]; hive.advance(now()); Native950PofBees.add(p, hive, itemId); }
        else if (o.getId() == BARN_LOC || o.getId() == ROOT_BARN_LOC) Native950PofUi.storeInBarn(p, s, slot);
        commit(p, s);
    }

    // ------------------------------------------------------------------ NPCs

    static int slot(NPC n) { return n == null ? -1 : Native950PofData.slotOfNpc(n.getId()); }
    static int buyer(NPC n) { if (n == null) return -1; for (int z = 0; z < Native950PofData.BUYER_NPCS.length; z++) if (Native950PofData.BUYER_NPCS[z] == n.getId()) return z; return -1; }

    public static boolean handlesNpc(NPC n, int option) {
        if (n == null) return false;
        if (Native950PofGuild.handlesNpc(n, option)) return true;
        int id = n.getId();
        if (slot(n) >= 0) return option == 1 || option == 3;
        if (buyer(n) >= 0) return option == 1 || option == 4;
        if (id == Native950PofData.GRANNY || id == Native950PofData.PREHISTORIC_POTTERINGTON) return option == 1 || option == 3 || option == 4 || option == 5;
        if (id == Native950PofData.STAN) return option == 1;
        if (id == Native950PofData.SAM || id == Native950PofData.PICKLE || id == Native950PofData.JACK_MULTI || id == Native950PofData.PREZLEEK_MULTI) return option == 1;
        if (id == Native950PofFarmhands.CALLIA_NPC) return option == 1 || option == 3;
        if (id == Native950PofFarmhands.ADAM_NPC) return option == 1;
        if (id == Native950PofData.BABY_SHAKES) return (option == 1 || option == 3) && n.getX() >= 2616 && n.getX() <= 2696 && n.getY() >= 3320 && n.getY() <= 3400;
        return false;
    }

    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option)) return;
        if (n.getId() == Native950PofData.SAM || n.getId() == Native950PofData.STAN) { Native950PofBreedingLogUi.npc(p,n); return; }
        if (Native950PofGuild.handlesNpc(n, option)) { Native950PofGuild.interactNpc(p, n, option); return; }
        Native950PofState s = farm(p);
        int id = n.getId(), slot = slot(n), z = buyer(n);
        if (slot >= 0) {
            int pen = Native950PofData.penOfSlot(slot), index = slot - Native950PofData.SLOT_FIRST[pen];
            Pen t = s.pens[pen];
            if (!s.built(pen) || index >= t.animals.size()) p.sendMessage("There is no animal of yours there.");
            else if (option == 1) Native950PofUi.openPen(p, pen, Native950PofUi.TAB_CHECK, index); // retail Animal Info (interface 90)
            else remove(p, s, pen, t.animals.get(index));
        } else if (z >= 0) {
            if (s.buyerLeft[z] <= 0 || s.tutorial < Native950PofTutorial.DONE) p.sendMessage("This buyer isn't interested in anything right now.");
            else if (option == 4) sell(p, s, z, true);
            else sellMenu(p, s, z);
        } else if (id == Native950PofData.PREHISTORIC_POTTERINGTON) {
            Native950PofRanch.potterington(p, s, option);

        } else if (id == Native950PofData.GRANNY) {
            if (option == 3) Native950PofMarketUi.open(p,n);
            else if (option == 4) farmInformation(p, s);
            else if (option == 5) {
                if (!s.has(Native950PofState.U_ICONS)) p.sendMessage("You need to buy the status icons from the Farmers' Market first.");
                else { s.unlocks ^= Native950PofState.U_ICONS_ON; p.sendMessage("Status icons are now " + (s.has(Native950PofState.U_ICONS_ON) ? "on." : "off.")); }
            } else granny(p, s);
        } else if (id == Native950PofFarmhands.CALLIA_NPC) {
            if (option == 1) Native950PofFarmhands.calliaCollect(p, s);
            else p.sendMessage("Callia is storing " + Native950PofFarmhands.stored(s) + " of your animals (up to ten each of three kinds).");
        } else if (id == Native950PofFarmhands.ADAM_NPC) {
            Native950PofFarmhands.trapper(p, s, now());

        } else if (id == Native950PofData.PICKLE) {
            p.sendMessage("Pickle the cat purrs at you. (You would need a catspeak amulet to understand him.)");
        } else if (id == Native950PofData.JACK_MULTI) {
            Native950PofTutorial.pickUpJack(p, s);
        } else if (id == Native950PofData.PREZLEEK_MULTI) {
            List<Page> pages = Native950PofTutorial.prezleek(p, s); commit(p, s); Native950PofDialogue.open(p, pages);
        } else if (id == Native950PofData.BABY_SHAKES) {
            if (option == 3) babyShakes(p, s);
            else Native950PofDialogue.open(p, Native950PofDialogue.npcPage(Native950PofData.BABY_SHAKES, "I can has animals? I buy any animal, any age - but only for a tenth of what a real buyer pays!"),
                    Native950PofDialogue.choose("Sell to Baby Shakes?", "Sell all my animals", (Runnable) () -> { Native950PofState f = farm(p); babyShakes(p, f); commit(p, f); }, "No thanks", (Runnable) () -> { }));
        }
        commit(p, s);
    }

    static void granny(Player p, Native950PofState s) {
        List<Page> tutorial = Native950PofTutorial.granny(p, s);
        if (tutorial != null) { commit(p, s); Native950PofDialogue.open(p, tutorial); return; }
        if (everSoClever(p, s)||lifeFoundAWay(p,s)) return;
        Native950PofDialogue.open(p, Native950PofDialogue.npcPage(Native950PofData.GRANNY, "Hello dear! How's the farm?"),
                Native950PofDialogue.choose("Granny Potterington",
                        "Farmers' Market", (Runnable) () -> market(p),
                        "Farm information", (Runnable) () -> farmInformation(p, farm(p)),
                        "Goodbye", (Runnable) () -> { }));
    }

    /** [[Ever So Clever]]: talking to Granny with a magical (shiny) male zygomite called Trevor with the Loyal trait hands it over
     *  and unlocks the Trevor pet at the Farmers' Market. */
    static boolean everSoClever(Player p, Native950PofState s) {
        if (s.has(Native950PofState.U_EVER_SO_CLEVER)) return false;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            Animal a = Native950PofItems.animal(item);
            if (a == null || a.speciesDef().id != Native950PofData.ZYGOMITE || !a.shiny || a.female || a.name != Native950PofData.TREVOR_NAME
                    || !a.has(Native950PofData.traitId("Loyal")) || !takeSlot(p, slot, item)) continue;
            s.unlocks |= Native950PofState.U_EVER_SO_CLEVER; commit(p, s);
            Native950PofDialogue.open(p, Native950PofDialogue.npcPage(Native950PofData.GRANNY, "Is that... Trevor? With that magical toe! Oh, you clever thing. Leave him with me, dear.",
                    "If you ever want a Trevor of your own to follow you about, you'll find one at the Farmers' Market."));
            p.sendMessage("<col=00a000>Achievement: Ever So Clever.</col>");
            return true;
        }
        return false;
    }

    /** A real hand-in consumes the exact named shiny chicken; purchased animals are eligible here. */
    static boolean lifeFoundAWay(Player p,Native950PofState s){
        if((s.achievementFlags&4)!=0)return false;
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);Animal a=Native950PofItems.animal(item);
            if(a==null||a.speciesDef().id!=Native950PofData.CHICKEN||!a.shiny||a.female
                ||!"Malcolm".equals(Native950PofObjVars.name(a))||!a.has(Native950PofData.traitId("Chaotic"))||!takeSlot(p,slot,item))continue;
            s.achievementFlags|=4;commit(p,s);
            Native950PofDialogue.open(p,Native950PofDialogue.npcPage(Native950PofData.GRANNY,"A lizard chicken called Malcolm! I'll take good care of him, dear."));
            return true;
        }
        return false;
    }

    static void farmInformation(Player p, Native950PofState s) {
        StringBuilder pens = new StringBuilder();
        for (int pen = 0; pen < Native950PofData.PENS; pen++) {
            if (!s.built(pen)) continue;
            Species sp = Native950PofData.species(s.species(pen));
            pens.append(Native950PofData.PEN_NAMES[pen]).append(": ").append(s.pens[pen].animals.size()).append(sp == null ? " (empty)" : " " + sp.plural)
                    .append(", trough ").append(s.pens[pen].food).append(". ");
        }
        p.sendMessage("Beans in your pouch: " + s.beans + ". Season: " + Native950PofGenetics.seasonName(Native950PofGenetics.season(now(), s.has(Native950PofState.U_SEASONALISER) ? s.season : 0)) + ".");
        p.sendMessage(pens.length() == 0 ? "You have not built any pens yet." : pens.toString().trim());
    }

    // ---- Farmers' Market

    static void market(Player p) { Native950PofMarketUi.openNearest(p,false); }

    static void marketPage(Player p, String title, List<Native950PofMarket.Entry> entries) {
        Native950PofState s = farm(p);
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (Native950PofMarket.Entry e : entries) {
            labels.add(e.label + " - " + e.price + " beans" + (e.locked(p, s) != null ? " (locked)" : ""));
            actions.add(() -> {
                Native950PofState f = farm(p);
                String message = Native950PofMarket.buy(p, f, e);
                commit(p, f); p.sendMessage(message);
            });
        }
        labels.add("Back"); actions.add(() -> market(p));
        Native950PofDialogue.open(p, Native950PofDialogue.options(title + " (" + beansHeld(p, s) + " beans)", labels, actions));
    }

    // ---- selling ([[Player-owned farm#Selling]])

    static int outfitBonus(Player p) {
        if (Native950FarmingBoosts.fullSet(p, Native950FarmingBoosts.MASTER)) return 10;
        if (Native950FarmingBoosts.fullSet(p, Native950FarmingBoosts.ANIMAL)) return 5;
        return 0;
    }

    static List<Integer> sellable(Player p, int species) {
        List<Integer> out = new ArrayList<>();
        for (int slot = 0; slot < 28; slot++) {
            Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
            if (a != null && !a.favourite && (species == 0 || a.speciesDef().id == species)) out.add(slot);
        }
        return out;
    }

    static int price(Player p, Native950PofState s, int z, Animal a) {
        int bonus = outfitBonus(p) + Native950PofGuild.salePercent(s.guildRank, a.shiny); // Competent: shiny +10%, Grandmaster: all +10%
        int saved = a.stage;
        try {
            // Wiki Animal Wrangler: always pay 70% more than a healthy adolescent base, regardless of age/disease.
            if (Native950LeagueRelics.animalWrangler(p)) a.stage = Native950PofData.ADOLESCENT;
            int base = Native950PofFarm.beans(a, bonus, a.breed == s.buyerBreed[z], s.buyerTrait[z] != 0 && a.has(s.buyerTrait[z]));
            return (int) Math.round(base * Native950LeagueRelics.farmBuyerBeanFactor(p));
        } finally { a.stage = saved; }
    }

    static void sellMenu(Player p, Native950PofState s, int z) {
        Species sp = Native950PofData.species(s.buyerSpecies[z]);
        List<Integer> slots = sellable(p, sp.id);
        Breed prefBreed = Native950PofData.breed(s.buyerBreed[z]);
        String want = "I'm after " + s.buyerLeft[z] + " more " + sp.plural + ". I especially like " + prefBreed.name.toLowerCase() + "s"
                + (s.buyerTrait[z] != 0 ? " and the " + Native950PofData.trait(s.buyerTrait[z]).name + " trait." : ".");
        if (slots.isEmpty()) { Native950PofDialogue.open(p, Native950PofDialogue.npcPage(Native950PofData.BUYER_NPCS[z], want, "Bring me some checked " + sp.plural + " (favourites excepted).")); return; }
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int slot : slots) {
            Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
            labels.add(label(a) + " - " + price(p, s, z, a) + " beans");
            actions.add(() -> { Native950PofState f = farm(p); sellSlot(p, f, z, slot); commit(p, f); });
        }
        labels.add("Sell them all"); actions.add(() -> { Native950PofState f = farm(p); sell(p, f, z, true); commit(p, f); });
        labels.add("Nothing"); actions.add(() -> { });
        Native950PofDialogue.open(p, Native950PofDialogue.npcPage(Native950PofData.BUYER_NPCS[z], want), Native950PofDialogue.options("Sell to the buyer", labels, actions));
    }

    static boolean sellSlot(Player p, Native950PofState s, int z, int slot) { return sellSlot(p, s, z, slot, false) >= 0; }
    /** Sells one animal; returns the beans received, or -1. {@code quiet} leaves the message to the caller's total. */
    static int sellSlot(Player p, Native950PofState s, int z, int slot, boolean quiet) {
        Item item = p.getInventory().getItem(slot);
        Animal a = Native950PofItems.animal(item);
        if (a == null || a.favourite || s.buyerLeft[z] <= 0 || a.speciesDef().id != s.buyerSpecies[z]) return -1;
        int beans = price(p, s, z, a);
        if (!takeSlot(p, slot, item)) return -1;
        s.buyerLeft[z]--;
        int got = addBeans(p, s, beans);
        if (!quiet) p.sendMessage("You sell your " + a.breedDef().name.toLowerCase() + " for " + got + " beans.");
        return got;
    }

    /** Sell all / Quick-sell: one info box with the total ([[Player-owned farm]] update history: "Quick-selling animals to buyers
     *  will now trigger an info-box stating the total amount of Beans gained"). */
    static int sell(Player p, Native950PofState s, int z, boolean all) {
        int sold = 0, total = 0;
        for (int slot : sellable(p, s.buyerSpecies[z])) { if (s.buyerLeft[z] <= 0) break; int got = sellSlot(p, s, z, slot, true); if (got >= 0) { sold++; total += got; } }
        if (sold == 0) p.sendMessage("You have no " + Native950PofData.species(s.buyerSpecies[z]).plural + " this buyer wants (favourites are never sold).");
        else {
            String text = "You sell " + sold + (sold == 1 ? " animal" : " animals") + " for a total of " + String.format("%,d", total) + " beans.";
            p.sendMessage(text);
            Native950PofDialogue.open(p, Native950PofDialogue.textPage(text));
        }
        return sold;
    }

    /** Baby Shakes buys every animal in the backpack (checked non-favourites and unchecked, noted too) at 10% of the adolescent base. */
    static int babyShakes(Player p, Native950PofState s) {
        int total = 0, count = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null) continue;
            Breed b = Native950PofData.byUnchecked(item.getId());
            if (b == null) b = Native950PofData.byNotedUnchecked(item.getId());
            Animal a = Native950PofItems.animal(item);
            if (a != null) { if (a.favourite) continue; b = a.breedDef(); }
            if (b == null) continue;
            int amount = a != null ? 1 : item.getAmount();
            if (a != null ? !takeSlot(p, slot, item) : !Native950Skilling.exchangeSlot(p, slot, item.getId(), amount, new Item[0])) continue;
            // Wiki: Baby Shakes pays the full buyer amount on top of the relic bonus (adolescent buyer price when Wrangler).
            int pay;
            if (Native950LeagueRelics.animalWrangler(p) && a != null) {
                int saved = a.stage;
                try {
                    a.stage = Native950PofData.ADOLESCENT;
                    pay = (int) Math.round(Native950PofFarm.beans(a, outfitBonus(p), false, false) * Native950LeagueRelics.farmBuyerBeanFactor(p));
                } finally { a.stage = saved; }
            } else pay = Native950PofFarm.babyShakes(b.def());
            total += pay * amount; count += amount;
        }
        if (count == 0) { p.sendMessage("Baby Shakes looks at your backpack. You have no animals to sell."); return 0; }
        int got = addBeans(p, s, total);
        p.sendMessage("Baby Shakes takes " + count + (count == 1 ? " animal" : " animals") + " for " + got + " beans.");
        return got;
    }

    // ------------------------------------------------------------------ items

    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        if (Native950PofGuild.handlesItem(itemId, option)) return true;
        if (Native950PofData.isUnchecked(itemId)) return "Check".equals(option) || "Release".equals(option);
        if (Native950PofData.isChecked(itemId)) return "Get info".equals(option) || "Toggle favourite".equals(option) || "Release".equals(option);
        if (itemId == Native950PofData.BEANS) return "Add to Currency Pouch".equals(option);
        if (itemId == Native950PofData.BREEDING_LOG) return "Read".equals(option);
        if (Native950PofRanch.compacted(itemId) >= 0) return "Send to camp".equals(option);
        if (itemId == Native950PofData.JACK_ITEM) return "Release".equals(option);
        if (itemId == Native950PofMarket.DINO_FARM_TELEPORT) return "Read".equals(option);
        return false;
    }

    public static void item(Player p, int slot, int itemId, String option) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId) return;
        if (itemId == Native950PofData.BREEDING_LOG && "Read".equals(option)) { Native950PofBreedingLogUi.item(p,slot,false); return; }
        if (Native950PofGuild.handlesItem(itemId, option)) { Native950PofGuild.item(p, slot, itemId); return; }
        Native950PofState s = farm(p);
        if ("Check".equals(option)) checkUnchecked(p, s, slot, item);
        else if ("Get info".equals(option)) { if (Native950PofItems.animal(item) != null) Native950PofUi.openBackpack(p, slot); }
        else if ("Toggle favourite".equals(option)) {
            Animal a = Native950PofItems.animal(item);
            if (a != null) { a.favourite = !a.favourite; Native950PofItems.update(item, a); p.getInventory().refresh(slot); p.sendMessage(a.favourite ? "You mark this animal as a favourite. It will not be traded or sold." : "This animal is no longer a favourite."); }
        } else if ("Release".equals(option)) {
            Native950PofDialogue.open(p, Native950PofDialogue.choose("Release this animal? You cannot reclaim it.",
                    "Yes, release it", (Runnable) () -> {
                        Item now = p.getInventory().getItem(slot);
                        if (now == item && takeSlot(p, slot, item)) {
                            if (itemId == Native950PofData.JACK_ITEM) { Native950PofState f = farm(p); if (f.tutorial == Native950PofTutorial.HAVE_JACK || f.tutorial == Native950PofTutorial.SELL_JACK) f.tutorial = Native950PofTutorial.FETCH_JACK; commit(p, f); }
                            p.sendMessage("You release the animal.");
                        }
                    }, "No", (Runnable) () -> { }));
        } else if ("Add to Currency Pouch".equals(option)) {
            int amount = Math.min(item.getAmount(), Native950PofData.BEANS_MAX - s.beans);
            if (amount <= 0) p.sendMessage("Your bean pouch is full.");
            else if (Native950Skilling.exchangeSlot(p, slot, itemId, amount, new Item[0])) { s.beans += amount; p.sendMessage("You add " + amount + " beans to your currency pouch (" + s.beans + " beans)."); }
        } else if ("Send to camp".equals(option)) Native950PofRanch.sendToCamp(p, s, slot, item);
        else if ("Read".equals(option) && itemId == Native950PofMarket.DINO_FARM_TELEPORT) {
            // Teleports to Prehistoric Potterington (wiki pin 3664,4294 on the ranch map = 5200,2374 here, beside Stan).
            if (Native950Skilling.exchangeSlot(p, slot, itemId, 1, new Item[0]) && !Native950ArchaeologyTravel.teleport(p, new WorldTile(5200, 2373, 0), "the Anachronia Dinosaur Farm"))
                Native950Skilling.giveItems(p, new Item[]{new Item(itemId, 1)});
        }
        commit(p, s);
    }

    // ---- re-rollers ([[Animal name re-roller]], [[Animal trait re-roller]])

    static final int NAME_REROLLER = 44044, TRAIT_REROLLER = 44043;
    public static boolean handlesUse(int a, int b) {
        return (a == NAME_REROLLER || a == TRAIT_REROLLER) && Native950PofData.isChecked(b) || (b == NAME_REROLLER || b == TRAIT_REROLLER) && Native950PofData.isChecked(a);
    }
    public static void use(Player p, int slotA, int idA, int slotB, int idB) {
        boolean aIsTool = idA == NAME_REROLLER || idA == TRAIT_REROLLER;
        Native950PofRerollUi.inventory(p, aIsTool ? slotA : slotB, aIsTool ? idA : idB, aIsTool ? slotB : slotA);
    }

    /** Checking turns an unchecked animal into a checked one with its gender and traits ([[Player-owned farm#Animals]]). */
    static boolean checkUnchecked(Player p, Native950PofState s, int slot, Item item) {
        Breed b = Native950PofData.byUnchecked(item.getId());
        if (b == null) return false;
        if (p.getSkills().getLevelForXp(Skills.FARMING) < b.def().level) { p.sendMessage("You need a Farming level of " + b.def().level + " to check this animal."); return false; }
        Animal a = Native950PofItems.check(item.getId(), random, Native950PofFarm.multiTraitBoost(s, b.def()));
        if (item.getAmount() != 1 || p.getInventory().getItem(slot) != item) { p.sendMessage("You cannot check that right now."); return false; }
        p.getInventory().items.set(slot, Native950PofItems.item(a)); p.getInventory().refresh(slot);
        p.sendMessage("You check the animal: " + Native950PofItems.describe(a) + ".");
        return true;
    }

    // ---- item on NPC (honeycombs and milk, [[Honeycomb (player-owned farm)]])

    public static boolean acceptsItemOnNpc(NPC n, int itemId) {
        return slot(n) >= 0 && (itemId == NAME_REROLLER || itemId == TRAIT_REROLLER || itemId == 43945 || itemId == 43947 || itemId == 43949 || itemId == 43951 || itemId == 43953 || itemId >= 52834 && itemId <= 52838
                || itemId == Native950PofData.STRAWBERRY_MILK || itemId == Native950PofData.VANILLA_MILK || Native950PofData.isChecked(itemId));
    }

    public static void useItemOnNpc(Player p, NPC n, int slotItem, int itemId) {
        Native950PofState s = farm(p);
        int slot = slot(n), pen = Native950PofData.penOfSlot(slot), index = slot - Native950PofData.SLOT_FIRST[pen];
        if (!p.withinDistance(n, 12)) { p.sendMessage("You need to get closer."); return; }
        if (Native950PofData.isChecked(itemId)) { addToPen(p, s, pen, slotItem); commit(p, s); return; }
        if (!s.built(pen) || index >= s.pens[pen].animals.size()) { p.sendMessage("There is no animal of yours there."); return; }
        Animal a = s.pens[pen].animals.get(index);
        if (itemId == NAME_REROLLER || itemId == TRAIT_REROLLER) { Native950PofRerollUi.pen(p, n, s, pen, index, slotItem, itemId); return; }
        if (a.stage == Native950PofData.EGG) { p.sendMessage("Eggs can't eat that."); return; }
        if (itemId >= 52834 && itemId <= 52838) {
            int bit = 1 << (itemId - 52834);
            if ((a.boost & bit) != 0) { p.sendMessage("Your animal is already enjoying that honeycomb."); return; }
            if (!Native950Skilling.exchangeSlot(p, slotItem, itemId, 1, new Item[0])) return;
            Native950AchievementFarm.honey(p,itemId);
            a.boost |= bit; p.sendMessage("Your " + a.breedDef().name.toLowerCase() + " eats the honeycomb. It will help with its next offspring."); commit(p, s); return;
        }
        if (!Native950Skilling.exchangeSlot(p, slotItem, itemId, 1, itemId == Native950PofData.STRAWBERRY_MILK || itemId == Native950PofData.VANILLA_MILK ? new Item[]{new Item(BUCKET, 1)} : new Item[0])) return;
        Native950AchievementFarm.honey(p,itemId);
        if (itemId == 43949 || itemId == 43951 || itemId == 43953) {
            p.sendMessage("Your " + a.breedDef().name.toLowerCase() + " eats the honeycomb. It looks a little " + (itemId == 43949 ? "heavier." : itemId == 43951 ? "faster." : "more attractive."));
            commit(p, s); return;
        }
        if (itemId == 43945) a.happiness = Math.min(100, a.happiness + 10);
        else if (itemId == 43947) a.health = Math.min(100, a.health + 10);
        else if (itemId == Native950PofData.STRAWBERRY_MILK) { a.health = Math.min(100, a.health + random.nextInt(14)); a.happiness = Math.min(100, a.happiness + random.nextInt(9)); }
        else if (itemId == Native950PofData.VANILLA_MILK) { a.health = Math.min(100, a.health + random.nextInt(10)); a.happiness = Math.min(100, a.happiness + 5 + random.nextInt(10)); }
        p.sendMessage("You feed your " + a.breedDef().name.toLowerCase() + ". Health " + a.health + "%, happiness " + a.happiness + "%.");
        commit(p, s);
    }

    // ------------------------------------------------------------------ spawns

    /** Manor Farm's farm NPCs: Granny, Sam, Pickle, Baby Shakes, the 30 pen slots, three buyers and the tutorial NPCs. */
    public static synchronized void populateRegion(int region) {
        if (!verified()) return;
        NATIVE_SLOTS.keySet().removeIf(NPC::hasFinished);
        Native950PofActors.prune();
        for (int[] row : Native950PofData.STATIC_NPCS) spawn(region, row[0], row[1], row[2]);
        for (int k = 0; k < Native950PofData.SLOTS; k++) spawn(region, Native950PofData.SLOT_NPCS[k], Native950PofData.SLOT_TILES[k][0], Native950PofData.SLOT_TILES[k][1]);
        for (int z = 0; z < Native950PofData.BUYER_NPCS.length; z++) spawn(region, Native950PofData.BUYER_NPCS[z], Native950PofData.BUYER_TILES[z][0], Native950PofData.BUYER_TILES[z][1]);
        spawn(region, Native950PofFarmhands.CALLIA_NPC, Native950PofFarmhands.TILES[0][0], Native950PofFarmhands.TILES[0][1]);
        spawn(region, Native950PofFarmhands.ADAM_NPC, Native950PofFarmhands.TILES[1][0], Native950PofFarmhands.TILES[1][1]);
        Native950PofGuild.populateRegion(region);
    }
    /** Places one farm NPC when {@code region} is the region of its tile (idempotent). */
    private static void spawn(int region, int id, int x, int y) {
        WorldTile tile = new WorldTile(x, y, 0);
        if (tile.getRegionId() != region) return;
        for (NPC existing : World.getNPCs()) if (existing != null && existing.getId() == id && existing.matches(tile)) return;
        NPC npc = NPC.createNative950(id, tile, NPCDefinitions.getNPCDefinitions(id).size);
        World.addNative950Npc(npc);
        try { World.updateEntityRegion(npc); } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
        Native950PofActors.register(npc);
        int slot = Native950PofData.slotOfNpc(id);
        if (slot >= 0 && x == Native950PofData.SLOT_TILES[slot][0] && y == Native950PofData.SLOT_TILES[slot][1]) NATIVE_SLOTS.put(npc,slot);
    }

    /** Only the farm's own authored, cache-verified multi-NPC instance may bypass old-cache ID admission. */
    static boolean nativeSlotDefinition(NPC npc) {
        Integer slot = NATIVE_SLOTS.get(npc);
        return slot != null && npc.isNative950() && !npc.hasFinished() && npc.getPlane() == 0
                && npc.getId() == Native950PofData.SLOT_NPCS[slot]
                && npc.getX() == Native950PofData.SLOT_TILES[slot][0]
                && npc.getY() == Native950PofData.SLOT_TILES[slot][1] && verified();
    }

    private static Boolean verified;
    /** The cache still holds the farm's NPCs, locs and varbits where this module expects them. */
    public static synchronized boolean verified() {
        if (verified == null) {
            try { verifyCacheBindings(); verified = true; }
            catch (RuntimeException drift) { System.out.println("[Valthyron952] Player-owned farm disabled: " + drift.getMessage()); verified = false; }
        }
        return verified;
    }

    public static void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/pof-native-slots-950.properties");
        Native950PofActors.verify();
        requireNpc(Native950PofData.GRANNY, "Granny Potterington", "Farmers' Market");
        requireNpc(Native950PofData.SAM, "Sam the sheepdog", "View breeding log");
        requireNpc(Native950PofData.BABY_SHAKES, "Baby Shakes", "'Sell' all");
        requireNpc(Native950PofData.PREHISTORIC_POTTERINGTON, "Prehistoric Potterington", "Farmers' Market");
        requireNpc(Native950PofData.STAN, "Stan the sheepdog", "View breeding log");
        for (int k = 0; k < Native950PofData.SLOTS; k++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(Native950PofData.SLOT_NPCS[k]);
            if (d.transformTo == null || d.varbitId != Native950PofData.SLOT_VARBITS[k]) throw new IllegalStateException("Pen slot NPC " + Native950PofData.SLOT_NPCS[k]);
        }
        for (int z = 0; z < Native950PofData.BUYER_NPCS.length; z++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(Native950PofData.BUYER_NPCS[z]);
            int probe = z < 3 ? 2 : 11, expect = z < 3 ? 25850 : 26730;
            if (d.transformTo == null || d.varbitId != Native950PofData.BUYER_VARBITS[z] || d.transformTo[probe] != expect) throw new IllegalStateException("Buyer NPC " + Native950PofData.BUYER_NPCS[z]);
        }
        for (int[] hand : new int[][]{{Native950PofFarmhands.CALLIA_NPC, Native950PofFarmhands.CALLIA_VARBIT, 8943}, {Native950PofFarmhands.ADAM_NPC, Native950PofFarmhands.ADAM_VARBIT, 8945}}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(hand[0]);
            if (d.transformTo == null || d.varbitId != hand[1] || d.transformTo[1] != hand[2]) throw new IllegalStateException("Farmhand NPC " + hand[0]);
        }
        for (int p = 0; p < Native950PofData.PENS; p++) {
            if (Native950PofData.GATE_VARBITS[p] < 0) continue;
            ObjectDefinitions g = ObjectDefinitions.getObjectDefinitions(Native950PofData.GATE_LOCS[p]);
            if (g.transforms == null || g.configFileId != Native950PofData.GATE_VARBITS[p]) throw new IllegalStateException("Paddock " + Native950PofData.GATE_LOCS[p]);
        }
        for (int p = 0; p < Native950PofData.PENS; p++) {
            ObjectDefinitions t = ObjectDefinitions.getObjectDefinitions(Native950PofData.TROUGH_LOCS[p]);
            if (t.transforms == null || t.configFileId != Native950PofData.TROUGH_VARBITS[p]) throw new IllegalStateException("Trough " + Native950PofData.TROUGH_LOCS[p]);
        }
        for (int k = 0; k < Native950PofData.MANURE_SPOTS; k++) {
            ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(Native950PofData.MANURE_LOC + k);
            if (m.configFileId != Native950PofData.MANURE_VARBIT + k) throw new IllegalStateException("Manure spot " + (Native950PofData.MANURE_LOC + k));
        }
        for (Breed b : Native950PofData.BREEDS) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(b.checked);
            if (d == null || !b.name.startsWith(d.getName().replace(" (tutorial)", "")) && !d.getName().equals(b.name.replace(" (tutorial)", "")))
                throw new IllegalStateException("Checked animal " + b.checked + " is " + (d == null ? "missing" : d.getName()));
            for (int u : b.unchecked) {
                ItemDefinitions ud = ItemDefinitions.getItemDefinitions(u);
                if (ud == null || !ud.getName().contains("(unchecked")) throw new IllegalStateException("Unchecked animal " + u);
            }
        }
    }
    private static void requireNpc(int id, String name, String option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        boolean ok = d != null && name.equals(d.name);
        if (ok) { ok = false; for (String o : d.menuOptions) if (option.equals(o)) ok = true; }
        if (!ok) throw new IllegalStateException("Farm NPC " + id + " changed");
    }
}
