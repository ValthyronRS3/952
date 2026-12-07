package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted heart operations, potion transactions, saved quest tiers and tick ownership. */
public final class Native950HeartControlsAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950HeartControls.verify();
        Native950World.getInstance().execute(()->{heart();box();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950HeartControlsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void prepare(Native950ProductionUiAcceptance.Fixture f){
        f.level(Skills.HITPOINTS,99);f.player.setHitpoints(100);
        Native950Abilities.attach(f.player);Native950Abilities.bootstrap(f.player);
        f.player.getInterfaceManager().registerNativeOpen(1430,1477,71);
        Native950HeartControls.bootstrap(f.player);Native950GameSettings.set(f.player,4107,0);ticks(f,18);
    }
    private static void heart(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        prepare(f);Player p=f.player;
        check(!Native950HeartControls.cureFirst(p)&&p.getVarsManager().getBitValue(24939)==0,"manual mode starts with idle Regenerate heart");
        Native950Abilities.setAdrenaline(p,100);heart(f,1,-1,-1);
        check(Native950CombatGameplaySettings.regenerating(p)&&p.getVarsManager().getBitValue(24939)==1,"encrypted first heart operation starts authored progress overlay");
        ticks(f,1);check(p.getHitpoints()==119&&Native950Abilities.adrenaline(p)==0&&p.getVarsManager().getBitValue(24939)==0,"final healing pulse retires rotating indicator");
        Native950Abilities.setAdrenaline(p,100);heart(f,1,0,-1);heart(f,1,-1,53443);
        check(!Native950CombatGameplaySettings.regenerating(p)&&Native950Abilities.adrenaline(p)==100,"forged heart slot and item do not activate Regenerate");
        p.getPoison().makePoisoned(5);heart(f,2,-1,-1);
        check(p.getPoison().isPoisoned(),"Cure Poison without an antipoison cannot remove poison");
        f.give(2446,1);heart(f,2,-1,-1);
        check(!p.getPoison().isPoisoned()&&f.amount(2446)==0&&f.amount(175)==1,"second operation drinks one exact dose of four-dose antipoison");
        heart(f,2,-1,-1);check(f.amount(175)==1,"healthy Cure Poison request spends no potion");
        p.setPoisonImmune(0);p.getPoison().makePoisoned(5);p.addPotDelay(60_000);heart(f,2,-1,-1);
        check(p.getPoison().isPoisoned()&&f.amount(175)==1,"heart cure shares the ordinary potion cooldown");
        p.addPotDelay(-1);Native950GameSettings.set(p,4107,1);
        check(Native950HeartControls.cureFirst(p),"automatic regeneration maps first operation to Cure Poison");
        heart(f,2,-1,-1);check(p.getPoison().isPoisoned()&&f.amount(175)==1,"hidden second operation cannot consume a potion in cure-only mode");
        heart(f,1,-1,-1);check(!p.getPoison().isPoisoned()&&f.amount(175)==0&&f.amount(177)==1,"cure-only first operation consumes the remaining dose correctly");
        Native950GameSettings.set(p,4107,0);check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC),"Classic mode admitted for heart fixture");
        Native950Abilities.setAdrenaline(p,100);heart(f,1,-1,-1);
        check(Native950HeartControls.cureFirst(p)&&!Native950CombatGameplaySettings.regenerating(p),"Classic heart remains Cure Poison and never queues Regenerate");
        check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL),"Full Manual restored");
        Native950ArchaeologyState.Relics relics=Native950ArchaeologyState.relics(p);relics.unlocked|=1L<<7;relics.loadouts[relics.active][0]=7;Native950ArchaeologyState.storeRelics(p,relics);
        Native950GameSettings.set(p,4107,1);
        check(!Native950HeartControls.cureFirst(p),"Persistent Rage exposes manual Regenerate despite automatic setting");
        heart(f,1,-1,-1);check(p.getVarsManager().getBitValue(24939)==1,"Persistent Rage heart publishes active progress");
        Native950Abilities.reset(p);check(p.getVarsManager().getBitValue(24939)==0,"ability reset clears authored progress");
        Native950Abilities.close(p);f.drain();check(f.transport.terminalFailure()==null,"heart operations preserve native transport");
    }}
    private static void box(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        prepare(f);Player p=f.player;f.give(53443,1);int[] original=Native950Toolbelt.snapshot(p);
        check(Native950PuzzleBox.tier(p)==1&&!Native950PuzzleBox.preventsDrain(p),"carrying an unupgraded box grants no earned tier");
        p.getVarsManager().setVarBit(51563,31);Native950PuzzleBox.refresh(p);
        check(p.getVarsManager().getBitValue(51563)==0&&Native950PuzzleBox.tier(p)==1,"forged client progress cannot grant a saved quest unlock");
        Native950QuestProgress.set(p,322,210,0);Native950PuzzleBox.refresh(p);
        check(Native950PuzzleBox.tier(p)==2&&p.getVarsManager().getBitValue(51563)==1&&!Native950PuzzleBox.preventsDrain(p),"Daughter of Chaos completion publishes only tier two");
        Native950QuestProgress.set(p,323,29,0);check(Native950PuzzleBox.tier(p)==2,"unfinished Civil War I does not unlock adrenaline preservation");
        Native950QuestProgress.set(p,323,30,0);Native950PuzzleBox.refresh(p);
        check(Native950PuzzleBox.tier(p)==3&&p.getVarsManager().getBitValue(51563)==3&&Native950PuzzleBox.preventsDrain(p),"completed Civil War I unlocks carried tier three");
        int[] saved=Native950QuestProgress.snapshot(p);Native950QuestProgress.restore(p,new int[0]);
        check(!Native950PuzzleBox.preventsDrain(p),"removing saved progress removes the carried benefit");
        Native950QuestProgress.restore(p,saved);check(Native950PuzzleBox.preventsDrain(p),"saved quest snapshot restores the carried benefit");
        Native950GameSettings.set(p,4107,1);Native950Abilities.setAdrenaline(p,300);Native950Abilities.combatMark(p);ticks(f,22);
        check(Native950Abilities.adrenaline(p)==300&&p.getHitpoints()==100,"carried tier three prevents drain and automatic regeneration after combat");
        check(!Native950HeartControls.cureFirst(p),"carried tier three exposes the authored manual heart action");
        heart(f,1,-1,-1);ticks(f,3);check(Native950Abilities.adrenaline(p)==0&&p.getHitpoints()==159,"manual heart still exchanges saved adrenaline for healing with the box");
        int slot=f.slot(53443);p.getInventory().items.set(slot,null);Native950GameSettings.set(p,4107,0);
        Native950Abilities.setAdrenaline(p,300);Native950Abilities.combatMark(p);ticks(f,20);
        check(Native950Abilities.adrenaline(p)<300&&!Native950PuzzleBox.preventsDrain(p),"removing the carried box restores ordinary adrenaline drain");
        p.getInventory().items.set(slot,new Item(53443,1));Native950QuestProgress.set(p,324,30,0);Native950QuestProgress.set(p,325,35,0);
        check(Native950PuzzleBox.tier(p)==5&&Native950Toolbelt.addRefusal(p,slot,53443)!=null,"tier five cannot add a new box to the tool belt");
        Native950Toolbelt.add(p,slot,53443,"Add to tool belt");check(f.amount(53443)==1&&!Native950Toolbelt.has(p,53443),"rejected belt upgrade preserves the exact backpack item");
        Native950QuestProgress.set(p,326,255,0);Native950PuzzleBox.refresh(p);
        check(Native950PuzzleBox.tier(p)==6&&p.getVarsManager().getBitValue(51563)==31&&Native950Toolbelt.addRefusal(p,slot,53443)==null,"Succession completion unlocks verified tier six and belt addition");
        f.output.clear();Native950Toolbelt.add(p,slot,53443,"Add to tool belt");f.drain();
        check(Native950Toolbelt.has(p,53443)&&f.amount(53443)==0&&f.output.contains(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.VARBIT_LARGE),"successful belt addition consumes one box and emits native ownership updates");
        Native950QuestProgress.restore(p,new int[0]);check(Native950PuzzleBox.tier(p)==6&&Native950PuzzleBox.preventsDrain(p),"existing saved belt ownership retains its tier six migration entitlement");
        int[] belt=Native950Toolbelt.snapshot(p);Native950Toolbelt.restore(p,original);Native950PuzzleBox.refresh(p);
        check(Native950PuzzleBox.tier(p)==1&&p.getVarsManager().getBitValue(51563)==0&&!Native950PuzzleBox.preventsDrain(p),"removing belt entitlement restores the actual unearned stage");
        Native950Toolbelt.restore(p,belt);Native950PuzzleBox.refresh(p);
        check(Arrays.binarySearch(Native950Toolbelt.snapshot(p),53443)>=0&&p.getVarsManager().getBitValue(51563)==31,"restored saved belt publishes the same earned client stage");
        Native950Abilities.close(p);f.drain();check(f.transport.terminalFailure()==null,"box stage transitions preserve native transport");
    }}
    private static void heart(Native950ProductionUiAcceptance.Fixture f,int option,int slot,int item){
        int hash=(1430<<16)|13;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);
        b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);f.drain();
    }
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int n){for(int i=0;i<n;i++){Native950Abilities.tick(f.player);f.drain();}}
}
