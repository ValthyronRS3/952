package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Blueprint discovery for the 150 blueprints that are not junk-chance reduction (those nine stay with
 * Native950InventionResearch, which owns the sequential tier byte and its proven encrypted route).
 *
 * Wiki Discovery: five materials are picked from ten and then ordered; an arrangement is scored by the sum
 * of the differences between each slot's hidden rank and the rank of the material in it, and the score maps
 * to Poor 20% / Satisfactory 40% / Good 60% / Very good 70% / Excellent 80% / Perfect 100% of the blueprint's
 * experience. Native950InventionDiscoveryUi owns both stages of the revision950 interface1708.
 * This class owns discovered flags, prerequisites and rewards. The older five-module Project
 * remains a headless compatibility seam for existing action acceptances.
 */
public final class Native950InventionDiscovery {
    private static final String STATE = "native950.invention.blueprints";
    private static final String PROJECT = "native950.invention.project";
    public static final int COUNT = 159;                      // enum 10743 size
    public static final int SAVED_BYTES = 20;                 // 159 bits
    private static final String[] MODULE = {"A", "B", "C", "D", "E"};

    private Native950InventionDiscovery() {}

    // ------------------------------------------------------------------ persisted state

    private static boolean[] stored(Player p) {
        Object v = p.getTemporaryAttributtes().get(STATE);
        if (!(v instanceof boolean[]) || ((boolean[]) v).length != Native950InventionBlueprints.size()) {
            v = new boolean[Native950InventionBlueprints.size()];
            p.getTemporaryAttributtes().put(STATE, v);
        }
        return (boolean[]) v;
    }

    /** Discovered blueprint flags by enum index. The nine junk rows mirror the research tier. */
    public static boolean[] discovered(Player p) {
        boolean[] out = stored(p).clone();
        int tier = Native950InventionResearch.tier(p);
        for (int i = Native950InventionBlueprints.JUNK_FIRST; i <= Native950InventionBlueprints.JUNK_LAST; i++)
            out[i] = tier >= i - Native950InventionBlueprints.JUNK_FIRST + 1;
        return out;
    }

    public static boolean discovered(Player p, int index) {
        boolean[] all = discovered(p);
        return index >= 0 && index < all.length && all[index];
    }

    public static boolean discoveredId(Player p, int blueprintId) {
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byId(blueprintId);
        return b != null && discovered(p, b.index);
    }

    /** Saved form: 159 bits, little-endian per byte, junk rows always zero (the research byte owns them). */
    public static byte[] snapshot(Player p) {
        boolean[] all = stored(p);
        byte[] bits = new byte[SAVED_BYTES];
        for (int i = 0; i < all.length; i++)
            if (all[i] && (i < Native950InventionBlueprints.JUNK_FIRST || i > Native950InventionBlueprints.JUNK_LAST))
                bits[i >> 3] |= (byte) (1 << (i & 7));
        return bits;
    }

    public static byte[] validateSnapshot(byte[] bits) {
        if (bits == null) return new byte[SAVED_BYTES];
        if (bits.length != SAVED_BYTES) throw new IllegalArgumentException("Invalid Invention blueprint block");
        for (int i = COUNT; i < SAVED_BYTES * 8; i++)
            if ((bits[i >> 3] & (1 << (i & 7))) != 0) throw new IllegalArgumentException("Blueprint bit out of range: " + i);
        return bits.clone();
    }

    public static void restore(Player p, byte[] bits) {
        byte[] safe = validateSnapshot(bits);
        boolean[] all = new boolean[Native950InventionBlueprints.size()];
        for (int i = 0; i < all.length; i++)
            all[i] = (i < Native950InventionBlueprints.JUNK_FIRST || i > Native950InventionBlueprints.JUNK_LAST)
                    && (safe[i >> 3] & (1 << (i & 7))) != 0;
        p.getTemporaryAttributtes().put(STATE, all);
        p.getTemporaryAttributtes().remove(PROJECT);
    }

