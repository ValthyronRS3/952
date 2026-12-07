package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Catch and Release (2679): a selected raw fish is lost only after reaching a real fishing spot. */
final class Native950FishingRelease {
    private static final Object KEY=new Object();
    private static final Properties PINS=new Properties();
    private static Object verifiedStore;
    static {
        try(InputStream in=Native950FishingRelease.class.getResourceAsStream("/native950/fishing-release-950.properties")){
            if(in==null)throw new IllegalStateException("Missing fish release identities");PINS.load(in);
        }catch(Exception bad){throw new ExceptionInInitializerError(bad);}
    }
    private Native950FishingRelease(){}
    static synchronized void verify(){
        if(verifiedStore==Cache.STORE)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Fish release requires the selected cache");
        for(String key:PINS.stringPropertyNames()){
            int id=Integer.parseInt(key);byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);
            ItemDefinitions d=Native950CacheItems.definition(id);
            if(raw==null||!PINS.getProperty(key).equals(Native950ShopEconomy.sha256(raw))||d==null||d.noted||d.stackable!=0)
                throw new IllegalStateException("Changed raw fish identity "+id);
        }
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(2679);
        if(d==null||!"Catch and Release".equals(d.name)||d.points!=5||d.completion.size()!=1
                ||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT
                ||!Arrays.equals(d.completion.get(0).ids,new int[]{42421})||d.completion.get(0).target!=1)
            throw new IllegalStateException("Changed Catch and Release binding");
        verifiedStore=Cache.STORE;
    }
    static boolean rawFish(int id){return PINS.containsKey(Integer.toString(id));}
    static boolean spot(NPC n){
        if(n==null||!n.isNative950()||n.getId()==Native950DaemonheimResources.FISH_SPOT||n.getId()>=25215&&n.getId()<=25218)return false;
        for(int option=1;option<=5;option++)if(Native950Fishing.definition(n,option)!=null)return true;
        return false;
    }
    static boolean accepts(NPC n,int id){return rawFish(id)&&spot(n);}
    static boolean ordinary(Item item){return item!=null&&item.getAmount()==1&&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null;}
    static boolean near(Player p,NPC n){return !p.hasWalkSteps()&&p.getNextWalkDirection()==-1&&!p.hasTeleported()
        &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}

    /** Keep the exact clicked slot, actor, controller and session through walking and all callbacks. */
    static final class Claim {
        final Player player;final NPC npc;final int index,slot,id;final Item item;final WorldTile actorAt;
        final Object controller;final io.netty.channel.Channel channel;final Native950Containers containers;
        final BooleanSupplier visible;final long created=System.nanoTime();boolean retired;
        Claim(Player p,NPC n,int slot,int id,BooleanSupplier visible){
            player=p;npc=n;index=n.getIndex();this.slot=slot;this.id=id;item=p.getInventory().getItem(slot);
            actorAt=new WorldTile(n);controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            containers=Native950Skilling.containers(p);this.visible=visible;
        }
        void retire(){retired=true;if(player.getTemporaryAttributtes().get(KEY)==this)player.getTemporaryAttributtes().remove(KEY);}
        boolean current(){return !retired&&player.getTemporaryAttributtes().get(KEY)==this&&System.nanoTime()-created<=60000000000L
            &&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked
            &&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
            &&channel!=null&&channel.isActive()&&channel==player.getRealChannel()&&controller==player.getControlerManager().getControler()
            &&containers!=null&&containers==Native950Skilling.containers(player)&&containers.ownsInventory(player)
            &&World.getNPCs().get(index)==npc&&!npc.hasFinished()&&!npc.isDead()&&!npc.isCantInteract()&&actorAt.matches(npc)
            &&player.getPlane()==npc.getPlane()&&visible.getAsBoolean()&&accepts(npc,id)
            &&player.getInventory().getItem(slot)==item&&ordinary(item)&&item.getId()==id;}
        void complete(BooleanSupplier owner){
            if(!owner.getAsBoolean()||!current()||!near(player,npc))return;
            verify();
            Object action=player.getActionManager().getAction(),dialogue=player.getDialogueManager().getDialogue();
            WorldTile origin=new WorldTile(player);Native950FeatureState state=Native950FeatureState.stored(player);
            BooleanSupplier live=()->owner.getAsBoolean()&&current()&&near(player,npc)&&origin.matches(player)
                &&action==player.getActionManager().getAction()&&dialogue==player.getDialogueManager().getDialogue()
                &&state==Native950FeatureState.stored(player);
            // Preflight the journal before losing a fish; the usual event owner still performs the award.
            try{
                TreeMap<Integer,Integer> events=Native950AchievementEvents.decode(state.get(Native950AchievementEvents.TAG));
                events.put(2679<<16,1);state.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(events));
            }catch(IllegalArgumentException full){player.sendMessage("Your achievement progress could not be saved. Please try again later.");return;}
            if(!player.getControlerManager().processItemOnNPC(npc,item)||!live.getAsBoolean()
                    ||!containers.canExchangeSlot(slot,item,id,1,1,new Item[0])
                    ||!player.getControlerManager().canDeleteInventoryItem(id,1)||!live.getAsBoolean())return;
            if(!containers.exchangeSlot(slot,item,id,1,1,new Item[0]))return;
            retire();Native950AchievementEvents.mark(player,2679,0);
            String name=Native950CacheItems.definition(id).name.toLowerCase(Locale.ROOT);
            if(name.startsWith("raw "))name=name.substring(4);
            player.sendMessage("You release the "+name+" back into the water like the wonderful and kind person you are...");
            player.sendMessage("...and it floats away slowly and awkwardly.");
            player.sendMessage(id==395?"A turtle has made it to the water! Kind of.":"Did you actually think that would work?");
        }
    }
    static Claim claim(Player p,NPC n,int slot,int id,BooleanSupplier visible){
        if(p==null||!p.isNative950()||slot<0||slot>=28||!accepts(n,id))return null;
        Claim claim=new Claim(p,n,slot,id,visible);p.getTemporaryAttributtes().put(KEY,claim);
        if(claim.current())return claim;claim.retire();return null;
    }
}
