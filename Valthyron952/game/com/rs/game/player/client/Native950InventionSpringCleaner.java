package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * BIG8P2 invention: the spring cleaner (RS3 wiki "Spring cleaner", "Calculator:Spring cleaner").
 *
 * <p>Carried in the backpack (or, from the 2000 upgrade, the pocket slot) it acts on a native kill's drops before they
 * reach the floor:
 * <ul>
 * <li>Research - leather armour, bows, battlestaves and jewellery become bonus experience in the skill that makes them:
 * 75% of the creation experience rounded down to a tenth, x2 / x3 / x4 for the 2000 / 3000 / 9000 upgrades; one spring
 * per item; always succeeds.</li>
 * <li>Dismantle - the same items become their base resources in the bank: 70% success (72% / 74% / 75% from the 3000 /
 * 5000 / 9000); a partial success keeps the core material and loses the rest of at least one material; a full failure
 * leaves the item on the floor and uses no spring.</li>
 * <li>High alch (2000+) - metal salvage becomes its High Level Alchemy coins (wiki table), one spring each.</li>
 * <li>Disassembly (3000+) - metal salvage is disassembled into Invention materials, no spring used.</li>
 * </ul>
 * Noted drops are only cleaned by the 9001. Springs and tight springs add one charge each (up to 250,000). Springs used
 * in research and dismantle mode count towards the upgrades (200 / 600 / 1,800 / 4,000 / 10,000 cumulative), which the
 * carried cleaner performs itself; "Quick upgrade" spends backpack springs directly.
 *
 * <p>Operate opens native1615 with60 saved item-group settings and nine noted-drop switches. The partial/full failure
 * split of a failed dismantle is not published; half each is used.
 * Only drops that reach the kill's floor are cleaned (reward chests and interfaces are not, as on the wiki). The 5000's
 * chatter is not ported. Saved in feature tag 79.
 */
public final class Native950InventionSpringCleaner {
    public static final int[] CLEANERS = {31612, 34769, 34770, 34771, 34772, 34773};
    static final int[] UPGRADE_AT = {0, 200, 600, 1800, 4000, 10000};
    static final String[] TIER_NAME = {"Spring cleaner", "Spring cleaner 2000", "Spring cleaner 3000", "Spring cleaner 5000", "Spring cleaner 9000", "Spring cleaner 9001"};
    public static final int SPRING = 31613, TIGHT_SPRING = 36090, MAX_CHARGES = 250000, COINS = 995;
    static final String[] CATEGORY = {"Leather armour", "Bows", "Battlestaves", "Jewellery"};
    static final String[] CATEGORY_KEY = {"leather", "bows", "battlestaves", "jewellery"};
    static final int MODE_OFF = 0, MODE_RESEARCH = 1, MODE_DISMANTLE = 2, SALVAGE_MODE_OFF = 0, SALVAGE_MODE_ALCH = 1, SALVAGE_MODE_DISASSEMBLE = 2;
    static final String[] METALS = {"bronze", "iron", "steel", "mithril", "adamant", "rune", "orikalkum", "necronium"};
    static final String[] SIZES = {"Tiny", "Small", "Medium", "Large", "Huge"};
    static final String[] SHAPES = {"bladed", "blunt", "plated", "spiky"};
    /** High Level Alchemy value of each salvage, [size][metal] (wiki "High alch mode" table). */
    static final int[][] SALVAGE_ALCH = {
            {20, 65, 240, 600, 2000, 8000, 25000, 100000}, {40, 130, 480, 1200, 4000, 16000, 50000, 175000},
            {60, 195, 720, 1800, 6000, 24000, 75000, 250000}, {80, 260, 960, 2400, 8000, 32000, 100000, 325000},
            {100, 325, 1200, 3000, 10000, 40000, 125000, 400000}};
    static Random random = new Random();

    private Native950InventionSpringCleaner() {}

    static final class Row {
        final int item, category; final double creationXp; final int core, coreQty; final int[][] mats;
        Row(int item, int category, double creationXp, int core, int coreQty, int[][] mats) {
            this.item = item; this.category = category; this.creationXp = creationXp; this.core = core; this.coreQty = coreQty; this.mats = mats;
        }
        int skill() { return category == 1 ? Skills.FLETCHING : Skills.CRAFTING; }
        /** floor(creation XP x 0.75 to a tenth). */
        double baseBonus() { return Math.floor(creationXp * 0.75 * 10) / 10.0; }
    }

    private static Map<Integer, Row> rows;
    private static Map<Integer, Integer> salvage;

    private static Map<String, Integer> names;

