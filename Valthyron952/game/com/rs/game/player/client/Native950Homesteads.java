package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.player.Player;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** July 2026 shared housing: five actual plots in one continuously walkable cache landscape.
 * Durable membership never moves or rewrites the personal housing save. World-thread service. */
public final class Native950Homesteads {
    public static final String TEMPLATE="homestead-2026";
    public static final int SOURCE_X=3968,SOURCE_Y=2048,SIZE=192;
    // Exact loc137474 plot-boundary rectangles, paired 950 cache. Plot signs139141..139145.
    public static final int[][] PLOTS={{88,136},{136,72},{88,8},{24,32},{16,96}};
    public static final int HUB_X=104,HUB_Y=100;
    private static Native950HomesteadsStore store;
    private static Native950HomesteadsStore.State registry;
    private static IOException failed;
    private static Path testProfiles;
    static void useProfilesForTests(Path profiles){testProfiles=profiles;}
    private static Path profiles()throws IOException{if(testProfiles!=null)return testProfiles;String value=System.getenv("OPENNXT_PLAYER_SAVE_PATH");if(value==null||value.isEmpty())throw new IOException("Offline house requires character persistence");return Paths.get(value);}
    private static final Map<Long,Live> scenes=new LinkedHashMap<Long,Live>();
    private static final Map<String,Invitation> invitations=new HashMap<String,Invitation>();
    private Native950Homesteads(){}
    static final class Live {
        final long id;final Map<String,Integer> plots;final Map<String,Native950HousingState> houses;final Map<String,Integer> levels=new LinkedHashMap<String,Integer>();
        Native950Instances.Instance instance;
        Live(long id,Map<String,Integer> plots,Map<String,Native950HousingState> houses){this.id=id;this.plots=new LinkedHashMap<String,Integer>(plots);this.houses=new LinkedHashMap<String,Native950HousingState>(houses);for(String user:plots.keySet())levels.put(user,loadConstructionLevel(user));}
    }
    private static final class Invitation {final long estate,expires;Invitation(long e){estate=e;expires=System.currentTimeMillis()+300000L;}}
    private static void ready()throws IOException{if(failed!=null)throw failed;if(registry!=null)return;try{if(store==null)store=Native950HomesteadsStore.configured();registry=store.load();}catch(IOException e){failed=e;throw e;}}
    static void useStoreForTests(Native950HomesteadsStore value)throws IOException{if(!scenes.isEmpty())throw new IllegalStateException("Live estates exist");store=value;registry=null;failed=null;invitations.clear();ready();}
    private static String key(Player p){return p==null?null:Native950SocialState.canonical(p.getUsername());}
    private static boolean refuse(Player p,String text){if(p!=null)p.sendMessage(text);return false;}
    private static boolean available(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null;}
    private static Native950HomesteadsStore.Estate membership(String user){if(registry==null)return null;for(Native950HomesteadsStore.Estate e:registry.estates.values())if(e.plots.containsKey(user))return e;return null;}
    public static boolean member(Player p){try{ready();return membership(key(p))!=null;}catch(IOException e){return false;}}
    static boolean activeMemberForEntry(Player p)throws IOException{ready();Native950HomesteadsStore.Estate e=membership(key(p));return e!=null&&e.finalised;}
    public static boolean activeMember(Player p){try{ready();Native950HomesteadsStore.Estate e=membership(key(p));return e!=null&&e.finalised;}catch(IOException e){return false;}}
    public static boolean organiser(Player p){try{ready();Native950HomesteadsStore.Estate e=membership(key(p));return e!=null&&e.founder.equals(key(p));}catch(IOException e){return false;}}
    public static boolean publicAccess(Player p){try{ready();Native950HomesteadsStore.Estate e=membership(key(p));return e!=null&&e.publicAccess;}catch(IOException e){return false;}}
    public static Map<String,Integer> members(Player p){try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null)return Collections.emptyMap();Map<String,Integer> plots=new LinkedHashMap<String,Integer>();for(Map.Entry<String,Integer> row:e.plots.entrySet())plots.put(row.getKey(),row.getValue()+1);return Collections.unmodifiableMap(plots);}catch(IOException e){return Collections.emptyMap();}}
    public static String name(Player p){try{ready();Native950HomesteadsStore.Estate e=membership(key(p));return e==null?null:e.title.isEmpty()?"Unfinished homestead":e.title;}catch(IOException e){return null;}}
    public static List<String> publicNames(){try{ready();List<String> list=new ArrayList<String>();for(Native950HomesteadsStore.Estate e:registry.estates.values())if(e.finalised&&e.publicAccess)list.add(e.title);return Collections.unmodifiableList(list);}catch(IOException e){return Collections.emptyList();}}
    private static void commit(Native950HomesteadsStore.Estate e,boolean remove)throws IOException{
        Map<Long,Native950HomesteadsStore.Estate> all=new LinkedHashMap<Long,Native950HomesteadsStore.Estate>(registry.estates);
        if(remove)all.remove(e.id);else all.put(e.id,e);
        Native950HomesteadsStore.State next=new Native950HomesteadsStore.State(Math.max(registry.nextId,e.id+1),all);store.save(next);registry=next;
    }
    public static boolean create(Player p){if(!available(p))return false;try{ready();if(membership(key(p))!=null)return refuse(p,"You already belong to a homestead.");if(!Native950HousingState.get(p).owned)return refuse(p,"Obtain your own house plot first.");Map<String,Integer> plots=new LinkedHashMap<String,Integer>();plots.put(key(p),0);commit(new Native950HomesteadsStore.Estate(registry.nextId,1,"",key(p),false,false,plots),false);p.sendMessage("Invite up to four nearby house owners, then name and finalise your homestead with the housing wizard.");return true;}catch(IOException|IllegalArgumentException e){return refuse(p,"The homestead could not be saved safely. Your house is unchanged.");}}
    public static boolean invite(Player p,Player target){if(!available(p)||!available(target)||p==target)return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||!e.founder.equals(key(p)))return refuse(p,"Only the homestead organiser can invite new members.");if(e.plots.size()>=5)return refuse(p,"All five plots have members.");if(membership(key(target))!=null||!Native950HousingState.get(target).owned)return refuse(p,"That player must own a house and have no current homestead.");if(p.getPlane()!=target.getPlane()||Math.max(Math.abs(p.getX()-target.getX()),Math.abs(p.getY()-target.getY()))>15)return refuse(p,"Stand near the player you want to invite.");invitations.put(key(target),new Invitation(e.id));target.sendMessage(p.getDisplayName()+" invited you to a homestead. Speak to the housing wizard to accept within five minutes.");p.sendMessage("Invitation sent.");return true;}catch(IOException bad){return refuse(p,"Homestead membership is currently unavailable.");}}
    public static boolean accept(Player p){if(!available(p))return false;try{ready();Invitation invitation=invitations.get(key(p));if(invitation==null||invitation.expires<System.currentTimeMillis())return refuse(p,"You have no current homestead invitation.");Native950HomesteadsStore.Estate e=registry.estates.get(invitation.estate);if(e==null||e.plots.size()>=5||membership(key(p))!=null||!Native950HousingState.get(p).owned)return refuse(p,"That invitation can no longer be accepted.");Map<String,Integer> plots=new LinkedHashMap<String,Integer>(e.plots);int slot=0;while(plots.containsValue(slot))slot++;plots.put(key(p),slot);commit(e.change(e.title,e.founder,e.publicAccess,e.finalised,plots),false);invitations.remove(key(p));p.sendMessage("You joined the homestead. Your own rooms, furniture and storage are preserved. The new plot appears when the homestead next unloads.");return true;}catch(IOException|IllegalArgumentException bad){return refuse(p,"The membership change could not be saved; your house is unchanged.");}}
    public static boolean finalise(Player p,String title){if(!available(p))return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||!e.founder.equals(key(p)))return refuse(p,"Only the organiser can name the homestead.");if(e.finalised)return refuse(p,"A homestead name is permanent. Leave and form another to use a different name.");if(e.plots.size()<2)return refuse(p,"Invite at least one other house owner before finalising the homestead.");String canon=Native950HomesteadsStore.canonicalTitle(title);if(canon==null)return refuse(p,"Choose a name of 1 to 20 letters, numbers or single spaces.");for(Native950HomesteadsStore.Estate other:registry.estates.values())if(canon.equals(Native950HomesteadsStore.canonicalTitle(other.title)))return refuse(p,"That homestead name is already in use.");commit(e.change(title.trim().replace('_',' '),e.founder,e.publicAccess,true,e.plots),false);p.sendMessage("Your homestead is ready. Enter your house or select Homestead centre at a house portal.");return true;}catch(IOException|IllegalArgumentException bad){return refuse(p,"The homestead could not be finalised safely.");}}
    public static boolean setPublic(Player p,boolean value){if(!available(p))return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||!e.founder.equals(key(p)))return refuse(p,"Only the organiser can change visitor access.");commit(e.change(e.title,e.founder,value,e.finalised,e.plots),false);p.sendMessage(value?"The homestead now appears in the public list.":"Only members may enter the homestead.");return true;}catch(IOException bad){return refuse(p,"The privacy change was not saved.");}}
    public static boolean swapPlot(Player p,int plot){if(!available(p))return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||plot<1||plot>5)return false;plot--;if(e.plots.containsValue(plot))return refuse(p,"That plot already belongs to a member.");Map<String,Integer> plots=new LinkedHashMap<String,Integer>(e.plots);plots.put(key(p),plot);commit(e.change(e.title,e.founder,e.publicAccess,e.finalised,plots),false);p.sendMessage("Your plot swap will take effect after everyone leaves the homestead.");return true;}catch(IOException bad){return refuse(p,"Your plot assignment could not be saved.");}}
    public static boolean leaveMembership(Player p){if(!available(p))return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null)return false;Map<String,Integer> plots=new LinkedHashMap<String,Integer>(e.plots);plots.remove(key(p));if(plots.isEmpty())commit(e,true);else{String founder=e.founder.equals(key(p))?plots.keySet().iterator().next():e.founder;commit(e.change(e.title,founder,e.publicAccess,e.finalised,plots),false);}if(inside(p)){Native950HousingUi.close(p);Native950Instances.onLogout(p);}p.sendMessage("You left the homestead. Your personal house, furniture and storage are unchanged.");return true;}catch(IOException bad){return refuse(p,"Your membership was not changed because it could not be saved safely.");}}

    private static Live live(Player p){Native950Instances.Instance i=Native950Instances.of(p);if(i==null||i.released()||!TEMPLATE.equals(i.template().name))return null;for(Live s:scenes.values())if(s.instance==i)return s;return null;}
    public static boolean inside(Player p){Live s=live(p);return s!=null&&(s.instance.containsTile(p)||s.instance.containsTile(p.getNextWorldTile()));}
    public static String sceneName(Player p){Live live=live(p);if(live==null)return null;Native950HomesteadsStore.Estate e=registry==null?null:registry.estates.get(live.id);return e==null||e.title.isEmpty()?"Homestead":e.title;}
    public static Map<String,Integer> sceneMembers(Player p){Live live=live(p);if(live==null)return Collections.emptyMap();Map<String,Integer> members=new LinkedHashMap<String,Integer>();for(Map.Entry<String,Integer> e:live.plots.entrySet())members.put(e.getKey(),e.getValue()+1);return Collections.unmodifiableMap(members);}
    public static Native950Instances.Instance instance(Player p){Live s=live(p);return s==null?null:s.instance;}
    private static int plotAt(Live s,WorldTile p){if(s==null||p==null||!s.instance.containsTile(p))return -1;int x=p.getX()-(s.instance.regionId()>>8)*64,y=p.getY()-(s.instance.regionId()&255)*64;for(int i=0;i<5;i++)if(x>=PLOTS[i][0]&&x<PLOTS[i][0]+48&&y>=PLOTS[i][1]&&y<PLOTS[i][1]+48)return i;return -1;}
    public static int plot(Player p){Live s=live(p);int n=plotAt(s,p);return n>=0?n:plotAt(s,p==null?null:p.getNextWorldTile());}
    public static String ownerName(Player p){Live s=live(p);int plot=plot(p);if(s==null||plot<0)return null;for(Map.Entry<String,Integer> e:s.plots.entrySet())if(e.getValue()==plot)return e.getKey();return null;}
    public static Player owner(Player p){String n=ownerName(p);Live live=live(p);Native950HomesteadsStore.Estate e=membership(n);return e==null||live==null||e.id!=live.id?null:online(n);}
    public static Native950HousingState house(Player p){Live s=live(p);String n=ownerName(p);if(s==null||n==null)return Native950HousingState.EMPTY;Player online=online(n);return online==null?s.houses.get(n):Native950HousingState.get(online);}
    public static int baseX(Player p){Live s=live(p);int n=plot(p);return s==null||n<0?-1:(s.instance.regionId()>>8)*64+PLOTS[n][0];}
    public static int baseY(Player p){Live s=live(p);int n=plot(p);return s==null||n<0?-1:(s.instance.regionId()&255)*64+PLOTS[n][1];}
    private static Player online(String name){if(name==null)return null;for(Player p:World.getPlayers())if(p!=null&&p.isNative950()&&!p.hasFinished()&&name.equals(key(p)))return p;return null;}
    public static int sceneConstructionLevel(Player p){Live live=live(p);String user=ownerName(p);if(live==null||user==null)return 1;Player online=online(user);Integer level=live.levels.get(user);return online!=null?Native950Housing.level(online):level==null?1:level;}
    private static int loadConstructionLevel(String name){Player p=online(name);if(p!=null)return Native950Housing.level(p);try{Native950Save save=new Native950SaveStore(profiles()).load(name);if(save==null)throw new IOException("Offline profile missing");return Native950Save.levelForXp(com.rs.game.player.Skills.CONSTRUCTION,save.skills().xp(com.rs.game.player.Skills.CONSTRUCTION));}catch(IOException e){throw new IllegalStateException("Offline house level unavailable",e);}}
    private static Native950HousingState loadHouse(String name)throws IOException{Player p=online(name);if(p!=null)return Native950HousingState.get(p);Native950Save saved=new Native950SaveStore(profiles()).load(name);if(saved==null)throw new IOException("House owner profile is missing");Native950HousingState house=Native950HousingState.decode(saved.skillProgress().features().get(Native950HousingState.TAG));if(!house.owned)throw new IOException("House owner has no plot");return house;}
    private static void discardReleased(){Iterator<Live> it=scenes.values().iterator();while(it.hasNext())if(it.next().instance.released())it.remove();}
    public static boolean enter(Player p,boolean centre){if(!available(p))return false;try{ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||!e.finalised)return refuse(p,"Join and finalise a homestead with the housing wizard first.");return enter(p,e,centre);}catch(IOException|IllegalArgumentException|IllegalStateException bad){System.err.println("[Housing] Homestead entry refused: "+bad.getMessage());return refuse(p,"The homestead could not be loaded safely. All personal plots are unchanged.");}}
    public static boolean visit(Player p,String title){if(!available(p))return false;try{ready();String canon=Native950HomesteadsStore.canonicalTitle(title);for(Native950HomesteadsStore.Estate e:registry.estates.values())if(e.finalised&&canon!=null&&canon.equals(Native950HomesteadsStore.canonicalTitle(e.title))){if(!e.publicAccess&&!e.plots.containsKey(key(p)))return refuse(p,"That homestead is private.");return enter(p,e,true);}return refuse(p,"No available homestead has that name.");}catch(IOException|IllegalArgumentException|IllegalStateException bad){return refuse(p,"The homestead could not be loaded safely.");}}
    /** Everything that can fail through cache/profile reads happens before teleport rune custody. */
    public static final class EntryPlan {
        final Player player;final Native950Instances.Instance prior;final Native950HomesteadsStore.Estate estate;
        final Live live;final Native950Instances.Prepared scene;final WorldTile target;final boolean centre;final Native950InstanceRegion previousRegion;
        EntryPlan(Player p,Native950HomesteadsStore.Estate e,Live live,Native950Instances.Prepared scene,WorldTile target,boolean centre){player=p;prior=Native950Instances.of(p);estate=e;this.live=live;this.scene=scene;this.target=new WorldTile(target);this.centre=centre;this.previousRegion=live.instance==null?null:live.instance.region();}
        public WorldTile destination(){return new WorldTile(target);}
        public void validate(Player p){
            if(player!=p||Native950Instances.of(p)!=prior||registry.estates.get(estate.id)!=estate)throw new IllegalStateException("Stale homestead entry plan");
            if(scene!=null){scene.validate(p);Live current=scenes.get(live.id);if(current!=null&&!current.instance.released())throw new IllegalStateException("Homestead was opened by another player");}
            else if(live.instance.released()||scenes.get(live.id)!=live||live.instance.region()!=previousRegion)throw new IllegalStateException("Homestead scene changed");
            if(scene==null&&prior==null&&!World.isFloorFree(live.instance.entryTile().getPlane(),live.instance.entryTile().getX(),live.instance.entryTile().getY()))throw new IllegalStateException("Homestead admission tile is blocked");
        }
    }
    public static EntryPlan prepareEnter(Player p,boolean centre)throws IOException{
        ready();Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||!e.finalised)throw new IllegalStateException("A finalised homestead membership is required");return prepareEnter(p,e,centre);
    }
    private static EntryPlan prepareEnter(Player p,Native950HomesteadsStore.Estate e,boolean centre)throws IOException{
        if(!available(p))throw new IllegalStateException("Player is not ready to enter");
        discardReleased();Live live=scenes.get(e.id);Native950Instances.Prepared prepared=null;
        if(Native950Instances.of(p)!=null&&(live==null||Native950Instances.of(p)!=live.instance))throw new IllegalStateException("Leave the current instance first");
        if(live==null){Map<String,Native950HousingState> houses=new LinkedHashMap<String,Native950HousingState>();for(String member:e.plots.keySet())houses.put(member,loadHouse(member));live=new Live(e.id,e.plots,houses);prepared=prepareScene(p,live,houses);}
        Integer plot=centre?null:live.plots.get(key(p));WorldTile target;
        if(prepared==null)target=plot==null?live.instance.localTile(HUB_X,HUB_Y,0):arrival(live.instance,plot,live.houses.get(key(p)));
        else if(plot==null)target=prepared.entryTile();
        else{target=null;int bx=PLOTS[plot][0],by=PLOTS[plot][1];Native950HousingState own=live.houses.get(key(p));
            if(own!=null)for(int[] t:Native950HousingPortals.houseArrivals(own)){if(target!=null)break;if(t[0]<1||t[1]<1||t[0]>46||t[1]>46)continue;WorldTile c=prepared.localTile(bx+t[0],by+t[1],t[2]);if(prepared.floorFree(c))target=c;}
            for(int pass=0;target==null&&pass<2;pass++)for(int x=pass==0?24:1;target==null&&x<(pass==0?25:47);x++)for(int y=pass==0?18:1;target==null&&y<(pass==0?19:47);y++){WorldTile t=prepared.localTile(bx+x,by+y,0);if(prepared.floorFree(t))target=t;}if(target==null)throw new IllegalStateException("No clear plot arrival");}
        return new EntryPlan(p,e,live,prepared,target,centre);
    }
    /** No cache/profile I/O. Call immediately after preflight on the same native world tick. */
    public static Native950Instances.Instance installEntry(Player p,EntryPlan plan){
        if(plan==null)throw new IllegalArgumentException("Prepared entry required");plan.validate(p);
        if(plan.scene!=null){Live current=scenes.get(plan.live.id);if(current!=null&&!current.instance.released())throw new IllegalStateException("Homestead was opened by another player");plan.live.instance=Native950Instances.install(p,plan.scene);scenes.put(plan.live.id,plan.live);}
        else if(plan.live.instance.released()||scenes.get(plan.live.id)!=plan.live)throw new IllegalStateException("Homestead was unloaded");
        else if(plan.prior==null&&!Native950Instances.join(p,plan.live.instance))throw new IllegalStateException("Homestead admission failed");
        p.resetWalkSteps();p.setNextWorldTile(plan.target);p.loadMapRegions();return plan.live.instance;
    }
    private static boolean enter(Player p,Native950HomesteadsStore.Estate e,boolean centre)throws IOException{
        EntryPlan plan=prepareEnter(p,e,centre);installEntry(p,plan);Native950HousingUi.enter(p,centre?null:p,false);return true;
    }
    private static WorldTile arrival(Native950Instances.Instance i,int plot,Native950HousingState own){int bx=PLOTS[plot][0],by=PLOTS[plot][1];
        // Land beside the member's placed house portal when there is one (wiki House portal (wood)).
        if(own!=null)for(int[] t:Native950HousingPortals.houseArrivals(own)){if(t[0]<1||t[1]<1||t[0]>46||t[1]>46)continue;WorldTile c=i.localTile(bx+t[0],by+t[1],t[2]);if(World.isFloorFree(c.getPlane(),c.getX(),c.getY()))return c;}
        for(int pass=0;pass<2;pass++)for(int x=pass==0?24:1;x<(pass==0?25:47);x++)for(int y=pass==0?18:1;y<(pass==0?19:47);y++){WorldTile t=i.localTile(bx+x,by+y,0);if(World.isFloorFree(0,t.getX(),t.getY()))return t;}throw new IllegalStateException("No clear plot arrival");}
    static Native950HousingScene.Prepared prepareEdit(Player p,Native950HousingState house){Live live=live(p);if(live==null||!key(p).equals(ownerName(p)))throw new IllegalStateException("Only your current plot can be edited");Native950HomesteadsStore.Estate e=membership(key(p));if(e==null||e.id!=live.id)throw new IllegalStateException("Homestead membership changed");Map<String,Native950HousingState> houses=new LinkedHashMap<String,Native950HousingState>(live.houses);houses.put(key(p),house);Native950Instances.Prepared prepared=prepareScene(p,live,houses);return new Native950HousingScene.Prepared(prepared,house,live,houses);}
    static void validateEdit(Player p,Native950HousingScene.Prepared prepared){Live live=live(p);Native950HomesteadsStore.Estate e=membership(key(p));if(live!=prepared.estate||e==null||e.id!=live.id||!key(p).equals(ownerName(p)))throw new IllegalStateException("Homestead ownership changed");}
    static void installed(Native950HousingScene.Prepared prepared){if(prepared.estate!=null){prepared.estate.houses.clear();prepared.estate.houses.putAll(prepared.houses);}}
    private static Native950Instances.Prepared prepareScene(Player p,Live live,Map<String,Native950HousingState> houses){
        List<Native950Instances.Copy> copies=new ArrayList<Native950Instances.Copy>();copies.add(Native950Instances.Copy.extended(SOURCE_X/8,SOURCE_Y/8,24,24,0,0,0,0,0));
        for(int z=1;z<4;z++)for(int x=0;x<24;x++)for(int y=0;y<24;y++)copies.add(Native950Instances.Copy.extended(Native950HousingScene.GRASS_CHUNK_X,Native950HousingScene.GRASS_CHUNK_Y,1,1,1,x,y,z,0));
        Native950Instances.Template template=Native950Instances.Template.shared(TEMPLATE,new WorldTile(HUB_X,HUB_Y,0),copies.toArray(new Native950Instances.Copy[0]));
        final int[] anchor={-1,-1};
        return Native950Instances.prepare(p,template,region->{
            if(anchor[0]<0){anchor[0]=region.getBaseChunkX()*8;anchor[1]=region.getBaseChunkY()*8;}
            for(int z=1;z<4;z++)for(int x=0;x<64;x++){Arrays.fill(region.forceGetRegionMap().getMasks()[z][x],-1);Arrays.fill(region.forceGetRegionMapClipedOnly().getMasks()[z][x],-1);}
            for(Map.Entry<String,Integer> assignment:live.plots.entrySet()){
                int slot=assignment.getValue(),bx=anchor[0]+PLOTS[slot][0],by=anchor[1]+PLOTS[slot][1];
                Native950HousingScene.decoratePlot(region,bx,by,houses.get(assignment.getKey()),true);
            }
        });
    }
}
