package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import java.util.*;
import java.util.function.IntConsumer;

/** Session-owned production callbacks, with the paired950 native Make-X presentation when mapped. */
public final class Native950ProductionMenu {
    public static final class Choice {
        public final String label;
        private final IntConsumer start;
        private final boolean quantity;
        private final Native950Production.Recipe recipe;
        private int nativeDisplay=-1;
        private java.util.function.IntSupplier nativeMaximum;
        private java.util.function.Supplier<String> nativeRefusal;
        private java.util.function.IntSupplier batchLimit=()->60;
        public Choice(String label,IntConsumer start){this.label=Objects.requireNonNull(label);this.start=Objects.requireNonNull(start);this.quantity=true;this.recipe=null;}
        public Choice(String label,Runnable start){this.label=Objects.requireNonNull(label);this.start=n->start.run();this.quantity=false;this.recipe=null;}
        public Choice(Native950Production.Recipe recipe,IntConsumer start){this(recipe.productName()+" (level "+recipe.level+")",recipe,start);}
        public Choice(String label,Native950Production.Recipe recipe,IntConsumer start){this.label=Objects.requireNonNull(label);this.recipe=Objects.requireNonNull(recipe);this.start=Objects.requireNonNull(start);this.quantity=true;}
        /** Explicit native proxy for an XP-only recipe; no fake output item enters inventory custody. */
        public Choice(String label,Native950Production.Recipe recipe,int display,java.util.function.IntSupplier limit,IntConsumer start){
            this(label,recipe,start);if(display<1||recipe.produced().length!=0)throw new IllegalArgumentException("XP-only display required");nativeDisplay=display;batchLimit=Objects.requireNonNull(limit);
        }
        /** A native product backed by a separate transactional skill action (for example Invention components). */
        public static Choice nativeProduct(String label,int display,java.util.function.IntSupplier maximum,
                java.util.function.Supplier<String> refusal,IntConsumer start){
            if(display<1||display>65534)throw new IllegalArgumentException("Native product display");
            Choice choice=new Choice(label,start);choice.nativeDisplay=display;
            choice.nativeMaximum=Objects.requireNonNull(maximum);choice.nativeRefusal=Objects.requireNonNull(refusal);return choice;
        }
        /** Exact authored context variant (for example a tanner's price family), retaining recipe custody. */
        public static Choice nativeRecipe(String label,Native950Production.Recipe recipe,int display,IntConsumer start){
            if(recipe==null||recipe.produced().length==0||display<1||display>65534
                    ||Native950ProductionUiCatalog.outputId(display)!=recipe.produced()[0].getId())
                throw new IllegalArgumentException("Native recipe display must produce the actual recipe output");
            int skill=Native950ProductionUiCatalog.skill(display);
            if(skill>=0&&!recipe.awardsSkill(skill))throw new IllegalArgumentException("Native recipe display skill");
            Choice choice=new Choice(label,recipe,start);choice.nativeDisplay=display;return choice;
        }
        /** Resumable native project, retaining its recipe identity for material and station filtering. */
        public static Choice nativeRecipe(String label,Native950Production.Recipe recipe,int display,java.util.function.IntSupplier maximum,
                java.util.function.Supplier<String> refusal,IntConsumer start){
            Choice choice=nativeRecipe(label,recipe,display,start);choice.nativeMaximum=Objects.requireNonNull(maximum);choice.nativeRefusal=Objects.requireNonNull(refusal);return choice;
        }
        public Native950Production.Recipe recipe(){return recipe;}
        public void start(int batches){start.accept(batches);}
        public boolean hasQuantity(){return quantity;}
    }
    private final Player player;
    private final Native950Dialogues dialogues;
    private final Native950ProductionInterface view;
    private List<Choice> choices=Collections.emptyList();
    private Choice selected;
    private int page;
    private String title;
    private Native950ProductionUiCatalog.Category category;
    private int root=-1,names=-1,display=-1,quantity,maximum;
    private boolean categoryPending;
    private List<Group> groups=Collections.emptyList();
    private static final class Group {
        final Native950ProductionUiCatalog.Category category;
        final int root,names,score,icon;
        final Set<Choice> covered;
        Group(Native950ProductionUiCatalog.Category category,int root,int names,int score,int icon,Set<Choice> covered){
            this.category=category;this.root=root;this.names=names;this.score=score;this.icon=icon;this.covered=covered;
        }
    }
    private Map<Integer,Choice> products=Collections.emptyMap();
    /** SKILLS15 fletching: an extra "Choose a tool" card that is not a production page (a log's Tinderbox / Add to bonfire; wiki Fire#Lighting: "select "Craft" option on the logs in the backpack and select "Tinderbox" in the dialogue box"). */
    public static final class Card {
        final int icon;final String label;final Runnable action;final boolean first;
        public Card(int icon,String label,Runnable action,boolean first){this.icon=icon;this.label=Objects.requireNonNull(label);this.action=Objects.requireNonNull(action);this.first=first;}
    }
    private List<Card> cards=Collections.emptyList(); // SKILLS15 fletching
    /** SKILLS15 fletching: chooser slots in retail order - cards flagged first, the production pages, then the remaining cards (File:Bonfire logs craft menu.png: Tinderbox, Knife, Add to bonfire). */
    private List<Object> slots(){List<Object> s=new ArrayList<>();for(Card c:cards)if(c.first)s.add(c);s.addAll(groups);for(Card c:cards)if(!c.first)s.add(c);return s;}
    private int[] slotIcons(){List<Object> s=slots();int[] icons=new int[s.size()];for(int i=0;i<icons.length;i++)icons[i]=s.get(i) instanceof Card?((Card)s.get(i)).icon:((Group)s.get(i)).icon;return icons;}
    /** SKILLS15 fletching: the open chooser's card item ids in slot order (empty while the chooser is closed). */
    public int[] toolIcons(){return view.isToolSelectionOpen()?slotIcons():new int[0];}
    public Native950ProductionMenu(Player player,Native950Dialogues dialogues){
        this.player=player;this.dialogues=dialogues;view=new Native950ProductionInterface(player);
        player.getInterfaceManager().setNative950ProductionMenu(this);
    }
    public boolean isOpen(){return !choices.isEmpty();}
    public boolean isNativeOpen(){return view.isOpen();}
    public boolean isToolSelectionOpen(){return view.isToolSelectionOpen();}
    public int currentCategoryId(){return category==null?-1:category.id;}
    public int selectedDisplayId(){return display;}
    public int selectedQuantity(){return quantity;}
    public int maximumQuantity(){return maximum;}
    public static void verifyCacheBindings(){Native950ProductionInterface.verify();}
    public void verifyBeforeOpen(){if(Cache.STORE!=null&&Cache.isFlatReadOnly())Native950ProductionInterface.verify();}
    public void open(String title,List<Native950Production.Recipe> recipes){
        List<Choice> list=new ArrayList<>();
        // Retail always applies the best improved recipe a player has unlocked, never offers the superseded one.
        for(Native950Production.Recipe recipe:Native950Herblore.preferred(player,recipes))list.add(new Choice(recipe,amount->player.getActionManager().setAction(new Native950ProductionAction(recipe,amount))));
        openChoices(title,list);
    }
    public void openChoices(String title,List<Choice> list){openChoices(title,list,Collections.<Card>emptyList());}
    /** SKILLS15 fletching: extra chooser cards; with any present the retail "Choose a tool" opens before the Make-X (wiki Bonfire: "Left-click on the log to open the "Choose a Tool" interface while standing near a fire and then select "Add to bonfire""). */
    public void openChoices(String title,List<Choice> list,List<Card> extra){
        if(list==null||list.isEmpty()){player.sendMessage("You do not have materials for that action.");return;}
        verifyBeforeOpen();close();this.choices=Collections.unmodifiableList(new ArrayList<>(list));this.title=title;page=0;selected=null;
        cards=extra==null||extra.isEmpty()?Collections.<Card>emptyList():Collections.unmodifiableList(new ArrayList<>(extra));
        Native950CraftingAnima.publish(player,choices);
        if(!openNative(choices)){
            if(!cards.isEmpty()){List<Choice> all=new ArrayList<>(choices);for(Card c:cards)all.add(new Choice(c.label,c.action));choices=Collections.unmodifiableList(all);cards=Collections.emptyList();} // SKILLS15 fletching: no cache -> the cards become plain rows
            render();
        }
    }
    /** Match output, skill and the cache's ingredient identities. Aliases such as shafts must keep their wood context. */
    private static int match(Choice choice,int display){
        Native950Production.Recipe recipe=choice.recipe;
        if(!choice.quantity)return -1;
        if(choice.nativeDisplay>=0)return display==choice.nativeDisplay?100:-1;
        if(recipe==null)return -1;
        if(recipe.skill==Skills.SMITHING)return -1;
        if(recipe.produced().length==0)return -1;
        int output=recipe.produced()[0].getId();
        if(Native950ProductionUiCatalog.outputId(display)!=output)return -1;
        int skill=Native950ProductionUiCatalog.skill(display);if(skill>=0&&!recipe.awardsSkill(skill))return -1;
        if(Native950HerbloreSkills11P2.displayMismatch(recipe,display))return -1; // SKILLS11P2 herblore: master cape batch displays map only to batch rows
        ItemDefinitions definition=ItemDefinitions.getItemDefinitions(display);int matched=0;
        for(int i=0;i<10;i++){
            int material=definition.getCSOpcode(2655+i,-1);if(material<1)continue;
            boolean found=recipe.usesInput(material);for(int tool:recipe.tools())found|=tool==material;
            if(!found)return -1;matched++;
        }
        if(display!=output&&matched==0)return -1;
        return matched*10+(display==output?1:0);
    }
    private Map<Integer,Choice> mapped(Native950ProductionUiCatalog.Category candidate,List<Choice> offered){
        Map<Integer,Choice> result=new LinkedHashMap<>();
        for(int item:candidate.displayIds){Choice best=null;int score=-1;for(Choice choice:offered){int value=match(choice,item);if(value>score){score=value;best=choice;}}
            if(best!=null)result.put(item,best);
        }
        return result;
    }
    private boolean eligible(Choice choice){if(choice.nativeMaximum!=null)return choice.quantity&&choice.nativeDisplay>0;return choice.recipe!=null&&choice.quantity&&(choice.recipe.skill!=Skills.SMITHING||choice.nativeDisplay>=0)&&(choice.recipe.produced().length>0||choice.nativeDisplay>=0);}
    private boolean openNative(List<Choice> offered){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        for(Choice choice:offered)if(!eligible(choice))return false;
        Native950ProductionUiCatalog.Category best=null;int bestScore=-1,bestRoot=-1,bestNames=-1;
        Set<Integer> visited=new HashSet<>();
        for(Choice choice:offered)for(Native950ProductionUiCatalog.Category candidate:Native950ProductionUiCatalog.forProduct(choice.nativeDisplay>=0?choice.nativeDisplay:choice.recipe.produced()[0].getId())){
            if(!visited.add(candidate.id))continue;
            Map<Integer,Choice> initial=mapped(candidate,offered);if(initial.isEmpty())continue;
            Set<Choice> covered=new HashSet<>(initial.values());int candidateRoot=-1,candidateNames=-1;
            if(covered.size()!=offered.size()&&candidate.rootId>=0&&candidate.namesId>=0){
                RS3ClientScriptMap menu=RS3ClientScriptMap.getMap(candidate.rootId);
                for(int i=0;i<menu.getSize();i++){Native950ProductionUiCatalog.Category other=Native950ProductionUiCatalog.byId(menu.getIntValue(i));if(other!=null)covered.addAll(mapped(other,offered).values());}
                candidateRoot=candidate.rootId;candidateNames=candidate.namesId;
            }
            if(covered.size()!=offered.size())continue;
            int score=initial.size()*100;
            for(Map.Entry<Integer,Choice> entry:initial.entrySet()){
                score+=match(entry.getValue(),entry.getKey());
                if(materialMaximum(entry.getValue())>0)score+=10000;
            }
            if(score>bestScore){bestScore=score;best=candidate;bestRoot=candidateRoot;bestNames=candidateNames;}
        }
        if(best==null)return openGrouped(offered);
        dialogues.close();category=best;root=bestRoot;names=bestNames;products=mapped(best,offered);
        display=products.keySet().iterator().next();selected=products.get(display);updateBound(true);
        if(!cards.isEmpty()){groups=Collections.singletonList(new Group(best,bestRoot,bestNames,bestScore,best.rootId==6939?946:best.rootId==8405?1733:display,new HashSet<>(products.values())));view.openTools(slotIcons());return true;} // SKILLS15 fletching: extra cards -> the retail chooser first
        view.open(root,names,category.id,display,maximum,quantity,title);publishQuantityEvents();
        return true;
    }
    /** Separate cache roots remain separate native pages, selected through the real tool chooser. */
    private boolean openGrouped(List<Choice> offered){
        Map<Integer,Group> candidates=new LinkedHashMap<>();
        for(Choice choice:offered)for(Native950ProductionUiCatalog.Category candidate:Native950ProductionUiCatalog.forProduct(
                choice.nativeDisplay>=0?choice.nativeDisplay:choice.recipe.produced()[0].getId())){
            Map<Integer,Choice> initial=mapped(candidate,offered);if(initial.isEmpty())continue;
            Set<Choice> covered=new HashSet<>(initial.values());
            int menuRoot=candidate.rootId,menuNames=candidate.namesId;
            if(menuRoot>=0&&menuNames>=0){
                RS3ClientScriptMap menu=RS3ClientScriptMap.getMap(menuRoot);
                for(int i=0;i<menu.getSize();i++){
                    Native950ProductionUiCatalog.Category other=Native950ProductionUiCatalog.byId(menu.getIntValue(i));
                    if(other!=null)covered.addAll(mapped(other,offered).values());
                }
            }else{menuRoot=-1;menuNames=-1;}
            int score=initial.size()*100;
            for(Map.Entry<Integer,Choice> entry:initial.entrySet()){
                score+=match(entry.getValue(),entry.getKey());
                if(materialMaximum(entry.getValue())>0)score+=10000;
            }
            int icon=initial.keySet().iterator().next();
            if(menuRoot==6939)icon=946;else if(menuRoot==8405)icon=1733;
            int key=menuRoot>=0?menuRoot:-candidate.id;
            Group old=candidates.get(key);
            if(old==null||score>old.score)candidates.put(key,new Group(candidate,menuRoot,menuNames,score,icon,covered));
        }
        List<Group> ordered=new ArrayList<>(candidates.values());ordered.sort((a,b)->Integer.compare(b.score,a.score));
        Set<Choice> covered=new HashSet<>();List<Group> selectedGroups=new ArrayList<>();
        for(Group group:ordered){if(covered.containsAll(group.covered))continue;selectedGroups.add(group);covered.addAll(group.covered);}
        if(covered.size()!=offered.size()||selectedGroups.size()>Native950ProductionInterface.TOOL_SLOTS)return false;
        groups=Collections.unmodifiableList(selectedGroups);dialogues.close();if(!cards.isEmpty()){view.openTools(slotIcons());return true;}activate(groups.get(0),true);return true; // SKILLS15 fletching: extra cards -> the retail chooser first
    }
    private void activate(Group group,boolean first){
        category=group.category;root=group.root;names=group.names;products=mapped(category,choices);
        display=products.keySet().iterator().next();selected=products.get(display);updateBound(true);categoryPending=false;
        if(first)view.open(root,names,category.id,display,maximum,quantity,title);else refresh();
        view.toolButton(slots().size()>1);publishQuantityEvents(); // SKILLS15 fletching: cards count as tools
    }
    private void chooseTool(int component){
        if(component<12||(component-12)%5!=0)return;int index=(component-12)/5;
        List<Object> slot=slots();if(index>=slot.size())return; // SKILLS15 fletching: cards share the chooser with the production pages
        if(slot.get(index) instanceof Card){Card card=(Card)slot.get(index);close();card.action.run();return;} // SKILLS15 fletching
        view.closeTools();activate((Group)slot.get(index),true);
    }
    private int materialMaximum(Choice choice){return choice.nativeMaximum!=null?Math.max(0,choice.nativeMaximum.getAsInt()):choice.recipe==null?0:materialMaximum(choice.recipe);}
    private String materialRefusal(Choice choice){return choice.nativeRefusal!=null?choice.nativeRefusal.get():materialRefusal(choice.recipe);}
    private int materialMaximum(Native950Production.Recipe recipe){
        return recipe.skill==Skills.CONSTRUCTION?Native950ConstructionMaterials.maximum(player,recipe):Native950FletchingProjects.maximum(player,recipe);
    }
    private String materialRefusal(Native950Production.Recipe recipe){
        return recipe.skill==Skills.CONSTRUCTION?Native950ConstructionMaterials.refusal(player,recipe):Native950FletchingProjects.refusal(player,recipe);
    }
    private void updateBound(boolean all){
        maximum=selected==null?0:Math.min(Math.max(1,Math.min(10000,selected.batchLimit.getAsInt())),materialMaximum(selected));
        quantity=maximum==0?0:all?maximum:Math.max(1,Math.min(quantity,maximum));
    }
    private void publishQuantityEvents(){player.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.interfaceEvents(1371,20,0,Math.max(59,maximum-1),2));}
    private void refresh(){Native950CraftingAnima.publish(player,choices);view.refresh(root,names,category.id,display,maximum,quantity,title);view.toolButton(slots().size()>1);publishQuantityEvents();}
    private boolean blocked(){return player.isLocked()||player.closeInterfaceLocked||player.isDead()||player.getNextWorldTile()!=null||player.hasWalkSteps();}
    public boolean handle(Native950Actions.InterfaceAction action){
        int interfaceId=action.interfaceId();
        if(interfaceId==1179){
            if(!view.isToolSelectionOpen())return false;
            if(blocked()){close();return true;}
            if(action.option()==1&&action.componentId()==100&&action.slot()==-1&&action.itemId()==-1)close();
            return true;
        }
        if(interfaceId==1477&&action.componentId()==897){
            if(!isNativeOpen())return false;
            if(blocked()){close();return true;}
            if(!categoryPending||action.option()!=1||action.itemId()!=-1)return true;
            categoryPending=false;view.closeDropdown();selectCategory(action.slot());return true;
        }
        if(interfaceId!=1370&&interfaceId!=1371)return false;
        // Consume stale Make-X packets even after cancellation; never hand them to a different owner.
        if(!isNativeOpen())return true;
        if(blocked()){close();return true;}
        if(action.option()!=1)return true;
        int component=action.componentId(),slot=action.slot(),item=action.itemId();
        if(interfaceId==1370){
            if(slot!=-1||item!=-1)return true;
            if(component==32){close();return true;}

            return true;
        }
        if(component==14&&slot==-1&&item==-1&&slots().size()>1){ // SKILLS15 fletching: cards count as tools
            categoryPending=false;view.openTools(slotIcons());return true;
        }
        if(component==20){
            if(item!=-1||slot<0||slot>=10000)return true;
            updateBound(false);if(slot>=maximum){refresh();return true;}
            quantity=slot+1;view.quantity(maximum,quantity);return true;
        }
        if(component==22){
            if(slot<1||(slot-1)%4!=0)return true;int ordinal=(slot-1)/4;
            if(ordinal>=category.displayIds.length)return true;int wanted=category.displayIds[ordinal];
            //The clickable overlay normally has no item; clients may include the alias/output identity.
            if(item!=-1&&item!=wanted&&item!=Native950ProductionUiCatalog.outputId(wanted))return true;
            Choice choice=products.get(wanted);
            if(choice==null){player.sendMessage("That product is not available from these materials or this work station yet.");refresh();return true;}
            display=wanted;selected=choice;updateBound(true);refresh();return true;
        }
        if(component==28&&item==-1&&slot==-1&&root>=0){
            categoryPending=true;view.openDropdown(RS3ClientScriptMap.getMap(root).getSize());
        }
        return true;
    }
    private void selectCategory(int slot){
        if(root<0||slot<0)return;
        RS3ClientScriptMap menu=RS3ClientScriptMap.getMap(root);if(slot>=menu.getSize())return;
        Native950ProductionUiCatalog.Category next=Native950ProductionUiCatalog.byId(menu.getIntValue(slot));
        Map<Integer,Choice> nextProducts=next==null?Collections.emptyMap():mapped(next,choices);
        if(nextProducts.isEmpty()){player.sendMessage("That category has no recipes available from this interaction yet.");refresh();return;}
        category=next;products=nextProducts;display=products.keySet().iterator().next();selected=products.get(display);updateBound(true);refresh();
    }
    /** Skill-specific default selection, restricted to products already offered in this native root. */
    boolean preferNativeProduct(int wanted){
        if(!isNativeOpen())return false;
        for(Native950ProductionUiCatalog.Category candidate:Native950ProductionUiCatalog.forProduct(wanted)){
            if(candidate.id!=category.id&&(root<0||candidate.rootId!=root))continue;
            Map<Integer,Choice> found=mapped(candidate,choices);Choice choice=found.get(wanted);
            if(choice==null)continue;
            category=candidate;products=found;display=wanted;selected=choice;categoryPending=false;
            updateBound(true);refresh();return true;
        }
        return false;
    }
    private void make(){
        Choice choice=selected;int count=quantity;updateBound(false);
        String reason=choice==null?"Choose an item first.":materialRefusal(choice);
        if(reason!=null){player.sendMessage(reason);refresh();return;}
        if(count<1||count>maximum){player.sendMessage("Your materials have changed. Choose the quantity again.");refresh();return;}
        close();choice.start(count);
    }
    private void render(){
        if(selected!=null){
            String all=selected.recipe==null?"Make all":"Make all ("+materialMaximum(selected.recipe)+" batches)";
            dialogues.options("How many batches?","Make 1","Make 5","Make 10",all,"Cancel");return;
        }
        List<String> rows=new ArrayList<>();int end=Math.min(page+3,choices.size());
        for(int i=page;i<end;i++)rows.add(choices.get(i).label);
        if(choices.size()>3)rows.add("More choices");rows.add("Cancel");dialogues.options(title,rows.toArray(new String[0]));
    }
    public boolean handle(Native950Actions.DialogueClickAction action){
        if(!isOpen())return false;
        if(view.isToolSelectionOpen()){
            if(blocked()){close();return true;}
            if(action.interfaceId()==1179&&action.slot()==-1)chooseTool(action.componentId());
            return true;
        }
        if(isNativeOpen()){
            if(blocked()){close();return true;}
            //1370:30 has pauseText/optionMask1, so click and Space send dialogue opcode101.
            // It is not an IF_BUTTON. Old dialogue pages and forged dynamic slots cannot submit.
            if(action.interfaceId()==1370&&action.componentId()==30&&action.slot()==-1)make();
            return true;
        }
        if(blocked()){close();return true;}
        if(!dialogues.consumeResponse(action.interfaceId(),action.componentId(),action.slot()))return true;
        int row=(action.componentId()-8)/5;
        if(selected!=null){
            Choice choice=selected;close();int[] amounts={1,5,10,10000};if(row>=0&&row<amounts.length){
                int count=amounts[row];if(choice.recipe!=null){int available=materialMaximum(choice.recipe);if(available>0)count=Math.min(count,available);}
                choice.start(count);
            }
            return true;
        }
        int shown=Math.min(3,choices.size()-page);
        if(row>=0&&row<shown){selected=choices.get(page+row);if(selected.quantity){
            if(!openNative(Collections.singletonList(selected))){if(selected.recipe!=null)for(String line:selected.recipe.details(player))player.sendMessage(line);render();}
        }else{Choice choice=selected;close();choice.start(1);}}
        else if(row==shown&&choices.size()>3){page=page+3>=choices.size()?0:page+3;render();}else close();
        return true;
    }
    public void close(){
        boolean dialogue=isOpen()&&!view.isOpen()&&!view.isToolSelectionOpen();choices=Collections.emptyList();selected=null;page=0;
        products=Collections.emptyMap();groups=Collections.emptyList();cards=Collections.emptyList();category=null;categoryPending=false;root=names=display=-1;quantity=maximum=0; // SKILLS15 fletching: cards
        view.close();if(dialogue)dialogues.close();
    }
}
