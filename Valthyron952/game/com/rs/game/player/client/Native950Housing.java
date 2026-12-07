package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** World-thread authority for the July 2026 housing rules. UI claims never own items or geometry. */
public final class Native950Housing {
    private static final Object BUILDING=new Object(),BUSY=new Object();
    private static final Item[] NONE=new Item[0];
    public static final int STORAGE_OBJECT=139146,PORTAL_OBJECT=139151;
    private Native950Housing(){}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean refuse(Player p,String text){if(p!=null)p.sendMessage(text);return false;}
    public static boolean building(Player p){return p!=null&&Boolean.TRUE.equals(p.getTemporaryAttributtes().get(BUILDING))&&Native950HousingScene.owner(p)==p;}
    private static boolean editable(Player p){return live(p)&&building(p)&&Native950HousingState.get(p).owned;}
    public static boolean enter(Player p,boolean build){
        if(!live(p))return false;Native950HousingState s=Native950HousingState.get(p);
        if(!s.owned)return refuse(p,"Speak to Alfred Stonemason and the estate agent in Rimmington to get your free house plot.");
        if(Native950Instances.of(p)!=null){if(Native950HousingScene.owner(p)!=p)return refuse(p,"Leave this instance before entering your house.");return buildMode(p,build);}
        if(Native950Homesteads.activeMember(p)){if(!Native950Homesteads.enter(p,false))return false;p.getTemporaryAttributtes().put(BUILDING,build);Native950HousingUi.enter(p,p,build);p.sendMessage("Welcome home!");return true;}
        try{p.stopAll();Native950HousingScene.enter(p,s);p.getTemporaryAttributtes().put(BUILDING,build);Native950HousingUi.enter(p,p,build);p.sendMessage("Welcome home!");return true;}
        catch(IllegalArgumentException|IllegalStateException e){System.err.println("[Housing] Entry refused: "+e.getMessage());return refuse(p,"Your house could not be loaded safely. Your layout and furniture have been kept.");}
    }
    private static final Object ENTRY_BUSY=new Object();
    /** Prepares the actual private plot or homestead before spending travel custody.
     * current must be a side-effect-free predicate independent of the closing source UI.
     * commitPayment must only commit an already prepared transaction: no callbacks, scene
     * changes or retry. false means it changed no custody. Called once after every policy
     * callback and fallible cache/profile/collision check, immediately before publication. */
    public static boolean enterWithPayment(Player p,java.util.function.BooleanSupplier current,java.util.function.BooleanSupplier commitPayment){return enterWithPayment(p,true,current,commitPayment);}
    public static boolean enterWithPayment(Player p,boolean itemTeleport,java.util.function.BooleanSupplier current,java.util.function.BooleanSupplier commitPayment){return enterWithPayment(p,itemTeleport,current,()->true,commitPayment);}
    public static boolean enterWithPayment(Player p,boolean itemTeleport,java.util.function.BooleanSupplier current,java.util.function.BooleanSupplier sourceCurrent,java.util.function.BooleanSupplier commitPayment){
        if(!live(p)||current==null||sourceCurrent==null||commitPayment==null||p.getTemporaryAttributtes().containsKey(ENTRY_BUSY))return false;
        p.getTemporaryAttributtes().put(ENTRY_BUSY,Boolean.TRUE);
        try{
            final Native950HousingState state=Native950HousingState.get(p);if(!state.owned)return refuse(p,"You do not own a house plot.");
            final Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();final WorldTile origin=new WorldTile(p);
            final Native950Instances.Instance prior=Native950Instances.of(p);final Native950FeatureState features=Native950FeatureState.stored(p);
            final Native950HousingScene.Prepared privatePlot;final Native950Homesteads.EntryPlan estate;final WorldTile target;final boolean shared;
            try{
                Native950HousingUi.verifyCacheBindings();shared=Native950Homesteads.activeMemberForEntry(p);
                if(shared){estate=Native950Homesteads.prepareEnter(p,false);privatePlot=null;target=estate.destination();}
                else{estate=null;privatePlot=Native950HousingScene.prepare(p,state);target=privatePlot.entryTile();if(state.tutorialStage>=2&&state.tutorialStage<=10)com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(22768);}
                if(!current.getAsBoolean()||!sourceCurrent.getAsBoolean()||!(itemTeleport?p.getControlerManager().processItemTeleport(target):p.getControlerManager().processObjectTeleport(target))||!sourceCurrent.getAsBoolean())return false;
                p.stopAll();
                if(!current.getAsBoolean()||!live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p)||Native950Instances.of(p)!=prior||Native950FeatureState.stored(p)!=features||!Arrays.equals(state.encode(),Native950HousingState.get(p).encode())||Native950Homesteads.activeMemberForEntry(p)!=shared)return false;
                if(estate!=null)estate.validate(p);else privatePlot.validate(p);
            }catch(java.io.IOException|IllegalArgumentException|IllegalStateException bad){return refuse(p,"Your house could not be prepared safely. No travel charge was spent.");}
            if(!commitPayment.getAsBoolean())return false;
            if(estate!=null)Native950Homesteads.installEntry(p,estate);else{Native950HousingScene.install(p,privatePlot);p.resetWalkSteps();p.setNextWorldTile(target);p.loadMapRegions();}
            p.getTemporaryAttributtes().put(BUILDING,Boolean.FALSE);Native950HousingUi.enter(p,p,false);p.sendMessage("Welcome home!");return true;
        }finally{p.getTemporaryAttributtes().remove(ENTRY_BUSY);}
    }
    public static boolean visit(Player visitor,String name){
        if(!live(visitor)||name==null||Native950Instances.of(visitor)!=null)return false;
        String wanted=Native950SocialState.canonical(name);Player owner=null;
        for(Player p:World.getPlayers())if(p!=null&&p.getUsername()!=null&&wanted!=null&&(wanted.equals(Native950SocialState.canonical(p.getUsername()))||p.getDisplayName()!=null&&wanted.equals(Native950SocialState.canonical(p.getDisplayName())))){owner=p;break;}
        if(owner==visitor)return enter(visitor,false);
        if(owner!=null&&Native950Homesteads.inside(owner)&&Native950Homesteads.sceneName(owner)!=null)return Native950Homesteads.visit(visitor,Native950Homesteads.sceneName(owner)); // a friend hosting in a homestead
        if(owner==null||Native950HousingScene.owner(owner)!=owner)return refuse(visitor,"That player is not in their house on this world.");
        Native950HousingState s=Native950HousingState.get(owner);
        if(s.access==2||s.access==1&&!Native950SocialState.decode(Native950FeatureState.stored(owner).get(Native950SocialState.TAG)).friends.contains(visitor.getUsername()))return refuse(visitor,"That house is not open to you.");
        if(!Native950HousingScene.visit(visitor,owner))return false;visitor.getTemporaryAttributtes().remove(BUILDING);Native950HousingUi.enter(visitor,owner,false);return true;
    }
    public static void leave(Player p){Native950HousingCommunityUi.close(p);Native950HousingUi.close(p);p.getTemporaryAttributtes().remove(BUILDING);Native950Instances.leave(p);}
    public static void clearBuildMode(Player p){if(p!=null)p.getTemporaryAttributtes().remove(BUILDING);}
    public static void onLogout(Player p){Native950HousingCommunityUi.close(p);Native950HousingUi.close(p);p.getTemporaryAttributtes().remove(BUILDING);}
    public static boolean buildMode(Player p,boolean enabled){if(!live(p)||Native950HousingScene.owner(p)!=p)return refuse(p,"Only the owner can edit this house.");p.getTemporaryAttributtes().put(BUILDING,enabled);if(!enabled)p.getTemporaryAttributtes().remove(REMOVING);Native950HousingUi.enter(p,p,enabled);return true;}
    public static void expel(Player p){if(Native950HousingScene.owner(p)!=p)return;for(Player guest:World.getPlayers())if(guest!=null&&guest!=p&&Native950HousingScene.owner(guest)==p){leave(guest);guest.sendMessage("The house owner has expelled the guests.");}}

    /** Exact inventory and house-state plan, validated before callbacks and published without yielding. */
    public static boolean commit(Player p,Native950HousingState before,Native950HousingState after,Item[] consumed,Item[] produced,boolean rebuild){return commit(p,before,after,consumed,produced,rebuild,0);}
    /** A coin-priced change (money pouch first, then backpack coins), rebuilding the owner's live scene when in it. */
    public static boolean commitPaid(Player p,Native950HousingState before,Native950HousingState after,int price){return commit(p,before,after,NONE,NONE,Native950HousingScene.owner(p)==p,price);}
    static boolean commitConfiguration(Player p,Native950HousingState before,Native950HousingState after,Item[] consumed,java.util.function.BooleanSupplier guard){return commit(p,before,after,consumed,NONE,false,0,guard);}
    private static boolean commit(Player p,Native950HousingState before,Native950HousingState after,Item[] consumed,Item[] produced,boolean rebuild,int price){return commit(p,before,after,consumed,produced,rebuild,price,()->true);}
    private static boolean commit(Player p,Native950HousingState before,Native950HousingState after,Item[] consumed,Item[] produced,boolean rebuild,int price,java.util.function.BooleanSupplier guard){
        if(!live(p)||!guard.getAsBoolean()||p.getTemporaryAttributtes().containsKey(BUSY)||before==null||after==null||price<0||!Arrays.equals(Native950HousingState.get(p).encode(),before.encode()))return false;
        final Native950FeatureState features=Native950FeatureState.stored(p);
        Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
        final Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();final WorldTile origin=new WorldTile(p);
        final Native950Instances.Instance instance=Native950Instances.of(p);final long purse=p.getMoneyPouchValue();
        int purseDebit=(int)Math.min(Math.max(0,purse),price),cash=price-purseDebit;
        List<Item> inputs=new ArrayList<Item>(Arrays.asList(consumed));if(cash>0)inputs.add(new Item(995,cash));
        Native950FeatureState prepared;Native950HousingScene.Prepared scene=null;
        try{prepared=after.prepared(p);if(rebuild)scene=Native950HousingScene.prepare(p,after);}catch(IllegalArgumentException|IllegalStateException invalid){return refuse(p,"That change cannot be applied to the house: "+invalid.getMessage());}
        Native950Containers.EquipmentChange change=inventoryPlan(p,c,inputs,produced);if(change==null||change.result.moved==0)return refuse(p,"You need the required items or enough free backpack space.");
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(Item i:inputs)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:produced)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            if(purseDebit>0&&!p.getControlerManager().processMoneyPouch())return false;
            if(!live(p)||!guard.getAsBoolean()||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p)||p.getMoneyPouchValue()!=purse||Native950Instances.of(p)!=instance||Native950FeatureState.stored(p)!=features||Native950HousingState.get(p).revision!=before.revision||Native950Skilling.containers(p)!=c)return false;
            if(scene!=null)try{scene.validate(p);}catch(IllegalStateException stale){return refuse(p,"The house changed before the edit was ready. Please try again.");}
            if(change.commit().moved==0)return false;
            if(purseDebit>0)p.setMoneyPouchValue(purse-purseDebit);
            prepared.commit(p);if(scene!=null)Native950HousingScene.install(p,scene);
            p.getInventory().refresh();Native950HousingTutorial.afterChange(p);Native950HousingUi.refresh(p);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static Native950Containers.EquipmentChange inventoryPlan(Player p,Native950Containers c,List<Item> inputs,Item[] outputs){
        Map<Integer,Long> needed=new LinkedHashMap<Integer,Long>();for(Item i:inputs){if(i==null||i.getAmount()<1)return null;Long n=needed.get(i.getId());needed.put(i.getId(),(n==null?0:n)+i.getAmount());}
        List<Integer> slots=new ArrayList<Integer>(),ids=new ArrayList<Integer>(),amounts=new ArrayList<Integer>();
        for(Map.Entry<Integer,Long> e:needed.entrySet()){long left=e.getValue();for(int slot=0;slot<28&&left>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=e.getKey())continue;if(!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return null;int take=(int)Math.min(left,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(take);left-=take;}if(left!=0)return null;}
        List<Item> products=new ArrayList<Item>();for(Item i:outputs){Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,i.getId());if(type==null||i.getAmount()<1)return null;if(type.stackable)products.add(i);else{if(i.getAmount()>28)return null;for(int j=0;j<i.getAmount();j++)products.add(new Item(i.getId(),1));}}if(products.size()>28)return null;
        if(slots.isEmpty()&&products.isEmpty())return c.prepareStateCheck();
        int[] a=new int[slots.size()],b=a.clone(),d=a.clone();for(int i=0;i<a.length;i++){a[i]=slots.get(i);b[i]=ids.get(i);d[i]=amounts.get(i);}return c.prepareItemExchange(a,b,d,products.toArray(new Item[products.size()]));
    }
    private static boolean nearStorage(Player p){return live(p)&&!Native950HousingScene.isInside(p)&&p.getPlane()==0&&p.withinDistance(new WorldTile(2939,3220,0),3);}
    public static boolean deposit(Player p,int slot,int expectedId,int quantity){
        if(!nearStorage(p)||slot<0||slot>=28||quantity<1)return false;Item item=p.getInventory().getItem(slot);
        if(item==null||item.getId()!=expectedId||item.getAmount()<quantity||furnitureItem(expectedId)<0)return refuse(p,"That item is not furniture that can be stored here.");
        Native950HousingState before=Native950HousingState.get(p);if(!before.owned)return refuse(p,"Get your house plot from the estate agent first.");
        try{return commit(p,before,before.withStored(furnitureItem(expectedId),quantity),new Item[]{new Item(expectedId,quantity)},NONE,false);}catch(IllegalArgumentException full){return refuse(p,"Furniture storage is full for that item.");}
    }
    public static boolean depositAll(Player p){if(!nearStorage(p))return false;Native950HousingState before=Native950HousingState.get(p),after=before;if(!before.owned)return refuse(p,"Get your house plot from the estate agent first.");List<Item> inputs=new ArrayList<Item>();
        try{for(Item i:p.getInventory().items.getItems())if(i!=null&&furnitureItem(i.getId())>=0){if(!Native950ItemState.supported(i)||!Native950ItemState.capture(i).isEmpty())continue;after=after.withStored(furnitureItem(i.getId()),i.getAmount());inputs.add(new Item(i.getId(),i.getAmount()));}}catch(IllegalArgumentException full){return refuse(p,"There is not enough room in furniture storage.");}
        if(inputs.isEmpty())return refuse(p,"You are not carrying any furniture to store.");return commit(p,before,after,inputs.toArray(new Item[inputs.size()]),NONE,false);
    }
    /** Cache-proven note links; storage always owns the base furniture identity. */
    public static int furnitureItem(int id){
        if(Native950HousingCatalog.furniture(id)!=null)return id;
        com.rs.cache.loaders.ItemDefinitions note=Native950CacheItems.definition(id);
        if(note==null||!note.noted||note.certTemplateId<0)return -1;
        int base=note.certId;if(Native950HousingCatalog.furniture(base)==null)return -1;
        com.rs.cache.loaders.ItemDefinitions original=Native950CacheItems.definition(base);
        return original!=null&&!original.noted&&original.certId==id?base:-1;
    }
    public static boolean withdraw(Player p,int itemId,int quantity){return withdraw(p,itemId,quantity,false);}
    public static boolean withdraw(Player p,int itemId,int quantity,boolean noted){
        if(!nearStorage(p)||quantity<1||Native950HousingCatalog.furniture(itemId)==null)return false;
        Native950HousingState s=Native950HousingState.get(p);int product=itemId;
        if(noted){com.rs.cache.loaders.ItemDefinitions base=Native950CacheItems.definition(itemId);if(base!=null&&base.certId>0&&furnitureItem(base.certId)==itemId)product=base.certId;}
        Native950ItemCatalog.Entry type=Native950CacheItems.entry(product);if(type==null)return false;
        quantity=Math.min(quantity,Math.min(s.stored(itemId),type.stackable?Integer.MAX_VALUE:p.getInventory().getFreeSlots()));
        if(quantity<1)return refuse(p,s.stored(itemId)>0?"Make room in your backpack for the furniture.":"That furniture is no longer in storage.");
        return commit(p,s,s.withStored(itemId,-quantity),NONE,new Item[]{new Item(product,quantity)},false);
    }


    public static boolean placeFurniture(Player p,int itemId,int x,int y,int z,int rotation){if(!editable(p))return false;Native950HousingState s=Native950HousingState.get(p);if(s.stored(itemId)<1)return refuse(p,"Deposit that furniture in the storage outside your house before placing it.");if(s.furniture().size()>=Native950HousingCatalog.furnitureLimit(level(p)))return refuse(p,"Your Construction level does not allow more placed furniture.");
        try{Native950HousingState.Furniture f=new Native950HousingState.Furniture(s.nextId(),itemId,x,y,z,rotation);String error=furnitureRefusal(s,f,-1);if(error!=null)return refuse(p,error);return commit(p,s,s.withStored(itemId,-1).putFurniture(f),NONE,NONE,true);}catch(IllegalArgumentException bad){return refuse(p,"That furniture cannot be placed there.");}}
    public static boolean moveFurniture(Player p,int id,int x,int y,int z,int rotation){if(!editable(p))return false;Native950HousingState s=Native950HousingState.get(p);Native950HousingState.Furniture old=s.furniture(id);if(old==null)return false;try{Native950HousingState.Furniture next=old.at(x,y,z,rotation);String error=furnitureRefusal(s,next,id);if(error!=null)return refuse(p,error);if(!commit(p,s,s.putFurniture(next),NONE,NONE,true))return false;Native950HousingTutorial.movedChair(p,old.itemId);return true;}catch(IllegalArgumentException bad){return refuse(p,"That furniture cannot be moved there.");}}
    public static boolean removeFurniture(Player p,int id){if(!editable(p))return false;Native950HousingState s=Native950HousingState.get(p);if(s.furniture(id)==null)return false;
        if(s.tutorialStage==2&&!Native950HousingTutorial.junk(s.furniture(id).itemId))return refuse(p,"Stick to removing the cobwebs and broken furniture for now.");if(!Native950HousingFurniture.removable(p,id))return false;try{return commit(p,s,removed(s,id),NONE,NONE,true);}catch(IllegalArgumentException full){return refuse(p,"Make room in furniture storage before removing this item.");}}
    private static Native950HousingState removed(Native950HousingState s,int id){
        int item=s.furniture(id).itemId;Native950HousingState next=s.removeFurniture(id).withCounter("burner_"+id,0).withCounter("attune_"+id,0);
        // Current Wiki: the lesson's crude chair is destroyed if removed after quest completion.
        if(item==Native950HousingTutorial.CHAIR&&s.tutorialStage>=Native950HousingTutorial.COMPLETE)next=next.withStored(item,-1);
        return next;
    }
    public static int level(Player p){return p.getSkills().getLevelForXp(Skills.CONSTRUCTION);}
    static String furnitureRefusal(Native950HousingState state,Native950HousingState.Furniture f,int ignored){
        Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);if(d==null)return "That furniture is not in the current housing catalogue.";
        int w=(f.rotation&1)==0?d.width:d.height,h=(f.rotation&1)==0?d.height:d.width;
        if(f.x+w>48||f.y+h>48)return "Furniture must fit completely inside your plot.";
        boolean inside=false,wall=false;
        for(int x=f.x;x<f.x+w;x++)for(int y=f.y;y<f.y+h;y++){boolean floor=roomAt(state,x,y,f.z)!=null;inside|=floor;if(f.z>0&&!floor)return "Furniture on an upper floor must be supported by a room.";if(floor&&(roomAt(state,x-1,y,f.z)==null||roomAt(state,x+1,y,f.z)==null||roomAt(state,x,y-1,f.z)==null||roomAt(state,x,y+1,f.z)==null))wall=true;}
        if(d.limit>0){int count=0;for(Native950HousingState.Furniture other:state.furniture()){Native950HousingCatalog.Furniture od=Native950HousingCatalog.furniture(other.itemId);if(other.id!=ignored&&od!=null&&od.limitGroup().equals(d.limitGroup()))count++;}if(count>=d.limit)return "You have reached the placement limit for that furniture.";}
        if(d.wallDecoration&&!wall)for(int x=f.x;x<f.x+w;x++)for(int y=f.y;y<f.y+h;y++)if(roomAt(state,x-1,y,f.z)!=null||roomAt(state,x+1,y,f.z)!=null||roomAt(state,x,y-1,f.z)!=null||roomAt(state,x,y+1,f.z)!=null)wall=true;
        if(d.tree&&inside)return "Trees cannot be placed inside rooms.";
        if(d.wallDecoration&&!wall)return "That decoration must be placed against a wall.";
        for(Native950HousingState.Furniture other:state.furniture()){if(other.id==ignored||other.z!=f.z)continue;Native950HousingCatalog.Furniture od=Native950HousingCatalog.furniture(other.itemId);if(od==null)return "An existing furniture definition is unavailable.";if(d.floorDecoration!=od.floorDecoration||d.wallDecoration!=od.wallDecoration)continue;int ow=(other.rotation&1)==0?od.width:od.height,oh=(other.rotation&1)==0?od.height:od.width;if(f.x<other.x+ow&&other.x<f.x+w&&f.y<other.y+oh&&other.y<f.y+h)return "That furniture would overlap another piece.";}
        return null;
    }
    public static Native950HousingState.Room roomAt(Native950HousingState s,int x,int y,int z){for(Native950HousingState.Room r:s.rooms())if(contains(r,x,y,z))return r;return null;}
    static boolean contains(Native950HousingState.Room r,int x,int y,int z){Native950HousingCatalog.Room kind=Native950HousingCatalog.room(r.kind);return r.z==z&&kind!=null&&kind.contains(x-r.x,y-r.y,r.rotation);}
    /** Exact cache room masks, independent of bounding-box anchors and floor number. */
    static boolean roomFootprintsOverlap(Native950HousingState.Room a,Native950HousingState.Room b){
        Native950HousingCatalog.Room da=Native950HousingCatalog.room(a.kind),db=Native950HousingCatalog.room(b.kind);
        if(da==null||db==null)throw new IllegalArgumentException("Unknown room geometry");
        for(int x=Math.max(a.x,b.x);x<Math.min(a.x+da.size,b.x+db.size);x++)for(int y=Math.max(a.y,b.y);y<Math.min(a.y+da.size,b.y+db.size);y++)if(contains(a,x,y,a.z)&&contains(b,x,y,b.z))return true;
        return false;
    }
    static boolean furnitureTouchesRoom(Native950HousingState.Room room,Native950HousingState.Furniture f){
        if(room.z!=f.z)return false;Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);if(d==null)throw new IllegalArgumentException("Unknown furniture geometry");
        for(int x=f.x;x<f.x+d.width(f.rotation);x++)for(int y=f.y;y<f.y+d.height(f.rotation);y++)if(contains(room,x,y,f.z))return true;return false;
    }
    static boolean furnitureFitsRoom(Native950HousingState.Room room,Native950HousingState.Furniture f){
        if(room.z!=f.z)return false;Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);if(d==null)throw new IllegalArgumentException("Unknown furniture geometry");
        for(int x=f.x;x<f.x+d.width(f.rotation);x++)for(int y=f.y;y<f.y+d.height(f.rotation);y++)if(!contains(room,x,y,f.z))return false;return true;
    }
    static String roomRefusal(Native950HousingState s,Native950HousingState.Room room,int ignored,int construction){
        Native950HousingCatalog.Room kind=Native950HousingCatalog.room(room.kind);if(kind==null)return "Unknown room layout.";
        if(construction<kind.level)return "You need Construction level "+kind.level+" for that layout.";
        if(room.z>Native950HousingCatalog.maxFloor(construction))return "Your Construction level does not allow that floor.";
        int w=(room.rotation&1)==0?kind.width:kind.height,h=(room.rotation&1)==0?kind.height:kind.width;
        if(room.x+w>48||room.y+h>48)return "The room must fit inside your 48 by 48 plot.";
        for(int x=room.x;x<room.x+w;x++)for(int y=room.y;y<room.y+h;y++)if(contains(room,x,y,room.z)){Native950HousingState.Room old=roomAt(s,x,y,room.z);if(old!=null&&old.id!=ignored)return "That room would overlap another room.";}
        if(room.z==2){boolean supported=false;for(Native950HousingState.Room lower:s.rooms())if(lower.z==1&&lower.x==room.x&&lower.y==room.y&&lower.kind==room.kind&&lower.rotation==room.rotation)supported=true;if(!supported)return "Second-floor rooms must sit on a matching room below.";}
        for(Native950HousingState.Room old:s.rooms()){if(old.z!=room.z||old.id==ignored)continue;Native950HousingCatalog.Room od=Native950HousingCatalog.room(old.kind);int ow=(old.rotation&1)==0?od.width:od.height,oh=(old.rotation&1)==0?od.height:od.width;int gapX=Math.max(old.x-(room.x+w),room.x-(old.x+ow)),gapY=Math.max(old.y-(room.y+h),room.y-(old.y+oh));if((gapX==1&&gapY<2)||(gapY==1&&gapX<2))return "Separate rooms must be at least two tiles apart.";}
        return null;
    }
    /** One proposed floor edit: its storage changes and price share the house's existing atomic commit. */
    static final class RoomBuild {
        final Native950HousingState before,after;final int cost,displaced;final boolean newRoom;
        RoomBuild(Native950HousingState before,Native950HousingState after,int cost,int displaced){this(before,after,cost,displaced,true);}
        RoomBuild(Native950HousingState before,Native950HousingState after,int cost,int displaced,boolean newRoom){this.before=before;this.after=after;this.cost=cost;this.displaced=displaced;this.newRoom=newRoom;}
        boolean commit(Player p,java.util.function.BooleanSupplier guard){
            if(!editable(p)||!Native950Housing.commit(p,before,after,NONE,NONE,true,cost,()->editable(p)&&guard.getAsBoolean()))return false;
            if(displaced>0)p.sendMessage("Some of your furniture was moved to your furniture storage to make space for this room.");
            if(newRoom)Native950HousingTutorial.addedRoom(p);return true;
        }
    }
    static RoomBuild prepareRoom(Player p,int kind,int x,int y,int z,int rotation,boolean stairs){if(!editable(p))return null;Native950HousingState s=Native950HousingState.get(p);Native950HousingCatalog.Room def=Native950HousingCatalog.room(kind);if(def==null)return null;
        try{Native950HousingState.Room room=new Native950HousingState.Room(s.nextId(),kind,x,y,z,rotation,0,stairs,new int[]{0,0,0,0});String error=roomRefusal(s,room,-1,level(p));if(error!=null){refuse(p,error);return null;}Native950HousingState next=s.putRoom(room);List<Native950HousingState.Room> added=new ArrayList<>();added.add(room);int count=1,cost=def.price;
            if(stairs){if(z>=2||z+1>Native950HousingCatalog.maxFloor(level(p))){refuse(p,"Your Construction level does not allow those stairs.");return null;}Native950HousingState.Room above=roomAt(s,x,y,z+1);if(above==null){Native950HousingState.Room upper=new Native950HousingState.Room(next.nextId(),kind,x,y,z+1,rotation,0,false,new int[]{1,1,1,1});error=roomRefusal(next,upper,-1,level(p));if(error!=null){refuse(p,error);return null;}next=next.putRoom(upper);added.add(upper);count++;cost=Math.multiplyExact(cost,2);}}
            if(s.rooms().size()+count>Native950HousingCatalog.roomLimit(level(p))){refuse(p,"Your Construction level does not allow more rooms.");return null;}if(s.tutorialStage==9){if(kind!=1||stairs||z!=0){refuse(p,"Build a square ground-floor room for this lesson.");return null;}cost=0;}
            int displaced=0;for(Native950HousingState.Furniture furniture:s.furniture()){
                boolean touched=false;for(Native950HousingState.Room floor:added)if(furnitureTouchesRoom(floor,furniture)){touched=true;break;}if(!touched)continue;
                if(!Native950HousingFurniture.removable(p,furniture.id))return null;
                next=removed(next,furniture.id);displaced++;
            }
            return new RoomBuild(s,next,cost,displaced);
        }catch(IllegalArgumentException|ArithmeticException bad){refuse(p,"That room cannot be built there, or its displaced furniture cannot fit in storage.");return null;}
    }
    public static boolean addRoom(Player p,int kind,int x,int y,int z,int rotation,boolean stairs){RoomBuild plan=prepareRoom(p,kind,x,y,z,rotation,stairs);if(plan==null)return false;
        if(plan.displaced>0)return refuse(p,"Confirm the furniture transfer through room placement before building here.");return plan.commit(p,()->true);
    }
    public static boolean removeRoom(Player p,int id){
        if(!editable(p))return false;Native950HousingState state=Native950HousingState.get(p);Native950HousingState.Room room=state.room(id);if(room==null)return false;
        try{
            for(Native950HousingState.Room above:state.rooms())if(above.z>room.z&&roomFootprintsOverlap(room,above))return refuse(p,"Remove the rooms above this room first.");
            Native950HousingState next=state;
            for(Native950HousingState.Furniture furniture:state.furniture())if(furnitureTouchesRoom(room,furniture)&&Native950HousingPortals.houseExitPortal(Native950HousingCatalog.furniture(furniture.itemId)))
                return refuse(p,"Move your house portal out of this room before removing the room.");
            for(Native950HousingState.Furniture furniture:state.furniture())if(furnitureTouchesRoom(room,furniture)){
                if(!Native950HousingFurniture.removable(p,furniture.id))return false;
                next=removed(next,furniture.id);
            }
            return commit(p,state,next.removeRoom(id),NONE,NONE,true);
        }catch(IllegalArgumentException full){return refuse(p,"Furniture storage cannot hold all of this room's contents.");}
    }
    static RoomBuild prepareRoomMove(Player p,int id,int x,int y,int z,int rotation){
        if(!editable(p))return null;Native950HousingState state=Native950HousingState.get(p);Native950HousingState.Room room=state.room(id);if(room==null)return null;
        try{
            for(Native950HousingState.Room above:state.rooms())if(above.z>room.z&&roomFootprintsOverlap(room,above)){refuse(p,"Move or remove the rooms above this room first.");return null;}
            Native950HousingState.Room destination=room.at(x,y,z,rotation);String error=roomRefusal(state,destination,id,level(p));if(error!=null){refuse(p,error);return null;}
            Native950HousingState next=state.putRoom(destination);Native950HousingCatalog.Room kind=Native950HousingCatalog.room(room.kind);int turns=(rotation-room.rotation+4)&3;
            Set<Integer> moved=new HashSet<Integer>();
            for(Native950HousingState.Furniture furniture:state.furniture())if(furnitureTouchesRoom(room,furniture)){
                if(!furnitureFitsRoom(room,furniture)){refuse(p,"Move furniture spanning this room's boundary before moving the room.");return null;}
                Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(furniture.itemId);
                int[] xy=Native950HousingScene.rotate(furniture.x-room.x,furniture.y-room.y,d.width(furniture.rotation),d.height(furniture.rotation),kind.size,turns);
                next=next.putFurniture(furniture.at(x+xy[0],y+xy[1],z,(furniture.rotation+turns)&3));moved.add(furniture.id);
            }
            int displaced=0;
            for(Native950HousingState.Furniture external:state.furniture())if(!moved.contains(external.id)&&furnitureTouchesRoom(destination,external)){
                if(!Native950HousingFurniture.removable(p,external.id))return null;
                next=removed(next,external.id);displaced++;
            }
            for(int furnitureId:moved){error=furnitureRefusal(next,next.furniture(furnitureId),furnitureId);if(error!=null){refuse(p,error);return null;}}
            return new RoomBuild(state,next,0,displaced,false);
        }catch(IllegalArgumentException invalid){refuse(p,"That room and its furniture cannot fit there.");return null;}
    }
    public static boolean moveRoom(Player p,int id,int x,int y,int z,int rotation){
        RoomBuild plan=prepareRoomMove(p,id,x,y,z,rotation);if(plan==null)return false;
        if(plan.displaced>0)return refuse(p,"Confirm the furniture transfer through room placement before moving here.");return plan.commit(p,()->true);
    }
    /** The other room directly across one of this room's doorway edges, or null (also null when the edge has no doorway). */
    public static Native950HousingState.Room adjoining(Native950HousingState s,Native950HousingState.Room r,int edge){
        Native950HousingCatalog.Room d=Native950HousingCatalog.room(r.kind);if(d==null)return null;
        for(int n=0;n<d.doorways.length;n+=6)if(d.doorways[n+5]-1==edge){
            int dx=edge==1?1:edge==3?-1:0,dy=edge==2?1:edge==0?-1:0;
            for(int t=0;t<r.rotation;t++){int a=dx;dx=dy;dy=-a;}
            for(int k=0;k<2;k++){int[] xy=Native950HousingScene.rotate(d.doorways[n+k*2],d.doorways[n+k*2+1],1,1,d.size,r.rotation);Native950HousingState.Room other=roomAt(s,r.x+xy[0]+dx,r.y+xy[1]+dy,r.z);if(other!=null&&other.id!=r.id)return other;}
        }
        return null;
    }
    static boolean hasDoorway(Native950HousingState.Room r,int edge){Native950HousingCatalog.Room d=Native950HousingCatalog.room(r.kind);if(d!=null)for(int n=0;n<d.doorways.length;n+=6)if(d.doorways[n+5]-1==edge)return true;return false;}
    public static boolean doorway(Player p,int id,int edge,int mode){if(!editable(p)||edge<0||edge>3||mode<0||mode>2)return false;Native950HousingState s=Native950HousingState.get(p);Native950HousingState.Room r=s.room(id);if(r==null)return false;
        boolean found=hasDoorway(r,edge),adjacent=adjoining(s,r,edge)!=null;
        if(!found)return false;
        if(adjacent&&mode!=0)return refuse(p,"An adjoining room needs an open doorway.");if(!adjacent&&r.z>0&&mode==0)return refuse(p,"An upper-floor opening needs a wall or window.");if(!commit(p,s,s.putRoom(r.withDoor(edge,mode)),NONE,NONE,true))return false;Native950HousingTutorial.editedDoor(p,mode);return true;}
    public static Native950HousingState.Room roomAbove(Native950HousingState s,Native950HousingState.Room r){for(Native950HousingState.Room a:s.rooms())if(a.z==r.z+1&&a.x==r.x&&a.y==r.y&&a.kind==r.kind&&a.rotation==r.rotation)return a;return null;}
    /** Build mode: a staircase can be edited to add or remove the automatically created room above (wiki Build mode). */
    public static boolean addRoomAbove(Player p,int id){
        if(!editable(p))return false;Native950HousingState s=Native950HousingState.get(p);Native950HousingState.Room r=s.room(id);if(r==null||!r.stairs)return false;
        if(roomAbove(s,r)!=null)return refuse(p,"There is already a room above this staircase.");
        if(r.z>=2||r.z+1>Native950HousingCatalog.maxFloor(level(p)))return refuse(p,"Your Construction level does not allow another floor.");
        if(s.rooms().size()+1>Native950HousingCatalog.roomLimit(level(p)))return refuse(p,"Your Construction level does not allow more rooms.");
        Native950HousingCatalog.Room def=Native950HousingCatalog.room(r.kind);
        try{Native950HousingState.Room upper=new Native950HousingState.Room(s.nextId(),r.kind,r.x,r.y,r.z+1,r.rotation,0,false,new int[]{1,1,1,1});String error=roomRefusal(s,upper,-1,level(p));if(error!=null)return refuse(p,error);
            return commit(p,s,s.putRoom(upper),NONE,NONE,true,def.price);}catch(IllegalArgumentException bad){return refuse(p,"That room cannot be built there.");}
    }
    public static boolean removeRoomAbove(Player p,int id){
        if(!editable(p))return false;Native950HousingState s=Native950HousingState.get(p);Native950HousingState.Room r=s.room(id);if(r==null)return false;
        Native950HousingState.Room above=roomAbove(s,r);if(above==null)return refuse(p,"There is no room above this staircase.");return removeRoom(p,above.id);
    }
    public static boolean access(Player p,int value){if(!live(p)||value<0||value>2)return false;Native950HousingState s=Native950HousingState.get(p);if(!s.owned)return false;return commit(p,s,s.withAccess(value),NONE,NONE,false);}
    private static String option(WorldObject o,int n){if(o==null||n<1||n>5||o.getDefinitions().options==null)return null;return o.getDefinitions().options[n-1];}
    private static boolean portal(WorldObject o){return o!=null&&o.getId()>=139150&&o.getId()<=139158;}
    public static boolean accepts(Player p,WorldObject o,int n){
        if(option(o,n)==null)return false;
        if(o.getId()==STORAGE_OBJECT||portal(o)||Native950HousingTutorial.handlesStation(p,o))return true;
        if(Native950HousingScene.isInside(p)&&o.getId()==139140)return true;
        if(Native950Homesteads.inside(p)&&o.getId()>=139141&&o.getId()<=139145)return true;
        return Native950HousingScene.isInside(p)&&(Native950HousingScene.placement(p,o)!=null||Native950HousingScene.doorAt(p,o)!=null||o.getId()>=Native950HousingScene.STAIRS_BOTTOM&&o.getId()<=139002);
    }
    /** Build-mode editing is local to the owner's loaded plot and does not walk to solid furniture.
     * House Controls > Remove Furniture is a mode (wiki transcript: "any furniture you click will be removed and
     * returned to your furniture storage"); otherwise only the cache "Move" op picks furniture up, and every other op
     * keeps the furniture's own function in build mode. */
    public static boolean buildClick(Player p,WorldObject o,int n){
        if(!editable(p)||o==null||option(o,n)==null||!Native950Mining.current(o))return false;
        Native950HousingState.Furniture f=Native950HousingScene.placement(p,o);
        if(f!=null){Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);String label=option(o,n);
            if(removing(p)||"Remove".equalsIgnoreCase(label)){removeFurniture(p,f.id);return true;}
            if(!"Move".equals(label))return false;
            Native950HousingUi.selectFurniture(p,d.key,f.id,f.itemId);return true;
        }
        int[] door=Native950HousingScene.doorAt(p,o);if(door!=null){Native950HousingUi.editDoorway(p,door[0],door[1]);return true;}
        Native950HousingState.Room stairs=Native950HousingScene.stairsAt(p,o);if(stairs!=null&&"Edit".equals(option(o,n))){Native950HousingUi.editStairs(p,stairs.id);return true;}return false;
    }
    private static final Object REMOVING=new Object();
    public static boolean removing(Player p){return p!=null&&Boolean.TRUE.equals(p.getTemporaryAttributtes().get(REMOVING))&&building(p);}
    /** House Controls > Remove Furniture toggles the removal mode (build mode is switched on with it). */
    public static boolean toggleRemoving(Player p){
        if(!live(p)||Native950HousingScene.owner(p)!=p||!Native950HousingState.get(p).owned)return refuse(p,"Only the owner can edit this house.");
        boolean on=!removing(p);if(on&&!building(p)&&!buildMode(p,true))return false;
        if(on)p.getTemporaryAttributtes().put(REMOVING,Boolean.TRUE);else p.getTemporaryAttributtes().remove(REMOVING);
        p.sendMessage(on?"Remove furniture mode is now on.":"Remove furniture mode is now off.");return true;
    }
    public static void object(Player p,WorldObject o,int n){
        if(!live(p)||!Native950Mining.current(o)||!Native950HousingScene.inReach(p,o)||!accepts(p,o,n))return;
        if(buildClick(p,o,n))return;
        if(o.getId()==STORAGE_OBJECT){if(!nearStorage(p))return;if(n==2)depositAll(p);else Native950HousingUi.openStorage(p);return;}
        if(portal(o)){String gate=Native950HousingPortals.refusal(p,Native950HousingPortals.byLoc(o.getId()));if(gate!=null){refuse(p,gate);return;} // every portal enters any house, within its requirements
            if(n==1){if(enter(p,false)){if(o.getId()==139156)Native950LeaguesGlobal.prifHouse(p);if(o.getId()==139153)Native950LeaguesGlobal.rellekkaHouse(p);}}else if(n==2)Native950HousingCommunityUi.promptVisit(p);else if(n==3)Native950Homesteads.enter(p,true);else if(n==4)Native950HousingCommunityUi.openLists(p);return;}
        if(Native950HousingScene.isInside(p)&&o.getId()==139140){if(n==2)leave(p);else if(n==3)Native950HousingCommunityUi.openLists(p);return;}
        if(Native950Homesteads.inside(p)&&o.getId()>=139141&&o.getId()<=139145){Native950Homesteads.swapPlot(p,o.getId()-139140);return;}
        if(Native950HousingTutorial.handlesStation(p,o)){if(o.getId()==139147)Native950HousingUi.openConstruction(p,o);else Native950HousingTutorial.station(p,o);return;}
        if(Native950HousingScene.handleObject(p,o,n))return;
        Native950HousingState.Furniture f=Native950HousingScene.placement(p,o);if(f==null)return;
        Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);
        String label=option(o,n);
        if("Move".equals(label)){refuse(p,Native950HousingScene.owner(p)==p?"Turn on build mode to move furniture.":"Only the house owner can move furniture.");return;}
        if(Native950HousingPortals.houseExitPortal(d)){Native950HousingPortals.exitPortal(p,label);return;}
        if(building(p)){refuse(p,"Turn off build mode to use this furniture.");return;}
        if(!Native950HousingFurniture.interact(p,Native950HousingScene.owner(p),o,d,n))refuse(p,"Nothing interesting happens.");
    }
    public static boolean acceptsItem(Player p,WorldObject o,int itemId){return o!=null&&(o.getId()==STORAGE_OBJECT&&furnitureItem(itemId)>=0||Native950HousingScene.placement(p,o)!=null);}
    public static void useItem(Player p,WorldObject o,int slot,int id){
        if(!live(p)||!Native950Mining.current(o)||!Native950HousingScene.inReach(p,o))return;
        if(o.getId()==STORAGE_OBJECT){Item i=p.getInventory().getItem(slot);if(i!=null&&i.getId()==id)deposit(p,slot,id,i.getAmount());return;}
        Native950HousingState.Furniture f=Native950HousingScene.placement(p,o);if(f==null)return;
        if(!Native950HousingFurniture.useItem(p,Native950HousingScene.owner(p),o,Native950HousingCatalog.furniture(f.itemId),slot,id))refuse(p,"That item cannot be used on this furniture.");
    }
    public static String command(Player p,String[] args){if(args.length==0){enter(p,false);return "House: use the portal and House Controls for normal building, or ;;nxt house build.";}if("build".equalsIgnoreCase(args[0])){enter(p,true);return "Housing build mode requested.";}if("leave".equalsIgnoreCase(args[0])){leave(p);return "Leaving your house.";}if("visit".equalsIgnoreCase(args[0])&&args.length>1){visit(p,args[1]);return "House visit requested.";}if("status".equalsIgnoreCase(args[0])){Native950HousingState s=Native950HousingState.get(p);return "House owned="+s.owned+", tutorial="+s.tutorialStage+", rooms="+s.rooms().size()+", furniture="+s.furniture().size()+", storage types="+s.storage().size();}return "Use ;;nxt house [build|leave|visit <name>|status].";}
}
