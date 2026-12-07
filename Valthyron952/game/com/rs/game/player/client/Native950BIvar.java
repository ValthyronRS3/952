package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.Arrays;
import java.util.List;

/**
 * Ivar, King of Bones (Havenhythe Hollow Hill). The fight stands inside the bone enclosure, north of bone pile 136533
 * at 3644,1635. Jump over opens Public / Private; the other cache options enter the same routes. The grave is the tile
 * south of the pile. Exit object 136534 is not placed on this map.
 *
 * <p>Tag-40 budget 128 (module table id 215). Slot map unused this pass.
 */
final class Native950BIvar implements Native950BossModule {
    static final String KEY = "ivar";
    static final int BOSS = 32622, TALK = 32623, PILE = 136533, QUEST = 364, STRUCT = 15429;
    /** Interior of the enclosure, north of the pile and south of the bone throne at 3644,1655. Footprint is clear. */
    static final WorldTile HOME = new WorldTile(3644, 1646, 0);
    /** Just north of the pile, inside the enclosure. */
    static final WorldTile ARRIVAL = new WorldTile(3645, 1637, 0);
    /** Wiki grave: south of the bone pile. War's Retreat lands here. */
    static final WorldTile OUTSIDE = new WorldTile(3644, 1634, 0);
    static final WorldTile PILE_TILE = new WorldTile(3644, 1635, 0);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(3638, 1636, 3656, 1656, 0);
    private static final Native950BossEntrances.Kind[] KINDS = {
        Native950BossEntrances.Kind.CUSTOM,
        Native950BossEntrances.Kind.ENTER_PUBLIC,
        Native950BossEntrances.Kind.START_PRIVATE,
        Native950BossEntrances.Kind.JOIN_PRIVATE,
        Native950BossEntrances.Kind.REJOIN_PRIVATE
    };
    private static final Native950BossEntrances.Entrance[] ENTRANCES = {
        new Native950BossEntrances.Entrance(PILE, PILE_TILE, new String[]{
            "Jump over", "Public encounter", "Private encounter", "Join private encounter", "Rejoin last private encounter"
        }, KINDS)
    };
    private final Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY, new WorldTile(13, 5, 0),
            new Native950Instances.Copy(454, 204, 4, 3, 0, 0, 0, 0, 0)))
        .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(10).timerMaxPlayers(10)
        .spawnSpeeds(true).instanceStruct(STRUCT, -1)
        .onBuilt(s -> {
            Native950BossBattle battle = s.open(ARENA, Native950BossRandom.live());
            Native950BIvarEncounter encounter = new Native950BIvarEncounter();
            battle.spawn(BOSS, HOME, encounter);
            battle.setScript(encounter);
        })
        .onEntered(Native950BIvar::welcome)
        .build();
    private Native950BossBattle publicBattle;

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{BOSS, TALK}; }
    public int[] objectIds() { return new int[]{PILE}; }
    public List<Native950BossStanding.Row> standing() {
        return Arrays.asList(new Native950BossStanding.Row(BOSS, HOME.getX(), HOME.getY(), HOME.getPlane(),
            Native950BossStanding.Action.ADOPT, KEY, "havenhythe-npcs-950.tsv 32622 inside the bone enclosure"));
    }
    public void adopt(NPC npc) {
        if (npc == null || npc.getId() != BOSS || Native950BossBattle.of(npc) != null) return;
        ensurePublicBattle();
        if (publicBoss() != null) return;
        Native950BIvarEncounter encounter = new Native950BIvarEncounter();
        publicBattle.adopt(npc, encounter);
        publicBattle.setScript(encounter);
    }
    public void worldCleared() { publicBattle = null; }
    public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (publicBattle == null || publicBattle.closed()) return;
        if (ARENA.contains(p)) {
            boolean first = !publicBattle.roster().contains(p);
            publicBattle.roster().admit(p);
            if (first) {
                Native950BossFight fight = publicBattle.fight(publicBoss());
                if (fight != null) Native950BIvarVisuals.stand(fight);
            }
        } else publicBattle.roster().release(p);
    }
    public void onLogout(Player p) {
        if (publicBattle != null) publicBattle.roster().release(p);
    }
    public boolean isAuthoredRow(int id, int x, int y, int plane) {
        return id == BOSS && x == HOME.getX() && y == HOME.getY() && plane == HOME.getPlane();
    }
    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && n.getId() == TALK && option == 1;
    }
    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        p.getDialogueManager().startDialogue("SimpleNPCMessage", n.getId(),
            "I am the highest servant of the Lord of Bones in the mortal realm. Attack me if you dare.");
    }
    public boolean acceptsObject(Player p, WorldObject o, int option) {
        return Native950BossEntrances.accepts(this, ENTRANCES, p, o, option);
    }
    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (questGate(p)) return;
        if (option == 1) {
            choose(p, o);
            return;
        }
        Native950BossEntrances.use(this, ENTRANCES, p, o, option, spec, null, (pl, via) -> enterPublic(pl));
    }
    public WorldTile graveTile(Player p) { return inArena(p) ? new WorldTile(OUTSIDE) : null; }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) { return "Ivar, King of Bones: bone-pile public enclosure and private instance."; }
    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/ivar/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BossDropTables.verify(KEY);
        Native950BossAttacks.load(KEY);
        Native950BossEntrances.verify(ENTRANCES);
        if (!Native950BossAreas.floorFree(HOME, 3)) throw new IllegalStateException("Ivar home footprint is blocked");
        if (!Native950BossAreas.floorFree(ARRIVAL, 1)) throw new IllegalStateException("Ivar arrival tile is blocked");
        Native950BossProfiles.Row row = Native950BossProfiles.row(KEY, BOSS);
        int stand = com.rs.cache.loaders.RenderAnimDefinitions.getRenderAnimDefinitions(4890).standAnimation;
        int rig = Native950EliteBossVisuals.skeleton(stand);
        if (rig < 0) throw new IllegalStateException("Ivar render 4890 stand has no skeleton");
        if (row.attackAnim != Native950BIvarEncounter.SEQ_ATTACK)
            throw new IllegalStateException("Ivar profile attackAnim must be club gesture " + Native950BIvarEncounter.SEQ_ATTACK);
        if (row.blockAnim >= 0)
            throw new IllegalStateException("Ivar profile blockAnim must be -1 (no safe block clip yet)");
        int[] all = Native950BIvarEncounter.combatSequences();
        int[] check = new int[all.length + (row.deathAnim >= 0 ? 1 : 0) + (row.attackAnim >= 0 ? 1 : 0)];
        System.arraycopy(all, 0, check, 0, all.length);
        int n = all.length;
        if (row.attackAnim >= 0) check[n++] = row.attackAnim;
        if (row.deathAnim >= 0) check[n++] = row.deathAnim;
        for (int i = 0; i < n; i++) {
            int seq = check[i];
            if (Native950EliteBossVisuals.skeleton(seq) != rig)
                throw new IllegalStateException("Ivar sequence " + seq + " is not on skeleton " + rig);
            if (!Native950NpcCombatAnimations.compatibleWithRender(4890, seq))
                throw new IllegalStateException("Ivar sequence " + seq + " fails render-4890 family gate");
            byte[] raw = com.rs.cache.Cache.STORE.getIndexes()[20].getFile(seq >>> 7, seq & 127);
            com.rs.cache.loaders.AnimationDefinitions ad =
                com.rs.cache.loaders.AnimationDefinitions.decodeStrict947(seq, raw, null);
            if (ad.modernInt25 < Native950BIvarEncounter.BOSS_ANIMAYA_MIN)
                throw new IllegalStateException("Ivar sequence " + seq + " is pet-band animaya " + ad.modernInt25);
        }
    }

    /** Transcript:Bone pile (Hollow Hill) - Jump over opens Select an Option. */
    private void choose(Player p, WorldObject o) {
        final WorldTile origin = new WorldTile(p);
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                sendOptionsDialogue("Select an Option", "Public encounter.", "Private encounter.");
            }
            public void run(int face, int button) {
                if (face != 1188) return;
                end();
                if (!origin.matches(p) || p.isLocked() || p.hasTeleported() || Native950Instances.of(p) != null) return;
                if (questGate(p)) return;
                if (button == OPTION_1) enterPublic(p);
                else if (button == OPTION_2) Native950BossEntrances.use(Native950BIvar.this, ENTRANCES, p, o, 3, spec, null, null);
            }
            public void finish() { }
        });
    }

    private void enterPublic(Player p) {
        if (Native950Instances.of(p) != null) {
            p.sendMessage("Leave your current instance before starting a public encounter.");
            return;
        }
        Native950BossBattle battle = ensurePublicBattle();
        if (battle == null || publicBoss() == null) {
            p.sendMessage("Ivar is not ready yet.");
            return;
        }
        battle.roster().admit(p);
        Native950BossFight fight = battle.fight(publicBoss());
        if (fight != null) Native950BIvarVisuals.stand(fight);
        p.setNextWorldTile(new WorldTile(ARRIVAL));
        welcome(p);
    }

    /**
     * Public Hollow Hill fight: open the overworld battle and attach the standing boss (or spawn if the region has not
     * placed him yet). Roster admission is what drives the boss HUD / fight attach for players inside the enclosure.
     */
    Native950BossBattle ensurePublicBattle() {
        if (publicBattle == null || publicBattle.closed())
            publicBattle = Native950BossBattle.open(this, bossKey(), null, ARENA, Native950BossRandom.live());
        if (publicBoss() != null) return publicBattle;
        NPC standing = standingBoss();
        Native950BIvarEncounter encounter = new Native950BIvarEncounter();
        if (standing != null && Native950BossBattle.of(standing) == null) {
            publicBattle.adopt(standing, encounter);
            publicBattle.setScript(encounter);
        } else if (standing == null) {
            publicBattle.spawn(BOSS, HOME, encounter);
            publicBattle.setScript(encounter);
        }
        return publicBattle;
    }

    NPC publicBoss() {
        if (publicBattle == null || publicBattle.closed()) return null;
        for (NPC n : publicBattle.npcs())
            if (n != null && n.getId() == BOSS && !n.hasFinished()) return n;
        return null;
    }

    static NPC standingBoss() {
        for (NPC n : World.getNPCs()) {
            if (n == null || n.hasFinished() || n.getId() != BOSS) continue;
            if (n.matches(HOME) || (n.getRespawnTile() != null && n.getRespawnTile().matches(HOME))) return n;
        }
        return null;
    }

    static void welcome(Player p) {
        if (p == null) return;
        p.sendMessage("Welcome to your session against: Ivar.");
        Native950BossBattle battle = Native950BossBattle.ofMember(p);
        if (battle == null || !KEY.equals(battle.owner().key())) return;
        for (NPC n : battle.npcs()) {
            if (n == null || n.getId() != BOSS || n.hasFinished()) continue;
            Native950BossFight fight = battle.fight(n);
            if (fight != null) Native950BIvarVisuals.stand(fight);
            break;
        }
    }

    /**
     * Transcript lines before Visions of Havenhythe. The quest module is not loaded yet, so the gate stays open
     * until it is; otherwise nobody could enter.
     */
    private static boolean questGate(Player p) {
        if (!Native950QuestRegistry.implemented(QUEST) || Native950QuestRegistry.status(p, QUEST) == 2) return false;
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                player("I probably shouldn't start picking fights with the locals. I've only just arrived!");
            }
            public void run(int face, int button) {
                end();
                p.sendMessage("Before you can fight Ivar, you must complete the 'Visions of Havenhythe' quest.");
            }
            public void finish() { }
        });
        return true;
    }

    private static boolean inArena(Player p) {
        if (p == null) return false;
        Native950BossInstances.Session session = Native950BossInstances.of(p);
        return ARENA.contains(p) || (session != null && KEY.equals(session.key()));
    }
}
