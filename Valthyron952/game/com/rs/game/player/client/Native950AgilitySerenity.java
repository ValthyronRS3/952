package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.LongSupplier;

/** Native Serenity pose tab and correct-pose HUD. Current Wiki removed the daily cap in March2026.
 * The75-99 XP interpolation and16tick random pose duration remain approximations: Wiki gives endpoints only. */
public final class Native950AgilitySerenity {
    private Native950AgilitySerenity(){ }
    static final int POST=93115,LEVEL=75,PLAGUES_END=204,INTERVAL_TICKS=2,HEFIN_SWAP_TICKS=16;
    static final double XP_AT_75=9.9,XP_AT_99=19.3;
    static final String[] POSES={"Bow","Crane","Lotus","Ward"};
    static final int[][] POSTS={{2193,3403},{2196,3403},{2199,3403},{2193,3391},{2196,3391},{2199,3391}};
    static final int FACE=1669,HUD=1551,TAB_HOST=291,TAB_WRAPPER=289,HUD_HOST=639,HUD_WRAPPER=637;
    // Native1669 model components13,22,31,40 identify their preview sequences directly.
    static final int[] NATIVE_POSES={1,0,2,3},SELECT={10,19,28,37},HIGHLIGHT={9,18,27,36},ANIMATION={24535,24532,24537,24539};
    static LongSupplier clock=()->com.rs.cores.CoresManager.getNative950Scheduler().currentTick();
    private static Object verified;private static int sharedPose=-1;private static long nextPose;
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/agility-serenity-950.properties");
        for(int i=0;i<4;i++)if(IComponentDefinitions.getInterface(FACE)[13+i*9].animation!=ANIMATION[NATIVE_POSES[i]])throw new IllegalStateException("Changed Serenity pose");
        verified=Cache.STORE;sharedPose=-1;nextPose=0;
    }
    static boolean handlesObject(WorldObject o,int option){if(option!=1||o==null||o.getId()!=POST||o.getPlane()!=1)return false;for(int[]t:POSTS)if(t[0]==o.getX()&&t[1]==o.getY())return true;return false;}
    static boolean onPost(Player p){if(p==null||p.getPlane()!=1)return false;for(int[]t:POSTS)if(p.getX()==t[0]&&p.getY()==t[1])return true;return false;}
    static double matchedXp(int level){int l=Math.max(LEVEL,Math.min(99,level));return Math.round((XP_AT_75+(XP_AT_99-XP_AT_75)*(l-LEVEL)/24.0)*10)/10.0;}
    static double xp(int level,boolean matched){double value=matchedXp(level);return matched?value:Math.round(value/10*100)/100.0;}
    private static int hefin(){long now=clock.getAsLong();boolean changed=false;if(sharedPose<0){sharedPose=(int)(Native950AgilitySkills11.rolls().getAsDouble()*4)%4;nextPose=now+HEFIN_SWAP_TICKS;changed=true;}
        else if(now>=nextPose){sharedPose=(sharedPose+1+(int)(Native950AgilitySkills11.rolls().getAsDouble()*3))%4;nextPose=now+HEFIN_SWAP_TICKS;changed=true;}
        if(changed)for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==20272&&n.getX()==2196&&n.getY()==3397&&n.getPlane()==1)n.setNextAnimation(new Animation(ANIMATION[sharedPose]));return sharedPose;
    }
    private static void send(Player p,Native950Packets.Packet packet){if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(packet);}
    private static void open(Player p){
        send(p,Native950Packets.openSub(1477,HUD_HOST,HUD,true));p.getInterfaceManager().registerNativeOpen(HUD,1477,HUD_HOST);send(p,Native950Packets.hideInterface(1477,HUD_WRAPPER,false));
        send(p,Native950Packets.openSub(1477,TAB_HOST,FACE,true));p.getInterfaceManager().registerNativeOpen(FACE,1477,TAB_HOST);send(p,Native950Packets.hideInterface(1477,TAB_WRAPPER,false));
        for(int c:SELECT)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        send(p,Native950Packets.runClientScript(8862,17,1));send(p,Native950Packets.runClientScript(8310,17));send(p,Native950Packets.runClientScript(1364));publish(p);p.getRealChannel().flush();
    }
    private static boolean mounted(Player p,int face,int host){return p.getInterfaceManager().getInterfaceParentId(face)==((1477<<16)|host);}
    private static void close(Player p){
        if(mounted(p,FACE,TAB_HOST)){send(p,Native950Packets.closeSub(1477,TAB_HOST));p.getInterfaceManager().unregisterNativeOpen(FACE);send(p,Native950Packets.hideInterface(1477,TAB_WRAPPER,true));send(p,Native950Packets.runClientScript(8841,58,0));send(p,Native950Packets.runClientScript(8862,17,0));}
        if(mounted(p,HUD,HUD_HOST)){send(p,Native950Packets.closeSub(1477,HUD_HOST));p.getInterfaceManager().unregisterNativeOpen(HUD);send(p,Native950Packets.hideInterface(1477,HUD_WRAPPER,true));}
        send(p,Native950Packets.runClientScript(1364));
    }
    private static void publish(Player p){Balance b=balancing(p);if(b==null)return;
        if(mounted(p,HUD,HUD_HOST)){send(p,Native950Packets.interfaceText(HUD,4,POSES[b.hefin]));send(p,Native950Packets.hideInterface(HUD,6,true));}
        if(mounted(p,FACE,TAB_HOST))for(int i=0;i<4;i++)send(p,Native950Packets.hideInterface(FACE,HIGHLIGHT[i],b.pose!=NATIVE_POSES[i]));
    }
    static final class Balance extends Action {
        final WorldTile post,bank;final WorldObject object;final Object controller;final io.netty.channel.Channel channel;int pose=-1,hefin,ticks;
        Balance(Player p,WorldObject o){object=o;post=new WorldTile(o);bank=stand(o);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean context(Player p){return p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getRealChannel()==channel&&channel!=null&&channel.isActive()&&p.getControlerManager().getControler()==controller&&World.getObjectWithType(object,object.getType())==object;}
        public boolean start(Player p){if(!context(p))return false;p.resetWalkSteps();p.setNextWorldTile(new WorldTile(post));hefin=hefin();p.setNextFaceWorldTile(new WorldTile(2196,3397,1));return true;}
        public boolean process(Player p){return context(p)&&!p.hasWalkSteps()&&(ticks<2||post.matches(p));}
        public int processWithDelay(Player p){ticks++;int next=hefin();if(hefin!=next){hefin=next;publish(p);}if(ticks==2)publish(p);
            if(ticks%INTERVAL_TICKS==0&&pose>=0){Native950AgilityBoosts.award(p,xp(p.getSkills().getLevelForXp(Skills.AGILITY),pose==hefin));Native950SkillingPets.timed(p,Skills.AGILITY,INTERVAL_TICKS);}return 0;
        }
        public void stop(Player p){close(p);p.setNextAnimation(new Animation(-1));if(post.matches(p)&&p.getNextWorldTile()==null&&!p.isDead()){p.resetWalkSteps();p.setNextWorldTile(new WorldTile(bank));}setActionDelay(p,0);}
    }
    static Balance balancing(Player p){return p!=null&&p.getActionManager()!=null&&p.getActionManager().getAction() instanceof Balance?(Balance)p.getActionManager().getAction():null;}
    static boolean pose(Player p,int selected){Balance b=balancing(p);if(b==null||selected<0||selected>=4||!b.context(p)||!b.post.matches(p))return false;b.pose=selected;p.setNextAnimation(new Animation(ANIMATION[selected]));p.setNextFaceWorldTile(new WorldTile(2196,3397,1));publish(p);return true;}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(Native950AgilityHefin.handle(p,a))return true;/* SKILLS15 agility: Hefin velocity HUD 1550 */if(a.interfaceId()!=FACE)return false;Balance b=balancing(p);if(b==null||!mounted(p,FACE,TAB_HOST)||!b.context(p)||!b.post.matches(p)||a.option()!=1||a.itemId()!=-1||a.slot()!=-1)return true;
        int selected=-1;for(int i=0;i<4;i++)if(a.componentId()==SELECT[i])selected=NATIVE_POSES[i];if(selected<0)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||balancing(p)!=b||!mounted(p,FACE,TAB_HOST)||!b.context(p)||!b.post.matches(p))return true;
        pose(p,selected);return true;
    }
    public static boolean closeModal(Player p){Balance b=balancing(p);if(b==null||!mounted(p,FACE,TAB_HOST))return false;p.getActionManager().forceStop();return true;}
    /** Save the bank position before the session checkpoint, not a stranded pool tile. */
    public static void onLogout(Player p){if(!onPost(p))return;WorldTile bank=new WorldTile(p.getX(),p.getY()>3397?p.getY()+2:p.getY()-2,1);WorldTile pending=p.getNextWorldTile();if(balancing(p)!=null)p.getActionManager().forceStop();if(pending==null||pending.matches(p)){p.setNextWorldTile(null);p.resetWalkSteps();p.setLocation(bank);World.updateEntityRegion(p);}}
    static WorldTile stand(WorldObject o){return new WorldTile(o.getX(),o.getY()>3397?o.getY()+2:o.getY()-2,o.getPlane());}
    static WorldTile approach(Player p,WorldObject o){if(!handlesObject(o,1))return null;Balance b=balancing(p);return b!=null&&b.post.matches(p)&&o.matches(b.post)?new WorldTile(b.post):stand(o);}
    static boolean use(Player p,WorldObject o){if(p==null||!handlesObject(o,1))return false;if(p.getSkills().getLevel(Skills.AGILITY)<LEVEL){p.sendMessage("You need an Agility level of 75 to balance on the serenity posts.");return true;}
        if(!Native950AgilitySkills11P2.questDone(p,PLAGUES_END,false)){p.sendMessage("You need to have completed Plague's End to use the serenity posts.");return true;}
        if(p.getFamiliar()!=null){p.sendMessage("Lady Hefin doesn't allow followers on her serenity posts.");return true;}
        verify();Balance b=balancing(p);if(b==null||!b.post.matches(o)){if(!stand(o).matches(p)&&!o.matches(p))return true;if(!p.getActionManager().setAction(new Balance(p,o)))return true;}open(p);return true;
    }
}
