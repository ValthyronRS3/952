package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.protocol.modern950.Native950Actions.DragAction;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Locale;

/**
 * The main action bar (interface 1430, slot key 1003, mount 1477:71) for a native950 player.
 *
 * <p>Client contract (tools/verify_950_ability_book.py, reports/top50-abilities-evidence-2026-09-20.json
 * and reports/r2-abilities2-evidence-2026-09-21.json): slot k (1..14) is the group 62+13(k-1); its
 * "Use" sprite is 66+13(k-1) (op1, drop mask 0x200002, onDragComplete 7001) and is a CHILD of the
 * drop host 65+13(k-1), so it is the innermost component under the cursor and a click or keybind
 * arrives as IF_BUTTON1 on that component with slot -1. Script 11797 reads the slot's contents from
 * varbit 1747+2(k-1) (varp 739+(k-1) bits 17..23, the book type code) and varbit 1748+2(k-1) (bits
 * 4..16, the enum row), and varp 823+(k-1) for an item shortcut; slots 13/14 use varps 4415/4416
 * (varbits 22337..22340) and 4429/4430. Script 6995 maps type 1 to the melee enum 10147, 3 to the
 * Defence enum 6736, 5 to the Ranged enum 6738 and 6 to the Magic enum 6740; 11634/6995 draw nothing
 * while the bar number varbit 1893 (varp 10160 bits 0..4) is zero, so bar 1 is published at bootstrap.
 *
 * <p>Assignment: a drag (client opcode 12, {@link DragAction}) from a Powers grid child onto a slot
 * component, a drag between two slots (swap), the gear sprite's own "Auto-setup Action Bar" and
 * "Clear Action Bar" options, or the bounded {@code ;;nxt bar} command. Rounds 1..3 armed the
 * Powers rows with option 1 alone and round 4 with option 1 plus bit 21; round 5 disassembled the
 * client and found that bit 21 is the <em>drop</em> bit, so neither could ever start a drag - see
 * {@link Native950ActionBarEvents} and reports/r5-abardrag-drag-gate-derivation.md. The rows now
 * carry bit 23. On a completed drop the client also writes varp {@code 739+slot} itself through
 * script 11793, so the icon the player sees is partly the client's own write; the server still
 * needs opcode 12 to learn the assignment, and the empty-slot message below is the diagnostic if
 * it does not arrive.
 *
 * <p>The unlocked bar grants drag-source bit 23 to {@code 1430:66+13k}, retaining its authored
 * drop bit and option 1. A native slot-to-slot drop swaps and persists both entries; the same
 * filled Use sprite still receives the ordinary click/keybind packet.
 *
 * <p><b>The gear menu.</b> Component 1430:{@value #SETTINGS} carries ops 2 "Auto-setup Action Bar",
 * 3 "Clear Action Bar", 7 "Combat Mode: Full manual", 8 "Combat Mode: Revolution" and 9 "Combat
 * Mode: Classic" with option mask
 * 0x2003FE (ops 1..9) and no client-side onOp hook, so each arrives as an ordinary IF_BUTTON
 * (options 7/8/9 are opcodes 49/66/31 of Native950Actions.INTERFACE_OPCODES). Classic is the
 * client's own varbit {@value #CLASSIC_VARBIT} (varp 3680 bit 20): script 9953 refuses actions with
 * "Action unavailable in Classic Combat Mode." while it is 1, and script 8111 hides 1430:254,
 * 1430:61 and 1430:268 - the whole bar. The native Full Manual/Revolution pair (41598/41599) and Revolution range/kind
 * varbits mirror the server selection; the server still owns automatic activation.
 *
 * <p><b>Cooldown overlay.</b> Slot host 71+13(k-1) carries {@code onLoad [9524, <self>, 2, -1]}.
 * Script 9524 -> 9525 takes its third argument as the progress value: it draws nothing at or below
 * zero, skips the arc above 100, and stores the value in varc 3996 as the target script 9526 walks
 * varc 3995 up to, going fully transparent at 100. The server therefore drives the shading by
 * running 9524 itself; {@link #COOLDOWN_CLEAR} clears it.
 */
