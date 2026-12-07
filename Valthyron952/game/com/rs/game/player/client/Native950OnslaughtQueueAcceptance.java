package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual ordinary/boss swing ownership: buffered input is not an ability activation. */
public final class Native950OnslaughtQueueAcceptance {
    private static int checks;
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run(false);run(true);return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950OnslaughtQueueAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(boolean boss){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(3,new Item(45538));p.getCombatDefinitions().setAutoRetaliate(false);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());
            c.attach(p);c.register(n,profile(),true);if(boss)c.attachEncounter(n,profile(),new Native950BossEncounter(){},null);
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950AbilityUnlocks.grant(p,"onslaught");Native950GameSettings.set(p,41504,0);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
            check(c.attack(p,n)==null,"actual "+(boss?"boss":"ordinary")+" target admitted");
            Native950Abilities.setAdrenaline(p,1000);Native950AbilityBook.Ability punish=Native950AbilityBook.byName("Punish");Native950OffensiveAbilities.setCooldown(p,punish,6);
            cast(f,"Onslaught");cast(f,"Punish");check(Native950Onslaught.active(p)&&Native950OffensiveAbilities.pendingAbility(p)==punish,"cooldown-buffered request preserves running Onslaught");
            steps(f,c,n,3);check(Native950Onslaught.active(p)&&Native950Onslaught.hits(p)==2&&Native950OffensiveAbilities.remaining(p,punish)==3,"buffer does not interrupt or launch a basic before its cooldown");
            cast(f,"Punish");check(Native950Onslaught.active(p)&&!Native950OffensiveAbilities.pending(p),"cancelling the buffer leaves channel intact");cast(f,"Punish");steps(f,c,n,3);
            check(!Native950Onslaught.active(p)&&!Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.remaining(p,punish)>0,"paid replacement interrupts only when actual swing commits");
            reset(p,n);p.getEquipment().getItems().set(3,new Item(45538));check(c.attack(p,n)==null,"replacement-channel target admitted");cast(f,"Onslaught");steps(f,c,n,3);Native950Abilities.setAdrenaline(p,1000);cast(f,"Assault");check(Native950Onslaught.active(p),"ready Assault request waits for its combat commit");steps(f,c,n,1);
            check(!Native950Onslaught.active(p)&&Native950OffensiveAbilities.channelAbility(p)!=null&&"Assault".equals(Native950OffensiveAbilities.channelAbility(p).name),"actual Assault replaces Onslaught");
            check(Native950ChannelBar.remaining(p)>0,"replacement Assault countdown survives old-channel cleanup");
            reset(p,n);p.getEquipment().getItems().set(3,new Item(1381));Native950MagicBooks.setBook(p,0);Native950Magic.setAutocast(p,14741);f.give(555,100);check(c.attack(p,n)==null,"resource-refusal target admitted");
            Native950AbilityBook.Ability breath=Native950AbilityBook.byName("Dragon Breath");Native950OffensiveAbilities.setCooldown(p,breath,5);cast(f,"Onslaught");cast(f,"Dragon Breath");check(Native950OffensiveAbilities.pendingAbility(p)==breath,"magic replacement buffers while runes exist");
            p.getInventory().items.set(f.slot(555),null);steps(f,c,n,6);
            check(Native950Onslaught.active(p)&&Native950OffensiveAbilities.pendingAbility(p)==breath&&Native950OffensiveAbilities.remaining(p,breath)==0,"missing queued-cast runes preserve channel and spend no cooldown");
            f.give(555,100);steps(f,c,n,1);check(!Native950Onslaught.active(p)&&Native950OffensiveAbilities.remaining(p,breath)>0,"restored resources admit and commit buffered replacement");
            check(f.transport.terminalFailure()==null,"queue transitions preserve encrypted native transport");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
    }}
    private static void reset(Player p,NPC n){Native950Abilities.reset(p);p.resetMasks();p.resetWalkSteps();p.setHitpoints(p.getMaxHitpoints());n.setHitpoints(n.getMaxHitpoints());Native950Abilities.setAdrenaline(p,1000);}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void steps(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,int count){for(int i=0;i<count;i++){World.currentTime++;f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}}
    private static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,126,100000,1,1,0,10,3,3,-1,-1,-1,0,0,"Onslaught queue target",false,false,false,3,0,0,1,-1,new int[]{100,100,100,100},0,1,false);}
}

