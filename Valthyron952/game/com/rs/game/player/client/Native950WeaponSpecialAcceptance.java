package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual950 definitions, encrypted native input and disposable combat actors. Hit timing
 * assertions protect the provisional schedule; they do not claim observed retail timing. */
public final class Native950WeaponSpecialAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}public double round(){return 1;}};
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native weapon specials: "+checks+" checks; cache variant admission, universal Powers/bar/meter inputs, current damage/cost, independent hits, area footprints/cap, queue equipment recheck, Vigour, selected-weapon cooldown and Rampage; eight typed950 cast/impact roles with sequence masks and embedded audio dependencies. Claw relative timing remains inferred; headless checks do not assert audible/visual playback.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try {
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.NECROMANCY})f.level(skill,99);
            c.attach(p);c.register(n);Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);Native950PowersUi.bootstrap(p);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.command(p,new String[]{"1","Weapon Special Attack"});
            check(Native950ActionBar.ability(p,0)==Native950WeaponSpecials.ABILITY,"Generic native special is an assignable Constitution row");
            int[][] pairs={{14484,25555},{14486,25557},{23695,25952},{39149,39150},{1215,-1},{13465,-1},{39147,39148}};
            for(int i=0;i<pairs.length;i++) {
                prepare(p,n,c,pairs[i][0],pairs[i][1]);Ability a=i<4?Native950MeleeWeaponSpecials.SLICE_AND_DICE:Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE;
                check(Native950WeaponSpecials.selected(p)==a&&Native950AbilityExpansion.refusal(p,a)==null,"Cache variant admission "+pairs[i][0]);
                Native950AbilityLoadout load=c.abilityLoadout(p,n);check(load!=null,"Variant has a real combat loadout");
                int source=i%3;if(source==0)f.nativeButton(1430,66,-1,-1);else if(source==1)f.nativeButton(1882,1,16,-1);else f.nativeButton(1430,57,-1,-1);f.drain();
                check(Native950OffensiveAbilities.pendingAbility(p)==a,"Native source "+source+" resolves held special");
                for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
                check(!Native950OffensiveAbilities.pending(p),"Special executed through shared queue");
                check(Native950Abilities.adrenaline(p)==1000-a.cost,"Exact authored special cost");
                check(!Native950OffensiveAbilities.channelling(p)&&!Native950AbilityExpansion.channelling(p),"Special does not own a channel");
                int total=expected(load,a,0)+expected(load,a,1);
                check(n.getNextHits().size()==2,"Special has two distinct first-impact hits");
                check(50000-n.getHitpoints()==total,"Current Wiki first damage window "+a.name);
                presentation(p,n,a);
                c.stop(p);
                if(a==Native950MeleeWeaponSpecials.SLICE_AND_DICE){step(f,c,n);total+=expected(load,a,2)+expected(load,a,3);check(n.getNextHits().size()==2&&50000-n.getHitpoints()==total,"Claw final pair lands next tick and each uses45-55percent");}
            }
            oneHitSpecials(f,c,n);
            whipAndPowerstab(f,c,n);
            rampage(f,c,n);
            prepare(p,n,c,14484,25707);f.nativeButton(1430,66,-1,-1);check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==1000,"Offhand dagger cannot substitute for the claw");
            for(int invalid:new int[]{1216,1231,13976,14890}){p.getEquipment().getItems().set(3,new Item(invalid));check(Native950WeaponSpecials.selected(p)==null,"Unusable/non-special cache record refused "+invalid);}
            check(Native950MeleeWeapons.resolve(1216)==null&&Native950MeleeWeapons.resolve(14890)==null,"Borrowed admission does not admit notes or ornamental weapons");
            preciseOwnership(f,c,n);
            classicMeter(f,c,n);
            prepare(p,n,c,14484,25555);f.nativeButton(1430,66,-1,-1);check(Native950OffensiveAbilities.pending(p),"Claw queued before equipment mutation");p.getEquipment().getItems().set(5,new Item(25707));
            // stop() preserves the previous swing deadline. Equipment is rechecked when the
            // queued cast becomes consumable; six ticks stays below its eight-tick expiry.
            for(int t=0;t<6&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)>=1000,"Changing required offhand cancels queued special without spending");
            for(int mode=0;mode<2;mode++){
                prepare(p,n,c,1215,-1);if(mode==0)p.getEquipment().getItems().set(12,new Item(19669));else {p.getEquipment().getItems().set(12,null);Native950AbilityUnlocks.grant(p,"ring_of_vigour");}
                Native950Abilities.setAdrenaline(p,224);f.nativeButton(1430,66,-1,-1);check(!Native950OffensiveAbilities.pending(p),"Vigour still requires22.5percent");Native950Abilities.setAdrenaline(p,225);f.nativeButton(1430,66,-1,-1);check(Native950OffensiveAbilities.pending(p),"Vigour discount changes activation requirement");for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);check(Native950Abilities.adrenaline(p)==0,"Vigour spends exactly22.5percent, mode "+mode);
            }
            prepare(p,n,c,55540,55542);Ability grasp=Native950NecromancyWeaponSpecials.DEATH_GRASP;f.nativeButton(1430,66,-1,-1);check(Native950OffensiveAbilities.pendingAbility(p)==grasp,"Same generic slot selects Necromancy after weapon swap");for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(Native950Abilities.remaining(p,Native950WeaponSpecials.ABILITY)==grasp.cooldown,"Generic slot displays selected special cooldown");
            int remaining=Native950OffensiveAbilities.remaining(p,grasp);p.getEquipment().getItems().set(3,new Item(55480));check(Native950Abilities.remaining(p,Native950WeaponSpecials.ABILITY)==0,"Different unused special has independent cooldown");p.getEquipment().getItems().set(3,new Item(55540));check(Native950Abilities.remaining(p,Native950WeaponSpecials.ABILITY)==remaining,"Swapping back restores original cooldown");
        }finally{c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void oneHitSpecials(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;
        for(int id:new int[]{1305,13475,39151,11698,13452,23681,32018,36645,1434,13479,39153,11694,13450,23679,32014,36641}){
            prepare(p,n,c,id,-1);Ability a=id==1305||id==13475||id==39151?Native950MeleeWeaponSpecials.DRACONIC_CLEAVE:id==1434||id==13479||id==39153?Native950MeleeWeaponSpecials.DRACONIC_BLOW:id==11694||id==13450||id==23679||id==32014||id==36641?Native950MeleeWeaponSpecials.ARMADYLS_JUDGEMENT:Native950MeleeWeaponSpecials.HEALING_BLADE;
            check(Native950WeaponSpecials.selected(p)==a&&Native950AbilityExpansion.refusal(p,a)==null,"One-hit special resolves cache variant "+id);
            Native950AbilityLoadout load=c.abilityLoadout(p,n);check(load!=null,"One-hit special has a real loadout "+id);int damage=expected(load,a,0);
            p.setHitpoints(100);p.getPrayer().setPrayerpoints(0);f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==a,"Universal native control selects one-hit special "+id);
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==1000-a.cost,"One-hit special spends exact current adrenaline "+id);
            check(n.getNextHits().size()==1&&50000-n.getHitpoints()==damage,"One-hit special uses current damage window without a dagger followup "+id);
            presentation(p,n,a);
            if(a==Native950MeleeWeaponSpecials.HEALING_BLADE)check(p.getHitpoints()==Math.min(990,100+damage/2)&&p.getPrayer().getPrayerpoints()==damage/4,"Healing Blade restores half LP and2.5percent Prayer "+id);
            else check(p.getHitpoints()==100&&p.getPrayer().getPrayerpoints()==0,"This special has no restoration effect: "+a.name);
            c.stop(p);int hp=n.getHitpoints();step(f,c,n);check(n.getHitpoints()==hp,"One-hit special leaves no pending weapon hits "+id);
        }
        for(int id:new int[]{31757,31761,32019,36864,36865,36646,13982,13984,58686,13985,13987,31755,31759,32015,36642,36860,36861,58684}){p.getEquipment().getItems().set(3,new Item(id));check(Native950WeaponSpecials.selected(p)==null,"Passive/uncharged/corrupt/cosmetic weapon cannot inherit an unavailable special "+id);}
        // The northwest diagonal crosses collision at this fixture's bank corner. Reuse the
        // proven adjacent attack tile; creature overlap does not alter this single-target spec.
        NPC weak=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(weak);World.updateEntityRegion(weak);c.register(weak);
        try{
            prepare(p,weak,c,11698,-1);weak.setHitpoints(5);p.setHitpoints(100);p.getPrayer().setPrayerpoints(0);
            check(c.offensiveTarget(p)==weak,"Healing Blade overkill actor is reachable before input");
            int damage=expected(c.abilityLoadout(p,weak),Native950MeleeWeaponSpecials.HEALING_BLADE,0);
            f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==Native950MeleeWeaponSpecials.HEALING_BLADE,"Healing Blade overkill queued");
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,weak);
            check(weak.isDead()&&p.getHitpoints()==Math.min(990,100+damage/2)&&p.getPrayer().getPrayerpoints()==damage/4,"Healing Blade restoration uses raw damage rather than the victim's remaining five engine HP");
        }finally{c.stop(p);Native950Abilities.reset(p);World.removeNative950Npc(weak);}
    }
    private static void whipAndPowerstab(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;
        for(int id:new int[]{4151,13444,15441,15442,15443,15444,23691,36621,7158,13430,23696}){
            prepare(p,n,c,id,-1);Ability a=id==7158||id==13430||id==23696?Native950MeleeWeaponSpecials.POWERSTAB:Native950MeleeWeaponSpecials.ENERGY_DRAIN;
            check(Native950WeaponSpecials.selected(p)==a&&Native950AbilityExpansion.refusal(p,a)==null,"Cache ownership for current special "+id);
            Native950AbilityLoadout load=c.abilityLoadout(p,n);check(load!=null,"Cache special has a real combat loadout "+id);
            f.nativeButton(1430,57,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==a,"Native meter resolves "+a.name);
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==500,"Current special spends50percent "+id);
            check(n.getNextHits().size()==1&&50000-n.getHitpoints()==expected(load,a,0),"Single primary uses current damage window "+id);
            presentation(p,n,a);c.stop(p);
        }
        for(int id:new int[]{4152,7159,4178,14661,36622,54599,54600,54601,54602,25932}){p.getEquipment().getItems().set(3,new Item(id));check(Native950WeaponSpecials.selected(p)==null,"Noted/uncharged/bundle/cosmetic/wrong-style records cannot grant these specials "+id);}
        // Register full footprints rather than relying on the southwest anchor. The larger
        // victim's nearest edge is exactly two squares away even though its anchor is seven.
        java.util.List<NPC> extras=new java.util.ArrayList<>();
        try{
            NPC large=areaNpc(c,extras,3252,3235,0,6),outside=areaNpc(c,extras,3262,3235,0,1),above=areaNpc(c,extras,3259,3235,1,1),corner=areaNpc(c,extras,3261,3237,0,1);
            prepare(p,n,c,7158,-1);f.nativeButton(1430,57,-1,-1);f.drain();for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(large.getHitpoints()<50000&&large.getNextHits().size()==1,"Powerstab includes a large victim whose footprint intersects its5x5 square exactly once");
            check(corner.getHitpoints()<50000&&outside.getHitpoints()==50000&&above.getHitpoints()==50000,"Powerstab includes diagonal radius2 and excludes radius3 and other planes");
            c.stop(p);for(NPC extra:extras)World.removeNative950Npc(extra);extras.clear();
            for(int i=0;i<28;i++)areaNpc(c,extras,3258,3235,0,1);
            prepare(p,n,c,7158,-1);f.nativeButton(1430,57,-1,-1);f.drain();for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            int hit=0;for(NPC extra:extras)if(extra.getHitpoints()<50000){hit++;check(extra.getNextHits().size()==1,"Powerstab does not duplicate a secondary hit");}
            check(n.getNextHits().size()==1&&hit==24,"Powerstab follows current prose cap25total, preserving the tooltip25additional conflict in evidence");
        }finally{c.stop(p);Native950Abilities.reset(p);for(NPC extra:extras)World.removeNative950Npc(extra);}
    }
    private static NPC areaNpc(Native950MeleeCombat c,java.util.List<NPC> added,int x,int y,int plane,int size){
        NPC n=NPC.createNative950(12353,new WorldTile(x,y,plane),size);World.addNative950Npc(n);World.updateEntityRegion(n);added.add(n);
        c.register(n,new Native950NpcCombatProfile(12353,size,2,50000,8,8,0,5,3,63,-1,-1,-1,2,12),true);return n;
    }
    private static void rampage(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;
        for(int id:new int[]{1377,13472}){
            prepare(p,n,c,id,-1);c.stop(p);
            for(int skill:new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY}){f.level(skill,99);p.getSkills().set(skill,50);}
            f.level(Skills.DEFENCE,99);p.getSkills().set(Skills.DEFENCE,116);f.level(Skills.STRENGTH,99);
            check(c.offensiveTarget(p)==null,"Rampage fixture has no selected combat target");
            check(Native950WeaponSpecials.selected(p)==Native950MeleeWeaponSpecials.RAMPAGE,"Original/borrowed Rampage cache ownership "+id);
            f.nativeButton(1430,57,-1,-1);f.drain();
            check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==0&&Native950MeleeWeaponSpecials.rampageRemaining(p)==100,"Native targetless meter commits Rampage without entering the offensive queue");
            for(int skill:new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY})check(p.getSkills().getLevel(skill)==45,"Rampage drains10percent of current skill "+skill);
            check(p.getSkills().getLevel(Skills.DEFENCE)==105&&p.getSkills().getLevel(Skills.STRENGTH)==116,"Rampage rounds each drain before converting total31 into17Strength");
            check(Native950BuffBar.shown(p,Native950BuffBar.RAMPAGE)==100,"Rampage publishes its verified one-minute native timer");
            check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==1056,"Rampage emits the inherited named body with verified950frames");
            check(p.getNextGraphics1()==null&&p.getNextGraphics2()==null&&p.getNextGraphics3()==null&&p.getNextGraphics4()==null,"Rampage has no fabricated cast effect without a current typed link");
            // Restore visible stats to isolate the timed multiplier and raw accuracy penalty.
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY})f.level(skill,99);
            p.getEquipment().getItems().set(3,new Item(1215));check(Native950MeleeWeaponSpecials.rampageRemaining(p)==100,"Rampage persists after changing weapons");
            Native950AbilityLoadout buffed=c.abilityLoadout(p,n);
            int primary=c.abilityHit(p,n,100,false,com.rs.game.Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);
            int bleed=c.abilityDotHit(p,n,100,false,com.rs.game.Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);
            int passive=c.cracklingHit(p,n,100,com.rs.game.Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);
            check(primary==120&&bleed==100&&passive==100,"Rampage boosts direct melee once and excludes bleeds and Crackling");
            for(int t=0;t<99;t++)step(f,c,n);check(Native950MeleeWeaponSpecials.rampageRemaining(p)==1,"Rampage remains live through tick99");step(f,c,n);
            check(Native950MeleeWeaponSpecials.rampageRemaining(p)==0&&Native950BuffBar.shown(p,Native950BuffBar.RAMPAGE)<0,"Rampage clears server state and native timer at tick100");
            Native950AbilityLoadout plain=c.abilityLoadout(p,n);check(buffed!=null&&plain!=null&&Math.abs(buffed.rawChance-plain.rawChance*.9)<1e-9,"Rampage scales raw hit potential before its100percent cap");
        }
        for(int id:new int[]{13973,13975,25776,25778}){p.getEquipment().getItems().set(3,new Item(id));check(Native950WeaponSpecials.selected(p)==null,"Corrupt/off-hand record cannot grant Rampage "+id);}
        prepare(p,n,c,1377,-1);c.stop(p);check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC),"Classic targetless Rampage fixture");Native950Abilities.setAdrenaline(p,1000);
        try{
            f.nativeButton(1430,57,-1,-1);f.drain();check(Native950Abilities.adrenaline(p)==0&&Native950MeleeWeaponSpecials.rampageRemaining(p)==100&&c.offensiveTarget(p)==null,"Classic energy meter accepts targetless Rampage");
            Native950Abilities.reset(p);check(Native950MeleeWeaponSpecials.rampageRemaining(p)==0&&Native950BuffBar.shown(p,Native950BuffBar.RAMPAGE)<0,"Death/reset clears Rampage before natural expiry");
        }finally{Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950Abilities.reset(p);for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY})f.level(skill,99);}
    }
    private static void presentation(Player p,NPC target,Ability a){
        int sequence=a==Native950MeleeWeaponSpecials.SLICE_AND_DICE?24010:a==Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE?1062:a==Native950MeleeWeaponSpecials.DRACONIC_CLEAVE?12033:a==Native950MeleeWeaponSpecials.HEALING_BLADE?23933:a==Native950MeleeWeaponSpecials.DRACONIC_BLOW?1060:a==Native950MeleeWeaponSpecials.ENERGY_DRAIN?11971:a==Native950MeleeWeaponSpecials.POWERSTAB?2876:11989;
        int graphic=sequence==24010?1950:sequence==1062?252:sequence==12033?2117:sequence==23933?2109:sequence==1060?251:sequence==11971?2108:sequence==2876?479:2113;
        check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==sequence,"Named special emits its verified body sequence: "+a.name);
        if(a==Native950MeleeWeaponSpecials.ENERGY_DRAIN){
            com.rs.game.Graphics impact=null;for(com.rs.game.Graphics g:new com.rs.game.Graphics[]{target.getNextGraphics1(),target.getNextGraphics2(),target.getNextGraphics3(),target.getNextGraphics4()})if(g!=null&&g.getId()==graphic)impact=g;
            check(impact!=null&&Native950CombatGraphics.allows(target,impact)&&impact.getHeight()==100,"Energy Drain emits its typed2933 effect on the victim at the inherited named height");
            check(p.getNextGraphics1()==null&&p.getNextGraphics2()==null&&p.getNextGraphics3()==null&&p.getNextGraphics4()==null,"Energy Drain does not turn its impact into a caster effect");
            com.rs.network.protocol.modern950.Native950NpcMasks.Update mask=Native950EntityMasks.npcMasks(target,false,p);
            check(mask!=null&&(mask.mask()&com.rs.network.protocol.modern950.Native950NpcMasks.MASK_SPOTANIMS)!=0&&com.rs.network.protocol.modern950.Native950NpcMasks.maskBlock(mask).length>6,"Energy Drain impact survives native NPC mask encoding");
        }else{
        com.rs.game.Graphics cast=null;for(com.rs.game.Graphics g:new com.rs.game.Graphics[]{p.getNextGraphics1(),p.getNextGraphics2(),p.getNextGraphics3(),p.getNextGraphics4()})if(g!=null&&g.getId()==graphic)cast=g;
        check(cast!=null&&Native950CombatGraphics.allows(p,cast),"Typed special cast graphic owns exact native mask admission: "+a.name);
        check(cast.getHeight()==(sequence==1062?100:sequence==12033?75:0),"Special cast retains its source-authored height offset: "+a.name);
        com.rs.network.protocol.modern950.Native950PlayerMasks.Builder effects=com.rs.network.protocol.modern950.Native950PlayerMasks.builder();
        check(Native950PlayerEffects.append(p,effects).graphicsCount()==1&&(effects.build().maskBits()&com.rs.network.protocol.modern950.Native950PlayerMasks.SPOTANIM_LIST)!=0,"Exactly one verified cast graphic survives player serialization: "+a.name);
        }
        com.rs.network.protocol.modern950.Native950PlayerMasks.Builder masks=Native950EntityMasks.playerMasks(p);
        check(masks!=null&&(masks.build().maskBits()&(1<<3))!=0&&com.rs.network.protocol.modern950.Native950PlayerMasks.encode(masks.build()).length>6,"Verified special body sequence survives native wire encoding: "+a.name);
        com.rs.cache.loaders.AnimationDefinitions d=com.rs.cache.loaders.AnimationDefinitions.getAnimationDefinitions(sequence);boolean sound=false;
        if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int i=0;i<row.length;i++){int id=i==0?row[i]>>>8:row[i];if(id>0){sound=true;check(Cache.STORE.getIndexes()[14].getFile(id,0)!=null,"Special authored frame audio dependency "+id);}}
        check(sound,"Verified special sequence carries frame-timed audio: "+a.name);
    }
    private static void classicMeter(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;prepare(p,n,c,1215,-1);check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC),"Classic weapon-special fixture mode");Native950Abilities.setAdrenaline(p,1000);
        try{
            f.nativeButton(1430,66,-1,-1);f.drain();check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==1000,"Classic hidden action bar cannot activate a weapon special");
            f.nativeButton(1882,1,16,-1);f.drain();check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==1000,"Classic hidden Powers row cannot activate a weapon special");
            f.nativeButton(1430,57,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==Native950MeleeWeaponSpecials.DRACONIC_PUNCTURE,"Classic visible special-energy meter accepts the held special");
            for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);
            check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==750&&n.getNextHits().size()==2,"Classic consumes the accepted special with25percent cost and both hits");
        }finally{check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL),"Restore Full manual after Classic special meter");Native950Abilities.reset(p);}
    }
    private static int expected(Native950AbilityLoadout load,Ability a,int hit){int[] w=Native950MeleeWeaponSpecials.window(a,hit);return Native950OffensiveAbilities.hit(load.base,Native950MeleeWeaponSpecials.chance(a,load.chance),.5,.5,.1,load.critLevel,w[0],w[1],1,load.prayer,1);}
    private static void preciseOwnership(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
        Player other=Player.createNative950("precise-other-actor",new WorldTile(p),channel);other.setActive(true);
        try {
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE}){other.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));other.getSkills().set(skill,99);}
            other.getEquipment().getItems().set(3,Native950InventionPerksAcceptance.augmented(4151,0,Native950InventionPerksAcceptance.perk(Native950InventionPerks.PRECISE,6)));
            Native950FeatureState.put(other,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            prepare(p,n,c,14484,25555);Native950AbilityLoadout plain=c.abilityLoadout(p,n);check(plain.precise==0,"Claw actor has no Precise");
            f.nativeButton(1430,66,-1,-1);for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++)step(f,c,n);c.stop(p);
            Native950AbilityLoadout precise=c.abilityLoadout(other,n);check(precise!=null&&Math.abs(precise.precise-.09)<1e-12,"Other actor owns powered Precise6");
            int hp=n.getHitpoints();step(f,c,n);check(hp-n.getHitpoints()==expected(plain,Native950MeleeWeaponSpecials.SLICE_AND_DICE,2)+expected(plain,Native950MeleeWeaponSpecials.SLICE_AND_DICE,3),"Other player's loadout cannot raise pending claw minimum");
            // A captured augmented loadout also survives later equipment and actor changes.
            Native950OffensiveAbilities.Strike captured=new Native950OffensiveAbilities.Strike(Native950MeleeWeaponSpecials.SLICE_AND_DICE,0,-1,null,precise.base,precise.chance,precise.prayer,.1,precise.critLevel,precise);
            other.getEquipment().getItems().set(3,null);check(Native950InventionCombatPerks.precise(other)==0,"Unequipped actor no longer has a live perk");c.abilityLoadout(p,n);
            int with=Native950OffensiveAbilities.hit(precise.base,precise.chance,.5,.5,.1,precise.critLevel,90,110,1,precise.prayer,1,0,captured.loadout.precise);
            int without=Native950OffensiveAbilities.hit(precise.base,precise.chance,.5,.5,.1,precise.critLevel,90,110,1,precise.prayer,1,0,0);
            check(with>without&&Math.abs(captured.loadout.precise-.09)<1e-12,"Cast Precise snapshot survives equipment replacement and another actor's resolution");
        }finally{Native950MeleeWeaponSpecials.reset(other);Native950ChargePack.close(other);channel.finishAndReleaseAll();}
    }
    private static void prepare(Player p,NPC n,Native950MeleeCombat c,int main,int off){
        c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);n.setHitpoints(50000);n.resetMasks();p.getPrayer().closeAllPrayers();
        p.getEquipment().getItems().set(3,new Item(main));p.getEquipment().getItems().set(5,off<0?null:new Item(off));p.getEquipment().getItems().set(12,null);Native950Abilities.setAdrenaline(p,1000);check(c.attack(p,n)==null,"Special fixture encounter");
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
}
