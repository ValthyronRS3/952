package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Native district services. Sources and explicitly estimated rates: notes/PRIFDDINAS-DISTRICTS.md. */
public final class Native950Prifddinas {
    static final int TAG=310, DUST=32622, ORE=32262;
    private static final int[][] HERALDS={{19862,32198},{19858,32200},{19856,32202},{19860,32203},{19861,32204},{19859,32205}};
    private static final int[][] TOOLS={{6739,32645},{15259,32646},{49566,49571}};
    private static final int[] CORE_LEVEL={71,81,91}, CORE_XP={325,455,650};
    private static final Object HARP=new Object();
    static java.util.function.IntUnaryOperator roll=bound->ThreadLocalRandom.current().nextInt(bound);
    private Native950Prifddinas(){}

    // Three core counters, ore smelted, reward bits. Saturated counters cannot overflow on long-lived accounts.
    static int[] state(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);int[] s=new int[5];
        if(b==null||b.length!=21||b[0]!=1)return s;ByteBuffer in=ByteBuffer.wrap(b);in.get();
        for(int i=0;i<s.length;i++)s[i]=Math.max(0,in.getInt());return s;}
    static void save(Player p,int[] s){ByteBuffer b=ByteBuffer.allocate(21);b.put((byte)1);for(int n:s)b.putInt(n);Native950FeatureState.put(p,TAG,b.array());}
    static void count(Player p,int index,int limit){int[] s=state(p);s[index]=Math.min(limit,s[index]+1);save(p,s);}
    static boolean city(WorldTile t){return Native950CrystalTools.inPrifddinas(t);}
    static boolean ready(Player p){return Native950Production.Recipe.ready(p)&&Native950QuestRegistry.status(p,204)==2;}
    static boolean beside(Player p,WorldObject o){return ready(p)&&city(o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);}
    static boolean beside(Player p,NPC n){return ready(p)&&n!=null&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&city(n)&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)&&Native950NpcReach.canInteract(p,n);}
    public static void checkedElder(Player p,WorldObject o,int seed){if(seed==31437&&city(o)){int[] s=state(p);if((s[4]&4)==0){s[4]|=4;save(p,s);p.sendMessage("You have unlocked the title 'of the Crwys'.");}}}
    static boolean ownsTitle(Player p,int struct){int[] c=titleCounts(p);switch(struct){case 29012:return (state(p)[4]&4)!=0;case 29010:return c[0]>=8;case 29009:return c[1]>=100;case 29014:return c[2]>=100;case 29016:return c[3]>=50;default:return false;}}
    static int[] titleCounts(Player p){int[] c=new int[4];byte[] raw=Native950FeatureState.stored(p).get(312);if(raw==null||raw.length!=17||raw[0]!=1)return c;ByteBuffer b=ByteBuffer.wrap(raw);b.get();for(int i=0;i<4;i++)c[i]=Math.max(0,b.getInt());return c;}
    static void titleProgress(Player p,int index,int amount,int limit,String clan){if(amount<=0)return;int[] c=titleCounts(p);int old=c[index];c[index]=(int)Math.min(limit,(long)old+amount);if(c[index]==old)return;
        ByteBuffer b=ByteBuffer.allocate(17);b.put((byte)1);for(int n:c)b.putInt(n);Native950FeatureState.put(p,312,b.array());if(old<limit&&c[index]==limit)p.sendMessage("You have unlocked the title 'of the "+clan+"'.");}
    public static void slayerTask(Player p,int master,int category){if(master==20112&&category==66)titleProgress(p,0,1,8,"Iorwerth");}
    public static void mined(Player p,int id,int amount){if(id==ORE)titleProgress(p,1,amount,100,"Trahaearn");}
    public static void crafted(Player p,int skill,Item[] items){if(skill==Skills.CRAFTING)for(Item i:items)if(i.getId()==32843)titleProgress(p,2,i.getAmount(),100,"Ithell");}
    static int cape(NPC n){for(int[] r:HERALDS)if(n.getId()==r[0])return r[1];return -1;}
    public static boolean handlesNpc(NPC n,int option){if(n==null||!city(n))return false;
        String op=n.getNative950MenuOption(option);
        if(cape(n)>0)return "Talk to".equalsIgnoreCase(op)||"Buy cape".equalsIgnoreCase(op);
        return (n.getId()==20229||n.getId()==20282||n.getId()==19927)&&("Talk to".equalsIgnoreCase(op)||n.getId()==20282&&"Exchange".equalsIgnoreCase(op));}
    public static void npc(Player p,NPC n,int option,Native950ProductionMenu menu){
        if(!beside(p,n)){p.sendMessage("Complete Plague's End to use the clan's services.");return;}
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();int cape=cape(n);
        if(cape>0){choices.add(new Native950ProductionMenu.Choice("Buy "+Native950Production.name(cape)+" - 1,000,000 coins",()->buyCape(p,n)));}
        else if(n.getId()==20282){for(int[] row:TOOLS){final int from=row[0],to=row[1];
            choices.add(new Native950ProductionMenu.Choice("Sing "+Native950Production.name(to)+" - dragon tool + 4,000 harmonic dust",()->upgrade(p,n,from,to)));}}
        else {boolean amlodd=n.getId()==20229;int[] s=state(p);
            p.sendMessage(amlodd?"Cores cleansed: truthful "+s[0]+"/15, blissful "+s[1]+"/15, manifest "+s[2]+"/15.":"Corrupted ore smelted: "+s[3]+"/100.");
            choices.add(new Native950ProductionMenu.Choice("Claim "+(amlodd?"Divination":"Smithing")+" XP lamp",()->claim(p,n)));}
        menu.openChoices(n.getName(),choices);
    }
    static boolean buyCape(Player p,NPC n){int id=cape(n);if(id<0||!beside(p,n))return false;
        if(!Native950Skilling.exchange(p,new Item[]{new Item(995,1000000)},new Item[]{new Item(id)})){p.sendMessage("You need 1,000,000 coins in your backpack and room for the cape.");return false;}return true;}
    static boolean upgrade(Player p,NPC n,int from,int to){if(n.getId()!=20282||!beside(p,n))return false;
        boolean listed=false;for(int[] r:TOOLS)listed|=r[0]==from&&r[1]==to;if(!listed)return false;
        if(!Native950Skilling.exchange(p,new Item[]{new Item(from),new Item(DUST,4000)},new Item[]{new Item(to)})){
            p.sendMessage("Bring an unaugmented dragon tool and 4,000 harmonic dust, and leave room for the crystal tool.");return false;}return true;}
    static boolean claim(Player p,NPC n){if(!beside(p,n))return false;boolean amlodd=n.getId()==20229;if(!amlodd&&n.getId()!=19927)return false;
        int[] s=state(p);int bit=amlodd?1:2;if((s[4]&bit)!=0){p.sendMessage("You have already received this reward.");return false;}
        if(amlodd?(s[0]<15||s[1]<15||s[2]<15):s[3]<100){p.sendMessage("You have not completed the clan's request yet.");return false;}
        if(!Native950Skilling.giveItem(p,amlodd?32823:32284,1)){p.sendMessage("Make room for your experience lamp.");return false;}
        s[4]|=bit;save(p,s);
        if(amlodd)Native950LeaguesGlobal.shadowCores(p);
        return true;}

    static boolean harp(WorldObject o){return o!=null&&city(o)&&(o.getId()==94058||o.getId()==94059||o.getId()==94060);}
    /** The Amlodd light-rift barriers are one tile thick. Enter steps onto the free tile on the other side. */
    static void passBarrier(Player p,WorldObject o){
        if(p.getPlane()!=o.getPlane()||!p.withinDistance(o,4)){p.sendMessage("You cannot reach that barrier.");return;}
        WorldTile dest=through(p,o);
        if(dest==null){p.sendMessage("You cannot pass through that barrier.");return;}
        p.useStairs(-1,dest,0,1);
    }
    static WorldTile through(Player p,WorldObject o){
        com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();
        int sx=d==null?1:Math.max(1,d.sizeX),sy=d==null?1:Math.max(1,d.sizeY);
        if((o.getRotation()&1)==1){int swap=sx;sx=sy;sy=swap;}
        int x=o.getX(),y=o.getY(),plane=o.getPlane();
        if(sx==1)return along(plane,p.getX()<=x?x+sx:x-1,true,y,y+sy-1,p.getY());
        if(sy==1)return along(plane,p.getY()<=y?y+sy:y-1,false,x,x+sx-1,p.getX());
        return null;
    }
    static WorldTile along(int plane,int fixed,boolean vertical,int from,int to,int prefer){
        int best=-1,bestDist=Integer.MAX_VALUE;
        for(int i=from;i<=to;i++){
            int tx=vertical?fixed:i,ty=vertical?i:fixed;
            if(!World.isFloorFree(plane,tx,ty,1)||!openSide(plane,tx,ty))continue;
            int dist=Math.abs(i-prefer);
            if(dist<bestDist){bestDist=dist;best=i;}
        }
        if(best<0)return null;
        return vertical?new WorldTile(fixed,best,plane):new WorldTile(best,fixed,plane);
    }
    static boolean openSide(int plane,int x,int y){
        return World.isFloorFree(plane,x+1,y,1)||World.isFloorFree(plane,x-1,y,1)||World.isFloorFree(plane,x,y+1,1)||World.isFloorFree(plane,x,y-1,1);
    }
    static int detune(Player p){Object v=p.getTemporaryAttributtes().get(HARP);return v instanceof Integer?(Integer)v:Math.min(100,(state(p)[4]>>>8)&255);}
    public static void tick(Player p){if(com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;if(!p.getTemporaryAttributtes().containsKey(HARP)){int n=detune(p);p.getTemporaryAttributtes().put(HARP,n);p.getVarsManager().sendVarBit(25951,n>=100?1:0);}}
    static void detune(Player p,int n){n=Math.max(0,Math.min(100,n));int[] s=state(p);s[4]=(s[4]&~0xff00)|(n<<8);if(n==0)s[4]&=~0xff0000;save(p,s);p.getTemporaryAttributtes().put(HARP,n);p.getVarsManager().sendVarBit(25951,n>=100?1:0);}
    public static boolean matches(WorldObject o,int clicked,Player p){return harp(o)&&o.getId()==94058&&clicked==(detune(p)>=100?94060:94059);}
    static final int SHADOW_BARRIER=94185;
    public static boolean handlesObject(WorldObject o,int option){return o!=null&&city(o)&&option==1&&(harp(o)||o.getId()==94229||o.getId()==SHADOW_BARRIER);}
    public static boolean acceptsItem(WorldObject o,int item){return o!=null&&o.getId()==94229&&city(o)&&item>=32606&&item<=32608;}
    public static void object(Player p,WorldObject o){
        if(o.getId()==SHADOW_BARRIER){passBarrier(p,o);return;}
        if(!beside(p,o)){p.sendMessage("Complete Plague's End to use this facility.");return;}
        if(harp(o)&&Native950CraftingHarp.isHarp(o)){Native950CraftingHarp.use(p,o);return;} // SKILLS15 crafting: wiki harp (success chart, detune, tuning, loc/player sequences)
        if(harp(o)){if(p.getSkills().getLevel(Skills.CRAFTING)<75){p.sendMessage("You need level 75 Crafting to play the harp.");return;}
            if(detune(p)>0){int was=detune(p);detune(p,0);p.getSkills().addXp(Skills.CONSTRUCTION,was*5);p.sendMessage("You tune the harp.");}
            p.getActionManager().setAction(new Harp(o));
        }else if(o.getId()==94229)p.getActionManager().setAction(new Cores(o));}
    static final class Harp extends Action {
        final WorldObject object;
        Harp(WorldObject o){object=o;}
        public boolean start(Player p){if(!process(p))return false;p.setNextFaceWorldTile(object);setActionDelay(p,4);return true;}
        public boolean process(Player p){return beside(p,object)&&p.getSkills().getLevel(Skills.CRAFTING)>=75&&detune(p)<100;}
        public int processWithDelay(Player p){if(!process(p))return -1;
            int chance=Math.min(95,70+(p.getSkills().getLevel(Skills.CRAFTING)-75))-detune(p)/2;
            if(roll.applyAsInt(100)<chance){if(!Native950Skilling.giveItem(p,DUST,1)){p.sendMessage("Make room for harmonic dust.");return -1;}p.getSkills().addXp(Skills.CRAFTING,80);}
            p.setNextAnimation(new Animation(25021));
            int[] s=state(p);int notes=((s[4]>>>16)&255)+1;s[4]=(s[4]&~0xff0000)|((notes%10)<<16);save(p,s);
            if(notes>=10){int n=detune(p)+10;detune(p,n);p.sendMessage("Your harp is "+n+"% out of tune.");}
            return Native950Skilling.cadence(5);}
        public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
    }
    static final class Cores extends Action {
        final WorldObject object;Cores(WorldObject o){object=o;}
        int next(Player p){for(int i=0;i<3;i++)if(p.getSkills().getLevel(Skills.DIVINATION)>=CORE_LEVEL[i]&&p.getInventory().containsItem(32606+i,1))return i;return -1;}
        public boolean start(Player p){if(!process(p)){p.sendMessage("Bring unnoted shadow cores: truthful requires 71, blissful 81, and manifest 91 Divination.");return false;}setActionDelay(p,2);return true;}
        public boolean process(Player p){return beside(p,object)&&next(p)>=0;}
        public int processWithDelay(Player p){if(!process(p))return -1;int i=next(p);
            Item[] output=roll.applyAsInt(4)==0?new Item[]{new Item(32609)}:new Item[0];
            if(!Native950Skilling.exchange(p,new Item[]{new Item(32606+i)},output))return -1;
            count(p,i,15);p.getSkills().addXp(Skills.DIVINATION,CORE_XP[i]);p.setNextFaceWorldTile(object);return Native950Skilling.cadence(3);}
        public void stop(Player p){setActionDelay(p,1);}
    }
    static final Native950Production.Recipe CORRUPTED=new Native950Production.Recipe("Smelt corrupted ore",Skills.SMITHING,89,160,32626,3,new Item[]{new Item(ORE)},new Item[0]);
    static Native950ProductionMenu.Choice corruptedChoice(Player p,WorldObject furnace){
        return new Native950ProductionMenu.Choice("Smelt corrupted ore (level 89)",CORRUPTED,ORE,()->10000,n->smelt(p,furnace,n));}
    static boolean smelt(Player p,WorldObject furnace,int n){if(n<1||n>10000||!Native950Smelting.inReach(p,furnace))return false;
        return p.getActionManager().setAction(new Native950ProductionAction(CORRUPTED,n){
            protected boolean environment(Player player){return Native950Smelting.inReach(player,furnace);}
            public boolean start(Player player){if(!super.start(player))return false;setActionDelay(player,delay(player));return true;}
            protected boolean complete(Player player){if(!super.complete(player))return false;count(player,3,100);if(state(player)[3]>=100)Native950LeaguesGlobal.corruptedOre(player);Native950Urns.fill(player,Skills.SMITHING,89,160);return true;}
            protected int delay(Player player){return Native950Skilling.cadence(Native950PrayerForms.smeltingTicks(player,4));}
        });}
}
