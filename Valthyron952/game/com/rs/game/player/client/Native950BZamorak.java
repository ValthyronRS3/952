package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950BZamorakRules.Mode;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * BOSSES10 zamorak (module 152): Zamorak, Lord of Chaos - The Zamorakian Undercity's final encounter.
 *
 * <p>Access (dossier section 2): the dungeon entrance 124285 in Senntisten (1762,1343) and the Elite Dungeon treasure chest
 * 124307 (124308 / upgraded 124309, varbit 44067) at 1764,1337. The Undercity floors, Mefis and Eterna are not native, so
 * the chest's Zamorak teleport ("Freedom Mode", unlocked by Conqueror of Chaos: one full run) is treated as unlocked -
 * the DECISIONS policy for gates on content that does not exist natively (APPROXIMATED, LIMITATIONS.md). Modes: Normal,
 * Story (150,000 LP, 90 % less damage, safe deaths), Hard mode at a chosen enrage (0 % .. 4,000 %, then +100 % per kill at
 * the best above 4,000 %, cap 60,000 %; solo and group best tracked separately).
 *
 * <p>In the instance: the crater rift 124301 (Enter = Infernus, Escape = leave), the Infernus portal 124299 in the east of
 * Infernus (Enter = back, Escape = leave) - the wiki's portal route; the Realm Movement extra action button itself is not
 * bound (LIMIT). The Sword of Edicts ("Check") activates the V edict; the World Guardian's treasure 124310 (Search, Bank)
 * appears after the kill; the outside chest "Search" collects boss loot left behind.
 *
 * <p>Tag 40 slot map (budget 128): slot 0 = ten ints (Native950BZamorakRewards), slot 15 = framework KC record.
 */
final class Native950BZamorak implements Native950BossModule {
    static final String KEY = Native950BZamorakRules.KEY;
    static final int ENTRANCE = 124285, CHEST = 124307, CHEST_PLAIN = 124308, CHEST_UPGRADED = 124309, RIFT = 124301;
    static final WorldTile ENTRANCE_TILE = new WorldTile(1762, 1343, 0), CHEST_TILE = new WorldTile(1764, 1337, 0), OUTSIDE = new WorldTile(1761, 1340, 0);

    final Map<Native950BossInstances.Session, Native950BZamorakFight> runs = new IdentityHashMap<Native950BossInstances.Session, Native950BZamorakFight>();
    final Map<String, int[]> pending = new HashMap<String, int[]>();
    /** Mode and enrage of each live session; survives a world tear-down so onBuilt rebuilds the same encounter. */
    final Map<Native950BossInstances.Session, int[]> choices = new IdentityHashMap<Native950BossInstances.Session, int[]>();
    final Map<Player, Long> prompts = new IdentityHashMap<Player, Long>();
    final Native950BossInstanceSpec spec;

    /** BOSSES10-VIS: ";;nxt boss zamorakfx <role>" plays one wired visual in the caller's encounter (live checks). */
    static {
        try { Native950BossDevCommand.register("zamorakfx", Native950BZamorakVisuals::preview); }
        catch (RuntimeException alreadyRegistered) { /* a second class loader in tests; the first registration serves */ }
    }

