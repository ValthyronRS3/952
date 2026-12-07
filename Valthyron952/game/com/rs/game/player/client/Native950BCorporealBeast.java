package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.*;

/** Corporeal Beast's quest-gated public room and free timed private encounters. */
final class Native950BCorporealBeast implements Native950BossModule {
    static final String KEY="corporeal-beast";
    static final WorldTile HOME=new WorldTile(2985,4383,2), ARRIVAL=new WorldTile(2974,4384,2), PASSAGE=new WorldTile(2971,4382,2), OUTSIDE=new WorldTile(2970,4384,2);
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(2974,4371,2999,4396,2);
    private static final Native950BossEntrances.Entrance[] ENTRANCES={new Native950BossEntrances.Entrance(38811,PASSAGE,new String[]{"Investigate","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM,Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
    private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY,new WorldTile(30,32,0),new Native950Instances.Copy(368,544,8,8,2,0,0,0,0)))
        .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(200).timerMaxPlayers(1).spawnSpeeds(true).instanceStruct(30556,-1)
        .onBuilt(s->s.open(ARENA,Native950BossRandom.live()).spawn(8133,HOME,new Native950BCorporealBeastEncounter())).build();
    private Native950BossBattle publicBattle;
    Native950BCorporealBeast(){Native950BossLairState.register(KEY,38815,11430,v->v==0?37749:v==1?37750:-1,false,0);}
    public String key(){return KEY;}
    public int[] npcIds(){return new int[]{8133,8127};}
    public int[] objectIds(){return new int[]{38811,38815,37749,37750,37928,37929};}
    public List<Native950BossStanding.Row> standing(){return Collections.singletonList(new Native950BossStanding.Row(8133,2992,4383,2,Native950BossStanding.Action.SUPPRESS,KEY,"Replace old edge-of-room spawn with centre spawn"));}
    public int populateRegion(int region){if(region!=HOME.getRegionId()||publicBattle!=null&&!publicBattle.closed())return 0;publicBattle=Native950BossBattle.open(this,bossKey(),null,ARENA,Native950BossRandom.live());publicBattle.spawn(8133,HOME,new Native950BCorporealBeastEncounter());return 1;}
    public void worldCleared(){publicBattle=null;}
    private boolean exit(Player p,WorldObject o,int option){
        if(o==null||o.getId()!=38811||option!=1)return false;Native950BossInstances.Session s=Native950BossInstances.of(p);
        if(s!=null&&KEY.equals(s.key()))return same(o,s.instance().tileOf(PASSAGE));return ARENA.contains(p)&&same(o,PASSAGE);
    }
    public boolean acceptsObject(Player p,WorldObject o,int option){return exit(p,o,option)||Native950BossEntrances.accepts(this,ENTRANCES,p,o,option)||caveObject(o,option);}
    public void useObject(Player p,WorldObject o,int option){
        if(exit(p,o,option)){if(!Native950BossInstances.leave(p))p.setNextWorldTile(new WorldTile(OUTSIDE));return;}
        if(caveObject(o,option)){cave(p,o);return;}
        Native950BossEntrances.use(this,ENTRANCES,p,o,option,spec,(pl,kind)->{
            String quest=Native950BossQuestGates.refusal(pl,143,"enter the Corporeal Beast's lair");if(quest!=null)return quest;
            return kind==Native950BossEntrances.Kind.ENTER_PUBLIC&&iron(pl)?"Ironman accounts must enter a private encounter.":null;
        },(pl,via)->{if(option==1){int count=0;for(Player other:World.getPlayers())if(other!=null&&!other.hasFinished()&&ARENA.contains(other))count++;pl.sendMessage("You peek through the passage. There "+(count==1?"is 1 player":"are "+count+" players")+" in the public chamber.");}else pl.setNextWorldTile(new WorldTile(ARRIVAL));});
    }
    private static boolean caveObject(WorldObject o,int option){if(o==null||option!=1)return false;
        return (o.getId()==38815||o.getId()==37749||o.getId()==37750)&&same(o,new WorldTile(3209,3780,0))
            ||o.getId()==37928&&same(o,new WorldTile(2883,4370,2))||o.getId()==37929&&same(o,new WorldTile(2918,4382,2));}
    private static void cave(Player p,WorldObject o){
        String gate=Native950BossQuestGates.refusal(p,143,"enter this cave");if(gate!=null){p.sendMessage(gate);return;}
        if(o.getId()==37928){p.setNextWorldTile(new WorldTile(3214,3782,0));return;}
        if(o.getId()==37929){p.setNextWorldTile(new WorldTile(p.getX()<2920?2921:2917,4384,2));return;}
        if(p.getAttackedByDelay()>Utils.currentTimeMillis()){p.sendMessage("You cannot enter this cave while you are in combat.");return;}
        if(o.getId()==37750){p.sendMessage("The cave entrance has collapsed.");return;}p.setNextWorldTile(new WorldTile(2885,4372,2));
    }
    private static boolean iron(Player p){return p.isIronMan()||p.isHCIronMan()||p.isNoviceIronMan()||p.isExpertIronMan()||p.isIntermediateIronMan();}
    private static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
    public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
    public WorldTile devTile(){return portalDestination();}
    public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?new WorldTile(OUTSIDE):null;}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(ENTRANCES);Native950BCorporealBeastEncounter.verifyWeapons();if(!Native950BossAreas.floorFree(HOME,5))throw new IllegalStateException("Corporeal Beast centre footprint is blocked");}
}
