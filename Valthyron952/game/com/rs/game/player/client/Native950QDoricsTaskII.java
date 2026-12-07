package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Doric's Task II (miniquest), catalogue key 266, definition 422, varbit 10012 (varp 2231 bits 24-26).
 * RS3 wiki "Doric's Task II (miniquest)", Quick guide and Transcript:Doric's Task II (miniquest), read 1 Nov 2026.
 * Free, 0 quest points. Requires Doric's Task I, Death Plateau and 20 Smithing.
 *
 * <p>Stages: 1 started (smith 2 steel chainbodies yourself - flags bits 0-1 = count), 2 chains delivered /
 * cannon broken (varbit 10013), 3 Doric taught the repair, 4 cannon part made (flag {@link #REPAIRED} after
 * fixing the roof cannon), 5 complete.
 */
final class Native950QDoricsTaskII extends Native950QuestBase {
    static final int KEY = 266, DEFINITION = 422, QUEST_VARBIT = 10012, CANNON_VARBIT = 10013, BASE_VARP = 2231;
    static final int STARTED = 1, AFTER_CHAINS = 2, TAUGHT = 3, HAVE_PART = 4, COMPLETE = 5;
    static final int SMITHING_LEVEL = 20, REPAIRED = 4, SMITH_COUNT_MASK = 3;
    static final int TASK_I_KEY = 265, DEATH_PLATEAU_KEY = 29;
    static final int TASK_I_DEFINITION = 421, DEATH_PLATEAU_DEFINITION = 140;

    static final int DORIC = 284, DORIC_ALT = 15946, DENULTH = 1060, GUARD = 16002;
    static final int TASK_LIST = 25337, CANNON_PART = 25338, STEEL_CHAINBODY = 45463, STEEL_BAR = 2353, BRONZE_BAR = 2349;
    static final int ANVIL = 78040, CANNON_MULTI = 78305, CANNON_BROKEN = 78306, CANNON_OK = 66981;
    static final int GOFANNON_CHARGES = 1500, PART_XP = 25;

    static final WorldTile DORIC_TILE = new WorldTile(2959, 3439, 0);
    static final WorldTile ANVIL_TILE = new WorldTile(2962, 3439, 0);
    static final WorldTile DENULTH_TILE = new WorldTile(2918, 3561, 0);
    /** Middlemost northern roof cannon on Burthorpe Castle (map object 78305 @ 2896,3571,2). */
    static final WorldTile CANNON_TILE = new WorldTile(2896, 3571, 2);
    static final int ANVIL_RANGE = 2, CANNON_RANGE = 8;

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of().xp(Skills.SMITHING, 500);

    final Native950QDoricsTaskIITalk talk = new Native950QDoricsTaskIITalk(this);

    Native950QDoricsTaskII() { super(KEY, DEFINITION, "Doric's Task II (miniquest)"); }

    static Native950QDoricsTaskII module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QDoricsTaskII ? (Native950QDoricsTaskII) m : null;
    }

    static boolean taskIComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, TASK_I_KEY) == 2;
    }

    static boolean deathPlateauComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, DEATH_PLATEAU_KEY) == 2;
    }

    boolean advanceTo(Player p, int next) {
        return advanceTo(p, next, questFlags(p) & ~SMITH_COUNT_MASK);
    }

    boolean advanceTo(Player p, int next, int flags) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, flags)) return false;
        set(p, next, flags);
        refreshGuide(p);
        return true;
    }

    int smithCount(Player p) { return questFlags(p) & SMITH_COUNT_MASK; }

    boolean repaired(Player p) { return (questFlags(p) & REPAIRED) != 0; }

    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~(SMITH_COUNT_MASK | REPAIRED | Native950QuestRewards.DELIVERED)) != 0) return false;
        if ((flags & REPAIRED) != 0 && stage < HAVE_PART) return false;
        if ((flags & SMITH_COUNT_MASK) > 2) return false;
        if (stage == STARTED) return (flags & REPAIRED) == 0;
        if (stage == AFTER_CHAINS || stage == TAUGHT) return (flags & (SMITH_COUNT_MASK | REPAIRED)) == 0;
        if (stage == HAVE_PART) return (flags & SMITH_COUNT_MASK) == 0;
        return stage == 0 || stage == COMPLETE;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        boolean chains = stage > STARTED || (flags & SMITH_COUNT_MASK) >= 2;
        lines.add(strike(chains, "Smith 2 steel chainbodies yourself."));
        lines.add(strike(stage > STARTED, "Deliver the steel chainbodies to Commander Denulth in Burthorpe."));
        if (stage == STARTED && !chains)
            lines.add("They must be smithed after taking the task - buying them will not do.");
        if (stage >= AFTER_CHAINS) {
            lines.add(strike(stage > AFTER_CHAINS, "Ask Doric how to repair a cannon barrel."));
            lines.add(strike(stage > TAUGHT, "Smith a cannon part at Doric's anvil with 2 bronze bars."));
            lines.add(strike((flags & REPAIRED) != 0, "Repair the broken cannon on Burthorpe Castle's roof."));
            lines.add(strike(false, "Report back to Commander Denulth."));
        }
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Unlock your experience, then collect the Smithing XP from Commander Denulth.";
    }

    @Override public WorldTile devTile() { return new WorldTile(DORIC_TILE); }

    @Override protected void extraVars(Player p) {
        int s = stage(p);
        boolean broken = s >= AFTER_CHAINS && s < COMPLETE && (questFlags(p) & REPAIRED) == 0;
        writeBit(p, CANNON_VARBIT, broken ? 1 : 0);
    }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Doric's Task II state var changed");
        if (q.members || q.points != 0)
            throw new IllegalStateException("Doric's Task II points/members changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.SMITHING || q.skills.get(0)[1] != SMITHING_LEVEL)
            throw new IllegalStateException("Doric's Task II Smithing requirement changed");
        if (q.prerequisites.size() != 2
                || !q.prerequisites.contains(TASK_I_DEFINITION)
                || !q.prerequisites.contains(DEATH_PLATEAU_DEFINITION))
            throw new IllegalStateException("Doric's Task II prerequisites changed: " + q.prerequisites);
        if (!"500 Smithing XP".equals(q.text(7818)) || !"1,500 charges on the Gofannon amulet".equals(q.text(7823)))
            throw new IllegalStateException("Doric's Task II reward text changed");
        if (!"Talk to Doric in his hut just outside the gates of Taverley.".equals(q.text(7814)))
            throw new IllegalStateException("Doric's Task II start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 24 || bit.endBit != 26)
            throw new IllegalStateException("Varbit 10012 layout changed");
        VarBitDefinitions cannon = VarBitDefinitions.getClientVarpBitDefinitions(CANNON_VARBIT);
        if (cannon.baseVar != BASE_VARP || cannon.startBit != 27 || cannon.endBit != 27)
            throw new IllegalStateException("Varbit 10013 layout changed");
        npc(DORIC, "Doric");
        npc(DORIC_ALT, "Doric");
        npc(DENULTH, "Commander Denulth");
        npc(GUARD, "Imperial Guard");
        pinItem(TASK_LIST, "Task list");
        pinItem(CANNON_PART, "Cannon part");
        pinItem(STEEL_CHAINBODY, "Steel chainbody");
        pinItem(STEEL_BAR, "Steel bar");
        pinItem(BRONZE_BAR, "Bronze bar");
        pinItem(Native950GofannonAmulet.ACTIVE, "Gofannon amulet");
        pinItem(Native950GofannonAmulet.DEAD, "Gofannon amulet");
        pinObject(ANVIL, "Anvil", "Smith");
        pinObject(CANNON_BROKEN, "Cannon (broken)", "Repair");
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(CANNON_MULTI);
        if (multi.configFileId != CANNON_VARBIT || multi.transforms == null
                || multi.transforms.length != 3 || multi.transforms[0] != CANNON_OK
                || multi.transforms[1] != CANNON_BROKEN || multi.transforms[2] != -1)
            throw new IllegalStateException("Cannon multiloc 78305 changed: " + Arrays.toString(multi.transforms));
    }

    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if ("Talk to".equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing Talk to");
    }

    private static void pinItem(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
    }

    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, DENULTH, GUARD}; }
    @Override public int[] itemIds() { return new int[]{TASK_LIST, CANNON_PART}; }
    @Override public int[] objectIds() { return new int[]{ANVIL, CANNON_MULTI, CANNON_BROKEN, CANNON_OK}; }

    static boolean doric(NPC n) {
        return n != null && (n.getId() == DORIC || n.getId() == DORIC_ALT) && n.getPlane() == 0 && n.withinDistance(DORIC_TILE, 8);
    }

    static boolean denulth(NPC n) {
        return n != null && n.getId() == DENULTH && n.getPlane() == 0 && n.withinDistance(DENULTH_TILE, 8);
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    static boolean doricAnvil(WorldObject o) {
        if (o == null || o.getId() != ANVIL || o.getPlane() != ANVIL_TILE.getPlane()) return false;
        return Math.max(Math.abs(o.getX() - ANVIL_TILE.getX()), Math.abs(o.getY() - ANVIL_TILE.getY())) <= ANVIL_RANGE;
    }

    static boolean brokenCannon(WorldObject o) {
        if (o == null || o.getPlane() != CANNON_TILE.getPlane()) return false;
        if (o.getId() != CANNON_BROKEN && o.getId() != CANNON_MULTI) return false;
        return Math.max(Math.abs(o.getX() - CANNON_TILE.getX()), Math.abs(o.getY() - CANNON_TILE.getY())) <= CANNON_RANGE;
    }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    static int countOrdinary(Player p, int id) {
        int n = 0;
        if (p == null) return 0;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) n += i.getAmount();
        return n;
    }

    /** Any anvil: count a steel chainbody the player smithed while this task is started. */
    static void noteSmithed(Player p, WorldObject station, int productId) {
        Native950QDoricsTaskII q = module();
        if (q == null || p == null || !q.valid(p) || q.stage(p) != STARTED) return;
        if (productId != STEEL_CHAINBODY || station == null) return;
        int count = q.smithCount(p);
        if (count >= 2) return;
        int next = count + 1;
        int flags = (q.questFlags(p) & ~SMITH_COUNT_MASK) | next;
        if (!q.legalRow(STARTED, flags)) return;
        q.set(p, STARTED, flags);
        q.refreshGuide(p);
        if (next >= 2) p.sendMessage("You've made the steel chainbodies Denulth asked for.");
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        if (doric(n)) {
            if (!taskIComplete(p)) return false;
            int s = stage(p);
            return s == 0 || s == STARTED || s == AFTER_CHAINS || s == TAUGHT || s == HAVE_PART
                    || Native950QuestRewards.owed(p, this);
        }
        if (denulth(n)) {
            int s = stage(p);
            return s == STARTED || s == AFTER_CHAINS || s == TAUGHT || s == HAVE_PART
                    || Native950QuestRewards.owed(p, this);
        }
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (doric(n)) return "Do you have any more Smithing tasks for me?";
        if (denulth(n)) return "Ask about Doric's Tasks";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (doric(n)) talk.doric(p, n);
        else if (denulth(n)) talk.denulth(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id != TASK_LIST || !"Read".equalsIgnoreCase(option) || !valid(p)) return false;
        int s = stage(p);
        return s >= STARTED && s < COMPLETE;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        talk.readList(p);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option < 1) return false;
        int s = stage(p);
        if (doricAnvil(o) && "Smith".equalsIgnoreCase(optionLabel(o, option)))
            return s == TAUGHT || s == HAVE_PART;
        // Multiloc 78305 draws as 78306 with Repair while varbit 10013 is set; claim option 1 in range.
        if (brokenCannon(o) && option == 1 && (s == TAUGHT || s == HAVE_PART) && !repaired(p))
            return true;
        return false;
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || p == null || !valid(p)) return false;
        if (o.getId() == CANNON_MULTI && (clickedId == CANNON_BROKEN || clickedId == CANNON_OK || clickedId == CANNON_MULTI))
            return brokenCannon(o) || (o.getPlane() == CANNON_TILE.getPlane()
                    && Math.max(Math.abs(o.getX() - CANNON_TILE.getX()), Math.abs(o.getY() - CANNON_TILE.getY())) <= CANNON_RANGE);
        return false;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        verifyCacheBindings();
        if (doricAnvil(o)) { talk.smithPart(p, o); return; }
        if (brokenCannon(o)) repairCannon(p, o);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        return valid(p) && doricAnvil(o) && itemId == BRONZE_BAR && (stage(p) == TAUGHT || stage(p) == HAVE_PART);
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId)) return;
        verifyCacheBindings();
        talk.smithPart(p, o);
    }

    private static String optionLabel(WorldObject o, int option) {
        ObjectDefinitions d = o.getDefinitions();
        if (d == null) d = ObjectDefinitions.getObjectDefinitions(o.getId());
        String[] ops = d == null ? null : d.options;
        if (ops == null || option < 1 || option > ops.length) return null;
        return ops[option - 1];
    }

    void repairCannon(Player p, WorldObject o) {
        if (!valid(p) || repaired(p)) {
            p.getPackets().sendGameMessage("You don't have the correct parts to repair the cannon.");
            return;
        }
        int s = stage(p);
        if (s != TAUGHT && s != HAVE_PART) {
            p.getPackets().sendGameMessage("You don't have the correct parts to repair the cannon.");
            return;
        }
        if (!Native950QuestExchange.ordinaryHeld(p, CANNON_PART, 1)) {
            p.getPackets().sendGameMessage("You don't have the correct parts to repair the cannon.");
            return;
        }
        final int flags = REPAIRED;
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(CANNON_PART, 1)}, new Item[0],
                () -> word(p),
                () -> valid(p) && (stage(p) == TAUGHT || stage(p) == HAVE_PART) && !repaired(p)
                        && Native950QuestExchange.ordinaryHeld(p, CANNON_PART, 1),
                () -> set(p, HAVE_PART, flags));
        if (!ok) {
            p.getPackets().sendGameMessage("You don't have the correct parts to repair the cannon.");
            return;
        }
        p.sendMessage("You fix the cannon using the part you made. You should head back to Commander Denulth to let him know it has been repaired.");
        refreshGuide(p);
    }

    boolean deliverChains(Player p) {
        if (!at(p, STARTED) || smithCount(p) < 2) return false;
        if (!Native950QuestExchange.ordinaryHeld(p, STEEL_CHAINBODY, 2)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(STEEL_CHAINBODY, 2)}, new Item[0],
                () -> word(p),
                () -> at(p, STARTED) && smithCount(p) >= 2 && Native950QuestExchange.ordinaryHeld(p, STEEL_CHAINBODY, 2),
                () -> set(p, AFTER_CHAINS, 0));
    }

    boolean finish(Player p) {
        if (!at(p, HAVE_PART) || !repaired(p)) return false;
        if (!legalRow(COMPLETE, 0) || !legalRow(COMPLETE, Native950QuestRewards.DELIVERED)) return false;
        Native950QuestRewards.complete(p, this, HAVE_PART, 0, REWARD, () -> at(p, HAVE_PART) && repaired(p));
        Native950GofannonAmulet.addCharges(p, GOFANNON_CHARGES);
        Native950QuestGuide.clear(p);
        return true;
    }

    boolean claimReward(Player p) {
        return Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestRewards.owed(p, this));
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s < STARTED || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == STARTED) {
            if (smithCount(p) < 2)
                return Native950QuestGuide.Target.object(ANVIL_TILE, ANVIL,
                        "Smith 2 steel chainbodies yourself (any anvil).")
                        .area(new WorldTile(2959, 3437, 0), 5, 5);
            return Native950QuestGuide.Target.npc(DENULTH_TILE,
                    "Deliver the steel chainbodies to Commander Denulth in Burthorpe.", DENULTH)
                    .area(new WorldTile(2916, 3559, 0), 5, 5);
        }
        if (s == AFTER_CHAINS)
            return Native950QuestGuide.Target.npc(DORIC_TILE,
                    "Ask Doric how to repair the cannon barrel.", DORIC)
                    .area(new WorldTile(2959, 3437, 0), 5, 5);
        if (s == TAUGHT && !backpack(p, CANNON_PART))
            return Native950QuestGuide.Target.object(ANVIL_TILE, ANVIL,
                    "Smith a cannon part at Doric's anvil with 2 bronze bars in your backpack.")
                    .area(new WorldTile(2959, 3437, 0), 5, 5);
        if ((s == TAUGHT || s == HAVE_PART) && !repaired(p))
            return Native950QuestGuide.Target.object(CANNON_TILE, CANNON_BROKEN,
                    "Repair the broken cannon on the north wall of Burthorpe Castle's roof.")
                    .area(new WorldTile(2895, 3567, 2), 8, 8);
        if (s == HAVE_PART && repaired(p))
            return Native950QuestGuide.Target.npc(DENULTH_TILE,
                    "Tell Commander Denulth the cannon is repaired.", DENULTH)
                    .area(new WorldTile(2916, 3559, 0), 5, 5);
        return null;
    }
}
