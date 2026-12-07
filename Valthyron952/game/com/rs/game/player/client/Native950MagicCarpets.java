package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Current all-to-all travel between the five unrestricted desert carpet stops. */
public final class Native950MagicCarpets {
    private static Object verifiedStore;
    private Native950MagicCarpets(){}
    static final class Stop {
        final String name;final int npc;final WorldTile anchor,arrival;final WorldObject rug;
        Stop(String name,int npc,int x,int y,int ax,int ay,int id,int rx,int ry,int rotation){this.name=name;this.npc=npc;anchor=new WorldTile(x,y,0);arrival=new WorldTile(ax,ay,0);rug=new WorldObject(id,10,rotation,rx,ry,0);}
    }
    static final Stop[] STOPS={
        new Stop("Shantay Pass",2291,3311,3109,3310,3109,7391,3310,3110,0),
        new Stop("Bedabin Camp",2292,3182,3043,3181,3043,7391,3181,3042,2),
        new Stop("South Pollnivneach",2293,3349,2942,3348,2942,7391,3349,2943,3),
        new Stop("North Pollnivneach",2294,3350,3001,3350,3002,7391,3351,3000,3),
        new Stop("Nardah",3020,3401,2918,3401,2917,7392,3400,2919,1)
    };
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950MagicCarpets.class.getResourceAsStream("/native950/magic-carpets-950.properties")){
            if(in==null)throw new IllegalStateException("Missing carpet pins");Properties pins=new Properties();pins.load(in);if(pins.size()!=9)throw new IllegalStateException("Incomplete carpet pins");
            for(String key:pins.stringPropertyNames()){String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("npc")?18:bits[0].equals("item")?19:16,shift=index==18?7:8;
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(bytes==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);}
            for(Stop stop:STOPS){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(stop.npc);if(n.transformTo!=null||n.size!=1||!"Talk to".equals(n.menuOptions[0])||!"Travel".equals(n.menuOptions[2]))throw new IllegalStateException("Changed carpet merchant");}
        }catch(Exception e){throw new IllegalStateException("Carpet cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static int stop(NPC n){if(n==null||!n.isNative950()||n.hasFinished()||n.getPlane()!=0)return -1;for(int i=0;i<STOPS.length;i++)if(STOPS[i].npc==n.getId()&&n.withinDistance(STOPS[i].anchor,4))return i;return -1;}
    static boolean handles(NPC n,int option){return stop(n)>=0&&(option==1&&"Talk to".equals(n.getNative950MenuOption(option))||option==3&&"Travel".equals(n.getNative950MenuOption(option)));}
    static boolean ready(Player p,NPC n){return p!=null&&p.isNative950()&&Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&stop(n)>=0&&World.containsNPC(n)&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    // Ali the Trader has no native achievement-completion owner yet; do not synthesize its discount.
    static int fare(Player p){return p.getEquipment().getRingId()==6465?500:1000;}
    static boolean landing(Stop s){World.getRegion(s.anchor.getRegionId(),true);WorldObject live=World.getObjectWithSlot(s.rug,2);return live!=null&&live.getId()==s.rug.getId()&&live.getType()==s.rug.getType()&&live.getRotation()==s.rug.getRotation()&&World.isFloorFree(0,s.arrival.getX(),s.arrival.getY(),1);}
    /**
     * DIALOGUE-UI: the Magic Carpet Network window, interface 1928 (wiki "Magic carpet interface.png"; Patch Notes 8 January
     * 2018: "The magic carpet travel network is now accessed through an interface"). Buttons per STOPS row; the fare box
     * 1928:4 shows this player's fare. The stops this port does not serve (Uzer, Monkey Colony, Menaphos, Sophanem: quest
     * content with no native merchant) are hidden. A click flies at once at the fare the window shows.
     */
    static final Native950TravelMapUi.Spec NETWORK=new Native950TravelMapUi.Spec(1928,377,332,22,new int[]{28,44,68,60,76},"/native950/magic-carpet-ui-950.properties");
    static final int FARE_TEXT=4;
    static final int[] UNSERVED={17,18,19,20};
    static void interact(Player p,NPC n,int option){if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();
        if(openNetwork(p,n))return;
        p.getDialogueManager().startDialogue(new Passage(n,stop(n)));}
    static boolean openNetwork(Player p,NPC n){final int from=stop(n);final WorldTile start=new WorldTile(p);final Object controller=p.getControlerManager().getControler();final int[] shown={-1};
        return Native950TravelMapUi.open(p,NETWORK,()->ready(p,n)&&stop(n)==from&&p.matches(start)&&controller==p.getControlerManager().getControler(),
            q->{for(int c:UNSERVED)Native950TravelMapUi.hide(q,NETWORK.face,c,true);shown[0]=fare(q);Native950TravelMapUi.text(q,NETWORK.face,FARE_TEXT,String.format("%,d",shown[0]));},
            q->{int fare=fare(q);if(fare!=shown[0]){shown[0]=fare;Native950TravelMapUi.text(q,NETWORK.face,FARE_TEXT,String.format("%,d",fare));}},
            to->fly(p,n,from,to));}
    /** The window's choice: pay the current fare and fly, with the Passage's own landing and payment guards. */
    static boolean fly(Player p,NPC n,int from,int to){
        if(to==from){p.sendMessage("You are already at "+STOPS[to].name+".");return false;}
        if(!ready(p,n)||stop(n)!=from)return false;final int quoted=fare(p);
        if(!landing(STOPS[to])){p.sendMessage("The landing is unavailable.");return false;}
        if(!Native950TravelPayment.pay(p,quoted,()->ready(p,n)&&stop(n)==from&&fare(p)==quoted&&landing(STOPS[to]))){p.sendMessage("The fare could not be paid. You need "+quoted+" coins in your money pouch or backpack.");return false;}
        WorldTile origin=new WorldTile(p),destination=new WorldTile(STOPS[to].arrival);Object arrivalChannel=p.getRealChannel(),arrivalController=p.getControlerManager().getControler();
        if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.useStairs(-1,destination,0,1);Native950AchievementCarpet.departed(p,origin,destination,arrivalChannel,arrivalController);p.sendMessage("You fly to "+STOPS[to].name+".");return true;
    }
    static final class Passage extends Dialogue {
        final NPC npc;final int from;WorldTile start;Object controller;int selected=-1,quoted;final List<Integer> choices=new ArrayList<>();
        Passage(NPC npc,int from){this.npc=npc;this.from=from;}
        @Override public void start(){start=new WorldTile(player);controller=player.getControlerManager().getControler();menu();}
        boolean current(){return ready(player,npc)&&stop(npc)==from&&player.matches(start)&&controller==player.getControlerManager().getControler();}
        void menu(){selected=-1;choices.clear();List<String> labels=new ArrayList<>();for(int i=0;i<STOPS.length;i++)if(i!=from){choices.add(i);labels.add(STOPS[i].name+" ("+fare(player)+" coins)");}labels.add("Close");sendOptionsDialogue("Magic carpet travel",labels.toArray(new String[0]));}
        void confirmation(){quoted=fare(player);sendOptionsDialogue("Fly to "+STOPS[selected].name+"?","Pay "+quoted+" coins","Back");}
        @Override public void run(int face,int component){if(!current()){end();return;}if(face!=1188||component<8||component>28||(component-8)%5!=0)return;int choice=(component-8)/5;
            if(selected<0){if(choice==choices.size()){end();return;}if(choice>=choices.size())return;selected=choices.get(choice);confirmation();return;}
            if(choice==1){menu();return;}if(choice!=0)return;if(fare(player)!=quoted){player.sendMessage("Your carpet discount changed. Please confirm the new fare.");confirmation();return;}
            if(!landing(STOPS[selected])){player.sendMessage("The landing is unavailable.");end();return;}
            if(!Native950TravelPayment.pay(player,quoted,()->current()&&fare(player)==quoted&&landing(STOPS[selected]))){player.sendMessage("The fare could not be paid. You need "+quoted+" coins in your money pouch or backpack.");end();return;}
            WorldTile origin=new WorldTile(player),destination=new WorldTile(STOPS[selected].arrival);Object arrivalChannel=player.getRealChannel(),arrivalController=player.getControlerManager().getControler();end();if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.useStairs(-1,destination,0,1);Native950AchievementCarpet.departed(player,origin,destination,arrivalChannel,arrivalController);player.sendMessage("You fly to "+STOPS[selected].name+".");
        }
        @Override public void finish(){}
    }
    /** True when this exact (id, tile) is a carpet merchant {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        for(Stop s:STOPS)if(s.npc==npcId&&s.anchor.getX()==x&&s.anchor.getY()==y)return true;
        return false;
    }
    static int populateRegion(int region){int count=0;for(int i=0;i<STOPS.length;i++){Stop s=STOPS[i];if(s.anchor.getRegionId()!=region)continue;verifyCacheBindings();boolean present=false;
        for(NPC n:World.getNPCs())if(stop(n)==i){present=true;break;}if(present)continue;
        if(!landing(s)||!World.isFloorFree(0,s.anchor.getX(),s.anchor.getY(),1))throw new IllegalStateException("Carpet landing changed: "+s.name);
        NPC n=NPC.createNative950Diagnostic(s.npc,s.anchor);if(Native950AuthoredSources.placeAuthored(n,null,0,"magicCarpets"))count++;
    }return count;}
}