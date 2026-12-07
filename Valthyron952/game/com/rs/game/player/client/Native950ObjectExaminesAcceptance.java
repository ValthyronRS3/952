package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual-cache object examine dispatch, including observation without cancelling gameplay. */
public final class Native950ObjectExaminesAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            int bindings = Native950ObjectExamines.verifyCacheBindings();
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                WorldObject wheel = f.station(36970);
                require("Used for spinning thread.".equals(Native950ObjectExamines.text(wheel)), "Wiki wheel examine");
                WorldObject gnomeWheel = new WorldObject(69558, 10, 0, wheel);
                require("A spinning wheel.".equals(Native950ObjectExamines.text(gnomeWheel)), "Variant-specific examine");
                f.moveAway(wheel);
                require(!Native950Mining.inReach(f.player, wheel), "Fixture must examine from a distance");
                Action action = new Action() {
                    public boolean start(Player p) { return true; }
                    public boolean process(Player p) { return true; }
                    public int processWithDelay(Player p) { return 10; }
                    public void stop(Player p) { }
                };
                f.player.getActionManager().setAction(action);
                require(f.player.addWalkSteps(f.player.getX() + 1, f.player.getY(), 1, false), "Queued walk");
                int steps = f.player.getWalkSteps().size();
                long rejected = f.input.snapshot().rejectedActions;
                int messages = f.count(ServerPacket.MESSAGE_GAME);
                f.input.handle(examine(wheel)); f.drain();
                require(f.count(ServerPacket.MESSAGE_GAME) == messages + 1, "Examine sends one chat frame");
                require(f.input.snapshot().rejectedActions == rejected, "Examine was rejected");
                require(f.player.getActionManager().getAction() == action, "Examine cancelled the skill");
                require(f.player.getWalkSteps().size() == steps, "Examine cancelled the walk");
                com.rs.network.packet.impl.ObjectHandler.dispatch(f.player, wheel, -1, false); f.drain();
                require(f.count(ServerPacket.MESSAGE_GAME) == messages + 2, "Shared ObjectHandler examine has no native message");
                require(f.player.getActionManager().getAction() == action && f.player.getWalkSteps().size() == steps,
                        "Shared ObjectHandler examine cancelled gameplay");
                f.player.getActionManager().forceStop(); f.player.resetWalkSteps();
                f.player.getDialogueManager().startDialogue(new Dialogue() {
                    public void start() { sendDialogue("Pending conversation."); }
                    public void run(int i, int c) { }
                    public void finish() { }
                });
                f.input.handle(examine(wheel)); f.drain();
                require(f.player.getDialogueManager().hasDialogue(), "Examine closed the dialogue");
                f.input.walking();
                Controller gate = new Controller() {
                    public void start() { }
                    public boolean processObjectExamine(WorldObject o) { return false; }
                };
                f.player.getControlerManager().startControler(gate); f.drain();
                messages = f.count(ServerPacket.MESSAGE_GAME);
                f.input.handle(examine(wheel)); f.drain();
                require(f.count(ServerPacket.MESSAGE_GAME) == messages, "Controller refusal bypassed");
                f.player.getControlerManager().forceStop();
                rejected = f.input.snapshot().rejectedActions;
                World.removeObject(wheel);
                f.input.handle(examine(wheel)); f.drain();
                require(f.input.snapshot().rejectedActions == rejected + 1, "Stale object examine accepted");
                WorldObject far = new WorldObject(36970, 10, 0, new WorldTile(3300, 3300, 0));
                f.input.handle(examine(far)); f.drain();
                require(f.input.snapshot().rejectedActions == rejected + 2, "Out-of-range examine accepted");
            }
            System.out.println("PASS: " + bindings + " cache-pinned descriptions; native Examine emits a message from a distance, "
                    + "preserves action/walk/dialogue, obeys controller, refuses stale and remote objects.");
            return null;
        }).get(120, TimeUnit.SECONDS);
    }

    private static Native950Actions.Action examine(WorldObject o) {
        byte[] b = new byte[] {(byte) (o.getY() + 128), (byte) (o.getY() >>> 8),
                (byte) (o.getId() >>> 24), (byte) (o.getId() >>> 16), (byte) (o.getId() >>> 8), (byte) o.getId(),
                (byte) (o.getX() >>> 8), (byte) (o.getX() + 128), 0};
        return Native950Actions.decode(79, b);
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