    Native950BZamorak() {
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY,
                new WorldTile(Native950BZamorakArena.ARRIVAL.getX() - Native950BZamorakArena.ORIGIN_X, Native950BZamorakArena.ARRIVAL.getY() - Native950BZamorakArena.ORIGIN_Y, 0),
                Native950Instances.Copy.extended(Native950BZamorakArena.SOURCE_CHUNK_X, Native950BZamorakArena.SOURCE_CHUNK_Y,
                    Native950BZamorakArena.WIDTH_CHUNKS, Native950BZamorakArena.HEIGHT_CHUNKS, 0, 0, 0, 0, 0)))
            .arrival(Native950BZamorakArena.ARRIVAL).exit(OUTSIDE).grave(OUTSIDE)
            .maxPlayers(5).timerMaxPlayers(1).practice(false).spawnSpeeds(false).instanceStruct(46270, -1)
            .onBuilt(this::built).onEntered(this::entered).build();
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{Native950BZamorakFight.SWORD}; }
    public int[] objectIds() { return new int[]{ENTRANCE, CHEST, RIFT, Native950BZamorakFight.PORTAL, Native950BZamorakFight.TREASURE}; }

    // ================================================================= runs
    Native950BZamorakFight run(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s == null || !KEY.equals(s.key()) ? null : runs.get(s);
    }
    static Native950BZamorakFight of(Player p) {
        Native950BossModule m = Native950BossRegistry.module(KEY);
        return m instanceof Native950BZamorak ? ((Native950BZamorak) m).run(p) : null;
    }

    void built(Native950BossInstances.Session s) {
        int[] choice = pending.remove(s.owner());
        if (choice == null) choice = choices.get(s);
        if (choice == null) choice = new int[]{Mode.NORMAL.ordinal(), 0};
        choices.put(s, choice);
        Native950BossBattle battle = s.open(Native950BZamorakArena.ALL, Native950BossRandom.live());
        Native950BZamorakFight fight = new Native950BZamorakFight(this, s, battle, Mode.values()[choice[0]], choice[1]);
        runs.put(s, fight);
        fight.build();
        battle.placeObject(Native950BZamorakFight.PORTAL, 10, 0, Native950BZamorakArena.INFERNUS_PORTAL, 0);
    }

    /** "If the boss fight has already started, you will not be able to teleport into the arena." */
    void entered(Player p) {
        Native950BZamorakFight f = run(p);
        if (f == null) return;
        if (f.stage != Native950BZamorakFight.Stage.PREFIGHT && !f.members().isEmpty() && f.startTick >= 0 && !f.participated(p)) {
            p.sendMessage("The fight with Zamorak has already begun.");
            Native950BossInstances.leave(p);
        }
    }

    void start(Player p, Mode mode, int enrage) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return; }
        if (mode == Mode.HARD) {
            int max = Native950BZamorakRules.selectableMax(Math.max(Native950BZamorakRewards.get(p, Native950BZamorakRewards.BEST_SOLO), Native950BZamorakRewards.get(p, Native950BZamorakRewards.BEST_GROUP)));
            if (enrage < 0 || enrage > max) { p.sendMessage("Choose an enrage from 0 to " + max + "."); return; }
            Native950BZamorakRewards.put(p, Native950BZamorakRewards.LAST_ENRAGE, enrage);
        }
        Native950BZamorakRewards.put(p, Native950BZamorakRewards.LAST_MODE, mode.ordinal());
        String owner = p.getUsername().toLowerCase(Locale.ROOT);
        pending.put(owner, new int[]{mode.ordinal(), enrage});
        try { Native950BossInstances.create(p, spec, new Native950BossInstances.Settings()); }
        finally { pending.remove(owner); }
    }

    // ================================================================= menus
    /**
     * BOSSAUTH zamorak: Transcript:The Zamorakian Undercity, "Enter after the first time": the title "WOULD YOU LIKE TO ENTER THE
     * ZAMORAKIAN UNDERCITY?" with Normal mode / Story mode / Enrage mode / Not now; "Enrage mode" opens "an interface ... titled
     * "SELECT AN OPTION" with prompt "Choose initial enrage."" (interface 720, {@link Native950OptionSelector}): "0% enrage",
     * the "Last Used Enrage option" (patch notes 13 Nov 2023), "Select custom enrage" ("Enter the enrage you would like to start
     * at:") and "Cancel". "Join an encounter" is the native stand-in for the retail group system (rejoin the last encounter, else
     * join by name - LIMIT row); the transcript's "(highest cleared + 10%)" row predates the 20 Apr 2026 enrage rework and is not
     * offered.
     */
    static final String ENTER_TITLE = "WOULD YOU LIKE TO ENTER THE ZAMORAKIAN UNDERCITY?", ENRAGE_PROMPT = "Choose initial enrage.",
        CUSTOM_PROMPT = "Enter the enrage you would like to start at:", LEAVE_TITLE = "LEAVE COMPLETELY?";

    void menu(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue(ENTER_TITLE, "Normal mode", "Story mode", "Enrage mode", "Join an encounter", "Not now"); }
            public void run(int face, int component) {
                end();
                if (component == OPTION_1) Native950BZamorak.this.start(p, Mode.NORMAL, 0);
                else if (component == OPTION_2) Native950BZamorak.this.start(p, Mode.STORY, 0);
                else if (component == OPTION_3) enrageMenu(p);
                else if (component == OPTION_4) { if (!Native950BossInstances.rejoin(p, KEY)) Native950BossInstanceUi.joinPrompt(p, KEY); }
            }
            public void finish() { }
        });
    }

    /** The 720 "SELECT AN OPTION" window, "Choose initial enrage." (the chat menu below is only the fallback without a live client). */
    void enrageMenu(Player p) {
        final int last = Native950BZamorakRewards.get(p, Native950BZamorakRewards.LAST_ENRAGE);
        java.util.List<Native950OptionSelector.Row> rows = new java.util.ArrayList<Native950OptionSelector.Row>();
        rows.add(Native950OptionSelector.Row.of("0% enrage", () -> Native950BZamorak.this.start(p, Mode.HARD, 0)));
        rows.add(Native950OptionSelector.Row.of(String.format(Locale.ROOT, "Last used enrage (%,d%%)", last), () -> Native950BZamorak.this.start(p, Mode.HARD, last)));
        rows.add(Native950OptionSelector.Row.of("Select custom enrage", () -> prompt(p)));
        rows.add(Native950OptionSelector.Row.of("Cancel", null));
        if (!Native950OptionSelector.open(p, ENRAGE_PROMPT, rows, Native950OptionSelector.stationary(p))) hardMenu(p);
    }

    /** "LEAVE COMPLETELY?" (Transcript:The Zamorakian Undercity, "Escape with stairs or portal"). */
    void leaveMenu(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue(LEAVE_TITLE, "Yes, I want to leave the Zamorakian Undercity", "Not yet."); }
            public void run(int face, int component) { end(); if (component == OPTION_1) escape(p); }
            public void finish() { }
        });
    }

    void hardMenu(Player p) {
        final int last = Native950BZamorakRewards.get(p, Native950BZamorakRewards.LAST_ENRAGE);
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Zamorak enrage", "Last used enrage (" + last + "%).", "Choose an enrage.", "Cancel."); }
            public void run(int face, int component) {
                end();
                if (component == OPTION_1) Native950BZamorak.this.start(p, Mode.HARD, last);
                else if (component == OPTION_2) prompt(p);
            }
            public void finish() { }
        });
    }

    void prompt(Player p) {
        if (p.getRealChannel() == null) return;
        prompts.put(p, Native950BossClock.now());
        p.getRealChannel().write(Native950Packets.openSub(1477, 750, 1418, true));
        p.getRealChannel().write(Native950Packets.openSub(1418, 2, 1469, true));
        p.getInterfaceManager().registerNativeOpen(1418, 1477, 750);
        p.getInterfaceManager().registerNativeOpen(1469, 1418, 2);
        p.getRealChannel().write(Native950Packets.hideInterface(1477, 748, false));
        p.getRealChannel().write(Native950Packets.runClientScript(110, CUSTOM_PROMPT));   // BOSSAUTH zamorak: the transcript's prompt
    }

    public boolean text(Player p, Native950Actions.StringDialogueAction a) {
        Long opened = prompts.remove(p);
        if (opened == null) return false;   // join prompts belong to sys:boss-instances
        boolean live = a != null && !a.isNameDialogue() && Native950BossClock.now() - opened <= 200 && p.getInterfaceManager().getInterfaceParentId(1469) == ((1418 << 16) | 2);
        if (p.getRealChannel() != null) {
            p.getRealChannel().write(Native950Packets.runClientScript(1548, 9));
            p.getRealChannel().write(Native950Packets.closeSub(1418, 2));
            p.getRealChannel().write(Native950Packets.closeSub(1477, 750));
            p.getRealChannel().write(Native950Packets.hideInterface(1477, 748, true));
            p.getRealChannel().write(Native950Packets.runClientScript(1364));
        }
        p.getInterfaceManager().unregisterNativeOpen(1469);
        p.getInterfaceManager().unregisterNativeOpen(1418);
        if (!live) return true;
        try { start(p, Mode.HARD, Integer.parseInt(a.text().trim())); }
        catch (NumberFormatException bad) { p.sendMessage("Choose an enrage from 0 to " + Native950BZamorakRules.c("enrageSelectableMax") + "."); }
        return true;
    }

    void chestSearch(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Treasure chest", "Collect boss loot.", "Keep the rewards in the chest."); }
            public void run(int face, int component) { end(); if (component == OPTION_1) Native950BZamorakRewards.collect(p); }
            public void finish() { }
        });
    }

    // ================================================================= objects
    static boolean at(WorldTile t, WorldTile u) { return t != null && u != null && t.getX() == u.getX() && t.getY() == u.getY() && t.getPlane() == u.getPlane(); }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null || option < 1 || option > 5) return false;
        switch (o.getId()) {
            case ENTRANCE: return option == 1 && at(o, ENTRANCE_TILE);
            case CHEST: return at(o, CHEST_TILE) && (option <= 3 || option == 4 && Native950BSysEliteDungeons.upgraded(p));
            case RIFT: case Native950BZamorakFight.PORTAL: return option <= 2 && run(p) != null;
            case Native950BZamorakFight.TREASURE: return option <= 2 && run(p) != null;
            default: return false;
        }
    }
    public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && o.getId() == CHEST && (clickedId == CHEST_PLAIN || clickedId == CHEST_UPGRADED) && at(o, CHEST_TILE);
    }

    /** The entrance is a 3x3 loc in the pocket's east wall; its only open neighbours are west and south (cache walk map). */
    public WorldTile approach(Player p, WorldObject o, int option) {
        if (o != null && o.getId() == ENTRANCE && acceptsObject(p, o, option)) return new WorldTile(1761, 1343, 0);
        return null;
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        Native950BZamorakFight f = run(p);
        switch (o.getId()) {
            case ENTRANCE: menu(p); return;
            case CHEST:
                if (option == 1) chestSearch(p);
                else if (option == 2) Native950BSysEliteDungeons.toggle(p);
                else if (option == 3) menu(p);   // Teleport: "Zamorak can be immediately accessed through the teleport option"
                else Native950BSysEliteDungeons.bank(p, false);
                return;
            case RIFT:
                if (option == 2) { leaveMenu(p); return; }   // BOSSAUTH zamorak: "LEAVE COMPLETELY?" first
                String refusal = f.mech.enterRefusal(p);
                if (refusal != null) { p.sendMessage(refusal); return; }
                move(f, p, Native950BZamorakArena.INFERNUS_ARRIVAL);
                f.mech.enterInfernus(p);
                return;
            case Native950BZamorakFight.PORTAL:
                if (option == 2) { leaveMenu(p); return; }
                String stay = f.mech.leaveRefusal(p);
                if (stay != null) { p.sendMessage(stay); return; }
                move(f, p, Native950BZamorakArena.ARRIVAL);
                return;
            case Native950BZamorakFight.TREASURE:
                if (option == 1) Native950BZamorakRewards.collect(p); else p.getBank().openBank();
                return;
            default:
        }
    }

    void move(Native950BZamorakFight f, Player p, WorldTile source) {
        WorldTile to = f.tile(source);
        if (f.fight != null && !f.fight.npc().isDead()) f.fight.relocate(p, to, Native950BossFight.Relocate.TELEPORT);
        else p.setNextWorldTile(to);
    }

    void escape(Player p) {
        Native950BZamorakFight f = run(p);
        if (f != null) f.mech.forget(p);
        Native950BossInstances.leave(p);
    }

    // ================================================================= NPCs
    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == Native950BZamorakFight.SWORD && option == 1 && run(p) != null; }
    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        p.sendMessage(run(p).mech.useSword(p));
    }

    // ================================================================= lifecycle
    public WorldTile graveTile(Player p) { return run(p) == null ? null : new WorldTile(OUTSIDE); }
    public String safeDeath(Player p) { Native950BZamorakFight f = run(p); return f != null && f.mode == Mode.STORY ? "Dying in story mode is a safe death." : null; }
    public void onPlayerDeath(Player p) { Native950BZamorakFight f = run(p); if (f != null) f.mech.forget(p); }
    public void onLogout(Player p) { prompts.remove(p); Native950BZamorakFight f = run(p); if (f != null) f.mech.forget(p); }
    public void worldTick() {
        for (java.util.Iterator<Map.Entry<Native950BossInstances.Session, Native950BZamorakFight>> it = runs.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Native950BossInstances.Session, Native950BZamorakFight> e = it.next();
            if (e.getKey().instance().released() || e.getValue().battle.closed()) it.remove();
        }
        choices.keySet().removeIf(s -> s.instance().released());
    }
    public void worldCleared() { runs.clear(); pending.clear(); prompts.clear(); }
    /**
     * BOSSAUTH zamorak: Native950BZamorakRewards.completed prints the transcript's own line ("You have killed [number] Zamorak,
     * Lord of Chaos in solo mode.") with the solo/group counts; the framework's generic "Your ... kill count is" line was a
     * second, non-transcript KC line on master.
     */
    public String killCountMessage(Player p, int count, boolean hardMode) { return ""; }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) { Native950BZamorakFight f = run(p); return f == null ? "no Zamorak encounter" : f.describe() + " " + f.mech.snapshot(); }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BZamorakRules.bands();
        Native950BZamorakRewards.rows();
        if (!Native950BossAreas.floorFree(Native950BZamorakArena.BOSS_HOME, 5)) throw new IllegalStateException("Zamorak home footprint blocked");
        for (WorldTile t : Native950BZamorakArena.PADS) if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Zamorak pad blocked " + t);
        for (WorldTile t : Native950BZamorakArena.SYMBOLS) if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Infernus symbol blocked " + t);
        for (WorldTile t : Native950BZamorakArena.LAST_RUNES) if (!Native950BossAreas.floorFree(t, 5)) throw new IllegalStateException("Phase-7 rune blocked " + t);
        if (!Native950BossAreas.floorFree(Native950BZamorakArena.LAST_BOSS, 5)) throw new IllegalStateException("Phase-7 Zamorak tile blocked");
        for (WorldTile t : new WorldTile[]{Native950BZamorakArena.ARRIVAL, Native950BZamorakArena.INFERNUS_ARRIVAL, Native950BZamorakArena.INFERNUS_PORTAL,
            Native950BZamorakArena.WITCH, Native950BZamorakArena.DEMON_SPAWN, Native950BZamorakArena.LAST_ARRIVAL, Native950BZamorakArena.LAST_DEMON, OUTSIDE})
            if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Zamorak encounter tile blocked " + t);
    }
}