    /** The first plain (unnoted, unlent) 950 item with this exact name; one pass over the cache builds the index. */
    static synchronized int itemNamed(String name) {
        if (names == null) {
            Map<String, Integer> out = new HashMap<>();
            for (int id = 1; id < 70000; id++) {
                com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(id);
                if (d != null && d.name != null && d.certTemplateId == -1 && d.lendTemplateId == -1) out.putIfAbsent(d.name, id);
            }
            names = out;
        }
        Integer id = names.get(name);
        if (id == null) throw new IllegalStateException("No 950 item named " + name);
        return id;
    }

    static synchronized Map<Integer, Row> rows() {
        if (rows != null) return rows;
        Map<Integer, Row> out = new LinkedHashMap<>();
        Map<String, Integer> ids = new HashMap<>();
        try (InputStream in = Native950InventionSpringCleaner.class.getResourceAsStream("/native950/invention/spring-cleaner-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing spring-cleaner-950.tsv");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] c = line.split("\t");
                int category = Arrays.asList(CATEGORY_KEY).indexOf(c[0]);
                int item = ids.computeIfAbsent(c[1], Native950InventionSpringCleaner::itemNamed);
                int core = "-".equals(c[3]) ? -1 : ids.computeIfAbsent(c[3], Native950InventionSpringCleaner::itemNamed);
                List<int[]> mats = new ArrayList<>();
                if (!"-".equals(c[5])) for (String m : c[5].split(",")) {
                    String[] kv = m.split(":");
                    mats.add(new int[]{ids.computeIfAbsent(kv[0], Native950InventionSpringCleaner::itemNamed), Integer.parseInt(kv[1])});
                }
                out.put(item, new Row(item, category, Double.parseDouble(c[2]), core, Integer.parseInt(c[4]), mats.toArray(new int[0][])));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        rows = Collections.unmodifiableMap(out);
        return rows;
    }

