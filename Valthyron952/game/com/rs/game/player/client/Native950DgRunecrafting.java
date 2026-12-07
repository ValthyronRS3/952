package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Daemonheim's own Make-X root6848: runes6850, necrotic5189, weapons6851.
 * Individual current Wiki rune recipes use up to five essence, fifty actions, XP per essence.
 * The overview's ten-rune trivia and the old910 ten-essence action disagree with those recipes.
 * Ordinary rune (two ticks) and staff (seven ticks) cadence retain the legacy action policy.
 * Wand/orb recipes publish first-item one tick, then eight; Bone/Flesh/Miasma publish one tick.
 * No invented standalone sound.
 */
final class Native950DgRunecrafting {
    static final int[] ALTARS={50035,50036,50037,53844,55994};
    static final int ESSENCE=17776,IMPURE=61414;
    static final class Product {
        final int id,level,step,essence,ticks,firstTicks;final double xp;final int[] materials;
        Product(int id,int level,double xp,int step,int essence,int ticks){this.id=id;this.level=level;this.xp=xp;this.step=step;this.essence=essence;this.ticks=ticks;firstTicks=ticks;materials=new int[]{essence};}
        Product(int id,int level,double xp,int first,int last){this.id=id;this.level=level;this.xp=xp;step=0;essence=0;boolean staff=id==17013||id==17015;ticks=staff?7:8;firstTicks=staff?7:1;materials=new int[(last-first)/2+1];for(int i=0;i<materials.length;i++)materials[i]=first+i*2;}
        boolean rune(){return essence!=0;}
        boolean elemental(){return id==17780||id==17781||id==17782||id==17783;}
        int category(){return !rune()?6851:essence==IMPURE?5189:6850;}
        boolean uses(int id){for(int n:materials)if(n==id)return true;return false;}
    }
    static final Product[] PRODUCTS={
        new Product(17780,1,.1,11,ESSENCE,2),new Product(17784,2,.1,14,ESSENCE,2),
        new Product(17781,5,.12,19,ESSENCE,2),new Product(17782,9,.12,26,ESSENCE,2),
        new Product(17783,14,.14,35,ESSENCE,2),new Product(17788,20,.14,46,ESSENCE,2),
        new Product(17789,27,.16,59,ESSENCE,2),new Product(17785,35,.16,74,ESSENCE,2),
        new Product(17790,40,.16,82,ESSENCE,2),new Product(17791,44,.18,91,ESSENCE,2),
        new Product(17792,54,.18,110,ESSENCE,2),new Product(17786,65,.2,131,ESSENCE,2),new Product(17787,77,.2,154,ESSENCE,2),
        new Product(61418,1,.1,11,IMPURE,2),new Product(61419,20,.14,46,IMPURE,1),
        new Product(61420,40,.16,82,IMPURE,1),new Product(61421,60,.18,120,IMPURE,1),
        new Product(27707,50,39.5,27695,27705),new Product(27957,50,39.5,27945,27955),new Product(17013,50,39.5,16985,16995),
        new Product(27709,99,106,27705,27705),new Product(27959,99,106,27955,27955),new Product(17015,99,106,16995,16995)
    };
    private Native950DgRunecrafting(){}
    static Product product(int id){for(Product r:PRODUCTS)if(r.id==id)return r;return null;}
    static boolean isDungeonItem(int id){for(Product r:PRODUCTS)if(r.id==id||r.uses(id))return true;return false;}
    static boolean altar(int id){for(int n:ALTARS)if(n==id)return true;return false;}
    static boolean handles(WorldObject o,int op){return o!=null&&op>=1&&op<=3&&altar(o.getId())&&Native950DgFloor.at(o)!=null;}
    static boolean ingredient(WorldObject o,int id){if(!handles(o,1))return false;for(Product r:PRODUCTS)if(r.uses(id))return true;return false;}
    static void verify(){Native950QuestPinFile.verify("/native950/dg-runecrafting-950.properties");Native950ProductionMenu.verifyCacheBindings();}
    static boolean usable(Player p,WorldObject o,Native950DgFloor f){return p!=null&&f!=null&&f.high&&!f.ended&&Native950DgFloor.of(p)==f&&f.contains(p)&&f.contains(o)
        &&Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&!p.isUnderCombat()&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&altar(o.getId());}
    static int input(Player p,Product r,int selected){
        for(int id:r.materials)if((selected<0||id==selected)&&Native950QuestExchange.ordinaryHeld(p,id,1))return id;return -1;
    }
    static int maximum(Player p,Product r,int selected){
        if(p.getSkills().getLevel(Skills.RUNECRAFTING)<r.level)return 0;
        int count=0;for(int id:r.materials)if((selected<0||id==selected)&&Native950QuestExchange.ordinaryHeld(p,id,1))count+=p.getInventory().getAmountOf(id);
        return Math.min(50,r.rune()?(int)(((long)count+4)/5):count);
    }
    /** The menu captures actual ingredient instances; a later same-ID swap cannot inherit its receipt. */
    static final class Context {
        final Native950DgFloor floor;final WorldObject altar;final int id,type,rotation,selected;final WorldTile location,origin;
        final Object controller,channel;final Item[] items;final int[] ids=new int[28],amounts=new int[28];final Native950ItemState[] states=new Native950ItemState[28];
        Context(Player p,WorldObject o,int selected){floor=Native950DgFloor.of(p);altar=o;id=o.getId();type=o.getType();rotation=o.getRotation();this.selected=selected;
            location=new WorldTile(o);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();items=p.getInventory().items.getItems().clone();
            for(int n=0;n<28;n++)if(items[n]!=null){ids[n]=items[n].getId();amounts[n]=items[n].getAmount();if(Native950ItemState.supported(items[n]))states[n]=Native950ItemState.capture(items[n]);}}
        boolean environment(Player p){return usable(p,altar,floor)&&origin.matches(p)&&altar.getId()==id&&altar.getType()==type&&altar.getRotation()==rotation&&altar.matches(location)
            &&World.getObjectWithType(location,type)==altar&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller;}
        boolean unchanged(Player p){if(!environment(p))return false;for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=items[n]||i!=null&&(i.getId()!=ids[n]||i.getAmount()!=amounts[n]
            ||states[n]==null||!Native950ItemState.supported(i)||!states[n].equals(Native950ItemState.capture(i))))return false;}return true;}
    }
    static void open(Player p,WorldObject o,int op,int selected){
        verify();Native950DgFloor f=Native950DgFloor.of(p);if(!usable(p,o,f)){if(f!=null&&!f.high)p.sendMessage("Runecrafting is only available on high complexity.");return;}
        if(!Native950DgTasks.prepare(p)){p.sendMessage("Your Daemonheim task progress cannot be saved right now.");return;}
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
        Context c=new Context(p,o,selected);List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(Product r:PRODUCTS){if(selected>=0&&!r.uses(selected)||op==2&&!r.rune()||op==3&&r.rune())continue;
            choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950CacheItems.definition(r.id).name,r.id,
                ()->c.unchanged(p)?maximum(p,r,selected):0,
                ()->!c.unchanged(p)?"The altar or your materials have changed.":p.getSkills().getLevel(Skills.RUNECRAFTING)<r.level?"You need Runecrafting level "+r.level+".":input(p,r,selected)<0?"You do not have the materials to imbue this.":null,
                n->{if(c.unchanged(p))p.getActionManager().setAction(new Craft(c,r,n));}));
        }
        if(!choices.isEmpty())menu.openChoices("Imbue",choices);
    }
    static final class Craft extends Action {
        final Context c;final Product r;int left;boolean stopped,busy;
        Craft(Context c,Product r,int n){this.c=c;this.r=r;left=Math.min(50,n);}
        public boolean start(Player p){if(left<1||!c.unchanged(p)||maximum(p,r,c.selected)<left||!Native950DgTasks.prepare(p))return false;
            p.setNextFaceWorldTile(c.altar);setActionDelay(p,r.firstTicks-1);return true;}
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&Native950RunecraftingBow.free(p)&&c.environment(p)&&Native950DgTasks.validSaved(Native950DgTasks.bytes(p))&&p.getSkills().getLevel(Skills.RUNECRAFTING)>=r.level&&input(p,r,c.selected)>0;}
        public int processWithDelay(Player p){
            if(busy)return 0;if(!process(p))return end(p);busy=true;
            try{
                final int material=input(p,r,c.selected),used=r.rune()?Math.min(5,p.getInventory().getAmountOf(material)):1;
                final Native950DgRingArtisan.Claim artisan=new Native950DgRingArtisan.Claim(p,false);
                final int level=p.getSkills().getLevel(Skills.RUNECRAFTING),arcane=r.elemental()?Native950PofPerks.arcaneElements(p):0,
                    multiple=r.rune()?1+(level+artisan.tier)/r.step+arcane:1;
                final byte[] tasks=Native950DgTasks.bytes(p).clone(),farm=r.elemental()?Native950FeatureState.stored(p).get(Native950PofState.TAG):null;
                boolean ok=Native950QuestExchange.exchange(p,new Item[]{new Item(material,used)},new Item[]{new Item(r.id,used*multiple)},()->left,
                    ()->process(p)&&artisan.current(p)&&Arrays.equals(tasks,Native950DgTasks.bytes(p))&&p.getSkills().getLevel(Skills.RUNECRAFTING)==level&&input(p,r,c.selected)==material
                        &&(!r.elemental()||Native950PofPerks.arcaneElements(p)==arcane&&Arrays.equals(farm,Native950FeatureState.stored(p).get(Native950PofState.TAG))),
                    ()->{left--;if(r.id==17792)Native950DgTasks.mark(p,583,1);if(r.id==27707)Native950DgTasks.mark(p,589,1);});
                if(!ok)return end(p);
                p.setNextAnimation(new Animation(r.rune()?13659:13662));if(r.rune())p.setNextGraphics(new Graphics(2571));
                p.getSkills().addXp(Skills.RUNECRAFTING,r.xp*used);if(!r.rune())p.getSkills().addXp(Skills.MAGIC,r.xp);
                return left>0?r.ticks-1:end(p);
            }finally{busy=false;}
        }
        private int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
