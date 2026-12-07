package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;
/** Paired-cache Powers HUD faces. Mounting a root wrapper alone never creates its inner ability book. */
public final class Native950PowersUi {
    private Native950PowersUi(){}
    // enum7716 key, face, grid, server ability book, root attach, native8422 arguments.
    static final int[][] SURFACES={
        {6,1460,1,1,148,95682565,95682566,95682567,1},
        {7,1452,1,5,159,95158279,95158280,95158283,2},
        {5,1461,1,6,170,95748103,95748104,95748107,3},
        {33,1884,1,6,181,123469831,123469832,123469835,8},
        {34,1885,1,0,192,123535367,123535368,123535371,9},
        {35,1887,1,0,203,123666439,123666440,123666443,10},
        {36,1886,1,0,214,123600903,123600904,123600907,11},
        {42,1219,1,29,225,79888391,79888392,79888395,4},
        {43,1220,1,29,236,79953927,79953928,79953931,14},
        {44,1221,1,29,247,80019463,80019464,80019467,15},
        {8,1883,1,3,258,123404295,123404296,123404299,12},
        {39,1449,1,3,269,94961671,94961672,94961675,12},
        {40,1882,1,4,280,123338759,123338760,123338763,13}
    };
    private static Object verified;
    static int[] surface(int face){for(int[] r:SURFACES)if(r[1]==face)return r;return null;}
    public static boolean mounted(Player p,int face){int[] r=surface(face);return r!=null&&p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getInterfaceManager().getInterfaceParentId(face)==((1477<<16)|r[4]);}
    public static void bootstrap(Player p){verify();Native950AbilityUnlocks.refresh(p);for(int[] r:SURFACES){
        // Defence is already mounted by Native950Abilities; do not replace its session owner.
        if(r[1]!=1449){p.getRealChannel().write(Native950Packets.openSub(1477,r[4],r[1],true));p.getInterfaceManager().registerNativeOpen(r[1],1477,r[4]);}
        initialize(p,r);
    }}
    private static void initialize(Player p,int[] r){
        p.getRealChannel().write(Native950Packets.runClientScript(8422,r[5],r[6],r[7],r[8]));
        rearm(p,r[1],r[2],r[3]);
    }
    /** Re-arm IF_SETEVENTS after script 8422 rebuilds a Powers/Magic grid (login book publish, book switch). */
    static void rearmMagic(Player p,int face,int grid){
        int[] r=surface(face);if(r==null)return;rearm(p,face,grid,r[3]);
    }
    private static void rearm(Player p,int face,int grid,int book){
        if(p==null||p.getRealChannel()==null)return;
        p.getRealChannel().write(Native950Packets.interfaceEvents(face,grid,0,Native950PowersRows.LAST_ROW,2));
        for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.book==book)
            p.getRealChannel().write(Native950Packets.interfaceEvents(face,grid,a.row,a.row,Native950UndeadArmy.events(a,Native950ActionBarEvents.POWERS_ROW_EVENTS)));
        Native950HouseSpellBindings.arm(p,face,grid);
        Native950SpellTargets.arm(p,face,grid); // SKILLS11P2 magic: Cast/Autocast + target bits
        Native950AnimateDead.arm(p,face,grid);
    }
    public static void opened(Player p,int menu,int page){if(menu!=2)return;
        int face=page==1?1450:page==2?1456:page==3?1459:page==4?1207:page==5?1880:-1;
        if(face<0)return;int grid=face==1450?3:1;
        int first=face==1450?0:7,second=face==1450?1:8,third=face==1450?7:11;
        p.getRealChannel().write(Native950Packets.runClientScript(8422,(face<<16)|first,(face<<16)|second,(face<<16)|third,page));
        int book=page==1?1:page==2?5:page==3?6:page==4?29:page==5?3:0;
        rearm(p,face,grid,book);
    }
    public static Native950AbilityBook.Ability dragAbility(Player p,int face,int grid,int row){
        int[] r=surface(face);return r!=null&&grid==r[2]&&mounted(p,face)?Native950AbilityBook.byRow(r[3],row):null;
    }
    public static boolean handle(Player p,InterfaceAction a){
        int[] r=surface(a.interfaceId());if(r==null||a.interfaceId()==1449)return false;
        if(!mounted(p,r[1])||a.componentId()!=r[2]||a.itemId()!=-1||a.slot()<0||a.slot()>Native950PowersRows.LAST_ROW)return true;
        Native950AbilityBook.Ability ability=Native950AbilityBook.byRow(r[3],a.slot());
        if(a.option()==2&&Native950UndeadArmy.isArmy(ability)){
            if(p.getControlerManager().processButtonClick(r[1],r[2],a.slot(),-1,com.rs.network.packet.PacketRepository.ACTION_BUTTON2_PACKET)&&mounted(p,r[1]))Native950UndeadArmy.open(p);
            return true;
        }
        if(ability!=null&&a.option()==1){
            if(ability.book==Native950AbilityBook.DEFENCE||ability.book==Native950AbilityBook.CONSTITUTION)Native950Abilities.activateFromSurface(p,ability,r[1],r[2],a.slot());
            else Native950OffensiveAbilities.activateFromSurface(p,ability,r[1],r[2],a.slot());return true;
        }
        if(a.option()!=1&&a.option()!=2)return true;
        if(r[0]==5||r[0]==33||r[0]==34||r[0]==35||r[0]==36){
            int structure=RS3ClientScriptMap.getMap(6740).getIntValue(a.slot());
            if(Native950ArchaeologyFixate.click(p,r[1],r[2],a.slot(),structure,a.option()))return true;
            if(Native950DgSpells.handles(structure)){if(a.option()==1)Native950DgSpells.cast(p,structure);return true;} // BIG8P2 dungeoneering: the Daemonheim spellbook
            if(Native950HousingTeleport.handles(structure)){
                if(a.option()==1)Native950HouseSpellBindings.activate(p,r[1],r[2],a.slot());
                return true;
            }
            if(Native950MagicBooks.click(p,r[1],r[2],a.slot(),structure,a.option()))return true; // SKILLS11 magic: Ancient/Lunar rows, wrong-book refusal
            if(Native950Invention.isAbility(structure)){
                if(a.option()==1)p.sendMessage("Select "+Native950Invention.abilityName(structure)+", then click an item in your backpack.");
                return true;
            }
            Native950Magic.Spell spell=Native950Magic.spell(structure);
            if(spell==null)spell=Native950MagicBooks.spell(structure);
            if(spell!=null){
                if(p.getSkills().getLevel(Skills.MAGIC)<spell.level||spell.struct!=14763&&p.getSkills().getLevelForXp(Skills.MAGIC)<spell.level){p.sendMessage("You need Magic level "+spell.level+" to cast "+spell.name+".");return true;}
                if(p.isDead()||p.isLocked()||p.closeInterfaceLocked||p.getNextWorldTile()!=null)return true;
                Native950AchievementCamelot.Cast camelotSurface=spell.struct==14763?Native950AchievementCamelot.starting(p,null,spell,new com.rs.game.WorldTile(spell.x,spell.y,spell.plane)):null;
                if(spell.struct==14763&&camelotSurface==null)return true;
                int packet=a.option()==2?com.rs.network.packet.PacketRepository.ACTION_BUTTON2_PACKET:com.rs.network.packet.PacketRepository.ACTION_BUTTON1_PACKET;
                if(!p.getControlerManager().processButtonClick(r[1],r[2],a.slot(),-1,packet)||!mounted(p,r[1])||camelotSurface!=null&&!camelotSurface.current(false))return true;
                Native950SpellTargets.activate(p,spell,a.option());return true;
            }
        }
        p.sendMessage("That ability is visible in the current cache but its combat action is not implemented yet.");return true;
    }
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Ribbon surfaces require paired950 cache");
        try(InputStream in=Native950PowersUi.class.getResourceAsStream("/native950/ribbon-powers-custom-950.properties")){
            if(in==null)throw new IllegalStateException("Missing ribbon surface pins");Properties pins=new Properties();pins.load(in);
            for(String key:pins.stringPropertyNames()){String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));
                if(raw==null)throw new IllegalStateException("Missing ribbon asset "+key);StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(h.toString()))throw new IllegalStateException("Changed ribbon asset "+key);}
        }catch(Exception e){throw new IllegalStateException("Ribbon cache binding failed",e);}verified=Cache.STORE;
    }
}
