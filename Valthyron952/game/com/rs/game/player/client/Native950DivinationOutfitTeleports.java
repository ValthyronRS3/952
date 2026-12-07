package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Elder outfit colony teleports: Wiki 37060634/36783432, paired ten-option selector 720/10890. */
public final class Native950DivinationOutfitTeleports {
    static final int FACE=720,COUNTER=6;
    static final int[] BUTTONS={1,20,23,26,29,32,35,38,41,44};
    /** Descending level order is also the native selector's order. Exact Wiki teleport-map tiles. */
    static final int[][] COLONIES={{95,2292,3055},{90,3319,2655},{85,3816,3559},{80,3396,3307},
        {75,4277,6313},{70,3458,3544},{60,2429,2859},{50,2880,3053},{40,2767,3589},
        {30,2742,3426},{20,3307,3393},{10,2991,3417},{1,3120,3209}};
    static final String[] LABELS={"Incandescent wisps, south of the Poison Waste (lvl 95+)",
        "Luminous wisps, south of Sophanem (lvl 90+)","Radiant wisps, on Dragontooth Island (lvl 85+)",
        "Brilliant wisps, east of the Mage Training Area (lvl 80+)","Elder wisps, in Freneskae (lvl 75+)",
        "Lustrous wisps, north of Canifis (lvl 70+)","Vibrant wisps, north of South Feldip Hills (lvl 60+)",
        "Gleaming wisps, in the Karamja Jungle (50+)","Sparkling wisps, south-east of Rellekka (lvl 40+)",
        "Glowing wisps, south-east of Seers' Village (lvl 30+)","Bright wisps, east of Varrock (lvl 20+)",
        "Flickering wisps, north of Falador (lvl 10+)","Pale wisps, west of the Lumbridge Crater (lvl 1+)"};
    private static final Object KEY=new Object();
    private Native950DivinationOutfitTeleports(){}
    static boolean available(Player p,int row){return row>=0&&row<COLONIES.length
        &&p.getSkills().getLevelForXp(Skills.DIVINATION)>=COLONIES[row][0]
        &&(row!=4||Native950QuestRegistry.status(p,10)==2);}
    static int optimum(Player p){for(int i=0;i<COLONIES.length;i++)if(available(p,i))return i;return -1;}
    static final class View {
        final Native950ProductionHeadwear.Anchor anchor;
        final Item[] pieces=new Item[5];final Native950ItemState[] states=new Native950ItemState[5];
        final int day;final byte[] daily;final long opened=System.nanoTime();
        int page,settle=2;
        View(Native950ProductionHeadwear.Anchor a){anchor=a;day=Native950ProductionHeadwear.day();daily=Native950FeatureState.stored(a.p).get(Native950ProductionHeadwear.TAG);
            for(int i=0;i<5;i++){pieces[i]=a.p.getEquipment().getItem(ItemDefinitions.getItemDefinitions(Native950DivinationBoosts.OUTFIT[3][i]).getEquipSlot());states[i]=Native950ItemState.capture(pieces[i]);}}
        boolean current(){Player p=anchor.p;Native950ProductionHeadwear.State s=Native950ProductionHeadwear.state(p);
            if(!anchor.current()||Native950DivinationBoosts.outfitSet(p)!=2||!s.valid||s.used[COUNTER]>=3
                    ||day!=Native950ProductionHeadwear.day()||!Arrays.equals(daily,Native950FeatureState.stored(p).get(Native950ProductionHeadwear.TAG)))return false;
            for(int i=0;i<5;i++){Item item=p.getEquipment().getItem(ItemDefinitions.getItemDefinitions(Native950DivinationBoosts.OUTFIT[3][i]).getEquipSlot());
                if(item!=pieces[i]||!states[i].equals(Native950ItemState.capture(item)))return false;}return true;}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean opened(Player p,View v){return v!=null&&v.current()&&!p.isLocked()&&!p.closeInterfaceLocked
        &&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&Native950InventionScreens.isOpen(p,FACE);}
    public static void open(Player p,int slot,boolean worn){
        if(!worn||slot!=Equipment.SLOT_HAT||!Native950Production.Recipe.ready(p))return;verify();
        Native950ProductionHeadwear.Anchor a=new Native950ProductionHeadwear.Anchor(p,slot,true);if(!a.current()||a.id!=35978)return;
        if(Native950DivinationBoosts.outfitSet(p)!=2){p.sendMessage("You need to be wearing the full elder divination energy outfit to be able to use this teleport.");return;}
        Native950ProductionHeadwear.State state=Native950ProductionHeadwear.state(p);if(!state.valid)return;
        if(state.used[COUNTER]>=3){p.sendMessage("You do not have any colony teleports left for today. They will reset to 3 tomorrow.");return;}
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950FarmingPlantPowerUi.close(p);
        Native950InventionScreens.openCentral(p,FACE,512,333);View v=new View(a);p.getTemporaryAttributtes().put(KEY,v);
        for(int component:BUTTONS)send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,1));
        send(p,Native950Packets.interfaceEvents(FACE,18,-1,-1,2));render(p,v);
    }
    static void render(Player p,View v){
        int count=v.page==0?10:7,mask=0;Object[] args=new Object[23];args[0]=count;
        args[2]="Choose teleport destination ("+(3-Native950ProductionHeadwear.state(p).used[COUNTER])+" teleports remaining).";
        for(int i=0;i<10;i++){int row=v.page==0?i-1:8+i;String label="",tip="";
            if(i<count){
                if(v.page==0&&i==0)label="Optimum colony";
                else if(i==count-1)label="[More options]";
                else if(v.page==1&&i==5)label="Cancel";
                else {label=LABELS[row];if(!available(p,row)){mask|=1<<(i+1);tip=p.getSkills().getLevelForXp(Skills.DIVINATION)<COLONIES[row][0]
                    ?"Requires level "+COLONIES[row][0]+" Divination.":"Requires completion of Fate of the Gods.";}}
            }
            args[3+2*i]=label;args[4+2*i]=tip;
        }
        args[1]=mask;send(p,Native950Packets.runClientScript(10890,args));send(p,Native950Packets.runClientScript(10893,1));
    }
    public static boolean handle(Player p,Native950Actions.DialogueClickAction a){
        if(a.interfaceId()!=FACE||view(p)==null)return false;View v=view(p);if(!opened(p,v)){close(p);return true;}
        if(a.slot()!=-1)return true;int choice=-1;for(int i=0;i<BUTTONS.length;i++)if(BUTTONS[i]==a.componentId())choice=i;
        if(choice<0||choice>=(v.page==0?10:7))return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!opened(p,v))return true;
        if(choice==(v.page==0?9:6)){v.page=1-v.page;render(p,v);return true;}
        if(v.page==1&&choice==5){close(p);return true;}
        int row=v.page==0?(choice==0?optimum(p):choice-1):8+choice;
        if(!available(p,row))return true;close(p);start(v,row);return true;
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE||view(p)==null)return false;
        if(a.componentId()==18&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);return true;
    }
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);send(p,Native950Packets.runClientScript(10893,0));Native950InventionScreens.closeCentral(p,FACE);}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!opened(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    static boolean start(View v,int row){Player p=v.anchor.p;String refusal=Native950MagicTeleports.refusal(p);
        if(refusal!=null){p.sendMessage(refusal);return false;}if(!v.current()||!available(p,row))return false;
        WorldTile to=new WorldTile(COLONIES[row][1],COLONIES[row][2],0);World.getRegion(to.getRegionId(),true);
        if(!World.isFloorFree(0,to.getX(),to.getY(),1)){p.sendMessage("The arrival point is blocked.");return false;}
        p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Trip(v,row,to));
    }
    static final class Trip extends Action {
        final View view;final int row;final WorldTile to;int stage;long lock;
        Trip(View view,int row,WorldTile to){this.view=view;this.row=row;this.to=to;}
        boolean current(){return view.current()&&available(view.anchor.p,row);}
        public boolean start(Player p){if(!current()||Native950MagicTeleports.refusal(p)!=null||!p.getControlerManager().processItemTeleport(to)||!current())return false;
            if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS+2);lock=p.getLockDelay();setActionDelay(p,0);return true;}
        public boolean process(Player p){return p.isActive()&&!p.hasFinished()&&!p.isDead();}
        public int processWithDelay(Player p){
            if(stage++==0)return Native950MagicTeleports.DEPARTURE_TICKS-1;
            if(stage==2){
                if(!current()||p.getLockDelay()!=lock||p.getNextWorldTile()!=null||p.hasWalkSteps()||!World.isFloorFree(0,to.getX(),to.getY(),1))return -1;
                Native950FeatureState before=Native950FeatureState.stored(p),after;Native950ProductionHeadwear.State s=Native950ProductionHeadwear.state(p);s.used[COUNTER]++;
                try{after=before.with(Native950ProductionHeadwear.TAG,s.encode());}catch(IllegalArgumentException full){return -1;}
                if(!p.getControlerManager().processItemTeleport(to)||!current()||Native950FeatureState.stored(p)!=before)return -1;
                after.commit(p);p.setNextWorldTile(new WorldTile(to));p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
                p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));return 1;
            }
            unlock(p);return -1;
        }
        public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);unlock(p);}
        private void unlock(Player p){if(lock!=0&&p.getLockDelay()==lock)p.unlock();lock=0;}
    }
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950ProductionHeadwear.verify();Native950QuestPinFile.verify("/native950/divination-colony-teleports-950.properties");
        if(!"Colony teleport".equals(ItemDefinitions.getItemDefinitions(35978).getEquipmentOptions()[1]))throw new IllegalStateException("Changed Elder colony menu");}
}
