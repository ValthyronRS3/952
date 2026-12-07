package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Current cache, real ISAAC inputs (IF_BUTTON1 on 1430 slot sprites, client opcode 12 drags, Powers
 * grid clicks), the actual world-thread combat phases and a disposable full-save relogin: the
 * ability book contract, the action bar and every registered melee ability.
 */
public final class Native950AbilityBarAcceptance {
    private static int checks,frames,actions;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    /** The 950 begin-drag gate, transcribed from 0x1401aa780: bits 18..20 non-zero, or bit 23. */
    private static boolean clientStartsADrag(int mask){return (mask&0x1c0000)!=0||((mask>>>23)&1)!=0;}
    /** The 950 drop-target gate, transcribed from 0x1401a4fe9: bit 21. */
    private static boolean clientAcceptsADrop(int mask){return ((mask>>>21)&1)!=0;}
    /** The 950 click gate, transcribed from 0x14016a752: option n is bit n. */
    private static boolean clientSendsOption(int mask,int option){return ((mask>>>option)&1)!=0;}
    public static void main(String[] args)throws Exception {
        if(args.length<1||args.length>2)throw new IllegalArgumentException("Usage: Native950AbilityBarAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Abilities.verify();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{if(args.length==2){allBookRoutes();enchantments();persistence();}else{registry();allBookRoutes();enchantments();bar();persistence();}return null;}).get(240,TimeUnit.SECONDS);
        if(args.length==2){System.out.println("PASS all-book actionbar acceptance: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded frames; all-row drag, codex, greater-icon mapping and full-save relogin.");return;}
        System.out.println("PASS ability bar: "+checks+" checks, "+actions+" encrypted inputs, "+frames+" decoded encrypted frames; registry, 1430 slot varps, IF_BUTTON1 slots, opcode12 drags, ;;nxt bar, feature tag 18 relogin, Punish/Backhand/Barge/Fury/Rend/Adaptive Strike/Dismember/Hurricane/Overpower/Anticipation from book and bar, Piercing Shot/Binding Shot/Ricochet from the Ranged page and bar, Impact/Combust/Dragon Breath with the spell tier and no rune cost, combat mode from 1430:256, Revolution, cooldown overlays, stun/bind/bleed/burn/area/chain/cone across real ticks, adrenaline basic/enhanced/ultimate accounting and drain; the buff and debuff bars mounted in the slots enum 7716 names with a seven-frame login footprint, Anticipation's and Berserk's entries and countdowns on the wire, Bloodlust as a published stack count with Berserk's doubled generation, Berserk's multipliers and Overpower cooldown, and Flurry/Assault channelling across real ticks with the swing held");
        System.out.println("ROUND5: the emitted IF_SETEVENTS masks, checked against the 950 client's own gates disassembled in reports/r5-abardrag-drag-gate-derivation.md - 0x200000/0xa00002 (drop bit21 plus source bit23 on Use sprites) over the fourteen 1430 slots, and 0x800002 (option 1 AND drag source bit 23) over every registered Powers row. Round 4 sent 0x200002 there, which is the DROP bit: the begin-drag gate at 0x1401aa780 tests bits 18..20 or bit 23 and never bit 21, so the drag still could not start. Also kept: the 1449 loader replay, 1430:256 Auto-setup/Clear, the empty-slot message and adrenaline on varp 679.");
        System.out.println("ROUND5b: the (hash, slot) key those masks are addressed to, derived from the cache instead of assumed - script 8423 pre-creates children 0..265 on every Powers grid with cc_create(grid, type, i) and script 8426 fills child i from enum key i, so a row's dynamic slot IS its enum row and the server has been arming the right key all along (tools/powers_row_slots.py, reports/r5-abardrag-round2-powers-slot-derivation.txt; both scripts SHA-256 pinned). And the user's second complaint: this cache is post Combat Style Modernisation (Hurricane 25%, Overpower 60%, basics 9%), so an ordinary swing is the Basic Attack - a basic ability - and now generates 9% adrenaline per cast (runescape.wiki Basic attacks).");
        System.out.println("LIMIT: no client rendering. This program cannot observe the client's begin-drag gate - it injects the opcode 12 frame itself - so a PASS here proves the server routes a drop, never that a drag can start; that is what the mask checks above and the live steps are for. On a completed drop the client ALSO assigns the slot itself (7001->7002->7972->11790->11793 pop_var into varp 739+slot), so the icon can appear even if opcode 12 never arrives; keybinds share the slot packet; Revolution mode and kind preferences have separate current-cache Gameplay acceptance coverage; the cooldown overlay and the buff bar are wire- and script-derived, never visually checked; expanded Necromancy, charge and movement behavior has separate acceptance coverage.");
    }
    /** Every positive style ability row must cross the real encrypted opcode12 route from every authored book surface. */
    private static void allBookRoutes(){
        try(Fixture f=new Fixture()){
            Player p=f.player;Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950PowersUi.bootstrap(p);f.drain();
            check(Native950PowersRows.LAST_ROW==265,"latest cache grid includes Sanguine offering");
            check("Sanguine offering ability codex".equals(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(63964).getName()),"current codex item name");
            check(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(63964).containsOption("Read"),"current codex Read option");
            check(Integer.valueOf(0).equals(f.varbit(62141)),"unlearned Sanguine offering is published as locked");
            check(Native950AbilityUnlocks.handlesItem(63964,"Read"),"codex Read route exists");
            p.getInventory().getItems().set(0,new Item(63964));p.getInventory().getItems().set(1,new Item(63964));f.output.clear();Native950AbilityUnlocks.read(p,0,63964);f.drain();
            check(Native950AbilityUnlocks.has(p,"sanguine_offering")&&p.getInventory().getItems().get(0)==null&&p.getInventory().getItems().get(1).getId()==63964,"codex consumes exactly one and persists unlock");
            check(Integer.valueOf(1).equals(f.varbit(62141)),"learned Sanguine offering publishes its proven dynamic varbit");
            f.output.clear();Native950AbilityUnlocks.read(p,1,63964);f.drain();
            check(p.getInventory().getItems().get(1).getId()==63964,"duplicate codex leaves inventory untouched");
            f.output.clear();Native950PowersUi.bootstrap(p);f.drain();
            for(int[] surface:Native950PowersUi.SURFACES)if(surface[3]==1||surface[3]==5||surface[3]==6)
                for(Ability a:Native950AbilityBook.all())if(a.book==surface[3])
                    check(Integer.valueOf(0x800002).equals(f.events(surface[1],surface[2],a.row,a.row)),"docked source mask: "+surface[1]+" "+a.name);
            int count=0;
            for(int[] surface:Native950PowersUi.SURFACES)if(surface[3]==1||surface[3]==5||surface[3]==6)
                for(Ability a:Native950AbilityBook.all())if(a.book==surface[3]){route(f,a,surface[1],surface[2],count++%14);}
            for(int page=1;page<=3;page++){
                int face=page==1?1450:page==2?1456:1459,grid=page==1?3:1,book=page==1?1:page==2?5:6;
                f.output.clear();p.getInterfaceManager().registerNativeOpen(face,1448,3);Native950Abilities.opened(p,2,page);Native950PowersUi.opened(p,2,page);f.drain();
                for(Ability a:Native950AbilityBook.all())if(a.book==book)
                    check(Integer.valueOf(0x800002).equals(f.events(face,grid,a.row,a.row)),"Powers source mask: "+a.name);
                for(Ability a:Native950AbilityBook.all())if(a.book==book){route(f,a,face,grid,count++%14);}
            }
            check(Native950AbilityBook.byRow(6,265)!=null,"new utility row265 is registered");
            for(int skill:new int[]{Skills.MAGIC,Skills.HITPOINTS}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}
            p.setHitpoints(p.getMaxHitpoints());Ability offering=Native950AbilityBook.byRow(6,265);
            Native950Abilities.setAdrenaline(p,450);Native950Abilities.startGlobal(p);
            f.click(1461,1,265,-1,1);
            check(Native950OffensiveAbilities.remaining(p,offering)==150,"docked last-row click activates Sanguine offering during GCD while unarmed");
            check(Arrays.equals(f.script(6570,53444),new int[]{53444,0,150,1,1}),"row265 sends its authored cooldown structure and duration");
            check(Native950Abilities.adrenaline(p)==450,"row265 preserves adrenaline");
            f.ticks(3);check(!Native950Abilities.globalBlocked(p),"off-GCD row does not extend global cooldown");
            Native950OffensiveAbilities.resetCooldown(p,6,265);p.setHitpoints(p.getMaxHitpoints());route(f,offering,1461,1,0);
            f.click(1430,Native950ActionBar.FIRST_USE,-1,-1,1);
            check(Native950OffensiveAbilities.remaining(p,offering)==150,"dragged row265 activates from native actionbar click");
            p.getSkills().setXp(Skills.ATTACK,Skills.getXPForLevel(Skills.ATTACK,99));p.getSkills().set(Skills.ATTACK,99);
            f.equip(3,1277);for(int i=0;i<4;i++)Native950OffensiveAbilities.basicAttackBloodlust(p);
            check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==52782,"base Flurry selects its empowered cache structure at four Bloodlust");
            Native950OffensiveAbilities.reset(p,true);
            int[][] variants={{1,1,40935},{1,4,40936},{1,10,40941},{5,5,45048},{5,10,46276},{6,4,45046},{6,164,46275},{6,165,47221},{6,166,45450}};
            String[] unlocks={"greater_barge","greater_flurry","greater_fury","greater_ricochet","greater_deaths_swiftness","greater_chain","greater_sunshine","greater_sonic_wave","greater_concentrated_blast"};
            for(int i=0;i<variants.length;i++){
                int[] v=variants[i];Ability a=Native950AbilityBook.byRow(v[0],v[1]);
                check(Native950ActionBar.visualStructure(p,a)==a.struct,"base icon before codex: "+a.name);
                Native950AbilityUnlocks.grant(p,unlocks[i]);
                check(Native950ActionBar.visualStructure(p,a)==v[2],"upgraded cooldown/queue structure follows client selector: "+a.name);
                route(f,a,v[0]==1?1460:v[0]==5?1452:1461,1,0);
                check(Native950ActionBar.ability(p,0)==a,"upgraded icon retains stable saved book row");
            }
            for(int i=0;i<4;i++)Native950OffensiveAbilities.basicAttackBloodlust(p);
            check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==52785,"Greater Flurry selects its empowered cache structure at four Bloodlust");
            f.equip(3,-1);check(Native950ActionBar.visualStructure(p,Native950AbilityBook.byRow(1,4))==40936,"Flurry empowerment preview requires a melee weapon");
            System.out.println("PASS all book routes: "+count+" native drags from docked and Powers books");
        }
    }
    private static void enchantments(){
        try(Fixture f=new Fixture()){
            Player p=f.player;Native950Abilities.bootstrap(p);
            int[] ids={53363,53365,53367};String[] names={"flames","agony","dread"};
            for(int i=0;i<ids.length;i++){
                int id=ids[i];String key="enchantment_of_"+names[i];
                check(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).containsOption("Imbue")&&Native950AbilityUnlocks.handlesItem(id,"Imbue"),"verified Imbue route: "+id);
                check(!Native950AbilityUnlocks.handlesItem(id,"Read"),"enchantment does not claim a codex option");
                p.getInventory().getItems().set(0,new Item(id));p.getInventory().getItems().set(1,new Item(id));
                f.click(1473,5,0,id,1);check(p.getNative950Dialogues().interfaceId()==1189,"Imbue opens its item warning");
                f.response(1189,20);check(p.getNative950Dialogues().interfaceId()==1188,"item Continue opens Yes/No");
                f.response(1188,13);check(!Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(0)!=null,"No keeps item and unlock unchanged");
                f.click(1473,5,0,id,1);f.response(1189,20);p.getInventory().getItems().set(0,null);f.response(1188,8);
                check(!Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(1)!=null,"changed original slot cannot consume another copy or grant unlock");
                p.getInventory().getItems().set(0,new Item(id));f.click(1473,5,0,id,1);f.response(1189,20);f.response(1188,8);
                check(Native950AbilityUnlocks.has(p,key)&&p.getInventory().getItems().get(0)==null&&p.getInventory().getItems().get(1)!=null,"Yes consumes exactly one and saves permanent unlock");
                f.click(1473,5,1,id,1);f.response(1189,20);check(p.getInventory().getItems().get(1)!=null,"duplicate Imbue preserves item");
                p.getInventory().getItems().set(1,null);
            }
        }
    }
    private static void route(Fixture f,Ability a,int face,int grid,int slot){
        Native950ActionBar.command(f.player,new String[]{Integer.toString(slot+1),"clear"});
        f.drag(face,grid,a.row,-1,1430,Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot,-1,-1);
        check(Native950ActionBar.ability(f.player,slot)==a,"native drag routes "+face+":"+a.row+" "+a.name);
        check(Integer.valueOf(Native950ActionBar.packed(a.book,a.row)).equals(f.varp(Native950ActionBar.VARP[slot])),"drag publishes packed slot: "+a.name);
        int[][] saved=Native950ActionBar.decode(Native950FeatureState.stored(f.player).get(Native950ActionBar.TAG));
        check(saved!=null&&saved[0][slot]==a.book&&saved[1][slot]==a.row,"drag persists row identity: "+a.name);
    }
    private static void registry(){
        List<Ability> all=Native950AbilityBook.all();check(all.size()>19,"expanded style registry"); for(int row:new int[]{1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,29,100})check(Native950AbilityBook.byRow(1,row)!=null,"every cache-950 melee row is registered");
        // Round 3: the two channelled rows and the self buff, field for field against the cache structs.
        Ability flurry=Native950AbilityBook.byName("flurry"),assault=Native950AbilityBook.byName("assault"),
                berserk=Native950AbilityBook.byName("berserk");
        check(flurry.channelled()&&assault.channelled()&&!berserk.channelled(),"only the 2801 rows are channelled");
        check(flurry.channelInterval==1&&flurry.channelHits==8&&flurry.channelTicks()==7&&flurry.areaExtra==7,
                "Flurry: eight hits one tick apart, up to eight creatures");
        check(flurry.minPercent==60&&flurry.maxPercent==70&&flurry.effectTicks==6&&flurry.effectTicks2==6
                &&flurry.level==45&&flurry.cooldown==34&&flurry.cost==250&&flurry.dualWield,
                "Flurry: 60-70% per hit, stun and bind six ticks, dual wield only");
        check(assault.channelInterval==2&&assault.channelHits==4&&assault.channelTicks()==6&&assault.areaExtra==0
                &&assault.minPercent==130&&assault.maxPercent==150&&assault.min2==170&&assault.max2==190,
                "Assault: four hits two ticks apart, 130-150% and 170-190% empowered");
        check(assault.level==3&&assault.cooldown==10&&assault.cost==250&&assault.stackCost==4&&flurry.stackCost==4
                &&flurry.missingLifeBonus==65&&assault.missingLifeBonus==0,"both channels spend four Bloodlust stacks");
        check(berserk.targetless&&!berserk.offensive()&&berserk.effect==Native950AbilityBook.Effect.SELF_BUFF
                &&berserk.effectTicks==33&&berserk.level==76&&berserk.cooldown==100&&berserk.cost==1000
                &&berserk.bloodlust==4&&berserk.animationEnum==0&&berserk.kind==Native950AbilityBook.ULTIMATE,
                "Berserk: a self ultimate of 33 ticks with no authored animation enum");
        check(flurry.buff==Native950BuffBar.FLURRY&&assault.buff==Native950BuffBar.ASSAULT
                &&berserk.buff==Native950BuffBar.BERSERK&&Native950AbilityBook.byName("anticipation").buff==Native950BuffBar.ANTICIPATION,
                "every buff-publishing row names a driven buff-bar struct");
        check(Native950AbilityBook.byName("punish").buff==0&&Native950AbilityBook.byName("dismember").buff==0,
                "rows with no player-side bar entry publish nothing");
        for(Ability a:all)check(Native950AbilityBook.byRow(a.book,a.row)==a&&Native950AbilityBook.byName(a.kind==0?a.bookName()+" basic attack":a.name)==a,"row and name lookups agree");
        check(Native950AbilityBook.byRow(1,9).name.equals("Punish")&&Native950AbilityBook.byRow(3,1).name.equals("Anticipation"),"type codes 1 and 3 select the melee and Defence rows");
        check(Native950AbilityBook.byRow(5,1).name.equals("Piercing Shot")&&Native950AbilityBook.byRow(6,3).name.equals("Impact"),"type codes 5 and 6 select the Ranged and Magic rows");
        check(Native950AbilityBook.byName("adaptive strike").gain==120&&Native950AbilityBook.byName("Adaptive_Strike")!=null,"names tolerate case and underscores");
        check(Native950AbilityBook.byName("Sever")==null&&Native950AbilityBook.byRow(1,7)!=null&&Native950AbilityBook.byRow(1,100)!=null,"removed abilities stay absent and Dive/Basic Attack are registered");
        // Not rows of this cache at all (Combat Style Modernisation); never guessed into the registry.
        check(Native950AbilityBook.byName("Fragmentation Shot")==null&&Native950AbilityBook.byName("Wrack")==null,"Fragmentation Shot and Wrack are absent from this cache");
        check(Native950AbilityBook.byRow(5,100)!=null&&Native950AbilityBook.byRow(5,4)!=null&&Native950AbilityBook.byRow(6,7)!=null,"Basic Attack and channelled ranged/magic rows are registered");
        // The style dimension: requirement skill, engine combat style and book selection per row.
        styleRow(Native950AbilityBook.byName("punish"),Skills.ATTACK,Native950CombatStyles.MELEE,Native950AbilityBook.MELEE_ENUM);
        styleRow(Native950AbilityBook.byName("ricochet"),Skills.RANGE,Native950CombatStyles.RANGED,Native950AbilityBook.RANGED_ENUM);
        styleRow(Native950AbilityBook.byName("combust"),Skills.MAGIC,Native950CombatStyles.MAGIC,Native950AbilityBook.MAGIC_ENUM);
        check(Native950AbilityBook.byName("anticipation").skill()==Skills.DEFENCE&&!Native950AbilityBook.byName("anticipation").offensive(),"the Defence row is targetless and gated on Defence");
        check(Native950AbilityBook.bookOfStyle(Native950CombatStyles.RANGED)==Native950AbilityBook.RANGED
                &&Native950AbilityBook.bookOfStyle(Native950CombatStyles.MAGIC)==Native950AbilityBook.MAGIC
                &&Native950AbilityBook.bookOfStyle(Native950CombatStyles.NECROMANCY)==Native950AbilityBook.NECROMANCY,"style to book mapping includes Necromancy");
        // The new rows' wiki windows, durations and hit counts.
        Ability piercing=Native950AbilityBook.byName("piercing shot"),binding=Native950AbilityBook.byName("binding shot"),
                ricochet=Native950AbilityBook.byName("ricochet"),impact=Native950AbilityBook.byName("impact"),
                combust=Native950AbilityBook.byName("combust"),breath=Native950AbilityBook.byName("dragon breath");
        check(piercing.minPercent==45&&piercing.maxPercent==55&&piercing.effectHits==2&&piercing.cooldown==5&&piercing.level==13,"Piercing Shot: two hits of 45-55%, 5-tick cooldown, level 13");
        check(binding.effectTicks==2&&binding.effectTicks2==16&&binding.minPercent==65&&binding.maxPercent==75,"Binding Shot: 65-75%, 2-tick stun, 16-tick bind");
        check(ricochet.effectHits==2&&ricochet.radius==5&&ricochet.min3==15&&ricochet.max3==20&&ricochet.cooldown==17,"Ricochet: two secondaries within five tiles, 15-20% per missing one");
        check(impact.effectTicks==3&&impact.effectTicks2==3&&impact.minPercent==65&&impact.maxPercent==75,"Impact: 65-75%, stun and bind for three ticks");
        check(combust.effectHits==10&&combust.effectTicks==3&&combust.minPercent==27&&combust.maxPercent==33&&combust.cooldown==30,"Combust: ten hits of 27-33% every three ticks");
        check(breath.effectHits==3&&breath.radius==1&&breath.minPercent==110&&breath.maxPercent==130&&breath.cooldown==12,"Dragon Breath: 110-130% to the target and three more in a 3x3");
        for(Ability a:all)check(a.gain==0||a.kind==Native950AbilityBook.BASIC||a.kind==0,"only basics carry an adrenaline gain");
        // Ability damage: the same shape for every style, differing only in the level and the tier cap.
        check(Native950OffensiveAbilities.baseDamage(60,5,0,true,0)==Native950OffensiveAbilities.baseDamage(60,5,0,true,0,60),"the melee overload is the generalised form with cap = the level");
        check(Native950OffensiveAbilities.baseDamage(99,5,0,true,0,1)<Native950OffensiveAbilities.baseDamage(99,5,0,true,0,5),"a lower ammunition or spell tier lowers the base");
        check(Native950OffensiveAbilities.baseDamage(99,5,0,true,0,9)==Native950OffensiveAbilities.baseDamage(99,5,0,true,0,5),"the cap never raises the weapon tier");
        Ability hurricane=Native950AbilityBook.byName("hurricane"),overpower=Native950AbilityBook.byName("overpower"),dismember=Native950AbilityBook.byName("dismember");
        check(hurricane.requirement()==250&&overpower.requirement()==600&&dismember.requirement()==0&&Native950AbilityBook.byName("punish").requirement()==0,"enhanced/ultimate requirements follow struct 2798");
        check(Native950AbilityBook.adrenalineRefusal(hurricane,249)!=null&&Native950AbilityBook.adrenalineRefusal(hurricane,250)==null,"exact adrenaline requirement boundary");
        check(Native950AbilityBook.afterActivation(overpower,1000)==400&&Native950AbilityBook.afterActivation(hurricane,300)==50&&Native950AbilityBook.afterActivation(Native950AbilityBook.byName("rend"),950)==1000,"spend and capped gain");
        check(Native950AbilityBook.drained(500,17)==500&&Native950AbilityBook.drained(500,18)==450&&Native950AbilityBook.drained(500,19)==500&&Native950AbilityBook.drained(30,20)==0,"drain timing 5percent per two ticks after 17 idle ticks");
        for(int i=0;i<500;i++){double roll=i/499.0;int d=Native950OffensiveAbilities.hit(1000,1,roll,1,0.1,60,110,130,1,1);check(d>=110&&d<=130,"window bounds hold over many rolls");}
        check(Native950OffensiveAbilities.hit(1000,1,0,1,0.1,60,520,570,1,1)==520&&Native950OffensiveAbilities.hit(1000,1,1,1,0.1,60,520,570,1,1)==570,"ultimate window endpoints");
        check(Native950OffensiveAbilities.hit(1000,1,0,0.34,0.35,60,110,130,1,1)==148&&Native950OffensiveAbilities.hit(1000,1,0,0.34,0.10,60,110,130,1,1)==110,"Fury raises the critical chance to 35percent");
        check(Native950OffensiveAbilities.bleedHit(1000,0,dismember)==25&&Native950OffensiveAbilities.bleedHit(1000,1,dismember)==35&&Native950OffensiveAbilities.bleedHit(1000,0.5,dismember)==30,"bleed window 25-35 without potential or critical");
        check(Native950ActionBar.packed(1,9)==((1<<17)|(9<<4))&&Native950ActionBar.slotOfUse(66)==0&&Native950ActionBar.slotOfUse(235)==13&&Native950ActionBar.slotOfUse(67)==-1&&Native950ActionBar.slotOfUse(248)==-1&&Native950ActionBar.slotOfDrop(78)==1,"slot component arithmetic");
        int[] type=new int[14],id=new int[14];type[0]=1;id[0]=9;type[13]=3;id[13]=1;
        byte[] layout=Native950ActionBar.encode(type,id);int[][] back=Native950ActionBar.decode(layout);
        check(back!=null&&Arrays.equals(back[0],type)&&Arrays.equals(back[1],id)&&layout.length==47,"layout encodes and decodes");
        byte[] corrupt=layout.clone();corrupt[2]=127;check(!Native950ActionBar.validSaved(corrupt)&&!Native950ActionBar.validSaved(new byte[3])&&!Native950ActionBar.validSaved(null),"unknown book or short data is invalid");
        corrupt=layout.clone();corrupt[4]=99;check(!Native950ActionBar.validSaved(corrupt),"unregistered row is invalid");
        // The current version carries independent Revolution kinds; version 1 still decodes.
        byte[] v2=Native950ActionBar.encode(type,id,Native950ActionBar.MODE_REVOLUTION,6,Native950ActionBar.KIND_BASIC|Native950ActionBar.KIND_ENHANCED);
        int[][] decoded=Native950ActionBar.decode(v2);
        check(v2.length==47&&decoded!=null&&decoded[2][0]==Native950ActionBar.MODE_REVOLUTION&&decoded[2][1]==6&&decoded[2][2]==3,"current layout round trips the combat mode");
        byte[] legacy=Arrays.copyOf(layout,44);legacy[0]=Native950ActionBar.LEGACY_VERSION;
        check(Native950ActionBar.decode(legacy)!=null&&Native950ActionBar.decode(legacy)[2][0]==Native950ActionBar.MODE_FULL_MANUAL
                &&Native950ActionBar.decode(legacy)[2][2]==Native950ActionBar.KINDS_DEFAULT,"a version 1 layout decodes as Full manual with the default Revolution setup");
        for(int[] bad:new int[][]{{2+3*14,3},{3+3*14,0},{3+3*14,15},{4+3*14,16}}){
            byte[] broken=v2.clone();broken[bad[0]]=(byte)bad[1];
            check(!Native950ActionBar.validSaved(broken),"out-of-range mode, slot count or kind mask is invalid");
        }
        check(Native950ActionBar.overlayComponent(0)==71&&Native950ActionBar.overlayComponent(13)==71+13*13,"cooldown overlay host arithmetic");
    }
    private static void styleRow(Ability a,int skill,int style,int book){
        check(a.skill()==skill&&a.style()==style&&Native950AbilityBook.enumOf(a.book)==book&&a.offensive(),a.name+" resolves its own style");
    }
    private static void bar(){
        try(Fixture f=new Fixture()){
            Player p=f.player;
            f.output.clear();Native950Abilities.bootstrap(p);f.drain();
            check(Integer.valueOf(1).equals(f.varpMasked(10160,31)),"bootstrap publishes bar number 1 through varbit 1893 (varp 10160 bits 0..4)");
            // Round 5. The live defect: round 4 armed the Powers rows with bit 21, which the 950
            // client tests at 0x1401a4fe9 to decide whether a component may RECEIVE a drop. The
            // begin-drag gate is a different test at 0x1401aa780 - bits 18..20 or bit 23 - and it
            // never looks at bit 21, so the drag still could not start. The masks are asserted as
            // literals first, and then against a transcription of the client's own gate, because
            // the wire checks below compare each frame to the very constant that produced it and
            // would pass for any value at all.
            check(Native950ActionBarEvents.SLOT_DROP_EVENTS==0x200000&&Native950ActionBarEvents.SLOT_AUTHORED_USE_EVENTS==0x200002&&Native950ActionBarEvents.SLOT_USE_EVENTS==0xa00002
                    &&Native950ActionBarEvents.POWERS_ROW_EVENTS==0x800002&&Native950ActionBarEvents.POWERS_ROW_CLEARED==0,
                    "bar slots carry source/drop/click gates and Powers rows carry source/click gates");
            check(clientStartsADrag(Native950ActionBarEvents.POWERS_ROW_EVENTS),
                    "the Powers row mask passes the client's begin-drag gate (0x1401aa780: bits 18..20 or bit 23)");
            check(!clientStartsADrag(0x200002)&&!clientStartsADrag(2),
                    "and neither round 4's 0x200002 nor rounds 1..3's 2 does, which is the whole live defect");
            check(clientSendsOption(Native950ActionBarEvents.POWERS_ROW_EVENTS,1),
                    "a Powers row is still clickable: option 1 survives the new mask");
            check(clientAcceptsADrop(Native950ActionBarEvents.SLOT_DROP_EVENTS)&&clientAcceptsADrop(Native950ActionBarEvents.SLOT_USE_EVENTS)
                    &&clientSendsOption(Native950ActionBarEvents.SLOT_USE_EVENTS,1)&&clientStartsADrag(Native950ActionBarEvents.SLOT_USE_EVENTS),
                    "both components of a bar slot accept a drop and the Use sprite carries option 1");
            // Round 2. Five rounds changed the VALUE of that mask without ever proving the KEY it is
            // addressed to. tools/powers_row_slots.py now derives it from the cache: script 8423
            // pre-creates children 0..265 on every Powers grid (cc_create(grid, type, i)) and script
            // 8426 fills child i from enum key i (cc_find(grid, i) then enum(0, 73, book, i)). The
            // dynamic slot of an ability row therefore IS its enum row - exactly the slot armed below -
            // and 0..265 is exactly the range cleared first. Both scripts are SHA-256 pinned.
            Native950PowersRows.verifyCacheBindings();
            check(Native950PowersRows.ROWS==266&&Native950PowersRows.LAST_ROW==265
                            &&Native950PowersRows.PAGE_LOADER==8423&&Native950PowersRows.LIST_FILLER==8426,
                    "the derived Powers row contract: 266 pre-created children, scripts 8423 and 8426");
            check(Arrays.equals(f.script(Native950ActionBarEvents.SIDEBAR_LOADER),Native950ActionBarEvents.SIDEBAR_LOAD_ARGS),
                    "bootstrap replays the docked Powers panel's own onLoad hook 8422(1449:7,1449:8,1449:11,12)");
            for(int slot=0;slot<Native950ActionBar.SLOTS;slot++){
                check(Integer.valueOf(Native950ActionBarEvents.SLOT_DROP_EVENTS).equals(f.events(Native950ActionBar.FACE,Native950ActionBar.FIRST_DROP+Native950ActionBar.STRIDE*slot,-1,-1)),
                        "slot "+(slot+1)+" drop host armed with the cache's own 0x200000");
                check(Integer.valueOf(Native950ActionBarEvents.SLOT_USE_EVENTS).equals(f.events(Native950ActionBar.FACE,Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot,-1,-1)),
                        "slot "+(slot+1)+" use sprite armed with 0xa00002 (option1, source bit23 and drop bit21)");
            }
            check(Integer.valueOf(0).equals(f.events(Native950Abilities.BOOK,Native950Abilities.GRID,0,Native950PowersRows.LAST_ROW))
                    &&Integer.valueOf(Native950ActionBarEvents.POWERS_ROW_EVENTS).equals(f.events(Native950Abilities.BOOK,Native950Abilities.GRID,Native950Abilities.ANTICIPATION,Native950Abilities.ANTICIPATION)),
                    "the docked Powers panel arms only Anticipation, with option 1 and the drag source bit 23");
            for(int slot=0;slot<14;slot++)check(Integer.valueOf(0).equals(f.varp(Native950ActionBar.VARP[slot]))&&Integer.valueOf(-1).equals(f.varp(Native950ActionBar.ITEM_VARP[slot])),"empty slot "+(slot+1)+" publishes packed 0 and item -1");
            check(Native950ActionBar.command(p,new String[0]).contains("empty"),"empty listing");
            String[][] layout={{"1","punish"},{"2","backhand"},{"3","anticipation"},{"4","hurricane"},{"5","overpower"},{"6","dismember"},{"7","fury"},{"8","rend"},{"9","adaptive","strike"},{"10","barge"}};
            for(String[] args:layout){f.output.clear();String reply=Native950ActionBar.command(p,args);f.drain();
                Ability a=Native950AbilityBook.byName(String.join(" ",Arrays.copyOfRange(args,1,args.length)));int slot=Integer.parseInt(args[0])-1;
                check(reply.contains(a.name)&&Native950ActionBar.ability(p,slot)==a,"command assigns "+a.name);
                check(Integer.valueOf(Native950ActionBar.packed(a.book,a.row)).equals(f.varp(Native950ActionBar.VARP[slot]))&&Integer.valueOf(-1).equals(f.varp(Native950ActionBar.ITEM_VARP[slot])),"slot "+(slot+1)+" varp carries type<<17|row<<4 on the wire");
                check(p.getVarsManager().getBitValue(Native950ActionBar.TYPE_VARBIT[slot])==a.book&&p.getVarsManager().getBitValue(Native950ActionBar.ID_VARBIT[slot])==a.row,"engine varbit definitions agree with the published value");}
            check(Native950ActionBar.command(p,new String[]{"15","punish"}).startsWith("Slot must be")&&Native950ActionBar.command(p,new String[]{"x","punish"}).startsWith("Slot must be"),"slot bounds");
            check(Native950ActionBar.command(p,new String[]{"11","sever"}).startsWith("Unknown")&&Native950ActionBar.ability(p,10)==null,"removed ability cannot be assigned");
            check(Native950ActionBar.command(p,new String[]{"11"}).startsWith("Usage"),"usage");
            f.output.clear();check(Native950ActionBar.command(p,new String[]{"10","clear"}).contains("cleared")&&Native950ActionBar.ability(p,9)==null,"clear");f.drain();
            check(Integer.valueOf(0).equals(f.varp(Native950ActionBar.VARP[9])),"cleared slot republished as 0");
            // Real development command route (loopback channel, property enabled).
            f.output.clear();Native950DevelopmentCommands.handle(p,f.channel,";;nxt bar 10 barge");f.drain();
            check(Native950ActionBar.ability(p,9)==Native950AbilityBook.byName("barge")&&f.message("now holds Barge"),";;nxt bar routes through the development command");
            // Drags: opcode 12 from the Powers melee grid, the Defence grids and between slots. The HUD mount
            // (1477:71, what Native950StatsUi registers at login) owns the bar: unmounted, a drag is ignored silently.
            f.drag(1450,3,10,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,10)==null&&!f.message("supported abilities"),"unmounted bar ignores the drag without a message");
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            f.drag(1450,3,10,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,10)==null&&f.message("supported abilities"),"Powers drop refused while the Melee page is closed");
            f.output.clear();p.getInterfaceManager().registerNativeOpen(1450,1448,3);Native950Abilities.opened(p,2,1);f.drain();
            check(Integer.valueOf(0).equals(f.events(1450,3,0,Native950PowersRows.LAST_ROW)),"opening the Melee page clears exactly the 0..265 children script 8423 created");
            for(Ability row:Native950AbilityBook.all())if(row.book==Native950AbilityBook.MELEE)
                check(Integer.valueOf(Native950ActionBarEvents.POWERS_ROW_EVENTS).equals(f.events(1450,3,row.row,row.row)),
                        "Melee row "+row.name+" is armed with option 1 and the drag source bit 23");
            check(f.events(1450,3,99,99)==null,"an unknown Melee row is never armed");
            f.output.clear();f.drag(1450,3,10,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,10)==Native950AbilityBook.byName("fury"),"Powers Fury child dropped on slot 11 use sprite");
            check(Integer.valueOf(Native950ActionBar.packed(1,10)).equals(f.varp(Native950ActionBar.VARP[10])),"drop published on the wire");
            f.drag(1450,3,16,-1,1430,65+13*11,-1,-1);check(Native950ActionBar.ability(p,11)==Native950AbilityBook.byName("rend"),"drop container component also accepts the drag");
            f.drag(1450,3,99,-1,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,12)==null,"unregistered enum row refused");
            f.drag(1450,3,10,1307,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,12)==null,"forged item id refused");
            f.drag(1450,3,10,-1,1430,66+13*12,-1,995);check(Native950ActionBar.ability(p,12)==null,"forged target item refused");
            f.drag(1450,2,10,-1,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,12)==null,"wrong Powers component refused");
            f.output.clear();p.getInterfaceManager().registerNativeOpen(1880,1448,3);Native950Abilities.opened(p,2,5);f.drain();
            check(Integer.valueOf(0).equals(f.events(Native950Abilities.POWERS,Native950Abilities.GRID,0,Native950PowersRows.LAST_ROW))
                    &&Integer.valueOf(Native950ActionBarEvents.POWERS_ROW_EVENTS).equals(f.events(Native950Abilities.POWERS,Native950Abilities.GRID,Native950Abilities.ANTICIPATION,Native950Abilities.ANTICIPATION)),
                    "the large Powers window arms Anticipation with option 1 and the drag source bit 23");
            f.drag(1880,1,1,-1,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,12)==Native950AbilityBook.byName("anticipation"),"Powers Defence child dropped on slot 13");
            f.drag(1449,1,1,-1,1430,66+13*13,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"sidebar Defence child dropped on slot 14");
            f.drag(1449,1,99,-1,1430,66+13*13,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"unregistered Defence row leaves the slot alone");
            // The live diagnostic: an ability picked up from a Powers grid and dropped anywhere that
            // is not a bar slot is answered instead of ignored, so one live drag that misses still
            // proves the row's IF_SETEVENTS arrived and the client began the drag.
            f.output.clear();f.drag(1880,1,1,-1,1473,5,3,-1);f.drain();
            check(f.message("Drop the ability on an action bar slot")&&Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),
                    "a Powers ability dropped away from the bar is answered and changes nothing");
            f.output.clear();f.drag(1473,5,3,-1,1473,5,4,-1);f.drain();
            check(!f.message("Drop the ability on an action bar slot"),"and an ordinary item drag is still none of the action bar's business");
            f.drag(1430,66+13*13,-1,-1,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,12)==Native950AbilityBook.byName("anticipation")&&Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"swap of equal slots is a no-op");
            f.drag(1430,66+13*13,0,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"forged dynamic source slot refused");
            f.drag(1430,65+13*13,-1,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"drop host cannot source a drag");
            f.drag(1430,66+13*13,-1,-1,1430,66+13*10,0,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"forged dynamic target slot refused");
            f.drag(1430,66+13*13,-1,-1,1430,66+13*10,-1,-1);check(Native950ActionBar.ability(p,10)==Native950AbilityBook.byName("anticipation")&&Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("fury"),"slot to slot drag swaps both slots");
            f.drag(1430,66+13*13,-1,-1,1473,5,3,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("fury"),"dragging off the bar leaves the slot (clearing is the command)");
            p.lock();f.drag(1430,66+13*13,-1,-1,1430,66+13*12,-1,-1);check(Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("fury"),"locked player cannot rearrange");p.unlock();
            Native950ActionBar.command(p,new String[]{"11","clear"});Native950ActionBar.command(p,new String[]{"12","clear"});Native950ActionBar.command(p,new String[]{"13","clear"});Native950ActionBar.command(p,new String[]{"14","clear"});
            // Round 4: 1430:256 options 2 and 3 - the cache's own "Auto-setup Action Bar" and "Clear
            // Action Bar". Both sit inside the authored option mask 0x2003fe and the component has no
            // client onOp hook, so both arrive as ordinary IF_BUTTONs (client opcodes 122 and 89).
            p.getSkills().setXp(Skills.ATTACK,Skills.getXPForLevel(Skills.ATTACK,99));p.getSkills().set(Skills.ATTACK,99);
            p.getSkills().setXp(Skills.DEFENCE,Skills.getXPForLevel(Skills.DEFENCE,99));p.getSkills().set(Skills.DEFENCE,99);
            f.click(1430,Native950ActionBar.SETTINGS,-1,-1,Native950ActionBar.OP_CLEAR_BAR);
            check(f.message("Action bar cleared"),"option 3 clears the bar");
            for(int slot=0;slot<Native950ActionBar.SLOTS;slot++)
                check(Native950ActionBar.ability(p,slot)==null&&Integer.valueOf(0).equals(f.varp(Native950ActionBar.VARP[slot])),"Clear Action Bar empties and republishes slot "+(slot+1));
            f.click(1430,Native950ActionBar.SETTINGS,-1,-1,Native950ActionBar.OP_AUTO_SETUP);
            check(f.message("Action bar set up"),"option 2 fills the bar");
            Ability firstRow=Native950ActionBar.ability(p,0);
            check(firstRow!=null&&firstRow.kind==Native950AbilityBook.BASIC,"Auto-setup puts a basic in slot 1");
            int placed=0,previousKind=0;boolean ordered=true;
            for(int slot=0;slot<Native950ActionBar.SLOTS;slot++){
                Ability a=Native950ActionBar.ability(p,slot);if(a==null)continue;placed++;
                check(a.book==Native950AbilityBook.MELEE||a.book==Native950AbilityBook.DEFENCE||a.book==Native950AbilityBook.CONSTITUTION,"Auto-setup uses the wielded style and general combat books");
                check(p.getSkills().getLevelForXp(a.skill())>=a.level,"Auto-setup never places a row the player cannot use");
                check(Integer.valueOf(Native950ActionBar.packed(a.book,a.row)).equals(f.varp(Native950ActionBar.VARP[slot])),"Auto-setup publishes slot "+(slot+1)+" on the wire");
                if(a.kind<previousKind)ordered=false;
                previousKind=a.kind;
            }
            check(placed>0&&ordered,"Auto-setup fills basics, then thresholds, then ultimates");
            // Option 6 now opens the native Gameplay combat section.
            f.output.clear();f.click(1430,Native950ActionBar.SETTINGS,-1,-1,Native950ActionBar.OP_COMBAT_SETTINGS);
            check(p.getInterfaceManager().getInterfaceParentId(365)==((1448<<16)|3)
                    &&Integer.valueOf(0).equals(f.varbit(42102))&&Integer.valueOf(25).equals(f.varbit(42101)),
                    "option 6 opens native Combat Mode settings with the correct category and section");
            f.click(1477,718,1,-1,1);
            // An empty slot is no longer silent. That silence is exactly what a drop whose opcode 12
            // never reached the server looks like, and the player could not tell the two apart.
            f.click(1430,Native950ActionBar.SETTINGS,-1,-1,Native950ActionBar.OP_CLEAR_BAR);
            f.click(1430,Native950ActionBar.FIRST_USE,-1,-1,1);
            check(f.message("That action bar slot is empty")&&Integer.valueOf(0).equals(f.varp(Native950ActionBar.VARP[0])),
                    "a click on a slot the server believes is empty says so and republishes the server's view");
            // The adrenaline meter's own varp (ui-bindings-950.json "adrenaline"; the transmit list of
            // 1430:57, 1503:17, 1616:2/5/8, 1923:67/73 and 640:7/10).
            f.output.clear();Native950Abilities.setAdrenaline(p,450);f.drain();
            check(Integer.valueOf(450).equals(f.varp(679)),"adrenaline reaches the meter on varp 679");
            f.output.clear();Native950Abilities.setAdrenaline(p,0);f.drain();
            check(Integer.valueOf(0).equals(f.varp(679)),"and drops back to zero on the same varp");
            for(String[] args:layout)Native950ActionBar.command(p,args);
            f.output.clear();f.drain();
            // Persistence lives in feature tag 18 and survives the feature-state codec; corruption is dropped.
            byte[] stored=Native950FeatureState.stored(p).get(Native950ActionBar.TAG);
            check(stored!=null&&Native950ActionBar.validSaved(stored)&&Native950ActionBar.decode(stored)[0][0]==1&&Native950ActionBar.decode(stored)[1][0]==9,"live layout stored under tag 18");
            check(Arrays.equals(codec(Native950FeatureState.EMPTY.with(Native950ActionBar.TAG,stored)).get(Native950ActionBar.TAG),stored),"valid layout survives encode/decode");
            byte[] corrupt=stored.clone();corrupt[2]=9;
            check(codec(Native950FeatureState.EMPTY.with(Native950ActionBar.TAG,corrupt).with(30,new byte[]{1})).get(Native950ActionBar.TAG)==null&&codec(Native950FeatureState.EMPTY.with(Native950ActionBar.TAG,corrupt).with(30,new byte[]{1})).get(30)!=null,"corrupt layout is dropped without failing the load or later fields");
            combat(f);
            styles(f);
            buffs(f);
        }
    }
    /**
     * Round 3: the buff bar mounted in its own derived slot, Anticipation's and Berserk's entries on
     * the wire, the two channelled abilities across real ticks, and Bloodlust as a published stack
     * count. Melee gear throughout, so every number is the melee ability-damage base.
     */
    private static void buffs(Fixture f){
        Player p=f.player;NPC npc=null,other=null;
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),f.rolls);
        try{
            WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
            npc=NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            boolean reached=false;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=new WorldTile(home.getX()+d[0],home.getY()+d[1],0);
                if(World.isFloorFree(0,t.getX(),t.getY(),1)){p.setLocation(t);World.updateEntityRegion(p);if(Native950MeleeReach.canReachAdjacent(p,npc)){reached=true;break;}}}
            check(reached,"collision allows the buff-bar encounter");p.setNextWorldTile(null);p.resetMasks();p.setHitpoints(1000);
            p.getSkills().setXp(Skills.ATTACK,Skills.getXPForLevel(Skills.ATTACK,99));p.getSkills().set(Skills.ATTACK,99);
            p.getSkills().setXp(Skills.STRENGTH,Skills.getXPForLevel(Skills.STRENGTH,60));p.getSkills().set(Skills.STRENGTH,60);
            p.getSkills().setXp(Skills.DEFENCE,Skills.getXPForLevel(Skills.DEFENCE,99));p.getSkills().set(Skills.DEFENCE,99);
            f.bare();p.getEquipment().getItems().set(3,new Item(1307));p.getPrayer().closeAllPrayers();
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            combat.attach(p);combat.register(npc);
            for(int slot=1;slot<=14;slot++)Native950ActionBar.command(p,new String[]{String.valueOf(slot),"clear"});
            Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
            // ---- the two bars mount in the slots enum 7716 keys 1009 and 1038 name -----------
            f.drain();f.output.clear();Native950BuffBar.bootstrap(p);f.drain();
            check(f.openedSub(Native950BuffBar.ROOT,Native950BuffBar.BUFF_ATTACH,Native950BuffBar.BUFF_INTERFACE),
                    "interface 284 mounted at the derived Buff Bar attach 1477:616");
            check(f.openedSub(Native950BuffBar.ROOT,Native950BuffBar.DEBUFF_ATTACH,Native950BuffBar.DEBUFF_INTERFACE),
                    "interface 291 mounted at the derived Debuff Bar attach 1477:612");
            check(Boolean.FALSE.equals(f.hidden(Native950BuffBar.ROOT,Native950BuffBar.BUFF_WRAPPER))
                    &&Boolean.FALSE.equals(f.hidden(Native950BuffBar.ROOT,Native950BuffBar.DEBUFF_WRAPPER)),"both wrappers were shown");
            check(Native950BuffBar.mounted(p)&&Native950BuffBar.stacks(p)==0,"both bars are registered at their attach hashes and start empty");
            // Login footprint: Native950Abilities.bootstrap now calls this at the end of a fresh
            // session, so this is the whole before-and-after that change makes to the login wire -
            // seven appended frames and nothing removed or reordered.
            int opened=0,hidden=0,varps=0;
            for(Frame frame:f.output){
                if(frame.type==ServerPacket.IF_OPENSUB)opened++;
                else if(frame.type==ServerPacket.IF_SETHIDE)hidden++;
                else if(frame.type==ServerPacket.VARP_LARGE||frame.type==ServerPacket.VARP_SMALL)varps++;
            }
            check(f.output.size()==7&&opened==2&&hidden==4&&varps==1,
                    "the buff bar appends exactly two IF_OPENSUB, four IF_SETHIDE and one varp to a fresh login, got "
                    +f.output.size()+" frames ("+opened+"/"+hidden+"/"+varps+")");
            for(int struct:new int[]{Native950BuffBar.BLOODLUST,Native950BuffBar.BERSERK,Native950BuffBar.ANTICIPATION})
                check(Native950BuffBar.driven(struct)&&Native950BuffBar.side(struct)==Native950BuffBar.SIDE_BUFF
                        &&Native950BuffBar.shown(p,struct)==-1,"driven buff struct "+struct+" starts off the bar");
            // Dismember and Combust are 8109 = 1 entries on the victim's bar, and Fury (14701) carries
            // no 8109/8112/8114/8115 at all: none of the three is published rather than guessed.
            check(!Native950BuffBar.driven(44244)&&!Native950BuffBar.driven(14729)&&!Native950BuffBar.driven(14701),
                    "bleed, burn and Fury entries are refused, not invented");
            check(!Native950BuffBar.driven(Native950BuffBar.FLURRY)&&!Native950BuffBar.driven(Native950BuffBar.ASSAULT),
                    "current Flurry/Assault status pages remove the self variants in favour of Channel Bar");
            Native950BuffBar.show(p,44244,10);check(Native950BuffBar.shown(p,44244)==-1,"an undriven struct cannot be published");
            // ---- Anticipation: 6570 records the start stamp, 9379 derives the countdown --------
            Native950ActionBar.command(p,new String[]{"1","anticipation"});
            f.ticks(3);f.output.clear();f.click(1430,66,-1,-1,1);
            check(Native950Abilities.stunImmune(p),"Anticipation activated from slot 1");
            int[] start=f.script(Native950BuffBar.START_SCRIPT,Native950BuffBar.ANTICIPATION);
            int[] derive=f.script(Native950BuffBar.DERIVE_SCRIPT,Native950BuffBar.ANTICIPATION);
            int[] toggle=f.script(Native950BuffBar.TOGGLE_SCRIPT,Native950BuffBar.ANTICIPATION);
            check(Arrays.equals(start,new int[]{14710,0,0,0,0})&&f.sawScript(6570,new int[]{14710,0,41,1,1}),"Anticipation starts its cooldown once and the buff preserves that epoch");
            check(derive!=null&&derive.length==3&&derive[1]==0&&derive[2]==17,"script 9379 derived the 17-tick bar countdown");
            check(toggle!=null&&toggle.length==2&&toggle[1]==1&&Native950BuffBar.shown(p,Native950BuffBar.ANTICIPATION)==17,
                    "script 10624 put Anticipation on the buff bar");
            f.output.clear();f.ticks(17);
            toggle=f.script(Native950BuffBar.TOGGLE_SCRIPT,Native950BuffBar.ANTICIPATION);
            check(toggle!=null&&toggle[1]==0&&Native950BuffBar.shown(p,Native950BuffBar.ANTICIPATION)==-1&&!Native950Abilities.stunImmune(p),
                    "the entry comes off the bar the tick the effect lapses");
            // ---- Berserk: a targetless self ultimate --------------------------------------------
            Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
            Native950ActionBar.command(p,new String[]{"2","berserk"});
            big(npc);check(combat.attack(p,npc)==null,"encounter for Berserk");
            Native950MeleeLoadout gear=Native950MeleeLoadout.of(p);
            double base=Native950OffensiveAbilities.baseDamage(60,Native950MeleeFormulas.tierFromAccuracy(gear.main.accuracy),0,true,gear.gear.strengthBonus);
            double chance=gear.hitChance(gear.main,profile);
            idle(f,combat,npc,3);f.output.clear();f.click(1430,66+13,-1,-1,1);
            check(Native950OffensiveAbilities.berserk(p)==0&&f.message("need 100.0% adrenaline"),"Berserk is refused without a full bar");
            p.getSkills().set(Skills.ATTACK,70);f.output.clear();Native950Abilities.setAdrenaline(p,1000);f.click(1430,66+13,-1,-1,1);
            check(Native950OffensiveAbilities.berserk(p)==0&&f.message("level 76 Melee"),"Berserk is refused below Attack 76");
            p.getSkills().set(Skills.ATTACK,99);
            idle(f,combat,npc,3);f.output.clear();Native950Abilities.setAdrenaline(p,1000);int stacksBeforeBerserk=Native950OffensiveAbilities.bloodlust(p);f.click(1430,66+13,-1,-1,1);
            int[] duration=f.script(Native950BuffBar.DURATION_SCRIPT,Native950BuffBar.BERSERK);
            check(duration!=null&&duration.length==2&&duration[1]==33,"script 4252 set Berserk's 33-tick bar countdown");
            check(f.script(Native950BuffBar.TOGGLE_SCRIPT,Native950BuffBar.BERSERK)[1]==1
                    &&Native950BuffBar.shown(p,Native950BuffBar.BERSERK)==33,"script 10624 put Berserk on the buff bar");
            check(Native950OffensiveAbilities.berserk(p)==33&&Native950Abilities.adrenaline(p)==0
                    &&Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("berserk"))==100,
                    "Berserk spends the whole bar, runs 33 ticks and recharges for 100");
            check(Native950OffensiveAbilities.bloodlust(p)==stacksBeforeBerserk+4&&Integer.valueOf(stacksBeforeBerserk+4).equals(f.varp(Native950BuffBar.BLOODLUST_VARP))
                    &&Native950BuffBar.shown(p,Native950BuffBar.BLOODLUST)==0,
                    "Berserk generates four Bloodlust on top of the basic attacks' stacks, published to varp 12655 as a stack entry with no countdown");
            check(Native950OffensiveAbilities.maxBloodlust(p)==8,"Berserk raises the Bloodlust cap to eight");
            check(Native950Abilities.incoming(p,100)==125&&Native950Abilities.incoming(p,0)==0,"Berserk raises incoming damage by 25percent");
            check(Native950OffensiveAbilities.autoAttack(p,100,Native950CombatStyles.MELEE)==175
                    &&Native950OffensiveAbilities.autoAttack(p,100,Native950CombatStyles.RANGED)==100,
                    "Berserk multiplies melee auto-attacks and nothing else");
            // Overpower under Berserk: 1.75x damage and the cut-down cooldown.
            Native950ActionBar.command(p,new String[]{"3","overpower"});
            idle(f,combat,npc,3);big(npc);Native950Abilities.setAdrenaline(p,1000);f.click(1430,66+13*2,-1,-1,1);
            int dealt=land(f,combat,npc,1.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,520,570,1,1.75)
                    &&dealt>Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,520,570,1,1),
                    "Berserk multiplies the ability strike by 1.75");
            check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("overpower"))==Native950OffensiveAbilities.BERSERK_OVERPOWER_COOLDOWN,
                    "Berserk cuts Overpower's cooldown to 15 ticks");
            // Bloodlust may pass four while Berserk runs, and is clamped back when it lapses.
            // "Basic attacks and basic abilities generate 2x Bloodlust stack" (Berserk), so the one
            // stack Fury normally banks is two here: four becomes six, not five.
            Ability fury=Native950AbilityBook.byName("fury");
            check(fury.bloodlust==1&&Native950OffensiveAbilities.bloodlustGain(p,fury)==2,"Berserk doubles a basic row's Bloodlust gain");
            check(Native950OffensiveAbilities.bloodlustGain(p,Native950AbilityBook.byName("rend"))==4
                    &&Native950OffensiveAbilities.bloodlustGain(p,Native950AbilityBook.byName("hurricane"))==0,
                    "Rend's two stacks double to four, and an enhanced row that banks nothing still banks nothing");
            Native950ActionBar.command(p,new String[]{"4","fury"});
            idle(f,combat,npc,3);big(npc);f.output.clear();f.click(1430,66+13*3,-1,-1,1);land(f,combat,npc,1.0,1.0);
            // r6 combatmath: the basic attacks between Berserk and Fury bank two stacks each under Berserk (Attack (ability),
            // Berserk), so the count may already stand at the raised cap of eight when Fury lands; the varp is then
            // unchanged and not re-sent. Fury's own doubled gain is asserted by bloodlustGain above.
            check(Native950OffensiveAbilities.bloodlust(p)==stacks(p,2)&&Native950OffensiveAbilities.bloodlust(p)>4
                    &&(Native950OffensiveAbilities.bloodlust(p)==bloodlustBeforeStrike||Integer.valueOf(stacks(p,2)).equals(f.varp(Native950BuffBar.BLOODLUST_VARP))),
                    "Fury banks two stacks while Berserk runs, past the ordinary cap of four, and a moved count is published: before="+bloodlustBeforeStrike+" now="+Native950OffensiveAbilities.bloodlust(p)+" varp="+f.varp(Native950BuffBar.BLOODLUST_VARP)+" cap="+Native950OffensiveAbilities.maxBloodlust(p));
            f.output.clear();for(int i=0;i<34;i++){big(npc);idle(f,combat,npc,1);}
            check(Native950OffensiveAbilities.berserk(p)==0&&Native950Abilities.incoming(p,100)==100
                    &&Native950BuffBar.shown(p,Native950BuffBar.BERSERK)==-1
                    &&f.script(Native950BuffBar.TOGGLE_SCRIPT,Native950BuffBar.BERSERK)[1]==0,
                    "Berserk lapses after 33 ticks and takes its bar entry off");
            check(Native950OffensiveAbilities.bloodlust(p)==4&&Integer.valueOf(4).equals(f.varp(Native950BuffBar.BLOODLUST_VARP)),
                    "the stack count is clamped back to four and republished");
            check(Native950OffensiveAbilities.bloodlustGain(p,fury)==1,"the doubled Bloodlust generation lapses with Berserk");
            // ---- Assault: four hits two ticks apart, and no swing in between --------------------
            Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
            Ability assault=Native950AbilityBook.byName("assault");
            Native950ActionBar.command(p,new String[]{"5","assault"});
            big(npc);idle(f,combat,npc,3);Native950Abilities.setAdrenaline(p,1000);
            f.output.clear();f.click(1430,66+13*4,-1,-1,1);
            check(Native950OffensiveAbilities.pendingAbility(p)==assault,"slot 5 queues Assault");
            int first=land(f,combat,npc,1.0,1.0);
            int hit=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,130,150,1,1);
            check(first==hit&&Native950OffensiveAbilities.channelling(p)&&Native950OffensiveAbilities.channelAbility(p)==assault
                    &&Native950OffensiveAbilities.channelHitsLeft(p)==3,"Assault's first delayed hit starts its four-hit channel");
            check(Native950Abilities.adrenaline(p)==750,"the enhanced ability spent 25percent");
            start=f.script(Native950BuffBar.START_SCRIPT,Native950BuffBar.ASSAULT);
            check(Arrays.equals(start,new int[]{Native950BuffBar.ASSAULT,0,assault.cooldown,1,1})
                    &&f.script(Native950BuffBar.TOGGLE_SCRIPT,Native950BuffBar.ASSAULT)==null
                    &&Native950BuffBar.shown(p,Native950BuffBar.ASSAULT)==-1
                    &&Native950ChannelBar.remaining(p)==assault.channelTicks()
                    &&f.script(Native950ChannelBar.PULSE)!=null,
                    "Assault retains its real cooldown epoch and native Channel Bar without the removed self buff");
            f.output.clear();f.click(1430,66+13*4,-1,-1,1);
            check(Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.channelHitsLeft(p)==3
                    &&Native950Abilities.adrenaline(p)==750,"enabled queue buffers without interrupting or repaying the active channel");
            f.click(1430,66+13*4,-1,-1,1);
            check(!Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.channelling(p),"cancel buffered cast while active channel continues");
            int[] deltas=new int[7];
            for(int i=1;i<=6;i++){
                big(npc);int before=npc.getHitpoints();f.rolls.units.add(1.0);f.rolls.units.add(1.0);step(f,combat,npc);
                deltas[i]=before-npc.getHitpoints();
            }
            check(deltas[2]==hit&&deltas[4]==hit,"hits two and three land exactly two ticks apart");
            check(deltas[1]==0&&deltas[3]==0&&deltas[5]==0,"no auto-attack swings on the ticks between channel hits");
            check(deltas[6]>=hit&&!Native950OffensiveAbilities.channelling(p)&&Native950ChannelBar.remaining(p)==0,
                    "the fourth hit ends the channel and completes its Channel Bar");
            // Bloodlust empowers the next channel: 170-190 % instead of 130-150 %.
            Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
            Native950ActionBar.command(p,new String[]{"6","fury"});
            for(int i=0;i<4;i++){idle(f,combat,npc,26);big(npc);f.click(1430,66+13*5,-1,-1,1);land(f,combat,npc,1.0,1.0);}
            check(Native950OffensiveAbilities.bloodlust(p)==4,"four Fury casts bank four Bloodlust stacks");
            idle(f,combat,npc,4);big(npc);Native950Abilities.setAdrenaline(p,1000);f.click(1430,66+13*4,-1,-1,1);
            int empowered=land(f,combat,npc,1.0,1.0);
            check(empowered==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,170,190,1,1)&&empowered>hit,
                    "four Bloodlust stacks raise Assault's hit to 190percent");
            check(Native950OffensiveAbilities.bloodlust(p)==0&&Integer.valueOf(0).equals(f.varp(Native950BuffBar.BLOODLUST_VARP))
                    &&Native950BuffBar.shown(p,Native950BuffBar.BLOODLUST)==-1,"the four stacks were spent and the entry removed");
            // A channel is interrupted by anything that ends the fight.
            combat.stop(p);
            check(!Native950OffensiveAbilities.channelling(p)&&Native950ChannelBar.remaining(p)==0,
                    "stopping the encounter interrupts the channel and clears its Channel Bar");
            // ---- Flurry: dual wield only, eight hits one tick apart, stun and bind --------------
            Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
            Ability flurry=Native950AbilityBook.byName("flurry");
            Native950ActionBar.command(p,new String[]{"7","flurry"});
            big(npc);check(combat.attack(p,npc)==null,"encounter for Flurry");
            idle(f,combat,npc,3);Native950Abilities.setAdrenaline(p,1000);f.output.clear();f.click(1430,66+13*6,-1,-1,1);
            check(!Native950OffensiveAbilities.pending(p)&&f.message("requires two weapons"),"Flurry is refused with a two-handed weapon");
            p.getEquipment().getItems().set(3,new Item(1277));p.getEquipment().getItems().set(5,new Item(25716));
            Native950MeleeLoadout dual=Native950MeleeLoadout.of(p);
            double dualBase=Native950OffensiveAbilities.baseDamage(dual.strengthLevel,Native950MeleeFormulas.tierFromAccuracy(dual.main.accuracy),
                    Native950MeleeFormulas.tierFromAccuracy(dual.offhand().accuracy),false,dual.gear.strengthBonus);
            double dualChance=dual.hitChance(dual.main,profile);
            // A second registered creature one tile from the player takes every Flurry hit too.
            other=NPC.createNative950(12353,new WorldTile(p.getX(),p.getY()+1,0),profile.size);
            if(!World.isFloorFree(0,p.getX(),p.getY()+1,1)){World.removeNPC(other);other=NPC.createNative950(12353,new WorldTile(p.getX(),p.getY()-1,0),profile.size);}
            World.addNative950Npc(other);World.updateEntityRegion(other);combat.register(other);big(other);
            idle(f,combat,npc,4);big(npc);big(other);Native950Abilities.setAdrenaline(p,1000);
            f.output.clear();f.click(1430,66+13*6,-1,-1,1);
            check(Native950OffensiveAbilities.pendingAbility(p)==flurry,"Flurry queues while dual wielding");
            int otherHp=other.getHitpoints();
            int flurryHit=Native950OffensiveAbilities.hit(dualBase,dualChance,1,1,0.1,60,60,70,1,1);
            dealt=land(f,combat,npc,1.0,1.0,1.0,1.0);
            check(dealt==flurryHit&&Native950OffensiveAbilities.channelling(p)&&Native950OffensiveAbilities.channelHitsLeft(p)==7,
                    "Flurry's first delayed hit starts its eight-hit channel");
            check(otherHp-other.getHitpoints()==flurryHit,"the creature beside the player took the same hit");
            check(npc.isStunned()&&npc.isFrozen(),"Flurry stunned and bound its target");
            int landed=1;
            for(int i=0;i<10&&Native950OffensiveAbilities.channelling(p);i++){
                big(npc);big(other);int before=npc.getHitpoints();
                f.rolls.units.add(1.0);f.rolls.units.add(1.0);f.rolls.units.add(1.0);f.rolls.units.add(1.0);
                step(f,combat,npc);
                if(before-npc.getHitpoints()>0)landed++;
            }
            check(landed==8&&!Native950OffensiveAbilities.channelling(p),"all eight Flurry hits landed, one per tick");
            check(Native950OffensiveAbilities.empoweredMultiplier(flurry,100,100)==1.0
                    &&Native950OffensiveAbilities.empoweredMultiplier(flurry,50,100)==1.5
                    &&Native950OffensiveAbilities.empoweredMultiplier(flurry,10,100)==1.65
                    &&Native950OffensiveAbilities.empoweredMultiplier(assault,10,100)==1.0,
                    "Flurry's Bloodlust bonus is 1% per 1% missing life, capped at 65%");
            p.getEquipment().getItems().set(5,null);p.getEquipment().getItems().set(3,new Item(1307));
            f.drain();
        }finally{combat.detach(p);combat.clear();if(npc!=null)World.removeNPC(npc);if(other!=null)World.removeNPC(other);}
    }
    private static Native950FeatureState codec(Native950FeatureState state){
        try{java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();state.encode(new java.io.DataOutputStream(bytes));
            return Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));}
        catch(java.io.IOException e){throw new AssertionError(e);}
    }
    private static void combat(Fixture f){
        Player p=f.player;NPC npc=null,other=null;
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),f.rolls);
        try{
            WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
            check(profile!=null,"actual current-cache goblin profile");
            npc=NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            boolean reached=false;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=new WorldTile(home.getX()+d[0],home.getY()+d[1],0);
                if(World.isFloorFree(0,t.getX(),t.getY(),1)){p.setLocation(t);World.updateEntityRegion(p);if(Native950MeleeReach.canReachAdjacent(p,npc)){reached=true;break;}}}
            check(reached,"authored collision allows adjacent combat");p.setNextWorldTile(null);p.resetMasks();p.setHitpoints(1000);
            p.getSkills().setXp(Skills.ATTACK,Skills.getXPForLevel(Skills.ATTACK,99));p.getSkills().set(Skills.ATTACK,99);
            p.getSkills().setXp(Skills.STRENGTH,Skills.getXPForLevel(Skills.STRENGTH,60));p.getSkills().set(Skills.STRENGTH,60);
            p.getSkills().setXp(Skills.DEFENCE,Skills.getXPForLevel(Skills.DEFENCE,99));p.getSkills().set(Skills.DEFENCE,99);
            p.getEquipment().getItems().set(3,new Item(1307));p.getPrayer().closeAllPrayers();
            if(p.getCombatDefinitions().isAutoRetaliate())p.getCombatDefinitions().switchAutoRelatie();
            f.initFrames();combat.attach(p);combat.register(npc);check(combat.attack(p,npc)==null,"real encounter admitted");
            Native950MeleeLoadout gear=Native950MeleeLoadout.of(p);double chance=gear.hitChance(gear.main,profile);
            double base=Native950OffensiveAbilities.baseDamage(60,5,0,true,0);
            check(base==Native950OffensiveAbilities.baseDamage(gear.strengthLevel,Native950MeleeFormulas.tierFromAccuracy(gear.main.accuracy),0,true,gear.gear.strengthBonus),"bronze 2h base agrees with the loadout");
            // Bar not mounted: slot clicks are inert; Powers page closed: the book is inert but the bar is independent of it.
            Native950Abilities.closed(p,2,1);Native950Abilities.closed(p,2,5);
            check(p.getInterfaceManager().unregisterNativeOpen(1430),"bar mount released for the unmounted case");
            f.click(1430,66,-1,-1,1);check(!Native950OffensiveAbilities.pending(p),"unmounted action bar cannot queue");
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            for(int[] forged:new int[][]{{1430,66,0,-1,1},{1430,66,-1,1307,1},{1430,66,-1,-1,2},{1430,67,-1,-1,1},{1430,65,-1,-1,1},{1430,248,-1,-1,1},{1430,66+13*10,-1,-1,1}}){
                f.click(forged[0],forged[1],forged[2],forged[3],forged[4]);check(!Native950OffensiveAbilities.pending(p),"forged slot/option/item or empty slot cannot queue");}
            // The Basic Attack. This revision is post Combat Style Modernisation (the cache's own
            // Hurricane 25percent / Overpower 60percent costs and 9percent basic gain), so an ordinary
            // swing is a basic ability and generates 9percent per cast - the user's "combat does not
            // seem to generate adrenaline". Only a due swing can pay, so stepping past one is exact.
            big(npc);Native950Abilities.setAdrenaline(p,0);
            int basicTicks=0;while(Native950Abilities.adrenaline(p)==0&&basicTicks<gear.main.speed+4){step(f,combat,npc);basicTicks++;}
            check(Native950Abilities.adrenaline(p)==Native950PowersRows.BASIC_ATTACK_GAIN,
                    "one ordinary swing generated the Basic Attack's 9percent (enum 10147 row 100)");
            check(Native950PowersRows.BASIC_ATTACK_GAIN==90&&Native950PowersRows.ROWS==266&&Native950PowersRows.LAST_ROW==265,
                    "the derived constants are the cache's: 9percent gain, 264 pre-created Powers rows");
            big(npc);Native950Abilities.setAdrenaline(p,0);int hp=npc.getHitpoints();
            f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.pendingAbility(p).name.equals("Punish")&&npc.getHitpoints()==hp&&Native950Abilities.adrenaline(p)==0,"slot 1 (Punish) queues from the bar without the Powers page, without damage or payment");
            f.click(1430,66,-1,-1,1);check(!Native950OffensiveAbilities.pending(p)&&npc.getHitpoints()==hp&&Native950Abilities.adrenaline(p)==0,"repeated queued slot cancels without damage or payment");
            f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pending(p),"cancelled slot can queue again");
            // MERGE NOTE (round 5): r5/abardrag adapted this to land() and r5/adrenaline to a fixed
            // step. In the merged tree abardrag's Basic Attack check above moves the due swing, so
            // the fixed step no longer finds it - abardrag's wording is the one that holds here.
            // land() waits for the next DUE swing, which is where the queued cast is consumed.
            int punished=land(f,combat,npc,1.0,1.0);
            int max=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,110,130,1,1);
            check(punished==max&&npc.getNextHits().size()==1,"Punish from the bar deals the exact 130percent maximum with roll 1 and no critical");
            check(Native950Abilities.adrenaline(p)==gained(90)&&Native950OffensiveAbilities.remaining(p)==40&&Native950OffensiveAbilities.bloodlust(p)==stacks(p,1),"basic gain 9percent, 40-tick cooldown, one more Bloodlust");
            check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==18563,"authored Punish sequence from the bar");
            f.output.clear();f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.remaining(p)==40,"enabled queue buffers a bar ability during its own cooldown without resetting it");
            f.click(1430,66,-1,-1,1);check(!Native950OffensiveAbilities.pending(p),"cooldown-buffered request can be cancelled");
            // Between casts the weapon's own auto-attack keeps swinging on its timer, so from here every cast goes
            // through land(): the queued request is consumed at the next due swing (queue semantics), never on a
            // fixed tick, and the three-tick gate is respected before each refusal message is expected.
            // Backhand: 95-105percent, stun and bind for 3 ticks; a stunned creature neither attacks nor walks.
            idle(f,combat,npc,3);big(npc);
            f.click(1430,66+13,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Backhand"),"slot 2 queues Backhand");
            int adrenalineBefore=Native950Abilities.adrenaline(p);int dealt=land(f,combat,npc,0.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,0,1,0.1,60,95,105,1,1),"Backhand minimum 95percent with roll 0");
            check(npc.isStunned()&&npc.isFrozen(),"Backhand stunned and bound the creature");
            check(Native950Abilities.adrenaline(p)==gained(90)&&Native950OffensiveAbilities.bloodlust(p)==stacks(p,1),"second basic: its own 9percent on top of the bar, and one more Bloodlust");
            int attacksBefore=f.npcAttacks;for(int i=0;i<3;i++)step(f,combat,npc);
            check(f.npcAttacks==attacksBefore&&npc.isStunned(),"stunned creature made no attack over three real ticks");
            try{Thread.sleep(1900);}catch(InterruptedException e){Thread.currentThread().interrupt();}
            check(!npc.isStunned()&&!npc.isFrozen(),"stun and bind expire after 1.8 seconds");
            for(int i=0;i<profile.attackSpeed+2&&f.npcAttacks==attacksBefore;i++)step(f,combat,npc);
            check(f.npcAttacks>attacksBefore,"creature resumes attacking after the stun");
            // Fury: 110-130percent and +25percent critical chance on the next melee ability (Rend, 135-165percent, two Bloodlust).
            idle(f,combat,npc,3);big(npc);f.click(1430,66+13*6,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Fury"),"slot 7 queues Fury");
            adrenalineBefore=Native950Abilities.adrenaline(p);dealt=land(f,combat,npc,0.5,0.5);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,0.5,0.5,0.1,60,110,130,1,1)&&Native950OffensiveAbilities.furyCrit(p),"Fury 120percent midpoint and critical buff armed");
            check(Native950Abilities.adrenaline(p)==gained(90)&&Native950OffensiveAbilities.bloodlust(p)==stacks(p,1),"Fury: its own 9percent and one more Bloodlust");
            // r6 combatmath: Fury's buff is for "your next Melee attack" (Fury), and the 3-tick basic attack IS a melee
            // attack that fires the moment the global cooldown opens - so Rend is clicked DURING the cooldown and queued
            // (Ability queueing: "queue an ability during global cooldown ... such that it is cast after global cooldown"),
            // exactly how a player chains two abilities, and no basic attack comes between them.
            big(npc);check(Native950Abilities.globalBlocked(p),"Rend is clicked while Fury's global cooldown still runs");
            f.click(1430,66+13*7,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Rend"),"slot 8 queues Rend during the global cooldown");
            adrenalineBefore=Native950Abilities.adrenaline(p);dealt=land(f,combat,npc,1.0,0.3);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,1,0.3,0.35,60,135,165,1,1)&&dealt>Native950OffensiveAbilities.hit(base,chance,1,0.3,0.1,60,135,165,1,1),"Rend after Fury: a 0.3 roll is a critical only because of Fury");
            check(!Native950OffensiveAbilities.furyCrit(p)&&Native950OffensiveAbilities.bloodlust(p)==stacks(p,2)&&Native950OffensiveAbilities.bloodlust(p)<=4&&Native950Abilities.adrenaline(p)==gained(90),"buff consumed, Bloodlust capped at four, Rend generated its own 9percent");
            // Hurricane: enhanced, 25percent, two-handed only, second hit on target and neighbours, four Bloodlust for a third, cooldown -5 per creature.
            idle(f,combat,npc,3);f.output.clear();Native950Abilities.setAdrenaline(p,240);f.click(1430,66+13*3,-1,-1,1);
            check(!Native950OffensiveAbilities.pending(p)&&f.message("need 25.0% adrenaline"),"Hurricane refused below 25percent");
            other=NPC.createNative950(12353,new WorldTile(p.getX(),p.getY()+1,0),profile.size);if(!World.isFloorFree(0,p.getX(),p.getY()+1,1)){World.removeNPC(other);other=NPC.createNative950(12353,new WorldTile(p.getX(),p.getY()-1,0),profile.size);}
            World.addNative950Npc(other);World.updateEntityRegion(other);combat.register(other);big(other);int otherHp=other.getHitpoints();
            Native950Abilities.setAdrenaline(p,300);big(npc);f.click(1430,66+13*3,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Hurricane"),"Hurricane queues at 30percent");
            dealt=land(f,combat,npc,1,1,1,1,1,1,1,1,1,1,1,1);
            int h1=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,135,165,1,1),h2=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,155,185,1,1),h3=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,75,95,1,1);
            check(dealt==h1+h2+h3&&npc.getNextHits().size()==3,"primary target took the 165/185/95percent maxima as three hitsplats");
            check(otherHp-other.getHitpoints()==h2+h3&&other.getNextHits().size()==2,"adjacent creature took the second and Bloodlust-empowered third hit");
            check(bloodlustBeforeStrike>=4&&Native950OffensiveAbilities.bloodlust(p)==bloodlustBeforeStrike-4&&Native950Abilities.adrenaline(p)==spent(250),"four Bloodlust spent, 25percent paid");
            check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("hurricane"))==34-10,"two creatures hit: cooldown shortened by ten ticks");
            check(combat.engagedTarget(p)==npc,"area hit never steals the encounter");
            check(other.isNative950CombatEngaged(),"the struck neighbour turned on the player like a chinchompa splash victim");
            // Regression (failed before the fix): a despawned secondary creature retires only itself; the removal path
            // used to call stop(target) and ended the player's primary encounter with the creature it was fighting.
            World.removeNPC(other);other=null;step(f,combat,npc);
            check(combat.engagedTarget(p)==npc&&Native950Abilities.idleTicks(p)==0,"despawned area victim leaves the primary encounter and combat stance intact");
            // Overpower: ultimate, 60percent, 520-570percent.
            idle(f,combat,npc,3);f.output.clear();f.click(1430,66+13*4,-1,-1,1);check(!Native950OffensiveAbilities.pending(p)&&f.message("need 60.0% adrenaline"),"Overpower refused at 5percent");
            Native950Abilities.setAdrenaline(p,600);big(npc);f.click(1430,66+13*4,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Overpower"),"slot 5 queues Overpower at 60percent");
            dealt=land(f,combat,npc,0.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,0,1,0.1,60,520,570,1,1)&&Native950Abilities.adrenaline(p)==spent(600),"Overpower 520percent minimum and the whole 60percent spent");
            check(Native950OffensiveAbilities.bloodlust(p)==bloodlustBeforeStrike,"ultimates generate no Bloodlust");
            // Dismember: enhanced at no cost; first hit now, seven more bleed hits every two ticks, healing 4percent. The swing is
            // cancelled after the cast (the creature stays engaged and retaliating) so only bleed damage lands in the window.
            idle(f,combat,npc,3);big(npc);p.setHitpoints(500);f.click(1430,66+13*5,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Dismember"),"Dismember queues at zero adrenaline");
            dealt=land(f,combat,npc,1.0);int bleed=Native950OffensiveAbilities.bleedHit(base,1.0,Native950AbilityBook.byName("dismember"));
            check(dealt==bleed&&Native950OffensiveAbilities.bleeds(p)==1&&Native950Abilities.adrenaline(p)==spent(0),"first 35percent bleed hit lands on the cast tick and schedules the bleed, at no adrenaline cost");
            combat.cancelAttack(p);check(combat.engagedTarget(p)==null&&Native950OffensiveAbilities.bleeds(p)==1,"cancelled swing keeps the scheduled bleed");
            int total=bleed,hits=1;
            for(int tick=1;tick<=14;tick++){int prior=npc.getHitpoints();f.rolls.units.add(1.0);step(f,combat,npc);int now=prior-npc.getHitpoints();
                if(tick%2==0){check(now==bleed,"bleed hit "+(tick/2+1)+" every second tick");total+=now;hits++;}else check(now==0,"no bleed on odd ticks");}
            check(hits==8&&total==8*bleed&&Native950OffensiveAbilities.bleeds(p)==0,"eight bleed hits then the bleed ends");
            check(p.getHitpoints()>=500,"healing never reduces life points (4percent of small hits rounds to zero)");
            int settled=npc.getHitpoints();f.rolls.units.add(1.0);step(f,combat,npc);check(npc.getHitpoints()==settled,"no ninth hit");
            check(combat.attack(p,npc)==null,"swing resumed for the next casts");
            // Barge: 75-95percent and an 11-tick bind (no stun); this fixture tests adjacent contact.
            idle(f,combat,npc,3);big(npc);f.click(1430,66+13*9,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Barge"),"slot 10 queues Barge");
            dealt=land(f,combat,npc,1.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,75,95,1,1)&&npc.isFrozen()&&!npc.isStunned(),"Barge 95percent maximum binds without stunning");
            // Adaptive Strike: 12percent adrenaline; two-handed gives one 120-140percent hit, dual wielding two 60-75percent hits.
            idle(f,combat,npc,3);big(npc);Native950Abilities.setAdrenaline(p,0);f.click(1430,66+13*8,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Adaptive Strike"),"slot 9 queues Adaptive Strike");
            dealt=land(f,combat,npc,1.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,60,120,140,1,1)&&npc.getNextHits().size()==1&&Native950Abilities.adrenaline(p)==gained(120),"two-handed Adaptive Strike: one 140percent hit and 12percent adrenaline");
            idle(f,combat,npc,9);
            p.getEquipment().getItems().set(3,new Item(1277));p.getEquipment().getItems().set(5,new Item(25716));
            check(Native950OffensiveAbilities.equipmentAllowed(p)&&Native950MeleeLoadout.of(p).offhand()!=null,"bronze sword with an admitted off-hand black sword dual wields");
            Native950MeleeLoadout dual=Native950MeleeLoadout.of(p);double dualBase=Native950OffensiveAbilities.baseDamage(dual.strengthLevel,Native950MeleeFormulas.tierFromAccuracy(dual.main.accuracy),Native950MeleeFormulas.tierFromAccuracy(dual.offhand().accuracy),false,dual.gear.strengthBonus);
            double dualChance=dual.hitChance(dual.main,profile);
            big(npc);f.click(1430,66+13*8,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Adaptive Strike"),"Adaptive Strike queues dual wielded");
            dealt=land(f,combat,npc,0.0,1.0,1.0,1.0);
            int lo=Native950OffensiveAbilities.hit(dualBase,dualChance,0,1,0.1,60,60,75,1,1),hi=Native950OffensiveAbilities.hit(dualBase,dualChance,1,1,0.1,60,60,75,1,1);
            check(dealt==lo+hi&&npc.getNextHits().size()==2,"dual-wield Adaptive Strike: two hits of 60 and 75percent as two hitsplats");
            idle(f,combat,npc,3);Native950Abilities.setAdrenaline(p,300);f.output.clear();f.click(1430,66+13*3,-1,-1,1);check(!Native950OffensiveAbilities.pending(p)&&f.message("two-handed weapon"),"Hurricane refused without a two-handed weapon");
            p.getEquipment().getItems().set(3,new Item(1307));p.getEquipment().getItems().set(5,null);
            // The Powers book path shares the queue: Rend from 1450:3 child 16 with the page open, refused when closed.
            idle(f,combat,npc,14);p.getInterfaceManager().registerNativeOpen(1450,1448,3);Native950Abilities.opened(p,2,1);f.drain();
            big(npc);f.click(1450,3,16,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Rend"),"Powers Melee child 16 queues Rend");
            dealt=land(f,combat,npc,0.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,0,1,0.1,60,135,165,1,1)&&Native950OffensiveAbilities.bloodlust(p)==4,"Rend from the book: 135percent minimum; Barge, two Adaptive Strikes and Rend's two stacks cap at four");
            Native950Abilities.closed(p,2,1);idle(f,combat,npc,17);f.click(1450,3,16,-1,1);check(!Native950OffensiveAbilities.pending(p),"closed page rejects the book input");
            f.click(1430,66+13*7,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Rend"),"the bar still reaches Rend with the page closed");
            p.getInterfaceManager().registerNativeOpen(590,1477,71);int held=Native950Abilities.adrenaline(p);markBasics(f);
            for(int i=0;i<12&&Native950OffensiveAbilities.pending(p);i++){f.rolls.units.add(1.0);f.rolls.units.add(1.0);step(f,combat,npc);}
            check(!Native950OffensiveAbilities.pending(p)&&Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("rend"))==0&&Native950Abilities.adrenaline(p)==Math.min(Native950AbilityBook.MAX,held+fromBasics(f))&&Native950OffensiveAbilities.bloodlust(p)==4,
                    "replaced HUD mount cannot spend a queued bar cast: the ordinary swing continues but no cooldown, adrenaline or Bloodlust is paid");
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            // Anticipation from the bar: type 3 row 1, no target needed, stun immunity and 9percent.
            Native950Abilities.reset(p);f.click(1430,66+13*2,-1,-1,1);
            check(Native950Abilities.stunImmune(p)&&Native950Abilities.adrenaline(p)==90&&Native950Abilities.remaining(p)==41,"slot 3 Anticipation activates from the bar");
            f.output.clear();f.click(1430,66+13*2,-1,-1,1);check(f.message("still recharging")&&Native950Abilities.adrenaline(p)==90,"Anticipation cooldown refusal from the bar");
            p.getSkills().set(Skills.DEFENCE,2);Native950Abilities.reset(p);f.ticks(41);f.output.clear();f.click(1430,66+13*2,-1,-1,1);
            check(!Native950Abilities.stunImmune(p)&&f.message("level 3 Defence"),"drained Defence level refused from the bar");p.getSkills().set(Skills.DEFENCE,99);
            // Drain: leaving combat holds the stance for 17 ticks then empties the bar 5percent per two ticks; a stopped encounter no longer marks combat.
            Native950Abilities.reset(p);combat.stop(p);Native950Abilities.setAdrenaline(p,300);
            long idleAt=Native950Abilities.idleTicks(p);idle(f,combat,npc,(int)(17-idleAt));check(Native950Abilities.adrenaline(p)==300,"stance holds 30percent through the 17th idle tick");
            idle(f,combat,npc,1);check(Native950Abilities.adrenaline(p)==250,"18th idle tick drains 5percent");
            idle(f,combat,npc,10);check(Native950Abilities.adrenaline(p)==0,"drained to zero by the 28th idle tick");
            check(combat.attack(p,npc)==null,"re-engage");f.output.clear();f.click(1430,66+13*4,-1,-1,1);check(f.message("need 60.0% adrenaline"),"drained bar cannot afford the ultimate");
            f.drain();
        }finally{combat.detach(p);combat.clear();if(npc!=null)World.removeNPC(npc);if(other!=null)World.removeNPC(other);}
    }
    /**
     * The style dimension end to end: the Powers Ranged and Magic pages, the ranged and magic rows
     * from the bar and from the book, the combat-mode menu, Revolution and the cooldown overlay.
     */
    private static void styles(Fixture f){
        Player p=f.player;NPC npc=null,other=null;
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),f.rolls);
        try{
            WorldTile home=new WorldTile(3258,3235,0);Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);
            npc=NPC.createNative950(12353,home,profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            boolean reached=false;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=new WorldTile(home.getX()+d[0],home.getY()+d[1],0);
                if(World.isFloorFree(0,t.getX(),t.getY(),1)){p.setLocation(t);World.updateEntityRegion(p);if(Native950MeleeReach.canReachAdjacent(p,npc)){reached=true;break;}}}
            check(reached,"adjacent tile for the ranged and magic encounters");
            p.setNextWorldTile(null);p.resetMasks();p.setHitpoints(1000);
            for(int skill:new int[]{Skills.RANGE,Skills.MAGIC}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}
            f.bare();f.emptyBackpack();f.equip(3,841);f.equip(13,882,1000);   // Shortbow (two handed, tier 5) + bronze arrows (tier 1)
            Native950Abilities.reset(p);
            for(int slot=1;slot<=14;slot++)Native950ActionBar.command(p,new String[]{String.valueOf(slot),"clear"});
            Native950RangedLoadout ranged=Native950RangedLoadout.of(p);
            check(ranged!=null&&ranged.ammunition!=null&&ranged.main.twoHanded(),"shortbow with bronze arrows resolves as a two-handed ranged loadout");
            f.initFrames();combat.attach(p);combat.register(npc);check(combat.attack(p,npc)==null,"ranged encounter admitted");
            Native950AbilityLoadout resolved=combat.abilityLoadout(p);
            check(resolved!=null&&resolved.style==Native950CombatStyles.RANGED&&resolved.twoHanded&&!resolved.dualWield,"the ability loadout resolves as ranged");
            double base=Native950OffensiveAbilities.baseDamage(ranged.rangedLevel,ranged.main.tier,0,true,ranged.gear.strengthBonus,ranged.ammunition.tier);
            check(resolved.base==base&&resolved.base<Native950OffensiveAbilities.baseDamage(ranged.rangedLevel,ranged.main.tier,0,true,ranged.gear.strengthBonus,ranged.main.tier),
                    "ranged ability damage is capped by the ammunition tier, not the weapon tier");
            double chance=ranged.hitChance(ranged.main,profile);
            check(resolved.chance==chance&&resolved.critLevel==99&&resolved.animationKey==ranged.main.struct,"ranged hit chance, critical scale and animation key");
            // A melee row cannot be driven by a ranged loadout, and the Ranged level gates its own rows.
            Native950ActionBar.command(p,new String[]{"1","piercing shot"});Native950ActionBar.command(p,new String[]{"2","binding shot"});
            Native950ActionBar.command(p,new String[]{"3","ricochet"});Native950ActionBar.command(p,new String[]{"4","punish"});
            big(npc);f.output.clear();f.click(1430,66+13*3,-1,-1,1);
            check(!Native950OffensiveAbilities.pending(p)&&f.message("needs a melee weapon"),"a melee row is refused while a bow is wielded");
            p.getSkills().set(Skills.RANGE,66);f.output.clear();f.click(1430,66+13*2,-1,-1,1);
            check(!Native950OffensiveAbilities.pending(p)&&f.message("level 67 Ranged"),"Ricochet is gated on the Ranged level");
            p.getSkills().set(Skills.RANGE,99);
            // Piercing Shot: two separate hits of 45-55 %, +9 % adrenaline, one arrow debited per shot.
            Ability piercing=Native950AbilityBook.byName("piercing shot");
            int arrows=p.getEquipment().getItem(13).getAmount();
            big(npc);f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==piercing,"slot 1 queues Piercing Shot");
            int dealt=land(f,combat,npc,1.0,1.0,0.0,1.0,1.0);
            int h1=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,45,55,1,1),h2=Native950OffensiveAbilities.hit(base,chance,0,1,0.1,99,45,55,1,1);
            check(dealt==h1+h2&&npc.getNextHits().size()==2,"Piercing Shot landed two hitsplats of 55 % and 45 %");
            for(com.rs.game.Hit hit:npc.getNextHits())check(hit.getLook()==com.rs.game.Hit.HitLook.RANGE_DAMAGE,"both Piercing Shot hitsplats are ranged");
            check(Native950Abilities.adrenaline(p)==gained(90)&&Native950OffensiveAbilities.remaining(p,piercing)==5,"Piercing Shot: 9 % adrenaline and a five-tick cooldown");
            check(p.getEquipment().getItem(13).getAmount()<arrows,"the shot still debited ammunition");
            // Binding Shot: 65-75 %, a two-tick stun and a sixteen-tick bind - two different durations.
            idle(f,combat,npc,3);big(npc);f.click(1430,66+13,-1,-1,1);
            check(Native950OffensiveAbilities.pendingAbility(p).name.equals("Binding Shot"),"slot 2 queues Binding Shot");
            dealt=land(f,combat,npc,0.5,1.0,1.0);
            check(dealt==Native950OffensiveAbilities.hit(base,chance,0.5,1,0.1,99,65,75,1,1),"Binding Shot 70 % midpoint");
            check(npc.isStunned()&&npc.isFrozen(),"Binding Shot stunned and bound the creature");
            try{Thread.sleep(1900);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
            check(!npc.isStunned()&&npc.isFrozen(),"the two-tick stun expired while the sixteen-tick bind is still running");
            // Ricochet: with no second creature in range both missing secondaries hit the target instead.
            Ability ricochet=Native950AbilityBook.byName("ricochet");
            idle(f,combat,npc,14);big(npc);f.click(1430,66+13*2,-1,-1,1);
            check(Native950OffensiveAbilities.pendingAbility(p)==ricochet,"slot 3 queues Ricochet");
            dealt=land(f,combat,npc,1.0,1.0,1.0,1.0,1.0,1.0,1.0);
            int primary=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,75,85,1,1);
            int missing=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,15,20,1,1);
            check(dealt==primary&&npc.getNextHits().size()==1,"Ricochet primary lands before its returning projectiles");
            int beforeReturns=npc.getHitpoints();for(int i=0;i<4;i++)f.rolls.units.add(1.0);step(f,combat,npc);
            check(beforeReturns-npc.getHitpoints()==2*missing&&npc.getNextHits().size()==2,"Ricochet with no neighbour returns two 20 % projectiles on the following tick");
            // With one registered creature within five tiles of the target only one shot goes missing.
            other=NPC.createNative950(12353,new WorldTile(npc.getX(),npc.getY()+2,0),profile.size);
            if(!World.isFloorFree(0,npc.getX(),npc.getY()+2,1)){World.removeNPC(other);other=NPC.createNative950(12353,new WorldTile(npc.getX()+2,npc.getY(),0),profile.size);}
            World.addNative950Npc(other);World.updateEntityRegion(other);combat.register(other);big(other);
            check(combat.chainTargets(p,npc,2,5).size()==2&&combat.chainTargets(p,npc,2,0).size()==1,"chainTargets measures from the target at the ability's own radius");
            idle(f,combat,npc,17);big(npc);big(other);int otherHp=other.getHitpoints();
            f.click(1430,66+13*2,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==ricochet,"Ricochet queues again");
            dealt=land(f,combat,npc,1.0,1.0,1.0,1.0,1.0,1.0,1.0);
            check(dealt==primary&&npc.getNextHits().size()==1,"Ricochet primary still lands first with one neighbour");
            check(otherHp-other.getHitpoints()==primary&&other.getNextHits().size()==1,"the neighbour took one 85 % ricochet");
            for(com.rs.game.Hit hit:other.getNextHits())check(hit.getLook()==com.rs.game.Hit.HitLook.RANGE_DAMAGE,"a ranged secondary hit is painted as ranged");
            beforeReturns=npc.getHitpoints();f.rolls.units.add(1.0);f.rolls.units.add(1.0);step(f,combat,npc);
            check(beforeReturns-npc.getHitpoints()==missing&&npc.getNextHits().size()==1,"one missing Ricochet projectile returns on the following tick");
            check(combat.engagedTarget(p)==npc,"a ricochet never steals the encounter");
            World.removeNPC(other);other=null;
            // The Powers Ranged page (1456:1, script 8423) reaches the same queue; the Melee page does not.
            idle(f,combat,npc,17);p.getInterfaceManager().registerNativeOpen(1456,1448,3);Native950Abilities.opened(p,2,2);f.drain();
            // Verify round 5: the Ranged page's emitted mask, not only its clicks and drops. Three
            // of the five Powers surfaces were asserted on the wire; 1456 and 1459 were not.
            check(Integer.valueOf(Native950ActionBarEvents.POWERS_ROW_EVENTS).equals(f.events(1456,1,5,5))
                    &&clientStartsADrag(Native950ActionBarEvents.POWERS_ROW_EVENTS),
                    "the Powers Ranged page arms Ricochet with 0x800002, which passes the client's begin-drag gate");
            f.drag(1456,1,5,-1,1430,66+13*8,-1,-1);
        check(Native950ActionBar.ability(p,8)==Native950AbilityBook.byName("ricochet"),"a Powers Ranged child drops onto a bar slot");
        Native950ActionBar.command(p,new String[]{"9","clear"});
        big(npc);f.click(1456,1,1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==piercing,"Powers Ranged child 1 queues Piercing Shot");
            land(f,combat,npc,1.0,1.0,1.0,1.0,1.0);
            f.output.clear();f.click(1456,1,99,-1,1);check(!Native950OffensiveAbilities.pending(p),"an unknown Ranged row stays inert");
            Native950Abilities.closed(p,2,2);idle(f,combat,npc,6);f.click(1456,1,1,-1,1);
            check(!Native950OffensiveAbilities.pending(p),"the closed Ranged page rejects the book input");
            check(Native950ActionBar.ability(p,0)==piercing,"the bar still reaches the same row with the page closed");
            // Magic: the same contract with the spell tier as the cap and no rune cost at all.
            combat.stop(p);
            magic(f,combat,npc,profile);
            combatMode(f,combat,npc);
        }finally{combat.detach(p);combat.clear();if(npc!=null)World.removeNPC(npc);if(other!=null)World.removeNPC(other);}
    }
    private static void magic(Fixture f,Native950MeleeCombat combat,NPC npc,Native950NpcCombatProfile profile){
        Player p=f.player;
        f.bare();f.emptyBackpack();f.equip(3,1381);                      // Staff of air: tier 5, two handed, supplies air runes
        check(Native950Magic.setAutocast(p,14796),"Water Surge selected as the active spell");
        f.give(555,500);                                                  // Water runes: the half of the bill the staff does not supply
        Native950Abilities.reset(p);
        for(int slot=1;slot<=14;slot++)Native950ActionBar.command(p,new String[]{String.valueOf(slot),"clear"});
        Native950ActionBar.command(p,new String[]{"1","impact"});Native950ActionBar.command(p,new String[]{"2","combust"});
        Native950ActionBar.command(p,new String[]{"3","dragon breath"});
        big(npc);
        check(combat.attack(p,npc)==null,"magic encounter admitted");
        Native950AbilityLoadout resolved=combat.abilityLoadout(p);
        Native950Magic.Spell spell=Native950Magic.selected(p);
        check(resolved!=null&&resolved.style==Native950CombatStyles.MAGIC&&spell!=null&&spell.struct==14796,"the ability loadout resolves as magic on the selected spell");
        // The Powers Magic page (1459:1, script 8423) and a drag from it onto a bar slot.
        p.getInterfaceManager().registerNativeOpen(1459,1448,3);Native950Abilities.opened(p,2,3);f.drain();
        check(Integer.valueOf(Native950ActionBarEvents.POWERS_ROW_EVENTS).equals(f.events(1459,1,6,6)),
                "the Powers Magic page arms Dragon Breath with 0x800002 too, so all five surfaces are checked on the wire");
        f.drag(1459,1,6,-1,1430,66+13*9,-1,-1);
        check(Native950ActionBar.ability(p,9)==Native950AbilityBook.byName("dragon breath"),"a Powers Magic child drops onto a bar slot");
        f.output.clear();f.drag(1459,1,99,-1,1430,66+13*10,-1,-1);
        check(Native950ActionBar.ability(p,10)==null&&f.message("supported abilities"),"an unregistered Magic row cannot be placed");
        Native950ActionBar.command(p,new String[]{"10","clear"});
        int cap=Native950Magic.damageScale(spell,99,5);
        double base=Native950OffensiveAbilities.baseDamage(99,5,0,true,0,cap);
        check(resolved.base==base&&resolved.animationKey>=0,"magic ability damage uses the spell tier as its cap");
        double chance=resolved.chance;
        // An ability is not a spell: it pays no runes at all, while every ordinary cast between the
        // casts pays exactly the five water runes the staff of air does not supply.
        Ability impact=Native950AbilityBook.byName("impact");
        int expected=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,65,75,1,1);
        f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==impact,"slot 1 queues Impact");
        boolean landed=false;
        for(int attempt=0;attempt<12&&!landed;attempt++){
            int runes=f.amount(555),hp=npc.getHitpoints();boolean queued=Native950OffensiveAbilities.pending(p);
            f.rolls.units.add(1.0);f.rolls.units.add(1.0);big(npc);hp=npc.getHitpoints();step(f,combat,npc);
            if(queued&&!Native950OffensiveAbilities.pending(p)){
                landed=true;
                check(Native950AbilityCharges.available(p,impact)==1&&Native950OffensiveAbilities.remaining(p,impact)==0,"Impact spends one independently recharging charge, leaving its second level-54 charge ready");
                check(hp-npc.getHitpoints()==expected&&npc.getNextHits().size()==1,"Impact dealt its 75 % maximum");
                check(f.amount(555)==runes,"the magic ability paid no runes at all");
                for(com.rs.game.Hit hit:npc.getNextHits())check(hit.getLook()==com.rs.game.Hit.HitLook.MAGIC_DAMAGE,"the magic ability hitsplat is magic");
                check(npc.isStunned()&&npc.isFrozen(),"Impact stunned and bound the creature for three ticks");
            } else check(f.amount(555)==runes||runes-f.amount(555)==5,"an ordinary cast pays exactly five water runes");
        }
        check(landed,"Impact landed from the bar");
        // With the runes gone the ordinary cast the ability replaced can no longer be paid for.
        f.emptyBackpack();check(f.amount(555)==0,"the water runes are gone");
        f.output.clear();idle(f,combat,npc,8);
        check(f.message("cannot supply the ammunition or runes"),"an ordinary cast without runes is refused where the ability needed none");
        // Combust: ten equal hits every three ticks, no healing, and it marks the creature as burning.
        f.give(555,500);check(combat.attack(p,npc)==null,"re-engage with runes");
        Ability combust=Native950AbilityBook.byName("combust");
        Native950Abilities.reset(p);big(npc);p.setHitpoints(500);
        f.click(1430,66+13,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==combust,"slot 2 queues Combust");
        int first=land(f,combat,npc,1.0);
        int burn=Native950OffensiveAbilities.bleedHit(base,1.0,combust);
        check(first==burn&&Native950OffensiveAbilities.bleeds(p)==1&&Native950OffensiveAbilities.burning(p,npc),"the first burn hit landed and the creature is burning");
        combat.cancelAttack(p);
        int hits=1,total=first,life=p.getHitpoints();
        for(int tick=1;tick<=27;tick++){int before=npc.getHitpoints();f.rolls.units.add(0.0);step(f,combat,npc);int now=before-npc.getHitpoints();
            if(tick%3==0){check(now==burn,"burn hit "+(tick/3+1)+" repeats the first roll exactly");total+=now;hits++;}
            else check(now==0,"no burn damage between the three-tick beats");}
        check(hits==10&&total==10*burn&&Native950OffensiveAbilities.bleeds(p)==0&&!Native950OffensiveAbilities.burning(p,npc),"ten burn hits then the burn ends");
        check(p.getHitpoints()==life,"a burn never heals the caster");
        int settled=npc.getHitpoints();f.rolls.units.add(0.0);step(f,combat,npc);check(npc.getHitpoints()==settled,"no eleventh burn hit");
        // Dragon Breath: a cone of up to four, and 1.25x against a burning creature.
        Ability breath=Native950AbilityBook.byName("dragon breath");
        check(combat.attack(p,npc)==null,"re-engage for the cone");
        Native950Abilities.reset(p);big(npc);f.click(1430,66+13*2,-1,-1,1);
        check(Native950OffensiveAbilities.pendingAbility(p)==breath,"slot 3 queues Dragon Breath");
        int dealt=land(f,combat,npc,1.0,1.0);
        check(dealt==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,110,130,1,1),"Dragon Breath 130 % maximum against an unburnt creature");
        idle(f,combat,npc,12);Native950Abilities.reset(p);big(npc);
        f.click(1430,66+13,-1,-1,1);land(f,combat,npc,1.0);check(Native950OffensiveAbilities.burning(p,npc),"Combust re-applied");
        idle(f,combat,npc,3);big(npc);f.click(1430,66+13*2,-1,-1,1);
        check(Native950OffensiveAbilities.pendingAbility(p)==breath,"Dragon Breath queues onto a burning creature");
        int burnt=landMax(f,combat,npc,1.0,1.0);
        int plain=Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,110,130,1,1);
        check(burnt==Native950OffensiveAbilities.hit(base,chance,1,1,0.1,99,110,130,1.25,1)&&burnt>plain,"Dragon Breath deals 1.25x to a combusting creature");
        Native950Abilities.closed(p,2,3);
        f.output.clear();f.click(1459,1,6,-1,1);check(!Native950OffensiveAbilities.pending(p),"the closed Magic page rejects the book input");
        Native950OffensiveAbilities.reset(p,true);
    }
    /** The combat-mode menu on 1430:256, the Classic varbit, Revolution and the cooldown overlay. */
    private static void combatMode(Fixture f,Native950MeleeCombat combat,NPC npc){
        Player p=f.player;
        check(Native950ActionBar.mode(p)==Native950ActionBar.MODE_FULL_MANUAL&&!Native950ActionBar.classic(p)&&!Native950ActionBar.revolution(p),"a fresh session is Full manual");
        // Ops 7, 8 and 9 of the gear sprite; every other op of that menu leaves the mode alone.
        for(int option:new int[]{1,2,3,4,6,10}){f.click(1430,256,-1,-1,option);check(Native950ActionBar.mode(p)==Native950ActionBar.MODE_FULL_MANUAL,"op "+option+" of the settings menu is not a combat mode");}
        f.click(1430,256,0,-1,8);check(Native950ActionBar.mode(p)==Native950ActionBar.MODE_FULL_MANUAL,"a forged slot on the settings menu is refused");
        f.click(1430,256,-1,995,8);check(Native950ActionBar.mode(p)==Native950ActionBar.MODE_FULL_MANUAL,"a forged item on the settings menu is refused");
        f.output.clear();f.click(1430,256,-1,-1,9);
        check(Native950ActionBar.classic(p)&&Integer.valueOf(1).equals(f.varbit(Native950ActionBar.CLASSIC_VARBIT))&&f.message("Combat mode: Classic"),"op 9 selects Classic and publishes varbit 27168");
        check(p.getVarsManager().getBitValue(Native950ActionBar.CLASSIC_VARBIT)==1,"the engine's own varbit definition agrees");
        Native950ActionBar.command(p,new String[]{"1","impact"});
        big(npc);check(combat.attack(p,npc)==null,"encounter for the Classic refusal");
        f.output.clear();f.click(1430,66,-1,-1,1);
        check(!Native950OffensiveAbilities.pending(p)&&f.message("Classic combat mode"),"Classic combat mode refuses the offensive Impact ability");
        f.output.clear();f.click(1430,256,-1,-1,7);
        check(Native950ActionBar.mode(p)==Native950ActionBar.MODE_FULL_MANUAL&&Integer.valueOf(0).equals(f.varbit(Native950ActionBar.CLASSIC_VARBIT)),"op 7 returns to Full manual and clears the varbit");
        f.output.clear();f.click(1430,256,-1,-1,8);
        check(Native950ActionBar.revolution(p)&&Integer.valueOf(0).equals(f.varbit(Native950ActionBar.CLASSIC_VARBIT))&&f.message("Combat mode: Revolution"),"op 8 selects Revolution without any Classic flag");
        // Revolution: nothing is clicked from here on. The first ready basic of the bar fires itself.
        for(int slot=1;slot<=14;slot++)Native950ActionBar.command(p,new String[]{String.valueOf(slot),"clear"});
        Native950ActionBar.command(p,new String[]{"1","dragon breath"});Native950ActionBar.command(p,new String[]{"2","impact"});
        Ability breath=Native950AbilityBook.byName("dragon breath"),impact2=Native950AbilityBook.byName("impact");
        Native950Abilities.reset(p);big(npc);check(combat.attack(p,npc)==null,"encounter for Revolution");
        // Admission first: a locked player, an unmounted bar and a Classic mode all keep it silent.
        p.lock();until(f,combat,npc,breath,4);check(Native950OffensiveAbilities.remaining(p,breath)==0&&!Native950OffensiveAbilities.pending(p),"a locked player's Revolution never fires");p.unlock();
        check(p.getInterfaceManager().unregisterNativeOpen(1430),"bar mount released for the unmounted Revolution case");
        until(f,combat,npc,breath,4);check(Native950OffensiveAbilities.remaining(p,breath)==0,"an unmounted bar's Revolution never fires");
        p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        Native950Abilities.reset(p);big(npc);check(combat.attack(p,npc)==null,"re-engage after the refused Revolution windows");
        until(f,combat,npc,breath,10);
        check(Native950OffensiveAbilities.remaining(p,breath)>0&&Native950Abilities.adrenaline(p)==gained(90),"Revolution fired slot 1 with no input at all");
        check(Native950OffensiveAbilities.remaining(p,impact2)==0,"only the first ready slot fired");
        until(f,combat,npc,impact2,10);
        check(Native950OffensiveAbilities.remaining(p,impact2)>0,"the next swing took slot 2 while slot 1 recharges");
        // The slot count and the kind filter bound it.
        Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
        check(Native950ActionBar.command(p,new String[]{"revo","1","basic"}).contains("first 1 slot"),"Revolution slot count command");
        until(f,combat,npc,breath,10);
        check(Native950OffensiveAbilities.remaining(p,breath)>0&&Native950OffensiveAbilities.remaining(p,impact2)==0,"a one-slot Revolution never reaches slot 2");
        Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
        check(Native950ActionBar.command(p,new String[]{"revo","14","ultimate"}).contains("kinds 4"),"Revolution kind filter command");
        markBasics(f);until(f,combat,npc,breath,10);
        check(Native950OffensiveAbilities.remaining(p,breath)==0&&Native950OffensiveAbilities.remaining(p,impact2)==0&&Native950Abilities.adrenaline(p)==fromBasics(f),
                "an ultimates-only Revolution triggers none of the basics on the bar: the bar moved by the basic attacks alone");
        check(Native950ActionBar.command(p,new String[]{"revo","0","basic"}).startsWith("Revolution slots must be")
                &&Native950ActionBar.command(p,new String[]{"revo","3","nonsense"}).startsWith("Unknown ability kind"),"bounded Revolution command");
        Native950ActionBar.command(p,new String[]{"revo","14","basic"});
        f.output.clear();Native950ActionBar.command(p,new String[]{"mode","full"});f.drain();
        check(!Native950ActionBar.revolution(p),"the command route reaches the same mode state");
        // The cooldown overlay: script 9524 on the slot's own host component with a 1..100 progress
        // value, and COOLDOWN_CLEAR once the row is ready again.
        Native950OffensiveAbilities.reset(p,true);Native950Abilities.reset(p);
        Ability impact=Native950AbilityBook.byName("impact");
        for(int slot=1;slot<=14;slot++)Native950ActionBar.command(p,new String[]{String.valueOf(slot),"clear"});
        Native950ActionBar.command(p,new String[]{"1","impact"});
        idle(f,combat,npc,3);big(npc);f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==impact,"Impact queued for the overlay check");
        f.output.clear();land(f,combat,npc,1.0,1.0);
        check(Native950AbilityCharges.available(p,impact)==1&&Native950ActionBar.overlay(p,0)==Native950ActionBar.COOLDOWN_CLEAR,"a ready second Impact charge keeps the overlay clear");
        idle(f,combat,npc,3);f.click(1430,66,-1,-1,1);check(Native950OffensiveAbilities.pendingAbility(p)==impact,"the second Impact charge queues for the overlay check");
        f.output.clear();land(f,combat,npc,1.0,1.0);
        check(Native950AbilityCharges.available(p,impact)==0,"both Impact charges are now recharging independently");
        int[] args=f.script(Native950ActionBar.COOLDOWN_SCRIPT);
        check(args!=null&&args.length==3&&args[0]==((1430<<16)|Native950ActionBar.overlayComponent(0))&&args[1]==Native950ActionBar.COOLDOWN_SIZE,
                "the cast ran script 9524 on slot 1's own host component");
        check(args[2]>=1&&args[2]<=100&&args[2]==Native950ActionBar.overlay(p,0),"the published progress is the row's own cooldown completion");
        int firstProgress=args[2];
        f.output.clear();idle(f,combat,npc,4);args=f.script(Native950ActionBar.COOLDOWN_SCRIPT);
        check(args!=null&&args[2]>firstProgress&&args[2]<=100,"the overlay advances as the cooldown runs down");
        f.output.clear();idle(f,combat,npc,impact.cooldown);
        args=f.script(Native950ActionBar.COOLDOWN_SCRIPT);
        check(args!=null&&args[2]==Native950ActionBar.COOLDOWN_CLEAR&&Native950ActionBar.overlay(p,0)==Native950ActionBar.COOLDOWN_CLEAR,
                "a ready row clears its overlay");
        check(Native950ActionBar.progress(p,Native950AbilityBook.byName("anticipation"))==Native950ActionBar.COOLDOWN_CLEAR,"an unused Defence row has no overlay");
        combat.stop(p);
    }
    /** Steps until Revolution has put the row on cooldown, or the bound is reached; no input at all. */
    private static void until(Fixture f,Native950MeleeCombat combat,NPC npc,Ability a,int bound){
        for(int i=0;i<bound&&Native950OffensiveAbilities.remaining(f.player,a)==0;i++){
            big(npc);mark(f);f.rolls.units.add(1.0);f.rolls.units.add(1.0);step(f,combat,npc);
        }
    }
    private static void big(NPC npc){npc.setHitpoints(50000);}
    /**
     * r5 adrenaline: the ordinary swings between two casts are basic attacks now, and a basic attack
     * generates 9% (RS3 wiki, <i>Basic attacks</i>), so a cast's own economics can no longer be
     * asserted as a running total. {@link #land}, {@link #landMax} and {@link #mark} record the bar
     * at the moment the cast is paid for, and every cast is asserted as an exact delta from it.
     */
    private static int adrenalineBeforeStrike,basicAttacksAt;
    private static void mark(Fixture f){adrenalineBeforeStrike=Native950Abilities.adrenaline(f.player);bloodlustBeforeStrike=Native950OffensiveAbilities.bloodlust(f.player);}
    /** r6 combatmath: the melee basic attack "Generates 1 Bloodlust stack" (Attack (ability); Bloodlust: "Activating any basic
     * Melee ability ... grants 1 stack"), so the ordinary swings between two casts bank stacks too and a cast's own Bloodlust
     * is asserted as an exact delta from the moment it is paid for, exactly like its adrenaline. */
    private static int bloodlustBeforeStrike;
    private static int stacks(Player p,int gain){return Math.min(Native950OffensiveAbilities.maxBloodlust(p),bloodlustBeforeStrike+gain);}
    private static void markBasics(Fixture f){basicAttacksAt=Native950Abilities.basicAttacks(f.player);}
    /** Units the basic attacks since {@link #markBasics} generated: 9% each (RS3 wiki, Basic attacks). */
    private static int fromBasics(Fixture f){
        return Native950AdrenalineMeter.BASIC_ATTACK_GAIN*(Native950Abilities.basicAttacks(f.player)-basicAttacksAt);
    }
    private static int gained(int units){return Math.min(Native950AbilityBook.MAX,adrenalineBeforeStrike+units);}
    private static int spent(int units){return Math.max(0,adrenalineBeforeStrike-units);}
    private static void idle(Fixture f,Native950MeleeCombat c,NPC n,int count){for(int i=0;i<count;i++)step(f,c,n);}
    /** Steps until the queued cast is consumed at the next due swing (bounded by the eight-tick request expiry plus
     * the slowest weapon), re-queuing the rolls before every step; channels then wait one tick for their first hit. Ticks
     * before the due one may carry an ordinary auto-attack, which is why life points are re-read each step. */
    private static int land(Fixture f,Native950MeleeCombat combat,NPC npc,double... rolls){
        Ability a=Native950OffensiveAbilities.pendingAbility(f.player);check(a!=null,"a cast is queued before it can land");
        int chargesBefore=Native950AbilityCharges.handles(a)?Native950AbilityCharges.available(f.player,a):-1;
        // r6 combatmath: a basic attack now draws two scripted units (window and critical, Critical strike: "Abilities
        // and attacks have a 10% base critical strike chance"), so rolls left over from an earlier step must never reach
        // the strike under test: start from an empty queue.
        f.rolls.units.clear();
        for(int i=0;i<12;i++){
            int before=npc.getHitpoints();mark(f);for(double r:rolls)f.rolls.units.add(r);step(f,combat,npc);
            if(!Native950OffensiveAbilities.pending(f.player)){
                check(consumed(f.player,a,chargesBefore),a.name+" was consumed at a due swing, not dropped");
                if(a.channelled()){
                    check(npc.getHitpoints()==before&&Native950OffensiveAbilities.channelHitsLeft(f.player)==a.channelHits,a.name+" cast tick has no damage and retains all hits");
                    check(Native950ChannelBar.mounted(f.player)&&Native950ChannelBar.remaining(f.player)==a.channelTicks()+1,a.name+" starts its full native countdown");
                    check(Native950BuffBar.shown(f.player,a.buff)==-1&&f.script(Native950BuffBar.TOGGLE_SCRIPT,a.buff)==null,
                            a.name+" never republishes the removed self-channel status");
                    for(double r:rolls)f.rolls.units.add(r);step(f,combat,npc);
                }
                return before-npc.getHitpoints();
            }
        }
        throw new AssertionError(a.name+" never landed within twelve ticks");
    }
    /** As {@link #land} but returns the largest hitsplat of the consuming step, for the cases where a
     * running damage-over-time effect lands in the same combat phase as the ability. */
    private static int landMax(Fixture f,Native950MeleeCombat combat,NPC npc,double... rolls){
        Ability a=Native950OffensiveAbilities.pendingAbility(f.player);check(a!=null,"a cast is queued before it can land");
        int chargesBefore=Native950AbilityCharges.handles(a)?Native950AbilityCharges.available(f.player,a):-1;
        f.rolls.units.clear(); // r6 combatmath: see land()
        for(int i=0;i<12;i++){
            mark(f);for(double r:rolls)f.rolls.units.add(r);step(f,combat,npc);
            if(!Native950OffensiveAbilities.pending(f.player)){
                check(consumed(f.player,a,chargesBefore),a.name+" was consumed at a due swing, not dropped");
                int max=0;for(com.rs.game.Hit hit:npc.getNextHits())max=Math.max(max,hit.getDamage());return max;
            }
        }
        throw new AssertionError(a.name+" never landed within twelve ticks");
    }
    /** A ready second charge or unlocked recast legitimately has no cooldown after a successful cast. */
    private static boolean consumed(Player p,Ability a,int chargesBefore){
        return Native950OffensiveAbilities.remaining(p,a)>0
                ||(chargesBefore>=0&&Native950AbilityCharges.available(p,a)<chargesBefore)
                ||(a.book==1&&a.row==8&&Native950MeleeAbilityExpansion.resolve(p,Native950AbilityBook.byRow(1,8)).struct!=a.struct);
    }
    private static void step(Fixture f,Native950MeleeCombat combat,NPC npc){
        f.player.resetMasks();npc.resetMasks();Native950Abilities.tick(f.player);combat.beforeMovement();combat.afterMovement();
        for(com.rs.game.Hit hit:f.player.getNextHits())if(hit.getSource()==npc)f.npcAttacks++;
        check(Native950Hits.from(npc).refusals()==0,"real damage is renderable through proven native hitmark path");
        if(Native950EntityMasks.playerMasks(f.player)!=null)com.rs.network.protocol.modern950.Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(f.player).build());
        f.encoder.beginFrames(Collections.singletonList(f.player));
        f.encoder.encode(new Native950Frames.Frame(f.player,f.channel,Collections.singletonList(f.player),Collections.singletonList(npc),f.npcView,false,5,f.player.getX(),f.player.getY(),f.player.getPlane()));f.drain();
        boolean playerFrame=false,npcFrame=false;for(Frame frame:f.output){playerFrame|=frame.type==ServerPacket.PLAYER_INFO;npcFrame|=frame.type==ServerPacket.NPC_INFO;}
        check(playerFrame&&npcFrame,"both post-movement entity frames crossed the real encrypted transport");
        f.rolls.units.clear();
    }
    /** Full-save relogin: the layout persists as tag 18 through the session checkpoint and is republished at bootstrap. */
    private static void persistence(){
        try{
            Path directory=Files.createTempDirectory("950-bar-acceptance-");
            try(SessionFixture f=new SessionFixture("bar-layout",directory)){
                Player p=f.player;
                check(Native950ActionBar.ability(p,0)==null,"fresh profile has an empty bar");
                Native950ActionBar.command(p,new String[]{"1","punish"});Native950ActionBar.command(p,new String[]{"14","anticipation"});
                Native950ActionBar.command(p,new String[]{"mode","revolution"});
                Native950ActionBar.command(p,new String[]{"revo","4","basic","enhanced"});
                Native950FeatureState.put(p,30,new byte[]{1,3,5});
                Native950AbilityUnlocks.grant(p,"sanguine_offering");Native950AbilityUnlocks.grant(p,"greater_chain");for(String name:new String[]{"flames","agony","dread"})Native950AbilityUnlocks.grant(p,"enchantment_of_"+name);
            }
            Native950Save saved=new Native950SaveStore(directory).load("bar-layout");
            byte[] stored=saved.skillProgress().features().get(Native950ActionBar.TAG);
            check(stored!=null&&Native950ActionBar.decode(stored)[0][0]==1&&Native950ActionBar.decode(stored)[1][0]==9&&Native950ActionBar.decode(stored)[0][13]==3,"session close persisted the layout under tag 18");
            check(Native950ActionBar.decode(stored)[2][0]==Native950ActionBar.MODE_REVOLUTION&&Native950ActionBar.decode(stored)[2][1]==4,"the saved tag carries the combat mode and the Revolution slot count");
            check(Arrays.equals(saved.skillProgress().features().get(30),new byte[]{1,3,5}),"unknown feature survives alongside the bar");
            try(SessionFixture f=new SessionFixture("bar-layout",directory)){
                Player p=f.player;
                check(Native950ActionBar.ability(p,0)==Native950AbilityBook.byName("punish")&&Native950ActionBar.ability(p,13)==Native950AbilityBook.byName("anticipation"),"relogin restores both slots");
                check(Native950AbilityUnlocks.has(p,"sanguine_offering")&&Native950AbilityUnlocks.has(p,"greater_chain"),"full-save relogin preserves newest and upgraded ability unlocks");
                for(String name:new String[]{"flames","agony","dread"})check(Native950AbilityUnlocks.has(p,"enchantment_of_"+name),"full-save relogin preserves "+name+" enchantment");
                check(Native950ActionBar.revolution(p)&&Native950ActionBar.revolutionSlots(p)==4
                        &&Native950ActionBar.revolutionKinds(p)==(Native950ActionBar.KIND_BASIC|Native950ActionBar.KIND_ENHANCED),"relogin restores the combat mode and the Revolution setup");
                Native950ActionBar.command(p,new String[]{"mode","full"});Native950ActionBar.command(p,new String[]{"revo","14","basic"});
                check(f.sawVarp(Native950ActionBar.VARP[0],Native950ActionBar.packed(1,9))&&f.sawVarp(Native950ActionBar.VARP[13],Native950ActionBar.packed(3,1))&&f.sawVarp(Native950ActionBar.VARP[5],0),"bootstrap republished the restored slots and an empty one on the wire");
                Native950ActionBar.command(p,new String[]{"1","clear"});Native950ActionBar.command(p,new String[]{"14","clear"});
            }
            saved=new Native950SaveStore(directory).load("bar-layout");
            check(saved.skillProgress().features().get(Native950ActionBar.TAG)==null,"an emptied bar removes tag 18 from the save");
        }catch(Exception failure){throw new AssertionError(failure);}
    }
    static final class Rolls implements Native950MeleeCombat.Rolls {
        final ArrayDeque<Double> units=new ArrayDeque<Double>();
        public boolean accurate(long a,long d){return false;}public int damage(int maximum){return 0;}
        public double unit(){Double next=units.poll();return next==null?1.0:next;}
    }
    private static final class Frame {
        final ServerPacket type;final byte[] body;
        Frame(ServerPacket t,byte[] b){type=t;body=b;}
    }
    private static final class Fixture implements AutoCloseable {
        final int[] incoming={3,5,7,11},outgoing={53,55,57,61};
        final Native950Isaac client=new Native950Isaac(incoming),server=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport){@Override protected java.net.SocketAddress remoteAddress0(){return new java.net.InetSocketAddress("127.0.0.1",43650);}};
        final List<Frame> output=new ArrayList<Frame>();
        final Native950EntityFrames encoder=new Native950EntityFrames();
        final Native950NpcView npcView=new Native950NpcView(null,null);
        final Rolls rolls=new Rolls();
        final Player player;
        final Native950Interactions input;
        int npcAttacks;
        Fixture(){
            System.setProperty(Native950DevelopmentCommands.PROPERTY,"true");
            player=Player.createNative950("barprobe",new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(false);Native950World.installVarpSink(player);
            World.addNative950Player(player,1);World.updateEntityRegion(player);
            player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            Native950Abilities.attach(player);drain();output.clear();
        }
        void initFrames(){for(Native950Packets.Packet packet:encoder.admit(player,
            new Native950World.SceneConfig(player.getX(),player.getY(),player.getPlane(),player.getIndex(),5,0,0,0),Collections.singletonList(player)))channel.write(packet);drain();}
        void ticks(int count){for(int i=0;i<count;i++)Native950Abilities.tick(player);drain();}
        /** IF_BUTTON 1..10: the opcode table of network/.../Native950Actions.INTERFACE_OPCODES. */
        void click(int face,int component,int slot,int item,int option){
            output.clear();int hash=(face<<16)|component;
            int[] opcodes={18,122,89,100,81,126,49,66,31,59};
            check(option>=1&&option<=opcodes.length,"IF_BUTTON option is 1..10");
            ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+client.getAsInt())&255);
            b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        /** Client opcode 12 (18 bytes): source slot LE, source hash intv1, source item LE24, target slot LE, target hash intv2, target item [i>>>16,i,i>>>8]. */
        void drag(int fromFace,int fromComponent,int fromSlot,int fromItem,int toFace,int toComponent,int toSlot,int toItem){
            output.clear();int sh=(fromFace<<16)|fromComponent,th=(toFace<<16)|toComponent;int fs=fromSlot&0xffff,ts=toSlot&0xffff,fi=fromItem&0xffffff,ti=toItem&0xffffff;
            ByteBuf b=Unpooled.buffer(19);b.writeByte((12+client.getAsInt())&255);
            b.writeByte(fs);b.writeByte(fs>>>8);b.writeByte(sh>>>8);b.writeByte(sh);b.writeByte(sh>>>24);b.writeByte(sh>>>16);
            b.writeByte(fi);b.writeByte(fi>>>8);b.writeByte(fi>>>16);b.writeByte(ts);b.writeByte(ts>>>8);
            b.writeByte(th>>>16);b.writeByte(th>>>24);b.writeByte(th);b.writeByte(th>>>8);b.writeByte(ti>>>16);b.writeByte(ti);b.writeByte(ti>>>8);send(b);
        }
        void response(int face,int component){
            output.clear();ByteBuf b=Unpooled.buffer(7);b.writeByte((101+client.getAsInt())&255);b.writeInt((face<<16)|component);b.writeByte(255);b.writeByte(127);send(b);
        }
        void send(ByteBuf b){
            channel.writeInbound(b);channel.runPendingTasks();
            check(transport.drainActions(action->{actions++;input.handle(action);})==1,"one action crosses encrypted transport");drain();
        }
        String messages(){StringBuilder out=new StringBuilder("[messages:");for(Frame f:output)if(f.type==ServerPacket.MESSAGE_GAME)out.append(' ').append(new String(f.body,StandardCharsets.ISO_8859_1).replaceAll("[^ -~]"," ").trim());return out.append(']').toString();}
        boolean message(String part){for(Frame f:output)if(f.type==ServerPacket.MESSAGE_GAME&&new String(f.body,StandardCharsets.ISO_8859_1).contains(part))return true;return false;}
        Integer varp(int id){
            Integer value=null;
            for(Frame f:output)if(f.type==ServerPacket.VARP_LARGE){
                byte[] b=f.body;int actual=((u(b[0])-128)&255)|(u(b[1])<<8);
                if(actual==id)value=(u(b[2])<<8)|u(b[3])|(u(b[4])<<24)|(u(b[5])<<16);
            }
            return value;
        }
        Integer varpMasked(int id,int mask){Integer v=varp(id);return v==null?null:Integer.valueOf(v&mask);}
        /** The last native small or large varbit frame for an id. */
        Integer varbit(int id){
            Integer value=null;
            for(Frame f:output){
                byte[] b=f.body;
                if(f.type==ServerPacket.VARBIT_SMALL&&b.length==3&&((u(b[1]))|(u(b[2])<<8))==id)
                    value=Integer.valueOf((u(b[0])-128)&255);
                if(f.type==ServerPacket.VARBIT_LARGE&&b.length==6&&(u(b[4])|(u(b[5])<<8))==id)
                    value=(u(b[0])<<24)|(u(b[1])<<16)|(u(b[2])<<8)|u(b[3]);
            }
            return value;
        }
        /**
         * The settings of the last IF_SETEVENTS frame addressing a component and slot range.
         * Layout (Native950Packets.interfaceEvents): mask intv1, toSlot u16 big-endian, fromSlot
         * ushort128, parent intle.
         */
        Integer events(int face,int component,int first,int last){
            int hash=(face<<16)|component;Integer value=null;
            for(Frame f:output){
                if(f.type!=ServerPacket.IF_SETEVENTS||f.body.length!=12)continue;
                byte[] b=f.body;
                int seen=u(b[8])|(u(b[9])<<8)|(u(b[10])<<16)|(u(b[11])<<24);
                int lastSlot=(u(b[4])<<8)|u(b[5]);
                int firstSlot=(short)((u(b[6])<<8)|((u(b[7])-128)&255));
                if(seen!=hash||firstSlot!=first||lastSlot!=(last&0xffff))continue;
                value=Integer.valueOf((u(b[0])<<8)|u(b[1])|(u(b[2])<<24)|(u(b[3])<<16));
            }
            return value;
        }
        /** The integer arguments of the last RUNCLIENTSCRIPT frame for a script id, in call order. */
        int[] script(int id){
            int[] found=null;
            for(Frame f:output){
                if(f.type!=ServerPacket.RUNCLIENTSCRIPT)continue;
                byte[] b=f.body;int count=0;while(count<b.length&&b[count]!=0)count++;
                boolean integers=true;for(int i=0;i<count;i++)if(b[i]!='i')integers=false;
                if(!integers||b.length!=count+1+4*(count+1))continue;
                int[] args=new int[count];
                for(int n=0;n<count;n++)args[count-1-n]=i32(b,count+1+4*n);
                if(i32(b,count+1+4*count)==id)found=args;
            }
            return found;
        }
        /** True when an IF_OPENSUB frame attached {@code face} at this parent hash (see Native950Packets.openSub). */
        boolean openedSub(int parent,int component,int face){
            int hash=(parent<<16)|component;
            for(Frame f:output){
                if(f.type!=ServerPacket.IF_OPENSUB||f.body.length!=23)continue;
                byte[] b=f.body;
                int seen=(u(b[0])<<24)|(u(b[1])<<16)|(u(b[2])<<8)|u(b[3]);
                int id=((u(b[16])-128)&255)|(u(b[17])<<8);
                if(seen==hash&&id==face)return true;
            }
            return false;
        }
        /** The last IF_SETHIDE flag for a parent hash, or null (hash intv1 then a plain flag). */
        Boolean hidden(int parent,int component){
            int hash=(parent<<16)|component;Boolean value=null;
            for(Frame f:output){
                if(f.type!=ServerPacket.IF_SETHIDE||f.body.length!=5)continue;
                byte[] b=f.body;
                int seen=(u(b[2])<<24)|(u(b[3])<<16)|(u(b[0])<<8)|u(b[1]);
                if(seen==hash)value=Boolean.valueOf(b[4]!=0);
            }
            return value;
        }
        boolean sawScript(int id,int[] expected){
            for(Frame f:output){
                if(f.type!=ServerPacket.RUNCLIENTSCRIPT)continue;
                byte[] b=f.body;int count=0;while(count<b.length&&b[count]!=0)count++;
                boolean integers=true;for(int i=0;i<count;i++)if(b[i]!='i')integers=false;
                if(!integers||b.length!=count+1+4*(count+1))continue;
                int[] args=new int[count];for(int n=0;n<count;n++)args[count-1-n]=i32(b,count+1+4*n);
                if(i32(b,count+1+4*count)==id&&Arrays.equals(args,expected))return true;
            }
            return false;
        }
        /** The arguments of the last RUNCLIENTSCRIPT for a script id whose first argument is {@code first}. */
        int[] script(int id,int first){
            int[] found=null;
            for(Frame f:output){
                if(f.type!=ServerPacket.RUNCLIENTSCRIPT)continue;
                byte[] b=f.body;int count=0;while(count<b.length&&b[count]!=0)count++;
                boolean integers=true;for(int i=0;i<count;i++)if(b[i]!='i')integers=false;
                if(!integers||b.length!=count+1+4*(count+1))continue;
                int[] args=new int[count];
                for(int n=0;n<count;n++)args[count-1-n]=i32(b,count+1+4*n);
                if(i32(b,count+1+4*count)==id&&args.length>0&&args[0]==first)found=args;
            }
            return found;
        }
        void equip(int slot,int itemId){equip(slot,itemId,1);}
        void equip(int slot,int itemId,int amount){player.getEquipment().getItems().set(slot,itemId<0?null:new Item(itemId,amount));}
        void give(int itemId,int amount){check(Native950Skilling.giveItem(player,itemId,amount),"fixture can give item "+itemId);}
        void emptyBackpack(){for(int i=0;i<28;i++)player.getInventory().getItems().set(i,null);player.getInventory().refresh();}
        int amount(int itemId){return player.getInventory().getItems().getNumberOf(itemId);}
        void bare(){for(int slot=0;slot<player.getEquipment().getItems().getSize();slot++)equip(slot,-1);}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                check(message instanceof ByteBuf,"transport encoded bytes");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int opcode=(b.readUnsignedByte()-server.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket t:ServerPacket.values())if(t.opcode()==opcode){type=t;break;}
                    check(type!=null,"known encrypted opcode");int size=type.size();if(size==-1)size=b.readUnsignedByte();else if(size==-2)size=b.readUnsignedShort();
                    check(size>=0&&size<=b.readableBytes(),"native frame boundary");byte[] body=new byte[size];b.readBytes(body);output.add(new Frame(type,body));frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();check(transport.terminalFailure()==null,"transport has no terminal failure");
        }
        public void close(){encoder.release(player);npcView.close();Native950Abilities.close(player);input.close();World.removeNative950Player(player);channel.finishAndReleaseAll();}
    }
    /** A real Native950Session over a disposable save store, for the checkpoint and relogin. */
    private static final class SessionFixture implements AutoCloseable {
        final int[] seed={41,29,17,3};final Native950Isaac outCipher=new Native950Isaac(seed);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(seed),new Native950Isaac(seed),Thread.currentThread(),256,128);
        final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player player;final Native950Session session;final Native950EntityFrames encoder=new Native950EntityFrames();
        final List<byte[]> varps=new ArrayList<byte[]>();boolean closed;
        SessionFixture(String name,Path directory)throws Exception {
            Native950SaveStore store=new Native950SaveStore(directory);Native950Save saved=store.load(name);
            player=Player.createNative950(name,new WorldTile(3217,3258,0),channel);World.addNative950Player(player,1);Native950World.installVarpSink(player);
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),0,1,5,0,0,0);
            session=new Native950Session(player,channel,transport,scene,new Native950Content(catalog,bank),store,saved,null);session.initialAppearance(null);
            for(Native950Packets.Packet packet:encoder.admit(player,scene,Collections.singletonList(player)))channel.write(packet);
            List<Native950Packets.Packet> bootstrap=Arrays.asList(Native950Packets.openTop(1477),Native950Packets.openSub(1477,104,1473,true),Native950Packets.openSub(1477,115,1462,true));
            Native950World.mirrorBootstrapInterfaces(player,bootstrap);for(Native950Packets.Packet packet:bootstrap)channel.write(packet);session.ready(encoder);drain();
        }
        boolean sawVarp(int id,int value){for(byte[] b:varps){int actual=((u(b[0])-128)&255)|(u(b[1])<<8);int v=(u(b[2])<<8)|u(b[3])|(u(b[4])<<24)|(u(b[5])<<16);if(actual==id&&v==value)return true;}return false;}
        void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try {
            check(message instanceof ByteBuf,"encrypted output bytes");ByteBuf b=(ByteBuf)message;
            while(b.isReadable()){int opcode=(b.readUnsignedByte()-outCipher.getAsInt())&255;if(opcode>=128)opcode=(opcode-128)<<8|((b.readUnsignedByte()-outCipher.getAsInt())&255);
                ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==opcode){kind=k;break;}check(kind!=null,"known current output opcode");
                int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();check(length>=0&&length<=b.readableBytes(),"exact encrypted frame boundary");byte[] body=new byte[length];b.readBytes(body);if(kind==ServerPacket.VARP_LARGE)varps.add(body);frames++;
            }
        }finally{ReferenceCountUtil.release(message);}channel.checkException();check(transport.terminalFailure()==null,"transport remains synchronized");}
        public void close(){if(closed)return;closed=true;session.close();encoder.release(player);channel.finishAndReleaseAll();}
    }
    private static int u(byte b){return b&255;}
    private static int i32(byte[] b,int offset){return (u(b[offset])<<24)|(u(b[offset+1])<<16)|(u(b[offset+2])<<8)|u(b[offset+3]);}
}
