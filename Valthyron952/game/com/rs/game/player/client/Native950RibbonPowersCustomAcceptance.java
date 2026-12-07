package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import io.netty.buffer.ByteBuf;
import io.netty.util.ReferenceCountUtil;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual950 encrypted ribbon clicks; no account files, listeners or runtime restart. */
public final class Native950RibbonPowersCustomAcceptance {
 private static int checks,clicks;private static int[] browse;
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{test();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS ribbon powers/customizations: "+checks+" checks, "+clicks+" encrypted operations");}
 private static void test()throws Exception{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;for(int i=0;i<p.getEquipment().getItems().getSize();i++)p.getEquipment().getItems().set(i,null);
  p.getAppearence().setTitle(16);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);Native950CustomizationsUi.bootstrap(p);check(p.getAppearence().getTitleId()==16,"bootstrap preserves preexisting title until explicitly selected");check(p.getVarsManager().getBitValue(29610)==1,"unnamed native Customisations page1 is disabled and hidden");f.drain();Native950PowersUi.verify();for(int[] s:Native950PowersUi.SURFACES)check(Native950PowersUi.mounted(p,s[1]),"cache root surface "+s[1]);
  f.level(Skills.DEFENCE,99);f.give(1307,1);f.button(1307,2);f.drain();check(p.getEquipment().getWeaponId()==1307,"actual bronze weapon equipped");
  Native950AbilityBook.Ability anticipation=null;for(Native950AbilityBook.Ability a:Native950AbilityBook.all())if(a.effect==Native950AbilityBook.Effect.DAMAGE_REDUCTION)anticipation=a;
  check(anticipation!=null,"cache anticipation row");check(Native950Abilities.animation(p)>=0,"cache weapon supports Anticipation");check(!p.isLocked()&&p.getNextWorldTile()==null&&!p.closeInterfaceLocked,"fixture can cast");click(f,1883,1,anticipation.row);check(Native950Abilities.stunImmune(p),"defensive popout invokes real Anticipation backend");Native950Abilities.reset(p);
  p.getInterfaceManager().unregisterNativeOpen(1883);click(f,1883,1,anticipation.row);check(!Native950Abilities.stunImmune(p),"replaced popout refuses stale ability");Native950PowersUi.bootstrap(p);f.drain();
  f.nativeButton(1431,0,1,-1);clicks++;drainAppearance(f);check(browse!=null&&browse[0]==12858&&browse[1]==74&&browse[7]==1,"initial native Head catalogue includes locked previews");check(p.getVarsManager().getBitValue(673)==2,"Wardrobe initializes native mode");
  check(p.getInterfaceManager().getInterfaceParentId(1840)==((1841<<16)|3),"Wardrobe model face mounted");
  browse=null;for(int i=0;i<3;i++)Native950CustomizationsUi.tick(p);drainAppearance(f);check(browse!=null&&browse[7]==1&&browse[1]==74,"post-onLoad settlement restores actual Head catalogue filter");
  for(int i=0;i<8;i++)check(p.getInterfaceManager().getInterfaceParentId(1832+i)==((1843<<16)|(252+i)),"Wardrobe native row face "+i);
  f.nativeButton(1843,193,-1,-1);clicks++;drainAppearance(f);check(browse[7]==(1<<20)&&browse[1]==74,"Outfits uses native all-availability filter");
  click(f,1843,207,-1);f.nativeButton(1477,897,7,-1);clicks++;drainAppearance(f);check(browse[7]==(1<<7)&&browse[1]==74,"owned native slot popup chooses Legs catalogue");
  f.nativeButton(1843,183,1576,-1);clicks++;int[] preview=drainAppearance(f);check(preview!=null&&preview[7]==49227+2048,"DB cosmetic1576 previews actual Cerberus faulds49227 on wire");check(preview[3]==1307+2048,"preview retains real weapon");check(p.getEquipment().getItems().get(7)==null,"preview never equips catalogue item");click(f,1843,309,-1);check(Native950CustomizationsUi.hiddenEquipmentMask(p)==0&&p.getEquipment().getItems().get(7)==null,"paid catalogue preview cannot fabricate ownership on Apply");click(f,1843,279,-1);
  click(f,1843,286,-1);check(Native950CustomizationsUi.hiddenEquipmentMask(p)==0,"hide preview detached");click(f,1843,309,-1);int mask=Native950CustomizationsUi.hiddenEquipmentMask(p);check(mask!=0,"Apply saves visual mask");check(p.getEquipment().getWeaponId()==1307,"hide never removes real equipment");
  click(f,1843,323,-1);click(f,1843,279,-1);click(f,1843,309,-1);check(Native950CustomizationsUi.hiddenEquipmentMask(p)==mask,"Revert restores saved mask");click(f,1843,323,-1);click(f,1843,309,-1);check(Native950CustomizationsUi.hiddenEquipmentMask(p)==0,"Clear applies ordinary equipment");Native950CustomizationsUi.bootstrap(p);check(p.getAppearence().getTitleId()==16,"wardrobe-only saved preference preserves existing title");
  click(f,1477,715,19);check(p.getVarsManager().getBitValue(673)==3,"Titles native mode");check(p.getInterfaceManager().getInterfaceParentId(1840)==-1,"nested wardrobe owner retired");
  int titleBefore=p.getAppearence().getTitleId();select(f,5991,14538);check(p.getAppearence().getTitleId()==titleBefore,"title preview detached");click(f,1311,478,-1);check(p.getAppearence().getTitleId()==88,"cache-free title applies");
  int locked=-1;RS3ClientScriptMap titles=RS3ClientScriptMap.getMap(5991);for(int i=0;i<titles.getSize();i++){int st=titles.getIntValue(i);if(GeneralRequirementMap.getMap(st).getIntValue(2543)==16)locked=st;}check(locked>=0,"earned title record found");select(f,5991,locked);click(f,1311,478,-1);check(p.getAppearence().getTitleId()==88,"earned title cannot fabricate unlock");
  byte[] bytes=Native950FeatureState.stored(p).get(27);check(bytes!=null&&bytes.length==14,"bounded saved preferences");Native950CustomizationsUi.bootstrap(p);check(p.getAppearence().getTitleId()==88,"saved title restore");
  select(f,5991,11176);click(f,1311,478,-1);check(p.getAppearence().getTitleId()==-1,"Clear title works");
  click(f,1477,715,11);check(p.getVarsManager().getBitValue(673)==4,"Animations native mode");f.output.clear();select(f,5992,11170);check(f.output.contains(ServerPacket.RUNCLIENTSCRIPT)&&f.output.contains(ServerPacket.PLAYER_APPEARANCE_PREVIEW),"native animated detached preview produced");click(f,1311,478,-1);check(p.getAppearence().getTitleId()==-1,"unowned animation has no unrelated mutation");
  click(f,1477,715,23);check(p.getVarsManager().getBitValue(673)==5,"Pets native mode");select(f,7229,34089);int npcs=Native950World.getInstance().nativeNpcs().size();click(f,1311,398,-1);check(Native950World.getInstance().nativeNpcs().size()==npcs,"unowned pet not spawned");
  Native950SkillingPets.binding(p,true);f.give(38113,1);check(Native950SkillingPets.inspect(p,f.slot(38113),38113),"actual pet token unlock");check(Native950SkillingPets.unlocked(p,Skills.AGILITY),"authoritative pet ownership");click(f,1311,398,-1);check(Native950World.getInstance().nativeNpcs().size()==npcs+1,"owned pet spawned via native button");
  NPC pet=null;for(NPC n:Native950World.getInstance().nativeNpcs())if(Native950CustomizationsUi.handlesPet(n))pet=n;check(pet!=null&&pet.getId()==23176,"exact NPC5051 owned follower identity");
  Native950CustomizationsUi.tick(p);check(Native950CustomizationsUi.handlesPet(pet),"follower remains owned after lifecycle tick");click(f,1311,398,-1);check(Native950World.getInstance().nativeNpcs().size()==npcs,"native Dismiss removes follower");
  click(f,1311,398,-1);Native950CustomizationsUi.onLogout(p);check(Native950World.getInstance().nativeNpcs().size()==npcs,"logout removes world companion without deleting saved choice");Native950CustomizationsUi.tick(p);check(Native950World.getInstance().nativeNpcs().size()==npcs+1,"owned saved pet restores");
  Native950CustomizationsUi.onLogout(p);click(f,1477,718,1);int before=Native950CustomizationsUi.hiddenEquipmentMask(p);click(f,1843,309,-1);check(Native950CustomizationsUi.hiddenEquipmentMask(p)==before,"closed Wardrobe stale apply ignored");
 }}
 private static int[] drainAppearance(Native950ProductionUiAcceptance.Fixture f){
  f.channel.flush();f.channel.runPendingTasks();Object message;int[] look=null;
  while((message=f.channel.readOutbound())!=null)try{ByteBuf b=(ByteBuf)message;while(b.isReadable()){
   int opcode=(b.readUnsignedByte()-f.cipher.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-f.cipher.getAsInt())&255);
   ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode)kind=row;check(kind!=null,"known encrypted wardrobe output");int length=kind.size();if(length==-1)length=b.readUnsignedByte();else if(length==-2)length=b.readUnsignedShort();check(length>=0&&length<=b.readableBytes(),"bounded encrypted wardrobe output");
   int end=b.readerIndex()+length;if(kind==ServerPacket.RUNCLIENTSCRIPT&&length>=4&&b.getInt(end-4)==13170){StringBuilder types=new StringBuilder();int ch;while((ch=b.readUnsignedByte())!=0)types.append((char)ch);check(types.toString().equals("siiiiiiiiii"),"authored wardrobe13170 argument signature");browse=new int[10];for(int j=0;j<10;j++)browse[j]=b.readInt();check(b.readUnsignedByte()==0,"catalogue search starts empty");}if(kind==ServerPacket.PLAYER_APPEARANCE_PREVIEW){b.readUnsignedByte();look=new int[16];for(int i=0;i<16;i++){int shift=0,value;do{value=b.readUnsignedByte();look[i]|=(value&127)<<shift;shift+=7;}while((value&128)!=0);}check(b.readerIndex()<=end,"complete equipped preview");}b.readerIndex(end);f.output.add(kind);
  }}finally{ReferenceCountUtil.release(message);}f.channel.checkException();return look;
 }
 private static void select(Native950ProductionUiAcceptance.Fixture f,int map,int struct){RS3ClientScriptMap e=RS3ClientScriptMap.getMap(map);int row=-1;for(int i=0;i<e.getSize();i++)if(e.getIntValue(i)==struct){row=i;break;}check(row>=0,"catalog entry "+struct);int cat=GeneralRequirementMap.getMap(struct).getIntValue(2532),grid=RS3ClientScriptMap.getMap(5961).getIntValue(cat)&65535;click(f,1311,grid,row*3);}
 private static void click(Native950ProductionUiAcceptance.Fixture f,int face,int c,int slot){f.nativeButton(face,c,slot,-1);f.drain();clicks++;}
 private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
}
