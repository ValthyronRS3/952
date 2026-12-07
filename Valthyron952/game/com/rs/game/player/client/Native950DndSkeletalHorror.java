package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.HashMap;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Skeletal Horror (RS3 wiki "Skeletal horror", fetched 27 Sep 2026). Weekly (Wednesday reset).
 *
 * <ul>
 *   <li>The Odd Old Man (Silvarea) rebuilds the horror once a week; it is fought at Silvarea (3388,3517).</li>
 *   <li>The kill pays Slayer XP 125 x (level + 1) and Prayer XP 100 x (level + 1) (the wiki tables: 9,125 at Slayer 72,
 *       10,000 at Prayer 99); the first ever kill pays 10,000 Slayer and 7,000 Prayer instead. It always drops a sealed
 *       elite clue scroll and the decaying journal if the player does not own one.</li>
 * </ul>
 * APPROXIMATIONS: the horror fights with its cache combat profile (the arm/tail appendage mechanic is not scripted); the
 * Rag and Bone Man / Fur 'n Seek wish-list requirements are waived (not ported); the master-clue upgrade needs Pieces of
 * Hate, which is not ported, so it never happens; triskelion fragments are not dropped.
 */
public final class Native950DndSkeletalHorror implements Native950BossModule {
    static final String KEY = "dnd:skeletal-horror", DND = "skeletalhorror";
    static final int OLD_MAN = 9173, HORROR = 9176, CLUE_ELITE = 42009, JOURNAL = 42306;
    static final WorldTile ARENA = new WorldTile(3386, 3515, 0);

    final Map<String, NPC> horrors = new HashMap<>();
    Native950DndSkeletalHorror() { }
    static Native950DndSkeletalHorror live() { return Native950BSysDistractions.activity(Native950DndSkeletalHorror.class); }

    public String key() { return KEY; }
    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(OLD_MAN, "Odd Old Man"); Native950Dnd.requireNpc(HORROR, "Skeletal horror");
        Native950Dnd.requireItem(CLUE_ELITE, "Sealed clue scroll (elite)"); Native950Dnd.requireItem(JOURNAL, "Decaying journal");
    }
    public int[] npcIds() { return new int[]{OLD_MAN, HORROR}; }

    static double slayerXp(int level) { return 125.0 * (level + 1); }
    static double prayerXp(int level) { return 100.0 * (level + 1); }

    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == OLD_MAN && Native950Dnd.isOption(n, option, "Talk to"); }

    public void interactNpc(Player p, NPC n, int option) {
        Native950Dnd.talk(p, n, steps(say(OLD_MAN, "Ah, my monster! Shall I put the bones together again for you to fight?"),
                menu("Rebuild the skeletal horror?", labels("Yes, rebuild it.", "No."), steps(perform(() -> rebuild(p))), steps())));
    }

    boolean rebuild(Player p) {
        if (horrors.containsKey(p.getUsername()) && !horrors.get(p.getUsername()).hasFinished()) { p.sendMessage("Your horror is already waiting for you in Silvarea."); return false; }
        if (!Native950Dnd.available(p, DND, Native950Dnd.Period.WEEKLY, 1)) { p.sendMessage("The Odd Old Man needs a week to rebuild the creature."); return false; }
        World.getRegion(ARENA.getRegionId(), true);
        WorldTile t = Native950DndEvilTree.freeNear(ARENA, 4);
        if (t == null) return false;
        NPC h = Native950Dnd.spawnNpc(HORROR, t, 0);
        horrors.put(p.getUsername(), h);
        p.sendMessage("The skeletal horror has been rebuilt in Silvarea, east of here.");
        return true;
    }

    public String attackRefusal(Player p, NPC n) {
        for (Map.Entry<String, NPC> e : horrors.entrySet()) if (e.getValue() == n) return e.getKey().equals(p.getUsername()) ? null : "That horror was built for someone else.";
        return null;
    }

    public void onNpcDeath(Player credited, NPC n) {
        String owner = null;
        for (Map.Entry<String, NPC> e : horrors.entrySet()) if (e.getValue() == n) owner = e.getKey();
        if (owner == null) return;
        horrors.remove(owner);
        Player p = Native950DndEvilTree.online(owner);
        if (p == null) return;
        reward(p, new WorldTile(n));
    }

    static void reward(Player p, WorldTile at) {
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        boolean first = Native950Dnd.get(p, "skeletalhorror.kills") == 0;
        Native950Dnd.add(p, "skeletalhorror.kills", 1);
        double slayer = first ? 10_000 : slayerXp(p.getSkills().getLevelForXp(Skills.SLAYER));
        double prayer = first ? 7_000 : prayerXp(p.getSkills().getLevelForXp(Skills.PRAYER));
        p.getSkills().addNative950RewardXp(Skills.SLAYER, slayer);
        p.getSkills().addNative950RewardXp(Skills.PRAYER, prayer);
        World.addGroundItem(new Item(CLUE_ELITE, 1), at, p, true, 60, 0, false);
        if (Native950Dnd.carried(p, JOURNAL) == 0 && !p.getBank().containsItem(JOURNAL, 1)) World.addGroundItem(new Item(JOURNAL, 1), at, p, true, 60, 0, false);
        p.sendMessage("The Odd Old Man thanks you: " + (int) slayer + " Slayer and " + (int) prayer + " Prayer experience.");
    }

    public void worldCleared() { horrors.clear(); }
    public String describe(Player p) { return "Skeletal Horror: " + horrors.size() + " built"; }
}
