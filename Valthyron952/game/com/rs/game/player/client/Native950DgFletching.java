package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.List;

/** Original Daemonheim Make-X roots6877/6879, all91 authored Fletching rows.
 * Published single-item times and first-item times have different meanings.
 * Shaft timing retains legacy first1/repeat4 where the Wiki leaves it blank.
 * Sequence1248 and bow-stringing13225..13244 retain legacy mappings; no invented sound.
 */
final class Native950DgFletching {
    static final int KNIFE=17754,KNIFE_BIT=3013;
    static final class Product {
        final int category,display,id,level,amount,input,second,ticks,first,single,animation;
        final double xp;
        Product(int category,int display,int id,int level,double xp,int amount,int input,int second,int ticks,int first,int single,int animation) {
            this.category=category;this.display=display;this.id=id;this.level=level;this.xp=xp;this.amount=amount;
            this.input=input;this.second=second;this.ticks=ticks;this.first=first;this.single=single;this.animation=animation;
        }
        boolean branch(){return category<=6890;}
        boolean arrows(){return category==6891||category==6892;}
        boolean pair(int a,int b){return branch()?(a==KNIFE&&b==input||b==KNIFE&&a==input):(a==input&&b==second||b==input&&a==second);}
    }
    static final Product[] PRODUCTS={
        new Product(6881,17742,17742,1,4.5,15,17682,0,4,1,1,1248),
        new Product(6881,17702,17702,1,5.0,1,17682,0,7,7,1,1248),
        new Product(6881,17756,17756,3,12.0,1,17682,0,8,1,1,1248),
        new Product(6881,17722,17722,6,5.7,1,17682,0,7,7,1,1248),
        new Product(6881,27687,27687,8,9.0,1,17682,0,8,1,1,1248),
        new Product(6881,16977,16977,8,9.0,1,17682,0,7,7,1,1248),
        new Product(6882,25982,17742,10,6.3,21,17684,0,4,1,1,1248),
        new Product(6882,17704,17704,11,9.0,1,17684,0,7,7,1,1248),
        new Product(6882,17758,17758,13,21.6,1,17684,0,8,1,1,1248),
        new Product(6882,17724,17724,16,10.3,1,17684,0,7,7,1,1248),
        new Product(6882,27689,27689,18,16.2,1,17684,0,8,1,1,1248),
        new Product(6882,16979,16979,18,16.2,1,17684,0,7,7,1,1248),
        new Product(6883,25983,17742,20,7.8,26,17686,0,4,1,1,1248),
        new Product(6883,17706,17706,21,15.0,1,17686,0,7,7,1,1248),
        new Product(6883,17760,17760,23,36.0,1,17686,0,8,1,1,1248),
        new Product(6883,17726,17726,26,17.2,1,17686,0,7,7,1,1248),
        new Product(6883,27691,27691,28,27.0,1,17686,0,8,1,1,1248),
        new Product(6883,16981,16981,28,27.0,1,17686,0,7,7,1,1248),
        new Product(6884,25984,17742,30,9.6,32,17688,0,4,1,1,1248),
        new Product(6884,17708,17708,31,23.0,1,17688,0,7,7,1,1248),
        new Product(6884,17762,17762,33,55.2,1,17688,0,8,1,1,1248),
        new Product(6884,17728,17728,36,26.4,1,17688,0,7,7,1,1248),
        new Product(6884,27693,27693,38,41.4,1,17688,0,8,1,1,1248),
        new Product(6884,16983,16983,38,41.4,1,17688,0,7,7,1,1248),
        new Product(6885,25985,17742,40,11.1,37,17690,0,4,1,1,1248),
        new Product(6885,17710,17710,41,33.0,1,17690,0,7,7,1,1248),
        new Product(6885,17764,17764,43,79.2,1,17690,0,8,1,1,1248),
        new Product(6885,17730,17730,46,37.9,1,17690,0,7,7,1,1248),
        new Product(6885,27695,27695,48,59.4,1,17690,0,8,1,1,1248),
        new Product(6885,16985,16985,48,59.4,1,17690,0,7,7,1,1248),
        new Product(6886,25986,17742,50,12.9,43,17692,0,4,1,1,1248),
        new Product(6886,17712,17712,51,45.0,1,17692,0,7,7,1,1248),
        new Product(6886,17766,17766,53,108.0,1,17692,0,8,1,1,1248),
        new Product(6886,17732,17732,56,51.7,1,17692,0,7,7,1,1248),
        new Product(6886,27697,27697,58,81.0,1,17692,0,8,1,1,1248),
        new Product(6886,16987,16987,58,81.0,1,17692,0,7,7,1,1248),
        new Product(6887,25987,17742,60,14.399999999999999,48,17694,0,4,1,1,1248),
        new Product(6887,17714,17714,61,59.0,1,17694,0,7,7,1,1248),
        new Product(6887,17768,17768,63,141.6,1,17694,0,8,1,1,1248),
        new Product(6887,17734,17734,66,67.8,1,17694,0,7,7,1,1248),
        new Product(6887,27699,27699,68,106.2,1,17694,0,8,1,1,1248),
        new Product(6887,16989,16989,68,106.2,1,17694,0,7,7,1,1248),
        new Product(6888,25988,17742,70,16.2,54,17696,0,4,1,1,1248),
        new Product(6888,17716,17716,71,75.0,1,17696,0,7,7,1,1248),
        new Product(6888,17770,17770,73,180.0,1,17696,0,8,1,1,1248),
        new Product(6888,17736,17736,76,86.2,1,17696,0,7,7,1,1248),
        new Product(6888,27701,27701,78,135.0,1,17696,0,8,1,1,1248),
        new Product(6888,16991,16991,78,135.0,1,17696,0,7,7,1,1248),
        new Product(6889,25989,17742,80,17.7,59,17698,0,4,1,1,1248),
        new Product(6889,17718,17718,81,93.0,1,17698,0,7,7,1,1248),
        new Product(6889,17772,17772,83,223.2,1,17698,0,8,1,1,1248),
        new Product(6889,17738,17738,86,106.9,1,17698,0,7,7,1,1248),
        new Product(6889,27703,27703,88,167.4,1,17698,0,8,1,1,1248),
        new Product(6889,16993,16993,88,167.4,1,17698,0,7,7,1,1248),
        new Product(6890,25990,17742,90,19.5,65,17700,0,4,1,1,1248),
        new Product(6890,17720,17720,91,113.0,1,17700,0,7,7,1,1248),
        new Product(6890,17774,17774,93,271.2,1,17700,0,8,1,1,1248),
        new Product(6890,17740,17740,96,129.9,1,17700,0,7,7,1,1248),
        new Product(6890,27705,27705,98,203.4,1,17700,0,8,1,1,1248),
        new Product(6890,16995,16995,98,203.4,1,17700,0,7,7,1,1248),
        new Product(6891,17747,17747,1,4.5,15,17742,17796,2,2,2,-1),
        new Product(6892,16427,16427,1,19.5,15,17747,17885,2,2,1,-1),
        new Product(6892,16432,16432,11,37.5,15,17747,17890,2,2,2,-1),
        new Product(6892,16437,16437,22,75.0,15,17747,17895,2,2,2,-1),
        new Product(6892,16442,16442,33,112.5,15,17747,17900,2,2,2,-1),
        new Product(6892,16447,16447,44,150.0,15,17747,17905,2,2,2,-1),
        new Product(6892,16452,16452,55,187.5,15,17747,17910,2,2,1,-1),
        new Product(6892,16457,16457,66,225.0,15,17747,17915,2,2,2,-1),
        new Product(6892,16462,16462,77,262.5,15,17747,17920,2,2,2,-1),
        new Product(6892,16467,16467,88,300.0,15,17747,17925,2,2,2,-1),
        new Product(6892,16472,16472,99,337.5,15,17747,17930,2,2,1,-1),
        new Product(6893,16867,16867,1,5.0,1,17702,17752,6,6,1,13225),
        new Product(6893,16317,16317,6,5.7,1,17722,17752,6,6,1,13235),
        new Product(6893,16869,16869,11,9.0,1,17704,17752,6,6,1,13226),
        new Product(6893,16319,16319,16,10.3,1,17724,17752,6,6,1,13236),
        new Product(6893,16871,16871,21,15.0,1,17706,17752,6,6,1,13227),
        new Product(6893,16321,16321,26,17.2,1,17726,17752,6,6,1,13237),
        new Product(6893,16873,16873,31,23.0,1,17708,17752,6,6,1,13228),
        new Product(6893,16323,16323,36,26.4,1,17728,17752,6,6,1,13238),
        new Product(6893,16875,16875,41,33.0,1,17710,17752,6,6,1,13229),
        new Product(6893,16325,16325,46,37.9,1,17730,17752,6,6,1,13239),
        new Product(6893,16877,16877,51,45.0,1,17712,17752,6,6,1,13230),
        new Product(6893,16327,16327,56,51.7,1,17732,17752,6,6,1,13240),
        new Product(6893,16879,16879,61,59.0,1,17714,17752,6,6,1,13231),
        new Product(6893,16329,16329,66,67.8,1,17734,17752,6,6,1,13241),
        new Product(6893,16881,16881,71,75.0,1,17716,17752,6,6,1,13232),
        new Product(6893,16331,16331,76,86.2,1,17736,17752,6,6,1,13242),
        new Product(6893,16883,16883,81,93.0,1,17718,17752,6,6,1,13233),
        new Product(6893,16333,16333,86,106.9,1,17738,17752,6,6,1,13243),
        new Product(6893,16885,16885,91,113.0,1,17720,17752,6,6,1,13234),
        new Product(6893,16335,16335,96,129.9,1,17740,17752,6,6,1,13244),
    };
    private Native950DgFletching(){}
    static Product product(int display){for(Product r:PRODUCTS)if(r.display==display)return r;return null;}
    static boolean branch(int id){return id>=17682&&id<=17700&&(id-17682)%2==0;}
    static boolean handles(int id,String option){return branch(id)&&"Craft".equals(option);}
    static boolean pair(int a,int b){for(Product r:PRODUCTS)if(r.pair(a,b))return true;return false;}
    static boolean isDungeonItem(int id){if(id<1)return false;if(id==KNIFE)return true;for(Product r:PRODUCTS)if(r.id==id||r.display==id||r.input==id||r.second==id)return true;return false;}
    static void verify(){Native950QuestPinFile.verify("/native950/dg-fletching-950.properties");Native950ProductionMenu.verifyCacheBindings();}
    static void knife(Player p,boolean available){verify();p.getVarsManager().sendVarBit(KNIFE_BIT,available?1:0);}
    static boolean usable(Player p,Native950DgFloor floor){return floor!=null&&floor.high&&!floor.ended&&Native950DgFloor.of(p)==floor&&floor.contains(p)
            &&Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&!p.isUnderCombat();}
    static int available(Player p,Product r){
        if(!Native950QuestExchange.ordinaryHeld(p,r.input,1))return 0;
        int n=p.getInventory().getAmountOf(r.input);
        if(r.second>0){if(!Native950QuestExchange.ordinaryHeld(p,r.second,1))return 0;n=Math.min(n,p.getInventory().getAmountOf(r.second));}
        return n;
    }
    static int maximum(Player p,Product r){if(p.getSkills().getLevel(Skills.FLETCHING)<r.level)return 0;int n=available(p,r);return Math.min(60,r.arrows()?(int)(((long)n+14)/15):n);}
    static final class Context {
        final Native950DgFloor floor;final WorldTile origin;final Object channel,controller;
        final Item[] items;final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] states=new Native950ItemState[28];
        Context(Player p){floor=Native950DgFloor.of(p);origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();items=p.getInventory().items.getItems().clone();
            for(int i=0;i<28;i++)if(items[i]!=null){ids[i]=items[i].getId();amounts[i]=items[i].getAmount();if(Native950ItemState.supported(items[i]))states[i]=Native950ItemState.capture(items[i]);}}
        boolean environment(Player p){return usable(p,floor)&&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler();}
        boolean unchanged(Player p){if(!environment(p))return false;for(int i=0;i<28;i++){Item n=p.getInventory().getItem(i);if(n!=items[i]||n!=null&&(n.getId()!=ids[i]||n.getAmount()!=amounts[i]||states[i]==null||!Native950ItemState.supported(n)||!states[i].equals(Native950ItemState.capture(n))))return false;}return true;}
    }
    static void item(Player p,int slot,Runnable begin){
        Item item=p.getInventory().getItem(slot);if(!Native950QuestExchange.ordinary(item)||!branch(item.getId()))return;
        Context before=new Context(p);if(!before.environment(p))return;begin.run();if(!before.unchanged(p))return;open(p,true,item.getId(),0);
    }
    static void use(Player p,int source,int target,Runnable begin){
        Item a=p.getInventory().getItem(source),b=p.getInventory().getItem(target);
        if(!Native950QuestExchange.ordinary(a)||!Native950QuestExchange.ordinary(b)||!pair(a.getId(),b.getId()))return;
        Context before=new Context(p);if(!before.environment(p))return;begin.run();if(!before.unchanged(p))return;
        open(p,branch(a.getId())||branch(b.getId()),a.getId(),b.getId());
    }
    private static void open(Player p,boolean branches,int source,int target){
        verify();Context c=new Context(p);if(!c.environment(p))return;knife(p,true);
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        // Put the clicked material first so equally available categories initially show that material.
        for(int pass=0;pass<2;pass++)for(Product r:PRODUCTS){boolean clicked=target==0?r.input==source:r.pair(source,target);
            if(r.branch()!=branches||clicked!=(pass==0))continue;
            choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950CacheItems.definition(r.display).name,r.display,
                ()->c.unchanged(p)?maximum(p,r):0,
                ()->!c.unchanged(p)?"Your materials or dungeon have changed.":p.getSkills().getLevel(Skills.FLETCHING)<r.level?"You need Fletching level "+r.level+".":available(p,r)<1?"You do not have the materials to fletch this.":null,
                n->{if(c.unchanged(p))p.getActionManager().setAction(new Craft(c,r,n));}));
        }
        menu.openChoices("Fletch",choices);
        for(Product r:PRODUCTS)if(r.branch()==branches&&(target==0?r.input==source:r.pair(source,target))){menu.preferNativeProduct(r.display);break;}
    }
    static final class Craft extends Action {
        final Context c;final Product r;final int requested;int left;boolean stopped,busy;
        Craft(Context c,Product r,int n){this.c=c;this.r=r;requested=left=Math.min(60,n);}
        public boolean start(Player p){if(left<1||!c.unchanged(p)||maximum(p,r)<left)return false;setActionDelay(p,(requested==1?r.single:r.first)-1);return true;}
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&Native950RunecraftingBow.free(p)&&c.environment(p)&&maximum(p,r)>0;}
        public int processWithDelay(Player p){
            if(busy)return 0;if(!process(p))return end(p);busy=true;
            try {
                final int level=p.getSkills().getLevel(Skills.FLETCHING),used=r.arrows()?Math.min(15,available(p,r)):1;
                Native950DgRingArtisan.Claim artisan=new Native950DgRingArtisan.Claim(p,used>1);
                Item[] cost=r.second>0?new Item[]{new Item(r.input,artisan.cost(used)),new Item(r.second,artisan.cost(used))}:new Item[]{new Item(r.input,artisan.cost(used))};
                int output=r.arrows()?used:r.amount;
                Item[] hunterBefore=p.getInventory().items.getItems().clone();
                if(!Native950QuestExchange.exchange(p,cost,new Item[]{new Item(r.id,output)},()->left,
                        ()->process(p)&&artisan.current(p)&&p.getSkills().getLevel(Skills.FLETCHING)==level,()->left--))return end(p);
                Native950DgHunter.crafted(p,r.id,hunterBefore);
                if(r.animation>=0)p.setNextAnimation(new Animation(r.animation));
                p.getSkills().addXp(Skills.FLETCHING,r.arrows()?r.xp*used/15:r.xp);
                return left>0?r.ticks-1:end(p);
            }finally{busy=false;}
        }
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
