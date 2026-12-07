package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Four reserved frozen chambers driven by the retail floor ladder: the player picks a floor (1-60,
 * level gate {@code 2*floor-1}, unlocked in order), a complexity (Low/High) and a size
 * (Small/Medium/Large), fights the floor's Daemonheim guardians and claims the wiki floor reward at
 * the dungeon exit. Resource-dungeon entrances award their one-time experience through the same
 * object route.
 */
public final class Native950Dungeoneering {
    private Native950Dungeoneering() { }
    public static final int RING = 15707, TUTOR = 9712, ENTRANCE = 48496, EXIT = 51156;
    public static final int OBJECTIVES = 3;
    /** Ticks a dead owner keeps the chamber while the shared combat service returns them to life. */
    static final int RESPAWN_GRACE_TICKS = 25;
    private static final Object STATE_KEY = new Object();
    // Original DungeonConstants.START_ROOMS: chunk14,624/626/630/632, frozen type0.
    static final int[] ROOM_Y = {4992, 5008, 5040, 5056};
    private static final Player[] ROOM_OWNERS = new Player[ROOM_Y.length];
    private static final Map<NPC, Player> GUARDIAN_OWNERS = new IdentityHashMap<>();
    private static final int[][] GUARDIAN_OFFSETS = {{3, 2}, {7, 2}, {3, 9}};

    public static State state(Player player) {
        if (player == null || !player.isNative950()) throw new IllegalArgumentException("Native950 player required");
        Object prior = player.getTemporaryAttributtes().get(STATE_KEY);
        if (prior instanceof State) return (State) prior;
        State created = new State();
        Object raced = player.getTemporaryAttributtes().putIfAbsent(STATE_KEY, created);
        return raced instanceof State ? (State) raced : created;
    }
    public static int tokens(Player player) { return state(player).tokens; }
    /** Shared currency: Elite Dungeons and Daemonheim save through the same native skill state. */
    static boolean changeTokens(Player player,int delta) {
        State s=state(player);long next=(long)s.tokens+delta;
        if(next<0||next>Integer.MAX_VALUE)return false;
        s.tokens=(int)next;return true;
    }

