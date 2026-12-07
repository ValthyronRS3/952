package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** Online-time custody for the two protean consumables; callers own their skill's delay and batch size. */
public final class Native950ProteanBoosts {
    public static final int TAG=199, POWERUP=41052, PROLONGER=55167, POWER_BUFF=6899, LONG_BUFF=47460;
    private static final Object PENDING=new Object(), BUSY=new Object();
    private Native950ProteanBoosts() { }
    static final class State {
        boolean valid=true,skipProtein; int power; long prolong;
        byte[] encode(){return ByteBuffer.allocate(14).put((byte)2).putInt(power).putLong(prolong).put((byte)(skipProtein?1:0)).array();}
    }
    static State decode(byte[] raw){
        State s=new State();if(raw==null)return s;
        if(!((raw.length==13&&raw[0]==1)||(raw.length==14&&raw[0]==2))){s.valid=false;return s;}
        ByteBuffer b=ByteBuffer.wrap(raw);b.get();s.power=b.getInt();s.prolong=b.getLong();
        if(raw[0]==2){int flags=b.get()&255;s.skipProtein=(flags&1)!=0;if((flags&~1)!=0)s.valid=false;}
        if(s.power<0||s.power>12000||s.prolong<0)s.valid=false;return s;
    }
    public static boolean validSaved(byte[] raw){return raw!=null&&decode(raw).valid;}
    static State state(Player p){return decode(p==null?null:Native950FeatureState.stored(p).get(TAG));}
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Invalid protean duration custody");Native950FeatureState.put(p,TAG,s.encode());}
    public static int delay(Player p,int ticks){State s=state(p);return Math.max(1,ticks-(s.valid&&s.power>0?1:0));}
    public static int batchLimit(Player p){State s=state(p);return s.valid&&s.prolong>0?120:60;}
    static boolean live(Player p){return Native950HerbloreBag.live(p)&&Native950Production.Recipe.ready(p);}
    public static boolean handles(int id,String option){return (id==POWERUP||id==PROLONGER)&&("Activate 1".equalsIgnoreCase(option)||"Activate X".equalsIgnoreCase(option)||"Activate all".equalsIgnoreCase(option)||id==POWERUP&&"Check duration".equalsIgnoreCase(option));}
    private static final class Pending {
        final Item item,copy;final int slot;final WorldTile tile;final Object controller;final Channel channel;final long expires;
        Pending(Player p,int slot){this.slot=slot;item=p.getInventory().getItem(slot);copy=Native950ItemState.copy(item);tile=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();expires=Native950Abilities.clock(p)+100;}
        boolean valid(Player p){return live(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&tile.matches(p)&&p.getInventory().getItem(slot)==item&&Native950ItemState.same(item,copy);}
    }
    public static void item(Player p,int slot,String option){
        if(!live(p)||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);if(item==null||!handles(item.getId(),option))return;
        Native950QuestPinFile.verify("/native950/protean-950.properties");
        if("Check duration".equalsIgnoreCase(option)){State s=state(p);if(s.valid)p.sendMessage("Your protean powerup has "+((s.power*600L+999)/1000)+" seconds remaining.");return;}
        if("Activate X".equalsIgnoreCase(option)){
            cancel(p);Native950QuantityInput.verify();p.getTemporaryAttributtes().put(PENDING,new Pending(p,slot));Channel c=p.getRealChannel();
            c.write(Native950Packets.openSub(1477,750,1418,true));c.write(Native950Packets.openSub(1418,2,1469,true));c.write(Native950Packets.hideInterface(1477,748,false));
            c.write(Native950Packets.runClientScript(17396,"How many would you like to activate?"));return;
        }
        activate(p,slot,"Activate all".equalsIgnoreCase(option)?Integer.MAX_VALUE:1);
    }
    public static boolean count(Player p,long count){
        Object value=p.getTemporaryAttributtes().get(PENDING);if(!(value instanceof Pending))return false;Pending pending=(Pending)value;cancel(p);
        if(count>0&&count<=Integer.MAX_VALUE&&Native950Abilities.clock(p)<pending.expires&&pending.valid(p))activate(p,pending.slot,(int)count);return true;
    }
    public static boolean cancel(Player p){
        Object value=p.getTemporaryAttributtes().remove(PENDING);if(!(value instanceof Pending))return false;Channel c=((Pending)value).channel;
        if(c.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())c.write(packet);return true;
    }
    static boolean activate(Player p,int slot,int requested){
        if(!live(p)||slot<0||slot>=28||requested<1||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Item item=p.getInventory().getItem(slot);if(item==null||(item.getId()!=POWERUP&&item.getId()!=PROLONGER)||!Native950ItemState.capture(item).isEmpty())return false;
        State s=state(p);if(!s.valid)return false;int n=Math.min(requested,item.getAmount());
        if(item.getId()==POWERUP)n=Math.min(n,(12000-s.power)/500);
        else n=(int)Math.min(n,(Long.MAX_VALUE-s.prolong)/1000);
        if(n<1){p.sendMessage("Your protean powerup is already at its maximum duration.");return false;}
        Pending anchor=new Pending(p,slot);byte[] before=Native950FeatureState.stored(p).get(TAG);
        if(item.getId()==POWERUP)s.power+=n*500;else s.prolong+=n*1000L;byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{item.getId()},new int[]{n},new Item[0]);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try {
            if(!p.getControlerManager().canDeleteInventoryItem(item.getId(),n)||!anchor.valid(p)||!Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))||change.commit().moved==0)return false;
            Native950FeatureState.put(p,TAG,after);publish(p,s);p.sendMessage("You activate "+n+" "+Native950Production.name(item.getId()).toLowerCase()+ (n==1?".":"s."));return true;
        } finally {p.getTemporaryAttributtes().remove(BUSY);}
    }
    /** Called only by an active session's tick; saved remaining ticks therefore pause across logout. */
    public static void tick(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Object pending=p.getTemporaryAttributtes().get(PENDING);if(pending instanceof Pending&&(!((Pending)pending).valid(p)||Native950Abilities.clock(p)>=((Pending)pending).expires))cancel(p);
        State s=state(p);if(!s.valid)return;boolean active=s.power>0||s.prolong>0;
        if(s.power>0)s.power--;if(s.prolong>0)s.prolong--;if(active)save(p,s);publish(p,s);
    }
    private static void publish(Player p,State s){
        if(!Native950BuffBar.mounted(p))return;
        if(s.power>0||s.prolong>0){Native950QuestPinFile.verify("/native950/protean-950.properties");Native950BuffBar.verifyCacheBindings();}
        long now=Native950Abilities.clock(p);
        if(s.power==0)Native950BuffBar.clear(p,POWER_BUFF);else Native950BuffBar.until(p,POWER_BUFF,now+s.power);
        if(s.prolong==0)Native950BuffBar.clear(p,LONG_BUFF);else Native950BuffBar.until(p,LONG_BUFF,now+Math.min(s.prolong,30000));
    }
}
