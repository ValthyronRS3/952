package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.List;

/** The three independent Kings, their public island and a shared free private lair. */
final class Native950BDagannothKings implements Native950BossModule {
    static final String KEY="dagannoth-kings";
    static final int[] IDS={2881,2882,2883};
    static final WorldTile[] HOMES={new WorldTile(2906,4448,0),new WorldTile(2911,4451,0),new WorldTile(2913,4445,0)};
    static final WorldTile ARRIVAL=new WorldTile(2900,4446,0),PRIVATE_ARRIVAL=new WorldTile(2900,4449,0),EXIT=new WorldTile(1912,4367,0);
    static final Native950BossAreas.Area LAIR=Native950BossAreas.rect(2900,4436,2928,4462,0);
    /** BOSSAUTH vorago: the battle area also covers the water ring the spinolyps sit in (their wiki pins lie outside the islet). */
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(2896,4430,2934,4468,0);
    private static final Native950BossEntrances.Entrance[] ENTRANCES={new Native950BossEntrances.Entrance(10230,new WorldTile(1911,4367,0),
        new String[]{"Climb down","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},
        new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
    private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY,new WorldTile(20,33,0),new Native950Instances.Copy(360,552,8,8,0,0,0,0,0)))
        .arrival(PRIVATE_ARRIVAL).exit(EXIT).grave(ARRIVAL).maxPlayers(200).timerMaxPlayers(0).spawnSpeeds(true).instanceStruct(30557,-1)
        .onBuilt(s->spawn(s.open(ARENA,Native950BossRandom.live()))).onEntered(Native950AchievementDagannoth::entered).build();
    private Native950BossBattle publicBattle;
    public String key(){return KEY;}
    public int[] npcIds(){return IDS.clone();}
    public int[] objectIds(){return new int[]{10230,10229,97412};}
    public List<Native950BossStanding.Row> standing(){return Arrays.asList(
        new Native950BossStanding.Row(2881,2909,4441,0,Native950BossStanding.Action.SUPPRESS,KEY,"Supreme uses cache/wiki home 2906,4448"),
        new Native950BossStanding.Row(2882,2911,4454,0,Native950BossStanding.Action.SUPPRESS,KEY,"Prime uses cache/wiki home 2911,4451"),
        new Native950BossStanding.Row(2883,2920,4448,0,Native950BossStanding.Action.SUPPRESS,KEY,"Rex uses cache/wiki home 2913,4445"));}
    public int populateRegion(int region){
        if(region!=11589||publicBattle!=null&&!publicBattle.closed())return 0;
        publicBattle=Native950BossBattle.open(this,bossKey(),null,ARENA,Native950BossRandom.live());spawn(publicBattle);return 3;
    }
    private static void spawn(Native950BossBattle battle){battle.setState(new Native950AchievementDagannoth.Trace());for(int i=0;i<IDS.length;i++)battle.spawn(IDS[i],HOMES[i],new Native950BDagannothKingEncounter(IDS[i]));
        for(int[] s:Native950BDagannothKingSpinolyp.PINS)battle.spawn(s[0],new WorldTile(s[1],s[2],0),new Native950BDagannothKingSpinolyp(s[0])); // BOSSAUTH vorago: the spinolyps (wiki Spinolyp pins)
        // BOSSAUTH vorago: the retail boss bar per King (structs 4917 Supreme, 4918 Prime, 4919 Rex), each viewer seeing the King they fight
        Native950BossHud.trackPerViewer(battle,p->king(battle,p),n->n.getId()==2881?4917:n.getId()==2882?4918:n.getId()==2883?4919:-1);
    }
    public void worldCleared(){publicBattle=null;}
    /** The King of this battle a viewer is attacking, or null. */
    static NPC king(Native950BossBattle battle,Player p){NPC t=p==null||p.getNative950Combat()==null?null:p.getNative950Combat().engagedTarget(p);return t!=null&&t.getId()>=2881&&t.getId()<=2883&&Native950BossBattle.of(t)==battle?t:null;}
    public boolean isAuthoredRow(int id,int x,int y,int plane){for(int i=0;i<IDS.length;i++)if(id==IDS[i]&&x==HOMES[i].getX()&&y==HOMES[i].getY()&&plane==0)return true;return false;}
    private boolean exit(Player p,WorldObject o,int option){
        if(o==null||o.getId()!=10229||option!=1)return false;
        WorldTile source=new WorldTile(2899,4446,0);Native950BossInstances.Session s=Native950BossInstances.of(p);
        WorldTile at=s!=null&&KEY.equals(s.key())?s.instance().tileOf(source):source;
        return at!=null&&o.getX()==at.getX()&&o.getY()==at.getY()&&o.getPlane()==at.getPlane();
    }
    private static boolean rock(WorldObject o,int option){return o!=null&&o.getId()==97412&&o.getX()==1912&&o.getY()==4368&&o.getPlane()==0&&option==1;}
    public boolean acceptsObject(Player p,WorldObject o,int option){return exit(p,o,option)||rock(o,option)||Native950BossEntrances.accepts(this,ENTRANCES,p,o,option);}
    public void useObject(Player p,WorldObject o,int option){
        if(exit(p,o,option)){if(!Native950BossInstances.leave(p)){if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.setNextWorldTile(new WorldTile(EXIT));}return;}
        if(rock(o,option)){WorldTile destination=new WorldTile(1912,p.getY()>4368?4367:4369,0);if(Native950BossAreas.floorFree(destination,1))p.setNextWorldTile(destination);return;}
        Native950BossEntrances.use(this,ENTRANCES,p,o,option,spec,null,(player,via)->{if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.setNextWorldTile(new WorldTile(ARRIVAL));});
    }
    public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return LAIR.contains(p)||s!=null&&KEY.equals(s.key())?new WorldTile(ARRIVAL):null;}
    public WorldTile portalDestination(){return new WorldTile(EXIT);}
    public WorldTile devTile(){return new WorldTile(ARRIVAL);}
    Native950BossInstanceSpec instanceSpec(){return spec;}
    public String describe(Player p){return "Dagannoth Kings: three independent kings, style immunities, public/private island. Spinolyp mechanics remain unverified.";}
    public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(ENTRANCES);for(WorldTile tile:HOMES)if(!Native950BossAreas.floorFree(tile,3))throw new IllegalStateException("Blocked Dagannoth King home "+tile);}
}
