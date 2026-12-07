package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Shared lair lifecycle for the two separately identified Queen encounters. */
abstract class Native950BKalphiteQueenBase implements Native950BossModule {
    final boolean exiled;final int first,second;final WorldTile home,arrival,outside,exit;
    final int[][] cocoons,guards;final Native950BossAreas.Area arena;final Native950BossInstanceSpec spec;
    Native950BossBattle publicBattle;
    private final Native950BossEntrances.Entrance[] entrance;
    Native950BKalphiteQueenBase(boolean exiled){
        this.exiled=exiled;first=exiled?16707:1158;second=exiled?16708:1160;
        home=new WorldTile(exiled?2967:3477,exiled?1704:9493,0);arrival=new WorldTile(exiled?2967:3508,exiled?1711:9493,0);
        outside=new WorldTile(exiled?2992:3446,exiled?1614:9496,0);exit=new WorldTile(exiled?2965:3508,exiled?1712:9494,0);
        arena=exiled?Native950BossAreas.rect(2944,1680,3007,1727,0):Native950BossAreas.rect(3464,9480,3511,9523,0);
        cocoons=exiled?new int[][]{{2946,1702,2},{2950,1696,1},{2950,1712,3},{2955,1695,1},{2965,1716,3},{2978,1711,3}}:new int[][]{{3465,9494,2},{3472,9508,2},{3477,9481,1},{3480,9481,1},{3486,9519,3},{3489,9519,3},{3493,9483,1},{3502,9501,0},{3502,9504,0}};
        guards=exiled?new int[][]{{16705,2958,1711},{16705,2970,1710},{16706,2958,1697},{16706,2971,1697}}:new int[][]{{1157,3495,9489},{1157,3496,9502}};
        Native950BossEntrances.Kind[] kinds={Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE};
        entrance=new Native950BossEntrances.Entrance[]{new Native950BossEntrances.Entrance(exiled?82017:23610,new WorldTile(exiled?2993:3445,exiled?1612:9497,0),new String[]{exiled?"Enter":"Climb down","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},kinds)};
        spec=Native950BossInstanceSpec.builder(key()).template(Native950Instances.Template.timed(key(),new WorldTile(exiled?23:52,exiled?47:21,0),new Native950Instances.Copy(exiled?368:432,exiled?208:1184,8,8,0,0,0,0,0)))
            .arrival(arrival).exit(outside).grave(arrival).maxPlayers(200).timerMaxPlayers(1).spawnSpeeds(true).instanceStruct(exiled?30555:30554,-1)
            .onBuilt(s->spawn(s.open(arena,Native950BossRandom.live()))).build();
        if(!exiled){Native950BossLairState.register(key(),82049,16280,v->v==0?82050:v==1?82051:-1,true,0);Native950BossLairState.register(key(),48802,16280,v->v==0?3827:v==1?3828:-1,true,0);Native950BossLairState.register(key(),48803,16281,v->v==0?23609:v==1?23610:-1,true,1);}
    }
    public String key(){return exiled?"exiled-kalphite-queen":"kalphite-queen";}
    public int[] objectIds(){return exiled?new int[]{82017,82018,82019,82021}:new int[]{82049,82050,82051,48802,48803,23609,23610,3829,3832};}
    public int[] itemIds(){return exiled?NONE:new int[]{954};}
    public List<Native950BossStanding.Row> standing(){
        if(exiled)return Collections.emptyList();List<Native950BossStanding.Row> rows=new ArrayList<>();
        int[][] old={{1158,3484,9491},{1157,3472,9497},{1157,3480,9508},{1157,3492,9490},{1157,3495,9505}};
        for(int[] r:old)rows.add(new Native950BossStanding.Row(r[0],r[1],r[2],0,Native950BossStanding.Action.SUPPRESS,key(),"Replace stale 910 placements with the verified queen and two guardian homes"));return rows;
    }
    public int populateRegion(int region){if(region!=home.getRegionId()||publicBattle!=null&&!publicBattle.closed())return 0;publicBattle=Native950BossBattle.open(this,bossKey(),null,arena,Native950BossRandom.live());spawn(publicBattle);return guards.length+1;}
    private void spawn(Native950BossBattle b){b.setAddRewards(1156,Native950BossBattle.AddRewards.NONE);b.spawn(first,home,new Native950BKalphiteQueenEncounter(this));spawnGuards(b);}
    void spawnGuards(Native950BossBattle b){for(int[] r:guards)b.spawn(r[0],new WorldTile(r[1],r[2],0),new Native950BKalphiteQueenGuard(key(),r[0]));}
    private boolean at(WorldObject o,int x,int y){return o!=null&&o.getX()==x&&o.getY()==y&&o.getPlane()==0;}
    private boolean bossDoor(WorldObject o){return exiled?o.getId()==82017&&at(o,2993,1612):(o.getId()==48803||o.getId()==23609||o.getId()==23610)&&at(o,3445,9497);}
    private boolean surface(WorldObject o){return !exiled&&(o.getId()==82049||o.getId()==82050||o.getId()==82051)&&at(o,3228,3107);}
    private boolean exit(Player p,WorldObject o,int option){
        Native950BossInstances.Session s=Native950BossInstances.of(p);WorldTile t=s!=null&&key().equals(s.key())?s.instance().tileOf(exit):exit;
        return o.getId()==(exiled?82018:3832)&&option==(exiled?5:1)&&t!=null&&o.getX()==t.getX()&&o.getY()==t.getY()&&o.getPlane()==t.getPlane();
    }
    public boolean acceptsObject(Player p,WorldObject o,int option){
        if(o==null||p==null)return false;if(exit(p,o,option))return true;
        if(bossDoor(o))return option>=1&&option<=5&&(exiled||Native950BossLairState.value(p,16281)==1);
        if(surface(o))return option==1;
        if(!exiled)return option==1&&o.getId()==3829&&at(o,3419,9510);
        return option==1&&(o.getId()==82021&&at(o,2944,1657)||o.getId()==82019&&(o.getX()==3236&&o.getY()==2858||o.getX()==3238&&o.getY()==2856));
    }
    public void useObject(Player p,WorldObject o,int option){
        if(!acceptsObject(p,o,option))return;
        if(exit(p,o,option)){if(!Native950BossInstances.leave(p))p.setNextWorldTile(new WorldTile(outside));return;}
        if(surface(o)){if(Native950BossLairState.value(p,16280)==0)attachRope(p,o);else p.setNextWorldTile(new WorldTile(3420,9510,0));return;}
        if(!exiled&&o.getId()==3829){p.setNextWorldTile(new WorldTile(3228,3106,0));return;}
        if(exiled&&o.getId()==82019){p.setNextWorldTile(new WorldTile(2949,1658,0));return;}
        if(exiled&&o.getId()==82021){p.setNextWorldTile(new WorldTile(3235,2858,0));return;}
        WorldObject resolved=exiled?o:new WorldObject(23610,o.getType(),o.getRotation(),o);
        Native950BossEntrances.use(this,entrance,p,resolved,option,spec,null,(pl,via)->pl.setNextWorldTile(new WorldTile(arrival)));
    }
    public boolean acceptsItemOnObject(Player p,WorldObject o,int item){return !exiled&&item==954&&(surface(o)&&Native950BossLairState.value(p,16280)==0||bossDoor(o)&&Native950BossLairState.value(p,16281)==0);}
    public void useItemOnObject(Player p,WorldObject o,int slot,int item){if(acceptsItemOnObject(p,o,item))attachRope(p,o,slot);}
    private void attachRope(Player p,WorldObject o){attachRope(p,o,p.getInventory().getItems().getThisItemSlot(954));}
    private void attachRope(Player p,WorldObject o,int slot){int bit=surface(o)?16280:16281;if(Native950BossLairState.value(p,bit)!=0)return;
        if(slot<0||!Native950BossLairState.consumeAndSet(p,bit,1,slot,954)){p.sendMessage("You need a rope to climb down.");return;}
        p.sendMessage("You attach the rope to the tunnel entrance.");}
    public void worldCleared(){publicBattle=null;}
    public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return arena.contains(p)||s!=null&&key().equals(s.key())?new WorldTile(arrival):null;}
    public WorldTile portalDestination(){return new WorldTile(outside);}
    public WorldTile devTile(){return new WorldTile(arrival);}
    public void verifyCacheBindings(){Native950BossProfiles.verify(key());Native950BossPresentation.verify(key());if(exiled)Native950BossEntrances.verify(entrance);if(!Native950BossAreas.floorFree(home,5))throw new IllegalStateException("Queen home blocked");for(int[] r:guards)if(!Native950BossAreas.floorFree(new WorldTile(r[1],r[2],0),4))throw new IllegalStateException("Guardian home blocked");}
}
