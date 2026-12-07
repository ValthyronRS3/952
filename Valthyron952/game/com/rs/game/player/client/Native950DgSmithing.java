package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Daemonheim retains ordinary Make-X forging, not the surface heat/progress system.
 * Wiki Smithing tables and paired6922..6931 bind280 products;6921 binds ten bars.
 * Ordinary forging is two ticks and smelting four. The20 new guard/lantern pages omit
 * timing; they provisionally retain the two-tick forging-family cadence, not ritual timing.
 */
final class Native950DgSmithing {
    static final int HAMMER=17883;
    static final int[] ANVILS={50195,50196,50197,50198,50199,50200,50201,50202,50203,54257,54258,54259,54260,54885,54886,54887,55813,55814,55815,37316};
    static final int[] FURNACES={50191,50192,50193,54884,55812,56031};
    static final class Row {int id,category,level,material,used,quantity,ticks,tool;double xp;String name;boolean smelting(){return category==6921;}}
    private static final class Data {
        static final Row[] ROWS=read();
        static Row[] read(){try(InputStreamReader in=new InputStreamReader(Native950DgSmithing.class.getResourceAsStream("/native950/dg-smithing-950.json"),StandardCharsets.UTF_8)){
            Row[] rows=new Gson().fromJson(in,Row[].class);if(rows.length!=290)throw new IllegalStateException("Daemonheim Smithing roster");return rows;
        }catch(Exception bad){throw new IllegalStateException("Daemonheim Smithing data",bad);}}
    }
    private static Object verified;
    private Native950DgSmithing(){}
    static Row[] rows(){return Data.ROWS.clone();}
    static Row row(int id){for(Row r:Data.ROWS)if(r.id==id)return r;return null;}
    static boolean isDungeonItem(int id){for(Row r:Data.ROWS)if(r.id==id||r.material==id||id==HAMMER)return true;return false;}
    static boolean anvil(int id){for(int i:ANVILS)if(i==id)return true;return false;}
    static boolean furnace(int id){for(int i:FURNACES)if(i==id)return true;return false;}
    static boolean handles(WorldObject o,int option){return o!=null&&option==1&&Native950DgFloor.at(o)!=null&&(anvil(o.getId())||furnace(o.getId()));}
    static boolean acceptsItem(WorldObject o,int id){if(!handles(o,1))return false;for(Row r:Data.ROWS)if(r.material==id&&r.smelting()==furnace(o.getId()))return true;return false;}
    static synchronized void verify(){
        if(verified!=null&&verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/dg-smithing-950.properties");Native950ProductionMenu.verifyCacheBindings();
        Set<Integer> ids=new HashSet<>();int[] counts=new int[11];
        for(Row r:Data.ROWS){ItemDefinitions d=ItemDefinitions.getItemDefinitions(r.id);
            if(!ids.add(r.id)||!d.loaded||!r.name.equals(d.name)||r.category<6921||r.category>6931||r.level<1||r.level>99||r.quantity<1||r.used<1||r.used>5
                ||r.tool!=(r.smelting()?0:HAMMER)||r.ticks!=(r.smelting()?4:2)||d.getCSOpcode(2640,0)!=14||d.getCSOpcode(2641,0)!=0||d.getCSOpcode(2645,0)!=r.level
                ||d.getCSOpcode(2650,0)!=r.tool||d.getCSOpcode(2653,1)!=r.quantity||d.getCSOpcode(2655,0)!=r.material||d.getCSOpcode(2665,0)!=r.used
                ||d.getCSOpcode(2696,0)!=14||d.getCSOpcode(2697,0)!=Math.round(r.xp*10))throw new IllegalStateException("Changed Daemonheim recipe "+r.id);
            for(int n=1;n<10;n++)if(d.getCSOpcode(2655+n,0)!=0||d.getCSOpcode(2674+n,0)!=0)throw new IllegalStateException("Additional Daemonheim material "+r.id);
            ClientScriptMap e=ClientScriptMap.getMap(r.category);if(e.getIntValue(counts[r.category-6921]++)!=r.id)throw new IllegalStateException("Changed Daemonheim product order");
        }
        for(int i=0;i<counts.length;i++)if(counts[i]!=(i==0?10:28))throw new IllegalStateException("Incomplete Daemonheim category");
        for(int id:ANVILS)if(!"Smith".equals(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id).options[0]))throw new IllegalStateException("Changed dungeon anvil "+id);
        for(int id:FURNACES)if(!"Smelt".equals(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id).options[0]))throw new IllegalStateException("Changed dungeon furnace "+id);
        verified=Cache.STORE;
    }
    static boolean hammer(Player p){Native950DgFloor floor=Native950DgFloor.of(p);
        return floor!=null&&!floor.ended&&floor.member(p)&&floor.contains(p)
            ||Native950QuestExchange.ordinaryHeld(p,HAMMER,1)||p.getDungeoneeringToolbelt().containsTool(HAMMER);}
    /** CS7090's exact17883 tool test reads3010 (parent1107 bit9), not the old910 belt bit. */
    static void publishHammer(Player p,boolean available){verify();p.getVarsManager().setVarBit(3010,available?1:0);
        Native950InventionScreens.send(p,com.rs.network.protocol.modern950.Native950Packets.varp(1107,p.getVarsManager().getValue(1107)));}
    static boolean usable(Player p,WorldObject o,Native950DgFloor f){return p!=null&&f!=null&&f.high&&!f.ended&&Native950DgFloor.of(p)==f&&f.contains(p)&&f.contains(o)
        &&Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&!p.isUnderCombat()&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&(anvil(o.getId())||furnace(o.getId()));}
    static int maximum(Player p,Row r){return p.getSkills().getLevel(Skills.SMITHING)<r.level||r.tool!=0&&!hammer(p)||!Native950QuestExchange.ordinaryHeld(p,r.material,r.used)?0:Math.min(28,p.getInventory().getAmountOf(r.material)/r.used);}
    static final class Context {
        final Native950DgFloor floor;final WorldObject station;final int id,type,rotation;final WorldTile location,origin;final Object controller,channel;
        Item[] items;int[] ids,amounts;Native950ItemState[] states;
        Context(Player p,WorldObject o){floor=Native950DgFloor.of(p);station=o;id=o.getId();type=o.getType();rotation=o.getRotation();location=new WorldTile(o);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();capture(p);}
        void capture(Player p){items=p.getInventory().items.getItems().clone();ids=new int[28];amounts=new int[28];states=new Native950ItemState[28];for(int n=0;n<28;n++)if(items[n]!=null){ids[n]=items[n].getId();amounts[n]=items[n].getAmount();if(Native950ItemState.supported(items[n]))states[n]=Native950ItemState.capture(items[n]);}}
        boolean environment(Player p){return usable(p,station,floor)&&origin.matches(p)&&station.getId()==id&&station.getType()==type&&station.getRotation()==rotation&&station.matches(location)
            &&World.getObjectWithType(location,type)==station&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller;}
        boolean unchanged(Player p){if(!environment(p))return false;for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=items[n]||i!=null&&(i.getId()!=ids[n]||i.getAmount()!=amounts[n]||states[n]==null||!Native950ItemState.supported(i)||!states[n].equals(Native950ItemState.capture(i))))return false;}return true;}
    }
    static void open(Player p,WorldObject o,int selected){
        verify();Native950DgFloor f=Native950DgFloor.of(p);if(!usable(p,o,f)){if(f!=null&&!f.high)p.sendMessage("Smithing is only available on high complexity.");return;}
        publishHammer(p,true);
        Context c=new Context(p,o);List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(Row r:Data.ROWS){if(r.smelting()!=furnace(o.getId())||selected>=0&&r.material!=selected)continue;
            choices.add(Native950ProductionMenu.Choice.nativeProduct(r.name,r.id,()->c.unchanged(p)?maximum(p,r):0,
                ()->!c.unchanged(p)?"The station or your materials have changed.":p.getSkills().getLevel(Skills.SMITHING)<r.level?"You need Smithing level "+r.level+".":r.tool!=0&&!hammer(p)?"You need a hammer to smith this.":!Native950QuestExchange.ordinaryHeld(p,r.material,r.used)?"You do not have enough dungeon materials.":null,
                n->{if(c.unchanged(p))p.getActionManager().setAction(new Work(c,r,n));}));
        }
        if(!choices.isEmpty())p.getInterfaceManager().getNative950ProductionMenu().openChoices(furnace(o.getId())?"Smelt":"Smith",choices);
    }
    static final class Work extends Action {
        final Context c;final Row r;int left;boolean stopped,busy;
        Work(Context c,Row r,int n){this.c=c;this.r=r;left=n;}
        public boolean start(Player p){if(left<1||left>28||!c.unchanged(p)||maximum(p,r)<left)return false;p.setNextFaceWorldTile(c.station);setActionDelay(p,r.ticks-1);return true;}
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&c.unchanged(p)&&maximum(p,r)>0&&Native950RunecraftingBow.free(p)&&Native950InventionScreens.centralFree(p);}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;try{
            Native950DgRingArtisan.Claim artisan=new Native950DgRingArtisan.Claim(p,r.used>1);
            if(!Native950QuestExchange.exchange(p,new Item[]{new Item(r.material,artisan.cost(r.used))},new Item[]{new Item(r.id,r.quantity)},()->left,()->process(p)&&artisan.current(p),()->left--))return end(p);
            Native950DgTasks.produced(p,r.id);c.capture(p);p.setNextAnimation(new Animation(r.smelting()?32626:22143));p.getSkills().addXp(Skills.SMITHING,r.xp);p.addSmithingActions();return left>0?r.ticks-1:end(p);
        }finally{busy=false;}}
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
