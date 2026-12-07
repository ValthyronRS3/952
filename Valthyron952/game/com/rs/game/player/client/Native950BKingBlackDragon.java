package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.*;

/** King Black Dragon public-lair takeover and free, timed private encounters. No persistent module slots. */
final class Native950BKingBlackDragon implements Native950BossModule {
    static final String KEY="king-black-dragon";
    static final WorldTile HOME=new WorldTile(2269,4697,0), ARRIVAL=new WorldTile(2273,4681,0), EXIT=new WorldTile(2273,4680,0);
    static final Native950BossAreas.Area LAIR=Native950BossAreas.rect(2255,4678,2289,4712,0);
    private static final Native950BossEntrances.Kind[] KINDS={Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.ENTER_PUBLIC,Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE};
    private static final Native950BossEntrances.Entrance[] ENTRANCES={
        new Native950BossEntrances.Entrance(77834,new WorldTile(3051,3521,0),new String[]{"Activate","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},KINDS),
        new Native950BossEntrances.Entrance(1816,new WorldTile(3069,10249,0),new String[]{"Enter lair","Public encounter","Private encounter","Join private encounter","Rejoin last private encounter"},KINDS)};
    private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY,new WorldTile(33,9,0),new Native950Instances.Copy(280,584,8,8,0,0,0,0,0)))
        .arrival(ARRIVAL).exit(Native950KingBlackDragon.EDGEVILLE_RETURN).grave(ARRIVAL).maxPlayers(200).timerMaxPlayers(1)
        .spawnSpeeds(true).instanceStruct(30558,-1).onBuilt(s->s.open(LAIR,Native950BossRandom.live()).spawn(50,HOME,new Native950BKingBlackDragonEncounter())).build();
    private Native950BossBattle publicBattle;
    private final Map<Player,Route> pendingRoutes=new WeakHashMap<Player,Route>();
    private static final class Route{final boolean wilderness;final long until;Route(boolean w){wilderness=w;until=Native950BossClock.now()+200;}}
    public String key(){return KEY;}
    public int[] npcIds(){return new int[]{50};}
    public int[] objectIds(){return new int[]{77834,1816,1817,101305};}
    public List<Native950BossStanding.Row> standing(){return Arrays.asList(
        new Native950BossStanding.Row(50,2269,4697,0,Native950BossStanding.Action.ADOPT,KEY,"950 cache home; native standing KBD receives the encounter"),
        new Native950BossStanding.Row(50,2270,4701,0,Native950BossStanding.Action.SUPPRESS,KEY,"Obsolete 910 home"));}
    public void adopt(NPC npc){if(npc.getId()!=50)return;if(publicBattle==null||publicBattle.closed())publicBattle=Native950BossBattle.open(this,bossKey(),null,LAIR,Native950BossRandom.live());publicBattle.adopt(npc,new Native950BKingBlackDragonEncounter());}
    public void worldCleared(){publicBattle=null;pendingRoutes.clear();}
    public boolean isAuthoredRow(int id,int x,int y,int plane){return id==50&&x==HOME.getX()&&y==HOME.getY()&&plane==0;}
    private boolean exit(Player p,WorldObject o,int option){
        if(o==null||o.getId()!=1817||option!=1)return false;
        Native950BossInstances.Session session=Native950BossInstances.of(p);
        WorldTile tile=session!=null&&KEY.equals(session.key())?session.instance().tileOf(EXIT):EXIT;
        return tile!=null&&o.getX()==tile.getX()&&o.getY()==tile.getY()&&o.getPlane()==tile.getPlane();
    }
    public boolean acceptsObject(Player p,WorldObject o,int option){return exit(p,o,option)||Native950BossEntrances.accepts(this,ENTRANCES,p,o,option)||(o!=null&&o.getId()==101305&&Native950KingBlackDragon.acceptsObject(p,o,option));}
    /** Cache1816 is rotated 2x1: its visual rectangle overlaps the single clear tile beyond the boulder.
     * The generic rectangle strategy cannot stand inside it; retain ordinary walking to this exact safe tile. */
    public WorldTile approach(Player p,WorldObject o,int option){
        return o!=null&&o.getId()==1816&&o.getX()==3069&&o.getY()==10249&&o.getPlane()==0&&o.getType()==10&&o.getRotation()==1
            &&option>=1&&option<=5&&Native950BossAreas.floorFree(Native950KingBlackDragon.LAVA_MAZE_RETURN,1)
            ?new WorldTile(Native950KingBlackDragon.LAVA_MAZE_RETURN):null;
    }
    public void useObject(Player p,WorldObject o,int option){
        if(exit(p,o,option)){
            if(!Native950BossInstances.leave(p)){Object back=p.getTemporaryAttributtes().get(Native950KingBlackDragon.RETURN_KEY);p.setNextWorldTile(new WorldTile(back instanceof WorldTile?(WorldTile)back:Native950KingBlackDragon.EDGEVILLE_RETURN));}
            clear(p);return;
        }
        if(o.getId()==101305){String reason=Native950KingBlackDragon.useObject(p,o,option);if(reason!=null)p.sendMessage(reason);return;}
        if(!Native950BossEntrances.accepts(this,ENTRANCES,p,o,option))return;
        if(p.getTeleBlockDelay()>Utils.currentTimeMillis()){p.sendMessage("You cannot enter the lair while you are teleport blocked.");return;}
        boolean wilderness=o.getId()==1816;
        if(option<=2){Native950KingBlackDragon.useObject(p,o,option);return;}
        pendingRoutes.put(p,new Route(wilderness));
        Native950BossEntrances.use(this,ENTRANCES,p,o,option,spec,(pl,kind)->pl.getTeleBlockDelay()>Utils.currentTimeMillis()?"You cannot enter the lair while you are teleport blocked.":null,null);
        applyPendingRoute(p);
    }
    private void applyPendingRoute(Player p){
        Route route=pendingRoutes.get(p);if(route==null)return;
        if(Native950BossClock.now()>route.until){pendingRoutes.remove(p);return;}
        Native950BossInstances.Session session=Native950BossInstances.of(p);if(session==null||!KEY.equals(session.key()))return;
        WorldTile back=route.wilderness?Native950KingBlackDragon.LAVA_MAZE_RETURN:Native950KingBlackDragon.EDGEVILLE_RETURN;
        session.instance().setReturnTile(p,back);p.getTemporaryAttributtes().put(Native950KingBlackDragon.RETURN_KEY,back);
        if(route.wilderness){p.getTemporaryAttributtes().put(Native950KingBlackDragon.BONUS_KEY,Boolean.TRUE);p.sendMessage("You have been awarded a 10% damage bonus against the KBD for entering via the Wilderness. This effect will reset when you exit the area.");}
        else p.getTemporaryAttributtes().remove(Native950KingBlackDragon.BONUS_KEY);
        pendingRoutes.remove(p);
    }
    public void afterMovement(Player p,int x,int y,int plane){applyPendingRoute(p);if(!inside(p)){p.getTemporaryAttributtes().remove(Native950KingBlackDragon.BONUS_KEY);p.getTemporaryAttributtes().remove(Native950KingBlackDragon.RETURN_KEY);}}
    public void playerTick(Player p){applyPendingRoute(p);}
    public void onLogout(Player p){clear(p);}
    public void onPlayerDeath(Player p){clear(p);}
    private void clear(Player p){pendingRoutes.remove(p);p.getTemporaryAttributtes().remove(Native950KingBlackDragon.BONUS_KEY);p.getTemporaryAttributtes().remove(Native950KingBlackDragon.RETURN_KEY);}
    static boolean inside(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return LAIR.contains(p)||(s!=null&&KEY.equals(s.key()));}
    public WorldTile graveTile(Player p){return inside(p)?new WorldTile(ARRIVAL):null;}
    public WorldTile portalDestination(){return new WorldTile(Native950KingBlackDragon.EDGEVILLE_RETURN);}
    public WorldTile devTile(){return new WorldTile(ARRIVAL);}
    Native950BossInstanceSpec instanceSpec(){return spec;}
    public String describe(Player p){return "King Black Dragon: public and private encounters; default normal instance settings.";}
    public void verifyCacheBindings(){Native950MoleShield.verify();Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(ENTRANCES);if(!Native950BossAreas.floorFree(HOME,5))throw new IllegalStateException("KBD home footprint is blocked");}
}
