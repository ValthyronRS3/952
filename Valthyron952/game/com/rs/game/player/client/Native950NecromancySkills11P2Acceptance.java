package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 necromancy acceptance (29 Sep 2026), on the read-only 950 cache with game ticks driven through the action
 * manager and the Necromancy per-player tick, exactly as the world loop drives them:
 * the Necromancy cape sellers (The Spirit of Accomplishment / Mastery, per-viewer drawing at 99 / 120, the wiki prices incl.
 * the ring of charos (a) discount, trimmed cape), the cape's alteration glyph perk (same effect as the glyph, base level only,
 * locked during a ritual), the master cape's 10% Bone Shield rune save, the crafted-once rule for augmented copies, bank
 * presets and equip-from-bank, Lupe's weekly free supplies, and the Raising Rituals items (token of the lost, imp soul in a
 * box, unfinished business). Fails on master f15ca7d (none of these classes or hooks exist there).
 */
public final class Native950NecromancySkills11P2Acceptance {
    static int checks;
    static void check(boolean result, String message) { checks++; if (!result) throw new AssertionError(message); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS necromancy skills11p2: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: the spirits' Trade and the glyph choosers are chat menus; Underworld Grimoire \"unlocked\""
                + " = owned; see status/necromancy-report.md.");
        System.exit(0);
    }

    static Player player;
    static EmbeddedChannel channel;
    static Native950Containers containers;

    static void run() throws Exception {
        Native950Necromancy.verifyCacheBindings();
        channel = new EmbeddedChannel();
        player = Player.createNative950("necro-s11p2", new WorldTile(1038, 1771, 1), channel);
        player.setActive(true);
        World.addNative950Player(player, 1);
        World.updateEntityRegion(player);
        player.loadMapRegions();
        player.resetMasks();
        Native950World.installVarpSink(player);
        containers = new Native950Containers(player,
                new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
        Native950Skilling.attach(player, containers);
        Native950NecromancyDisturbances.seed(950L);
        try {
            identities();
            spirits();
            capePerk();
            masterPerk();
            crafted();
            lupe();
            token();
            pumpkin();
            maskMoth();
            imp();
            business();
            boostedGlyph();
            grimoire();
            ungael();
            kili();
            check(World.getNPCs().isEmpty() && Native950World.getInstance().nativeNpcs().isEmpty(),
                    "Probe leaked an NPC registry entry");
        } finally {
            Native950NecromancyCape.rolls = com.rs.utils.Utils::random;
            Native950NecromancyRitualExtras.rolls = com.rs.utils.Utils::random;
            Native950Dnd.clock = System::currentTimeMillis;
            Native950Necromancy.onLogout(player);
            Native950Necromancy.clearPopulation();
            Native950Skilling.detach(player);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ helpers

    static void level(int skill, int level) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        player.getSkills().setLevelWithoutRefresh(skill, level);
    }
    static void resetSkills() { for (int s = 0; s < Skills.SKILL_NAME.length; s++) level(s, 1); level(Skills.HITPOINTS, 10); }
    static void clearInventory() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
    static void clearEquipment() { for (int slot = 0; slot < Native950Containers.EQUIPMENT_SIZE; slot++) player.getEquipment().getItems().set(slot, null); }
    static void give(int id, int amount) { check(Native950Skilling.giveItem(player, id, amount), "Could not supply " + id); }
    static int held(int id) { return player.getInventory().items.getNumberOf(id); }
    static double xp() { return player.getSkills().getXp(Skills.NECROMANCY); }
    static void wear(int slot, int id) { player.getEquipment().getItems().set(slot, new Item(id, 1)); }
    static String name(int id) { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d == null ? null : d.getName(); }
    static int component(String name) {
        Native950NecromancyAssets.Component c = Native950NecromancyAssets.component(name);
        check(c != null, "No component " + name);
        return Native950NecromancyAssets.components().indexOf(c);
    }
    static void site(int lights, String... glyphs) {
        int[] s = Native950Rituals.emptySnapshot();
        s[0] = Native950Rituals.souls(player);
        for (int i = 0; i < glyphs.length; i++) {
            int index = component(glyphs[i]);
            s[5 + i] = index;
            s[5 + 11 + i] = Native950NecromancyAssets.components().get(index).durability;
        }
        int candle = component("Greater ritual candle");
        for (int i = 0; i < lights; i++) { s[27 + i] = candle; s[37 + i] = 18; }
        Native950Rituals.restore(player, s);
    }
    static Native950Rituals.Ritual row(String name, int focus) {
        for (Native950Rituals.Ritual r : Native950Rituals.rituals()) if (r.name.equals(name) && r.focusItem == focus) return r;
        throw new AssertionError("No ritual row " + name + " / " + focus);
    }
    static WorldObject platform() { return new WorldObject(Native950Necromancy.PLATFORM_START, 10, 0, 1038, 1770, 1); }
    static void resetChest() { Native950FeatureState.put(player, Native950NecromancyStorage.TAG_CONTAINERS, null); }
    static void resetProgress() { Native950FeatureState.put(player, Native950NecromancyStorage.TAG_PROGRESS, null); }
    /** Lesser necroplasm (wiki: 200 weak necroplasm -> 100 lesser necroplasm + 3 ectoplasm, 200 xp, 66 ticks). */
    static Native950Rituals.Ritual startNecroplasm() {
        Native950Rituals.Ritual r = row("Lesser necroplasm", 55598);
        site(4, "Elemental I", "Reagent I", "Reagent I");
        give(55598, 200);
        check(Native950Rituals.placeFocus(player, r), "Lesser necroplasm focus refused");
        check(Native950Rituals.platform(player, platform(), 1), "Lesser necroplasm ritual refused");
        return r;
    }
    static void finishRitual() {
        for (int t = 0; t < 400 && Native950Rituals.channelling(player); t++) {
            player.getActionManager().process();
            Native950NecromancyDisturbances.clear(player);
        }
        check(!Native950Rituals.channelling(player), "The ritual did not complete");
        Native950NecromancyMoth.onLogout(player);
    }
    static int durabilityOf(int slot) { return Native950Rituals.snapshot(player)[5 + 11 + slot]; }

    // ------------------------------------------------------------------ ids

    static void identities() {
        int[][] items = {{55203, 0}, {55204, 0}, {55205, 0}, {55206, 0}, {55208, 0}};
        for (int[] it : items) check(Native950NecromancyCape.verified(it[0]), "Necromancy cape identity " + it[0] + " (" + name(it[0]) + ")");
        check("Necromancy hood".equals(name(55207)), "Necromancy hood id");
        check("Ring of charos (a)".equals(name(6465)) && "Ring of charos (a)(i)".equals(name(15016)), "Ring of charos (a) ids");
        check("Token of the lost".equals(name(57059)) && "Imp soul in a box".equals(name(57064)) && "Unfinished business (sealed)".equals(name(57065))
                && "Unfinished business".equals(name(57066)) && "Finished business".equals(name(57067)), "Raising Rituals item ids");
        check("Augmented Death guard".equals(name(55528)) && "Augmented Death guard (uncharged)".equals(name(55530)), "Augmented death guard ids");
        check("The Spirit of Accomplishment".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(30310).name)
                && "The Spirit of Mastery".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(30312).name), "Spirit NPC ids");
        check(Native950NecromancyAssets.npc(30310) && Native950NecromancyAssets.npc(30312), "Spirit NPC records unpinned");
        // The cache's own per-player varbit wrappers: 30309 -> 30310 (varbit 53606), 30311 -> 30312 (varbit 53607).
        com.rs.cache.loaders.NPCDefinitions w1 = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(30309), w2 = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(30311);
        check(w1.varbitId == 53606 && Arrays.equals(w1.transformTo, new int[]{-1, 30310, -1})
                && w2.varbitId == 53607 && Arrays.equals(w2.transformTo, new int[]{-1, 30312, -1}), "Spirit varbit wrappers moved");
        check(Native950NecromancyCape.alterationGlyphs().size() == 12, "Twelve alteration glyphs expected");
    }

    // ------------------------------------------------------------------ the spirits

    static NPC spawned(int id) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id) return n;
        return null;
    }

    static void spirits() {
        Native950BossModule m = Native950BossRegistry.module(Native950BSysNecromancy.KEY);
        check(m instanceof Native950BSysNecromancy, "sys:necromancy module registered");
        check(Native950BossRegistry.moduleId(Native950BSysNecromancy.KEY) == 166, "sys:necromancy module id 166");
        // The backpack options reach this skill through the module's item hooks (the router's H16).
        check(Native950BossHooks.handlesItem(player, 55203, "Alteration glyph") && Native950BossHooks.handlesItem(player, 57064, "Negotiate")
                && Native950BossHooks.handlesItem(player, 57065, "Open") && Native950BossHooks.handlesItem(player, 55675, "Operate")
                && Native950BossHooks.handlesItem(player, 57696, "Spawn moth") && !Native950BossHooks.handlesItem(player, 55203, "Wear"),
                "Module item routing");
        int region = new WorldTile(1078, 1723, 1).getRegionId();
        check(region == new WorldTile(1077, 1715, 1).getRegionId(), "Both spirits share a region");
        check(m.populateRegion(region) == 2 && m.populateRegion(region) == 0, "The dock region places both spirits once");
        NPC accomplishment = spawned(30310), mastery = spawned(30312);
        check(accomplishment != null && accomplishment.getX() == 1078 && accomplishment.getY() == 1723 && accomplishment.getPlane() == 1,
                "The Spirit of Accomplishment is not on its wiki tile");
        check(mastery != null && mastery.getX() == 1077 && mastery.getY() == 1715 && mastery.getPlane() == 1, "The Spirit of Mastery is not on its wiki tile");
        check(Native950AuthoredSources.isForeignAuthoredRow(30310, 1078, 1723, 1) && Native950AuthoredSources.isForeignAuthoredRow(30312, 1077, 1715, 1),
                "Spirit rows are not accounted as authored");
        try {
            resetSkills(); clearInventory(); clearEquipment();
            level(Skills.NECROMANCY, 98);
            check(!Native950BossHooks.visible(player, accomplishment) && !Native950BossHooks.visible(player, mastery), "Spirits drawn at 98 Necromancy");
            check(!Native950BossHooks.handlesNpc(player, accomplishment, 1), "Trade routed for an invisible spirit");
            // A boost does not make it appear (wiki trivia: fixed): base level 98, boosted 105.
            player.getSkills().setLevelWithoutRefresh(Skills.NECROMANCY, 105);
            check(!Native950BossHooks.visible(player, accomplishment), "A boost made the spirit appear");
            player.getInventory().addItem(995, 99000);
            check(!Native950NecromancyCape.buyCape(player) && held(995) == 99000, "Bought the cape at 98 Necromancy");

            level(Skills.NECROMANCY, 99);
            check(Native950BossHooks.visible(player, accomplishment) && !Native950BossHooks.visible(player, mastery), "Spirit visibility at 99");
            check(Native950BossHooks.handlesNpc(player, accomplishment, 1) && "Trade".equals(accomplishment.getNative950MenuOption(1)), "Trade not routed at 99");
            List<Native950ProductionMenu.Choice> stock = Native950NecromancyCape.choices(player, accomplishment);
            check(stock.size() == 1 && stock.get(0).label.equals("Buy Necromancy cape and hood (99,000 coins)"), "Spirit stock label: " + stock.get(0).label);
            check(Native950NecromancyCape.buyCape(player) && held(995) == 0 && held(55203) == 1 && held(55207) == 1, "99,000 coins did not buy the cape and hood");
            // Another 99 -> trimmed; ring of charos (a) -> 92,000.
            clearInventory(); level(Skills.DEFENCE, 99);
            wear(Equipment.SLOT_RING, 6465);
            check(Native950NecromancyCape.capePrice(player) == 92000, "Ring of charos (a) discount");
            player.getInventory().addItem(995, 92000);
            check(Native950NecromancyCape.buyCape(player) && held(995) == 0 && held(55204) == 1 && held(55207) == 1, "Trimmed cape for 92,000 with the ring");
            wear(Equipment.SLOT_RING, 15016);
            check(Native950NecromancyCape.capePrice(player) == 92000, "Imbued ring of charos (a) discount");
            player.getEquipment().getItems().set(Equipment.SLOT_RING, null);
            check(Native950NecromancyCape.capePrice(player) == 99000, "Price without the ring");
            // Master cape: 120 Necromancy (104,273,167 xp), 120,000 coins.
            clearInventory();
            player.getInventory().addItem(995, 120000);
            check(!Native950NecromancyCape.buyMaster(player), "Master cape sold at 99");
            player.getSkills().setXpWithoutRefresh(Skills.NECROMANCY, 104273167);
            check(Native950BossHooks.visible(player, mastery), "The Spirit of Mastery hidden at 120");
            check(Native950NecromancyCape.choices(player, mastery).get(0).label.equals("Buy Necromancy master cape (120,000 coins)"), "Master stock label");
            check(Native950NecromancyCape.buyMaster(player) && held(995) == 0 && held(55208) == 1, "120,000 coins did not buy the master cape");
        } finally {
            for (NPC n : new ArrayList<NPC>(Arrays.asList(accomplishment, mastery))) {
                if (n == null) continue;
                Native950World.getInstance().removeAuthoredNpc(n);
                if (!n.hasFinished()) World.removeNative950Npc(n);
            }
            m.worldCleared();
            resetSkills(); clearInventory(); clearEquipment();
        }
    }

    // ------------------------------------------------------------------ cape perk

    static void capePerk() {
        resetChest(); resetProgress(); clearInventory(); clearEquipment();
        level(Skills.NECROMANCY, 99);
        int multiply2 = 55651, multiply3 = 55652, attraction3 = 55661;
        check("Multiply II".equals(Native950NecromancyCape.alterationGlyph(multiply2).name), "Multiply II record");
        check(Native950NecromancyCape.attune(player, attraction3) != null, "Attraction III (107) attuned at 99");
        // "boosts cannot be used to select a glyph above the player's base level"
        player.getSkills().setLevelWithoutRefresh(Skills.NECROMANCY, 110);
        check(Native950NecromancyCape.attune(player, multiply3) != null && Native950NecromancyStorage.capeGlyph(player) == 0,
                "A boost selected Multiply III (103) at base 99");
        player.getSkills().setLevelWithoutRefresh(Skills.NECROMANCY, 99);
        check(Native950NecromancyCape.attune(player, multiply2) == null && Native950NecromancyStorage.capeGlyph(player) == multiply2, "Multiply II attune");

        // Exactly like the glyph: a Multiply II drawn on the site vs the cape's Multiply II.
        site(0);
        double bare = Native950Rituals.soulAttraction(player);
        check(Math.abs(bare - Native950NecromancyDisturbances.BASE_ATTRACTION) < 1e-9, "Bare site attraction");
        site(0, "Multiply II");
        double glyph = Native950Rituals.soulAttraction(player), glyphOutput = Native950Rituals.outputBonus(player, Native950Rituals.state(player));
        site(0);
        check(Native950Rituals.soulAttraction(player) == bare, "The carried (unworn) cape altered the ritual");
        wear(Equipment.SLOT_CAPE, 55203);
        check(Math.abs(Native950Rituals.soulAttraction(player) - glyph) < 1e-9 && Math.abs(glyph - bare - 40.0D) < 1e-9,
                "Cape Multiply II attraction differs from the glyph's (+40%)");
        check(Math.abs(Native950Rituals.outputBonus(player, Native950Rituals.state(player)) - glyphOutput) < 1e-9 && Math.abs(glyphOutput - 0.40D) < 1e-9,
                "Cape Multiply II output differs from the glyph's (+40%)");
        // The alteration necklace multiplies it too ("all alteration glyphs by 120%").
        wear(Equipment.SLOT_AMULET, Native950Rituals.ALTERATION_NECKLACE);
        check(Math.abs(Native950Rituals.soulAttraction(player) - bare - 48.0D) < 1e-9, "Necklace x1.2 on the cape glyph");
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        // Every glyph cape (trimmed, hooded, master) carries the perk.
        for (int cape : new int[]{55204, 55205, 55206, 55208}) {
            wear(Equipment.SLOT_CAPE, cape);
            check(Math.abs(Native950Rituals.soulAttraction(player) - glyph) < 1e-9, "Cape " + cape + " lacks the perk");
        }
        wear(Equipment.SLOT_CAPE, 55203);
        check(Native950NecromancyCape.handlesItem(55203, "Alteration glyph") && Native950NecromancyCape.handlesWorn(55208, "Alteration glyph"),
                "The cape's Alteration glyph option is not routed");

        // A real ritual: 100 lesser necroplasm x 1.4 = 140, ectoplasm floor(3 x 1.4) = 4, and it cannot change mid-ritual.
        Native950Rituals.Ritual r = startNecroplasm();
        check(Native950Rituals.channelling(player), "Ritual not running");
        check(Native950NecromancyCape.MID_RITUAL.equals(Native950NecromancyCape.attune(player, 55650)) && Native950NecromancyStorage.capeGlyph(player) == multiply2,
                "The cape's glyph changed during a ritual");
        double x0 = xp();
        finishRitual();
        check(Math.abs(xp() - x0 - r.xp) < 1e-6, "Lesser necroplasm xp " + (xp() - x0));
        check(Native950NecromancyStorage.chestAmount(player, 55599) == 140 && Native950NecromancyStorage.chestAmount(player, 55336) == 4,
                "Cape Multiply II did not multiply the output: " + Native950NecromancyStorage.chestAmount(player, 55599) + " / "
                        + Native950NecromancyStorage.chestAmount(player, 55336));
        check(Native950NecromancyCape.attune(player, 55650) == null, "Glyph not changeable after the ritual");
        // Save round trip keeps the attuned glyph (tag 141 version 2).
        byte[] saved = Native950FeatureState.stored(player).get(Native950NecromancyStorage.TAG_PROGRESS);
        check(saved != null && saved[0] == 2 && Native950NecromancyStorage.validProgress(saved), "Progress block v2");
        check(Native950NecromancyStorage.validProgress(new byte[]{1, 0, 3, 0, 0}), "Version 1 progress no longer decodes");
        clearEquipment(); clearInventory(); resetChest(); resetProgress();
    }

    // ------------------------------------------------------------------ master cape perk

    static void masterPerk() {
        clearInventory(); clearEquipment();
        level(Skills.NECROMANCY, 99);
        Native950AbilityBook.Ability shield = Native950NecromancyAbilityExpansion.ability(103);
        check(shield != null && "Lesser Bone Shield".equals(shield.name), "Lesser Bone Shield row");
        Item[] runes = Native950NecromancyAbilityExpansion.runes(shield);
        for (Item rune : runes) give(rune.getId(), rune.getAmount() * 3);
        int before = held(runes[0].getId());
        Native950NecromancyCape.rolls = n -> 9; // 9 of 0..99 < 10: saved - but only with the master cape worn
        check(Native950NecromancyAbilityExpansion.spendCost(player, shield) && held(runes[0].getId()) == before - runes[0].getAmount(),
                "Runes saved without the master cape");
        before = held(runes[0].getId());
        wear(Equipment.SLOT_CAPE, 55208);
        check(Native950NecromancyAbilityExpansion.spendCost(player, shield) && held(runes[0].getId()) == before, "Master cape 10% (roll 9) did not save the runes");
        Native950NecromancyCape.rolls = n -> 10; // roll 10: drained
        check(Native950NecromancyAbilityExpansion.spendCost(player, shield) && held(runes[0].getId()) == before - runes[0].getAmount(),
                "Master cape saved runes on roll 10 of 100");
        wear(Equipment.SLOT_CAPE, 55203);
        Native950NecromancyCape.rolls = n -> 0;
        before = held(runes[0].getId());
        check(Native950NecromancyAbilityExpansion.spendCost(player, shield) && held(runes[0].getId()) == before - runes[0].getAmount(),
                "The ordinary Necromancy cape saved Bone Shield runes");
        Native950NecromancyCape.rolls = com.rs.utils.Utils::random;
        clearInventory(); clearEquipment();
    }

    // ------------------------------------------------------------------ crafted-once completeness

    @SuppressWarnings("unchecked")
    static void crafted() throws Exception {
        clearInventory(); clearEquipment(); resetProgress();
        level(Skills.NECROMANCY, 99); level(Skills.DEFENCE, 99);
        check(Native950NecromancyCrafted.gated().contains(55524), "Tier 70 death guard is gated");
        // Augmented copies (charged and uncharged) follow the item they were made from (cache param 5525).
        check(Native950NecromancyCrafted.OTHER_MESSAGE.equals(Native950NecromancyCrafted.equipRefusal(player, 55528)), "Augmented death guard admitted uncrafted");
        check(Native950NecromancyCrafted.OTHER_MESSAGE.equals(Native950NecromancyCrafted.equipRefusal(player, 55530)), "Uncharged augmented death guard admitted uncrafted");
        check(Native950NecromancyCrafted.WARDEN_MESSAGE.equals(Native950NecromancyCrafted.equipRefusal(player, 55406)), "Augmented Deathwarden top admitted uncrafted");
        // Bank preset load path.
        java.lang.reflect.Method requirements = Native950BankPresets.class.getDeclaredMethod("equipmentRequirements", Player.class, Item[].class);
        requirements.setAccessible(true);
        Item[] rows = new Item[Native950Containers.EQUIPMENT_SIZE];
        rows[Equipment.SLOT_WEAPON] = new Item(55504, 1);
        check(Native950NecromancyCrafted.OTHER_MESSAGE.equals(requirements.invoke(null, player, rows)), "A preset equipped an uncrafted tier 20 death guard");
        // Equip from the bank.
        player.getBank().addItem(new Item(55504, 1), false);
        int bankSlot = -1;
        Item[] tab = player.getBank().bankTabs[0];
        for (int i = 0; i < tab.length; i++) if (tab[i] != null && tab[i].getId() == 55504) bankSlot = i;
        check(bankSlot >= 0, "Bank did not take the death guard");
        check(Native950NecromancyCrafted.OTHER_MESSAGE.equals(Native950BankExtras.equipFromBank(player, bankSlot, 1)), "Equip-from-bank wore an uncrafted death guard");
        // Crafting unlocks every path, including the augmented copy.
        Native950NecromancyStorage.recordCrafted(player, 55504);
        Native950NecromancyStorage.recordCrafted(player, 55524);
        check(requirements.invoke(null, player, rows) == null, "Preset still refused after crafting");
        check(Native950NecromancyCrafted.equipRefusal(player, 55528) == null && Native950NecromancyCrafted.equipRefusal(player, 55530) == null,
                "Augmented death guard refused after crafting tier 70");
        player.getBank().removeItem(new int[]{0, bankSlot}, 1, false, com.rs.game.player.Bank.DESTROY_ITEM);
        check(player.getBank().getItem(55504) == null, "Bank still holds the death guard");
        clearEquipment(); clearInventory(); resetProgress();
    }

    // ------------------------------------------------------------------ Lupe

    static void lupe() {
        clearInventory(); clearEquipment(); resetProgress(); resetChest();
        final long wednesday = 1790726400000L; // Wednesday 30 Sep 2026 00:00 UTC
        Native950Dnd.clock = () -> wednesday + 3600000L;
        check(Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wednesday - 1) + 1 == Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, wednesday),
                "Weekly reset is not Wednesday 00:00");
        check(!Native950NecromancyLupe.collect(player), "Lupe gave supplies without a grimoire");
        give(55676, 1); // Underworld Grimoire 2
        check(Native950NecromancyLupe.grimoireTier(player) == 2, "Grimoire 2 tier");
        check(Native950NecromancyLupe.collect(player), "Lupe refused Grimoire 2 supplies");
        check(held(527) == 60 && held(535) == 20 && held(55635) == 20 && held(55595) == 20 && held(537) == 0 && held(55597) == 0,
                "Grimoire 2 supplies differ from the wiki (60 bones, 20 baby dragon bones, 20 candles, 20 ink)");
        check(!Native950NecromancyLupe.collect(player) && held(527) == 60, "Collected twice in one week");
        Native950Dnd.clock = () -> wednesday + 7L * 86400000L - 1L; // Tuesday 23:59:59.999, same week
        check(!Native950NecromancyLupe.collect(player), "Collected again before the Wednesday reset");
        // Grimoire 4: bones to the focus storage, candles and ink to the bank.
        clearInventory();
        give(55678, 1);
        Native950Dnd.clock = () -> wednesday + 7L * 86400000L;
        check(Native950NecromancyLupe.grimoireTier(player) == 4, "Grimoire 4 tier");
        int bankInk = player.getBank().getItem(55597) == null ? 0 : player.getBank().getItem(55597).getAmount();
        check(Native950NecromancyLupe.collect(player), "Lupe refused Grimoire 4 supplies after the reset");
        check(Native950NecromancyStorage.storageAmount(player, 526) == 60 && Native950NecromancyStorage.storageAmount(player, 534) == 20
                && Native950NecromancyStorage.storageAmount(player, 536) == 20, "Grimoire 4 bones did not go to the focus storage");
        int bankInkNow = player.getBank().getItem(55597) == null ? 0 : player.getBank().getItem(55597).getAmount();
        check(bankInkNow - bankInk == 8 && held(55597) == 0 && held(527) == 0, "Grimoire 4 ink did not go to the bank");
        // Soul Supplies: bucket of slime at Grimoire 3+ for 100 coins.
        boolean slime = false;
        for (Native950ProductionMenu.Choice c : Native950Necromancy.shopChoices(player)) slime |= c.label.equals("Bucket of slime (100 coins)");
        check(slime, "Soul Supplies lacks the Grimoire 3 bucket of slime");
        clearInventory();
        slime = false;
        for (Native950ProductionMenu.Choice c : Native950Necromancy.shopChoices(player)) slime |= c.label.startsWith("Bucket of slime");
        check(!slime || player.getBank().getItem(55678) != null, "Bucket of slime offered without Grimoire 3");
        Native950Dnd.clock = System::currentTimeMillis;
        resetProgress(); resetChest();
    }

    // ------------------------------------------------------------------ Raising Rituals items

    static void token() {
        clearInventory(); clearEquipment(); resetChest(); resetProgress();
        level(Skills.NECROMANCY, 99);
        give(Native950NecromancyRitualExtras.TOKEN_OF_THE_LOST, 2);
        startNecroplasm();
        check(held(Native950NecromancyRitualExtras.TOKEN_OF_THE_LOST) == 1, "The token was not consumed at ritual start");
        check(durabilityOf(0) == Native950NecromancyAssets.component("Elemental I").durability, "A glyph degraded despite the token");
        finishRitual();
        clearInventory();
        startNecroplasm();
        check(durabilityOf(0) == Native950NecromancyAssets.component("Elemental I").durability - 1, "Without a token the glyph did not degrade");
        finishRitual();
        clearInventory(); resetChest();
    }

    static void pumpkin() {
        clearInventory(); clearEquipment(); resetChest(); resetProgress();
        level(Skills.NECROMANCY, 99);
        check("Pumpkin mask".equals(name(55972)) && "Ensouled pumpkin mask".equals(name(55973)), "Pumpkin mask ids");
        wear(Equipment.SLOT_HAT, 55972);
        startNecroplasm(); // 4 lights on the tier-1 spots
        check(Native950Rituals.snapshot(player)[37] == 18 && durabilityOf(0) == Native950NecromancyAssets.component("Elemental I").durability - 1,
                "Pumpkin mask: tier-1 light spots must not degrade (glyphs still do)");
        finishRitual();
        clearEquipment(); clearInventory();
        startNecroplasm();
        check(Native950Rituals.snapshot(player)[37] == 17, "Without a mask the light did not degrade");
        finishRitual();
        clearInventory(); resetChest();
    }

    static void maskMoth() {
        clearInventory(); clearEquipment(); resetProgress();
        level(Skills.NECROMANCY, 50); level(Skills.HUNTER, 99);
        final long[] now = {1790726400000L + 3600000L};
        Native950Dnd.clock = () -> now[0];
        try {
            check("Spawn moth".equals(ItemDefinitions.getItemDefinitions(57696).getStringOpcode(531)), "Modified ritualist's mask worn option");
            check(Native950NecromancyCape.handlesWorn(57696, "Spawn moth") && Native950NecromancyRitualExtras.handlesItem(57696, "Spawn moth"), "Spawn moth not routed");
            // Beyond the level limit: 50 moths already at level 50.
            Native950NecromancyStorage.setMothsCaught(player, 50);
            check(!Native950NecromancyMoth.eligible(player), "Ordinary moths should stop at the level limit");
            check(Native950NecromancyRitualExtras.spawnMaskMoth(player) == null, "The mask did not spawn a moth");
            NPC moth = Native950NecromancyMoth.state(player).moth;
            check(moth != null && moth.getId() == 30419, "No deathshead moth");
            check(Native950NecromancyRitualExtras.spawnMaskMoth(player) != null, "A second mask moth the same day");
            double x0 = xp();
            Native950NecromancyDisturbances.seed(1L);
            check(Native950NecromancyMoth.interact(player, moth, 1), "Catch refused");
            for (int i = 0; i < 60 && Native950NecromancyMoth.state(player).moth != null; i++) Native950NecromancyMoth.tick(player);
            check(Native950NecromancyStorage.mothsCaught(player) == 51 && Math.abs(xp() - x0 - 816.0D) < 1e-9, "Mask moth 51 did not pay 16 x 51 = 816: " + (xp() - x0));
            now[0] += 86400000L;
            check(Native950NecromancyRitualExtras.spawnMaskMoth(player) == null, "The daily reset did not allow another mask moth");
            Native950NecromancyMoth.onLogout(player);
            check(Native950NecromancyMoth.experience(130) == 2640, "Mask moths past 120 stay capped at 2,640");
        } finally {
            Native950Dnd.clock = System::currentTimeMillis;
            Native950NecromancyMoth.onLogout(player);
            resetProgress(); level(Skills.HUNTER, 1);
        }
    }

    static void imp() {
        clearInventory(); clearEquipment(); resetChest(); resetProgress();
        level(Skills.NECROMANCY, 99);
        give(Native950NecromancyRitualExtras.IMP_SOUL_IN_A_BOX, 1);
        check(Native950NecromancyRitualExtras.chooseImp(player, 55651) == null, "Imp refused Multiply II");
        startNecroplasm();
        check(held(Native950NecromancyRitualExtras.IMP_SOUL_IN_A_BOX) == 0 && Native950Rituals.impGlyph(player) == 55651, "The imp was not consumed at ritual start");
        finishRitual();
        check(Native950NecromancyStorage.chestAmount(player, 55599) == 140, "Imp Multiply II did not multiply the output: " + Native950NecromancyStorage.chestAmount(player, 55599));
        resetChest(); clearInventory();
        startNecroplasm();
        finishRitual();
        check(Native950NecromancyStorage.chestAmount(player, 55599) == 100, "The consumed imp still applied to the next ritual");
        clearInventory(); resetChest(); resetProgress();
    }

    // ------------------------------------------------------------------ pass-1 fix: glyphs are boostable

    static void boostedGlyph() {
        clearInventory(); clearEquipment(); resetProgress();
        level(Skills.NECROMANCY, 99);
        site(0);
        Native950NecromancyAssets.Component m3 = Native950NecromancyAssets.component("Multiply III");
        check(m3 != null && m3.level == 103, "Multiply III level 103");
        for (Item ink : m3.inks) give(ink.getId(), ink.getAmount() * 2);
        check(!Native950Rituals.place(player, m3), "Multiply III drawn at 99");
        // Glyphs: "Glyphs are boostable"; Zorgoth's ring: Speed III (102) "can be achieved at lower levels using extreme
        // necromancy or other boosts". The old base-level check refused this draw.
        player.getSkills().setLevelWithoutRefresh(Skills.NECROMANCY, 104);
        check(Native950Rituals.place(player, m3), "A boosted 104 could not draw Multiply III (103)");
        // Site tiers stay unboostable (Rituals: "These levels cannot be boosted").
        level(Skills.NECROMANCY, 89);
        player.getSkills().setLevelWithoutRefresh(Skills.NECROMANCY, 95);
        check(Native950Rituals.siteTier(player) == 2, "A boost raised the ritual site tier");
        level(Skills.NECROMANCY, 99);
        site(0);
        clearInventory();
    }

    // ------------------------------------------------------------------ Ungael ritual site

    static void ungael() {
        clearInventory(); clearEquipment(); resetProgress(); resetChest();
        Native950FeatureState.put(player, Native950NecromancyUngael.TAG, null);
        level(Skills.NECROMANCY, 99);
        check(Native950NecromancyUngael.isPedestal(129899) && Native950NecromancyUngael.isPedestal(129036) && Native950NecromancyUngael.isPedestal(52845)
                && Native950NecromancyUngael.isPlatform(129033) && Native950NecromancyUngael.isPlatform(129034) && !Native950NecromancyUngael.isPedestal(127320),
                "Ungael pedestal/platform identities");
        check(Native950Necromancy.accepts(new WorldObject(129899, 10, 1, 5787, 6448, 2), 1)
                && Native950Necromancy.accepts(new WorldObject(129033, 10, 1, 5794, 6448, 2), 1), "Ungael site objects are not routed");
        check(Native950NecromancyUngael.unlocked(player), "Requiem for a Dragon is not native: the site must stay open");
        // Um layout A, then the Ungael layout is separate.
        site(4, "Elemental I", "Reagent I", "Reagent I");
        int[] um = Native950Rituals.snapshot(player);
        check(Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UNGAEL) && Native950NecromancyUngael.atUngael(player), "Enter Ungael");
        check(Native950Rituals.state(player).glyph[0] == -1, "The Um glyphs followed the player to Ungael");
        // Durability +20% rounded down: Elemental I 6 -> 7, Multiply I 3 -> 3, Speed II 6 -> 7, greater ritual candle 18 -> 21.
        for (String name : new String[]{"Elemental I", "Reagent I", "Reagent I", "Multiply I", "Speed II"}) {
            Native950NecromancyAssets.Component c = Native950NecromancyAssets.component(name);
            for (Item ink : c.inks) give(ink.getId(), ink.getAmount());
            check(Native950Rituals.place(player, c), "Could not draw " + name + " at Ungael");
        }
        Native950NecromancyAssets.Component candle = Native950NecromancyAssets.component("Greater ritual candle");
        for (int i = 0; i < 4; i++) { for (Item ink : candle.inks) give(ink.getId(), ink.getAmount()); check(Native950Rituals.place(player, candle), "Candle " + i); }
        check(durabilityOf(0) == 7 && durabilityOf(3) == 3 && durabilityOf(4) == 7 && Native950Rituals.snapshot(player)[37] == 21,
                "Ungael durabilities differ from the wiki's 7 / 3 / 7 / 21: " + Arrays.toString(Native950Rituals.snapshot(player)));
        // Full site before 90.
        level(Skills.NECROMANCY, 60);
        check(Native950Rituals.siteTier(player) == 3, "Ungael site tier at 60");
        level(Skills.NECROMANCY, 99);
        // Communion cannot be performed at Ungael.
        give(526, 1);
        check(!Native950Rituals.placeFocus(player, row("Lesser communion", 526)), "A communion focus was placed at Ungael");
        clearInventory();
        // A ritual here pays 80%: lesser necroplasm 200 -> 160 (Speed II/Multiply I alter only time/output).
        Native950Rituals.Ritual r = row("Lesser necroplasm", 55598);
        give(55598, 200);
        check(Native950Rituals.placeFocus(player, r), "Ungael necroplasm focus");
        WorldObject ungaelPlatform = new WorldObject(Native950NecromancyUngael.PLATFORM_START, 10, 1, 5794, 6448, 2);
        player.setLocation(new WorldTile(5793, 6450, 2)); World.updateEntityRegion(player); player.resetMasks();
        double x0 = xp();
        check(Native950Rituals.platform(player, ungaelPlatform, 1), "Ungael ritual refused");
        finishRitual();
        check(Math.abs(xp() - x0 - 160.0D) < 1e-6, "Ungael lesser necroplasm paid " + (xp() - x0) + " not 160");
        // Disturbances: Ungael multipliers (0.22848 = 0.8 x 0.2856 for the wandering soul) and 15% longer lives.
        double expected = Native950NecromancyDisturbances.lampXp(99, 0.22848);
        check(Math.abs(Native950NecromancyDisturbances.experience(player, Native950NecromancyDisturbances.Type.WANDERING_SOUL) - expected) < 1e-9,
                "Ungael wandering soul xp " + Native950NecromancyDisturbances.experience(player, Native950NecromancyDisturbances.Type.WANDERING_SOUL) + " vs " + expected);
        Native950NecromancyDisturbances.Active soul = Native950NecromancyDisturbances.spawn(player, Native950NecromancyDisturbances.Type.WANDERING_SOUL, 1, 0);
        check(soul.expires - soul.born == 28, "Ungael wandering soul lifetime " + (soul.expires - soul.born) + " not floor(25 x 1.15) = 28");
        check(!soul.npcs.isEmpty() && soul.npcs.get(0).getPlane() == 2 && soul.npcs.get(0).withinDistance(new WorldTile(5787, 6448, 2), 12),
                "The Ungael disturbance appeared away from the Ungael site");
        Native950NecromancyDisturbances.clear(player);
        // Zorgoth's ring: guaranteed by the 100th ritual (roll pinned high), message from the wiki.
        wear(Equipment.SLOT_RING, Native950NecromancyUngael.ZORGOTHS_RING);
        Native950NecromancyUngael.rolls = n -> 99;
        for (int i = 0; i < 99; i++) Native950NecromancyUngael.afterRitual(player);
        check(player.getEquipment().getItem(Equipment.SLOT_RING).getId() == 56770 && Native950NecromancyUngael.zorgothCount(player) == 99, "Ring upgraded early");
        check(!Native950Achievements.complete(player,3434), "Unupgraded Zorgoth ring does not award achievement");
        give(55598,200);check(Native950Rituals.placeFocus(player,r), "Hundredth ritual focus");
        check(Native950Rituals.platform(player,ungaelPlatform,1), "Hundredth actual Ungael ritual starts");finishRitual();
        check(player.getEquipment().getItem(Equipment.SLOT_RING).getId() == 56771, "Zorgoth's ring not upgraded by the 100th ritual");
        check(Native950Achievements.complete(player,3434), "Actual completed Ungael ritual upgrades ring and awards achievement");
        Native950NecromancyUngael.rolls = com.rs.utils.Utils::random;
        // Back to Um: layout A returns; Ungael's is kept for next time; the block survives a save round trip.
        check(Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UM), "Enter Um");
        int[] back = Native950Rituals.snapshot(player);
        check(Arrays.equals(Arrays.copyOfRange(back, 5, back.length), Arrays.copyOfRange(um, 5, um.length)), "The Um layout did not come back");
        check(Native950NecromancyUngael.validSaved(Native950FeatureState.stored(player).get(Native950NecromancyUngael.TAG)), "Tag 142 round trip");
        check(Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UNGAEL) && durabilityOf(0) == 5, "The Ungael layout was not kept (Elemental I used twice: 7 -> 5)");
        check(Native950NecromancyUngael.enter(player, Native950NecromancyUngael.UM), "Enter Um again");
        player.setLocation(new WorldTile(1038, 1771, 1)); World.updateEntityRegion(player); player.resetMasks();
        Native950FeatureState.put(player, Native950NecromancyUngael.TAG, null);
        clearEquipment(); clearInventory(); resetChest(); resetProgress();
        site(0);
    }

    // ------------------------------------------------------------------ Kili's task gate (coded, open)

    static void kili() {
        check(Native950NecromancyKili.tier(55504) == 20 && Native950NecromancyKili.tier(55524) == 70 && Native950NecromancyKili.tier(55502) <= 10
                && Native950NecromancyKili.tier(55398) == 70, "Upgrade tiers from the cache");
        check(Native950NecromancyKili.refusal(player, 55504) == null && Native950NecromancyKili.refusal(player, 55524) == null,
                "Kili's gate must stay open while her tasks and the quests are not native");
        java.util.function.BiPredicate<Player, String> quest = Native950NecromancyKili.questDone;
        Native950NecromancyKili.TaskRecord tasks = Native950NecromancyKili.taskDone;
        try {
            Native950NecromancyKili.questDone = (p, name) -> !Native950NecromancyKili.KILI_ROW.equals(name) && !Native950NecromancyKili.SPIRIT_OF_WAR.equals(name);
            check(Native950NecromancyKili.refusal(player, 55504) != null && Native950NecromancyKili.refusal(player, 55524).contains("The Spirit of War"),
                    "The coded quest predicates do not gate tiers 20 and 70");
            check(Native950NecromancyKili.refusal(player, 55502) == null, "The base tier 10 is gated");
            Native950NecromancyKili.questDone = (p, name) -> true;
            Native950NecromancyKili.taskDone = (p, line, tier) -> "tank".equals(line) && tier <= 30;
            int tier30 = -1, tier40 = -1;
            for (Native950Production.Recipe r : Native950NecromancyAssets.forgeUpgrades()) {
                int id = r.produced()[0].getId();
                if (Native950NecromancyKili.tier(id) == 30 && "skull".equals(Native950NecromancyKili.line(id))) tier30 = id;
                if (Native950NecromancyKili.tier(id) == 40 && "tank".equals(Native950NecromancyKili.line(id))) tier40 = id;
            }
            check(tier30 > 0 && tier40 > 0, "No tier 30 Death Skull / tier 40 Deathwarden upgrade");
            check(Native950NecromancyKili.refusal(player, tier30) == null, "A deathwarden task did not unlock the Death Skull tier (Kili)");
            check(Native950NecromancyKili.refusal(player, tier40) != null, "An unfinished task unlocked tier 40");
        } finally {
            Native950NecromancyKili.questDone = quest;
            Native950NecromancyKili.taskDone = tasks;
        }
    }

    // ------------------------------------------------------------------ Underworld Grimoire

    static void grimoire() {
        clearInventory(); clearEquipment(); resetProgress(); resetChest();
        final long[] now = {1790726400000L + 3600000L};
        Native950Dnd.clock = () -> now[0];
        // Cache worn options: 528 Um Smithy (G1), + 529/530 ritual sites (G2+), + 531 Lupe (G4).
        check(Native950NecromancyGrimoire.handlesWorn(55675, "Um Smithy") && !Native950NecromancyGrimoire.handlesWorn(55675, "Um Ritual Site")
                && Native950NecromancyGrimoire.handlesWorn(55676, "Ungael Ritual Site") && Native950NecromancyGrimoire.handlesWorn(55678, "Lupe")
                && !Native950NecromancyGrimoire.handlesWorn(55677, "Lupe"), "Grimoire worn option routing");
        check("Um Smithy".equals(ItemDefinitions.getItemDefinitions(55675).getStringOpcode(528))
                && "Lupe".equals(ItemDefinitions.getItemDefinitions(55678).getStringOpcode(531)), "Grimoire option labels moved");
        // G1: 10 smithy teleports a day.
        for (int i = 0; i < 10; i++) check(Native950NecromancyGrimoire.teleport(player, 1, "Um Smithy") == null, "G1 smithy teleport " + (i + 1));
        check(Native950NecromancyGrimoire.teleport(player, 1, "Um Smithy") != null, "G1 allowed an 11th smithy teleport");
        check(Native950NecromancyGrimoire.teleport(player, 1, "Um Ritual Site") != null, "G1 teleported to the ritual site");
        // G2: smithy unlimited, the two ritual sites share 10 a day.
        for (int i = 0; i < 12; i++) check(Native950NecromancyGrimoire.teleport(player, 2, "Um Smithy") == null, "G2 smithy teleport " + (i + 1));
        for (int i = 0; i < 5; i++) {
            check(Native950NecromancyGrimoire.teleport(player, 2, "Um Ritual Site") == null, "G2 Um site teleport");
            check(Native950NecromancyGrimoire.teleport(player, 2, "Ungael Ritual Site") == null, "G2 Ungael site teleport");
        }
        check(Native950NecromancyGrimoire.teleport(player, 2, "Um Ritual Site") != null, "G2 allowed an 11th ritual-site teleport");
        check(Native950NecromancyGrimoire.teleport(player, 3, "Ungael Ritual Site") == null, "G3 ritual sites are unlimited");
        // G4: Lupe once a day, daily reset at 00:00 UTC.
        check(Native950NecromancyGrimoire.teleport(player, 4, "Lupe") == null && Native950NecromancyGrimoire.teleport(player, 4, "Lupe") != null, "G4 Lupe daily");
        now[0] += 86400000L;
        check(Native950NecromancyGrimoire.teleport(player, 4, "Lupe") == null && Native950NecromancyGrimoire.teleport(player, 1, "Um Smithy") == null
                && Native950NecromancyGrimoire.teleport(player, 2, "Um Ritual Site") == null, "Daily reset did not restore the teleports");
        Native950Dnd.clock = System::currentTimeMillis;
        player.setLocation(new WorldTile(1038, 1771, 1)); World.updateEntityRegion(player); player.resetMasks();
        // Bone collection: worn grimoire, its tier's bones (noted drops too), toggleable.
        check(!Native950NecromancyGrimoire.storeBones(player, new Item(526, 1)), "Bones collected without a worn grimoire");
        wear(Equipment.SLOT_POCKET, 55676);
        check(Native950NecromancyGrimoire.storeBones(player, new Item(534, 1)) && Native950NecromancyGrimoire.storeBones(player, new Item(535, 5))
                && Native950NecromancyStorage.storageAmount(player, 534) == 6, "G2 baby dragon bones (incl. noted) not stored");
        check(Native950NecromancyGrimoire.storeBones(player, new Item(526, 2)) && Native950NecromancyStorage.storageAmount(player, 526) == 2, "G2 did not keep G1's bones");
        check(!Native950NecromancyGrimoire.storeBones(player, new Item(536, 1)), "G2 collected dragon bones (G3)");
        check(!Native950NecromancyGrimoire.storeBones(player, new Item(4834, 1)), "Regular ourg bones are not on the G3 list");
        wear(Equipment.SLOT_POCKET, 55677);
        check(Native950NecromancyGrimoire.storeBones(player, new Item(14793, 1)) && !Native950NecromancyGrimoire.storeBones(player, new Item(48075, 1)), "G3 bone list");
        Native950NecromancyGrimoire.toggle(player);
        check(!Native950NecromancyGrimoire.collecting(player) && !Native950NecromancyGrimoire.storeBones(player, new Item(536, 1)), "Toggle off still collected");
        Native950NecromancyGrimoire.toggle(player);
        wear(Equipment.SLOT_POCKET, 55678);
        check(Native950NecromancyGrimoire.storeBones(player, new Item(48075, 3)) && Native950NecromancyStorage.storageAmount(player, 48075) == 3, "G4 dinosaur bones");
        clearEquipment(); clearInventory(); resetProgress(); resetChest();
    }

    static void business() {
        clearInventory(); clearEquipment(); resetProgress();
        level(Skills.NECROMANCY, 99);
        give(Native950NecromancyRitualExtras.UNFINISHED_SEALED, 1);
        check(Native950NecromancyRitualExtras.open(player) && held(57066) == 1 && held(57065) == 0, "Opening the sealed unfinished business");
        Native950NecromancyRitualExtras.rolls = n -> n == 5 ? 0 : 5; // target 4 + 0 = 4; preferred index 5 = Necroplasm
        check(Native950NecromancyRitualExtras.read(player), "Reading the request");
        int[] b = Native950NecromancyStorage.business(player);
        check(b[0] == 4 && b[1] == 0 && "Necroplasm".equals(Native950NecromancyRitualExtras.TYPES[b[2]]), "Request " + Arrays.toString(b));
        Native950Rituals.Ritual necroplasm = row("Lesser necroplasm", 55598), communion = row("Lesser communion", 526);
        check(Native950NecromancyRitualExtras.type(necroplasm) == 5 && Native950NecromancyRitualExtras.type(communion) == 0
                && Native950NecromancyRitualExtras.type(row("Lesser lost things", 57068)) == 4, "Ritual type classes");
        // Preferred rituals count double their Um experience.
        Native950NecromancyRitualExtras.afterRitual(player, necroplasm);
        Native950NecromancyRitualExtras.afterRitual(player, communion);
        Native950NecromancyRitualExtras.afterRitual(player, communion);
        check(held(57066) == 1 && held(57067) == 0, "Finished early");
        Native950NecromancyRitualExtras.afterRitual(player, necroplasm);
        check(held(57066) == 0 && held(57067) == 1, "The fourth ritual did not finish the business");
        double expected = 2 * necroplasm.xp + communion.xp + communion.xp + 2 * necroplasm.xp;
        check(Math.abs(Native950NecromancyStorage.businessXp(player) - expected) < 1e-9, "Business xp " + Native950NecromancyStorage.businessXp(player));
        double x0 = xp();
        check(Native950NecromancyRitualExtras.gaze(player) && Math.abs(xp() - x0 - expected) < 1e-6 && held(57067) == 0, "Gazing did not pay " + expected);
        check(Native950NecromancyStorage.business(player)[0] == 0, "The request was not cleared");
        Native950NecromancyRitualExtras.rolls = com.rs.utils.Utils::random;
        clearInventory(); resetProgress();
    }
}
