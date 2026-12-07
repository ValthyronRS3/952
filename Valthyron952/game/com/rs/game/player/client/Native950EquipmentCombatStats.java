package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Authoritative native combat values for cache scripts8461/8463/8465. */
final class Native950EquipmentCombatStats {
    private Native950EquipmentCombatStats(){}
    static void publish(Player p){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        Native950QuestPinFile.verify("/native950/equipment-stats-combat-950.properties");
        for(Map.Entry<Integer,Integer> e:snapshot(p).entrySet()){
            p.getVarsManager().setVar(e.getKey(),e.getValue());
            p.getRealChannel().write(Native950Packets.varp(e.getKey(),e.getValue()));
        }
        //8465 consumes tank/shield values in tenths of a percent.
        bit(p,22841,(int)Math.floor(Native950TankArmour.tankReduction(p)*1000));
        bit(p,22842,(int)Math.floor(Native950TankArmour.shieldReduction(p)*1000));
        p.getRealChannel().flush();
    }
    private static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);p.getRealChannel().write(Native950Packets.varbitSmall(id,value));}
    static Map<Integer,Integer> snapshot(Player p){
        Map<Integer,Integer> v=new LinkedHashMap<>();
        double[] armour=Native950CombatUnits.wornArmour(p);double total=0;for(double a:armour)total+=a;
        v.put(711,(int)Math.floor(total));v.put(3563,(int)Math.floor(Native950CombatPrayer.levelRating(p,Skills.DEFENCE)));
        int life=0;double[] penalty=new double[4];
        Item[] worn=p.getEquipment().getItems().getItems();
        for(int slot=0;slot<worn.length;slot++){
            if(worn[slot]==null||Native950CosmeticEquipment.isNeutralCosmeticEquipment(worn[slot].getId(),slot))continue;
            ItemDefinitions d=Native950CacheItems.definition(worn[slot].getId());if(d==null||!d.loaded)continue;
            life+=Native950MeleeGear.lifePoints(slot,d);
            for(int style=0;style<4;style++)penalty[style]+=Native950MeleeGear.wrongClassPenalty(slot,d,style+1);
        }
        v.put(3596,life);int[] penalties={1037,1038,1039,11308},affinities={712,713,714,11217};
        for(int style=0;style<4;style++){
            v.put(penalties[style],(int)Math.floor(penalty[style]));
            v.put(affinities[style],(int)Math.floor(Native950CombatUnits.playerAffinity(armour,style)));
        }
        int[] slots={Equipment.SLOT_WEAPON,Equipment.SLOT_SHIELD},vars={3561,3562};
        for(int h=0;h<2;h++){
            Item item=p.getEquipment().getItem(slots[h]);ItemDefinitions d=item==null?null:Native950CacheItems.definition(item.getId());
            int style=item==null?(h==0?0:-1):Native950CombatStyles.classify(d);
            int skill=style==0?Skills.ATTACK:style==1?Skills.RANGE:style==2?Skills.MAGIC:Skills.NECROMANCY;
            v.put(vars[h],style<0?0:(int)Math.floor(Native950CombatPrayer.levelRating(p,skill)));
            v.put(h==0?717:718,attackType(p,d,style,h==1));
            //8463 halves716 itself; both server hand fields therefore carry the full hand basis.
            v.put(h==0?715:716,handDamage(p,d,style,h==1));
        }
        int abilityDamage=0;
        try{
            Native950MeleeCombat.Loadout gear=Native950MeleeCombat.loadout(p);
            abilityDamage=(int)Math.floor(Native950AbilityLoadout.displayDamage(p,gear));
        }catch(IllegalArgumentException unavailable){/* Unusable gear has no executable ability damage. */}
        v.put(3531,abilityDamage);
        //8461 adds half3532 for matching dual-wield classes.3531 already contains that contribution.
        v.put(3532,0);
        return v;
    }

    private static int attackType(Player p,ItemDefinitions d,int style,boolean offhand){
        if(d==null)return offhand?0:7; // enum6744: bare-handed crushing; absent off-hand has no type.
        if(style==Native950CombatStyles.NECROMANCY)return 37;
        if(style==Native950CombatStyles.MAGIC){Native950Magic.Spell spell=Native950Magic.selected(p);return spell==null?0:Math.max(0,spell.element);}
        if(style==Native950CombatStyles.MELEE){Native950MeleeWeapons.Profile w=Native950MeleeWeapons.resolve(d.getId());return w==null?0:w.attackType;}
        if(style==Native950CombatStyles.RANGED){Native950RangedWeapons.Profile w=Native950RangedWeapons.resolve(d.getId());return w==null?0:w.attackType;}
        return 0;
    }

    /** The cache's retained hand readout, separate from3531's current ability damage.
     * Combat Stats37032361 and scripts8461/8463 still use weapon + speed-scaled skill + gear.
     * Auto-attack37125051 confirms this is not the current basic-attack damage contract. */
    private static int handDamage(Player p,ItemDefinitions d,int style,boolean offhand){
        if(style<0)return 0;
        int fullHand=Native950MeleeFormulas.MAIN_HAND,speed=4,param=style==0?641:style==1?643:style==2?965:8881;
        int skill=style==0?Skills.STRENGTH:style==1?Skills.RANGE:style==2?Skills.MAGIC:Skills.NECROMANCY;
        double weapon=0,bonus=wornDamageBonus(p,param,style),level=p.getSkills().getLevel(skill);
        if(d!=null){
            Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(d.getId());
            if(type==null||d.equipSlot!=(offhand?Equipment.SLOT_SHIELD:Equipment.SLOT_WEAPON))return 0;
            boolean two=type.twoHanded;
            fullHand=two&&d.getCSOpcode(2832,0)!=1?Native950MeleeFormulas.TWO_HAND:Native950MeleeFormulas.MAIN_HAND;
            speed=Math.max(4,d.getCSOpcode(14,4));
            if(style==Native950CombatStyles.MELEE)weapon=Math.max(0,d.getCSOpcode(641,0))/10.0;
            else if(style==Native950CombatStyles.NECROMANCY)weapon=Math.max(0,d.getCSOpcode(8881,0))/10.0;
            else if(style==Native950CombatStyles.RANGED){
                Native950RangedWeapons.Profile w=Native950RangedWeapons.resolve(d.getId());if(w==null)return 0;
                int ammunition=0;boolean hasAmmunition=false;Item ammo=Native950PernixQuiver.ammunition(p,w);
                if(ammo!=null&&Native950RangedAmmunition.accepts(w,ammo.getId())){
                    Native950RangedAmmunition.Round round=Native950RangedAmmunition.resolve(ammo.getId());
                    if(round!=null){hasAmmunition=true;ammunition=Math.min(round.damage643,RS3ClientScriptMap.getMap(7443).getIntValue(w.tier));}
                }
                int weaponPart=w.damage643;
                if(w.optionalAmmunition()&&hasAmmunition){
                    //8461: a chargebow's stored damage includes its own arrow. Equipped arrows
                    //replace that arrow; enum12907 selects the speed-specific bow-only component.
                    int components=RS3ClientScriptMap.getMap(12907).getIntValue(w.speed);
                    if(components>0)weaponPart=RS3ClientScriptMap.getMap(components).getIntValue(w.tier);
                }
                weapon=(weaponPart+ammunition)/10.0;
                speed=Math.min(6,speed); //8461 caps the ranged skill component at average speed.
            }else if(style==Native950CombatStyles.MAGIC){
                Native950Magic.Spell spell=Native950Magic.selected(p);if(spell==null)return 0;
                int tier=Native950MeleeFormulas.tierFromAccuracy(d.getCSOpcode(3,0));if(tier<1)return 0;
                Map<Integer,Integer> spellFields=Native950CombatStyles.struct(Cache.STORE.getIndexes()[22].getFile(spell.struct>>>5,spell.struct&31));
                int scaled=Math.max(0,(Math.min(tier,spell.scaleCap)-spell.level)*spellFields.getOrDefault(2878,0));
                //8461's authored Spell tooltip: base spell, tier scaling and the staff contribution.
                double spellBase=Math.min(96*tier,spell.damage10);
                weapon=(spellBase*(two?1.5:1)+(two?79.5*tier:0)+scaled)/10.0;
            }
        }
        double skillPart=Native950MeleeFormulas.skillBonus((int)level,fullHand,speed);
        double gearPart=Native950MeleeFormulas.strengthBonusScaled(bonus,fullHand,speed);
        return (int)Math.floor(Math.max(0,weapon+skillPart+gearPart)+1e-9);
    }

    private static double wornDamageBonus(Player p,int parameter,int style){
        double bonus=0;Item[] items=p.getEquipment().getItems().getItems();
        for(int slot=0;slot<items.length;slot++){
            Item i=items[slot];if(i==null||slot==Equipment.SLOT_WEAPON||style==Native950CombatStyles.RANGED&&slot==Equipment.SLOT_ARROWS
                    ||Native950CosmeticEquipment.isNeutralCosmeticEquipment(i.getId(),slot))continue;
            ItemDefinitions d=Native950CacheItems.definition(i.getId());if(d==null||!d.loaded)continue;
            if(slot==Equipment.SLOT_SHIELD&&Native950CombatStyles.classify(d)>=0)continue;
            bonus+=Math.max(0,d.getCSOpcode(parameter,0))/10.0;
        }
        return bonus;
    }
}
