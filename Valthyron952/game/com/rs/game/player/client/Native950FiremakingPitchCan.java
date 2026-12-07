package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;

/** Wiki Pitch can revision36906132: 2,000 charges, instant lines, one tick faster bonfires. */
public final class Native950FiremakingPitchCan {
    public static final int FULL=42517, USED=42519, EMPTY=42520, CAPACITY=2000;
    private static final int[] IDS={FULL,USED,EMPTY};
    private static final String[] NAMES={"Pitch can (full)","Pitch can","Pitch can (empty)"};
    private static final String[] PINS={"eed5a4c891eb23c52ca2eac9a79e9d266d79dad606d23a9ce4db4350765cbc1b",
            "96c8d13eb2871b84f039b65385090892b5d0724f2f664f53b1627489dd52e62c",
            "4c5658404ff68cc85eb431137fe02272af3519a3fb4bbbfc2ba963eec1c87eb0"};
    private static Object verified;
    private Native950FiremakingPitchCan(){ }
    static int remaining(Item item){
        if(item==null||item.getAmount()!=1)return -1;
        try{
            if(item.getId()==FULL||item.getId()==EMPTY)return Native950ItemState.capture(item).isEmpty()?(item.getId()==FULL?CAPACITY:0):-1;
            if(item.getId()!=USED||item.getCharges()<1||item.getCharges()>=CAPACITY)return -1;
            if(item.getAttributes()!=null)for(Key key:item.getAttributes().keySet())if(key!=Key.ITEM_UUID)return -1;
            Native950ItemState.capture(item);return item.getCharges();
        }catch(IllegalArgumentException|ClassCastException bad){return -1;}
    }
    static Token active(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||Native950Skilling.containers(p)==null)return null;
        for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&(item.getId()==FULL||item.getId()==USED)&&remaining(item)>0){verify();return new Token(p,slot,item);}}
        return null;
    }
    /** Exact carried can; automatic charge wear has no user-inventory controller callbacks. */
    static final class Token {
        final Player p;final int slot,left;final Item item,copy;final Channel owner;
        Token(Player p,int slot,Item item){this.p=p;this.slot=slot;this.item=item;copy=Native950ItemState.copy(item);left=remaining(item);owner=p.getRealChannel();}
        boolean current(){return p.isActive()&&!p.hasFinished()&&!p.isDead()&&owner==p.getRealChannel()&&owner!=null&&owner.isActive()
                &&p.getInventory().getItem(slot)==item&&Native950ItemState.same(item,copy)&&remaining(item)==left;}
        boolean spend(int count){
            if(count<1||!current())return false;Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return false;
            Native950Containers.EquipmentChange change=containers.prepareStateCheck();int nextLeft=Math.max(0,left-count);
            Item next=nextLeft==0?new Item(EMPTY):new Item(USED,1,nextLeft);
            if(nextLeft>0){if(item.getAttributes()!=null)next.setAttributes(new ConcurrentHashMap<Key,Object>(item.getAttributes()));else next.generateUUID();}
            change.nextInventory[slot]=next;
            if(!current()||change.commit().moved==0)return false;p.getInventory().refresh();
            if(nextLeft==0)p.sendMessage("Your pitch can has run out of charges.");return true;
        }
    }
    public static boolean handles(int id,String option){return (id==FULL||id==USED)&&"Check".equalsIgnoreCase(option)||id==USED&&"Empty".equalsIgnoreCase(option);}
    public static void item(Player p,int slot,String option){
        if(p==null||!p.isNative950()||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);
        if(item==null||!handles(item.getId(),option))return;verify();int left=remaining(item);
        if("Check".equalsIgnoreCase(option)){p.sendMessage(left<0?"Your pitch can's charges could not be read.":"Your pitch can has "+left+" charges remaining.");return;}
        if(left<1)return;p.getDialogueManager().startDialogue(new EmptyDialogue(slot,item));
    }
    private static final class EmptyDialogue extends Dialogue {
        final int slot;final Item item,copy;Channel owner;Object controller;
        EmptyDialogue(int slot,Item item){this.slot=slot;this.item=item;copy=Native950ItemState.copy(item);}
        @Override public void start(){owner=player.getRealChannel();controller=player.getControlerManager().getControler();if(!live()){end();return;}sendOptionsDialogue("Discard the pitch can's remaining charges?","Empty the can","Keep the pitch");}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&Native950Production.Recipe.ready(player)&&owner==player.getRealChannel()
                &&controller==player.getControlerManager().getControler()&&player.getInventory().getItem(slot)==item&&Native950ItemState.same(item,copy);}
        @Override public void run(int face,int component){
            if(!live()){end();return;}if(face!=1188||(component!=OPTION_1&&component!=OPTION_2))return;
            if(component==OPTION_1){
                Native950Containers containers=Native950Skilling.containers(player);if(containers!=null){
                    Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{slot},new int[]{USED},new int[]{1},new Item[]{new Item(EMPTY)});
                    if(player.getControlerManager().canDeleteInventoryItem(USED,1)&&player.getControlerManager().canAddInventoryItem(EMPTY,1)&&live()&&change.commit().moved>0){player.getInventory().refresh();player.sendMessage("You empty your pitch can.");}
                }
            }
            end();
        }
        @Override public void finish(){ }
    }
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Pitch can requires paired cache");
        try{for(int i=0;i<IDS.length;i++){
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(IDS[i]>>>8,IDS[i]&255);StringBuilder hash=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            if(!PINS[i].equals(hash.toString())||!NAMES[i].equals(ItemDefinitions.getItemDefinitions(IDS[i]).name))throw new IllegalStateException("Changed pitch can "+IDS[i]);
        }verified=Cache.STORE;}catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException("Pitch can cache",e);}
    }
}
