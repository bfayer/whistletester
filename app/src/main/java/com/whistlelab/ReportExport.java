package com.whistlelab;
import java.util.*;
public final class ReportExport {
 public static List<String> entries(String saved){
  List<String> out=new ArrayList<>();StringBuilder b=null;
  for(String line:saved.split("\\r?\\n",-1)){
   if(line.equals("--- GUIDED TEST V2 ---")||line.equals("--- TEST ---")){if(b!=null)out.add(b.toString());b=new StringBuilder();}
   if(b!=null)b.append(line).append('\n');
  }if(b!=null)out.add(b.toString());return out;
 }
 public static String field(String entry,String key){for(String line:entry.split("\\r?\\n"))if(line.startsWith(key+": "))return line.substring(key.length()+2).trim();return "";}
 static double num(String s){try{return Double.parseDouble(s);}catch(Exception e){return Double.NaN;}}
 static String fmt(double x){return Double.isFinite(x)?String.format(Locale.US,"%.1f",x):"NA";}
 static class Stats {
  int frames,high;double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY,first=Double.NaN,last=Double.NaN,highMin=Double.POSITIVE_INFINITY,highMax=Double.NEGATIVE_INFINITY,h3max=Double.NEGATIVE_INFINITY;
  List<Double> pitch=new ArrayList<>(),highPitch=new ArrayList<>(),h3=new ArrayList<>();
  void add(double t,double hz,double dom,double target,double targetPeak,double ratio){
   if(!Double.isFinite(dom)||dom<=0)return;frames++;
   if(target>0&&dom>target*1.5){high++;highPitch.add(dom);highMin=Math.min(highMin,dom);highMax=Math.max(highMax,dom);if(!Double.isFinite(first))first=t;last=t;}
   if(target>0&&targetPeak>=target*.85&&targetPeak<=target*1.15){pitch.add(targetPeak);min=Math.min(min,targetPeak);max=Math.max(max,targetPeak);if(Double.isFinite(ratio)){h3.add(ratio);h3max=Math.max(h3max,ratio);}}
  }
  double median(List<Double> a){if(a.isEmpty())return Double.NaN;double[] x=a.stream().mapToDouble(Double::doubleValue).toArray();Arrays.sort(x);return x.length%2==1?x[x.length/2]:(x[x.length/2-1]+x[x.length/2])/2;}
 }
 public static String compact(String entry){
  if(!entry.startsWith("--- GUIDED TEST V2 ---"))return entry.trim()+"\n";
  double target=num(field(entry,"target_hz"));Stats[] a=new Stats[10];for(int i=0;i<a.length;i++)a[i]=new Stats();
  boolean csv=false;StringBuilder out=new StringBuilder();
  for(String line:entry.split("\\r?\\n")){
   if(line.startsWith("timeline_csv")){csv=true;continue;}
   if(!csv){if(!line.isEmpty())out.append(line).append('\n');continue;}
   String[] c=line.split(",",-1);if(c.length!=21||!c[20].equals("1"))continue;
   int p;try{p=Integer.parseInt(c[1]);}catch(Exception e){continue;}if(p<0||p>=10)continue;
   a[p].add(num(c[0]),num(c[4]),num(c[5]),target,num(c[7]),num(c[8]));
  }
  out.append("Additional timeline-derived metrics (tonal frames only; target peak may be absent during register changes):\n");
  for(int i=0;i<a.length;i++){Stats s=a[i];if(s.frames==0)continue;
   out.append("p").append(i).append(": target_peak_median/range_hz=").append(fmt(s.median(s.pitch))).append("/").append(fmt(s.min)).append("–").append(fmt(s.max)).append("; target_H3_median/max_dbc=").append(fmt(s.median(s.h3))).append("/").append(fmt(s.h3max)).append("; high_frames=").append(s.high).append("/").append(s.frames);
   if(s.high>0)out.append("; high_median/range_hz=").append(fmt(s.median(s.highPitch))).append("/").append(fmt(s.highMin)).append("–").append(fmt(s.highMax)).append("; first/last_high_sec=").append(fmt(s.first)).append("/").append(fmt(s.last));out.append('\n');
  }return out.toString();
 }
 public static String compactAll(String saved){StringBuilder b=new StringBuilder();for(String e:entries(saved))b.append(compact(e)).append('\n');return b.toString();}
 public static Set<String> wavNames(String saved){Set<String> names=new LinkedHashSet<>();for(String e:entries(saved)){String n=field(e,"wav");if(n.matches("whistle_[A-Za-z0-9_-]+\\.wav"))names.add(n);}return names;}
}
