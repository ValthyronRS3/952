package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real paired-cache Fixate targeting, tooltip state, discovery and persistence checks. */
public final class Native950ArchaeologyFixateAcceptance {
    static int checks;
    static void check(boolean b, String why) { checks++; if (!b) throw new AssertionError(why); }
    static Native950ArchaeologyState.Progress state(Player p) { return Native950ArchaeologyState.progress(p); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950ArchaeologyFixate.verify();
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("fixate-check")) {
                tokens(f); daily(f); casting(f); discoveries(f); death(f);
            }
            return null;
        }).get(240, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failures");
        System.out.println("PASS: " + checks + " Fixate checks; native item/spell/dialogue routing, charges, tooltip, discovery, save/death.");
    }
    static void tokens(Native950InventionP2Fixture f) {
        check(Native950ArchaeologyFixate.charges(f.player) == 0, "New account has no charges without outfit");
        f.give(Native950ArchaeologyFixate.TOKEN, 52);
        f.item(Native950ArchaeologyFixate.TOKEN, 1);
        check(state(f.player).fixateCharges == 1 && f.amount(Native950ArchaeologyFixate.TOKEN) == 51, "Native Redeem consumes exactly one");
        f.input.beginTick();
        f.item(Native950ArchaeologyFixate.TOKEN, 3);
        check(state(f.player).fixateCharges == 50 && f.amount(Native950ArchaeologyFixate.TOKEN) == 2, "Redeem all respects 50-token cap");
        f.input.beginTick();
        f.item(Native950ArchaeologyFixate.TOKEN, 1);
        check(state(f.player).fixateCharges == 50 && f.amount(Native950ArchaeologyFixate.TOKEN) == 2, "At-cap redemption preserves item");
        int slot = f.slot(Native950ArchaeologyFixate.TOKEN);
        f.player.getInventory().items.set(slot, new Item(995, 2));
        check(!Native950ArchaeologyFixate.redeem(f.player, slot, "Redeem"), "Stale token slot refused");
        check(state(f.player).fixateCharges == 50, "Stale item did not award charges");
        Native950ArchaeologyFixate.sync(f.player); f.drain();
        check(f.player.getVarsManager().getValue(9563) == 50, "Token tooltip varp");
        f.clearInventory();
    }
    static final int[] SLOTS = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
    static void wear(Native950InventionP2Fixture f, boolean all) {
        for (int i = 0; i < 5; i++) f.player.getEquipment().getItems().set(SLOTS[i], all ? new Item(Native950ArchaeologyBoosts.MASTER[i], 1) : null);
        Native950ArchaeologyFixate.sync(f.player);
    }
    static void daily(Native950InventionP2Fixture f) {
        wear(f, true);
        check((state(f.player).flags & (15 << 16)) == 0, "Outfit ownership does not unlock Hands of Glory relics");
        check(Native950ArchaeologyFixate.charges(f.player) == 53, "Master outfit grants 3 daily plus token charges");
        check(f.player.getVarsManager().getValue(6621) == 33, "Native master outfit visibility varp");
        wear(f, false);
        check(Native950ArchaeologyFixate.charges(f.player) == 53, "Owned outfit daily energy remains when unworn");
        check(f.player.getVarsManager().getValue(6621) != 33, "Removing outfit clears worn visibility");
        Native950ArchaeologyState.Progress s = state(f.player);
        s.fixateUses = 3; s.fixateDay = Native950ArchaeologyFixate.today() - 1; Native950ArchaeologyState.store(f.player, s);
        Native950ArchaeologyFixate.sync(f.player);
        check(state(f.player).fixateUses == 3, "Online session does not reset daily uses at midnight");
        Native950ArchaeologyFixate.resetDay(f.player, Native950ArchaeologyFixate.today());
        check(state(f.player).fixateUses == 0 && state(f.player).fixateCharges == 50, "Next-login soft reset preserves tokens");
    }
    static WorldObject site(Native950InventionP2Fixture f, int id) {
        WorldObject o = new WorldObject(id, 10, 0, f.player.getX() + 1, f.player.getY(), f.player.getPlane());
        World.spawnObject(o); return o;
    }
    static void cast(Native950InventionP2Fixture f, WorldObject o, int face, int row) {
        int hash = face << 16 | 1;
        ByteBuf b = Unpooled.buffer(19); b.writeByte((90 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeShort(row);
        b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeMediumLE(0xffffff); b.writeIntLE(o.getId());
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); f.send(b);
    }
    static void choice(Native950InventionP2Fixture f,int row) {
        Native950ArchaeologyFixateUi.View v=Native950ArchaeologyFixateUi.view(f.player);
        if(v==null)return;
        if(row>=v.artefacts.length){f.button(720,18,-1,-1,1);return;}
        Native950InventionConfirmUiAcceptance.response(f,720,Native950ArchaeologyFixateUi.BUTTONS[row],-1);
        Native950InventionConfirmUiAcceptance.response(f,848,21,-1);
    }
    static void casting(Native950InventionP2Fixture f) {
        Native950PowersUi.bootstrap(f.player); f.drain();
        WorldObject o = site(f, 117101);
        Native950ArchaeologyData.Hotspot h = Native950Archaeology.hotspot(o);
        try {
            f.level(Skills.ARCHAEOLOGY, 1); // The spell can target a hotspot above the player's level.
            check(h.level > 1 && h.artefacts.length >= 2, "Multi-artefact high-level test hotspot");
            int tokens = state(f.player).fixateCharges;
            cast(f, o, 1461, 206); choice(f, 1);
            check(state(f.player).fixateArtefact == h.artefacts[1] && state(f.player).fixateUses == 1, "Native target +720/848 chooses artefact above excavation level");
            check(state(f.player).fixateCharges == tokens, "Daily energy consumed before tokens");
            check(f.player.getVarsManager().getBitValue(47450) > 0, "Native tooltip artefact index");
            f.button(1461, 1, 206, -1, 2);
            Native950InventionConfirmUiAcceptance.response(f,848,21,-1);
            check(state(f.player).fixateArtefact == -1 && state(f.player).fixateUses == 1, "Right-click Clear does not refund energy");
            cast(f, o, 1461, 206); choice(f, h.artefacts.length);
            check(state(f.player).fixateUses == 1 && state(f.player).fixateArtefact == -1, "Cancel spends no energy");
            cast(f, o, 1461, 206); World.removeObject(o); choice(f, 0);
            check(state(f.player).fixateUses == 1, "Removed target refused at selection");
            World.spawnObject(o);
            WorldObject distant = new WorldObject(o.getId(), 10, 0, o.getX() + 20, o.getY(), o.getPlane()); World.spawnObject(distant);
            try { check(!Native950ArchaeologyFixate.choose(f.player, distant, h.artefacts[0]), "Remote target refused"); } finally { World.removeObject(distant); }
            check(!Native950ArchaeologyFixate.choose(f.player, o, 995), "Arbitrary item refused");
            check(Native950ArchaeologyFixate.choose(f.player, o, h.artefacts[0]), "Second daily charge");
            check(Native950ArchaeologyFixate.choose(f.player, o, h.artefacts[1]), "Third daily charge");
            check(state(f.player).fixateUses == 3 && state(f.player).fixateCharges == tokens, "Three daily casts before tokens");
            check(Native950ArchaeologyFixate.choose(f.player, o, h.artefacts[0]), "Token after daily exhaustion");
            check(state(f.player).fixateCharges == tokens - 1, "One token spent");
            Native950FeatureState saved = Native950FeatureState.capture(f.player);
            Native950ArchaeologyFixate.clear(f.player); saved.restore(f.player);
            check(state(f.player).fixateArtefact == h.artefacts[0] && state(f.player).fixateUses == 3, "Checkpoint restores fixation and energy");
        } finally { World.removeObject(o); }
    }
    static void discoveries(Native950InventionP2Fixture f) {
        f.place(new WorldTile(3217, 3258, 0)); f.level(Skills.ARCHAEOLOGY, 120); f.clearInventory();
        WorldObject o = site(f, 117101);
        Native950ArchaeologyData.Hotspot h = Native950Archaeology.hotspot(o);
        try {
            int chosen = h.artefacts[1];
            check(Native950ArchaeologyFixate.choose(f.player, o, chosen), "Discovery fixation");
            Native950ArchaeologyData.Hotspot other = Native950ArchaeologyData.hotspot(116393);
            check(Native950ArchaeologyFixate.preferred(f.player, other) == -1 && state(f.player).fixateArtefact == chosen, "Different hotspot preserves fixation");
            f.give(49584, 1);
            for (int i = 1; i < 28; i++) f.player.getInventory().items.set(i, new Item(995, 1));
            Native950Archaeology.setRemaining(f.player, h, 1);
            check(Native950Archaeology.start(f.player, o), "Excavation starts");
            Action action = f.player.getActionManager().getAction(); action.processWithDelay(f.player);
            f.player.getActionManager().forceStop();
            check(state(f.player).fixateArtefact == chosen && f.amount(chosen) == 0, "Full backpack preserves fixation");
            f.clearInventory(); f.give(49584, 1); Native950Archaeology.setRemaining(f.player, h, 1);
            check(Native950Archaeology.start(f.player, o), "Excavation retry starts");
            f.player.getActionManager().getAction().processWithDelay(f.player); f.player.getActionManager().forceStop();
            check(f.amount(chosen) == 1 && state(f.player).fixateArtefact == -1, "Successful discovery yields selected artefact once");
            check(Native950Archaeology.captureArtefactHistory(f.player)[0] == chosen, "Fixate participates in bad-luck history");
            check(f.player.getVarsManager().getBitValue(47450) == 0, "Discovery clears tooltip fixation");
        } finally { World.removeObject(o); }
    }
    /** A direct engine death reset clears the fixture's transient router bindings; run it last. */
    static void death(Native950InventionP2Fixture f) {
        Native950ArchaeologyState.Progress before = state(f.player);
        before.fixateArtefact = Native950ArchaeologyData.hotspot(117101).artefacts[0];
        Native950ArchaeologyState.store(f.player, before);
        f.player.reset(true);
        Native950ArchaeologyState.Progress after = state(f.player);
        check(after.fixateArtefact == before.fixateArtefact && after.fixateUses == before.fixateUses
                && after.fixateCharges == before.fixateCharges && after.flags == before.flags, "Death preserves fixation, energy and outfit ownership");
    }
}
