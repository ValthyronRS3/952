package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Current native Homestead list1511 and housing-wizard membership controls.
 * List rows and text prompts belong to one session, expire, and never supply a trusted estate identity.
 * Durable membership, founder rights, privacy and plot custody are checked by Native950Homesteads.
 */
public final class Native950HousingCommunityUi {
    public static final int WIZARD=22673,LIST=1511;
    private static final String KEY="native950.housing.community";
    private enum Input {INVITE,NAME,SEARCH,VISIT}
    private static final class View {
        boolean list;List<String> names=Collections.emptyList();String filter="";
        Input pending;long inputAt;String expectedEstate;
        Object scene;int plot=-2;Player owner;
    }
    private Native950HousingCommunityUi(){}
    private static View view(Player p,boolean create){Object old=p.getTemporaryAttributtes().get(KEY);if(old instanceof View)return (View)old;if(!create)return null;View v=new View();p.getTemporaryAttributtes().put(KEY,v);return v;}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static void send(Player p,Native950Packets.Packet packet){if(p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(packet);}
    private static void script(Player p,int id,Object...args){send(p,Native950Packets.runClientScript(id,args));}
    private static void flush(Player p){if(p.getRealChannel()!=null)p.getRealChannel().flush();}
    private static Native950ProductionMenu.Choice choice(String label,Runnable action){return new Native950ProductionMenu.Choice(label,action);}
    private static void menu(Player p,String title,List<Native950ProductionMenu.Choice> choices){Native950ProductionMenu m=p.getInterfaceManager().getNative950ProductionMenu();if(m!=null)m.openChoices(title,choices);flush(p);}
    public static boolean handlesNpc(NPC n,int option){return n!=null&&n.isNative950()&&n.getId()==WIZARD&&option>=1&&option<=5&&("Talk-to".equalsIgnoreCase(n.getNative950MenuOption(option))||"Talk to".equalsIgnoreCase(n.getNative950MenuOption(option)));}
    public static void interact(Player p,NPC n,int option){if(handlesNpc(n,option)&&Native950NpcReach.canInteract(p,n))openWizard(p);}
    public static void openWizard(final Player p){
        if(!ready(p))return;Native950HousingUi.verifyCacheBindings();close(p);
        List<Native950ProductionMenu.Choice> options=new ArrayList<Native950ProductionMenu.Choice>();
        if(!Native950Homesteads.member(p)){
            options.add(choice("Form a homestead",()->{if(Native950Homesteads.create(p))openWizard(p);}));
            options.add(choice("Accept an invitation",()->{if(Native950Homesteads.accept(p))openWizard(p);}));
        }else{
            if(Native950Homesteads.activeMember(p))options.add(choice("Enter homestead centre",()->Native950Homesteads.enter(p,true)));
            if(Native950Homesteads.organiser(p)){
                options.add(choice("Invite a nearby house owner",()->prompt(p,Input.INVITE,"Enter the nearby house owner's character name:")));
                if(!Native950Homesteads.activeMember(p))options.add(choice("Choose the permanent homestead name",()->prompt(p,Input.NAME,"Enter a permanent homestead name (1-20 letters, numbers or spaces):")));
                else options.add(choice("Visitors: "+(Native950Homesteads.publicAccess(p)?"public":"members only"),()->{Native950Homesteads.setPublic(p,!Native950Homesteads.publicAccess(p));openWizard(p);}));
            }
            options.add(choice("Members and plot assignments",()->members(p)));
            options.add(choice("Move to a free plot",()->plots(p)));
            options.add(choice("Leave the homestead",()->confirmLeave(p)));
        }
        options.add(choice("Visit a public homestead",()->openLists(p)));
        menu(p,"Housing wizard",options);
    }
    private static void members(final Player p){List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();for(Map.Entry<String,Integer> m:Native950Homesteads.members(p).entrySet())choices.add(choice("Plot "+m.getValue()+": "+Native950FriendsChat.display(m.getKey()),()->openWizard(p)));if(choices.isEmpty()){p.sendMessage("You do not belong to a homestead.");return;}menu(p,Native950Homesteads.name(p),choices);}
    private static void plots(final Player p){Map<String,Integer> members=Native950Homesteads.members(p);List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();for(int i=1;i<=5;i++)if(!members.containsValue(i)){final int plot=i;choices.add(choice("Move to plot "+plot,()->{Native950Homesteads.swapPlot(p,plot);openWizard(p);}));}if(choices.isEmpty())p.sendMessage("All five plots are occupied. A plot becomes available when a member leaves.");else menu(p,"Choose a free plot (applies after everyone leaves)",choices);}
    private static void confirmLeave(final Player p){final String name=Native950Homesteads.name(p);List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();choices.add(choice("Leave "+name+"; keep my house and furniture",()->{if(Objects.equals(name,Native950Homesteads.name(p)))Native950Homesteads.leaveMembership(p);}));choices.add(choice("Stay in the homestead",()->openWizard(p)));menu(p,"Leave this homestead? Rejoining requires an invitation.",choices);}
    /** House portal "Visit a friend's house": the shared native name prompt, resolved to a live host on this world. */
    public static void promptVisit(Player p){prompt(p,Input.VISIT,"Enter the name of the player whose house you want to visit:");}
    public static boolean openLists(Player p){if(!ready(p))return false;Native950HousingUi.verifyCacheBindings();View v=view(p,true);closeInput(p,v);
        if(!v.list&&p.getInterfaceManager().containsInterfaceAtParent(1477,736)){p.sendMessage("Close the current central window first.");return false;}
        v.list=true;v.filter="";publish(p,v);
        send(p,Native950Packets.openSub(1477,736,LIST,false));p.getInterfaceManager().registerNativeOpen(LIST,1477,736);send(p,Native950Packets.hideInterface(1477,733,false));
        send(p,Native950Packets.interfaceEvents(LIST,6,0,19,2));send(p,Native950Packets.interfaceEvents(LIST,5,-1,-1,2));send(p,Native950Packets.interfaceEvents(LIST,9,-1,-1,2));script(p,20836);script(p,1364);flush(p);return true;
    }
    private static boolean mounted(Player p){return p.getInterfaceManager().getInterfaceParentId(LIST)==(1477<<16|736);}
    private static void publish(Player p,View v){List<String> result=new ArrayList<String>();for(String name:Native950Homesteads.publicNames())if(name.toLowerCase(Locale.ROOT).contains(v.filter.toLowerCase(Locale.ROOT)))result.add(name);Collections.sort(result,String.CASE_INSENSITIVE_ORDER);if(result.size()>20)result=new ArrayList<String>(result.subList(0,20));v.names=Collections.unmodifiableList(result);for(int i=0;i<20;i++)send(p,Native950Packets.varcString(8452+i,i<result.size()?result.get(i):""));}
    public static boolean process(Player p,int face,int child,int slot,int item,int option){if(face!=LIST)return false;View v=view(p,false);if(v==null||!v.list||!ready(p)||!mounted(p)||option!=1||item!=-1)return true;
        if(child==9){close(p);return true;}if(child==5&&(slot==-1||slot==0)){prompt(p,Input.SEARCH,"Search public homestead names (blank shows all):");return true;}
        if(child==6&&slot>=0&&slot<v.names.size()){String name=v.names.get(slot);close(p);Native950Homesteads.visit(p,name);flush(p);}return true;
    }
    private static boolean inputOwned(Player p){return p.getInterfaceManager().getInterfaceParentId(1418)==(1477<<16|750)&&p.getInterfaceManager().getInterfaceParentId(1469)==(1418<<16|2);}
    private static void prompt(Player p,Input input,String message){View v=view(p,true);if(!ready(p)||v.pending!=null||p.getInterfaceManager().getInterfaceParentId(1418)!=-1||p.getInterfaceManager().getInterfaceParentId(1469)!=-1)return;Native950HousingUi.verifyCacheBindings();v.pending=input;v.inputAt=System.nanoTime();v.expectedEstate=Native950Homesteads.name(p);
        send(p,Native950Packets.openSub(1477,750,1418,true));send(p,Native950Packets.openSub(1418,2,1469,true));p.getInterfaceManager().registerNativeOpen(1418,1477,750);p.getInterfaceManager().registerNativeOpen(1469,1418,2);send(p,Native950Packets.hideInterface(1477,748,false));script(p,110,message);flush(p);
    }
    public static boolean text(Player p,Native950Actions.StringDialogueAction action){View v=view(p,false);if(v==null||v.pending==null)return false;Input pending=v.pending;String estate=v.expectedEstate;boolean valid=!action.isNameDialogue()&&ready(p)&&inputOwned(p)&&System.nanoTime()-v.inputAt<120000000000L;closeInput(p,v);if(!valid){flush(p);return true;}String text=action.text()==null?"":action.text().trim();
        if(pending==Input.SEARCH){if(v.list&&mounted(p)&&text.length()<=20){v.filter=text;publish(p,v);script(p,20836);}}
        else if(pending==Input.VISIT){if(!text.isEmpty()&&text.length()<=20)Native950Housing.visit(p,text);}
        else if(Objects.equals(estate,Native950Homesteads.name(p))&&Native950Homesteads.organiser(p)){
            if(pending==Input.INVITE){Player target=null;String name=Native950SocialState.canonical(text);for(Player other:World.getPlayers())if(other!=null&&name!=null&&name.equals(Native950SocialState.canonical(other.getUsername()))){target=other;break;}if(target==null)p.sendMessage("That character is not online.");else Native950Homesteads.invite(p,target);}
            else if(pending==Input.NAME){if(Native950HomesteadsStore.canonicalTitle(text)==null){p.sendMessage("Choose a name of 1 to 20 letters, numbers or single spaces.");flush(p);return true;}final String title=text;List<Native950ProductionMenu.Choice> choices=new ArrayList<Native950ProductionMenu.Choice>();choices.add(choice("Name the homestead "+safe(title),()->Native950Homesteads.finalise(p,title)));choices.add(choice("Choose a different name",()->prompt(p,Input.NAME,"Enter a permanent homestead name:")));menu(p,"This name is permanent. Confirm the homestead name.",choices);}
        }
        flush(p);return true;
    }
    private static String safe(String text){return text.replace('<','(').replace('>',')');}
    private static void closeInput(Player p,View v){if(v.pending==null)return;v.pending=null;v.expectedEstate=null;if(!inputOwned(p))return;script(p,1548,9);send(p,Native950Packets.closeSub(1418,2));send(p,Native950Packets.closeSub(1477,750));p.getInterfaceManager().unregisterNativeOpen(1469);p.getInterfaceManager().unregisterNativeOpen(1418);send(p,Native950Packets.hideInterface(1477,748,true));script(p,1364);}
    public static void close(Player p){View v=view(p,false);if(v==null)return;closeInput(p,v);v.list=false;v.names=Collections.emptyList();if(mounted(p)){send(p,Native950Packets.closeSub(1477,736));p.getInterfaceManager().unregisterNativeOpen(LIST);send(p,Native950Packets.hideInterface(1477,733,true));script(p,1364);}flush(p);}
    public static boolean closeModal(Player p){View v=view(p,false);if(v==null||!v.list&&v.pending==null)return false;close(p);return true;}
    public static void walking(Player p){close(p);}
    /** O(1) per tick. Only a plot/owner transition resends controls; no map rebuild or steady UI traffic. */
    public static void tick(Player p){if(p==null)return;View v=view(p,false);if(!Native950Homesteads.inside(p)){if(v!=null){v.scene=null;v.plot=-2;v.owner=null;}return;}v=view(p,true);Object scene=Native950Instances.of(p);int plot=Native950Homesteads.plot(p);Player owner=Native950Homesteads.owner(p);if(v.scene==scene&&v.plot==plot&&v.owner==owner)return;if(!ready(p))return;v.scene=scene;v.plot=plot;v.owner=owner;Native950HousingUi.enter(p,owner,Native950Housing.building(p));}
}
