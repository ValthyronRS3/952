package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

/**
 * QUESTS100 foundation: thin module adapters for the quests that predate the module seam - Cook's Assistant,
 * Druidic Ritual, Sheep Shearer, Witch's Potion, The Restless Ghost, Goblin Diplomacy, Vampyre Slayer and the
 * housing tutorial - plus the dye makers (a quest-era NPC owner that is not a quest).
 *
 * <p>Nothing here changes how those quests behave: their own router lines in {@code Native950Interactions}
 * still claim and dispatch them exactly as before, and their quest logic is untouched. An adapter only
 * <ol>
 *   <li>registers the quest as a {@link Native950QuestModule} (so tooling, the pipeline acceptance and the
 *       development command see every quest the same way), and</li>
 *   <li>tells {@link Native950QuestHooks} what the old quest claims, so a new module can never silently take
 *       over its NPC, object or item: an NPC claimed by both gets the shared Talk-to chooser (this quest's
 *       entry runs the old dialogue), and an object/item/item-on-X claim stays with the old router line.</li>
 * </ol>
 */
final class Native950QuestLegacyModules {
    private Native950QuestLegacyModules() { }

    interface NpcClaim { boolean test(NPC n, int option); }
    interface NpcUse { void run(Player p, NPC n, int option); }
    interface ObjectClaim { boolean test(Player p, WorldObject o, int option); }
    interface ObjectUse { void run(Player p, WorldObject o, int option); }
    interface ItemOnObjectClaim { boolean test(WorldObject o, int itemId); }
    interface ItemOnObjectUse { void run(Player p, WorldObject o, int slot, int itemId); }
    interface ItemOnNpcClaim { boolean test(NPC n, int itemId); }
    interface ItemOnNpcUse { void run(Player p, NPC n, int slot, int itemId); }
    interface ItemClaim { boolean test(int id, String option); }
    interface ItemUse { void run(Player p, int slot, int id); }

    /**
     * One pre-foundation owner. {@link Native950QuestHooks} recognises this class: its claims are consulted
     * for arbitration only; the router's own lines keep dispatching it.
     */
    static final class Adapter implements Native950QuestModule {
        final Native950QuestRegistry.Native950Quest quest;
        final int key;
        final String label;
        NpcClaim npcClaim; NpcUse npcUse;
        ObjectClaim objectClaim; ObjectUse objectUse;
        ItemOnObjectClaim itemOnObjectClaim; ItemOnObjectUse itemOnObjectUse;
        ItemOnNpcClaim itemOnNpcClaim; ItemOnNpcUse itemOnNpcUse;
        ItemClaim itemClaim; ItemUse itemUse;
        Runnable verify;
        int[] completed;
        WorldTile start;
        java.util.function.Predicate<Player> stageComplete;
        java.util.function.Consumer<Player> login;
        int[] npcIds = NONE; // SKILLS15 coordinator: NPC ids this adapter is indexed on as a chooser entry of its own (King Roald's beacon topic)

        Adapter(Native950QuestRegistry.Native950Quest quest, String label) { this.quest = quest; this.key = quest == null ? -1 : quest.key(); this.label = label; }
        Adapter npcs(NpcClaim claim, NpcUse use) { npcClaim = claim; npcUse = use; return this; }
        Adapter objects(ObjectClaim claim, ObjectUse use) { objectClaim = claim; objectUse = use; return this; }
        Adapter itemsOnObjects(ItemOnObjectClaim claim, ItemOnObjectUse use) { itemOnObjectClaim = claim; itemOnObjectUse = use; return this; }
        Adapter itemsOnNpcs(ItemOnNpcClaim claim, ItemOnNpcUse use) { itemOnNpcClaim = claim; itemOnNpcUse = use; return this; }
        Adapter items(ItemClaim claim, ItemUse use) { itemClaim = claim; itemUse = use; return this; }
        Adapter verify(Runnable check) { verify = check; return this; }
        Adapter completed(int stage, int flags) { completed = new int[]{stage, flags}; return this; }
        Adapter start(int x, int y, int plane) { start = new WorldTile(x, y, plane); return this; }
        Adapter onLogin(java.util.function.Consumer<Player> hook) { login = hook; return this; }
        Adapter npcIds(int... ids) { npcIds = ids.clone(); return this; } // SKILLS15 coordinator
        @Override public int[] npcIds() { return npcIds; } // SKILLS15 coordinator: indexed by Native950QuestHooks like a module's NPCs
        @Override public void onLogin(Player p) { if (login != null) login.accept(p); }
        /** Legacy helpers register {@link #onLogin} as {@code refreshGuide}; reuse that for {@code ::nextstep}. */
        @Override public void refreshHelper(Player p) { if (login != null) login.accept(p); }

