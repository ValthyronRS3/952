package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Current-cache dependency census plus real encrypted action-bar activation of the shared AV path. */
public final class Native950AbilityPresentationAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AbilityPresentationAcceptance: "+checks+" cache, audio, encrypted cast and effect checks");System.exit(0);
    }
    private static void run(){
        Native950AbilityPresentation.verify();Native950CombatGraphics.verify();Set<Integer> sequences=new HashSet<>();int rows=0,visuals=0;
        for(Ability a:Native950AbilityBook.all())if(a.book==1||a.book==3||a.book==5||a.book==6||a.book==4&&a.row==10){
            rows++;if(a.animationEnum<=0)continue;RS3ClientScriptMap map=RS3ClientScriptMap.getMap(a.animationEnum);
            Set<Integer> ids=new HashSet<>();ids.add(map.getDefaultIntValue());if(map.getValues()!=null)for(Object value:map.getValues().values())if(value instanceof Integer)ids.add((Integer)value);
            for(int id:ids)if(id>0){
                Native950AbilityPresentation.Visual v=Native950AbilityPresentation.resolve(a,id);
                check(v.sequence==id,"preserve weapon-specific sequence for "+a.name);if(v.cast>0||v.impact>0||v.projectile>0)visuals++;
                if(sequences.add(id)){
                    AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);check(d.decodeFailure==null,"strict SEQ decode "+id);
                    if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139){byte[] raw=Cache.STORE.getIndexes()[48].getFile(frame>>>16,frame&65535);check(raw!=null&&raw.length>=3,"frame dependency "+id+":"+frame);}
                    else if(d.modernInt25>=0)check(Cache.STORE.getIndexes()[56].getFile(d.modernInt25,0)!=null,"Animaya clip dependency "+id);
                    if(d.handledSounds!=null)for(int[] sounds:d.handledSounds)if(sounds!=null)for(int i=0;i<sounds.length;i++){
                        int sound=i==0?sounds[i]>>>8:sounds[i];if(sound>0)check(Cache.STORE.getIndexes()[14].getFile(sound,0)!=null,"embedded sound "+sound);
                    }
                }
            }
        }
        check(rows>=70&&visuals>100,"offensive and Defence catalog with authored effect variants");
        check(GeneralRequirementMap.getMap(14715).getIntValue(2914)==18080,"Bash authored direct sequence");
        check(Native950AbilityPresentation.resolve(Native950AbilityBook.byName("Revenge"),18098).cast==3616,"Revenge typed cast graphic");
        check(Native950AbilityPresentation.resolve(Native950AbilityBook.byName("Barricade"),18091).cast==3632,"Barricade typed cast graphic");
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}});
            NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
            try{
                graphicAdmission(p,n);
                conjureGraphics();
                for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.RANGE,Skills.MAGIC,Skills.HITPOINTS,Skills.DEFENCE,Skills.AGILITY})f.level(skill,99);
                combat.attach(p);combat.register(n);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
                for(int rune:new int[]{556,558,554,565})f.give(rune,10000);
                for(String name:new String[]{"Rend","Overpower","Impact","Dragon Breath","Corruption Shot","Sacrifice"}){
                    Ability a=Native950AbilityBook.byName(name);combat.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);
                    n.setHitpoints(50000);n.resetMasks();p.setHitpoints(990);
                    p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(a.book==1?1307:a.book==5?841:58486));
                    p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,1000));
                    Native950Magic.setAutocast(p,-1);Native950Abilities.setAdrenaline(p,1000);Native950AbilityUnlocks.grant(p,"corruption_shot");Native950AbilityUnlocks.grant(p,"sacrifice");
                    String refusal=combat.attack(p,n);check(refusal==null,"attack target for "+name+": "+refusal);
                    Native950ActionBar.command(p,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();
                    if(a.book==4)check(Native950Abilities.remaining(p,a)>0,"encrypted utility activation "+name);
                    else check(Native950OffensiveAbilities.pending(p),"encrypted bar click queues "+name);
                    for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++){p.resetMasks();n.resetMasks();Native950Abilities.tick(p);combat.beforeMovement();combat.afterMovement();}
                    check(!Native950OffensiveAbilities.pending(p)&&p.getNextAnimation()!=null,"accepted cast emits animation "+name);
                    int sequence=p.getNextAnimation().getIds()[0];Native950AbilityPresentation.Visual v=Native950AbilityPresentation.resolve(a,sequence);
                    if(v.cast>0)check(has(p,v.cast),"caster has authored cast graphic "+name+"="+v.cast);
                    if(v.impact>0)check(has(n,v.impact),"target has authored impact graphic "+name+"="+v.impact);
                    f.drain();
                    if(v.projectile>0)check(f.output.contains(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MAP_PROJANIM),"native projectile packet for "+name);
                }
                for(String name:new String[]{"Surge","Escape"}){
                    combat.stop(p);Native950Abilities.reset(p);p.setNextForceMovement(null);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);
                    Ability a=Native950AbilityBook.byName(name);Native950ActionBar.command(p,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();
                    check(p.getNextNative950ForceMovement()!=null,"accepted mobility cast "+name);
                    check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==Native950AbilityPresentation.movementAnimation(a),"movement body sequence "+name);
                    check(has(p,name.equals("Surge")?3537:3526),"movement typed cast graphic "+name);
                }
                for(String name:new String[]{"Bash","Revenge","Barricade","Rejuvenate","Anticipation"}){
                    combat.stop(p);Native950Abilities.reset(p);p.setNextForceMovement(null);
                    p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);
                    n.setHitpoints(50000);n.resetMasks();p.setHitpoints(500);
                    p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,name.equals("Anticipation")?null:new Item(1277));
                    p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,name.equals("Anticipation")?null:new Item(1189));
                    Native950Abilities.setAdrenaline(p,1000);
                    check(combat.attack(p,n)==null,"engage for defensive presentation "+name);
                    Ability a=Native950AbilityBook.byName(name);
                    Native950ActionBar.command(p,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();
                    check(Native950Abilities.remaining(p,a)>0,"encrypted defensive activation "+name);
                    check(p.getNextAnimation()!=null,"Defence emits authored sequence "+name);
                    int sequence=p.getNextAnimation().getIds()[0];
                    if(name.equals("Bash"))check(sequence==18080,"Bash uses cache direct sequence including frame sound");
                    if(name.equals("Anticipation"))check(sequence==18094,"unarmed family14932 selects Anticipation sequence18094");
                    Native950AbilityPresentation.Visual v=Native950AbilityPresentation.resolve(a,sequence);
                    if(v.cast>0)check(has(p,v.cast),"Defence emits typed cast graphic "+name+"="+v.cast);
                    if(!a.targetless&&v.impact>0)check(has(n,v.impact),"Defence emits typed target impact "+name+"="+v.impact);
                    if(name.equals("Revenge")||name.equals("Barricade")||name.equals("Rejuvenate"))check(v.cast>0,"Defence effect is evidenced "+name);
                    if(name.equals("Anticipation")){
                        // Struct14710 -> family14932 -> SEQ18094 authors its sound in the
                        // sequence. It does not author a separate cast, impact or projectile.
                        check(v.cast==-1&&v.impact==-1&&v.projectile==-1,"Anticipation has no invented spot effect");
                        AnimationDefinitions animation=AnimationDefinitions.getAnimationDefinitions(sequence);
                        check(animation.handledSounds!=null&&animation.handledSounds[1]!=null
                                &&animation.handledSounds[1][0]>>>8==57124,"Anticipation embeds authored sound57124");
                        check(Cache.STORE.getIndexes()[14].getFile(57124,0)!=null,"Anticipation embedded audio exists");
                    }
                }
                combat.stop(p);Native950Abilities.reset(p);p.resetMasks();
                Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Item whip=Native950InventionPerksAcceptance.augmented(4151,0);
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,whip);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
                check(whip.getId()==36621&&Native950ChargePack.powered(p,whip),"real augmented whip has valid item state and charge");
                check(Native950CacheItems.definition(whip.getId()).getCSOpcode(686,-1)==14935,"augmented whip retains exact authored weapon profile");
                RS3ClientScriptMap anticipation=RS3ClientScriptMap.getMap(6698);
                check(anticipation.getValue(14935)==null&&anticipation.getDefaultIntValue()==18069,"whip deliberately uses enum6698's authored default sequence");
                Native950ActionBar.command(p,new String[]{"1","Anticipation"});f.nativeButton(1430,66,-1,-1);f.drain();
                check(Native950Abilities.remaining(p,Native950AbilityBook.byName("Anticipation"))>0,"encrypted Anticipation accepts a powered augmented whip");
                check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==18069,"accepted augmented-whip Anticipation emits the authored enum default18069");
                Native950PlayerMasks.Builder animationMask=Native950EntityMasks.playerMasks(p);
                check(animationMask!=null&&(animationMask.build().maskBits()&(1<<3))!=0&&Native950PlayerMasks.encode(animationMask.build()).length>6,"authored default sequence survives player serialization");
            }finally{combat.detach(p);World.removeNative950Npc(n);}
        }
    }
    private static void conjureGraphics(){
        int[] ids={30265,30266,30267,31142},spawn={7815,7819,-1,-1},exit={7811,-1,5187,-1};
        Native950ConjurePresentation.verify();
        for(int kind=0;kind<ids.length;kind++){
            NPC spirit=NPC.createNative950(ids[kind],new WorldTile(3257,3235,0),1);World.addNative950Npc(spirit);
            try{
                spirit.resetMasks();Native950ConjurePresentation.spawn(spirit,kind);
                check(spirit.getNextAnimation()!=null,"named conjure spawn sequence "+ids[kind]);
                if(spawn[kind]>0)check(has(spirit,spawn[kind]),"conjure spawn survives NPC wire mask "+ids[kind]);
                spirit.resetMasks();Native950ConjurePresentation.command(spirit,kind);
                if(kind==1)check(has(spirit,7818),"Putrid Zombie command survives NPC wire mask");
                spirit.resetMasks();check(Native950ConjurePresentation.exit(spirit,kind)>0,"conjure exit duration "+ids[kind]);
                if(exit[kind]>0)check(has(spirit,exit[kind]),"conjure exit survives NPC wire mask "+ids[kind]);
                Graphics old=spirit.getNextGraphics1();spirit.resetMasks();
                if(old!=null)check(!Native950CombatGraphics.allows(spirit,old),"conjure exit mask admission expires");
            }finally{World.removeNative950Npc(spirit);}
        }
    }
    private static boolean has(com.rs.game.Entity actor,int id){
        for(Graphics g:new Graphics[]{actor.getNextGraphics1(),actor.getNextGraphics2(),actor.getNextGraphics3(),actor.getNextGraphics4()})if(g!=null&&g.getId()==id){
            check(Native950CombatGraphics.allows(actor,g),"authored effect retains exact entity admission "+id);
            if(actor instanceof Player){
                Native950PlayerMasks.Builder b=Native950PlayerMasks.builder();
                check(Native950PlayerEffects.append((Player)actor,b).graphicsCount()>0,"cast graphic survives player serializer "+id);
                check((b.build().maskBits()&Native950PlayerMasks.SPOTANIM_LIST)!=0&&Native950PlayerMasks.encode(b.build()).length>6,"player wire mask contains cast graphic "+id);
            }else{
                Native950NpcMasks.Update u=Native950EntityMasks.npcMasks((NPC)actor,false);
                check(u!=null&&(u.mask()&Native950NpcMasks.MASK_SPOTANIMS)!=0&&Native950NpcMasks.maskBlock(u).length>8,"impact graphic survives NPC wire serializer "+id);
            }
            return true;
        }
        return false;
    }
    /** Smoke Cloud is a950-only graphic. Its literal masks exercise both serializer gates;
     * equal-value clones and stale/moved instances must not inherit native admission. */
    private static void graphicAdmission(Player p,NPC n){
        final int id=7478;p.resetMasks();n.resetMasks();
        check(!Native950PlayerEffects.isVerifiedGraphic(id),"Smoke Cloud is absent from the910 identity allow-list");
        Graphics legacy=new Graphics(id,17,96);p.setNextGraphics(legacy);
        check(!Native950CombatGraphics.queue(p,id,17,96)&&!Native950CombatGraphics.allows(p,legacy),"value dedup never promotes an unmarked legacy object");
        check(Native950PlayerEffects.append(p,Native950PlayerMasks.builder()).refusedCount()==1,"legacy Smoke Cloud remains fenced");
        p.resetMasks();check(Native950CombatGraphics.queue(p,id,17,96),"native player graphic admitted");
        Graphics first=p.getNextGraphics1();
        check(!Native950CombatGraphics.queue(p,id,17,96)&&Native950CombatGraphics.allows(p,first),"repeated equal native queue preserves original admission only");
        Native950PlayerMasks.Builder b=Native950PlayerMasks.builder();
        check(Native950PlayerEffects.append(p,b).graphicsCount()==1,"one admitted player graphic");
        check(Arrays.equals(hex("10 80 04 04 00 01 80 b6 1d 11 00 60 00 00 ff fb 1f"),Native950PlayerMasks.encode(b.build())),"Smoke Cloud exact player wire fields");
        n.setNextGraphics(first);
        check(!Native950CombatGraphics.allows(n,first),"same instance on wrong entity has no admission");
        n.resetMasks();check(Native950CombatGraphics.queue(n,id,17,96),"equal native graphic independently admits the NPC owner");
        Graphics second=n.getNextGraphics1();check(first!=second&&first.equals(second),"test exercises Graphics value equality");
        Native950NpcMasks.Update update=Native950EntityMasks.npcMasks(n,false);
        check(update!=null&&Arrays.equals(hex("00 00 10 20 80 01 00 81 00 1d b6 60 00 11 00 80 fb 1f ff"),Native950NpcMasks.maskBlock(update)),"Smoke Cloud exact NPC wire fields");
        p.resetMasks();p.setNextGraphics(first);
        check(!Native950CombatGraphics.allows(p,first),"mask reset expires even the same object if requeued");
        p.resetMasks();p.setNextGraphics(new Graphics(id,17,96));
        check(!Native950CombatGraphics.allows(p,first)&&!Native950CombatGraphics.allows(p,p.getNextGraphics1()),"reset expires admission and a clone cannot reuse it");
        check(Native950CombatGraphics.allows(n,second),"another owner's equal native effect remains admitted");
        Native950PlayerMasks.Builder array=Native950PlayerMasks.builder();
        check(Native950PlayerEffects.append(new Graphics[]{second,null,null,null},null,array,x->null).refusedCount()==1,"ownerless adapter cannot borrow a native mark");
        check(!Native950CombatGraphics.queue(p,65534,0,0)&&!Native950CombatGraphics.queue(p,id,32768,0),"unpinned definitions and invalid wire delays refused");
        p.resetMasks();n.resetMasks();check(!Native950CombatGraphics.allows(n,second),"NPC reset expires its exact instance");
        Native950AbilityPresentation.Visual cloud=Native950SpellPresentation.resolve(Native950Magic.spell(Native950Hexes.SMOKE_CLOUD),23982);
        check(cloud.cast<=0&&cloud.impact==7478&&cloud.projectile<=0,"Smoke Cloud uses only its authored impact graphic");
    }
    private static byte[] hex(String value){String[] parts=value.split(" ");byte[] bytes=new byte[parts.length];for(int i=0;i<bytes.length;i++)bytes[i]=(byte)Integer.parseInt(parts[i],16);return bytes;}
}
