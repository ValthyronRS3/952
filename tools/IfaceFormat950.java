import com.rs.cache.Cache; import com.rs.utils.Utils; import java.nio.file.*;
public final class IfaceFormat950 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.printf("%-8s %-6s %-9s %s%n","iface","comps","format","note");
        for (int i=1;i<a.length;i++){
            String[] p=a[i].split(":"); int id=Integer.parseInt(p[0]);
            int size; try{size=Utils.getInterfaceDefinitionsComponentsSize(id);}catch(Throwable t){size=-1;}
            int if1=0,if3=0;
            for(int c=0;c<Math.max(size,0);c++){
                byte[] d; try{d=Cache.STORE.getIndexes()[3].getFile(id,c);}catch(Throwable t){continue;}
                if(d==null||d.length==0)continue; if(d[0]==-1)if3++; else if1++;
            }
            String fmt = if1>0&&if3>0?"MIXED":if1>0?"IF1":if3>0?"IF3":"none";
            System.out.printf("%-8d %-6d %-9s %s%n",id,size,fmt,p.length>1?p[1]:"");
        }
    }
}
