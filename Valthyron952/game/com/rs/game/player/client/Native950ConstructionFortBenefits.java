package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11P2 construction: what the Fort Forinthry buildings DO once built (the tier templates' "Benefits" columns).
 *
 * <ul>
 *   <li><b>Town Hall</b> (Template:Town Hall tiers; "Town Hall (Fort Forinthry)"): rested experience - "1 for every 15
 *       minutes of being logged-out", "1 per tier for every 3 minutes skilling in Fort Forinthry", cap 500 / 1,000 / 1,500;
 *       traded in with Aster for bonus experience "determined by expression RS/100, rounded down to the nearest 0.1, where
 *       R is the amount of rested experience traded in and S is the amount of bonus experience that a small prismatic
 *       fallen star would yield in the selected skill ... All the accumulated rested experience is always traded in at
 *       once". Copperpot the banker and the Town Hall bank chest.</li>
 *   <li><b>Kitchen</b> (Template:Kitchen tiers): tier 2 "3% reduced chance to burn food while cooking in the Kitchen",
 *       tier 3 "5% increased base Cooking experience while cooking in the Kitchen" (not protean proteins). The Kitchen
 *       area is the wiki's {{Area map|3312,3566|...|3319,3573}}; the bonus applies to anything cooked inside it (the page's
 *       Ironman note: a fire lit at the south entrance counts).</li>
 *   <li><b>Ranger's Workroom</b> (Template:Ranger's Workroom tiers; "the player only has to be standing inside the
 *       workshop", {{Area map|3287,3541|3287,3532|3292,3532|3292,3541}}): tier 1 "2% chance ... to save resources while
 *       fletching", "1% chance to fletch an extra bundle of arrow shafts"; tier 2 "1% chance to fletch an extra bundle of
 *       ranged ammo and headless arrows" (full experience again), "2% chance to fletch strung bows when fletching unstrung
 *       bows" (stringing experience); tier 3 "5% increase to earned Fletching XP ... added as base experience".</li>
 *   <li><b>Grove</b> (Template:Grove tiers): tier 1 "Log Piles in the Woodcutters' Grove can be used to deposit logs
 *       directly to the bank" (multiloc 125570 -> 125466 "Log Pile" [Deposit Logs]).</li>
 *   <li><b>Botanist's Workbench</b> (Template:Botanist's Workbench tiers): tier 1 "Access to Granny Rowan's Herblore
 *       services ... decant" - Granny Rowan (26135, wiki pin 3296,3568) is placed and shown to players with the building;
 *       her Decant is the existing Herblore decanting service.</li>
 * </ul>
 * The fort's NPCs are per-player in retail (they appear with the building); here they are placed once by module 165 and
 * {@link #visible} hides them from players who have not built the building.
 */
public final class Native950ConstructionFortBenefits {
    private Native950ConstructionFortBenefits() { }

    // ------------------------------------------------------------------ areas (wiki Area maps)
    static boolean inArea(WorldTile t, int x0, int y0, int x1, int y1) {
        return t != null && t.getPlane() == 0 && t.getX() >= x0 && t.getX() <= x1 && t.getY() >= y0 && t.getY() <= y1;
    }
    static boolean inKitchen(WorldTile t) { return inArea(t, 3312, 3566, 3319, 3573); }
    static boolean inWorkroom(WorldTile t) { return inArea(t, 3287, 3532, 3292, 3541); }
    /** APPROX (wiki silent on the exact bounds): the fort from its south wall to the Town Hall, plus the Woodcutters' Grove east of it. */
    static boolean inFort(WorldTile t) { return inArea(t, 3264, 3517, 3372, 3580); }

    static int tier(Player p, String site) { return p == null ? 0 : Native950ConstructionFort.state(p).tier(site); }

    // ------------------------------------------------------------------ Command Centre (Template:Command Centre tiers)
    /** "Player-owned port voyage success chance is increased by 3%" / "further 3%, for a total of 6%" / "further 4% ... 10%". */
    public static int voyageBonus(Player p) { return voyageBonusForTier(tier(p, "command")); }
    static int voyageBonusForTier(int t) { return t >= 3 ? 10 : t == 2 ? 6 : t == 1 ? 3 : 0; }
    /** APPROX (wiki: "success chance is increased by N%"): N percentage points on each adversity bar, capped at 100. */
    public static int[] voyageChances(Player p, int[] chances) {
        int bonus = voyageBonus(p);
        if (bonus == 0 || chances == null) return chances;
        int[] out = chances.clone();
        for (int i = 0; i < out.length; i++) out[i] = Math.min(100, out[i] + bonus);
        return out;
    }
    /** Tier 2: "Chronotes cost for Archaeology research is reduced by 3%" (APPROX: added to the team's cost modifier). */
    public static int researchCostReduction(Player p) { return tier(p, "command") >= 2 ? 3 : 0; }
    /** Tier 3: "Archaeology research speed is increased by 3%" (added to the team's speed modifier). */
    public static int researchSpeed(Player p) { return tier(p, "command") >= 3 ? 3 : 0; }

    // ------------------------------------------------------------------ Workshop (Template:Workshop tiers)
    /** Tier 3: "Power capacity of machines is increased by 25%" (APPROX: the generator's power allotment for building machines). */
    public static int machinePower(Player p, int allotment) { return tier(p, "workshop") >= 3 ? allotment * 125 / 100 : allotment; }

    // ------------------------------------------------------------------ Kitchen
    /** Tier 2+: "3% reduced chance to burn food while cooking in the Kitchen" (APPROX: relative, burn chance x 0.97). */
    public static double kitchenBurn(Player p, double chance) {
        return tier(p, "kitchen") >= 2 && inKitchen(p) ? chance * 0.97 : chance;
    }
    /** Tier 3: "5% increased base Cooking experience while cooking in the Kitchen" (not protean proteins). */
    public static double kitchenBase(Player p, int product, double base) {
        if (tier(p, "kitchen") < 3 || !inKitchen(p)) return base;
        String n = Native950FletchingPerks.name(product).toLowerCase(Locale.ROOT);
        return n.contains("protean") ? base : base * 1.05;
    }

    // ------------------------------------------------------------------ Ranger's Workroom
    static DoubleSupplier random = () -> ThreadLocalRandom.current().nextDouble();
    static final double SAVE = 0.02, EXTRA_SHAFTS = 0.01, EXTRA_AMMO = 0.01, STRUNG = 0.02, XP_BONUS = 0.05;

    static boolean headless(Native950Production.Recipe r) { return Native950FletchingPerks.name(r.produced()[0].getId()).toLowerCase(Locale.ROOT).contains("headless"); }

    /** After a completed Fletching batch inside the workroom (hooked at the end of Native950FletchingPerks.produced). */
    public static void fletched(Player p, Native950Production.Recipe r) {
        if (p == null || r == null || r.skill != Skills.FLETCHING || r.produced().length == 0 || !inWorkroom(p)) return;
        int tier = tier(p, "ranger");
        if (tier < 1) return;
        Item out = r.produced()[0];
        if (tier >= 3 && r.xp > 0) p.getSkills().addXp(Skills.FLETCHING, r.xp * XP_BONUS); // added as base experience
        // Tier 1: 2% to save the batch's resources. APPROX (wiki: "various weapons ... and ammo"; which items is unclarified): every Fletching recipe.
        if (random.getAsDouble() < SAVE && Native950Skilling.giveItems(p, r.consumed()))
            p.sendMessage("The workroom's tools let you save your materials.", true); // APPROX: chat line unpublished
        if (Native950FletchingPerks.shaftFromLogs(r)) {
            if (random.getAsDouble() < EXTRA_SHAFTS && Native950Skilling.giveItem(p, out.getId(), out.getAmount())) {
                if (r.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, r.xp); Native950PortableFletcher.extraExperience(p,r,r.xp); }
                p.sendMessage("You fletch an extra bundle of " + Native950FletchingPerks.name(out.getId()).toLowerCase(Locale.ROOT) + ".", true);
            }
        } else if (tier >= 2 && (Native950FletchingPerks.ammunition(r) || headless(r))) {
            if (random.getAsDouble() < EXTRA_AMMO && Native950Skilling.giveItem(p, out.getId(), out.getAmount())) {
                if (r.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, r.xp); Native950PortableFletcher.extraExperience(p,r,r.xp); } // "Full experience is given for any extra ammo fletched"
                p.sendMessage("You fletch an extra bundle of " + Native950FletchingPerks.name(out.getId()).toLowerCase(Locale.ROOT) + ".", true);
            }
        } else if (tier >= 2 && Native950FletchingPerks.unstrungBow(r) && random.getAsDouble() < STRUNG) {
            Native950Production.Recipe string = Native950FletchingPerks.stringing(out.getId());
            Item strung = string == null ? null : string.produced()[0];
            Boolean banked = strung == null ? null : Native950PortableFletcher.convertBanked(p, r, out.getId(), strung.getId());
            boolean converted = strung != null && (banked != null ? banked : Native950Skilling.exchange(p,
                    new Item[]{new Item(out.getId(), 1)}, new Item[]{new Item(strung.getId(), 1)}));
            if (converted) {
                Native950PortableFletcher.converted(p,r);
                Native950FletchingMasterwork.completed(p,strung.getId());
                if (string.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, string.xp); Native950PortableFletcher.extraExperience(p,string,string.xp); } // "equivalent to stringing the bow normally"
                p.sendMessage("You string the bow as you fletch it.", true);
            }
        }
    }

    // ------------------------------------------------------------------ Grove log pile
    static final int LOG_PILE_MULTILOC = 125570, LOG_PILE = 125466;
    static boolean isLogs(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null) return false;
        if (d.isNoted() && d.certId > 0) d = ItemDefinitions.getItemDefinitions(d.certId);
        return d != null && d.getName() != null && d.getName().toLowerCase(Locale.ROOT).endsWith("logs");
    }
    /** "Deposit Logs": every log stack in the backpack goes to the bank (Template:Grove tiers, tier 1). */
    static int depositLogs(Player p) {
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item it = p.getInventory().getItem(slot);
            if (it == null || !isLogs(it.getId())) continue;
            int n = it.getAmount();
            if (Native950Banking.deposit(p, p.getBank(), slot, n, true, 14)) moved += n;
        }
        p.sendMessage(moved == 0 ? "You have no logs to deposit." : "You deposit your logs into your bank.");
        return moved;
    }

    // ------------------------------------------------------------------ fort NPCs
    /** Wiki map pins (Bucket 'coordinates'): Granny Rowan 3296,3568; Copperpot 3303,3546; Aster 3302,3571. */
    static final int GRANNY_ROWAN = 26135, COPPERPOT = 29815, ASTER = 29809;
    static final int[][] NPCS = { { GRANNY_ROWAN, 3296, 3568 }, { COPPERPOT, 3303, 3546 }, { ASTER, 3302, 3571 },
            { Native950HerbloreRowan.GRANNY_T2, 3296, 3568 }, { Native950HerbloreRowan.GRANNY_T3, 3296, 3568 } }; // SKILLS15 herblore: Granny Rowan's tier 2/3 forms (multi-NPC 26134, varbit 54486)
    static final int[] NPC_IDS = { GRANNY_ROWAN, COPPERPOT, ASTER, Native950HerbloreRowan.GRANNY_T2, Native950HerbloreRowan.GRANNY_T3 }; // SKILLS15 herblore: + Granny Rowan's tier 2/3 forms
    private static final List<NPC> placed = new ArrayList<>();

    static synchronized int populateRegion(int region) {
        int count = 0;
        for (int[] row : NPCS) {
            if (((row[1] >> 6) << 8 | (row[2] >> 6)) != region) continue;
            boolean have = false;
            for (NPC n : placed) if (!n.hasFinished() && n.getId() == row[0]) have = true;
            if (have) continue;
            NPC npc = NPC.createNative950Diagnostic(row[0], new WorldTile(row[1], row[2], 0));
            Native950World.getInstance().addAuthoredNpc(npc, null, 0); // stands still
            placed.add(npc); count++;
        }
        return count;
    }
    static synchronized boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (int[] row : NPCS) if (row[0] == npcId && row[1] == x && row[2] == y && plane == 0) return true;
        return false;
    }
    static synchronized void worldCleared() { placed.clear(); }
    static synchronized List<NPC> placed() { return new ArrayList<>(placed); }

    /** Per-player presence: each NPC appears with its building (Botanist's Workbench / Town Hall). */
    static boolean visible(Player viewer, NPC n) {
        if (n == null || viewer == null) return true;
        switch (n.getId()) {
            case GRANNY_ROWAN: return tier(viewer, "botanist") == 1; // SKILLS15 herblore: each tier shows its own form (26135 / 26136 / 26137)
            case Native950HerbloreRowan.GRANNY_T2: return tier(viewer, "botanist") == 2; // SKILLS15 herblore
            case Native950HerbloreRowan.GRANNY_T3: return tier(viewer, "botanist") >= 3; // SKILLS15 herblore
            case COPPERPOT: case ASTER: return tier(viewer, "townhall") >= 1;
            default: return true;
        }
    }

    // ------------------------------------------------------------------ Town Hall rested experience (feature tag 138)
    public static final int TAG = 138, VERSION = 1;
    static final long OFFLINE_MS = 15L * 60 * 1000;
    /** "One rested experience every three minutes of skilling": 300 ticks of 0.6 s. */
    static final int SKILLING_TICKS = 300;
    /** APPROX (wiki silent on what counts as "skilling"): an experience gain within the last 10 ticks. */
    static final int ACTIVE_WINDOW = 10;
    static int cap(int tier) { return tier <= 0 ? 0 : 500 * tier; }

    public static final class Rested {
        int points; long loggedOut; int skilling;
        transient double lastTotal = -1; transient int sinceXp = Integer.MAX_VALUE;
        public int points() { return points; }
        byte[] encode() {
            try { ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(b);
                o.writeByte(VERSION); o.writeShort(points); o.writeLong(loggedOut); o.writeShort(skilling); return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static Rested decode(byte[] data) throws IOException {
            Rested r = new Rested();
            if (data == null) return r;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            if (in.readUnsignedByte() != VERSION) throw new IOException("rested version");
            r.points = in.readUnsignedShort(); r.loggedOut = in.readLong(); r.skilling = in.readUnsignedShort();
            if (r.points > cap(3) || r.loggedOut < 0 || r.skilling >= SKILLING_TICKS || in.available() != 0) throw new IOException("rested state");
            return r;
        }
    }
    public static boolean validSaved(byte[] data) { try { Rested.decode(data); return true; } catch (IOException | RuntimeException bad) { return false; } }
    private static final Object KEY = new Object();
    public static Rested rested(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof Rested) return (Rested) o;
        Rested r;
        try { r = Rested.decode(Native950FeatureState.stored(p).get(TAG)); } catch (IOException | RuntimeException corrupt) { r = new Rested(); }
        p.getTemporaryAttributtes().put(KEY, r);
        return r;
    }
    static void save(Player p, Rested r) { Native950FeatureState.put(p, TAG, r.points == 0 && r.loggedOut == 0 && r.skilling == 0 ? null : r.encode()); }
    static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    /** Login: "One rested experience generated per 15 minutes logged out" - uninterrupted time since this logout. */
    static void login(Player p, long now) {
        Rested r = rested(p);
        int tier = tier(p, "townhall");
        if (tier > 0 && r.loggedOut > 0 && now > r.loggedOut) {
            long earned = (now - r.loggedOut) / OFFLINE_MS;
            r.points = (int) Math.min(cap(tier), r.points + earned);
        }
        r.loggedOut = 0;
        save(p, r);
    }
    static void logout(Player p, long now) {
        Rested r = rested(p);
        if (tier(p, "townhall") > 0) { r.loggedOut = now; save(p, r); }
        forget(p);
    }

    static double totalXp(Player p) { double t = 0; for (int s = 0; s < Skills.SKILL_COUNT; s++) t += p.getSkills().getXp(s); return t; }

    /** Player tick: tier points for every 3 minutes spent skilling in the fort. */
    static void tick(Player p) {
        int tier = tier(p, "townhall");
        if (tier <= 0) return;
        Rested r = rested(p);
        double total = totalXp(p);
        if (r.lastTotal >= 0 && total > r.lastTotal) r.sinceXp = 0; else if (r.sinceXp < Integer.MAX_VALUE) r.sinceXp++;
        r.lastTotal = total;
        if (!inFort(p) || r.sinceXp > ACTIVE_WINDOW || r.points >= cap(tier)) return;
        if (++r.skilling < SKILLING_TICKS) return;
        r.skilling = 0;
        r.points = Math.min(cap(tier), r.points + tier);
        save(p, r);
    }

    /** Small prismatic fallen star in {@code skill} at the player's level: small lamp x 1.2 (Module:Lamp, is_star). */
    static double smallStar(Player p, int skill) {
        double lamp = Native950XpLamps.reward(skill, p.getSkills().getLevelForXp(skill), 0);
        if (skill == Skills.INVENTION) lamp *= 2; // Module:Lamp has no Invention halving for stars
        return Math.floor(lamp * 1.2 * 10 + 1e-6) / 10.0;
    }
    /** "RS/100, rounded down to the nearest 0.1". */
    static double bonusFor(int rested, double star) { return Math.floor(rested * star / 100.0 * 10 + 1e-6) / 10.0; }

    /** Aster's "Bonus": all rested experience at once into one skill's bonus experience. */
    static boolean tradeIn(Player p, int skill) {
        Rested r = rested(p);
        if (r.points <= 0) { p.sendMessage("You have no rested experience to trade in."); return false; }
        double bonus = bonusFor(r.points, smallStar(p, skill));
        Native950InventionBonusXp.add(p, skill, bonus);
        p.sendMessage("You trade in " + r.points + " rested experience for " + String.format("%,.1f", bonus) + " bonus experience in " + Skills.SKILL_NAME[skill] + ".");
        r.points = 0; save(p, r);
        return true;
    }
    static void openAster(Player p) {
        Rested r = rested(p);
        if (r.points <= 0) { p.sendMessage("You have no rested experience to trade in."); return; }
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int s = 0; s < Skills.SKILL_COUNT; s++) { final int skill = s; labels.add(Skills.SKILL_NAME[s]); actions.add(() -> tradeIn(p, skill)); }
        // Chat menu (the retail skill-choice screen for Aster is not bound).
        Native950PofDialogue.open(p, Native950PofDialogue.textPage("Rested experience: " + r.points + ". All of it is traded in at once."),
                Native950PofDialogue.options("Choose a skill for the bonus experience", labels, actions));
    }
    /** "Talk to": the balance (plain game message; Aster's own dialogue is not transcribed). */
    static void talkAster(Player p) {
        Rested r = rested(p);
        p.sendMessage("Rested experience: " + r.points + " / " + cap(tier(p, "townhall")) + ".");
    }

    static long now() { return Utils.currentTimeMillis(); }
}
