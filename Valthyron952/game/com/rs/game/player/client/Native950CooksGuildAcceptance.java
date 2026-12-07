package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** The Cooks' Guild door against the real map: entry rules, the swing, the walk through and the door shutting behind. */
public final class Native950CooksGuildAcceptance {
    private static int checks;
    private Native950CooksGuildAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950CooksGuildAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950CraftingWikiPassAcceptance.Fixture f = new Native950CraftingWikiPassAcceptance.Fixture()) { door(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: Cooks' Guild door - " + checks + " checks");
        System.exit(0);
    }

    static WorldObject closedDoor() { return World.getObjectWithType(Native950CooksGuild.OUTSIDE, 0); }

    static void tick(Native950CraftingWikiPassAcceptance.Fixture f, int n) {
        for (int i = 0; i < n; i++) { WorldTasksManager.processTasks(); f.run(1); }
    }

    static void door(Native950CraftingWikiPassAcceptance.Fixture f) {
        WorldObject door = f.mapObject(Native950CooksGuild.DOOR, 3143, 3443);
        require(door != null && Native950CooksGuild.handlesObject(door, 1), "door 2712 is not on the map at 3143,3443");
        f.p.setNative950Dialogues(new Native950Dialogues(f.p, f.channel, () -> {}));
        f.clearAll();
        f.at(Native950CooksGuild.OUTSIDE);

        f.level(Skills.COOKING, 31); f.equip(Equipment.SLOT_HAT, 1949);
        require(!Native950CooksGuild.useObject(f.p, door, 1) && f.p.matches(Native950CooksGuild.OUTSIDE) && closedDoor() == door, "Cooking 31 with a chef's hat let in");
        require(f.p.getDialogueManager().getDialogue() != null, "the Head chef did not refuse Cooking 31");
        f.p.getDialogueManager().finishDialogue();

        f.level(Skills.COOKING, 32); f.equip(Equipment.SLOT_HAT, -1);
        require(!Native950CooksGuild.useObject(f.p, door, 1) && closedDoor() == door, "Cooking 32 without a chef's hat let in");
        require(f.p.getDialogueManager().getDialogue() != null, "the Head chef did not refuse a bare head");
        f.p.getDialogueManager().finishDialogue();

        f.equip(Equipment.SLOT_HAT, 25180);
        pass(f, door, Native950CooksGuild.INSIDE, "sous chef's toque");
        f.equip(Equipment.SLOT_HAT, -1); f.level(Skills.COOKING, 1);
        pass(f, door, Native950CooksGuild.OUTSIDE, "leaving with no requirements");

        f.level(Skills.COOKING, 32);
        for (int cape : new int[]{9801, 53815, 20767}) {
            f.equip(Equipment.SLOT_CAPE, cape);
            pass(f, door, Native950CooksGuild.INSIDE, "cape " + cape);
            pass(f, door, Native950CooksGuild.OUTSIDE, "leaving after cape " + cape);
        }
    }

    static void pass(Native950CraftingWikiPassAcceptance.Fixture f, WorldObject door, WorldTile to, String what) {
        require(Native950CooksGuild.useObject(f.p, door, 1), what + ": door refused");
        require(closedDoor() == null, what + ": the door did not open");
        WorldObject open = World.getObjectWithType(Native950CooksGuild.INSIDE, 0);
        require(open != null && open.getId() == Native950CooksGuild.DOOR && open.getRotation() == 2, what + ": no open door leaf");
        tick(f, 1);
        require(f.p.matches(to), what + ": not walked through, at " + f.p.getX() + "," + f.p.getY());
        tick(f, 2);
        require(closedDoor() == door, what + ": the door did not shut behind the player");
        WorldObject leaf = World.getObjectWithType(Native950CooksGuild.INSIDE, 0);
        require(leaf == null || leaf.getRotation() != 2, what + ": the open leaf was left behind");
        f.p.getDialogueManager().finishDialogue();
    }

    static void require(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); checks++; }
}
