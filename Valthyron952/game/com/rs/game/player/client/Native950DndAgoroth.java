package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Agoroth (RS3 wiki "Agoroth", "Black pearl", "Module:Star"/"Module:Lamp", fetched 27 Sep 2026). Weekly (Wednesday
 * reset): twice a week for members (this server is members).
 *
 * <ul>
 *   <li>Searching the dead man's chest (90950, Ashdale Caves 3861,6827) starts the encounter on the ship deck: four
 *       tentacles (19326-19329), then Agoroth (19332) once they are dead. A safe fight: dying returns the player to the
 *       chest with the fight's progress kept.</li>
 *   <li>After Agoroth dies, searching the chest again gives the reward: a black pearl (bonus XP equal to a medium
 *       prismatic fallen star = medium-lamp XP x 1.2 in a chosen skill) or coins worth twice the pearl.</li>
 * </ul>
 * APPROXIMATIONS: Agoroth and the tentacles fight with their cache combat profiles (the water jet, acid shield and
 * back-of-ship tentacles are not scripted); this port has no native bonus-XP pool, so a cracked pearl grants its bonus
 * amount as ordinary XP; the coin reward uses the player's average skill level; the A Shadow over Ashdale quest
 * requirement is waived (not ported).
 */
public final class Native950DndAgoroth implements Native950BossModule {
    static final String KEY = "dnd:agoroth", DND = "agoroth";
    static final int CHEST = 90950, AGOROTH = 19332, PEARL = 31371, COINS = 995, WEEKLY = 2;
    static final int[] TENTACLES = {19326, 19327, 19328, 19329};
    static final WorldTile CHEST_TILE = new WorldTile(3861, 6827, 0), BACK = new WorldTile(3860, 6825, 0), DECK = new WorldTile(3873, 6813, 0), AGOROTH_TILE = new WorldTile(3872, 6820, 0);
    static final int[][] TENTACLE_TILES = {{3869, 6816}, {3877, 6816}, {3869, 6821}, {3877, 6821}};

    static final class Fight { final List<NPC> tentacles = new ArrayList<>(); NPC boss; boolean bossDead; }
    final Map<String, Fight> fights = new HashMap<>();

    Native950DndAgoroth() { }
    static Native950DndAgoroth live() { return Native950BSysDistractions.activity(Native950DndAgoroth.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireObject(CHEST, "Dead man's chest"); Native950Dnd.requireNpc(AGOROTH, "Agoroth");
        for (int t : TENTACLES) Native950Dnd.requireNpc(t, "Tentacle");
        Native950Dnd.requireItem(PEARL, "Black pearl");
    }

    public int[] npcIds() { return new int[]{AGOROTH, TENTACLES[0], TENTACLES[1], TENTACLES[2], TENTACLES[3]}; }
    public int[] objectIds() { return new int[]{CHEST}; }
    public int[] itemIds() { return new int[]{PEARL}; }

    static boolean onDeck(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 3867 && t.getX() <= 3879 && t.getY() >= 6810 && t.getY() <= 6824; }

    public boolean acceptsObject(Player p, WorldObject o, int option) { return o != null && o.getId() == CHEST && o.matches(CHEST_TILE) && option == 1; }

    public void useObject(Player p, WorldObject o, int option) {
        if (Native950Dnd.get(p, "agoroth.pending") != 0) { Native950Dnd.talk(p, steps(rewardMenu(p))); return; }
        Fight f = fights.get(p.getUsername());
        if (f != null) { p.setNextWorldTile(new WorldTile(DECK)); return; } // back to the fight after a death
        start(p);
    }

    boolean start(Player p) {
        if (!Native950Dnd.questDone(p, "A Shadow over Ashdale")) { p.sendMessage("You need to complete A Shadow over Ashdale first."); return false; }
        if (!Native950Dnd.available(p, DND, Native950Dnd.Period.WEEKLY, WEEKLY)) { p.sendMessage("You have already defeated Agoroth twice this week."); return false; }
        Fight f = new Fight();
        World.getRegion(DECK.getRegionId(), true);
        for (int i = 0; i < 4; i++) {
            WorldTile t = Native950DndEvilTree.freeNear(new WorldTile(TENTACLE_TILES[i][0], TENTACLE_TILES[i][1], 0), 2);
            if (t != null) f.tentacles.add(Native950Dnd.spawnNpc(TENTACLES[i], t, 0));
        }
        fights.put(p.getUsername(), f);
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(DECK));
        p.heal(p.getMaxHitpoints());
        for (NPC n : f.tentacles) provoke(p, n);
        p.sendMessage("Agoroth's tentacles rise from the water!");
        return true;
    }

