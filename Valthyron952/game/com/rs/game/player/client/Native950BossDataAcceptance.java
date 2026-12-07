package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
/** Real-cache proof for authored data and the fail-closed presentation manifest. */
public final class Native950BossDataAcceptance {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950BossProfiles.verify("king-black-dragon");
        Native950BossPresentation.verify("king-black-dragon");
        if(Native950BossProfiles.profile("king-black-dragon",50).hp!=4500)throw new AssertionError("KBD LP");
        if(Native950BossProfiles.accuracy(Native950BossProfiles.profile("king-black-dragon",50),0)!=1132)throw new AssertionError("Wiki accuracy override");
        if(!Native950BossPresentation.allows("king-black-dragon","PROJ",3442))throw new AssertionError("Pinned fire projectile");
        if(Native950BossPresentation.allows("king-black-dragon","SPOT",1))throw new AssertionError("Foreign graphic authorized");
        if(Native950BossPresentation.allowsGraphic(new com.rs.game.Graphics(3441)))throw new AssertionError("Unscoped graphic authorized");
        if(Native950BossAttacks.load("king-black-dragon").names().size()!=5)throw new AssertionError("Attack table incomplete");
        System.out.println("PASS boss data: KBD profile + 33 cache pins + presentation manifest; wiki accuracy, foreign/scopeless graphic refusal, five attacks");
        System.exit(0);
    }
}