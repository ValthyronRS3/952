package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Current unrestricted charter ports. Quest-gated destinations remain owned by their quests. */
public final class Native950CharterShips {
    private static Object verifiedStore;
    private static int cabinFeverKey=-1;
    private Native950CharterShips(){}
    static final class Port {
        final String name;final int[] crew;final WorldTile anchor,arrival;final WorldObject landmark;
        Port(String name,int[] crew,int x,int y,int ax,int ay,int object,int ox,int oy,int type,int rotation){
            this.name=name;this.crew=crew;anchor=new WorldTile(x,y,0);arrival=new WorldTile(ax,ay,0);landmark=new WorldObject(object,type,rotation,ox,oy,0);
        }
        boolean crew(int id){for(int n:crew)if(n==id)return true;return false;}
    }
    static final Port[] PORTS={
        new Port("Brimhaven",new int[]{4651,4656},2760,3239,2760,3238,271,2759,3238,11,3),
        new Port("Catherby",new int[]{4653,4656},2793,3407,2792,3407,103772,2788,3406,10,1),
        new Port("Musa Point",new int[]{4653,4655},2954,3157,2954,3156,271,2953,3158,11,3),
        new Port("Port Khazard",new int[]{4652,4654},2673,3144,2674,3144,17402,2674,3143,10,1),
        new Port("Port Sarim",new int[]{4650,4653,4656},3033,3190,3033,3191,104060,3033,3190,10,0)
    };
    // Rows are origin, columns destination. Khazard's return fares are intentionally asymmetric.
    private static final int[][] FARES={{0,480,200,400,1600},{480,0,480,1600,1000},{200,480,0,400,-1},{1600,1600,1600,0,1280},{1600,1000,-1,1280,0}};
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950CharterShips.class.getResourceAsStream("/native950/charter-ships-950.properties")){
            if(in==null)throw new IllegalStateException("Missing charter pins");Properties pins=new Properties();pins.load(in);
            if(pins.size()!=15)throw new IllegalStateException("Incomplete charter pins");
            for(String key:pins.stringPropertyNames()){String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("npc")?18:bits[0].equals("item")?19:16,shift=index==18?7:8;
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(bytes==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);
            }
            for(int id=4650;id<=4656;id++){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(id);if(n.transformTo!=null||n.size!=1||!"Charter".equals(n.menuOptions[0])||!"Talk to".equals(n.menuOptions[2]))throw new IllegalStateException("Changed charter crew");}
            cabinFeverKey=-1;for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if("Cabin Fever".equals(q.name))cabinFeverKey=q.key;
            if(cabinFeverKey<0)throw new IllegalStateException("Missing Cabin Fever identity");
        }catch(Exception e){throw new IllegalStateException("Charter cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static int port(NPC n){if(n==null||!n.isNative950()||n.hasFinished()||n.getPlane()!=0)return -1;
        for(int i=0;i<PORTS.length;i++)if(PORTS[i].crew(n.getId())&&n.withinDistance(PORTS[i].anchor,10))return i;return -1;}
    static boolean handles(NPC n,int option){return port(n)>=0&&(option==1&&"Charter".equals(n.getNative950MenuOption(option))||option==3&&"Talk to".equals(n.getNative950MenuOption(option)));}
    static boolean ready(Player p,NPC n){return p!=null&&p.isNative950()&&Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&port(n)>=0&&World.containsNPC(n)&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    static boolean bedsheet(Player p){for(Item item:p.getInventory().items.getItems())if(sheet(item))return true;for(Item item:p.getEquipment().getItems().getItems())if(sheet(item))return true;return false;}
    private static boolean sheet(Item i){return i!=null&&(i.getId()==4284||i.getId()==4285);}
    static int baseFare(int from,int to){return from>=0&&from<5&&to>=0&&to<5?FARES[from][to]:-1;}
    static int reducedFare(int base,boolean ring,boolean quest){return base<=0?base:base/(ring?2:1)/(quest?2:1);}
    static int fare(Player p,int from,int to){return reducedFare(baseFare(from,to),p.getEquipment().getRingId()==6465,Native950QuestRegistry.status(p,cabinFeverKey)==2);}
    static boolean landing(Port p){World.getRegion(p.anchor.getRegionId(),true);WorldObject live=World.getObjectWithSlot(p.landmark,2);
        return live!=null&&live.getId()==p.landmark.getId()&&live.getType()==p.landmark.getType()&&live.getRotation()==p.landmark.getRotation()&&World.isFloorFree(0,p.arrival.getX(),p.arrival.getY(),1);}
    /**
     * DIALOGUE-UI: the charter map, interface 95 (wiki "Trade charter map.png": "The map of destinations"), in place of the
     * chatbox port list. A port button opens the fare confirmation, which stays a dialogue as in retail ("There is a
     * confirmation prompt when sailing with charter ships", wiki Charter ship); its "Back" returns to the map. Buttons in
     * {@link #PORTS} order; the departure pier and every port without a fare from it are hidden, and so are the ports this
     * port of the game does not serve yet (Port Tyras, Port Phasmatys, Shipyard, Mos Le'Harmless, Crandor, Oo'glog, Menaphos).
     */
    static final Native950TravelMapUi.Spec MAP=new Native950TravelMapUi.Spec(95,512,334,35,new int[]{28,25,27,29,30},"/native950/charter-map-ui-950.properties");
    static final int[] UNSERVED={23,24,26,31,32,33,34};
    static void interact(Player p,NPC n,int option){if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();
        if(bedsheet(p)){p.sendMessage("You cannot charter a ship while carrying or wearing a bedsheet.");return;}
        if(openMap(p,n))return;
        p.getDialogueManager().startDialogue(new Passage(n,port(n)));
    }
    static boolean openMap(Player p,NPC n){final int from=port(n);final WorldTile start=new WorldTile(p);final Object controller=p.getControlerManager().getControler();
        return Native950TravelMapUi.open(p,MAP,()->ready(p,n)&&port(n)==from&&p.matches(start)&&controller==p.getControlerManager().getControler()&&!bedsheet(p),
            q->{for(int c:UNSERVED)Native950TravelMapUi.hide(q,MAP.face,c,true);for(int i=0;i<PORTS.length;i++)Native950TravelMapUi.hide(q,MAP.face,MAP.buttons[i],baseFare(from,i)<=0);},
            to->{if(baseFare(from,to)<=0)return;p.getDialogueManager().startDialogue(new Passage(n,from,to));});
    }
    static final class Passage extends Dialogue {
        final NPC npc;final int from;WorldTile start;Object controller;int selected=-1,quoted;final List<Integer> choices=new ArrayList<>();
        /** DIALOGUE-UI: opened by a map button - the confirmation only; "Back" reopens the map. */
        final boolean fromMap;
        Passage(NPC n,int from){npc=n;this.from=from;fromMap=false;}
        Passage(NPC n,int from,int to){npc=n;this.from=from;selected=to;fromMap=true;}
        @Override public void start(){start=new WorldTile(player);controller=player.getControlerManager().getControler();if(fromMap)confirmation();else menu();}
        boolean current(){return ready(player,npc)&&port(npc)==from&&player.matches(start)&&controller==player.getControlerManager().getControler()&&!bedsheet(player);}
        void menu(){selected=-1;choices.clear();List<String> labels=new ArrayList<>();for(int i=0;i<PORTS.length;i++)if(baseFare(from,i)>0){choices.add(i);labels.add(PORTS[i].name+" ("+fare(player,from,i)+" coins)");}labels.add("Close");sendOptionsDialogue("Charter a ship",labels.toArray(new String[0]));}
        void confirmation(){quoted=fare(player,from,selected);sendOptionsDialogue("Sail to "+PORTS[selected].name+"?","Pay "+quoted+" coins","Back");}
        @Override public void run(int face,int component){if(!current()){end();return;}if(face!=1188||component<8||component>28||(component-8)%5!=0)return;
            int choice=(component-8)/5;if(selected<0){if(choice==choices.size()){end();return;}if(choice>=choices.size())return;selected=choices.get(choice);confirmation();return;}
            if(choice==1){if(fromMap){end();openMap(player,npc);}else menu();return;}if(choice!=0)return;
            if(fare(player,from,selected)!=quoted){player.sendMessage("Your charter discount changed. Please confirm the new fare.");confirmation();return;}
            if(!landing(PORTS[selected])){player.sendMessage("The landing is unavailable.");end();return;}
            if(!pay()){player.sendMessage("The fare could not be paid. You need "+quoted+" coins in your money pouch or backpack.");end();return;}
            end();if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.useStairs(-1,new WorldTile(PORTS[selected].arrival),0,1);player.sendMessage("You sail to "+PORTS[selected].name+".");
        }
        boolean pay(){return Native950TravelPayment.pay(player,quoted,()->current()&&fare(player,from,selected)==quoted&&landing(PORTS[selected]));}
        @Override public void finish(){}
    }
    /** One stationary current crew member per pier when the legacy population omitted that pier. */
    /** True when this exact (id, tile) is a charter crew member {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        for(Port p:PORTS)if(p.crew[0]==npcId&&p.anchor.getX()==x&&p.anchor.getY()==y)return true;
        return false;
    }
    static int populateRegion(int region){int count=0;for(int i=0;i<PORTS.length;i++){Port p=PORTS[i];if(p.anchor.getRegionId()!=region)continue;verifyCacheBindings();boolean present=false;
        // NPCSPAWNS2 khazard-witchaven: at Port Khazard the RS3 wiki pins BOTH crew members (4652 at the anchor,
        // 4654 from world-5-6 two tiles east), so there the pier counts as staffed only when crew[0] itself stands.
        // NPCSPAWNS3 fixes: generalised to every pier. The wiki pins two crew members at every charter pier
        // (Brimhaven 4651 at the anchor + 4656 at 2759,3239; Catherby 4653 + 4656; Musa Point 4653 + 4655;
        // Port Sarim Trader Stan 4650 + 4656 + 4653), each anchor being crew[0]'s wiki tile, so another crew
        // member standing on the pier no longer suppresses crew[0] (Brimhaven lost its 4651 this way).
        for(NPC n:World.getNPCs())if(port(n)==i&&n.getId()==p.crew[0]){present=true;break;}if(present)continue;
        if(!landing(p)||!World.isFloorFree(0,p.anchor.getX(),p.anchor.getY(),1))throw new IllegalStateException("Charter pier changed: "+p.name);
        NPC n=NPC.createNative950Diagnostic(p.crew[0],p.anchor);if(Native950AuthoredSources.placeAuthored(n,null,0,"charterShips"))count++;
    }return count;}
}