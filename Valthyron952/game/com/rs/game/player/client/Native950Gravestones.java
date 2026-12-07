package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.utils.Utils;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/**
 * Stream death (#7): native gravestones over the durable escrow ledger.
 *
 * <p>Model (wiki "Death (mechanic)" and "Gravestone"): Death holds every seized item from the
 * moment of death ("Death still holds the player's items to reclaim"); the gravestone at the
 * death tile is a FREE retrieval window over those same rows that closes when the timer lapses,
 * with per-item degradation applied only on gravestone retrieval ("Any items that would degrade
 * upon death will do so, when retrieving the item via the gravestone"; none from Death). So the
 * rows already live in {@link Native950DeathLedger} (feature tag 2) while the grave stands:
 * a crash, logout or shutdown never loses an item, and the reclaim fee from Death is the current
 * one. Gravestones themselves are not persisted: on the owner's logout, disconnect or world stop
 * the marker is removed and the items simply remain with Death. Reclaiming a row from Death while
 * the grave stands removes it from the grave as well.
 *
 * <p>Timer: the wiki default Memorial plaque lasts 1:45 (175 ticks), "broken" one minute before
 * collapse (100 ticks left) and "collapsing" 30 seconds before (50 ticks). Repair: once, other
 * players only, "only after the gravestone has deteriorated", +2 minutes (200 ticks). Bless:
 * other players with 70 Prayer, "extends the timer to its maximum 5 minutes" (500 ticks). Signs of
 * respite, Death's deal and higher gravestone tiers are not modelled (stated in the report).
 *
 * <p>Cache identity: the wiki default "Memorial plaque" is NPC 29457 in this cache but publishes
 * no menu options, so the marker placed is the cache's own interactive "Grave marker" family
 * 6565/6566/6567 (Inspect/Repair/Bless with the intact/broken/collapsing forms). A native NPC
 * cannot transform, so each stage change removes the marker and adds the next form at the same
 * tile through the proven authored-NPC route. The owner's retrieval interface (the wiki loot box)
 * is unverified in this client, so "Inspect" by the owner opens the verified chatbox dialogue.
 */
public final class Native950Gravestones {
    public static final int MEMORIAL_PLAQUE = 29457, MARKER = 6565, BROKEN = 6566, COLLAPSING = 6567;
    public static final int DEFAULT_TICKS = 175, BROKEN_AT = 100, COLLAPSING_AT = 50, REPAIR_TICKS = 200, BLESS_TICKS = 500, BLESS_PRAYER = 70;
    /**
     * Five minutes, in ticks. Wiki "Death (mechanic)" #Gravestone: "The player's gravestone timer
     * will silently count down while in Death's office for up to five minutes, then the player gets
     * a message stating that they have spent too long in his office. If the player leaves Death's
     * office before the message, the visible timer will begin at the initial duration of the
     * gravestone." So office time does not eat the grave's own duration; it spends this separate
     * allowance, and overrunning it forfeits the grave (Death keeps the items either way).
     *
     * <p>This became load-bearing in round 4: before it, an unsafe death never reached the office at
     * all, so the question never arose. Now that it does, a 1:45 Memorial plaque would otherwise
     * collapse while its owner was still reading Death's first-death explanation.
     */
    public static final int OFFICE_GRACE = 500;
    private static final String PINS = "/native950/death-950.properties";
    private static final int OPTION_INSPECT = 1, OPTION_REPAIR = 3, OPTION_BLESS = 4;
    private static Object verified;
    private static final Map<String, Grave> GRAVES = new LinkedHashMap<>();
    private static final Map<NPC, Grave> BY_NPC = new IdentityHashMap<>();
    private Native950Gravestones() { }

