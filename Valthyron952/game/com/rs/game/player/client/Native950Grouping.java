package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950GroupingPackets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;
import java.util.function.BiPredicate;

/** Local, session-bound parties. Native catalogue and roster; no matchmaking or encounter start. */
public final class Native950Grouping {
 private static final Properties DATA=load();private static final int[] ACTIVITIES=ids(DATA.getProperty("activities"));
 private static final Map<Player,Session> ONLINE=new IdentityHashMap<>();private static Object verified;private static long nextId=1;
 private static final int FRAME=1418,INPUT=1469,FRAME_PARENT=(1477<<16)|750,INPUT_PARENT=(1418<<16)|2;
 private static final class Session {
  final Player player;final Channel channel;final Runnable open;Party party;Invitation invite;int selected,privacy,lastLifePoints=-1,lastMaximumLifePoints=-1;boolean ready,pending;long pendingAt,lastChat,lastInvite;
  Session(Player p,Channel c,Runnable open){player=p;channel=c;this.open=open;}
 }
 private static final class Party {final long id=nextId++;int revision,activity,membershipVersion;final LinkedHashSet<Session> members=new LinkedHashSet<>();Session leader;}
 private static final class Invitation {final Party party;final Session sender;final long time=System.nanoTime();Invitation(Party p,Session s){party=p;sender=s;}}
 public static synchronized void bootstrap(Player p,Channel c,Runnable open){
  if(Cache.STORE==null&&!NativeCacheVerification.isEnforced())return;
  verify();close(p);Session s=new Session(p,c,open);ONLINE.put(p,s);c.write(Native950GroupingPackets.clear());
  if(p.getInterfaceManager().getInterfaceParentId(1528)==-1&&!p.getInterfaceManager().containsInterfaceAtParent(1477,524)){
   c.write(Native950Packets.openSub(1477,524,1528,true));p.getInterfaceManager().registerNativeOpen(1528,1477,524);c.write(Native950Packets.hideInterface(1477,522,true));
  }
  if(!Native950PersistentHudLayouts.hasSaved(p)){int wrapper=(1477<<16)|522;
  c.write(Native950Packets.runClientScript(11145,300,320,0,0,wrapper));c.write(Native950Packets.runClientScript(13268,12,80,2,2,wrapper));
  c.write(Native950Packets.runClientScript(8361,27));c.write(Native950Packets.hideInterface(1477,522,true));c.write(Native950Packets.runClientScript(8707,27));c.write(Native950Packets.runClientScript(8708,27,8));}refresh(s);
 }
 public static synchronized void close(Player p){Session s=ONLINE.remove(p);if(s==null)return;cancel(s);leave(s,false);for(Session other:ONLINE.values())if(other.invite!=null&&other.invite.sender==s){other.invite=null;refresh(other);}}
 public static synchronized void opened(Player p,int menu,int page){Session s=ONLINE.get(p);if(!live(s))return;if(menu==4&&page==4){publish(s);catalogue(s);refresh(s);}}
 public static synchronized void restored(Player p,int face){Session s=ONLINE.get(p);if(live(s)&&face==1528)refresh(s);}
 public static synchronized void closed(Player p,int menu,int page){Session s=ONLINE.get(p);if(s!=null&&menu==4&&page==4)cancel(s);}
 public static synchronized boolean closeModal(Player p){Session s=ONLINE.get(p);if(s==null||!s.pending)return false;if(System.nanoTime()-s.pendingAt>1500000000L)cancel(s);return true;}
 public static synchronized boolean cancelInput(Player p){Session s=ONLINE.get(p);if(s==null||!s.pending)return false;cancel(s);return true;}
 public static synchronized boolean handle(Player p,Native950Actions.StringDialogueAction action){
  Session s=ONLINE.get(p);if(s==null||!s.pending)return false;boolean owns=inputOwner(s),fresh=System.nanoTime()-s.pendingAt<120000000000L;cancel(s);
  if(!action.isNameDialogue()&&owns&&fresh&&live(s)&&mounted(s,1528)&&s.party!=null&&s.party.leader==s)invite(s,action.text());return true;
 }
 public static synchronized boolean handle(Player p,Native950Actions.InterfaceAction a){
  Session s=ONLINE.get(p);if(!live(s))return false;
  if(a.interfaceId()==1524&&mounted(s,1524)){
   if(a.itemId()!=-1)return true;
   if(a.componentId()==11&&a.slot()>=0&&a.slot()<ACTIVITIES.length&&(a.option()==1||a.option()==2)){s.selected=a.slot();setVar(s,4696,s.selected);s.channel.write(Native950Packets.runClientScript(10359));if(a.option()==2)details(s,true);return true;}
   if(a.slot()!=-1||a.option()!=1)return true;
   switch(a.componentId()){
    case 21:details(s,true);break;
    case 124:details(s,false);break;
    case 67:s.channel.write(Native950Packets.hideInterface(1524,28,true));s.channel.write(Native950Packets.hideInterface(1524,2,false));break;
    case 115:if(s.party==null)create(s);else if(s.party.leader==s){s.party.activity=ACTIVITIES[s.selected];for(Session m:s.party.members)m.ready=false;broadcast(s.party);}else message(s,"Only the group leader can choose the activity.");details(s,false);break;
    case 27:message(s,"Use the Group Members invitation settings to allow or block invitations.");break;
   }return true;
  }
  if(a.interfaceId()!=1528||!mounted(s,1528))return false;
  if(a.itemId()!=-1)return true;
  if(a.componentId()==1&&a.slot()>=0){ // 10321 creates one hitbox per roster ordinal; drawing rows belong to child3.
   if(a.option()==6||a.option()==8)memberAction(s,a.slot(),a.option());return true;
  }
  if(a.slot()!=-1)return true;
  if(a.componentId()==74){if(a.option()==1){if(validInvite(s))accept(s);else if(s.invite!=null){s.invite=null;refresh(s);message(s,"That invitation has expired.");}else create(s);}else if(a.option()==2){s.invite=null;refresh(s);}return true;}
  if(a.componentId()==53&&a.option()>=2&&a.option()<=5){s.privacy=a.option()-2;setBit(s,24596,s.privacy);message(s,s.privacy==3?"Group invitations are off.":s.privacy==0?"Local group invitations are on.":"Group invitations are limited to your friends.");return true;}
  if(a.option()!=1)return true;
  switch(a.componentId()){
   case 31:if(s.party!=null){s.ready=!s.ready;broadcast(s.party);}break;
   case 39:case 46:begin(s);break;
   case 67:leave(s,true);break;
   case 89:if(s.open!=null)s.open.run();break;
   case 60:message(s,"Your local group is ready to travel together. Starting an instanced encounter from Grouping is not available yet.");break;
   case 83:message(s,"Local groups use invitations. Automatic matchmaking is not available.");break;
   case 95:message(s,"Lootshare is not enabled; drops retain their normal ownership.");break;
   case 4:s.channel.write(Native950Packets.hideInterface(1477,522,true));break;
  }return true;
 }
 private static void create(Session s){
  if(s.party!=null){message(s,"You are already in a group.");return;}Party g=new Party();g.leader=s;g.activity=ACTIVITIES[s.selected];g.members.add(s);s.party=g;s.ready=false;s.invite=null;broadcast(g);message(s,"Your local group is created. Use Invite player in Group Members to add another online player.");
 }
 private static void invite(Session s,String raw){
  if(s.party==null||s.party.leader!=s)return;String name=canonical(raw);if(name==null){message(s,"Enter an online player's name.");return;}
  if(System.nanoTime()-s.lastInvite<2000000000L){message(s,"Please wait a moment before inviting again.");return;}s.lastInvite=System.nanoTime();
  Session target=null;for(Session other:ONLINE.values())if(live(other)&&canonical(other.player.getUsername()).equals(name)){target=other;break;}
  if(target==null){message(s,"That player is not online in this local world.");return;}
  if(target==s||target.party!=null||target.privacy==3||!Native950Social.allowsLocalInvite(target.player,s.player)||!Native950Social.allowsLocalInvite(s.player,target.player)){message(s,"That player cannot receive a group invitation right now.");return;}
  if(target.privacy>0&&!Native950SocialState.decode(Native950FeatureState.stored(target.player).get(Native950SocialState.TAG)).friends.contains(canonical(s.player.getUsername()))){message(s,"That player only accepts invitations from friends.");return;}
  if(s.party.members.size()>=Native950GroupingPackets.CAPACITY){message(s,"This local group is full.");return;}
  target.invite=new Invitation(s.party,s);refresh(target);showHud(target);
  message(target,s.player.getDisplayName()+" invited you to a local group. Click Accept invitation in Group Members, or right-click it to decline.");message(s,"Invitation sent to "+target.player.getDisplayName()+".");
 }
 private static boolean validInvite(Session s){return s.invite!=null&&System.nanoTime()-s.invite.time<120000000000L&&live(s.invite.sender)&&s.invite.party.leader==s.invite.sender&&s.invite.sender.party==s.invite.party;}
 private static void accept(Session s){if(!validInvite(s)||s.party!=null)return;Party g=s.invite.party;s.invite=null;if(g.members.size()>=Native950GroupingPackets.CAPACITY){refresh(s);message(s,"That group is now full.");return;}g.members.add(s);g.membershipVersion++;s.party=g;s.ready=false;broadcast(g);for(Session m:g.members)message(m,s.player.getDisplayName()+" joined the group.");}
 private static void leave(Session s,boolean notify){
  Party g=s.party;if(g==null)return;g.members.remove(s);g.membershipVersion++;s.party=null;s.ready=false;if(s.channel.isActive()){s.channel.write(Native950GroupingPackets.clear());refresh(s);}if(g.leader==s)g.leader=g.members.isEmpty()?null:g.members.iterator().next();
  if(!g.members.isEmpty()){broadcast(g);if(notify)for(Session m:g.members)message(m,s.player.getDisplayName()+" left the group.");}if(notify)message(s,"You left the group.");
 }
 private static void broadcast(Party g){g.revision++;for(Session member:new ArrayList<>(g.members))if(live(member)){publish(member);refresh(member);}}
 private static void publish(Session s){
  if(s.party==null){s.channel.write(Native950GroupingPackets.clear());return;}Party g=s.party;List<Native950GroupingPackets.Member> members=new ArrayList<>();
  for(Session m:g.members){double[] raw=m.player.getSkills().getXp();int[] xp=new int[Math.min(29,raw.length)];for(int i=0;i<xp.length;i++)xp[i]=(int)Math.max(0,Math.min(Integer.MAX_VALUE,raw[i]));members.add(new Native950GroupingPackets.Member(nativeName(m.player),m==g.leader?4:0,m.ready?1:0,xp));}
  s.channel.write(Native950GroupingPackets.full(g.id,g.revision,g.leader.player.getDisplayName()+"'s group",g.activity,members));
  // A full roster replaces each member's live-variable map; publish actual HP again afterward.
  int ordinal=0;for(Session member:g.members)s.channel.write(Native950GroupingPackets.health(ordinal++,lifePoints(member),maximumLifePoints(member)));
 }
 /** Change-only native group HP updates, called by the ordinary authoritative player tick. */
 public static synchronized void tick(Player p){
  Session s=ONLINE.get(p);if(!live(s)||s.party==null)return;int current=lifePoints(s),maximum=maximumLifePoints(s);
  if(current==s.lastLifePoints&&maximum==s.lastMaximumLifePoints)return;s.lastLifePoints=current;s.lastMaximumLifePoints=maximum;
  int ordinal=new ArrayList<>(s.party.members).indexOf(s);if(ordinal<0)return;
  for(Session viewer:s.party.members)if(live(viewer)){viewer.channel.write(Native950GroupingPackets.health(ordinal,current,maximum));if(mounted(viewer,1528))viewer.channel.write(Native950Packets.runClientScript(10319,(1528<<16)|6));}
 }
 private static int lifePoints(Session s){return (int)Math.max(0L,Math.min(Integer.MAX_VALUE,(long)s.player.getHitpoints()*10));}
 private static int maximumLifePoints(Session s){return (int)Math.max(1L,Math.min(Integer.MAX_VALUE,(long)s.player.getMaxHitpoints()*10));}
 private static void refresh(Session s){
  if(!live(s)||!mounted(s,1528))return;s.channel.write(Native950Packets.runClientScript(10319,(1528<<16)|6));
  for(int button:new int[]{4,19,22,24,31,39,46,60,67,74,83,89,95})s.channel.write(Native950Packets.interfaceEvents(1528,button,-1,-1,2));
  s.channel.write(Native950Packets.interfaceEvents(1528,53,-1,-1,62));
  // Opcodes126/66 carry Set rank/Kick-ban. The native row menu still owns social actions.
  s.channel.write(Native950Packets.interfaceEvents(1528,1,0,Native950GroupingPackets.CAPACITY-1,s.party!=null&&s.party.leader==s?320:0));
  s.channel.write(Native950Packets.runClientScript(10370,1,(1528<<16)|74,validInvite(s)?"Accept invitation":"Create Group"));
  s.channel.write(Native950Packets.runClientScript(10370,2,(1528<<16)|74,validInvite(s)?"Decline invitation":""));s.channel.write(Native950Packets.interfaceEvents(1528,74,-1,-1,6));
  if(s.party!=null)showHud(s);
 }
 private static void memberAction(Session actor,int slot,int operation){
  Party g=actor.party;if(g==null||g.leader!=actor){message(actor,"Only the group leader can manage members.");return;}
  if(slot>=g.members.size())return;Session target=new ArrayList<>(g.members).get(slot);if(target==actor||!live(target))return;
  if(actor.pending||actor.player.getNative950Dialogues()==null||actor.player.getNative950Dialogues().isOpen()||actor.player.getDialogueManager().hasDialogue()){message(actor,"Please finish the current dialogue first.");return;}
  // Confirmation names the resolved target and retains its session identity, never a later row index.
  actor.player.getDialogueManager().startDialogue(new MemberChange(actor,target,g,operation));
 }
 private static final class MemberChange extends Dialogue {
  final Session actor,target;final Party group;final int operation,membershipVersion;final long started=System.nanoTime();
  MemberChange(Session actor,Session target,Party group,int operation){this.actor=actor;this.target=target;this.group=group;this.operation=operation;this.membershipVersion=group.membershipVersion;}
  public void start(){String name=target.player.getDisplayName();sendOptionsDialogue(operation==6?"Make "+name+" group leader?":"Remove "+name+" from the group?",operation==6?"Transfer leadership":"Remove player (can be invited again)","Cancel");}
  public void run(int face,int child){synchronized(Native950Grouping.class){
   if(face!=1188||(child!=OPTION_1&&child!=OPTION_2)||player.getDialogueManager().getDialogue()!=this)return;
   end();if(child!=OPTION_1)return;
   if(System.nanoTime()-started>120000000000L||!live(actor)||!live(target)||actor.party!=group||target.party!=group||group.leader!=actor||group.membershipVersion!=membershipVersion||!group.members.contains(target)||!mounted(actor,1528)){message(actor,"The group has changed. Select the player again.");return;}
   if(operation==6){group.leader=target;group.membershipVersion++;for(Session member:group.members)member.ready=false;broadcast(group);for(Session member:group.members)message(member,target.player.getDisplayName()+" is now the group leader.");}
   else{leave(target,false);message(target,"You were removed from the local group.");for(Session member:group.members)message(member,target.player.getDisplayName()+" was removed from the group.");}
  }}
  public void finish(){}
 }
 private static void catalogue(Session s){
  if(!mounted(s,1524))return;setVar(s,4696,s.selected);s.channel.write(Native950Packets.runClientScript(10359));
  s.channel.write(Native950Packets.interfaceEvents(1524,11,0,ACTIVITIES.length-1,6));
  for(int c:new int[]{21,27,67,115,124})s.channel.write(Native950Packets.interfaceEvents(1524,c,-1,-1,2));
  s.channel.write(Native950Packets.interfaceText(1524,7,"Choose an activity to view its requirements and rewards. Create a local group and invite online players from Group Members."));
  s.channel.write(Native950Packets.interfaceText(1524,118,"Choose activity"));details(s,false);
 }
 private static void details(Session s,boolean show){s.channel.write(Native950Packets.hideInterface(1524,2,show));s.channel.write(Native950Packets.hideInterface(1524,28,true));s.channel.write(Native950Packets.hideInterface(1524,74,!show));if(show)s.channel.write(Native950Packets.runClientScript(10361,s.selected));}
 private static void begin(Session s){
  if(s.party==null||s.party.leader!=s){message(s,"Only a group leader can invite players.");return;}
  if(s.pending||s.player.getInterfaceManager().getInterfaceParentId(FRAME)!=-1||s.player.getInterfaceManager().getInterfaceParentId(INPUT)!=-1||s.player.getNative950Dialogues()!=null&&s.player.getNative950Dialogues().isOpen()){message(s,"Please finish the current input first.");return;}
  s.pending=true;s.pendingAt=System.nanoTime();s.channel.write(Native950Packets.openSub(1477,750,FRAME,true));s.channel.write(Native950Packets.openSub(FRAME,2,INPUT,true));s.player.getInterfaceManager().registerNativeOpen(FRAME,1477,750);s.player.getInterfaceManager().registerNativeOpen(INPUT,FRAME,2);s.channel.write(Native950Packets.hideInterface(1477,748,false));s.channel.write(Native950Packets.runClientScript(110,"Invite which online player to your group?"));
 }
 private static boolean inputOwner(Session s){return s.player.getInterfaceManager().getInterfaceParentId(FRAME)==FRAME_PARENT&&s.player.getInterfaceManager().getInterfaceParentId(INPUT)==INPUT_PARENT;}
 private static void cancel(Session s){if(!s.pending)return;s.pending=false;if(!inputOwner(s))return;s.channel.write(Native950Packets.runClientScript(1548,9));s.channel.write(Native950Packets.closeSub(FRAME,2));s.channel.write(Native950Packets.closeSub(1477,750));s.player.getInterfaceManager().unregisterNativeOpen(INPUT);s.player.getInterfaceManager().unregisterNativeOpen(FRAME);s.channel.write(Native950Packets.hideInterface(1477,748,true));s.channel.write(Native950Packets.runClientScript(1364));}
 public static synchronized void send(Player p,String text,boolean team,BiPredicate<Player,Player> allows){Session s=ONLINE.get(p);if(!live(s)||s.party==null){if(s!=null)message(s,"Join a local group before using Group Chat.");return;}if(text==null||text.trim().isEmpty()||text.length()>160)return;for(char ch:text.toCharArray())if(Character.isISOControl(ch))return;if(p.isPermMuted()||p.getMuted()>System.currentTimeMillis()){message(s,"You are currently muted.");return;}if(System.nanoTime()-s.lastChat<600000000L)return;s.lastChat=System.nanoTime();String safe=text.replace("<","(").replace(">",")");for(Session m:s.party.members)if(live(m)&&(m==s||allows!=null&&allows.test(m.player,p)))m.channel.write(Native950Packets.gameMessage(team?24:22,p.getDisplayName(),null,safe));}
 private static boolean live(Session s){return s!=null&&s.channel.isActive()&&s.player.getRealChannel()==s.channel&&s.player.isActive()&&!s.player.hasFinished();}
 // Native CS2 self lookup compares the appearance name exactly, including case.
 private static String nativeName(Player p){return p.hasDisplayName()?p.getDisplayName():p.getUsername();}
 private static void showHud(Session s){if(s.player.getInterfaceManager().getInterfaceParentId(1528)==((1477<<16)|524))s.channel.write(Native950Packets.hideInterface(1477,522,false));}
 private static boolean mounted(Session s,int face){int parent=s.player.getInterfaceManager().getInterfaceParentId(face);return face==1528&&(parent==((1477<<16)|524)||parent==((1448<<16)|5))||face==1524&&parent==((1448<<16)|3);}
 private static void setVar(Session s,int id,int n){s.player.getVarsManager().setVar(id,n);s.channel.write(Native950Packets.varp(id,n));}
 private static void setBit(Session s,int id,int n){s.player.getVarsManager().setVarBit(id,n);s.channel.write(Native950Packets.varbitSmall(id,n));}
 private static void message(Session s,String text){if(s.channel.isActive())s.channel.write(Native950Packets.gameMessage(0,text));}
 private static String canonical(String text){if(text==null)return null;String s=text.trim().toLowerCase(Locale.ROOT).replace('_',' ');return s.matches("[a-z0-9 ]{1,12}")?s:null;}
 private static int[] ids(String text){String[] a=text.split(",");int[] n=new int[a.length];for(int i=0;i<n.length;i++)n[i]=Integer.parseInt(a[i]);return n;}
 private static Properties load(){Properties p=new Properties();try(InputStream in=Native950Grouping.class.getResourceAsStream("/native950/grouping-950.properties")){if(in==null)throw new IllegalStateException("Missing group bindings");p.load(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8));return p;}catch(IOException e){throw new IllegalStateException(e);}}
 public static synchronized void verify(){if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Grouping requires paired950 cache");if(verified==Cache.STORE)return;Native950CacheReader cache=new Native950CacheReader.Flat();for(String key:DATA.stringPropertyNames())if(key.startsWith("pin.")){String[] id=key.substring(4).split("/");if(!DATA.getProperty(key).equals(cache.sha256(Integer.parseInt(id[0]),Integer.parseInt(id[1]),Integer.parseInt(id[2]))))throw new IllegalStateException("Changed Grouping binding "+key);}verified=Cache.STORE;}
}
