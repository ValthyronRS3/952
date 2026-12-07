package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real-cache settings controls, encrypted native inputs and real combat/reward effects. */
public final class Native950CombatGameplayAcceptance {
    private static int checks,inputs,ticks;
    public static void main(String[] args)throws Exception {
        try{
            System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
            world.execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
            System.out.println("PASS Native950CombatGameplayAcceptance: "+checks+" checks, "+inputs
                    +" encrypted settings/ability inputs, "+ticks+" real combat ticks; XP guards/rewards/relog, queue GCD/internal cooldown/cancel, Full Manual auto-attack and Revolution kinds");
            System.exit(0);
        }catch(Throwable failure){failure.printStackTrace(System.out);System.exit(1);}
    }
    private static void run()throws Exception {
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.bootstrap(p);
            click(f,1430,256,-1,6);
            check(p.getInterfaceManager().containsNative950Settings()&&p.getInterfaceManager().getInterfaceParentId(365)==((1448<<16)|3),"native actionbar gear opens mounted Gameplay");
            click(f,365,19,11265,1);check(!p.getCombatDefinitions().getMeleeCombatExperienceGain()[0],"native Attack XP checkbox changes authoritative selection");
            click(f,365,19,11266,1);click(f,365,19,11267,1);
            check(!p.getCombatDefinitions().getMeleeCombatExperienceGain()[1]&&p.getCombatDefinitions().getMeleeCombatExperienceGain()[2],"cannot clear last melee skill");
            click(f,365,19,11269,1);click(f,365,19,11270,1);
            check(!p.getCombatDefinitions().getRangedCombatExperienceGain()[0]&&p.getCombatDefinitions().getRangedCombatExperienceGain()[1],"cannot clear last ranged skill");
            click(f,365,19,11273,1);click(f,365,19,11272,1);
            check(p.getCombatDefinitions().getMagicCombatExperienceGain()[0]&&!p.getCombatDefinitions().getMagicCombatExperienceGain()[1],"cannot clear last magic skill");
            click(f,365,19,11276,1);click(f,365,19,11275,1);click(f,365,19,11276,1);
            check(!Native950CombatGameplaySettings.xp(p,3,0)&&Native950CombatGameplaySettings.xp(p,3,1),"Necromancy can train Defence alone and cannot clear both");

            NPC reward=NPC.createNative950Diagnostic(12353,new WorldTile(3258,3235,0));
            double magic=p.getSkills().getXp(Skills.MAGIC),defence=p.getSkills().getXp(Skills.DEFENCE);
            Native950CombatExperience.awardKill(p,reward,100,100,Native950CombatStyles.MAGIC);
            check(p.getSkills().getXp(Skills.MAGIC)>magic&&p.getSkills().getXp(Skills.DEFENCE)==defence,"real magic kill reward respects Magic-only selection");
            double necro=p.getSkills().getXp(Skills.NECROMANCY),constitution=p.getSkills().getXp(Skills.HITPOINTS);
            defence=p.getSkills().getXp(Skills.DEFENCE);
            Native950CombatExperience.awardKill(p,reward,100,100,Native950CombatStyles.NECROMANCY);
            check(p.getSkills().getXp(Skills.NECROMANCY)==necro&&p.getSkills().getXp(Skills.DEFENCE)>defence&&p.getSkills().getXp(Skills.HITPOINTS)>constitution,"real Necromancy kill reward trains Defence and Constitution only");

            click(f,365,19,10241,1);check(Native950ActionBar.revolution(p)&&p.getVarsManager().getBitValue(21685)==1,"Revolution uses exact shared native mode bitfield");
            click(f,365,19,10248,1);check((Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_THRESHOLD)!=0&&(Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_ENHANCED)==0,"native threshold checkbox is independent from enhanced");
            click(f,365,19,10249,1);click(f,365,19,10248,1);
            check((Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_ENHANCED)!=0&&(Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_THRESHOLD)==0,"enhanced survives disabling thresholds");
            byte[] split=Native950ActionBar.snapshot(p),legacy=split.clone();legacy[0]=2;
            check(Native950ActionBar.restorePreset(p,legacy)&&(Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_THRESHOLD)!=0,"version2 preset retains previously shared threshold/enhanced behavior");
            check(Native950ActionBar.restorePreset(p,split)&&(Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_ENHANCED)!=0&&(Native950ActionBar.revolutionKinds(p)&Native950ActionBar.KIND_THRESHOLD)==0,"version3 preset preserves independent enhanced-only choice");
            check(Native950GameSettings.set(p,41505,4)&&Native950ActionBar.revolutionSlots(p)==4,"bounded native Revolution size changes actual search range");
            check(!Native950GameSettings.set(p,41505,15)&&Native950ActionBar.revolutionSlots(p)==4,"unusable fifteenth slot is rejected");

            byte[] save=Native950SkillProgress.capture(p).encode();
            EmbeddedChannel restoredChannel=new EmbeddedChannel();
            Player restored=Player.createNative950("combat-settings-relog",new WorldTile(p),restoredChannel);restored.setActive(true);
            try{
                Native950World.installVarpSink(restored);Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(save))).restore(restored);
                Native950Abilities.attach(restored);Native950GameSettings.bootstrap(restored);
                check(!restored.getCombatDefinitions().getMeleeCombatExperienceGain()[0]&&restored.getCombatDefinitions().getMeleeCombatExperienceGain()[2],"melee XP survives full profile roundtrip");
                check(restored.getCombatDefinitions().getMagicCombatExperienceGain()[0]&&!restored.getCombatDefinitions().getMagicCombatExperienceGain()[1],"magic XP survives full profile roundtrip");
                check(restored.getVarsManager().getBitValue(33081)==1&&restored.getVarsManager().getBitValue(33082)==0,"restored magic XP publishes actual native checkbox values");
                check(!Native950CombatGameplaySettings.xp(restored,3,0)&&Native950CombatGameplaySettings.xp(restored,3,1),"Necromancy selection survives full profile roundtrip");
                check(Native950ActionBar.revolution(restored)&&Native950ActionBar.revolutionSlots(restored)==4,"Revolution mode/range survive full profile roundtrip");
            }finally{Native950Abilities.close(restored);restoredChannel.finishAndReleaseAll();}

            click(f,365,19,10240,1);click(f,365,19,10244,1);
            check(Native950ActionBar.mode(p)==0&&p.getVarsManager().getBitValue(21685)==0&&!Native950CombatGameplaySettings.automaticBasic(p),"Full Manual native auto-attack switch disables automatic basics");
            combat(f);
            regenerate(f);
            preferences(f);
            check(!Native950GameSettings.set(p,41497,1)&&Native950GameSettings.get(p,41497)==0,"unsupported additional HUD is rejected and stays hidden");
            p.getInterfaceManager().closeSettings();f.drain();int before=Native950GameSettings.get(p,41504);
            click(f,365,19,10497,1);check(Native950GameSettings.get(p,41504)==before,"closed Gameplay rejects stale settings input");
            Native950Abilities.close(p);
        }
    }
    private static void regenerate(Native950ProductionThirdPassAcceptance.Fixture f){
        Player p=f.player;int max=p.getMaxHitpoints();
        check(Native950GameSettings.set(p,4107,1),"native auto Regenerate preference accepted");
        p.setHitpoints(max/2);Native950Abilities.setAdrenaline(p,250);Native950Abilities.combatMark(p);
        int before=p.getHitpoints();abilityTicks(f,17);
        check(p.getHitpoints()==before&&Native950Abilities.adrenaline(p)==250,"Regenerate waits for combat stance to end");
        abilityTicks(f,1);check(p.getHitpoints()==before+max*2/100&&Native950Abilities.adrenaline(p)==150,"leaving combat heals 2% for 10% adrenaline without additional ordinary drain");
        abilityTicks(f,2);
        check(p.getHitpoints()==before+max*5/100&&Native950Abilities.adrenaline(p)==0,"25percent adrenaline heals proportional5percent with fractions carried across pulses");
        p.setHitpoints(max/2);Native950Abilities.setAdrenaline(p,300);Native950Abilities.combatMark(p);abilityTicks(f,18);
        Native950Abilities.combatMark(p);before=p.getHitpoints();int adrenaline=Native950Abilities.adrenaline(p);abilityTicks(f,1);
        check(p.getHitpoints()==before&&Native950Abilities.adrenaline(p)==adrenaline,"returning to combat stops Regenerate immediately");
        Native950GameSettings.set(p,4107,0);Native950Abilities.combatMark(p);Native950Abilities.setAdrenaline(p,300);abilityTicks(f,18);
        check(p.getHitpoints()==before&&Native950Abilities.adrenaline(p)==250,"disabled Regenerate leaves ordinary adrenaline drain intact");
        int[] belt=Native950Toolbelt.snapshot(p),withBox=java.util.Arrays.copyOf(belt,belt.length+1);withBox[belt.length]=53443;java.util.Arrays.sort(withBox);Native950Toolbelt.restore(p,withBox);
        Native950GameSettings.set(p,4107,1);Native950Abilities.combatMark(p);Native950Abilities.setAdrenaline(p,300);abilityTicks(f,18);
        check(p.getHitpoints()==before&&Native950Abilities.adrenaline(p)==300,"owned Infernal Puzzle Box suppresses automatic Regenerate and preserves adrenaline");Native950Toolbelt.restore(p,belt);
        Native950ArchaeologyState.Relics relics=Native950ArchaeologyState.relics(p);relics.unlocked|=1L<<7;relics.loadouts[relics.active][0]=7;Native950ArchaeologyState.storeRelics(p,relics);
        Native950Abilities.combatMark(p);Native950Abilities.setAdrenaline(p,300);abilityTicks(f,18);
        check(p.getHitpoints()==before&&Native950Abilities.adrenaline(p)==350,"Persistent Rage suppresses Regenerate and retains its own adrenaline gain");
        relics.loadouts[relics.active][0]=-1;Native950ArchaeologyState.storeRelics(p,relics);
        Native950PofState farm=Native950PofState.of(p);
        for(Native950PofData.Breed breed:Native950PofData.BREEDS)if(breed.def().id==Native950PofData.BRUTISH)farm.bredLog[breed.index>>6]|=1L<<(breed.index&63);farm.markShiny(Native950PofData.BRUTISH);
        Native950PofState.save(p,farm);Native950Abilities.combatMark(p);Native950Abilities.setAdrenaline(p,100);abilityTicks(f,18);
        check(p.getHitpoints()==before+max*3/100&&Native950Abilities.adrenaline(p)==0,"existing Stubborn farm perk raises automatic Regenerate healing to 3%");
        Native950GameSettings.set(p,4107,0);
    }
    private static void abilityTicks(Native950ProductionThirdPassAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);f.drain();ticks++;}}
    private static void combat(Native950ProductionThirdPassAcceptance.Fixture f){
        Player p=f.player;p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.setNextWorldTile(null);p.resetMasks();p.resetWalkSteps();
        for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);
        p.setHitpoints(990);p.getEquipment().getItems().set(3,new Item(1307));p.getCombatDefinitions().setAutoRetaliate(false);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return false;}public int damage(int max){return 0;}public double unit(){return 1;}public double round(){return 1;}});
        NPC n=NPC.createNative950Diagnostic(12353,new WorldTile(3258,3235,0));World.addNative950Npc(n);World.updateEntityRegion(n);
        combat.attach(p);combat.register(n);n.setHitpoints(50000);
        try{
            check(combat.attack(p,n)==null,"real melee encounter acquired");int hp=n.getHitpoints(),adrenaline=Native950Abilities.adrenaline(p);
            step(f,combat,n,6);check(n.getHitpoints()==hp&&Native950Abilities.adrenaline(p)==adrenaline,"auto-attack off deals no basic damage or adrenaline");
            Ability rend=Native950AbilityBook.byName("Rend");check(rend!=null,"current Rend identity available");
            Native950ActionBar.command(p,new String[]{"1",rend.name});
            Native950GameSettings.set(p,41504,1);Native950Abilities.startGlobal(p);click(f,1430,66,-1,1);
            check(!Native950OffensiveAbilities.pending(p),"queue disabled rejects GCD buffering");
            Native950GameSettings.set(p,41504,0);click(f,1430,66,-1,1);check(Native950OffensiveAbilities.pending(p),"queue enabled admits native bar GCD request");
            Native950GameSettings.set(p,41504,1);check(!Native950OffensiveAbilities.pending(p),"disabling queue retires pending request");
            Native950GameSettings.set(p,41504,0);step(f,combat,n,3);Native950OffensiveAbilities.setCooldown(p,rend,6);click(f,1430,66,-1,1);
            check(Native950OffensiveAbilities.pending(p),"enabled queue accepts internal cooldown");step(f,combat,n,3);
            check(Native950OffensiveAbilities.pending(p)&&n.getHitpoints()==hp,"cooldown wait spends no damage or adrenaline");
            click(f,1430,66,-1,1);check(!Native950OffensiveAbilities.pending(p),"pressing queued native slot again cancels");click(f,1430,66,-1,1);step(f,combat,n,4);
            check(!Native950OffensiveAbilities.pending(p)&&n.getHitpoints()<hp,"queued manual ability fires after cooldown with automatic basics disabled");
            combat.cancelAttack(p);step(f,combat,n,4);Native950GameSettings.set(p,49438,0);check(combat.attack(p,n)==null,"reacquire for automatic basics");hp=n.getHitpoints();step(f,combat,n,4);
            check(n.getHitpoints()<hp,"enabling auto-attack restores real automatic basic hits");
            combat.cancelAttack(p);step(f,combat,n,4);Native950GameSettings.set(p,49438,1);
            combat.attachEncounter(n,n.getNative950CombatProfile(),new Native950BossEncounter(){public boolean tick(Native950BossFight fight){return false;}},null);n.setHitpoints(50000);
            check(combat.attack(p,n)==null,"scripted boss combat branch acquired");hp=n.getHitpoints();adrenaline=Native950Abilities.adrenaline(p);step(f,combat,n,6);
            check(n.getHitpoints()==hp&&Native950Abilities.adrenaline(p)==adrenaline,"auto-attack off also suppresses scripted boss basic swings");
            Native950OffensiveAbilities.setCooldown(p,rend,0);click(f,1430,66,-1,1);step(f,combat,n,3);
            check(n.getHitpoints()<hp,"manual ability still damages scripted boss with auto-attack off");
            familiar(f,combat,n);
        }finally{combat.detach(p);combat.clear();World.removeNative950Npc(n);}
    }
    private static void familiar(Native950ProductionThirdPassAcceptance.Fixture f,Native950MeleeCombat combat,NPC target){
        Player p=f.player;f.level(Skills.SUMMONING,99);p.getInventory().items.set(7,new Item(12790));
        check(Native950Familiars.summon(p,7,Native950Familiars.profile(12790))==null,"real steel titan summoned for combat-mode checks");
        NPC familiar=Native950Familiars.activeNpc(p);
        try{
            boolean placed=false;
            for(int dx=3;dx<=6&&!placed;dx++)for(int dy=-3;dy<=3&&!placed;dy++){
                int x=target.getX()+dx,y=target.getY()+dy;
                if(!World.isFloorFree(0,x,y,familiar.getSize()))continue;
                familiar.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(familiar);familiar.resetMasks();familiar.setNextWorldTile(null);
                placed=Native950FamiliarCombat.reach(familiar,target,1);
            }
            check(placed,"real familiar has a valid ranged combat tile");
            Native950GameSettings.set(p,19409,2);int hp=target.getHitpoints();familiarSteps(f,combat,target,familiar,6);
            check(target.getHitpoints()==hp,"Passive familiar does not attack its owner's target");
            Native950GameSettings.set(p,19409,0);familiarSteps(f,combat,target,familiar,6);
            check(target.getHitpoints()<hp,"Attack Same Target resumes real familiar damage");
            Native950GameSettings.set(p,19409,1);hp=target.getHitpoints();familiarSteps(f,combat,target,familiar,6);
            check(target.getHitpoints()==hp,"Reactive familiar does not assist unprovoked");
            familiar.setAttackedBy(target);familiar.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis()+6000);familiarSteps(f,combat,target,familiar,6);
            check(target.getHitpoints()<hp,"Reactive familiar attacks its own current aggressor");
            Native950GameSettings.set(p,19409,2);p.getInventory().items.set(7,new Item(12825));hp=target.getHitpoints();
            Native950FamiliarCombat.special(p,familiar,7,12825);
            check(p.getInventory().getItem(7)==null&&target.getHitpoints()<hp,"Passive mode still allows an explicit authenticated special-move command");
        }finally{Native950Familiars.clear(p);Native950GameSettings.set(p,19409,0);}
    }
    private static void familiarSteps(Native950ProductionThirdPassAcceptance.Fixture f,Native950MeleeCombat c,NPC n,NPC familiar,int count){for(int i=0;i<count;i++){Native950FamiliarCombat.follow(f.player,familiar);step(f,c,n,1);}}
    private static void preferences(Native950ProductionThirdPassAcceptance.Fixture f){
        Player p=f.player;
        click(f,1430,256,-1,6); // Combat legitimately closes the previous Gameplay modal.
        select(f,10496,1);check(Native950CombatPreferences.numeric(p)==1,"native enum selection changes existing saved cooldown preference");
        byte[] prefs=Native950CombatPreferences.raw(p),generic=Native950GameSettings.raw(p),opaque={99,1,2,3};Native950FeatureState.put(p,42,opaque);
        check(!Native950GameSettings.set(p,49437,0)&&java.util.Arrays.equals(opaque,Native950CombatPreferences.raw(p))&&java.util.Arrays.equals(generic,Native950GameSettings.raw(p)),"opaque legacy combat preferences reject generic edits without saving a conflicting value");
        Native950FeatureState.put(p,42,prefs);
        Native950GameSettings.set(p,38945,0);byte[] before=Native950ActionBar.snapshot(p);click(f,1430,256,-1,2);
        check(java.util.Arrays.equals(before,Native950ActionBar.snapshot(p))&&p.getNative950Dialogues().interfaceId()==1188,"enabled auto-setup confirmation opens native options without replacing bar");
        f.response(1188,13);inputs++;f.drain();check(java.util.Arrays.equals(before,Native950ActionBar.snapshot(p)),"declining native confirmation preserves bar");
        click(f,1430,256,-1,2);f.response(1188,8);inputs++;f.drain();check(!java.util.Arrays.equals(before,Native950ActionBar.snapshot(p)),"accepting native confirmation applies suggested bar");
        Native950GameSettings.set(p,38945,1);Native950ActionBar.command(p,new String[]{"1","Backhand"});before=Native950ActionBar.snapshot(p);click(f,1430,256,-1,2);
        check(!p.getDialogueManager().hasDialogue()&&!java.util.Arrays.equals(before,Native950ActionBar.snapshot(p)),"disabled confirmation applies auto-setup immediately");
        f.level(Skills.MAGIC,99);Native950Magic.setAutocast(p,-1);Native950GameSettings.set(p,32485,0);
        Native950Containers containers=new Native950Containers(p,new Native950ItemCatalog(java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
        p.getInventory().items.set(0,new Item(1381));check(containers.equip(0,1381).moved==1&&Native950Magic.autocast(p)==-1,"disabled automatic spell selection preserves unset selection after real equip");
        check(containers.unequip(3,1381).moved==1,"magic weapon removed for second equip transaction");
        Native950GameSettings.set(p,32485,1);int staff=-1;for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=null&&p.getInventory().getItem(i).getId()==1381)staff=i;
        check(containers.equip(staff,1381).moved==1&&Native950Magic.autocast(p)>0,"enabled automatic spell selection chooses a valid spell after real equip");
    }
    private static void select(Native950ProductionThirdPassAcceptance.Fixture f,int slot,int value){
        ByteBuf b=Unpooled.buffer(12);b.writeByte(124+f.clientCipher.getAsInt());b.writeByte(value>>>8);b.writeByte(value);b.writeByte(value>>>24);b.writeByte(value>>>16);b.writeShort(slot);b.writeIntLE(365<<16|19);b.writeByte(127);f.send(b);f.drain();inputs++;
    }
    private static void step(Native950ProductionThirdPassAcceptance.Fixture f,Native950MeleeCombat c,NPC n,int count){for(int i=0;i<count;i++){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();ticks++;}}
    private static void click(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int slot,int option){
        int[] ops={18,122,89,100,81,126,49,66,31,59};int hash=face<<16|component;ByteBuf b=Unpooled.buffer(10);
        b.writeByte(ops[option-1]+f.clientCipher.getAsInt());b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);
        f.send(b);f.drain();inputs++;
    }
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);System.out.println("ok "+checks+" "+message);}
}