    static final class Grave {
        final Player owner; final WorldTile tile; final List<Native950DeathLedger.Row> rows;
        /** The bought tier's intact/broken/collapsing family (tier 0 is the 6565 Memorial plaque family). */
        final int intact, brokenForm, collapsingForm; final String tierName;
        /** The timer this grave started with: what "X minutes ago" on the inscription is measured from. */
        final int initialTicks;
        /** The bought tier key: which wiki Text row the inscription reads. */
        final int tierKey;
        NPC npc; int form; int ticks; boolean repaired, blessed;
        /** Ticks this owner has spent inside Death's office since dying; see {@link #OFFICE_GRACE}. */
        int officeTicks;
        Grave(Player owner, WorldTile tile, List<Native950DeathLedger.Row> rows,
              Native950GravestoneTiers.Tier tier, int bonusTicks) {
            this.owner = owner; this.tile = new WorldTile(tile); this.rows = new ArrayList<>(rows);
            this.intact = tier == null ? MARKER : tier.marker;
            this.brokenForm = tier == null ? BROKEN : tier.broken;
            this.collapsingForm = tier == null ? COLLAPSING : tier.collapsing;
            this.tierName = tier == null ? "Memorial plaque" : tier.name;
            this.tierKey = tier == null ? Native950GravestoneTiers.DEFAULT_TIER : tier.key;
            this.form = this.intact;
            this.ticks = Math.min(BLESS_TICKS, (tier == null ? DEFAULT_TICKS : tier.ticks) + Math.max(0, bonusTicks));
            this.initialTicks = this.ticks;
        }
        int minutes() { return Math.max(1, (ticks + 99) / 100); }
    }

