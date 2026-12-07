package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.List;

/** Daemonheim's original spinning6898 and three sewn armour roots,190 products.
 * Every armour/orb consumes one dungeon spool, unlike surface thread's five uses.
 * Necromancy armour requires already ensouled cloth/thread; this is not a ritual shortcut.
 * Missing new-armour Wiki cadence retains the existing three-tick sewing-family policy.
 */
final class Native950DgCrafting {
    static final int NEEDLE=17446,NEEDLE_BIT=3014;
    static final int[] WHEELS={49934,49935,49936,53749,55566};
    static final class Product {
        final int category,id,level,input,amount,thread,ticks,animation;final double xp;
        Product(int category,int id,int level,double xp,int input,int amount,int thread,int ticks,int animation){this.category=category;this.id=id;this.level=level;this.xp=xp;this.input=input;this.amount=amount;this.thread=thread;this.ticks=ticks;this.animation=animation;}
        boolean spin(){return category==6898;}
        int family(){return spin()?0:category>=6899&&category<=6908?1:category>=6909&&category<=6918?2:3;}
    }
    static final Product[] PRODUCTS={
        new Product(6898,17468,1,2.5,17448,1,0,2,13742),
        new Product(6898,17470,10,3.0,17450,1,0,2,13742),
        new Product(6898,17472,20,3.6,17452,1,0,2,13742),
        new Product(6898,17474,30,4.3,17454,1,0,2,13742),
        new Product(6898,17476,40,5.2,17456,1,0,2,13742),
        new Product(6898,17478,50,6.2,17458,1,0,2,13742),
        new Product(6898,17480,60,7.5,17460,1,0,2,13742),
        new Product(6898,17482,70,9.0,17462,1,0,2,13742),
        new Product(6898,17484,80,10.7,17464,1,0,2,13742),
        new Product(6898,17486,90,12.9,17466,1,0,2,13742),
        new Product(6899,17151,1,12.5,17468,1,17447,1,13245),
        new Product(6899,16911,2,14.2,17468,1,17447,2,13245),
        new Product(6899,16735,4,31.8,17468,2,17447,1,13245),
        new Product(6899,27724,6,52.8,17468,3,17447,1,13245),
        new Product(6899,16845,6,52.8,17468,3,17447,1,13245),
        new Product(6899,17217,8,96.5,17468,5,17447,1,13245),
        new Product(6899,27937,8,19.3,17468,1,17447,1,13245),
        new Product(6900,17153,10,21.0,17470,1,17447,1,13246),
        new Product(6900,16913,12,22.7,17470,1,17447,2,13246),
        new Product(6900,16737,14,48.8,17470,2,17447,1,13246),
        new Product(6900,27726,16,78.3,17470,3,17447,2,13246),
        new Product(6900,16847,16,78.3,17470,3,17447,1,13246),
        new Product(6900,17219,18,139.0,17470,5,17447,1,13246),
        new Product(6900,27939,18,27.8,17470,1,17447,1,13246),
        new Product(6901,17155,20,29.5,17472,1,17447,1,13247),
        new Product(6901,16915,22,31.2,17472,1,17447,4,13247),
        new Product(6901,16739,24,65.8,17472,2,17447,1,13247),
        new Product(6901,27728,26,103.8,17472,3,17447,4,13247),
        new Product(6901,16849,26,103.8,17472,3,17447,4,13247),
        new Product(6901,17221,28,181.5,17472,5,17447,4,13247),
        new Product(6901,27941,28,36.3,17472,1,17447,1,13247),
        new Product(6902,17157,30,38.0,17474,1,17447,1,13248),
        new Product(6902,16917,32,39.7,17474,1,17447,1,13248),
        new Product(6902,16741,34,82.8,17474,2,17447,1,13248),
        new Product(6902,27730,36,129.3,17474,3,17447,1,13248),
        new Product(6902,16851,36,129.3,17474,3,17447,1,13248),
        new Product(6902,17223,38,224.0,17474,5,17447,1,13248),
        new Product(6902,27943,38,44.8,17474,1,17447,1,13248),
        new Product(6903,17159,40,46.5,17476,1,17447,1,13249),
        new Product(6903,16919,42,48.2,17476,1,17447,1,13249),
        new Product(6903,16743,44,99.8,17476,2,17447,1,13249),
        new Product(6903,27732,46,154.8,17476,3,17447,1,13249),
        new Product(6903,16853,46,154.8,17476,3,17447,1,13249),
        new Product(6903,17225,48,266.5,17476,5,17447,1,13249),
        new Product(6903,27945,48,53.3,17476,1,17447,1,13249),
        new Product(6904,17161,50,55.0,17478,1,17447,1,13250),
        new Product(6904,16921,52,56.7,17478,1,17447,1,13250),
        new Product(6904,16745,54,116.8,17478,2,17447,1,13250),
        new Product(6904,27734,56,180.3,17478,3,17447,1,13250),
        new Product(6904,16855,56,180.3,17478,3,17447,1,13250),
        new Product(6904,17227,58,309.0,17478,5,17447,1,13250),
        new Product(6904,27947,58,61.8,17478,1,17447,1,13250),
        new Product(6905,17163,60,63.5,17480,1,17447,1,13251),
        new Product(6905,16923,62,65.2,17480,1,17447,1,13251),
        new Product(6905,16747,64,133.8,17480,2,17447,1,13251),
        new Product(6905,27736,66,205.8,17480,3,17447,1,13251),
        new Product(6905,16857,66,205.8,17480,3,17447,1,13251),
        new Product(6905,17229,68,351.5,17480,5,17447,1,13251),
        new Product(6905,27949,68,70.3,17480,1,17447,1,13251),
        new Product(6906,17165,70,72.0,17482,1,17447,1,13252),
        new Product(6906,16925,72,73.7,17482,1,17447,1,13252),
        new Product(6906,16749,74,150.8,17482,2,17447,1,13252),
        new Product(6906,27738,76,231.3,17482,3,17447,1,13252),
        new Product(6906,16859,76,231.3,17482,3,17447,1,13252),
        new Product(6906,17231,78,394.0,17482,5,17447,1,13252),
        new Product(6906,27951,78,78.8,17482,1,17447,1,13252),
        new Product(6907,17167,80,80.5,17484,1,17447,1,13253),
        new Product(6907,16927,82,82.2,17484,1,17447,1,13253),
        new Product(6907,16751,84,167.8,17484,2,17447,1,13253),
        new Product(6907,27740,86,256.8,17484,3,17447,1,13253),
        new Product(6907,16861,86,256.8,17484,3,17447,1,13253),
        new Product(6907,17233,88,436.5,17484,5,17447,1,13253),
        new Product(6907,27953,88,87.3,17484,1,17447,1,13253),
        new Product(6908,17169,90,89.0,17486,1,17447,1,13254),
        new Product(6908,16929,92,90.7,17486,1,17447,1,13254),
        new Product(6908,16753,94,184.8,17486,2,17447,1,13254),
        new Product(6908,27742,96,282.3,17486,3,17447,1,13254),
        new Product(6908,16863,96,282.3,17486,3,17447,1,13254),
        new Product(6908,17235,98,479.0,17486,5,17447,1,13254),
        new Product(6908,27955,98,95.8,17486,1,17447,1,13254),
        new Product(6909,17195,1,13.1,17424,1,17447,1,25594),
        new Product(6909,17297,3,14.8,17424,1,17447,1,25594),
        new Product(6909,17041,5,33.0,17424,2,17447,1,25594),
        new Product(6909,27871,6,52.8,17424,3,17447,1,25594),
        new Product(6909,17319,7,54.6,17424,3,17447,1,25594),
        new Product(6909,17173,9,99.5,17424,5,17447,1,25594),
        new Product(6910,17197,11,21.6,17426,1,17447,1,25594),
        new Product(6910,17299,13,23.3,17426,1,17447,1,25594),
        new Product(6910,17043,15,50.0,17426,2,17447,1,25594),
        new Product(6910,27873,16,78.3,17426,3,17447,1,25594),
        new Product(6910,17321,17,80.1,17426,3,17447,1,25594),
        new Product(6910,17175,19,142.0,17426,5,17447,1,25594),
        new Product(6911,17199,21,30.1,17428,1,17447,1,25594),
        new Product(6911,17301,23,31.8,17428,1,17447,1,25594),
        new Product(6911,17045,25,67.0,17428,2,17447,1,25594),
        new Product(6911,27875,26,103.8,17428,3,17447,1,25594),
        new Product(6911,17323,27,105.6,17428,3,17447,1,25594),
        new Product(6911,17177,29,184.5,17428,5,17447,1,25594),
        new Product(6912,17201,31,38.6,17430,1,17447,1,25594),
        new Product(6912,17303,33,40.3,17430,1,17447,1,25594),
        new Product(6912,17047,35,84.0,17430,2,17447,1,25594),
        new Product(6912,27877,36,129.3,17430,3,17447,1,25594),
        new Product(6912,17325,37,131.1,17430,3,17447,1,25594),
        new Product(6912,17179,39,269.5,17430,5,17447,1,25594),
        new Product(6913,17203,41,47.1,17432,1,17447,1,25594),
        new Product(6913,17305,43,48.8,17432,1,17447,1,25594),
        new Product(6913,17049,45,101.0,17432,2,17447,1,25594),
        new Product(6913,27879,46,154.8,17432,3,17447,1,25594),
        new Product(6913,17327,47,156.6,17432,3,17447,1,25594),
        new Product(6913,17181,49,269.5,17432,5,17447,1,25594),
        new Product(6914,17205,51,55.6,17434,1,17447,1,25594),
        new Product(6914,17307,53,57.3,17434,1,17447,1,25594),
        new Product(6914,17051,55,118.0,17434,2,17447,1,25594),
        new Product(6914,27881,56,180.3,17434,3,17447,1,25594),
        new Product(6914,17329,57,182.1,17434,3,17447,1,25594),
        new Product(6914,17183,59,312.0,17434,5,17447,1,25594),
        new Product(6915,17207,61,64.1,17436,1,17447,1,25594),
        new Product(6915,17309,63,65.8,17436,1,17447,1,25594),
        new Product(6915,17053,65,135.0,17436,2,17447,1,25594),
        new Product(6915,27883,66,205.8,17436,3,17447,1,25594),
        new Product(6915,17331,67,207.6,17436,3,17447,1,25594),
        new Product(6915,17185,69,354.5,17436,5,17447,1,25594),
        new Product(6916,17209,71,72.6,17438,1,17447,1,25594),
        new Product(6916,17311,73,74.3,17438,1,17447,1,25594),
        new Product(6916,17055,75,152.0,17438,2,17447,1,25594),
        new Product(6916,27885,76,231.3,17438,3,17447,1,25594),
        new Product(6916,17333,77,233.1,17438,3,17447,1,25594),
        new Product(6916,17187,79,397.0,17438,5,17447,1,25594),
        new Product(6917,17211,81,81.1,17440,1,17447,1,25594),
        new Product(6917,17313,83,82.8,17440,1,17447,1,25594),
        new Product(6917,17057,85,169.0,17440,2,17447,1,25594),
        new Product(6917,27887,86,256.8,17440,3,17447,1,25594),
        new Product(6917,17335,87,258.6,17440,3,17447,1,25594),
        new Product(6917,17189,89,439.5,17440,5,17447,1,25594),
        new Product(6918,17213,91,89.6,17442,1,17447,1,25594),
        new Product(6918,17315,93,91.3,17442,1,17447,1,25594),
        new Product(6918,17059,95,186.0,17442,2,17447,1,25594),
        new Product(6918,27889,96,282.3,17442,3,17447,1,25594),
        new Product(6918,17337,97,284.1,17442,3,17447,1,25594),
        new Product(6918,17191,99,482.0,17442,5,17447,1,25594),
        new Product(3910,61225,1,12.5,61391,1,61370,3,-1),
        new Product(3910,61203,2,14.2,61391,1,61370,3,-1),
        new Product(3910,61247,4,31.8,61391,2,61370,3,-1),
        new Product(3910,61269,6,52.8,61391,3,61370,3,-1),
        new Product(3910,61291,8,96.5,61391,5,61370,3,-1),
        new Product(3911,61227,10,21.0,61393,1,61370,3,-1),
        new Product(3911,61205,12,22.7,61393,1,61370,3,-1),
        new Product(3911,61249,14,48.8,61393,2,61370,3,-1),
        new Product(3911,61271,16,78.3,61393,3,61370,3,-1),
        new Product(3911,61293,18,139.0,61393,5,61370,3,-1),
        new Product(5181,61229,20,29.5,61395,1,61370,1,-1),
        new Product(5181,61207,22,31.2,61395,1,61370,1,-1),
        new Product(5181,61251,24,65.8,61395,2,61370,1,-1),
        new Product(5181,61273,26,103.8,61395,3,61370,3,-1),
        new Product(5181,61295,28,181.5,61395,5,61370,3,-1),
        new Product(5182,61231,30,38.0,61397,1,61370,1,-1),
        new Product(5182,61209,32,39.7,61397,1,61370,1,-1),
        new Product(5182,61253,34,82.8,61397,2,61370,1,-1),
        new Product(5182,61275,36,129.3,61397,3,61370,3,-1),
        new Product(5182,61297,38,224.0,61397,5,61370,3,-1),
        new Product(5183,61233,40,46.5,61399,1,61370,1,-1),
        new Product(5183,61211,42,48.2,61399,1,61370,1,-1),
        new Product(5183,61255,44,99.8,61399,2,61370,1,-1),
        new Product(5183,61277,46,154.8,61399,3,61370,3,-1),
        new Product(5183,61299,48,266.5,61399,5,61370,3,-1),
        new Product(5184,61235,50,55.0,61401,1,61370,3,-1),
        new Product(5184,61213,52,56.7,61401,1,61370,3,-1),
        new Product(5184,61257,54,116.8,61401,2,61370,3,-1),
        new Product(5184,61279,56,180.3,61401,3,61370,3,-1),
        new Product(5184,61301,58,309.0,61401,5,61370,3,-1),
        new Product(5185,61237,60,63.5,61403,1,61370,3,-1),
        new Product(5185,61215,62,65.2,61403,1,61370,3,-1),
        new Product(5185,61259,64,133.8,61403,2,61370,3,-1),
        new Product(5185,61281,66,205.8,61403,3,61370,3,-1),
        new Product(5185,61303,68,351.5,61403,5,61370,3,-1),
        new Product(5186,61239,70,72.0,61405,1,61370,1,-1),
        new Product(5186,61217,72,73.7,61405,1,61370,1,-1),
        new Product(5186,61261,74,150.8,61405,2,61370,1,-1),
        new Product(5186,61283,76,231.3,61405,3,61370,3,-1),
        new Product(5186,61305,78,394.0,61405,5,61370,3,-1),
        new Product(5187,61241,80,80.5,61407,1,61370,1,-1),
        new Product(5187,61219,82,82.2,61407,1,61370,1,-1),
        new Product(5187,61263,84,167.8,61407,2,61370,1,-1),
        new Product(5187,61285,86,256.8,61407,3,61370,3,-1),
        new Product(5187,61307,88,436.5,61407,5,61370,3,-1),
        new Product(5188,61243,90,89.0,61409,1,61370,3,-1),
        new Product(5188,61221,92,90.7,61409,1,61370,1,-1),
        new Product(5188,61265,94,184.8,61409,2,61370,1,-1),
        new Product(5188,61287,96,282.3,61409,3,61370,3,-1),
        new Product(5188,61309,98,479.0,61409,5,61370,3,-1),
    };
    private Native950DgCrafting(){}
    static Product product(int id){for(Product r:PRODUCTS)if(r.id==id)return r;return null;}
    static int family(int id){for(Product r:PRODUCTS)if(!r.spin()&&r.input==id)return r.family();return -1;}
    static boolean handles(int id,String option){return family(id)>0&&"Craft".equals(option);}
    static boolean pair(int a,int b){return a==NEEDLE&&family(b)>0||b==NEEDLE&&family(a)>0;}
    static boolean isDungeonItem(int id){if(id<1)return false;if(id==NEEDLE)return true;for(Product r:PRODUCTS)if(r.id==id||r.input==id||r.thread==id)return true;return false;}
    static boolean wheel(int id){for(int n:WHEELS)if(n==id)return true;return false;}
    static boolean handles(WorldObject o,int option){return o!=null&&option==1&&wheel(o.getId())&&Native950DgFloor.at(o)!=null;}
    static boolean ingredient(WorldObject o,int id){if(!handles(o,1))return false;for(Product r:PRODUCTS)if(r.spin()&&r.input==id)return true;return false;}
    static void verify(){Native950QuestPinFile.verify("/native950/dg-crafting-950.properties");Native950ProductionMenu.verifyCacheBindings();}
    static void needle(Player p,boolean available){verify();p.getVarsManager().sendVarBit(NEEDLE_BIT,available?1:0);}
    static final class Context {
        final Native950DgFletching.Context backpack;final WorldObject wheel;final WorldTile tile;final int id,type,rotation;
        Context(Player p,WorldObject o){backpack=new Native950DgFletching.Context(p);wheel=o;tile=o==null?null:new WorldTile(o);id=o==null?-1:o.getId();type=o==null?-1:o.getType();rotation=o==null?-1:o.getRotation();}
        boolean environment(Player p){return backpack.environment(p)&&(wheel==null||handles(wheel,1)&&backpack.floor.contains(wheel)
            &&Native950Mining.inReach(p,wheel)&&Native950Mining.current(wheel)&&wheel.getId()==id&&wheel.getType()==type&&wheel.getRotation()==rotation&&wheel.matches(tile)&&World.getObjectWithType(tile,type)==wheel);}
        boolean unchanged(Player p){return environment(p)&&backpack.unchanged(p);}
    }
    static int maximum(Player p,Product r){
        if(p.getSkills().getLevel(Skills.CRAFTING)<r.level||!Native950QuestExchange.ordinaryHeld(p,r.input,r.amount))return 0;
        int materials=p.getInventory().getAmountOf(r.input),n=materials/r.amount;
        if(r.thread>0){if(!Native950QuestExchange.ordinaryHeld(p,r.thread,1))return 0;n=Math.min(n,p.getInventory().getAmountOf(r.thread));}
        if(r.spin()){int free=p.getInventory().getFreeSlots();n=Math.min(n,free+(materials<=free+1?1:0));}
        return Math.min(60,n);
    }
    static void item(Player p,int slot,Runnable begin){Item item=p.getInventory().getItem(slot);if(!Native950QuestExchange.ordinary(item)||family(item.getId())<1)return;
        Context c=new Context(p,null);if(!c.environment(p))return;begin.run();if(c.unchanged(p))open(p,null,item.getId());}
    static void use(Player p,int source,int target,Runnable begin){Item a=p.getInventory().getItem(source),b=p.getInventory().getItem(target);
        if(!Native950QuestExchange.ordinary(a)||!Native950QuestExchange.ordinary(b)||!pair(a.getId(),b.getId()))return;
        Context c=new Context(p,null);if(!c.environment(p))return;begin.run();if(c.unchanged(p))open(p,null,a.getId()==NEEDLE?b.getId():a.getId());}
    static void open(Player p,WorldObject wheel,int selected){verify();Context c=new Context(p,wheel);if(!c.environment(p))return;needle(p,true);
        int family=wheel!=null?0:family(selected);if(family<0)return;
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(Product r:PRODUCTS)if(r.family()==family)choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950CacheItems.definition(r.id).name,r.id,
            ()->c.unchanged(p)?maximum(p,r):0,
            ()->!c.unchanged(p)?"Your dungeon, station or materials have changed.":p.getSkills().getLevel(Skills.CRAFTING)<r.level?"You need Crafting level "+r.level+".":maximum(p,r)<1?"You need the materials and backpack space to craft this.":null,
            n->{if(c.unchanged(p))p.getActionManager().setAction(new Craft(c,r,n));}));
        menu.openChoices(wheel==null?"Craft":"Spin",choices);
        for(Product r:PRODUCTS)if(r.family()==family&&r.input==selected){menu.preferNativeProduct(r.id);break;}
    }
    static final class Craft extends Action {
        final Context c;final Product r;int left;boolean stopped,busy;
        Craft(Context c,Product r,int n){this.c=c;this.r=r;left=Math.min(60,n);}
        public boolean start(Player p){if(left<1||!c.unchanged(p)||maximum(p,r)<left)return false;if(c.wheel!=null)p.setNextFaceWorldTile(c.wheel);setActionDelay(p,r.ticks-1);return true;}
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&Native950RunecraftingBow.free(p)&&c.environment(p)&&maximum(p,r)>0;}
        public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;
            try {final int level=p.getSkills().getLevel(Skills.CRAFTING);
                Native950DgRingArtisan.Claim artisan=new Native950DgRingArtisan.Claim(p,r.amount>1);
                Item[] cost=r.thread==0?new Item[]{new Item(r.input,artisan.cost(r.amount))}:new Item[]{new Item(r.input,artisan.cost(r.amount)),new Item(r.thread,1)};
                if(!Native950QuestExchange.exchange(p,cost,new Item[]{new Item(r.id,1)},()->left,()->process(p)&&artisan.current(p)&&p.getSkills().getLevel(Skills.CRAFTING)==level,()->left--))return end(p);
                Native950DgTasks.produced(p,r.id);if(r.animation>=0)p.setNextAnimation(new Animation(r.animation));p.getSkills().addXp(Skills.CRAFTING,r.xp);
                return left>0?r.ticks-1:end(p);
            }finally{busy=false;}
        }
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
