package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** A feather actually used on this run's freed Seiryu, through the walked item-on-NPC owner. */
final class Native950SeiryuFeather {
    private static final Object KEY=new Object();
    private Native950SeiryuFeather(){}
    static Native950AminishiSeiryu owner(Player p,NPC n,int id){
        Native950BossModule module=Native950BossRegistry.module(Native950BTempleOfAminishi.KEY);
        if(!(module instanceof Native950BTempleOfAminishi))return null;
        Native950AminishiRun run=((Native950BTempleOfAminishi)module).of(p);
        return run!=null&&run.seiryu!=null&&run.seiryu.acceptsTreat(p,n,id)?run.seiryu:null;
    }
    static Claim claim(Player p,NPC n,int slot,int id,BooleanSupplier visible){
        Native950AminishiSeiryu owner=owner(p,n,id);if(owner==null||slot<0||slot>=28)return null;
        Claim c=new Claim(owner,p,n,slot,visible);p.getTemporaryAttributtes().put(KEY,c);
        if(c.current())return c;c.retire();return null;
    }
    static final class Claim {
        final Native950AminishiSeiryu owner;final Player player;final NPC npc;final int slot,index;final Item item;
        final WorldTile actorAt;final Object controller;final io.netty.channel.Channel channel;
        final Native950Containers containers;final BooleanSupplier visible;final long created=System.nanoTime();boolean retired;
        Claim(Native950AminishiSeiryu owner,Player p,NPC n,int slot,BooleanSupplier visible){
            this.owner=owner;player=p;npc=n;index=n.getIndex();this.slot=slot;item=p.getInventory().getItem(slot);
            actorAt=new WorldTile(n);controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            containers=Native950Skilling.containers(p);this.visible=visible;
        }
        void retire(){retired=true;if(player.getTemporaryAttributtes().get(KEY)==this)player.getTemporaryAttributtes().remove(KEY);}
        boolean current(){return !retired&&player.getTemporaryAttributtes().get(KEY)==this&&System.nanoTime()-created<=60000000000L
            &&player.isNative950()&&player.isActive()&&!player.isDead()&&!player.hasFinished()&&!player.isLocked()&&!player.closeInterfaceLocked
            &&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()&&player.getNextForceMovement()==null
            &&channel!=null&&channel.isActive()&&channel==player.getRealChannel()&&controller==player.getControlerManager().getControler()
            &&containers!=null&&containers==Native950Skilling.containers(player)&&containers.ownsInventory(player)
            &&World.getNPCs().get(index)==npc&&!npc.isDead()&&!npc.hasFinished()&&!npc.isCantInteract()&&actorAt.matches(npc)
            &&owner.acceptsTreat(player,npc,314)&&player.getPlane()==npc.getPlane()&&visible.getAsBoolean()
            &&player.getInventory().getItem(slot)==item&&item!=null&&item.getId()==314&&item.getAmount()>0
            &&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null
            &&Native950QuestRegistry.status(player,224)==2;}
        boolean near(){return !player.hasWalkSteps()&&player.getNextWalkDirection()==-1&&!player.hasTeleported()&&Native950NpcReach.canInteract(player,npc);}
        void complete(BooleanSupplier held){
            if(!held.getAsBoolean()||!current()||!near())return;
            Native950AchievementSeiryu.verify();
            com.rs.cache.loaders.ItemDefinitions feather=Native950CacheItems.definition(314);
            if(feather==null||feather.noted||!"Feather".equals(feather.name))throw new IllegalStateException("Changed feather identity");
            Object action=player.getActionManager().getAction(),dialogue=player.getDialogueManager().getDialogue();
            WorldTile from=new WorldTile(player);Native950FeatureState state=Native950FeatureState.stored(player);
            try{TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(state.get(Native950AchievementEvents.TAG));
                journal.put(1496<<16,1);state.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
            }catch(IllegalArgumentException full){player.sendMessage("Your achievement progress could not be saved. Please try again later.");return;}
            if(!player.getControlerManager().processItemOnNPC(npc,item)||!held.getAsBoolean()||!current()||!near()||!from.matches(player)
                ||action!=player.getActionManager().getAction()||dialogue!=player.getDialogueManager().getDialogue()||state!=Native950FeatureState.stored(player))return;
            // The Wiki transcript's successful interaction; the feather is not a consumable.
            Native950BossEliteDungeonsLines.speak(Native950BTempleOfAminishi.KEY,"seiryu","feather",owner.f,owner::players,null,player);retire();Native950AchievementEvents.mark(player,1496,0); // BOSSAUTH elite: the sneeze is a transcript line (overhead + chatbox)
        }
    }
    static void complete(Native950AminishiSeiryu owner,Player p,NPC n,int slot,int id){
        Object pending=p.getTemporaryAttributtes().get(KEY);if(!(pending instanceof Claim))return;
        Claim c=(Claim)pending;if(c.owner!=owner||c.npc!=n||c.slot!=slot||id!=314)return;
        try{c.complete(()->p.getTemporaryAttributtes().get(KEY)==c);}finally{c.retire();}
    }
}
