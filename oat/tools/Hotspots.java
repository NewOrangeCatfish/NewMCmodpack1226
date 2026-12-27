import java.util.*; import java.nio.file.*; import jdk.jfr.consumer.*;

/** Where the server thread spends its time, from a recording made by bench.py --jfr. Usage: java oat/tools/Hotspots.java x.jfr [x.txt]
 *  With the run's report as a second argument, only samples taken during the measured ticks count.
 *  A third argument, a file of "m_1234_ name" lines, turns the built game's SRG method names into readable ones. */
public class Hotspots {
  static final Map<String,String> NAMES=new HashMap<>();
  static String m(RecordedFrame f){ String s=f.getMethod().getName(); return NAMES.getOrDefault(s,s); }
  static String n(RecordedFrame f){ return f.getMethod().getType().getName()+"."+m(f); }
  static void add(Map<String,Long> m,String k,long v){m.merge(k,v,Long::sum);}
  static void top(String title,Map<String,Long> m,long total,int k){ System.out.println("== "+title); m.entrySet().stream().sorted((a,b)->Long.compare(b.getValue(),a.getValue())).limit(k).forEach(e->System.out.printf("%5.1f%%  %s%n",100.0*e.getValue()/total,e.getKey())); }
  public static void main(String[] a) throws Exception {
    // inclusive groups: a sample counts in a group when any frame matches
    String[][] groups={
      {"entity ticking","ServerLevel.tickNonPassenger"},
      {"  mob AI (goals, sensors, brain)","GoalSelector.|Brain.tick|sensing.Sensor|.Mob.serverAiStep"},
      {"  path finding","pathfinder.PathFinder.findPath|PathNavigation.createPath"},
      {"  movement and collision",".Entity.move|.Entity.collide"},
      {"  looking for nearby entities","Level.getEntities|getEntitiesOfClass|EntityGetter."},
      {"mob spawning","NaturalSpawner."},
      {"random block ticks and weather","ServerLevel.tickChunk("},
      {"block entities","Level.tickBlockEntities"},
      {"scheduled block and fluid ticks","ticks.LevelTicks"},
      {"sending entity changes to players","ChunkMap.tick|ServerEntity.sendChanges"},
      {"chunk loading work on the server thread","ChunkMap.schedule|DistanceManager.|ServerChunkCache.getChunk(|MainThreadExecutor"},
      {"lighting","lighting."},
      {"Forge events","eventbus."},
      {"Create","com.simibubi.create|net.createmod|com.jozufozu"},
      {"Mekanism","mekanism."},
      {"Tinkers/Mantle","slimeknights."},
      {"Ice and Fire","iceandfire|com.iafenvoy"},
      {"btcf (ours)","neworangecatfish.btcf.(?!gametest)"},
      {"OAT","neworangecatfish.oat."},
    };
    java.util.regex.Pattern[] pats=new java.util.regex.Pattern[groups.length];
    for(int i=0;i<groups.length;i++){ String g=groups[i][1].replace("(","\\("); if(groups[i][1].contains("(?!")) g=groups[i][1]; pats[i]=java.util.regex.Pattern.compile(g);} 
    Map<String,Long> inc=new HashMap<>(), self=new HashMap<>(), threads=new HashMap<>(), lvl=new HashMap<>(), btcf=new HashMap<>(), alloc=new HashMap<>(), allocCls=new HashMap<>();
    long server=0, all=0, allocTotal=0; long gcN=0; double gcSum=0, gcMax=0; long start=-1;
    // The built game runs under Forge's SRG names (m_1234_). An optional third argument, lines of "m_1234_ name", makes them readable.
    if(a.length>2) for(String l:Files.readAllLines(Path.of(a[2]))){ String[] p=l.split(" "); NAMES.put(p[0],p[1]); }
    long from=Long.MIN_VALUE, to=Long.MAX_VALUE;
    if(a.length>1) for(String l:Files.readAllLines(Path.of(a[1]))){
      if(l.startsWith("measure_start_ms=")) from=Long.parseLong(l.substring(l.indexOf('=')+1));
      if(l.startsWith("measure_end_ms=")) to=Long.parseLong(l.substring(l.indexOf('=')+1));
    }
    try(RecordingFile rf=new RecordingFile(Path.of(a[0]))){
      while(rf.hasMoreEvents()){
        RecordedEvent e=rf.readEvent(); String t=e.getEventType().getName();
        long at=e.getStartTime().toEpochMilli(); if(at<from||at>to) continue;
        if(t.equals("jdk.GarbageCollection")){ double ms=e.getDuration().toNanos()/1e6; gcN++; gcSum+=e.getDuration("sumOfPauses").toNanos()/1e6; gcMax=Math.max(gcMax,e.getDuration("longestPause").toNanos()/1e6); continue; }
        boolean isS=t.equals("jdk.ExecutionSample"), isA=t.equals("jdk.ObjectAllocationSample");
        if(!isS&&!isA) continue;
        RecordedThread th=isS?e.getThread("sampledThread"):e.getThread("eventThread");
        String tn=th==null?"?":th.getJavaName(); if(tn==null) tn="?";
        RecordedStackTrace st=e.getStackTrace(); if(st==null) continue; List<RecordedFrame> fr=st.getFrames(); if(fr.isEmpty()) continue;
        if(isA){ long w=e.getLong("weight"); if(tn.equals("Server thread")){ allocTotal+=w; add(allocCls,e.getClass("objectClass").getName(),w); add(alloc,n(fr.get(0))+"  <- "+(fr.size()>1?n(fr.get(1)):""),w);} continue; }
        all++; add(threads,tn.replaceAll("-?\\d+$",""),1);
        if(!tn.equals("Server thread")) continue;
        server++; add(self,n(fr.get(0)),1);
        StringBuilder sb=new StringBuilder("\n"); for(RecordedFrame f:fr) sb.append(n(f)).append("(\n"); String s=sb.toString();
        for(int i=0;i<groups.length;i++) if(pats[i].matcher(s).find()) add(inc,groups[i][0],1);
        for(RecordedFrame f:fr){ String x=n(f); if(x.contains("neworangecatfish.btcf")&&!x.contains("gametest")){ add(btcf,x.substring(x.indexOf("btcf.")),1); break; } }
      }
    }
    System.out.println("samples all="+all+" server="+server);
    top("threads (share of all samples)",threads,all,8);
    System.out.println("== server thread, inclusive (overlapping)"); for(String[] g:groups) System.out.printf("%5.1f%%  %s%n",100.0*inc.getOrDefault(g[0],0L)/server,g[0]);
    top("server thread self time",self,server,30);
    top("btcf first frame",btcf,server,10);
    System.out.printf("== GC: %d collections, pauses total %.1f s, longest %.0f ms%n",gcN,gcSum/1000,gcMax);
    System.out.printf("== server thread allocated about %.0f GB%n",allocTotal/1e9);
    top("allocation by class",allocCls,allocTotal,12);
    top("allocation by site",alloc,allocTotal,15);
  }
}
