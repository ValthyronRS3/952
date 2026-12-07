package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 cooking: Brewing (RS3 wiki, fetched 4 Oct 2026: Brewing, Fermenting vat, Valve (brewing), Barrel (brewing), Apple
 * barrel, every ale page, Calquat keg, Transcript:Blandebir, Transcript:Metarialus).
 *
 * <ul>
 *   <li>Vats: Keldagrim (the Laughing Miner Pub, multiloc 7494 at 2917,10194,1, varbit 80) and Port Phasmatys (the Green
 *       Ghost basement, multiloc 7495 at 3679,9961,0, varbit 81); their barrels are multilocs 7431/7432 (varbits 82/83) and
 *       their valves 7442/7443 (all CACHE-PROVEN by the 950 map and definitions). The Wendlewick vat (136756) is not in the 950
 *       map (LIMIT). Every vat and barrel is per player: the client draws them from the player's own varbits.</li>
 *   <li>Brew: "Players can left-click on an empty fermenting vat to be brought to a Make-X interface for brewing (with or without
 *       using The Stuff)" - the cache Make-X category 10817 lists each ale's normal and "(m)" record; each record's ingredients
 *       (2655/2665) are consumed, and "This time is for adding items to a vat" = 5 ticks.</li>
 *   <li>Experience: "9 experience is awarded upon brewing in the fermenting vat" / "248 experience is awarded upon draining the
 *       fermenting vat" (Asgarnian ale) = the record's 2697 (9, or 10 for the "(m)" record) and its secondary Cooking award
 *       2699 (drain).</li>
 *   <li>Fermentation: "Brewing ticks only occur every 640 minutes"; three stages, so the brew completes on the third 640-minute
 *       boundary after the yeast goes in ("at minimum 1,281 minutes ... At maximum it will be 1,920 minutes"); with The Stuff
 *       "between 3 x 640 and 16 x 640 minutes" (APPROX (wiki silent on the distribution): uniform 3..16 boundaries). The
 *       per-player farming offset is not modelled (APPROX, like native Farming: epoch-aligned). Outcomes 6/106/16 of 128
 *       (mature/regular/bad), 82/30/16 with The Stuff.</li>
 *   <li>Valve "Turn" moves a finished brew into the empty barrel (8 doses); before completion it asks "Are you sure you want to
 *       drain the vat?" and aborts the brew. Barrel: 8 beer glasses or calquat kegs of 4 doses ("Using one beer glass on a
 *       barrel of freshly brewed beer will make your character attempt to fill all their beer glasses"); "Drain" empties it.</li>
 *   <li>Apple barrel (7403, "Use"): Make-X category 10816, 4 cooking apples + a bucket into apple mush.</li>
 *   <li>Ale yeast: Blandebir (25 coins) and Metarialus (5 ecto-tokens) fill empty pots, exactly as their transcripts.</li>
 * </ul>
 * State: feature tag {@value #TAG} (cooking range 335-339).
 */
public final class Native950CookingBrewing {
    private Native950CookingBrewing() { }

    public static final int TAG = 335;
    static final byte VERSION = 1;
    /** Brewing ticks every 640 minutes (Brewing: "Brewing ticks only occur every 640 minutes"). */
    static final long CYCLE_MS = 640L * 60_000L;
    static final int STAGES = 3, STUFF_MAX_STAGES = 16, ADD_TICKS = 5, DOSES = 8;

    static final int VAT_KELDAGRIM = 7494, VAT_PHASMATYS = 7495, BARREL_KELDAGRIM = 7431, BARREL_PHASMATYS = 7432;
    static final int VALVE_KELDAGRIM = 7442, VALVE_PHASMATYS = 7443, APPLE_BARREL = 7403;
    static final int[] VAT_VARBIT = {80, 81}, BARREL_VARBIT = {82, 83};
    static final WorldTile[] VAT_TILE = {new WorldTile(2917, 10194, 1), new WorldTile(3679, 9961, 0)};
    static final WorldTile[] BARREL_TILE = {new WorldTile(2917, 10193, 1), new WorldTile(3679, 9960, 0)};
    static final WorldTile[] VALVE_TILE = {new WorldTile(2918, 10193, 1), new WorldTile(3680, 9960, 0)};

    static final int BEER_GLASS = 1919, CALQUAT_KEG = 5769, ALE_YEAST = 5767, THE_STUFF = 8988, EMPTY_POT = 1931, BUCKET = 1925;
    static final int BUCKET_OF_WATER = 1929, APPLE_MUSH = 5992, COOKING_APPLE = 1955, COINS = 995, ECTO_TOKEN = 4278;
    static final int BLANDEBIR = 2321, METARIALUS = 2322;
    /** INFERRED: the only 950 sequence holding a beer glass in the left hand with a barrel-filling length (preview ;;anim 2285). */
    static final int FILL_ANIMATION = 2285;

    /**
     * The brews in the barrel transform order: {normal record, mature record, first keg (1 dose), first mature keg, vat varbit
     * base (mixture; +1/+2 fermenting, +3 done, +4 mature), bad-vat value}. The record is also the glass item.
     */
    static final int[][] BREWS = {
        {1913, 5747, 5771, 5851, 4, 64},     // Dwarven stout
        {1905, 5739, 5779, 5859, 10, 64},    // Asgarnian ale
        {1909, 5743, 5787, 5867, 16, 64},    // Greenman's ale
        {1907, 5741, 5795, 5875, 22, 64},    // Wizard's mind bomb (keg: "Mind bomb (n)")
        {1911, 5745, 5803, 5883, 28, 64},    // Dragon bitter
        {2955, 5749, 5811, 5891, 34, 64},    // Moonlight mead
        {5751, 5753, 5819, 5899, 40, 64},    // Axeman's folly
        {5755, 5757, 5827, 5907, 46, 64},    // Chef's delight
        {5759, 5761, 5835, 5915, 52, 64},    // Slayer's respite
        {5763, 5765, 5843, 5923, 58, 65},    // Cider (bad cider)
        {28659, 28661, 28667, 28675, 74, 79},// Pigswill
        {60508, 60510, 60484, 60500, 81, 64},// Mead (vat forms INFERRED by the mixture/ferment/ferment/done/mature pattern)
        {60512, 60514, 60476, 60492, 87, 92},// Wendlewick ale (same pattern)
    };
    static final String[] NAMES = {"Dwarven Stout", "Asgarnian Ale", "Greenman's Ale", "Wizard's Mind Bomb", "Dragon Bitter",
            "Moonlight Mead", "Axeman's Folly", "Chef's Delight", "Slayer's Respite", "cider", "Pigswill", "Mead", "Wendlewick Ale"};

    /** Tests pin the clock and the outcome roll. */
    static LongSupplier clock = System::currentTimeMillis;
    static java.util.function.IntUnaryOperator random = bound -> ThreadLocalRandom.current().nextInt(bound);

    // ------------------------------------------------------------------ state

    static final class Vat {
        int brew = -1;            // BREWS index, -1 empty
        boolean stuff;
        int outcome;              // 0 regular, 1 mature, 2 bad
        long start;               // ms when the yeast went in
        int stages = STAGES;      // 640-minute boundaries needed
        int barrelKind;           // 0 empty, 1 ale, 2 mature ale, 3 bad, 4 unfermented
        int barrelBrew = -1, doses;
        boolean empty() { return brew < 0; }
        int boundaries(long now) { return start <= 0 || now <= start ? 0 : (int) Math.min(64, now / CYCLE_MS - start / CYCLE_MS); }
        boolean done(long now) { return !empty() && boundaries(now) >= stages; }
    }

    static final class State {
        final Vat[] vats = {new Vat(), new Vat()};
        byte[] encode() {
            boolean any = false;
            for (Vat v : vats) any |= !v.empty() || v.barrelKind != 0;
            if (!any) return null;
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
                out.writeByte(VERSION); out.writeByte(vats.length);
                for (Vat v : vats) {
                    out.writeByte(v.brew); out.writeByte((v.stuff ? 1 : 0) | (v.outcome << 1)); out.writeLong(v.start); out.writeByte(v.stages);
                    out.writeByte(v.barrelKind); out.writeByte(v.barrelBrew); out.writeByte(v.doses);
                }
                out.flush(); return bytes.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static State decode(byte[] data) {
            State s = new State();
            if (data == null) return s;
            try {
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
                if (in.readByte() != VERSION) return new State();
                int n = in.readUnsignedByte();
                for (int i = 0; i < n; i++) {
                    Vat v = i < s.vats.length ? s.vats[i] : new Vat();
                    v.brew = in.readByte(); int flags = in.readUnsignedByte(); v.stuff = (flags & 1) != 0; v.outcome = (flags >> 1) & 3;
                    v.start = in.readLong(); v.stages = in.readUnsignedByte();
                    v.barrelKind = in.readUnsignedByte(); v.barrelBrew = in.readByte(); v.doses = in.readUnsignedByte();
                    if (v.brew < -1 || v.brew >= BREWS.length || v.outcome > 2 || v.stages < STAGES || v.stages > STUFF_MAX_STAGES
                            || v.barrelKind > 4 || v.barrelBrew < -1 || v.barrelBrew >= BREWS.length || v.doses > DOSES) return new State();
                }
                return s;
            } catch (IOException | RuntimeException corrupt) { return new State(); }
        }
    }

    static State state(Player p) { return State.decode(Native950FeatureState.stored(p).get(TAG)); }
    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, s.encode()); publish(p, s); }

    /** FeatureState validation: a field this build cannot read is dropped alone. */
    static boolean validSaved(byte[] data) {
        if (data == null || data.length < 2 || data[0] != VERSION) return false;
        return State.decode(data).encode() != null || data.length == 2;
    }

    // ------------------------------------------------------------------ varbits (the client draws vats and barrels)

    static int vatValue(Vat v, long now) {
        if (v.empty()) return 0;
        int base = BREWS[v.brew][4];
        if (!v.done(now)) return base + (v.boundaries(now) >= 1 ? 2 : 1);
        if (v.outcome == 2) return BREWS[v.brew][5];
        return base + (v.outcome == 1 ? 4 : 3);
    }

    static int barrelValue(Vat v) {
        switch (v.barrelKind) {
            case 1: return 8 + 8 * v.barrelBrew + Math.max(0, v.doses - 1);
            case 2: return 144 + 8 * v.barrelBrew + Math.max(0, v.doses - 1);
            case 3: return v.barrelBrew == 9 ? 2 : 1;
            case 4: return 4;
            default: return 0;
        }
    }

    static void publish(Player p) { publish(p, state(p)); }

    static void publish(Player p, State s) {
        if (p == null || !p.isNative950()) return;
        long now = clock.getAsLong();
        for (int i = 0; i < s.vats.length; i++) {
            varbit(p, VAT_VARBIT[i], vatValue(s.vats[i], now));
            varbit(p, BARREL_VARBIT[i], barrelValue(s.vats[i]));
        }
    }

    private static void varbit(Player p, int id, int value) {
        try { p.getVarsManager().setVarBit(id, value); } catch (RuntimeException undefined) { }
        Channel c = p.getRealChannel();
        if (c != null) c.write(Native950Packets.varbitLarge(id, value));
    }

    /** The vat/barrel index for a placed object (multiloc, valve, barrel), or -1. */
    static int site(WorldObject o) {
        if (o == null) return -1;
        int id = o.getId();
        if (id == VAT_KELDAGRIM || id == BARREL_KELDAGRIM || id == VALVE_KELDAGRIM) return 0;
        if (id == VAT_PHASMATYS || id == BARREL_PHASMATYS || id == VALVE_PHASMATYS) return 1;
        return -1;
    }

    /** The form the player's client shows for this multiloc. */
    static int shownForm(Player p, WorldObject o) {
        int site = site(o);
        if (site < 0) return -1;
        com.rs.cache.loaders.ObjectDefinitions d = o.getDefinitions();
        if (d.transforms == null) return o.getId();
        State s = state(p);
        int value = o.getId() == VAT_KELDAGRIM || o.getId() == VAT_PHASMATYS ? vatValue(s.vats[site], clock.getAsLong()) : barrelValue(s.vats[site]);
        return value >= 0 && value < d.transforms.length ? d.transforms[value] : -1;
    }

    // ------------------------------------------------------------------ vat

    /** "Brew" (empty vat): the cache Make-X of every brew this player can afford; "Look in" otherwise. */
    static void useVat(Player p, WorldObject vat) {
        int site = site(vat);
        if (site < 0) return;
        State s = state(p);
        Vat v = s.vats[site];
        if (!v.empty()) { p.sendMessage(lookIn(v, clock.getAsLong())); return; }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        List<Native950ProductionMenu.Choice> choices = choices(p, vat);
        if (menu == null) return;
        menu.openChoices("Choose what to brew", choices);
    }

    /** The vat's own examine lines (Fermenting vat infobox), shown by "Look in". */
    static String lookIn(Vat v, long now) {
        if (v.empty()) return "This vat is empty.";
        String name = NAMES[v.brew];
        if (!v.done(now)) return name + " is fermenting in this vat.";
        if (v.outcome == 2) return v.brew == 9 ? "This vat is filled with bad cider." : "This vat is filled with bad ale.";
        return "This vat is filled with " + (v.outcome == 1 ? "mature " : "") + name + ".";
    }

    static List<Native950ProductionMenu.Choice> choices(Player p, WorldObject vat) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<Native950ProductionMenu.Choice>();
        for (int b = 0; b < BREWS.length; b++) for (int m = 0; m < 2; m++) {
            final int brew = b; final boolean stuff = m == 1;
            Native950Production.Recipe r = recipe(BREWS[b][m]);
            if (r == null) continue;
            out.add(new Native950ProductionMenu.Choice("Brew " + Native950Production.name(BREWS[b][m]), r, BREWS[b][m], () -> 1,
                    n -> start(p, vat, brew, stuff)));
        }
        return out;
    }

    /** An XP-only proxy of the brew record (no output enters the backpack): ingredients, level, brewing XP. */
    static Native950Production.Recipe recipe(int record) {
        if (!Native950CookingAssets.item(record)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(record);
        if (!d.loaded || d.getCSOpcode(2640, 0) != 16) return null;
        int level = d.getCSOpcode(2645, 0), xp10 = d.getCSOpcode(2697, -1);
        if (level < 1 || level > 120 || xp10 < 0) return null;
        List<Item> in = new ArrayList<Item>();
        for (int i = 0; i < 10; i++) {
            int id = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
            if (id <= 0) continue;
            if (!Native950CookingAssets.item(id) || amount < 1 || amount > 28) return null;
            in.add(new Item(id, amount));
        }
        if (in.isEmpty()) return null;
        Native950Production.Recipe r = new Native950Production.Recipe("Brew " + d.name, Skills.COOKING, level, xp10 / 10.0, -1,
                ADD_TICKS - 1, in.toArray(new Item[0]), new Item[0]);
        int gateType = d.getCSOpcode(2641, 0);
        if (gateType != 0) {
            java.util.function.Function<Player, String> gate = Native950FletchingGates.gate(gateType, d.getCSOpcode(2646, 0));
            if (gate != null) r = r.withGate(gate);
        }
        return r;
    }

    /** Containers that come back when the ingredients are poured in (APPROX (wiki silent) except Cider: "output2 = Bucket"). */
    static Item[] returned(Item[] consumed) {
        List<Item> back = new ArrayList<Item>();
        for (Item i : consumed) {
            if (i.getId() == BUCKET_OF_WATER || i.getId() == APPLE_MUSH) back.add(new Item(BUCKET, i.getAmount()));
            else if (i.getId() == ALE_YEAST) back.add(new Item(EMPTY_POT, i.getAmount()));
        }
        return back.toArray(new Item[0]);
    }

    static boolean start(Player p, WorldObject vat, int brew, boolean stuff) {
        int site = site(vat);
        if (p == null || site < 0) return false;
        Native950Production.Recipe r = recipe(BREWS[brew][stuff ? 1 : 0]);
        if (r == null) return false;
        String refusal = r.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (!state(p).vats[site].empty()) { p.sendMessage("The vat is already full."); return false; } // APPROX (wiki silent)
        return p.getActionManager().setAction(new Action() {
            int ticks;
            @Override public boolean start(Player player) { if (!process(player)) return false; player.faceObject(vat); setActionDelay(player, ADD_TICKS - 1); return true; }
            @Override public boolean process(Player player) {
                return Native950Woodcutting.current(vat) && Native950Woodcutting.inReach(player, vat) && state(player).vats[site].empty()
                        && r.maximumByMaterials(player) >= 1;
            }
            @Override public int processWithDelay(Player player) {
                if (!process(player)) return -1;
                Item[] consumed = r.consumed();
                if (!Native950Skilling.exchange(player, consumed, returned(consumed))) {
                    player.sendMessage("You need more backpack space to do that."); return -1;
                }
                State s = state(player);
                Vat v = s.vats[site];
                v.brew = brew; v.stuff = stuff; v.start = Math.max(1, clock.getAsLong());
                v.stages = stuff ? STAGES + random.applyAsInt(STUFF_MAX_STAGES - STAGES + 1) : STAGES;
                int roll = random.applyAsInt(128);
                // Brewing: mature 6/128 (82/128 with The Stuff), bad 16/128, regular the rest.
                v.outcome = roll < 16 ? 2 : roll < 16 + (stuff ? 82 : 6) ? 1 : 0;
                save(player, s);
                Native950ProductionGloves.award(player, Skills.COOKING, r.xp * (100 + Native950CookingBoosts.outfitPercent(player)) / 100.0);
                Native950SkillingPets.experience(player, Skills.COOKING, r.xp);
                Native950AchievementEvents.produced(player, Skills.COOKING, consumed, new Item[0]);
                return -1;
            }
            @Override public void stop(Player player) { }
        });
    }

    // ------------------------------------------------------------------ valve

    static void turnValve(Player p, WorldObject valve) {
        int site = site(valve);
        if (site < 0) return;
        State s = state(p);
        Vat v = s.vats[site];
        long now = clock.getAsLong();
        if (v.empty()) { p.sendMessage("The vat is empty."); return; } // APPROX (wiki silent)
        if (v.barrelKind != 0) { p.sendMessage("The barrel is full. You need to empty it first."); return; } // APPROX (wiki silent)
        if (!v.done(now)) {
            // Brewing: "If you attempt to turn the valve prematurely, you will receive the prompt, "Are you sure you want to drain the vat?""
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                    menu("Are you sure you want to drain the vat?", labels("Yes", "No"),
                            steps(perform(() -> drainEarly(p, site))), steps(END))),
                    () -> Native950Woodcutting.current(valve) && Native950Woodcutting.inReach(p, valve)));
            return;
        }
        drain(p, site);
    }

    /** A finished brew runs into the empty barrel; the drain experience is the record's secondary Cooking award. */
    static boolean drain(Player p, int site) {
        State s = state(p);
        Vat v = s.vats[site];
        long now = clock.getAsLong();
        if (v.empty() || !v.done(now) || v.barrelKind != 0) return false;
        int record = BREWS[v.brew][v.stuff ? 1 : 0];
        v.barrelBrew = v.brew;
        v.barrelKind = v.outcome == 2 ? 3 : v.outcome == 1 ? 2 : 1;
        v.doses = v.outcome == 2 ? 0 : DOSES;
        boolean bad = v.outcome == 2;
        v.brew = -1; v.start = 0; v.stuff = false; v.outcome = 0; v.stages = STAGES;
        save(p, s);
        if (!bad) {
            double xp = drainExperience(record);
            if (xp > 0) {
                Native950ProductionGloves.award(p, Skills.COOKING, xp * (100 + Native950CookingBoosts.outfitPercent(p)) / 100.0);
                Native950SkillingPets.experience(p, Skills.COOKING, xp);
            }
        }
        return true;
    }

    /** Asgarnian ale: "248 experience is awarded upon draining the fermenting vat" = record param 2699 (Cooking, 2698 = 16). */
    static double drainExperience(int record) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(record);
        return d.getCSOpcode(2698, 0) == 16 ? Math.max(0, d.getCSOpcode(2699, 0)) / 10.0 : 0;
    }

    static void drainEarly(Player p, int site) {
        State s = state(p);
        Vat v = s.vats[site];
        if (v.empty() || v.done(clock.getAsLong()) || v.barrelKind != 0) return;
        v.brew = -1; v.start = 0; v.stuff = false; v.outcome = 0; v.stages = STAGES;
        v.barrelKind = 4; v.barrelBrew = -1; v.doses = 0; // Barrel (brewing): "A barrel of unfermented liquid."
        save(p, s);
    }

    // ------------------------------------------------------------------ barrel

    static void barrelOption(Player p, WorldObject barrel, String option) {
        int site = site(barrel);
        if (site < 0) return;
        State s = state(p);
        Vat v = s.vats[site];
        String op = option == null ? "" : option.trim().toLowerCase(Locale.ROOT);
        if (op.equals("drain")) {
            if (v.barrelKind == 0) return;
            v.barrelKind = 0; v.barrelBrew = -1; v.doses = 0;
            save(p, s);
            p.sendMessage("You drain the barrel."); // APPROX (wiki silent)
        } else if (op.equals("check")) p.sendMessage(check(v));
    }

    /** The barrel's examine lines (Barrel (brewing) infobox) plus the doses left (APPROX: the count wording is local). */
    static String check(Vat v) {
        switch (v.barrelKind) {
            case 1: case 2: return "A barrel of " + (v.barrelKind == 2 ? "mature " : "") + NAMES[v.barrelBrew] + ". It holds " + v.doses + " pint" + (v.doses == 1 ? "" : "s") + ".";
            case 3: return v.barrelBrew == 9 ? "A barrel of bad cider." : "A barrel of bad ale.";
            case 4: return "A barrel of unfermented liquid.";
            default: return "An empty ale barrel.";
        }
    }

    /** Beer glasses (1 dose each) or calquat kegs (up to 4 doses) on the barrel: fills every container held, one per action. */
    static void collect(Player p, WorldObject barrel, int container) {
        int site = site(barrel);
        if (site < 0) return;
        State s = state(p);
        Vat v = s.vats[site];
        if (v.barrelKind == 3 || v.barrelKind == 4) { p.sendMessage("This barrel needs to be drained."); return; } // APPROX (wiki silent)
        if (v.barrelKind == 0 || v.doses <= 0) { p.sendMessage("The barrel is empty."); return; } // APPROX (wiki silent)
        p.getActionManager().setAction(new Action() {
            @Override public boolean start(Player player) { if (!process(player)) return false; player.faceObject(barrel); setActionDelay(player, 1); return true; }
            @Override public boolean process(Player player) {
                Vat now = state(player).vats[site];
                return Native950Woodcutting.current(barrel) && Native950Woodcutting.inReach(player, barrel)
                        && (now.barrelKind == 1 || now.barrelKind == 2) && now.doses > 0 && player.getInventory().containsItem(container, 1);
            }
            @Override public int processWithDelay(Player player) {
                if (!process(player)) return -1;
                State st = state(player);
                Vat now = st.vats[site];
                int brewIndex = now.barrelBrew; boolean mature = now.barrelKind == 2;
                int take = container == CALQUAT_KEG ? Math.min(4, now.doses) : 1;
                int product = container == CALQUAT_KEG ? BREWS[brewIndex][mature ? 3 : 2] + 2 * (take - 1) : BREWS[brewIndex][mature ? 1 : 0];
                if (!Native950CookingAssets.item(product) || !Native950Skilling.exchange(player, new Item[]{new Item(container, 1)}, new Item[]{new Item(product, 1)})) return -1;
                now.doses -= take;
                if (now.doses <= 0) { now.barrelKind = 0; now.barrelBrew = -1; now.doses = 0; }
                save(player, st);
                if (Native950CookingAssets.sequence(FILL_ANIMATION)) player.setNextAnimation(new Animation(FILL_ANIMATION));
                return now.doses > 0 && player.getInventory().containsItem(container, 1) ? 2 : -1; // APPROX (wiki silent): 3 ticks per fill
            }
            @Override public void stop(Player player) { }
        });
    }

    // ------------------------------------------------------------------ apple barrel

    static Native950Production.Recipe mushRecipe() {
        if (!Native950CookingAssets.item(APPLE_MUSH)) return null;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(APPLE_MUSH);
        int level = d.getCSOpcode(2645, 14);
        // Apple mush: level 14, 0 XP ("Apple mush L14 xp0", Bucket recipe row; the record stores no experience).
        return new Native950Production.Recipe("Make apple mush", Skills.COOKING, level, 0, -1, 1,
                new Item[]{new Item(BUCKET, 1), new Item(COOKING_APPLE, 4)}, new Item[]{new Item(APPLE_MUSH, 1)});
    }

    static void useAppleBarrel(Player p, WorldObject barrel) {
        Native950Production.Recipe r = mushRecipe();
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (r == null || menu == null) return;
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        choices.add(new Native950ProductionMenu.Choice(r, n -> p.getActionManager().setAction(new Native950ProductionAction(r, n) {
            @Override protected boolean environment(Player player) { return Native950Woodcutting.current(barrel) && Native950Woodcutting.inReach(player, barrel); }
        })));
        menu.openChoices("Choose what to make", choices);
    }

    // ------------------------------------------------------------------ backpack options ("Empty" apple mush)

    public static boolean handlesItem(int itemId, String option) {
        return itemId == APPLE_MUSH && option != null && option.trim().equalsIgnoreCase("Empty");
    }

    public static boolean item(Player p, int slot, int itemId, String option) {
        if (!handlesItem(itemId, option)) return false;
        return Native950Skilling.exchangeSlot(p, slot, APPLE_MUSH, 1, new Item[]{new Item(BUCKET, 1)});
    }

    // ------------------------------------------------------------------ ale yeast (Transcript:Blandebir, Transcript:Metarialus)

    static void talk(Player p, NPC n) {
        final int z = n.getId();
        final boolean dwarf = z == BLANDEBIR;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> conversation(p, n, z, dwarf), () -> Native950QuestReach.nearNpc(p, n)));
    }

    private static List<Step> conversation(Player p, NPC n, int z, boolean dwarf) {
        List<Step> again = new ArrayList<Step>();
        again.add(act(() -> conversation(p, n, z, dwarf)));
        List<Step> yeast;
        if (!p.getInventory().containsItem(EMPTY_POT, 1)) yeast = steps(me("Can you sell me any ale yeast?"), say(z, "I'm afraid you'll need a pot for me to put the yeast in."), END);
        else if (dwarf && !p.getInventory().containsItem(COINS, 25)) yeast = steps(me("Can you sell me any ale yeast?"), say(z, "I'm afraid you'll need 25 coins to pay me for the yeast."), END);
        else if (dwarf) yeast = steps(me("Can you sell me any ale yeast?"), say(z, "I'll want 25 coins for each pot of yeast."),
                menu("Fill a pot with yeast for 25 coins?", p.getInventory().getNumberOf(EMPTY_POT) > 1
                                ? labels("Fill your pot", "Fill all your pots", "Ask about something else.") : labels("Fill your pot", "Ask about something else."),
                        steps(act(() -> { fill(p, n, 1, COINS, 25); return conversation(p, n, z, dwarf); })),
                        p.getInventory().getNumberOf(EMPTY_POT) > 1 ? steps(act(() -> fillAll(p, n, z, dwarf))) : again,
                        again));
        else yeast = steps(me("Can you sell me any ale yeast?"), say(z, "I'll want 5 ectotokens for each pot of yeast."),
                menu("Fill your pot with yeast for 5 ectotokens?", labels("Fill your pot", "Ask about something else"),
                        steps(act(() -> { fill(p, n, 1, ECTO_TOKEN, 5); return steps(say(z, "Can I help you with anything else?"), act(() -> conversation(p, n, z, dwarf))); })),
                        again));
        return steps(say(z, "Hello. Do you need any help with brewing?"),
                menu(dwarf ? "Select an Option" : "Select an option", labels("How do I brew ales?", "How do I brew cider?", "What do I do once my ale has matured?", "Can you sell me any ale yeast?", "Nothing, thanks!"),
                        steps(me("How do I brew ales?"),
                                say(z, "Well first off you need to fill the vat with water - two bucketfuls should do the trick. Then you'll need to put in two handfuls of barley malt - that's roasted barley by the way."),
                                say(z, "After that you'll be putting your main ingredient in - this will decide which ale it is you're brewing. There should be some good guides around with recipes in."),
                                say(z, "Lastly you pour a pot full of ale yeast in, which'll start it off fermenting. Then all you have to do is wait for the good stuff."),
                                act(() -> conversation(p, n, z, dwarf))),
                        steps(me("How do I brew cider?"),
                                say(z, "First you'll need some apples. You'll need to crush them using this cider-press - four apples should make a full bucket of apple-mush. Take four buckets of mush and fill up the vat."),
                                say(z, "After that you pour a pot full of ale yeast in, which'll start it off fermenting. Then all you have to do is wait for the good stuff."),
                                act(() -> conversation(p, n, z, dwarf))),
                        steps(me(dwarf ? "What do I do once my ale has matured" : "What do I do once my ale has matured?"),
                                say(z, "Well, once you've got a full vat of the good stuff, just turn the valve and your barrel will fill up with eight pints of whatever your chosen tipple is. Mind it's an empty barrel, though."),
                                act(() -> conversation(p, n, z, dwarf))),
                        yeast,
                        steps(me("Nothing, thanks!"), END)));
    }

    /** One pot (or every pot) filled for its price; "Fill all" stops when the money runs out (Transcript:Blandebir). */
    static int fill(Player p, NPC n, int pots, int currency, int price) {
        int filled = 0;
        for (int i = 0; i < pots; i++) {
            if (!p.getInventory().containsItem(EMPTY_POT, 1) || !p.getInventory().containsItem(currency, price)) break;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(EMPTY_POT, 1), new Item(currency, price)}, new Item[]{new Item(ALE_YEAST, 1)})) break;
            filled++;
        }
        return filled;
    }

    private static List<Step> fillAll(Player p, NPC n, int z, boolean dwarf) {
        int pots = p.getInventory().getNumberOf(EMPTY_POT);
        int filled = fill(p, n, pots, COINS, 25);
        if (filled < pots) {
            p.sendMessage("<col=EB2F2F>You can not afford that.</col>");
            return steps(say(z, "I'm afraid you seem to have run out of money. Can I help you with anything else?"), act(() -> conversation(p, n, z, dwarf)));
        }
        return conversation(p, n, z, dwarf);
    }

    /** Every item id brewing uses (pins and the name check). */
    static List<Integer> ids() {
        List<Integer> ids = new ArrayList<Integer>();
        for (int[] b : BREWS) for (int c = 0; c < 4; c++) { ids.add(b[c]); if (c >= 2) for (int k = 1; k < 4; k++) ids.add(b[c] + 2 * k); }
        for (int id : new int[]{BEER_GLASS, CALQUAT_KEG, ALE_YEAST, THE_STUFF, EMPTY_POT, BUCKET, BUCKET_OF_WATER, APPLE_MUSH, COOKING_APPLE, COINS, ECTO_TOKEN}) ids.add(id);
        return ids;
    }

    static boolean ready() { return Cache.STORE != null && Cache.isFlatReadOnly(); }
}
