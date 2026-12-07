package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.utils.Utils;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * BIG8 Archaeology: [[Tetracompass (powered)]] and the [[ancient casket]] (RS3 wiki, fetched 27 Sep 2026).
 *
 * <p>The four tetracompass pieces combine through the cache restoration row 49956 (workbench). "Power" beside the
 * mysterious monolith turns the unpowered tetracompass into the powered one, which points to one of the wiki's 71
 * dig locations ({@code archaeology-tetracompass-950.tsv}). "Excavate" there (Archaeology 50, a mattock, about
 * 60 ticks per the wiki recipe estimate) consumes it for an ancient casket. Opening a casket rolls the wiki tables:
 * 3-5 artefacts, 4-6 material rolls, 2-4 supplies, 1-2 complete tomes, an elite or master sealed clue, the key roll
 * and one miscellaneous drop ({@code archaeology-casket-950.tsv}). Rewards go to the backpack, then the bank.</p>
 *
 * <p>Observe uses the actual996 compass and per-item saved targets. Powering takes ten ticks for970 base XP.
 * The sixty-tick excavation duration is the Wiki's explicitly rough estimate. Its existing830 animation is not
 * independently verified. Casket rows whose Wiki rarity is blank remain omitted.</p>
 */
public final class Native950ArchaeologyTetracompass {
    public static final int UNPOWERED = 49956, POWERED = 49957, CASKET = 49958, TOME = 49976;
    static final int DIG_RADIUS = 0, DIG_TICKS = 60, MONOLITH_RANGE = 8;
    static final class Row { final String section; final int item, min, max, num, den; Row(String[] c) { section = c[0]; item = Integer.parseInt(c[1]); min = Integer.parseInt(c[2]); max = Integer.parseInt(c[3]); num = Integer.parseInt(c[4]); den = Integer.parseInt(c[5]); } }
    private static List<int[]> locations;
    private static List<Row> rows;
    private Native950ArchaeologyTetracompass() { }

    static synchronized List<int[]> locations() {
        if (locations != null) return locations;
        List<int[]> out = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology-tetracompass-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                out.add(new int[]{Integer.parseInt(c[0]), Integer.parseInt(c[1])});
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return locations = Collections.unmodifiableList(out);
    }
    static synchronized List<Row> rows() {
        if (rows != null) return rows;
        List<Row> out = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology-casket-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                out.add(new Row(line.split("\t")));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return rows = Collections.unmodifiableList(out);
    }

