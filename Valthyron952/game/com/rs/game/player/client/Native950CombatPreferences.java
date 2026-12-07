package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;

/** Versioned preferences, independent of action-bar and named-preset layouts. Edits commit before publishing.
 * Unknown or malformed saved bytes remain untouched and disable edits/automatic switching until repaired.
 */
public final class Native950CombatPreferences {
    public static final int TAG=42,VERSION=1,ROWS=18;
    public static final int NUMERIC=55114,SHIFT_DROP=54933,PRESET_SWITCH=39242,BIND_DISABLED=39243;
    public static final int NUMERIC_ROW=10496,SHIFT_ROW=9474,BIND_BASE=10752;
    private static final int[] STYLE={39244,39245,39246,39247,39248,39249,39250,39251,39252,39253,44722,44723,44724,49961,49962,53210,53211,53213};
    private static final int[] HUD={44725,44726,44727,44728,44729,44730,44731,44732,44733,44734,44735,44736,44737,49963,49964,53212,53214,53215};
    private static final int[] PRESET={44738,44739,44740,44741,44742,44743,44744,44745,44746,44747,44748,44749,44750,49960,49965,53216,53218,53219};
    private static final int[] STYLE_STRUCT={41513,41514,41515,41516,41517,41518,41519,41520,41521,41522,42725,42726,42728,38946,39247,47994,47995,47996};
    private static final int[] HUD_STRUCT={42729,42730,42774,42775,42776,42777,42778,42779,42780,42781,42782,42783,42784,39403,39404,47997,47998,47999};
    private static final int[] PRESET_STRUCT={42785,42786,42787,42788,42789,42790,42791,42792,42793,42794,42795,42796,42797,39405,39406,48000,48001,48002};
    private static final String[] STYLE_NAMES={"None","Any melee","Dual-wield melee","Two-handed melee","Any ranged","Dual-wield ranged","Two-handed ranged","Any magic","Dual-wield magic","Two-handed magic","Any Necromancy","Dual-wield Necromancy","Two-handed Necromancy"};
    private static final Object SELECTION=new Object();
    private static volatile Object verifiedStore;
    private static final String[] NUMERIC_NAMES={"Off","On - Centre","On - Top right"};
    private Native950CombatPreferences() { }
    static final class State {
        int numeric=2;boolean shiftDrop=true,enabled,presetSwitch=true;final int[] styles=new int[ROWS],presets=new int[ROWS];
    }
    private static final class Selection {
        final Channel owner;final int row;final byte[] expected;final long when=System.nanoTime();
        Selection(Player p,int row){owner=p.getRealChannel();this.row=row;expected=raw(p);}
    }
    static byte[] raw(Player p){return Native950FeatureState.stored(p).get(TAG);}
    static State decode(byte[] bytes){
        State state=new State();if(bytes==null)return state;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){
            if(in.readUnsignedByte()!=VERSION||in.readUnsignedByte()!=ROWS)throw new IOException("Unknown combat preference version");
            state.numeric=in.readUnsignedByte();int flags=in.readUnsignedByte();if(state.numeric>2||(flags&~7)!=0)throw new IOException("Invalid preference flags");
            state.shiftDrop=(flags&1)!=0;state.enabled=(flags&2)!=0;state.presetSwitch=(flags&4)!=0;
            for(int i=0;i<ROWS;i++){state.styles[i]=in.readUnsignedByte();state.presets[i]=in.readUnsignedByte();if(state.styles[i]>12||state.presets[i]>Native950AbilityPresets.COUNT)throw new IOException("Invalid binding");}
            if(in.available()!=0)throw new IOException("Trailing preference data");return state;
        }catch(IOException failure){throw new IllegalArgumentException("Unreadable combat preferences; original bytes preserved",failure);}
    }
    static byte[] encode(State s){
        if(s.numeric<0||s.numeric>2)throw new IllegalArgumentException("Invalid numeric preference");
        byte[] out=new byte[4+2*ROWS];out[0]=VERSION;out[1]=ROWS;out[2]=(byte)s.numeric;out[3]=(byte)((s.shiftDrop?1:0)|(s.enabled?2:0)|(s.presetSwitch?4:0));
        for(int i=0;i<ROWS;i++){if(s.styles[i]<0||s.styles[i]>12||s.presets[i]<0||s.presets[i]>Native950AbilityPresets.COUNT)throw new IllegalArgumentException("Invalid binding");out[4+i*2]=(byte)s.styles[i];out[5+i*2]=(byte)s.presets[i];}return out;
    }
    /** Unknown versions are intentionally opaque to the feature envelope, never silently replaced. */
    public static boolean validSaved(byte[] data){try{decode(data);return true;}catch(IllegalArgumentException invalid){return false;}}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950ActionBar.snapshot(p)!=null;}
    public static int numeric(Player p){if(p==null)return 2;try{return decode(raw(p)).numeric;}catch(IllegalArgumentException invalid){return 2;}}
    public static boolean shiftDrop(Player p){if(p==null)return true;try{return decode(raw(p)).shiftDrop;}catch(IllegalArgumentException invalid){return true;}}
    /** Bridge the native generic settings catalog to the existing versioned preferences. */
    static Integer settingValue(Player p,int struct){
        try{State s=decode(raw(p));
            if(struct==49437)return s.numeric;if(struct==41511)return s.presetSwitch?1:0;if(struct==41512)return s.enabled?0:1;
            for(int i=0;i<ROWS;i++){if(struct==STYLE_STRUCT[i])return s.styles[i];if(struct==HUD_STRUCT[i])return 0;if(struct==PRESET_STRUCT[i])return s.presets[i];}
        }catch(IllegalArgumentException unreadable){/* Existing preference bytes stay opaque. */}
        return null;
    }
    static boolean validateSetting(Player p,int struct,int value){
        boolean owned=struct==49437||struct==41511||struct==41512;
        for(int i=0;i<ROWS;i++)owned|=struct==STYLE_STRUCT[i]||struct==HUD_STRUCT[i]||struct==PRESET_STRUCT[i];
        if(owned){try{decode(raw(p));verifyCacheBindings();}catch(RuntimeException invalid){return refused(p);}}
        if(struct==49437)return value>=0&&value<=2;
        if(struct==41511||struct==41512)return value==0||value==1;
        for(int i=0;i<ROWS;i++){
            if(struct==STYLE_STRUCT[i])return value>=0&&value<=12;
            if(struct==HUD_STRUCT[i]){if(value==0)return true;p.sendMessage("Bindings currently support the main action bar.");return false;}
            if(struct==PRESET_STRUCT[i]){if(value>=0&&value<=Native950AbilityPresets.COUNT)return true;p.sendMessage("Choose one of your ten named presets, or None.");return false;}
        }
        return true;
    }
    static void settingChanged(Player p,int struct,int value){
        Integer known=settingValue(p,struct);if(known==null||known==value)return;
        State s;try{s=decode(raw(p));}catch(IllegalArgumentException unreadable){return;}
        if(struct==49437)s.numeric=value;else if(struct==41511)s.presetSwitch=value!=0;else if(struct==41512)s.enabled=value==0;
        else for(int i=0;i<ROWS;i++){if(struct==STYLE_STRUCT[i])s.styles[i]=value;else if(struct==PRESET_STRUCT[i])s.presets[i]=value;}
        commit(p,s);
    }
    public static void bootstrap(Player p){if(p==null||p.getRealChannel()==null)return;try{publish(p,decode(raw(p)));}catch(RuntimeException invalid){p.sendMessage("Combat preferences are unavailable; saved preferences have been preserved.");}}
    public static synchronized void verifyCacheBindings(){if(verifiedStore==com.rs.cache.Cache.STORE&&verifiedStore!=null)return;Native950QuestPinFile.verify("/native950/combat-preferences-pins.properties");verifiedStore=com.rs.cache.Cache.STORE;}
    public static void close(Player p){if(p!=null)p.getTemporaryAttributtes().remove(SELECTION);}
    /** Only these rows own native enum-selection packets; checkbox rows require IF_BUTTON. */
    public static boolean isDropdownRow(int row){return row==NUMERIC_ROW||field(row)>=0;}
    /** Native 365:19 row selection; caller must authenticate the mounted settings interface. */
    public static boolean select(Player p,int row){
        close(p);if(!ready(p))return false;
        if(row==SHIFT_ROW)return change(p,"shift",-1,0,0);
        if(row==BIND_BASE+1)return change(p,"preset-switch",-1,0,0);
        if(row==BIND_BASE+2)return change(p,"enabled",-1,0,0);
        if(row!=NUMERIC_ROW&&field(row)<0)return false;
        p.getTemporaryAttributtes().put(SELECTION,new Selection(p,row));return true;
    }
    /** Single-use row/value authority is channel-bound, time-bounded, and revoked by any intervening edit. */
    public static boolean value(Player p,int value){
        if(p==null)return false;Object pending=p.getTemporaryAttributtes().remove(SELECTION);if(!(pending instanceof Selection))return false;
        Selection s=(Selection)pending;if(!ready(p)||s.owner!=p.getRealChannel()||System.nanoTime()-s.when>30000000000L||!Arrays.equals(s.expected,raw(p)))return false;
        try{State state=decode(raw(p));if(s.row==NUMERIC_ROW){if(value<0||value>2)return false;state.numeric=value;}
            else{int f=field(s.row),row=f/3,kind=f%3;if(f<0)return false;
                if(kind==0){if(value<0||value>12)return false;state.styles[row]=value;}
                else if(kind==1){if(value!=0){p.sendMessage("Bindings support the main action bar.");publish(p,state);return true;}}
                else{if(value<0||value>Native950AbilityPresets.COUNT){p.sendMessage("Choose one of your ten named presets, or None.");publish(p,state);return true;}state.presets[row]=value;}}
            return commit(p,state);
        }catch(IllegalArgumentException invalid){return refused(p);}
    }
    static int field(int row){int offset=row-BIND_BASE-4;if(offset<0)return -1;int index=offset/4,kind=offset%4;return index<ROWS&&kind<3?index*3+kind:-1;}
    private static boolean commit(Player p,State state){
        try{verifyCacheBindings();}catch(RuntimeException unavailable){p.sendMessage("Combat preferences are unavailable for this cache; previous preferences were preserved.");return false;}
        try{Native950FeatureState.put(p,TAG,encode(state));}catch(IllegalArgumentException full){p.sendMessage("Combat preferences could not be saved; previous preferences were preserved.");return false;}
        close(p);publish(p,state);if(Native950CombatQa.enabled(p))Native950CombatQa.event(p,"preferences.change","numeric",state.numeric,"bindingEnabled",state.enabled);return true;
    }
    private static boolean refused(Player p){p.sendMessage("Saved combat preferences are unreadable and have been preserved.");return false;}
    private static boolean change(Player p,String kind,int value,int style,int preset){
        if(!ready(p))return false;try{State s=decode(raw(p));
            if("numeric".equals(kind)){if(value<0||value>2)return false;s.numeric=value;}
            else if("shift".equals(kind))s.shiftDrop=value<0?!s.shiftDrop:value!=0;
            else if("enabled".equals(kind))s.enabled=value<0?!s.enabled:value!=0;
            else if("preset-switch".equals(kind))s.presetSwitch=value<0?!s.presetSwitch:value!=0;
            else if("bind".equals(kind)){if(value<0||value>=ROWS||style<0||style>12||preset<0||preset>Native950AbilityPresets.COUNT)return false;s.styles[value]=style;s.presets[value]=preset;}
            else return false;return commit(p,s);
        }catch(IllegalArgumentException invalid){return refused(p);}
    }
    /** First configured matching row wins, including an any-style row before a specific row. */
    static int boundPreset(State s,int style,boolean twoHanded,boolean dual){
        if(!s.enabled||style<0||style>3)return -1;int any=style*3+1,specific=twoHanded?any+2:dual?any+1:-1;
        for(int i=0;i<ROWS;i++)if(s.presets[i]>0&&(s.styles[i]==any||s.styles[i]==specific))return s.presets[i]-1;return -1;
    }
    /** Called only after a successful equipment transaction. A missing/invalid preset never changes the bar. */
    public static void equipmentChanged(Player p,boolean fromPreset){
        Native950AchievementGwd1.equipment(p);
        Native950AchievementHeart.equipment(p);
        Native950AchievementDagannoth.equipment(p);
        Native950AchievementAraxxor.equipment(p);
        if(!ready(p))return;
        Native950NecromancyWeaponEffects.equipmentChanged(p);
        Native950InventionCombatPerks.equipmentChanged(p);
        Native950RangedMagicEquipment.tick(p);
        Native950CombatRings.tick(p);
        Native950HavocArmour.equipmentChanged(p);
        Native950Magic.equipmentChanged(p);
        try{State s=decode(raw(p));if(!s.enabled||fromPreset&&!s.presetSwitch)return;
            int main=p.getEquipment().getWeaponId();if(main<0)return;Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(main);if(type==null)return;
            int style=Native950CombatStyles.classify(Native950CacheItems.definition(main)),off=p.getEquipment().getShieldId();
            boolean dual=off>=0&&Native950CombatStyles.classify(Native950CacheItems.definition(off))==style;
            int preset=boundPreset(s,style,type.twoHanded,dual);if(preset<0)return;
            Native950AbilityPresets.Entry row=Native950AbilityPresets.decode(Native950FeatureState.stored(p).get(Native950AbilityPresets.TAG))[preset];
            if(row.bar==null||Arrays.equals(row.bar,Native950ActionBar.snapshot(p)))return;
            String result=Native950AbilityPresets.load(p,preset);
            if(Native950CombatQa.enabled(p))Native950CombatQa.event(p,"preferences.switch","preset",preset+1,"style",style,"result",result);
        }catch(IllegalArgumentException unavailable){/* Preserve saved data and current bar when equipment or preference data is unavailable. */}
    }
    private static void publish(Player p,State s){
        Channel c=p.getRealChannel();if(c==null||!c.isActive())return;
        verifyCacheBindings();
        publish(p,c,NUMERIC,s.numeric);publish(p,c,SHIFT_DROP,s.shiftDrop?1:0);publish(p,c,PRESET_SWITCH,s.presetSwitch?1:0);publish(p,c,BIND_DISABLED,s.enabled?0:1);
        for(int i=0;i<ROWS;i++){publish(p,c,STYLE[i],s.styles[i]);publish(p,c,HUD[i],0);publish(p,c,PRESET[i],s.presets[i]);}
        Native950GameSettings.refreshPage(p);
    }
    private static void publish(Player p,Channel c,int bit,int value){p.getVarsManager().setVarBit(bit,value);c.write(Native950Packets.varbitSmall(bit,value));}
    public static String command(Player p,String args){
        if(!ready(p))return "Combat preferences require an active, unlocked session.";
        String[] parts=(args==null?"":args.trim()).split("\\s+");
        if(parts[0].isEmpty()||parts[0].equals("open")){open(p);return "Combat preferences opened.";}
        if(parts[0].equals("status")){try{State s=decode(raw(p));return "Numeric "+s.numeric+", shift-drop "+s.shiftDrop+", bindings "+s.enabled+", bank-preset switching "+s.presetSwitch+"; "+ROWS+" rows / "+Native950AbilityPresets.COUNT+" named presets.";}catch(IllegalArgumentException invalid){return invalid.getMessage();}}
        try{boolean done=false;
            if(parts.length==2&&parts[0].equals("numeric"))done=change(p,"numeric",Integer.parseInt(parts[1]),0,0);
            else if(parts.length==2&&(parts[0].equals("shift")||parts[0].equals("enabled")||parts[0].equals("preset-switch"))&&(parts[1].equals("on")||parts[1].equals("off")))done=change(p,parts[0],parts[1].equals("on")?1:0,0,0);
            else if(parts.length==4&&parts[0].equals("bind"))done=change(p,"bind",Integer.parseInt(parts[1])-1,Integer.parseInt(parts[2]),Integer.parseInt(parts[3]));
            if(done)return "Combat preferences saved.";
        }catch(NumberFormatException invalid){/* Show bounded command contract. */}
        return "Usage: combatprefs [open|status|numeric 0..2|shift on/off|enabled on/off|preset-switch on/off|bind row(1..18) style(0..12) preset(0..10)]";
    }
    public static void open(Player p){
        if(!ready(p))return;close(p);
        try{State s=decode(raw(p));List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
            for(int n=0;n<3;n++){final int value=n;choices.add(choice(p,"Ability cooldown numbers: "+NUMERIC_NAMES[n]+(s.numeric==n?" (selected)":""),()->{change(p,"numeric",value,0,0);open(p);}));}
            choices.add(choice(p,"Shift-click drop: "+s.shiftDrop,()->{change(p,"shift",-1,0,0);open(p);}));
            choices.add(choice(p,"Equipment bindings: "+s.enabled,()->{change(p,"enabled",-1,0,0);open(p);}));
            choices.add(choice(p,"Switch after bank preset: "+s.presetSwitch,()->{change(p,"preset-switch",-1,0,0);open(p);}));
            choices.add(choice(p,"Configure binding rows",()->rows(p)));menu(p,"Combat preferences",choices);
        }catch(IllegalArgumentException invalid){refused(p);}
    }
    private static void rows(Player p){if(!ready(p))return;try{State s=decode(raw(p));List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        for(int i=0;i<ROWS;i++){final int row=i;choices.add(choice(p,(i+1)+". "+STYLE_NAMES[s.styles[i]]+" -> "+(s.presets[i]==0?"None":"preset "+s.presets[i]),()->styles(p,row)));}menu(p,"First matching binding wins",choices);
    }catch(IllegalArgumentException invalid){refused(p);}}
    private static void styles(Player p,int row){List<Native950ProductionMenu.Choice> choices=new ArrayList<>();for(int i=0;i<STYLE_NAMES.length;i++){final int style=i;choices.add(choice(p,STYLE_NAMES[i],()->presets(p,row,style)));}menu(p,"Binding "+(row+1)+": weapon style",choices);}
    private static void presets(Player p,int row,int style){if(!ready(p))return;try{Native950AbilityPresets.Entry[] entries=Native950AbilityPresets.decode(Native950FeatureState.stored(p).get(Native950AbilityPresets.TAG));List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        choices.add(choice(p,"None",()->{change(p,"bind",row,0,0);rows(p);}));for(int i=0;i<entries.length;i++){final int preset=i+1;choices.add(choice(p,preset+". "+entries[i].name+(entries[i].bar==null?" (empty)":""),()->{change(p,"bind",row,style,preset);rows(p);}));}menu(p,"Binding "+(row+1)+": named preset",choices);
    }catch(IllegalArgumentException invalid){p.sendMessage("Saved ability presets are unreadable and have been preserved.");}}
    private static Native950ProductionMenu.Choice choice(Player p,String label,Runnable action){Channel owner=p.getRealChannel();byte[] expected=raw(p);return new Native950ProductionMenu.Choice(label,()->{if(ready(p)&&owner==p.getRealChannel()&&Arrays.equals(expected,raw(p)))action.run();else p.sendMessage("Preferences changed. Open the menu again.");});}
    private static void menu(Player p,String title,List<Native950ProductionMenu.Choice> choices){if(!ready(p))return;Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu!=null){menu.openChoices(title,choices);p.getRealChannel().flush();}}
}
