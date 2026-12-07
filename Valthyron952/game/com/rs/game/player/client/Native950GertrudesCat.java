package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Gertrude's Cat (round 6), the current west-Varrock version: RS3 wiki
 * <a href="https://runescape.wiki/w/Gertrude%27s_Cat">Gertrude's Cat</a>, its Quick guide,
 * <a href="https://runescape.wiki/w/Transcript:Gertrude%27s_Cat">Transcript:Gertrude's Cat</a> and
 * <a href="https://runescape.wiki/w/Map:Gertrude%27s_Cat">Map:Gertrude's Cat</a>, all read 22 Sep 2026. The
 * Lumber Yard version was removed on 13 February 2023 (quest page, update history) and is not offered.
 *
 * <p><b>Stages are the cache's own.</b> Definition 138 (catalogue key 52) declares varp 2175
 * {started 1, completed 6}. The cache's multi-NPCs place the intermediate values: 759 (Fluffs in the
 * hideout) shows Fluffs 7742 at varp 2175 = 2, 3, 4 and nothing otherwise; 7744 (Fluffs at Gertrude's
 * house) shows her at 5 and 6. So 1 = accepted, 2 = paid the boys (Fluffs appears upstairs), 3 = gave her
 * milk, 4 = fed her the doogle sardine, 5 = reunited her with the kittens (she runs home), 6 = Gertrude's
 * presents received. The jiggling crate is varbit 9677 (varp 2176 bits 0-2): value 1 makes 110054
 * (3194,3411) jiggle, 2 makes 110055 (3196,3411) jiggle, 3-5 make 110056 (3194,3414) jiggle; the wiki:
 * "the crate in which the kittens can be found in is different for every player". The server picks 1-3
 * uniformly (the wiki gives no weights) and saves it in the quest flags.
 *
 * <p><b>Flags</b> (legal rows only): stage 2 may carry {@link #SEEN} (the player tried to pick Fluffs up,
 * which switches Gertrude to her "Fluffs needs a drink" lines); stage 4 carries the crate value 0-3 (0 =
 * the kittens were taken); stage 5 may carry {@link #PRESENTS_OWED} (Gertrude already said she had no room
 * to give, so her "Afterwards" line plays). Anything else is a malformed row handled by
 * {@link Native950QuestStates}.
 *
 * <p><b>Rewards</b> (quest page, re-read): 1 QP, a 1,525 Cooking XP lamp (41352; cache params 58 = 15250,
 * 4242 = 7), a pet kitten of a random colour (1555-1560; wiki "Cat": "Otherwise, players get a kitten of a
 * random colour"), a chocolate cake and a stew. The transcript makes the presents need four free spaces.
 */
public final class Native950GertrudesCat {
    public static final int QUEST_KEY = 52, QUEST_DEFINITION = 138, QUEST_VARP = 2175, CRATE_VARBIT = 9677;
    public static final int STARTED = 1, PAID = 2, MILKED = 3, FED = 4, REUNITED = 5, COMPLETE = 6;
    static final int CRATE_MASK = 3, SEEN = 4, PRESENTS_OWED = 8;
    public static final int GERTRUDE = 780, SHILOP = 781, WILOUGH = 783, FLUFFS = 7742, HIDEOUT_MULTI = 759, HOME_MULTI = 7744;
    public static final int MILK = 1927, BUCKET = 1925, RAW_SARDINE = 327, SARDINE = 325, DOOGLE_LEAVES = 1573, DOOGLE_SARDINE = 1552,
            KITTENS = 13236, COINS = 995, LAMP = 41352, CAKE = 1897, STEW = 2003, COOKING_XP = 1525, PRICE = 100;
    static final int[] PET_KITTENS = {1555, 1556, 1557, 1558, 1559, 1560};
    static final WorldTile GERTRUDE_TILE = new WorldTile(3151, 3410, 0), SHILOP_TILE = new WorldTile(3221, 3434, 0), WILOUGH_TILE = new WorldTile(3221, 3435, 0),
            HIDEOUT_TILE = new WorldTile(3186, 3413, 1), HOME_TILE = new WorldTile(3148, 3411, 0);
    /** {multiloc id, x, y, varbit 9677 value that makes it the jiggling crate}. */
    static final int[][] CRATES = {{110054, 3194, 3411, 1}, {110055, 3196, 3411, 2}, {110056, 3194, 3414, 3}};
    static final int CRATE = 110060, JIGGLING_CRATE = 110061, DOOGLE_BUSH = 31155;
    private static Object verifiedStore;
    private Native950GertrudesCat() { }

    // ---- state -------------------------------------------------------------------------------------
    public static int stage(Player p) { return Native950QuestProgress.stage(p, QUEST_KEY); }
    static int rawFlags(Player p) { return Native950QuestProgress.flags(p, QUEST_KEY); }
    static boolean legal(int s, int f) {
        switch (s) {
            case 0: case STARTED: case MILKED: case COMPLETE: return f == 0;
            case PAID: return f == 0 || f == SEEN;
            case FED: return f >= 0 && f <= CRATE_MASK;
            case REUNITED: return f == 0 || f == PRESENTS_OWED;
            default: return false;
        }
    }
    static boolean valid(Player p) { int s = stage(p), f = rawFlags(p); if (legal(s, f)) return true; Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return false; }
    static int status(int s, int f) { return legal(s, f) ? s >= COMPLETE ? 2 : s > 0 ? 1 : 0 : Native950QuestStates.unsupportedStatus(s); }
    public static int status(Player p) { int s = stage(p), f = rawFlags(p); if (!legal(s, f)) Native950QuestStates.warnOnce(p, QUEST_KEY, s, f); return status(s, f); }
    static int publishedStage(int s, int f) { return legal(s, f) ? s : Native950QuestStates.unsupportedPublished(s, STARTED); }
    /** Varbit 9677: the jiggling crate, only while the kittens are hidden. */
    static int crate(Player p) { return valid(p) && stage(p) == FED ? rawFlags(p) & CRATE_MASK : 0; }
    static boolean at(Player p, int s) { return valid(p) && stage(p) == s; }

    /**
     * QUESTS100 foundation: Gertrude's Cat is a {@link Native950QuestModule}. {@link Native950QuestHooks}
     * dispatches it from the module index (npcIds/objectIds/itemIds); the quest logic below is unchanged.
     */
    static Native950QuestModule registryEntry() {
        return new Native950QuestModule() {
            public int key() { return QUEST_KEY; }
            public int status(Player p) { return Native950GertrudesCat.status(p); }
            public boolean start(Player p) { return Native950GertrudesCat.start(p); }
            public List<String> journal(Player p) { return Native950GertrudesCat.journal(p); }
            public void publish(Player p) { Native950GertrudesCat.publish(p); }
            public void verifyCacheBindings() { Native950GertrudesCat.verifyCacheBindings(); }
            public int[] npcIds() { return new int[]{GERTRUDE, SHILOP, WILOUGH, FLUFFS}; }
            public int[] objectIds() { return new int[]{CRATES[0][0], CRATES[1][0], CRATES[2][0], DOOGLE_BUSH}; }
            public int[] itemIds() { return new int[]{DOOGLE_LEAVES, RAW_SARDINE, LAMP}; }
            public boolean handlesNpc(Player p, NPC n, int option) { return Native950GertrudesCat.handlesNpc(n, option); }
            public void interactNpc(Player p, NPC n, int option) { Native950GertrudesCat.interactNpc(p, n, option); }
            public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return Native950GertrudesCat.acceptsItem(n); }
            public void useItemOnNpc(Player p, NPC n, int slot, int itemId) { Native950GertrudesCat.useItemOnNpc(p, n, slot, itemId); }
            public boolean visible(Player viewer, NPC n) { return Native950GertrudesCat.visible(viewer, n); }
            public boolean acceptsObject(Player p, WorldObject o, int option) { return Native950GertrudesCat.accepts(p, o, option); }
            public void useObject(Player p, WorldObject o, int option) { Native950GertrudesCat.useObject(p, o, option); }
            public boolean matches(WorldObject o, int clickedId, Player p) { return Native950GertrudesCat.matches(o, clickedId, p); }
            public boolean handlesPair(Player p, int a, int b) { return Native950GertrudesCat.handlesPair(a, b); }
            public boolean combine(Player p, int slotA, int idA, int slotB, int idB) { return Native950GertrudesCat.combine(p, slotA, idA, slotB, idB); }
            public boolean handlesItem(Player p, int id, String option) { return Native950GertrudesCat.handlesItem(id, option); }
            public void useInventory(Player p, int slot, int id, String option) { Native950GertrudesCat.useInventory(p, slot, id); }
            public boolean isAuthoredRow(int npcId, int x, int y, int plane) { return Native950GertrudesCat.isAuthoredRow(npcId, x, y, plane); }
            public int populateRegion(int region) { return Native950GertrudesCat.populateRegion(region); }
            public void onLogin(Player p) { Native950GertrudesCat.onLoginGuide(p); }
            public void refreshHelper(Player p) { Native950GertrudesCat.refreshGuide(p); }
            public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, QUEST_KEY); }
            public int[] completedState() { return new int[]{COMPLETE, 0}; }
            public WorldTile devTile() { return new WorldTile(GERTRUDE_TILE.getX() + 1, GERTRUDE_TILE.getY(), 0); }
        };
    }
    static boolean ready(Player p) { return Native950QuestExchange.ready(p); }
    private static boolean start(Player p) {
        if (!ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(QUEST_KEY))) return false;
        verifyCacheBindings(); set(p, STARTED, 0); return true;
    }
    static void set(Player p, int s, int f) { Native950QuestProgress.set(p, QUEST_KEY, s, f); publish(p); refreshGuide(p); }
    static void onLoginGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s > 0 && s < COMPLETE) refreshGuide(p);
    }
    public static void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, QUEST_KEY, Native950GertrudesCat::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p) {
        switch (stage(p)) {
            case STARTED:
                return Native950QuestGuide.Target.npc(SHILOP_TILE, "Find Shilop and Wilough in Varrock Marketplace.", SHILOP, WILOUGH);
            case PAID:
                if (Native950QuestExchange.ordinaryHeld(p, MILK, 1))
                    return Native950QuestGuide.Target.npc(HIDEOUT_TILE, "Give Fluffs a bucket of milk upstairs in the hideout.", FLUFFS);
                return Native950QuestGuide.Target.npc(HIDEOUT_TILE, "Find Fluffs in the hideout south-west of the marketplace.", FLUFFS);
            case MILKED:
                if (Native950QuestExchange.ordinaryHeld(p, DOOGLE_SARDINE, 1))
                    return Native950QuestGuide.Target.npc(HIDEOUT_TILE, "Feed Fluffs the doogle sardine.", FLUFFS);
                return Native950QuestGuide.Target.object(new WorldTile(3154, 3398, 0), DOOGLE_BUSH, "Pick doogle leaves and season a raw sardine for Fluffs.");
            case FED:
                for (int[] row : CRATES)
                    if (jiggling(p, row))
                        return Native950QuestGuide.Target.object(new WorldTile(row[1], row[2], 0), JIGGLING_CRATE, "Search the jiggling crate for the kittens.");
                if (Native950QuestExchange.ordinaryHeld(p, KITTENS, 1))
                    return Native950QuestGuide.Target.npc(HIDEOUT_TILE, "Return the kittens to Fluffs.", FLUFFS);
                return Native950QuestGuide.Target.npc(HIDEOUT_TILE, "Help Fluffs in the hideout.", FLUFFS);
            case REUNITED:
                return Native950QuestGuide.Target.npc(GERTRUDE_TILE, "Collect your presents from Gertrude.", GERTRUDE);
            default:
                return null;
        }
    }
    public static void publish(Player p) {
        if (p == null || p.getVarsManager() == null || Cache.STORE == null) return;
        int value = publishedStage(stage(p), rawFlags(p)), crate = crate(p);
        p.getVarsManager().setVar(QUEST_VARP, value);
        p.getVarsManager().setVarBit(CRATE_VARBIT, crate);
        if (p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive()) {
            p.getRealChannel().write(Native950Packets.varp(QUEST_VARP, value));
            int base = VarBitDefinitions.getClientVarpBitDefinitions(CRATE_VARBIT).baseVar;
            p.getRealChannel().write(Native950Packets.varp(base, p.getVarsManager().getValue(base)));
        }
    }
    /** Kittens dropped, destroyed or otherwise lost while hidden-crate state says "taken" go back into a crate. */
    static void recheckKittens(Player p) {
        if (at(p, FED) && (rawFlags(p) & CRATE_MASK) == 0 && !Native950QuestExchange.owns(p, KITTENS)) set(p, FED, 1 + Utils.random(3));
    }

    // ---- NPCs --------------------------------------------------------------------------------------
    static boolean gertrude(NPC n) { return n != null && n.isNative950() && n.getId() == GERTRUDE && n.getPlane() == 0 && n.getX() >= 3144 && n.getX() <= 3160 && n.getY() >= 3398 && n.getY() <= 3416; }
    static boolean boy(NPC n) { return n != null && n.isNative950() && (n.getId() == SHILOP || n.getId() == WILOUGH) && n.getPlane() == 0 && n.getX() >= 3200 && n.getX() <= 3240 && n.getY() >= 3415 && n.getY() <= 3450; }
    static boolean hideoutFluffs(NPC n) { return n != null && n.isNative950() && n.getId() == FLUFFS && n.getPlane() == 1 && n.getX() >= 3185 && n.getX() <= 3190 && n.getY() >= 3412 && n.getY() <= 3416; }
    static boolean homeFluffs(NPC n) { return n != null && n.isNative950() && n.getId() == FLUFFS && n.getPlane() == 0 && n.getX() >= 3144 && n.getX() <= 3152 && n.getY() >= 3406 && n.getY() <= 3416; }
    /** The cache's multi-NPCs, per viewer: 759 shows hideout Fluffs at varp 2175 = 2..4, 7744 shows home Fluffs at 5..6. */
    static boolean visible(Player viewer, NPC n) {
        if (viewer == null) return true;
        if (hideoutFluffs(n)) { int s = publishedStage(stage(viewer), rawFlags(viewer)); return s >= PAID && s <= FED; }
        if (homeFluffs(n)) { int s = publishedStage(stage(viewer), rawFlags(viewer)); return s >= REUNITED && s <= COMPLETE; }
        return true;
    }
    public static boolean handlesNpc(NPC n, int option) {
        String menu = n == null || !n.isNative950() ? null : n.getNative950MenuOption(option);
        if (gertrude(n) || boy(n)) return option == 1 && "Talk to".equals(menu);
        if (hideoutFluffs(n)) return "Pick-up".equals(menu) || "Stroke".equals(menu) || "Talk to".equals(menu);
        return false;
    }
    static boolean near(Player p, NPC n) {
        return ready(p) && (gertrude(n) || boy(n) || hideoutFluffs(n)) && visible(p, n) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract()
                && p.getPlane() == n.getPlane() && p.withinDistance(n, 2)
                && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new EntityStrategy(n), false) == 0 && !RouteFinder.lastIsAlternative();
    }
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane);
        return npcId == GERTRUDE && GERTRUDE_TILE.matches(t) || npcId == SHILOP && SHILOP_TILE.matches(t) || npcId == WILOUGH && WILOUGH_TILE.matches(t)
                || npcId == FLUFFS && (HIDEOUT_TILE.matches(t) || HOME_TILE.matches(t));
    }
    public static int populateRegion(int region) {
        int count = 0;
        for (Object[] row : new Object[][]{{GERTRUDE, GERTRUDE_TILE}, {SHILOP, SHILOP_TILE}, {WILOUGH, WILOUGH_TILE}, {FLUFFS, HIDEOUT_TILE}, {FLUFFS, HOME_TILE}}) {
            int id = (Integer) row[0]; WorldTile tile = (WorldTile) row[1];
            if (region != tile.getRegionId()) continue;
            verifyCacheBindings();
            boolean exists = false;
            for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == tile.getPlane() && n.withinDistance(tile, 8)) { exists = true; break; }
            if (exists) continue;
            if (!World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1)) throw new IllegalStateException("Gertrude's Cat NPC tile blocked: " + tile);
            NPC npc = NPC.createNative950Diagnostic(id, tile);
            if (Native950AuthoredSources.placeAuthored(npc, null, 0, "gertrudesCat")) count++;
        }
        return count;
    }
    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option) || !near(p, n)) return;
        verifyCacheBindings(); recheckKittens(p); Native950FaceLock.lock(p, n);
        String menu = n.getNative950MenuOption(option);
        if (hideoutFluffs(n)) {
            if ("Talk to".equals(menu)) { n.setNextForceTalk(new ForceTalk("Miaoww")); return; }
            fluffsTouch(p, n, "Pick-up".equals(menu)); return;
        }
        // Every page re-checks reach; every action re-checks its own exact stage, so a line cannot hand anything over twice.
        BooleanSupplier guard = () -> near(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> gertrude(n) ? gertrudeScript(p, n) : boyScript(p, n), guard));
    }

    /** Pick-up and Stroke: {{RSChat}} overheads, then the stage's chat line. */
    private static void fluffsTouch(Player p, NPC n, boolean pickUp) {
        n.setNextForceTalk(new ForceTalk("Hiss!")); p.setNextForceTalk(new ForceTalk("Ouch!"));
        if (!valid(p)) return;
        int s = stage(p);
        if (!pickUp) { p.sendMessage("Perhaps Fluffs wants something - food or drink, maybe?"); return; }
        if (s == PAID) {
            if ((rawFlags(p) & SEEN) == 0) set(p, PAID, SEEN);
            p.sendMessage("Fluffs hisses but clearly wants something - maybe she is thirsty?");
        } else if (s == MILKED) p.sendMessage("Fluffs hisses but clearly wants something - maybe she is hungry too?");
        else if (s == FED) {
            if (Native950QuestExchange.ordinaryHeld(p, KITTENS, 1)) p.sendMessage("Fluffs looks pitifully towards your backpack.");
            else { p.sendMessage("Fluffs seems afraid to leave."); p.sendMessage("Outside you can hear kittens mewing."); }
        }
    }

    // ---- scripts (Transcript:Gertrude's Cat) --------------------------------------------------------
    private static List<Step> gertrudeScript(Player p, NPC n) {
        final int g = n.getId();
        if (!valid(p)) return steps(say(g, "Your saved quest progress is not supported. It has been kept unchanged."));
        switch (stage(p)) {
            case 0: return steps(
                    me("Hello, are you ok?"),
                    say(g, "Do I look ok? Those kids drive me crazy."),
                    say(g, "I'm sorry. It's just that I've lost her."),
                    me("Lost whom?"),
                    say(g, "Fluffs, poor Fluffs. She never hurt anyone."),
                    me("Who's Fluffs?"),
                    say(g, "My beloved feline friend, Fluffs. She's been purring by my side for almost a decade. Please, could you go and search for her while I take care of the children?"),
                    me("What's in it for me?"),
                    say(g, "I'm sorry, I'm too poor to pay you anything, the best I could offer is a warm meal."),
                    say(g, "So, can you help?"),
                    me("Just a meal? It's not the best offer I've had, but I suppose I can help."),
                    say(g, "I suppose I could give you some nice, yummy chocolate cake; maybe even a kitten too, if you seem like a nice sort."),
                    say(g, "Is that something you could be persuaded with?"),
                    // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now (1500:410 stays disarmed, as for every quest here).
                    menu("Gertrude's Cat", labels("Accept Quest", "Not Right Now"),
                            steps(act(() -> Native950QuestRegistry.start(p, QUEST_KEY) ? null : steps(END)),
                                    me("Well, I suppose I could, though I'd need more details."),
                                    say(g, "Really? Thank you so much! I really have no idea where she could be!"),
                                    say(g, "I think my sons, Shilop and Wilough, saw the cat last. They'll be out in the marketplace."),
                                    me("The marketplace? Which one would that be? It would help to know what they get up to, as well."),
                                    say(g, "Really? Well, I generally let them do what they want, so I've no idea exactly what they would be doing. They are good lads, though. I'm sure they are just watching the passers-by in Varrock Marketplace."),
                                    say(g, "Oh, to be young and carefree again!"),
                                    me("Alright then. I'll see what I can do. Two young lads in Varrock Marketplace; I can only hope that there's no school trip passing through when I arrive.")),
                            steps(me("Sorry, I'm too busy to play pet rescue."),
                                    say(g, "Well, okay then. I'll have to find someone else; someone less heartless. It will be on your conscience if a poor kitty is lost in the wilds, though."))));
            case STARTED: return steps(me("Hello Gertrude."), say(g, "Have you seen my poor Fluffs?"), me("I'm afraid not."), say(g, "What about Shilop?"),
                    me("No sign of him either."), say(g, "Hmmm, strange; he should be in Varrock Marketplace."));
            case PAID:
                if ((rawFlags(p) & SEEN) == 0) return steps(me("Hello Gertrude."), say(g, "Hello again, did you manage to find Shilop? I can't keep an eye on him for the life of me."),
                        me("He does seem quite a handful."), say(g, "You have no idea! Did he help at all?"), me("I think so. I'm just going to look now."), say(g, "Thanks again, adventurer."));
                return steps(me("Hello Gertrude."), say(g, "Hello again, did you manage to find Shilop? I can't keep an eye on him for the life of me."),
                        me("He does seem quite a handful."), say(g, "You have no idea! Did he help at all?"), me("Yes, I've found Fluffs!"), say(g, "That's great; where is she?"),
                        me("She's still in Varrock. I think she may be hungry, thirsty or both."),
                        say(g, "Oh dear, oh dear! Maybe she's just hungry. She loves doogle sardines but I'm all out."), me("Doogle sardines?"),
                        say(g, "Yes, raw sardines seasoned with doogle leaves. Unfortunately, I've used all my doogles leaves, but you may find some on the bush out back."),
                        me("What if she is thirsty?"), say(g, "In that case, she'd probably like some milk. A bucketful would tempt her, I'm sure."),
                        me("It seems a rather large amount of milk for one small cat, but I'll give it a try."));
            case MILKED: return steps(me("Hello again."), say(g, "Hello. How's it going? Any luck?"), me("Yes, I've found Fluffs!"), say(g, "Well well, you are clever! Did you bring her back?"),
                    me("Well, that's the thing, she refuses to leave."), say(g, "Oh dear, oh dear! Maybe she's just hungry. She loves doogle sardines but I'm all out."), me("Doogle sardines?"),
                    say(g, "Yes, raw sardines seasoned with doogle leaves. Unfortunately, I've used all my doogles leaves, but you may find some on the bush out back."));
            case FED: return steps(me("Hi!"), say(g, "Hey traveller, did Fluffs eat the sardines?"), me("Yeah, she loved them, but she still won't leave."), say(g, "Well that is strange, there must be a reason."));
            case REUNITED: {
                List<Step> presents = steps(
                        say(g, "I have no real material possessions but I do have kittens. I've cooked you some food too."),
                        me("You're going to give me a kitten? Thanks."),
                        say(g, "I would sell one to my cousin in West Ardougne. I hear there's a rat epidemic there but it's too far for me to travel, what with my boys and all."),
                        say(g, "Oh, by the way, the kitten can live in your backpack but, to ensure it grows, you must take it out, feed it and stroke it often."),
                        act(() -> finish(p, n) ? steps(END) : steps(say(g, "You don't have space to hold all four of my presents. Come back and talk to me again when you do."))));
                if ((rawFlags(p) & PRESENTS_OWED) != 0) return join(steps(me("Hello again. You said something about presents...")), presents);
                return join(steps(me("Hello, Gertrude. Fluffs had run off with her kittens, lost them and I have now returned them to her."),
                        say(g, "Thank you! If you hadn't found her kittens then they would have died out there. I've got some presents for you in thanks for your help."),
                        act(() -> {
                            if (Native950Skilling.canGiveItems(p, presentsFor(PET_KITTENS[0]))) return steps(me("That's ok, I like to do my bit."));
                            if (at(p, REUNITED)) set(p, REUNITED, PRESENTS_OWED);
                            return steps(say(g, "You don't have space to hold all four of my presents. Come back and talk to me again when you do."), END);
                        })), presents);
            }
            default: return afterScript(p, n);
        }
    }

    /** Transcript:Gertrude "Normally": kittens for 100 coins and cat care. The medal, hellcat and Ratcatchers options need state this port does not track. */
    private static List<Step> afterScript(Player p, NPC n) {
        final int g = n.getId();
        List<Step> off = steps(me("No, thank you. I'll be off now."));
        List<Step> food = steps(me("What should I feed my cat?"),
                say(g, "You'll find that most sorts of fish will help keep your cat growing and happy, although I don't think Fluffs liked eels much. As for drink, buckets of milk are the best. Remember, if you don't feed your cat, it is likely to run away - understandable, really."),
                me("Thanks for the advice."), say(g, "Is there anything more you need to know?"));
        List<Step> happy = steps(me("How can I keep my cat happy?"),
                say(g, "You can stroke it, of course. All cats like to be stroked. If you are feeling a bit more energetic you can play with balls of yarn; cats enjoy playing with those."),
                say(g, "I've also heard that skilled craftsmen can make clockwork mice as cat toys. <br>If this all seems a bit too much like effort, remember that a bored cat will run away in search of adventure."),
                me("Thanks for the advice."), say(g, "Is there anything more you need to know?"));
        List<Step> types = steps(me("What sorts of cat are there?"),
                say(g, "Well, you know that a kitten will grow into a cat if you feed and treat it well. You can, however, go a bit far and end up with an overgrown cat."),
                say(g, "I've heard that there are secret methods for training an overgrown cat into a wily cat. You have to keep wily cats on their toes, though, or they can easily become lazy cats. Even more extreme are hellcats; if your cat eats too many hellrats then they turn into one! Luckily, a drink of milk sorts this out."),
                me("Thanks for the advice."), say(g, "Is there anything more you need to know?"));
        // Each advice page ends in "Is there anything more you need to know?" and its own three-way menu.
        food.add(menu("Select an Option", labels("No, thank you. I'll be off now.", "How can I keep my cat happy?", "What sorts of cat are there?"), off, happy, types));
        happy.add(menu("Select an Option", labels("No, thank you. I'll be off now.", "What should I feed my cat?", "What sorts of cat are there?"), off, food, types));
        types.add(menu("Select an Option", labels("No, thank you. I'll be off now.", "How can I keep my cat happy?", "What should I feed my cat on?"), off, happy, food));
        List<Step> kittens = steps(me("Do you have any more kittens?"), act(() -> {
            if (ownsKitten(p)) return steps(say(g, "Aren't you still raising that other kitten? Only once it's fully grown and it no longer needs your attention will I let you have another kitten."));
            List<Step> offer = steps(say(g, "Indeed I have. They are 100 coins each, do you want one?"));
            if (coins(p) < PRICE) { offer.add(me("Oops, looks like I'm a bit short. I'll come back later.")); return offer; }
            offer.add(menu("Select an Option", labels("Accept the offered kitten.", "Don't buy a kitten."),
                    steps(act(() -> buyKitten(p, n) ? steps(box("Gertrude gives you another kitten.")) : steps(me("Oops, looks like I'm a bit short. I'll come back later.")))),
                    steps(me("No thanks."))));
            return offer;
        }));
        List<Step> care = steps(me("Can you tell me how to look after my cat?"), say(g, "I'm so glad you asked. What is it you need to know?"),
                menu("Select an Option", labels("What should I feed my cat?", "How can I keep my cat happy?", "What sorts of cat are there?"), food, happy, types));
        return steps(menu("Choose an option:", labels("Do you have any more kittens?", "Can you tell me how to look after my cat?"), kittens, care));
    }

    private static List<Step> boyScript(Player p, NPC n) {
        final int me = n.getId(), other = me == SHILOP ? WILOUGH : SHILOP;
        if (!valid(p)) return steps(say(me, "Your saved quest progress is not supported. It has been kept unchanged."));
        int s = stage(p);
        if (s == 0) return steps(me("Hello youngster!"), say(me, "I don't talk to strange old people."), me("Hey who you calling old?! And strange?!"),
                say(me, "You obviously. Old, strange and stupid."), me("Whatever."));
        if (s >= REUNITED) return me == SHILOP
                ? steps(me("Hello again."), say(me, "You think you're tough do you?"), me("Pardon?"), say(me, "I can beat anyone up!"), say(WILOUGH, "He can you know."),
                        box("The boy begins to jump around with his fists up. You wonder what sort of desperado he'll grow up to be."))
                : steps(me("Hello again."), say(me, "You think you're tough do you?"), me("Pardon?"), say(me, "I can beat anyone up."), me("Really?"),
                        box("The boy begins to jump around with his fists up. You wonder what sort of desperado he'll grow up to be."));
        if (s == MILKED || s == FED || s == PAID && (rawFlags(p) & SEEN) != 0)
            return steps(me("I've found Fluffs but she won't come back home with me. Any ideas?"),
                    say(me, "None at all. Not that I want that boring thing back, anyway. I prefer dogs to a fat cat, any day."));
        if (s == PAID) return steps(me("Where did you say you saw Fluffs?"),
                say(other, "Weren't you listening? I saw the fleabag in an abandoned house to the south-west of here. It's not too far from the Apothecary."));
        // Stage 1: the negotiation.
        List<Step> pay = steps(me("Okay then, I'll pay, but I'll want you to tell your mother what a nice person I am."), say(other, "What?"),
                me("I'll want you to tell your mother what a nice person I am so she rewards me for this search."), say(other, "It's a deal."),
                act(() -> {
                    if (payBoys(p, n)) return steps(box("You give the lad 100 coins."), me("There you go, now where did you see Fluffs?"),
                            say(SHILOP, "We hide out in an abandoned house to the south-west of here, near the Apothecary. I saw Fluffs running around in there. Well, not so much running as plodding lazily, but you get the idea."),
                            me("Anything else?"), say(WILOUGH, "Well, technically you are trespassing inside there but no-one seems to care."));
                    p.sendMessage("<col=eb2f2f>You can not afford that.</col>");
                    return steps(box("You can not afford that."), me("This is a bit embarrassing - I'll have to get some money first."), say(me, "I'll be waiting."));
                }));
        List<Step> refuse = steps(me("I'm not paying you a thing."),
                say(other, "Okay then, I'll find another way to make money. You only have yourself to blame if I'm forced into a life of crime."));
        List<Step> price = steps(me("What will make you tell me?"), say(me, "Well...now you ask, I am a bit short on cash."), me("How much?"), say(me, "10 coins."),
                say(other, "10 coins?!"), say(other, "I'll handle this."), say(other, "100 coins should cover it."),
                me("100 coins! What sort of expensive things do you need that badly?"), say(other, "Well I don't like chocolate and have you seen how much sweets cost to buy?"),
                me("Why should I pay you then, can you answer that as easily?"),
                say(other, "Obviously you shouldn't pay that much, but I won't help otherwise. I never liked that cat anyway, fussy scratchy thing it is, so what do you say?"),
                menu("Select an Option", labels("I'm not paying you a thing.", "Okay then, I'll pay."), refuse, pay));
        List<Step> threaten = steps(me("Tell me sonny, or I will inform your mum you are criminals."),
                say(me, "W..wh..what?! Y..you wouldn't! Anyway, I'll deny it all and she'll be sure to believe me over some wandering killer like you."),
                me("I'm an upstanding citizen!"), say(other, "I'm her darling boy and you'd have to forget about her rewarding you. Hop it snitch."),
                say(me, "And I'm even more her favourite than he is!"), box("You decide it's best not to aggravate the repulsive boys any more."));
        List<Step> leave = steps(me("Well, never mind, it's Fluffs' loss."), say(me, "I'm sure our mum will get over it."));
        return steps(me("Hello there, I've been looking for you and it's important."),
                say(me, "I didn't mean to take it! I just forgot to pay."),
                me("What? I'm trying to help your mum find some cat called Fluffs."),
                say(me, "Ohh...well, in that case I might be able to help. Fluffs followed me to my super secret hideout, I haven't seen her since. She's probably off eating small creatures somewhere."),
                me("Where is this secret hideout? I really need to find that cat for your mum."),
                say(me, "If I told you that, it wouldn't be a secret. What if I need to escape from the law? I need a hideout."),
                me("From my limited knowledge of the law, they are not usually involved in manhunts for children."),
                say(me, "Well it's still mine anyway, we need a place to relax sometimes. Those two little brothers at the house are just such babies."),
                menu("Select an Option", labels("Tell me sonny, or I will inform your mum you are a pair of criminals.", "What will make you tell me?", "Well never mind, it's Fluffs loss."),
                        threaten, price, leave));
    }

    // ---- transactions ------------------------------------------------------------------------------
    static int coins(Player p) { int held = 0; for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == COINS && Native950QuestExchange.ordinary(i)) held += i.getAmount(); return (int) Math.min(Integer.MAX_VALUE, Math.max(held, Native950MoneyPouch.total(p))); }
    /** 100 coins from the backpack, or from the money pouch when the backpack holds fewer. */
    static boolean payBoys(Player p, NPC n) {
        if (!near(p, n) || !at(p, STARTED)) return false;
        if (Native950QuestExchange.ordinaryHeld(p, COINS, PRICE))
            return Native950QuestExchange.exchange(p, new Item[]{new Item(COINS, PRICE)}, new Item[0], () -> stage(p) << 8 | rawFlags(p), () -> near(p, n) && at(p, STARTED), () -> set(p, PAID, 0));
        long pouch = Native950MoneyPouch.total(p);
        if (pouch < PRICE) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> stage(p) << 8 | rawFlags(p),
                () -> near(p, n) && at(p, STARTED) && Native950MoneyPouch.total(p) == pouch, () -> { p.setMoneyPouchValue(pouch - PRICE); set(p, PAID, 0); });
    }
    static Item[] presentsFor(int kitten) { return new Item[]{new Item(LAMP), new Item(kitten), new Item(CAKE), new Item(STEW)}; }
    /** Gertrude's four presents and the completed stage, together or not at all. */
    static boolean finish(Player p, NPC n) {
        if (!near(p, n) || !at(p, REUNITED)) return false;
        Item[] presents = presentsFor(PET_KITTENS[Utils.random(PET_KITTENS.length)]);
        boolean done = Native950QuestExchange.exchange(p, new Item[0], presents, () -> stage(p) << 8 | rawFlags(p), () -> near(p, n) && at(p, REUNITED), () -> set(p, COMPLETE, 0));
        if (!done) { if (at(p, REUNITED)) set(p, REUNITED, PRESENTS_OWED); return false; }
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, QUEST_KEY);
        return true;
    }
    static boolean ownsKitten(Player p) { for (int id : PET_KITTENS) if (Native950QuestExchange.owns(p, id)) return true; return false; }
    static boolean buyKitten(Player p, NPC n) {
        if (!near(p, n) || status(p) != 2 || ownsKitten(p)) return false;
        Item[] kitten = {new Item(PET_KITTENS[Utils.random(PET_KITTENS.length)])};
        if (Native950QuestExchange.ordinaryHeld(p, COINS, PRICE))
            return Native950QuestExchange.exchange(p, new Item[]{new Item(COINS, PRICE)}, kitten, () -> stage(p), () -> near(p, n) && !ownsKitten(p), () -> { });
        long pouch = Native950MoneyPouch.total(p);
        return pouch >= PRICE && Native950QuestExchange.exchange(p, new Item[0], kitten, () -> stage(p), () -> near(p, n) && !ownsKitten(p) && Native950MoneyPouch.total(p) == pouch,
                () -> p.setMoneyPouchValue(pouch - PRICE));
    }

    // ---- items on Fluffs ---------------------------------------------------------------------------
    public static boolean acceptsItem(NPC n) { return hideoutFluffs(n); }
    public static void useItemOnNpc(Player p, NPC n, int slot, int id) {
        if (!hideoutFluffs(n) || !near(p, n) || slot < 0 || slot >= 28) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        verifyCacheBindings(); recheckKittens(p); Native950FaceLock.lock(p, n);
        int s = valid(p) ? stage(p) : -1;
        if (id == MILK && s == PAID) {
            if (Native950QuestExchange.exchangeSlot(p, slot, MILK, new Item[]{new Item(BUCKET)}, () -> stage(p) << 8 | rawFlags(p), () -> near(p, n) && at(p, PAID), () -> set(p, MILKED, 0)))
                feedScript(p, n, "Progress at least.", "Fluffs laps up the milk greedily. Then she mews at you again.", MILKED);
            return;
        }
        if (id == DOOGLE_SARDINE && s == PAID) { warn(p, "Fluffs doesn't seem to be hungry right now."); return; }
        if (id == DOOGLE_SARDINE && s == MILKED) {
            if (Native950QuestExchange.exchangeSlot(p, slot, DOOGLE_SARDINE, new Item[0], () -> stage(p) << 8 | rawFlags(p), () -> near(p, n) && at(p, MILKED), () -> set(p, FED, 1 + Utils.random(3))))
                feedScript(p, n, "Progress, at least.", "Fluffs devours the doogle sardine greedily. Then she mews at you again.", FED);
            return;
        }
        if ((id == DOOGLE_LEAVES || id == RAW_SARDINE || id == SARDINE) && s == MILKED) {
            String what = id == DOOGLE_LEAVES ? "doogle leaves" : id == RAW_SARDINE ? "raw sardine" : "sardine";
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(FLUFFS, "Hiss!"), me("She seems to be a very fussy cat."),
                    box("Fluffs looks vaguely interested at the " + what + " but doesn't want it. A similar type of food or drink might be worth a try.")), () -> near(p, n)));
            return;
        }
        if (id == KITTENS && s == FED) {
            if (Native950QuestExchange.exchangeSlot(p, slot, KITTENS, new Item[0], () -> stage(p) << 8 | rawFlags(p), () -> near(p, n) && at(p, FED), () -> set(p, REUNITED, 0))) {
                // APPROXIMATED: the fade and the kittens following Fluffs down the ladder are a cutscene; they are narrated.
                p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(FLUFFS, "Purr..."), box("Fluffs has run off home with her offspring.")), () -> true));
            }
            return;
        }
        warn(p, "Fluffs regards you with disdain.");
    }
    private static void feedScript(Player p, NPC n, String reply, String note, int reached) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(FLUFFS, "Mew!"), me(reply), box(note)), () -> valid(p) && stage(p) == reached));
    }
    /** The transcripts' red {{RSFont}} line plus its {{Pop-up}} warning (the pop-up is shown as a message box). */
    private static void warn(Player p, String text) {
        p.sendMessage("<col=eb2f2f>" + text + "</col>");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box(text)), () -> true));
    }

    // ---- crates ------------------------------------------------------------------------------------
    static int[] crateRow(WorldObject o) {
        if (o == null || o.getPlane() != 0) return null;
        for (int[] row : CRATES) if (o.getId() == row[0] && o.getX() == row[1] && o.getY() == row[2]) return row;
        return null;
    }
    static boolean jiggling(Player p, int[] row) { int c = crate(p); return row != null && (row[3] == 3 ? c >= 3 : c == row[3]); }
    /** The doogle bush south of Gertrude's house (wiki "Doogle bush": Pick-leaf, always doogle leaves; Transcript:Doogle bush). */
    static boolean doogleBush(WorldObject o) { return o != null && o.getId() == DOOGLE_BUSH && o.getX() == 3154 && o.getY() == 3398 && o.getPlane() == 0; }
    public static boolean accepts(Player p, WorldObject o, int option) { return option == 1 && (jiggling(p, crateRow(o)) || doogleBush(o)); }
    /** The client draws 110061 for this player's jiggling crate and 110060 for every other; it sends the form it draws. */
    public static boolean matches(WorldObject o, int clickedId, Player p) { int[] row = crateRow(o); return row != null && clickedId == (jiggling(p, row) ? JIGGLING_CRATE : CRATE); }
    public static void useObject(Player p, WorldObject o, int option) {
        int[] row = crateRow(o);
        if (!accepts(p, o, option) || !Native950Mining.inReach(p, o) || !ready(p)) return;
        verifyCacheBindings();
        if (doogleBush(o)) {
            if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(DOOGLE_LEAVES)}, () -> 0, () -> Native950Mining.inReach(p, o), () -> { }))
                p.sendMessage("You pick some doogle leaves.");
            else p.sendMessage("You don't have enough inventory space.");
            return;
        }
        p.sendMessage("You search the crate.");
        if (Native950QuestExchange.owns(p, KITTENS)) return;
        if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(KITTENS)}, () -> stage(p) << 8 | rawFlags(p),
                () -> jiggling(p, row) && Native950Mining.inReach(p, o), () -> set(p, FED, 0))) {
            warn(p, "You find three little kittens but you have no space for them in your backpack.");
            return;
        }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(box("You find three little kittens! You carefully place them in your backpack. This explains why Fluffs is so agitated.")), () -> true));
    }

    // ---- items -------------------------------------------------------------------------------------
    /** Doogle leaves on a raw sardine, either way round (wiki "Doogle sardine": any time, not quest-gated). */
    public static boolean handlesPair(int a, int b) { return a == DOOGLE_LEAVES && b == RAW_SARDINE || a == RAW_SARDINE && b == DOOGLE_LEAVES; }
    public static boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(idA, idB)) return false;
        Item a = p.getInventory().getItem(slotA), b = p.getInventory().getItem(slotB);
        if (a == null || b == null || a.getId() != idA || b.getId() != idB || !Native950QuestExchange.ordinary(a) || !Native950QuestExchange.ordinary(b)) return false;
        verifyCacheBindings();
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(DOOGLE_LEAVES), new Item(RAW_SARDINE)}, new Item[]{new Item(DOOGLE_SARDINE)}, () -> 0,
                () -> p.getInventory().getItem(slotA) == a && p.getInventory().getItem(slotB) == b, () -> { })) return false;
        p.sendMessage("You rub the doogle leaves over the sardine.");
        return true;
    }
    public static boolean handlesItem(int id, String option) { return id == LAMP && "Rub".equalsIgnoreCase(option); }
    /** The quest's Cooking lamp: a fixed 1,525 Cooking XP (no level requirement since 23 July 2018, "Cooking XP lamp (Gertrude's Cat)"). */
    public static boolean useInventory(Player p, int slot, int id) {
        if (id != LAMP) return false;
        if (!ready(p)) return true;
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so the lamp stays unrubbed."); return true; }
        verifyCacheBindings();
        if (Native950QuestExchange.exchangeSlot(p, slot, LAMP, new Item[0], () -> 0, () -> !p.isXpLocked(), () -> p.getSkills().addNative950RewardXp(Skills.COOKING, COOKING_XP)))
            p.sendMessage("The lamp grants you 1,525 Cooking XP.");
        return true;
    }

    // ---- journal -----------------------------------------------------------------------------------
    public static List<String> journal(Player p) {
        if (!valid(p)) return Arrays.asList("This saved quest state is not supported by the current quest implementation.", "It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
        switch (stage(p)) {
            case 0: return Arrays.asList("Talk to Gertrude in her house west of Varrock to start Gertrude's Cat.", "Her cat Fluffs is missing.");
            case STARTED: return Arrays.asList("Gertrude's sons, Shilop and Wilough, saw Fluffs last.", "They are in Varrock Marketplace.");
            case PAID: return Arrays.asList("The boys' hideout is an abandoned house south-west of the marketplace, near the Apothecary.", "Fluffs is upstairs. She seems to want something - maybe she is thirsty?");
            case MILKED: return Arrays.asList("Fluffs drank the milk but still will not leave. Maybe she is hungry too.", "Gertrude says she loves doogle sardines: raw sardines seasoned with doogle leaves from the bush behind her house.");
            case FED: return Arrays.asList("Fluffs ate the doogle sardine but is afraid to leave.", "Kittens can be heard mewing outside. Search the jiggling crate in the ruins east of the hideout and return the kittens to Fluffs.");
            case REUNITED: return Arrays.asList("Fluffs has run home with her kittens.", "Gertrude has four presents for me; I need four free backpack spaces.");
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "Reward: 1 Quest Point, a 1,525 Cooking XP lamp, a kitten, a chocolate cake and a stew.");
        }
    }

    // ---- cache -------------------------------------------------------------------------------------
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestR6Pins.verify();
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY);
        if (q == null || q.id != QUEST_DEFINITION || !"Gertrude's Cat".equals(q.name) || q.miniquest() || q.points != 1 || q.members || q.difficulty != Native950QuestR6Pins.NOVICE
                || q.varps.size() != 1 || !q.varbits.isEmpty() || !Arrays.equals(q.varps.get(0), new int[]{QUEST_VARP, STARTED, COMPLETE})
                || !q.skills.isEmpty() || !q.prerequisites.isEmpty() || q.pointRequirement != 0 || !"1,525 Cooking XP lamp".equals(q.text(7818)))
            throw new IllegalStateException("Gertrude's Cat identity/reward changed");
        if (!Arrays.equals(NPCDefinitions.getNPCDefinitions(HIDEOUT_MULTI).transformTo, new int[]{-1, -1, FLUFFS, FLUFFS, FLUFFS, -1})
                || NPCDefinitions.getNPCDefinitions(HIDEOUT_MULTI).varId != QUEST_VARP
                || !Arrays.equals(NPCDefinitions.getNPCDefinitions(HOME_MULTI).transformTo, new int[]{-1, -1, -1, -1, -1, FLUFFS, FLUFFS, -1})
                || NPCDefinitions.getNPCDefinitions(HOME_MULTI).varId != QUEST_VARP)
            throw new IllegalStateException("Gertrude's Cat stage-bearing multi-NPCs changed");
        VarBitDefinitions crateBit = VarBitDefinitions.getClientVarpBitDefinitions(CRATE_VARBIT);
        if (crateBit.baseVar != 2176 || crateBit.startBit != 0 || crateBit.endBit != 2) throw new IllegalStateException("Kitten crate varbit changed");
        int[][] forms = {{CRATE, JIGGLING_CRATE, CRATE}, {CRATE, CRATE, JIGGLING_CRATE, CRATE}, {CRATE, CRATE, CRATE, JIGGLING_CRATE, JIGGLING_CRATE, JIGGLING_CRATE, CRATE}};
        for (int i = 0; i < CRATES.length; i++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(CRATES[i][0]);
            if (d.configFileId != CRATE_VARBIT || !Arrays.equals(d.transforms, forms[i])) throw new IllegalStateException("Kitten crate multiloc changed " + CRATES[i][0]);
        }
        if (!"Doogle bush".equals(ObjectDefinitions.getObjectDefinitions(DOOGLE_BUSH).name) || !"Pick-leaf".equals(ObjectDefinitions.getObjectDefinitions(DOOGLE_BUSH).options[0]))
            throw new IllegalStateException("Doogle bush changed");
        if (!"Jiggling crate".equals(ObjectDefinitions.getObjectDefinitions(JIGGLING_CRATE).name) || !"Search".equals(ObjectDefinitions.getObjectDefinitions(JIGGLING_CRATE).options[0]))
            throw new IllegalStateException("Jiggling crate changed");
        int[] npcs = {GERTRUDE, SHILOP, WILOUGH, FLUFFS}; String[] names = {"Gertrude", "Shilop", "Wilough", "Fluffs"};
        for (int i = 0; i < npcs.length; i++) if (!names[i].equals(NPCDefinitions.getNPCDefinitions(npcs[i]).name)) throw new IllegalStateException("Gertrude's Cat NPC changed " + npcs[i]);
        if (!Arrays.equals(NPCDefinitions.getNPCDefinitions(FLUFFS).menuOptions, new String[]{"Pick-up", null, "Stroke", "Talk to", null})) throw new IllegalStateException("Fluffs menu changed");
        int[] items = {MILK, BUCKET, RAW_SARDINE, SARDINE, DOOGLE_LEAVES, DOOGLE_SARDINE, KITTENS, COINS, LAMP, CAKE, STEW};
        String[] itemNames = {"Bucket of milk", "Bucket", "Raw sardine", "Sardine", "Doogle leaves", "Doogle sardine", "Three little kittens", "Coins", "Cooking XP lamp", "Chocolate cake", "Stew"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted) throw new IllegalStateException("Gertrude's Cat item changed " + items[i]);
        for (int id : PET_KITTENS) if (!"Pet kitten".equals(Native950CacheItems.definition(id).getName())) throw new IllegalStateException("Pet kitten changed " + id);
        if (Native950CacheItems.definition(LAMP).getCSOpcode(58) != COOKING_XP * 10 || Native950CacheItems.definition(LAMP).getCSOpcode(4242) != Skills.COOKING
                || !"Rub".equals(Native950CacheItems.definition(LAMP).inventoryOptions[0])) throw new IllegalStateException("Gertrude's Cat lamp changed");
        verifiedStore = Cache.STORE;
    }
}