    public static boolean handles(int itemId, String option) {
        if (itemId == UNPOWERED) return "Power".equals(option);
        if (itemId == POWERED) return "Observe".equals(option) || "Excavate".equals(option);
        if (itemId == CASKET) return "Open".equals(option);
        return false;
    }
    public static boolean item(Player p, int slot, int itemId, String option) {
        if(itemId==CASKET)return open(p)!=null;
        if(!Native950ArchaeologyUi.live(p)||slot<0||slot>=28)return false;
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=itemId)return false;
        int op="Excavate".equals(option)?3:1;
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        Native950ItemState state;try{state=Native950ItemState.capture(item);}catch(IllegalArgumentException invalid){return false;}
        if(!p.getControlerManager().processButtonClick(1473,5,slot,itemId,Native950ActionRouter.packetIdFor(op)))return false;
        if(!Native950ArchaeologyUi.live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!p.matches(origin)
                ||p.getInventory().getItem(slot)!=item||item.getId()!=itemId||!Native950ItemState.supported(item)||!Native950ItemState.capture(item).equals(state))return false;
        if(itemId==UNPOWERED)return power(p,slot);
        if(itemId==POWERED&&"Observe".equals(option))return Native950ArchaeologyCompassUi.open(p,slot);
        return itemId==POWERED&&startDig(p);
    }

    /** One-based location index is durable per-item state; zero means a pre-existing unassigned compass. */
    static boolean compass(Item item){
        if(item==null||item.getId()!=POWERED||item.getAmount()!=1||item.getCharges()<0||item.getCharges()>locations().size())return false;
        if(item.getAttributes()!=null)for(com.rs.game.player.TemporaryAttributes.Key key:item.getAttributes().keySet())
            if(key!=com.rs.game.player.TemporaryAttributes.Key.ITEM_UUID)return false;
        return Native950ItemState.supported(item);
    }
    static int[] legacyTarget(Player p){
        byte[] raw=Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_FIELD);
        if(raw==null)return new int[]{-1,-1,0};
        // Read only the stable v1 prefix. Research/bench sections and opaque suffixes are never rewritten here.
        if(raw.length<21||raw[0]!=1)return null;
        java.nio.ByteBuffer in=java.nio.ByteBuffer.wrap(raw);int x=in.getInt(12),y=in.getInt(16),plane=raw[20]&255;
        if(x==-1&&y==-1&&plane==0)return new int[]{-1,-1,0};
        for(int[] l:locations())if(l[0]==x&&l[1]==y&&plane==0)return new int[]{x,y,0};
        return null;
    }
    static int[] target(Player p,Item item,boolean create){
        if(!compass(item))return null;int index=item.getCharges();
        if(index>0){int[] l=locations().get(index-1);return new int[]{l[0],l[1],0};}
        int[] legacy=legacyTarget(p);if(legacy==null)return null;
        if(legacy[0]>=0)return legacy;
        if(!create)return null;int[] l=locations().get(Utils.random(locations().size()));return new int[]{l[0],l[1],0};
    }
    static int first(Player p,int id){for(int s=0;s<28;s++){Item item=p.getInventory().getItem(s);if(item!=null&&item.getId()==id)return s;}return -1;}
    /** Also used by the time-sprite chat cue, independently of the compass window. */
    static String direction(int dx,int dy){String[] names={"east","north-east","north","north-west","west","south-west","south","south-east"};return names[(int)Math.round(((Math.toDegrees(Math.atan2(dy,dx))+360)%360)/45.0)%8];}
    static int[] target(Player p,boolean create){int slot=first(p,POWERED);if(slot<0)return null;Item item=create?assigned(p,slot):p.getInventory().getItem(slot);return target(p,item,false);}
    static int locationIndex(int[] target){if(target!=null)for(int n=0;n<locations().size();n++){int[] l=locations().get(n);if(l[0]==target[0]&&l[1]==target[1]&&target[2]==0)return n+1;}return 0;}
    static Item powered(int index){Item result=new Item(POWERED,1,false,index);result.generateUUID();return result;}
    static Item assigned(Player p,int slot){
        Item item=slot<0||slot>=28?null:p.getInventory().getItem(slot);if(!compass(item))return null;
        if(item.getCharges()>0)return item;int index=locationIndex(target(p,item,true));if(index==0)return null;
        Item result=powered(index);if(!replace(p,slot,item,result,()->p.getInventory().getItem(slot)==item))return null;
        return p.getInventory().getItem(slot);
    }
    static boolean replace(Player p,int slot,Item source,Item result,java.util.function.BooleanSupplier guard){
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||source==null||!Native950ArchaeologyUi.live(p)||!guard.getAsBoolean())return false;
        Native950Containers.EquipmentChange exchange=containers.prepareItemExchange(new int[]{slot},new int[]{source.getId()},new int[]{1},new Item[]{result});
        if(exchange.result.moved==0)return false;Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        Native950FeatureState features=Native950FeatureState.stored(p);
        if(!p.getControlerManager().canDeleteInventoryItem(source.getId(),1)||!p.getControlerManager().canAddInventoryItem(result.getId(),1))return false;
        if(!Native950ArchaeologyUi.live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!p.matches(origin)
                ||Native950FeatureState.stored(p)!=features||p.getInventory().getItem(slot)!=source||!guard.getAsBoolean())return false;
        return exchange.commit().moved>0;
    }
    static WorldObject monolith(Player p){
        for(int dx=-MONOLITH_RANGE;dx<=MONOLITH_RANGE;dx++)for(int dy=-MONOLITH_RANGE;dy<=MONOLITH_RANGE;dy++){
            WorldObject o=World.getObjectWithType(new WorldTile(p.getX()+dx,p.getY()+dy,p.getPlane()),10);
            if(Native950ArchaeologyRelics.isMonolith(o))return o;
        }return null;
    }
    static boolean nearMonolith(Player p){return monolith(p)!=null;}
    public static boolean power(Player p){return power(p,first(p,UNPOWERED));}
    static boolean power(Player p,int slot){
        WorldObject source=monolith(p);if(source==null){p.sendMessage("You need to be next to the mysterious monolith to power the tetracompass.");return false;}
        Item item=slot<0?null:p.getInventory().getItem(slot);
        if(!Native950ArchaeologyUi.live(p)||item==null||item.getId()!=UNPOWERED||!Native950ItemState.capture(item).isEmpty())return false;
        p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Power(p,slot,item,source));
    }
    static final class Claim {
        final int slot,id;final Item item;final Native950ItemState state;final Object controller,channel;final WorldTile origin;
        Claim(Player p,int slot,Item item){this.slot=slot;this.item=item;id=item.getId();state=Native950ItemState.capture(item);controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);}
        boolean current(Player p){return Native950ArchaeologyUi.live(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.matches(origin)
            &&!Native950Thieving.underCombat(p)&&p.getInventory().getItem(slot)==item&&item.getId()==id&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).equals(state);}
    }
    private static final class Power extends Action {
        final Claim claim;final WorldObject monolith;
        Power(Player p,int slot,Item item,WorldObject monolith){claim=new Claim(p,slot,item);this.monolith=monolith;}
        public boolean start(Player p){if(!process(p))return false;setActionDelay(p,9);return true;}
        public boolean process(Player p){return claim.current(p)&&World.getObjectWithType(monolith,monolith.getType())==monolith;}
        public int processWithDelay(Player p){
            if(process(p)&&replace(p,claim.slot,claim.item,powered(1+Utils.random(locations().size())),()->process(p))){
                Native950Archaeology.addXp(p,970,false);p.sendMessage("The monolith powers the tetracompass. It begins to point somewhere...");
            }return -1;
        }
        public void stop(Player p){setActionDelay(p,1);}
    }
    public static void observe(Player p){int slot=first(p,POWERED);if(slot>=0)Native950ArchaeologyCompassUi.open(p,slot);}
    static boolean at(Player p,int[] target){return target!=null&&p.getPlane()==target[2]&&p.getX()==target[0]&&p.getY()==target[1];}
    static int matching(Player p){for(int slot=0;slot<28;slot++)if(at(p,target(p,p.getInventory().getItem(slot),false)))return slot;return -1;}
    public static boolean atTarget(Player p){return matching(p)>=0;}
    public static boolean startDig(Player p){
        if(p.getSkills().getLevel(Skills.ARCHAEOLOGY)<50){p.sendMessage("You need an Archaeology level of 50 to excavate with a tetracompass.");return false;}
        if(Native950Archaeology.mattock(p)<0){p.sendMessage("You need a mattock to excavate here.");return false;}
        int slot=matching(p);if(slot<0){p.sendMessage("Nothing seems to be buried here. Observe the tetracompass to find the spot.");return false;}
        Item item=assigned(p,slot);if(item==null)return false;p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Dig(p,slot,item));
    }
    static void progress(Player p,int percent){
        p.getNextHitBars().removeIf(bar->bar instanceof com.rs.game.hitbar.impl.MiningHitBar&&bar.getType()==com.rs.game.hitbar.impl.MiningHitBar.PROGRESS);
        p.getNextHitBars().add(percent<0?com.rs.game.hitbar.impl.MiningHitBar.removeProgress():com.rs.game.hitbar.impl.MiningHitBar.progress(percent));
    }
    private static final class Dig extends Action {
        final Claim claim;int ticks;
        Dig(Player p,int slot,Item item){claim=new Claim(p,slot,item);}
        public boolean start(Player p){if(!process(p))return false;p.setNextAnimation(new Animation(830));progress(p,0);setActionDelay(p,0);p.sendMessage("You begin excavating...");return true;}
        public boolean process(Player p){return claim.current(p)&&p.getSkills().getLevel(Skills.ARCHAEOLOGY)>=50&&Native950Archaeology.mattock(p)>=0&&at(p,target(p,claim.item,false));}
        public int processWithDelay(Player p){
            if(!process(p))return -1;ticks++;progress(p,ticks*100/DIG_TICKS);
            if(ticks%4==0)p.setNextAnimation(new Animation(830));if(ticks<DIG_TICKS)return 0;
            if(replace(p,claim.slot,claim.item,new Item(CASKET,1),()->process(p))){p.sendMessage("<col=00ff00>You uncover an ancient casket!</col>");Native950ArchaeologyCompassUi.tick(p);}
            return -1;
        }
        public void stop(Player p){progress(p,-1);p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
    }
    // ------------------------------------------------------------------- casket
    static final int[][] MISC_SALVAGE = {{47284, 2}, {47304, 2}, {47314, 2}, {47294, 2}};
    static final int[] PAGES = {19604, 19605, 19606, 19607, 19600, 19601, 19602, 19603, 3827, 3828, 3829, 3830, 3831, 3832, 3833, 3834, 19608, 19609, 19610, 19611};
    /** Rolls one casket's loot (wiki Ancient casket). */
    public static List<Item> loot(Player p) {
        List<Item> out = new ArrayList<>();
        roll(out, "artefact", 3 + Utils.random(3));
        roll(out, "material", 4 + Utils.random(3));
        roll(out, "supply", 2 + Utils.random(3));
        for (Row r : rows()) if (r.section.equals("tome")) out.add(new Item(r.item, r.min + Utils.random(r.max - r.min + 1)));
        roll(out, "clue", 1);
        for (Row r : rows()) if (r.section.equals("key") && Utils.random(r.den) < r.num) out.add(new Item(r.item, 1));
        int m = Utils.random(100);
        if (m < 1) out.add(p.getSkills().getLevelForXp(Skills.FARMING) >= 99 ? new Item(48770, 1) : new Item(995, 100000));
        else if (m < 2) out.add(new Item(49566, 1));
        else if (m < 6) out.add(new Item(31867, 50 + Utils.random(31)));
        else if (m < 14) out.add(new Item(28550, 1));
        else if (m < 26) { out.add(new Item(48768, 3)); out.add(new Item(48764, 3)); }
        else if (m < 38) { out.add(new Item(28547 + Utils.random(3), 1)); out.add(new Item(42954, 50)); }
        else if (m < 52) for (int[] s : MISC_SALVAGE) out.add(new Item(s[0], s[1]));
        else if (m < 68) { int n = 2 + Utils.random(3); for (int i = 0; i < n; i++) out.add(new Item(PAGES[Utils.random(PAGES.length)], 1)); }
        else if (m < 84) { out.add(new Item(49423, 50)); out.add(new Item(12163, 50)); }
        else { out.add(new Item(989, 10)); out.add(new Item(42954, 50)); }
        return merge(out);
    }
    static void roll(List<Item> out, String section, int times) {
        List<Row> table = new ArrayList<>(); int total = 0;
        for (Row r : rows()) if (r.section.equals(section)) { table.add(r); total += r.num * (10000 / r.den); }
        if (table.isEmpty() || total <= 0) return;
        for (int i = 0; i < times; i++) {
            int pick = Utils.random(total), seen = 0;
            for (Row r : table) { seen += r.num * (10000 / r.den); if (pick < seen) { out.add(new Item(r.item, r.min + Utils.random(r.max - r.min + 1))); break; } }
        }
    }
    static List<Item> merge(List<Item> in) {
        LinkedHashMap<Integer, Integer> m = new LinkedHashMap<>();
        for (Item i : in) m.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : m.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }
    public static List<Item> open(Player p) {
        if (!p.getInventory().containsItem(CASKET, 1)) return null;
        if (p.getInventory().getFreeSlots() + (p.getBank().hasBankSpace() ? 25 : 0) < 25 && p.getInventory().getFreeSlots() < 25) {
            p.sendMessage("You need a combined total of 25 free spaces in your backpack or bank to open the casket."); return null;
        }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(CASKET, 1)}, new Item[0])) return null;
        List<Item> loot = loot(p);
        for (Item i : loot) deliver(p, i);
        p.sendMessage("You open the ancient casket and find " + loot.size() + " kinds of treasure.");
        return loot;
    }
    static void deliver(Player p, Item reward) {
        if (Native950Skilling.canGiveItems(p, new Item[]{reward}) && Native950Skilling.giveItems(p, new Item[]{reward})) return;
        ItemDefinitions type = Native950CacheItems.definition(reward.getId());
        com.rs.game.player.Bank bank = p.getBank();
        if (bank != null && type != null && Native950Banking.bankable(type) && (bank.getItem(reward.getId()) != null || bank.hasBankSpace())) {
            bank.addItem(new Item(reward.getId(), reward.getAmount()), false);
            p.sendMessage(reward.getAmount() + " x " + Native950Production.name(reward.getId()) + " was sent to your bank.");
            return;
        }
        World.addGroundItem(new Item(reward.getId(), reward.getAmount()), new WorldTile(p), p, true, 60, 0, false);
    }

    public static void verifyCacheBindings() {
        if (locations().size() != 71) throw new IllegalStateException("Tetracompass locations changed: " + locations().size());
        for (int id : new int[]{UNPOWERED, POWERED, CASKET, TOME}) if (Native950CacheItems.definition(id) == null) throw new IllegalStateException("Tetracompass item " + id);
        for (Row r : rows()) if (Native950CacheItems.definition(r.item) == null) throw new IllegalStateException("Casket item " + r.item);
    }
}