    /** Test/acceptance helper: mark every non-junk blueprint discovered. */
    public static void discoverAll(Player p) {
        boolean[] all = new boolean[Native950InventionBlueprints.size()];
        for (int i = 0; i < all.length; i++)
            all[i] = i < Native950InventionBlueprints.JUNK_FIRST || i > Native950InventionBlueprints.JUNK_LAST;
        p.getTemporaryAttributtes().put(STATE, all);
    }

    /** Equilibrium Perkfection: mark every technology-tree blueprint discovered. */
    public static boolean[] leagueDiscoverAll(Player p) {
        boolean[] all = stored(p);
        for (Native950InventionTechTree.Cell c : Native950InventionTechTree.cells()) {
            Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byId(c.blueprintId);
            if (b != null && !isResearchRow(b.index)) all[b.index] = true;
        }
        p.getTemporaryAttributtes().put(STATE, all);
        return all;
    }

    // ------------------------------------------------------------------ availability

    public static boolean isResearchRow(int index) {
        return index >= Native950InventionBlueprints.JUNK_FIRST && index <= Native950InventionBlueprints.JUNK_LAST;
    }

    /** Wiki Invention training: discovery is boostable, so the temporary level is used. */
    public static List<Native950InventionBlueprints.Blueprint> available(Player p) {
        List<Native950InventionBlueprints.Blueprint> out = new ArrayList<Native950InventionBlueprints.Blueprint>();
        boolean[] done = discovered(p);
        int level = p.getSkills().getLevel(Skills.INVENTION);
        for (Native950InventionBlueprints.Blueprint b : Native950InventionBlueprints.table()) {
            if (isResearchRow(b.index) || done[b.index] || level < b.level || Native950InventionBlueprintItems.locked(p, b.id)) continue;
            if (Native950InventionTechTree.locked(p, b.id)) continue; // BIG8P2 invention: technology-tree blueprints must be bought first
            if (b.prerequisiteId >= 0 && !discoveredId(p, b.prerequisiteId)) continue;
            out.add(b);
        }
        out.sort((x, y) -> x.level != y.level ? x.level - y.level : x.name.compareTo(y.name));
        return out;
    }

