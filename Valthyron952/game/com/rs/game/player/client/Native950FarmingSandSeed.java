package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.utils.Utils;
import java.security.MessageDigest;

/** Garden teleport seeds, RS3 Wiki Sand seed / Mystical sand seed, 30 September 2026. */
public final class Native950FarmingSandSeed {
    public static final int SAND=54003,MYSTICAL=54004;
    static final int X=3320,Y=3307;
    private static Object verified;
    private Native950FarmingSandSeed() { }
    public static boolean handles(int id,String option){return (id==SAND||id==MYSTICAL)&&"Plant".equalsIgnoreCase(option);}
    static boolean wildernessBlocked(Player p){return p.isCanPvp()&&Native950Wilderness.contains(p)&&(p.getY()-3520)/8+1>20;}
    public static void plant(Player p,int slot,int id){
        if(!handles(id,"Plant")||slot<0||slot>=28)return;verify();String why=Native950MagicTeleports.refusal(p);
        if(why!=null){p.sendMessage(why);return;}if(wildernessBlocked(p)){p.sendMessage("You cannot use a sand seed above level 20 Wilderness while opted into PvP.");return;}
        Trip trip=new Trip(p,slot,id);if(!trip.current())return;World.getRegion(trip.to.getRegionId(),true);
        if(!World.isFloorFree(0,X,Y,1)){p.sendMessage("The arrival point is blocked.");return;}
        p.resetWalkSteps();p.setRouteEvent(null);p.getActionManager().setAction(trip);
    }
    static final class Trip extends Action {
        final Player p;final int slot,id,quantity;final Item item;final Native950ItemState state;
        final WorldTile origin,to=new WorldTile(X,Y,0);final Object controller;final io.netty.channel.Channel channel;
        int stage;long lock;
        Trip(Player p,int slot,int id){this.p=p;this.slot=slot;this.id=id;item=p.getInventory().getItem(slot);quantity=item==null?0:item.getAmount();state=Native950ItemState.capture(item);
            origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean current(){return item!=null&&item.getId()==id&&quantity>0&&(id==SAND||quantity==1)&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&channel!=null&&channel.isActive()&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&origin.matches(p)
            &&item==p.getInventory().getItem(slot)&&item.getAmount()==quantity&&state.equals(Native950ItemState.capture(item))&&!wildernessBlocked(p);}
        boolean arriving(){long now=Utils.currentTimeMillis();return current()&&p.getLockDelay()==lock&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
            &&p.getAttackedBy()==null&&p.getAttackedByDelay()+10000<=now&&p.getAttackingDelay()+10000<=now
            &&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&Native950BossHooks.teleportRefusal(p,null)==null;}
        @Override public boolean start(Player p){
            if(!current()||Native950MagicTeleports.refusal(p)!=null||!p.getControlerManager().processItemTeleport(to)||!current())return false;
            if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            // Standard item-teleport presentation is the native fallback; the seed's retail animation is unverified.
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS+2);lock=p.getLockDelay();setActionDelay(p,0);return true;
        }
        @Override public boolean process(Player p){return p.isActive()&&!p.hasFinished()&&!p.isDead();}
        @Override public int processWithDelay(Player p){
            if(stage++==0)return Native950MagicTeleports.DEPARTURE_TICKS-1;
            if(stage==2){
                if(!arriving()||!World.isFloorFree(0,X,Y,1)||!p.getControlerManager().processItemTeleport(to)||!arriving())return -1;
                if(id==SAND){
                    Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return -1;
                    Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]);
                    if(change.result.moved==0||!p.getControlerManager().canDeleteInventoryItem(id,1)||!arriving()||change.commit().moved==0)return -1;p.getInventory().refresh();
                }
                p.setNextWorldTile(new WorldTile(to));p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));return 1;
            }
            unlock();return -1;
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);unlock();}
        void unlock(){if(lock!=0&&p.getLockDelay()==lock)p.unlock();lock=0;}
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        String[] hashes={"f3d1da16c3cf404373625a32d8fac3e4d3f8c51f30d28a00c33f93d50b103775","8f40e5c0449e596519f5aa9b7a23b9bd062e4fdd74d11420b42533ae2e6213b5"};
        try{for(int i=0;i<2;i++){int id=SAND+i;byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(!hashes[i].equals(hash.toString())||!"Plant".equals(d.inventoryOptions[0])||d.isNoted())throw new IllegalStateException("Changed sand seed "+id);}}
        catch(Exception e){throw new IllegalStateException("Changed Garden seed cache",e);}verified=Cache.STORE;
    }
}