public final class Native950ActionBar {
    public static final int FACE=1430, MOUNT=(1477<<16)|71, SLOTS=14, STRIDE=13, FIRST_USE=66, FIRST_DROP=65, FIRST_HOST=70, FIRST_OVERLAY=71;
    public static final int TAG=18, BAR_NUMBER_VARBIT=1893, LOCK_VARBIT=1892, VERSION=4, LEGACY_VERSION=1, VERSION_COMBAT=3;
    /** Wiki Action bar: members store 18 presets; free players use the first 10. */
    public static final int BARS=18;
    /** Wiki: item shortcuts use type 0 with the item id on the slot's item varp. */
    public static final int TYPE_ITEM=0;
    /** The gear sprite that carries the Action Bar / Combat Mode menu. */
    public static final int SETTINGS=256;
    /**
     * Bar number chrome (legacy ButtonHandler 1430 mapping, still on this cache).
     * 254 = number face; 258/259 = prev/next arrows; 260/261 = right-click jump strips (bars 6-10 / 1-5);
     * 262 = lock. Cache ops on 258-261 spell the jump targets (option 6+).
     */
    public static final int BAR_NUMBER=254, BAR_PREV=258, BAR_NEXT=259, BAR_JUMP_HI=260, BAR_JUMP_LO=261, BAR_LOCK=262;
    public static final int OP_AUTO_SETUP=2, OP_CLEAR_BAR=3, OP_COMBAT_SETTINGS=6, OP_FULL_MANUAL=7, OP_REVOLUTION=8, OP_CLASSIC=9;
    /** Classic (Legacy) combat mode: varp 3680 bit 20, read by scripts 9953 and 8111. */
    public static final int CLASSIC_VARBIT=27168;
    public static final int MODE_FULL_MANUAL=0, MODE_REVOLUTION=1, MODE_CLASSIC=2;
    /** Script 9524(component, size code, progress). Size code 2 is what the component's own onLoad passes. */
    public static final int COOLDOWN_SCRIPT=9524, COOLDOWN_SIZE=2, COOLDOWN_CLEAR=-1;
    /** Kind bits Revolution may trigger (struct 2799 kinds). Basics only is plain "Revolution". */
    public static final int KIND_BASIC=1, KIND_ENHANCED=2, KIND_ULTIMATE=4, KIND_THRESHOLD=8, KINDS_DEFAULT=KIND_BASIC;
    static final int[] VARP={739,740,741,742,743,744,745,746,747,748,749,750,4415,4416};
    static final int[] ITEM_VARP={823,824,825,826,827,828,829,830,831,832,833,834,4429,4430};
    static final int[] TYPE_VARBIT={1747,1749,1751,1753,1755,1757,1759,1761,1763,1765,1767,1769,22337,22339};
    static final int[] ID_VARBIT={1748,1750,1752,1754,1756,1758,1760,1762,1764,1766,1768,1770,22338,22340};
    private static final Object KEY=new Object();
    private Native950ActionBar(){}
    private static final class State {
        final Channel owner;
        /** All saved bars; {@link #type}/{@link #id}/{@link #item} alias {@link #currentBar}. */
        final int[][] barsType=new int[BARS][SLOTS],barsId=new int[BARS][SLOTS],barsItem=new int[BARS][SLOTS];
        int[] type,id,item;
        final int[] overlay=new int[SLOTS];
        final java.util.Map<Integer,Cooldown> cooldowns=new java.util.HashMap<Integer,Cooldown>();
        int queuedSlot=-1,queuedStruct=-1,currentBar;
        /** 952: the wielded style seen on the last tick (-1 before the first), for the automatic re-setup. */
        int seenStyle=-1;
        boolean locked;
        int mode=MODE_FULL_MANUAL,revolutionSlots=SLOTS,revolutionKinds=KINDS_DEFAULT;
        State(Player p){
            owner=p.getRealChannel();java.util.Arrays.fill(overlay,COOLDOWN_CLEAR);
            for(int b=0;b<BARS;b++)java.util.Arrays.fill(barsItem[b],-1);
            show(0);
        }
        void show(int bar){
            if(bar<0||bar>=BARS)bar=0;
            currentBar=bar;type=barsType[bar];id=barsId[bar];item=barsItem[bar];
        }
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static boolean mounted(Player p){return p.getInterfaceManager().getInterfaceParentId(FACE)==MOUNT;}
    /** Session start: the saved layout (tag 18) becomes the live bar; corrupt data yields an empty bar. */
    static void attach(Player p){
        State s=new State(p);
        Layout saved=decodeLayout(Native950FeatureState.stored(p).get(TAG));
        if(saved!=null){
            for(int b=0;b<BARS;b++){
                System.arraycopy(saved.type[b],0,s.barsType[b],0,SLOTS);
                System.arraycopy(saved.id[b],0,s.barsId[b],0,SLOTS);
                System.arraycopy(saved.item[b],0,s.barsItem[b],0,SLOTS);
            }
            s.mode=saved.mode;s.revolutionSlots=saved.revolutionSlots;s.revolutionKinds=saved.revolutionKinds;
            s.locked=saved.locked;s.show(saved.currentBar);
        }
        p.getTemporaryAttributtes().put(KEY,s);
    }
    static void close(Player p){Native950CombatPreferences.close(p);p.getTemporaryAttributtes().remove(KEY);}
    /**
     * A clientless living-world player fights like most players do: Revolution on a bar filled by the
     * same Auto setup a player can click. The bar counts as mounted in the actor's own interface registry
     * (there is no client to mount it on); every ability still passes the ordinary admission checks.
     */
    static boolean botRevolution(Player p){
        if(p==null||!p.isBot()||!p.isNative950())return false;
        State s=state(p);
        if(s==null){attach(p);s=state(p);}
        if(s==null)return false;
        if(!mounted(p))p.getInterfaceManager().registerNativeOpen(FACE,1477,71);
        boolean filled=false;for(int type:s.type)filled|=type!=0;
        if(!filled)autoSetupNow(p,s);
        if(s.mode!=MODE_REVOLUTION)setMode(p,s,MODE_REVOLUTION);
        return true;
    }
    /** After the HUD mount: current bar number, lock, combat mode and every slot's contents. */
    static void bootstrap(Player p){
        State s=state(p);if(!live(p,s))return;Native950AbilityBook.verify();
        publishBarChrome(p,s);
        Native950ActionBarEvents.armBar(s.owner);
        publishMode(p,s);
        for(int slot=0;slot<SLOTS;slot++){s.overlay[slot]=COOLDOWN_CLEAR;publish(p,s,slot);}
        Native950ConjurePresentation.verify();publishQueue(p,s);Native950CombatPreferences.bootstrap(p);
        Native950HeartControls.bootstrap(p);
    }
    private static void publishBarChrome(Player p,State s){
        int number=s.currentBar+1,lock=s.locked?1:0;
        p.getVarsManager().setVarBit(BAR_NUMBER_VARBIT,number);p.getVarsManager().setVarBit(LOCK_VARBIT,lock);
        s.owner.write(Native950Packets.varp(10160,p.getVarsManager().getValue(10160)));
        s.owner.write(Native950Packets.varbitSmall(LOCK_VARBIT,lock));
    }
    private static void publish(Player p,State s,int slot){
        boolean itemSlot=s.type[slot]==TYPE_ITEM&&s.item[slot]>0;
        int packed=itemSlot?0:packed(s.type[slot],s.id[slot]);
        int itemId=itemSlot?s.item[slot]:-1;
        p.getVarsManager().setVarBit(TYPE_VARBIT[slot],itemSlot?0:wireType(s.type[slot]));
        p.getVarsManager().setVarBit(ID_VARBIT[slot],itemSlot?0:s.id[slot]);
        p.getVarsManager().setVar(VARP[slot],packed);
        p.getVarsManager().setVar(ITEM_VARP[slot],itemId);
        s.owner.write(Native950Packets.varp(VARP[slot],packed));
        s.owner.write(Native950Packets.varp(ITEM_VARP[slot],itemId));
        // Per-bar varps (wiki / legacy ActionBar.sendShortcutVar) so other presets stay drawn when switched.
        int typeVarp=typeVarp(s.currentBar,slot),itemVarp=itemVarp(s.currentBar,slot);
        if(typeVarp!=VARP[slot]){p.getVarsManager().setVar(typeVarp,packed);s.owner.write(Native950Packets.varp(typeVarp,packed));}
        if(itemVarp!=ITEM_VARP[slot]){p.getVarsManager().setVar(itemVarp,itemId);s.owner.write(Native950Packets.varp(itemVarp,itemId));}
        int events=Native950UndeadArmy.events(Native950AbilityBook.byRow(s.type[slot],s.id[slot]),Native950ActionBarEvents.SLOT_USE_EVENTS)
                |Native950SpellTargets.actionBarTargetEvents(s.type[slot],s.id[slot]);
        s.owner.write(Native950Packets.interfaceEvents(FACE,FIRST_USE+STRIDE*slot,-1,-1,events));
    }
    /**
     * Legacy / cache layout for bars 1..10. Bars 11..18 only have server storage so far; the live
     * main bar always republishes through {@link #VARP}/{@link #ITEM_VARP} in {@link #publish}.
     */
    static int typeVarp(int bar,int slot){
        if(bar<5)return slot>=12?(4415+2*bar)+(slot-12):(739+12*bar)+slot;
        if(bar<10)return 5265+14*(bar-5)+slot;
        return VARP[slot];
    }
    static int itemVarp(int bar,int slot){
        if(bar<5)return slot>=12?(4429+2*bar)+(slot-12):(823+12*bar)+slot;
        if(bar<10)return 5335+14*(bar-5)+slot;
        return ITEM_VARP[slot];
    }
    /** The packed varp value the client reads for a slot: type in bits 17..23, enum row in bits 4..16. */
    public static int wireType(int type){return type==Native950AbilityBook.NECROMANCY?17:type;}
    public static int packed(int type,int id){return (wireType(type)<<17)|(id<<4);}
    public static int slotOfUse(int component){int offset=component-FIRST_USE;return offset>=0&&offset%STRIDE==0&&offset/STRIDE<SLOTS?offset/STRIDE:-1;}
    public static int slotOfDrop(int component){int offset=component-FIRST_DROP;return offset>=0&&offset%STRIDE==0&&offset/STRIDE<SLOTS?offset/STRIDE:-1;}
    private static int slotOf(int component){int slot=slotOfUse(component);return slot>=0?slot:slotOfDrop(component);}
    /** The host component slot k's cooldown overlay runs script 9524 on. */
    public static int overlayComponent(int slot){return FIRST_OVERLAY+STRIDE*slot;}
    public static Ability ability(Player p,int slot){State s=state(p);return s==null||slot<0||slot>=SLOTS?null:Native950AbilityBook.byRow(s.type[slot],s.id[slot]);}
    public static int type(Player p,int slot){State s=state(p);return s==null||slot<0||slot>=SLOTS?0:s.type[slot];}
    public static int id(Player p,int slot){State s=state(p);return s==null||slot<0||slot>=SLOTS?0:s.id[slot];}
    public static int mode(Player p){State s=state(p);return s==null?MODE_FULL_MANUAL:s.mode;}
    public static boolean classic(Player p){return mode(p)==MODE_CLASSIC;}
    public static boolean revolution(Player p){return mode(p)==MODE_REVOLUTION;}
    public static int revolutionSlots(Player p){State s=state(p);return s==null?0:Math.max(0,Math.min(SLOTS,s.revolutionSlots));}
    public static int revolutionKinds(Player p){State s=state(p);return s==null?KINDS_DEFAULT:s.revolutionKinds;}
    /** True when Revolution may auto-trigger this kind of ability (Revolution: "which types ... are triggered"). */
    public static boolean revolutionKind(Player p,Ability a){
        int kinds=revolutionKinds(p);
        return a.kind==Native950AbilityBook.BASIC?(kinds&KIND_BASIC)!=0
                :a.kind==Native950AbilityBook.ENHANCED?(kinds&KIND_ENHANCED)!=0
                :a.kind==Native950AbilityBook.THRESHOLD?(kinds&KIND_THRESHOLD)!=0
                :a.kind==Native950AbilityBook.ULTIMATE&&(kinds&KIND_ULTIMATE)!=0;
    }
    /** The live overlay value the client last received for a slot; {@value #COOLDOWN_CLEAR} means none. */
    public static int overlay(Player p,int slot){State s=state(p);return s==null||slot<0||slot>=SLOTS?COOLDOWN_CLEAR:s.overlay[slot];}

