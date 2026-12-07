package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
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
 * Doric's Task III (miniquest), catalogue key 267, definition 423, varbit 10011 (varp 2231 bits 22-23).
 * RS3 wiki "Doric's Task III (miniquest)", Quick guide and Transcript:Doric's Task III (miniquest), read 1 Nov 2026.
 * Free, 0 quest points. Requires Doric's Task II and 30 Smithing.
 *
 * <p>Stages: 1 started (talk to the Goblin Village generals), 2 ordered (smith a mithril longsword +1
 * and mithril warhammer +1 yourself - flags {@link #LONGSWORD}/{@link #WARHAMMER}), 3 complete.
 */
final class Native950QDoricsTaskIII extends Native950QuestBase {
    static final int KEY = 267, DEFINITION = 423, QUEST_VARBIT = 10011, BASE_VARP = 2231;
    static final int STARTED = 1, ORDERED = 2, COMPLETE = 3;
    static final int SMITHING_LEVEL = 30;
    static final int LONGSWORD = 1, WARHAMMER = 2, SMITH_MASK = LONGSWORD | WARHAMMER;
    static final int TASK_II_KEY = 266, TASK_II_DEFINITION = 422;

    static final int DORIC = 284, DORIC_ALT = 15946, BENTNOZE = 4493, WARTFACE = 4494;
    static final int TASK_LIST = 25337, MITHRIL_BAR = 2359;
    static final int LONGSWORD_PLUS = 46153, WARHAMMER_PLUS = 46167;
    static final int GOFANNON_CHARGES = 2250;

    static final WorldTile DORIC_TILE = new WorldTile(2959, 3439, 0);
    static final WorldTile ANVIL_TILE = new WorldTile(2962, 3439, 0);
    static final WorldTile GENERALS_TILE = new WorldTile(2957, 3512, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of().xp(Skills.SMITHING, 750);

    final Native950QDoricsTaskIIITalk talk = new Native950QDoricsTaskIIITalk(this);

    Native950QDoricsTaskIII() { super(KEY, DEFINITION, "Doric's Task III (miniquest)"); }

    static Native950QDoricsTaskIII module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QDoricsTaskIII ? (Native950QDoricsTaskIII) m : null;
    }

    static boolean taskIIComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, TASK_II_KEY) == 2;
    }

    boolean advanceTo(Player p, int next) {
        return advanceTo(p, next, questFlags(p) & ~SMITH_MASK);
    }

    boolean advanceTo(Player p, int next, int flags) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, flags)) return false;
        set(p, next, flags);
        refreshGuide(p);
        return true;
    }

    boolean longsword(Player p) { return (questFlags(p) & LONGSWORD) != 0; }
    boolean warhammer(Player p) { return (questFlags(p) & WARHAMMER) != 0; }
    boolean bothSmithed(Player p) { return (questFlags(p) & SMITH_MASK) == SMITH_MASK; }

    @Override protected boolean legal(int stage, int flags) {
        if ((flags & ~(SMITH_MASK | Native950QuestRewards.DELIVERED)) != 0) return false;
        if (stage == STARTED) return (flags & SMITH_MASK) == 0;
        if (stage == ORDERED) return true;
        return stage == 0 || stage == COMPLETE;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        boolean ordered = stage >= ORDERED;
        lines.add(strike(ordered, "Talk to General Bentnoze or General Wartface in Goblin Village."));
        if (ordered) {
            boolean sword = (flags & LONGSWORD) != 0;
            boolean hammer = (flags & WARHAMMER) != 0;
            lines.add(strike(sword, "Smith a mithril longsword +1 yourself."));
            lines.add(strike(hammer, "Smith a mithril warhammer +1 yourself."));
            lines.add(strike(false, "Deliver both weapons to the goblin generals."));
            if (!sword || !hammer)
                lines.add("They must be smithed after taking the order - buying them will not do.");
        } else {
            lines.add("Find out what weapons the goblin generals want to order from Doric.");
        }
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Unlock your experience, then collect the Smithing XP from the goblin generals.";
    }

    @Override public WorldTile devTile() { return new WorldTile(DORIC_TILE); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Doric's Task III state var changed");
        if (q.members || q.points != 0)
            throw new IllegalStateException("Doric's Task III points/members changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.SMITHING || q.skills.get(0)[1] != SMITHING_LEVEL)
            throw new IllegalStateException("Doric's Task III Smithing requirement changed");
        if (q.prerequisites.size() != 1 || !q.prerequisites.contains(TASK_II_DEFINITION))
            throw new IllegalStateException("Doric's Task III prerequisites changed: " + q.prerequisites);
        if (!"750 Smithing XP".equals(q.text(7818)) || !"2,250 charges on the Gofannon amulet".equals(q.text(7823)))
            throw new IllegalStateException("Doric's Task III reward text changed");
        if (!"Talk to Doric in his hut just outside the gates of Taverley.".equals(q.text(7814)))
            throw new IllegalStateException("Doric's Task III start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 22 || bit.endBit != 23)
            throw new IllegalStateException("Varbit 10011 layout changed");
        npc(DORIC, "Doric");
        npc(DORIC_ALT, "Doric");
        npc(BENTNOZE, "General Bentnoze");
        npc(WARTFACE, "General Wartface");
        pinItem(TASK_LIST, "Task list");
        pinItem(LONGSWORD_PLUS, "Mithril longsword + 1");
        pinItem(WARHAMMER_PLUS, "Mithril warhammer + 1");
        pinItem(MITHRIL_BAR, "Mithril bar");
        pinItem(Native950GofannonAmulet.ACTIVE, "Gofannon amulet");
        pinItem(Native950GofannonAmulet.DEAD, "Gofannon amulet");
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

    @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, BENTNOZE, WARTFACE}; }
    @Override public int[] itemIds() { return new int[]{TASK_LIST, LONGSWORD_PLUS, WARHAMMER_PLUS}; }

    static boolean doric(NPC n) {
        return n != null && (n.getId() == DORIC || n.getId() == DORIC_ALT) && n.getPlane() == 0 && n.withinDistance(DORIC_TILE, 8);
    }

    static boolean general(NPC n) {
        return n != null && (n.getId() == BENTNOZE || n.getId() == WARTFACE) && n.getPlane() == 0
                && n.withinDistance(GENERALS_TILE, 10);
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    /** Any anvil: count a mithril longsword/warhammer +1 smithed while the order is open. */
    static void noteSmithed(Player p, WorldObject station, int productId) {
        Native950QDoricsTaskIII q = module();
        if (q == null || p == null || !q.valid(p) || q.stage(p) != ORDERED || station == null) return;
        int bit = productId == LONGSWORD_PLUS ? LONGSWORD : productId == WARHAMMER_PLUS ? WARHAMMER : 0;
        if (bit == 0) return;
        int flags = q.questFlags(p);
        if ((flags & bit) != 0) return;
        int next = flags | bit;
        if (!q.legalRow(ORDERED, next)) return;
        q.set(p, ORDERED, next);
        q.refreshGuide(p);
        if ((next & SMITH_MASK) == SMITH_MASK)
            p.sendMessage("You've made the mithril longsword +1 and mithril warhammer +1 the generals ordered.");
        else if (bit == LONGSWORD)
            p.sendMessage("You've made the mithril longsword +1 the generals ordered.");
        else
            p.sendMessage("You've made the mithril warhammer +1 the generals ordered.");
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        if (doric(n)) {
            if (!taskIIComplete(p)) return false;
            int s = stage(p);
            return s == 0 || s == STARTED || Native950QuestRewards.owed(p, this);
        }
        if (general(n)) {
            int s = stage(p);
            return s == STARTED || s == ORDERED || Native950QuestRewards.owed(p, this);
        }
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (doric(n)) return "Do you have any more Smithing tasks for me?";
        if (general(n)) return "Ask about Doric's Tasks";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (doric(n)) talk.doric(p, n);
        else if (general(n)) talk.generals(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id != TASK_LIST || !"Read".equalsIgnoreCase(option) || !valid(p)) return false;
        return stage(p) == ORDERED;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        talk.readList(p);
    }

    boolean takeOrder(Player p) {
        if (!at(p, STARTED)) return false;
        return advanceTo(p, ORDERED, 0);
    }

    boolean finish(Player p) {
        if (!at(p, ORDERED) || !bothSmithed(p)) return false;
        if (!Native950QuestExchange.ordinaryHeld(p, LONGSWORD_PLUS, 1)
                || !Native950QuestExchange.ordinaryHeld(p, WARHAMMER_PLUS, 1)) return false;
        if (!legalRow(COMPLETE, 0) || !legalRow(COMPLETE, Native950QuestRewards.DELIVERED)) return false;
        List<Item> take = new ArrayList<Item>();
        take.add(new Item(LONGSWORD_PLUS, 1));
        take.add(new Item(WARHAMMER_PLUS, 1));
        if (Native950QuestExchange.owns(p, TASK_LIST)) take.add(new Item(TASK_LIST, 1));
        boolean took = Native950QuestExchange.exchange(p, take.toArray(new Item[0]), new Item[0],
                () -> word(p),
                () -> at(p, ORDERED) && bothSmithed(p)
                        && Native950QuestExchange.ordinaryHeld(p, LONGSWORD_PLUS, 1)
                        && Native950QuestExchange.ordinaryHeld(p, WARHAMMER_PLUS, 1),
                () -> { });
        if (!took) return false;
        Native950QuestRewards.complete(p, this, ORDERED, 0, REWARD, () -> at(p, ORDERED) && bothSmithed(p));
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
        if (s == STARTED)
            return Native950QuestGuide.Target.npc(GENERALS_TILE,
                    "Talk to General Bentnoze or General Wartface in Goblin Village.", BENTNOZE)
                    .area(new WorldTile(2955, 3510, 0), 6, 6);
        if (s == ORDERED) {
            if (!bothSmithed(p))
                return Native950QuestGuide.Target.object(ANVIL_TILE, 78040,
                        "Smith a mithril longsword +1 and a mithril warhammer +1 yourself (any anvil).")
                        .area(new WorldTile(2959, 3437, 0), 5, 5);
            return Native950QuestGuide.Target.npc(GENERALS_TILE,
                    "Deliver both weapons to the goblin generals.", BENTNOZE)
                    .area(new WorldTile(2955, 3510, 0), 6, 6);
        }
        return null;
    }
}
