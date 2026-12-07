package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.Bank;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Native950SkillingPetStateTest {
 private Player player; private EmbeddedChannel channel; private Native950Containers containers;
 @Before public void setup(){
  channel=new EmbeddedChannel();player=Player.createNative950("pet-state",new WorldTile(3217,3258,0),channel);player.setActive(true);
  List<Native950ItemCatalog.Entry> entries=new ArrayList<>();
  for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values())entries.add(new Native950ItemCatalog.Entry(pet.item,pet.name+" pet",false,new String[]{"Inspect"}));
  for(int id=1000;id<1000+Bank.MAX_BANK_SIZE;id++)entries.add(new Native950ItemCatalog.Entry(id,"Filler "+id,false,new String[5]));
  containers=new Native950Containers(player,new Native950ItemCatalog(entries));Native950Skilling.attach(player,containers);Native950SkillingPets.binding(player,true);
 }
 @After public void close(){channel.finishAndReleaseAll();}
 private boolean award(){return Native950SkillingPets.roll(player,Native950SkillingPets.Pet.COOKING,30,0,1,()->0);}
 private void fullInventory(){for(int i=0;i<28;i++)player.getInventory().items.set(i,new Item(1000));}
 private void fullBank(){Item[] items=new Item[Bank.MAX_BANK_SIZE];for(int i=0;i<items.length;i++)items[i]=new Item(1000+i);player.getBank().bankTabs=new Item[][]{items};}
 private int amount(int id){return player.getInventory().items.getNumberOf(id);}
 @Test public void publishedXpExampleAndTimeExample(){
  assertEquals(14.0/78125,Native950SkillingPets.chance(Native950SkillingPets.Pet.CONSTRUCTION,840,0,120,200_000_000,1),1e-15);
  assertEquals(99.0/12500000,Native950SkillingPets.chance(Native950SkillingPets.Pet.WOODCUTTING,0,4,99,13034431,1),1e-15);
 }
 @Test public void divisorsAndPartyDifficultyAreExact(){
  assertEquals(45,Native950SkillingPets.Pet.HERBLORE.divisor);assertEquals(180,Native950SkillingPets.Pet.INVENTION.divisor);
  double solo=Native950SkillingPets.chance(Native950SkillingPets.Pet.DUNGEONEERING,100000,0,99,13034431,1);
  assertEquals(solo/5,Native950SkillingPets.chance(Native950SkillingPets.Pet.DUNGEONEERING,100000,0,99,13034431,5),1e-15);
 }
 @Test public void thresholdBoostIsDifferentForXpAndTime(){
  assertEquals(320.0/120,Native950SkillingPets.chance(Native950SkillingPets.Pet.COOKING,30,0,120,200000000,1)/Native950SkillingPets.chance(Native950SkillingPets.Pet.COOKING,30,0,120,199999999,1),1e-12);
  assertEquals(170.0/120,Native950SkillingPets.chance(Native950SkillingPets.Pet.MINING,0,4,120,200000000,1)/Native950SkillingPets.chance(Native950SkillingPets.Pet.MINING,0,4,120,199999999,1),1e-12);
 }
 @Test public void unsupportedAndInvalidInputsNeverBecomeGuaranteed(){
  // r6 skillingfix: Attack is published (modifier 48), so the old "unpublished is always 0" check now asserts
  // the other invalid shape instead: a tick count on an XP-formula pet is never a roll.
  assertEquals(0,Native950SkillingPets.chance(Native950SkillingPets.Pet.ATTACK,0,4,99,200000000,1),0);
  for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,0})assertEquals(0,Native950SkillingPets.chance(Native950SkillingPets.Pet.COOKING,bad,0,99,0,1),0);
  assertEquals(0,Native950SkillingPets.chance(Native950SkillingPets.Pet.MINING,30,4,99,0,1),0);
  assertEquals(0,Native950SkillingPets.chance(Native950SkillingPets.Pet.DUNGEONEERING,30,0,99,0,6),0);
 }
 @Test public void directRewardXpCannotRollPet(){
  player.getSkills().addXp(Skills.COOKING,10000);assertEquals(0,amount(38115));assertNull(Native950FeatureState.stored(player).get(4));
 }
 @Test public void awardThenExactInspectUnlocksAndPreventsDuplicates(){
  assertTrue(award());assertEquals(1,amount(38115));double xp=player.getSkills().getXp(Skills.COOKING);
  assertFalse(award());assertTrue(Native950SkillingPets.inspect(player,0,38115));
  assertTrue(Native950SkillingPets.unlocked(player,Skills.COOKING));assertEquals(0,amount(38115));assertFalse(award());
  assertEquals(xp,player.getSkills().getXp(Skills.COOKING),0);
 }
 @Test public void fullBackpackDeliversToBank(){
  fullInventory();assertTrue(award());assertEquals(0,amount(38115));assertEquals(38115,player.getBank().bankTabs[0][0].getId());assertFalse(award());
 }
 @Test public void fullContainersRetainPendingUntilSpaceAndOnlyDeliverOnce(){
  fullInventory();fullBank();assertTrue(award());assertTrue(Native950SkillingPets.pending(player,Native950SkillingPets.Pet.COOKING));
  assertFalse(award());assertFalse(Native950SkillingPets.deliverPending(player));
  byte[] encoded=Native950FeatureState.stored(player).get(4);Native950FeatureState.EMPTY.with(4,encoded).restore(player);
  player.getInventory().items.set(3,null);assertTrue(Native950SkillingPets.deliverPending(player));
  assertEquals(1,amount(38115));assertFalse(Native950SkillingPets.deliverPending(player));assertFalse(Native950SkillingPets.pending(player,Native950SkillingPets.Pet.COOKING));
 }
 @Test public void modifiedSelectedPetIsNotConsumedOrUnlocked(){
  assertTrue(award());Item item=player.getInventory().getItem(0);item.setCharges(2);
  assertFalse(Native950SkillingPets.inspect(player,0,38115));assertSame(item,player.getInventory().getItem(0));assertFalse(Native950SkillingPets.unlocked(player,Skills.COOKING));
 }
 @Test public void staleWrongSlotDoesNotConsumeOtherCopy(){
  assertTrue(award());assertFalse(Native950SkillingPets.inspect(player,1,38115));assertEquals(1,amount(38115));
 }
 @Test public void nondurableLockedAndDeadNeverRoll(){
  Native950SkillingPets.binding(player,false);assertFalse(award());Native950SkillingPets.binding(player,true);
  player.lock();assertFalse(award());player.unlock();player.setHitpoints(0);assertFalse(award());player.setHitpoints(100);
  assertEquals(0,amount(38115));
 }
 /** r6 skillingfix. Wiki "Skilling pets": "If experience gain is blocked via Nastroth, players are still eligible
  *  to receive skilling pets on experience drops." (Round 5 asserted the inverted rule.) */
 @Test public void xpLockedPlayersStillRoll(){
  player.setXpLocked(true);assertTrue(award());assertEquals(1,amount(38115));
 }
 /** r6 skillingfix: every XP-formula modifier from the wiki "Experience-based" table, through f = B*S/(50,000,000*M),
  *  and the +200 virtual-level bonus at 200M experience. Round 5 left eleven of them "unpublished" (-1). */
 @Test public void everyPublishedXpModifierMatchesTheWikiFormula(){
  Object[][] table={{Native950SkillingPets.Pet.ARCHAEOLOGY,40},{Native950SkillingPets.Pet.ATTACK,48},{Native950SkillingPets.Pet.CONSTITUTION,16},
   {Native950SkillingPets.Pet.CONSTRUCTION,30},{Native950SkillingPets.Pet.COOKING,25},{Native950SkillingPets.Pet.CRAFTING,20},{Native950SkillingPets.Pet.DEFENCE,48},
   {Native950SkillingPets.Pet.DUNGEONEERING,25},{Native950SkillingPets.Pet.FARMING,12},{Native950SkillingPets.Pet.FLETCHING,20},{Native950SkillingPets.Pet.HERBLORE,45},
   {Native950SkillingPets.Pet.INVENTION,180},{Native950SkillingPets.Pet.MAGIC,48},{Native950SkillingPets.Pet.NECROMANCY,48},{Native950SkillingPets.Pet.PRAYER,40},
   {Native950SkillingPets.Pet.RANGED,48},{Native950SkillingPets.Pet.RUNECRAFTING,28},{Native950SkillingPets.Pet.SLAYER,42},{Native950SkillingPets.Pet.SMITHING,20},
   {Native950SkillingPets.Pet.STRENGTH,48},{Native950SkillingPets.Pet.SUMMONING,23}};
  assertEquals(21,table.length);
  for(Object[] row:table){
   Native950SkillingPets.Pet pet=(Native950SkillingPets.Pet)row[0];int m=(Integer)row[1];
   assertEquals(pet.name(),m,pet.divisor);
   double base=1234.5;
   assertEquals(pet.name(),base*99/(50_000_000.0*m),Native950SkillingPets.chance(pet,base,0,99,13_034_431,1),1e-18);
   assertEquals(pet.name(),base*(120+200)/(50_000_000.0*m),Native950SkillingPets.chance(pet,base,0,120,200_000_000,1),1e-18);
  }
  for(Native950SkillingPets.Pet pet:new Native950SkillingPets.Pet[]{Native950SkillingPets.Pet.AGILITY,Native950SkillingPets.Pet.DIVINATION,
    Native950SkillingPets.Pet.FISHING,Native950SkillingPets.Pet.FIREMAKING,Native950SkillingPets.Pet.HUNTER,Native950SkillingPets.Pet.MINING,
    Native950SkillingPets.Pet.THIEVING,Native950SkillingPets.Pet.WOODCUTTING}){
   assertEquals(pet.name(),0,pet.divisor);
   assertEquals(pet.name(),4.0*99/50_000_000.0,Native950SkillingPets.chance(pet,0,4,99,13_034_431,1),1e-18);
  }
 }
 @Test public void dungeonResourcesCannotRollOrDeliverOrdinaryPets(){
  player.setLocation(Native950Dungeoneering.entry(0));assertFalse(award());assertEquals(0,amount(38115));
 }
 @Test public void unknownCorruptStateIsPreservedAndFailsClosed(){
  byte[] unknown={99,0,1};Native950FeatureState.put(player,4,unknown);assertFalse(award());assertFalse(Native950SkillingPets.deliverPending(player));
  assertArrayEquals(unknown,Native950FeatureState.stored(player).get(4));
 }
 @Test public void codecRoundtripsEveryOwnershipStateAndRejectsGarbage(){
  byte[] state=new byte[29];for(int i=0;i<state.length;i++)state[i]=(byte)(i%4);
  assertArrayEquals(state,Native950SkillingPets.decode(Native950SkillingPets.encode(state)));
  byte[] invalid=Native950SkillingPets.encode(state);invalid[12]=4;
  for(byte[] bytes:new byte[][]{new byte[0],new byte[31],invalid,Arrays.copyOf(invalid,32)})try{Native950SkillingPets.decode(bytes);fail();}catch(IllegalArgumentException expected){}
 }
 @Test public void finiteUnitRollBoundaryAndExistingItemNeverReaward(){
  for(double value:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,1})assertFalse(Native950SkillingPets.roll(player,Native950SkillingPets.Pet.COOKING,30,0,1,()->value));
  player.getInventory().items.set(0,new Item(38115));assertFalse(award());assertTrue(Native950SkillingPets.inspect(player,0,38115));
 }
 @Test public void destroyedLockedItemCanBeEarnedAgainBeforeUnlock(){
  assertTrue(award());player.getInventory().items.set(0,null);assertTrue(award());assertEquals(1,amount(38115));
 }
 @Test public void bankReceiveRefillsPlaceholderInCompletelyFullBank(){
  fullBank();player.getBank().bankTabs[0][5]=new Item(38115,0);
  assertEquals(1,containers.receiveBankItem(new Item(38115)).moved);assertEquals(Bank.MAX_BANK_SIZE,player.getBank().bankTabs[0].length);
  assertEquals(1,player.getBank().bankTabs[0][5].getAmount());
  assertEquals(0,containers.receiveBankItem(new Item(38116)).moved);
 }
 @Test public void bankReceiveRejectsOverflowAndModifiedRewardWithoutMutation(){
  player.getBank().bankTabs[0]=new Item[]{new Item(38115,Integer.MAX_VALUE)};
  assertEquals(0,containers.receiveBankItem(new Item(38115)).moved);assertEquals(Integer.MAX_VALUE,player.getBank().bankTabs[0][0].getAmount());
  Item modified=new Item(38116);modified.setCharges(1);assertEquals(0,containers.receiveBankItem(modified).moved);assertEquals(1,player.getBank().bankTabs[0].length);
 }
 @Test public void controllerRefusalPreservesPetAndOwnership(){
  assertTrue(award());
  player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
   public void start(){}
   @Override public boolean canDeleteInventoryItem(int id,int amount){return false;}
  });
  assertFalse(Native950SkillingPets.inspect(player,0,38115));assertEquals(1,amount(38115));assertFalse(Native950SkillingPets.unlocked(player,Skills.COOKING));
 }
 @Test public void fullFeatureFieldTablePreventsAwardWithoutItemMutation(){
  for(int i=0;i<Native950FeatureState.MAX_FIELDS;i++)Native950FeatureState.put(player,100+i,new byte[]{1});
  assertFalse(award());assertEquals(0,amount(38115));assertNull(Native950FeatureState.stored(player).get(4));
 }
 @Test public void wrongCacheNameAndMissingInspectCannotAdmitPet(){
  Native950ItemCatalog wrong=new Native950ItemCatalog(Collections.singletonList(new Native950ItemCatalog.Entry(38115,"Wrong item",false,new String[]{"Inspect"})));
  Native950Skilling.attach(player,new Native950Containers(player,wrong));assertFalse(award());
  Native950ItemCatalog noInspect=new Native950ItemCatalog(Collections.singletonList(new Native950ItemCatalog.Entry(38115,"Ramsay pet",false,new String[]{"Read"})));
  Native950Skilling.attach(player,new Native950Containers(player,noInspect));assertFalse(award());
 }
 @Test public void pendingControllerRefusalDoesNotBypassIntoBank(){
  player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
   public void start(){}
   @Override public boolean canAddInventoryItem(int id,int amount){return false;}
  });
  assertTrue(award());assertTrue(Native950SkillingPets.pending(player,Native950SkillingPets.Pet.COOKING));
  assertEquals(0,amount(38115));assertEquals(0,player.getBank().bankTabs[0].length);
 }
 @Test public void anachroniaAwardsOnlyCompleteSectionsAndDefersDeliveryUntilUnlock(){
  Native950SkillingPets.binding(player,true,()->0);player.lock();
  int first=Native950AgilityAnachronia.firstObstacle(0),end=Native950AgilityAnachronia.firstObstacle(1);
  for(int i=first;i<end-1;i++)Native950AgilityAnachronia.traverse(player,i);
  assertFalse(Native950SkillingPets.pending(player,Native950SkillingPets.Pet.AGILITY));assertEquals(0,amount(38113));
  Native950AgilityAnachronia.traverse(player,end-1);assertTrue(Native950SkillingPets.pending(player,Native950SkillingPets.Pet.AGILITY));assertEquals(0,amount(38113));
  player.unlock();assertTrue(Native950SkillingPets.deliverPending(player));assertEquals(1,amount(38113));
  Native950AgilityAnachronia.traverse(player,end-1);assertFalse(Native950SkillingPets.deliverPending(player));assertEquals(1,amount(38113));
 }
 @Test public void genericTrainingCannotClaimDungeonPet(){
  Native950SkillingPets.binding(player,true,()->0);Native950SkillingPets.experience(player,Skills.DUNGEONEERING,100000);
  assertEquals(0,amount(38118));Native950SkillingPets.dungeon(player,100000,1);assertEquals(1,amount(38118));
 }
 @Test public void allTwentyNineMappingsMatchExistingCorrectedPetData(){
  for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values())assertEquals(pet.item,com.rs.game.player.content.SkillingPets.PetData.getPetForSkill().get(pet.skill).getPet().getId());
  assertEquals(29,Native950SkillingPets.Pet.values().length);
 }
}
