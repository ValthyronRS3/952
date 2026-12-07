package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real 950 cache, encrypted player menus, actual item exchanges and in-memory checkpoint tests. */
public final class Native950FourFeaturesAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
                siphon(f);presets(f);helmets(f);pets(f);
            }return null;
        }).get(150,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS: "+checks+" four-feature acceptance checks; paired cache, encrypted siphon/preset menus, item identity, checkpoint, on-task helmets and pet reward paths. No account files or listener.");
    }
    private static void siphon(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        Player p=f.player;f.clear();for(int s:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION})f.level(s,99);
        Native950InventionDiscovery.discoverAll(p);f.give(4151,1);f.give(36725,1);
        check(Native950InventionItems.augment(p,f.slot(4151),4151,f.slot(36725),()->true),"Whip augmentation");
        Item item=p.getInventory().getItem(f.slot(36621));item.getInventionData().setXp(81960);
        check(Native950EquipmentSiphon.tier(item)==70&&Native950EquipmentSiphon.experience(12,70)==459000,"Cache whip siphon tier/payout mismatch");
        item.getInventionData().getGizmos()[0]=new Gizmo(new Perk[]{new Perk(14,1),null},new int[][]{{0,1}});
        Item expected=Native950ItemState.copy(item);expected.getInventionData().setXp(0);f.give(36730,3);f.run(2);
        double before=p.getSkills().getXp(Skills.INVENTION);
        f.use(36730,36621);f.run(1);check(p.getDialogueManager().hasDialogue(),"Encrypted siphon did not open confirmation");
        f.response(1188,13);f.run(1);check(item.getInventionData().getXp()==81960&&f.amount(36730)==3,"Cancel changed equipment");
        f.use(36730,36621);f.run(1);f.response(1188,8);f.run(1);
        check(f.amount(36730)==2,"Siphon did not consume exactly one");
        check(Native950ItemState.capture(expected).equals(Native950ItemState.capture(p.getInventory().getItem(f.slot(36621)))),"Siphon changed UUID/gizmos/other state");
        check(p.getSkills().getXp(Skills.INVENTION)>before,"Siphon awarded no XP");
        double paid=p.getSkills().getXp(Skills.INVENTION);f.response(1188,8);f.run(1);
        check(f.amount(36730)==2&&p.getSkills().getXp(Skills.INVENTION)==paid,"Replayed confirmation paid again");
        item=p.getInventory().getItem(f.slot(36621));item.getInventionData().setXp(81960);f.run(2);
        f.use(36621,36730);f.run(1);check(p.getDialogueManager().hasDialogue(),"Reverse item-on-item siphon confirmation missing");item.getInventionData().setXp(81961);f.response(1188,8);f.run(1);
        check(f.amount(36730)==2&&item.getInventionData().getXp()==81961,"Changed item state accepted stale confirmation");
        final int target=f.slot(36621),source=f.slot(36730);item.getInventionData().setXp(320080);
        check(Native950EquipmentSiphon.siphon(p,source,target,()->true,0),"Level 16 siphon refused");
        check(f.amount(36730)==2&&p.getInventory().getItem(target).getInventionData().getXp()==0,"Level 16 consumed siphon or retained XP");
        p.getInventory().getItem(target).getInventionData().setXp(117397);
        check(Native950EquipmentSiphon.siphon(p,source,target,()->true,.5)&&f.amount(36730)==2,"Level 13 saved branch");
        p.getInventory().getItem(target).getInventionData().setXp(117397);
        check(Native950EquipmentSiphon.siphon(p,source,target,()->true,.49)&&f.amount(36730)==1,"Level 13 consumed branch");
        check(!Native950EquipmentSiphon.siphon(p,source,target,()->true,0),"Level 1 resiphoned");
        p.getInventory().getItem(target).getInventionData().setXp(81960);
        p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        check(!Native950EquipmentSiphon.siphon(p,source,target,()->true,0)&&f.amount(36730)==1,"Controller refusal lost siphon");p.getControlerManager().forceStop();
        Native950InventionDiscovery.restore(p,null);
        check(!Native950EquipmentSiphon.siphon(p,source,target,()->true,0),"Undiscovered siphon succeeded");Native950InventionDiscovery.discoverAll(p);
        checkpoint(p);f.clear();
    }
    private static void presets(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        Player p=f.player;Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.bootstrap(p);f.drain();
        int[] type=new int[14],id=new int[14];type[0]=1;id[0]=9;
        check(Native950AbilityBook.byRow(1,9)!=null,"Pinned Punish ability missing");
        byte[] bar=Native950ActionBar.encode(type,id,1,8,7);check(Native950ActionBar.restorePreset(p,bar),"Fixture bar restore");
        f.nativeButton(1430,256,-1,-1);f.run(1);check(f.menu().isOpen(),"Cog did not open presets");
        f.response(1188,8);f.run(1);f.response(1188,8);f.run(1);
        check(Native950AbilityPresets.decode(Native950FeatureState.stored(p).get(35))[0].bar!=null,"UI Save current bar did not save");
        Native950Abilities.setAdrenaline(p,75);Native950Abilities.startGlobal(p);
        Native950ActionBar.restorePreset(p,Native950ActionBar.encode(new int[14],new int[14],0,14,1));
        check(Native950AbilityPresets.load(p,0).startsWith("Loaded"),"Load failed");
        check(Arrays.equals(bar,Native950ActionBar.snapshot(p)),"Load lost bar/mode/Revolution settings");
        check(Native950Abilities.adrenaline(p)==75&&Native950Abilities.globalBlocked(p),"Preset reset adrenaline or global cooldown");
        f.nativeButton(1430,256,-1,-1);f.run(1);f.response(1188,8);f.run(1);f.response(1188,18);f.run(1);
        check(p.getInterfaceManager().getInterfaceParentId(1469)!=-1,"Rename input not opened");
        text(f,"Slayer melee");f.run(1);
        check("Slayer melee".equals(Native950AbilityPresets.decode(Native950FeatureState.stored(p).get(35))[0].name),"Encrypted rename failed");
        byte[] before=Native950FeatureState.stored(p).get(35);text(f,"Forged rename");f.run(1);
        check(Arrays.equals(before,Native950FeatureState.stored(p).get(35)),"Unsolicited text changed preset");
        check(!Native950AbilityPresets.rename(p,0,"<col=red>",before),"Markup accepted in name");
        checkpoint(p);f.clear();
    }
    private static void text(Native950ProductionUiAcceptance.Fixture f,String text){
        byte[] raw=text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);ByteBuf b=Unpooled.buffer(raw.length+3);
        b.writeByte((17+f.clientCipher.getAsInt())&255);b.writeByte(raw.length+1);b.writeBytes(raw);b.writeByte(0);f.send(b);
    }
    private static void helmets(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;p.getNative950Slayer().set(5,8461,5);
        p.getEquipment().getItems().set(0,new Item(13263));
        check(Native950SlayerHelmet.accuracy(p,41,0)==1.125,"Basic helmet melee accuracy missing");
        check(Native950SlayerHelmet.accuracy(p,41,1)==1,"Basic helmet boosted Ranged");
        check(Native950SlayerHelmet.accuracy(p,1612,0)==1,"Off-task Banshee got bonus");
        check(Native950SlayerHelmet.damage(p,41,0,1000,false,1)==1075,"On-task damage boost wrong");
        check(Native950SlayerHelmet.damage(p,41,0,1000,true,1)==1000,"Helmet boosted bleed");
        p.getEquipment().getItems().set(0,new Item(15492));
        check(Native950Slayer.equipmentRefusal(p,1612)==null,"Full helmet lost Banshee protection off-task");
        for(int style=0;style<3;style++)check(Native950SlayerHelmet.accuracy(p,41,style)==1.125,"Full helmet style missing "+style);
        check(Native950SlayerHelmet.accuracy(p,41,3)==1,"Necromancy got unearned lens bonus");
        p.getEquipment().getItems().set(0,new Item(13277));check(Native950SlayerHelmet.accuracy(p,41,0)==1,"Masked earmuffs got helmet bonus");
        p.getEquipment().getItems().set(0,null);f.give(15492,1);check(Native950SlayerHelmet.accuracy(p,41,0)==1,"Backpack helmet boosted combat");
        p.getNative950Slayer().set(180,8461,5);check(Native950SlayerHelmet.onTask(p,1615),"Abyssal demon task alias not respected");
        p.getNative950Slayer().clearTask();check(!Native950SlayerHelmet.onTask(p,1615),"Completed task retained bonus");f.clear();
        NPC chicken=NPC.createNative950(41,new WorldTile(3218,3258,0),1);
        NPC offTask=NPC.createNative950(7873,new WorldTile(3219,3258,0),1);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
            public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}
        });combat.attach(p);
        for(NPC n:new NPC[]{chicken,offTask}){World.addNative950Npc(n);World.updateEntityRegion(n);combat.register(n);n.setHitpoints(2000);}
        try{
            p.getNative950Slayer().set(5,8461,5);p.getEquipment().getItems().set(0,new Item(15492));
            int hit=combat.abilityHit(p,chicken,100,true);
            check(hit==107||hit==108,"Actual combat did not apply task damage bonus");
            check(combat.abilityHit(p,offTask,100,false)==100,"Actual off-task secondary damage got bonus");
            check(combat.abilityDotHit(p,chicken,100,true,com.rs.game.Hit.HitLook.MELEE_DAMAGE,0)==100,"Actual bleed got helmet bonus");
        }finally{
            combat.detach(p);for(NPC n:new NPC[]{chicken,offTask})World.removeNative950Npc(n);
            p.getEquipment().getItems().set(0,null);p.getNative950Slayer().clearTask();
        }
    }
    private static void pets(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950SkillingPets.binding(p,true,()->0);
        p.getSkills().addXp(Skills.ATTACK,100);check(f.amount(41422)==0,"Generic XP rolled combat pet");
        NPC target=NPC.createNative950(41,new WorldTile(3218,3258,0),1);World.addNative950Npc(target);World.updateEntityRegion(target);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
            public boolean accurate(long a,long d){return true;}public int damage(int maximum){return maximum;}
        });combat.attach(p);combat.register(target);
        try{
            Arrays.fill(p.getCombatDefinitions().getMeleeCombatExperienceGain(),false);p.getCombatDefinitions().getMeleeCombatExperienceGain()[0]=true;
            p.setXpLocked(true);double xp=p.getSkills().getXp(Skills.ATTACK);
            Native950CombatExperience.awardKill(p,target,100,50,0);
            check(f.amount(41422)==1&&f.amount(41425)==1,"Locked-XP training did not roll selected combat/Constitution pets");
            check(f.amount(41423)==0&&f.amount(41424)==0,"Unselected combat skills rolled pets");
            check(p.getSkills().getXp(Skills.ATTACK)==xp,"Pet roll bypassed XP lock");
            Native950CombatExperience.awardKill(p,target,100,50,0);check(f.amount(41422)==1&&f.amount(41425)==1,"Owned combat pets duplicated");p.setXpLocked(false);
            Native950CombatExperience.awardKill(p,target,100,100,3);check(f.amount(55307)==1,"Necromancy pet missing");
            p.getNative950Slayer().set(5,8461,1);combat.abilityHit(p,target,10000,true);
            check(target.isDead()&&!p.getNative950Slayer().hasTask(),"Committed kill did not complete Slayer task");
            check(f.amount(38128)==1,"Final task kill did not roll Crabbe");
            combat.abilityHit(p,target,10000,true);check(f.amount(38128)==1,"Dead target repeated Crabbe");
            f.run(2);
        }finally{p.setXpLocked(false);combat.detach(p);World.removeNative950Npc(target);}
    }
    private static void checkpoint(Player p)throws Exception{
        Native950Save save=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()).withSkillProgress(Native950SkillProgress.capture(p));
        java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(save),p.getUsername());
        check(save.changedSections(loaded).isEmpty(),"Atomic checkpoint lost item or feature state");
    }
}
