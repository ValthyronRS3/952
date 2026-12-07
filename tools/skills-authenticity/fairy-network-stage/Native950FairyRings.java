package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Pinned world fairy-ring sources using native784 wheels, shared history and validated return nodes.
 * r6/worldnav: DIS, DLS (plane 3), DJS (plane 1) and AIS (plane 2) added at their wiki Teleport-map pins, and an
 * invalid code lands a few squares from the Zanaris ring as the RS3 wiki Fairy ring page states.
 * CACHE 2721: the 21 Sep 2026 patch (https://runescape.wiki/w/Fairy_ring, update history) made the ring options
 * "Configure, Zanaris, Last-destination" (the Zanaris master ring AIP has only "Configure, Last-destination"):
 * op1 Configure opens the code selection directly at any ring, op2 Zanaris teleports straight to the master ring,
 * op3 Last-destination returns to the most recently dialled destination (kept in the saved settings map). */
public final class Native950FairyRings {
    private static Object verifiedStore;
    private static final Object BUSY=new Object();
    private Native950FairyRings(){}
    static final class Node {
        final String code;final WorldObject pin;final WorldTile arrival;final boolean zanaris;
        Node(String[] f){code=f[0];pin=new WorldObject(Integer.parseInt(f[1]),Integer.parseInt(f[5]),Integer.parseInt(f[6]),Integer.parseInt(f[2]),Integer.parseInt(f[3]),Integer.parseInt(f[4]));arrival=new WorldTile(Integer.parseInt(f[7]),Integer.parseInt(f[8]),pin.getPlane());zanaris=f[9].equals("1");}
        WorldObject object(){World.getRegion(pin.getRegionId(),true);return World.getRegion(pin.getRegionId()).getObjectWithType(pin.getPlane(),pin.getXInRegion(),pin.getYInRegion(),pin.getType());}
        boolean matches(WorldObject o){return o!=null&&o.getId()==pin.getId()&&o.getType()==pin.getType()&&o.getRotation()==pin.getRotation()&&o.matches(pin)&&o.getOwner()==null;}
    }
    static final Map<String,Node> NODES=load();
    static final Node HUB=NODES.get("AIP");
    /** RS3 wiki Fairy ring: an invalid code teleports the player "a few spaces away from the main fairy ring in Zanaris".
     * Three squares south of the AIP ring (2412,4434); a free floor tile with free neighbours in the 950 map. */
    static final WorldTile INVALID_LANDING=new WorldTile(2412,4431,0);
    private static Map<String,Node> load(){
        Map<String,Node> rows=new LinkedHashMap<>();
        try(InputStream in=Native950FairyRings.class.getResourceAsStream("/native950/fairy-rings-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing fairy-ring catalogue");
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\\t");if(f.length!=10)throw new IllegalStateException("Invalid fairy-ring row");Node n=new Node(f);if(rows.put(n.code,n)!=null)throw new IllegalStateException("Duplicate ring code");}}
        }catch(Exception e){throw new IllegalStateException("Cannot load fairy-ring catalogue",e);}
        if(rows.size()<42||!rows.containsKey("AIP"))throw new IllegalStateException("Incomplete fairy-ring network");return Collections.unmodifiableMap(rows);
    }
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected read-only cache required");
        try(InputStream in=Native950FairyRings.class.getResourceAsStream("/native950/fairy-rings-950.properties")){
            if(in==null)throw new IllegalStateException("Missing fairy-ring pins");Properties pins=new Properties();pins.load(in);for(Node n:NODES.values()){int id=n.pin.getId(),archive=com.rs.utils.Utils.getMapArchiveId(n.pin.getX()>>6,n.pin.getY()>>6);if(!pins.containsKey("16."+(id>>>8)+"."+(id&255))||!pins.containsKey("5."+archive+".0")||!pins.containsKey("5."+archive+".3"))throw new IllegalStateException("Unpinned fairy ring "+n.code);}
            for(String key:pins.stringPropertyNames()){String[] b=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(b[0])].getFile(Integer.parseInt(b[1]),Integer.parseInt(b[2]));if(raw==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",v&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed "+key);}
            for(Node n:NODES.values()){ObjectDefinitions d=n.pin.getDefinitions();if(!"Fairy ring".equals(d.name)||d.transforms!=null||d.sizeX!=1||d.sizeY!=1||!"Configure".equals(d.options[0])||n.zanaris!="Zanaris".equals(d.options[1])||!"Last-destination".equals(d.options[2])||(n==HUB)==n.zanaris)throw new IllegalStateException("Changed ring definition "+n.code);}
        }catch(Exception e){throw new IllegalStateException("Fairy-ring cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    static Node node(WorldObject o){if(o==null)return null;for(Node n:NODES.values())if(n.matches(o))return n;return null;}
    private static boolean option(Node n,int option){return n!=null&&(option==1||option==2&&n.zanaris||option==3);}
    /** Saved-settings value of a code: letter indices a*16+b*4+c (0..63), -1 for none. */
    static int encode(String code){if(code==null||code.length()!=3)return -1;int a=code.charAt(0)-'A',b=code.charAt(1)-'I',c=code.charAt(2)-'P';return a<0||a>3||b<0||b>3||c<0||c>3?-1:a*16+b*4+c;}
    static String decode(int value){return value<0||value>63?null:""+(char)('A'+value/16)+(char)('I'+value/4%4)+(char)('P'+value%4);}
    public static boolean accepts(Player p,WorldObject o,int option){return p!=null&&p.isNative950()&&option(node(o),option);}
    public static WorldTile approach(WorldObject o,int option){Node n=node(o);return option(n,option)?new WorldTile(n.arrival):null;}
    static boolean ready(Player p,WorldObject o){Node n=node(o);return n!=null&&Native950Production.Recipe.ready(p)&&!p.isStunned()&&p.getNextWalkDirection()==-1
            &&p.getActionManager().getAction()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&n.object()==o&&p.matches(n.arrival)
            &&World.isFloorFree(p.getPlane(),p.getX(),p.getY(),1)
            &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new ObjectStrategy(o),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void use(Player p,WorldObject o,int option){
        if(!accepts(p,o,option)||!ready(p,o)||p.getDialogueManager().hasDialogue())return;
        Native950FairyRingUi.object(p,o,null,-1,option==1?"Configure":option==2?"Zanaris":"Last-destination");
    }
    static boolean landing(Node n,WorldObject object){return n!=null&&n.matches(object)&&n.object()==object&&World.isFloorFree(n.arrival.getPlane(),n.arrival.getX(),n.arrival.getY(),1)
            &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,n.arrival.getX(),n.arrival.getY(),n.arrival.getPlane(),1,new ObjectStrategy(object),false)==0&&!RouteFinder.lastIsAlternative();}
}
