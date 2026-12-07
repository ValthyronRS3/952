package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Entity;
import com.rs.game.Graphics;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Immutable launch presentation. Damage scheduling never depends on whether a viewer saw a packet. */
final class Native950CombatProjectiles {
    private Native950CombatProjectiles() { }
    static final class Flight {
        final int ticks,graphic,impact,animation,cast;
        final boolean magic;
        Flight(int ticks,int graphic,int impact,int animation,int cast,boolean magic){this.ticks=ticks;this.graphic=graphic;this.impact=impact;this.animation=animation;this.cast=cast;this.magic=magic;}
        void launch(Player p,NPC npc){
            if(animation>=0)p.setNextAnimation(new com.rs.game.Animation(animation));
            if(magic&&cast>0)Native950CombatGraphics.queue(p,cast,0,0);
            if(graphic>0)Native950Projectiles.launch(p,npc,graphic);
        }
        void land(NPC npc){if(impact>0){if(magic)Native950CombatGraphics.queue(npc,impact,0,Native950Projectiles.IMPACT_HEIGHT);else npc.setNextGraphics(new Graphics(impact,0,Native950Projectiles.IMPACT_HEIGHT));}}
    }
    /** 20ms client cycles -> 600ms world ticks, rounded up. Matches the emitted native shot. */
    static int ticks(Entity from,Entity to){
        WorldTile origin=new WorldTile(from);
        if(from instanceof NPC){int size=Math.max(1,from.getSize());origin=new WorldTile(((NPC)from).getCoordFaceX(size),((NPC)from).getCoordFaceY(size),from.getPlane());}
        Native950Projectiles.Shot shot=Native950Projectiles.shot(origin,to,origin,1);
        return shot==null?1:Math.max(1,(shot.endTime+29)/30);
    }
    static Flight prepare(Player p,NPC npc,Native950MeleeCombat.Loadout gear){
        if(gear.style()==Native950CombatStyles.MELEE)return null;
        int graphic=-1,impact=-1,animation=-1,cast=-1;boolean magic=false;
        if(Cache.STORE!=null)try {
            if(gear.style()==Native950CombatStyles.RANGED){
                ItemDefinitions weapon=Native950CacheItems.definition(gear.ranged==null?p.getEquipment().getWeaponId():gear.ranged.main.itemId);
                int ammo=gear.ranged!=null&&gear.ranged.ammunition!=null?gear.ranged.ammunition.itemId:p.getEquipment().getAmmoId();
                ItemDefinitions round=ammo<0?null:Native950CacheItems.definition(ammo);
                graphic=weapon==null?-1:weapon.getCSOpcode(2940,-1);
                if(graphic<=0&&round!=null)graphic=round.getCSOpcode(2940,-1);
            } else {
                int sequence=gear.attackAnimation;
                if(gear.style()==Native950CombatStyles.MAGIC){
                    Native950Magic.Spell spell=Native950Magic.selected(p);
                    if(spell!=null){sequence=p.getEquipment().hasTwoHandedWeapon()&&spell.altAnimation>=0?spell.altAnimation:spell.animation;animation=sequence;
                        Native950AbilityPresentation.Visual visual=Native950MagicBasicPresentation.resolve(spell,sequence);
                        graphic=visual.projectile;impact=visual.impact;cast=visual.cast;magic=true;}
                }
                if(!magic&&sequence>=0){
                    AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(sequence);
                    if(d.decodeFailure==null&&d.clientScriptData!=null){
                        Object projectile=d.clientScriptData.get(2940),burst=d.clientScriptData.get(2933);
                        if(projectile instanceof Integer)graphic=(Integer)projectile;
                        if(burst instanceof Integer)impact=(Integer)burst;
                    }
                }
            }
        } catch(RuntimeException unavailable){graphic=-1;impact=-1;animation=-1;cast=-1;magic=false;}
        return new Flight(ticks(p,npc),verified(graphic),verified(impact),animation,verified(cast),magic);
    }
    private static int verified(int id){
        if(Cache.STORE==null||id<=0||id>=65535)return -1;
        byte[] raw=Cache.STORE.getIndexes()[21].getFile(id>>>8,id&255);
        return raw!=null&&raw.length>1?id:-1;
    }
}
