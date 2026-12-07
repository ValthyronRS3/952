package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.Map;
import java.util.HashMap;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

/** Exact neckwear, real prayer owners, four native loadouts and ordinary/boss combat. */
public final class Native950ZealotsAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    private static void near(double actual,double expected,String why){check(Math.abs(actual-expected)<1e-8,why+" = "+actual);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950ZealotsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){
        Native950Zealots.verify();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Map<Integer,Integer> displayed=new HashMap<>();
            f.channel.pipeline().addLast("zealots-prayer-wire",new io.netty.channel.ChannelOutboundHandlerAdapter(){public void write(io.netty.channel.ChannelHandlerContext ctx,Object value,io.netty.channel.ChannelPromise promise)throws Exception{
                if(value instanceof Native950Packets.Packet){Native950Packets.Packet packet=(Native950Packets.Packet)value;byte[] b=packet.payload();
                    if(packet.type()==ServerPacket.VARP_SMALL)displayed.put((b[1]&255)<<8|((b[2]&255)-128&255),(int)b[0]);
                    else if(packet.type()==ServerPacket.VARP_LARGE)displayed.put((b[1]&255)<<8|((b[0]&255)-128&255),(b[4]&255)<<24|(b[5]&255)<<16|(b[2]&255)<<8|(b[3]&255));
                }super.write(ctx,value,promise);
            }});
            Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);
            for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
            Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
                public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}
            },new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
            NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
            try{
                p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());
                c.attach(p);c.register(n,profile(),true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(19892));
                check(Native950Zealots.worn(p),"paired19892 is exact equipped amulet");check(Native950CombatPrayer.equipmentBonus(p)==-5,"real prayer drain reads its negative five bonus");
                check(Prayer.drainInterval(.6,-5)==571,"negative bonus shortens normal prayer drain interval");
                for(int style=0;style<4;style++){
                    equipStyle(p,style);prayers(p,false,new int[][]{{2,1},{4,3},{6,5},{Prayer.HAND_OF_JUDGEMENT,Prayer.DECAY}}[style]);
                    near(Native950CombatPrayer.damageMultiplier(p,style),1.16,"single-stat damage gains flat ten points style"+style);
                    Native950MeleeCombat.Loadout gear=Native950MeleeCombat.loadout(p);Native950AbilityLoadout l=c.abilityLoadout(p,n);
                    int weapon=gear.melee!=null?gear.melee.main.accuracy:gear.ranged!=null?gear.ranged.main.accuracy:gear.profile.accuracy;
                    double expected=.5*(weapon+1403)/(1000+1212.0);
                    near(l.rawChance,expected,"captured native rating adds17.4 rather than amplifying weapon accuracy style"+style);
                    near(l.prayer,1.16,"executable ability snapshot receives Zealots damage style"+style);
                    check(Native950InventionCombatPerks.baseAccuracy(p,gear,style)==weapon+1403,"Energising base accuracy uses the same rating style"+style);
                    Native950EquipmentStats.publish(p);check(p.getVarsManager().getValue(3561)==1403,"equipment skill rating shows amplified contribution style"+style);
                    check(Integer.valueOf(16).equals(displayed.get(new int[]{1030,1032,1034,11307}[style])),"prayer damage packet displays16percent style"+style);
                    if(style==2)check(Native950Hexes.spellAccuracy(p)==weapon+1403,"explicit Magic spell uses the same amplified prayer rating");
                    p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);Native950EquipmentStats.publish(p);
                    near(Native950CombatPrayer.damageMultiplier(p,style),1.06,"removing amulet immediately restores ordinary prayer style"+style);
                    check(Integer.valueOf(6).equals(displayed.get(new int[]{1030,1032,1034,11307}[style])),"removal immediately clears displayed extra damage style"+style);
                    p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(19892));
                }
                equipStyle(p,0);prayers(p,false,2);f.level(Skills.ATTACK,1);
                near(Native950CombatPrayer.levelRating(p,Skills.ATTACK),70.4,"low-level nonlinear rating gains2.4 without rounding prayer levels");
                check(Native950CombatPrayer.accuracy(p,Skills.ATTACK,100,.7)==169,"fraction survives until final weapon-minus-penalty floor");f.level(Skills.ATTACK,99);
                p.getPrayer().unlockCodexPrayer(5);prayers(p,false,1,Prayer.DIVINE_RAGE);
                near(Native950CombatPrayer.damageMultiplier(p,0),1.21,"Divine Rage stacks with eligible normal prayer for21percent");
                prayers(p,false,Prayer.DIVINE_RAGE);near(Native950CombatPrayer.damageMultiplier(p,0),1.05,"Divine Rage alone is not a single-stat prayer");
                for(int index:new int[]{19,20,21,Prayer.SANCTITY}){prayers(p,false,index);for(int style=0;style<4;style++)check(Native950Zealots.damageBonus(p,style)==0,"multi-stat normal prayer excluded "+index+" style"+style);}
                for(int style=0;style<4;style++){
                    int[] pair=new int[][]{{14,22},{15,16},{17,18},{Prayer.LEECH_NECROMANCY_ATTACK,Prayer.LEECH_NECROMANCY_STRENGTH}}[style];prayers(p,true,pair);
                    near(Native950CombatPrayer.damageMultiplier(p,style),1.12,"leech starts at two plus ten percent style"+style);
                    for(int hit=0;hit<6;hit++)Native950CombatPrayer.outgoing(p,n,10,style,10000);
                    near(Native950CombatPrayer.damageMultiplier(p,style),1.18,"six admitted hits reach amplified leech cap style"+style);
                    int skill=new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY}[style];
                    near(Native950CombatPrayer.levelRating(p,skill),Native950MeleeFormulas.levelBonus(104)+(Native950MeleeFormulas.levelBonus(104)-1212)*.1,"leech accuracy amplifies only five-level contribution style"+style);
                    p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);near(Native950CombatPrayer.damageMultiplier(p,style),1.08,"leech accumulation survives removing amulet style"+style);
                    p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(19892));near(Native950CombatPrayer.damageMultiplier(p,style),1.18,"re-equipping immediately restores leech bonus style"+style);
                }
                prayers(p,true,32);near(Native950CombatPrayer.damageMultiplier(p,0),1.10,"Turmoil remains excluded");
                p.getPrayer().unlockCodexPrayer(0);prayers(p,true,35);near(Native950CombatPrayer.damageMultiplier(p,0),1.12,"Malevolence remains excluded");
                prayers(p,false,1);p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(19892,2));near(Native950CombatPrayer.damageMultiplier(p,0),1.06,"forged stacked amulet has no passive");
                p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(19892));p.getPrayer().setPrayerpoints(0);near(Native950CombatPrayer.damageMultiplier(p,0),1,"exhausted prayer has no damage benefit");
                actualDamage(f,c,p,n);
                incoming(f,c,p,n);
                f.drain();check(f.transport.terminalFailure()==null,"all damage and rating displays cross native encrypted transport");
            }finally{if(f.transport.terminalFailure()!=null)f.transport.terminalFailure().printStackTrace();Native950BossRandom.overrideForTests(null);c.detach(p);c.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
        }
    }
    private static void actualDamage(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Player p,NPC n){
        equipStyle(p,0);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));prayers(p,false,1);
        check(c.attack(p,n)==null,"ordinary live target admitted for encrypted Bash");Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);
        Native950AbilityLoadout l=c.abilityLoadout(p,n);double shield=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0;
        int expected=(int)Math.floor((l.base+shield+99)*.6*l.chance*1.16/10),before=n.getHitpoints();
        Native950ActionBar.command(p,new String[]{"1","Bash"});f.nativeButton(1430,66,-1,-1);f.drain();
        check(before-n.getHitpoints()==expected,"real encrypted Bash applies the amplified damage prayer exactly once");
    }
    private static void incoming(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,Player p,NPC n){
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);prayers(p,false,0);n.resetCombat();
        check(Native950CombatPrayer.armourRating(p,0)==1403,"Defence single-stat prayer adds only17.4 armour");
        near(Native950CombatUnits.npcHitChance(p,n,profile()),Math.min(1,.6*Native950CombatUnits.npcAccuracy(n,profile())/1403),"ordinary NPC chance uses amplified prayer armour");
        near(Native950KingBlackDragon.chance(p,n,c,0),Math.min(1,.6*Math.max(0,Native950CombatUnits.npcAccuracy(n,profile())-Native950KingBlackDragon.CACHE_MELEE_ACCURACY+Native950KingBlackDragon.ACCURACY)/1403),"KBD rating shares the native armour helper");
        Native950BossFight fight=c.attachEncounter(n,profile(),new Native950BossEncounter(){},null);check(c.attack(p,n)==null,"boss live target admitted");
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.516));
        Native950BossAttack hit=Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Zealots armour boundary").accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(1200).range(1000,1000).build();
        Native950Abilities.reset(p);p.setHitpoints(p.getMaxHitpoints());int before=p.getHitpoints();fight.hit(p,hit);check(p.getHitpoints()==before,"actual boss roll misses at amplified armour boundary");
        p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);fight.hit(p,hit);check(p.getHitpoints()<before,"same boss roll lands after amulet removal");
    }
    private static void prayers(Player p,boolean curses,int... indices){Prayer q=p.getPrayer();q.closeAllPrayers();q.setPrayerBook(curses);q.setPrayerpoints(990);p.setPrayerDelay(-1);for(int i:indices){int entry=curses?i:i==3?4:i==4?3:i==5?6:i==6?5:i;q.switchPrayer(entry,false);check(q.usingPrayer(curses?1:0,i),"real prayer activation "+i);}}
    private static void equipStyle(Player p,int style){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(new int[]{45528,841,1381,55540}[style]));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,style==3?new Item(55542):null);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,style==1?new Item(882,100):null);if(style==2)check(Native950Magic.setAutocast(p,14738),"real Air Strike selection");}
    private static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,126,10000,99,99,0,10,3,3,-1,-1,-1,0,0,"Zealots arithmetic target",false,false,false,3,1000,1200,1,-1,new int[]{50,50,50,50},0,1,false);}
}