    public static List<Native950ProductionMenu.Choice> choices(final Player p, final WorldObject station) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Native950InventionBlueprints.Blueprint b : available(p))
            out.add(new Native950ProductionMenu.Choice(b.label() + " (level " + b.level + ")", () -> open(p, station, b.index)));
        if (out.isEmpty()) out.add(new Native950ProductionMenu.Choice("No further blueprints are available to you", () ->
                p.sendMessage("Every blueprint your Invention level and prerequisites allow has already been discovered.")));
        return out;
    }

    /** Workbench entry point: list the blueprints this player may discover now. */
    public static void openList(Player p, WorldObject station) {
        Native950InventionDiscoveryUi.open(p, station);
    }

    /** All 159 native projects share the same level, prerequisite and earned-unlock checks. */
    static String nativeRefusal(Player p, WorldObject station, int index) {
        if (p == null || !Native950Invention.reach(p, station)) return "Stand beside the inventor's workbench to discover a blueprint.";
        String why = Native950Invention.requirement(p); if (why != null) return why;
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        if (b == null) return "That blueprint is not available.";
        why=Native950InventionTutorial.discoveryRefusal(p,b.id);if(why!=null)return why;
        if (discovered(p, index)) return "You have already discovered that blueprint.";
        if (p.getSkills().getLevel(Skills.INVENTION) < b.level) return "You need Invention level " + b.level + " to discover that.";
        why = Native950InventionUnlocks.refusal(p, b.id); if (why != null) return why;
        if (Native950InventionBlueprintItems.locked(p, b.id)) return "Study the blueprint item to unlock this discovery project.";
        if (Native950InventionTechTree.locked(p, b.id)) return "Unlock this project at a technology noticeboard first.";
        Native950InventionPerkData.Row row = Native950InventionPerkData.decode(b.dbRow);
        for (Object[] prerequisite : row.column(10)) {
            int key = (Integer) prerequisite[0];
            if (Native950QuestRegistry.status(p, key) != 2) {
                Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(key);
                return "Complete " + (quest == null ? "the required quest" : quest.name) + " to discover that blueprint.";
            }
        }
        if (isResearchRow(index) && Native950InventionResearch.tier(p) != index - Native950InventionBlueprints.JUNK_FIRST)
            return "Discover the previous junk reduction blueprint first.";
        if (b.prerequisiteId >= 0 && !discoveredId(p, b.prerequisiteId)) return "Discover the prerequisite blueprint first.";
        return null;
    }

    /** Commit a solved native board once. Junk research keeps its existing canonical saved tier. */
    static double completeNative(Player p, WorldObject station, int index, int quality) {
        if (quality < 0 || quality >= OPTIMISATION_COUNT || nativeRefusal(p, station, index) != null) return -1;
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        if (isResearchRow(index)) Native950InventionResearch.restore(p, index - Native950InventionBlueprints.JUNK_FIRST + 1);
        else stored(p)[index] = true;
        p.getTemporaryAttributtes().remove(PROJECT);
        double awarded = Native950InventionTutorial.discovered(p,b.id,xp(b, quality));
        p.sendMessage("Blueprint discovered: " + b.name + " (" + Native950InventionBlueprints.OPTIMISATION_NAME[quality] + ").");
        return awarded;
    }
    private static final int OPTIMISATION_COUNT = 6;

    // ------------------------------------------------------------------ the optimisation board

    /** One discovery attempt: the hidden slot ranks and the arrangement of the five modules. */
    public static final class Project {
        final int index;
        final int[] slotRank = new int[5];
        final int[] arrangement = new int[5];
        Project(int index, Random random) {
            this.index = index;
            int[] ranks = {0, 1, 2, 3, 4};
            shuffle(ranks, random);
            System.arraycopy(ranks, 0, slotRank, 0, 5);
            int[] order = {0, 1, 2, 3, 4};
            shuffle(order, random);
            System.arraycopy(order, 0, arrangement, 0, 5);
        }
        private static void shuffle(int[] values, Random random) {
            for (int i = values.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = values[i]; values[i] = values[j]; values[j] = t;
            }
        }
        public int score() { int sum = 0; for (int i = 0; i < 5; i++) sum += Math.abs(slotRank[i] - arrangement[i]); return sum; }
        public int optimisation() { int s = score(); return s == 0 ? 5 : s == 2 ? 4 : s == 4 ? 3 : s == 6 ? 2 : s == 8 ? 1 : 0; }
        public void swap(int a, int b) { int t = arrangement[a]; arrangement[a] = arrangement[b]; arrangement[b] = t; }
    }

    static Project project(Player p, int index) {
        Object v = p.getTemporaryAttributtes().get(PROJECT);
        if (v instanceof Project && ((Project) v).index == index) return (Project) v;
        Project fresh = new Project(index, new Random());
        p.getTemporaryAttributtes().put(PROJECT, fresh);
        return fresh;
    }

    /** Acceptance helpers for the optimisation board. */
    public static Project projectForTest(Player p, int index) { return project(p, index); }
    public static void clearProject(Player p) { p.getTemporaryAttributtes().remove(PROJECT); }

    public static double xp(Native950InventionBlueprints.Blueprint b, int optimisation) {
        return b.perfectXp * Native950InventionBlueprints.OPTIMISATION[optimisation];
    }

    private static String refusal(Player p, WorldObject station, int index) {
        if (!Native950Invention.disassemblyReady(p) || !Native950Invention.reach(p, station))
            return "Stand beside the inventor's workbench to discover a blueprint.";
        String why = Native950Invention.requirement(p);
        if (why != null) return why;
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        if (b == null || isResearchRow(index)) return "That blueprint cannot be discovered here.";
        if (discovered(p, index)) return "You have already discovered that blueprint.";
        if (Native950InventionBlueprintItems.locked(p, b.id)) return "Study the " + b.name + " blueprint item to unlock this discovery project.";
        if (Native950InventionTechTree.locked(p, b.id)) return "Unlock " + b.name + " at a technology noticeboard first."; // BIG8P2 invention
        if (p.getSkills().getLevel(Skills.INVENTION) < b.level) return "You need Invention level " + b.level + " to discover that.";
        if (b.prerequisiteId >= 0 && !discoveredId(p, b.prerequisiteId)) {
            Native950InventionBlueprints.Blueprint pre = Native950InventionBlueprints.byId(b.prerequisiteId);
            return "You must discover " + (pre == null ? "its prerequisite" : pre.name) + " first.";
        }
        return null;
    }

    /** Open the optimisation board for one blueprint: swap modules, then build. */
    public static void open(final Player p, final WorldObject station, final int index) {
        if (Native950InventionScreens.live(p)) {
            if (Native950InventionDiscoveryUi.open(p, station)) Native950InventionDiscoveryUi.choose(p, Native950InventionDiscoveryUi.view(p), index);
            return;
        }
        String why = refusal(p, station, index);
        if (why != null) { p.sendMessage(why); return; }
        final Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        final Project project = project(p, index);
        int optimisation = project.optimisation();
        List<Native950ProductionMenu.Choice> rows = new ArrayList<Native950ProductionMenu.Choice>();
        rows.add(new Native950ProductionMenu.Choice("Build: " + Native950InventionBlueprints.OPTIMISATION_NAME[optimisation]
                + " (" + Math.round(xp(b, optimisation)) + " xp)", () -> start(p, station, index)));
        for (int i = 0; i < 5; i++) for (int j = i + 1; j < 5; j++) {
            final int a = i, c = j;
            rows.add(new Native950ProductionMenu.Choice("Swap module " + MODULE[a] + " and " + MODULE[c], () -> {
                if (refusal(p, station, index) != null) { p.sendMessage("The blueprint board is no longer available."); return; }
                project(p, index).swap(a, c);
                open(p, station, index);
            }));
        }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        // Probe/acceptance fixtures without a routed session have no menu: discover at the current arrangement.
        if (menu == null) start(p, station, index); else menu.openChoices(b.label(), rows);
    }

    public static boolean start(Player p, WorldObject station, int index) {
        if (p == null) return false;
        Native950InventionBlueprints.verifyCacheBindings();
        String why = refusal(p, station, index);
        if (why != null) { p.sendMessage(why); return false; }
        return p.getActionManager().setAction(new Study(station, index));
    }

    private static final class Study extends Action {
        final WorldObject station;
        final int index;
        WorldTile origin;
        Object controller;
        Study(WorldObject station, int index) { this.station = station; this.index = index; }
        public boolean start(Player p) {
            String why = refusal(p, station, index);
            if (why != null) { p.sendMessage(why); return false; }
            origin = new WorldTile(p);
            controller = p.getControlerManager().getControler();
            p.sendMessage("You work out the blueprint for " + Native950InventionBlueprints.byIndex(index).name + ".");
            p.setNextAnimation(new Animation(27997));
            setActionDelay(p, 4);
            return true;
        }
        public boolean process(Player p) {
            return p.getActionManager().getAction() == this && origin != null && origin.matches(p)
                    && controller == p.getControlerManager().getControler() && refusal(p, station, index) == null;
        }
        public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
            Project project = project(p, index);
            int optimisation = project.index == index ? project.optimisation() : 0;
            stored(p)[index] = true;
            p.getTemporaryAttributtes().remove(PROJECT);
            p.getSkills().addXp(Skills.INVENTION, xp(b, optimisation));
            p.sendMessage("Blueprint discovered: " + b.name + " (" + Native950InventionBlueprints.OPTIMISATION_NAME[optimisation] + ").");
            return -1;
        }
        public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
}
