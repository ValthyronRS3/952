package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Exact personal pipe forms and the world-wide, area-limited Luminite timer. */
final class Native950SmithingWorkshopEffects {
    static final int BUFF=43721, PARENT=5730, PIPE_MASK=0x3ffc00, FORGE_MASK=1<<22;
    private static final Object KEY=new Object(), BUSY=new Object();
    private static Object verified;
    private Native950SmithingWorkshopEffects(){}
    private static final class View {
        final Channel owner; int parent=-1; long deadline=-1; boolean inside;
        View(Channel owner){this.owner=owner;}
    }
    static void tick(Player p){
        if(p==null||!p.isNative950())return;
        if(Native950SmithingWorkshop.inWorkshop(p)||p.getTemporaryAttributtes().containsKey(KEY))publish(p);
    }
    static void publish(Player p){
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        verify();
        View v=(View)p.getTemporaryAttributtes().get(KEY);
        if(v==null||v.owner!=p.getRealChannel()){v=new View(p.getRealChannel());p.getTemporaryAttributtes().put(KEY,v);}
        boolean active=Native950SmithingWorkshop.injectorActive();
        int bits=0,burst=Native950SmithingWorkshop.burst(p);
        for(int i=0;i<6;i++)bits|=(((burst>>i)&1)|(active?2:0))<<(10+2*i);
        int parent=(p.getVarsManager().getValue(PARENT)&~(PIPE_MASK|FORGE_MASK))|bits|(active?FORGE_MASK:0);
        p.getVarsManager().setVar(PARENT,parent);
        if(v.parent!=parent){v.owner.write(Native950Packets.varp(PARENT,parent));v.parent=parent;}
        boolean inside=Native950SmithingWorkshop.inWorkshop(p)&&!p.isDead()&&!p.hasFinished();
        if(!inside||!active){Native950BuffBar.clear(p,BUFF);v.deadline=-1;}
        else if(Native950BuffBar.mounted(p)&&(v.deadline!=Native950SmithingWorkshop.injectorDeadline()||!v.inside||Native950BuffBar.shown(p,BUFF)<0)){
            long remaining=(Native950SmithingWorkshop.injectorRemainingMs()+599)/600;
            Native950BuffBar.until(p,BUFF,Native950Abilities.clock(p)+remaining);
            v.deadline=Native950SmithingWorkshop.injectorDeadline();
        }
        v.inside=inside;
    }
    /** Consume exactly one unit from the clicked stack, after all callback-sensitive state is validated. */
    static boolean activate(Player p,int slot){
        if(!Native950QuestExchange.ready(p)||!Native950SmithingWorkshop.inWorkshop(p)||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Item item=p.getInventory().getItem(slot);
        if(item==null||item.getId()!=44837||item.getAmount()<1||!Native950QuestExchange.ordinary(item))return false;
        Native950Containers c=Native950Skilling.containers(p);
        if(c==null||!c.ownsInventory(p))return false;
        verify();
        Native950Containers.EquipmentChange plan;
        try{plan=c.prepareItemExchange(new int[]{slot},new int[]{44837},new int[]{1},new Item[0]);}catch(IllegalArgumentException|IllegalStateException bad){return false;}
        if(plan.result.moved==0)return false;
        Channel owner=p.getRealChannel();Object controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();
        WorldTile origin=new WorldTile(p);long deadline=Native950SmithingWorkshop.injectorDeadline();
        if(Math.max(deadline,Native950SmithingWorkshop.clock.getAsLong())>Long.MAX_VALUE-Native950SmithingWorkshop.INJECTOR_MS)return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(!p.getControlerManager().canDeleteInventoryItem(44837,1))return false;
            if(!Native950QuestExchange.ready(p)||p.getRealChannel()!=owner||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue
                    ||!origin.matches(p)||!Native950SmithingWorkshop.inWorkshop(p)||Native950Skilling.containers(p)!=c||!c.ownsInventory(p)
                    ||Native950SmithingWorkshop.injectorDeadline()!=deadline||p.getInventory().getItem(slot)!=item||!Native950QuestExchange.ordinary(item))return false;
            try{if(plan.commit().moved==0)return false;}catch(IllegalArgumentException|IllegalStateException bad){return false;}
            Native950SmithingWorkshop.extendInjector();Native950LeaguesGlobal.luminiteInjector(p);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    /** The three actual workshop map parents; retain their identity/collision and read their authored current child. */
    static boolean station(com.rs.game.WorldObject o){
        return o!=null&&o.getPlane()==0&&o.getX()>=3035&&o.getX()<=3063&&o.getY()>=3332&&o.getY()<=3348
                &&o.getId()>=120048&&o.getId()<=120050;
    }
    static com.rs.cache.loaders.ObjectDefinitions definition(com.rs.game.WorldObject o){
        if(!station(o))return o==null?null:o.getDefinitions();
        verify();int[][] children={{113263,113264},{113267,120051},{113265,113266}};
        return com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(children[o.getId()-120048][Native950SmithingWorkshop.injectorActive()?1:0]);
    }
    static boolean matches(com.rs.game.WorldObject o,int clicked){return station(o)&&definition(o).id==clicked;}
    static synchronized void verify(){
        if(Cache.STORE!=null&&verified==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Workshop effects require native cache");
        Properties pins=new Properties();try(InputStream in=Native950SmithingWorkshopEffects.class.getResourceAsStream("/native950/smithing-workshop-effects-950.properties")){
            if(in==null)throw new IllegalStateException("Missing workshop effect pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){String[] at=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(at[1])].getFile(Integer.parseInt(at[2]),Integer.parseInt(at[3]));if(raw==null)throw new IllegalStateException("Missing workshop effect "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!hash.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed workshop effect "+key);}
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
        verified=Cache.STORE;
    }
}
