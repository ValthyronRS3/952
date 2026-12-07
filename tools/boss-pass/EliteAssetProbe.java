import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.player.client.Native950NpcCombatAnimations;
import java.nio.file.Paths;
import java.util.*;
public final class EliteAssetProbe {
 static AnimationDefinitions seq(int id){return AnimationDefinitions.decodeStrict947(id,Cache.STORE.getIndexes()[20].getFile(id>>7,id&127),null);}
 static int skeleton(int id){AnimationDefinitions d=seq(id);byte[] r;if(d.anIntArray2139!=null&&d.anIntArray2139.length>0){int f=d.anIntArray2139[0];r=Cache.STORE.getIndexes()[48].getFile(f>>>16,f&65535);}else r=Cache.STORE.getIndexes()[56].getFile(d.modernInt25,0);return r==null?-1:((r[1]&255)<<8)|(r[2]&255);}
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int[] pair:new int[][]{{25662,32171},{26050,1254},{26050,626},{26050,6752},{26051,1254},{26051,626},{26051,6752},{26053,26706},{26053,26711},{26062,273}}){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(pair[0]);RenderAnimDefinitions bas=RenderAnimDefinitions.decodeStrict947(n.renderEmote,Cache.STORE.getIndexes()[2].getFile(32,n.renderEmote),null);int stand=bas.standAnimation>=0?bas.standAnimation:bas.loopAnimations[0];AnimationDefinitions d=seq(pair[1]);Set<Integer> sounds=new TreeSet<>();if(d.handledSounds!=null)for(int[] s:d.handledSounds)if(s!=null&&s.length>0)sounds.add(s[0]>>>8);System.out.println(pair[0]+"\t"+n.name+"\tseq="+pair[1]+"\trender="+n.renderEmote+"\tstand="+stand+"\tskeleton="+skeleton(stand)+"/"+skeleton(pair[1])+"\tcompatible="+Native950NpcCombatAnimations.compatibleWithRender(n.renderEmote,pair[1])+"\tsounds="+sounds);}
 System.exit(0);}
}
