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
 * Chef's Assistant (catalogue key 246, definition 401, varbit 43337: started 5, completed 60).
 * RS3 wiki Quick guide + article, read 31 Oct 2026. Free to play, 1 quest point.
 * Requires Cook's Assistant + 32 Cooking (cache prereq def 257 = Cook's Assistant).
 *
 * <p><b>Stages</b> of varbit 43337 (11 bits):
 * <pre>
 *  5 STARTED   accepted; seek Phil &amp; Delphie for cream cheese
 * 10 MET       told to repair their dairy churn
 * 20 FIXED     churn repaired (multiloc 2094 draws dairy churn 2096); churn milk
 * 21 CHEESE    cream cheese in hand / returning to Head Chef
 * 25 PARTIAL   cheese handed in - biscuits/cheesecake recipes unlock
 * 30 MIX       told to Mix the cake tin into a cheesecake
 * 40 DELIVER   delivering cheesecake to the three society cooks
 * 60 COMPLETE
 * </pre>
 * Object 2094 is the map multiloc (varbit 43337): values 0-15 draw broken 2095, 20+ draw dairy 2096.
 * Delivery flags (any order): {@link #D_RAMSEY}, {@link #D_LUMBY}, {@link #D_JOLLY}.
 *
 * <p>While the quest is in progress, {@link #refreshGuide} keeps a yellow HINT_ARROW locked onto
 * the objective NPC (or the dairy churn tile). The arrow re-aims onto the live entity when in
 * range - retail-style quest guidance on this client.
 */
final class Native950QChefsAssistant extends Native950QuestBase {
    static final int KEY = 246, DEFINITION = 401, QUEST_VARBIT = 43337, BASE_VARP = 8355;
    static final int STARTED = 5, MET = 10, FIXED = 20, CHEESE = 21, PARTIAL = 25, MIX = 30, DELIVER = 40, COMPLETE = 60;
    /** Legacy FIXED value before the multiloc transform table was wired (15 still drew broken 2095). */
    static final int LEGACY_FIXED = 15;
    static final int[] STAGES = {STARTED, MET, FIXED, CHEESE, PARTIAL, MIX, DELIVER, COMPLETE};

    static final int D_RAMSEY = 1, D_LUMBY = 2, D_JOLLY = 4, D_ALL = D_RAMSEY | D_LUMBY | D_JOLLY;
    static final int POST_VAR = 1 << 3; // cooked all flavours post-quest lamp claimed

    static final int HEAD_CHEF = 847, PHIL = 8949, DELPHIE = 8948, ROMILY = 3205;
    static final int RAMSEY = 14881, LUMBRIDGE_COOK = 278, JOLLY_COOK = 5911;

    /** Map multiloc; client clicks this id. Drawn forms: {@link #BROKEN_CHURN} / {@link #DAIRY_CHURN}. */
    static final int CHURN_MULTI = 2094;
    static final int BROKEN_CHURN = 2095, DAIRY_CHURN = 2096;
    static final int INGREDIENTS = 47381, DELIVERY_LIST = 47382;
    static final int BISCUIT_DOUGH = 47383, BISCUITS = 47385, CHEESECAKE = 47387, CREAM_CHEESE = 47425;
    static final int LAMP = 47423, POST_LAMP = 47424, CAKE_TIN = 1887;
    static final int LOGS = 1511, STEEL_BAR = 2353, MILK = 1927, FLOUR = 1933, BUTTER = 6697, CREAM = 2130;

    /** Head chef - Cooking Guild (varrock-npcs-950.tsv). */
    static final WorldTile GUILD = new WorldTile(3143, 3444, 0);
    /** Phil - Falador house south of Party Room (falador-npcs-950.tsv). */
    static final WorldTile PHIL_TILE = new WorldTile(3038, 3366, 0);
    /** Delphie - same room (falador-npcs-950.tsv). */
    static final WorldTile DELPHIE_TILE = new WorldTile(3040, 3366, 0);
    /** Broken / repaired dairy churn - wiki Object map x=3038 y=3367. */
    static final WorldTile CHURN_TILE = new WorldTile(3038, 3367, 0);
    /** Mess Sergeant Ramsey - Taverley (taverley-npcs-950.tsv). */
    static final WorldTile RAMSEY_TILE = new WorldTile(2896, 3442, 0);
    static final WorldTile LUMBY_COOK_TILE = new WorldTile(3208, 3215, 0);
    /** Jolly Boar Inn cook (world-6-6-npcs-950.tsv). */
    static final WorldTile JOLLY_TILE = new WorldTile(3285, 3489, 0);
    static final WorldTile GUILD_RANGE = new WorldTile(3146, 3443, 1); // upstairs ranges / cake tin

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(
            new Item(LAMP, 1), new Item(CHEESECAKE, 3));

    final Native950QChefsAssistantTalk talk = new Native950QChefsAssistantTalk(this);

    Native950QChefsAssistant() { super(KEY, DEFINITION, "Chef's Assistant"); }

    static Native950QChefsAssistant module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QChefsAssistant ? (Native950QChefsAssistant) m : null;
    }

    boolean flag(Player p, int mask) { return valid(p) && (questFlags(p) & mask) == mask; }
    boolean setFlags(Player p, int next) {
        if (!valid(p) || !legalRow(stage(p), next)) return false;
        set(p, stage(p), next);
        refreshGuide(p);
        return true;
    }
    void addFlag(Player p, int bit) {
        if (!valid(p) || (questFlags(p) & bit) != 0) return;
        setFlags(p, questFlags(p) | bit);
    }
    boolean advanceTo(Player p, int next) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, questFlags(p))) return false;
        set(p, next, questFlags(p));
        refreshGuide(p);
        return true;
    }
    void give(Player p, int id, String msg) {
        if (!Native950QuestExchange.owns(p, id)) {
            if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You need inventory space."); return; }
            p.getInventory().addItem(new Item(id, 1));
        }
        if (msg != null) p.sendMessage(msg);
    }

    /** Biscuits / cheesecake / cream-cheese churn after cream cheese is handed to the Head Chef. */
    boolean partialUnlock(Player p) {
        return p != null && valid(p) && stage(p) >= PARTIAL;
    }

    /** Cream cheese churn after the broken churn is repaired. */
    boolean canChurnCreamCheese(Player p) {
        if (p == null || !valid(p) || stage(p) >= COMPLETE) return false;
        migrateChurnStage(p);
        return stage(p) >= FIXED || stage(p) == LEGACY_FIXED;
    }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (stage == LEGACY_FIXED) return (flags & ~(D_ALL | POST_VAR | Native950QuestRewards.DELIVERED)) == 0;
        if (stage != STARTED && stage != MET && stage != FIXED && stage != CHEESE && stage != PARTIAL
                && stage != MIX && stage != DELIVER && stage != COMPLETE) return false;
        int allow = D_ALL | POST_VAR | Native950QuestRewards.DELIVERED;
        return (flags & ~allow) == 0;
    }

    /** Migrate pre-multiloc FIXED=15 up to 20 so the map draws the working dairy churn. */
    void migrateChurnStage(Player p) {
        if (p != null && valid(p) && stage(p) == LEGACY_FIXED) set(p, FIXED, questFlags(p));
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        boolean hasCheese = Native950QuestExchange.owns(p, CREAM_CHEESE);
        boolean hasCake = Native950QuestExchange.owns(p, CHEESECAKE)
                || Native950QuestExchange.owns(p, 47389) || Native950QuestExchange.owns(p, 47391);
        boolean met = stage >= MET;
        boolean fixed = stage >= FIXED || stage == LEGACY_FIXED;
        boolean cheeseDone = stage >= CHEESE || (fixed && hasCheese);
        boolean partial = stage >= PARTIAL;
        boolean mixDone = stage >= MIX || (partial && hasCake);
        boolean deliver = stage >= DELIVER;
        List<String> lines = new ArrayList<String>();
        lines.add(strike(met, "Talk to Phil and Delphie in Falador about cream cheese."));
        lines.add(strike(fixed, "Repair their broken dairy churn (logs + steel bar)."));
        lines.add(strike(cheeseDone, "Churn a bucket of milk into cream cheese."));
        lines.add(strike(partial, "Take the cream cheese to the Head Chef."));
        if (!partial) {
            if (!met) lines.add("Speak to them south of the Falador Party Room.");
            else if (!fixed) lines.add("The churn is in their house, by the range.");
            else if (!cheeseDone) lines.add("Use milk on the repaired dairy churn.");
            else lines.add("Return to the Cooking Guild Head Chef.");
            return lines;
        }
        lines.add(strike(mixDone, "Make biscuits and gather cream, cream cheese, and a cake tin."));
        lines.add(strike(deliver, "Mix a cheesecake, then talk to the Head Chef."));
        if (!mixDone) {
            lines.add("Biscuits: flour + butter -> dough, cook on a range.");
            lines.add("Then talk to the Head Chef with the ingredients.");
            return lines;
        }
        if (!deliver) {
            if (!hasCake) lines.add("Mix the cake tin (biscuits + cream cheese + cream).");
            else lines.add("Talk to the Head Chef with your cheesecake.");
            return lines;
        }
        lines.add(strike((flags & D_RAMSEY) != 0, "Deliver cheesecake to Mess Sergeant Ramsey (Taverley)."));
        lines.add(strike((flags & D_LUMBY) != 0, "Deliver cheesecake to the Lumbridge cook."));
        lines.add(strike((flags & D_JOLLY) != 0, "Deliver cheesecake to the Jolly Boar Inn cook."));
        if ((flags & D_ALL) == D_ALL) lines.add("Return to the Head Chef for your reward.");
        else lines.add("Deliver the remaining cheesecakes, then return to the Head Chef.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }
    @Override protected String owedLine(Player p) { return "Make room, then collect your lamp and cheesecakes from the Head Chef."; }
    @Override public int[] completedState() { return new int[]{COMPLETE, Native950QuestRewards.DELIVERED}; }
    @Override public WorldTile devTile() { return new WorldTile(GUILD); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Chef's Assistant state var changed");
        if (q.members || q.points != 1 || q.pointRequirement != 0)
            throw new IllegalStateException("Chef's Assistant points/members changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.COOKING || q.skills.get(0)[1] != 32)
            throw new IllegalStateException("Chef's Assistant Cooking requirement changed");
        if (q.prerequisites.size() != 1 || Native950QuestCatalog.byDefinition(q.prerequisites.get(0)).key != 1)
            throw new IllegalStateException("Chef's Assistant prerequisite is not Cook's Assistant");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 10)
            throw new IllegalStateException("Varbit 43337 layout changed");
        npc(HEAD_CHEF, "Head chef", "Talk to");
        npc(PHIL, "Phil", "Talk to");
        npc(DELPHIE, "Delphie", "Talk to");
        npc(RAMSEY, "Mess Sergeant Ramsey", "Talk to");
        npc(LUMBRIDGE_COOK, "Cook", "Talk to");
        npc(JOLLY_COOK, "Cook", "Talk to");
        pinItem(CREAM_CHEESE, "Cream cheese");
        pinItem(CHEESECAKE, "Cheesecake");
        pinItem(BISCUITS, "Biscuits");
        pinItem(LAMP, "Cooking XP lamp");
        if (ItemDefinitions.getItemDefinitions(LAMP).getCSOpcode(58) != 15000)
            throw new IllegalStateException("Cooking XP lamp XP param changed");
        pinObject(BROKEN_CHURN, "Broken dairy churn", "Repair");
        pinObject(DAIRY_CHURN, "Dairy churn", "Churn");
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(CHURN_MULTI);
        if (multi == null || multi.transforms == null || multi.configFileId != QUEST_VARBIT)
            throw new IllegalStateException("Dairy churn multiloc 2094 / varbit 43337 changed");
        if (multi.transforms.length <= FIXED || multi.transforms[MET] != BROKEN_CHURN || multi.transforms[FIXED] != DAIRY_CHURN)
            throw new IllegalStateException("Dairy churn transform table drifted");
    }
    private static void npc(int id, String name, String opt) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing " + opt);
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

    @Override public int[] npcIds() {
        return new int[]{HEAD_CHEF, PHIL, DELPHIE, ROMILY, RAMSEY, LUMBRIDGE_COOK, JOLLY_COOK};
    }
    @Override public int[] objectIds() { return new int[]{CHURN_MULTI, BROKEN_CHURN, DAIRY_CHURN}; }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null) return false;
        int id = o.getId();
        if (id == CHURN_MULTI || id == BROKEN_CHURN || id == DAIRY_CHURN)
            return clickedId == CHURN_MULTI || clickedId == BROKEN_CHURN || clickedId == DAIRY_CHURN;
        return false;
    }
    @Override public int[] itemIds() {
        return new int[]{INGREDIENTS, DELIVERY_LIST, BISCUIT_DOUGH, BISCUITS, CHEESECAKE, CREAM_CHEESE,
                LAMP, POST_LAMP, CAKE_TIN, LOGS, STEEL_BAR, MILK, FLOUR, BUTTER, CREAM};
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || n == null || option != 1) return false;
        int id = n.getId();
        if (id == HEAD_CHEF || id == PHIL || id == DELPHIE) return true;
        if (id == RAMSEY || id == LUMBRIDGE_COOK || id == JOLLY_COOK) return stage(p) >= DELIVER || stage(p) >= COMPLETE;
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id == HEAD_CHEF) talk.headChef(p, n);
        else if (id == PHIL || id == DELPHIE) talk.philDelphie(p, n);
        else if (id == RAMSEY || id == LUMBRIDGE_COOK || id == JOLLY_COOK) talk.delivery(p, n);
    }

    boolean churnObject(WorldObject o) {
        if (o == null) return false;
        int id = o.getId();
        return id == CHURN_MULTI || id == BROKEN_CHURN || id == DAIRY_CHURN;
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option != 1 || !churnObject(o)) return false;
        migrateChurnStage(p);
        int s = stage(p);
        return s == MET || s == FIXED || s == LEGACY_FIXED;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!churnObject(o)) return;
        migrateChurnStage(p);
        int s = stage(p);
        if (s == MET) {
            if (!Native950QuestExchange.owns(p, LOGS) || !Native950QuestExchange.owns(p, STEEL_BAR)) {
                p.sendMessage("You need logs and a steel bar to repair the churn.");
                return;
            }
            if (!Native950QuestExchange.exchange(p, new Item[]{new Item(LOGS, 1), new Item(STEEL_BAR, 1)}, new Item[0],
                    () -> word(p), () -> at(p, MET), () -> set(p, FIXED, questFlags(p)))) return;
            // Varbit 43337 -> 20 redraws multiloc 2094 as dairy churn 2096; no spawn overlay.
            refreshGuide(p);
            p.sendMessage("You repair the dairy churn with the logs and steel bar.");
            return;
        }
        if (s == FIXED || s == LEGACY_FIXED) {
            churnCreamCheese(p, o);
            return;
        }
        p.sendMessage("The churn is already repaired.");
    }

    /** Multiloc 2094 has no "Churn" label - run the cream-cheese recipe against the map object. */
    void churnCreamCheese(Player p, WorldObject o) {
        noteCreamCheese(p); // already holding some from an earlier churn
        if (stage(p) >= CHEESE) {
            p.sendMessage("You've got cream cheese - take it to the Head Chef.");
            return;
        }
        if (!Native950QuestExchange.owns(p, MILK)) {
            p.sendMessage("Churn a bucket of milk into cream cheese.");
            return;
        }
        String gate = Native950CookingSkills15.creamCheeseChurnRefusal(p);
        if (gate != null) { p.sendMessage(gate); return; }
        Native950CookingTable.Churn row = Native950CookingTable.churnFor(CREAM_CHEESE);
        if (row == null) { p.sendMessage("You can't churn that here."); return; }
        final WorldObject station = o;
        p.getActionManager().setAction(new Native950ProductionAction(Native950Churning.recipe(row), 1) {
            @Override protected boolean environment(Player pl) {
                return Native950Production.Recipe.ready(pl) && Native950QuestReach.beside(pl, station);
            }
            @Override protected boolean complete(Player pl) {
                if (!super.complete(pl)) return false;
                noteCreamCheese(pl);
                return true;
            }
        });
    }

    /** FIXED -> CHEESE once cream cheese is in the backpack; refreshes the helper arrow. */
    void noteCreamCheese(Player p) {
        if (p == null || !valid(p)) return;
        migrateChurnStage(p);
        if (stage(p) != FIXED && stage(p) != LEGACY_FIXED) return;
        if (!Native950QuestExchange.owns(p, CREAM_CHEESE)) return;
        if (!advanceTo(p, CHEESE)) refreshGuide(p);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (!valid(p) || o == null || !churnObject(o)) return false;
        migrateChurnStage(p);
        if ((itemId == LOGS || itemId == STEEL_BAR) && stage(p) == MET) return true;
        return itemId == MILK && (stage(p) == FIXED || stage(p) == LEGACY_FIXED);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (itemId == MILK) { migrateChurnStage(p); churnCreamCheese(p, o); return; }
        useObject(p, o, 1);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p)) return false;
        if ((id == INGREDIENTS || id == DELIVERY_LIST) && "Read".equalsIgnoreCase(option)) return stage(p) >= STARTED;
        if (id == LAMP && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == POST_LAMP && "Rub".equalsIgnoreCase(option)) return stage(p) >= COMPLETE;
        if (id == CAKE_TIN && "Mix".equalsIgnoreCase(option)) return stage(p) == MIX || stage(p) >= PARTIAL;
        return false;
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == INGREDIENTS) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> Native950QuestScript.steps(
                            Native950QuestScript.box("Cheesecake ingredients: cream cheese, pot of cream, biscuits, cake tin."),
                            Native950QuestScript.END), () -> true));
            return;
        }
        if (id == DELIVERY_LIST) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> Native950QuestScript.steps(
                            Native950QuestScript.box("Deliver cheesecake to: Mess Sergeant Ramsey (Taverley), Lumbridge cook, Jolly Boar Inn cook."),
                            Native950QuestScript.END), () -> true));
            return;
        }
        if (id == LAMP || id == POST_LAMP) {
            rubCookingLamp(p, slot, id);
            return;
        }
        if (id == CAKE_TIN && "Mix".equalsIgnoreCase(option)) mixCheesecake(p);
    }

    void mixCheesecake(Player p) {
        if (stage(p) < PARTIAL) { p.sendMessage("You don't know how to make cheesecake yet."); return; }
        if (!Native950QuestExchange.owns(p, BISCUITS) || !Native950QuestExchange.owns(p, CREAM_CHEESE)
                || !Native950QuestExchange.owns(p, CREAM) || !Native950QuestExchange.owns(p, CAKE_TIN)) {
            p.sendMessage("You need biscuits, cream cheese, a pot of cream, and a cake tin.");
            return;
        }
        if (!Native950QuestExchange.exchange(p,
                new Item[]{new Item(BISCUITS, 1), new Item(CREAM_CHEESE, 1), new Item(CREAM, 1)},
                new Item[]{new Item(CHEESECAKE, 1)},
                () -> word(p),
                () -> Native950QuestExchange.owns(p, CAKE_TIN),
                () -> {
                    if (!p.isXpLocked()) p.getSkills().addNative950RewardXp(Skills.COOKING, 170);
                    if (at(p, MIX)) set(p, DELIVER, questFlags(p));
                })) return;
        give(p, DELIVERY_LIST, null);
        refreshGuide(p);
        p.sendMessage("You carefully mix a cheesecake.");
    }

    private void rubCookingLamp(Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        double xp = id == POST_LAMP ? 8000 : 1500;
        boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> word(p),
                () -> !p.isXpLocked(),
                () -> p.getSkills().addNative950RewardXp(Skills.COOKING, xp));
        if (done) p.sendMessage("The lamp grants you " + (long) xp + " Cooking XP.");
    }

    void noteDelivery(Player p, int bit) {
        addFlag(p, bit);
        if (flag(p, D_ALL) && stage(p) == DELIVER) refreshGuide(p);
    }

    @Override public void onLogin(Player p) {
        if (!valid(p) || stage(p) <= 0 || stage(p) >= COMPLETE) return;
        migrateChurnStage(p);
        noteCreamCheese(p);
        refreshGuide(p);
    }

    /** Quest-helper arrow to the current objective NPC / churn. */
    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == STARTED)
            return Native950QuestGuide.Target.npc(PHIL_TILE,
                    "Talk to Phil or Delphie in the house south of Falador Party Room.",
                    PHIL, DELPHIE);
        if (s == MET)
            return Native950QuestGuide.Target.object(CHURN_TILE, CHURN_MULTI,
                    "Repair the broken dairy churn (needs logs + steel bar).");
        if (s == FIXED || s == LEGACY_FIXED) {
            if (Native950QuestExchange.owns(p, CREAM_CHEESE))
                return Native950QuestGuide.Target.npc(GUILD,
                        "Take the cream cheese to the Head Chef in the Cooking Guild.", HEAD_CHEF);
            return Native950QuestGuide.Target.object(CHURN_TILE, CHURN_MULTI,
                    "Use a bucket of milk on the dairy churn -> cream cheese.");
        }
        if (s == CHEESE || s == PARTIAL)
            return Native950QuestGuide.Target.npc(GUILD,
                    "Talk to the Head Chef in the Cooking Guild.", HEAD_CHEF);
        if (s == MIX) {
            if (Native950QuestExchange.owns(p, CHEESECAKE)
                    || Native950QuestExchange.owns(p, 47389)
                    || Native950QuestExchange.owns(p, 47391))
                return Native950QuestGuide.Target.npc(GUILD,
                        "Talk to the Head Chef with your cheesecake.", HEAD_CHEF);
            return Native950QuestGuide.Target.npc(GUILD,
                    "Mix cake tin (biscuits + cream cheese + pot of cream), then talk to the Head Chef.",
                    HEAD_CHEF);
        }
        if (s == DELIVER) {
            int f = questFlags(p);
            if ((f & D_ALL) == D_ALL)
                return Native950QuestGuide.Target.npc(GUILD,
                        "Return to the Head Chef for your reward.", HEAD_CHEF);
            if ((f & D_RAMSEY) == 0)
                return Native950QuestGuide.Target.npc(RAMSEY_TILE,
                        "Deliver cheesecake to Mess Sergeant Ramsey in Taverley.", RAMSEY);
            if ((f & D_LUMBY) == 0)
                return Native950QuestGuide.Target.npc(LUMBY_COOK_TILE,
                        "Deliver cheesecake to the Lumbridge cook.", LUMBRIDGE_COOK);
            return Native950QuestGuide.Target.npc(JOLLY_TILE,
                    "Deliver cheesecake to the cook at the Jolly Boar Inn.", JOLLY_COOK);
        }
        return null;
    }

}
