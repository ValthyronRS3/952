"""Prepare the independent root33 Crafting overlay from audited current Wiki/cache rows."""
import json,sys,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as cache
stage=root/'tools/skills-authenticity/dg-crafting-stage';stage.mkdir(exist_ok=True)
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
main=root/'Valthyron952/game/com/rs/game/player/client'
rows=json.loads((root/'protocol-analysis/skills-authenticity-validation-20260929/dg-crafting/recipes-audit.json').read_text())
code='''package com.rs.game.player.client;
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
ROWS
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
                Item[] cost=r.thread==0?new Item[]{new Item(r.input,r.amount)}:new Item[]{new Item(r.input,r.amount),new Item(r.thread,1)};
                if(!Native950QuestExchange.exchange(p,cost,new Item[]{new Item(r.id,1)},()->left,()->process(p)&&p.getSkills().getLevel(Skills.CRAFTING)==level,()->left--))return end(p);
                if(r.animation>=0)p.setNextAnimation(new Animation(r.animation));p.getSkills().addXp(Skills.CRAFTING,r.xp);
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
 if r['category']<6000:r['animation']=-1
 keys=['category','id','level','xp','input','amount','thread','ticks','animation']
 lines.append('        new Product('+','.join(str(r[k]) for k in keys)+'),')
(stage/'Native950DgCrafting.java').write_text(code.replace('ROWS','\n'.join(lines)),encoding='cp1252')
patches={
 'Native950Dungeoneering.java':[
 ('        if (Native950DgRunecrafting.handles(object, option)) return true;','        if (Native950DgCrafting.handles(object, option)) return true;\n        if (Native950DgRunecrafting.handles(object, option)) return true;'),
 ('        if (Native950DgRunecrafting.handles(object, option)) {','        if (Native950DgCrafting.handles(object, option)) { Native950DgCrafting.open(p,object,-1); return true; }\n        if (Native950DgRunecrafting.handles(object, option)) {')],
 'Native950Interactions.java':[
 ('        if(Native950DgFletching.pair(', '        if(Native950DgCrafting.pair(action.sourceItemId(),action.targetItemId())){Native950DgCrafting.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(Native950DgFletching.pair('),
 ('        if(item!=null&&Native950DgFletching.handles(', '        if(item!=null&&Native950DgCrafting.handles(action.itemId(),item.option(cacheOption))){Native950DgCrafting.item(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(item!=null&&Native950DgFletching.handles('),
 ('        if(Native950CraftingWikiPass.acceptsItemOnObject(', '        if(Native950DgCrafting.ingredient(object,itemId))return 70;\n        if(Native950CraftingWikiPass.acceptsItemOnObject('),
 ('        else if(mode==70)productionMenu.openChoices("Choose what to craft",Native950CraftingWikiPass.itemOnObjectChoices(player,object,action.sourceItemId()));', '        else if(mode==70){if(Native950DgCrafting.ingredient(object,action.sourceItemId()))Native950DgCrafting.open(player,object,action.sourceItemId());else productionMenu.openChoices("Choose what to craft",Native950CraftingWikiPass.itemOnObjectChoices(player,object,action.sourceItemId()));}')],
 'Native950DgSpells.java':[
 ('Native950DgFletching.knife(m,true);','Native950DgFletching.knife(m,true); Native950DgCrafting.needle(m,true);'),
 ('        Native950DgFletching.knife(p,false);','        Native950DgFletching.knife(p,false);\n        Native950DgCrafting.needle(p,false);')],
 'Native950DaemonheimResources.java':[
 ('Native950DgFletching.isDungeonItem(id)||','Native950DgCrafting.isDungeonItem(id)||Native950DgFletching.isDungeonItem(id)||')],
 'Native950DgPass2Acceptance.java':[
 ('            if (only.equals("fletching"))','            if (only.equals("crafting")) Native950DgCraftingAcceptance.run(w,a,b);\n            if (only.equals("fletching"))')]
}
for name,edits in patches.items():
 text=(main/name).read_text(encoding='cp1252')
 for old,new in edits:assert text.count(old)==1,(name,old);text=text.replace(old,new)
 (stage/name).write_text(text,encoding='cp1252')
catalog=(root/'Valthyron952/resources/native950/production-ui-catalog-950.properties').read_text()
for category in list(range(6899,6919))+[3910,3911]+list(range(5181,5189)):
 parent,names=(6894,6895) if 6899<=category<=6908 else (6896,6897) if 6909<=category<=6918 else (3908,3909)
 catalog=catalog.replace(f'category.{category}.root=-1',f'category.{category}.root={parent}').replace(f'category.{category}.names=-1',f'category.{category}.names={names}')
for n in [6894,6895,6896,6897,3908,3909]:
 key=f'enum.{n}=';value=hashlib.sha256(cache.archive(17,n>>8)[n&255]).hexdigest()
 if key not in catalog:catalog+='\n'+key+value+'\n'
(res/'production-ui-catalog-950.properties').write_text(catalog)
assets=set()
for r in rows:
 for n in {r['id'],r['input'],r['thread']}:
  if n:assets.add((19,n>>8,n&255))
 if r['animation']>=0:assets.add((20,r['animation']>>7,r['animation']&127))
for n in set(r['category'] for r in rows)|{6894,6895,6896,6897,3908,3909}:assets.add((17,n>>8,n&255))
for n in [49934,49935,49936,53749,55566]:assets.add((16,n>>8,n&255))
for n in [7130,7089,7090,7114]:assets.add((12,n,0))
assets.update({(2,69,3014),(19,17446>>8,17446&255)})
pins=['# Native Daemonheim Crafting assets; raw SHA256 hashes.',f'count={len(assets)}']
for index,group,file in sorted(assets):pins.append(f'{index}.{group}.{file}='+hashlib.sha256(cache.archive(index,group)[file]).hexdigest())
(res/'dg-crafting-950.properties').write_text('\n'.join(pins)+'\n')
print(f'Private root33 staged: {len(rows)} recipes, {len(assets)} pins; main untouched.')
