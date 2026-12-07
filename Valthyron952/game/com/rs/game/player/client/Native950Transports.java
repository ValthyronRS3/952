package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Cache-pinned ordinary travel. Retired Al Kharid9708 and unrelated Bryll quest forms are excluded. */
public final class Native950Transports {
    private static Object verifiedStore;
    private Native950Transports(){}
    static final class Port {
        final String name;final int npc;final WorldTile anchor,arrival;final int boat,bx,by;
        Port(String name,int npc,int x,int y,int ax,int ay,int boat,int bx,int by){this.name=name;this.npc=npc;anchor=new WorldTile(x,y,0);arrival=new WorldTile(ax,ay,0);this.boat=boat;this.bx=bx;this.by=by;}
    }
    static final Port TAVERLEY=new Port("Taverley",14889,2858,3406,2858,3407,67070,2855,3403);
    static final Port DAEMONHEIM=new Port("Daemonheim",9707,3513,3694,3511,3692,5999,3514,3690);
    private static final Port[] PORTS={TAVERLEY,DAEMONHEIM};
    /**
     * True when this exact (id, tile) is one of the transport NPCs {@link #populateRegion} authors:
     * a pier, a canoe instructor, a Karamja ferryman, a carpet merchant or a charter crew member.
     */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        for(Port port:PORTS)if(port.npc==npcId&&port.anchor.getX()==x&&port.anchor.getY()==y)return true;
        return Native950Canoes.isAuthoredRow(npcId,x,y,plane)
                ||Native950KaramjaFerry.isAuthoredRow(npcId,x,y,plane)
                ||Native950MagicCarpets.isAuthoredRow(npcId,x,y,plane)
                ||Native950CharterShips.isAuthoredRow(npcId,x,y,plane);
    }
    public static synchronized void verifyCacheBindings(){
        Native950CharterShips.verifyCacheBindings();
        Native950MagicCarpets.verifyCacheBindings();
        Native950KaramjaFerry.verifyCacheBindings();
        Native950Canoes.verifyCacheBindings();
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950Transports.class.getResourceAsStream("/native950/transports-950.properties")){
            if(in==null)throw new IllegalStateException("Missing transport pins");Properties pins=new Properties();pins.load(in);if(pins.size()!=4)throw new IllegalStateException("Incomplete boat pins");
            for(String key:pins.stringPropertyNames()){String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("npc")?18:16,shift=index==18?7:8;
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));if(bytes==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);}
            for(Port port:PORTS){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(port.npc);if(n.transformTo!=null||n.size!=1||!"Talk to".equals(n.menuOptions[0])||!"Sail".equals(n.menuOptions[2]))throw new IllegalStateException("Changed sailing NPC");}
        }catch(Exception e){throw new IllegalStateException("Transport cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    private static Port port(NPC npc){if(npc==null||!npc.isNative950()||npc.hasFinished())return null;for(Port port:PORTS)if(npc.getId()==port.npc&&npc.getPlane()==0&&npc.withinDistance(port.anchor,6))return port;return null;}
    public static boolean handles(NPC npc,int option){return Native950Canoes.handles(npc,option)||Native950KaramjaFerry.handles(npc,option)||Native950MagicCarpets.handles(npc,option)||Native950CharterShips.handles(npc,option)||port(npc)!=null&&(option==1&&"Talk to".equals(npc.getNative950MenuOption(option))||option==3&&"Sail".equals(npc.getNative950MenuOption(option)));}
    static boolean ready(Player p,NPC n){return p!=null&&p.isNative950()&&Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&port(n)!=null&&World.containsNPC(n)&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void interact(Player p,NPC n,int option){if(Native950Canoes.handles(n,option)){Native950Canoes.interact(p,n,option);return;}if(Native950KaramjaFerry.handles(n,option)){Native950KaramjaFerry.interact(p,n,option);return;}if(Native950MagicCarpets.handles(n,option)){Native950MagicCarpets.interact(p,n,option);return;}if(Native950CharterShips.handles(n,option)){Native950CharterShips.interact(p,n,option);return;}if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();p.getDialogueManager().startDialogue(new Passage(n,port(n)));}
    static final class Passage extends Dialogue {
        final NPC npc;final Port origin,target;WorldTile start;Object controller;
        Passage(NPC npc,Port origin){this.npc=npc;this.origin=origin;target=origin==TAVERLEY?DAEMONHEIM:TAVERLEY;}
        @Override public void start(){start=new WorldTile(player);controller=player.getControlerManager().getControler();sendOptionsDialogue("Free passage","Sail to "+target.name,"Cancel");}
        @Override public void run(int face,int component){if(!ready(player,npc)||port(npc)!=origin||!player.matches(start)||controller!=player.getControlerManager().getControler()){end();return;}
            if(face!=1188)return;if(component==13){end();return;}if(component!=8)return;
            World.getRegion(target.anchor.getRegionId(),true);WorldObject boat=World.getObjectWithSlot(new WorldTile(target.bx,target.by,0),2);
            if(boat==null||boat.getId()!=target.boat||boat.getType()!=10||boat.getRotation()!=0||!World.isFloorFree(0,target.arrival.getX(),target.arrival.getY(),1)){player.sendMessage("The landing is unavailable.");end();return;}
            end();if(!ready(player,npc)||!player.matches(start)||controller!=player.getControlerManager().getControler())return;
            if(player.getNative950Combat()!=null)player.getNative950Combat().stop(player);player.useStairs(-1,new WorldTile(target.arrival),0,1);player.sendMessage("You sail to "+target.name+".");}
        @Override public void finish(){}
    }
    /** Restore the current piers missing or misplaced in the legacy roster. Ship scenery is kept untouched. */
    public static int populateRegion(int region){int count=Native950Canoes.populateRegion(region)+Native950KaramjaFerry.populateRegion(region)+Native950MagicCarpets.populateRegion(region)+Native950CharterShips.populateRegion(region);for(Port port:PORTS){if(port.anchor.getRegionId()!=region)continue;verifyCacheBindings();
        boolean present=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==port.npc&&n.getPlane()==0&&n.withinDistance(port.anchor,6)){present=true;break;}if(present)continue;
        WorldObject boat=World.getObjectWithSlot(new WorldTile(port.bx,port.by,0),2);if(boat==null||boat.getId()!=port.boat||boat.getType()!=10||boat.getRotation()!=0||!World.isFloorFree(0,port.anchor.getX(),port.anchor.getY(),1)||!World.isFloorFree(0,port.arrival.getX(),port.arrival.getY(),1))throw new IllegalStateException("Transport pier changed: "+port.name);
        NPC npc=NPC.createNative950Diagnostic(port.npc,port.anchor);if(Native950AuthoredSources.placeAuthored(npc,null,0,"transports"))count++;}return count;}
}