    /** Salvage item id -> high alch value (every size/metal/shape by cache name). */
    static synchronized Map<Integer, Integer> salvage() {
        if (salvage != null) return salvage;
        Map<String, Integer> wanted = new HashMap<>();
        for (int s = 0; s < SIZES.length; s++) for (int m = 0; m < METALS.length; m++) for (String shape : SHAPES)
            wanted.put(SIZES[s] + " " + shape + " " + METALS[m] + " salvage", SALVAGE_ALCH[s][m]);
        Map<Integer, Integer> out = new HashMap<>();
        Set<String> found = new HashSet<>();
        for (int id = 1; id < 70000; id++) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(id);
            if (d == null || d.certTemplateId != -1 || d.name == null) continue;
            Integer v = wanted.get(d.name);
            if (v != null) { out.put(id, v); found.add(d.name); }
        }
        wanted.keySet().removeAll(found);
        // Necronium salvage exists in five shape/size pairs only (the 950 cache has exactly those five).
        wanted.keySet().removeIf(n -> n.contains(" necronium ") && found.stream().filter(x -> x.contains(" necronium ")).count() == 5);
        if (!wanted.isEmpty()) throw new IllegalStateException("No 950 salvage named " + wanted.keySet());
        salvage = Collections.unmodifiableMap(out);
        return salvage;
    }

    /** Native settings group: armour material, bow wood, jewellery gem, battlestaves, then metal/size. */
    static int group(int id) {
        String name=Native950Production.name(id).toLowerCase(Locale.ROOT);Row row=rows().get(id);
        if(row!=null){
            if(row.category==0){if(id==1169)return 0;String[] prefixes={"leather","hard leather","snakeskin","green dragonhide","blue dragonhide","red dragonhide","black dragonhide"};
                for(int n=0;n<prefixes.length;n++)if(name.startsWith(prefixes[n]))return n;}
            if(row.category==1){String[] prefixes={"oak","willow","maple","yew","magic"};for(int n=0;n<5;n++)if(name.startsWith(prefixes[n]))return 8+n;return 7;}
            if(row.category==2)return 19;
            if(row.category==3){String[] prefixes={"gold","sapphire","emerald","ruby","diamond","dragonstone"};for(int n=0;n<6;n++)if(name.startsWith(prefixes[n]))return 13+n;}
            throw new IllegalStateException("Unmapped spring cleaner recipe "+id+" "+name);
        }
        if(!salvage().containsKey(id))return -1;
        for(int m=0;m<METALS.length;m++)if(name.contains(" "+METALS[m]+" salvage"))
            for(int z=0;z<SIZES.length;z++)if(name.startsWith(SIZES[z].toLowerCase(Locale.ROOT)+" "))return 20+m*5+z;
        throw new IllegalStateException("Unmapped spring cleaner salvage "+id);
    }
    static int mode(Native950InventionDeviceState s,int group){
        if(group<0||group>=60)return 0;if(s.springGroups!=null)return s.springGroups[group];
        return group>=20?s.salvageMode:s.modes[group<7?0:group<13?1:group<19?3:2];
    }
    static void materializeGroups(Native950InventionDeviceState s){
        if(s.springGroups!=null)return;int[] values=new int[60];for(int n=0;n<60;n++)values[n]=mode(s,n);s.springGroups=values;
    }
    static int notedIndex(int group){return group<7?0:group<13?1:group<19?2:group==19?3:4+(group-20)%5;}
    static boolean notedEnabled(Native950InventionDeviceState s,int group){return (s.springNoted&(1<<notedIndex(group)))!=0;}

    // ------------------------------------------------------------------ the carried cleaner

    static int tierOf(int id) { for (int i = 0; i < CLEANERS.length; i++) if (CLEANERS[i] == id) return i; return -1; }

    /** The best cleaner the player carries: backpack, or the pocket slot from the 2000 upgrade. -1 when none. */
    static int carriedTier(Player p) {
        int best = -1;
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null) best = Math.max(best, tierOf(it.getId())); }
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if (pocket != null && tierOf(pocket.getId()) >= 1) best = Math.max(best, tierOf(pocket.getId()));
        return best;
    }

    static int researchMultiplier(int tier) { return tier >= 4 ? 4 : tier >= 2 ? 3 : tier >= 1 ? 2 : 1; }
    static int dismantleChance(int tier) { return tier >= 4 ? 75 : tier >= 3 ? 74 : tier >= 2 ? 72 : 70; }

    // ------------------------------------------------------------------ the drop hook

    /**
     * Called for each item of a native kill drop before it is placed (beside the drop cleaners). True when the spring
     * cleaner handled all of it (nothing is placed).
     */
    public static boolean consume(Player p, Item drop, WorldTile tile) {
        if (p == null || !p.isNative950() || p.hasFinished() || drop == null || drop.getAmount() < 1) return false;
        int tier;
        try { tier = carriedTier(p); } catch (RuntimeException unavailable) { return false; }
        if (tier < 0) return false;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        int id = drop.getId(), base = Native950Invention.baseItem(id);
        boolean noted = base >= 0 && base != id;
        if (noted && tier < 5) return false;
        if (base < 0) return false;
        int amount = drop.getAmount();
        int group=group(base);if(group<0||(noted&&!notedEnabled(s,group)))return false;
        int configured=mode(s,group);
        Integer alch = salvage().get(base);
        if (alch != null) {
            if (configured == SALVAGE_MODE_ALCH && tier >= 1) return alchSalvage(p, s, base, amount, alch);
            if (configured == SALVAGE_MODE_DISASSEMBLE && tier >= 2 && Native950Invention.requirement(p) == null) return disassembleSalvage(p, base, amount);
            return false;
        }
        Row row = rows().get(base);
        if (row == null) return false;
        int mode = configured;
        if (mode == MODE_RESEARCH) return research(p, s, row, tier, amount);
        if (mode == MODE_DISMANTLE) return dismantle(p, s, row, tier, amount, drop, tile);
        return false;
    }

    static String springsLeft(Native950InventionDeviceState s) {
        return (s.springs <= 10 ? "<col=ff0000>" : "<col=ffcb05>") + "Springs left: " + s.springs + ".";
    }

    static boolean research(Player p, Native950InventionDeviceState s, Row row, int tier, int amount) {
        if (s.springs < amount) return false;
        double bonus = row.baseBonus() * researchMultiplier(tier) * amount;
        s.springs -= amount; spent(p, s, amount);
        Native950InventionBonusXp.add(p, row.skill(), bonus);
        Native950InventionDeviceState.save(p);
        p.sendMessage("<col=ffcb05>Spring cleaner dismantled: <col=00ff00>" + Native950Production.name(row.item) + "</col> x " + amount + ", granting "
                + String.format(Locale.ROOT, "%.1f", bonus) + " bonus XP in " + Skills.SKILL_NAME[row.skill()] + ". " + springsLeft(s), s.springs > 10);
        return true;
    }

    static boolean dismantle(Player p, Native950InventionDeviceState s, Row row, int tier, int amount, Item drop, WorldTile tile) {
        List<Item> bank = new ArrayList<>();
        int succeeded = 0, failed = 0; boolean partial = false;
        boolean canPartial = row.core >= 0 ? row.mats.length > 0 : row.mats.length > 1;
        for (int i = 0; i < amount; i++) {
            if (s.springs - succeeded <= 0) { failed += amount - i; break; }
            if (random.nextInt(100) < dismantleChance(tier)) {
                succeeded++;
                if (row.core >= 0) bank.add(new Item(row.core, row.coreQty));
                for (int[] m : row.mats) bank.add(new Item(m[0], m[1]));
            } else if (canPartial && random.nextBoolean()) {
                // "at least one, but less than all items"; the core material is never destroyed in a partial success.
                succeeded++; partial = true;
                if (row.core >= 0) bank.add(new Item(row.core, row.coreQty));
                int lose = row.core >= 0 ? 1 + random.nextInt(row.mats.length) : 1 + random.nextInt(row.mats.length - 1);
                List<int[]> keep = new ArrayList<>(Arrays.asList(row.mats));
                Collections.shuffle(keep, random);
                for (int k = lose; k < keep.size(); k++) bank.add(new Item(keep.get(k)[0], keep.get(k)[1]));
            } else failed++;
        }
        if (succeeded == 0) {
            p.sendMessage("<col=ffcb05>The spring cleaner gears crunch and it rejects an item.</col>", true);
            p.sendMessage("<col=f20202>The spring cleaner failed to break down an item and it has been left on the floor. No springs were used.</col>", true);
            return false;
        }
        List<Item> merged = merge(bank);
        if (!Native950InventionMachines.bankAll(p, merged)) {
            p.sendMessage("<col=ffcb05>Spring Cleaner Report</col>");
            p.sendMessage("<col=f20202>The spring cleaner was unable to find enough space in your bank.</col>");
            return false;
        }
        s.springs -= succeeded; spent(p, s, succeeded); Native950InventionDeviceState.save(p);
        boolean filter = s.springs > 10;
        if (partial || failed > 0) p.sendMessage("<col=ffcb05>The spring cleaner gears crunch and it " + (partial ? "destroys part of" : "rejects") + " an item.</col>", true);
        for (Item it : merged) p.sendMessage("<col=ffcb05>Item sent to bank: " + Native950Production.name(it.getId()) + " x " + it.getAmount() + ".</col>", filter);
        p.sendMessage("<col=ffcb05>Item dismantled: <col=00ff00>" + Native950Production.name(row.item) + "</col> x " + succeeded + ". " + springsLeft(s), filter);
        if (failed > 0 && tile != null) World.addGroundItem(new Item(drop.getId(), failed), tile, p, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        return true;
    }

    static List<Item> merge(List<Item> items) {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        for (Item i : items) m.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : m.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }

    static boolean alchSalvage(Player p, Native950InventionDeviceState s, int item, int amount, int value) {
        if (Native950RangedMagicAbilityExpansion.goldenTouch(p)) return false; // "An active golden touch ability takes priority"
        if (s.springs < amount) return false;
        long coins = (long) value * amount;
        if (coins > Integer.MAX_VALUE || !Native950Skilling.hasSpace(p, COINS, (int) coins) || !Native950Skilling.giveItem(p, COINS, (int) coins)) return false;
        // "The Spring Cleaner will once again upgrade as it uses charges when high alching salvage."
        s.springs -= amount; spent(p, s, amount); Native950InventionDeviceState.save(p);
        p.sendMessage("<col=ffcb05>Spring cleaner alchemised: <col=00ff00>" + Native950Production.name(item) + "</col> x " + amount + " for " + coins + " coins. " + springsLeft(s), s.springs > 10);
        return true;
    }

    /** Disassembly mode: no spring is used and no upgrade progress is made; the materials go to storage, the XP is awarded. */
    static boolean disassembleSalvage(Player p, int item, int amount) {
        ItemDisassembleData d = Native950Invention.disassembly(item);
        if (d == null || d.getRequiredQuantity() != 1) return false;
        int[] stock = Native950Invention.materials(p), add = new int[Native950Invention.MATERIAL_SLOTS];
        for (int i = 0; i < amount; i++) {
            int[] one = Native950Invention.roll(d, random, Native950InventionResearch.tier(p), Native950InventionDisassembly.masterCape(p), false);
            Native950InventionDisassembly.rollSpecials(item, random, one);
            for (int m = 0; m < add.length; m++) add[m] += one[m];
        }
        int lost = Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        Native950InventionClientVars.sync(p);
        p.getSkills().addXp(Skills.INVENTION, d.getXp() * amount);
        Native950SkillingPets.experience(p, Skills.INVENTION, d.getXp() * amount);
        if (lost > 0) p.sendMessage(lost + " materials were discarded because those components are at their storage cap.");
        p.sendMessage("<col=ffcb05>Spring cleaner disassembled: <col=00ff00>" + Native950Production.name(item) + "</col> x " + amount + ".</col>", true);
        return true;
    }

    /** Springs used in research/dismantle count towards the next upgrade, which the carried cleaner performs. */
    static void spent(Player p, Native950InventionDeviceState s, int springs) {
        s.springsUsed += springs;
        upgradeCarried(p, s);
    }

    static void upgradeCarried(Player p, Native950InventionDeviceState s) {
        int want = 0;
        for (int t = UPGRADE_AT.length - 1; t >= 0; t--) if (s.springsUsed >= UPGRADE_AT[t]) { want = t; break; }
        for (int i = 0; i < 28; i++) {
            Item it = p.getInventory().getItem(i);
            if (it == null || tierOf(it.getId()) < 0 || tierOf(it.getId()) >= want) continue;
            it.setId(CLEANERS[want]); p.getInventory().refresh(i);
            upgraded(p, want);
        }
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if (pocket != null && tierOf(pocket.getId()) >= 0 && tierOf(pocket.getId()) < want) {
            pocket.setId(CLEANERS[want]); p.getEquipment().refresh(Equipment.SLOT_POCKET);
            upgraded(p, want);
        }
    }

    static void upgraded(Player p, int tier) {
        p.sendMessage("<col=00c800>*beep* *boop* Your spring cleaner has upgraded! See what it can now do by 'Operating' it and checking the 'Upgrades' tab.</col>");
        if (tier == 3) p.sendMessage("<col=ff00ff>Spring Cleaner: Spring Cleaner is alive!</col>");
    }

    // ------------------------------------------------------------------ item options

    static boolean isSpring(int id) { return id == SPRING || id == TIGHT_SPRING; }

    public static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (isSpring(id)) return "Add to spring cleaner".equalsIgnoreCase(option) || "Add all to spring cleaner".equalsIgnoreCase(option);
        return tierOf(id) >= 0 && ("Operate".equalsIgnoreCase(option) || "Check charges".equalsIgnoreCase(option));
    }

    public static boolean handlesUse(int a, int b) {
        return isSpring(a) && tierOf(b) >= 0 || isSpring(b) && tierOf(a) >= 0;
    }

    static boolean carriesCleaner(Player p) {
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && tierOf(it.getId()) >= 0) return true; }
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        return pocket != null && tierOf(pocket.getId()) >= 0;
    }

    /** Springs or tight springs added to the cleaner: one charge each (up to 250,000); the springs cannot be reclaimed. */
    public static int addSprings(Player p, int springId, int wanted) {
        return Native950InventionSpringUi.spend(p,springId,wanted,null);
    }

    /** Compatibility entry point: spend up to the next tier; native UI also supports typed amounts/Add all. */
    public static int quickUpgrade(Player p) {
        int progress=Math.max(Native950InventionDeviceState.of(p).springsUsed,UPGRADE_AT[Math.max(0,carriedTier(p))]);
        for(int target:UPGRADE_AT)if(progress<target)return Native950InventionSpringUi.spend(p,-1,target-progress,null);
        return 0;
    }

    public static void item(Player p, int slot, int id, String option) {
        if (isSpring(id)) { addSprings(p, id, "Add to spring cleaner".equalsIgnoreCase(option) ? 1 : Integer.MAX_VALUE); return; }
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        if ("Check charges".equalsIgnoreCase(option)) {
            int tier = tierOf(id), next = -1;
            for (int t = 0; t < UPGRADE_AT.length; t++) if (s.springsUsed < UPGRADE_AT[t]) { next = t; break; }
            p.sendMessage("Your " + TIER_NAME[tier].toLowerCase(Locale.ROOT) + " has " + s.springs + " springs." + (next < 0 ? ""
                    : " " + (UPGRADE_AT[next] - s.springsUsed) + " more springs used will upgrade it to the " + TIER_NAME[next].toLowerCase(Locale.ROOT) + "."));
            return;
        }
        Native950InventionSpringUi.open(p,slot,id);
    }

    /** Boot/acceptance: every row names a 950 item. */
    public static void verifyCacheBindings() {
        if (rows().size() != 74) throw new IllegalStateException("Spring cleaner table changed: " + rows().size());
        for (int i = 0; i < CLEANERS.length; i++)
            if (!TIER_NAME[i].equals(Native950CacheItems.definition(CLEANERS[i]).name)) throw new IllegalStateException("Changed spring cleaner " + CLEANERS[i]);
        salvage();for(int id:rows().keySet())group(id);for(int id:salvage().keySet())group(id);
    }
}
