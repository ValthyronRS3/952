package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/** Checks the recovered guide roles, all frame bases/audio archives, and their encrypted NPC_INFO path. */
public final class Native950EliteBossVisualsAcceptance {
    static int checks;
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("elite-boss-av-"));
            world.execute(() -> { run(world, store); return null; }).get(600, TimeUnit.SECONDS);
            System.out.println("PASS Native950EliteBossVisualsAcceptance: " + checks + " checks"); System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }
    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950EliteBossVisuals.verify();
        check(true, "seven typed guide roles match live skeletons and all embedded sounds exist");
        NPC banker = NPC.createNative950Diagnostic(494, new WorldTile(3217,3257,0)); world.addAuthoredNpc(banker,null,0);
        Native950BossSeamAcceptance.Client client = new Native950BossSeamAcceptance.Client(world,"eliteavcheck",1,
                new int[]{11,13,17,19},new WorldTile(3222,3218,0),Native950InstanceAcceptance.content(Native950Bindings.tryLoad()),store,banker);
        try {
            for (Native950EliteBossVisuals.Role role : Native950EliteBossVisuals.Role.values()) {
                Native950BossModule module = new Native950BossModule() { public String key() { return role.key; } };
                Native950BossBattle battle = Native950BossBattle.open(module,null,null,
                        Native950BossAreas.rect(3200,3200,3240,3240,0),Native950BossRandom.seeded(1));
                try {
                    battle.roster().admit(client.player);
                    NPC npc = battle.spawn(role.npc,new WorldTile(3225,3216,0),Native950BossProfiles.profile(role.key,role.npc),new Native950BossEncounter() {
                        public boolean allowsBlockedHome() { return true; }
                        public boolean aggressive(Native950BossFight f) { return false; }
                        public boolean tick(Native950BossFight f) { return false; }
                    });
                    Native950BossFight fight = battle.fight(npc);
                    Native950BossSeamAcceptance.tick(3); client.drain(); int first = client.frames.size();
                    battle.after(1,"verified Elite boss role",b -> Native950EliteBossVisuals.play(fight,role));
                    Native950BossSeamAcceptance.tick(2); client.drain();
                    check(Native950BHeartVisualsAcceptance.npcAnim(new ArrayList<>(client.frames.subList(first,client.frames.size())),role.sequence),
                            role + " sequence " + role.sequence + " reaches NPC_INFO");
                } finally { battle.close(); Native950BossSeamAcceptance.tick(1); }
            }
            check(Native950BossHooks.failures().isEmpty(),"no isolated hook failures");
            client.healthy("Elite boss AV");
        } finally { world.releaseForTest(client.session); client.released=true; }
    }
}
