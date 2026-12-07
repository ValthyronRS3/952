package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Encrypted service clicks: authentic branch order and once-only, owned purchases/toggles. */
public final class Native950DialogueServicesAcceptance {
    private static int checks, inputs;
    private static final List<NPC> spawned = new ArrayList<NPC>();
    private static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        check(args.length == 1 && NativeCacheVerification.isEnforced(), "Pass the verified read-only paired cache");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950DyeMakers.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(120, TimeUnit.SECONDS);
        System.out.println("PASS dialogue services: " + checks + " checks / " + inputs + " encrypted inputs; Aggie confirmation, Wyson haggling/bulk, count bounds/replay/cancellation/controller ownership, Otto toggle. No accounts written.");
    }
    private static void run() throws Exception {
        Native950NpcView view = new Native950NpcView(null, null);
        try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) {
            Field field = Native950Interactions.class.getDeclaredField("npcView"); field.setAccessible(true); field.set(f.input, view);
            NPC wyson = spawn(36, 2998, 3376), aggie = spawn(922, 3086, 3261), otto = spawn(2725, 2501, 3487);
            approach(f, view, wyson); f.give(995, 500);
            // Direct Buy is the undiscounted numeric prompt, not a disguised haggle choice.
            click(f, wyson, 4); check(Native950DyeMakersDialogue.inputActive(f.player), "direct Buy owns input");
            count(f, 3); pages(f); check(f.amount(995) == 425 && f.amount(1793) == 3, "bulk 3 costs exactly 75");
            count(f, 3); check(f.amount(995) == 425 && f.amount(1793) == 3, "quantity cannot replay");
            for (long invalid : new long[] {0, -1, Long.MAX_VALUE, Integer.MAX_VALUE / 25L + 1}) {
                click(f, wyson, 4); count(f, invalid);
                check(!Native950DyeMakersDialogue.inputActive(f.player) && f.amount(995) == 425 && f.amount(1793) == 3, "invalid quantity retired: " + invalid);
            }
            click(f, wyson, 4); f.input.walking(); count(f, 1);
            check(f.amount(995) == 425 && f.amount(1793) == 3, "walking invalidates numeric purchase");
            click(f, wyson, 4); pause(f); count(f, 1);
            check(!Native950DyeMakersDialogue.inputActive(f.player) && f.amount(995) == 425, "Escape invalidates numeric purchase");
            click(f, wyson, 4); f.player.getInventory().items.set(2, new Item(1511)); count(f, 1);
            check(f.amount(995) == 425 && f.amount(1793) == 3, "inventory mutation invalidates numeric purchase");
            f.player.getInventory().items.set(2, null);
            click(f, wyson, 4); f.player.getControlerManager().startControler(new Controller() { public void start() { } }); count(f, 1);
            check(f.amount(995) == 425 && f.amount(1793) == 3, "controller replacement invalidates numeric purchase");
            f.player.getControlerManager().forceStop();
            f.player.getControlerManager().startControler(new Controller() { public void start() { }
                public boolean canDeleteInventoryItem(int id, int amount) { return false; } });
            click(f, wyson, 4); count(f, 1); pages(f);
            check(f.amount(995) == 425 && f.amount(1793) == 3, "trade veto preserves coins/leaves");
            f.player.getControlerManager().forceStop();
            f.player.getControlerManager().startControler(new Controller() { public void start() { }
                public boolean canDeleteInventoryItem(int id, int amount) { player.getInventory().items.set(2, new Item(1511)); return true; } });
            click(f, wyson, 4); count(f, 1); pages(f);
            check(f.amount(995) == 425 && f.amount(1793) == 3, "trade callback mutation cannot partially commit");
            f.player.getControlerManager().forceStop(); f.player.getInventory().items.set(2, null);
            f.player.getControlerManager().startControler(new Controller() { public void start() { }
                public boolean canDeleteInventoryItem(int id, int amount) { player.getControlerManager().forceStop(); return true; } });
            click(f, wyson, 4); count(f, 1);
            check(f.amount(995) == 425 && f.amount(1793) == 3 && !f.player.getDialogueManager().hasDialogue(),
                    "bulk callback controller change retires invalidated dialogue without charging");
            f.player.getControlerManager().startControler(new Controller() { public void start() { }
                public boolean canDeleteInventoryItem(int id, int amount) { player.getControlerManager().forceStop(); return true; } });
            haggle(f, wyson); choose(f, 3);
            check(f.amount(995) == 425 && f.amount(1793) == 3 && !f.player.getDialogueManager().hasDialogue(),
                    "haggle callback controller change retires invalidated dialogue without charging");
            // The five sourced offers: low offers have no trade; 15/20 retain discounts.
            haggle(f, wyson); choose(f, 1); pages(f); check(f.amount(995) == 425 && f.amount(1793) == 3, "five coins refused");
            haggle(f, wyson); choose(f, 2); pages(f); check(f.amount(995) == 425 && f.amount(1793) == 3, "ten coins refused");
            haggle(f, wyson); choose(f, 3); pages(f); check(f.amount(995) == 410 && f.amount(1793) == 4, "15 coins buys one leaf");
            haggle(f, wyson); choose(f, 4); pages(f); check(f.amount(995) == 390 && f.amount(1793) == 6, "20 coins buys two leaves");
            haggle(f, wyson); choose(f, 5); pages(f); check(Native950DyeMakersDialogue.inputActive(f.player), "Tell me your price opens same bulk prompt");
            count(f, 2); pages(f); check(f.amount(995) == 340 && f.amount(1793) == 8, "named price uses 25 per leaf");
            for (int slot = 1; slot < 28; slot++) f.player.getInventory().items.set(slot, new Item(1511));
            click(f, wyson, 4); count(f, 1); pages(f);
            check(f.amount(995) == 340 && f.amount(1793) == 0, "full backpack refuses bulk trade without charging");
            for (int slot = 1; slot < 28; slot++) f.player.getInventory().items.set(slot, null);
            f.player.getInventory().items.set(1, new Item(1793, 8));
            haggle(f, wyson); choose(f, 5); pages(f);
            check(Native950DyeMakersDialogue.inputActive(f.player), "Talk path retains bulk prompt ownership");
            World.removeNative950Npc(wyson); f.run(2);
            check(!Native950DyeMakersDialogue.inputActive(f.player), "Talk bulk prompt closes when its NPC despawns");
            count(f, 2); check(f.amount(995) == 340 && f.amount(1793) == 8, "despawned merchant cannot fulfil a pending count");
            approach(f, view, aggie); f.give(1951, 3);
            click(f, aggie, 3); choose(f, 1); pages(f);
            check(f.amount(1951) == 3 && f.amount(1763) == 0 && f.amount(995) == 340, "asking dye ingredients spends nothing");
            choose(f, 4); pages(f); check(f.amount(1951) == 3, "ingredient source branch spends nothing");
            choose(f, 1); pages(f); choose(f, 1); pages(f); choose(f, 1); pages(f);
            check(f.amount(1951) == 0 && f.amount(1763) == 1 && f.amount(995) == 335, "confirmed red dye uses owned atomic trade");
            click(f, aggie, 3); choose(f, 1); pages(f); choose(f, 1); pages(f);
            check(f.amount(1763) == 1 && f.amount(995) == 335, "missing ingredients do not debit coins");
            f.give(1951, 3);
            f.player.getControlerManager().startControler(new Controller() { public void start() { }
                public boolean canDeleteInventoryItem(int id, int amount) { player.getControlerManager().forceStop(); return true; } });
            click(f, aggie, 3); choose(f, 1); pages(f); choose(f, 1);
            check(f.amount(1763) == 1 && f.amount(1951) == 3 && f.amount(995) == 335 && !f.player.getDialogueManager().hasDialogue(),
                    "Aggie callback controller change retires invalidated dialogue without trading");
            click(f, aggie, 1); pages(f); choose(f, 2); pages(f);
            check(!f.player.getDialogueManager().hasDialogue() && f.amount(995) == 335, "Aggie general cauldron dialogue is reachable");
            // Style change is player speech, NPC response and real toggle; a cancelled response cannot mutate it.
            approach(f, view, otto);
            Native950FishingTables.setFlag(f.player, Native950FishingTables.FLAG_BAREHAND_LEARNED, true);
            Native950FishingTables.setFlag(f.player, Native950FishingTables.FLAG_BAREHAND_ACTIVE, true);
            click(f, otto, 1); choose(f, 3);
            check(f.player.getNative950Dialogues().interfaceId() == 1191 && active(f), "style request is player speech before toggle");
            f.response(1184, 15); inputs++; f.drain(); check(active(f), "forged wrong speaker cannot toggle");
            next(f); check(!active(f) && f.player.getNative950Dialogues().interfaceId() == 1184, "Otto response applies one toggle");
            next(f); check(!f.player.getDialogueManager().hasDialogue(), "toggle conversation ends");
            click(f, otto, 1); choose(f, 3); f.input.walking(); f.response(1191, 15); inputs++; f.drain();
            check(!active(f), "walked-away toggle cannot change fishing style");
            check(f.input.snapshot().handlerFailures == 0, "service input handlers did not fail");
        } finally {
            view.close(); for (NPC npc : spawned) if (World.containsNPC(npc)) World.removeNative950Npc(npc); spawned.clear();
        }
    }
    private static boolean active(Native950ProductionThirdPassAcceptance.Fixture f) { return Native950FishingTables.has(f.player, Native950FishingTables.FLAG_BAREHAND_ACTIVE); }
    private static NPC spawn(int id, int x, int y) {
        WorldTile tile = new WorldTile(x, y, 0); World.getRegion(tile.getRegionId(), true);
        // The historical Otto overlay anchor is inside collision in cache 2721; use a nearby
        // current floor tile for this disposable fixture, as live placement validation requires.
        if (id == 2725 && !World.canMoveNPC(tile, 1)) {
            outer: for (int radius = 1; radius <= 4; radius++) for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                WorldTile candidate = new WorldTile(x + dx, y + dy, 0);
                if (World.canMoveNPC(candidate, 1)) { tile = candidate; break outer; }
            }
        }
        check(World.canMoveNPC(tile, 1), "spawn floor " + id);
        NPC npc = NPC.createNative950(id, tile, 1); World.addNative950Npc(npc); World.updateEntityRegion(npc); spawned.add(npc); return npc;
    }
    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f, Native950NpcView view, NPC npc) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (Math.abs(dx) + Math.abs(dy) != 1 || !World.isFloorFree(npc.getPlane(), npc.getX() + dx, npc.getY() + dy, 1)) continue;
            f.input.walking(); f.player.resetWalkSteps(); f.player.setNextWorldTile(null);
            f.player.setLocation(new WorldTile(npc.getX() + dx, npc.getY() + dy, npc.getPlane())); World.updateEntityRegion(f.player);
            f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2);
            view.synchronize(f.player, f.channel, 15, true); f.drain();
            if (Native950DyeMakers.near(f.player, npc) || Native950Fishing.nearOtto(f.player, npc)) return;
        }
        throw new AssertionError("Cannot approach " + npc.getId());
    }
    private static void click(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int option) {
        int[] codes = {60, 92, 27, 107}; ByteBuf b = Unpooled.buffer(4);
        b.writeByte((codes[option - 1] + f.clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(npc.getIndex() >>> 8); b.writeByte(npc.getIndex() + 128); f.send(b); inputs++; f.run(4);
    }
    private static void choose(Native950ProductionThirdPassAcceptance.Fixture f, int row) { check(f.player.getNative950Dialogues().interfaceId() == 1188, "options visible"); f.response(1188, 8 + 5 * (row - 1)); inputs++; f.drain(); }
    private static void next(Native950ProductionThirdPassAcceptance.Fixture f) { int face = f.player.getNative950Dialogues().interfaceId(); check(face == 1184 || face == 1191 || face == 1186, "speech visible"); f.response(face, face == 1186 ? 8 : 15); inputs++; f.drain(); }
    private static void pages(Native950ProductionThirdPassAcceptance.Fixture f) { for (int i = 0; i < 20; i++) { int face = f.player.getNative950Dialogues().interfaceId(); if (face == -1 || face == 1188) return; next(f); } throw new AssertionError("Speech loop"); }
    private static void haggle(Native950ProductionThirdPassAcceptance.Fixture f, NPC wyson) { click(f, wyson, 1); pages(f); choose(f, 1); pages(f); }
    private static void count(Native950ProductionThirdPassAcceptance.Fixture f, long count) { ByteBuf b = Unpooled.buffer(9); b.writeByte((120 + f.clientCipher.getAsInt()) & 255); b.writeLong(count); f.send(b); inputs++; f.drain(); }
    private static void pause(Native950ProductionThirdPassAcceptance.Fixture f) { ByteBuf b = Unpooled.buffer(1); b.writeByte((11 + f.clientCipher.getAsInt()) & 255); f.send(b); inputs++; f.drain(); }
}
