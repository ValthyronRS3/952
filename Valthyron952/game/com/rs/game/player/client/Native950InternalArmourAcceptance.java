package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual manufacture, armour combat/XP, native Check and durable selected-item exchanges. */
public final class Native950InternalArmourAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No native scheduler failures");
        System.out.println("PASS Native950InternalArmourAcceptance: "+checks+" manufacture, independent charge, combat, item XP, depletion, repair, UI and save checks");System.exit(0);
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        Player p=f.player;for(int skill:new int[]{Skills.INVENTION,Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.MAGIC,Skills.RANGE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
        Native950InventionDiscovery.discoverAll(p);Native950InternalArmour.verify();Native950FeatureState.put(p,8,null);
        WorldObject bench=f.station(100874);Native950Containers c=Native950Skilling.containers(p);
        for(Native950Invention.Recipe candidate:Native950InternalArmour.recipes()){
            f.clear();Native950Invention.Recipe r=null;for(Native950Invention.Recipe known:Native950Invention.recipes())if(known.product==candidate.product)r=known;
            check(r!=null,"Reviewed armour is exposed by actual manufacture owner");
            int base=Native950CacheItems.definition(r.product).getCSOpcode(5525,0);f.give(base,1);f.give(36725,1);f.give(36390,36);
            double xp=f.xp(Skills.INVENTION);manufacture(f,bench,r.product);f.run(8);
            Item made=p.getInventory().getItem(f.slot(r.product));check(Native950InternalArmour.valid(made),"Manufacture records bounded charge and Invention metadata");
            check(made.getChargesData().getChargesLeft()==100000&&made.getInventionData().getXp()==0,"Fresh armour exact charge and XP");
            check(f.amount(base)==0&&f.amount(36725)==0&&f.amount(36390)==0&&f.xp(Skills.INVENTION)>xp,"Actual recipe consumes armour/augmentor36charges and awards XP");
            check(Native950InventionItems.augmentedId(base)<0,"Direct augmentor cannot bypass workbench Divine charge cost");
            check(Native950InventionItems.kind(r.product)==2&&Native950InventionItems.capacity(r.product)==2,"Two armour gizmo slots");
            int[] vars=Native950InventionItemVariables.of(made);check(vars.length==10&&vars[8]==4&&vars[9]==0,"Check domain5 publishes used charges, zero for new armour");
            check(Native950InventionCheckUi.open(p,93,f.slot(r.product),r.product)&&Native950InventionCheckUi.isOpen(p),"Native1711 Check opens on own internal charge");Native950InventionCheckUi.close(p);
            Native950ItemState before=Native950ItemState.capture(made);check(before.equals(Native950ItemState.capture(Native950ItemState.copy(made))),"Charge/XP/UUID survive durable codec");
        }
        combat(f,c);combine(f);malformed(f);
    }
    private static void manufacture(Native950ProductionUiAcceptance.Fixture f,WorldObject bench,int product){
        check(Native950InventionManufactureUi.open(f.player,bench)&&f.menu().isNativeOpen(),"Original1370/1371 manufacture opens");
        Native950ProductionUiCatalog.Category category=null;for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(product))if(c.rootId==10738){category=c;break;}
        check(category!=null,"Exact augmented armour appears in950manufacture category");
        if(f.menu().currentCategoryId()!=category.id){com.rs.cache.loaders.rs3.RS3ClientScriptMap root=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(10738);
            for(int i=0;i<root.getSize();i++)if(root.getIntValue(i)==category.id){f.nativeButton(1371,28,-1,-1);f.nativeButton(1477,897,i,-1);break;}}
        check(f.menu().currentCategoryId()==category.id,"Encrypted category dropdown selects actual armour category");
        for(int i=0;i<category.displayIds.length;i++)if(category.displayIds[i]==product){f.nativeButton(1371,22,1+4*i,product);break;}
        check(f.menu().selectedDisplayId()==product&&f.menu().maximumQuantity()==1,"Exact recipe card limits quantity by physical ingredients");
        f.response(1370,30);
    }
    private static void combat(Native950ProductionUiAcceptance.Fixture f,Native950Containers c)throws Exception{
        Player p=f.player;f.clear();Native950ChargePack.close(p);Native950FeatureState.put(p,8,null);
        Item armour=Native950InternalArmour.product(36519,1);p.getInventory().items.set(0,armour);check(c.equip(0,36519).moved==1,"Actual equip preserves internal charge metadata");armour=p.getEquipment().getItem(4);
        p.getEquipment().getItems().set(3,new Item(4151));p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());
        Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int maximum){return 0;}public double unit(){return .5;}public double round(){return 1;}};
        Native950MeleeCombat core=new Native950MeleeCombat(Thread.currentThread(),rolls);NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            core.attach(p);core.register(n);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);check(core.attack(p,n)==null,"Internal armour admits combat without any universal pack");n.setHitpoints(50000);
            double itemXp=armour.getInventionData().getXp();check(core.abilityHit(p,n,100,true,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE)>0,"Real primary ability lands");
            check(armour.getChargesData().getChargesLeft()==99999&&armour.getInventionData().getXp()>itemXp,"Real damage drains one internal charge and trains armour");
            core.abilityHit(p,n,100,true,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);check(armour.getChargesData().getChargesLeft()==99999,"Multiple hits in same tick do not double-debit");
            Native950ChargePack.tick(p);core.damage(n,p,0,Hit.HitLook.MELEE_DAMAGE);check(armour.getChargesData().getChargesLeft()==99998,"Incoming blocked hits consume one charge on next tick");
            check(!Native950ChargePack.installed(p)&&Native950ChargePack.charges(p)==0,"Internal charge never creates or debits a universal pack");
            Native950ChargePack.tick(p);Native950PrayerHit pulse=new Native950PrayerHit();core.abilityDamage(p,n,10,Hit.HitLook.MELEE_DAMAGE,0,true,pulse);
            check(armour.getChargesData().getChargesLeft()==99998,"A later bleed tick does not add a charge debit");
            core.cease(p);armour.getChargesData().setChargesLeft(1);armour.getInventionData().setXp(28761);Native950ChargePack.tick(p);Native950ChargePack.combatUse(p);
            check(armour.getChargesData().getChargesLeft()==0&&armour.getId()==36519&&Native950ChargePack.powered(p,armour),"Last charge preserves documented pre-level10 grace");
            double protectedArmour=Native950MeleeGear.summarise(p).armour;check(protectedArmour>500,"Grace keeps genuine armour rating");
            p.getInventory().items.set(0,new Item(36730));p.getEquipment().getItems().set(4,null);p.getInventory().items.set(1,armour);
            check(!Native950EquipmentSiphon.siphon(p,0,1,()->true,0)&&armour.getInventionData().getXp()==28761,"Zero-charge grace cannot be renewed by siphoning");
            p.getInventory().items.set(1,null);p.getEquipment().getItems().set(4,armour);armour.getInventionData().setXp(40119.9);core.abilityHit(p,n,100,true,Hit.HitLook.MELEE_DAMAGE,0);
            check(armour.getInventionData().getXp()>=40120&&armour.getId()==36520&&!Native950ChargePack.powered(p,armour),"Actual XP crossing10 transforms to exact uncharged ID and removes perk power");
            check(Native950MeleeGear.summarise(p).armour==0&&Native950ChargePack.combatRefusal(p)==null,"Uncharged armour contributes zero stats without preventing naked combat");
            check(Native950InventionItemVariables.of(armour)[9]==100000,"Depleted Check publishes all100000charges used");
            Native950Save saved=c.saveSnapshot("internalarm",p.getX(),p.getY(),p.getPlane());java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
            Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"internalarm");check(saved.changedSections(loaded).isEmpty(),"Whole-character save retains empty armour state");
        }finally{core.stop(p);World.removeNative950Npc(n);p.getEquipment().getItems().set(4,null);p.getEquipment().getItems().set(3,null);}
    }
    private static void combine(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;f.clear();p.setAttackedByDelay(0);p.setAttackingDelay(0);
        Item first=Native950InternalArmour.product(36523,1),second=Native950InternalArmour.product(36523,1);first.getChargesData().setChargesLeft(20000);second.getChargesData().setChargesLeft(90000);
        first.getInventionData().setXp(50000);second.getInventionData().setXp(81960);
        Gizmo g=new Gizmo(new Perk[]{new Perk(Native950InventionPerks.BITING,2),null},new int[][]{{-1,-1},{-1,-1},{-1,-1},{-1,-1},{-1,-1}});g.setNativeGizmoKind(2);first.getInventionData().getGizmos()[0]=g;
        java.util.UUID identity=Native950ItemState.capture(first).instanceId();p.getInventory().items.set(0,first);p.getInventory().items.set(1,second);
        check(Native950InternalArmour.combine(p,0,1,()->true),"Selected-item repair combines actual charges");Item combined=p.getInventory().getItem(0);
        check(combined!=null&&combined.getChargesData().getChargesLeft()==100000&&combined.getInventionData().getXp()==81960&&combined.getInventionData().getGizmosCount()==1,"Repair caps excess charges and keeps greater XP and installed gizmos");
        check(identity.equals(Native950ItemState.capture(combined).instanceId()),"Perked armour retains identity through repair");
        second=Native950InternalArmour.product(36523,1);second.getInventionData().getGizmos()[0]=g;p.getInventory().items.set(1,second);check(!Native950InternalArmour.combine(p,0,1,()->true),"Two perked items cannot silently destroy either gizmo");
        first=Native950InternalArmour.product(36523,1);second=Native950InternalArmour.product(36523,1);first.getChargesData().setChargesLeft(0);second.getChargesData().setChargesLeft(0);first.setId(36524);second.setId(36524);p.getInventory().items.set(0,first);p.getInventory().items.set(1,second);
        check(!Native950InternalArmour.combine(p,0,1,()->true)&&first.getId()==36524&&second.getId()==36524,"Two empty uncharged records cannot manufacture a new grace period");
        second=Native950InternalArmour.product(36523,1);p.getInventory().items.set(1,second);check(Native950InternalArmour.combine(p,0,1,()->true)&&p.getInventory().getItem(0).getId()==36523,"Positive replacement charges restore exact functional item ID");
        Item restored=p.getInventory().getItem(0);p.getInventory().items.set(0,null);p.getEquipment().getItems().set(4,restored);check(Math.abs(Native950RangedMagicEquipment.tectonicCriticalChance(p)-.01)<1e-12,"Genuine internal Tectonic grants current Fracture Point passive");
        restored.getChargesData().setChargesLeft(0);restored.getInventionData().setXp(28761);check(Math.abs(Native950RangedMagicEquipment.tectonicCriticalChance(p)-.01)<1e-12,"Tectonic passive persists during zero-charge grace");restored.getInventionData().setXp(40120);Native950InternalArmour.refresh(p);check(Native950RangedMagicEquipment.tectonicCriticalChance(p)==0,"Depleted Tectonic cannot retain its passive");p.getEquipment().getItems().set(4,null);
    }
    private static void malformed(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;f.clear();p.getEquipment().getItems().set(4,new Item(36519));check(Native950ChargePack.combatRefusal(p)!=null,"Bare augmented ID cannot invent free internal power");
        Item bad=Native950InternalArmour.product(36519,1);bad.getChargesData().setMaxCharges(200000);p.getEquipment().getItems().set(4,bad);check(!Native950InternalArmour.valid(bad)&&Native950ChargePack.combatRefusal(p)!=null,"Forged capacity fails closed");p.getEquipment().getItems().set(4,null);
    }
}