    /** IF_BUTTON on a slot's Use sprite, bar arrows/number/lock, or the combat-mode menu. */
    public static boolean handle(Player p,InterfaceAction a){
        if(a.interfaceId()!=FACE)return false;
        if(Native950HeartControls.handle(p,a))return true;
        if(a.componentId()==SETTINGS){trace(a);return settings(p,a);}
        if(a.componentId()==BAR_NUMBER||a.componentId()==BAR_PREV||a.componentId()==BAR_NEXT
                ||a.componentId()==BAR_JUMP_HI||a.componentId()==BAR_JUMP_LO||a.componentId()==BAR_LOCK){
            trace(a);return barChrome(p,a);
        }
        int slot=slotOfUse(a.componentId());if(slot<0)return false;
        trace(a);
        State s=state(p);if(!live(p,s))return true;
        // Ability/spell Use sprites send item=-1. Inventory shortcuts echo the bound item id (e.g. flask
        // 37935); that is not forged - only a mismatch against the server binding is.
        if((a.option()!=1&&a.option()!=2)||a.slot()!=-1)return true;
        boolean itemSlot=s.type[slot]==TYPE_ITEM&&s.item[slot]>0;
        if(a.itemId()!=-1&&(!itemSlot||a.itemId()!=s.item[slot]))return true;
        if(!mounted(p)){p.sendMessage("Your action bar is not open.");return true;}
        if(a.option()==2){
            if(Native950UndeadArmy.isArmy(Native950AbilityBook.byRow(s.type[slot],s.id[slot]))
                    &&p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,com.rs.network.packet.PacketRepository.ACTION_BUTTON2_PACKET)&&mounted(p))Native950UndeadArmy.open(p);
            return true;
        }
        if(itemSlot){activateItem(p,s,slot);return true;}
        if(Native950HouseSpellBindings.structure(s.type[slot],s.id[slot])>=0){Native950HouseSpellBindings.activateFromBar(p,slot);return true;}
        Ability ability=Native950AbilityBook.byRow(s.type[slot],s.id[slot]);
        if(ability==null){
            if(activateSpell(p,s,slot))return true;
            // A click on a slot the server believes is empty is not nothing: the client draws a slot
            // icon from its OWN varp write in script 11793, so this is exactly what a drop whose
            // opcode 12 never reached the server looks like. Say so and republish the server's view
            // rather than ignoring the input in silence.
            if(s.type[slot]!=0||s.item[slot]>0)p.sendMessage("That action bar slot is not usable yet.");
            else{publish(p,s,slot);p.sendMessage("That action bar slot is empty. Drag an ability, spell or item onto it, or use ;;nxt bar "+(slot+1)+" <ability>.");}
            return true;
        }
        int component=FIRST_USE+STRIDE*slot;
        if(utility(ability))Native950Abilities.activateFromBar(p,ability,component);
        else Native950OffensiveAbilities.activateFromBar(p,ability,component);
        return true;
    }
    /**
     * Wiki Action bar: arrows cycle; right-click the number (or arrow jump strips) picks a preset;
     * left-click the number flicks to the next bar (retail arrow equivalent when the click lands on 254).
     */
    private static boolean barChrome(Player p,InterfaceAction a){
        State s=state(p);if(!live(p,s)||!mounted(p)||a.slot()!=-1||a.itemId()!=-1)return true;
        if(a.componentId()==BAR_LOCK){
            if(a.option()!=1)return true;
            s.locked=!s.locked;publishBarChrome(p,s);persist(p,s);
            p.sendMessage("The action bar is now "+(s.locked?"":"un")+"locked.");
            return true;
        }
        if(a.componentId()==BAR_PREV){
            int jump=barFromChromeJump(BAR_PREV,a.option());
            if(jump>=0)selectBar(p,s,jump);
            else if(a.option()==1)selectBar(p,s,(s.currentBar+BARS-1)%BARS);
            return true;
        }
        if(a.componentId()==BAR_NEXT){
            int jump=barFromChromeJump(BAR_NEXT,a.option());
            if(jump>=0)selectBar(p,s,jump);
            else if(a.option()==1)selectBar(p,s,(s.currentBar+1)%BARS);
            return true;
        }
        if(a.componentId()==BAR_JUMP_LO||a.componentId()==BAR_JUMP_HI){
            int jump=barFromChromeJump(a.componentId(),a.option());
            if(jump>=0)selectBar(p,s,jump);
            return true;
        }
        if(a.componentId()==BAR_NUMBER){
            // Option 1 is the left-click default on 1430:254: flick forward like the next-arrow.
            // Options 2..18 are the right-click Choose Option list (Action Bar Preset N).
            if(a.option()==1){selectBar(p,s,(s.currentBar+1)%BARS);return true;}
            int bar=barFromNumberOption(a.option());
            if(bar>=0)selectBar(p,s,bar);
            return true;
        }
        return true;
    }
    /** 950 CS2 Choose Option on 1430:254 lists presets linearly: option N selects bar N (1-based). */
    static int barFromNumberOption(int option){
        return option>=1&&option<=BARS?option-1:-1;
    }
    /**
     * Cache-authored jump ops on the number chrome (option 6+): 261 texts 1..5, 260 texts 6..10,
     * 259 texts 11..15, 258 texts 16..18. Option 1 on the arrows is cycle, not a jump.
     */
    static int barFromChromeJump(int component,int option){
        if(option<6)return -1;
        int index=option-6;
        if(component==BAR_JUMP_LO&&index<=4)return index;
        if(component==BAR_JUMP_HI&&index<=4)return 5+index;
        if(component==BAR_NEXT&&index<=4)return 10+index;
        if(component==BAR_PREV&&index<=2)return 15+index;
        return -1;
    }
    static void selectBar(Player p,State s,int bar){
        if(bar<0||bar>=BARS||bar==s.currentBar)return;
        s.show(bar);publishBarChrome(p,s);
        for(int slot=0;slot<SLOTS;slot++){s.overlay[slot]=COOLDOWN_CLEAR;publish(p,s,slot);}
        persist(p,s);cooldownChanged(p);
        p.sendMessage("Action bar "+(bar+1)+" selected.");
    }
    /**
     * Every action bar input this class CONSUMES, on one line, before it is consumed.
     * {@code Native950Interactions.button} prints its own "Interface action" line only after every
     * early handler has declined, and this class returns true for {@code 1430:}{@value #SETTINGS}
     * and for all fourteen Use sprites - so a slot click and "Auto-setup Action Bar" have never been
     * visible in any live capture, whether or not they arrived. Three rounds have argued from that
     * silence; this line ends the argument.
     */
    private static void trace(InterfaceAction a){
        System.out.println("[Valthyron952] Action bar input "+a.interfaceId()+":"+a.componentId()
                +" option="+a.option()+" slot="+a.slot()+" item="+a.itemId());
    }
    /** Op 1 opens named presets; ops 2/3, 6 and 7/8/9 retain their existing meanings. */
    private static boolean settings(Player p,InterfaceAction a){
        State s=state(p);if(!live(p,s))return true;
        if(a.slot()!=-1||a.itemId()!=-1||!mounted(p))return true;
        if(a.option()==1){Native950AbilityPresets.open(p);return true;}
        if(a.option()==OP_AUTO_SETUP){autoSetup(p,s);return true;}
        if(a.option()==OP_CLEAR_BAR){clearAll(p,s);return true;}
        if(a.option()==OP_COMBAT_SETTINGS){combatSettings(p);return true;}
        int mode=a.option()==OP_FULL_MANUAL?MODE_FULL_MANUAL:a.option()==OP_REVOLUTION?MODE_REVOLUTION
                :a.option()==OP_CLASSIC?MODE_CLASSIC:-1;
        if(mode<0)return true;
        setMode(p,s,mode);
        return true;
    }
    /**
     * Option 2 of the gear sprite, "Auto-setup Action Bar". Fills the bar, from slot 1, with every
     * registered row of the wielded weapon's own book and of the Defence book whose level the player
     * meets - basics first, then thresholds, then ultimates, and within a kind by level and then by
     * enum row. Retail's own ordering inside a kind is not published anywhere this pass could read,
     * so that tie-break is this server's, stated in reports/r4-actionbar-2026-09-21.md; the set of
     * rows is not invented, it is exactly what {@link Native950AbilityBook} already registers.
     */
    private static void autoSetup(Player p,State s){
        boolean filled=false;for(int type:s.type)filled|=type!=0;
        if(filled&&Native950GameSettings.get(p,38945)==0){
            final byte[] expected=snapshot(p);final io.netty.channel.Channel owner=p.getRealChannel();
            p.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue(){
                private boolean active;
                public void start(){active=true;sendOptionsDialogue("Replace your current action bar with suggested abilities?","Yes, set up my action bar.","No, keep my current bar.");}
                public void run(int face,int component){if(!active)return;active=false;end();
                    if(component==OPTION_1&&p.getRealChannel()==owner&&live(p,s)&&mounted(p)&&java.util.Arrays.equals(expected,snapshot(p)))autoSetupNow(p,s);}
                public void finish(){active=false;}
            });return;
        }
        autoSetupNow(p,s);
    }
    /** The abilities Auto-setup puts on the bar for a wielded style, in bar order. */
    private static java.util.List<Ability> suggested(Player p,int style){
        int book=Native950AbilityBook.bookOfStyle(style);
        java.util.List<Ability> chosen=new java.util.ArrayList<Ability>();
        for(int kind:new int[]{Native950AbilityBook.BASIC,Native950AbilityBook.ENHANCED,Native950AbilityBook.THRESHOLD,Native950AbilityBook.ULTIMATE}){
            java.util.List<Ability> tier=new java.util.ArrayList<Ability>();
            for(Ability a:Native950AbilityBook.all())
                if(a.kind==kind&&(a.book==book||utility(a))
                        &&p.getSkills().getLevelForXp(a.skill())>=a.level)tier.add(a);
            java.util.Collections.sort(tier,new java.util.Comparator<Ability>(){
                public int compare(Ability l,Ability r){return l.level!=r.level?l.level-r.level:l.row-r.row;}
            });
            chosen.addAll(tier);
        }
        return chosen;
    }
    /** True when the shown bar is empty or is exactly what Auto-setup produced for {@code style} (the player has not customised it). */
    private static boolean untouched(Player p,State s,int style){
        boolean empty=true;for(int t:s.type)empty&=t==0;
        if(empty)return true;
        java.util.List<Ability> was=suggested(p,style);
        for(int slot=0;slot<SLOTS;slot++){
            Ability a=slot<was.size()?was.get(slot):null;
            if(s.type[slot]!=(a==null?0:a.book)||s.id[slot]!=(a==null?0:a.row))return false;
        }
        return true;
    }
    /** 952: wielding a weapon of another combat style re-runs Auto-setup, unless the player arranged the bar themselves or locked it. */
    private static void followStyle(Player p){
        if(!com.rs.network.protocol.modern950.Root952.active())return;
        State s=state(p);
        if(!live(p,s)||!mounted(p))return;
        int now=style(p),before=s.seenStyle;
        if(now==before)return;
        s.seenStyle=now;
        if(before<0||s.locked||p.getDialogueManager().hasDialogue())return;
        try{if(untouched(p,s,before))autoSetupNow(p,s);}
        catch(RuntimeException refused){System.out.println("[Valthyron952] action bar did not follow the wielded style: "+refused);}
    }
    private static void autoSetupNow(Player p,State s){
        java.util.List<Ability> chosen=suggested(p,style(p));
        s.seenStyle=style(p);
        for(int slot=0;slot<SLOTS;slot++){
            Ability a=slot<chosen.size()?chosen.get(slot):null;
            s.type[slot]=a==null?0:a.book;s.id[slot]=a==null?0:a.row;s.item[slot]=-1;publish(p,s,slot);
        }
        persist(p,s);cooldownChanged(p);
        p.sendMessage("Action bar set up with "+Math.min(chosen.size(),SLOTS)+" ability/abilities.");
    }
    /** The existing native gear entry opens Gameplay's Combat & Action Bar category. */
    private static void combatSettings(Player p){
        p.getInterfaceManager().openNative950CombatSettings();
    }
    /** Option 3 of the gear sprite, "Clear Action Bar". */
    private static void clearAll(Player p,State s){
        for(int slot=0;slot<SLOTS;slot++){s.type[slot]=0;s.id[slot]=0;s.item[slot]=-1;publish(p,s,slot);}
        persist(p,s);cooldownChanged(p);p.sendMessage("Action bar cleared.");
    }
    /** The engine combat style of the wielded weapon; an unsupported or absent weapon is melee. */
    private static int style(Player p){
        int weapon=p.getEquipment()==null?-1:p.getEquipment().getWeaponId();
        if(weapon<0)return Native950CombatStyles.MELEE;
        try{return Native950CombatStyles.profile(weapon).style;}
        catch(RuntimeException unsupported){
            // 952: a weapon without a full combat profile still says what it is in the cache
            try{int c=Native950CombatStyles.classify(Native950CacheItems.definition(weapon));return c<0?Native950CombatStyles.MELEE:c;}
            catch(RuntimeException unreadable){return Native950CombatStyles.MELEE;}
        }
    }
    private static void setMode(Player p,State s,int mode){
        if(s.mode==mode)return;
        int previous=s.mode;s.mode=mode;publishMode(p,s);persist(p,s);
        Native950CombatQa.event(p,"bar.mode","mode",mode);
        Native950OffensiveAbilities.cancel(p);
        Native950Abilities.combatModeChanged(p,previous,mode);
        p.sendMessage("Combat mode: "+modeName(mode)+".");
    }
    /** r6 combatmath: the Settings > Gameplay combat-mode rows (365:19 slots 10240-10242 and 15872) choose the
     * same mode as this bar's cog menu. False when this player has no live action-bar owner. */
    public static boolean selectMode(Player p,int mode){
        State s=state(p);if(!live(p,s)||mode<MODE_FULL_MANUAL||mode>MODE_CLASSIC)return false;
        setMode(p,s,mode);return true;
    }
    /** Native settings share the action bar's existing persisted configuration. */
    public static boolean selectRevolution(Player p,int slots,int kinds){
        State s=state(p);if(!live(p,s)||slots<1||slots>SLOTS||kinds<0||kinds>15)return false;
        s.revolutionSlots=slots;s.revolutionKinds=kinds;publishMode(p,s);persist(p,s);return true;
    }
    public static String modeName(int mode){return mode==MODE_REVOLUTION?"Revolution":mode==MODE_CLASSIC?"Classic":"Full manual";}
    private static void publishMode(Player p,State s){
        int classic=s.mode==MODE_CLASSIC?1:0;
        p.getVarsManager().setVarBit(CLASSIC_VARBIT,classic);
        s.owner.write(Native950Packets.varbitSmall(CLASSIC_VARBIT,classic));
        // CS2526 reads21685 for both mode structs; CS2973/9670 compare 0 (Full Manual)
        // or 1 (Revolution). 41598/41599 are STRUCT ids, not their varbits.
        int[] ids={21685,38639,38666,52329,38708,38709};
        int[] values={s.mode==MODE_REVOLUTION?1:0,s.revolutionSlots,
            (s.revolutionKinds&KIND_BASIC)==0?1:0,(s.revolutionKinds&KIND_ENHANCED)==0?1:0,
            (s.revolutionKinds&KIND_THRESHOLD)==0?1:0,(s.revolutionKinds&KIND_ULTIMATE)==0?1:0};
        for(int i=0;i<ids.length;i++){p.getVarsManager().setVarBit(ids[i],values[i]);s.owner.write(Native950Packets.varbitSmall(ids[i],values[i]));}
    }
    /**
     * Republishes every slot's cooldown shading whose whole-percent progress changed. The value is
     * the completion of the row's own cooldown: {@value #COOLDOWN_CLEAR} when the row is ready (the
     * client clears the arc) and 1..100 while it recharges. The floor of 1 is a display-only bound -
     * script 9525 draws nothing at zero, so the tick a row is cast would otherwise show no arc.
     */
    private static final class Cooldown {
        final int visual,duration;final long started;long until;
        Cooldown(int visual,int duration,long started){this.visual=visual;this.duration=duration;this.started=started;until=started+duration;}
    }
    static boolean utility(Ability a){return a!=null&&(a.book==Native950AbilityBook.DEFENCE||a.book==Native950AbilityBook.CONSTITUTION);}
    private static int key(Ability a){return a.book*10000+a.row;}
    /** CS2 8247/8248 selects these structures from saved unlocks while keeping the same book row. */
    public static int visualStructure(Player p,Ability a){
        if(a.book==Native950AbilityBook.NECROMANCY)return Native950NecromancyAbilityExpansion.visualStructure(p,a);
        if(a.book==1){
            if(a.row==1&&Native950AbilityUnlocks.has(p,"greater_barge"))return 40935;
            if(a.row==4){
                boolean greater=Native950AbilityUnlocks.has(p,"greater_flurry");
                int weapon=p.getEquipment().getWeaponId();
                // CS2 8744 -> 7495: an EoC melee weapon, Attack >=3 and at least four Bloodlust.
                boolean empowered=!classic(p)&&p.getSkills().getLevel(com.rs.game.player.Skills.ATTACK)>=3
                    &&weapon>=0&&com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(weapon).getCSOpcode(2825,0)!=0
                    &&Native950OffensiveAbilities.bloodlust(p)>=4;
                return empowered?(greater?52785:52782):(greater?40936:14684);
            }
            if(a.row==10&&Native950AbilityUnlocks.has(p,"greater_fury"))return 40941;
        }else if(a.book==5){
            if(a.row==5&&Native950AbilityUnlocks.has(p,"greater_ricochet"))return 45048;
            if(a.row==10&&Native950AbilityUnlocks.has(p,"greater_deaths_swiftness"))return 46276;
        }else if(a.book==6){
            if(a.row==4&&Native950AbilityUnlocks.has(p,"greater_chain"))return 45046;
            if(a.row==164&&Native950AbilityUnlocks.has(p,"greater_sunshine"))return 46275;
            if(a.row==165&&Native950AbilityUnlocks.has(p,"greater_sonic_wave"))return 47221;
            if(a.row==166&&Native950AbilityUnlocks.has(p,"greater_concentrated_blast"))return 45450;
        }
        return a.struct;
    }
    static int remaining(Player p,Ability a){return utility(a)?Native950Abilities.remaining(p,a):Native950OffensiveAbilities.remaining(p,a);}
    /** Called once after a successful activation and its authoritative cooldown write. Never changes combat state. */
    public static void started(Player p,Ability a,int visual,int ticks){
        State s=state(p);if(!live(p,s)||a==null)return;
        if(Native950WeaponSpecials.owns(a)){
            if(Native950NecromancyWeaponSpecials.owns(a))Native950NecromancyWeaponSpecials.started(p,a,ticks);
            s.cooldowns.put(key(a),new Cooldown(28430,Math.max(0,ticks),Native950Abilities.clock(p)));
            cooldownChanged(p);return;
        }
        long now=Native950Abilities.clock(p);Cooldown previous=s.cooldowns.get(key(a));
        // Scythe recasts share the first cast's deadline; keep the slot's original progress epoch.
        if(!(a.book==Native950AbilityBook.NECROMANCY&&a.row==12&&previous!=null&&previous.until==now+ticks))
            s.cooldowns.put(key(a),new Cooldown(visual,Math.max(0,ticks),now));
        if(ticks>0)s.owner.write(Native950Packets.runClientScript(6570,visual,0,ticks,1,1));
        Native950CombatQa.event(p,"ability.cooldown","struct",visual,"ticks",ticks,"start",true);
        cooldownChanged(p);
    }
    /** Buff timers share some6570 cases. Preserve a started cooldown's epoch and real end. */
    static int nativeCooldown(Player p,int struct){for(Ability a:Native950AbilityBook.all())if(a.struct==struct||visualStructure(p,a)==struct)return remaining(p,a);return -1;}
    static boolean hasStarted(Player p,int struct){State s=state(p);if(s==null)return false;for(Cooldown c:s.cooldowns.values())if(c.visual==struct&&c.duration>0)return true;return false;}
    static int elapsed(Player p,int struct){State s=state(p);if(s!=null)for(Cooldown c:s.cooldowns.values())if(c.visual==struct)return (int)Math.max(0,Native950Abilities.clock(p)-c.started);return 0;}
    static boolean safeCooldownRedraw(int struct){
        if(struct==Native950WeaponSpecials.ABILITY.struct)return false;
        switch(struct){case 14666:case 14670:case 14673:case 14684:case 14704:case 14706:case 14708:case 14711:case 14713:case 14714:case 14716:case 14719:case 14720:case 14721:case 14731:case 14734:case 19251:case 19252:case 19253:case 19254:case 19343:case 24188:case 24190:case 28179:case 28180:case 33650:case 40936:case 45045:case 45340:case 45450:case 46275:case 46276:case 46279:case 48309:case 52782:case 52785:case 52790:return false;default:return true;}
    }
    static void cooldownChanged(Player p){
        State s=state(p);if(!live(p,s)||!mounted(p))return;
        java.util.Set<Integer> seen=new java.util.HashSet<Integer>();
        for(int slot=0;slot<SLOTS;slot++){
            Ability a=Native950AbilityBook.byRow(s.type[slot],s.id[slot]);
            Ability resolved=Native950WeaponSpecials.generic(a)?Native950WeaponSpecials.selected(p):a;
            if(resolved!=null&&seen.add(key(resolved))){Cooldown c=s.cooldowns.get(key(resolved));
                if(c!=null){int left=remaining(p,a);long end=Native950Abilities.clock(p)+left;
                    // Recasts can be ready while the underlying cooldown continues. Do not clear that epoch.
                    boolean recast=a.book==Native950AbilityBook.NECROMANCY&&a.row==12&&visualStructure(p,a)!=a.struct;
                    if(!recast&&end!=c.until){if(safeCooldownRedraw(c.visual))s.owner.write(Native950Packets.runClientScript(6570,c.visual,0,left,0,1));c.until=end;}
                    if(!recast&&left<=0)s.cooldowns.remove(key(resolved));
                }
            }
            int value=progress(p,a);if(value==s.overlay[slot])continue;s.overlay[slot]=value;
            s.owner.write(Native950Packets.runClientScript(COOLDOWN_SCRIPT,(FACE<<16)|overlayComponent(slot),COOLDOWN_SIZE,value));
        }
        publishQueue(p,s);
    }
    static int progress(Player p,Ability a){
        if(a==null)return COOLDOWN_CLEAR;int left=remaining(p,a);if(left<=0)return COOLDOWN_CLEAR;
        Ability resolved=Native950WeaponSpecials.generic(a)?Native950WeaponSpecials.selected(p):a;
        State s=state(p);Cooldown c=s==null||resolved==null?null:s.cooldowns.get(key(resolved));
        int duration=c!=null&&c.duration>0?c.duration:resolved==null?0:Math.max(resolved.cooldown,Native950AbilityExpansion.cooldown(p,resolved));
        return duration<=0?COOLDOWN_CLEAR:Math.max(1,Math.min(100,100*(duration-Math.min(left,duration))/duration));
    }
    private static void publishQueue(Player p,State s){
        Ability pending=Native950OffensiveAbilities.pendingAbility(p);int slot=0,struct=pending==null?-1:visualStructure(p,pending);
        if(pending!=null)for(int i=0;i<SLOTS;i++)if(s.type[i]==pending.book&&s.id[i]==pending.row
                ||Native950WeaponSpecials.owns(pending)&&s.type[i]==Native950WeaponSpecials.ABILITY.book&&s.id[i]==Native950WeaponSpecials.ABILITY.row){slot=i+1;break;}
        if(slot==s.queuedSlot&&struct==s.queuedStruct)return;
        p.getVarsManager().setVar(4164,0);s.owner.write(Native950Packets.varp(4164,0));
        p.getVarsManager().setVar(5861,slot==0?0:1003);s.owner.write(Native950Packets.varp(5861,slot==0?0:1003));
        if(slot>0){p.getVarsManager().setVar(4164,slot);s.owner.write(Native950Packets.varp(4164,slot));}
        Native950CombatQa.event(p,pending==null?"queue.clear":"queue.set","struct",struct,"slot",slot,"source","action-bar-observer");
        s.queuedSlot=slot;s.queuedStruct=struct;
    }
    static void tick(Player p){cooldownChanged(p);followStyle(p);}

    /** True when a drag's source hash is one of the five Powers ability grids. */
    private static boolean powersSource(int hash){
        for(int page=0;page<Native950ActionBarEvents.POWERS_FACE.length;page++)
            if(hash==((Native950ActionBarEvents.POWERS_FACE[page]<<16)|Native950ActionBarEvents.POWERS_GRID[page]))return true;
        return false;
    }
    /** Client opcode 12: Powers/spell/item -> slot assigns; slot -> slot swaps. Returns true when a slot was involved. */
    public static boolean drag(Player p,DragAction d){
        System.out.println("[Valthyron952] Drag "+d.sourceInterfaceId()+":"+d.sourceComponentId()
                +" slot="+d.sourceSlot()+" item="+d.sourceItemId()+" -> "+d.targetInterfaceId()+":"
                +d.targetComponentId()+" slot="+d.targetSlot()+" item="+d.targetItemId());
        int target=d.targetInterfaceId()==FACE?slotOf(d.targetComponentId()):-1;
        int source=d.sourceInterfaceId()==FACE?slotOf(d.sourceComponentId()):-1;
        if(target<0&&source<0){
            if((powersSource(d.sourceComponentHash())||inventorySource(d)||magicSpellSource(p,d))&&state(p)!=null&&p.isNative950()){
                p.sendMessage("Drop that on an action bar slot.");
                return true;
            }
            return false;
        }
        State s=state(p);if(!live(p,s)||!mounted(p)||p.isLocked()||p.closeInterfaceLocked)return true;
        // Inventory / equipment item drops carry a source item id; bar Use sprites do not.
        if(target>=0&&inventorySource(d)){
            if(d.targetSlot()!=-1)return true;
            com.rs.game.item.Item held=p.getInventory().getItem(d.sourceSlot());
            if(held==null||held.getId()!=d.sourceItemId()){p.sendMessage("That item is no longer in your backpack.");return true;}
            assignItem(p,s,target,held.getId());return true;
        }
        if(d.targetItemId()!=-1)return true;
        if(d.sourceItemId()!=-1&&source<0)return true;
        // Bar Use/drop components are static children, unlike a book's dynamic enum-row slots.
        // Drop hosts are valid drag sources for clearing (world/rubbish); only reject a forged slot index.
        if((target>=0&&d.targetSlot()!=-1)||(source>=0&&d.sourceSlot()!=-1))return true;
        if(source>=0&&target>=0){
            if(source==target)return true;
            if(s.locked){p.sendMessage("The action bar is locked.");return true;}
            int t=s.type[source],i=s.id[source],item=s.item[source];
            s.type[source]=s.type[target];s.id[source]=s.id[target];s.item[source]=s.item[target];
            s.type[target]=t;s.id[target]=i;s.item[target]=item;
            publish(p,s,source);publish(p,s,target);persist(p,s);cooldownChanged(p);return true;
        }
        if(target<0){
            // Wiki: drag onto the rubbish bin or the game world clears; lock blocks rearranging off-bar.
            if(source>=0){if(s.locked)p.sendMessage("The action bar is locked.");else clear(p,s,source);return true;}
            return true;
        }
        if(Native950HouseSpellBindings.sourceOwned(p,d.sourceInterfaceId(),d.sourceComponentId(),d.sourceSlot())){
            Native950HouseSpellBindings.verify();assign(p,s,target,Native950HouseSpellBindings.TYPE,d.sourceSlot());return true;
        }
        Ability ability=Native950PowersUi.dragAbility(p,d.sourceInterfaceId(),d.sourceComponentId(),d.sourceSlot());
        for(int page=1;page<Native950OffensiveAbilities.PAGE_FACE.length&&ability==null;page++){
            int hash=(Native950OffensiveAbilities.PAGE_FACE[page]<<16)|Native950OffensiveAbilities.PAGE_GRID[page];
            if(d.sourceComponentHash()==hash&&Native950OffensiveAbilities.powersOpen(p,Native950OffensiveAbilities.PAGE_BOOK[page]))
                ability=Native950AbilityBook.byRow(Native950OffensiveAbilities.PAGE_BOOK[page],d.sourceSlot());
        }
        if(ability==null&&((d.sourceComponentHash()==((Native950Abilities.POWERS<<16)|Native950Abilities.GRID)&&Native950Abilities.powersOpen(p))
                ||(d.sourceComponentHash()==((Native950Abilities.BOOK<<16)|Native950Abilities.GRID)&&Native950Abilities.bookMounted(p))))
            ability=Native950AbilityBook.byRow(Native950AbilityBook.DEFENCE,d.sourceSlot());
        if(ability!=null){assign(p,s,target,ability);return true;}
        if(assignSpellRow(p,s,target,d))return true;
        p.sendMessage("Only abilities, spells and backpack items can be placed on the action bar.");
        return true;
    }
    private static boolean inventorySource(DragAction d){
        return d!=null&&d.sourceInterfaceId()==Native950Interactions.BACKPACK_INTERFACE
                &&d.sourceComponentId()==Native950Interactions.BACKPACK_ITEMS
                &&d.sourceItemId()>0&&d.sourceSlot()>=0&&d.sourceSlot()<28;
    }
    private static boolean magicSpellSource(Player p,DragAction d){
        if(d==null||d.sourceSlot()<0)return false;
        return spellStruct(p,d.sourceInterfaceId(),d.sourceComponentId(),d.sourceSlot())>0;
    }
    private static int spellStruct(Player p,int face,int grid,int row){
        if(!magicSurface(p,face,grid))return -1;
        int structure=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6740).getIntValue(row);
        if(structure<=0)return -1;
        if(Native950AbilityBook.byRow(Native950AbilityBook.MAGIC,row)!=null)return -1; // abilities use the ability path
        if(Native950HouseSpellBindings.structure(Native950AbilityBook.MAGIC,row)>=0)return structure;
        return Native950Magic.spell(structure)!=null||Native950MagicBooks.spell(structure)!=null?structure:-1;
    }
    private static boolean magicSurface(Player p,int face,int grid){
        if(face==1459&&grid==1)return Native950OffensiveAbilities.powersOpen(p,Native950AbilityBook.MAGIC);
        int[] r=Native950PowersUi.surface(face);return r!=null&&grid==r[2]&&Native950PowersUi.mounted(p,face)
                &&(r[0]==5||r[0]==33||r[0]==34||r[0]==35||r[0]==36);
    }
    private static boolean assignSpellRow(Player p,State s,int slot,DragAction d){
        int structure=spellStruct(p,d.sourceInterfaceId(),d.sourceComponentId(),d.sourceSlot());
        if(structure<=0)return false;
        assign(p,s,slot,Native950AbilityBook.MAGIC,d.sourceSlot());return true;
    }
    private static void assign(Player p,State s,int slot,Ability ability){
        assign(p,s,slot,ability.book,ability.row);
    }
    private static void assign(Player p,State s,int slot,int type,int row){
        s.type[slot]=type;s.id[slot]=row;s.item[slot]=-1;publish(p,s,slot);persist(p,s);cooldownChanged(p);
        Native950CombatQa.event(p,"bar.assign","slot",slot+1,"book",type,"row",row);
    }
    private static void assignItem(Player p,State s,int slot,int itemId){
        s.type[slot]=TYPE_ITEM;s.id[slot]=0;s.item[slot]=itemId;publish(p,s,slot);persist(p,s);cooldownChanged(p);
        Native950CombatQa.event(p,"bar.assign","slot",slot+1,"item",itemId);
    }
    private static void clear(Player p,State s,int slot){s.type[slot]=0;s.id[slot]=0;s.item[slot]=-1;publish(p,s,slot);persist(p,s);cooldownChanged(p);}
    private static void persist(Player p,State s){
        Native950FeatureState.put(p,TAG,encodeLayout(s));
    }
    private static void activateItem(Player p,State s,int slot){
        int itemId=s.item[slot];
        int inv=-1;for(int i=0;i<28;i++){com.rs.game.item.Item it=p.getInventory().getItem(i);if(it!=null&&it.getId()==itemId){inv=i;break;}}
        if(inv<0){p.sendMessage("You don't have any left!");return;}
        com.rs.cache.loaders.ItemDefinitions defs=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(itemId);
        String opt=defs!=null&&defs.inventoryOptions!=null&&defs.inventoryOptions.length>0?defs.inventoryOptions[0]:null;
        // Mirror Native950Interactions' backpack option-1 consume arms (Eat / Drink / Bury / Scatter).
        if("Eat".equalsIgnoreCase(opt)){
            if(Native950DeathProtection.handlesFood(itemId)){
                Native950Containers boxes=itemContainers(p);
                if(Native950DeathProtection.eatFuryShark(p,boxes,inv,itemId))syncBarItem(p,s,slot,inv,itemId);
                return;
            }
            if(Native950CookingFood.stackable(itemId)){
                String refusal=Native950CookingFood.eatStackable(p,inv,itemId);
                if(refusal!=null)p.sendMessage(refusal);
                else syncBarItem(p,s,slot,inv,itemId);
                return;
            }
            Native950Food.Result eaten=Native950Food.eat(p,itemContainers(p),inv,itemId);
            if(!eaten.accepted&&eaten.reason!=null)p.sendMessage(eaten.reason);
            else if(eaten.accepted)syncBarItem(p,s,slot,inv,itemId);
            return;
        }
        if(Native950HerbloreSkills11.handlesItem(itemId,opt)){
            String refusal=Native950HerbloreSkills11.item(p,inv,itemId,opt);
            if(refusal!=null)p.sendMessage(refusal);
            else syncBarItem(p,s,slot,inv,itemId);
            return;
        }
        if("Drink".equalsIgnoreCase(opt)){
            if(Native950Powerbursts.handles(itemId)){
                String refusal=Native950Powerbursts.drink(p,inv,itemId);
                if(refusal!=null)p.sendMessage(refusal);
                else syncBarItem(p,s,slot,inv,itemId);
                return;
            }
            Native950Potions.Result drunk=Native950Potions.drink(p,itemContainers(p),inv,itemId);
            if(!drunk.accepted&&drunk.reason!=null)p.sendMessage(drunk.reason);
            else if(drunk.accepted)syncBarItem(p,s,slot,inv,itemId);
            return;
        }
        if("Bury".equalsIgnoreCase(opt)||"Scatter".equalsIgnoreCase(opt)){
            if(!Native950Prayer.offer(p,inv,itemId,1))p.sendMessage("You cannot "+opt.toLowerCase(java.util.Locale.ROOT)+" that right now.");
            else syncBarItem(p,s,slot,inv,itemId);
            return;
        }
        if(Native950EquipmentTypes.isWearLabel(opt)){
            p.sendMessage("Wear or wield that from your backpack for now.");
            return;
        }
        p.sendMessage("Use that item from your backpack.");
    }
    /** Prefer the live skilling inventory boundary; fall back to a cache-backed catalog for Eat/Drink exchanges. */
    private static Native950Containers itemContainers(Player p){
        Native950Containers live=Native950Skilling.containers(p);
        if(live!=null)return live;
        return new Native950Containers(p,new Native950ItemCatalog(java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
    }
    /**
     * After eat/drink/bury: follow an in-slot dose change, keep the binding when more of the same
     * item remain elsewhere, and only clear the bar when none are left.
     */
    private static void syncBarItem(Player p,State s,int slot,int inv,int beforeId){
        com.rs.game.item.Item after=p.getInventory().getItem(inv);
        if(after!=null&&after.getId()>0){
            if(after.getId()!=s.item[slot]){s.item[slot]=after.getId();publish(p,s,slot);persist(p,s);}
            return;
        }
        // The clicked slot emptied (unstackable food / last bone). Keep the shortcut if another copy remains.
        for(int i=0;i<28;i++){
            com.rs.game.item.Item it=p.getInventory().getItem(i);
            if(it!=null&&it.getId()==beforeId){if(s.item[slot]!=beforeId){s.item[slot]=beforeId;publish(p,s,slot);persist(p,s);}return;}
        }
        clear(p,s,slot);
    }
    private static boolean activateSpell(Player p,State s,int slot){
        if(s.type[slot]!=Native950AbilityBook.MAGIC)return false;
        int structure=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6740).getIntValue(s.id[slot]);
        if(structure<=0)return false;
        if(Native950Invention.isAbility(structure)){
            p.sendMessage("Select "+Native950Invention.abilityName(structure)+", then click an item in your backpack.");
            return true;
        }
        Native950Magic.Spell spell=Native950Magic.spell(structure);
        if(spell==null)spell=Native950MagicBooks.spell(structure);
        if(spell==null)return false;
        if(p.getSkills().getLevel(com.rs.game.player.Skills.MAGIC)<spell.level){
            p.sendMessage("You need Magic level "+spell.level+" to cast "+spell.name+".");return true;
        }
        if(Native950MagicBooks.click(p,FACE,FIRST_USE+STRIDE*slot,s.id[slot],structure,1))return true;
        if(spell.elemental()){Native950Magic.setAutocast(p,structure);p.sendMessage("Your Magic basic attacks will use "+spell.name+".");return true;}
        if(spell.teleport()){Native950MagicTeleports.start(p,spell);return true;}
        if(Native950SpellTargets.targetMask(spell)!=0){
            p.sendMessage("Select "+spell.name+", then click its target.");
            return true;
        }
        p.sendMessage(spell.name+" requires a compatible target. Cast it from the spellbook onto the target.");
        return true;
    }
    /** ;;nxt bar [<slot> <ability|clear>|mode <full|revolution|classic>|revo <slots> <kinds>]. */
    public static String command(Player p,String[] args){
        State s=state(p);if(!live(p,s))return "The action bar is not attached.";
        if(args.length==0){
            StringBuilder out=new StringBuilder("Action bar:");boolean any=false;
            for(int slot=0;slot<SLOTS;slot++){Ability a=Native950AbilityBook.byRow(s.type[slot],s.id[slot]);
                if(a!=null){any=true;out.append(' ').append(slot+1).append('=').append(a.name);}
                else if(Native950HouseSpellBindings.structure(s.type[slot],s.id[slot])>=0){any=true;out.append(' ').append(slot+1).append("=House Teleport");}}
            if(!any)out.append(" empty. Use ;;nxt bar <slot> <ability> or drag from the Powers book.");
            return out.append(" [").append(modeName(s.mode)).append(']').toString();
        }
        if(args[0].equalsIgnoreCase("mode")){
            if(args.length<2)return "Usage: ;;nxt bar mode <full|revolution|classic>.";
            int mode=args[1].toLowerCase(Locale.ROOT).startsWith("rev")?MODE_REVOLUTION
                    :args[1].toLowerCase(Locale.ROOT).startsWith("cla")?MODE_CLASSIC
                    :args[1].toLowerCase(Locale.ROOT).startsWith("full")?MODE_FULL_MANUAL:-1;
            if(mode<0)return "Usage: ;;nxt bar mode <full|revolution|classic>.";
            setMode(p,s,mode);return "Combat mode: "+modeName(mode)+".";
        }
        if(args[0].equalsIgnoreCase("revo")){
            if(args.length<3)return "Usage: ;;nxt bar revo <slots 1-14> <basic|enhanced|ultimate ...>.";
            int slots;try{slots=Integer.parseInt(args[1]);}catch(NumberFormatException bad){slots=-1;}
            if(slots<1||slots>SLOTS)return "Revolution slots must be 1.."+SLOTS+".";
            int kinds=0;
            for(int i=2;i<args.length;i++){
                String kind=args[i].toLowerCase(Locale.ROOT);
                if(kind.startsWith("bas"))kinds|=KIND_BASIC;
                else if(kind.startsWith("enh"))kinds|=KIND_ENHANCED;
                else if(kind.startsWith("thr"))kinds|=KIND_THRESHOLD;
                else if(kind.startsWith("ult"))kinds|=KIND_ULTIMATE;
                else return "Unknown ability kind '"+args[i]+"'.";
            }
            selectRevolution(p,slots,kinds);
            return "Revolution uses the first "+slots+" slot(s), kinds "+kinds+".";
        }
        int slot;try{slot=Integer.parseInt(args[0])-1;}catch(NumberFormatException bad){slot=-1;}
        if(slot<0||slot>=SLOTS)return "Slot must be 1.."+SLOTS+".";
        if(args.length<2)return "Usage: ;;nxt bar <slot> <ability|clear>.";
        if(args[1].equalsIgnoreCase("clear")){clear(p,s,slot);return "Slot "+(slot+1)+" cleared.";}
        StringBuilder name=new StringBuilder();for(int i=1;i<args.length;i++){if(i>1)name.append(' ');name.append(args[i]);}
        Ability ability=Native950AbilityBook.byName(name.toString().toLowerCase(Locale.ROOT));
        if(ability==null)return "Unknown or unsupported ability '"+name+"'.";
        assign(p,s,slot,ability);return "Slot "+(slot+1)+" now holds "+ability.name+".";
    }
    // ---- Persistence ----
    /** Named-preset / acceptance snapshot: one bar, abilities only (version 3). */
    static byte[] encode(int[] type,int[] id){return encode(type,id,MODE_FULL_MANUAL,SLOTS,KINDS_DEFAULT);}
    static byte[] encode(int[] type,int[] id,int mode,int revolutionSlots,int revolutionKinds){
        byte[] out=new byte[2+3*SLOTS+3];out[0]=VERSION_COMBAT;out[1]=SLOTS;
        for(int slot=0;slot<SLOTS;slot++){out[2+3*slot]=(byte)type[slot];out[3+3*slot]=(byte)(id[slot]>>>8);out[4+3*slot]=(byte)id[slot];}
        out[2+3*SLOTS]=(byte)mode;out[3+3*SLOTS]=(byte)revolutionSlots;out[4+3*SLOTS]=(byte)revolutionKinds;
        return out;
    }
    /** Null for absent or invalid single-bar snapshots (Ability presets, tests). */
    static int[][] decode(byte[] data){
        Layout layout=decodeLayout(data);
        if(layout==null)return null;
        // Named presets store one bar; expose the active bar of a multi-bar save.
        return new int[][]{layout.type[layout.currentBar],layout.id[layout.currentBar],
                {layout.mode,layout.revolutionSlots,layout.revolutionKinds}};
    }
    static final class Layout {
        final int[][] type=new int[BARS][SLOTS],id=new int[BARS][SLOTS],item=new int[BARS][SLOTS];
        int currentBar,mode=MODE_FULL_MANUAL,revolutionSlots=SLOTS,revolutionKinds=KINDS_DEFAULT;
        boolean locked;
        Layout(){for(int b=0;b<BARS;b++)java.util.Arrays.fill(item[b],-1);}
    }
    static byte[] encodeLayout(State s){
        boolean empty=true;
        for(int b=0;b<BARS&&empty;b++)for(int slot=0;slot<SLOTS;slot++)
            if(s.barsType[b][slot]!=0||s.barsItem[b][slot]>0)empty=false;
        boolean defaults=!s.locked&&s.currentBar==0&&s.mode==MODE_FULL_MANUAL&&s.revolutionSlots==SLOTS&&s.revolutionKinds==KINDS_DEFAULT;
        if(empty&&defaults)return null;
        try{
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out=new java.io.DataOutputStream(bytes);
            out.writeByte(VERSION);out.writeByte(BARS);out.writeByte(s.currentBar);out.writeByte(s.locked?1:0);
            out.writeByte(s.mode);out.writeByte(s.revolutionSlots);out.writeByte(s.revolutionKinds);
            for(int b=0;b<BARS;b++)for(int slot=0;slot<SLOTS;slot++){
                out.writeByte(s.barsType[b][slot]);out.writeShort(s.barsId[b][slot]);out.writeInt(s.barsItem[b][slot]);
            }
            return bytes.toByteArray();
        }catch(java.io.IOException impossible){throw new IllegalStateException(impossible);}
    }
    static Layout decodeLayout(byte[] data){
        if(data==null||data.length<2)return null;
        int version=data[0]&255;
        if(version==VERSION){
            try(java.io.DataInputStream in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(data))){
                in.readUnsignedByte();int bars=in.readUnsignedByte();
                // Older saves wrote 10 bars; pad the rest empty up to {@link #BARS}.
                if(bars<1||bars>BARS)return null;
                Layout layout=new Layout();
                layout.currentBar=in.readUnsignedByte();layout.locked=in.readUnsignedByte()!=0;
                layout.mode=in.readUnsignedByte();layout.revolutionSlots=in.readUnsignedByte();layout.revolutionKinds=in.readUnsignedByte();
                if(layout.currentBar>=BARS||layout.mode>MODE_CLASSIC||layout.revolutionSlots<1||layout.revolutionSlots>SLOTS
                        ||layout.revolutionKinds>(KIND_BASIC|KIND_ENHANCED|KIND_ULTIMATE|KIND_THRESHOLD))return null;
                for(int b=0;b<bars;b++)for(int slot=0;slot<SLOTS;slot++){
                    int t=in.readUnsignedByte(),i=in.readUnsignedShort(),item=in.readInt();
                    if(!slotLegal(t,i,item))return null;
                    layout.type[b][slot]=t;layout.id[b][slot]=i;layout.item[b][slot]=item;
                }
                if(in.available()!=0)return null;
                return layout;
            }catch(java.io.IOException|IllegalArgumentException bad){return null;}
        }
        // Migrate v1..v3 single-bar layouts into bar 1.
        if(data.length<2+3*SLOTS||data[1]!=SLOTS)return null;
        if(version==LEGACY_VERSION){if(data.length!=2+3*SLOTS)return null;}
        else if(version==2||version==VERSION_COMBAT){if(data.length!=2+3*SLOTS+3)return null;}
        else return null;
        Layout layout=new Layout();
        for(int slot=0;slot<SLOTS;slot++){
            int t=data[2+3*slot]&255,i=((data[3+3*slot]&255)<<8)|(data[4+3*slot]&255);
            if(t==0&&i==0)continue;
            if(!slotLegal(t,i,-1))return null;
            layout.type[0][slot]=t;layout.id[0][slot]=i;
        }
        if(version==2||version==VERSION_COMBAT){
            layout.mode=data[2+3*SLOTS]&255;layout.revolutionSlots=data[3+3*SLOTS]&255;layout.revolutionKinds=data[4+3*SLOTS]&255;
            if(layout.mode>MODE_CLASSIC||layout.revolutionSlots<1||layout.revolutionSlots>SLOTS
                    ||layout.revolutionKinds>(KIND_BASIC|KIND_ENHANCED|KIND_ULTIMATE|KIND_THRESHOLD))return null;
            if(version==2){if(layout.revolutionKinds>7)return null;if((layout.revolutionKinds&KIND_ENHANCED)!=0)layout.revolutionKinds|=KIND_THRESHOLD;}
        }
        return layout;
    }
    private static boolean slotLegal(int type,int id,int item){
        // TYPE_ITEM (0): empty (item<=0) or an inventory shortcut (item>0); both keep id 0.
        if(type==TYPE_ITEM)return id==0;
        if(item>0)return false;
        if(Native950AbilityBook.byRow(type,id)!=null)return true;
        if(Native950HouseSpellBindings.structure(type,id)>=0)return true;
        if(type==Native950AbilityBook.MAGIC){
            int structure=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(6740).getIntValue(id);
            return structure>0&&(Native950Magic.spell(structure)!=null||Native950MagicBooks.spell(structure)!=null);
        }
        return false;
    }
    /** Copy only the current bar's abilities (named presets); never live cooldowns. */
    static byte[] snapshot(Player p){State s=state(p);return !live(p,s)?null:encode(s.type,s.id,s.mode,s.revolutionSlots,s.revolutionKinds);}
    static boolean restorePreset(Player p,byte[] bytes){
        State s=state(p);Layout saved=decodeLayout(bytes);if(!live(p,s)||saved==null||p.isLocked())return false;
        Native950OffensiveAbilities.cancel(p);
        System.arraycopy(saved.type[saved.currentBar],0,s.type,0,SLOTS);
        System.arraycopy(saved.id[saved.currentBar],0,s.id,0,SLOTS);
        System.arraycopy(saved.item[saved.currentBar],0,s.item,0,SLOTS);
        s.mode=saved.mode;s.revolutionSlots=saved.revolutionSlots;s.revolutionKinds=saved.revolutionKinds;
        persist(p,s);publishMode(p,s);for(int slot=0;slot<SLOTS;slot++){s.overlay[slot]=-2;publish(p,s,slot);}cooldownChanged(p);
        Native950CombatQa.event(p,"bar.restore","mode",s.mode,"slots",SLOTS);
        return true;
    }
    /** Bounded validation for the save decoder: a bad layout is dropped, never fails the load. */
    public static boolean validSaved(byte[] data){return decodeLayout(data)!=null;}
}
