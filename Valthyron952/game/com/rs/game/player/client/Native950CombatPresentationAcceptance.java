package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.nio.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual paired-cache, encrypted-input, outgoing-script and native actor custody regression. */
public final class Native950CombatPresentationAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static final class Scripts extends ChannelOutboundHandlerAdapter {
        final List<int[]> sent=new ArrayList<>();
        public void write(ChannelHandlerContext c,Object message,ChannelPromise promise)throws Exception{
            if(message instanceof Native950Packets.Packet){Native950Packets.Packet p=(Native950Packets.Packet)message;
                if(p.type()==ServerPacket.RUNCLIENTSCRIPT){byte[] data=p.payload();int n=0;while(n<data.length&&data[n]=='i')n++;
                    if(n<data.length&&data[n]==0){ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);b.position(n+1);int[] call=new int[n+1];for(int i=n;i>0;i--)call[i]=b.getInt();call[0]=b.getInt();sent.add(call);}}
            }super.write(c,message,promise);
        }
        int count(int script,int struct,int start){int count=0;for(int[] s:sent)if(s.length==6&&s[0]==script&&s[1]==struct&&s[4]==start)count++;return count;}
        int[] last(int script,int struct){for(int i=sent.size()-1;i>=0;i--){int[] s=sent.get(i);if(s[0]==script&&s.length>1&&s[1]==struct)return s;}return null;}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS combat presentation: "+checks+" native/cache/save checks");System.exit(0);
    }
    static void run(){
        Native950ConjurePresentation.verify();Native950BuffBar.verifyCacheBindings();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Scripts scripts=new Scripts();f.channel.pipeline().addLast(scripts);
            Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}});
            NPC target=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(target);World.updateEntityRegion(target);
            try{
                f.level(Skills.NECROMANCY,120);f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);p.setHitpoints(990);
                p.setLocation(new WorldTile(3259,3235,0));p.resetMasks();World.updateEntityRegion(p);
                p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));combat.attach(p);combat.register(target);target.setHitpoints(50000);
                Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.bootstrap(p);Native950BuffBar.bootstrap(p);
                for(Native950NecromancyAbilityExpansion.Talent t:Native950NecromancyAbilityExpansion.TALENTS)Native950AbilityUnlocks.grant(p,"necro_talent_"+t.key);
                f.give(55336,1000);
                Ability skeleton=Native950NecromancyAbilityExpansion.ability(4);
                Native950ActionBar.command(p,new String[]{"1",skeleton.name});Native950ActionBar.command(p,new String[]{"2",skeleton.name});f.drain();
                check(Native950ActionBar.type(p,0)==29,"internal Necromancy book stays29");
                check((p.getVarsManager().getValue(739)>>>17&127)==17,"native published Necromancy wire17");
                check(p.getVarsManager().getValue(739)==Native950ActionBar.packed(29,4),"native packed shortcut retains exact enumrow");
                byte[] saved=Native950ActionBar.snapshot(p);check((saved[2]&255)==29&&Native950ActionBar.validSaved(saved),"version2 persistent layout retains29");
                Native950ActionBar.close(p);Native950ActionBar.attach(p);Native950ActionBar.bootstrap(p);check(Native950ActionBar.type(p,0)==29&&(p.getVarsManager().getValue(739)>>>17&127)==17,"saved layout login restore translates only wire");
                f.nativeButton(1430,66,-1,-1);f.drain();check(Native950Conjures.active(p,0)&&f.amount(55336)==999,"encrypted summon spends one ectoplasm");
                NPC skeletonNpc=spirit(30265);check(skeletonNpc.getNextAnimation()!=null&&skeletonNpc.getNextAnimation().getIds()[0]==35216,"native skeleton spawn sequence");
                check(skeletonNpc.getNextGraphics1()!=null&&skeletonNpc.getNextGraphics1().getId()==7815,"native skeleton spawn spot");
                step(f,combat,target,7);f.nativeButton(1430,66,-1,-1);f.drain();
                check(Native950OffensiveAbilities.remaining(p,skeleton)==25,"dynamic skeleton command authoritative25ticks");
                check(Native950ActionBar.overlay(p,0)==1&&Native950ActionBar.overlay(p,1)==1,"zero-base summon row now shades both command slots");
                int[] start=scripts.last(6570,48303);check(start!=null&&start[3]==25&&start[4]==1,"native command struct and actual cooldown published");
                int starts=scripts.count(6570,48303,1);step(f,combat,target,3);check(Native950ActionBar.overlay(p,0)>1,"dynamic command progress advances");
                check(Native950ActionBar.restorePreset(p,saved),"restore preset during cooldown");f.drain();check(scripts.count(6570,48303,1)==starts,"preset redraw preserves native start epoch");
                Native950OffensiveAbilities.reduceCooldown(p,skeleton,2);f.drain();int[] redraw=scripts.last(6570,48303);
                check(redraw[4]==0&&redraw[3]==20,"reduced command cooldown updates native end only");
                check(Native950ActionBar.overlay(p,0)==Native950ActionBar.overlay(p,1),"duplicate slots share progress");
                Native950ActionBar.selectMode(p,1);check(p.getVarsManager().getBitValue(41599)==1&&p.getVarsManager().getBitValue(41598)==0,"native Revolution mode pair");
                Native950ActionBar.selectMode(p,2);check(p.getVarsManager().getBitValue(27168)==1&&p.getVarsManager().getBitValue(41599)==0&&p.getVarsManager().getBitValue(41598)==0,"Classic mode clears native EOC pair");Native950ActionBar.selectMode(p,0);
                Native950Conjures.onLogout(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);
                Ability touch=Native950NecromancyAbilityExpansion.ability(2);Native950ActionBar.command(p,new String[]{"1",touch.name});Native950ActionBar.command(p,new String[]{"2",touch.name});check(combat.attack(p,target)==null,"native queue target acquired");Native950Abilities.startGlobal(p);
                f.nativeButton(1430,66,-1,-1);Native950ActionBar.tick(p);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==touch&&p.getVarsManager().getValue(4164)==1&&p.getVarsManager().getValue(5861)==1003,"queued native listener uses first matching duplicate slot");
                Native950ActionBar.restorePreset(p,saved);f.drain();check(!Native950OffensiveAbilities.pending(p)&&p.getVarsManager().getValue(4164)==0&&p.getVarsManager().getValue(5861)==0,"preset restore cancels authoritative queue and native highlight");
                for(int id:new int[]{55482,55485,56498,56499}){p.getEquipment().getItems().set(5,new Item(id));check(Native950CacheItems.definition(id).getCSOpcode(8928,0)==48397&&Native950NecromancyAbilityExpansion.soulCapacity(p)==5,"actual passive variant has five souls "+id);}
                p.getEquipment().getItems().set(5,new Item(55542));check(Native950NecromancyAbilityExpansion.soulCapacity(p)==3,"ordinary conduit has three souls");
                p.getEquipment().getItems().set(5,new Item(55482));Native950NecromancyAbilityExpansion.gainSouls(p,5);p.getEquipment().getItems().set(5,new Item(55542));Native950NecromancyAbilityExpansion.tick(p,combat,new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}});check(Native950NecromancyAbilityExpansion.souls(p)==3,"existing resource clamp survives equipment change");
                combat.stop(p);Native950Conjures.onLogout(p);check(Native950Conjures.army(p),"learned native four-spirit army");List<NPC> army=spirits();check(army.size()==4,"exact four active actors");
                for(int i=0;i<army.size();i++){NPC n=army.get(i);check(World.isFloorFree(n.getPlane(),n.getX(),n.getY(),n.getSize())&&!Native950ConjureFormation.overlap(n,n.getSize(),p,p.getSize()),"clear owner-excluding spawn footprint");for(int j=0;j<i;j++)check(!Native950ConjureFormation.overlap(n,n.getSize(),army.get(j),army.get(j).getSize()),"army footprints do not overlap");}
                NPC one=army.get(0);one.setLocation(p);Native950Conjures.follow(p,one);check(one.getNextWorldTile()!=null&&!Native950ConjureFormation.overlap(one.getNextWorldTile(),one.getSize(),p,p.getSize()),"idle owner overlap repaired to clear formation tile");one.setNextWorldTile(null);
                Native950Conjures.dismissAll(p);check(Native950Conjures.activeCount(p)==0,"dismiss immediately releases gameplay ownership");check(World.containsNPC(one)&&one.getNextAnimation()!=null,"dismiss retains native actor for exit animation");
                for(int i=0;i<100;i++)Native950Conjures.tick(p);check(spirits().isEmpty(),"exit actors expire without leaking world ownership");
                check(Native950Conjures.army(p),"army can be summoned after exit");Native950Conjures.onLogout(p);check(spirits().isEmpty(),"logout removes all conjures immediately");
                for(int id:new int[]{14714,14720,19252,45045,45340,3636,37214}){Native950BuffBar.until(p,id,Native950Abilities.clock(p)+10);check(Native950BuffBar.shown(p,id)==10,"new native utility buff "+id);}
                Native950BuffBar.revengeStacks(p,7);check(p.getVarsManager().getBitValue(1898)==7,"Revenge native stack varbit");
                Ability sunshine=null;for(Ability a:Native950AbilityBook.all())if(a.struct==19254)sunshine=a;
                check(sunshine!=null,"Sunshine registered");Native950ActionBar.command(p,new String[]{"1",sunshine.name});Native950OffensiveAbilities.setCooldown(p,sunshine,100);Native950ActionBar.started(p,sunshine,19254,100);f.drain();int sunStarts=scripts.count(6570,19254,1),sunTotal=scripts.sent.size();byte[] sun=Native950ActionBar.snapshot(p);Native950ActionBar.restorePreset(p,sun);f.drain();check(scripts.count(6570,19254,1)==sunStarts,"Sunshine restore does not restart field clock");
                Native950OffensiveAbilities.reduceCooldown(p,sunshine,5);f.drain();check(scripts.count(6570,19254,0)==0&&Native950ActionBar.overlay(p,0)>1,"unsafe field redraw avoided while authoritative slot overlay updates");
            }finally{Native950Conjures.onLogout(p);combat.detach(p);World.removeNative950Npc(target);}
        }
    }
    static NPC spirit(int id){for(NPC n:World.getNPCs())if(n.getId()==id&&Native950Conjures.isConjure(n))return n;throw new AssertionError("missing spirit "+id);}
    static List<NPC> spirits(){List<NPC> out=new ArrayList<>();for(NPC n:World.getNPCs())if(Native950Conjures.isConjure(n))out.add(n);return out;}
    static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,int count){for(int i=0;i<count;i++){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();Native950Conjures.tick(f.player);f.drain();}}
}

