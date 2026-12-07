package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted codex/bar input plus admitted ordinary, Defence and queued offensive damage. */
public final class Native950IngenuityAcceptance {
    private static int checks;
    private static final String NAME="Ingenuity of the Humans";
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    private static final class Rolls implements Native950MeleeCombat.Rolls{
        public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS Native950IngenuityAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC})f.level(skill,99);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Rolls(),new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.setHitpoints(p.getMaxHitpoints());World.updateEntityRegion(p);
            combat.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            combat.register(n,new Native950NpcCombatProfile(12353,1,126,10000,1,99,0,10,3,3,-1,-1,-1,0,0,"Ingenuity resistant target",false,false,false,3,100000000,0,1,-1,new int[]{50,50,50,50},0,1,false),true);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
            check(combat.attack(p,n)==null,"native resistant target admitted");
            codex(f);admission(f);ownedDamage(f,combat,n);retention(f,combat,n);offensive(f,combat,n);accuracy(f,n);spells(f,combat,n);lifecycle(f);
            check(f.transport.terminalFailure()==null,"all Ingenuity packets retain healthy native transport");
        }finally{Native950Abilities.close(p);combat.detach(p);combat.clear();World.removeNative950Npc(n);}
    }}
    private static void codex(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;cast(f,NAME);check(!Native950Ingenuity.active(p)&&cooldown(p)==0,"locked ability refuses without a cooldown");
        f.give(48341,2);f.input.beginTick();f.drain();f.input.beginTick();f.button(48341,1);f.drain();
        check(Native950AbilityUnlocks.has(p,"ingenuity")&&p.getInventory().getNumberOf(48341)==1,"real Read consumes one codex and saves Ingenuity entitlement");
        f.input.beginTick();f.button(48341,1);f.drain();check(p.getInventory().getNumberOf(48341)==1,"duplicate Read preserves the second codex");
        check(Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)!=null,"unlock is held by durable ability progress owner");
    }
    private static void admission(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,600);Native950Abilities.startGlobal(p);cast(f,NAME);
        check(Native950Ingenuity.active(p)&&cooldown(p)==150&&Native950Abilities.adrenaline(p)==600,"off-global activation gives ten-tick effect and150tick cooldown without energy change");
        check(Native950BuffBar.shown(p,37216)==10,"activation publishes exact native ten-tick status");ticks(f,3);
        check(!Native950Abilities.globalBlocked(p),"Ingenuity does not extend the prior global cooldown");
        Native950Abilities.reset(p);cast(f,NAME);check(!Native950Abilities.globalBlocked(p),"activation does not start a new global cooldown");
        int cd=cooldown(p);cast(f,NAME);check(cooldown(p)==cd&&Native950Ingenuity.active(p),"cooldown refusal leaves the existing entitlement unchanged");
        Native950Abilities.reset(p);Native950ActionBar.command(p,new String[]{"mode","classic"});cast(f,NAME);
        check(!Native950Ingenuity.active(p)&&cooldown(p)==0,"Classic refuses Ingenuity");Native950ActionBar.command(p,new String[]{"mode","full"});
        p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return false;}});
        cast(f,NAME);p.getControlerManager().forceStop();check(!Native950Ingenuity.active(p)&&cooldown(p)==0,"controller veto prevents status and cooldown");
        cast(f,NAME);ticks(f,8);check(Native950Ingenuity.active(p),"accuracy remains available with two visible ticks remaining");ticks(f,1);
        check(!Native950Ingenuity.active(p)&&Native950BuffBar.shown(p,37216)>=0,"documented final visible tick has no accuracy entitlement");ticks(f,1);
        check(Native950BuffBar.shown(p,37216)<0,"status retires at its ten-tick expiry");
    }
    private static void ownedDamage(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC n){
        Player p=f.player;Native950AbilityUnlocks.grant(p,"sacrifice");
        for(String name:new String[]{"Bash","Debilitate","Sacrifice"}){
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);Native950AbilityLoadout l=combat.abilityLoadout(p,n);check(l!=null&&l.chance<.01,"unboosted "+name+" fixture has below1percent potential");
            int hp=n.getHitpoints();cast(f,name);check(n.getHitpoints()==hp,"unboosted "+name+" cannot damage the resistant target");
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);cast(f,NAME);
            for(int query=0;query<3;query++){combat.abilityLoadout(p,n);Native950EquipmentStats.publish(p);}
            check(Native950Ingenuity.active(p),"loadout and UI queries do not spend "+name+" entitlement");
            double base=l.base;if(name.equals("Bash"))base+=Native950CacheItems.definition(1173).getCSOpcode(2870,0)/10.0+p.getSkills().getLevel(Skills.DEFENCE);
            int expected=(int)Math.floor(base*(name.equals("Sacrifice")?.70:.60)*l.prayer/10);hp=n.getHitpoints();cast(f,name);
            check(hp-n.getHitpoints()==expected,"admitted "+name+" deals exact100percent-potential damage");
            check(!Native950Ingenuity.active(p)&&Native950BuffBar.shown(p,37216)<0,"admitted "+name+" consumes effect and icon once");
            if(name.equals("Debilitate"))check(Native950DefensiveAbilities.debilitatedBy(p,n),"boosted Debilitate also passes its status accuracy gate");
        }
    }
    private static void retention(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC n){
        Player p=f.player;Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);cast(f,NAME);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(9185));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);cast(f,"Bash");
        check(Native950Ingenuity.active(p),"missing ranged ammunition does not consume entitlement");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return false;}});
        cast(f,"Bash");p.getControlerManager().forceStop();check(Native950Ingenuity.active(p),"rejected damaging ability controller preserves entitlement");
        cast(f,"Freedom");check(!Native950Ingenuity.active(p),"accepted harmless Defence ability consumes the next-ability entitlement");
        Native950Abilities.reset(p);Native950AbilityUnlocks.grant(p,"limitless");Native950Abilities.setAdrenaline(p,300);cast(f,NAME);cast(f,"Limitless");
        check(!Native950Ingenuity.active(p)&&Native950UtilityAbilities.limitless(p),"accepted harmless Constitution ability consumes entitlement");
        Native950Abilities.reset(p);cast(f,NAME);ticks(f,9);int hp=n.getHitpoints();cast(f,"Bash");
        check(n.getHitpoints()==hp&&Native950BuffBar.shown(p,37216)<0,"final-tick ability consumes visible status without granting damage potential");
        Native950Abilities.reset(p);cast(f,NAME);check(combat.attack(p,n)==null,"auto-attack fixture retains admitted target");
        int hpBefore=n.getHitpoints();for(int i=0;i<3;i++){ticks(f,1);combat.beforeMovement();combat.afterMovement();f.drain();}
        check(Native950Ingenuity.active(p)&&n.getHitpoints()==hpBefore,"ordinary automatic attacks neither receive nor consume Ingenuity");
    }
    private static void offensive(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC n){
        Player p=f.player;Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);cast(f,NAME);cast(f,"Backhand");
        check(Native950OffensiveAbilities.pending(p)&&Native950Ingenuity.active(p),"queueing an offensive ability preserves effect before actual admission");int hp=n.getHitpoints();
        for(int i=0;i<8&&Native950OffensiveAbilities.pending(p);i++){ticks(f,1);combat.beforeMovement();combat.afterMovement();f.drain();}
        check(n.getHitpoints()<hp&&!Native950Ingenuity.active(p),"actual offensive commit captures full potential and consumes effect");
    }
    private static void lifecycle(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);cast(f,NAME);int cd=cooldown(p);Native950UtilityAbilities.reset(p,false);
        check(!Native950Ingenuity.active(p)&&cooldown(p)==cd,"resurrection reset retires effect but preserves ability cooldown");
        Native950Abilities.reset(p);cast(f,NAME);Native950Ingenuity.close(p);check(!Native950Ingenuity.active(p)&&Native950BuffBar.shown(p,37216)<0,"session close retires the visible and mechanical effect");
    }
    private static void spells(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat combat,NPC n){
        Player p=f.player;Native950PowersUi.bootstrap(p);f.drain();Native950Abilities.reset(p);Native950TargetModifiers.clear(n);
        Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);cast(f,NAME);
        Native950Magic.Spell confuse=Native950Magic.spell(14739);double xp=p.getSkills().getXp(Skills.MAGIC);
        onNpc(f,confuse.struct,n);check(Native950Ingenuity.active(p)&&p.getSkills().getXp(Skills.MAGIC)==xp,"missing spell runes preserve Ingenuity and experience");
        runes(f,confuse);Native950Ingenuity.consume(p);
        check(Native950Hexes.spellChance(p,n)<.01,"manual hex fixture is below one percent Magic damage potential");
        onNpc(f,confuse.struct,n);
        check(!Native950TargetModifiers.active(n,Native950TargetModifiers.HEX_ACCURACY,"confuse")&&p.getSkills().getXp(Skills.MAGIC)==xp,"unboosted below-one-percent hex pays its cast but cannot apply or award experience");
        ticks(f,3);Native950Abilities.reset(p);cast(f,NAME);runes(f,confuse);onNpc(f,confuse.struct,n);
        check(!Native950Ingenuity.active(p)&&Native950TargetModifiers.active(n,Native950TargetModifiers.HEX_ACCURACY,"confuse")&&p.getSkills().getXp(Skills.MAGIC)>xp,"encrypted paid Confuse consumes Ingenuity and applies at full potential");
        ticks(f,3);Native950Abilities.reset(p);Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);cast(f,NAME);
        Native950Magic.Spell smoke=Native950Magic.spell(Native950Hexes.SMOKE_CLOUD);runes(f,smoke);onNpc(f,smoke.struct,n);
        check(!Native950Ingenuity.active(p)&&Native950Hexes.criticalDamageBonus(n,Native950CombatStyles.MAGIC)==.15D,"paid Smoke Cloud consumes Ingenuity and applies its critical modifier below one percent");
        Native950Abilities.reset(p);Native950MagicBooks.setBook(p,Native950MagicBooks.LUNAR);cast(f,NAME);
        Native950Magic.Spell imbue=Native950Magic.spell(Native950LunarSpells.MAGIC_IMBUE);
        check(!Native950LunarSpells.magicImbue(p,imbue)&&Native950Ingenuity.active(p),"unpaid harmless spell preserves Ingenuity");
        runes(f,imbue);check(Native950LunarSpells.magicImbue(p,imbue)&&Native950LunarSpells.imbued(p)&&!Native950Ingenuity.active(p),"successful harmless Lunar spell consumes Ingenuity at rune payment");
        Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);Native950TargetModifiers.clear(n);
    }
    private static void accuracy(Native950ProductionUiAcceptance.Fixture f,NPC n){
        Player p=f.player;Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);f.level(Skills.MAGIC,1);
        int expected=Native950MeleeFormulas.accuracy(1,0,0);
        check(Native950Hexes.spellAccuracy(p)==expected,"manual Magic ignores level99 Attack and rune sword accuracy");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));
        check(Native950Hexes.spellAccuracy(p)==expected,"manual Magic ignores level99 Ranged and bow accuracy without requiring ammunition");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);f.level(Skills.MAGIC,99);expected=Native950MeleeFormulas.accuracy(99,0,0);
        check(Native950Hexes.spellAccuracy(p)==expected,"bare-handed explicit Magic uses its own boosted skill term");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));int staff=Native950CacheItems.definition(1381).getCSOpcode(3,0);
        check(staff>0&&Native950Hexes.spellAccuracy(p)==expected+staff,"verified staff supplies its Magic accuracy bonus");
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(45543));double penalty=Native950CacheItems.definition(45543).getCSOpcode(2870,0)/10.0*1.5;
        check(Native950Hexes.spellAccuracy(p)==Native950MeleeFormulas.accuracy(99,staff,penalty),"manual Magic applies the verified melee armour penalty");
        cast(f,NAME);double chance=Native950Hexes.spellChance(p,n);Native950Hexes.spellChance(p,n);
        check(chance<.01&&Native950Ingenuity.active(p),"explicit spell accuracy query never grants or consumes Ingenuity");
        int[] skills={Skills.ATTACK,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY,Skills.STRENGTH};int[] levels=new int[skills.length];for(int i=0;i<skills.length;i++)levels[i]=p.getSkills().getLevel(skills[i]);
        check(Native950MeleeWeaponSpecials.self(p,Native950MeleeWeaponSpecials.RAMPAGE),"real Rampage effect activates before the manual spell accuracy query");
        p.getSkills().set(Skills.MAGIC,99);check(Math.abs(Native950Hexes.spellChance(p,n)-chance*.9)<1e-12,"Rampage applies its independent ten-percent hit-chance penalty to explicit Magic");
        check(Native950Hexes.lands(p,n,true)&&Native950Ingenuity.active(p),"captured Ingenuity bypasses Rampage penalty while pure spell queries retain the entitlement");
        Native950MeleeWeaponSpecials.reset(p);for(int i=0;i<skills.length;i++)p.getSkills().set(skills[i],levels[i]);
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
    }
    private static void runes(Native950ProductionUiAcceptance.Fixture f,Native950Magic.Spell spell){int[] bill=spell.runes();for(int i=0;i<bill.length;i++)if(bill[i]>0)f.give(Native950Magic.RUNE_IDS[i],bill[i]);f.input.beginTick();f.drain();f.input.beginTick();}
    private static void onNpc(Native950ProductionUiAcceptance.Fixture f,int struct,NPC n){
        f.input.beginTick();ByteBuf b=Unpooled.buffer(13);b.writeByte((19+f.clientCipher.getAsInt())&255);b.writeShort(n.getIndex());b.writeMediumLE(0xFFFFFF);b.writeByte(0);b.writeShortLE(Native950MagicSkills11Acceptance.slot(struct));b.writeInt((1461<<16)|1);f.send(b);f.drain();
    }
    private static int cooldown(Player p){return Native950UtilityAbilities.remaining(p,Native950AbilityBook.byName(NAME));}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(f.player);f.drain();}}
}
