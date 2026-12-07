package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
/** Open-world Chaos Elemental. Published mechanics; unpublished timings are recorded in the resource limitation ledger. */
final class Native950BChaosElemental implements Native950BossModule {
    static final String KEY="chaos-elemental";
    static final WorldTile HOME=new WorldTile(3261,3927,0);
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(3200,3905,3310,3970,0);
    private Native950BossBattle battle;
    public String key(){return KEY;}
    public int[] npcIds(){return new int[]{3200};}
    public List<Native950BossStanding.Row> standing(){return Arrays.asList(
            new Native950BossStanding.Row(3200,3274,3913,0,Native950BossStanding.Action.SUPPRESS,KEY,"Replace legacy coordinate with current wiki spawn pin"),
            new Native950BossStanding.Row(3200,HOME.getX(),HOME.getY(),HOME.getPlane(),Native950BossStanding.Action.SUPPRESS,KEY,"The boss module owns the current world-6-7 table spawn and attaches its encounter"));}
    public int populateRegion(int region){if(region!=HOME.getRegionId()||battle!=null&&!battle.closed())return 0;battle=Native950BossBattle.open(this,bossKey(),null,ARENA,Native950BossRandom.live());battle.setLootPolicy(Native950BChaosElementalLoot.POLICY);battle.spawn(3200,HOME,new Native950BChaosElementalEncounter());return 1;}
    public WorldTile devTile(){return new WorldTile(3261,3923,0);}
    public WorldTile portalDestination(){return null;}
    public void worldCleared(){battle=null;}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossDropTables.verify(KEY);if(!Native950BossAreas.floorFree(HOME,3))throw new IllegalStateException("Chaos Elemental wiki home is blocked");}
}
