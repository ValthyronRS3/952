package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.*;
import io.netty.channel.Channel;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Native1440/1096/1107 local clan controls. Clan identity/ranks are always resolved from the shared store. */
final class Native950ClansUi {
 private enum Input {CREATE,INVITE,GUEST,LEAVE,BAN,UNBAN,KICK,MOTTO,RANK}
 private final Player player;private final Channel channel;private final BooleanSupplier available;private final Native950Clans hub;private final Native950Social.Endpoint endpoint;private final Runnable verifier;
 private Input pending;private long inputAt,opened,clanId;private int modal;private String selected;private List<String> members=Collections.emptyList();private static Object verified;
 Native950ClansUi(Player p,Channel c,BooleanSupplier a,Native950Clans h,Native950Social.Endpoint e){this(p,c,a,h,e,Native950ClansUi::verify);}
 Native950ClansUi(Player p,Channel c,BooleanSupplier a,Native950Clans h,Native950Social.Endpoint e,Runnable v){player=p;channel=c;available=a;hub=h;endpoint=e;verifier=v;}
 boolean active(){return pending!=null||modal!=0;}
 private boolean ready(){return available.getAsBoolean()&&channel.isActive()&&player.getRealChannel()==channel&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked&&!player.isNative950ForceMovementActive()&&player.getNextWorldTile()==null;}
 private boolean mounted(){int p=player.getInterfaceManager().getInterfaceParentId(1440);return p==((1448<<16)|3)||p==((1477<<16)|513);}
 boolean handle(Native950Actions.InterfaceAction a){
  if(a.interfaceId()==1096||a.interfaceId()==1107)return settings(a);
  if(a.interfaceId()!=1440)return false;
  int c=a.componentId();if(c!=100&&c!=108&&c!=124&&c!=132&&c!=140&&c!=157&&c!=165&&c!=22&&c!=29&&c!=72&&c!=79)return false;
  if(a.option()!=1||a.slot()!=-1||a.itemId()!=-1||!ready()||!mounted())return true;
  verifier.run();Native950ClansStore.Clan own=hub.own(endpoint);
  switch(c){
   case 100:if(own!=null)hub.toggleOwn(endpoint);else if(hub.pendingInvite(endpoint))hub.accept(endpoint);else prompt(Input.CREATE,"Create a new local clan: enter a unique clan name (1-20 characters).");break;
   case 157:if(hub.guest(endpoint)!=null)hub.joinGuest(endpoint,"");else prompt(Input.GUEST,"Enter the name of a local clan to visit:");break;
   case 132:prompt(Input.INVITE,"Enter the online character to invite to your clan:");break;
   case 140:if(own!=null)prompt(Input.LEAVE,"Type LEAVE to leave "+own.title+". You will need an invitation to return.");break;
   case 22:prompt(Input.BAN,"Enter the character to ban from your clan:");break;
   case 29:prompt(Input.UNBAN,"Enter the character to remove from your clan ban list:");break;
   case 72:prompt(Input.KICK,"Enter the guest to temporarily ban from your clan channel:");break;
   case 79:prompt(Input.BAN,"Enter the character to ban from your clan:");break;
   case 124:if(own==null)endpoint.error("Create or join a local clan first.");else openSettings(own);break;
   case 108:details(own);break;
   case 165:details(hub.guest(endpoint));break;
  }return true;
 }
 private boolean settings(Native950Actions.InterfaceAction a){
  if(a.interfaceId()!=modal||!ready()||player.getInterfaceManager().getInterfaceParentId(modal)!=((1477<<16)|736)||a.itemId()!=-1)return true;
  if(a.option()!=1)return true;int c=a.componentId();if((modal==1096&&c==608)||(modal==1107&&(c==71||c==61))){close();return true;}
  if(modal==1107)return false;Native950ClansStore.Clan own=hub.own(endpoint);if(own==null||own.id!=clanId){close();return true;}
  if(c==26){if(a.slot()<0||a.slot()>=members.size())return true;selected=members.get(a.slot());if(!own.members.containsKey(selected)){selected=null;publishSettings();return true;}publishMember(own);return true;}
  if(a.slot()!=-1&&a.slot()!=0)return true;
  if(c==7||c==10||c==13)return true; // The authored tab scripts already switch1096 locally.
  if(c==80||c==83){hub.configure(endpoint,c==80?!own.guestEnter:own.guestEnter,c==83?!own.guestTalk:own.guestTalk,own.motto);publishSettings();return true;}
  if(c==121){prompt(Input.MOTTO,"Enter a plain-text clan motto (up to 80 characters; empty clears it):");return true;}
  if(c==61){if(selected!=null){channel.write(Native950Packets.closeSub(1477,897));endpoint.error("Ranks: 0 Recruit, 1 Corporal, 2 Sergeant, 3 Lieutenant, 4 Captain, 5 General; 100 Admin, 101 Organiser, 102 Coordinator, 103 Overseer, 125 Deputy.");prompt(Input.RANK,"Enter the new rank number for "+Native950FriendsChat.display(selected)+":");}return true;}
  if(c==55){endpoint.error("Local clan changes save as soon as you apply them.");return true;}
  if(c==58&&selected!=null){prompt(Input.BAN,"Enter "+selected+" to confirm banning this clan member:");return true;}
  return false;
 }
 private void openSettings(Native950ClansStore.Clan c){if(!openModal(1096))return;clanId=c.id;selected=null;hub.publish(endpoint);channel.write(Native950Packets.runClientScript(6434,0));publishSettings();}
 private boolean openModal(int face){
  if(modal==0&&player.getInterfaceManager().containsInterfaceAtParent(1477,736)){endpoint.error("Close the current central window first.");return false;}
  close();modal=face;opened=System.nanoTime();channel.write(Native950Packets.openSub(1477,736,face,false));player.getInterfaceManager().registerNativeOpen(face,1477,736);channel.write(Native950Packets.hideInterface(1477,733,false));return true;
 }
 private void publishSettings(){
  Native950ClansStore.Clan c=hub.own(endpoint);if(c==null||modal!=1096)return;members=new ArrayList<>(c.members.keySet());hub.publish(endpoint);channel.write(Native950Packets.interfaceEvents(1096,26,0,499,2));channel.write(Native950Packets.runClientScript(4289));
  if(selected!=null&&c.members.containsKey(selected))publishMember(c);
 }
 private void publishMember(Native950ClansStore.Clan c){channel.write(Native950Packets.varc(1500,c.rank(selected)));channel.write(Native950Packets.varc(1501,0));for(int id=1564;id<=1568;id++)channel.write(Native950Packets.varc(id,0));channel.write(Native950Packets.varcString(2521,hub.memberName(selected)));channel.write(Native950Packets.hideInterface(1096,65,true));channel.write(Native950Packets.runClientScript(4311));}
 private void details(Native950ClansStore.Clan c){
  if(c==null){endpoint.error("Join a local clan channel to view its details.");return;}if(!openModal(1107))return;clanId=c.id;
  // Info1107 selects the inspected/guest settings slot, independently of chat roster membership.
  List<Native950ClanPackets.Member> rows=new ArrayList<>();for(Map.Entry<String,Integer> r:c.members.entrySet())rows.add(new Native950ClanPackets.Member(hub.memberName(r.getKey()),r.getValue(),0));
  channel.write(Native950ClanPackets.settings(-1,c.revision,c.title,c.guestEnter,c.guestTalk,rows,c.bans,c.motto));channel.write(Native950Packets.runClientScript(4415));
  channel.write(Native950Packets.interfaceText(1107,0,c.title));channel.write(Native950Packets.interfaceText(1107,21,"Local clan"));channel.write(Native950Packets.interfaceText(1107,32,c.motto));channel.write(Native950Packets.interfaceText(1107,33,""));channel.write(Native950Packets.interfaceText(1107,46,Native950FriendsChat.display(c.owner)));channel.write(Native950Packets.interfaceText(1107,47,"World 1"));channel.write(Native950Packets.interfaceText(1107,48,Integer.toString(c.members.size())));channel.write(Native950Packets.interfaceText(1107,49,"None"));channel.write(Native950Packets.hideInterface(1107,34,true));channel.write(Native950Packets.hideInterface(1107,50,true));channel.write(Native950Packets.hideInterface(1107,55,true));
 }
 private boolean prompt(Input input,String title){
  if(!ready()||pending!=null||player.getInterfaceManager().getInterfaceParentId(1418)!=-1||player.getInterfaceManager().getInterfaceParentId(1469)!=-1||player.getNative950Dialogues()!=null&&player.getNative950Dialogues().isOpen())return false;
  pending=input;inputAt=System.nanoTime();Native950ClansStore.Clan own=hub.own(endpoint);if(input!=Input.CREATE&&input!=Input.GUEST)clanId=own==null?0:own.id;
  channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));player.getInterfaceManager().registerNativeOpen(1418,1477,750);player.getInterfaceManager().registerNativeOpen(1469,1418,2);channel.write(Native950Packets.hideInterface(1477,748,false));channel.write(Native950Packets.runClientScript(110,title));return true;
 }
 boolean handle(Native950Actions.StringDialogueAction a){
  if(pending==null)return false;Input action=pending;Native950ClansStore.Clan own=hub.own(endpoint);boolean valid=!a.isNameDialogue()&&ready()&&System.nanoTime()-inputAt<120000000000L&&inputOwned()&&(modal!=0||mounted())&&(action==Input.CREATE||action==Input.GUEST||own!=null&&own.id==clanId);closeInput();if(!valid)return true;
  String text=a.text()==null?"":a.text().trim();switch(action){case CREATE:hub.create(endpoint,text);break;case GUEST:hub.joinGuest(endpoint,text);break;case INVITE:hub.invite(endpoint,text);break;case LEAVE:if(text.equalsIgnoreCase("LEAVE")){hub.leave(endpoint);close();}break;case BAN:hub.ban(endpoint,text,true);break;case UNBAN:hub.ban(endpoint,text,false);break;case KICK:hub.kickGuest(endpoint,text);break;case MOTTO:hub.configure(endpoint,own.guestEnter,own.guestTalk,text);break;case RANK:try{hub.rank(endpoint,selected,Integer.parseInt(text));}catch(NumberFormatException bad){endpoint.error("Enter one of the listed clan rank numbers.");}break;}if(modal==1096)publishSettings();return true;
 }
 private boolean inputOwned(){return player.getInterfaceManager().getInterfaceParentId(1418)==((1477<<16)|750)&&player.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2);}
 private void closeInput(){if(pending==null)return;pending=null;if(!inputOwned())return;channel.write(Native950Packets.runClientScript(1548,9));channel.write(Native950Packets.closeSub(1418,2));channel.write(Native950Packets.closeSub(1477,750));player.getInterfaceManager().unregisterNativeOpen(1469);player.getInterfaceManager().unregisterNativeOpen(1418);channel.write(Native950Packets.hideInterface(1477,748,true));channel.write(Native950Packets.runClientScript(1364));}
 boolean closeModal(){if(!active())return false;if(System.nanoTime()-(pending==null?opened:inputAt)>=1500000000L)close();return true;}
 void close(){closeInput();if(modal==0)return;int prior=modal;modal=0;selected=null;members=Collections.emptyList();if(player.getInterfaceManager().getInterfaceParentId(prior)==((1477<<16)|736)){channel.write(Native950Packets.closeSub(1477,736));player.getInterfaceManager().unregisterNativeOpen(prior);channel.write(Native950Packets.hideInterface(1477,733,true));}if(prior==1107)hub.publish(endpoint);}
 static synchronized void verify(){if(Cache.STORE!=null&&verified==Cache.STORE)return;Native950SocialUi.verify();Properties pins=new Properties();try(InputStream in=Native950ClansUi.class.getResourceAsStream("/native950/clan-ui-950.properties")){if(in==null)throw new IllegalStateException("Missing clan cache evidence");pins.load(in);if(pins.size()<800)throw new IllegalStateException("Incomplete clan cache evidence");for(String key:pins.stringPropertyNames()){String[] p=key.split("\\.");byte[] b=Cache.STORE.getIndexes()[Integer.parseInt(p[0])].getFile(Integer.parseInt(p[1]),Integer.parseInt(p[2]));if(b==null)throw new IllegalStateException("Missing clan cache file "+key);StringBuilder hash=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))hash.append(String.format("%02x",v&255));NativeCacheVerification.requireBinding("Clan UI",key,pins.getProperty(key),hash.toString());}verified=Cache.STORE;}catch(IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
