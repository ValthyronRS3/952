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
import java.util.Properties;

/** Current Tobias/customs ferry; retired sailors and the Brimhaven officer are not guessed. */
public final class Native950KaramjaFerry {
    private static Object verifiedStore;
    private Native950KaramjaFerry(){}
    static final class Port {
        final String name,option;final int npc;final WorldTile anchor,arrival;final WorldObject landmark;
        Port(String name,String option,int npc,int x,int y,int ax,int ay,int id,int ox,int oy,int type,int rotation){this.name=name;this.option=option;this.npc=npc;anchor=new WorldTile(x,y,0);arrival=new WorldTile(ax,ay,0);landmark=new WorldObject(id,type,rotation,ox,oy,0);}
    }
    static final Port[] PORTS={
        new Port("Port Sarim","Travel (Karamja)",376,3028,3216,3027,3216,103682,3029,3215,11,2),
        new Port("Musa Point","Travel (Port Sarim)",380,2953,3147,2952,3147,11603,2953,3148,10,3)
    };
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950KaramjaFerry.class.getResourceAsStream("/native950/karamja-ferry-950.properties")){
            if(in==null)throw new IllegalStateException("Missing ferry pins");Properties pins=new Properties();pins.load(in);if(pins.size()!=7)throw new IllegalStateException("Incomplete ferry pins");
            for(String key:pins.stringPropertyNames()){String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("npc")?18:bits[0].equals("item")?19:16,shift=index==18?7:8;
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(bytes==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);}
            for(Port p:PORTS){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(p.npc);if(n.transformTo!=null||n.size!=1||!p.option.equals(n.menuOptions[0])||!"Talk to".equals(n.menuOptions[2]))throw new IllegalStateException("Changed ferry NPC");}
        }catch(Exception e){throw new IllegalStateException("Ferry cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static int port(NPC n){if(n==null||!n.isNative950()||n.hasFinished()||n.getPlane()!=0)return -1;for(int i=0;i<PORTS.length;i++)if(PORTS[i].npc==n.getId()&&n.withinDistance(PORTS[i].anchor,4))return i;return -1;}
    static boolean handles(NPC n,int option){int port=port(n);return port>=0&&(option==1&&PORTS[port].option.equals(n.getNative950MenuOption(option))||option==3&&"Talk to".equals(n.getNative950MenuOption(option)));}
    static boolean ready(Player p,NPC n){return p!=null&&p.isNative950()&&Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&port(n)>=0&&World.containsNPC(n)&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    // Easy Karamja achievements have no native completion owner yet. Gloves alone are not completion.
    static int fare(Player p){return p.getEquipment().getRingId()==6465?0:30;}
    static int rum(Player p){return p.getInventory().items.getNumberOf(431);}
    static boolean removeRum(Native950Leprechaun.Tx tx){for(int slot=0;slot<28;slot++){Item i=tx.next[slot];if(i!=null&&i.getId()==431&&!tx.remove(slot,i.getAmount()))return false;}return true;}
    static boolean landing(Port p){World.getRegion(p.anchor.getRegionId(),true);WorldObject live=World.getObjectWithSlot(p.landmark,2);return live!=null&&live.getId()==p.landmark.getId()&&live.getType()==p.landmark.getType()&&live.getRotation()==p.landmark.getRotation()&&World.isFloorFree(0,p.arrival.getX(),p.arrival.getY(),1);}
    static void interact(Player p,NPC n,int option){if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();p.getDialogueManager().startDialogue(new Passage(n,port(n)));}
    static final class Passage extends Dialogue {
        final NPC npc;final int from;WorldTile start;Object controller;int quoted,rumCount;
        Passage(NPC npc,int from){this.npc=npc;this.from=from;}
        @Override public void start(){start=new WorldTile(player);controller=player.getControlerManager().getControler();confirmation();}
        boolean current(){return ready(player,npc)&&port(npc)==from&&player.matches(start)&&controller==player.getControlerManager().getControler();}
        int departingRum(){return from==1?rum(player):0;}
        void confirmation(){quoted=fare(player);rumCount=departingRum();String action=(quoted==0?"Sail free":"Pay "+quoted+" coins")+(rumCount>0?"; surrender "+rumCount+" rum":"");sendOptionsDialogue("Sail to "+PORTS[1-from].name+"?",action,"Cancel");}
        @Override public void run(int face,int component){if(!current()){end();return;}if(face!=1188)return;if(component==13){end();return;}if(component!=8)return;
            if(fare(player)!=quoted||departingRum()!=rumCount){player.sendMessage("Your fare or customs items changed. Please confirm the new terms.");confirmation();return;}
            if(!landing(PORTS[1-from])){player.sendMessage("The landing is unavailable.");end();return;}
            if(!Native950TravelPayment.pay(player,quoted,()->current()&&fare(player)==quoted&&departingRum()==rumCount&&landing(PORTS[1-from]),tx->from!=1||removeRum(tx))){player.sendMessage("The passage could not be completed. You need "+quoted+" coins and must satisfy customs.");end();return;}
            WorldTile origin=new WorldTile(player),destination=new WorldTile(PORTS[1-from].arrival);Object arrivalChannel=player.getRealChannel(),arrivalController=player.getControlerManager().getControler();
            end();if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.useStairs(-1,destination,0,1);
            Native950AchievementKaramjaFerry.departed(player,npc,from,origin,destination,arrivalChannel,arrivalController);
            if(rumCount>0)player.sendMessage(quoted==0?"In your excitement, the rum falls from your backpack and breaks.":"The customs officer confiscates your Karamjan rum.");player.sendMessage("You sail to "+PORTS[1-from].name+".");
        }
        @Override public void finish(){}
    }
    /** True when this exact (id, tile) is a ferry pier NPC {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        for(Port p:PORTS)if(p.npc==npcId&&p.anchor.getX()==x&&p.anchor.getY()==y)return true;
        return false;
    }
    static int populateRegion(int region){int count=0;for(int i=0;i<2;i++){Port p=PORTS[i];if(p.anchor.getRegionId()!=region)continue;verifyCacheBindings();boolean present=false;for(NPC n:World.getNPCs())if(port(n)==i){present=true;break;}if(present)continue;
        if(!landing(p)||!World.isFloorFree(0,p.anchor.getX(),p.anchor.getY(),1))throw new IllegalStateException("Ferry pier changed: "+p.name);NPC n=NPC.createNative950Diagnostic(p.npc,p.anchor);if(Native950AuthoredSources.placeAuthored(n,null,0,"karamjaFerry"))count++;
    }return count;}
}