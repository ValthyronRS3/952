package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * Monolith (RuneScape Wiki, <i>Monolith</i> and <i>Dungeoneering/Puzzles#Monolith</i>): "players must activate the monolith in
 * the centre of the room and charge it to 100%. Once the monolith is activated, it will begin charging, and mysterious shades
 * will spawn randomly throughout the room to attack the monolith and cause it to lose charge. To protect the monolith,
 * players must distract the shades by attacking and/or killing" - "they will no longer attack the monolith once players
 * engage combat with the shades ... If the shades shut the monolith off, they will die alongside it. The same happens when
 * the monolith is fully powered." Monolith NPCs (2x2) initial/activated: frozen 10975/10978, abandoned 10976/10979,
 * furnished 10977/10980, occult 12175/12176, warped 12971/12972 (wiki infobox); centre (7,7) of template column 8.
 *
 * <p>Timing (the wiki gives none; the original engine's): the charge rises 5% a tick; after 15% a shade may appear every
 * five ticks (one is certain past 45% if none came), a Mysterious shade version of the floor's level; a shade nobody fights
 * drains the party size in 5% steps every five ticks; at 0% the monolith bursts (a hit to everyone nearby) and must be
 * activated again.</p>
 */
final class Native950DgPuzzleMonolith extends Native950DgPuzzle {
    static final int[] UNCHARGED = {10975, 10976, 10977, 12175, 12971}, CHARGED = {10978, 10979, 10980, 12176, 12972};
    static final int FULL = 20, SHADE_ANIM = 13398, SHADE_DEATH = 5542;
    static int[] npcIds() { int[] out = new int[10]; for (int t = 0; t < 5; t++) { out[t] = UNCHARGED[t]; out[5 + t] = CHARGED[t]; } return out; }

    NPC monolith;
    /** -1: not active; 0..FULL: 5% steps. */
    int charges = -1;
    final List<NPC> shades = new ArrayList<NPC>();
    int shadeCount, nextShade, clock, drains;
    private final java.util.Map<NPC, Integer> born = new java.util.IdentityHashMap<NPC, Integer>();

    Native950DgPuzzleMonolith(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    /** The original engine puts no ordinary monsters in this room. */
    @Override boolean monsters() { return false; }
    @Override void open() { monolith = spawnNpc(UNCHARGED[theme], 7, 7); }

    @Override boolean claimsNpc(NPC n, int option) { return option == 1 && n == monolith && super.claimsNpc(n, option); }
    @Override void npc(Player p, NPC n, int option) {
        if (solved) { p.sendMessage("The Monolith is fully charged!"); return; }
        if (charges < 0) {
            charges = 0; shadeCount = 0; nextShade = clock;
            monolith = replaceNpc(monolith, CHARGED[theme]);
            p.sendMessage("You activate the Monolith.");
            return;
        }
        p.sendMessage(charges < FULL ? "The Monolith is currently powered to " + charges * 5 + "% charges." : "The Monolith is fully charged!");
    }

    @Override void tick() {
        clock++;
        shades.removeIf(s -> s.hasFinished() || s.isDead() || !rs.alive.contains(s));
        if (solved || charges < 0) return;
        charges++;
        if (charges > 2 && clock >= nextShade && (charges > 8 && shadeCount == 0 || random().nextInt(100) > 50)) spawnShade();
        for (NPC s : shades) {
            Integer b = born.get(s);
            if (s.getAttackedBy() != null || b == null || (clock - b) % 5 != 0) continue;
            s.setNextFaceEntity(monolith);
            s.setNextAnimation(new Animation(SHADE_ANIM));
            charges -= f.partySize();
            drains++;
        }
        if (charges <= 0) { burst(); return; }
        if (charges >= FULL) {
            charges = FULL;
            killShades();
            message("The monolith is fully powered to maximum charges.");
            solve();
        }
    }
    private void spawnShade() {
        Native950DgMonsters.Version v = Native950DgMonsters.family("Mysterious shade", Native950DgMonsters.targetLevel(f.partyCombat(), f.floor, f.high, 1, random()));
        if (v == null) return;
        for (int tries = 0; tries < 25; tries++) {
            WorldTile t = tile(1 + random().nextInt(14), 1 + random().nextInt(14));
            if (!World.isFloorFree(0, t.getX(), t.getY()) || monolith.matches(t)) continue;
            NPC s = f.spawnMonster(rs, v, t, true);
            if (s == null) return;
            s.setNextFaceEntity(monolith);
            shades.add(s); born.put(s, clock);
            shadeCount++;
            nextShade = clock + 5;
            return;
        }
    }
    private void killShades() { for (NPC s : new ArrayList<NPC>(shades)) f.dismissMonster(rs, s, SHADE_DEATH); shades.clear(); }
    private void burst() {
        message("The monolith explodes with unstable energy.");
        killShades();
        charges = -1; shadeCount = 0;
        monolith = replaceNpc(monolith, UNCHARGED[theme]);
        for (Player m : f.members) if (f.contains(m) && m.withinDistance(monolith, 8)) hurt(m, 0.3);
    }
    @Override String completeMessage() { return "You hear a clunk as the doors unlock."; }
}