    // ------------------------------------------------------------------ cache identity

    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return;
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950Gravestones.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 death bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("Death bindings are not revision 950");
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            if (!key.startsWith("npc.")) throw new IllegalStateException("Unexpected death binding key " + key);
            int id = Integer.parseInt(key.substring(4));
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw))) throw new IllegalStateException("Changed 950 death NPC definition " + id);
        }
        expect(Native950DeathLedger.DEATH_NPC, "Death", 3, "Talk to", null, null, pins);
        expect(MEMORIAL_PLAQUE, "Memorial plaque", 1, null, null, null, pins);
        expect(MARKER, "Grave marker", 1, "Inspect", null, "Bless", pins);
        expect(BROKEN, "Broken grave marker", 1, "Inspect", "Repair", "Bless", pins);
        expect(COLLAPSING, "Collapsing grave marker", 1, "Inspect", "Repair", "Bless", pins);
        // Round 2: the tier table's own enums, families and durations, and the protection item identities.
        Native950GravestoneTiers.verifyCacheBindings();
        Native950DeathProtection.verify();
        Native950GraveTimerHud.verifyCacheBindings();
        if (Native950GravestoneTiers.tiers().size() != Native950GravestoneTiers.MAX_TIER + 1)
            throw new IllegalStateException("950 gravestone tier table is incomplete");
        verified = Cache.STORE;
    }
    private static void expect(int id, String name, int size, String option1, String option3, String option4, Properties pins) {
        if (pins.getProperty("npc." + id) == null) throw new IllegalStateException("Death NPC " + id + " is not pinned");
        NPCDefinitions d = NPCDefinitions.decodeStrict947(id, Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127), null);
        String[] options = d.menuOptions == null ? new String[5] : d.menuOptions;
        if (!name.equals(d.name) || d.size != size || options.length < 5 || !Objects.equals(option1, options[0]) || options[1] != null
                || !Objects.equals(option3, options[2]) || !Objects.equals(option4, options[3]) || options[4] != null || d.transformTo != null)
            throw new IllegalStateException("950 NPC " + id + " no longer matches the death contract: " + d.name + " " + Arrays.toString(options));
    }
    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // ------------------------------------------------------------------ placement and timer

    /**
     * Wiki "Gravestone": "Gravestones do not appear in the Wilderness"; r6 deathrules: the same page's trivia
     * gives a grave "as normal" to a death in "the strip of safe zone north of the Wilderness wall", so only
     * the dangerous area is graveless.
     */
    static boolean eligible(Player player) {
        return player != null && player.isNative950() && !Native950DeathRules.dangerous(player);
    }

    /**
     * Called by the ledger after the rows are durably written. Returns the owner's message. A
     * blocked tile or a full authored roster leaves the items with Death and says so.
     */
    static String place(Player player, List<Native950DeathLedger.Row> rows) { return place(player, rows, 0); }

    /** {@code bonusTicks} is the worn sign of respite's contribution (12/21/30 seconds), capped at 5 minutes. */
    static String place(Player player, List<Native950DeathLedger.Row> rows, int bonusTicks) {
        if (player == null || rows == null || rows.isEmpty()) return "";
        Grave old = GRAVES.get(player.getUsername());
        if (old != null) remove(old, "Your earlier gravestone disappears; Death still holds those items.");
        try {
            verifyCacheBindings();
            Native950GravestoneTiers.Tier tier = Native950GravestoneTiers.of(player);
            WorldTile tile = new WorldTile(player);
            WorldTile bossGrave = Native950BossHooks.graveTile(player); if (bossGrave != null) { tile = bossGrave; World.getRegion(tile.getRegionId(), true); } // BOSSES C0 H30: a boss lair's grave location (wiki "Instance")
            Native950World world = Native950World.getInstance();
            if (!world.hasAuthoredNpcCapacity() || !World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1))
                return " No gravestone could be placed where you fell; Death holds your items.";
            Grave grave = new Grave(player, tile, rows, tier, bonusTicks);
            grave.npc = NPC.createNative950Diagnostic(grave.intact, tile);
            world.addAuthoredNpc(grave.npc, null, 0);
            GRAVES.put(player.getUsername(), grave);
            BY_NPC.put(grave.npc, grave);
            // The client's own countdown HUD (interface 1483 in the derived "Death Status" slot).
            Native950GraveTimerHud.open(player, grave.ticks);
            int seconds = grave.ticks * 3 / 5;
            return " Your " + grave.tierName.toLowerCase(java.util.Locale.ROOT) + " marks where you fell; reach it within "
                    + (seconds / 60) + " minute" + (seconds / 60 == 1 ? "" : "s")
                    + (seconds % 60 == 0 ? "" : " " + (seconds % 60) + " seconds") + " to retrieve them for free.";
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Gravestone placement refused: " + refused);
            return " No gravestone could be placed where you fell; Death holds your items.";
        }
    }

    /**
     * Adds ticks to the standing grave, never past the five-minute maximum (wiki "Gravestone" #Timer).
     * Returns the ticks actually added.
     */
    public static int extend(Player player, int ticks) {
        Grave grave = grave(player);
        if (grave == null || ticks <= 0) return 0;
        int added = Math.min(ticks, BLESS_TICKS - grave.ticks);
        if (added <= 0) return 0;
        grave.ticks += added;
        // A revived timer restores the earlier, less broken form rather than leaving a stale model.
        if (grave.ticks > BROKEN_AT && grave.form != grave.intact) reform(grave, grave.intact);
        else if (grave.ticks > COLLAPSING_AT && grave.form == grave.collapsingForm) reform(grave, grave.brokenForm);
        Native950GraveTimerHud.update(grave.owner, grave.ticks);
        return added;
    }

    /** World phase 0, every tick, on the world thread. */
    public static void worldTick() {
        if (GRAVES.isEmpty()) return;
        for (Grave grave : new ArrayList<>(GRAVES.values())) {
            Player owner = grave.owner;
            if (!owner.isActive() || owner.hasFinished() || owner.getRealChannel() == null || !owner.getRealChannel().isActive()
                    || grave.npc == null || !World.containsNPC(grave.npc) || grave.npc.hasFinished()) { remove(grave, null); continue; }
            if (grave.rows.isEmpty()) { remove(grave, "You have retrieved everything; your gravestone crumbles."); continue; }
            // Wiki: the grave's own timer is not spent while its owner is standing in Death's office.
            // It is held at the duration they will see when they walk out, and a separate five-minute
            // allowance runs instead.
            if (Native950DeathsOffice.officeOf(owner) != null && Native950Instances.inside(owner)) {
                if (++grave.officeTicks > OFFICE_GRACE) {
                    remove(grave, "You have spent too long in Death's office; your grave has gone. Death still holds your items.");
                    continue;
                }
                Native950GraveTimerHud.update(owner, grave.ticks);
                continue;
            }
            grave.ticks--;
            Native950GraveTimerHud.update(owner, grave.ticks);
            if (grave.ticks <= 0) { remove(grave, "Your grave has collapsed! Death still holds your items; speak to Death in the City of Um."); continue; }
            if (grave.ticks == BROKEN_AT) { reform(grave, grave.brokenForm); owner.sendMessage("<col=7E2217>Your grave is about to collapse."); }
            else if (grave.ticks == COLLAPSING_AT) { reform(grave, grave.collapsingForm); owner.sendMessage("<col=7E2217>Your grave is collapsing."); }
        }
    }

    /** Logout, disconnect or world stop: the marker goes, the items stay with Death (policy). */
    public static void onLogout(Player player) {
        if (player == null) return;
        Grave grave = GRAVES.get(player.getUsername());
        if (grave != null && grave.owner == player) remove(grave, null);
    }

    /**
     * r6 deathrules: a later death that gives Death new items replaces the earlier grave even where no new grave can
     * stand (the dangerous Wilderness). Wiki "Gravestone" #Multiple deaths: "The first gravestone disappears, and the
     * items Death had are now replaced with those of the most recent death" - its rows have just moved to overflow.
     */
    static void superseded(Player player) {
        Grave old = player == null ? null : GRAVES.get(player.getUsername());
        if (old != null && old.owner == player) remove(old, "Your earlier gravestone disappears; Death still holds those items.");
    }

    /** A row reclaimed from Death while the grave stands leaves the grave too. */
    static void released(Player player, Native950DeathLedger.Row row) {
        Grave grave = player == null ? null : GRAVES.get(player.getUsername());
        if (grave != null && grave.owner == player) grave.rows.remove(row);
    }

    private static void reform(Grave grave, int form) {
        try {
            NPC replacement = NPC.createNative950Diagnostic(form, grave.tile);
            Native950World world = Native950World.getInstance();
            if (!world.hasAuthoredNpcCapacity()) return;
            NPC previous = grave.npc;
            BY_NPC.remove(previous);
            world.removeAuthoredNpc(previous);
            World.removeNative950Npc(previous);
            world.addAuthoredNpc(replacement, null, 0);
            grave.npc = replacement; grave.form = form;
            BY_NPC.put(replacement, grave);
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Gravestone stage change refused: " + refused);
        }
    }
    private static void remove(Grave grave, String message) {
        GRAVES.remove(grave.owner.getUsername());
        Native950GraveTimerHud.close(grave.owner);
        if (grave.npc != null) {
            BY_NPC.remove(grave.npc);
            try { Native950World.getInstance().removeAuthoredNpc(grave.npc); } catch (RuntimeException ignored) { }
            if (World.containsNPC(grave.npc)) World.removeNative950Npc(grave.npc);
            grave.npc = null;
        }
        if (message != null && grave.owner.isActive()) grave.owner.sendMessage("<col=7E2217>" + message);
    }

    static Grave grave(Player player) { return player == null ? null : GRAVES.get(player.getUsername()); }
    static Grave grave(NPC npc) { return npc == null ? null : BY_NPC.get(npc); }
    public static boolean active(Player player) { return grave(player) != null; }
    public static NPC marker(Player player) { Grave g = grave(player); return g == null ? null : g.npc; }
    public static int ticksLeft(Player player) { Grave g = grave(player); return g == null ? 0 : g.ticks; }
    /** Ticks this owner has spent inside Death's office since the grave was placed (wiki allowance). */
    public static int officeTicksSpent(Player player) { Grave g = grave(player); return g == null ? 0 : g.officeTicks; }
    public static int form(Player player) { Grave g = grave(player); return g == null ? -1 : g.form; }
    public static List<Native950DeathLedger.Row> held(Player player) {
        Grave g = grave(player); return g == null ? Collections.<Native950DeathLedger.Row>emptyList() : Collections.unmodifiableList(new ArrayList<>(g.rows));
    }

    // ------------------------------------------------------------------ routing

    /** Only a live registered marker, and only the options its current cache form publishes. */
    public static boolean handles(NPC npc, int option) {
        Grave grave = grave(npc);
        if (grave == null || npc.hasFinished() || option < 1 || option > 5) return false;
        String label = npc.getNative950MenuOption(option);
        if (label == null) return false;
        if (option == OPTION_INSPECT) return "Inspect".equals(label);
        if (option == OPTION_REPAIR) return "Repair".equals(label) && grave.form != grave.intact;
        return option == OPTION_BLESS && "Bless".equals(label);
    }
    static boolean near(Player player, NPC npc) {
        Grave grave = grave(npc);
        return grave != null && player != null && player.isNative950() && player.isActive() && !player.hasFinished() && !player.isDead()
                && !player.isLocked() && player.getNextWorldTile() == null && World.containsNPC(npc) && !npc.hasFinished()
                && player.getPlane() == npc.getPlane() && Native950MeleeCombat.distanceToFootprint(player, npc, 1) <= 2;
    }

    public static void interact(Player player, NPC npc, int option) {
        Grave grave = grave(npc);
        if (grave == null || !handles(npc, option) || !near(player, npc)) return;
        boolean owner = grave.owner == player;
        if (option == OPTION_INSPECT) {
            if (owner) player.getDialogueManager().startDialogue(new GraveDialogue(npc));
            else player.getDialogueManager().startDialogue(new InscriptionDialogue(grave));
            return;
        }
        if (owner) {
            player.sendMessage("The gods don't seem to approve of people attempting to " + (option == OPTION_BLESS ? "bless" : "repair") + " their own gravestones.");
            return;
        }
        if (option == OPTION_REPAIR) {
            if (grave.form == grave.intact) { player.sendMessage("This gravestone doesn't seem to need repair."); return; }
            if (grave.repaired) { player.sendMessage("This gravestone has already been repaired."); return; }
            grave.repaired = true;
            // Wiki: "extends its timer by 2 minutes", never past the blessing maximum of five minutes.
            grave.ticks = Math.min(BLESS_TICKS, grave.ticks + REPAIR_TICKS);
            // One transition only: the earlier code ran both statements and republished the NPC twice.
            if (grave.ticks > BROKEN_AT) reform(grave, grave.intact);
            else if (grave.ticks > COLLAPSING_AT && grave.form == grave.collapsingForm) reform(grave, grave.brokenForm);
            Native950GraveTimerHud.update(grave.owner, grave.ticks);
            player.sendMessage("You repair the grave.");
            grave.owner.sendMessage("<col=7E2217>" + player.getDisplayName() + " has repaired your gravestone. It should survive another " + grave.minutes() + " minute" + (grave.minutes() == 1 ? "" : "s") + ".");
            return;
        }
        if (player.getSkills().getLevelForXp(Skills.PRAYER) < BLESS_PRAYER) { player.sendMessage("You need " + BLESS_PRAYER + " Prayer to bless a gravestone."); return; }
        if (grave.blessed) { player.sendMessage("This gravestone has already been blessed."); return; }
        grave.blessed = true; grave.ticks = BLESS_TICKS;
        if (grave.form != grave.intact) reform(grave, grave.intact);
        Native950GraveTimerHud.update(grave.owner, grave.ticks);
        player.sendMessage("You bless the grave.");
        grave.owner.sendMessage("<col=7E2217>" + player.getDisplayName() + " has blessed your gravestone. It should survive another " + grave.minutes() + " minutes.");
    }

    // ------------------------------------------------------------------ retrieval

    /** What retrieval would do to one held row, before anything moves. */
    static final class Retrieval {
        final Native950DeathLedger.Row row; final Item produced; final String note; final long drainUnits;
        Retrieval(Native950DeathLedger.Row row, Item produced, String note, long drainUnits) { this.row = row; this.produced = produced; this.note = note; this.drainUnits = drainUnits; }
    }
    static Retrieval plan(Player player, Native950DeathLedger.Row row) {
        Item item = row.state.materialize(row.id, row.amount);
        // Wiki "Death's deal": "the degradation of degradable armour and weapons will be reduced by 50%".
        boolean deal = row.deathsDeal();
        if (row.state.isEmpty()) return new Retrieval(row, item, "intact", 0);
        ChargesData charges = item.getChargesData();
        if (charges != null) {
            ItemDefinitions original = Native950CacheItems.definition(charges.getOrignalId());
            int tier = Native950DeathPolicy.tier(original == null ? Native950CacheItems.definition(row.id) : original);
            int percent = Native950DeathPolicy.degradePercent(tier, deal);
            ChargesData after = Native950DeathPolicy.degraded(charges, tier, deal);
            int lost = charges.getChargesLeft() - after.getChargesLeft();
            item.setChargesData(after);
            return new Retrieval(row, item, "loses " + percent + "% charge (" + lost + ")" + (deal ? ", halved by Death's deal" : ""), 0);
        }
        if (Native950ChargePack.isAugmented(item)) {
            Native950ChargePack.Balance balance = Native950ChargePack.Balance.decode(Native950FeatureState.stored(player).get(Native950ChargePack.TAG));
            if (!balance.valid || !balance.installed || !Native950ChargePack.universal(item)) return new Retrieval(row, item, "intact; no universal charge pack to drain", 0);
            long drain;
            try { drain = Native950DeathPolicy.augmentedDrainUnits(Native950ChargePack.rate(player, item), balance.units); }
            catch (RuntimeException unknownRate) { return new Retrieval(row, item, "intact; drain rate unavailable", 0); }
            if (deal) drain = drain / 2;
            return new Retrieval(row, item, "drains " + (drain / Native950ChargePack.UNIT) + " divine charge"
                    + (deal ? " (halved by Death's deal)" : ""), drain);
        }
        // Wiki "Death (mechanic)": "God books will also lose charge when retrieved from gravestones";
        // wiki "God book": "If the player loses the book, it will lose all its remaining charges." The cache
        // publishes "Check charge" on every complete god book, and the engine keeps that as a bare count.
        if (Native950DeathProtection.isGodBook(row.id) && item.getCharges() > 0) {
            int before = item.getCharges(), kept = deal ? before / 2 : 0;
            item.setCharges(kept);
            return new Retrieval(row, item, "loses " + (before - kept) + " god-book charge"
                    + (before - kept == 1 ? "" : "s") + (deal ? " (halved by Death's deal)" : ""), 0);
        }
        // Charge counts without a degradation record have no wiki rule: returned intact, recorded.
        return new Retrieval(row, item, "intact (no gravestone degradation rule for this item)", 0);
    }

    /** One atomic retrieval: the ledger row leaves and the (degraded) item lands, or nothing changes. */
    static String retrieve(Player player, Native950DeathLedger.Row row) {
        Grave grave = grave(player);
        if (grave == null || grave.owner != player || grave.npc == null || !near(player, grave.npc)) return "You are not at your gravestone.";
        if (!grave.rows.contains(row)) return "That item is no longer in your gravestone.";
        Retrieval plan;
        try { plan = plan(player, row); } catch (RuntimeException invalid) { return "That item's state cannot be restored right now."; }
        String outcome = Native950DeathLedger.release(player, row, plan.produced);
        if (!outcome.startsWith("You retrieve")) return outcome;
        grave.rows.remove(row);
        if (plan.drainUnits > 0) {
            Native950ChargePack.Balance balance = Native950ChargePack.Balance.decode(Native950FeatureState.stored(player).get(Native950ChargePack.TAG));
            if (balance.valid && balance.installed)
                Native950FeatureState.put(player, Native950ChargePack.TAG, new Native950ChargePack.Balance(true, Math.max(0, balance.units - plan.drainUnits)).encode());
        }
        if (grave.rows.isEmpty()) remove(grave, "You have retrieved everything; your gravestone crumbles.");
        return outcome + " (" + plan.note + ")";
    }

    private static String name(Native950DeathLedger.Row row) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(row.id);
        return (row.amount > 1 ? row.amount + " x " : "") + (d == null ? "item " + row.id : d.getName());
    }

    /** The owner's free retrieval through the verified chatbox (the loot-box interface is unverified). */
    static final class GraveDialogue extends Dialogue {
        private final NPC marker; private int stage, page, index; private boolean options; private Native950DeathLedger.Row selected;
        GraveDialogue(NPC marker) { this.marker = marker; }
        @Override public void start() {
            Grave grave = grave(marker);
            if (grave == null || grave.owner != player || !near(player, marker)) { end(); return; }
            stage = 0; options = false;
            sendDialogue("It looks like it'll survive another " + grave.minutes() + " minute" + (grave.minutes() == 1 ? "" : "s")
                    + ". Isn't there something a bit odd about reading your own gravestone?");
        }
        private void menu() {
            Grave grave = grave(marker);
            if (grave == null || grave.rows.isEmpty()) { end(); return; }
            stage = 1; options = true;
            sendOptionsDialogue("Your gravestone holds " + grave.rows.size() + " item stack" + (grave.rows.size() == 1 ? "" : "s"), "Retrieve everything.", "Choose an item.", "Leave.");
        }
        private void list() {
            Grave grave = grave(marker);
            if (grave == null || grave.rows.isEmpty()) { end(); return; }
            if (page >= grave.rows.size()) page = 0;
            int count = Math.min(3, grave.rows.size() - page);
            String[] labels = new String[count + 2];
            for (int i = 0; i < count; i++) {
                Native950DeathLedger.Row row = grave.rows.get(page + i);
                String note;
                try { note = plan(player, row).note; } catch (RuntimeException invalid) { note = "unavailable"; }
                labels[i] = name(row) + " (" + note + ")";
            }
            labels[count] = "Next items"; labels[count + 1] = "Leave";
            stage = 2; options = true; sendOptionsDialogue("Retrieve which item?", labels);
        }
        @Override public void run(int interfaceId, int componentId) {
            Grave grave = grave(marker);
            if (grave == null || grave.owner != player || !near(player, marker) || stage == 9) { end(); return; }
            if (stage == 0) { menu(); return; }
            if (!options) { end(); return; }
            options = false;
            if (stage == 1) {
                if (componentId == OPTION_1) { stage = 9; sendDialogue(retrieveAll(grave)); return; }
                if (componentId == OPTION_2) { list(); return; }
                end(); return;
            }
            if (stage == 2) {
                // Native options answer with component 8+5k for option k (Native950Dialogues.acceptsResponse).
                int count = Math.min(3, Math.max(0, grave.rows.size() - page)), choice = (componentId - OPTION_1) / 5;
                if (componentId < OPTION_1 || (componentId - OPTION_1) % 5 != 0 || choice > count + 1) { end(); return; }
                if (choice == count) { page += 3; list(); return; }
                if (choice == count + 1) { end(); return; }
                index = page + choice; selected = grave.rows.get(index); stage = 3; options = true;
                String note; try { note = plan(player, selected).note; } catch (RuntimeException invalid) { note = "unavailable"; }
                sendOptionsDialogue("Retrieve " + name(selected) + "? It " + note + ".", "Retrieve it.", "Leave it in the grave."); return;
            }
            if (stage == 3) {
                if (componentId != OPTION_1) { list(); return; }
                stage = 9; sendDialogue(retrieve(player, selected)); return;
            }
            end();
        }
        private String retrieveAll(Grave grave) {
            int moved = 0; String last = null;
            for (Native950DeathLedger.Row row : new ArrayList<>(grave.rows)) {
                String outcome = retrieve(player, row);
                if (!outcome.startsWith("You retrieve")) { last = outcome; break; }
                moved++;
            }
            return "You retrieve " + moved + " item stack" + (moved == 1 ? "" : "s") + " from your gravestone." + (last == null ? "" : " " + last);
        }
        @Override public void finish() { }
    }

    /**
     * Wiki "Read": the inscription for anyone else; unclear once the items are gone. The wording is the
     * wiki "Gravestone" #Types of gravestones Text column for the tier that was bought, and the
     * "X minutes ago" form only exists for the gravestone tiers that print it.
     */
    static final class InscriptionDialogue extends Dialogue {
        private final Grave grave;
        InscriptionDialogue(Grave grave) { this.grave = grave; }
        @Override public void start() {
            if (grave.rows.isEmpty() || grave.ticks <= COLLAPSING_AT) { sendDialogue("The inscription is too unclear to read."); return; }
            String name = Utils.formatPlayerNameForDisplay(grave.owner.getUsername());
            // Measured from this grave's OWN starting timer: the tier's duration plus any sign of
            // respite. Using the default 1:45 here read "0 minutes ago" for every longer tier.
            int elapsed = Math.max(0, grave.initialTicks - grave.ticks) * 3 / 5 / 60;
            // The wiki's Text row for the tier that was bought, keyed by tier instead of by two
            // literal marker ids: tiers 4+ have four further wordings a later quest stream unlocks.
            boolean male = grave.owner.getAppearence() == null || grave.owner.getAppearence().isMale();
            sendDialogue(Native950GravestoneTiers.inscription(grave.tierKey, grave.tierName, name, elapsed, male));
        }
        @Override public void run(int interfaceId, int componentId) { end(); }
        @Override public void finish() { }
    }
}
