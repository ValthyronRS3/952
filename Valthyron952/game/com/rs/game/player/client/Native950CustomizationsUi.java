package com.rs.game.player.client;

import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Current-cache native Customizations catalog, detached previews, visual preferences and owned pets.
 * No purchases or account entitlements are fabricated. Stored choices cannot change real equipment.
 */
public final class Native950CustomizationsUi {
    public static final int TAG=27;
    private static final Object UI=new Object();
    private static final int[] BITS={673,674,678,687,688,40127};
    private static final int HIDE_MASK=(1<<0)|(1<<1)|(1<<2)|(1<<3)|(1<<4)|(1<<5)|(1<<7)|(1<<9)|(1<<10)|(1<<14);
    private static final Map<Integer,PetRow> PETS=petRows();
    private static final Map<Integer,WardrobeRow> WARDROBE=wardrobeRows();
    private static final List<int[]> PET_UNLOCKS=petUnlocks();
    private static final Map<Player,Companion> COMPANIONS=new IdentityHashMap<>();
    private Native950CustomizationsUi(){}
    private static final class State {
        final Thread owner=Thread.currentThread(); final Channel channel; final Native950Navigation nav;final int page,mode;
        final int[] bits=new int[BITS.length];int selected=-1,hide,gender,revision,wardrobeSlot,settle;boolean slotPopup,dispatching;final int[] preview=new int[16];
        State(Player p,Native950Navigation nav,int page,int mode){this.nav=nav;this.page=page;this.mode=mode;Arrays.fill(preview,-1);channel=p.getRealChannel();for(int i=0;i<BITS.length;i++)bits[i]=p.getVarsManager().getBitValue(BITS[i]);hide=saved(p)[1];gender=saved(p)[3];}
    }
    private static final class WardrobeRow {
        final int id,struct,item,slot,parent;final String name;
        WardrobeRow(String[] f){id=Integer.parseInt(f[0]);struct=Integer.parseInt(f[1]);item=Integer.parseInt(f[2]);slot=Integer.parseInt(f[3]);parent=Integer.parseInt(f[4]);name=f[5];}
    }
    private static final class PetRow {
        final int struct,npc,size;final boolean follower;final String name;
        PetRow(String[] f){struct=Integer.parseInt(f[0]);npc=Integer.parseInt(f[1]);follower=f[2].equals("1");size=Integer.parseInt(f[3]);name=f[4];}
    }
    private static final class Companion {final int struct;final NPC npc;int stuck;Companion(int s,NPC n){struct=s;npc=n;}}
    /** Format1: version, title struct, hidden slot mask, active pet struct, preferred title gender. Title -2 preserves an existing title until explicitly changed. */
    private static int[] saved(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);int[] d={-2,0,-1,0};if(b==null)return d;
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));if(b.length!=14||in.readUnsignedByte()!=1)return d;
            int title=in.readInt(),hide=in.readInt(),pet=in.readInt(),gender=in.readUnsignedByte();
            if((title!=-2&&!freeTitle(title)&&!Native950ArchaeologyGuild.ownsTitle(p,title)&&!Native950HunterMarkShop.ownsTitle(p,title)&&!Native950FarmingGarden.ownsTitle(p,title)&&!Native950PofBreedingRewards.ownsTitle(p,title)&&!Native950AchievementTitles.owned(p,title)&&!Native950AchievementShootingStar.ownsTitle(p,title))||(hide&~HIDE_MASK)!=0||gender>1||(pet!=-1&&(!PETS.containsKey(pet)||!PETS.get(pet).follower&&pet!=4543)))return d; // BIG8P2 archaeology: qualification titles pass the load check
            return new int[]{title,hide,pet,gender};
        }catch(IOException e){return d;}}
    private static boolean save(Player p,int[] d){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeInt(d[0]);out.writeInt(d[1]);out.writeInt(d[2]);out.writeByte(d[3]);byte[] raw=bytes.toByteArray();Native950FeatureState.capture(p).with(TAG,raw);Native950FeatureState.put(p,TAG,raw);return true;}catch(IllegalArgumentException full){p.sendMessage("Your saved customisation settings are full. Please try again after saving.");return false;}catch(IOException impossible){throw new AssertionError(impossible);}}
    /** Existing runtime appearance generation reads these; neither method touches equipment or bonuses. */
    public static int hiddenEquipmentMask(Player p){return p==null||!p.isNative950()?0:saved(p)[1];}
    public static int cosmeticItem(Player p,int slot){return -1;}
    public static void bootstrap(Player p){Native950PowersUi.verify();Native950PofBreedingRewards.publish(p);
        //950 menu32482 still references unnamed page21149. Its5327 flag hides it only when
        //8284 reports disabled;29610 is that page's disable bit. Do not unlock the blank slot.
        bit(p,29610,1);int[] d=saved(p);if(d[0]>=0){p.getAppearence().setTitle(param(d[0],2543,-1));bit(p,34341,d[3]);}p.getAppearence().generateAppearenceData();publishPetOwnership(p);}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean current(Player p,State s){return ready(p)&&s.owner==Thread.currentThread()&&s.channel==p.getRealChannel()&&p.getTemporaryAttributtes().get(UI)==s&&s.nav.isPage(1,s.page)&&p.getInterfaceManager().getInterfaceParentId(s.page==2?1843:1311)==((1448<<16)|3);}
    public static void opened(Player p,Native950Navigation nav,int menu,int page){if(menu!=1||page<2||page>6||page==4||!ready(p))return;
        Native950PowersUi.verify();State s=new State(p,nav,page,page==2?2:page==3?4:page==5?3:5);p.getTemporaryAttributtes().put(UI,s);
        bit(p,673,s.mode);bit(p,678,1);bit(p,687,0);bit(p,688,0);bit(p,40127,0);
        if(page==2){wardrobe(p,s);return;}
        if(s.mode==5)publishPetOwnership(p);
        p.getRealChannel().write(Native950Packets.runClientScript(6455,1));
        int size=RS3ClientScriptMap.getMap(catalog(s.mode)).getSize();
        for(int i=0;i<23;i++){int header=RS3ClientScriptMap.getMap(5960).getIntValue(i),grid=RS3ClientScriptMap.getMap(5961).getIntValue(i);if((header>>>16)==1311)arm(p,1311,header&65535,-1,0,2);if((grid>>>16)==1311)arm(p,1311,grid&65535,0,size*3-1,6);}
        for(int c:new int[]{478,487,398,424,526,513,514})arm(p,1311,c,-1,-1,2);
        // Client-only checkbox still drives catalogue filtering; no account unlock bits are changed.
        previewBody(p,0);p.getRealChannel().write(Native950Packets.hideInterface(1311,472,true));
        if(s.mode==3){s.selected=saved(p)[0]>=0?saved(p)[0]:11176;preview(p,s,s.selected);}
        if(s.mode==5&&saved(p)[2]>=0){s.selected=saved(p)[2];preview(p,s,s.selected);}
    }
    private static void wardrobe(Player p,State s){
        open(p,1843,264,1841);open(p,1841,3,1840);
        for(int i=0;i<8;i++)open(p,1843,252+i,1832+i);
        // Native950 replaced enum8464 with DB-table rows. Let its authored13151 own the catalog.
        int[] empty=new int[19],amount=new int[19];Arrays.fill(empty,-1);
        for(int id:new int[]{675,817,818})p.getRealChannel().write(Native950Packets.inventoryFull(id,false,empty,amount));
        // Use the native slot catalogue in list mode. Preview availability does not grant ownership.
        p.getRealChannel().write(Native950Packets.varcBitSmall(35134,1));
        p.getRealChannel().write(Native950Packets.varcBitSmall(35135,0));
        p.getRealChannel().write(Native950Packets.varcBitSmall(35136,0));
        p.getRealChannel().write(Native950Packets.varcBitSmall(35137,2));
        p.getRealChannel().write(Native950Packets.runClientScript(13151));
        for(int c:new int[]{193,207})arm(p,1843,c,-1,-1,2);
        browseWardrobe(p,s,0);
        //1843:0 queues onLoad13151; it can run after these immediate packet scripts and reset
        //6371 back to retail mask10. Settle once after that client load, never every tick.
        s.settle=3;
        for(int c:new int[]{279,286,309,323,271,302})arm(p,1843,c,-1,-1,2);
        arm(p,1843,184,0,18,60);arm(p,1843,183,0,0xfaff,1026);publishWardrobe(p,s);
    }
    private static void browseWardrobe(Player p,State s,int slot){
        s.wardrobeSlot=slot;
        int weapons=slot==3?262142:slot==5?268173312:0;
        //13170 takes search + type/category/slot filters + weapon/availability/source masks.
        //18216 mask74 includes every availability state, including unowned unavailable previews;
        //13250's ordinary-client mask10 otherwise produces an empty offline catalogue.
        p.getRealChannel().write(Native950Packets.runClientScript(13170,"",4,0,1<<slot,0,0,0,0,weapons,74,12858));
    }
    private static void publishWardrobe(Player p,State s){
        previewBody(p,s.hide,s.preview);p.getRealChannel().write(Native950Packets.playerModelSelf(1840,3));publishWardrobeItems(p,817,saved(p)[1]);publishWardrobeItems(p,818,s.hide,s.preview);p.getRealChannel().write(Native950Packets.runClientScript(8471,(1841<<16)|2,818));
        p.getRealChannel().write(Native950Packets.interfaceText(1843,312,"Apply"));
    }
    private static void publishWardrobeItems(Player p,int container,int hide){publishWardrobeItems(p,container,hide,null);}
    private static void publishWardrobeItems(Player p,int container,int hide,int[] preview){int[] items=new int[19],amounts=new int[19];Arrays.fill(items,-1);
        RS3ClientScriptMap invisible=RS3ClientScriptMap.getMap(8043);
        for(int i=0;i<16;i++)if((hide&(1<<i))!=0){int id=invisible.getIntValue(i);if(id>0){items[i]=id;amounts[i]=1;}}
        if(preview!=null)for(int slot=0;slot<16;slot++)if(preview[slot]>=0){items[slot]=preview[slot];amounts[slot]=1;}
        p.getRealChannel().write(Native950Packets.inventoryFull(container,false,items,amounts));
        p.getRealChannel().write(Native950Packets.interfaceText(1843,312,"Apply"));
    }
    private static void previewBody(Player p,int hide){previewBody(p,hide,null);}
    private static void previewBody(Player p,int hide,int[] override){
        int[] kits=p.getAppearence().getBodyStyleCopy(),colours=p.getAppearence().getColoursCopy();
        int[] equipment=new int[16];Arrays.fill(equipment,-1);int bodyHidden=0;
        for(int slot=0;slot<16;slot++){
            int id=override!=null?override[slot]:-1;boolean cosmetic=id>=0;
            if(!cosmetic){Item item=p.getEquipment().getItems().get(slot);if(item==null||(hide&(1<<slot))!=0)continue;id=item.getId();}
            ItemDefinitions d=Native950CacheItems.definition(id);
            if(cosmetic&&!validPreviewItem(p,d,slot))continue;
            if(!cosmetic){Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(id);if(type==null||type.slot!=slot||!type.genderSupported(p.getAppearence().isMale()))continue;}
            equipment[slot]=id;int h1=d.getEquipType(),h2=d.getEquipType2();if(h1>=0&&h1<16)bodyHidden|=1<<h1;if(h2>=0&&h2<16)bodyHidden|=1<<h2;
        }
        p.getRealChannel().write(Native950Packets.appearancePreview(p.getAppearence().isMale(),kits,colours,equipment,bodyHidden));
        p.getRealChannel().write(Native950Packets.varc(1968,0));
    }
    private static int catalog(int mode){return mode==3?5991:mode==4?5992:mode==5?7229:-1;}
    private static int param(int struct,int key,int fallback){Object v=GeneralRequirementMap.getMap(struct).getValue(key);return v instanceof Integer?(Integer)v:fallback;}
    private static String text(int struct,int key){return GeneralRequirementMap.getMap(struct).getStringValue(key);}
    private static boolean freeTitle(int struct){return struct==11176||struct==14538;}
    private static Native950SkillingPets.Pet pet(PetRow r){if(r==null||!r.follower)return null;for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values())if(pet.name.equalsIgnoreCase(r.name))return pet;return null;}
    private static boolean owned(Player p,int mode,int struct){if(mode==4)return struct==Native950QImpressingTheLocals.REST_STRUCT&&Native950QImpressingTheLocals.ownsRest(p);if(mode==3)return freeTitle(struct)||Native950Prifddinas.ownsTitle(p,struct)||Native950ArchaeologyGuild.ownsTitle(p,struct)||Native950HunterMarkShop.ownsTitle(p,struct)||Native950FarmingGarden.ownsTitle(p,struct)||Native950PofBreedingRewards.ownsTitle(p,struct)||Native950AchievementTitles.owned(p,struct)||Native950AchievementShootingStar.ownsTitle(p,struct); /* BIG8P2 archaeology: qualification titles */if(mode==5){PetRow r=PETS.get(struct);Native950SkillingPets.Pet pet=pet(r);return Native950AchievementShootingStar.ownsPet(p,struct)||Native950BossPets.owned(p,struct)||pet!=null&&Native950SkillingPets.unlocked(p,pet.skill);}return false;}
    private static void preview(Player p,State s,int struct){s.selected=struct;s.revision++;
        p.getRealChannel().write(Native950Packets.interfaceText(1311,481,s.mode==4&&struct==Native950QImpressingTheLocals.REST_STRUCT&&owned(p,4,struct)
                ?Native950QImpressingTheLocals.restSelected(p)?"Deactivate":"Activate":"Apply"));
        if(s.mode==3)p.getRealChannel().write(Native950Packets.runClientScript(6454,struct,param(struct,2543,-1),s.gender));
        else if(s.mode==4){previewBody(p,hiddenEquipmentMask(p));p.getRealChannel().write(Native950Packets.runClientScript(2716,struct,-1));}
        else if(s.mode==5){PetRow pet=PETS.get(struct);if(pet==null)return;
            p.getRealChannel().write(Native950Packets.runClientScript(7422,struct,Native950AchievementShootingStar.petNpc(p,struct,pet.npc),-1,0,param(struct,2540,0),param(struct,2541,70),0,-1,0,0));
            p.getRealChannel().write(Native950Packets.runClientScript(7425,pet.name));
            p.getRealChannel().write(Native950Packets.interfaceText(1311,401,saved(p)[2]==struct?"Dismiss Pet":"Call Pet"));
        }
        p.getRealChannel().write(Native950Packets.hideInterface(1311,472,false));
        p.getRealChannel().write(Native950Packets.varc(1965,-1));
    }
    public static boolean handle(Player p,InterfaceAction a){Object o=p.getTemporaryAttributtes().get(UI);if(!(o instanceof State))return false;State s=(State)o;
        if(s.dispatching)return true;
        if(s.page==2&&s.slotPopup&&a.interfaceId()==1477&&a.componentId()==897){
            s.slotPopup=false;if(!current(p,s)||a.option()!=1||a.itemId()!=-1)return true;
            boolean valid=false;for(int index=0;index<11;index++)if(RS3ClientScriptMap.getMap(12198).getIntValue(index)==a.slot())valid=true;
            if(!valid||!p.getControlerManager().processButtonClick(1843,207,a.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s))return true;
            p.getRealChannel().write(Native950Packets.varcBitSmall(35135,a.slot()));
            p.getRealChannel().write(Native950Packets.runClientScript(13169,-1,2));browseWardrobe(p,s,a.slot());return true;
        }
        if(a.interfaceId()!=(s.page==2?1843:1311))return false;if(!current(p,s)||a.itemId()!=-1||a.option()<1||a.option()>(s.page==2?10:5))return true;
        int c=a.componentId(),slot=a.slot();if(s.page==2)return wardrobeAction(p,s,a);
        int category=-1;for(int i=0;i<23;i++)if(RS3ClientScriptMap.getMap(5960).getIntValue(i)==((1311<<16)|c))category=i;
        boolean fixed=c==478||c==487||c==398||c==424||c==526||c==513||c==514;
        int chosen=-1;
        if(category>=0){if(a.option()!=1||(slot!=-1&&slot!=0))return true;}
        else if(fixed){if(a.option()!=1||slot!=-1)return true;}
        else {if(slot<0||a.option()>2)return true;RS3ClientScriptMap entries=RS3ClientScriptMap.getMap(catalog(s.mode));if(slot/3>=entries.getSize())return true;chosen=entries.getIntValue(slot/3);int cat=param(chosen,2532,-1);if(c!=195&&RS3ClientScriptMap.getMap(5961).getIntValue(cat)!=((1311<<16)|c))return true;if(param(chosen,2531,-1)!=s.mode)return true;}
        long restBefore=s.mode==4?Native950QImpressingTheLocals.restState(p):0;
        s.dispatching=true;try{
        if(!p.getControlerManager().processButtonClick(1311,c,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s)
                ||s.mode==4&&Native950QImpressingTheLocals.restState(p)!=restBefore)return true;
        if(category>=0){s.selected=-1;p.getRealChannel().write(Native950Packets.runClientScript(7492,category));return true;}
        if(chosen>=0){preview(p,s,chosen);if(a.option()==2)apply(p,s);return true;}
        if(c==487){s.selected=-1;p.getRealChannel().write(Native950Packets.runClientScript(6455,1));if(s.mode==3)preview(p,s,saved(p)[0]>=0?saved(p)[0]:11176);return true;}
        if((c==513||c==514)&&s.mode==3){s.gender=c==514?1:0;if(s.selected>=0)preview(p,s,s.selected);return true;}
        if(s.mode==4&&c!=478)return true;
        if(c==478||c==398||c==424||c==526)apply(p,s);return true;
        }finally{s.dispatching=false;}
    }
    private static boolean wardrobeAction(Player p,State s,InterfaceAction a){int c=a.componentId(),slot=a.slot();
        if(c==193||c==207)System.out.println("[Valthyron952] Wardrobe filter component="+c+" option="+a.option()+" slot="+slot+" item="+a.itemId());
        s.settle=0;
        if(c==193||c==207){if(a.option()!=1||slot!=-1)return true;
            if(!p.getControlerManager().processButtonClick(1843,c,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s))return true;
            if(c==193){s.slotPopup=false;browseWardrobe(p,s,20);}else{s.slotPopup=true;arm(p,1477,897,0,18,2);}
            return true;
        }
        if(c==183){WardrobeRow row=WARDROBE.get(slot);if(row==null||(a.option()!=1&&a.option()!=10))return true;
            if(!p.getControlerManager().processButtonClick(1843,c,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s))return true;
            previewWardrobe(p,s,row);return true;}
        if(c==184){if(slot<0||slot>=16||a.option()<2||a.option()>4)return true;}
        else if(a.option()!=1||slot!=-1||!(c==279||c==286||c==309||c==323||c==271||c==302))return true;
        if(!p.getControlerManager().processButtonClick(1843,c,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,s))return true;
        if(c==279||c==286||c==323){s.hide=c==279?saved(p)[1]:c==286?HIDE_MASK:0;Arrays.fill(s.preview,-1);s.selected=-1;}
        else if(c==184){s.preview[slot]=-1;int mask=1<<slot;if(a.option()==4)s.hide|=mask&HIDE_MASK;else if(a.option()==3)s.hide&=~mask;else s.hide=(s.hide&~mask)|(saved(p)[1]&mask);}
        else if(c==309){for(int id:s.preview)if(id>=0){p.sendMessage("This is a wardrobe preview. That cosmetic has not been unlocked on this account.");return true;}int[] d=saved(p);d[1]=s.hide;if(!save(p,d))return true;p.getAppearence().generateAppearenceData();p.sendMessage("Your wardrobe changes have been applied.");}
        else {p.sendMessage(c==271?"The selected outfit has no recolourable cosmetic override.":"There are no owned cosmetic outfit pieces to save as a preset yet.");return true;}
        s.revision++;publishWardrobe(p,s);return true;
    }
    private static boolean validPreviewItem(Player p,ItemDefinitions d,int slot){
        if(d==null||!d.loaded||d.decodeFailure!=null||d.equipSlot!=slot||slot<0||slot>=16||d.noted||d.certTemplateId>=0)return false;
        int[] models=p.getAppearence().isMale()?new int[]{d.maleEquip1,d.maleEquip2,d.maleEquipModelId3}:new int[]{d.femaleEquip1,d.femaleEquip2,d.femaleEquipModelId3};
        boolean visible=false;for(int model:models){if(model>=0){byte[] raw=Cache.STORE.getIndexes()[47].getFile(model,0);if(raw==null||raw.length==0)return false;visible=true;}else if(model!=-1)return false;}
        return visible;
    }
    private static void previewWardrobe(Player p,State s,WardrobeRow row){
        int[] preview=s.preview.clone();boolean changed=false;
        for(WardrobeRow part:WARDROBE.values()){
            if(part!=row&&(row.slot!=20||part.parent!=row.struct))continue;
            if(part.item<0||part.slot<0||part.slot>=16)continue;
            ItemDefinitions d=Native950CacheItems.definition(part.item);if(!validPreviewItem(p,d,part.slot))continue;
            preview[part.slot]=part.item;changed=true;
        }
        if(!changed){p.sendMessage("That catalogue entry has no wearable preview for this character.");return;}
        System.arraycopy(preview,0,s.preview,0,16);s.selected=row.id;s.revision++;publishWardrobe(p,s);
    }
    private static Map<Integer,WardrobeRow> wardrobeRows(){Map<Integer,WardrobeRow> out=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950CustomizationsUi.class.getResourceAsStream("/native950/customization-wardrobe-950.tsv"),StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;WardrobeRow row=new WardrobeRow(line.split("\t",6));if(out.put(row.id,row)!=null)throw new IOException("Duplicate cosmetic identity");}}
        catch(Exception e){throw new IllegalStateException("Missing current wardrobe DB bindings",e);}if(out.size()!=5342)throw new IllegalStateException("Incomplete wardrobe catalog");return Collections.unmodifiableMap(out);
    }
    private static void apply(Player p,State s){int chosen=s.selected;if(chosen<0)return;
        if(!owned(p,s.mode,chosen)){String reason=text(chosen,4751);p.sendMessage(reason.isEmpty()?"You have not unlocked that customisation.":reason);return;}
        int[] d=saved(p);
        if(s.mode==3){d[0]=chosen;d[3]=s.gender;if(!save(p,d))return;bit(p,34341,s.gender);p.getAppearence().setTitle(param(chosen,2543,-1));p.getAppearence().generateAppearenceData();}
        else if(s.mode==4){if(chosen!=Native950QImpressingTheLocals.REST_STRUCT||!Native950QImpressingTheLocals.toggleRest(p))return;
            p.sendMessage(Native950QImpressingTheLocals.restSelected(p)?"Stan-ing Around is now your rest animation.":"Your usual rest animation is now selected.");s.selected=-1;
        }
        else if(s.mode==5){if(Native950Familiars.active(p)!=null){p.sendMessage("Dismiss your familiar before calling a pet.");return;}d[2]=d[2]==chosen?-1:chosen;if(!save(p,d))return;removePet(p);tick(p);preview(p,s,chosen);}
        p.getRealChannel().write(Native950Packets.hideInterface(1311,472,true));
    }
    public static void closed(Player p,int menu,int page){Object o=p.getTemporaryAttributtes().get(UI);if(!(o instanceof State))return;State s=(State)o;if(menu!=1||page!=s.page||s.owner!=Thread.currentThread())return;p.getTemporaryAttributtes().remove(UI);
        if(page==2){for(int i=0;i<8;i++)close(p,1843,252+i,1832+i);close(p,1841,3,1840);close(p,1843,264,1841);}
        if(s.channel==p.getRealChannel()&&s.channel.isActive()){for(int i=0;i<BITS.length;i++)bit(p,BITS[i],s.bits[i]);previewBody(p,hiddenEquipmentMask(p));}
    }
    public static void tick(Player p){if(p==null||!p.isNative950())return;Native950PofBreedingRewards.publish(p);
        Object state=p.getTemporaryAttributtes().get(UI);if(state instanceof State){State ui=(State)state;
            if(ui.page==2&&ui.settle>0&&--ui.settle==0&&current(p,ui)){
                p.getRealChannel().write(Native950Packets.varcBitSmall(35134,1));
                p.getRealChannel().write(Native950Packets.varcBitSmall(35135,0));
                p.getRealChannel().write(Native950Packets.varcBitSmall(35137,2));
                p.getRealChannel().write(Native950Packets.runClientScript(13163));
                p.getRealChannel().write(Native950Packets.runClientScript(13169,-1,2));
                browseWardrobe(p,ui,0);publishWardrobe(p,ui);
            }
        }
if(p.isActive()&&!p.hasFinished())publishPetOwnership(p);int id=saved(p)[2];Companion c=COMPANIONS.get(p);PetRow row=PETS.get(id);
        if(!p.isActive()||p.hasFinished()||p.isDead()||row==null||!owned(p,5,id)||Native950Familiars.active(p)!=null||!Native950Familiars.allowed(p)){removePet(p);return;}
        if(p.getNextWorldTile()!=null||p.hasTeleported())return;
        if(c!=null&&(c.struct!=id||c.npc.hasFinished()||!World.containsNPC(c.npc)||c.npc.getId()!=Native950AchievementShootingStar.petNpc(p,id,row.npc))){removePet(p);c=null;}
        if(c==null){WorldTile tile=Native950Familiars.findSpace(p,row.size);if(tile==null)return;NPC npc=NPC.createNative950Diagnostic(Native950AchievementShootingStar.petNpc(p,id,row.npc),tile);npc.enableNative950Movement();World.addNative950Npc(npc);World.updateEntityRegion(npc);Native950World.getInstance().nativeNpcs().add(npc);c=new Companion(id,npc);COMPANIONS.put(p,c);}
        NPC npc=c.npc;int distance=Math.max(Math.abs(p.getX()-npc.getX()),Math.abs(p.getY()-npc.getY()));
        if(npc.getPlane()!=p.getPlane()||distance>12||c.stuck>=8){WorldTile tile=Native950Familiars.findSpace(p,row.size);if(tile!=null){npc.resetWalkSteps();npc.setNextWorldTile(tile);c.stuck=0;}return;}
        if(p.isLocked()||p.isNative950ForceMovementActive()||p.getNextForceMovement()!=null)return;
        if(distance>2){npc.resetWalkSteps();npc.setRun(p.getRun());npc.calcFollow(p,2,true,true);if(npc.hasWalkSteps())c.stuck=0;else c.stuck++;}else {npc.resetWalkSteps();c.stuck=0;}
    }
    static boolean hasActivePet(Player player){return COMPANIONS.containsKey(player);}
    public static boolean handlesPet(NPC npc){for(Companion c:COMPANIONS.values())if(c.npc==npc)return true;return false;}
    public static boolean interactPet(Player p,NPC npc,int option){if(!handlesPet(npc))return false;Companion c=COMPANIONS.get(p);if(c==null||c.npc!=npc){p.sendMessage("That pet belongs to another adventurer.");return true;}if(!ready(p)||!p.withinDistance(npc,5)||p.getPlane()!=npc.getPlane())return true;
        String label=npc.getNative950MenuOption(option);if("Send home".equals(label)){int[] d=saved(p);d[2]=-1;if(!save(p,d))return true;removePet(p);p.sendMessage("You send your pet home.");}else if("Interact".equals(label)&&c.struct==Native950AchievementShootingStar.PET){
            if(Native950Dnd.get(p,"star.sprites")>=10){if(Native950AchievementShootingStar.toggleRetro(p)){removePet(p);tick(p);p.sendMessage("Your star sprite changes its appearance.");}else p.sendMessage("Your pet appearance could not be saved right now.");}
            else p.sendMessage("Mine ten crashed stars and talk to their sprites to unlock the retro appearance.");
        }else if("Interact".equals(label))p.sendMessage(PETS.get(c.struct).name+" is following you. Use Send home to dismiss your pet.");return true;}
    public static void onLogout(Player p){removePet(p);p.getTemporaryAttributtes().remove(UI);}
    private static void removePet(Player p){Companion c=COMPANIONS.remove(p);if(c==null)return;Native950World.getInstance().nativeNpcs().remove(c.npc);if(!c.npc.hasFinished())World.removeNative950Npc(c.npc);}
    private static void arm(Player p,int face,int c,int from,int to,int mask){p.getRealChannel().write(Native950Packets.interfaceEvents(face,c,from,to,mask));}
    private static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);p.getRealChannel().write(value>=0&&value<=255?Native950Packets.varbitSmall(id,value):Native950Packets.varbitLarge(id,value));}
    private static void close(Player p,int parent,int child,int face){if(p.getInterfaceManager().getInterfaceParentId(face)!=((parent<<16)|child))return;p.getRealChannel().write(Native950Packets.closeSub(parent,child));p.getInterfaceManager().unregisterNativeOpen(face);}
    private static void open(Player p,int parent,int child,int face){p.getRealChannel().write(Native950Packets.openSub(parent,child,face,true));p.getInterfaceManager().registerNativeOpen(face,parent,child);}
    private static void publishPetOwnership(Player p){Map<Integer,Integer> values=new TreeMap<>();for(int[] row:PET_UNLOCKS){int varp=row[1],mask=1<<row[2],value=values.containsKey(varp)?values.get(varp):p.getVarsManager().getValue(varp);values.put(varp,owned(p,5,row[0])?value|mask:value&~mask);}
        for(Map.Entry<Integer,Integer> e:values.entrySet())if(p.getVarsManager().getValue(e.getKey())!=e.getValue()){p.getVarsManager().setVar(e.getKey(),e.getValue());p.getRealChannel().write(Native950Packets.varp(e.getKey(),e.getValue()));}}
    private static List<int[]> petUnlocks(){List<int[]> out=new ArrayList<>();try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950CustomizationsUi.class.getResourceAsStream("/native950/customization-pet-unlocks-950.tsv"),StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t");out.add(new int[]{Integer.parseInt(f[0]),Integer.parseInt(f[1]),Integer.parseInt(f[2])});}}catch(Exception e){throw new IllegalStateException("Missing pet unlock display bindings",e);}if(out.size()!=31)throw new IllegalStateException("Incomplete pet unlocks");return Collections.unmodifiableList(out);}
    private static Map<Integer,PetRow> petRows(){Map<Integer,PetRow> map=new TreeMap<>();try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950CustomizationsUi.class.getResourceAsStream("/native950/customization-pets-950.tsv"),StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;PetRow r=new PetRow(line.split("\t"));if(map.put(r.struct,r)!=null)throw new IOException("Duplicate cosmetic pet");}}catch(Exception e){throw new IllegalStateException("Missing current pet links",e);}if(map.size()!=482)throw new IllegalStateException("Incomplete native pet catalog");return Collections.unmodifiableMap(map);}
}
