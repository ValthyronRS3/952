package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import com.rs.game.player.client.Native950MiningFourthPassAcceptance.Fixture;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/** Real map morph parents, encrypted Mine/Prospect and optional insignia yield transactions. */
public final class Native950MiningSandstoneAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        require(args.length==1,"Usage: Native950MiningSandstoneAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(),"Cache verification required");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            require(World.getPlayers().isEmpty(),"Isolated world required");
            Native950Mining.verifyCacheBindings();
            try(Fixture f=new Fixture("sand-red",1,2583,2874,0)){mine(f,113011,23194,650,true);bonus(f);}
            try(Fixture f=new Fixture("sand-blue",1,2142,3353,1)){mine(f,113013,32847,750,false);}
            try(Fixture f=new Fixture("sand-meilyr",1,1388,4615,0)){gates(f,113014);mine(f,113014,32847,700,false);}
            try(Fixture f=new Fixture("sand-desert",1,3342,2756,0)){gates(f,113012);}
            return null;
        }).get(300,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS: "+checks+" sandstone map, encrypted interaction, level, unlimited yield and insignia checks");
    }
    private static void level(Player p,int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
    private static void prepare(Fixture f){
        level(f.player,Skills.MINING,99);level(f.player,Skills.STRENGTH,99);level(f.player,Skills.DUNGEONEERING,115);
        if(f.inventoryAmount(45642)==0 && f.player.getEquipment().getWeaponId()!=45642){
            require(Native950Skilling.giveItem(f.player,45642,1),"Pickaxe grant");f.wield(45642);for(int i=0;i<3;i++)f.tick();
        }
    }
    private static WorldObject find(Fixture f,int id){
        for(int region:f.player.getMapRegionsIds()){
            java.util.Map<Short,WorldObject> objects=World.getRegion(region,true).getObjects();if(objects==null)continue;
            for(WorldObject o:objects.values())if(o.getId()==id&&o.getPlane()==f.player.getPlane()){
                System.out.println("Actual cache sandstone "+id+" at "+o.getX()+","+o.getY()+","+o.getPlane());return o;
            }
        }
        throw new AssertionError("Missing actual sandstone "+id);
    }
    private static void settle(Fixture f,int ticks){for(int i=0;i<ticks;i++)f.tick();}
    private static void stop(Fixture f){f.input.walking();f.player.resetWalkSteps();f.tick();}
    private static void clearOre(Fixture f,int id){for(int i=0;i<28;i++){Item x=f.player.getInventory().getItem(i);if(x!=null&&x.getId()==id)f.player.getInventory().items.set(i,null);}}
    private static void mine(Fixture f,int id,int output,int durability,boolean unlimited){
        prepare(f);WorldObject rock=find(f,id);
        Native950MiningData.Rock row=Native950Mining.rock(rock);
        require(row!=null&&row.durability==durability&&row.level==81,"Sandstone variant row");
        require(Native950Mining.accepts(rock,1)&&Native950Mining.accepts(rock,4)&&!Native950Mining.accepts(rock,2),"Morph child operations");
        require(!row.staminaDrain&&!row.rockertunity&&row.geodeType=='-',"Sandstone gathering behavior");
        f.object(rock,4);settle(f,100);require(!f.player.getActionManager().hasSkillWorking(),"Prospect must not mine");require(!f.player.isLocked(),"Prospect is instant since 2019 (wiki Prospecting)");/* SKILLS15 mining: was the pre-2019 lock */
        level(f.player,Skills.MINING,80);f.object(rock,1);settle(f,100);
        require(!f.player.getActionManager().hasSkillWorking()&&f.inventoryAmount(output)==0,"Level 80 refused");
        level(f.player,Skills.MINING,99);f.staminaUpdates=0;double xp=f.player.getSkills().getXp(Skills.MINING);
        f.object(rock,1);int mined=0,target=unlimited?55:2;
        for(int i=0;i<3200&&mined<target;i++){
            f.tick();int held=f.inventoryAmount(output);if(held>0){mined+=held;clearOre(f,output);}
        }
        require(mined>=target,"Sandstone action yielded "+mined+" / "+target+"; active="+f.player.getActionManager().getAction());
        require(f.player.getSkills().getXp(Skills.MINING)>xp,"Damage experience granted");
        require(f.staminaUpdates==0,"Sandstone no stamina UI/drain");
        require(Native950Mining.current(rock),"Sandstone remains after continuous mining");
        require(f.inventoryAmount(44816)+f.inventoryAmount(44817)+f.inventoryAmount(44818)==0,"Sandstone gives no geodes");
        stop(f);for(int i=0;i<28;i++)f.player.getInventory().items.set(i,new Item(23194));
        f.object(rock,1);settle(f,100);require(!f.player.getActionManager().hasSkillWorking(),"Full backpack refuses action");
        for(int i=0;i<28;i++)f.player.getInventory().items.set(i,null);
    }
    private static void gates(Fixture f,int id){
        prepare(f);WorldObject rock=find(f,id);Native950MiningData.Rock row=Native950Mining.rock(rock);
        require(row!=null&&row.durability==(id==113014?700:600),"Location-specific durability");
        if(id==113014){level(f.player,Skills.DUNGEONEERING,114);require(!Native950MiningSandstone.canMine(f.player,rock),"Meilyr level 114 blocked");}
        else require(!Native950MiningSandstone.canMine(f.player,rock),"Elite Desert requirement enforced");
        f.object(rock,1);settle(f,120);require(!f.player.getActionManager().hasSkillWorking(),"Encrypted gated Mine refused");
        if(id==113014){level(f.player,Skills.DUNGEONEERING,115);require(Native950MiningSandstone.canMine(f.player,rock),"Meilyr level 115 admitted");}
    }
    private static void bonus(Fixture f){
        WorldObject rock=find(f,113011);Item insignia=new Item(31924);f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,insignia);
        require(Native950MiningSandstone.bonus(f.player,23194,9)&&!Native950MiningSandstone.bonus(f.player,23194,10),"Charged ten percent boundary");
        require(!Native950MiningSandstone.bonus(f.player,436,0),"No insignia ordinary ore bonus");
        Native950CollectorsInsignia.setRemaining(f.player,insignia,0);
        require(Native950MiningSandstone.bonus(f.player,32847,4)&&!Native950MiningSandstone.bonus(f.player,32847,5),"Passive five percent boundary");
        Native950CollectorsInsignia.setRemaining(f.player,insignia,200);IntSupplier old=Native950MiningSandstone.rolls;Native950MiningSandstone.rolls=()->0;
        try{
            f.object(rock,1);for(int i=0;i<400&&f.inventoryAmount(23194)<2;i++)f.tick();stop(f);
            require(f.inventoryAmount(23194)==2&&Native950CollectorsInsignia.remaining(f.player,insignia)==199,"Two delivered sandstone spends one charge");
            clearOre(f,23194);for(int i=0;i<27;i++)f.player.getInventory().items.set(i,new Item(23194));
            f.object(rock,1);for(int i=0;i<400&&f.inventoryAmount(23194)<28;i++)f.tick();stop(f);
            require(f.inventoryAmount(23194)==28,"Last slot preserves base sandstone");
            require(Native950CollectorsInsignia.remaining(f.player,insignia)==199,"Trimmed bonus does not spend charge");
        }finally{Native950MiningSandstone.rolls=old;}
    }
    private static void require(boolean okay,String why){if(!okay)throw new AssertionError(why);checks++;}
}
