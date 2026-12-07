import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950PlayerEffects;
import com.rs.game.player.client.Native950Smelting;
import com.rs.game.player.client.Native950Production;
import com.rs.game.item.Item;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Audit-only probe #3: verify spell sequences/graphics exist in the 950 cache and list the smelting rows superheat could reuse. */
public class MagicAuditProbe3 {
    static String sha(byte[] b) throws Exception { StringBuilder h=new StringBuilder(); for(byte v:MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x",v&255)); return h.toString(); }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== SEQUENCES (index 20) ==");
        int[] seqs={712,713,722,4463,18300,18604,18605,18606,18607,8939,8941,9625,24891,37250,37251,37252,37253,37254,37255,37256,37257,37258,37259,37260,37261,37262,37263,37264,37265,37266,37267,37268,37269,37270,37271,37272,37273,37274,37275,37276,37277,37278,37279,37280,37281,37282,37283,37284,37285,37286,37287,37288,37289,37290,37291,37296,37297,16385,16386,16393,719,720,721,18251,18303};
        for(int id:seqs){ byte[] b=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127); String status; int cycles=-1;
            if(b==null||b.length==0)status="MISSING"; else { try{ AnimationDefinitions d=AnimationDefinitions.decodeStrict947(id,b,null); cycles=d.modernInt26b; if(d.anIntArray2153!=null)for(int t:d.anIntArray2153)cycles+=t; status="ok"; }catch(RuntimeException e){status="DECODE-FAIL "+e;} }
            System.out.println("sequence."+id+"\t"+status+"\tcycles="+cycles+"\t"+(b==null?"":sha(b))); }
        System.out.println("== GRAPHICS (index 13) via Native950PlayerEffects.isVerifiedGraphic ==");
        int[] gfx={141,142,149,150,151,152,1698,5230,3633,1576,1577,3017,3018,114,115,116,452,112,113,144,143,104,103};
        for(int id:gfx){ byte[] b=null; try{ b=Cache.STORE.getIndexes()[13].getFile(id>>>8,id&255);}catch(Throwable t){} boolean v=false; try{ v=Native950PlayerEffects.isVerifiedGraphic(id);}catch(Throwable t){ System.out.println("graphic."+id+" verify threw "+t); }
            System.out.println("graphic."+id+"\tverified="+v+"\tbytes="+(b==null?-1:b.length)+"\t"+(b==null?"":sha(b))); }
        System.out.println("== Native950Smelting.recipes() rows (superheat reuse candidates) ==");
        for(Native950Production.Recipe r:Native950Smelting.recipes()){ StringBuilder in=new StringBuilder(); for(Item i:r.consumed())in.append(i.getId()).append("x").append(i.getAmount()).append("(").append(ItemDefinitions.getItemDefinitions(i.getId()).name).append(") "); System.out.println(r.label+"\tlevel="+r.level+"\txp="+r.xp+"\tin="+in+"\tout="+r.produced()[0].getId()+"x"+r.produced()[0].getAmount()); }
        System.out.println("== OBJECT pins ==");
        for(int id:new int[]{2151,2152,2153,29415}){ byte[] b=Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255); System.out.println("object."+id+"="+(b==null?"MISSING":sha(b))); }
        System.out.println("== ENUM pins ==");
        for(int id:new int[]{6740,7716}){ byte[] b=Cache.STORE.getIndexes()[17].getFile(id>>>8,id&255); System.out.println("enum."+id+"="+(b==null?"MISSING":sha(b))); }
        System.out.println("== STRUCT pins for standard spells ==");
        for(int id:new int[]{14738,14739,14741,14742,14743,14745,14746,14747,14748,14749,14750,14751,14752,14753,14754,14755,14756,14757,14758,14759,14760,14761,14762,14763,14764,14765,14766,14767,14768,14769,14770,14771,14772,14773,14774,14775,14776,14777,14778,14779,14780,14781,14782,14783,14784,14785,14786,14787,14788,14789,14790,14791,14792,14793,14794,14795,14796,14797,14798,14799,14800,14875,28493,51273,11762,53006,14744,21289,37419,37426,37427}){ byte[] b=Cache.STORE.getIndexes()[22].getFile(id>>>5,id&31); System.out.println("struct."+id+"="+(b==null?"MISSING":sha(b))); }
        System.out.println("== ITEM pins for runes/staves/jewellery/bones/orbs ==");
        for(int id:new int[]{554,555,556,557,558,559,560,561,562,563,564,565,566,4694,4695,4696,4697,4698,4699,995,1379,1381,1383,1385,1387,1389,1391,1393,1395,1397,1399,1401,1403,1405,1407,3053,3054,6562,6563,11736,11738,21777,41885,31765,1637,1639,1641,1643,1645,6575,31857,1656,1658,1660,1662,1664,6577,31859,1694,1696,1698,1700,1702,6581,31863,11072,11076,11085,11092,11115,11130,31865,2550,2552,2568,2570,20659,39808,31869,3853,5521,11194,11090,11105,11128,31872,1727,1729,1725,1731,1712,6585,31875,11074,11079,11088,11095,11118,11133,31878,39322,39324,39326,39328,39332,39334,39336,39338,39342,39344,39346,39348,39816,39354,39357,39360,39363,39366,39369,39372,39375,39378,39381,39384,39387,39818,526,532,3183,1963,6883,567,569,571,573,575}){ byte[] b=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255); ItemDefinitions d=ItemDefinitions.getItemDefinitions(id); System.out.println("item."+id+"="+(b==null?"MISSING":sha(b))+"\t# "+d.name+" value="+d.value); }
    }
}
