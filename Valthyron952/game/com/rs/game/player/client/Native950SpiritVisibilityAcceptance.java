package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Two native connections prove personal spirit filtering in actual NPC_INFO and interaction authority. */
public final class Native950SpiritVisibilityAcceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        System.out.println("PASS spirit visibility: " + checks + " checks; owner-only ordinary/divine NPC_INFO, non-owner clicks refused, unrelated NPCs preserved, collection removals and per-player simultaneous spirits.");
        System.exit(0);
    }
    private static boolean published(Native950QuestTestFixture f, NPC npc) {
        for (int id : f.view.viewport().snapshot().indices) if (id == npc.getIndex()) return true;
        return false;
    }
    private static void sync(Native950QuestTestFixture f, NPC... npcs) {
        f.view.viewport().synchronize(f.player, f.channel, 15, false, Arrays.asList(npcs));
        f.drain();
        check(f.frames.stream().anyMatch(frame -> frame.kind == ServerPacket.NPC_INFO), "No real NPC_INFO frame");
    }
    private static void run() throws Exception {
        try (Native950QuestTestFixture a = new Native950QuestTestFixture("spirit-owner", new WorldTile(3217, 3258, 0), 1);
             Native950QuestTestFixture b = new Native950QuestTestFixture("spirit-viewer", new WorldTile(3217, 3259, 0), 2)) {
            WorldObject fire = new WorldObject(70755, 10, 0, 3218, 3258, 0);
            NPC ordinary = Native950FireSpirit.spawn(a.player, fire);
            NPC divine = Native950DivinationBuffs.spawnSpirit(a.player, fire);
            NPC theirs = Native950DivinationBuffs.spawnSpirit(b.player, fire);
            NPC unrelated = Native950DivinationHall.place(1, new WorldTile(3219, 3258, 0), 0);
            try {
                check(ordinary != null && divine != null && theirs != null, "Spirit spawn failed");
                sync(a, ordinary, divine, theirs, unrelated); sync(b, ordinary, divine, theirs, unrelated);
                check(published(a, ordinary) && published(a, divine) && !published(a, theirs), "Owner did not see exactly own spirits");
                check(!published(b, ordinary) && !published(b, divine) && published(b, theirs), "Other player saw private spirits");
                check(published(a, unrelated) && published(b, unrelated), "Unrelated NPC hidden");
                check(a.view.canInteract(a.player, ordinary.getIndex()) && a.view.canInteract(a.player, divine.getIndex()), "Owner cannot click visible spirit");
                check(!b.view.canInteract(b.player, ordinary.getIndex()) && !b.view.canInteract(b.player, divine.getIndex()), "Hidden spirit can be targeted");
                check(Native950DivinationBuffs.collectSpirit(b.player, divine) && !divine.hasFinished(), "Non-owner collected divine spirit directly");
                check(Native950DivinationBuffs.collectSpirit(a.player, divine) && divine.hasFinished(), "Owner collection failed");
                sync(a, ordinary, divine, theirs, unrelated); sync(b, ordinary, divine, theirs, unrelated);
                check(!published(a, divine) && !published(b, divine), "Collected spirit remained in a viewport");
                Native950FireSpirit.despawn(ordinary);
                sync(a, ordinary, divine, theirs, unrelated);
                check(!published(a, ordinary) && published(a, unrelated), "Ordinary despawn damaged unrelated view");
                check(Native950DivinationBuffs.collectSpirit(b.player, theirs) && theirs.hasFinished(), "Second owner cannot collect own spirit");
            } finally {
                Native950FireSpirit.forget(a.player);
                for (NPC n : Native950DivinationBuffs.spirits(a.player)) Native950DivinationBuffs.collectSpirit(a.player, n);
                for (NPC n : Native950DivinationBuffs.spirits(b.player)) Native950DivinationBuffs.collectSpirit(b.player, n);
                if (!unrelated.hasFinished()) World.removeNative950Npc(unrelated);
            }
        }
    }
}