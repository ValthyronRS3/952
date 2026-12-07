"""Create only the private root32 overlay; never publish or rebuild the shared engine."""
import json,sys,hashlib,re
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as cache
stage=root/'tools/skills-authenticity/dg-fletching-stage';stage.mkdir(exist_ok=True)
resources=stage/'resources/native950';resources.mkdir(parents=True,exist_ok=True)
main=root/'Valthyron952/game/com/rs/game/player/client'
rows=json.loads((root/'protocol-analysis/skills-authenticity-validation-20260929/dg-fletching/recipes-audit.json').read_text())
code='''package com.rs.game.player.client;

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
ROWS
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
        public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&c.environment(p)&&maximum(p,r)>0;}
        public int processWithDelay(Player p){
            if(busy)return 0;if(!process(p))return end(p);busy=true;
            try {
                final int level=p.getSkills().getLevel(Skills.FLETCHING),used=r.arrows()?Math.min(15,available(p,r)):1;
                Item[] cost=r.second>0?new Item[]{new Item(r.input,used),new Item(r.second,used)}:new Item[]{new Item(r.input,used)};
                int output=r.arrows()?used:r.amount;
                if(!Native950QuestExchange.exchange(p,cost,new Item[]{new Item(r.id,output)},()->left,
                        ()->process(p)&&p.getSkills().getLevel(Skills.FLETCHING)==level,()->left--))return end(p);
                if(r.animation>=0)p.setNextAnimation(new Animation(r.animation));
                p.getSkills().addXp(Skills.FLETCHING,r.arrows()?r.xp*used/15:r.xp);
                return left>0?r.ticks-1:end(p);
            }finally{busy=false;}
        }
        int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
        public void stop(Player p){stopped=true;}
    }
}
'''
lines=[]
for r in rows:
 if not r['timingPublished']:r['first']=r['single']=1
 keys=['category','display','id','level','xp','amount','input','second','ticks','first','single','animation']
 lines.append('        new Product('+','.join(str(r[k]) for k in keys)+'),')
(stage/'Native950DgFletching.java').write_text(code.replace('ROWS','\n'.join(lines)),encoding='cp1252')
patches={
 'Native950Interactions.java':[
 ('        if(Native950CraftingBowMaterials.pair(', '        if(Native950DgFletching.pair(action.sourceItemId(),action.targetItemId())){Native950DgFletching.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(Native950CraftingBowMaterials.pair('),
 ('        if(item!=null&&Native950FletchingProjects.handlesItem(', '        if(item!=null&&Native950DgFletching.handles(action.itemId(),item.option(cacheOption))){Native950DgFletching.item(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(item!=null&&Native950FletchingProjects.handlesItem(')],
 'Native950DgSpells.java':[
 ('for (Player m : f.members) showBook(m, true);','for (Player m : f.members) { showBook(m, true); Native950DgFletching.knife(m,true); }'),
 ('        showBook(p, false);','        showBook(p, false);\n        Native950DgFletching.knife(p,false);')],
 'Native950DaemonheimResources.java':[
 ('return ITEMS.contains(id)||','return Native950DgFletching.isDungeonItem(id)||ITEMS.contains(id)||')],
 'Native950DgPass2Acceptance.java':[
 ('            if (only.equals("runecraft"))','            if (only.equals("fletching")) Native950DgFletchingAcceptance.run(w,a,b);\n            if (only.equals("runecraft"))')]
}
for name,edits in patches.items():
 text=(main/name).read_text(encoding='cp1252')
 for old,new in edits:
  assert text.count(old)==1,(name,old);text=text.replace(old,new)
 (stage/name).write_text(text,encoding='cp1252')
catalog=(root/'Valthyron952/resources/native950/production-ui-catalog-950.properties').read_text()
for category in range(6881,6894):
 parent,names=(6877,6878) if category<=6890 else (6879,6880)
 catalog=catalog.replace(f'category.{category}.root=-1',f'category.{category}.root={parent}').replace(f'category.{category}.names=-1',f'category.{category}.names={names}')
for n in range(6877,6881):
 key=f'enum.{n}=';value=hashlib.sha256(cache.archive(17,n>>8)[n&255]).hexdigest()
 if key not in catalog:catalog+='\n'+key+value+'\n'
(resources/'production-ui-catalog-950.properties').write_text(catalog)
assets=set()
for r in rows:
 for n in {r['id'],r['display'],r['input'],r['second']}:
  if n:assets.add((19,n>>8,n&255))
 if r['animation']>=0:assets.add((20,r['animation']>>7,r['animation']&127))
for n in range(6877,6894):assets.add((17,n>>8,n&255))
for n in [7130,7089,7090,7114]:assets.add((12,n,0))
assets.update({(2,69,3013),(19,17754>>8,17754&255)})
pins=['# Original native Fletching items/categories/default knife, SHA256 raw cache definitions.',f'count={len(assets)}']
for index,group,file in sorted(assets):pins.append(f'{index}.{group}.{file}='+hashlib.sha256(cache.archive(index,group)[file]).hexdigest())
(resources/'dg-fletching-950.properties').write_text('\n'.join(pins)+'\n')
print(f'Private root32 staged: {len(rows)} recipes, {len(assets)} cache pins. Shared main untouched.')