    public static int completed(Player player) { return state(player).completed; }
    public static Native950DungeoneeringProgress progress(Player player) { return state(player).progress; }
    /** The live run, for the acceptance programs and the world tick; null when no floor is active. */
    static Run run(Player player) { return state(player).run; }
    public static int[] progressSnapshot(Player player) { return state(player).progress.snapshot(); }
    public static void verifyCacheBindings() { Native950DungeoneeringAssets.verifyCacheBindings(); Native950DaemonheimResources.verifyCacheBindings(); Native950DgCompletionUi.verify(); }
    public static boolean handlesItem(int id, String option) {
        return id == RING && ("Open party interface".equals(option) || "Teleport to Daemonheim".equals(option));
    }
    public static boolean item(Player player, int itemId, String option) {
        if (!handlesItem(itemId, option)) return false;
        if (player != null && player.isNative950()) for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item != null && item.getId() == itemId) return handleItem(player, slot, itemId, option);
        }
        return true;
    }
    public static boolean object(Player player, WorldObject object, int option) { return handleObject(player, object, option); }
    public static boolean interrupted(Player player) { State s = state(player); return s.run != null || s.recover; }
    /** Packet-free hydration; the world tick returns interrupted characters before admitting another run. */
    public static void restoreProgress(Player player, int tokens, int completed, boolean interrupted) {
        restoreProgress(player, tokens, completed, interrupted, null);
    }
    /** Version-5 hydration: the ten-int floor/buff/resource-dungeon snapshot is validated, never clamped. */
    public static void restoreProgress(Player player, int tokens, int completed, boolean interrupted, int[] dungeon) {
        State s = state(player);
        if (s.run != null) throw new IllegalStateException("Cannot restore Dungeoneering over a live run");
        s.tokens = Math.max(0, tokens); s.completed = Math.max(0, completed); s.recover = interrupted;
        s.progress = new Native950DungeoneeringProgress();
        if (dungeon != null && dungeon.length > 0) s.progress.restore(dungeon);
    }
    public static WorldTile outside() { return new WorldTile(3452, 3718, 0); }
    public static WorldTile ringDestination() { return new WorldTile(3448, 3699, 0); }
    static WorldTile entry(int room) { return new WorldTile(119, ROOM_Y[room] + 7, 0); }
    static boolean inRoom(WorldTile tile, int room) {
        return tile != null && room >= 0 && room < ROOM_Y.length && tile.getPlane() == 0
                && tile.getX() >= 112 && tile.getX() < 128
                && tile.getY() >= ROOM_Y[room] && tile.getY() < ROOM_Y[room] + 16;
    }
    static boolean inAnyRoom(WorldTile tile) { if (Native950DgFloor.inAnyFloor(tile)) return true; for (int i = 0; i < ROOM_Y.length; i++) if (inRoom(tile, i)) return true; return false; }
    /** True inside this run's space: its generated floor, or its reserved chamber. */
    static boolean inRun(WorldTile tile, Run run) { return run != null && (run.generated != null ? run.generated.contains(tile) : inRoom(tile, run.room)); }
    /** Test fixtures keep the four reserved chambers; ordinary play generates procedural floors. */
    static boolean chambers() { return Boolean.getBoolean("native950.dungeoneering.chambers"); }
    static boolean lobby(WorldTile p) { return p.getPlane() == 0 && p.getX() >= 3438 && p.getX() <= 3470 && p.getY() >= 3690 && p.getY() <= 3730; }
    static boolean usable(Player p) { return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked(); }

    /**
     * The Daemonheim guardian a floor spawns: the table's choice when the running data tree has an
     * authored melee row for it, otherwise the strongest on-theme version below it that it can admit.
     * Returns null only when no version of the floor's theme is usable at all.
     */
    static Native950DungeoneeringData.Monster guardianFor(int floor) {
        Native950DungeoneeringData.Monster preferred = Native950DungeoneeringData.guardianFor(floor);
        if (Native950NpcCombatCatalog.fromRunningCache(preferred.npcId) != null) return preferred;
        int themeIndex = Native950DungeoneeringData.floor(floor).themeIndex;
        Native950DungeoneeringData.Monster best = null;
        for (Native950DungeoneeringData.Monster m : Native950DungeoneeringData.monsters()) {
            if (!m.onTheme(themeIndex) || m.combatLevel > preferred.combatLevel) continue;
            if (Native950NpcCombatCatalog.fromRunningCache(m.npcId) == null) continue;
            if (best == null || m.combatLevel > best.combatLevel) best = m;
        }
        return best;
    }
    /** The Daemonheim guardian id a floor spawns, or -1 when this data tree can admit none. */
    public static int guardianId(int floor) {
        Native950DungeoneeringData.Monster m = guardianFor(floor);
        return m == null ? -1 : m.npcId;
    }
    /** Guardians per run: three for Small, six for Medium, nine for Large. */
    public static int objectivesFor(int size) {
        if (!Native950DungeoneeringRewards.validSize(size)) throw new IllegalArgumentException("Unknown dungeon size");
        return OBJECTIVES * (size + 1);
    }

    public static boolean handlesObject(WorldObject object, int option) {
        if (Native950DgHerblore.handles(object, option)) return true;
        if (Native950DgSmithing.handles(object, option)) return true;
        if (Native950DgCrafting.handles(object, option)) return true;
        if (Native950DgRunecrafting.handles(object, option)) return true;
        if (Native950DgResourceDungeons.handles(object, option)) return true;
        if (Native950DgFloor.handlesObject(object, option)) return true;
        if (Native950DaemonheimResources.handlesObject(object, option)) return true;
        if (object == null || option != 1) return false;
        if (Native950DungeoneeringData.resourceDungeonIndex(object.getId(), object.getX(), object.getY(), object.getPlane()) >= 0)
            return true;
        if (object.getPlane() != 0) return false;
        if (object.getId() == ENTRANCE) return object.getY() == 3722 && (object.getX() == 3445 || object.getX() == 3454);
        if (object.getId() != EXIT || object.getX() != 112) return false;
        for (int y : ROOM_Y) if (object.getY() == y + 2) return true;
        return false;
    }
    /** Invoke after the normal visible-object and route-arrival validation. */
    public static boolean handleObject(Player p, WorldObject object, int option) {
        if (Native950DgHerblore.handles(object, option)) { Native950DgHerblore.fill(p,object); return true; }
        if (Native950DgSmithing.handles(object, option)) { Native950DgSmithing.open(p,object,-1); return true; }
        if (Native950DgCrafting.handles(object, option)) { Native950DgCrafting.open(p,object,-1); return true; }
        if (Native950DgRunecrafting.handles(object, option)) { Native950DgRunecrafting.open(p, object, option, -1); return true; }
        if (Native950DgResourceDungeons.handles(object, option)) { Native950DgResourceDungeons.use(p, object, option); return true; }
        if (Native950DgFloor.handlesObject(object, option)) {
            Native950DgFloor floor = Native950DgFloor.at(object);
            if (usable(p) && floor != null && Native950Mining.current(object) && Native950Mining.inReach(p, object)) floor.handleObject(p, object, option);
            return true;
        }
        if (Native950DaemonheimResources.handlesObject(object, option)) { Native950DaemonheimResources.object(p, object, option); return true; }
        if (!handlesObject(object, option)) return false;
        if (!usable(p) || !Native950Mining.current(object) || !Native950Mining.inReach(p, object)) return true;
        Native950DungeoneeringAssets.verifyCacheBindings();
        int dungeon = Native950DungeoneeringData.resourceDungeonIndex(object.getId(), object.getX(), object.getY(), object.getPlane());
        if (dungeon >= 0) { p.sendMessage(enterResourceDungeon(p, dungeon)); return true; }
        if (object.getId() == ENTRANCE) {
            // Dungeoneering#Making a party: the leader sets party size difficulty and dungeon size at the entrance
            // (the retail Floor Settings screen); the reserved-chamber test fixture keeps the chatbox chain.
            if (chambers()) p.getDialogueManager().startDialogue(new Native950DungeoneeringDialogue());
            else Native950DgPartyUi.openSettings(p);
        }
        else {Run run=state(p).run;if(run!=null&&run.objectives.remaining()==0&&!run.bossDefeated)Native950BDungeoneeringFloorBosses.enter(p,run);else exit(p,true);}
        return true;
    }
    /** Actual paired resource-door travel; discovery is committed only after authoritative arrival. */
    static String enterResourceDungeon(Player p, int index) { return Native950DgResourceDungeons.enter(p,index); }
    public static boolean handlesNpc(NPC npc, int option) {
        if (npc != null && npc.isNative950() && npc.getId() == Native950DgRooms.SMUGGLER && Native950DgFloor.inAnyFloor(npc))
            return "Talk-to".equals(npc.getNative950MenuOption(option)) || "Talk to".equals(npc.getNative950MenuOption(option))
                    || "Trade".equals(npc.getNative950MenuOption(option)) || "Bind setup".equals(npc.getNative950MenuOption(option));
        if (npc != null && npc.isNative950() && npc.getId() == Native950DgRewardsShop.MARMAROS) {
            String label = npc.getNative950MenuOption(option);
            return "Talk to".equals(label) || "Talk-to".equals(label) || "Trade".equals(label);
        }
        return npc != null && npc.isNative950() && npc.getId() == TUTOR && "Talk to".equals(npc.getNative950MenuOption(option));
    }
    public static void interactNpc(Player p, NPC npc, int option) {
        if (!usable(p) || !handlesNpc(npc, option) || npc.hasFinished() || npc.isDead()
                || p.getPlane() != npc.getPlane() || !p.withinDistance(npc, 3) || !World.containsNPC(npc)) return;
        if (npc.getId() == Native950DgRewardsShop.MARMAROS) { Native950DgRewardsShop.open(p, npc); return; }
        if (npc.getId() == Native950DgRooms.SMUGGLER && "Bind setup".equals(npc.getNative950MenuOption(option))) {
            Native950DgFloor floor = Native950DgFloor.of(p);
            if (floor != null && floor.contains(p) && floor.contains(npc)) Native950DgBinds.open(p);
            return;
        }
        if (npc.getId() == Native950DgRooms.SMUGGLER && "Trade".equals(npc.getNative950MenuOption(option))) { Native950DgSmuggler.open(p); return; }
        if (npc.getId() == Native950DgRooms.SMUGGLER) { Native950DgFloor f = Native950DgFloor.of(p); p.sendMessage(f == null ? "Smuggler: Good luck down there." : f.smugglerAdvice()); return; }
        Native950DungeoneeringAssets.verifyCacheBindings();
        NPCDefinitions d = NPCDefinitions.decodeStrict947(TUTOR, Cache.STORE.getIndexes()[18].getFile(TUTOR >>> 7, TUTOR & 127), null);
        if (!Native950DungeoneeringAssets.verifiedTutor(TUTOR, d)) return;
        if (!p.getInventory().containsItem(RING, 1) && p.getEquipment().getRingId() != RING) {
            if (!p.getInventory().hasFreeSlots()) { p.sendMessage("Make room in your backpack and I will give you a ring of kinship."); return; }
            if (!p.getInventory().addItem(RING, 1)) return;
            p.sendMessage("The tutor gives you a ring of kinship. Bring your equipment and food for a solo dungeon.");
        }
        p.getDialogueManager().startDialogue(new Native950DungeoneeringDialogue());
    }
    /** Labels come from the verified950 inventory menu; the clicked slot is checked again here. */
    public static boolean handleItem(Player p, int slot, int itemId, String option) {
        if (itemId != RING || !("Open party interface".equals(option) || "Teleport to Daemonheim".equals(option))) return false;
        if (!usable(p) || slot < 0 || slot >= 28) return true;
        Item live = p.getInventory().getItem(slot);
        if (live == null || live.getId() != RING) return true;
        Native950DungeoneeringAssets.verifyCacheBindings();
        if ("Teleport to Daemonheim".equals(option)) travel(p);
        else if (chambers()) p.getDialogueManager().startDialogue(new Native950DungeoneeringDialogue());
        else Native950DgPartyUi.openParty(p); // the retail party interface (91) in the Minigames window
        return true;
    }

    /** Remembered selection, or the defaults, used by the dialogue and by the short test routes. */
    static String start(Player p) {
        Native950DungeoneeringProgress progress = state(p).progress;
        int level = p.getSkills().getLevelForXp(Skills.DUNGEONEERING);
        int floor = Math.min(progress.lastFloor(), progress.selectableFloors(level));
        int complexity = progress.highComplexityUnlocked() ? progress.lastComplexity()
                : Native950DungeoneeringRewards.COMPLEXITY_LOW;
        return start(p, floor, complexity, progress.lastSize());
    }
    /** Starts one solo floor. Every refusal is a message and leaves no reservation behind. */
    static String start(Player p, int floor, int complexity, int size) {
        if (!chambers()) return startFloor(p, floor, complexity, size, Native950DgParty.members(p), -1, Long.getLong("native950.dungeoneering.seed", System.nanoTime()));
        if (!usable(p) || !lobby(p)) return "Travel to Daemonheim and speak to the tutor or use a dungeon entrance.";
        State s = state(p);
        if (s.run != null || s.recover) return "Finish or leave your current dungeon first.";
        String bindingRefusal=Native950DgBinds.entryRefusal(p);if(bindingRefusal!=null)return bindingRefusal;
        if (p.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";
        if (!Native950DungeoneeringRewards.validFloor(floor) || !Native950DungeoneeringRewards.validComplexity(complexity)
                || !Native950DungeoneeringRewards.validSize(size)) return "That is not a Daemonheim floor.";
        int level = p.getSkills().getLevelForXp(Skills.DUNGEONEERING);
        if (level < Native950DungeoneeringRewards.levelForFloor(floor))
            return "You need Dungeoneering level " + Native950DungeoneeringRewards.levelForFloor(floor)
                    + " to enter floor " + floor + ".";
        if (!s.progress.canSelect(floor, level))
            return "You must complete floor " + s.progress.highestUnlocked() + " before floor " + floor + ".";
        if (complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH && !s.progress.highComplexityUnlocked())
            return "Complete one dungeon at low complexity before choosing high complexity.";
        // Dungeoneering#Dungeon size: "The medium or large size can only be selected with high complexity."
        if (complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW && size != Native950DungeoneeringRewards.SMALL)
            return "Medium and large dungeons can only be run at high complexity.";
        Native950DungeoneeringAssets.verifyCacheBindings();
        Native950DungeoneeringData.Monster guardian = guardianFor(floor);
        if (guardian == null) return "The dungeon guardians are unavailable in this cache.";
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(guardian.npcId);
        if (profile == null || profile.size != guardian.size || !guardian.name.equals(profile.name))
            return "The dungeon guardians are unavailable in this cache.";
        int room = -1;
        for (int i = 0; i < ROOM_Y.length; i++) if (ROOM_OWNERS[i] == null) { room = i; break; }
        if (room < 0) return "All four solo chambers are occupied. Please try again shortly.";
        verifyRoom(room, profile.size);
        for (Player other : World.getPlayers()) if (other != p && inRoom(other, room)) return "That chamber is still occupied. Please try again shortly.";
        Run run = new Run(room, floor, level, complexity, size, guardian.npcId, s.progress.largeFloorXpStacks());
        run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);
        ROOM_OWNERS[room] = p; s.run = run;
        s.progress.rememberSelection(floor, complexity, size);
        try {
            spawnWave(p, run, profile);
            Native950DaemonheimResources.spawn(p, run);
            if(!Native950DgBinds.enter(p)){retire(p,false);return "Make room in your backpack for your bound loadout.";}
            p.getNative950Combat().stop(p); p.getActionManager().forceStop(); p.setRouteEvent(null); p.resetWalkSteps();
            p.setNextWorldTile(entry(room));
            Native950DungeoneeringData.Floor row = Native950DungeoneeringData.floor(floor);
            return "Floor " + floor + " (" + row.theme + "), " + sizeName(size) + ", "
                    + (complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW ? "low" : "high") + " complexity. Defeat "
                    + run.objectives.total + " " + guardian.name.toLowerCase() + "s, then climb the ladder and defeat the floor boss. "
                    + "A clean run pays about " + run.previewXp() + " Dungeoneering experience and "
                    + Native950DungeoneeringRewards.tokens(run.previewXp()) + " tokens.";
        } catch (RuntimeException failure) { retire(p, false); throw failure; }
    }
    /**
     * Starts one generated floor for a party (Dungeoneering#Making a party): every member must be in Daemonheim,
     * free of another dungeon and able to enter the floor ("A floor is only suitable for a dungeon if it is
     * accessible to the entire party"). {@code difficulty} is the party size the floor is built for (-1: all).
     */
    static String startFloor(Player p, int floor, int complexity, int size, List<Player> party, int difficulty, long seed) {
        if (party == null || party.isEmpty() || party.get(0) != p) return "Only the party leader can start the dungeon.";
        if (!Native950DungeoneeringRewards.validFloor(floor) || !Native950DungeoneeringRewards.validComplexity(complexity)
                || !Native950DungeoneeringRewards.validSize(size)) return "That is not a Daemonheim floor.";
        if (complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW && size != Native950DungeoneeringRewards.SMALL)
            return "Medium and large dungeons can only be run at high complexity.";
        if (difficulty < 0) difficulty = party.size();
        if (difficulty < 1 || difficulty > party.size() || party.size() > Native950DgParty.MAX) return "Choose a party size between 1 and your party's size.";
        for (Player m : party) {
            String who = m == p ? "You" : m.getDisplayName();
            if (!usable(m) || !lobby(m)) return m == p ? "Travel to Daemonheim and speak to the tutor or use a dungeon entrance."
                    : who + " must be in Daemonheim to start the dungeon.";
            State s = state(m);
            if (s.run != null || s.recover) return who + " must finish or leave the current dungeon first.";
            if (Native950Instances.of(m) != null) return who + " must leave the current instance first.";
            String bindingRefusal = Native950DgBinds.entryRefusal(m);
            if (bindingRefusal != null) return m == p ? bindingRefusal : who + ": " + bindingRefusal;
            if (m.getNative950Combat() == null) return "Dungeoneering combat is not available yet.";
            if(!Native950DgTasks.prepare(m))return "Your Daemonheim task progress cannot be saved right now.";
            int level = m.getSkills().getLevelForXp(Skills.DUNGEONEERING);
            if (level < Native950DungeoneeringRewards.levelForFloor(floor))
                return (m == p ? "You need" : who + " needs") + " Dungeoneering level " + Native950DungeoneeringRewards.levelForFloor(floor) + " to enter floor " + floor + ".";
            if (!s.progress.canSelect(floor, level))
                return (m == p ? "You must" : who + " must") + " complete floor " + s.progress.highestUnlocked() + " before floor " + floor + ".";
            if (complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH && !s.progress.highComplexityUnlocked())
                return (m == p ? "Complete" : who + " must complete") + " one dungeon at low complexity before choosing high complexity.";
        }
        Native950DungeoneeringAssets.verifyCacheBindings();
        Native950DgBossData.Room boss = Native950DgBossData.select(floor, Native950BossRandom.live());
        Native950DgFloor f = Native950DgFloor.plan(floor, complexity, size, difficulty, seed, party, boss);
        List<Player> started = new ArrayList<>();
        try {
            for (Player m : party) {
                State s = state(m);
                Run run = new Run(-1, floor, m.getSkills().getLevelForXp(Skills.DUNGEONEERING), complexity, size, -1, s.progress.largeFloorXpStacks());
                run.generated = f; run.partySize = party.size();
                run.deathReductionStacks=s.progress.buffStacks(Native950DungeoneeringProgress.BUFF_DEATH_PENALTY);
                run.taskStartingCoins=Native950DgTasks.completedTasks(m)*100;
                s.run = run; started.add(m);
                s.progress.rememberSelection(floor, complexity, size);
                m.getNative950Combat().stop(m); m.getActionManager().forceStop(); m.setRouteEvent(null); m.resetWalkSteps();
            }
            f.install(p, party);
            int allocated = 0;
            for (Player m : new ArrayList<>(party)) {
                if (!f.member(m)) { retire(m, false); m.sendMessage("You could not join the party's dungeon."); continue; }
                if (!Native950DgBinds.enter(m)) m.sendMessage("Make room in your backpack for your bound loadout.");
                // Dungeoneering/Rooms: low complexity allocates armour and weapons to the backpack
                if (complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW) Native950DgStart.allocate(m, new java.util.Random(f.seed * 17 + ++allocated));
            }
            Native950DgSpells.floorStarted(f, p);
        } catch (RuntimeException failure) { for (Player m : started) retire(m, false); f.end(); throw failure; }
        Native950DgPartyUi.refreshMembers(f.members);
        Native950DungeoneeringData.Floor row = Native950DungeoneeringData.floor(floor);
        String text = "Floor " + floor + " (" + row.theme + "), " + sizeName(size) + ", "
                + (complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW ? "low" : "high") + " complexity: "
                + f.layout.rooms().size() + " rooms. Find and defeat the boss, then climb the ladder in its room.";
        for (Player m : f.members) if (m != p) m.sendMessage(text);
        return text;
    }
    static String sizeName(int size) {
        return size == Native950DungeoneeringRewards.SMALL ? "small"
                : size == Native950DungeoneeringRewards.MEDIUM ? "medium" : "large";
    }
    private static void spawnWave(Player p,Run run,Native950NpcCombatProfile profile) {
        if(profile==null)throw new IllegalStateException("Dungeon guardian profile unavailable");
        for(int[] offset:GUARDIAN_OFFSETS){
            if(run.spawned>=run.objectives.total)break;
            NPC npc=NPC.createNative950(run.guardianId,new WorldTile(112+offset[0],ROOM_Y[run.room]+offset[1],0),profile.size);
            run.targets.put(npc,run.spawned++);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            Native950World.getInstance().nativeNpcs().add(npc);p.getNative950Combat().register(npc);
            if(!p.getNative950Combat().supports(npc))throw new IllegalStateException("Dungeon guardian combat admission failed");
            GUARDIAN_OWNERS.put(npc,p);
        }
    }
    static void verifyRoom(int room, int size) {
        WorldTile entry = entry(room); World.getRegion(entry.getRegionId(), true);
        if (!World.isFloorFree(0, entry.getX(), entry.getY(), 1)) throw new IllegalStateException("Dungeon entry is blocked");
        for (int[] offset : GUARDIAN_OFFSETS)
            if (!World.isFloorFree(0, 112 + offset[0], ROOM_Y[room] + offset[1], size)) throw new IllegalStateException("Dungeon guardian footprint is blocked");
        WorldObject exit = World.getRegion(entry.getRegionId()).getObjectWithType(0, 112 & 63, (ROOM_Y[room] + 2) & 63, 10);
        if (exit == null || exit.getId() != EXIT) throw new IllegalStateException("Dungeon exit is unavailable");
    }
    public static String attackRefusal(Player p, NPC npc) {
        if (Native950DgFloor.ownsMonster(npc)) return Native950DgFloor.attackRefusal(p, npc);
        Player owner = GUARDIAN_OWNERS.get(npc);
        if (owner == null) return null;
        Run run = state(owner).run;
        if (owner != p) return "That guardian belongs to another adventurer's solo dungeon.";
        if (run == null || !inRoom(p, run.room) || !inRoom(npc, run.room)) return "You must be inside your solo chamber to fight its guardians.";
        Integer slot = run.targets.get(npc);
        return slot == null || run.objectives.defeated(slot) ? "You have already defeated that guardian." : null;
    }
    /** Called only by the committed native death callback with its damage-credit winner. */
    public static void onNpcDeath(Player p, NPC npc) {
        if (Native950DgFloor.ownsMonster(npc)) { Native950DgFloor.onNpcDeath(p, npc); return; }
        if (p == null || GUARDIAN_OWNERS.get(npc) != p || !usable(p) || npc == null || !npc.isDead()
                || !npc.isNative950DeathVisible() || !World.containsNPC(npc)) return;
        Run run = state(p).run;
        if (run == null || !inRoom(p, run.room) || !inRoom(npc, run.room)) return;
        Integer slot = run.targets.get(npc);
        if (slot == null || !run.objectives.kill(slot)) return;
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        run.corpses.put(npc, Math.max(profile.deathTicks, profile.deathAnimationTicks) + 1);
        p.sendMessage(run.objectives.remaining() == 0 ? "All guardians are defeated. Use the ladder to enter the floor boss chamber."
                : "Dungeon guardians remaining: " + run.objectives.remaining() + ".");
    }
    static void travel(Player p) {
        if (!usable(p)) return;
        Native950DungeoneeringAssets.verifyCacheBindings();
        WorldTile target = ringDestination(); World.getRegion(target.getRegionId(), true);
        if (!World.isFloorFree(target.getPlane(), target.getX(), target.getY(), 1)) { p.sendMessage("The Daemonheim arrival point is unavailable."); return; }
        boolean unfinished = state(p).run != null;
        retire(p, false); stop(p); p.setNextWorldTile(target);
        if (unfinished) p.sendMessage("You leave the dungeon without a completion reward.");
    }
    static void exit(Player p, boolean allowReward) {
        State s=state(p);Run run=s.run;
        if(!usable(p)||run==null||!inRun(p,run)&&!Native950BDungeoneeringFloorBosses.owns(p))return;
        if(allowReward&&!run.bossDefeated&&run.bossReady()){p.sendMessage("Defeat the floor boss before claiming your reward.");return;}
        if(allowReward&&run.generated!=null){Native950DgCompletionUi.request(p);return;}
        if(allowReward)claimReward(p,run);else if(!Native950DgCompletionUi.active(p))p.sendMessage("You leave the dungeon without a completion reward.");
        Native950DgCompletionUi.forget(p);retireCompleted(p);
    }
    static Reward claimReward(Player p,Run run){
        State s=state(p);if(run==null||s.run!=run)return null;
        int floor = run.floor, actualDeaths = run.deaths;
        if (run.deaths > 0 && Native950ArchaeologyRelicEffects.deathless(p)) { run.deaths = 0; p.sendMessage("<col=00ff00>Your death penalty has been ignored due to the relic power within.</col>"); } // BIG8P2 archaeology: Deathless relic
        Reward reward = s.claim(p);
        if(reward!=null)Native950DgTasks.completedFloor(p,run,actualDeaths);
        if(reward!=null)Native950AchievementDungeoneering.completed(p,run,com.rs.utils.Utils.currentTimeMillis()-run.taskStartMillis);
        if (reward == null) return null;
        p.getSkills().addXp(Skills.DUNGEONEERING, reward.xp);
        Native950SkillingPets.dungeon(p, Native950DungeoneeringRewards.baseXp(run.floor, run.level), 1);
        p.sendMessage("Floor " + floor + " complete! " + reward.xp + " Dungeoneering experience and "
                + reward.tokens + " tokens. Total tokens: " + s.tokens + ".");
        if (reward.buffAwarded >= 0)
            p.sendMessage("Floor buff earned: " + Native950DungeoneeringProgress.BUFF_NAMES[reward.buffAwarded] + ".");
        if (reward.themeTokens > 0)
            p.sendMessage("You have completed every floor of that theme: " + reward.themeTokens + " bonus tokens.");
        if (reward.reset) p.sendMessage("Your floor buffs and floor progress have reset.");
        return reward;
    }
    static void retireCompleted(Player p){retire(p,false);stop(p);p.setNextWorldTile(outside());}
    private static void stop(Player p) { if (p.getNative950Combat() != null) p.getNative950Combat().stop(p); p.getActionManager().forceStop(); p.resetWalkSteps(); p.setRouteEvent(null); }
    private static void removeGuardian(NPC npc) {
        GUARDIAN_OWNERS.remove(npc);
        Native950World.getInstance().nativeNpcs().remove(npc);
        if (npc.isNative950() && !npc.hasFinished()) World.removeNative950Npc(npc);
    }
    private static void retire(Player p, boolean recover) {
        State s = state(p); Run run = s.run; s.run = null; s.recover = recover;
        if (run == null) return;
        if (run.generated != null) Native950DgSpells.leave(p, run.generated);
        Native950DgBossLoot.retire(p);
        Native950BDungeoneeringFloorBosses.leave(p);
        Native950DaemonheimResources.retire(p, run);
        Native950DgBinds.retire(p);
        if (run.generated != null) { run.generated.leave(p); Native950DgPartyUi.refreshParty(p); return; }
        if (ROOM_OWNERS[run.room] == p) ROOM_OWNERS[run.room] = null;
        for (NPC npc : new ArrayList<>(run.targets.keySet())) removeGuardian(npc);
    }
    /** World-thread housekeeping: retire corpses before respawn and abort a departed/dead run. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        Native950DgCompletionUi.tick(p);
        if(Native950DgCompletionUi.active(p))return;
        Native950DgResourceDungeons.tick(p);
        Native950DgTasks.tick(p);
        State s = state(p);
        if (s.recover) {
            Native950DaemonheimResources.purge(p);
            if (!p.isDead() && !p.hasFinished()) {
                if (inAnyRoom(p)) { stop(p); p.setNextWorldTile(outside()); }
                else if (p.getNextWorldTile() == null) s.recover = false;
            }
            return;
        }
        Run run = s.run; if (run == null) return;
        if (run.generated != null) run.generated.tick(p);
        if(Native950BDungeoneeringFloorBosses.owns(p)){if(p.isDead())onPlayerDeath(p);else run.respawnGrace=0;return;}
        if (run.generated != null) { floorTick(p, run); return; }
        if (p.hasFinished()) { retire(p, true); return; }
        if (p.isDead()) { onPlayerDeath(p); return; }
        if (run.respawnGrace > 0) {
            // The shared combat service recovers the player in Lumbridge; a death costs 6% of the
            // floor reward, not the run. Return them to the chamber as soon as they are usable.
            if (--run.respawnGrace <= 0) { retire(p, false); p.sendMessage("You did not return to your dungeon in time."); return; }
            if (!usable(p) || p.getNextWorldTile() != null) return;
            stop(p); p.setNextWorldTile(entry(run.room)); run.respawnGrace = 0;
            p.sendMessage("You return to your dungeon. Deaths this floor: " + run.deaths + ".");
            return;
        }
        WorldTile pending = p.getNextWorldTile();
        if (pending != null && !inRoom(pending, run.room) || pending == null && !inRoom(p, run.room)) { retire(p, false); return; }
        Iterator<Map.Entry<NPC, Integer>> dead = run.corpses.entrySet().iterator();
        while (dead.hasNext()) {
            Map.Entry<NPC, Integer> entry = dead.next();
            if (entry.getValue() <= 1) { removeGuardian(entry.getKey()); dead.remove(); }
            else entry.setValue(entry.getValue() - 1);
        }
        if(run.spawned<run.objectives.total&&run.corpses.isEmpty()
                &&run.objectives.remaining()==run.objectives.total-run.spawned){
            spawnWave(p,run,Native950NpcCombatCatalog.fromRunningCache(run.guardianId));
            p.sendMessage("Floor "+run.floor+" wave "+(run.spawned/OBJECTIVES)+" of "+(run.objectives.total/OBJECTIVES)+" begins.");
        }
    }
    /**
     * Generated floor: a member who has left the floor square (teleport, ring, lodestone) abandons it; a death
     * respawns in the starting room through the boss module's respawn hook and is counted once.
     */
    private static void floorTick(Player p, Run run) {
        if (p.hasFinished()) { retire(p, true); return; }
        if (p.isDead()) { onPlayerDeath(p); return; }
        if (run.respawnGrace > 0) { if (!p.isLocked() && p.getNextWorldTile() == null) run.respawnGrace = 0; return; }
        WorldTile pending = p.getNextWorldTile();
        if (run.generated.contains(p) || pending != null && run.generated.contains(pending)) return;
        retire(p, false);
        p.sendMessage("You leave the dungeon without a completion reward.");
    }
    /** A death inside a dungeon costs -6% of the floor reward (four counted), not the run itself. */
    public static void onPlayerDeath(Player p) {
        if (p == null || !p.isNative950()) return;
        State s = state(p); Run run = s.run;
        if (run == null || run.respawnGrace > 0) return;
        if (run.generated != null) {
            Native950DgSpells.onDeath(p, run.generated);
            run.deaths++; run.respawnGrace = 1;
            p.sendMessage("You were defeated on floor " + run.floor + ". Deaths this floor: " + run.deaths
                    + " (-" + (10000-Native950DungeoneeringRewards.deathBasisPoints(Native950ArchaeologyRelicEffects.deathless(p)?0:run.deaths,run.deathReductionStacks))/100 + "% experience).");
            return;
        }
        run.deaths++;
        run.respawnGrace = RESPAWN_GRACE_TICKS;
        p.sendMessage("You were defeated on floor " + run.floor + ". Deaths this floor: " + run.deaths
                + " (-" + (10000-Native950DungeoneeringRewards.deathBasisPoints(Native950ArchaeologyRelicEffects.deathless(p)?0:run.deaths,run.deathReductionStacks))/100 + "% experience).");
    }
    /** Before final capture: committed position cannot remain in an abandoned reserved chamber. */
    public static void onLogout(Player p) {
        if (p == null || !p.isNative950()) return;
        boolean returnOutside = interrupted(p) || inAnyRoom(p);
        Native950DgCompletionUi.forget(p);
        retire(p, false);
        Native950DgParty.onLogout(p);
        if (returnOutside) p.setLocation(outside());
    }
    public static String status(Player p) {
        State s = state(p);
        Native950DungeoneeringProgress progress = s.progress;
        int level = p.getSkills().getLevelForXp(Skills.DUNGEONEERING);
        StringBuilder text = new StringBuilder();
        text.append(s.run == null ? "No dungeon is active." : "Dungeon guardians remaining: " + s.run.objectives.remaining() + ".");
        text.append(" Completed floors: ").append(s.completed).append(". Tokens: ").append(s.tokens).append('.');
        text.append(" Floors available: ").append(progress.selectableFloors(level))
            .append(" of 60. Current progress: ").append(progress.currentProgress())
            .append(". Large Floor XP Boost: +").append(progress.largeFloorXpStacks() * 25).append('%').append('.');
        return text.toString();
    }
    /** Daemonheim Rewards: tokens buy Dungeoneering experience one for one. */
    static String exchangeTokens(Player p, int tokens) {
        return Native950DgExperience.exchange(p,tokens);
    }

    public static final class State {
        private int tokens, completed;
        private boolean recover;
        private Run run;
        private Native950DungeoneeringProgress progress = new Native950DungeoneeringProgress();
        public Native950DungeoneeringProgress progress() { return progress; }
        Reward claim() { return claim(null); }
        Reward claim(Player player) {
            if (run == null || !run.bossDefeated || !run.claimCompletion()) return null;
            int xp = run.finalXp();
            int award = Native950DungeoneeringRewards.tokens(xp) * (player == null ? 1 : Native950LeagueRelics.dgTokenMultiplier(player));
            Native950DungeoneeringProgress.Completion completion = progress.complete(run.floor, run.level);
            long headroom = (long) Integer.MAX_VALUE - tokens;
            int granted = (int) Math.max(0L, Math.min((long) award + completion.themeTokens, headroom));
            tokens += granted; if (completed < Integer.MAX_VALUE) completed++;
            return new Reward(xp, granted, completion.buffAwarded, completion.themeTokens, completion.reset);
        }
    }
    static final class Run {
        final int room, floor, level, complexity, size, guardianId, floorXpStacks;
        final Objectives objectives;
        int spawned, deaths, respawnGrace;boolean bossDefeated;
        Native950DaemonheimResources.Resources resources;
        final Map<NPC, Integer> targets = new IdentityHashMap<>(), corpses = new IdentityHashMap<>();
        /** The generated floor this run belongs to (room is then -1), or null for a reserved chamber run. */
        Native950DgFloor generated;
        int partySize = 1, deathReductionStacks;
        final long taskStartMillis=com.rs.utils.Utils.currentTimeMillis();
        int taskStartingCoins,taskLastLoadout=-1;int[] taskLastBindings;boolean taskCoinsPaid,taskAmmo225;
        private boolean floorClaimed;
        Run(int room, int floor, int level, int complexity, int size, int guardianId, int floorXpStacks) {
            if (room < -1 || room >= ROOM_Y.length) throw new IllegalArgumentException("Unknown dungeon room");
            if (!Native950DungeoneeringRewards.validFloor(floor) || !Native950DungeoneeringRewards.validComplexity(complexity)
                    || !Native950DungeoneeringRewards.validSize(size)) throw new IllegalArgumentException("Invalid dungeon selection");
            this.room = room; this.floor = floor; this.complexity = complexity; this.size = size;
            this.guardianId = guardianId;
            this.level = Native950DungeoneeringRewards.clampLevel(level);
            this.floorXpStacks = Math.max(0, Math.min(Native950DungeoneeringRewards.MAX_FLOOR_XP_STACKS, floorXpStacks));
            objectives = new Objectives(objectivesFor(size));
        }
        /** A generated floor's boss door is always open to its party; a chamber needs its guardians first. */
        boolean bossReady() { return generated != null || objectives.remaining() == 0; }
        /** Exactly-once completion claim. */
        boolean claimCompletion() {
            if (generated == null) return objectives.claim();
            if (floorClaimed) return false;
            floorClaimed = true; return true;
        }
        /** Reward for the run as it stands: every guardian killed counts toward the mobs modifier. */
        int finalXp() {
            if (generated != null)
                return Native950DungeoneeringRewards.finalXp(floor, level, size, complexity, deaths,
                        generated.bonusOpened, generated.layout.bonusCount(), generated.mobsKilled, generated.mobsSpawned,
                        floorXpStacks, partySize, generated.difficulty, deathReductionStacks);
            return Native950DungeoneeringRewards.finalXp(floor, level, size, complexity, deaths,
                    0, 0, objectives.total - objectives.remaining(), objectives.total, floorXpStacks,1,1,deathReductionStacks);
        }
        /** The reward of a clean, death-free clear, quoted when the run starts. */
        int previewXp() {
            return Native950DungeoneeringRewards.finalXp(floor, level, size, complexity, 0,
                    0, 0, objectives.total, objectives.total, floorXpStacks);
        }
    }
    /** Small pure objective ledger: unrelated/replayed deaths and repeated exits cannot award twice. */
    static final class Objectives {
        final int total;
        private int mask;
        private boolean claimed;
        Objectives(){this(OBJECTIVES);}
        Objectives(int total){if(total<1||total>30)throw new IllegalArgumentException("Invalid objective count");this.total=total;}
        boolean defeated(int slot) { return slot >= 0 && slot < total && (mask & 1 << slot) != 0; }
        boolean kill(int slot) { if (slot < 0 || slot >= total || claimed || defeated(slot)) return false; mask |= 1 << slot; return true; }
        int remaining() { return total - Integer.bitCount(mask); }
        boolean claim() { if (claimed || remaining() != 0) return false; claimed = true; return true; }
    }
    static final class Reward {
        final int xp, tokens, buffAwarded, themeTokens;
        final boolean reset;
        Reward(int xp, int tokens, int buffAwarded, int themeTokens, boolean reset) {
            this.xp = xp; this.tokens = tokens; this.buffAwarded = buffAwarded;
            this.themeTokens = themeTokens; this.reset = reset;
        }
    }
}
