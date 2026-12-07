package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.hitbar.HitBar;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.DivinationConvert;
import com.rs.game.player.actions.divination.DivinationConvert.ConvertMode;
import com.rs.game.player.actions.divination.MemoryInfo;
import com.rs.game.player.actions.divination.WispInfo;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * SKILLS15 divination: the RS3-wiki harvesting equipment and side rewards the native harvest lacked (RS3 wiki pages fetched
 * 4 Oct 2026: Divination, Divination training "Useful equipment", Skillchompa, Memory-crushing scrimshaw, Superior
 * memory-crushing scrimshaw, Energy-gathering scrimshaw, Superior energy-gathering scrimshaw, Memory dowser, Fading memory,
 * Divination fragments).
 * <ul>
 *   <li><b>Skillchompas</b> (Skillchompa "Skillchompa tiers" + "Mechanics"): cobalt / viridian / azure / crimson / crystal
 *       31595-31598, 40995 - Divination level 31/41/51/61/71, "Divination increase" 3% / 6% / 10% / 15% / 22.5% critical
 *       chance; "base experience by 10% on every successful experience-yielding action, and experience equivalent to 5% of a
 *       successful action each time an action is attempted unsuccessfully"; "One skillchompa is consumed each time
 *       experience is granted"; "those that are wielded take priority. If multiple types are in the backpack, the type that
 *       is placed first in the backpack is used first".</li>
 *   <li><b>Scrimshaws</b> (pocket, "Activate/Deactivate", "Check charges"): memory-crushing 38823 (worn 38825) "15% chance to
 *       instantly convert memories", superior 38827 (worn 38826) 20%; energy-gathering 38828 (worn 38830) "15% chance to double
 *       the [[divine energy]] received when gathering memories (this applies even if a memory is not obtained)", superior
 *       38832 (worn 38831) 20%. Activation time: cache param 3109 = 18000 / 24000 ticks ("a total of 3 hours" / "4 hours").
 *       Divination 70 / 80 / 80 / 80 ("requires ... 80 Divination to use" for the superior crusher, the wiki wins over the
 *       cache's param 750 = 70). "When a memory is crushed, it will always be considered a regular memory, even when
 *       gathering from an enriched spring", message "Your scrimshaw allows you to crush the memory."</li>
 *   <li><b>Memory dowser</b> 57521 (off-hand, Divination 80): "Memories can be gathered from wisps from up to 7 game
 *       squares away"; within 2 squares of an energy rift: "Gathered memories are automatically converted at the energy
 *       rift", "+15% chance to receive double memories", "+15 seconds duration to energy springs. This stacks with the perk
 *       of Divination cape. However, the Ethereal Connection buff ... takes priority and overrides the dowser's effect."</li>
 *   <li><b>Fading memory</b> 31713 "Activate" -> 31714 (pocket, 200 charges): "increase the enriched memory gathering chance
 *       by 20%. A charge is used up for each memory gathered"; "all memories (regular and enriched) converted to experience
 *       provide 25% more experience. Each memory converted will use up one charge, enriched memory will use up two.
 *       Memories converted to energy will not use up a charge"; "small chance they may spawn a chronicle fragment ... This
 *       cannot become an enhanced chronicle fragment"; "You already have an active fading memory." / "You have an active
 *       fading memory in your bank."</li>
 *   <li><b>Divination fragments</b> 41711 (currency pouch row 2087): "from level 70 ... 90 to 110 fragments are received at
 *       5-minute intervals, with a 1/2,500 chance of receiving an additional 3,600"; "At level 99, 2x ... At level 120, 3x
 *       ... At 200 million experience, 4x"; "no longer able to obtain Divination Fragments when they already own the Elder
 *       Divination outfit set"; unlock and gain messages verbatim.</li>
 *   <li><b>Spring time bar</b> (Divination#Harvesting): "There is a blue bar above each wisp as it is being harvested
 *       allowing you to see how much time is left. With one person harvesting from a wisp the bar will begin at 50% filled"
 *       - so the bar's full scale is 120 seconds. Hitbar 49 is the paired 950 blue progress gauge (pinned in
 *       Native950Hitbars); the retail spring bar's own id is unpublished: INFERRED.</li>
 * </ul>
 * APPROX (wiki silent): fading-memory chronicle chance 1 in 100 per memory converted to experience; scrimshaw/fading memory
 * activation, deactivation, charge and depletion chat lines (local wording); an under-levelled skillchompa is skipped rather
 * than refusing the harvest; dowser reach uses the Chebyshev distance on the same plane.
 */
public final class Native950DivinationSkills15 {
    private Native950DivinationSkills15() { }
    static volatile IntUnaryOperator rolls = n -> ThreadLocalRandom.current().nextInt(n);
    static volatile LongSupplier clock = com.rs.utils.Utils::currentTimeMillis;
    private static Object verified;

    // ------------------------------------------------------------------ ids (verified by name against the paired cache)
    static final int[] CHOMPAS = {31595, 31596, 31597, 31598, 40995};
    static final String[] CHOMPA_NAMES = {"Cobalt skillchompa", "Viridian skillchompa", "Azure skillchompa", "Crimson skillchompa", "Crystal skillchompa"};
    static final int[] CHOMPA_LEVEL = {31, 41, 51, 61, 71};
    static final double[] CHOMPA_CRIT = {3, 6, 10, 15, 22.5};
    /** INFERRED (legacy 910 DivinationHarvest binding; the 950 sequence carries frame sound 39725 at f14, the spot plays seq 16436). */
    static final int CHOMPA_SEQ = 23793, CHOMPA_SPOT = 3037;
    static final int FADING = 31713, FADING_ACTIVE = 31714, FADING_CHARGES = 200;
    static final int DOWSER = 57521;
    static final int FRAGMENTS_CURRENCY = 58, FRAGMENTS_ROW = 2087, FRAGMENTS_ITEM = 41711;
    /** Scrimshaws: {fresh, worn, percent, level, duration ticks (cache param 3109), kind 0=crush 1=energy}. */
    static final int[][] SCRIMSHAWS = {
        {38823, 38825, 15, 70, 18000, 0}, {38827, 38826, 20, 80, 24000, 0},
        {38828, 38830, 15, 80, 18000, 1}, {38832, 38831, 20, 80, 24000, 1}};
    static final String[] SCRIMSHAW_NAMES = {"Memory-crushing scrimshaw", "Superior memory-crushing scrimshaw", "Energy-gathering scrimshaw", "Superior energy-gathering scrimshaw"};

    static synchronized void verify() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verified == Cache.STORE) return;
        for (int i = 0; i < CHOMPAS.length; i++) name(CHOMPAS[i], CHOMPA_NAMES[i]);
        name(FADING, "Fading memory"); name(FADING_ACTIVE, "Fading memory (a)"); name(DOWSER, "Memory dowser"); name(FRAGMENTS_ITEM, "Divination fragments");
        for (int i = 0; i < SCRIMSHAWS.length; i++) {
            name(SCRIMSHAWS[i][0], SCRIMSHAW_NAMES[i]);
            if (!ItemDefinitions.getItemDefinitions(SCRIMSHAWS[i][1]).name.startsWith(SCRIMSHAW_NAMES[i])) throw new IllegalStateException("Changed scrimshaw " + SCRIMSHAWS[i][1]);
            if (ItemDefinitions.getItemDefinitions(SCRIMSHAWS[i][0]).getCSOpcode(3109, 0) != SCRIMSHAWS[i][4]) throw new IllegalStateException("Changed scrimshaw duration " + SCRIMSHAWS[i][0]);
        }
        Native950CurrencyPouch.Row row = Native950CurrencyPouch.byId(FRAGMENTS_CURRENCY);
        if (row == null || row.row != FRAGMENTS_ROW || row.object != FRAGMENTS_ITEM) throw new IllegalStateException("Changed Divination fragments pouch row");
        verified = Cache.STORE;
    }
    private static void name(int id, String expected) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !expected.equals(d.name)) throw new IllegalStateException("Changed Divination item " + id + ": " + (d == null ? null : d.name));
    }

    // ------------------------------------------------------------------ skillchompas
    static int chompaIndex(int id) { for (int i = 0; i < CHOMPAS.length; i++) if (CHOMPAS[i] == id) return i; return -1; }
    /** The skillchompa a harvest uses: wielded first, then the first backpack slot; under-levelled ones are skipped. */
    static final class Chompa {
        final int tier, slot; final boolean wielded; final Item item;
        Chompa(int tier, int slot, boolean wielded, Item item) { this.tier = tier; this.slot = slot; this.wielded = wielded; this.item = item; }
        double crit() { return CHOMPA_CRIT[tier]; }
    }
    static Chompa chompa(Player p) {
        if (p == null) return null;
        int level = p.getSkills().getLevel(Skills.DIVINATION);
        Item weapon = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (weapon != null) { int tier = chompaIndex(weapon.getId()); if (tier >= 0 && level >= CHOMPA_LEVEL[tier] && weapon.getAmount() > 0) return new Chompa(tier, Equipment.SLOT_WEAPON, true, weapon); }
        for (int slot = 0; slot < 28; slot++) {
            Item held = p.getInventory().getItem(slot); if (held == null) continue;
            int tier = chompaIndex(held.getId()); if (tier >= 0 && level >= CHOMPA_LEVEL[tier] && held.getAmount() > 0) return new Chompa(tier, slot, false, held);
        }
        return null;
    }
    /** "One skillchompa is consumed each time experience is granted." */
    static boolean consume(Player p, Chompa c) {
        if (c == null) return false;
        if (c.wielded) {
            Item now = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
            if (now != c.item || now.getAmount() < 1) return false;
            if (now.getAmount() == 1) p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); else now.setAmount(now.getAmount() - 1);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON); p.getAppearence().generateAppearenceData();
            return true;
        }
        return Native950Skilling.exchangeSlot(p, c.slot, CHOMPAS[c.tier], 1, new Item[0]);
    }

    // ------------------------------------------------------------------ fading memory
    static int fadingCharges(Item i) {
        if (i == null || i.getId() != FADING_ACTIVE || i.getAmount() != 1) return 0;
        int n = i.getCharges(); return n < 1 || n > FADING_CHARGES ? 0 : n;
    }
    static Item wornFading(Player p) { Item i = p == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET); return fadingCharges(i) > 0 ? i : null; }
    static boolean hasActiveFading(Player p) {
        if (p.getEquipment().getItem(Equipment.SLOT_POCKET) != null && p.getEquipment().getItem(Equipment.SLOT_POCKET).getId() == FADING_ACTIVE) return true;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == FADING_ACTIVE) return true; // charged items are distinct stacks
        return false;
    }
    static boolean bankedFading(Player p) {
        if (p.getBank() == null || p.getBank().bankTabs == null) return false;
        for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == FADING_ACTIVE) return true;
        return false;
    }
    /** Uses {@code n} charges of the worn fading memory; at zero it fades (removed). */
    static void useFading(Player p, Item worn, int n) {
        if (worn == null || n < 1 || p.getEquipment().getItem(Equipment.SLOT_POCKET) != worn) return;
        int left = fadingCharges(worn) - n;
        if (left <= 0) {
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); p.getEquipment().refresh(Equipment.SLOT_POCKET);
            p.sendMessage("Your fading memory has faded away."); // APPROX (wiki silent on the depletion line)
        } else worn.setCharges(left);
    }

    // ------------------------------------------------------------------ scrimshaws
    static int scrimshawRow(int id) { for (int i = 0; i < SCRIMSHAWS.length; i++) if (SCRIMSHAWS[i][0] == id || SCRIMSHAWS[i][1] == id) return i; return -1; }
    static int scrimshawLeft(Item i) {
        int row = i == null ? -1 : scrimshawRow(i.getId()); if (row < 0 || i.getAmount() != 1) return 0;
        int n = i.getCharges(); if (n == 0 && i.getId() == SCRIMSHAWS[row][0]) return SCRIMSHAWS[row][4];
        return n < 1 || n > SCRIMSHAWS[row][4] ? 0 : n;
    }
    private static final String ACTIVE = "native950.divination.scrimshaw.active";
    static Item activeScrimshaw(Player p, int kind) {
        if (p == null) return null;
        Object a = p.getTemporaryAttributtes().get(ACTIVE);
        Item pocket = p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if (!(a instanceof Item) || pocket != a || scrimshawLeft(pocket) < 1) return null;
        int row = scrimshawRow(pocket.getId());
        return row >= 0 && SCRIMSHAWS[row][5] == kind && pocket.getId() == SCRIMSHAWS[row][1] ? pocket : null;
    }
    static int scrimshawPercent(Player p, int kind) { Item i = activeScrimshaw(p, kind); return i == null ? 0 : SCRIMSHAWS[scrimshawRow(i.getId())][2]; }

    public static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (id == FADING) return "Activate".equalsIgnoreCase(option);
        if (id == FADING_ACTIVE) return "Check charges".equalsIgnoreCase(option);
        return scrimshawRow(id) >= 0 && ("Check charges".equalsIgnoreCase(option) || "Activate/Deactivate".equalsIgnoreCase(option));
    }
    /** Backpack ({@code worn=false}) or worn-equipment option on a fading memory or Divination scrimshaw. */
    public static void item(Player p, int slot, boolean worn, String option) {
        if (p == null || !p.isNative950() || slot < 0 || slot >= (worn ? 19 : 28)) return;
        Item i = worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot);
        if (i == null || !handlesItem(i.getId(), option)) return;
        verify();
        if (i.getId() == FADING) { activateFading(p, slot); return; }
        if (i.getId() == FADING_ACTIVE) { p.sendMessage("Your fading memory has " + fadingCharges(i) + " charges remaining."); return; }
        int row = scrimshawRow(i.getId()); String name = SCRIMSHAW_NAMES[row].toLowerCase(Locale.ROOT);
        if ("Check charges".equalsIgnoreCase(option)) {
            p.sendMessage("Your " + name + " has " + ((scrimshawLeft(i) * 600L + 999) / 1000) + " seconds of activation time remaining."); return;
        }
        if (!worn || slot != Equipment.SLOT_POCKET) return;
        if (p.getTemporaryAttributtes().get(ACTIVE) == i) {
            p.getTemporaryAttributtes().remove(ACTIVE); publishScrimshaw(p); p.sendMessage("You deactivate your " + name + "."); return;
        }
        if (scrimshawLeft(i) < 1) { p.sendMessage("That scrimshaw's remaining charge is unavailable."); return; }
        if (p.getSkills().getLevelForXp(Skills.DIVINATION) < SCRIMSHAWS[row][3]) {
            p.sendMessage("You need a Divination level of " + SCRIMSHAWS[row][3] + " to activate this scrimshaw."); return;
        }
        Item used = i;
        if (i.getId() == SCRIMSHAWS[row][0]) { // first activation turns the fresh scrimshaw into its worn form, keeping its time
            used = new Item(SCRIMSHAWS[row][1]); used.setCharges(scrimshawLeft(i)); used.generateUUID();
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, used); p.getEquipment().refresh(Equipment.SLOT_POCKET);
        }
        p.getTemporaryAttributtes().put(ACTIVE, used); publishScrimshaw(p);
        p.sendMessage("You activate your " + name + ".");
    }
    /** Called once per game tick: active time drains; at zero the scrimshaw "degrades to dust". */
    public static void tick(Player p) {
        if (p == null) return;
        Object a = p.getTemporaryAttributtes().get(ACTIVE);
        if (!(a instanceof Item)) return;
        Item pocket = p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if (pocket != a || !p.isNative950() || p.hasFinished()) { p.getTemporaryAttributtes().remove(ACTIVE); publishScrimshaw(p); return; }
        int left = scrimshawLeft(pocket) - 1;
        if (left <= 0) {
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); p.getEquipment().refresh(Equipment.SLOT_POCKET);
            p.getTemporaryAttributtes().remove(ACTIVE); publishScrimshaw(p);
            p.sendMessage("Your scrimshaw crumbles to dust."); // APPROX (wiki: "after which it degrades to dust")
            return;
        }
        pocket.setCharges(left);
    }
    static void publishScrimshaw(Player p) {
        if (p == null || !p.isNative950() || !Native950BuffBar.mounted(p)) return;
        Item a = activeScrimshaw(p, 0); if (a == null) a = activeScrimshaw(p, 1);
        if (a == null) Native950BuffBar.clear(p, Native950BuffBar.SCRIMSHAW_ACTIVE);
        else Native950BuffBar.until(p, Native950BuffBar.SCRIMSHAW_ACTIVE, Native950Abilities.clock(p) + scrimshawLeft(a));
    }

    static void activateFading(Player p, int slot) {
        if (hasActiveFading(p)) { p.sendMessage("You already have an active fading memory."); return; }
        if (bankedFading(p)) { p.sendMessage("You have an active fading memory in your bank."); return; }
        Item active = new Item(FADING_ACTIVE); active.setCharges(FADING_CHARGES); active.generateUUID();
        // Charged outputs go through the containers' prepared exchange (as Native950WoodcuttingScrimshaw divides charged items).
        Native950Containers c = Native950Skilling.containers(p);
        Native950Containers.EquipmentChange change = c == null ? null : c.prepareItemExchange(new int[]{slot}, new int[]{FADING}, new int[]{1}, new Item[]{active});
        if (change == null || change.result.moved == 0 || !p.getControlerManager().canDeleteInventoryItem(FADING, 1) || change.commit().moved == 0) {
            p.sendMessage("You need a free backpack space to activate the fading memory."); return; // APPROX (local wording)
        }
        p.getInventory().refresh();
        p.sendMessage("You activate the fading memory."); // APPROX (local wording; the wiki gives none)
    }

    // ------------------------------------------------------------------ memory dowser
    static boolean dowser(Player p) {
        Item off = p == null ? null : p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        return off != null && off.getId() == DOWSER && p.getSkills().getLevel(Skills.DIVINATION) >= 80;
    }
    static final int DOWSER_RANGE = 7, DOWSER_RIFT_RANGE = 2;
    /** "Memories can be gathered from wisps from up to 7 game squares away." */
    public static boolean dowserReach(Player p, NPC npc, int option) {
        if (p == null || npc == null || !dowser(p) || npc.getPlane() != p.getPlane() || !Native950Divination.isHarvestable(npc, option)) return false;
        int dx = Math.max(0, Math.max(npc.getX() - p.getX(), p.getX() - (npc.getX() + npc.getSize() - 1)));
        int dy = Math.max(0, Math.max(npc.getY() - p.getY(), p.getY() - (npc.getY() + npc.getSize() - 1)));
        return Math.max(dx, dy) <= DOWSER_RANGE && !(dx == 0 && dy == 0);
    }
    /** The colony rift within 2 squares of the player (dowser auto-convert), or null. */
    static WorldObject riftNear(Player p) {
        if (p == null || !dowser(p)) return null;
        for (Native950Divination.Colony c : Native950Divination.colonies()) {
            if (c.riftX < p.getX() - 12 || c.riftX > p.getX() + 12 || c.riftY < p.getY() - 12 || c.riftY > p.getY() + 12 || p.getPlane() != 0) continue;
            WorldObject rift = World.getObjectWithType(c.rift(), 10);
            if (rift == null || !Native950Divination.isRift(rift)) continue;
            com.rs.cache.loaders.ObjectDefinitions d = rift.getDefinitions();
            int sx = d == null ? 1 : Math.max(1, d.sizeX), sy = d == null ? 1 : Math.max(1, d.sizeY);
            int dx = Math.max(0, Math.max(rift.getX() - p.getX(), p.getX() - (rift.getX() + sx - 1)));
            int dy = Math.max(0, Math.max(rift.getY() - p.getY(), p.getY() - (rift.getY() + sy - 1)));
            if (Math.max(dx, dy) <= DOWSER_RIFT_RANGE) return rift;
        }
        return null;
    }
    /** Converts one freshly gathered memory at the rift with the player's configured mode; true when it was converted. */
    static boolean autoConvert(Player p, WispInfo tier, boolean enriched, int count) {
        if (count < 1 || tier == null) return false;
        MemoryInfo m = MemoryInfo.values()[tier.ordinal()];
        ConvertMode mode = Native950DivinationConversionUi.mode(p); if (mode == null) mode = ConvertMode.CONVERT_TO_XP;
        boolean boon = Native950Divination.boon(p, m.ordinal());
        double xp = 0; int energy = 0, paid = 0;
        for (int i = 0; i < count; i++) {
            boolean pay = mode == ConvertMode.CONVERT_TO_MORE_XP && p.getInventory().getAmountOf(m.getEnergyId()) - paid >= (enriched ? 10 : 5);
            if (pay) paid += enriched ? 10 : 5;
            xp += DivinationConvert.ordinaryXp(m, enriched, mode, pay, boon);
            if (mode == ConvertMode.CONVERT_TO_ENERGY) {
                double rate = DivinationConvert.ordinaryEnergyRate(m, p.getSkills().getLevel(Skills.DIVINATION), enriched, boon);
                energy += Math.max(1, (int) rate + (ThreadLocalRandom.current().nextDouble() < rate - (int) rate ? 1 : 0) + (Native950DivinationBoosts.overflow(p) ? 1 : 0) + (Native950DivinationHall.cresPerk(p) ? 1 : 0));
            }
        }
        Item[] in = paid > 0 ? new Item[]{new Item(m.getEnergyId(), paid)} : new Item[0];
        Item[] out = energy > 0 ? new Item[]{new Item(m.getEnergyId(), energy)} : new Item[0];
        if ((in.length > 0 || out.length > 0) && !Native950Skilling.exchange(p, in, out)) return false;
        if (mode != ConvertMode.CONVERT_TO_ENERGY && Native950DivinationBoosts.overflow(p)) xp *= 1.05;
        xp = fadingConversion(p, enriched, count, mode, xp);
        Native950Urns.fill(p, Skills.DIVINATION, m.getLevel(), xp);
        p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, xp));
        p.sendMessage(mode == ConvertMode.CONVERT_TO_ENERGY ? "You convert the memory into energy." : paid > 0
                ? "You convert the memory and energy into an enhanced amount of experience." : "You convert the memory into experience.");
        return true;
    }
    /** Fading memory: +25% for memories converted to experience; one charge per memory, two per enriched; none for energy. */
    static double fadingConversion(Player p, boolean enriched, int count, ConvertMode mode, double xp) { return fadingConversion(p, enriched, count, mode, xp, false); }
    /** {@code elder}: converting at the Elder Halls rift, where the escaping chronicle is an elder chronicle ("a chronicle fragment or an elder chronicle"). */
    static double fadingConversion(Player p, boolean enriched, int count, ConvertMode mode, double xp, boolean elder) {
        if (mode == ConvertMode.CONVERT_TO_ENERGY) return xp;
        Item worn = wornFading(p); if (worn == null) return xp;
        useFading(p, worn, count * (enriched ? 2 : 1));
        if (rolls.applyAsInt(100) == 0) { // APPROX (wiki: "a small chance")
            NPC chronicle = Native950DivinationChronicles.spawnPlain(p, elder);
            if (chronicle != null) p.sendMessage(elder ? "<col=c10f06>Your fading memory causes an elder chronicle to escape from the rift!</col>" : "<col=c10f06>Your fading memory causes a chronicle to escape from the rift!</col>");
        }
        return xp * 1.25;
    }

    // ------------------------------------------------------------------ entry points for other owners (wired by their passes)
    /** Summoning owner: Nightmare muspah "3% increased chance of gathering enriched memories" (crit percentage points). */
    public static volatile java.util.function.ToDoubleFunction<Player> familiarCrit = p -> 0;
    /** Summoning owner: Nightmare muspah "5% chance to obtain four times the normal amount of energy" - return the multiplier
     *  for this harvest (1 = none, 4 on a proc). */
    public static volatile java.util.function.ToIntFunction<Player> familiarEnergyMultiplier = p -> 1;
    /** Summoning owner: Light creature "10% chance, increasing to 50% if scrolls are used, of instantly converting harvested
     *  Divination memories" - return true when this harvest's memory converts at once. */
    public static volatile java.util.function.Predicate<Player> familiarConverts = p -> false;
    /** Summoning owner: Waterfiend "5% chance to duplicate resources gathered, including Divination memories and energy". */
    public static volatile java.util.function.Predicate<Player> familiarDuplicates = p -> false;
    /** Magic owner: Prism of Dowsing "10% increased chance of gathering enriched memories to players within 4 tiles of it". */
    public static volatile java.util.function.ToDoubleFunction<Player> prismCrit = p -> 0;
    /** Invention owner: Divine-o-matic vacuum (41083) - return true when a charged vacuum stored this harvest's energy item
     *  (it then does not enter the backpack). */
    public static volatile java.util.function.BiPredicate<Player, Item> vacuumTakesEnergy = (p, energy) -> false;

    // ------------------------------------------------------------------ one harvest's modifiers
    static final class Harvest {
        Chompa chompa; Item fading; int crushPercent, energyPercent; boolean dowserRift; WorldObject rift; double ownerCrit;
        double critBonus() { return (chompa == null ? 0 : chompa.crit()) + (fading == null ? 0 : 20) + ownerCrit; }
    }
    static Harvest begin(Player p) {
        verify();
        Harvest h = new Harvest();
        h.chompa = chompa(p); h.fading = wornFading(p);
        h.crushPercent = scrimshawPercent(p, 0); h.energyPercent = scrimshawPercent(p, 1);
        h.rift = riftNear(p); h.dowserRift = h.rift != null;
        h.ownerCrit = Math.max(0, familiarCrit.applyAsDouble(p)) + Math.max(0, prismCrit.applyAsDouble(p));
        return h;
    }

    // ------------------------------------------------------------------ spring time bar (hitbar 49 on the spring NPC)
    public static final class SpringBar extends HitBar {
        private final int percentage; private final boolean removal;
        SpringBar(int percent, boolean removal) { this.percentage = Math.max(0, Math.min(100, percent)) * 255 / 100; this.removal = removal; }
        @Override public int getType() { return com.rs.game.hitbar.impl.MiningHitBar.PROGRESS; }
        @Override public int getPercentage() { return percentage; }
        public boolean isRemoval() { return removal; }
    }
    /** "With one person harvesting from a wisp the bar will begin at 50% filled": full scale = 120 s. */
    static final long SPRING_BAR_FULL_MS = 120_000L;
    static void springBar(NPC npc) {
        if (npc == null || npc.hasFinished()) return;
        long left = Native950Divination.springRemaining(npc);
        if (left < 0) return;
        npc.getNextHitBars().removeIf(b -> b instanceof SpringBar);
        npc.getNextHitBars().add(new SpringBar((int) Math.min(100, (left * 100 + SPRING_BAR_FULL_MS - 1) / SPRING_BAR_FULL_MS), false));
    }

    // ------------------------------------------------------------------ rift and offer dialogues (Transcript:Energy rift, Transcript:Chronicle fragment)
    /** Feature tag 375 (SKILLS15 divination range): version 1 + flags. Bit 0 = "Yes, and don't ask again" on Empower;
     *  bit 1 = "Yes, and do not ask me again." on backpack Offer-1. A malformed field reads as no flags. */
    static final int TAG = 375, SKIP_EMPOWER = 1, SKIP_OFFER = 2, FRAGMENTS_ANNOUNCED = 4;
    static int flags(Player p) { byte[] b = Native950FeatureState.stored(p).get(TAG); return b != null && b.length == 2 && b[0] == 1 ? b[1] & 7 : 0; }
    static void setFlag(Player p, int flag) { Native950FeatureState.put(p, TAG, new byte[]{1, (byte) (flags(p) | flag)}); }
    static final String NO_MEMORIES = "To use a crater, you will need some memories. These can be gathered from nearby wisps.";
    static final String NO_CHRONICLES = "To empower a crater, you will need some chronicles. These can be captured while gathering from nearby wisps.";
    static boolean hasMemories(Player p) {
        for (MemoryInfo m : MemoryInfo.values())
            if (p.getInventory().containsItem(m.getMemoryId(), 1) || m.hasEnriched() && p.getInventory().containsItem(m.getEnrichedMemoryId(), 1)) return true;
        return false;
    }
    static void noMemories(Player p) { p.sendMessage(NO_MEMORIES); Native950GatheringPopups.centre(p, "To use a crater, you will<br>need some memories.<br>These can be gathered from<br>nearby wisps."); }
    static void noChronicles(Player p) { p.sendMessage(NO_CHRONICLES); Native950GatheringPopups.centre(p, "To empower a crater, you<br>will need some chronicles.<br>These can be captured<br>while gathering from nearby<br>wisps."); }
    /** Rift option 3 "Empower" from the client: the transcript's confirmation, unless switched off. */
    public static void empowerOption(Player p, WorldObject rift) {
        if (p == null || rift == null) return;
        boolean elder = Native950DivinationChronicles.elderRift(rift);
        boolean any = elder ? p.getInventory().containsItem(Native950DivinationChronicles.ELDER, 1) || p.getInventory().containsItem(Native950DivinationChronicles.ENHANCED_ELDER, 1)
                : p.getInventory().containsItem(Native950Divination.CHRONICLE_FRAGMENT, 1) || p.getInventory().containsItem(Native950Divination.ENHANCED_CHRONICLE_FRAGMENT, 1);
        if (!any) { if (elder) p.sendMessage("You have no elder chronicles to offer here."); else noChronicles(p); return; }
        if (elder || (flags(p) & SKIP_EMPOWER) != 0) { Native950Divination.empower(p, rift, Integer.MAX_VALUE); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(
                Native950QuestScript.menu("Empower the crater with chronicles?", Native950QuestScript.labels("Yes.", "No.", "Yes, and don't ask again."),
                        Native950QuestScript.steps(Native950QuestScript.perform(() -> Native950Divination.empower(p, rift, Integer.MAX_VALUE))),
                        Native950QuestScript.steps(),
                        Native950QuestScript.steps(Native950QuestScript.perform(() -> { setFlag(p, SKIP_EMPOWER); Native950Divination.empower(p, rift, Integer.MAX_VALUE); })))),
                () -> Native950Mining.inReach(p, rift)));
    }
    /** Rift option 4 "Check power": message box "Progress to Memory Power: [number]%". */
    static void checkPower(Player p, int percent) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(Native950QuestScript.box("Progress to Memory Power: " + percent + "%")), () -> true));
    }
    /** Colony rift option 5 "Progress" below the 800 memories that open a Guthixian Cache. */
    static void progress(Player p, int n, int target, int entryLevel) {
        if (p.getSkills().getLevelForXp(Skills.DIVINATION) < entryLevel) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(
                    Native950QuestScript.me("I wonder what would happen if I jumped in there? I should get more experience with Divination before I do that!"),
                    Native950QuestScript.box("You unlock access to the Guthixian Cache at level " + entryLevel + " Divination.")), () -> true));
            return;
        }
        p.sendMessage("You need to deposit more memories before you're able to enter the rift. Progress: " + n + " / " + target + ".");
        Native950GatheringPopups.centre(p, "You need to deposit more memories before you're able to enter the rift.<br>Progress: " + n + " / " + target + ".");
    }
    /** Backpack Offer-1 / Offer-All / Offer-X on an ordinary chronicle fragment, with the transcript's confirmations. */
    public static boolean offerOption(Player p, int slot, int id, String option) {
        boolean ordinary = id == Native950Divination.CHRONICLE_FRAGMENT || id == Native950Divination.ENHANCED_CHRONICLE_FRAGMENT;
        if (p == null || option == null || !ordinary || "Offer-X".equalsIgnoreCase(option)) return Native950Divination.offerFragments(p, slot, id, option);
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return false;
        java.util.concurrent.atomic.AtomicBoolean offeredOnce = new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Supplier<java.util.List<Native950QuestScript.Step>> offerOne = () -> (flags(p) & SKIP_OFFER) != 0
                ? Native950QuestScript.steps(offered(p, slot, id, option, offeredOnce))
                : Native950QuestScript.steps(
                    Native950QuestScript.box("Are you sure you want to offer up the chronicles instead of empowering the crater? Empowering the crater will grant you a divination boost and spawn an enriched wisp."),
                    Native950QuestScript.menu("Select an Option", Native950QuestScript.labels("Yes.", "No.", "Yes, and do not ask me again."),
                        Native950QuestScript.steps(offered(p, slot, id, option, offeredOnce)),
                        Native950QuestScript.steps(),
                        Native950QuestScript.steps(Native950QuestScript.perform(() -> setFlag(p, SKIP_OFFER)), offered(p, slot, id, option, offeredOnce))));
        boolean all = "Offer-All".equalsIgnoreCase(option);
        if (!all && (flags(p) & SKIP_OFFER) != 0) return Native950Divination.offerFragments(p, slot, id, option);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> all
                ? Native950QuestScript.steps(Native950QuestScript.menu("Are you sure you want to offer all your: " + ItemDefinitions.getItemDefinitions(id).name + "?",
                        Native950QuestScript.labels("Yes.", "No."), Native950QuestScript.steps(Native950QuestScript.act(offerOne)), Native950QuestScript.steps()))
                : offerOne.get(), () -> offeredOnce.get() || p.getInventory().getItem(slot) == held));
        return true;
    }
    /** Offers, then shows the transcript's box (the ten lore lines that follow it on retail are not reproduced: LIMIT). */
    private static Native950QuestScript.Step offered(Player p, int slot, int id, String option, java.util.concurrent.atomic.AtomicBoolean done) {
        return Native950QuestScript.act(() -> { done.set(true); return Native950Divination.offerFragments(p, slot, id, option)
                ? Native950QuestScript.steps(Native950QuestScript.box("As the chronicle fragments flow from you the following words float in to your mind...")) : null; });
    }

    // ------------------------------------------------------------------ area music
    /** Regional tracks the 910 list lacks, named by the RS3 wiki: Hall of Memories "|music = [[Hall of Memories (music track)|Hall of
     *  Memories]]" (region 8846, the hall at 2207,9102); Guthixian Cache "The soundtrack that plays within the cache is [[Invaders Must
     *  Die II]]" (region 23130, the cache room 5766-5816); Elder Halls (Freneskae) "|music = [[The Elder Halls]]" (region 16994).
     *  Resolved by name against the paired music catalogue like every other region. */
    public static String areaMusic(int region) {
        return region == 8846 ? "Hall of Memories" : region == 23130 ? "Invaders Must Die II" : region == 16994 ? "The Elder Halls" : null;
    }

    // ------------------------------------------------------------------ Divination fragments (currency pouch)
    static final long FRAGMENT_INTERVAL_MS = 5 * 60_000L;
    private static final String FRAGMENT_KEY = "native950.divination.fragments.last";
    static final int[][] ELDER_OUTFIT = {{35978, 35979, 35980, 35981, 35982}};
    /** Called with every Divination XP award (Native950DivinationBoosts.experience). */
    public static void gatherFragments(Player p) {
        if (p == null || !p.isNative950() || Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (p.getSkills().getLevelForXp(Skills.DIVINATION) < 70 || ownsElderOutfit(p)) return;
        if ((flags(p) & FRAGMENTS_ANNOUNCED) == 0) { // "When the ability to gain the fragments is obtained" (once, saved in tag 375)
            setFlag(p, FRAGMENTS_ANNOUNCED);
            p.sendMessage("<col=00ff00>You will now start to gather divination fragments in your currency pouch which can be used to make pieces of the divine simulacrum outfits.</col>");
        }
        Object last = p.getTemporaryAttributtes().get(FRAGMENT_KEY); long now = clock.getAsLong();
        if (!(last instanceof Long)) { p.getTemporaryAttributtes().put(FRAGMENT_KEY, now); return; }
        if (now - (Long) last < FRAGMENT_INTERVAL_MS) return;
        p.getTemporaryAttributtes().put(FRAGMENT_KEY, now);
        verify();
        int amount = 90 + rolls.applyAsInt(21);
        if (rolls.applyAsInt(2500) == 0) amount += 3600;
        double xp = p.getSkills().getXp(Skills.DIVINATION);
        amount *= xp >= 200_000_000 ? 4 : p.getSkills().getLevelForXp(Skills.DIVINATION) >= 120 || xp >= 104_273_167 ? 3 : p.getSkills().getLevelForXp(Skills.DIVINATION) >= 99 ? 2 : 1;
        long added = Native950CurrencyPouch.credit(p, FRAGMENTS_CURRENCY, amount);
        if (added > 0) {
            Native950CurrencyPouch.publish(p, false, false);
            p.sendMessage("<col=00ff00>You have earned " + added + " divination fragments. They have been added to your currency pouch.</col>");
        }
    }
    /** Elder divination outfit 35978-35982 held in equipment, backpack or bank (the outfit is not storable elsewhere natively). */
    static boolean ownsElderOutfit(Player p) {
        for (int id : ELDER_OUTFIT[0]) if (!held(p, id)) return false;
        return true;
    }
    static boolean held(Player p, int id) {
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == id) return true;
        if (p.getInventory().containsItem(id, 1)) return true;
        if (p.getBank() != null && p.getBank().bankTabs != null)
            for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id) return true;
        return false;
    }
}
