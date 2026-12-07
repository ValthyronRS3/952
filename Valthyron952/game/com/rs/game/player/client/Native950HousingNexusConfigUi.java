package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Original1499 configuration. CS20711/20708 edit a draft; only Save owns rune/state custody. */
public final class Native950HousingNexusConfigUi {
    static final int FACE=1499,AVAILABLE=26,ACTIVE=36,SAVE=21,DISCARD=22,CLOSE=39;
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950HousingNexusConfigUi(){}
    private static final class View {
        final WorldObject object;final int placement,item,capacity,tier;
        final Object controller,channel;final WorldTile origin;
        Native950HousingState original;byte[] saved;final List<Integer> draft=new ArrayList<Integer>();int defaultId,settle=2;
        Native950InventionScreens.Central central;
        View(Player p,WorldObject object,Native950HousingState.Furniture placed,Native950HousingCatalog.Furniture def){
            this.object=object;placement=placed.id;item=def.itemId;capacity=Native950HousingCatalog.nexusCapacity(item);tier=capacity==5?1:capacity==10?2:capacity==15?3:4;
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);snapshot(p);
        }
        void snapshot(Player p){original=Native950HousingState.get(p);saved=Native950FeatureState.stored(p).get(Native950HousingState.TAG);reset();}
        void reset(){draft.clear();draft.addAll(Native950HousingTravel.active(original));defaultId=(int)original.counter("nexus_default");}
        boolean dirty(){return defaultId!=original.counter("nexus_default")||!draft.equals(Native950HousingTravel.active(original));}
    }
    private static View view(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof View?(View)value:null;}
    private static boolean owns(Player p,View v){return v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean isOpen(Player p){View v=view(p);return v!=null&&owns(p,v);}
    private static boolean source(Player p,View v){return Native950InventionScreens.live(p)&&!p.isLocked()&&v.origin.matches(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()
        &&Arrays.equals(v.saved,Native950FeatureState.stored(p).get(Native950HousingState.TAG))&&Native950HousingFurniture.ready(p,p,v.object,v.placement);}
    private static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&source(p,v);}
    static boolean open(Player p,Player owner,WorldObject object,int placement,Native950HousingCatalog.Furniture def){
        if(p==null||p!=owner||def==null||Native950HousingCatalog.nexusCapacity(def.itemId)<1||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Native950HousingState.Furniture placed=Native950HousingFurniture.ready(p,p,object);if(placed==null||placed.id!=placement||placed.itemId!=def.itemId)return false;
        verify();View v=new View(p,object,placed,def);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{Native950InventionScreens.Central before=Native950InventionScreens.central(p);p.stopAll();
            if(!source(p,v)||p.getDialogueManager().hasDialogue()||p.getActionManager().getAction()!=null||!Native950InventionScreens.centralFree(p)
                ||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=before)return false;
            Native950InventionScreens.openCentral(p,FACE,660,460);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);publish(p,v,true);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    private static void publish(Player p,View v,boolean initialize){
        Native950ArchaeologyUi.varbit(p,61266,v.tier);Native950ArchaeologyUi.varbit(p,61265,v.dirty()?1:0);Native950ArchaeologyUi.varbit(p,61311,v.defaultId);
        List<Integer> old=Native950HousingTravel.active(v.original);
        for(int i=0;i<43;i++){Native950ArchaeologyUi.varbit(p,61267+i,i<v.draft.size()?v.draft.get(i):0);Native950ArchaeologyUi.varbit(p,61312+i,i<old.size()?old.get(i):0);}
        // Force the complete words: original scripts optimistically change local varps even after a refused action.
        Set<Integer> words=new TreeSet<Integer>();for(int bit=61265;bit<=61354;bit++)words.add(com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(bit).baseVar);for(int word:words)send(p,Native950Packets.varp(word,p.getVarsManager().getValue(word)));
        int furniture=Native950HousingCatalog.furniture(v.item).key;p.getVarsManager().setVar(13524,furniture);send(p,Native950Packets.varp(13524,furniture));
        // The original onOp/drag scripts run first; event masks also enable the ordinary IF_BUTTON/IF_DRAG transport.
        for(int row=1;row<=43;row++){int actor=Native950HousingNexusUi.actor(row);send(p,Native950Packets.interfaceEvents(FACE,AVAILABLE,actor,actor,(4<<18)|(1<<21)|2));}
        for(int row=0;row<=43;row++){int actor=Native950HousingNexusUi.actor(row);send(p,Native950Packets.interfaceEvents(FACE,ACTIVE,actor,actor,(4<<18)|(1<<21)|6));}
        for(int child:new int[]{AVAILABLE,ACTIVE,8,28})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,1<<21));
        for(int child:new int[]{10,SAVE,DISCARD,CLOSE})send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,2));
        if(initialize){send(p,Native950Packets.runClientScript(11,(FACE<<16)|AVAILABLE));send(p,Native950Packets.runClientScript(11,(FACE<<16)|ACTIVE));send(p,Native950Packets.runClientScript(16289));}else{send(p,Native950Packets.runClientScript(16832));send(p,Native950Packets.runClientScript(16290));}
        // Native item renderer in the authored528x40 cost placeholder. The generic renderer's binding here is inferred.
        send(p,Native950Packets.runClientScript(11,(FACE<<16)|19));Item[] bill=bill(v.original,v.draft);int x=0;
        for(Item rune:bill){send(p,Native950Packets.runClientScript(6197,(FACE<<16)|19,36,32,x,4,rune.getId(),rune.getAmount()));x+=44;}
    }
    /** Retained destinations keep their spell activation; removed destinations never refund paid runes. */
    static Item[] bill(Native950HousingState original,List<Integer> draft){
        List<Integer> retained=new ArrayList<Integer>();for(int id:Native950HousingTravel.active(original))if(draft.contains(id))retained.add(id);
        Native950HousingState charged=Native950HousingTravel.ordered(original,retained);Map<Integer,Integer> totals=new TreeMap<Integer,Integer>();
        for(int id:draft)if(!retained.contains(id)){
            Native950HousingTravel.Destination d=Native950HousingTravel.destination(id);for(Item rune:Native950HousingTravel.charge(charged,d))totals.put(rune.getId(),totals.getOrDefault(rune.getId(),0)+rune.getAmount());
            retained.add(id);charged=Native950HousingTravel.ordered(charged,retained);
        }
        Item[] result=new Item[totals.size()];int i=0;for(Map.Entry<Integer,Integer> e:totals.entrySet())result[i++]=new Item(e.getKey(),e.getValue());return result;
    }
    private static String gates(Player p,View v){for(int id:v.draft)if(v.original.counter("nexus_"+id)==0){String reason=Native950HousingTravel.nexusGate(p,Native950HousingTravel.destination(id),true);if(reason!=null)return reason;}return null;}
    private static void add(Player p,View v,int id,int position){
        Native950HousingTravel.Destination d=Native950HousingTravel.destination(id);if(d==null||v.draft.contains(id)||v.draft.size()>=v.capacity)return;
        String reason=Native950HousingTravel.nexusGate(p,d,true);if(reason!=null){p.sendMessage(reason);return;}
        if(position<0||position>=v.capacity||position>v.draft.size())position=v.draft.size();v.draft.add(position,id);
    }
    private static void remove(View v,int index){if(index<0||index>=Math.min(v.capacity,v.draft.size()))return;int id=v.draft.remove(index);if(v.defaultId==id)v.defaultId=0;}
    private static void move(View v,int from,int to){if(from<0||from>=Math.min(v.capacity,v.draft.size()))return;
        // CS10164: a blank/outside drop means the final visible occupied slot, not an invented additional slot.
        if(to<0||to>=v.capacity)to=Math.min(v.capacity,v.draft.size())-1;if(to>=v.draft.size())to=v.draft.size()-1;
        if(to<0)return;Integer id=v.draft.remove(from);v.draft.add(to,id);
    }
    private static void save(Player p,View v){
        if(!v.dirty())return;String reason=gates(p,v);if(reason!=null){p.sendMessage(reason);return;}
        final Native950HousingState after=Native950HousingTravel.ordered(v.original,v.draft).withCounter("nexus_default",v.defaultId);
        if(Native950Housing.commitConfiguration(p,v.original,after,bill(v.original,v.draft),()->current(p,v)&&gates(p,v)==null)){
            v.snapshot(p);p.sendMessage("Nexus configuration saved.");
        }
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}
        if(!current(p,v)){close(p);return true;}if(a.itemId()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int child=a.componentId(),slot=child==AVAILABLE||child==ACTIVE?Native950HousingNexusUi.row(a.slot()):a.slot(),op=a.option();boolean row=child==AVAILABLE&&op==1&&slot>=1&&slot<=43||child==ACTIVE&&(op==1||op==2)&&slot>=0&&slot<Math.min(v.capacity,v.draft.size());
        boolean control=(child==10||child==SAVE||child==DISCARD||child==CLOSE)&&op==1&&slot==-1;if(!row&&!control){publish(p,v,false);return true;}
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            boolean ok=p.getControlerManager().processButtonClick(FACE,child,a.slot(),-1,op==2?PacketRepository.ACTION_BUTTON2_PACKET:PacketRepository.ACTION_BUTTON1_PACKET);
            if(!current(p,v)){close(p);return true;}if(!ok){publish(p,v,false);return true;}
            if(child==CLOSE){close(p);return true;}if(child==AVAILABLE)add(p,v,slot,43);else if(child==ACTIVE){if(op==2)v.defaultId=v.draft.get(slot);else remove(v,slot);}
            else if(child==10)v.defaultId=0;else if(child==DISCARD)v.reset();else if(child==SAVE)save(p,v);
            if(current(p,v))publish(p,v,false);else close(p);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean drag(Player p,Native950Actions.DragAction a){if(a.sourceInterfaceId()!=FACE&&a.targetInterfaceId()!=FACE)return false;View v=view(p);if(v==null)return true;if(!current(p,v)){close(p);return true;}
        if(p.getTemporaryAttributtes().containsKey(BUSY))return true;p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(a.sourceInterfaceId()!=FACE||a.targetInterfaceId()!=FACE||a.sourceItemId()!=-1||a.targetItemId()!=-1)return true;
            int source=a.sourceComponentId(),target=a.targetComponentId(),from=Native950HousingNexusUi.row(a.sourceSlot()),to=a.targetSlot()==-1?-1:Native950HousingNexusUi.row(a.targetSlot());
            if(to==-1&&a.targetSlot()!=-1)return true;
            if(source==AVAILABLE&&from>=1&&from<=43&&!v.draft.contains(from)){if(target==ACTIVE&&(to==-1||to==43||to>=0&&to<v.capacity))add(p,v,from,to);}
            else if(source==ACTIVE&&from>=0&&from<Math.min(v.capacity,v.draft.size())){
                if(target==ACTIVE&&(to==-1||to==43||to>=0&&to<v.capacity))move(v,from,to);
                else if(target==AVAILABLE&&(to==-1||to>=1&&to<=43)||target==28&&to==-1)remove(v,from);
                else if(target==8&&to==-1)v.defaultId=v.draft.get(from);
            }
            return true;
        }finally{if(current(p,v))publish(p,v,false);else close(p);p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)publish(p,v,true);}
    static void verify(){Native950QuestPinFile.verify("/native950/housing-nexus-config-ui-950.properties");}
}
