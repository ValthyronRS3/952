package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 Smithing - Artisans' Workshop (RS3 wiki "Artisans' Workshop", "Ceremonial sword", "Artisans' Workshop Reward Shop",
 * "Work on Your Artisan" I/II, "Transcript:Egil", "Transcript:Lige Tonweight", fetched 4 Oct 2026), real encrypted input:
 * <ol>
 *   <li>the reward shop rows that were locked on master (Ceremonial Swordsmith, cannons, Sword Orders, Sword Polishing Kit,
 *       outfits) are bought on native 1594 with their prerequisites and respect costs;</li>
 *   <li>Work on Your Artisan (2875) and II (2876) complete from the cache's own completion variables;</li>
 *   <li>Egil's transcript conversation and his cannon exchange;</li>
 *   <li>ceremonial swords: finishing an item in the workshop brings Lige, who hands over a design; the anvil opens interface
 *       1074 (dent sprites by client script 1093, numbers, cooldown, hit types); a perfect iron sword I is rated by Egil
 *       (120% XP, +1% Ceremonial Swordsmith I, one-time 15,000 XP, outfit piece, Lige's sword offer); shattering and the
 *       Sword Polishing Kit.</li>
 * </ol>
 * Fails on master: none of the backends, the conversations, the order, tag 325 or the interface handling exist there.
 */
public final class Native950SmithingSkills15WorkshopAcceptance {
    static int checks;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] inputs = {0};
        Native950World.getInstance().execute(() -> { Native950Smithing.verifyCacheBindings(); inputs[0] = run(); return null; }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS SKILLS15 Artisans' Workshop: " + checks + " checks, " + inputs[0] + " encrypted inputs");
        System.exit(0);
    }
    /** Deterministic RNG: every hit typical, every roll succeeds (nextInt -> 0, except the metal roll -> iron). */
    static final class Rng extends java.util.Random {
        @Override public double nextDouble() { return 0.0; }
        @Override public int nextInt(int bound) { return bound == 6 ? 1 : 0; }
    }
    static WorldObject map(int id, int x, int y) {
        WorldTile t = new WorldTile(x, y, 0); World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) { WorldObject o = World.getRegion(t.getRegionId()).getObjectWithSlot(0, x & 63, y & 63, slot); if (o != null && o.getId() == id) return o; }
        throw new AssertionError("Missing workshop object " + id);
    }
    static int option(NPC n, String want) { for (int i = 1; i <= 5; i++) if (n.getNative950MenuOption(i) != null && n.getNative950MenuOption(i).toLowerCase().startsWith(want)) return i; throw new AssertionError("NPC lacks " + want); }
    static void pick(Native950QuestTestFixture f, int row) { if (Native950OptionSelector.isOpen(f.player)) f.select(row); else f.choose(row); f.run(1); }
    static void conts(Native950QuestTestFixture f, int n) { for (int i = 0; i < n; i++) { f.cont(); f.run(1); } }
    static void talk(Native950QuestTestFixture f, NPC n) { f.input.walking(); f.approachNpc(n); f.npcClick(n, option(n, "talk")); f.run(3); }
    static int scripts(Native950QuestTestFixture f, int id) { int n = 0; for (Native950QuestTestFixture.Frame fr : f.frames) if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && fr.body.length >= 4 && Native950QuestTestFixture.be(fr.body, fr.body.length - 4) == id) n++; return n; }

    static int run() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("aw15", new WorldTile(3042, 3335, 0));
        try {
            f.level(Skills.SMITHING, 99); f.level(Skills.FIREMAKING, 99);
            NPC egil = NPC.createNative950Diagnostic(Native950SmithingWorkshop.EGIL, new WorldTile(3041, 3339, 0)); Native950World.getInstance().addAuthoredNpc(egil, null, 0);
            rewards(f, egil);
            achievements(f);
            cannons(f, egil);
            swords(f, egil);
            return f.inputs;
        } finally { f.close(); }
    }

    static void rewards(Native950QuestTestFixture f, NPC egil) throws Exception {
        Native950SmithingWorkshop.save(f.player, 1_000_000, 0);
        f.input.walking(); f.approachNpc(egil); f.npcClick(egil, option(egil, "rewards")); f.run(4);
        check(Native950SmithingWorkshopUi.current(f.player, Native950SmithingWorkshopUi.view(f.player)), "Egil Rewards opens native 1594");
        check(Native950SmithingWorkshopUi.status(f.player, 8) == 2 && Native950SmithingWorkshopUi.status(f.player, 13) == 2, "Swordsmith II and Royale Cannon locked behind their prerequisites");
        buy(f, 7); check(Native950SmithingWorkshop.unlocked(f.player, 1 << 7) && Native950SmithingWorkshop.respectXp(f.player) == 700_000, "Ceremonial Swordsmith I for 30% respect");
        buy(f, 12); check(Native950SmithingWorkshop.unlocked(f.player, Native950SmithingWorkshop.GOLDEN_CANNON) && Native950SmithingWorkshop.respectXp(f.player) == 200_000, "Golden Cannon for 50% respect");
        check(Native950SmithingWorkshopUi.status(f.player, 13) == 3, "Royale Cannon unlocked by Golden but unaffordable");
        buy(f, 16); check(f.amount(Native950SmithingWorkshop.SWORD_POLISHING_KIT) == 1 && Native950SmithingWorkshop.respectXp(f.player) == 190_000, "Sword Polishing Kit for 1% respect");
        Native950SmithingWorkshopUi.close(f.player);
        Native950SmithingWorkshop.save(f.player, 1_000_000, Native950SmithingWorkshop.saved(f.player)[1]);
        f.input.walking(); f.approachNpc(egil); f.npcClick(egil, option(egil, "rewards")); f.run(4);
        buy(f, 13); check(Native950SmithingWorkshop.unlocked(f.player, Native950SmithingWorkshop.ROYALE_CANNON) && Native950SmithingWorkshop.respectXp(f.player) == 0, "Royale Cannon for 100% after Golden");
        Native950SmithingWorkshopUi.close(f.player);
        System.out.println("PASS rewards: Swordsmith I, Golden/Royale Cannon prerequisites, Sword Polishing Kit on native 1594");
    }
    static void buy(Native950QuestTestFixture f, int row) {
        f.button(1594, 22, 1, row, -1); f.run(1);
        check(Native950SmithingWorkshopUi.view(f.player).pending == row, "Pending reward " + row);
        f.button(1594, 58, 1, -1, -1); f.run(1);
    }

    static void achievements(Native950QuestTestFixture f) {
        Native950AchievementSources.publish(f.player);
        check(!Native950Achievements.complete(f.player, 2875), "Work on Your Artisan incomplete with some rewards");
        Native950SmithingWorkshop.save(f.player, 0, (1 << 16) - 1);
        Native950AchievementSources.publish(f.player);
        check(Native950Achievements.complete(f.player, 2875) && !Native950Achievements.complete(f.player, 2876), "All 16 rewards complete Work on Your Artisan (2875), not II");
        Native950SmithingWorkshop.save(f.player, 0, (1 << 19) - 1);
        Native950AchievementSources.publish(f.player);
        check(Native950Achievements.complete(f.player, 2876), "The three outfits complete Work on Your Artisan II (2876)");
        Native950SmithingWorkshop.save(f.player, 0, (1 << 7) | Native950SmithingWorkshop.GOLDEN_CANNON);
        System.out.println("PASS achievements: Work on Your Artisan I/II from the cache completion variables");
    }

    static void cannons(Native950QuestTestFixture f, NPC egil) throws Exception {
        f.clearInventory(); f.give(Native950SmithingSkills15Swords.DWARF_CANNON, 1);
        talk(f, egil); check(f.dialogue() > 0, "Egil's conversation opens");
        conts(f, 2); pick(f, 4); // Can I change my cannon?
        f.cont(); f.run(1); pick(f, 2); // Gold multicannon.
        check(f.amount(Native950SmithingSkills15Swords.GOLD_CANNON) == 1 && f.amount(Native950SmithingSkills15Swords.DWARF_CANNON) == 0, "Egil converts a dwarf multicannon to gold (Golden Cannon unlocked)");
        f.player.getDialogueManager().finishDialogue(); f.clearInventory(); f.run(1);
        System.out.println("PASS Egil: transcript conversation and cannon exchange");
    }

    static void swords(Native950QuestTestFixture f, NPC egil) throws Exception {
        Native950SmithingSkills15Swords.random = new Rng(); Native950SmithingBoosts.random = new Rng();
        Native950SmithingSkills15Swords.setFlags(f.player, 0);
        WorldObject anvil = map(113262, 3043, 3334);
        // finish a real item in the workshop -> Lige brings an order
        f.clearInventory(); for (Item in : Native950Smithing.recipeFor(1205).consumed()) f.give(in.getId(), in.getAmount()); f.give(2347, 1);
        f.input.walking(); f.approach(anvil); f.run(2);
        check(Native950Smithing.startStation(f.player, anvil, Native950Smithing.recipeFor(1205), 1), "Bronze dagger at a workshop anvil");
        for (int i = 0; i < 200 && f.player.getActionManager().hasSkillWorking(); i++) f.run(1);
        check(f.amount(1205) == 1, "Dagger finished in the workshop");
        NPC lige = Native950SmithingSkills15Swords.lige(f.player);
        check(lige != null && (Native950SmithingSkills15Swords.flags(f.player) & Native950SmithingSkills15Swords.OWED) != 0 && f.said("Lige has some ceremonial sword plans for you!"), "Lige appears with an order");
        talk(f, lige); conts(f, 1);
        Native950SmithingSkills15Swords.Plan plan = Native950SmithingSkills15Swords.carried(f.player);
        check(plan != null && plan.item.getId() == 20560 && plan.pattern == 0 && plan.cooldown == 24, "Lige gives an iron sword design, pattern I, cooldown 24");
        check((Native950SmithingSkills15Swords.flags(f.player) & Native950SmithingSkills15Swords.OWED) == 0, "Order handed over");
        f.player.getDialogueManager().finishDialogue(); f.run(1);
        // anvil click opens 1074
        int before = scripts(f, 1093);
        f.input.walking(); f.approach(anvil); f.run(2); f.objectClick(anvil, 1, anvil.getId()); f.run(2);
        check(Native950SmithingSkills15Swords.view(f.player) != null && f.opened(1477, Native950InventionScreens.HOST, 1074), "Anvil click with plans opens the Ceremonial Sword interface 1074");
        check(scripts(f, 1093) - before == 28, "28 dent cells drawn through client script 1093 (if_setgraphic)");
        check("24".equals(f.text(1074, 15)) && "5".equals(f.text(1074, 126)) && "0".equals(f.text(1074, 142)), "Cooldown 24, plan tip 5, sword tip 0");
        // hammer to the plan: per edge soft,soft,medium,medium,hard,hard,hard+medium
        int[][] seq = {{2, 1}, {2, 2}, {1, 3}, {1, 4}, {0, 5}, {0, 6}, {0, 7}, {1, 7}};
        for (int edge = 0; edge < 2; edge++) for (int[] s : seq) {
            if (Native950SmithingSkills15Swords.view(f.player) == null) break;
            f.button(1074, Native950SmithingSkills15Swords.TYPE_BUTTONS[s[0]], 1, -1, -1);
            f.button(1074, Native950SmithingSkills15Swords.POSITIONS[s[1] + 8 * edge], 1, -1, -1); f.run(1);
        }
        plan = Native950SmithingSkills15Swords.carried(f.player);
        check(plan.perfect() && plan.cooldown == 8 && f.said("This sword is now perfect and requires no more work."), "Sixteen typical hits make the perfect sword with 8 cooldown left: dents=" + java.util.Arrays.toString(plan.dents) + " cooldown=" + plan.cooldown + " view=" + Native950SmithingSkills15Swords.view(f.player));
        check(Native950SmithingSkills15Swords.view(f.player) == null, "Interface closes on a perfect sword");
        check(Native950SmithingSkills15Swords.performance(plan) == 100, "Performance 100%");
        // Egil rates it
        double r0 = f.xp(Skills.SMITHING); f.player.getSkills().addXp(Skills.SMITHING, 100); double rate = (f.xp(Skills.SMITHING) - r0) / 100;
        double xp = f.xp(Skills.SMITHING);
        talk(f, egil); conts(f, 2); pick(f, 3); f.cont(); f.run(1);
        double gained = f.xp(Skills.SMITHING) - xp, expected = (20.0 * 99 * 1.2 * 1.01 + 15_000) * rate;
        check(Native950SmithingSkills15Swords.carried(f.player) == null && f.said("you are awarded 120% of the normal experience"), "Egil rates the sword, plans removed: carried=" + Native950SmithingSkills15Swords.carried(f.player) + " dialogue=" + f.dialogue() + " msgs=" + f.messages().subList(Math.max(0, f.messages().size() - 5), f.messages().size()));
        check(Math.abs(gained - expected) < 0.5, "Perfect sword XP 1980 x 1.2 x 1.01 + one-time 15,000 = " + expected + ", got " + gained);
        check((Native950SmithingSkills15Swords.flags(f.player) & Native950SmithingSkills15Swords.BONUS_100) != 0, "One-time 100% bonus recorded (tag 325)");
        check(f.said("you're also awarded with a piece of the Blacksmith's outfit"), "Outfit piece roll (1/25 on a perfect sword)");
        // Lige's sword offer: main-hand iron ceremonial sword I
        check(f.dialogue() > 0, "Lige offers the sword");
        conts(f, 1); pick(f, 1);
        check(f.amount(20533) == 1, "Iron ceremonial sword I received");
        f.player.getDialogueManager().finishDialogue(); f.run(1);
        // shattering and the polishing kit
        f.clearInventory(); f.give(Native950SmithingWorkshop.SWORD_POLISHING_KIT, 1);
        Item fresh = Native950SmithingSkills15Swords.create(2, 1); f.give(fresh.getId(), 1);
        Native950SmithingSkills15Swords.Plan p2 = new Native950SmithingSkills15Swords.Plan(f.player.getInventory().getItem(Native950SmithingSkills15Swords.slot(f.player)));
        p2.pattern = 1; p2.cooldown = 28; Native950SmithingSkills15Swords.write(p2, 7L);
        f.input.walking(); f.approach(anvil); f.run(2); f.objectClick(anvil, 1, anvil.getId()); f.run(2);
        f.button(1074, Native950SmithingSkills15Swords.TYPE_BUTTONS[0], 1, -1, -1);
        for (int i = 0; i < 3; i++) { f.button(1074, Native950SmithingSkills15Swords.POSITIONS[0], 1, -1, -1); f.run(1); }
        p2 = Native950SmithingSkills15Swords.carried(f.player);
        check(!p2.shattered && p2.dents[0] == 6 && f.amount(Native950SmithingWorkshop.SWORD_POLISHING_KIT) == 0, "Third hard hit (9 > 6) consumes the polishing kit instead of shattering");
        f.button(1074, Native950SmithingSkills15Swords.POSITIONS[0], 1, -1, -1); f.run(1);
        p2 = Native950SmithingSkills15Swords.carried(f.player);
        check(p2.shattered && f.said("The sword shatters!") && Native950SmithingSkills15Swords.performance(p2) == 0, "Without a kit the sword shatters (no experience)");
        System.out.println("PASS ceremonial swords: Lige's order, interface 1074, perfect sword rating and offer, polishing kit, shattering");
    }
}
