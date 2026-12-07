package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The paired784 fairy-ring wheels, discovered travel log, ten favourites and sort dropdown. */
public final class Native950FairyRingUi {
    static final int FACE=784, TAG=210;
    static final String[] LETTERS={"ADCB","ILKJ","PSRQ"};
    private static final Object KEY=new Object(), BUSY=new Object();
    static final Row[] ROWS=load();
    private Native950FairyRingUi() {}
    static final class Row {
        final int ordinal,key,bit; final String code,label;
        Row(String[] a){ordinal=Integer.parseInt(a[0]);key=Integer.parseInt(a[1]);bit=Integer.parseInt(a[2]);code=a[3];label=a[4];}
    }
    static Row[] load(){
        Row[] rows=new Row[67];
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950FairyRingUi.class.getResourceAsStream("/native950/fairy-ring-ui-950.tsv"),StandardCharsets.UTF_8))){
            String line;while((line=in.readLine())!=null){if(line.startsWith("#")||line.isEmpty())continue;Row row=new Row(line.split("\t",-1));if(row.ordinal<0||row.ordinal>=67||rows[row.ordinal]!=null)throw new IOException("Duplicate fairy row");rows[row.ordinal]=row;}
            for(Row row:rows)if(row==null)throw new IOException("Missing fairy row");return rows;
        }catch(Exception bad){throw new IllegalStateException("Missing native fairy-ring rows",bad);}
    }
    static Row row(String code){for(Row r:ROWS)if(r.code.equals(code))return r;return null;}
    static Row key(int key){for(Row r:ROWS)if(r.key==key)return r;return null;}
    static final class State {
        final byte[] visited=new byte[9]; final int[] favourites=new int[10]; int sort; boolean immediate;
        boolean visited(Row r){return r!=null&&(visited[r.ordinal/8]&(1<<(r.ordinal%8)))!=0;}
        void visit(Row r){visited[r.ordinal/8]|=1<<(r.ordinal%8);}
        int favourite(Row r){for(int i=0;i<10;i++)if(favourites[i]==r.key)return i;return -1;}
        byte[] encode(){try{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(b);out.writeByte(1);out.write(visited);out.writeByte(sort);out.writeBoolean(immediate);for(int n:favourites)out.writeShort(n);return b.toByteArray();}catch(IOException impossible){throw new AssertionError(impossible);}}
    }
    static State state(Player p){
        byte[] raw=Native950FeatureState.stored(p).get(TAG);State s=new State();
        if(raw==null){Row last=row(Native950FairyRings.decode(p.getNativeFairyRingLast()));if(last!=null&&Native950FairyRings.NODES.containsKey(last.code))s.visit(last);return s;}
        if(raw.length!=32||raw[0]!=1)return null;
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));in.readUnsignedByte();in.readFully(s.visited);s.sort=in.readUnsignedByte();int immediate=in.readUnsignedByte();if(s.sort>2||immediate>1||(s.visited[8]&0xf8)!=0)return null;s.immediate=immediate==1;
            Set<Integer> distinct=new HashSet<>();for(int i=0;i<10;i++){int n=in.readUnsignedShort();Row r=key(n);if(n!=0&&(r==null||!s.visited(r)||!distinct.add(n)))return null;s.favourites[i]=n;}return s;
        }catch(IOException bad){return null;}
    }
    static boolean staff(Player p){Item weapon=p.getEquipment().getItem(Equipment.SLOT_WEAPON);if(weapon!=null&&(weapon.getId()==772||weapon.getId()==9084))return true;
        for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(q.name.startsWith("A Fairy Tale III")||q.name.startsWith("Fairy Tale III"))return Native950QuestRegistry.status(p,q.key)==2;return false;
    }
    static boolean ready(Player p){return Native950InventionScreens.live(p)&&Native950Production.Recipe.ready(p)&&Native950Runecrafting.stationary(p)&&!p.isStunned()&&!Native950Thieving.underCombat(p)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();}
    static Item item(Player p,int at){return at>=100&&at-100<Native950Containers.EQUIPMENT_SIZE?p.getEquipment().getItem(at-100):at>=0&&at<28?p.getInventory().getItem(at):null;}
    static boolean ring(Item item){try{return item!=null&&item.getId()==Native950InventionSupportDevices.FAIRY&&item.getAmount()==1&&item.getCharges()>0&&item.getCharges()<=10&&!Native950ItemState.capture(item).isEmpty();}catch(RuntimeException bad){return false;}}
    interface Source {
        boolean current(Player p);
        boolean travel(Player p,String code,View window);
    }
    static final class Claim implements Source {
        final Item item;final Native950ItemState itemState;final int at;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final Thread owner;
        Claim(Player p,int at){this.at=at;item=item(p,at);itemState=Native950ItemState.capture(item);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();owner=Thread.currentThread();}
        public boolean current(Player p){return owner==Thread.currentThread()&&ready(p)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&item(p,at)==item&&ring(item)&&itemState.equals(Native950ItemState.capture(item));}
        public boolean travel(Player p,String code,View window){return Native950FairyRingUi.travel(p,this,code,window);}
    }
        // Portable source settlement is deliberately separate from the no-charge world source.
    static final class Place implements Source {
        final com.rs.game.WorldObject object;
        final Player houseOwner;
        final int placement;
        final Object controller;
        final io.netty.channel.Channel channel;
        final Thread thread=Thread.currentThread();
        final WorldTile origin;
        Place(Player p,com.rs.game.WorldObject object,Player houseOwner,int placement){
            this.object=object;this.houseOwner=houseOwner;this.placement=placement;
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);
        }
        public boolean current(Player p){
            if(thread!=Thread.currentThread()||!ready(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!origin.matches(p))return false;
            return houseOwner==null?(Native950SkillPortals.portal(object)>=0?Native950SkillPortals.fairyReady(p,object):Native950FairyRings.ready(p,object)):Native950HousingFurniture.ready(p,houseOwner,object,placement);
        }
        public boolean travel(Player p,String code,View window){return placeTravel(p,this,code,window);}
    }
    static final class View {
        final Source claim;final long opened=System.nanoTime();final int[] dials=new int[3];byte[] saved;int settle=2;boolean dropdown,busy;
        View(Player p,Source claim){this.claim=claim;saved=Native950FeatureState.stored(p).get(TAG);}
        String code(){return ""+LETTERS[0].charAt(dials[0])+LETTERS[1].charAt(dials[1])+LETTERS[2].charAt(dials[2]);}
        void select(Row r){for(int i=0;i<3;i++)dials[i]=LETTERS[i].indexOf(r.code.charAt(i));}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.claim.current(p)&&Native950InventionScreens.isOpen(p,FACE)&&Arrays.equals(v.saved,Native950FeatureState.stored(p).get(TAG))&&state(p)!=null;}
    static boolean busy(Player p){return p.getTemporaryAttributtes().containsKey(BUSY);}
    public static void open(Player p,int at){if(!ready(p)||!ring(item(p,at)))return;open(p,new Claim(p,at));}
    static void open(Player p,Source source){
        if(busy(p)||!source.current(p)||state(p)==null)return;
        if(!staff(p)){p.sendMessage("You need to wield a dramen or lunar staff to use the fairy rings.");return;}
        Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try {
            verify();p.stopAll();if(!source.current(p)||state(p)==null)return;
            close(p);Native950InventionScreens.openCentral(p,FACE,800,455);View v=new View(p,source);p.getTemporaryAttributtes().put(KEY,v);
            for(int component:new int[]{7,8,16,17,25,26,23,57,59,70})send(p,Native950Packets.interfaceEvents(FACE,component,-1,-1,2));
            for(int component:new int[]{44,48})send(p,Native950Packets.interfaceEvents(FACE,component,0,66,2));
            send(p,Native950Packets.interfaceEvents(FACE,42,-1,-1,2046));render(p,v,true);
        } finally {if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static void object(Player p,com.rs.game.WorldObject object,Player owner,int placement,String option){
        if(!ready(p)||busy(p))return;Source source=new Place(p,object,owner,placement);if(!source.current(p))return;
        if("Configure".equals(option)){open(p,source);return;}
        String code="Zanaris".equals(option)?"AIP":Native950FairyRings.decode(p.getNativeFairyRingLast());
        if(code==null){p.sendMessage("You have not travelled to a fairy ring destination yet.");return;}
        direct(p,source,code);
    }
    static void render(Player p,View v,boolean initial){State s=state(p);if(s==null)return;
        Native950ArchaeologyUi.varbit(p,61256,Native950HousingTeleports.hasHouseFairyRing(p)?1:0);
        for(Row r:ROWS)Native950ArchaeologyUi.varbit(p,r.bit,s.visited(r)?1:0);
        for(int i=0;i<10;i++)Native950ArchaeologyUi.varbit(p,48975+i,s.favourites[i]);
        Native950ArchaeologyUi.varbit(p,12077,s.sort);Native950ArchaeologyUi.varbit(p,22483,s.immediate?1:0);
        for(int i=0;i<3;i++)Native950ArchaeologyUi.varbit(p,12072+i,v.dials[i]);
        if(initial)send(p,Native950Packets.runClientScript(15521));
        send(p,Native950Packets.runClientScript(964));send(p,Native950Packets.runClientScript(15515,(FACE<<16)|43,(FACE<<16)|44,(FACE<<16)|45,(FACE<<16)|46,(FACE<<16)|47,(FACE<<16)|48));
        send(p,Native950Packets.runClientScript(15522,(FACE<<16)|34));send(p,Native950Packets.runClientScript(15523,(FACE<<16)|69,(FACE<<16)|70));send(p,Native950Packets.runClientScript(15519,1));
        Row selected=row(v.code());send(p,Native950Packets.interfaceText(FACE,22,selected==null||selected.label.isEmpty()?"":selected.label));
    }
    static boolean save(Player p,View v,State state){Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(TAG,state.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(RuntimeException full){return false;}
        if(!current(p,v)||Native950FeatureState.stored(p)!=before)return false;after.commit(p);v.saved=after.get(TAG);return true;}
    public static boolean handle(Player p,InterfaceAction a){View v=view(p);if(v==null)return false;
        boolean dropdown=a.interfaceId()==1477&&a.componentId()==897&&v.dropdown;
        if(a.interfaceId()!=FACE&&!dropdown){if(v.dropdown)cancelDropdown(p,v);return false;}
        if(!current(p,v)){close(p);return true;}if(v.busy||busy(p)||a.itemId()!=-1||a.option()<1||a.option()>10)return true;
        if(a.interfaceId()==FACE&&a.componentId()==57&&a.option()==1&&a.slot()==-1){close(p);return true;}
        v.busy=true;p.getTemporaryAttributtes().put(BUSY,v);
        try{
            if(!p.getControlerManager().processButtonClick(a.interfaceId(),a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
            State s=state(p);int component=a.componentId();
            if(dropdown){cancelDropdown(p,v);if(a.option()==1&&a.slot()>=0&&a.slot()<3){s.sort=a.slot();save(p,v,s);render(p,v,false);}return true;}
            if(component==42){if(a.slot()!=-1)return true;Row r=key(s.favourites[a.option()-1]);if(r!=null&&s.visited(r)&&accessible(p,r)){v.select(r);travel(p,v,r.code);}return true;}
            if(a.option()!=1)return true;
            if(component==44||component==48){if(a.slot()<0||a.slot()>=ROWS.length)return true;Row r=ROWS[a.slot()];if(!s.visited(r)||!accessible(p,r))return true;
                if(component==44){int at=s.favourite(r);if(at>=0)s.favourites[at]=0;else{for(int i=0;i<10;i++)if(s.favourites[i]==0){s.favourites[i]=r.key;break;}}save(p,v,s);}
                else {v.select(r);if(s.immediate){travel(p,v,r.code);return true;}}render(p,v,false);return true;
            }
            if(a.slot()!=-1)return true;
            if(component==70){v.dropdown=true;send(p,Native950Packets.interfaceEvents(1477,897,0,2,2));return true;}
            if(component==59){s.immediate=!s.immediate;save(p,v,s);render(p,v,false);return true;}
            if(component==23){travel(p,v,v.code());return true;}
            int dial=component==7||component==8?0:component==16||component==17?1:component==25||component==26?2:-1;
            if(dial>=0){boolean clockwise=component==8||component==17||component==26;v.dials[dial]=(v.dials[dial]+(clockwise?1:3))&3;render(p,v,false);}return true;
        }finally{v.busy=false;if(p.getTemporaryAttributtes().get(BUSY)==v)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean accessible(Player p,Row row){return row!=null&&row.ordinal<64&&!row.label.isEmpty()&&(Native950FairyRings.NODES.containsKey(row.code)||"AKP".equals(row.code)&&Native950HousingTeleports.hasHouseFairyRing(p))&&requirements(p,row.key);}
    static int bit(Player p,int id){return p.getVarsManager().getBitValue(id);}
    /** Exact native3104 admission conditions; these read canonical server variables, never supplied client values. */
    static boolean requirements(Player p,int code){switch(code){
        case 1:return bit(p,18021)>=225;
        case 10:return bit(p,9928)>=105||bit(p,9928)==95;
        case 33:return bit(p,11533)>=13;
        case 100:return bit(p,9928)>=105||bit(p,9928)==95&&bit(p,9939)>=3;
        case 103:return bit(p,62011)>=1;
        case 111:return p.getVarsManager().getValue(2696)>100;
        case 123:return bit(p,11610)>=400;
        case 131:return bit(p,25043)!=0&&bit(p,23198)>=400;
        case 200:return p.getVarsManager().getValue(2262)>=9;
        case 212:return bit(p,9928)>=105||bit(p,9928)==95&&bit(p,9937)>=2;
        case 223:return bit(p,36140)>=50;
        case 321:return bit(p,60595)>=51;
        case 231:return bit(p,36856)==1;
        case 302:return bit(p,9929)!=0;
        case 313:return bit(p,13322)>=18;
        case 330:return bit(p,52991)>=2;
        case 331:return bit(p,30276)!=0;
        case 332:return p.getVarsManager().getValue(2330)>=8;
        case 333:return bit(p,12078)!=0;
        case 110:return bit(p,52651)>=35;
        case 13:case 322:case 221:return bit(p,9663)!=0;
        case 20:return Native950HousingTeleports.hasHouseFairyRing(p);
        default:return true;
    }}
    static boolean travel(Player p,View v,String code){return current(p,v)&&v.claim.travel(p,code,v);}
    public static boolean travel(Player p,int at,String code){if(!ready(p)||!ring(item(p,at))||state(p)==null)return false;return direct(p,new Claim(p,at),code);}
    static boolean direct(Player p,Source source,String code){
        if(busy(p)||!source.current(p))return false;Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try{verify();return source.travel(p,code,null);}finally{if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean cleanup(Player p,Source source,View window,Native950FeatureState before){
        View existing=view(p);Native950InventionScreens.Central central=Native950InventionScreens.central(p);
        p.stopAll();
        return source.current(p)&&Native950FeatureState.stored(p)==before&&staff(p)
            &&(view(p)==null||view(p)==existing)
            &&(Native950InventionScreens.central(p)==null||Native950InventionScreens.central(p)==central);
    }
    static Native950FeatureState visited(Player p,Native950FeatureState before,Row row){
        State state=state(p);if(state==null)return null;if(row!=null)state.visit(row);
        try{Native950FeatureState after=before.with(TAG,state.encode());return Native950FarmingPlanterPurchase.saveFits(p,after,TAG)?after:null;}catch(RuntimeException full){return null;}
    }
    static boolean placeTravel(Player p,Place source,String code,View window){
        if(!source.current(p)||!staff(p)||Native950FairyRings.encode(code)<0)return false;
        Row row=row(code);Native950FairyRings.Node node=Native950FairyRings.NODES.get(code);
        if("AKP".equals(code)&&Native950HousingTeleports.hasHouseFairyRing(p))return houseTravel(p,source,window);
        if(node!=null&&!requirements(p,row.key)){p.sendMessage("You don't have permission to access this location.");return false;}
        Native950FairyRings.Node landing=node==null?Native950FairyRings.HUB:node;
        com.rs.game.WorldObject destination=landing.object();WorldTile tile=node==null?Native950FairyRings.INVALID_LANDING:node.arrival;
        if(!landing(landing,destination,tile,node!=null))return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after=visited(p,before,node==null?null:row);if(after==null)return false;
        if(!p.getControlerManager().processObjectTeleport(new WorldTile(tile))||!source.current(p)||Native950FeatureState.stored(p)!=before||(window!=null&&!current(p,window)))return false;
        if(!cleanup(p,source,window,before)||!landing(landing,destination,tile,node!=null)||node!=null&&!requirements(p,row.key))return false;
        after.commit(p);if(node!=null&&window!=null)p.setNativeFairyRingLast(Native950FairyRings.encode(code));close(p);
        if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
        if(source.houseOwner!=null)Native950Housing.leave(p);p.lock(1);p.setNextWorldTile(new WorldTile(tile));p.sendMessage(landing==Native950FairyRings.HUB?"You travel to Zanaris.":"You travel through fairy ring "+code+".");return true;
    }
    static boolean landing(Native950FairyRings.Node node,com.rs.game.WorldObject object,WorldTile tile,boolean normal){
        return normal?Native950FairyRings.landing(node,object):node.matches(object)&&node.object()==object&&com.rs.game.World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1);
    }
    static boolean travel(Player p,Claim claim,String code,View window){
        if(!claim.current(p)||!staff(p)||Native950FairyRings.encode(code)<0)return false;
        if("AKP".equals(code)&&Native950HousingTeleports.hasHouseFairyRing(p))return houseTravel(p,claim,window);
        Row row=row(code);Native950FairyRings.Node node=Native950FairyRings.NODES.get(code);
        if(node!=null&&!requirements(p,row.key)){p.sendMessage("You don't have permission to access this location.");return false;}
        WorldTile destination=node==null?Native950FairyRings.INVALID_LANDING:node.arrival;
        com.rs.game.World.getRegion(destination.getRegionId(),true);if(!com.rs.game.World.isFloorFree(destination.getPlane(),destination.getX(),destination.getY(),1))return false;
        Native950FeatureState before=Native950FeatureState.stored(p),after=before;State state=state(p);if(state==null)return false;
        if(node!=null)state.visit(row);
        try{after=before.with(TAG,state.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG))return false;}catch(RuntimeException full){return false;}
        Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;Native950Containers.EquipmentChange tx=c.prepareStateCheck();
        Item next=claim.item.getCharges()==1?null:Native950ItemState.copy(claim.item);if(next!=null)next.setCharges(next.getCharges()-1);
        if(claim.at>=100)tx.nextEquipment[claim.at-100]=next;else tx.nextInventory[claim.at]=next;
        if(!p.getControlerManager().processItemTeleport(new WorldTile(destination))||!claim.current(p)||Native950FeatureState.stored(p)!=before||(window!=null&&!current(p,window)))return false;
        if(claim.at<100&&!p.getControlerManager().canDeleteInventoryItem(claim.item.getId(),1))return false;
        if(!claim.current(p)||!staff(p)||Native950FeatureState.stored(p)!=before||(window!=null&&!current(p,window))||node!=null&&!requirements(p,row.key))return false;
        if(!cleanup(p,claim,window,before))return false;
        if(tx.commit().moved==0)return false;after.commit(p);if(node!=null)p.setNativeFairyRingLast(Native950FairyRings.encode(code));
        close(p);if(claim.at>=100)p.getEquipment().refresh(claim.at-100);else p.getInventory().refresh(claim.at);
        p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(new WorldTile(destination));p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
        p.sendMessage(next==null?"As your portable fairy ring runs out of charges, it crumbles to dust.":"You use a charge from your portable fairy ring.");return true;
    }
    /** Shared prepared house entry settles earned history and, for a portable source, its exact charge. */
    static boolean houseTravel(Player p,Source source,View window){
        if(Native950HousingScene.owner(p)==p){p.sendMessage("You are already at your house's fairy ring.");return false;}
        final Native950FeatureState before=Native950FeatureState.stored(p),after=visited(p,before,row("AKP"));if(after==null)return false;
        final Claim charged=source instanceof Claim?(Claim)source:null;
        final Native950Containers.EquipmentChange exchange;
        final Item next;
        if(charged!=null){
            Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
            exchange=c.prepareStateCheck();next=charged.item.getCharges()==1?null:Native950ItemState.copy(charged.item);
            if(next!=null)next.setCharges(next.getCharges()-1);
            if(charged.at>=100)exchange.nextEquipment[charged.at-100]=next;else exchange.nextInventory[charged.at]=next;
            if(charged.at<100&&!p.getControlerManager().canDeleteInventoryItem(charged.item.getId(),1))return false;
        }else{exchange=null;next=null;}
        java.util.function.BooleanSupplier custody=()->source.current(p)&&staff(p)&&Native950HousingTeleports.hasHouseFairyRing(p)&&Native950FeatureState.stored(p)==before;
        if(!custody.getAsBoolean()||(window!=null&&!current(p,window)))return false;
        boolean entered=Native950Housing.enterWithPayment(p,charged!=null,custody,()->window==null||current(p,window),()->{
            if(exchange!=null&&exchange.commit().moved==0)return false;
            after.commit(p);p.setNativeFairyRingLast(Native950FairyRings.encode("AKP"));return true;
        });
        if(!entered)return false;close(p);
        if(charged!=null){if(charged.at>=100)p.getEquipment().refresh(charged.at-100);else p.getInventory().refresh(charged.at);
            p.sendMessage(next==null?"As your portable fairy ring runs out of charges, it crumbles to dust.":"You use a charge from your portable fairy ring.");}
        return true;
    }
    /** Activates one selected stack member and preserves every other item, including a full backpack refusal. */
    static boolean activate(Player p,int at,int inactive,int active){
        if(p==null||busy(p))return false;Object token=new Object();p.getTemporaryAttributtes().put(BUSY,token);
        try{return activateUnlocked(p,at,inactive,active);}finally{if(p.getTemporaryAttributtes().get(BUSY)==token)p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean activateUnlocked(Player p,int at,int inactive,int active){
        Item source=item(p,at);if(!ready(p)||at<0||at>=28||source==null||source.getId()!=inactive||!Native950ItemState.capture(source).isEmpty())return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;Item output=new Item(active,1);output.setCharges(10);output.setAttributes(new java.util.concurrent.ConcurrentHashMap<>());
        Native950Containers.EquipmentChange tx=c.prepareItemExchange(new int[]{at},new int[]{inactive},new int[]{1},new Item[]{output});if(tx.result.moved==0)return false;
        WorldTile origin=new WorldTile(p);Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
        if(!p.getControlerManager().canDeleteInventoryItem(inactive,1)||!p.getControlerManager().canAddInventoryItem(active,1))return false;
        if(!ready(p)||item(p,at)!=source||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!origin.matches(p)||tx.commit().moved==0)return false;p.getInventory().refresh();p.sendMessage("You activate the "+Native950Production.name(active).toLowerCase(Locale.ROOT)+".");return true;
    }
    public static boolean worn(Player p,int slot,int id,String option){if(id!=Native950InventionSupportDevices.FAIRY||!Native950InventionSupportDevices.handlesItem(id,option))return false;
        Item item=p.getEquipment().getItem(slot);if(item==null||item.getId()!=id)return true;
        if("Check charges".equalsIgnoreCase(option))p.sendMessage("Your portable fairy ring has "+item.getCharges()+" charges left.");
        else if("Teleport to Zanaris".equalsIgnoreCase(option))travel(p,slot+100,"AIP");else open(p,slot+100);return true;
    }
    static void cancelDropdown(Player p,View v){v.dropdown=false;send(p,Native950Packets.runClientScript(10444));}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(Native950InventionScreens.isOpen(p,FACE)){if(v.dropdown)cancelDropdown(p,v);send(p,Native950Packets.runClientScript(15519,0));send(p,Native950Packets.runClientScript(15520));}Native950InventionScreens.closeCentral(p,FACE);}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v,true);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){Native950FairyRings.verifyCacheBindings();Native950QuestPinFile.verify("/native950/fairy-ring-ui-950.properties");}
}
