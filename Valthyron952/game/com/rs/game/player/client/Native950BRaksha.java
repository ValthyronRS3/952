package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/**
 * Raksha, the Shadow Colossus (wiki revid 37182356, Strategies 37179725). Orthen Oubliette under the Anachronia Swamp
 * Fortress: surface door 118552 (multiloc, "Enter" child 118554) -> stairway 118555 -> antechamber -> Security gate 118556
 * (Enter / Join instance / Rejoin last instance). The wiki places Raksha here, NOT in the Shadow Reef (module 134 untouched).
 * Solo (800,000 LP) and duo (1,600,000 LP) are two instance specs; the wiki has no hard mode.
 *
 * <p>Tag-40 slot map (budget 128 bytes): slot 1 = {solo kills, duo kills} (the Beasts record keeps the combined count, as the
 * wiki says the modes are "combined ... for the purpose of the Final Boss title"); slots 14/15 are the framework's pet/records.
 */
final class Native950BRaksha implements Native950BossModule {
    static final String KEY="raksha";
    static final int RAKSHA=27352,SHACKLED=27351,SUBDUED=27353,POOL=27354,MANIFESTATION=27355,ENERGY=27356;
    static final int DOOR=118552,DOOR_UNLOCK=118553,DOOR_ENTER=118554,STAIRS=118555,GATE=118556,GATE_INSTANCE=118557,BLOCKER=118560,FRAGMENT=51081;
    static final int DOOR_VARBIT=48704,DOOR_OPEN_VALUE=41,QUEST=304;
    static final WorldTile DOOR_TILE=new WorldTile(5630,2127,0),SURFACE=new WorldTile(5631,2127,0),STAIRS_TILE=new WorldTile(5702,2847,1),
        DUNGEON=new WorldTile(5703,2847,1),GATE_TILE=new WorldTile(5759,2844,1),BLOCKER_TILE=new WorldTile(5759,2845,1),
        OUTSIDE=new WorldTile(5757,2847,1),ARRIVAL=new WorldTile(5762,2847,1),HOME=new WorldTile(5785,2845,1),
        CENTRE=new WorldTile(5778,2845,1),GRATE=new WorldTile(5740,2845,1),REWARD=new WorldTile(5746,2837,1);
    /** Whole copied square: antechamber (x 5722-5758) and oubliette (x 5761-5795), plane 1. */
    static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(5720,2816,5799,2879,1);
    static final Native950BossAreas.Area OUBLIETTE=Native950BossAreas.rect(5761,2831,5795,2863,1);
    static final Native950BossAreas.Area ANTECHAMBER=Native950BossAreas.rect(5722,2825,5758,2871,1);
    private static final Native950BossEntrances.Entrance[] ENTRANCES={
        new Native950BossEntrances.Entrance(GATE,GATE_TILE,new String[]{"Enter","Join instance","Rejoin last instance"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
    final Map<Native950BossInstances.Session,Native950BRakshaFight> fights=new IdentityHashMap<>();
    final Native950BossInstanceSpec solo=spec(1),duo=spec(2);
    static{try{Native950BossDevCommand.register("rakshafx",Native950BRaksha::fxCommand);}catch(IllegalStateException alreadyRegistered){}}

    /** {@code ;;nxt boss rakshafx <role>|list|seq <id>|spot <id>|clear}: live check of the fx.properties roles on the caller's Raksha. */
    static String fxCommand(Player p,String[] args){
        if(args==null||args.length==0||"list".equalsIgnoreCase(args[0].trim()))
            return "Raksha fx roles: "+new TreeSet<>(Native950BRakshaFight.FX.stringPropertyNames())+". Usage: ;;nxt boss rakshafx <role> | seq <id> | spot <id> | clear";
        Native950BossModule m=Native950BossRegistry.module(KEY);
        Native950BRakshaFight f=m instanceof Native950BRaksha?((Native950BRaksha)m).fight(p):null;
        if(f==null)return "Enter a Raksha instance first (;;nxt boss raksha tp, then the Security gate).";
        String first=args[0].trim().toLowerCase(Locale.ROOT);
        if(("seq".equals(first)||"spot".equals(first))&&args.length>1){
            try{return f.previewRaw(p,"seq".equals(first),Integer.parseInt(args[1].trim()));}catch(NumberFormatException e){return "The id must be an integer.";}}
        return f.preview(p,args[0].trim());
    }

    Native950BRaksha(){
        // The door varbit is quest 304. Value 41 is the cache Enter child; the quest publishes the real stage.
        Native950BossLairState.register(KEY,DOOR,DOOR_VARBIT,v->v==DOOR_OPEN_VALUE?DOOR_ENTER:DOOR_UNLOCK,false,0);
    }
    private Native950BossInstanceSpec spec(int players){
        return Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY,new WorldTile(ARRIVAL.getX()-5720,ARRIVAL.getY()-2816,1),Native950Instances.Copy.extended(715,352,10,8,1,0,0,1,0)))
            .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(players).timerMaxPlayers(players).spawnSpeeds(false).instanceStruct(45032,-1) // cache struct 45032 "Raksha", p3387=2
            .entryRefusal(Native950BRaksha::entryRefusal).onBuilt(s->built(s,players==2)).build();
    }
    static String entryRefusal(Player p){return Native950BossQuestGates.refusal(p,QUEST,"enter the Orthen Oubliette");}
    void built(Native950BossInstances.Session s,boolean duoMode){
        Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());
        Native950BRakshaFight fight=new Native950BRakshaFight(this,s,b,duoMode);fights.put(s,fight);fight.install();
    }
    public String key(){return KEY;}
    public int[] npcIds(){return new int[]{RAKSHA,SHACKLED,SUBDUED,POOL,MANIFESTATION,ENERGY};}
    public int[] objectIds(){return new int[]{DOOR,DOOR_UNLOCK,DOOR_ENTER,STAIRS,GATE,GATE_INSTANCE};}
    public int[] itemIds(){return new int[]{FRAGMENT};}
    Native950BRakshaFight fight(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?fights.get(s):null;}
    static boolean at(WorldTile t,WorldTile u){return t!=null&&u!=null&&t.getX()==u.getX()&&t.getY()==u.getY()&&t.getPlane()==u.getPlane();}
    private boolean instanceGate(Player p,WorldObject o){Native950BRakshaFight f=fight(p);return f!=null&&o.getId()==GATE_INSTANCE&&at(o,f.battle.tile(GATE_TILE));}
    public boolean acceptsObject(Player p,WorldObject o,int option){
        if(p==null||o==null)return false;
        switch(o.getId()){
            case DOOR:case DOOR_UNLOCK:case DOOR_ENTER:return option==1&&at(o,DOOR_TILE);
            case STAIRS:return option==1&&at(o,STAIRS_TILE);
            case GATE:return Native950BossEntrances.accepts(this,ENTRANCES,p,o,option);
            case GATE_INSTANCE:return (option==1||option==2)&&instanceGate(p,o);
            default:return false;
        }
    }
    public void useObject(Player p,WorldObject o,int option){
        if(!acceptsObject(p,o,option))return;
        switch(o.getId()){
            case DOOR:case DOOR_UNLOCK:case DOOR_ENTER:{String refusal=entryRefusal(p);if(refusal!=null){p.sendMessage(refusal);return;}p.setNextWorldTile(DUNGEON);return;}
            case STAIRS:p.setNextWorldTile(SURFACE);return;
            case GATE_INSTANCE:Native950BossInstances.leave(p);return;
            default:Native950BossEntrances.use(this,ENTRANCES,p,o,option,solo,(pl,kind)->entryRefusal(pl),(pl,via)->choose(pl));
        }
    }
    /**
     * "Enter": DIALOGUE-UI opens the 1591 instance window (struct 45032, max players 1-2): one player is the solo
     * encounter, two the duo. The solo/duo chat menu remains only when the window cannot be shown.
     */
    void choose(Player p){
        if(Native950BossInstanceWindow.open(p,duo,null,settings->begin(p,settings)))return;
        p.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("Raksha, the Shadow Colossus","Start a solo encounter.","Start a duo encounter.","Cancel.");}
            public void run(int face,int component){end();if(component==OPTION_1)begin(p,false);else if(component==OPTION_2)begin(p,true);}
            public void finish(){}
        });
    }
    boolean begin(Player p,boolean duoMode){
        if(Native950Instances.of(p)!=null){p.sendMessage("Leave your current instance first.");return false;}
        String refusal=entryRefusal(p);if(refusal!=null){p.sendMessage(refusal);return false;}
        return Native950BossInstances.create(p,duoMode?duo:solo,new Native950BossInstances.Settings())!=null;
    }
    /** The instance window's Start: max players 1 is the solo encounter, 2 the duo. */
    void begin(Player p,Native950BossInstances.Settings settings){
        boolean duoMode=settings.maxPlayers>=2;settings.maxPlayers=duoMode?2:1;
        if(!duoMode)settings.protection=Native950BossInstances.Protection.FFA;
        Native950BossInstanceUi.start(p,duoMode?duo:solo,()->entryRefusal(p),settings);
    }
    public boolean handlesNpc(Player p,NPC n,int option){Native950BRakshaFight f=fight(p);return option==1&&n!=null&&n.getId()==ENERGY&&f!=null&&f.ownsOrb(p,n);}
    public void interactNpc(Player p,NPC n,int option){Native950BRakshaFight f=fight(p);if(f!=null&&handlesNpc(p,n,option))f.expel(p,n);}
    /** Each player sees only the orbs of their own mind flay ("players are affected by their own set of shadow energies"). */
    public boolean visible(Player viewer,NPC n){if(n==null||n.getId()!=ENERGY)return true;for(Native950BRakshaFight f:fights.values())if(f.isOrb(n))return f.ownsOrb(viewer,n);return true;}
    public void afterMovement(Player p,int x,int y,int z){Native950BRakshaFight f=fight(p);if(f!=null)f.moved(p);}
    public void playerTick(Player p){if(p.getInventory().containsItem(FRAGMENT,1)){int n=p.getInventory().getAmountOf(FRAGMENT);p.getInventory().deleteItem(FRAGMENT,n);Native950BRakshaFight f=fight(p);if(f!=null)f.absorbFragments(p,n);}}
    public void onLogin(Player p){ /* Quest 304 publishes varbit 48704. Forcing 41 here would open the door for everyone. */ }
    public void onPlayerDeath(Player p){Native950BRakshaFight f=fight(p);if(f!=null)f.playerGone(p,true);}
    public void onLogout(Player p){Native950BRakshaFight f=fight(p);if(f!=null)f.playerGone(p,false);}
    public void worldTick(){fights.entrySet().removeIf(e->e.getKey().instance().released()||e.getValue().battle.closed()&&e.getKey().battle()!=e.getValue().battle);}
    public void worldCleared(){for(Native950BRakshaFight f:fights.values())f.clearFragments();fights.clear();}
    public WorldTile portalDestination(){return OUTSIDE;}
    public WorldTile devTile(){return OUTSIDE;}
    public String describe(Player p){Native950BRakshaFight f=fight(p);return f==null?"":"phase="+f.phase+" anima="+f.anima+(f.duo?" duo":" solo");}
    /** Kills per mode (slot 1): the Beasts struct keeps the combined count. */
    static int modeKills(Player p,boolean duoMode){return Native950BossState.getInt(p,KEY,1,duoMode?1:0);}
    static void recordMode(Player p,boolean duoMode){if(!Native950BossState.setInt(p,KEY,1,duoMode?1:0,modeKills(p,duoMode)+1))p.sendMessage("Your Raksha mode kill count could not be saved.");Native950LeaguesGlobal.raksha(p);}
    public void verifyCacheBindings(){
        Native950QuestPinFile.verify("/native950/bosses/"+KEY+"/pins.properties");
        Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(ENTRANCES);Native950BossDropTables.verify(KEY);Native950BossLairState.verify();
        Native950BossAttacks.load(KEY);Native950BRakshaFight.verifyFx();
        World.getRegion(Native950BRakshaFight.SHACKLES.getRegionId(),true);
        if(World.getObjectWithType(Native950BRakshaFight.SHACKLES,10)==null||World.getObjectWithType(Native950BRakshaFight.SHACKLES,10).getId()!=118562)throw new IllegalStateException("Raksha shackles 118562 moved");
        for(int[] c:Native950BRakshaFight.CRANES){WorldTile t=new WorldTile(c[0],c[1],1);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithType(t,10);if(o==null||o.getId()!=c[2])throw new IllegalStateException("Raksha crane "+c[2]+" moved from "+t);}
        for(WorldTile t:new WorldTile[]{SURFACE,DUNGEON,OUTSIDE,ARRIVAL,REWARD})if(!Native950BossAreas.floorFree(t,1))throw new IllegalStateException("Raksha tile blocked "+t);
        if(!Native950BossAreas.floorFree(GRATE,5)||!Native950BossAreas.floorFree(CENTRE,5))throw new IllegalStateException("Raksha footprint blocked");
        for(int[] c:Native950BRakshaFight.CLUSTERS)for(int i=0;i<5;i++){WorldTile t=Native950BRakshaFight.clusterTile(c,i);if(!Native950BossAreas.floorFree(t,1))throw new IllegalStateException("Raksha pool spot blocked "+t);}
    }
}