        /** The chooser label: the quest's cache name, or the owner's own label for a non-quest owner. */
        String label() { return label; }

        @Override public int key() { return key; }
        @Override public int status(Player p) { return quest == null ? 0 : quest.status(p); }
        @Override public boolean start(Player p) { return quest != null && quest.start(p); }
        @Override public List<String> journal(Player p) { return quest.journal(p); }
        @Override public String rewards(Player p) { return quest.rewards(p); }
        @Override public void publish(Player p) { if (quest != null) quest.publish(p); }
        @Override public void verifyCacheBindings() { if (verify != null) verify.run(); }
        @Override public boolean handlesNpc(Player p, NPC n, int option) { return npcClaim != null && npcClaim.test(n, option); }
        @Override public String topic(Player p, NPC n) { return label; }
        @Override public void interactNpc(Player p, NPC n, int option) { if (npcUse != null && npcClaim.test(n, option)) npcUse.run(p, n, option); }
        @Override public boolean acceptsObject(Player p, WorldObject o, int option) { return objectClaim != null && objectClaim.test(p, o, option); }
        @Override public void useObject(Player p, WorldObject o, int option) { if (objectUse != null && objectClaim.test(p, o, option)) objectUse.run(p, o, option); }
        @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return itemOnObjectClaim != null && itemOnObjectClaim.test(o, itemId); }
        @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { if (itemOnObjectUse != null) itemOnObjectUse.run(p, o, slot, itemId); }
        @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return itemOnNpcClaim != null && itemOnNpcClaim.test(n, itemId); }
        @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { if (itemOnNpcUse != null) itemOnNpcUse.run(p, n, slot, itemId); }
        @Override public boolean handlesItem(Player p, int id, String option) { return itemClaim != null && itemClaim.test(id, option); }
        @Override public void useInventory(Player p, int slot, int id, String option) { if (itemUse != null && itemClaim.test(id, option)) itemUse.run(p, slot, id); }
        @Override public int[] completedState() { return completed == null ? null : completed.clone(); }
        @Override public boolean devComplete(Player p) {
            if (stageComplete != null) return stageComplete.test(p);
            return Native950QuestModule.super.devComplete(p);
        }
        @Override public WorldTile devTile() { return start == null ? null : new WorldTile(start); }
        @Override public String toString() { return "legacy " + label + (key < 0 ? "" : " (quest " + key + ")"); }
    }

    static Adapter cooksAssistant() {
        return new Adapter(Native950CooksAssistant.registryEntry(), "Cook's Assistant")
                .npcs(Native950CooksAssistant::handlesNpc, Native950CooksAssistant::interact)
                .onLogin(Native950CooksAssistant::refreshGuide)
                .verify(Native950CooksAssistant::verifyCacheBindings).completed(Native950CooksAssistant.COMPLETE, 0).start(3208, 3215, 0);
    }

    static Adapter druidicRitual() {
        return new Adapter(Native950DruidicRitual.registryEntry(), "Druidic Ritual")
                .npcs(Native950DruidicRitual::handlesNpc, Native950DruidicRitual::interactNpc)
                .objects(Native950DruidicRitual::accepts, Native950DruidicRitual::useObject)
                .itemsOnObjects(Native950DruidicRitual::acceptsItem, Native950DruidicRitual::useItem)
                .items(Native950DruidicRitual::handlesItem, Native950DruidicRitual::openScales)
                .onLogin(Native950DruidicRitual::refreshGuide)
                .verify(Native950DruidicRitual::verifyCacheBindings).completed(Native950DruidicRitual.COMPLETE, 0).start(2925, 3484, 0);
    }

    static Adapter sheepShearer() {
        return new Adapter(Native950SheepShearer.registryEntry(), "Sheep Shearer")
                .npcs(Native950SheepShearer::handlesNpc, Native950SheepShearer::interactNpc)
                .onLogin(Native950SheepShearer::refreshGuide)
                .verify(Native950SheepShearer::verifyCacheBindings).completed(Native950SheepShearer.COMPLETE, 0).start(3206, 3289, 0);
    }

    static Adapter witchsPotion() {
        return new Adapter(Native950WitchsPotion.registryEntry(), "Witch's Potion")
                .npcs(Native950WitchsPotion::handlesNpc, Native950WitchsPotion::interactNpc)
                .objects(Native950WitchsPotion::accepts, Native950WitchsPotion::useObject)
                .itemsOnObjects(Native950WitchsPotion::acceptsItem, Native950WitchsPotion::useItem)
                .onLogin(Native950WitchsPotion::refreshGuide)
                .verify(Native950WitchsPotion::verifyCacheBindings).completed(Native950WitchsPotion.COMPLETE, 0).start(2968, 3205, 0);
    }

    static Adapter restlessGhost() {
        return new Adapter(Native950RestlessGhost.registryEntry(), "The Restless Ghost")
                .npcs(Native950RestlessGhost::handlesNpc, Native950RestlessGhost::interactNpc)
                .objects(Native950RestlessGhost::accepts, Native950RestlessGhost::useObject)
                .itemsOnObjects(Native950RestlessGhost::acceptsItem, Native950RestlessGhost::useItem)
                .items(Native950RestlessGhost::handlesItem, Native950RestlessGhost::useInventory)
                .onLogin(Native950RestlessGhost::refreshGuide)
                .verify(Native950RestlessGhost::verifyCacheBindings).completed(Native950RestlessGhost.COMPLETE, 1).start(3246, 3206, 0);
    }

    static Adapter goblinDiplomacy() {
        return new Adapter(Native950GoblinDiplomacy.registryEntry(), "Goblin Diplomacy")
                .npcs(Native950GoblinDiplomacy::handlesNpc, Native950GoblinDiplomacy::interactNpc)
                .objects(Native950GoblinDiplomacy::accepts, Native950GoblinDiplomacy::useObject)
                .itemsOnNpcs(Native950GoblinDiplomacy::acceptsItem, Native950GoblinDiplomacy::useItem)
                .items(Native950GoblinDiplomacy::handlesItem, Native950GoblinDiplomacy::useInventory)
                .onLogin(Native950GoblinDiplomacy::refreshGuide)
                .verify(Native950GoblinDiplomacy::verifyCacheBindings).completed(Native950GoblinDiplomacy.COMPLETE, 8).start(2957, 3512, 0);
    }

    static Adapter vampyreSlayer() {
        return new Adapter(Native950VampyreSlayer.registryEntry(), "Vampyre Slayer")
                .npcs(Native950VampyreSlayer::handlesNpc, Native950VampyreSlayer::interactNpc)
                .objects(Native950VampyreSlayer::accepts, Native950VampyreSlayer::useObject)
                .items(Native950VampyreSlayer::handlesItem, Native950VampyreSlayer::useInventory)
                .onLogin(Native950VampyreSlayer::refreshGuide)
                .verify(Native950VampyreSlayer::verifyCacheBindings).completed(Native950VampyreSlayer.COMPLETE, Native950VampyreSlayer.REWARDED).start(3098, 3267, 0);
    }

    /** The housing tutorial keeps its state in the housing feature tag (33), so it stages completion there. */
    static Adapter housingTutorial() {
        Adapter adapter = new Adapter(Native950HousingTutorial.registryEntry(), "There's No Place Like Home...")
                .npcs(Native950HousingTutorial::handlesNpc, Native950HousingTutorial::interact)
                .items(Native950HousingTutorial::handlesItem, Native950HousingTutorial::item)
                .onLogin(Native950HousingTutorial::refreshGuide)
                .start(2953, 3228, 0);
        adapter.stageComplete = p -> {
            Native950HousingState.get(p).withTutorial(Native950HousingTutorial.COMPLETE).commit(p);
            Native950HousingTutorial.publish(p);
            return adapter.status(p) == 2;
        };
        return adapter;
    }

    /** Not a quest: the dye makers' Talk-to. Never registered; {@link Native950QuestHooks} consults it for arbitration only. */
    static Adapter dyeMakers() {
        return new Adapter(null, Native950QuestHooks.ORDINARY_TOPIC).npcs(Native950DyeMakers::handlesNpc, Native950DyeMakers::interactNpc);
    }
}
