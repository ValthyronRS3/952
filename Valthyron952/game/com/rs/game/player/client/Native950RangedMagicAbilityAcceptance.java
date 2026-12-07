package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Disposable real-cache acceptance: encrypted native item/action-bar input and combat lifecycle. */
public final class Native950RangedMagicAbilityAcceptance {
    private static int checks,casts;
    private static final WorldTile ORIGIN=new WorldTile(3259,3235,0);
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}
    };
    private static void check(boolean result,String why){checks++;if(!result)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Ranged/Magic abilities: "+checks+" checks; "+casts+" encrypted action-bar casts, all 37 native rows, greater variants, damage sequencing, channel movement, Magma placement and quiver persistence.");System.exit(0);
    }
    private static void run(){
        Native950RangedMagicAbilityExpansion.verify();
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;check(((Native950QuestModule)Native950QuestRegistry.implementation(30)).devComplete(p)&&Native950QuestRegistry.status(p,30)==2,"Focused spell fixture has canonical Desert Treasure completion; genuine quest walkthrough is verified separately");Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
            NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            try{
                for(int skill:new int[]{Skills.RANGE,Skills.MAGIC,Skills.HITPOINTS,Skills.DEFENCE,Skills.AGILITY})f.level(skill,99);
                combat.attach(p);combat.register(npc);check(combat.supports(npc),"Diagnostic NPC supported");
                Native950Abilities.attach(p);Native950BuffBar.bootstrap(p);check(Native950BuffBar.mounted(p),"Verified native combat buff bars mounted");
                for(String key:new String[]{"deaths_swiftness","sunshine","shadow_tendrils","smoke_tendrils","corruption_shot","corruption_blast","golden_touch","magma_tempest","sanguine_offering"})Native950AbilityUnlocks.grant(p,key);
                f.give(556,10000);f.give(558,10000);f.give(554,10000);f.give(565,10000);
                p.getInterfaceManager().registerNativeOpen(1430,1477,71);
                Item quiver=quiver(f);
                int rows=0;
                for(Ability a:Native950AbilityBook.all())if(a.book==5||a.book==6){cast(f,combat,npc,a,quiver);rows++;}
                check(rows==37,"All 37 enum ability rows represented: "+rows);
                plantedFeet(f,combat,npc,quiver);
                for(String key:new String[]{"greater_ricochet","greater_chain","greater_concentrated_blast","greater_sonic_wave","greater_deaths_swiftness","greater_sunshine"})Native950AbilityUnlocks.grant(p,key);
                for(int[] row:new int[][]{{5,5},{6,4},{6,166},{6,165},{5,10},{6,164}})cast(f,combat,npc,Native950AbilityBook.byRow(row[0],row[1]),quiver);
                mobile(f,combat,npc,Native950AbilityBook.byRow(5,7),quiver,true);
                mobile(f,combat,npc,Native950AbilityBook.byRow(6,7),quiver,false);
                resourceGate(f,combat,npc,Native950AbilityBook.byRow(5,6),quiver);
                resourceGate(f,combat,npc,Native950AbilityBook.byRow(6,9),quiver);
                revolutionSelf(f,combat,npc,quiver);
                magicResourceGate(f,combat,npc,quiver);
                blastInfused(f,combat,npc,quiver);
                magicOffhand(f,combat,npc,quiver);
                sanguineOffering(f,combat,npc,quiver);
                imbueExclusions(f,combat,npc,quiver);
                windsSnapshot(f,combat,npc,quiver);
                greaterSunshineDamage(f,combat,npc,quiver);
                kerapacCombust(f,combat,npc,quiver);
                senntisten(f,combat,npc,quiver);
                enchantedGloves(f,combat,npc,quiver);
                concentratedNextAttack(f,combat,npc,quiver);
                dragonRider(f,combat,npc,quiver);
                chainCombustLifetime(f,combat,npc,quiver);
                statusBars(f,combat,npc,quiver);
                ringEnchantments(f);
                ringPassives(f,combat,npc,quiver);
                channelBars(f,combat,npc,quiver);
                smokeCloud(f,combat,npc,quiver);
                preciseChannels(f,combat,npc,quiver);
                coreCriticalPassives(f,combat,npc,quiver);
                reaverChannel(f,combat,npc,quiver);
                tumeken(f,combat,npc,quiver);
            }finally{combat.detach(p);World.removeNative950Npc(npc);}
        }
    }
    private static Item quiver(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;f.give(Native950PernixQuiver.NEW,1);
        String[] options=Native950CacheItems.definition(Native950PernixQuiver.NEW).inventoryOptions;int option=-1;
        for(int i=0;i<options.length;i++)if("Unlock".equals(options[i]))option=i+1;
        f.run(2);check(option>0,"Cache exposes quiver Unlock");f.button(Native950PernixQuiver.NEW,option);f.drain();
        check(f.amount(Native950PernixQuiver.NEW)==0&&f.amount(Native950PernixQuiver.USED)==1,"Encrypted Unlock produces used quiver");
        f.give(882,120);f.give(884,80);f.run(2);f.use(882,Native950PernixQuiver.USED);f.drain();f.run(2);f.use(884,Native950PernixQuiver.USED);f.drain();
        Item q=p.getInventory().getItem(f.slot(Native950PernixQuiver.USED));Native950PernixQuiver.Data d=Native950PernixQuiver.data(q);
        check(d.id(0)==882&&d.amount(0)==120&&d.id(1)==884&&d.amount(1)==80,"Encrypted Use fills both slots without loss");
        Native950ItemState before=Native950ItemState.capture(q);Item restored=Native950ItemState.decode(before.encode()).materialize(q.getId(),1);
        check(Native950ItemState.same(q,restored),"Quiver persistence preserves item identity and both stacks");
        p.getInventory().items.set(f.slot(q.getId()),null);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,restored);
        check(Native950PernixQuiver.select(p,1),"Select second restored stack");
        check(Native950PernixQuiver.consume(p,884),"Consume selected restored ammunition");
        restored=p.getEquipment().getItem(Equipment.SLOT_ARROWS);check(Native950PernixQuiver.data(restored).amount(1)==79,"Debit exactly one from selected stack");
        return Native950ItemState.copy(restored);
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a,Item q){
        Player p=f.player;c.stop(p);Native950Abilities.reset(p);p.setNextForceMovement(null);p.setLocation(ORIGIN);p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);
        p.setHitpoints(990);n.setHitpoints(50000);n.resetMasks();n.setLocation(new WorldTile(3258,3235,0));World.updateEntityRegion(n);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(a.book==5?841:58486));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);
        p.getEquipment().getItems().set(Equipment.SLOT_HAT,null);p.getEquipment().getItems().set(Equipment.SLOT_LEGS,null);
        p.getEquipment().getItems().set(Equipment.SLOT_AMULET,null);
        p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,Native950ItemState.copy(q));
        Native950Abilities.setAdrenaline(p,1000);Native950Magic.setAutocast(p,-1);
    }
    private static void assign(Native950ProductionUiAcceptance.Fixture f,Ability a){
        String name=a.kind==0?a.bookName()+" basic attack":a.name;
        String answer=Native950ActionBar.command(f.player,new String[]{"1",name});check(Native950ActionBar.ability(f.player,0)==a,"Assign "+name+": "+answer);
        f.nativeButton(1430,66,-1,-1);f.drain();casts++;
    }
    private static void cast(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a,Item q){
        reset(f,c,n,a,q);Player p=f.player;boolean selection=Native950AbilityExpansion.selection(a);
        if(!a.targetless&&!selection)check(c.attack(p,n)==null,"Encounter for "+a.name);
        check(Native950RangedMagicAbilityExpansion.refusal(p,a)==null,"No prerequisite refusal: "+a.name);int hp=n.getHitpoints();
        assign(f,a);
        if(selection){check(!Native950Abilities.globalBlocked(p),"Ground selection has no premature cost/GCD");check(Native950RangedMagicAbilityExpansion.consumeTile(p,new WorldTile(n)),"Ground selection consumed");check(Native950Abilities.globalBlocked(p),"Valid Magma tile starts GCD");for(int i=0;i<18;i++)effects(f,c,n);check(n.getHitpoints()<hp,"Targeted Magma field hit its occupant");}
        else if(!a.targetless){check(Native950OffensiveAbilities.pendingAbility(p)==a,"Queued "+a.name);for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++)step(f,c,n);check(!Native950OffensiveAbilities.pending(p),"Consumed "+a.name);
            if(Native950AbilityExpansion.basic(a)){
                check(n.getHitpoints()==hp,"Manual basic launches before its projectile impact: "+a.name);
                for(int i=0;i<8&&n.getHitpoints()==hp;i++)step(f,c,n);
                check(n.getHitpoints()<hp,"Manual basic deals damage at its scheduled impact: "+a.name);
            }else if(!Native950RangedMagicAbilityExpansion.suppressPrimaryHit(a))check(n.getHitpoints()<hp,"Immediate ability hit: "+a.name);
            for(int i=0;i<18;i++)effects(f,c,n);check(n.getHitpoints()<hp,"Ability damage without subsequent auto-attacks: "+a.name);
        }else if(a.row==17||a.row==18){check(Native950PernixQuiver.data(p.getEquipment().getItem(Equipment.SLOT_ARROWS)).selected==a.row-17,"Quiver ability selects actual slot");}
        else if(a.book==5&&a.row==3||a.book==6&&a.row==2){check(p.getNextNative950ForceMovement()!=null,"Collision-checked dash issued: "+a.name);}
        else if(a.book==6&&a.row==204)check(Native950RangedMagicAbilityExpansion.goldenTouch(p),"Golden Touch active");
        else if(a.book==5&&a.row==10||a.book==6&&a.row==164){step(f,c,n);check(Native950RangedMagicAbilityExpansion.multiplier(p,a,n)==1.5,"Damage boost begins on next tick: "+a.name);}
        else check(Native950OffensiveAbilities.remaining(p,a)>0,"Self ability cooldown: "+a.name);
        f.drain();System.out.println("  PASS "+a.book+":"+a.row+" "+a.name);
    }
    private static void mobile(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a,Item q,boolean mobile){
        reset(f,c,n,a,q);Player p=f.player;check(c.attack(p,n)==null,"Channel encounter");assign(f,a);
        for(int i=0;i<10&&Native950OffensiveAbilities.pending(p);i++)step(f,c,n);
        check(Native950RangedMagicAbilityExpansion.channelling(p),"Channel started: "+a.name);int hp=n.getHitpoints();
        c.walkAway(p);p.setLocation(new WorldTile(3260,3235,0));World.updateEntityRegion(p);
        check(Native950RangedMagicAbilityExpansion.channelling(p)==mobile,"Walking preserves only mobile channel: "+a.name);
        for(int i=0;i<10;i++)step(f,c,n);if(mobile)check(n.getHitpoints()<hp,"Mobile channel continues dealing damage");
    }
    private static void resourceGate(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a,Item q){
        reset(f,c,n,a,q);Player p=f.player;check(c.attack(p,n)==null,"Resource gate encounter");Native950Abilities.setAdrenaline(p,a.cost-1);assign(f,a);
        check(!Native950OffensiveAbilities.pending(p)&&Native950Abilities.adrenaline(p)==a.cost-1,"Insufficient adrenaline refuses without spending: "+a.name);
        Native950Abilities.setAdrenaline(p,a.cost);assign(f,a);check(Native950OffensiveAbilities.pendingAbility(p)==a,"Exact cost accepted: "+a.name);
    }
    private static void revolutionSelf(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability sunshine=Native950AbilityBook.byRow(6,164);reset(f,c,n,sunshine,q);Player p=f.player;
        Native950ActionBar.command(p,new String[]{"1","Sunshine"});Native950ActionBar.command(p,new String[]{"revo","1","ultimate"});Native950ActionBar.command(p,new String[]{"mode","revolution"});
        check(c.attack(p,n)==null,"Revolution self-buff encounter");int hp=n.getHitpoints();
        for(int i=0;i<8&&Native950OffensiveAbilities.remaining(p,sunshine)==0;i++)step(f,c,n);
        check(Native950OffensiveAbilities.remaining(p,sunshine)>0,"Revolution selected Sunshine");
        check(Native950Abilities.globalBlocked(p)&&Native950Abilities.adrenaline(p)==0,"Revolution ultimate spends 100% without a same-tick basic attack refund");
        check(n.getHitpoints()==hp,"Revolution self-buff does not also hit with an ordinary attack");
        step(f,c,n);step(f,c,n);check(n.getHitpoints()==hp,"No ordinary hit during the self-buff global cooldown");
        Native950ActionBar.command(p,new String[]{"mode","full"});
    }
    private static void magicResourceGate(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        reset(f,c,n,Native950AbilityBook.byRow(6,9),q);Player p=f.player;check(c.attack(p,n)==null,"Start Magic encounter with runes");
        int slot=f.slot(556);p.getInventory().items.set(slot,null);Native950Abilities.setAdrenaline(p,0);int hp=n.getHitpoints();
        check(Native950Magic.selected(p)!=null,"Autocast selection survives running out of runes");
        // The deterministic .5 roll does not consume runes; it must still REQUIRE them.
        for(int i=0;i<8;i++)step(f,c,n);
        check(n.getHitpoints()==hp&&Native950Abilities.adrenaline(p)==0,"Zero-rune Magic basic attacks cannot hit or grant adrenaline on a conservation roll");
        f.give(556,10000);
    }
    private static void blastInfused(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability wild=Native950AbilityBook.byRow(6,9);reset(f,c,n,wild,q);Player p=f.player;p.getEquipment().getItems().set(Equipment.SLOT_FEET,new Item(48085));
        check(c.attack(p,n)==null,"Blast diffusion boots encounter");assign(f,wild);
        for(int i=0;i<10&&Native950OffensiveAbilities.pending(p);i++)step(f,c,n);
        check(Native950RangedMagicAbilityExpansion.basicWindowBonus(p,Native950CombatStyles.MAGIC)==8,"Wild Magic grants +8% basic Magic window");
        check(Native950RangedMagicAbilityExpansion.basicWindowBonus(p,Native950CombatStyles.RANGED)==0,"Blast Infused does not affect Ranged");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,98,118,1,l.prayer,ROLLS.round());int hp=n.getHitpoints();
        for(int i=0;i<5&&n.getHitpoints()==hp;i++)step(f,c,n);
        check(hp-n.getHitpoints()==expected,"Automatic Magic basic attack actually uses Blast Infused damage");p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);
    }
    private static void magicOffhand(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        reset(f,c,n,Native950AbilityBook.byRow(6,9),q);Player p=f.player;
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(25654));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        Native950AbilityLoadout single=c.abilityLoadout(p,n);check(single!=null,"Virtus wand resolves");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(25664));Native950AbilityLoadout dual=c.abilityLoadout(p,n);
        check(dual!=null&&dual.dualWield&&dual.base>single.base,"Actual-cache Virtus book adds off-hand ability damage");
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(13858));Native950AbilityLoadout robed=c.abilityLoadout(p,n);
        check(robed!=null&&robed.base>dual.base,"Actual-cache Zuriel robe Magic bonus adds ability damage");
    }
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a){
        assign(f,a);for(int i=0;i<12&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n);
        check(!Native950OffensiveAbilities.pending(f.player),"Resolved regression cast: "+a.name);
    }
    private static void sanguineOffering(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability a=Native950AbilityBook.byRow(6,265),runic=Native950AbilityBook.byRow(6,1);reset(f,c,n,a,q);Player p=f.player;
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);Native950OffensiveAbilities.setCooldown(p,runic,50);
        Native950Abilities.startGlobal(p);Native950Abilities.tick(p);Native950Abilities.tick(p);
        Native950Abilities.setAdrenaline(p,450);assign(f,a);
        check(p.getHitpoints()==594,"Sanguine offering sacrifices exactly 40% of base 990 HP while unarmed");
        check(Native950OffensiveAbilities.remaining(p,runic)==0,"Sanguine offering resets Runic Charge cooldown");
        check(Native950OffensiveAbilities.remaining(p,a)==150,"Sanguine offering starts its own 90-second cooldown");
        check(Native950Abilities.adrenaline(p)==450,"Sanguine offering neither spends nor generates adrenaline");
        check(p.getNextAnimation()==null,"Sanguine offering has no invented animation");
        Native950Abilities.tick(p);check(!Native950Abilities.globalBlocked(p),"Sanguine offering can cast during GCD without extending it");
        assign(f,a);check(p.getHitpoints()==594,"Sanguine offering cannot bypass its own cooldown");
    }
    private static void imbueExclusions(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability corruption=Native950AbilityBook.byRow(5,13);reset(f,c,n,corruption,q);Player p=f.player;
        check(c.attack(p,n)==null,"Imbue corruption encounter");Native950RangedMagicAbilityExpansion.self(p,Native950AbilityBook.byRow(5,19));
        Native950Abilities.setAdrenaline(p,500);use(f,c,n,corruption);
        for(int i=0;i<9;i++)effects(f,c,n);
        check(Native950Abilities.adrenaline(p)==300,"All five Corruption Shot ticks are excluded from Imbue adrenaline");
        Ability tendrils=Native950AbilityBook.byRow(5,12);reset(f,c,n,tendrils,q);check(c.attack(p,n)==null,"Imbue tendrils encounter");
        Native950RangedMagicAbilityExpansion.self(p,Native950AbilityBook.byRow(5,19));Native950Abilities.setAdrenaline(p,0);
        long shadowStart=Native950Abilities.clock(p);
        use(f,c,n,tendrils);check(Native950Abilities.adrenaline(p)==50,"Shadow Tendrils grants adrenaline for its target hit, never self-damage");
        check(Native950RangedMagicAbilityExpansion.effectTicks(p,"shadows")==56-(Native950Abilities.clock(p)-shadowStart),"Shadow Tendrils still extends Shadow Imbued by six ticks");
    }
    private static void windsSnapshot(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability gale=Native950AbilityBook.byRow(5,11),snipe=Native950AbilityBook.byRow(5,4);reset(f,c,n,gale,q);Player p=f.player;
        check(c.attack(p,n)==null,"Searing Winds encounter");use(f,c,n,gale);
        for(int i=0;i<9;i++)effects(f,c,n);check(Native950RangedMagicAbilityExpansion.effectTicks(p,"gales")==1,"One tick remains before Snipe cast");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=n.getHitpoints();use(f,c,n,snipe);
        check(n.getHitpoints()==hp,"Snipe does not hit during its cast");
        check(Native950RangedMagicAbilityExpansion.effectTicks(p,"gales")==0,"Snipe was cast exactly on Searing Winds expiry");
        for(int i=0;i<3;i++)effects(f,c,n);
        int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,300,360,1,l.prayer,ROLLS.round())+(int)Math.floor(l.base*.2/10);
        check(hp-n.getHitpoints()==expected,"Delayed Snipe retains the cast-time Searing Winds damage: "+(hp-n.getHitpoints())+" / "+expected);
    }
    private static void greaterSunshineDamage(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability a=Native950AbilityBook.byRow(6,164);reset(f,c,n,a,q);Player p=f.player;check(c.attack(p,n)==null,"Greater Sunshine encounter");
        double base=c.weaponLoadout(p).base;int hp=n.getHitpoints();assign(f,a);
        for(int i=0;i<3;i++)effects(f,c,n);
        check(hp-n.getHitpoints()==Native950CombatUnits.engine(base*.15,ROLLS.round()),"Greater Sunshine retains its three-tick damage effect");
    }
    private static void kerapacCombust(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability breath=Native950AbilityBook.byRow(6,6),combust=Native950AbilityBook.byRow(6,5);reset(f,c,n,breath,q);Player p=f.player;
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(51767));check(c.attack(p,n)==null,"Kerapac wrist wraps encounter");
        use(f,c,n,breath);for(int i=0;i<2;i++)effects(f,c,n);
        double base=c.abilityLoadout(p,n).base;int hp=n.getHitpoints();use(f,c,n,combust);
        int per=Native950CombatUnits.engine(base*.3*1.25,ROLLS.round());
        check(hp-n.getHitpoints()==10*per,"Dragon Breath then Combust deals all ten boosted hits on the cast tick");
        check(Native950RangedMagicAbilityExpansion.countDoTs(p)==0,"Instant Combust leaves no duplicate scheduled hits");
        reset(f,c,n,combust,q);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(52036));
        check(c.attack(p,n)==null,"Enhanced Kerapac reverse-order encounter");use(f,c,n,combust);
        for(int i=0;i<2;i++)effects(f,c,n);use(f,c,n,breath);hp=n.getHitpoints();
        effects(f,c,n);effects(f,c,n);check(n.getHitpoints()==hp,"Reverse-order Combust waits for its next scheduled tick");
        effects(f,c,n);check(n.getHitpoints()<hp&&Native950RangedMagicAbilityExpansion.countDoTs(p)==0,"Enhanced wraps accelerate the remaining Combust hits exactly once");
    }
    private static void spell(Native950ProductionUiAcceptance.Fixture f,int id){
        Native950MagicBooks.setBook(f.player,Native950MagicBooks.ANCIENT);check(Native950Magic.setAutocast(f.player,id),"Select Senntisten spell "+id);
        check(Native950Magic.selected(f.player)!=null&&Native950Magic.selected(f.player).struct==id,"Selected spell passes real level/book/quest checks "+id);
    }
    private static void senntisten(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability chain=Native950AbilityBook.byRow(6,4),wild=Native950AbilityBook.byRow(6,9),conc=Native950AbilityBook.byRow(6,166),combust=Native950AbilityBook.byRow(6,5),tsunami=Native950AbilityBook.byRow(6,10);
        Player p=f.player;f.give(555,10000);f.give(566,10000);
        reset(f,c,n,chain,q);spell(f,44947);check(c.attack(p,n)==null,"Exsanguinate encounter");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=n.getHitpoints();use(f,c,n,chain);
        int expected=Native950OffensiveAbilities.hit(l.base*1.01,l.chance,.5,.5,.1,l.critLevel,80,100,1,l.prayer,ROLLS.round());
        check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==1,"Chain generates one Blood Tithe stack");
        check(hp-n.getHitpoints()==expected,"The generating basic ability benefits from the new Blood Tithe stack");
        for(int i=0;i<3;i++)effects(f,c,n);use(f,c,n,wild);
        check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==2,"Two-hit Wild Magic generates only one Blood Tithe stack");
        for(int i=0;i<3;i++)effects(f,c,n);use(f,c,n,conc);effects(f,c,n);effects(f,c,n);effects(f,c,n);
        check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==5,"Concentrated Blast adds a stack for each of its three channel hits");
        check(p.getVarsManager().getValue(Native950BuffBar.BLOOD_TITHE_VARP)==5&&Native950BuffBar.shown(p,Native950BuffBar.BLOOD_TITHE)>0,"Blood Tithe publishes its real native counter and timer");
        effects(f,c,n);use(f,c,n,combust);check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==6,"Combust generates one Blood Tithe stack");
        for(int i=0;i<27;i++)effects(f,c,n);check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==6,"Nine continuation burn ticks never add or refresh Blood Tithe");
        Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);Native950Magic.setAutocast(p,-1);
        check(Native950RangedMagicAbilityExpansion.bloodTitheMultiplier(p,Native950CombatStyles.MAGIC)==1.06,"Blood Tithe survives switching spells");
        for(int i=0;i<7;i++)effects(f,c,n);check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==0,"Blood Tithe expires exactly 34 ticks after its last ability cast");
        check(p.getVarsManager().getValue(Native950BuffBar.BLOOD_TITHE_VARP)==0&&Native950BuffBar.shown(p,Native950BuffBar.BLOOD_TITHE)<0,"Blood Tithe expiry clears native counter and icon");
        reset(f,c,n,chain,q);spell(f,44947);check(c.attack(p,n)==null,"Exsanguinate ordinary basic encounter");
        for(int i=0;i<10&&Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==0;i++)step(f,c,n);
        check(Native950RangedMagicAbilityExpansion.bloodTitheStacks(p)==1,"Ordinary Magic basic attacks also generate exactly one stack");
        reset(f,c,n,wild,q);spell(f,44950);check(c.attack(p,n)==null,"Incite Fear encounter");use(f,c,n,wild);
        check(Native950RangedMagicAbilityExpansion.glacialStacks(p)==1,"Two-hit Wild Magic adds only one Glacial Embrace stack");
        for(int i=0;i<3;i++)effects(f,c,n);use(f,c,n,conc);effects(f,c,n);effects(f,c,n);effects(f,c,n);
        check(Native950RangedMagicAbilityExpansion.glacialStacks(p)==4,"Channelled Magic hits build Glacial Embrace individually");
        effects(f,c,n);Native950Abilities.setAdrenaline(p,520);hp=n.getHitpoints();l=c.abilityLoadout(p,n);
        use(f,c,n,tsunami);
        check(Native950Abilities.adrenaline(p)==0,"Tsunami's four pre-cast stacks consistently require and spend 52% adrenaline");
        check(Native950RangedMagicAbilityExpansion.glacialStacks(p)==5,"Tsunami adds the fifth stack without consuming prior stacks");
        check(p.getVarsManager().getValue(Native950BuffBar.GLACIAL_VARP)==5&&Native950BuffBar.shown(p,Native950BuffBar.TSUNAMI)>0,"Incite Fear stack and Tsunami status reflect actual cast");
        check(Native950RangedMagicAbilityExpansion.cost(p,tsunami)==400,"Five Glacial Embrace stacks reduce Tsunami to 40%");
        int tsunamiHit=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,225,275,1,l.prayer,ROLLS.round());
        int frost=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,10,50,1,l.prayer,ROLLS.round());
        check(hp-n.getHitpoints()==tsunamiHit+frost,"The fifth stack triggers exactly one 10-50% Frost Surge on the primary target");
        for(int i=0;i<3;i++)effects(f,c,n);Ability impact=Native950AbilityBook.byRow(6,3);hp=n.getHitpoints();use(f,c,n,impact);
        int impactHit=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,65,75,1,l.prayer,ROLLS.round());
        check(hp-n.getHitpoints()==impactHit,"Frost Surge cannot trigger again during its 20-tick cooldown");
        check(Native950RangedMagicAbilityExpansion.glacialStacks(p)==5,"Glacial Embrace is capped at five stacks");
        Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);Native950Magic.setAutocast(p,-1);
        check(Native950RangedMagicAbilityExpansion.cost(p,tsunami)==400,"Tsunami retains its stack discount after switching spells");
        for(int i=0;i<34;i++)effects(f,c,n);check(Native950RangedMagicAbilityExpansion.cost(p,tsunami)==1000,"Expired Glacial Embrace restores full Tsunami cost");
        reset(f,c,n,chain,q);
    }
    private static void plantedFeet(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability swiftness=Native950AbilityBook.byRow(5,10);reset(f,c,n,swiftness,q);Player p=f.player;
        Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950InventionPerksAcceptance.augmented(20171,0,new int[]{Native950InventionPerks.PLANTED_FEET,1}));
        check(Native950InventionPerks.rank(p,Native950InventionPerks.PLANTED_FEET)==1,"A real powered augmented bow supplies Planted Feet");
        assign(f,swiftness);for(int i=0;i<51;i++)effects(f,c,n);
        check(Native950RangedMagicAbilityExpansion.basicMultiplier(p,Native950CombatStyles.RANGED,n)==1.5,"Planted Feet extends ordinary Death's Swiftness beyond tick 50");
        for(int i=0;i<12;i++)effects(f,c,n);
        check(Native950RangedMagicAbilityExpansion.basicMultiplier(p,Native950CombatStyles.RANGED,n)==1,"Planted Feet Death's Swiftness expires at tick 63");
    }
    private static void enchantedGloves(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability breath=Native950AbilityBook.byRow(6,6),combust=Native950AbilityBook.byRow(6,5),snipe=Native950AbilityBook.byRow(5,4);Player p=f.player;
        Native950AbilityUnlocks.grant(p,"enchantment_of_flames");Native950AbilityUnlocks.grant(p,"enchantment_of_dread");
        for(boolean ready:new boolean[]{false,true}){
            reset(f,c,n,breath,q);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(52036));
            if(ready)for(int i=0;i<16;i++)effects(f,c,n);
            check(c.attack(p,n)==null,"Flames enchantment encounter");use(f,c,n,breath);effects(f,c,n);effects(f,c,n);
            double base=c.abilityLoadout(p,n).base;int hp=n.getHitpoints();use(f,c,n,combust);
            int expected=10*Native950CombatUnits.engine(base*.3*(ready?1.4:1.25),ROLLS.round());
            check(hp-n.getHitpoints()==expected,"Flames enchantment requires continuous 15-tick wear: ready="+ready);
        }
        for(int scenario=0;scenario<3;scenario++){
            reset(f,c,n,snipe,q);p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(52032));
            if(scenario>0)for(int i=0;i<16;i++)effects(f,c,n);
            check(c.attack(p,n)==null,"Dread enchantment encounter");Native950AbilityLoadout l=c.abilityLoadout(p,n);use(f,c,n,snipe);
            n.setNextFaceEntity(scenario==1?p:null);int hp=n.getHitpoints();for(int i=0;i<3;i++)effects(f,c,n);
            double chance=Math.min(1,l.chance+.25);int expected=Native950OffensiveAbilities.hit(l.base,chance,.5,.5,.1,l.critLevel,300,360,1,l.prayer,ROLLS.round());
            if(scenario==2)expected+=Native950OffensiveAbilities.hit(l.base,chance,.5,.5,.1,l.critLevel,150,180,1,l.prayer,ROLLS.round());
            check(hp-n.getHitpoints()==expected,"Dread adds one half-damage Snipe only after 15 ticks and while flanking: scenario="+scenario);
        }
        reset(f,c,n,combust,q);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950InventionPerksAcceptance.augmented(15486,0,new int[]{Native950InventionPerks.LUNGING,4}));
        check(c.attack(p,n)==null,"Lunging Combust encounter");double base=c.abilityLoadout(p,n).base;int hp=n.getHitpoints();use(f,c,n,combust);
        check(hp-n.getHitpoints()==Native950CombatUnits.engine(base*.3*1.22,ROLLS.round()),"Powered Lunging 4 increases Combust's base damage by 22% without damage prayers");
        reset(f,c,n,combust,q);
    }
    private static void dragonRider(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability breath=Native950AbilityBook.byRow(6,6);Player p=f.player;
        reset(f,c,n,breath,q);p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(30929));
        check(c.attack(p,n)==null,"Dragon Rider damage encounter");Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=n.getHitpoints();
        use(f,c,n,breath);
        int direct=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.1,l.critLevel,110,130,1,l.prayer*1.1,ROLLS.round());
        check(hp-n.getHitpoints()==direct,"Dragon Rider adds its advertised 10% Dragon Breath damage on a non-proc roll");
        for(int i=0;i<5;i++)effects(f,c,n);
        check(hp-n.getHitpoints()==direct,"A non-proc Dragon Breath leaves no passive burn");

        Native950MeleeCombat.Rolls proc=new Native950MeleeCombat.Rolls(){
            public boolean accurate(long a,long d){return true;}public int damage(int maximum){return 0;}public double unit(){return .05;}
        };
        reset(f,c,n,breath,q);p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(30929));
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(51767));
        check(c.attack(p,n)==null,"Dragon Rider independent-burn encounter");l=c.abilityLoadout(p,n);hp=n.getHitpoints();
        c.rollsForTest(proc);
        try {use(f,c,n,breath);} finally {c.rollsForTest(ROLLS);}
        direct=Native950OffensiveAbilities.hit(l.base,l.chance,.05,.05,.1,l.critLevel,110,130,1,l.prayer*1.1,proc.round());
        int burn=Native950CombatUnits.engine(l.base*.11*Native950MeleeFormulas.damagePotential(l.chance),proc.round());
        check(hp-n.getHitpoints()==direct+burn,"Dragon Rider burn applies one fixed 11% hit on the Dragon Breath tick");
        effects(f,c,n);check(hp-n.getHitpoints()==direct+burn,"Dragon Rider burn waits two ticks even while Kerapac wraps are worn");
        effects(f,c,n);check(hp-n.getHitpoints()==direct+2*burn,"Dragon Rider second burn lands exactly two ticks later");
        effects(f,c,n);effects(f,c,n);check(hp-n.getHitpoints()==direct+3*burn,"Dragon Rider third burn completes exactly four ticks after activation");
        for(int i=0;i<5;i++)effects(f,c,n);
        check(hp-n.getHitpoints()==direct+3*burn,"Dragon Rider burn stops after three hits without becoming a ten-hit Combust");
    }

    private static void chainCombustLifetime(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability chain=Native950AbilityBook.byRow(6,4),combust=Native950AbilityBook.byRow(6,5);Player p=f.player;
        reset(f,c,n,chain,q);
        WorldTile tile=new WorldTile(n.getX(),n.getY()+2,n.getPlane());
        if(!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1))tile=new WorldTile(n.getX()+2,n.getY(),n.getPlane());
        NPC other=NPC.createNative950(12353,tile,1);World.addNative950Npc(other);World.updateEntityRegion(other);c.register(other);other.setHitpoints(50000);
        try {
            check(c.supports(other),"Chain secondary diagnostic NPC registered");
            check(c.attack(p,n)==null,"Chain Combust lifetime encounter");use(f,c,n,chain);effects(f,c,n);effects(f,c,n);
            Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=other.getHitpoints();use(f,c,n,combust);
            int per=Native950CombatUnits.engine(l.base*.3*Native950MeleeFormulas.damagePotential(l.chance),ROLLS.round());
            check(hp-other.getHitpoints()==per,"Chain passes the first Combust tick at full damage");
            for(int i=0;i<27;i++)effects(f,c,n);
            check(hp-other.getHitpoints()==10*per,"Chain passes all ten Combust ticks even after its six-second application window expires");
        } finally {World.removeNative950Npc(other);}
    }

    /** Runic Greater Concentrated Blast gives +51% to the next attack, not all Asphyxiate hits. */
    private static void concentratedNextAttack(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability concentrated=Native950AbilityBook.byRow(6,166),asphyxiate=Native950AbilityBook.byRow(6,7);
        reset(f,c,n,concentrated,q);Player p=f.player;
        check(c.attack(p,n)==null,"Concentrated next-attack encounter");
        assign(f,Native950AbilityBook.byRow(6,1));use(f,c,n,concentrated);
        effects(f,c,n);effects(f,c,n);effects(f,c,n);
        check(Math.abs(Native950RangedMagicAbilityExpansion.criticalBonus(p,asphyxiate)-.51)<.000001,"Runic Greater Concentrated Blast stacks its advertised 51% next-attack chance");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=n.getHitpoints();use(f,c,n,asphyxiate);
        check(n.getHitpoints()==hp,"Asphyxiate cannot land its first attack on cast tick0");effects(f,c,n);
        int critical=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.61,l.critLevel,120,140,1,l.prayer,ROLLS.round());
        int ordinary=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.10,l.critLevel,120,140,1,l.prayer,ROLLS.round());
        check(critical>ordinary&&hp-n.getHitpoints()==critical,"The first Asphyxiate attack receives the consumed critical chance");
        for(int attack=1;attack<4;attack++){
            hp=n.getHitpoints();effects(f,c,n);effects(f,c,n);
            check(hp-n.getHitpoints()==ordinary,"Later Asphyxiate attack "+attack+" does not reuse the consumed Concentrated Blast bonus");
        }
        check(!Native950RangedMagicAbilityExpansion.channelling(p),"Asphyxiate finishes after all four attacks");
    }
    private static void effects(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();Native950AbilityExpansion.tick(f.player,c,ROLLS);f.drain();}
    /** Authored nine-tick charging, exact item identities, and cast-stable Asphyxiate shape. */
    private static void tumeken(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Player p=f.player;Ability asphyxiate=Native950AbilityBook.byRow(6,7),sunshine=Native950AbilityBook.byRow(6,164);
        reset(f,c,n,asphyxiate,q);equipTumeken(p,5);Native950RangedMagicEquipment.tick(p);
        for(int i=0;i<8;i++)effects(f,c,n);
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==0,"Tumeken cannot activate before its authored nine-tick charge");
        effects(f,c,n);check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==5,"All five continuously worn Tumeken pieces activate exactly on tick9");
        check(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.MAGIC)==0,"Charged Tumeken has no critical bonus outside Sunshine");
        assign(f,sunshine);effects(f,c,n);
        check(Math.abs(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.MAGIC)-.075)<1e-9,"Five charged pieces grant exactly7.5% critical chance inside Sunshine");
        check(Math.abs(Native950OffensiveAbilities.basicCritChance(p,Native950CombatStyles.MAGIC,n)-.175)<1e-9,"Magic basic attacks include Tumeken's Sunshine critical chance exactly once");
        p.setLocation(new WorldTile(ORIGIN.getX()+5,ORIGIN.getY(),ORIGIN.getPlane()));
        check(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.MAGIC)==0,"Leaving Sunshine immediately removes the conditional Tumeken critical chance");
        p.setLocation(ORIGIN);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(59344));
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==4,"Replacing an item with another identical hat restarts only that piece's charge");
        for(int i=0;i<8;i++)effects(f,c,n);check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==4,"Replacement hat remains uncharged through tick8");
        effects(f,c,n);check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==5,"Replacement hat charges on its own ninth tick");
        p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(59344,2));
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(59338));
        p.getEquipment().getItems().set(Equipment.SLOT_LEGS,new Item(59349));
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(59343));
        for(int i=0;i<10;i++)effects(f,c,n);
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==1,"Stacked, forged augmented, uncharged and noted armour cannot contribute to the set");
        Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,Native950InventionPerksAcceptance.augmented(59336,0));Native950RangedMagicEquipment.tick(p);
        for(int i=0;i<9;i++)effects(f,c,n);
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==2,"A legitimate powered augmented body contributes after its own charge period");
        Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,0).encode());
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==1,"An exhausted charge pack immediately removes augmented armour's set contribution");
        for(boolean removeFourth:new boolean[]{false,true}){
            reset(f,c,n,asphyxiate,q);equipTumeken(p,5);Native950RangedMagicEquipment.tick(p);
            for(int i=0;i<9;i++)effects(f,c,n);
            check(c.attack(p,n)==null,"Charged Tumeken Asphyxiate encounter");Native950AbilityLoadout l=c.abilityLoadout(p,n);
            int hp=n.getHitpoints();use(f,c,n,asphyxiate);check(n.getHitpoints()==hp,"Eight-hit Asphyxiate still has no cast-tick impact");
            int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.10,l.critLevel,72,84,1,l.prayer,ROLLS.round(),0,l.precise);
            for(int tick=1;tick<=8;tick++){
                if(removeFourth&&tick==2){p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);}
                hp=n.getHitpoints();effects(f,c,n);
                check(hp-n.getHitpoints()==expected&&n.getNextHits().size()==1,"Accepted eight-hit Asphyxiate keeps72-84% damage on tick"+tick+", remove fourth="+removeFourth);
            }
            check(!Native950RangedMagicAbilityExpansion.channelling(p),"Tumeken Asphyxiate finishes after eight consecutive impacts");
            check(Native950RangedMagicAbilityExpansion.effectTicks(p,"might")== (removeFourth?6:15),"Channelled Might duration uses the charged set still equipped on completion");
            check(Math.abs(Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,Native950CombatStyles.MAGIC)-(removeFourth?.15:.35))<1e-9,"Channelled Might gains35% only while five charged pieces remain equipped");
        }
        // Three pieces are charged; a fourth is eight ticks old when the cast is accepted.
        reset(f,c,n,asphyxiate,q);equipTumeken(p,3);Native950RangedMagicEquipment.tick(p);
        for(int i=0;i<3;i++)effects(f,c,n);
        p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(59342));Native950RangedMagicEquipment.tick(p);
        for(int i=0;i<7;i++)effects(f,c,n);
        check(c.attack(p,n)==null,"Asphyxiate charging-boundary encounter");Native950AbilityLoadout l=c.abilityLoadout(p,n);use(f,c,n,asphyxiate);
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==3,"Fourth piece is still charging at actual cast acceptance");
        int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.10,l.critLevel,120,140,1,l.prayer,ROLLS.round(),0,l.precise);
        for(int tick=1;tick<=7;tick++){
            int hp=n.getHitpoints();effects(f,c,n);
            check(hp-n.getHitpoints()==((tick&1)==1?expected:0),"Newly charged fourth piece cannot reshape an accepted four-hit Asphyxiate on tick"+tick);
        }
        check(Native950RangedMagicEquipment.chargedTumekenPieces(p)==4&&!Native950RangedMagicAbilityExpansion.channelling(p),"Fourth piece charges during the ordinary channel without extending it");
        reset(f,c,n,asphyxiate,q);
    }
    private static void equipTumeken(Player p,int pieces){
        int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
        int[] ids={59344,59336,59346,59342,59340};for(int i=0;i<pieces;i++)p.getEquipment().getItems().set(slots[i],new Item(ids[i]));
    }
    /** Ring chance is included once, and later channel rolls use the currently worn ring. */
    private static void reaverChannel(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Player p=f.player;Ability a=Native950AbilityBook.byRow(6,7);
        try{
            for(double pinned:new double[]{.14,.18}){
                reset(f,c,n,a,q);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(Native950CombatRings.REAVER));
                Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){
                    public boolean accurate(long attack,long defence){return true;}public int damage(int maximum){return 0;}public double unit(){return pinned;}
                };
                c.rollsForTest(rolls);check(c.attack(p,n)==null,"Reaver channel encounter");use(f,c,n,a);
                for(int tick=1;tick<=5;tick++){
                    if(tick==4)p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
                    p.resetMasks();n.resetMasks();Native950Abilities.tick(p);c.beforeMovement();Native950AbilityExpansion.tick(p,c,rolls);f.drain();
                    if((tick&1)==1)check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit()==(tick<4&&pinned<.15),
                            "Reaver contributes exactly five critical percentage points on channel tick"+tick+" roll"+pinned);
                }
            }
        }finally{c.rollsForTest(ROLLS);p.getEquipment().getItems().set(Equipment.SLOT_RING,null);reset(f,c,n,a,q);}
    }
    /** Resolving another player's gear between channel impacts cannot overwrite this cast's perk. */
    private static void preciseChannels(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Player p=f.player;Ability asphyxiate=Native950AbilityBook.byRow(6,7);
        io.netty.channel.embedded.EmbeddedChannel channel=new io.netty.channel.embedded.EmbeddedChannel();
        Player other=Player.createNative950("foreign-precise",ORIGIN,channel);other.setActive(true);
        for(int skill:new int[]{Skills.MAGIC,Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE}){other.getSkills().setXpWithoutRefresh(skill,13034431);other.getSkills().setLevelWithoutRefresh(skill,99);}
        try{
            for(boolean powered:new boolean[]{true,false}){
                reset(f,c,n,asphyxiate,q);
                Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Native950ChargePack.close(other);Native950FeatureState.put(other,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Item augmented=Native950InventionPerksAcceptance.augmented(15486,0,new int[]{Native950InventionPerks.PRECISE,6});
                p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,powered?augmented:new Item(15486));
                other.getEquipment().getItems().set(Equipment.SLOT_WEAPON,powered?new Item(15486):augmented);
                check(c.attack(p,n)==null,"Precise channel encounter");Native950AbilityLoadout own=c.abilityLoadout(p,n);
                check(Math.abs(own.precise-(powered?.09:0))<1e-9,"Own loadout snapshots powered Precise6 only");
                int hp=n.getHitpoints();use(f,c,n,asphyxiate);
                check(n.getHitpoints()==hp,"Precise Asphyxiate retains cast-tick delay");
                // Wiki37188208: +1.5% of maximum per rank to minimum only; roll=.5, no critical.
                double percent=130+140*own.precise*.5;
                int expected=Native950CombatUnits.engine(own.base*percent/100*Native950MeleeFormulas.damagePotential(own.chance)*own.prayer,ROLLS.round());
                for(int hit=0;hit<4;hit++){
                    Native950AbilityLoadout foreign=Native950AbilityLoadout.of(other,c.loadouts.get(other),n.getNative950CombatProfile());
                    check(Math.abs(foreign.precise-(powered?0:.09))<1e-9,"Interleaved player has opposite Precise state");
                    hp=n.getHitpoints();effects(f,c,n);if(hit>0)effects(f,c,n);
                    check(hp-n.getHitpoints()==expected,"Asphyxiate hit"+hit+" keeps caster Precise after foreign loadout resolution, powered="+powered);
                }
            }
        }finally{Native950ChargePack.close(other);channel.finishAndReleaseAll();reset(f,c,n,asphyxiate,q);}
    }
    private static boolean packet(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;}
    private static void ringEnchantments(Native950ProductionUiAcceptance.Fixture f){
        int[] ids={53369,53371};String[] keys={"enchantment_of_metaphysics","enchantment_of_shadows"};
        for(int i=0;i<ids.length;i++){
            int id=ids[i];f.give(id,2);f.run(2);f.button(id,1);f.response(1189,20);f.response(1188,13);
            check(!Native950AbilityUnlocks.has(f.player,keys[i])&&f.amount(id)==2,"Declining ring enchantment preserves both copies and progression");
            f.run(2);f.button(id,1);f.response(1189,20);f.response(1188,8);f.drain();
            check(Native950AbilityUnlocks.has(f.player,keys[i])&&f.amount(id)==1,"Native Imbue permanently saves ring enchantment and consumes exactly one copy");
            f.run(2);f.button(id,1);f.response(1189,20);f.drain();
            check(f.amount(id)==1,"Duplicate ring Imbue preserves its item");
        }
    }
    private static void ringPassives(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Player p=f.player;Ability asphyxiate=Native950AbilityBook.byRow(6,7),smoke=Native950AbilityBook.byRow(6,169);
        Native950MeleeCombat.Rolls ringRolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .2;}};
        reset(f,c,n,asphyxiate,q);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51467));
        check(c.attack(p,n)==null,"Channeller ring encounter");Native950AbilityLoadout l=c.abilityLoadout(p,n);c.rollsForTest(ringRolls);
        try {
            int hp=n.getHitpoints();use(f,c,n,asphyxiate);
            check(n.getHitpoints()==hp&&n.getNextHits().isEmpty(),"Channeller rolls do not publish damage or hitsplats on cast tick0");ringEffects(f,c,n,ringRolls);
            int ordinary=Native950OffensiveAbilities.hit(l.base,l.chance,.2,.2,.14,l.critLevel,120,140,1,l.prayer,ringRolls.round());
            check(hp-n.getHitpoints()==ordinary,"Channeller first attack starts at4 percentage points");
            check(n.getNextHits().size()==1&&!n.getNextHits().get(0).isCriticalHit(),"First ordinary channel attack keeps its ordinary hitsplat");
            for(int hit=1;hit<4;hit++){
                hp=n.getHitpoints();for(int tick=0;tick<2;tick++)ringEffects(f,c,n,ringRolls);
                int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.2,.2,.1+.04*(hit+1),l.critLevel,120,140,1,l.prayer,ringRolls.round());
                check(hp-n.getHitpoints()==expected,"Channeller attack"+(hit+1)+" adds4 percentage points per actual channel attack");
                check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit()==(hit>=2),"Every channel attack publishes its own critical roll in the hitsplat");
                if(hit>=2)check(expected>ordinary,"Third and fourth attacks cross the controlled critical threshold");
            }
        } finally {c.rollsForTest(ROLLS);}
        reset(f,c,n,smoke,q);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51467));Native950RangedMagicEquipment.tick(p);
        for(int i=0;i<14;i++)effects(f,c,n);check(Native950RangedMagicEquipment.channelCriticalDamage(p,Native950CombatStyles.MAGIC,0)==0,"Metaphysics cannot activate before15 ticks of continuous wear");
        effects(f,c,n);check(Math.abs(Native950RangedMagicEquipment.channelCriticalDamage(p,Native950CombatStyles.MAGIC,0)-.025)<1e-9,"Metaphysics activates exactly on tick15");
        check(c.attack(p,n)==null,"Enchanted Smoke Tendrils encounter");l=c.abilityLoadout(p,n);
        for(int hit=0;hit<4;hit++){
            int hp=n.getHitpoints();if(hit==0){use(f,c,n,smoke);check(n.getHitpoints()==hp,"Guaranteed Smoke critical remains pending until tick1");effects(f,c,n);}else {effects(f,c,n);effects(f,c,n);}
            int[][] windows={{55,65},{65,80},{75,95},{85,110}};
            double multiplier=(Native950OffensiveAbilities.criticalMultiplier(l.critLevel)+.025*(hit+1))/Native950OffensiveAbilities.criticalMultiplier(l.critLevel);
            int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,1,l.critLevel,windows[hit][0],windows[hit][1],multiplier,l.prayer,ROLLS.round());
            check(hp-n.getHitpoints()==expected,"Metaphysics increases guaranteed Smoke Tendrils critical damage on attack"+(hit+1));
            check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit(),"Every guaranteed Smoke Tendrils critical attack publishes a critical hitsplat");
        }
        Ability snap=Native950AbilityBook.byRow(5,6);reset(f,c,n,snap,q);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51468));Native950RangedMagicEquipment.tick(p);
        check(Math.abs(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.RANGED)-.03)<1e-9,"Stalker bow bonus starts at3 percentage points");
        for(int i=0;i<15;i++)effects(f,c,n);
        check(Math.abs(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.RANGED)-.04)<1e-9&&Math.abs(Native950RangedMagicEquipment.criticalDamage(p,Native950CombatStyles.RANGED)-.03)<1e-9,"Enchanted Stalker bow bonuses activate after15 ticks");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(9185));
        check(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.RANGED)==0&&Native950RangedMagicEquipment.criticalDamage(p,Native950CombatStyles.RANGED)==0,"Stalker grants neither bonus to a crossbow");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));p.getEquipment().getItems().set(Equipment.SLOT_RING,null);effects(f,c,n);
        p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51468));
        check(Math.abs(Native950RangedMagicEquipment.criticalChance(p,Native950CombatStyles.RANGED)-.03)<1e-9&&Native950RangedMagicEquipment.criticalDamage(p,Native950CombatStyles.RANGED)==0,"Removing and replacing the ring restarts enchantment activation delay");
    }
    private static void ringEffects(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Native950MeleeCombat.Rolls rolls){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();Native950AbilityExpansion.tick(f.player,c,rolls);f.drain();}
    private static void coreCriticalPassives(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Player p=f.player;Ability binding=Native950AbilityBook.byRow(5,2),concentrated=Native950AbilityBook.byRow(6,166),impact=Native950AbilityBook.byRow(6,3);
        Native950MeleeCombat.Rolls boundary=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .12;}};
        for(boolean ring:new boolean[]{false,true}){
            reset(f,c,n,binding,q);if(ring)p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51468));
            check(c.attack(p,n)==null,"Core Binding Shot ring encounter");c.rollsForTest(boundary);
            try{use(f,c,n,binding);}finally{c.rollsForTest(ROLLS);}
            check(n.getNextHits().size()==1&&n.getNextHits().get(0).isCriticalHit()==ring,"Core Binding Shot .12 critical roll crosses only Stalker's3% bonus");
        }
        reset(f,c,n,concentrated,q);check(c.attack(p,n)==null,"Concentrated into core Impact encounter");
        assign(f,Native950AbilityBook.byRow(6,1));use(f,c,n,concentrated);effects(f,c,n);effects(f,c,n);effects(f,c,n);
        check(Math.abs(Native950RangedMagicAbilityExpansion.criticalBonus(p,impact)-.51)<1e-9,"Core Impact receives Runic Greater Concentrated next-attack chance");
        Native950AbilityLoadout l=c.abilityLoadout(p,n);int hp=n.getHitpoints();use(f,c,n,impact);
        int expected=Native950OffensiveAbilities.hit(l.base,l.chance,.5,.5,.61,l.critLevel,65,75,1,l.prayer,ROLLS.round(),0,l.precise);
        check(hp-n.getHitpoints()==expected&&n.getNextHits().get(0).isCriticalHit(),"Encrypted core Impact consumes Concentrated bonus into an actual critical hit");
        check(Native950RangedMagicAbilityExpansion.criticalBonus(p,impact)==0,"Core Impact consumes the next-attack bonus once");
    }
    /** Real casts, not direct start calls, bind the native channel countdown to impact timing. */
    private static void channelBars(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        List<Native950Packets.Packet> packets=new ArrayList<Native950Packets.Packet>();
        f.channel.pipeline().addLast("channel-bar-evidence",new ChannelOutboundHandlerAdapter(){
            public void write(ChannelHandlerContext context,Object message,ChannelPromise promise)throws Exception{
                if(message instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)message);super.write(context,message,promise);
            }});
        Player p=f.player;
        try{
            for(int[] row:new int[][]{{6,7,7},{6,166,3},{6,169,7},{5,7,8},{5,4,3}}){
                Ability a=Native950AbilityBook.byRow(row[0],row[1]);int duration=row[2];String label=a.book==6&&a.row==166?"Greater Concentrated Blast":a.name;
                reset(f,c,n,a,q);check(c.attack(p,n)==null,"Native channel HUD encounter: "+a.name);packets.clear();int hp=n.getHitpoints();
                use(f,c,n,a);check(n.getHitpoints()==hp,"No channel damage on cast tick0: "+a.name);
                check(Native950ChannelBar.mounted(p)&&Native950ChannelBar.remaining(p)==duration,"Native channel mounts with exact duration: "+a.name);
                check(packet(packets,Native950Packets.runClientScript(18766,1,duration,0xffffff,label)),"Verified native start packet and upgraded label: "+a.name);
                for(int tick=1;tick<duration;tick++){
                    effects(f,c,n);
                    check(Native950RangedMagicAbilityExpansion.channelling(p)&&Native950ChannelBar.remaining(p)==duration-tick,"Channel remains active before its final tick: "+a.name+" tick"+tick);
                    if(tick==1&&a.row!=4)check(n.getHitpoints()<hp,"First channel attack lands at tick1: "+a.name);
                }
                int beforeFinal=n.getHitpoints();packets.clear();effects(f,c,n);
                check(n.getHitpoints()<beforeFinal,"Final attack lands on the advertised last tick: "+a.name);
                check(!Native950RangedMagicAbilityExpansion.channelling(p)&&Native950ChannelBar.remaining(p)==0,"Channel releases exactly at its deadline: "+a.name);
                check(packet(packets,Native950Packets.runClientScript(18768,1)),"Native completion fade starts on actual final attack: "+a.name);
            }
            Ability a=Native950AbilityBook.byRow(6,7);
            reset(f,c,n,a,q);check(c.attack(p,n)==null,"Channel remount encounter");use(f,c,n,a);effects(f,c,n);packets.clear();
            Native950ChannelBar.bootstrap(p);f.drain();
            check(packet(packets,Native950Packets.runClientScript(18766,1,6,0xffffff,a.name)),"Remount restores remaining six ticks rather than restarting seven");
            packets.clear();c.walkAway(p);f.drain();
            check(Native950ChannelBar.remaining(p)==0&&packet(packets,Native950Packets.runClientScript(18768,2)),"Walking cancellation ends the native channel immediately");
            reset(f,c,n,a,q);check(c.attack(p,n)==null,"Channel equipment interruption encounter");use(f,c,n,a);packets.clear();
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));Native950Abilities.tick(p);Native950RangedMagicAbilityExpansion.tick(p,c,ROLLS);f.drain();
            check(Native950ChannelBar.remaining(p)==0&&packet(packets,Native950Packets.runClientScript(18768,3)),"Changing the channel weapon uses native interruption state");
            reset(f,c,n,a,q);check(c.attack(p,n)==null,"Channel target-death encounter");use(f,c,n,a);packets.clear();n.setHitpoints(0);
            Native950Abilities.tick(p);Native950RangedMagicAbilityExpansion.tick(p,c,ROLLS);f.drain();
            check(Native950ChannelBar.remaining(p)==0&&packet(packets,Native950Packets.runClientScript(18768,3)),"Target death clears the active native channel");
            reset(f,c,n,a,q);check(c.attack(p,n)==null,"Channel resource refusal encounter");Native950Abilities.setAdrenaline(p,0);packets.clear();assign(f,a);f.drain();
            check(Native950ChannelBar.remaining(p)==0&&!packet(packets,Native950Packets.runClientScript(18766,1,7,0xffffff,a.name)),"A refused cast never starts a countdown");
        }finally{f.channel.pipeline().remove("channel-bar-evidence");}
    }
    /** Real encrypted ability casts drive exact paired-cache status script packets. */
    private static void statusBars(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        List<Native950Packets.Packet> packets=new ArrayList<Native950Packets.Packet>();
        f.channel.pipeline().addLast("ranged-magic-buff-evidence",new ChannelOutboundHandlerAdapter(){
            public void write(ChannelHandlerContext context,Object message,ChannelPromise promise)throws Exception{
                if(message instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)message);super.write(context,message,promise);
            }});
        Player p=f.player;Ability runic=Native950AbilityBook.byRow(6,1),sonic=Native950AbilityBook.byRow(6,165),wild=Native950AbilityBook.byRow(6,9);
        reset(f,c,n,sonic,q);packets.clear();assign(f,runic);
        check(packet(packets,Native950Packets.runClientScript(4252,52778,25))&&packet(packets,Native950Packets.runClientScript(10624,52778,1)),"Runic Charge sends Anima Charged's exact native 25-tick timer and icon");
        packets.clear();effects(f,c,n);check(!packet(packets,Native950Packets.runClientScript(4252,52778,24)),"Unchanged server deadline does not reset the client countdown every tick");
        Native950BuffBar.bootstrap(p);packets.clear();Native950RangedMagicAbilityExpansion.tick(p,c,ROLLS);f.drain();
        check(packet(packets,Native950Packets.runClientScript(4252,52778,24)),"Remount restores only the remaining combat duration");
        check(c.attack(p,n)==null,"Native status encounter");packets.clear();use(f,c,n,sonic);
        check(packet(packets,Native950Packets.runClientScript(10624,52778,0))&&packet(packets,Native950Packets.runClientScript(4252,46309,15)),"Sonic Wave consumes Runic Charge and displays Greater Flow for15 ticks");
        for(int i=0;i<3;i++)effects(f,c,n);packets.clear();use(f,c,n,wild);
        check(packet(packets,Native950Packets.runClientScript(10624,46309,0))&&Native950BuffBar.shown(p,46309)<0,"Spending Flow removes its native status on the same cast");
        Ability shadows=Native950AbilityBook.byRow(5,19);reset(f,c,n,shadows,q);packets.clear();assign(f,shadows);
        check(packet(packets,Native950Packets.runClientScript(4252,52802,50)),"Imbue Shadows publishes the verified50-tick status");
        for(int i=0;i<49;i++)effects(f,c,n);check(Native950BuffBar.shown(p,52802)>0,"Shadow Imbued remains visible before its exact expiry");
        packets.clear();effects(f,c,n);check(packet(packets,Native950Packets.runClientScript(10624,52802,0)),"Shadow Imbued disappears at the exact gameplay expiry");
        reset(f,c,n,runic,q);assign(f,runic);Native950RangedMagicAbilityExpansion.reset(p);f.drain();
        check(Native950BuffBar.shown(p,52778)<0,"Combat state reset removes owned native statuses");
        f.channel.pipeline().remove("ranged-magic-buff-evidence");
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}

    private static void targetSpell(Native950ProductionUiAcceptance.Fixture f,int struct,NPC n){
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(13);
        b.writeByte((19+f.clientCipher.getAsInt())&255);b.writeShort(n.getIndex());b.writeMediumLE(0xffffff);
        b.writeByte(0);b.writeShortLE(Native950MagicSkills11Acceptance.slot(struct));b.writeInt((1461<<16)|1);f.send(b);f.drain();
    }
    /** The actual encrypted spell target frame pays once, applies its effect and shares the ability cooldown. */
    private static void smokeCloud(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Item q){
        Ability smoke=Native950AbilityBook.byRow(6,169);Player p=f.player;
        java.util.function.LongSupplier oldClock=Native950TargetModifiers.clock;
        java.util.function.DoubleSupplier oldRoll=Native950Hexes.rolls;long[] clock={1000000};
        try{
            reset(f,c,n,smoke,q);Native950TargetModifiers.clear(n);Native950TargetModifiers.clock=()->clock[0];Native950Hexes.rolls=()->0;
            Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);Native950PowersUi.bootstrap(p);f.drain();
            // Smoke Cloud explicitly does not require a Magic weapon.
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));
            f.give(556,100);f.give(562,100);f.give(565,100);f.give(566,100);
            check(c.attack(p,n)==null,"Smoke Cloud with a ranged weapon is admitted");
            int air=f.amount(556),chaos=f.amount(562),blood=f.amount(565),soul=f.amount(566);double xp=f.xp(Skills.MAGIC);
            targetSpell(f,Native950Hexes.SMOKE_CLOUD,n);
            check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==23982,"Smoke Cloud casts its authored sequence and embedded audio");
            boolean cloudGraphic=false;
            for(com.rs.game.Graphics g:new com.rs.game.Graphics[]{n.getNextGraphics1(),n.getNextGraphics2(),n.getNextGraphics3(),n.getNextGraphics4()})
                if(g!=null&&g.getId()==7478&&Native950CombatGraphics.allows(n,g))cloudGraphic=true;
            com.rs.network.protocol.modern950.Native950NpcMasks.Update cloudMask=Native950EntityMasks.npcMasks(n,false);
            check(cloudGraphic&&cloudMask!=null&&(cloudMask.mask()&com.rs.network.protocol.modern950.Native950NpcMasks.MASK_SPOTANIMS)!=0,"Encrypted Smoke Cloud impact survives the NPC wire serializer");
            check(f.amount(556)==air-10&&f.amount(562)==chaos-5&&f.amount(565)==blood-5&&f.amount(566)==soul-5,"Encrypted Smoke Cloud pays its exact four-rune bill without a Magic weapon");
            check(Math.abs(f.xp(Skills.MAGIC)-xp-192)<1e-6,"Smoke Cloud awards192 XP on a landed cast");
            check(Native950TargetModifiers.remaining(n,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud")==120000,"Smoke Cloud lasts120 seconds, not cache sort-priority60");
            check(Native950Abilities.globalBlocked(p),"Target spell starts the shared three-tick cooldown");
            targetSpell(f,Native950Hexes.SMOKE_CLOUD,n);
            check(f.amount(562)==chaos-5&&Math.abs(f.xp(Skills.MAGIC)-xp-192)<1e-6,"Repeated same-tick spell packet pays no extra runes or XP");
            Native950Abilities.tick(p);Native950Abilities.tick(p);targetSpell(f,Native950Hexes.SMOKE_CLOUD,n);
            check(f.amount(562)==chaos-5,"Spell remains blocked before the third cooldown tick");
            Native950Abilities.tick(p);clock[0]+=1000;targetSpell(f,Native950Hexes.SMOKE_CLOUD,n);
            check(f.amount(562)==chaos-10&&Native950TargetModifiers.remaining(n,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud")==120000,"Third-tick recast refreshes one effect without stacking");
            for(int i=0;i<3;i++)Native950Abilities.tick(p);
            f.give(560,100); // Smoke Rush, selected below, requires death runes in addition to air.
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(58486));Native950Magic.setAutocast(p,14801);
            String attackRefusal=c.attack(p,n);
            check(attackRefusal==null,"Smoke Tendrils after the hex cast: "+attackRefusal);Native950AbilityLoadout loadout=c.abilityLoadout(p,n);int hp=n.getHitpoints();
            use(f,c,n,smoke);effects(f,c,n);
            int expected=Native950CombatUnits.engine(loadout.base*.60*1.65*Native950MeleeFormulas.damagePotential(loadout.chance)*loadout.prayer,ROLLS.round());
            check(hp-n.getHitpoints()==expected,"Smoke Cloud adds15 percentage points to the real first Tendrils critical hit");
            clock[0]+=120000;hp=n.getHitpoints();effects(f,c,n);effects(f,c,n);
            expected=Native950CombatUnits.engine(loadout.base*.725*1.50*Native950MeleeFormulas.damagePotential(loadout.chance)*loadout.prayer,ROLLS.round());
            check(hp-n.getHitpoints()==expected,"A later channel hit loses Smoke Cloud when the target effect expires");
            Native950OffensiveAbilities.cancel(p);Native950Abilities.reset(p);n.resetMasks();
            p.getSkills().setXpWithoutRefresh(Skills.MAGIC,104273167D);p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(Native950Hexes.MAGIC_MASTER_CAPE));
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(841));targetSpell(f,Native950Hexes.SMOKE_CLOUD,n);
            check(Native950TargetModifiers.remaining(n,Native950TargetModifiers.SMOKE_CLOUD,"smoke-cloud")==240000,"Magic master cape doubles Smoke Cloud to240 seconds");
        }finally{
            Native950TargetModifiers.clear(n);Native950TargetModifiers.clock=oldClock;Native950Hexes.rolls=oldRoll;
            p.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);f.level(Skills.MAGIC,99);Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);
        }
    }
}

