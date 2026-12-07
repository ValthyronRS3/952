package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Farming item-use recipes: compost potion doses and the original scarecrow construction chain. */
public final class Native950FarmingSupplies {
    static final int SACK=5418,HAY=6057,SPEARED=6058,SCARECROW=6059,SPEAR=1237,MELON=5982;
    private static final int[] HAY_OBJECTS={300,304,8713,8715,36892,36893};
    private static final int[] ITEMS={6470,6472,6474,6476,SACK,HAY,SPEARED,SCARECROW,SPEAR,MELON,229,6032,6034};
    private static final String[] NAMES={"Compost potion (4)","Compost potion (3)","Compost potion (2)","Compost potion (1)",
            "Empty sack","Hay sack","Hay sack","Scarecrow","Bronze spear","Watermelon","Vial","Compost","Supercompost"};
    private static final Properties PINS=new Properties();
    private static Object verified;
    static{try(InputStream in=Native950FarmingSupplies.class.getResourceAsStream("/native950/farming-supplies-950.properties")){
        if(in==null)throw new IllegalStateException("Missing Farming supplies cache pins");PINS.load(in);
    }catch(Exception e){throw new ExceptionInInitializerError(e);}}
    private Native950FarmingSupplies(){ }
    public static synchronized void verifyCacheBindings(){
        if(verified==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Read-only native cache required");
        try{
            for(String key:PINS.stringPropertyNames()){
                String[] parts=key.split("\\.");int id=Integer.parseInt(parts[1]),index="item".equals(parts[0])?19:16;
                byte[] data=Cache.STORE.getIndexes()[index].getFile(id>>>8,id&255);if(data==null)throw new IllegalStateException("Missing "+key);
                StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))hex.append(String.format("%02x",b&255));
                if(!hex.toString().equals(PINS.getProperty(key)))throw new IllegalStateException("Changed "+key);
            }
            for(int i=0;i<ITEMS.length;i++)if(!PINS.containsKey("item."+ITEMS[i])||!NAMES[i].equals(ItemDefinitions.getItemDefinitions(ITEMS[i]).name))
                throw new IllegalStateException("Changed Farming item "+ITEMS[i]);
            for(int id:HAY_OBJECTS){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
                if(!PINS.containsKey("object."+id)||d.transforms!=null||!(id==300?"Haystack":"Hay bale").equals(d.name))throw new IllegalStateException("Changed hay "+id);}
        }catch(Exception e){throw new IllegalStateException("Farming supplies cache verification failed",e);}verified=Cache.STORE;
    }
    static boolean potion(int id){return id==6470||id==6472||id==6474||id==6476;}
    static int nextDose(int id){if(!potion(id))throw new IllegalArgumentException("Not a compost potion");return id==6476?229:id+2;}
    private static boolean pair(int a,int b){return potion(a)&&b==6032||a==HAY&&b==SPEAR||a==SPEARED&&b==MELON;}
    public static boolean handlesPair(int a,int b){return pair(a,b)||pair(b,a)||Native950FarmingSkills15.handlesPair(a,b);} // SKILLS15: seed on a filled plant pot, watering can on a seedling
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&Native950Production.Recipe.ready(p)&&p.getNextWorldTile()==null
            &&!p.hasWalkSteps()&&!Native950Thieving.underCombat(p)&&Native950Skilling.containers(p)!=null&&Native950Skilling.containers(p).ownsInventory(p);}
    private static boolean level(Player p){if(p.getSkills().getLevel(Skills.FARMING)>=23)return true;p.sendMessage("You need a Farming level of 23 to make a scarecrow.");return false;}
    public static boolean combine(Player p,int sourceSlot,int source,int targetSlot,int target){
        if(Native950FarmingSkills15.handlesPair(source,target))return Native950FarmingSkills15.combine(p,sourceSlot,source,targetSlot,target); /* SKILLS15 */ if(!ready(p)||sourceSlot<0||sourceSlot>=28||targetSlot<0||targetSlot>=28||sourceSlot==targetSlot||!handlesPair(source,target))return false;
        if(!pair(source,target)){int swap=sourceSlot;sourceSlot=targetSlot;targetSlot=swap;swap=source;source=target;target=swap;}
        verifyCacheBindings();boolean conversion=potion(source);if(!conversion&&!level(p))return false;
        final Object owner=p.getControlerManager().getControler();final io.netty.channel.Channel channel=p.getRealChannel();
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p)&&owner==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&(conversion||p.getSkills().getLevel(Skills.FARMING)>=23));
        if(tx.before[sourceSlot]==null||tx.ids[sourceSlot]!=source||tx.before[targetSlot]==null||tx.ids[targetSlot]!=target
                ||!tx.remove(sourceSlot,1)||!tx.remove(targetSlot,1))return false;
        if(conversion){if(!tx.add(nextDose(source),1)||!tx.add(6034,1))return false;}
        else if(!tx.add(source==HAY?SPEARED:SCARECROW,1))return false;
        if(!tx.commit(null,false))return false;
        if(source==SPEARED){Native950Farming.award(p,-1,25,Native950Farming.XP_OTHER,23);p.sendMessage("You finish making a scarecrow.");}
        else p.sendMessage(conversion?"A dose of compost potion turns the compost into supercompost.":"You push the bronze spear through the sack of hay.");
        return true;
    }
    public static boolean acceptsHay(WorldObject o,int id){
        if(id!=SACK||o==null||!Native950Scenery.isHarvestableShape(o))return false;
        for(int hay:HAY_OBJECTS)if(o.getId()==hay)return true;return false;
    }
    public static boolean fillSack(Player p,WorldObject o,int slot,int id){
        if(!ready(p)||!acceptsHay(o,id)||!Native950Mining.current(o)||!Native950Mining.inReach(p,o)||slot<0||slot>=28)return false;
        verifyCacheBindings();if(!level(p))return false;
        final Object owner=p.getControlerManager().getControler();final io.netty.channel.Channel channel=p.getRealChannel();
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p)&&owner==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&p.getSkills().getLevel(Skills.FARMING)>=23&&Native950Mining.current(o)&&Native950Mining.inReach(p,o));
        if(tx.before[slot]==null||tx.ids[slot]!=id||!tx.remove(slot,1)||!tx.add(HAY,1)||!tx.commit(null,false))return false;
        p.sendMessage("You fill the sack with hay.");return true;
    }
}
