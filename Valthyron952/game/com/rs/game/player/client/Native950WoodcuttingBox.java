package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Shared wood-box custody. Grove tiers unlock spirits (1) and occupied nests/geodes (2). */
public final class Native950WoodcuttingBox {
    private static final String KEY="native950.woodcutting.sharedWoodBox",LEGACY="native950.woodcutting.woodboxes";
    private static final int MARKER=-1,VERSION=1,MAX_ROWS=330,MAX_LEGACY_AMOUNT=3080;
    private Native950WoodcuttingBox(){ }
    public static boolean box(int id){return id==58253||id>=54895&&id<=54913&&(id&1)==1;}
    static boolean spirit(int id){return id>=54915&&id<=54924||id==58255;}
    private static boolean extra(int id){return id==29558||Native950WoodcuttingTables.isNest(id);}
    private static boolean allowed(int id){return spirit(id)||extra(id)||id==5075||Native950WoodcuttingTables.familyForLog(id)!=null&&!Native950WoodcuttingSkills15.notBoxable(id);}
    private static int grove(Player p){return Native950ConstructionFort.state(p).tier("grove");}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    private static int heldSlot(Player p,int id){for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&i.getId()==id&&i.getAmount()==1&&plain(i))return s;}return -1;}
    private static boolean plain(Item i){try{return Native950ItemState.capture(i).isEmpty();}catch(IllegalArgumentException invalid){return false;}}
    private static void menus(int id){
        ItemDefinitions d=Native950CacheItems.definition(id);
        if(!Native950WoodcuttingAssets.pin("item",id)||!"Empty - logs and bird's nests".equals(d.clientScriptData.get(1264))||!"Empty - wood spirits".equals(d.clientScriptData.get(1265)))throw new IllegalStateException("Changed wood box bank options");
    }
    @SuppressWarnings("unchecked") private static Map<Integer,Integer> rows(Player p){
        Object current=p.getTemporaryAttributtes().get(KEY);if(current instanceof Map)return (Map<Integer,Integer>)current;
        Map<Integer,Integer> out=new TreeMap<>();Object legacy=p.getTemporaryAttributtes().remove(LEGACY);
        if(legacy instanceof Map)for(Object entry:((Map<?,?>)legacy).values())if(entry instanceof Map)for(Map.Entry<?,?> e:((Map<?,?>)entry).entrySet()){
            int id=(Integer)e.getKey(),n=(Integer)e.getValue();out.put(id,Math.addExact(out.getOrDefault(id,0),n));
        }
        p.getTemporaryAttributtes().put(KEY,out);return out;
    }
    public static int stored(Player p,int box,int id){return p==null||!box(box)?0:rows(p).getOrDefault(id,0);}
    public static int types(Player p,int box){return p==null||!box(box)?0:rows(p).size();}
    private static boolean accepts(Player p,Native950WoodcuttingTables.Box box,int id){
        if(spirit(id))return grove(p)>=1;if(extra(id))return grove(p)>=2;if(id==5075)return false;
        Native950WoodcuttingTables.Family family=Native950WoodcuttingTables.familyForLog(id);return family!=null&&family.level<box.maxTreeLevel;
    }
    static int capacity(Player p,Native950WoodcuttingTables.Box box,int id){return spirit(id)?Integer.MAX_VALUE:box.capacity(p.getSkills().getLevelForXp(Skills.WOODCUTTING))+Native950AchievementResourceBoxes.woodBonus(p,id);}
    private static final class Guard {
        final Player p;final Map<Integer,Integer> map,before;final Object controller,action;final Object channel;final WorldTile at;
        Guard(Player p){this.p=p;map=rows(p);before=new TreeMap<>(map);controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();channel=p.getRealChannel();at=new WorldTile(p);}
        boolean current(){return live(p)&&rows(p)==map&&map.equals(before)&&controller==p.getControlerManager().getControler()&&action==p.getActionManager().getAction()&&channel==p.getRealChannel()&&at.matches(p);}
    }
    /** Fill ordinary backpack resources. Notes are accepted only by the explicit use-on-box route. */
    public static boolean fill(Player p,int id){return !live(p)?false:fill(p,id,-1,heldSlot(p,id));}
    static boolean fillFromItem(Player p,int id,int boxSlot){return fill(p,id,-1,boxSlot);}
    private static boolean selected(Player p,int id,int slot){if(!live(p)||!box(id)||slot<0||slot>=28)return false;Item i=p.getInventory().getItem(slot);return i!=null&&i.getId()==id&&i.getAmount()==1&&plain(i);}
    private static boolean fill(Player p,int id,int onlySlot,int boxSlot){
        if(!selected(p,id,boxSlot))return false;
        Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.box(id);Guard g=new Guard(p);Map<Integer,Integer> next=new TreeMap<>(g.before);
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();long total=0;boolean eligible=false;
        for(int s=0;s<28;s++){
            if(onlySlot>=0&&s!=onlySlot)continue;Item item=p.getInventory().getItem(s);if(item==null||!plain(item))continue;
            ItemDefinitions d=Native950CacheItems.definition(item.getId());int output=d.isNoted()?d.getCertId():item.getId();
            if(d.isNoted()&&onlySlot<0||!accepts(p,box,output))continue;
            eligible=true;
            if(!next.containsKey(output)&&next.size()>=30)continue;
            int n=(int)Math.min((long)item.getAmount(),Math.max(0L,(long)capacity(p,box,output)-next.getOrDefault(output,0)));if(n<=0)continue;
            next.put(output,next.getOrDefault(output,0)+n);slots.add(s);ids.add(item.getId());amounts.add(n);total+=n;
        }
        if(total==0){
            String message=eligible?"The wood box is too full to deposit any items from your backpack.":"Your backpack does not contain any items that can be stored in the wood box.";
            String popup=eligible?"The wood box is too full<br>to deposit any items<br>from your backpack.":"Your backpack does not<br>contain any items that<br>can be stored in the<br>wood box.";
            p.sendMessage("<col=eb2f2f>"+message+"</col>",true);Native950GatheringPopups.backpack(p,boxSlot,popup,true);return true;
        }
        Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        if(change.result.moved==0)return false;
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return false;
        if(!g.current()||heldSlot(p,id)<0||change.commit().moved==0)return false;
        g.map.clear();g.map.putAll(next);p.getInventory().refresh();p.sendMessage("You fill your wood box with "+total+" item"+(total==1?"":"s")+".",true);return true;
    }
    private static int[] ints(List<Integer> a){int[] out=new int[a.size()];for(int i=0;i<out.length;i++)out[i]=a.get(i);return out;}
    public static boolean use(Player p,int boxSlot,int resourceSlot){
        if(p==null||boxSlot<0||boxSlot>=28||resourceSlot<0||resourceSlot>=28||boxSlot==resourceSlot)return false;
        Item box=p.getInventory().getItem(boxSlot),resource=p.getInventory().getItem(resourceSlot);
        return box!=null&&resource!=null&&box(box.getId())&&fill(p,box.getId(),resourceSlot,boxSlot);
    }
    public static boolean pair(int a,int b){
        int log=box(a)?b:box(b)?a:-1;if(log<0)return false;ItemDefinitions d=Native950CacheItems.definition(log);
        return d!=null&&d.isNoted()&&Native950WoodcuttingTables.familyForLog(d.getCertId())!=null;
    }
    public static boolean inspect(Player p,int id){return inspect(p,id,p==null?-1:heldSlot(p,id));}
    static boolean inspect(Player p,int id,int boxSlot){
        if(!box(id)||p==null)return false;Map<Integer,Integer> rows=rows(p);if(rows.isEmpty()){p.sendMessage("Your wood box is empty.");if(selected(p,id,boxSlot))Native950GatheringPopups.backpack(p,boxSlot,"Your wood box is empty.",false);return true;}
        Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.box(id);String prefix="Your wood box contains: ";StringBuilder b=new StringBuilder(prefix);
        for(Map.Entry<Integer,Integer> e:rows.entrySet()){
            String entry=Integer.toString(e.getValue());if(!spirit(e.getKey()))entry+="/"+capacity(p,box,e.getKey());entry+=" "+Native950Production.name(e.getKey());
            if(b.length()+entry.length()+2>240&&b.length()>prefix.length()){p.sendMessage(b.toString());b=new StringBuilder(prefix);}
            if(b.length()>prefix.length())b.append(", ");b.append(entry);
        }
        p.sendMessage(b.toString());return true;
    }
    /** Grove rewards go to the box before backpack delivery, preserving the floor fallback. */
    static boolean collect(Player p,int id){
        if(!live(p)||!extra(id)||grove(p)<1)return false;
        if(grove(p)>=2)for(int s=0;s<28;s++){
            Item held=p.getInventory().getItem(s);if(held==null||!box(held.getId())||!plain(held))continue;
            Guard g=new Guard(p);int before=g.before.getOrDefault(id,0);
            if(before>=capacity(p,Native950WoodcuttingTables.box(held.getId()),id)||before==0&&g.before.size()>=30)continue;
            Native950Containers.EquipmentChange check=Native950Skilling.containers(p).prepareStateCheck();
            if(!p.getControlerManager().canAddInventoryItem(id,1)||!g.current()||grove(p)<2||check.commit().moved==0)return false;
            g.map.put(id,before+1);return true;
        }
        return Native950Skilling.giveItem(p,id,1);
    }
    /** Bank both paths independently; depositing a box retains its wood spirits. */
    public static boolean empty(Player p,int id,boolean bankOpen,boolean spirits){return empty(p,id,bankOpen,spirits,p==null?-1:heldSlot(p,id));}
    static boolean empty(Player p,int id,boolean bankOpen,boolean spirits,int boxSlot){
        if(!box(id)||p==null)return false;if(!bankOpen){p.sendMessage("<col=eb2f2f>You can only empty your wood box into your bank.</col>");if(selected(p,id,boxSlot))Native950GatheringPopups.backpack(p,boxSlot,"You can only empty your<br>wood box into your<br>bank.",true);return true;}
        if(!live(p))return false;menus(id);Guard g=new Guard(p);if(g.before.isEmpty())return true;
        Item[][] tabs=p.getBank().bankTabs;if(tabs==null||tabs.length!=1||tabs[0]==null)return false;Item[] original=tabs[0];
        List<Item> next=new ArrayList<>();Item[] before=new Item[original.length];for(int i=0;i<original.length;i++){before[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));}
        Map<Integer,Integer> left=new TreeMap<>(g.before);long total=0;
        for(Map.Entry<Integer,Integer> e:g.before.entrySet()){
            if(spirit(e.getKey())!=spirits)continue;int found=-1;for(int i=0;i<next.size();i++)if(next.get(i).getId()==e.getKey()&&plain(next.get(i))){found=i;break;}
            if(found<0&&next.size()>=Bank.MAX_BANK_SIZE)continue;
            long count=(found<0?0L:next.get(found).getAmount())+e.getValue();if(count>Integer.MAX_VALUE)continue;
            if(found<0)next.add(new Item(e.getKey(),e.getValue()));else next.set(found,new Item(e.getKey(),(int)count));left.remove(e.getKey());total+=e.getValue();
        }
        if(total==0)return true;Native950Containers.EquipmentChange check=Native950Skilling.containers(p).prepareStateCheck();
        for(Map.Entry<Integer,Integer> e:g.before.entrySet())if(!left.containsKey(e.getKey())&&!p.getControlerManager().canAddInventoryItem(e.getKey(),e.getValue()))return false;
        if(!g.current()||p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;
        for(int i=0;i<original.length;i++)if(!Native950ItemState.same(original[i],before[i]))return false;
        if(check.commit().moved==0)return false;
        p.getBank().bankTabs=new Item[][]{next.toArray(new Item[0])};g.map.clear();g.map.putAll(left);p.getBank().refreshItems();
        p.sendMessage("You empty "+total+" item"+(total==1?"":"s")+" from your wood box into your bank.",true);return true;
    }
    public static void deposited(Player p,int id){if(box(id))empty(p,id,true,false);}
    /** A spirit debit remains guarded until the enclosing log/container transaction commits. */
    static final class Debit {
        final Guard g;final int id,n,boxSlot;final Item held;final Native950ItemState heldState;
        Debit(Player p,int id,int n,int boxSlot){g=new Guard(p);this.id=id;this.n=n;this.boxSlot=boxSlot;held=p.getInventory().getItem(boxSlot);heldState=Native950ItemState.capture(held);}
        boolean current(){return g.current()&&grove(g.p)>=1&&g.p.getInventory().getItem(boxSlot)==held&&heldState.equals(Native950ItemState.capture(held))&&g.before.getOrDefault(id,0)>=n;}
        void apply(){if(rows(g.p)!=g.map||!g.map.equals(g.before))throw new IllegalStateException("Wood box changed during committed spirit delivery");int left=g.before.get(id)-n;if(left==0)g.map.remove(id);else g.map.put(id,left);}
    }
    static int spiritCount(Player p,int id){if(!live(p)||!spirit(id)||grove(p)<1)return 0;for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&box(i.getId())&&plain(i))return rows(p).getOrDefault(id,0);}return 0;}
    static Debit debit(Player p,int id,int n){if(n<=0||spiritCount(p,id)<n)return null;for(int s=0;s<28;s++){Item i=p.getInventory().getItem(s);if(i!=null&&box(i.getId())&&plain(i))return new Debit(p,id,n,s);}return null;}
    public static int[] snapshot(Player p){
        if(p==null||rows(p).isEmpty())return new int[0];Map<Integer,Integer> rows=rows(p);int[] out=new int[3+rows.size()*2];out[0]=MARKER;out[1]=VERSION;out[2]=rows.size();int i=3;
        for(Map.Entry<Integer,Integer> e:rows.entrySet()){out[i++]=e.getKey();out[i++]=e.getValue();}return validate(out);
    }
    public static int[] validate(int[] a){
        if(a==null||a.length==0)return new int[0];if(a.length>2+Native950WoodcuttingTables.boxes().size()*62)throw new IllegalArgumentException("Wood box state too large");
        if(a[0]==MARKER){
            if(a.length<3||a[1]!=VERSION||a[2]<1||a[2]>MAX_ROWS||a.length!=3+a[2]*2)throw new IllegalArgumentException("Invalid shared wood box");
            int last=-1;for(int i=3;i<a.length;i+=2){int id=a[i],n=a[i+1];if(id<=last||!allowed(id)||n<1||!spirit(id)&&n>MAX_LEGACY_AMOUNT)throw new IllegalArgumentException("Invalid shared wood box row");last=id;}return a.clone();
        }
        // Preserve strict old per-box validation. Migration merges all custody without dropping excess legacy stock.
        int i=0,lastBox=-1;while(i<a.length){if(i+2>a.length)throw new IllegalArgumentException("Truncated wood box");int id=a[i++],types=a[i++];Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.box(id);
            if(box==null||id<=lastBox||types<1||types>30||i+types*2>a.length)throw new IllegalArgumentException("Invalid old wood box");lastBox=id;int last=-1;
            for(int t=0;t<types;t++){int item=a[i++],n=a[i++];if(item<=last||!Native950WoodcuttingItems.storable(box,item)||n<1||n>box.maximumCapacity())throw new IllegalArgumentException("Invalid old wood box row");last=item;}
        }return a.clone();
    }
    public static void restore(Player p,int[] a){
        int[] values=validate(a);Map<Integer,Integer> out=new TreeMap<>();int i=0;
        if(values.length>0&&values[0]==MARKER){for(i=3;i<values.length;i+=2)out.put(values[i],values[i+1]);}
        else while(i<values.length){i++;int n=values[i++];for(int t=0;t<n;t++){int id=values[i++],amount=values[i++];out.put(id,Math.addExact(out.getOrDefault(id,0),amount));}}
        p.getTemporaryAttributtes().remove(LEGACY);p.getTemporaryAttributtes().put(KEY,out);
    }
}
