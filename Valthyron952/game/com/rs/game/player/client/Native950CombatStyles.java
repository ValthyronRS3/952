package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.io.InputStream;
import java.util.*;

/** Basic auto-attacks use current item/weapon structs and the existing910 combat tick/XP loop.
 * Air spells progress automatically; ammunition caps ranged damage. Abilities and projectiles follow later. */
public final class Native950CombatStyles {
    public static final int MELEE=0,RANGED=1,MAGIC=2,NECROMANCY=3;
    private static Object store;
    private static final Map<Integer,Profile> profiles=new HashMap<>();
    private Native950CombatStyles() { }
    public static synchronized Profile profile(int id) {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalArgumentException("The current combat cache is unavailable.");
        if(store!=Cache.STORE){profiles.clear();store=Cache.STORE;}
        if(!profiles.containsKey(id))profiles.put(id,decode(Native950CacheItems.definition(id)));
        Profile p=profiles.get(id);
        if(p==null)throw new IllegalArgumentException("That weapon does not have a supported basic attack yet.");
        return p;
    }
    private static Profile decode(ItemDefinitions d) {
        if(d==null||d.equipSlot!=3||Native950EquipmentTypes.resolve(d.getId())==null)return null;
        int style=classify(d);
        if(style<0)return null;
        int struct=d.getCSOpcode(686,-1);
        if(struct<0)return null;
        byte[] raw=Cache.STORE.getIndexes()[22].getFile(struct>>>5,struct&31);
        Map<Integer,Integer> params=struct(raw);
        int anim=params.getOrDefault(2914,-1),block=params.getOrDefault(2917,425),weaponStyle=params.getOrDefault(2853,-1);
        if(!sequence(anim)||!sequence(block))return null;
        // Current weapon structs distinguish ordinary consumable dart/knife/axe/javelin
        // families from chinchompas and powered weapons. A thrown weapon is its own ammunition.
        int ammo=style==RANGED?(weaponStyle==8?1:weaponStyle==9?2:
                weaponStyle==10&&ordinaryThrown(d,struct)?3:-1):0;
        if(ammo<0)return null;
        int skill=style==RANGED?Skills.RANGE:style==MAGIC?Skills.MAGIC:style==NECROMANCY?28:Skills.ATTACK;
        Native950EquipmentTypes.Type equipment=Native950EquipmentTypes.resolve(d.getId());
        Map<Integer,Integer> requirements=equipment.requirements;
        // Magic weapons carry no param 23: their tier is the one behind the stored weapon accuracy
        // (param 3), e.g. staff of air 150 = tier 5, battlestaff 454 = 30, mystic 628 = 40.
        int accuracy=style==MAGIC?Math.max(0,d.getCSOpcode(3,0)):style==NECROMANCY?Math.max(0,d.getCSOpcode(8879,0)):0;
        int magicTier=accuracy>0?Native950MeleeFormulas.tierFromAccuracy(accuracy):-1;
        int tier=Math.max(1,Math.min(120,d.getCSOpcode(23,magicTier>0?magicTier:requirements.getOrDefault(skill,1))));
        return new Profile(style,skill,tier,Math.max(2,Math.min(10,d.getCSOpcode(14,4))),
                style==MELEE?1:Math.max(2,Math.min(10,d.getCSOpcode(13,6))),anim,block,ammo,
                Native950Magic.elementSupply(d.getId()),accuracy,equipment.twoHanded);
    }
    static int classify(ItemDefinitions d){
        if(d==null)return -1;
        if(d.getCSOpcode(8898)==1)return NECROMANCY;
        if(d.isRangeTypeWeapon())return RANGED;
        if(d.isMagicTypeWeapon())return MAGIC;
        if(d.isMeleeTypeWeapon())return MELEE;
        return -1;
    }
    static boolean sequence(int id){
        if(id<0)return false;
        byte[] b=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);
        if(b==null||b.length==0)return false;
        AnimationDefinitions.decodeStrict947(id,b,null);return true;
    }
    static Map<Integer,Integer> struct(byte[] raw){
        if(raw==null)throw new IllegalArgumentException("Missing weapon combat profile.");
        InputStream in=new InputStream(raw,true);Map<Integer,Integer> values=new HashMap<>();
        for(int op;(op=in.readUnsignedByte())!=0;){
            if(op!=249)throw new IllegalArgumentException("Unknown weapon profile field.");
            int count=in.readUnsignedByte();
            for(int i=0;i<count;i++){int type=in.readUnsignedByte(),key=in.read24BitInt();
                if(type==0)values.put(key,in.readInt());else if(type==1)in.readString();else throw new IllegalArgumentException("Invalid weapon field.");}
        }
        if(in.getRemaining()!=0)throw new IllegalArgumentException("Trailing weapon profile fields.");return values;
    }
    static Native950MeleeCombat.Loadout loadout(Player p) {
        Profile profile=profile(p.getEquipment().getWeaponId());
        // r6 combatmath: the loadout's defence figure is the worn RS3 armour (param 2870 / 10, Hit chance
        // "armour rating"); the 2009scape crush-defence lookup is no longer read in combat (D12).
        double[] armour=Native950CombatUnits.wornArmour(p);
        int defence=(int)Math.floor(armour[0]+armour[1]+armour[2]+armour[3]);
        for(Item item:p.getEquipment().getItems().getItems())if(item!=null){
            Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(item.getId());
            if(type==null)throw new IllegalArgumentException("An equipped item has invalid current-cache metadata.");
            for(Map.Entry<Integer,Integer> requirement:type.requirements.entrySet())
                if(p.getSkills().getLevelForXp(requirement.getKey())<requirement.getValue())
                    throw new IllegalArgumentException("You need "+Skills.SKILL_NAME[requirement.getKey()]+" "+requirement.getValue()+" to use "+type.name+".");
        }
        // Cache tiers map to conservative classic bonuses; this is a baseline formula, not EOC balance.
        int damageTier=profile.tier;
        if(profile.style==RANGED&&profile.ammoFamily!=3){
            Item ammo=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
            ItemDefinitions d=ammo==null?null:Native950CacheItems.definition(ammo.getId());
            if(matchesAmmo(d,profile.ammoFamily))damageTier=ammunitionDamageTier(profile.tier,d);
        }
        return new Native950MeleeCombat.Loadout(4+profile.tier,4+damageTier,defence,profile.speed,profile.animation,profile.block,profile);
    }
    public static final class Profile {
        public final int style,skill,tier,speed,range,animation,block,ammoFamily;
        /** Elements the weapon supplies without runes (item params 972-975), as a bit set. */
        public final int elementSupply;
        /** Stored weapon accuracy: param 3 for magic weapons, 0 for every other class. */
        public final int accuracy;
        public final boolean twoHanded;
        public final boolean airStaff;
        Profile(int style,int skill,int tier,int speed,int range,int animation,int block,int ammoFamily,boolean airStaff){
            this(style,skill,tier,speed,range,animation,block,ammoFamily,airStaff?1:0,0,false);
        }
        Profile(int style,int skill,int tier,int speed,int range,int animation,int block,int ammoFamily,int elementSupply,int accuracy,boolean twoHanded){
            this.style=style;this.skill=skill;this.tier=tier;this.speed=speed;this.range=range;
            this.animation=animation;this.block=block;this.ammoFamily=ammoFamily;
            this.elementSupply=elementSupply;this.accuracy=accuracy;this.twoHanded=twoHanded;
            this.airStaff=Native950Magic.supplies(elementSupply,Native950Magic.AIR);
        }
        String costRefusal(Player p){
            if(ammoFamily==3){
                Item held=p.getEquipment().getItem(Equipment.SLOT_WEAPON);
                if(held==null||held.getAmount()<1)return "Equip more thrown weapons before attacking.";
                ItemDefinitions d=Native950CacheItems.definition(held.getId());
                if(!ordinaryThrown(d,d.getCSOpcode(686,-1))||held.getAttributes()!=null||held.getCharges()!=0||held.getInventionData()!=null)
                    return "That thrown weapon needs a depletion policy that is not available yet.";
                return null;
            }
            if(style==MAGIC){
                Native950Magic.Spell spell=Native950Magic.selected(p);
                if(spell==null)return "No standard-spellbook spell is selected for that weapon.";
                String refusal=Native950Magic.costRefusal(p,spell);
                if(refusal!=null)return refusal;
            }
            if(style==RANGED){
                Item ammo=p.getEquipment().getItem(Equipment.SLOT_ARROWS);
                if(ammo==null||ammo.getAmount()<1)return "Equip ammunition before attacking.";
                ItemDefinitions d=Native950CacheItems.definition(ammo.getId());
                if(!matchesAmmo(d,ammoFamily))return ammoFamily==1?"This bow needs arrows.":"This crossbow needs bolts.";
                if(p.getEquipment().getWeaponId()==8880&&ammo.getId()!=8882)return "The Dorgeshuun crossbow needs bone bolts.";
            }
            return null;
        }
        boolean consume(Player p){
            if(costRefusal(p)!=null)return false;
            if(style==MAGIC){
                Native950Magic.Spell spell=Native950Magic.selected(p);
                Item[] runes=Native950Magic.cost(p,spell);
                if(runes==null)return false;
                boolean paid=runes.length==0||Native950Skilling.exchange(p,runes,new Item[0]);
                if(paid){String name=spell==null?null:spell.name;Native950LeaguesGlobal.wave(p,name);Native950LeaguesGlobal.surgeSpell(p,name);Native950LeaguesGlobal.crumbleUndead(p,name);}
                return paid;
            }
            if(style==RANGED){
                int slot=ammoFamily==3?Equipment.SLOT_WEAPON:Equipment.SLOT_ARROWS;
                Item ammo=p.getEquipment().getItem(slot);
                Native950Containers c=Native950Skilling.containers(p);
                if(c==null||ammo==null)return false;
                return c.consumeEquipment(slot,ammo.getId(),1);
            }
            return true;
        }
        int maxHit(Player p,int computed){
            if(style!=MAGIC)return computed;
            Native950Magic.Spell spell=Native950Magic.selected(p);
            if(spell==null||!Native950Magic.autocastable(spell))return 0; // SKILLS11 magic: Ancient + special spells
            // r6 combatmath: engine HP of the highest Magic basic attack this weapon can cast - 110% of
            // the Magic ability damage, whose spell tier the weapon tier caps (Magic (ability), Ability
            // damage). The Legacy window it used to report is gone from every live path.
            int magic=p.getSkills().getLevel(Skills.MAGIC);
            double ad=Native950OffensiveAbilities.baseDamage(magic,tier,0,twoHanded,0,Native950Magic.damageScale(spell,magic,tier));
            return (int)Math.floor(ad*Native950BasicAttack.RANGED_MAGIC_MAX/100.0D/Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
        }
        Hit.HitLook look(){return style==RANGED?Hit.HitLook.RANGE_DAMAGE:style==MAGIC||style==NECROMANCY?Hit.HitLook.MAGIC_DAMAGE:Hit.HitLook.MELEE_DAMAGE;}
    }
    static boolean ordinaryThrown(ItemDefinitions d,int struct){
        return d!=null&&d.equipSlot==Equipment.SLOT_WEAPON&&d.isStackable()
                &&d.certTemplateId<0&&d.lendTemplateId<0&&d.bindTemplateId<0&&d.shardTemplateId<0
                &&d.getCSOpcode(2940)>0&&d.getCSOpcode(31)==0
                &&(struct==14943||struct==14944||struct==14945||struct==14946);
    }
    static boolean matchesAmmo(ItemDefinitions d,int family){
        if(d==null||d.equipSlot!=Equipment.SLOT_ARROWS||d.certTemplateId>=0||d.getCSOpcode(2940)<=0)return false;
        String n=d.name.toLowerCase(Locale.ROOT);
        return family==1?n.contains("arrow")&&!n.contains("arrowhead"):family==2&&n.contains("bolt")&&!n.contains("bolt tip");
    }
    static int ammunitionDamageTier(int weaponTier,ItemDefinitions ammo){
        if(ammo==null)return 1;
        Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(ammo.getId());
        int tier=ammo.getCSOpcode(23,type==null?1:type.requirements.getOrDefault(Skills.RANGE,1));
        return Math.max(1,Math.min(weaponTier,Math.min(120,tier)));
    }
}
