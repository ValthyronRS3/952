package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950HousingActions;
import com.rs.network.protocol.modern950.Native950HousingPackets;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/** Current housing catalog, storage and workbench; native mouse preview commits only an admitted selection.
 * Bindings are independently extracted by tools/generate_950_housing_ui.py from the paired client/cache.
 * Sorting, searching, scrolling and preview rotation stay in the original client scripts. The server
 * owns item custody, room identities, all placement/collision/resource validation and persistence.
 */
public final class Native950HousingUi {
    private static final String KEY="native950.housing.ui";
    public static final int CONTROLS=1665,CATALOG=1512,CONSTRUCTION=1516,STORAGE=1518;
    private static Object verified;
    private Native950HousingUi() { }
    private static final class View {
        Player owner; boolean building,rooms,stairs,withdrawNotes,collapsed; int face,selected,moveId,quantity=1,category=63;
        int pendingItem=-1,pendingSlot=-1;long pendingRevision;boolean pendingDeposit;
        WorldObject station;
    }
    private static View view(Player p,boolean create){Object v=p.getTemporaryAttributtes().get(KEY);if(v instanceof View)return (View)v;if(!create)return null;View n=new View();p.getTemporaryAttributtes().put(KEY,n);return n;}
    private static boolean connected(Player p){return p!=null&&p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean valid(Player p){return connected(p)&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked();}
    private static boolean mounted(Player p,int face){return p.getInterfaceManager().containsInterface(face);}
    private static void send(Player p,Native950Packets.Packet packet){if(connected(p))p.getRealChannel().write(packet);}
    private static void script(Player p,int id,Object...args){send(p,Native950Packets.runClientScript(id,args));}
    private static void flush(Player p){if(connected(p))p.getRealChannel().flush();}
    private static void events(Player p,int face,int child,int lo,int hi,int mask){send(p,Native950Packets.interfaceEvents(face,child,lo,hi,mask));}
    private static void mount(Player p,int face,int host,int wrapper){send(p,Native950Packets.openSub(1477,host,face,true));p.getInterfaceManager().registerNativeOpen(face,1477,host);send(p,Native950Packets.hideInterface(1477,wrapper,false));}
    private static void unmount(Player p,int face,int host,int wrapper){if(p.getInterfaceManager().getInterfaceParentId(face)!=(1477<<16|host))return;send(p,Native950Packets.closeSub(1477,host));p.getInterfaceManager().unregisterNativeOpen(face);send(p,Native950Packets.hideInterface(1477,wrapper,true));}
    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Housing UI requires the paired 950 cache");
        if(verified==Cache.STORE)return;
        try(InputStream in=Native950HousingUi.class.getResourceAsStream("/native950/housing-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing housing UI manifest");Properties pins=new Properties();pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] n=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(n[0])].getFile(Integer.parseInt(n[1]),Integer.parseInt(n[2]));
                if(raw==null)throw new IllegalStateException("Missing housing UI asset "+key);StringBuilder sha=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(sha.toString()))throw new IllegalStateException("Changed housing UI asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Unverified housing UI",e);}
        verified=Cache.STORE;
    }
    /** Retail tutorial stages gate the catalog to its tutorial chair/room until completion. */
    static int tutorialFlag(int stage){return Native950HousingTutorial.nativeStage(stage);}
    private static Native950HousingState displayState(Player p,View v){return Native950Homesteads.inside(p)&&Native950Homesteads.plot(p)>=0?Native950Homesteads.house(p):Native950HousingState.get(v.owner==null?p:v.owner);}
    private static void initial(Player p,View v){
        Native950HousingState s=displayState(p,v);publishSettings(p);
        send(p,Native950Packets.varbitLarge(61434,tutorialFlag(Native950HousingState.get(p).tutorialStage)));
        send(p,Native950Packets.varp(12904,63|(127<<6)));
        send(p,Native950Packets.varp(12905,1));send(p,Native950Packets.varp(12906,0));send(p,Native950Packets.varp(12907,1));
        v.rooms=false;v.selected=0;v.moveId=0;v.quantity=1;v.stairs=false;v.category=63;
    }
    public static void enter(Player p,Player owner,boolean building){
        Native950HousingConfirmUi.close(p);
        if(!connected(p))return;verifyCacheBindings();View v=view(p,true);stopPreview(p,v);closeWindow(p,v);
        v.owner=owner;v.building=building&&owner==p;initial(p,v);
        // Varp12914 drives the doorway/staircase multi-locs (white build-mode hotspots) and the client's build-mode keys.
        send(p,Native950Packets.varp(Native950HousingScene.BUILD_VARP,v.building?1:0));
        boolean estate=Native950Homesteads.inside(p)&&Native950Homesteads.plot(p)<0;
        send(p,Native950Packets.varp(12902,estate?0:1<<26));
        if(estate){send(p,Native950Packets.varcString(8434,Native950Homesteads.sceneName(p)));String[] names=new String[5];Arrays.fill(names,"");for(Map.Entry<String,Integer> member:Native950Homesteads.sceneMembers(p).entrySet())if(member.getValue()>=1&&member.getValue()<=5)names[member.getValue()-1]=Native950FriendsChat.display(member.getKey());for(int i=0;i<5;i++)send(p,Native950Packets.varcString(8435+i,names[i]));}
        mount(p,CONTROLS,291,289);
        for(int child:new int[]{22,24,26,28,30,32,37,39})events(p,CONTROLS,child,-1,-1,6);
        events(p,CONTROLS,4,0,7,2);
        for(int child:new int[]{10,11,12,14,15})send(p,Native950Packets.hideInterface(CONTROLS,child,owner!=p));
        refresh(p);script(p,20721,0);script(p,1364);
        script(p,8862,17,1);script(p,8310,17);
        if(v.building)openCatalog(p,v);flush(p);
    }
    /** CS20805/14328 intentionally suppress category clicks at native tutorial stages30/40/45.
     * Retail supplies the lesson category through12904; child5/20744 mirrors it into varc8423
     * and redraws either DB370 furniture or DB369 room shapes. Never leave the server selection
     * type on Rooms while the client is still displaying the tutorial chair. */
    private static boolean tutorialCategory(Player p,View v,boolean opening){
        int stage=Native950HousingState.get(p).tutorialStage;
        if(stage<6||stage>=11)return false;
        int category=stage>=9?62:63;v.rooms=category==62;
        if(opening||v.category!=category){v.category=category;send(p,Native950Packets.varp(12904,category|(127<<6)));if(mounted(p,CATALOG))script(p,20744);}
        return true;
    }
    private static void openCatalog(Player p,View v){
        if(!Native950Housing.building(p))return;closeWindow(p,v);if(Native950HousingState.get(p).counter("ui_expand")==1)v.collapsed=false;send(p,Native950Packets.varbitSmall(61229,v.collapsed?1:0));v.face=CATALOG;tutorialCategory(p,v,true);mount(p,CATALOG,639,637);
        events(p,CATALOG,12,0,127,2);events(p,CATALOG,16,0,1023,2);
        for(int c:new int[]{14,25,28})events(p,CATALOG,c,-1,-1,2);
        script(p,20729);script(p,1364);flush(p);
    }
    public static boolean openStorage(Player p){
        if(!valid(p))return false;verifyCacheBindings();View v=view(p,true);closeWindow(p,v);v.owner=p;initial(p,v);v.face=STORAGE;
        publishStorage(p,p);send(p,Native950Packets.varp(160,v.withdrawNotes?1:0));mount(p,STORAGE,727,725);
        events(p,STORAGE,9,0,127,2);events(p,STORAGE,12,0,1023,1086);
        events(p,STORAGE,18,0,27,1086);
        for(int c:new int[]{26,30,32})events(p,STORAGE,c,-1,-1,2);
        script(p,20821);script(p,20835,STORAGE<<16|16);script(p,1364);flush(p);return true;
    }
    public static boolean openConstruction(Player p,WorldObject station){
        if(!valid(p)||!Native950Construction.inReach(p,station))return false;
        if(Native950ConstructionProteans.request(p,station))return true;
        return openFurniture(p,station);
    }
    static boolean openFurniture(Player p,WorldObject station){
        if(!valid(p)||!Native950Construction.inReach(p,station))return false;
        verifyCacheBindings();View v=view(p,true);closeWindow(p,v);v.owner=p;initial(p,v);v.station=station;v.face=CONSTRUCTION;
        if(Native950HousingState.get(p).tutorialStage<11)v.selected=261;
        else for(Native950Production.Recipe r:Native950Construction.recipes())if(r.produced().length>0&&Native950ConstructionMaterials.refusal(p,r)==null){Native950HousingCatalog.Furniture f=Native950HousingCatalog.furniture(r.produced()[0].getId());if(f!=null){v.selected=f.key;break;}}
        send(p,Native950Packets.varbitLarge(61213,v.selected));
        mount(p,CONSTRUCTION,727,725);events(p,CONSTRUCTION,10,0,127,2);events(p,CONSTRUCTION,25,0,1023,2);
        events(p,CONSTRUCTION,40,0,9999,2);for(int c:new int[]{23,34})events(p,CONSTRUCTION,c,-1,-1,2);
        script(p,20757);script(p,1364);flush(p);return true;
    }
    public static void refresh(Player p){
        View v=view(p,false);if(v==null||!connected(p))return;Player owner=v.owner==null?p:v.owner;Native950HousingState s=displayState(p,v);
        send(p,Native950Packets.varbitLarge(61434,tutorialFlag(Native950HousingState.get(p).tutorialStage)));
        send(p,Native950Packets.varc(8430,s.rooms().size()));send(p,Native950Packets.varc(8431,s.furniture().size()));
        int level=Native950Homesteads.inside(p)?Native950Homesteads.sceneConstructionLevel(p):Native950Housing.level(owner);send(p,Native950Packets.varc(8432,Native950HousingCatalog.roomLimit(level)));send(p,Native950Packets.varc(8433,Native950HousingCatalog.furnitureLimit(level)));
        if(v.face==CATALOG&&mounted(p,CATALOG))tutorialCategory(p,v,false);
        publishStorage(p,s);flush(p);
    }
    private static void publishStorage(Player p,Player owner){publishStorage(p,Native950HousingState.get(owner));}
    private static void publishStorage(Player p,Native950HousingState state){int[] ids=new int[750],amounts=new int[750];Arrays.fill(ids,-1);int i=0;for(Map.Entry<Integer,Integer> e:state.storage().entrySet()){if(i>=750)throw new IllegalStateException("Furniture storage overflow");ids[i]=e.getKey();amounts[i++]=e.getValue();}send(p,Native950Packets.inventoryFull(1004,false,ids,amounts));}
    private static void stopPreview(Player p,View v){
        if(connected(p)){send(p,Native950HousingPackets.clear());send(p,Native950HousingPackets.setup(false,0,0,0,0,0,0,0));script(p,20776,0);if(mounted(p,CONTROLS))script(p,20721,0);}
        v.selected=0;v.moveId=0;
    }
    private static void closeWindow(Player p,View v){
        cancelCount(p,v);unmount(p,CATALOG,639,637);unmount(p,CONSTRUCTION,727,725);unmount(p,STORAGE,727,725);v.face=0;v.station=null;
    }
    public static void close(Player p){Native950HousingConfirmUi.close(p);View v=view(p,false);if(v==null)return;stopPreview(p,v);closeWindow(p,v);unmount(p,CONTROLS,291,289);send(p,Native950Packets.varp(Native950HousingScene.BUILD_VARP,0));p.getTemporaryAttributtes().remove(KEY);script(p,1364);flush(p);}
    /** Escape closes only this view/prompt; the house and its control tab remain alive. */
    public static boolean closeModal(Player p){if(Native950HousingConfirmUi.closeModal(p))return true;View v=view(p,false);if(v==null)return false;if(v.pendingItem!=-1){cancelCount(p,v);flush(p);return true;}if(v.face==0)return false;stopPreview(p,v);closeWindow(p,v);script(p,1364);flush(p);return true;}
    /** Walking away closes station windows. Alt-walking while building retains the native preview. */
    public static void walking(Player p){Native950HousingConfirmUi.close(p);View v=view(p,false);if(v!=null&&(v.face==STORAGE||v.face==CONSTRUCTION)){closeWindow(p,v);script(p,1364);flush(p);}}
    /** Core incoming IF_BUTTON routing. Client filter/search events have no server-side economic effect. */
    public static boolean process(Player p,int face,int child,int slot,int item,int option){
        if(Native950HousingConfirmUi.button(p,face,child,slot,item,option))return true;
        if(face!=CONTROLS&&face!=CATALOG&&face!=CONSTRUCTION&&face!=STORAGE)return false;
        View v=view(p,false);if(v==null||!valid(p)||!mounted(p,face)||Native950HousingConfirmUi.pending(p))return true;
        if(face==CONTROLS){
            if(child==24||child==37){if(v.owner!=p||!Native950HousingPortals.exitTo(p,Native950HousingPortals.defaultExit(p),false))Native950Housing.leave(p);return true;}
            if(v.owner!=p)return true;
            // Transcript (There's No Place Like Home...): only Remove Furniture and Leave House work while clearing the junk.
            if(Native950HousingState.get(p).tutorialStage==2&&child!=26&&child!=28){p.sendMessage("You can't do that now.");return true;}
            if(child==22){Native950Housing.expel(p);return true;}
            if(child==30){Native950Housing.buildMode(p,!Native950Housing.building(p));return true;}
            if(child==28){if(option==2&&v.moveId>0){if(v.rooms){confirmRemove(p,v.moveId);return true;}else Native950Housing.removeFurniture(p,v.moveId);}stopPreview(p,v);flush(p);return true;}
            if(child==26){stopPreview(p,v);Native950Housing.toggleRemoving(p);flush(p);return true;}
            if(child==39){roomMenu(p);return true;}
            if(child==32){stopPreview(p,v);p.getInterfaceManager().openNative950HousingSettings();return true;}
            return true;
        }
        if(v.face!=face)return true;
        if(child==(face==CATALOG?25:face==CONSTRUCTION?34:26)){stopPreview(p,v);closeWindow(p,v);script(p,1364);flush(p);return true;}
        if(face==CATALOG){
            if(!Native950Housing.building(p))return true;
            if(child==12&&option==1){if(tutorialCategory(p,v,false)){flush(p);return true;}if(slot==62){v.rooms=true;v.category=62;}else if(slot>=0&&slot<=63){v.rooms=false;v.category=slot;}return true;}
            if(child==28&&option==1){v.collapsed=!v.collapsed;return true;}
            if(child==14&&option==1){v.stairs=!v.stairs;send(p,Native950Packets.varbitLarge(61216,v.stairs?1:0));flush(p);return true;}
            if(child==16&&option==1){if(v.rooms)selectRoom(p,slot,0);else selectFurniture(p,slot,0,item);return true;}
            return true;
        }
        if(face==STORAGE){
            if(child==30&&option==1){Native950Housing.depositAll(p);refresh(p);return true;}
            if(child==32&&option==1){v.withdrawNotes=!v.withdrawNotes;send(p,Native950Packets.varp(160,v.withdrawNotes?1:0));flush(p);return true;}
            if(child==12){Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(slot);if(f==null||item!=-1&&item!=f.itemId)return true;int q=quantity(option);if(q==-1)requestCount(p,v,f.itemId,-1,false);else if(q>0){Native950Housing.withdraw(p,f.itemId,q,v.withdrawNotes);refresh(p);}return true;}
            if(child==18){if(slot<0||slot>=28)return true;Item held=p.getInventory().getItem(slot);if(held==null||item!=-1&&held.getId()!=item)return true;int q=quantity(option);if(q==-1)requestCount(p,v,held.getId(),slot,true);else if(q>0){Native950Housing.deposit(p,slot,held.getId(),Math.min(q,held.getAmount()));refresh(p);}return true;}
            return true;
        }
        if(v.station==null||!Native950Construction.inReach(p,v.station)){closeWindow(p,v);flush(p);return true;}
        if(child==10&&option==1){v.selected=0;return true;}
        if(child==25&&option==1){Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(slot);if(f!=null&&(item==-1||item==f.itemId)){v.selected=slot;v.quantity=1;send(p,Native950Packets.varp(12907,1));flush(p);}return true;}
        if(child==40&&option==1&&slot>=0&&slot<10000){v.quantity=slot+1;send(p,Native950Packets.varp(12907,v.quantity));flush(p);return true;}
        if(child==23&&option==1){Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(v.selected);if(f==null){p.sendMessage("Select the furniture you want to construct first.");return true;}
            if(f.itemId==Native950HousingTutorial.CHAIR&&Native950HousingTutorial.handlesStation(p,v.station)){WorldObject station=v.station;closeWindow(p,v);Native950HousingTutorial.station(p,station);flush(p);return true;}
            for(Native950Production.Recipe r:Native950Construction.recipes())if(r.produced().length>0&&r.produced()[0].getId()==f.itemId){WorldObject station=v.station;int qty=v.quantity;closeWindow(p,v);Native950Construction.start(p,station,r,qty);break;}
            flush(p);return true;
        }
        return true;
    }
    private static int quantity(int op){return op==1?1:op==2?5:op==3?10:op==4?Integer.MAX_VALUE:op==5?-1:0;}
    private static void requestCount(Player p,View v,int item,int slot,boolean deposit){if(v.pendingItem!=-1)return;Native950QuantityInput.verify();v.pendingItem=item;v.pendingSlot=slot;v.pendingDeposit=deposit;v.pendingRevision=Native950HousingState.get(p).revision;
        send(p,Native950Packets.openSub(1477,750,1418,true));send(p,Native950Packets.openSub(1418,2,1469,true));send(p,Native950Packets.hideInterface(1477,748,false));script(p,17396,deposit?"How many furniture items would you like to deposit?":"How many furniture items would you like to withdraw?");flush(p);}
    private static void cancelCount(Player p,View v){if(v.pendingItem==-1)return;v.pendingItem=-1;send(p,Native950Packets.closeSub(1477,750));send(p,Native950Packets.hideInterface(1477,748,true));}
    public static boolean count(Player p,long count){View v=view(p,false);if(v==null||v.pendingItem==-1)return false;int item=v.pendingItem,slot=v.pendingSlot;boolean deposit=v.pendingDeposit;long revision=v.pendingRevision;cancelCount(p,v);
        if(valid(p)&&v.face==STORAGE&&mounted(p,STORAGE)&&count>0&&count<=Integer.MAX_VALUE&&Native950HousingState.get(p).revision==revision){if(deposit){Item held=p.getInventory().getItem(slot);if(held!=null&&held.getId()==item)Native950Housing.deposit(p,slot,item,(int)Math.min(count,held.getAmount()));}else Native950Housing.withdraw(p,item,(int)count,v.withdrawNotes);}refresh(p);flush(p);return true;}
    public static boolean selectFurniture(Player p,int key,int moveId,int claimedItem){
        View v=view(p,false);Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(key);
        if(v==null||f==null||!valid(p)||!Native950Housing.building(p)||Native950HousingConfirmUi.pending(p)||claimedItem!=-1&&claimedItem!=f.itemId)return false;
        Native950HousingState state=Native950HousingState.get(p);
        if(moveId==0&&state.stored(f.itemId)<1){p.sendMessage("Deposit this furniture in furniture storage before placing it.");return false;}
        if(moveId>0&&(state.furniture(moveId)==null||state.furniture(moveId).itemId!=f.itemId))return false;
        stopPreview(p,v);v.rooms=false;v.selected=key;v.moveId=moveId;previewSetup(p,v,0);
        send(p,Native950HousingPackets.object(f.objectId,f.shape,0,0,0));script(p,20776,1);script(p,20721,1);if(Native950HousingState.get(p).counter("ui_hide")==1)collapse(p,v);flush(p);return true;
    }
    public static boolean selectRoom(final Player p,final int kind,final int moveId){
        final View v=view(p,false);Native950HousingCatalog.Room r=Native950HousingCatalog.room(kind);
        if(v==null||r==null||!valid(p)||!Native950Housing.building(p)||Native950HousingConfirmUi.pending(p))return false;
        if(moveId>0||Native950HousingConfirmUi.suppressed(p))return beginRoom(p,kind,moveId);
        final boolean stairs=v.stairs;stopPreview(p,v);flush(p);
        return Native950HousingConfirmUi.open(p,true,Native950HousingConfirmUi.BUILD,
            ()->view(p,false)==v&&v.stairs==stairs&&v.owner==p&&mounted(p,CONTROLS),()->beginRoom(p,kind,0));
    }
    private static boolean beginRoom(Player p,int kind,int moveId){
        View v=view(p,false);Native950HousingCatalog.Room r=Native950HousingCatalog.room(kind);if(v==null||r==null||!valid(p)||!Native950Housing.building(p))return false;
        if(moveId>0){Native950HousingState.Room old=Native950HousingState.get(p).room(moveId);if(old==null||old.kind!=kind)return false;}
        boolean stairs=v.stairs;stopPreview(p,v);v.rooms=true;v.selected=kind;v.moveId=moveId;v.stairs=stairs;
        List<WorldObject> preview=Native950HousingScene.previewRoom(p,kind,stairs);if(preview.isEmpty()){v.selected=0;p.sendMessage("This room's preview is unavailable.");return false;}
        previewSetup(p,v,0);for(WorldObject o:preview)send(p,Native950HousingPackets.object(o.getId(),o.getType(),o.getRotation(),o.getX(),o.getY()));
        send(p,Native950Packets.varp(12909,kind));script(p,20776,1);script(p,20721,1);flush(p);return true;
    }
    private static void previewSetup(Player p,View v,int rotation){int bx=Native950HousingScene.baseX(p),by=Native950HousingScene.baseY(p),plane=p.getPlane();
        int min=plane<<28|bx<<14|by,max=plane<<28|(bx+47)<<14|by+47;
        send(p,Native950Packets.varp(12917,min));send(p,Native950Packets.varp(12918,max));send(p,Native950Packets.varp(12919,-1));send(p,Native950Packets.varp(12920,-1));
        send(p,Native950Packets.varp(12903,0));send(p,Native950HousingPackets.setup(true,bx,by,plane,bx+47,by+47,plane,rotation));
    }
    /** This opcode carries no item ID. Never accept it without a live owner selection and mount. */
    public static boolean activePlacement(Player p){View v=p==null?null:view(p,false);return v!=null&&v.selected!=0&&valid(p)&&mounted(p,CONTROLS)&&Native950Housing.building(p)&&!Native950HousingConfirmUi.pending(p);}
    public static void place(Player p,Native950HousingActions.Placement a){if(a==null||!activePlacement(p))return;View v=view(p,false);
        // A viewport click also produces WALK. Cancel even rejected placements before world movement;
        // the per-batch input gate handles the reverse order without treating the WALK modifier as native Alt.
        p.resetWalkSteps();p.setRouteEvent(null);if(a.plane!=p.getPlane())return;
        // Opcode128 reports the preview's centre, not the southwest save coordinate.
        // Convert before collision/resource checks so the admitted footprint is the one shown.
        int[] offset;
        if(v.rooms)offset=Native950HousingPlacement.roomOffset(v.selected,displayState(p,v).style,v.stairs,a.rotation);
        else {Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(v.selected);if(f==null)return;offset=Native950HousingPlacement.furnitureOffset(f,a.rotation);}
        int x=a.x-Native950HousingScene.baseX(p)-offset[0],y=a.y-Native950HousingScene.baseY(p)-offset[1];if(x<0||y<0||x>=48||y>=48)return;
        boolean success=false;
        if(v.rooms){
            {final Native950Housing.RoomBuild plan=v.moveId>0?Native950Housing.prepareRoomMove(p,v.moveId,x,y,a.plane,a.rotation):Native950Housing.prepareRoom(p,v.selected,x,y,a.plane,a.rotation,v.stairs);
                if(plan==null)return;
                if(plan.displaced>0){stopPreview(p,v);flush(p);
                    final java.util.function.BooleanSupplier guard=()->view(p,false)==v&&v.owner==p&&mounted(p,CONTROLS)&&v.selected==0&&Native950Housing.building(p);
                    Native950HousingConfirmUi.open(p,false,Native950HousingConfirmUi.DISPLACE,guard,()->{plan.commit(p,guard);refresh(p);flush(p);});return;
                }
                success=plan.commit(p,()->view(p,false)==v&&v.owner==p&&mounted(p,CONTROLS)&&Native950Housing.building(p));
            }
        }
        else {Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(v.selected);if(f!=null)success=v.moveId>0?Native950Housing.moveFurniture(p,v.moveId,x,y,a.plane,a.rotation):Native950Housing.placeFurniture(p,f.itemId,x,y,a.plane,a.rotation);}
        if(success){int selected=v.selected;boolean repeat=!v.rooms&&v.moveId==0&&Native950HousingState.get(p).counter("ui_no_repeat")==0;stopPreview(p,v);refresh(p);Native950HousingCatalog.Furniture f=Native950HousingCatalog.furnitureByKey(selected);if(repeat&&f!=null&&Native950HousingState.get(p).stored(f.itemId)>0)selectFurniture(p,selected,0,-1);}flush(p);
    }
    private static void collapse(Player p,View v){if(v.face==CATALOG&&!v.collapsed){script(p,20736,0);v.collapsed=true;}}
    /** Checkbox rows are native category34 shifted by15, with exact DB31 setting ordinals. */
    public static boolean setting(Player p,int slot){
        if(slot!=12544&&slot!=12546&&slot!=12547&&slot!=12548)return false;
        if(!valid(p))return true;verifyCacheBindings();Native950HousingState s=Native950HousingState.get(p);
        if(slot==12544)Native950Housing.access(p,s.access==2?0:2);
        else {String key=slot==12546?"ui_hide":slot==12547?"ui_no_repeat":"ui_expand";Native950Housing.commit(p,s,s.withCounter(key,s.counter(key)==0?1:0),new Item[0],new Item[0],false);}
        publishSettings(p);Native950GameSettings.refreshPage(p);flush(p);return true;
    }
    public static boolean portalArrival(Player p){return Native950HousingState.get(p).counter("teleport_portal")==1;}
    public static boolean arrivalSetting(Player p,int value){
        if(!valid(p)||value<0||value>1)return false;Native950HousingState before=Native950HousingState.get(p);
        if(before.counter("teleport_portal")!=value&&!Native950Housing.commit(p,before,before.withCounter("teleport_portal",value),new Item[0],new Item[0],false))return false;
        publishSettings(p);
        // Selection already updated the native list. A whole-page2929 rebuild in this same
        // network batch reads the old client varbit and restores the previous choice until
        // reopening. Native5181/7909 takes the committed value explicitly, selects without
        // emitting another change event, and leaves the other settings controls intact.
        if(p.getInterfaceManager().getInterfaceParentId(365)==(1448<<16|3))
            script(p,5181,365<<16|19,12545,41743,0,value);
        flush(p);return true;
    }
    public static void publishSettings(Player p){Native950HousingState s=Native950HousingState.get(p);send(p,Native950Packets.varbitSmall(1552,portalArrival(p)?1:0));send(p,Native950Packets.varbitSmall(61197,s.access==2?1:0));send(p,Native950Packets.varbitSmall(61095,s.counter("ui_hide")!=0?1:0));send(p,Native950Packets.varbitSmall(61096,s.counter("ui_no_repeat")!=0?1:0));send(p,Native950Packets.varbitSmall(61097,s.counter("ui_expand")!=0?1:0));}
    private static Native950ProductionMenu.Choice choice(String label,Runnable action){return new Native950ProductionMenu.Choice(label,action);}
    private static void menu(Player p,String title,List<Native950ProductionMenu.Choice> choices){Native950ProductionMenu m=p.getInterfaceManager().getNative950ProductionMenu();if(m!=null)m.openChoices(title,choices);}
    public static void furnitureMenu(final Player p,final boolean remove){
        if(!Native950Housing.building(p))return;List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        for(final Native950HousingState.Furniture f:Native950HousingState.get(p).furniture()){Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);if(d==null)continue;
            list.add(choice((remove?"Store ":"Move ")+d.name+" ("+f.x+", "+f.y+", floor "+f.z+")",()->{if(remove)Native950Housing.removeFurniture(p,f.id);else selectFurniture(p,d.key,f.id,-1);refresh(p);}));}
        if(list.isEmpty())p.sendMessage("There is no placed furniture to "+(remove?"store.":"move."));else menu(p,remove?"Return furniture to storage":"Move furniture",list);
    }
    public static void roomMenu(final Player p){
        if(!Native950Housing.building(p)){p.sendMessage("Turn on build mode to edit rooms.");return;}final Native950HousingState.Room r=Native950Housing.roomAt(Native950HousingState.get(p),Native950HousingScene.localX(p),Native950HousingScene.localY(p),p.getPlane());
        if(r==null){p.sendMessage("Stand inside the room you want to edit.");return;}editRoom(p,r.id);
    }
    /** House Controls > Edit Current Room (wiki Build mode: move the room you stand in, edit its floor). */
    public static void editRoom(final Player p,int id){if(!Native950Housing.building(p))return;final Native950HousingState.Room r=Native950HousingState.get(p).room(id);if(r==null)return;List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        list.add(choice("Move this room",()->selectRoom(p,r.kind,r.id)));
        list.add(choice("Edit this room's floor",()->Native950HousingCosmetics.floorMenu(p,r.id)));
        list.add(choice("Remove this room",()->confirmRemove(p,r.id)));
        String[] sides={"South","East","North","West"};for(int i=0;i<4;i++){final int edge=i;if(Native950Housing.hasDoorway(r,edge))list.add(choice("Edit the "+sides[(i-r.rotation+4)&3].toLowerCase(Locale.ROOT)+" doorway",()->editDoorway(p,r.id,edge)));}
        menu(p,"Edit current room",list);
    }
    static void confirmRemove(final Player p,final int id){final View v=view(p,false);
        if(v==null||v.owner!=p||!valid(p)||!Native950Housing.building(p)||Native950HousingState.get(p).room(id)==null)return;
        stopPreview(p,v);flush(p);
        Native950HousingConfirmUi.open(p,false,Native950HousingConfirmUi.REMOVE,
            ()->view(p,false)==v&&v.owner==p&&mounted(p,CONTROLS)&&Native950HousingState.get(p).room(id)!=null,
            ()->{Native950Housing.removeRoom(p,id);refresh(p);});
    }
    /** Right-click a doorway in build mode (wiki Build mode > Doorways): add or remove the adjoining room, or choose
     * doorway/window/wall when nothing adjoins it; upper-floor openings must stay walls or windows. */
    public static void editDoorway(final Player p,final int id,final int edge){
        if(!Native950Housing.building(p))return;Native950HousingState s=Native950HousingState.get(p);final Native950HousingState.Room r=s.room(id);if(r==null||!Native950Housing.hasDoorway(r,edge))return;
        final Native950HousingState.Room other=Native950Housing.adjoining(s,r,edge);List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        if(other==null)list.add(choice("Add a room here",()->addRoomHere(p)));
        else list.add(choice("Remove the adjoining room",()->confirmRemove(p,other.id)));
        list.add(choice("Remove this room",()->confirmRemove(p,r.id)));
        list.add(choice("Move this room",()->selectRoom(p,r.kind,r.id)));
        if(other==null){String[] labels={"Make it a doorway","Make it a wall with a window","Make it a solid wall"};int current=r.door(edge);
            for(int i=0;i<3;i++){final int mode=i;if(mode==current||mode==0&&r.z>0)continue;list.add(choice(labels[i],()->{Native950Housing.doorway(p,id,edge,mode);refresh(p);}));}}
        menu(p,"Edit doorway",list);
    }
    /** Staircases are edited to add or remove the automatically created room above (wiki Build mode). */
    public static void editStairs(final Player p,final int id){
        if(!Native950Housing.building(p))return;Native950HousingState s=Native950HousingState.get(p);final Native950HousingState.Room r=s.room(id);if(r==null)return;List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        if(r.stairs){Native950HousingState.Room above=Native950Housing.roomAbove(s,r);Native950HousingCatalog.Room def=Native950HousingCatalog.room(r.kind);
            if(above==null)list.add(choice("Build the room above ("+String.format(Locale.ROOT,"%,d",def.price)+" coins)",()->{Native950Housing.addRoomAbove(p,id);refresh(p);}));
            else list.add(choice("Remove the room above",()->confirmRemove(p,above.id)));}
        list.add(choice("Move this room",()->selectRoom(p,r.kind,r.id)));list.add(choice("Remove this room",()->confirmRemove(p,r.id)));
        menu(p,"Edit staircase",list);
    }
    /** "Add a room here": opens the Room Shapes category; the chosen shape is placed with the native preview. */
    private static void addRoomHere(Player p){View v=view(p,false);if(v==null||!Native950Housing.building(p))return;if(v.face!=CATALOG)openCatalog(p,v);v.rooms=true;v.category=62;send(p,Native950Packets.varp(12904,62|(127<<6)));if(mounted(p,CATALOG))script(p,20744);p.sendMessage("Choose a room shape, then place it against the doorway.");flush(p);}
    public static void settings(final Player p){if(Native950HousingScene.owner(p)!=p)return;List<Native950ProductionMenu.Choice> list=new ArrayList<Native950ProductionMenu.Choice>();
        list.add(choice("Build mode: "+(Native950Housing.building(p)?"on":"off"),()->Native950Housing.buildMode(p,!Native950Housing.building(p))));
        list.add(choice("House access: private",()->Native950Housing.access(p,2)));list.add(choice("House access: friends",()->Native950Housing.access(p,1)));list.add(choice("House access: open",()->Native950Housing.access(p,0)));
        list.add(choice("Expel guests",()->Native950Housing.expel(p)));list.add(choice("Move furniture",()->furnitureMenu(p,false)));list.add(choice("Edit current room",()->roomMenu(p)));menu(p,"House settings",list);
    }
}
