package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.network.protocol.modern950.Native950Actions;

import java.lang.reflect.Method;

import static com.rs.game.player.client.Native950QSeaSlug.*;

/**
 * Sea Slug walkthrough (QUESTS10): every Quick-guide step through encrypted client inputs and real engine ticks, in the
 * wiki's order, with the platform walked for real (landing, ladder, the room door, Kennith across his crates, the wall from
 * outside, the crane), a relog after every stage, the fishermen's ladder block, the Firemaking roll pinned both ways,
 * stale/forged inputs, a full backpack at Bailey's torch and at the reward, the completion pipeline, post-quest owners
 * (the NPC transcript table, the light-source owner) and malformed rows. Run:
 * {@code q_run sea-slug com.rs.game.player.client.Native950QSeaSlugAcceptance}.
 */
public final class Native950QSeaSlugAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>7,175 Fishing XP<br>Access to the fishing platform<br>Oyster pearls";
    static final String DAMP = "Your tinderbox is damp from the sea crossing. It won't light here.";
    private static Method stepMethod;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Sea Slug", KEY, t(2717, 3302, 0), k -> {
            Native950QSeaSlug q = module();
            k.check(q != null, "Native950QSeaSlug is the registered implementation of key 94");

            // ---- B. population: 41 authored rows placed once (platform, island, Witchaven home); the standing NPCs are used ----
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 41, HOLGART_PLATFORM_TILE, KENNITH_HOME_TILE);
            k.liveWorld(CAROLINE_TILE, BAILEY_TILE, KENT_TILE);
            k.expectPlacedOnce(CAROLINE, CAROLINE_TILE).expectPlacedOnce(HOLGART, HOLGART_TILE).expectPlacedOnce(BAILEY, BAILEY_TILE)
                    .expectPlacedOnce(KENT, KENT_TILE).expectPlacedOnce(HOLGART_PLATFORM, HOLGART_PLATFORM_TILE).expectPlacedOnce(HOLGART_ISLAND, HOLGART_ISLAND_TILE)
                    .expectPlacedOnce(KENNITH, KENNITH_TILE).expectPlacedOnce(KENNITH, KENNITH_HOME_TILE).expectPlacedOnce(KENT, KENT_HOME_TILE);
            k.check(k.npcs(SEA_SLUG, t(2778, 3282, 0), 20).size() == 17 && k.npcs(SEA_SLUG, t(2778, 3282, 1), 20).size() == 8, "25 sea slugs on the two platform floors");
            k.check(k.npcs(FISHERMAN_1, t(2780, 3282, 0), 20).size() + k.npcs(FISHERMAN_1, t(2780, 3282, 1), 20).size() == 4
                    && k.npcs(FISHERMAN_2, t(2780, 3282, 0), 20).size() + k.npcs(FISHERMAN_2, t(2780, 3282, 1), 20).size() == 4
                    && k.npcs(FISHERMAN_3, t(2780, 3282, 0), 20).size() + k.npcs(FISHERMAN_3, t(2780, 3282, 1), 20).size() == 3, "eleven possessed fishermen");
            NPC caroline = k.npc(CAROLINE, CAROLINE_TILE), holgart = k.npc(HOLGART, HOLGART_TILE), bailey = k.npc(BAILEY, BAILEY_TILE), kent = k.npc(KENT, KENT_TILE);
            NPC platformHolgart = k.npc(HOLGART_PLATFORM, HOLGART_PLATFORM_TILE), islandHolgart = k.npc(HOLGART_ISLAND, HOLGART_ISLAND_TILE);
            NPC kennith = k.npc(KENNITH, KENNITH_TILE), homeKennith = k.npc(KENNITH, KENNITH_HOME_TILE), homeKent = k.npc(KENT, KENT_HOME_TILE);
            WorldObject rowboat = k.object(ROWBOAT, 2720, 3299, 0), wall = k.object(WALL, 2768, 3289, 1), ladder = k.object(LADDER_UP, 2784, 3286, 0),
                    ladderDown = k.object(LADDER_DOWN, 2784, 3286, 1), crane = k.object(CRANE, 2770, 3287, 1);
            int qp = k.questPoints();

            // ---- C. nothing before the start: Holgart's ordinary transcript, the cache forms of an unstarted world ----
            k.mark().talk(holgart).expectTranscript("me: Hello there.").expectLine("beautiful day isn't it").expectStage(0).expectNoReward();
            k.at(2718, 3301, 0).expectForm(rowboat, LEAKY_ROWBOAT).expectVisible(homeKennith, false);
            k.at(2766, 3286, 1).expectVisible(kennith, true);
            k.at(2711, 3285, 0).expectVisible(homeKennith, false);

            // ---- D. start: decline, unmet Firemaking, a walked-away answer, then Accept ----
            talk(k, caroline, "Not Right Now").expectLine("That's a shame.").expectStage(0);
            k.level(Skills.FIREMAKING, 29);
            talk(k, caroline, "Accept Quest").expectRequirementRefusal();
            k.level(Skills.FIREMAKING, 30);
            k.open(caroline); through(k);
            k.expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            talk(k, caroline, "Accept Quest").expectLine("My friend Holgart will take you there.").expectStage(STARTED).expectVar(VARP, STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();
            k.mark(); talk(k, caroline).expectLine("have you any news about my son and his father?").expectStage(STARTED).expectNoReward();

            // ---- E1. Holgart needs swamp paste (2), then takes it (3): the rowboat is repaired on the client ----
            k.expectFails("stage 2 before Holgart is asked", () -> k.expectStage(ASKED_FOR_PASTE));
            talk(k, holgart).expectLine("To fill the holes I'll need some swamp paste.").expectLine("swamps below Lumbridge").expectStage(ASKED_FOR_PASTE).expectVar(VARP, ASKED_FOR_PASTE);
            k.relog();
            k.give(SWAMP_PASTE, 3);
            k.vetoDeletes(() -> { try { talk(k, holgart); } catch (Exception e) { throw new RuntimeException(e); } });
            k.expectStage(ASKED_FOR_PASTE).expectItem(SWAMP_PASTE, 3);
            talk(k, holgart).expectLine("Yes, I have some here.").expectStage(BOAT_FIXED).expectItem(SWAMP_PASTE, 2).expectVar(VARP, BOAT_FIXED);
            k.check(items.contains("You give Holgart the swamp paste."), "the item box 'You give Holgart the swamp paste.' was shown");
            k.tick(3).at(2718, 3301, 0).expectForm(rowboat, FIXED_ROWBOAT);
            k.relog().expectForm(rowboat, FIXED_ROWBOAT);
            k.mark(); talk(k, holgart, "I'm keeping away from there.").expectLine("Fair enough m'hearty.").expectStage(BOAT_FIXED);
            k.check(k.p().getPlane() == 0 && k.p().getX() < 2740, "declining the ride stays in Witchaven");

            // ---- E2. the ride, the ladder and Kennith behind his crates (4), walked for real ----
            talk(k, holgart, "Will you take me there?").expectLine("Of course m'hearty.");
            ride(k, PLATFORM_LANDING, "You arrive at the fishing platform.");
            talk(k, bailey).expectLine("Come inside quickly!").expectLine("this is the start of something... Terrible.").expectStage(BOAT_FIXED);
            outOfBaileysRoom(k);
            k.walkTo(2784, 3285);
            clickHere(k, ladder, "Climb-up"); settle(k);
            k.check(k.p().getPlane() == 1, "the platform ladder climbs to the upper floor before the fishermen care, at " + k.p());
            intoRoom(k);
            k.expectFails("stage 4 before Kennith is found", () -> k.expectStage(FOUND_KENNITH));
            talkHere(k, kennith).expectLine("So he told me to hide here.").expectStage(FOUND_KENNITH).expectVar(VARP, FOUND_KENNITH);
            k.check(k.p().getX() == 2766 && k.p().getY() == 3286 && k.p().getPlane() == 1, "Kennith answered across the stacked crates from inside the room");
            k.relog();
            outOfRoom(k);
            clickHere(k, wall, "Kick"); k.expectMessage("... but nothing interesting happens.").expectStage(FOUND_KENNITH);
            k.walkTo(2784, 3285); clickHere(k, ladderDown, "Climb-down"); settle(k);
            k.check(k.p().getPlane() == 0, "back down the ladder");

            // ---- E3. Holgart sails to Kent's island; Kent (5); back to the platform ----
            talk(k, platformHolgart).expectLine("Come on, we'd better go look for him.");
            ride(k, ISLAND_LANDING, "You arrive on a small island.");
            talk(k, islandHolgart).expectLine("You'd better see if me old matey's okay.").expectStage(FOUND_KENNITH);
            k.expectFails("stage 5 before Kent", () -> k.expectStage(FOUND_KENT));
            talk(k, kent).expectLine("Oh thank Saradomin!").expectLine("A few more minutes and that thing would have full control of your body.")
                    .expectChat("*slooop*", "He pulls a sea slug from under your top.").expectStage(FOUND_KENT).expectVar(VARP, FOUND_KENT);
            k.relog();
            talk(k, kent).expectLine("Oh my, I must get back to shore.").expectStage(FOUND_KENT);
            talk(k, islandHolgart).expectLine("It all sounds pretty creepy.");
            ride(k, PLATFORM_LANDING, "You arrive at the fishing platform.");

            // ---- E4. the fishermen block the ladder without a lit torch (40 life points) ----
            k.walkTo(2784, 3285);
            int before = k.p().getHitpoints();
            clickHere(k, ladder, "Climb-up");
            k.expectChat("You attempt to climb up the ladder.", "The fishermen approach you...", "...and smack you on the head with a fishing rod!").tick(2);
            k.check(k.p().getPlane() == 0 && k.p().getHitpoints() == before - ROD_SMACK, "the smack costs exactly 40 life points and keeps the player below (" + before + " -> " + k.p().getHitpoints() + ")");
            k.p().setHitpoints(k.p().getMaxHitpoints());

            // ---- E5. Bailey (6): heat; the unlit torch; broken glass, damp sticks, dry sticks, the Firemaking roll ----
            k.expectFails("stage 6 before Bailey", () -> k.expectStage(TORCH_GIVEN));
            talk(k, bailey).expectLine("The sea slugs are scared of heat").expectLine("all the wood and flint are damp").expectStage(TORCH_GIVEN).expectItem(UNLIT_TORCH, 1).expectVar(VARP, TORCH_GIVEN);
            k.check(items.contains("Bailey gives you a torch."), "the item box 'Bailey gives you a torch.' was shown");
            talk(k, bailey).expectLine("I'd better find a way to light this torch, and soon.").expectItem(UNLIT_TORCH, 1).expectStage(TORCH_GIVEN);
            k.relog();
            k.pickup(BROKEN_GLASS);
            outOfBaileysRoom(k); k.walkTo(2784, 3288); lootTake(k, DAMP_STICKS);                 // the platform's ropes lie within 7 tiles: the loot window
            k.give(TINDERBOX, 1).use(TINDERBOX, UNLIT_TORCH).expectMessage(DAMP).expectItem(UNLIT_TORCH, 1);
            k.item(UNLIT_TORCH, "Light").expectMessage(DAMP).expectItem(UNLIT_TORCH, 1).expectItem(LIT_TORCH, 0);
            k.use(BROKEN_GLASS, DAMP_STICKS).expectItem(DAMP_STICKS, 0).expectItem(DRY_STICKS, 1).expectItem(BROKEN_GLASS, 1);
            k.level(Skills.FIREMAKING, 29);
            k.item(DRY_STICKS, "Rub-together").expectMessage("You need a Firemaking level of 30 or above.").expectItem(UNLIT_TORCH, 1);
            k.level(Skills.FIREMAKING, 30);
            try {
                Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.99));
                k.item(DRY_STICKS, "Rub-together").expectMessage("the sticks smoke momentarily then die out.").expectItem(UNLIT_TORCH, 1).expectItem(LIT_TORCH, 0);
                Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0));
                k.vetoDeletes(() -> k.item(DRY_STICKS, "Rub-together"));
                k.expectItem(UNLIT_TORCH, 1).expectItem(LIT_TORCH, 0);
                k.item(DRY_STICKS, "Rub-together").expectChat("You rub together the dry sticks and the sticks catch alight.", "You place the smoulding twigs to your torch.", "Your torch lights.")
                        .expectItem(UNLIT_TORCH, 0).expectItem(LIT_TORCH, 1).expectItem(DRY_STICKS, 1).expectStage(TORCH_GIVEN);
                k.item(DRY_STICKS, "Rub-together").expectMessage("The sticks smoke momentarily then die out.").expectItem(LIT_TORCH, 1);
            } finally { Native950BossRandom.overrideForTests(null); }
            talk(k, bailey).expectLine("I've managed to light the torch.").expectStage(TORCH_GIVEN);
            k.relog();

            // ---- E6. past the fishermen (7), Kennith refuses (8), the wall (9), Kennith ready (10), the crane (11) ----
            outOfBaileysRoom(k); k.walkTo(2784, 3285);
            clickHere(k, ladder, "Climb-up"); k.expectMessage("The fishermen seem afraid of your torch."); settle(k);
            k.check(k.p().getPlane() == 1, "the lit torch gets the player up the ladder").expectStage(PAST_FISHERMEN).expectVar(VARP, PAST_FISHERMEN);
            k.relog();
            outOfRoom(k);
            clickHere(k, wall, "Kick"); k.expectMessage("... but nothing interesting happens.").expectStage(PAST_FISHERMEN).expectForm(wall, BADLY_REPAIRED_WALL);
            intoRoom(k);
            talkHere(k, kennith).expectLine("I'm scared of those nasty sea slugs.").expectStage(KENNITH_SCARED).expectVar(VARP, KENNITH_SCARED);
            k.relog();
            outOfRoom(k);
            k.expectFails("the wall broken before it is kicked", () -> k.expectForm(wall, BROKEN_WALL));
            clickHere(k, wall, "Kick");
            k.expectChat("You kick the loose panel.", "The wood is rotten and crumbles away...", "... leaving an opening big enough for Kennith to climb through.")
                    .expectStage(WALL_KICKED).expectVar(VARP, WALL_KICKED).expectForm(wall, BROKEN_WALL);
            k.objectAs(wall, 1, BADLY_REPAIRED_WALL).expectRejected().expectStage(WALL_KICKED);
            k.relog().expectForm(wall, BROKEN_WALL);
            k.walkTo(2769, 3288);
            clickHere(k, crane, "Rotate"); k.expectMessage("You rotate the crane around.").expectStage(WALL_KICKED);
            intoRoom(k);
            talkHere(k, kennith).expectLine("How will I get downstairs?").expectStage(KENNITH_READY).expectVar(VARP, KENNITH_READY);
            k.relog();
            outOfRoom(k); k.walkTo(2769, 3288);
            k.expectFails("Kennith rescued before the crane", () -> k.expectStage(RESCUED));
            clickHere(k, crane, "Rotate");
            through(k);
            k.expectLine("Kennith scrambles through the broken wall...").expectLine("Holgart collect the boy from the crane").expectStage(RESCUED).expectVar(VARP, RESCUED);
            k.check(!Native950QuestScene.active(k.p()), "the crane scene ends with its last box");
            k.at(2766, 3286, 1).expectVisible(kennith, false);
            k.walkTo(2769, 3288); clickHere(k, crane, "Rotate"); k.expectMessage("Maybe I shouldn't be playing with that...");
            k.relog();
            talk(k, bailey).expectLine("I saw you managed to get Kennith off the platform.").expectStage(RESCUED);

            // ---- E7. back to Witchaven; Caroline completes the quest ----
            talk(k, platformHolgart).expectLine("Your turn to return to land now adventurer.");
            ride(k, WITCHAVEN_LANDING, "The boat arrives at Witchaven.");
            k.at(2711, 3285, 0).expectVisible(homeKennith, true);
            k.mark();
            talk(k, caroline).expectLine("Kent's back home now, resting with Kennith.").expectLine("Here, take these Oyster pearls as a reward.");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(OYSTER_PEARLS, 1).expectXp(Skills.FISHING, 7175);
            k.relog().expectVar(1297, qp + 1).expectStatus(2);

            // ---- I/J. post-quest: the transcript table's owners, the family at home, the ferry, no second reward ----
            k.mark(); k.talk(caroline).expectLine("Busy as always looking after Kent and Kennith").expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectNoReward();
            k.mark(); talk(k, homeKennith).expectLine("Thanks again for rescuing me.").expectNoReward();
            k.mark(); k.talk(homeKent).expectLine("I never did get the chance to thank you properly").expectNoReward();
            k.mark(); talk(k, holgart, "Will you take me there?"); ride(k, PLATFORM_LANDING, "You arrive at the fishing platform.");
            k.talk(bailey).expectLine("What brings you back out here?").expectNoReward();
            k.at(2774, 3274, 0); NPC fisher = k.npc(FISHERMAN_1, 2774, 3273, 0);
            try {
                Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0));
                talk(k, fisher).expectLine("His eyes are staring vacantly into space.").expectLine("You are not part of our family...");
            } finally { Native950BossRandom.overrideForTests(null); }
            k.use(LIT_TORCH, fisher).expectChat("The fisherman covers his face.", "He seems afraid of your torch.");
            NPC slug = k.npc(SEA_SLUG, 2781, 3278, 0);
            k.use(LIT_TORCH, slug).expectChat("The sea slug curls up into its shell.", "Nothing interesting happens.");
            before = k.p().getHitpoints();
            k.npc(slug, "Take").expectChat("You pick up the sea slug.", "It sinks its teeth deep into your hand.").tick(2);
            k.check(k.p().getHitpoints() == before - SLUG_BITE, "a sea slug bites for 30 life points (" + before + " -> " + k.p().getHitpoints() + ")");
            talk(k, platformHolgart, "Okay, let's go back."); ride(k, WITCHAVEN_LANDING, "The boat arrives at Witchaven.");
            k.take(LIT_TORCH).give(UNLIT_TORCH, 1).item(UNLIT_TORCH, "Light").expectMessage("You light the unlit torch.").expectItem(LIT_TORCH, 1);
            k.summary("every Quick-guide step walked on the platform in wiki order");
            edges(k, q);
            k.summary("edge rows: torch dropped with a full backpack, walked-away paste hand-over, owed reward claimed once, malformed rows");
        });
    }

    // ================================================================================================ edge kit
    /** Edge rows on the same character, staged server-side (setup only), each driven through real inputs. */
    static void edges(Native950QuestAcceptanceKit k, Native950QSeaSlug q) throws Exception {
        NPC caroline = k.npc(CAROLINE, CAROLINE_TILE), bailey = k.npc(BAILEY, BAILEY_TILE), holgart = k.npc(HOLGART, HOLGART_TILE);
        // H: Bailey's torch with a full backpack lands on the floor beside the player; the stage still moves (Transcript: "dropped to the ground")
        k.stage(FOUND_KENT, 0).at(2766, 3277, 0).clearBackpack().fill(0);
        talk(k, bailey).expectStage(TORCH_GIVEN).expectItem(UNLIT_TORCH, 0);
        k.check(k.groundItemPresent(UNLIT_TORCH), "the torch was dropped to the ground (backpack full)");
        k.unfill().pickup(UNLIT_TORCH).expectItem(UNLIT_TORCH, 1);
        // G: Holgart's paste after walking away from his menu-less lines: nothing moves; then the hand-over from stage 1
        k.stage(STARTED, 0).at(2717, 3305, 0).clearBackpack().give(SWAMP_PASTE, 1);
        k.open(holgart).walkAway().rawChoose(1).expectRejected().expectStage(STARTED).expectItem(SWAMP_PASTE, 1);
        talk(k, holgart).expectLine("you've got some in yer pack.").expectStage(BOAT_FIXED).expectItem(SWAMP_PASTE, 0);
        // H: full backpack at the reward: completed with the reward owed, then claimed from Caroline exactly once
        k.stage(RESCUED, 0).at(2717, 3302, 0).clearBackpack().fill(0);
        int qp = k.questPoints();
        k.mark(); talk(k, caroline);
        k.expectCompleted(qp, REWARD_LINES + "<br>" + q.owedLine(k.p())).expectStage(COMPLETE, 0).expectItem(OYSTER_PEARLS, 0).expectXp(Skills.FISHING, 0);
        k.check(Native950QuestRewards.owed(k.p(), q), "the reward is owed while the backpack is full");
        k.relog().unfill();
        k.mark(); talk(k, caroline).expectLine("Here, take these Oyster pearls").expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(OYSTER_PEARLS, 1).expectXp(Skills.FISHING, 7175);
        k.mark(); k.talk(caroline).expectLine("Busy as always looking after Kent and Kennith").expectNoReward();
        // K: malformed rows
        k.expectMalformedRows(new int[]{13, 0}, new int[]{FOUND_KENT, 1}, new int[]{COMPLETE, 2});
    }

    // ================================================================================================ helpers
    static final java.util.List<String> items = new java.util.ArrayList<>();

    /** Talk to, then every page (item boxes 1189 included) taking the choices in order. */
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k, NPC n, Object... choices) throws Exception {
        waitUnlocked(k); k.open(n); return through(k, choices);
    }
    /** Talk to from where the player stands (no placement): the router's own reach decides (Kennith across his crates). */
    static Native950QuestAcceptanceKit talkHere(Native950QuestAcceptanceKit k, NPC n, Object... choices) throws Exception {
        step(k); k.f.npcClick(n, 1);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.NpcAction && ((Native950Actions.NpcAction) a).option() == 1 && ((Native950Actions.NpcAction) a).index() == n.getIndex(), "decoded Talk to on " + n.getId() + ", got " + a);
        k.tick(k.settle).check(k.conversing(), "Talk to " + n.getId() + " from " + k.p() + " opens a conversation");
        return through(k, choices);
    }
    static Native950QuestAcceptanceKit through(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); }
            else if (face == 1189) {
                items.add(k.f.text(1189, 3)); k.f.cont();
                Native950Actions.Action a = k.decoded();
                k.check(a instanceof Native950Actions.DialogueClickAction && ((Native950Actions.DialogueClickAction) a).interfaceId() == 1189
                        && ((Native950Actions.DialogueClickAction) a).componentId() == 20, "item box Continue decodes as 1189:20, got " + a);
                k.tick(0);
            } else if (face == 1184 || face == 1191 || face == 1186) k.cont();
            else break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    /** Holgart's boat: the scene, the landing, the transcript's arrival box, then free to move. */
    static void ride(Native950QuestAcceptanceKit k, WorldTile to, String box) throws Exception {
        for (int i = 0; i < 12 && !(k.p().matches(to) && k.f.dialogue() == 1186); i++) k.tick(1);
        k.check(k.p().matches(to), "Holgart's boat lands at " + to + ", at " + k.p());
        k.expectFace(1186).expectLine(box).cont().expectNoDialogue();
        k.check(!Native950QuestScene.active(k.p()), "the ride's scene has ended");
        k.f.sync();
    }
    private static void step(Native950QuestAcceptanceKit k) throws Exception {
        waitUnlocked(k);
        if (stepMethod == null) { stepMethod = Native950QuestAcceptanceKit.class.getDeclaredMethod("step"); stepMethod.setAccessible(true); }
        stepMethod.invoke(k);
    }
    /** Player.lock is wall clock (ladders, doors): wait it out as a live player would. */
    /** Take with other items within seven tiles opens the area-loot window (1622); the item's row is clicked there. */
    static void lootTake(Native950QuestAcceptanceKit k, int id) {
        int before = k.p().getInventory().getNumberOf(id);
        k.tryPickup(id);
        java.util.List<com.rs.game.item.floor.FloorItem> rows = Native950AreaLoot.around(k.p());
        int slot = -1;
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).getId() == id) { slot = i; break; }
        k.check(slot >= 0 && rows.size() >= 2, "the loot window lists " + id + " among " + rows.size() + " items");
        k.button(Native950AreaLoot.INTERFACE, 11, 1, slot, id).tick(2).expectItem(id, before + 1);
    }
    static void waitUnlocked(Native950QuestAcceptanceKit k) throws Exception { for (int i = 0; i < 40 && k.p().isLocked(); i++) Thread.sleep(100); }
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) throws Exception { waitUnlocked(k); k.tick(2); waitUnlocked(k); return k.tick(1); }
    /** The object option by the label of the form this client draws, sent from where the player stands (the router walks). */
    static void clickHere(Native950QuestAcceptanceKit k, WorldObject o, String label) throws Exception {
        int form = k.clientForm(o); String[] ops = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(form).options; int op = -1;
        for (int i = 0; ops != null && i < ops.length; i++) if (label.equalsIgnoreCase(ops[i])) op = i + 1;
        k.check(op > 0, "object " + form + " has '" + label + "'");
        step(k); k.f.objectClick(o, op, form);
        Native950Actions.Action a = k.decoded(); final int opt = op;
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).option() == opt && ((Native950Actions.ObjectAction) a).objectId() == form,
                "decoded object option " + op + " on " + form + ", got " + a);
        k.tick(k.settle + 3);
    }
    static boolean routable(Native950QuestAcceptanceKit k, int x, int y) {
        Player p = k.p();
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), 1, new FixedTileStrategy(x, y), false);
        return steps >= 0 && !RouteFinder.lastIsAlternative();
    }
    /** Into Kennith's room on the upper floor through its door (opened from outside when it is shut). */
    static void intoRoom(Native950QuestAcceptanceKit k) throws Exception {
        waitUnlocked(k);
        if (!routable(k, 2766, 3286)) {
            k.walkTo(2767, 3285);
            clickHere(k, k.object(18168, 2767, 3285, 1), "Open"); settle(k);
        }
        k.walkTo(2766, 3286);
    }
    /** Out of Bailey's room (south-west, ground floor) through its door, opened from inside when it is shut. */
    static void outOfBaileysRoom(Native950QuestAcceptanceKit k) throws Exception {
        waitUnlocked(k);
        if (!routable(k, 2769, 3274)) {
            k.walkTo(2767, 3276);
            clickHere(k, k.object(18168, 2768, 3276, 0), "Open"); settle(k);
        }
        k.walkTo(2769, 3274);
    }
    /** Out of the room to the tile east of the badly repaired wall. */
    static void outOfRoom(Native950QuestAcceptanceKit k) throws Exception {
        waitUnlocked(k);
        if (!routable(k, 2769, 3289)) {
            k.walkTo(2766, 3285);
            clickHere(k, k.object(18168, 2767, 3285, 1), "Open"); settle(k);
        }
        k.walkTo(2769, 3289);
    }
}
