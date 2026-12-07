package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;

/** Receipts from committed shop transactions, including the existing free tar source in Lletya. */
final class Native950AchievementShops {
 static boolean store(ShopViewer shop,int id){int key=Native950ShopRestock.keyOf(shop);return key==id||key==id+Native950ShopRestock.IRONMAN_CLONE_OFFSET;}
 static void opened(Player p,com.rs.game.npc.NPC merchant,ShopViewer shop){
  if(merchant!=null&&(merchant.getId()==520||merchant.getId()==521)&&store(shop,2100)
    &&Native950ShopTransactions.bound(p)&&Native950ShopTransactions.available(p,shop)
    &&Native950AchievementCrafting.area(merchant,3211,3239,3219,3244,0))Native950AchievementEvents.mark(p,787,0);
  if(merchant!=null)Native950LeaguesEdgeville.shop(p,merchant.getId(),Native950ShopRestock.keyOf(shop));
  if(merchant!=null&&merchant.getId()==5110&&store(shop,2002)
    &&Native950ShopTransactions.bound(p)&&Native950ShopTransactions.available(p,shop)
    &&Native950AchievementCrafting.area(merchant,2564,3078,2573,3086,0))Native950AchievementEvents.mark(p,466,0);
 }
 static void sold(Player p,ShopViewer shop,com.rs.game.npc.NPC merchant,int item,int quantity){
  if(quantity>0)Native950LeaguesGlobal.sold(p);
  if(quantity>0&&item==317&&merchant!=null&&merchant.getId()==8864&&store(shop,2199)
    &&Native950AchievementCrafting.area(merchant,3194,3251,3199,3259,0))Native950AchievementEvents.mark(p,801,0);
 }
 static void bought(Player p,ShopViewer shop,int item,int quantity){
  if(quantity<1)return;
  if(item==227&&store(shop,2000))Native950AchievementEvents.mark(p,462,0);
  if(item==12622&&store(shop,2139))Native950AchievementEvents.mark(p,652,0);
  if(item==1107&&store(shop,2180))Native950AchievementEvents.mark(p,654,0);
  if(item==36&&store(shop,2024))Native950AchievementEvents.mark(p,904,0);
 }
 static void sampled(Player p,ShopViewer shop,int item,int quantity){if(quantity>0&&item==1939&&store(shop,2095))Native950AchievementEvents.mark(p,610,0);}
 static void equipped(Player p,int item){
  if(item==1107&&Native950AchievementRegionalChains.has(p,654,0)&&Native950AchievementCrafting.area(p,2970,3309,2977,3315,0))Native950AchievementEvents.mark(p,654,1);
 }
 private Native950AchievementShops(){}
}