    static void provoke(Player p, NPC n) { try { Native950World.getInstance().nativeCombat().provoke(p, n); } catch (RuntimeException | LinkageError headless) { } }

    public void onNpcDeath(Player credited, NPC n) {
        for (Map.Entry<String, Fight> e : fights.entrySet()) {
            Fight f = e.getValue();
            Player p = Native950DndEvilTree.online(e.getKey());
            if (f.tentacles.remove(n)) {
                if (f.tentacles.isEmpty() && f.boss == null) {
                    f.boss = Native950Dnd.spawnNpc(AGOROTH, Native950DndEvilTree.freeNear(AGOROTH_TILE, 3), 0);
                    if (p != null) { provoke(p, f.boss); p.sendMessage("Agoroth emerges from the depths!"); }
                }
                return;
            }
            if (f.boss == n) { won(p, e.getKey()); return; }
        }
    }

    void won(Player p, String name) {
        fights.remove(name);
        if (p == null) return;
        Native950Dnd.put(p, "agoroth.pending", 1);
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        p.sendMessage("You have defeated Agoroth! Search the dead man's chest to claim your reward.");
        p.setNextWorldTile(new WorldTile(BACK));
    }

    /** Medium prismatic fallen star: medium-lamp XP x 1.2 (Module:Lamp, is_star). */
    static double pearlXp(int skill, int level) { return Math.floor(Native950XpLamps.reward(skill, level, 1) * 1.2 * 10) / 10.0; }

    static int averageLevel(Player p) { int t = 0; for (int s = 0; s < Skills.SKILL_COUNT; s++) t += p.getSkills().getLevelForXp(s); return Math.max(1, t / Skills.SKILL_COUNT); }

    Step rewardMenu(Player p) {
        return menu("Choose your reward", labels("A black pearl (bonus experience).", "Coins.", "Not yet."),
                steps(perform(() -> claim(p, true))), steps(perform(() -> claim(p, false))), steps());
    }

    static boolean claim(Player p, boolean pearl) {
        if (Native950Dnd.get(p, "agoroth.pending") == 0) return false;
        if (pearl) {
            if (!Native950Skilling.hasSpace(p, PEARL, 1)) { p.sendMessage("You need a free backpack space."); return false; }
            Native950Skilling.giveItem(p, PEARL, 1);
        } else Native950Dnd.give(p, COINS, (int) Math.floor(2 * pearlXp(Skills.ATTACK, averageLevel(p))));
        Native950Dnd.put(p, "agoroth.pending", 0);
        return true;
    }

    public boolean handlesItem(Player p, int id, String option) { return id == PEARL && option != null && !"Destroy".equalsIgnoreCase(option) && !"Drop".equalsIgnoreCase(option) && !"Examine".equalsIgnoreCase(option); }
    public void useInventory(Player p, int slot, int id, String option) {
        Native950DndSkillChoice.open(p, slot, id, "Crack the pearl for which skill?", Native950Dnd.SKILLS, skill -> crack(p, skill)); // pass 2: retail skill screen
    }
    static boolean crack(Player p, int skill) {
        if (!Native950Dnd.take(p, PEARL, 1)) return false;
        double xp = pearlXp(skill, p.getSkills().getLevelForXp(skill));
        p.getSkills().addNative950RewardXp(skill, xp);
        p.sendMessage(String.format(java.util.Locale.ROOT, "You crack the black pearl and gain %.1f %s experience.", xp, Skills.SKILL_NAME[skill]));
        return true;
    }

    public String safeDeath(Player p) { return onDeck(p) ? "Agoroth's fight is safe: you keep your items." : null; }
    public WorldTile respawnTile(Player p) { return onDeck(p) ? new WorldTile(BACK) : null; }
    public void onLogout(Player p) { if (onDeck(p)) p.setLocation(new WorldTile(BACK)); }
    public String attackRefusal(Player p, NPC n) {
        for (Map.Entry<String, Fight> e : fights.entrySet()) if (e.getValue().tentacles.contains(n) || e.getValue().boss == n) return e.getKey().equals(p.getUsername()) ? null : "That is someone else's fight.";
        return null;
    }
    public void worldCleared() { fights.clear(); }
    public String describe(Player p) { return "Agoroth: " + fights.size() + " fights"; }
}
