package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/** World safecracking, distinct from the Rogues' Den wall safes.
 * Wiki supplies tiers, XP, attempt cadence and personal in-game cooldowns.
 * Passive 1/12 success and 1/8 two-tick cue are local approximations: their retail rates are unpublished.
 * No guessed animation, graphic or sound IDs are sent. The clickable cue is currently a chat prompt.
 */
public final class Native950Safecracking {
    public static final int TAG=204, CLOSED=111233, LOOTED=111234;
    static final int PASSIVE_DENOMINATOR=12,CUE_DENOMINATOR=8,CUE_TICKS=2;
    static final Object TICK=new Object(),BUSY=new Object();
    static IntUnaryOperator rolls=bound->ThreadLocalRandom.current().nextInt(bound);
    static LongSupplier clock=()->com.rs.cores.CoresManager.getNative950Scheduler()==null?0L:com.rs.cores.CoresManager.getNative950Scheduler().currentTick();
    private static Object verified;
    private static final List<Safe> SAFES=new ArrayList<>();
    static {for(String[] r:Native950ThievingAssets.rows("thieving-safecracking-950.tsv"))SAFES.add(new Safe(SAFES.size(),r));}
    private Native950Safecracking(){}

    static final class Safe {
        final int index,id,x,y,plane,level,dials,cooldown,varbit;
        final double dialXp,finalXp;
        Safe(int index,String[] r){this.index=index;id=Integer.parseInt(r[0]);x=Integer.parseInt(r[1]);y=Integer.parseInt(r[2]);plane=Integer.parseInt(r[3]);level=Integer.parseInt(r[4]);dials=Integer.parseInt(r[5]);dialXp=Double.parseDouble(r[6]);finalXp=Double.parseDouble(r[7]);cooldown=Integer.parseInt(r[8]);varbit=40243+index*2;}
        boolean matches(WorldObject o){return o!=null&&o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane&&o.getType()==10;}
    }
    static List<Safe> safes(){return Collections.unmodifiableList(SAFES);}
    static Safe safe(WorldObject o){for(Safe s:SAFES)if(s.matches(o))return s;return null;}
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/thieving-safecracking-950.properties");
        if(SAFES.size()!=49)throw new IllegalStateException("Changed safecracking placements");
        for(Safe s:SAFES){ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(s.id);if(d.configFileId!=s.varbit||d.transforms==null||d.transforms.length!=s.cooldown/100+2||d.transforms[0]!=CLOSED)throw new IllegalStateException("Changed private safe "+s.id);for(int i=1;i<d.transforms.length-1;i++)if(d.transforms[i]!=LOOTED)throw new IllegalStateException("Changed looted safe");}
        if(!"Crack open".equals(ObjectDefinitions.getObjectDefinitions(CLOSED).options[0]))throw new IllegalStateException("Changed safe menu");
        verified=Cache.STORE;
    }
    /** v2 appends a stable fencing quote; unchanged v1 imports without a quote. Flags, highest bag tier, carried loot units, pilfer points, and49 remaining in-game tick counts.
     * Every live decrement is saved, so relogging, death and world switching cannot clear a cooldown.
     * Future/malformed fields fail closed and are never rewritten.
     */
    static final class State {
        boolean valid=true,trained;int tier,loot,points,toolbelt,fingers;int quoteLoot,quoteTier,quoteXp,quoteCoins,quotePoints;
        void clearQuote(){quoteLoot=quoteTier=quoteXp=quoteCoins=quotePoints=0;}final int[] remaining=new int[49];
        byte[] encode(){ByteBuffer b=ByteBuffer.allocate(131);b.put((byte)2).put((byte)(trained?1:0)).put((byte)tier).putShort((short)loot).putInt(points).put((byte)toolbelt).put((byte)fingers).putShort((short)0);for(int v:remaining)b.putShort((short)v);b.putInt(quoteLoot).putInt(quoteTier).putInt(quoteXp).putInt(quoteCoins).putInt(quotePoints);return b.array();}
    }
    static State state(Player p){State s=new State();byte[] raw=Native950FeatureState.stored(p).get(TAG);if(raw==null)return s;
        if(!(raw.length==111&&raw[0]==1||raw.length==131&&raw[0]==2)){s.valid=false;return s;}ByteBuffer b=ByteBuffer.wrap(raw);b.get();int flag=b.get()&255;s.trained=flag==1;s.tier=b.get()&255;s.loot=b.getShort()&65535;s.points=b.getInt();s.toolbelt=b.get()&255;s.fingers=b.get()&255;int reserved=b.getShort()&65535;
        if(flag>1||s.tier>3||s.loot>capacity(s.tier)||s.points<0||s.points>60000||s.toolbelt>3||s.fingers>5||reserved!=0)s.valid=false;
        for(int i=0;i<49;i++){s.remaining[i]=b.getShort()&65535;if(s.remaining[i]>SAFES.get(i).cooldown)s.valid=false;}
        if(raw[0]==2){s.quoteLoot=b.getInt();s.quoteTier=b.getInt();s.quoteXp=b.getInt();s.quoteCoins=b.getInt();s.quotePoints=b.getInt();
            if(s.quoteLoot==0){if(s.quoteTier!=0||s.quoteXp!=0||s.quoteCoins!=0||s.quotePoints!=0)s.valid=false;}
            else if(s.quoteLoot!=s.loot||s.quoteTier!=s.tier||s.quoteLoot<1||s.quoteXp<1||s.quoteXp>250000||s.quoteCoins<1||s.quoteCoins>400000||s.quotePoints<1||s.quotePoints>800)s.valid=false;
        }return s;
    }
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Refusing to overwrite unknown safe state");Native950FeatureState.put(p,TAG,s.encode());}
    static int capacity(int tier){return new int[]{50,100,250,500}[Math.max(0,Math.min(3,tier))];}
    static int heldBag(Player p){for(int i=3;i>=0;i--)for(Item bag:p.getInventory().items.getItems())if(bag!=null&&bag.getId()==42611+i&&Native950SafecrackingGuild.usableBag(bag))return i;return -1;}
    static boolean guild(Player p){Native950QuestCatalog.Quest q=Native950QuestCatalog.get(282);return q!=null&&q.id==415&&Native950QuestRegistry.status(p,282)==2;}
    static boolean stethoscope(Player p){State s=state(p);return s.valid&&guild(p)&&(Native950Toolbelt.has(p,42618)||p.getInventory().containsItem(5560,1)||p.getInventory().containsItem(42618,1));}
    static boolean ready(Player p){return p!=null&&p.isNative950()&&Native950Runecrafting.stationary(p)&&!Native950Thieving.underCombat(p)&&Native950Skilling.containers(p)!=null;}
    static int form(State s,Safe row){return s.valid&&s.remaining[row.index]==0?CLOSED:LOOTED;}
    public static boolean matches(WorldObject o,int clicked,Player p){Safe row=safe(o);return row!=null&&clicked==form(state(p),row);}
    public static boolean accepts(WorldObject o,int option){return option==1&&safe(o)!=null;}
    static void publish(Player p,State s,Safe row){int value=s.valid?(s.remaining[row.index]+99)/100:row.cooldown/100;p.getVarsManager().setVarBit(row.varbit,value);if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitSmall(row.varbit,value));}
    public static void onLogin(Player p){if(p==null||!p.isNative950())return;verify();State s=state(p);for(Safe row:SAFES)publish(p,s,row);p.getTemporaryAttributtes().remove(TICK);Native950SafecrackingGuild.publish(p);}
    public static void tick(Player p){if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||Native950FeatureState.stored(p).get(TAG)==null)return;long now=clock.getAsLong();Object last=p.getTemporaryAttributtes().put(TICK,now);if(last instanceof Long&&((Long)last)==now)return;State s=state(p);if(!s.valid)return;boolean changed=false;
        for(Safe row:SAFES){int n=s.remaining[row.index];if(n>0){s.remaining[row.index]=n-1;changed=true;if((n+99)/100!=(n+98)/100)publish(p,s,row);}}if(changed)save(p,s);
    }
    static String gate(Player p,Safe row){if(!state(p).valid)return "Your saved safecracking progress is unavailable and has been preserved.";if(p.getSkills().getLevel(Skills.THIEVING)<row.level)return "You need level "+row.level+" Thieving to crack this safe.";
        if(row.id>=111228&&Native950QuestRegistry.status(p,68)!=2)return "You must complete Lost City to use this safe.";
        if(row.id>=111221&&row.id<=111224&&(Native950QuestRegistry.status(p,156)!=2||Native950QuestRegistry.status(p,207)==0))return "You must complete The Curse of Arrav and reach the fort during Dishonour among Thieves.";
        if(state(p).remaining[row.index]>0)return "This safe has already been looted. It will be restocked after more time in game.";return null;
    }
    public static boolean start(Player p,WorldObject o,int option){if(!accepts(o,option)||!ready(p))return false;verify();Safe row=safe(o);String refusal=gate(p,row);if(refusal!=null){p.sendMessage(refusal);return true;}return p.getActionManager().setAction(new Crack(p,o,row));}
    static Crack cracking(Player p){return p.getActionManager().getAction() instanceof Crack?(Crack)p.getActionManager().getAction():null;}
    /** Called before the generic object click cancels the active action. No click can award a second dial for one cue. */
    public static boolean click(Player p,WorldObject o,int option){Crack a=cracking(p);if(a==null||a.object!=o||option!=1)return false;
        if(!a.process(p))return true;Object controller=p.getControlerManager().getControler();if(!p.getControlerManager().processObjectClick1(o)||controller!=p.getControlerManager().getControler()||cracking(p)!=a||!a.process(p))return true;
        if(a.cueUntil>=clock.getAsLong()&&a.cueUntil>=0){a.cueUntil=-1;a.unlock(p);}return true;
    }
    static final class Crack extends Action {
        final WorldObject object;final Safe row;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;
        int locks,ticks;long cueUntil=-1;boolean resolved;
        Crack(Player p,WorldObject object,Safe row){this.object=object;this.row=row;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        public boolean start(Player p){if(!process(p))return false;p.setNextFaceWorldTile(object);setActionDelay(p,0);p.sendMessage("You start cracking the safe. "+row.dials+" dial locks remain.");return true;}
        public boolean process(Player p){return !resolved&&ready(p)&&origin.matches(p)&&p.getControlerManager().getControler()==controller&&p.getRealChannel()==channel&&channel!=null&&channel.isActive()&&safe(object)==row&&Native950Mining.current(object)&&Native950Mining.inReach(p,object)&&gate(p,row)==null;}
        public int processWithDelay(Player p){if(!process(p))return -1;ticks++;if(cueUntil<clock.getAsLong())cueUntil=-1;boolean scope=stethoscope(p);if(scope||ticks%3==0){
            if(rolls.applyAsInt(PASSIVE_DENOMINATOR)==0){unlock(p);if(resolved)return -1;}
            else {Native950Thieving.addXp(p,5);if(cueUntil<0&&rolls.applyAsInt(CUE_DENOMINATOR)==0){cueUntil=clock.getAsLong()+CUE_TICKS-1;p.sendMessage("<col=00aaff>You hear a tumbler click. Click the safe now to unlock a dial!</col>");}}
        }Native950SkillingPets.timed(p,Skills.THIEVING,1);return resolved?-1:0;}
        void unlock(Player p){if(!process(p))return;cueUntil=-1;locks++;if(locks<row.dials){Native950Thieving.addXp(p,row.dialXp);p.sendMessage("You unlock a dial. "+(row.dials-locks)+" remain.");return;}
            State s=state(p);if(!s.valid||s.remaining[row.index]!=0)return;s.remaining[row.index]=row.cooldown;
            int bag=heldBag(p);if(guild(p)&&s.trained&&bag>=0&&bag==s.tier){int got=Math.min(capacity(bag)-s.loot,3+rolls.applyAsInt(3));s.loot+=got;if(got>0)s.clearQuote();p.sendMessage(got>0?"You collect the safe's valuables in your loot bag.":"Your loot bag is full; you leave the valuables behind.");}else p.sendMessage("Without a usable loot bag, you leave the valuables behind.");
            save(p,s);Native950AchievementThieving.safe(p,row);Native950SafecrackingGuild.publish(p);resolved=true;publish(p,s,row);Native950Thieving.addXp(p,row.finalXp);p.sendMessage("You successfully crack open the safe.");
        }
        public void stop(Player p){cueUntil=-1;setActionDelay(p,0);}
    }
}
