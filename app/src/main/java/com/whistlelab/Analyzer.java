package com.whistlelab;
import java.util.*;
public final class Analyzer {
 public static final int N=8192, FFT=16384;
 public static final class Frame {
  public double hz, rms, clip, noise, thd, confidence, extraHz, extraDb;
  public double[] harmonics=new double[8];
  public boolean good;
 }
 public static double db(double p){return 10*Math.log10(Math.max(1e-15,p));}
 static double peak(double[] p,int k,double bin){double a=Math.log(Math.max(p[k-1],1e-30)),b=Math.log(Math.max(p[k],1e-30)),c=Math.log(Math.max(p[k+1],1e-30));double d=a-2*b+c;return (k+(Math.abs(d)<1e-12?0:Math.max(-.5,Math.min(.5,.5*(a-c)/d))))*bin;}
 static double band(double[] p,double f,double bin){int k=(int)Math.round(f/bin);double s=0;for(int j=Math.max(1,k-4);j<=Math.min(p.length-1,k+4);j++)s+=p[j];return s;}
 public static Frame analyze(short[] x,int sr,double target){
  Frame o=new Frame(); double[] r=new double[FFT],im=new double[FFT];double mean=0,ss=0;int cl=0;
  for(int i=0;i<N;i++){mean+=x[i]/32768.;if(Math.abs((int)x[i])>=32700)cl++;}mean/=N;
  for(int i=0;i<N;i++){double v=x[i]/32768.-mean;ss+=v*v;r[i]=v*(.5-.5*Math.cos(2*Math.PI*i/(N-1)));}o.rms=db(ss/N);o.clip=100.*cl/N;
  if(o.rms<-58)return o;
  fft(r,im);double[] p=new double[FFT/2];for(int i=0;i<p.length;i++)p[i]=r[i]*r[i]+im[i]*im[i];double bin=(double)sr/FFT;
  int lo=(int)Math.ceil((target>0?target*.78:350)/bin),hi=(int)Math.floor((target>0?target*1.22:1350)/bin);int best=lo;double bestScore=-1;
  for(int k=Math.max(2,lo);k<=Math.min(hi,p.length-2);k++)if(p[k]>=p[k-1]&&p[k]>p[k+1]){double score=p[k];for(int h=2;h<=5;h++)score+=band(p,k*bin*h,bin)*.04/h;if(score>bestScore){bestScore=score;best=k;}}
  o.hz=peak(p,best,bin);double fundamental=band(p,o.hz,bin),all=0,harm=0,rest=0,ex=0;int exk=0;boolean[] covered=new boolean[p.length];
  for(int h=1;h<=8;h++){double f=o.hz*h;int k=(int)Math.round(f/bin);if(k>=p.length-5){o.harmonics[h-1]=Double.NaN;continue;}double a=band(p,f,bin);o.harmonics[h-1]=db(a/Math.max(fundamental,1e-20));if(h>1)harm+=a;for(int j=Math.max(1,k-4);j<=Math.min(p.length-1,k+4);j++)covered[j]=true;}
  for(int k=(int)Math.ceil(100/bin);k<Math.min(p.length-1,10000/bin);k++){all+=p[k];if(!covered[k]){rest+=p[k];if(p[k]>ex){ex=p[k];exk=k;}}}
  o.noise=db(rest/Math.max(fundamental,1e-20));o.thd=100*Math.sqrt(harm/Math.max(fundamental,1e-20));o.confidence=fundamental/Math.max(all,1e-20);o.extraHz=exk>0?peak(p,exk,bin):0;o.extraDb=db(band(p,o.extraHz,bin)/Math.max(fundamental,1e-20));
  o.good=o.confidence>=.20&&o.rms>=-50&&o.clip<1&&bestScore>0;return o;
 }
 static void fft(double[] r,double[] im){int n=r.length;for(int i=1,j=0;i<n;i++){int bit=n>>1;for(; (j&bit)!=0;bit>>=1)j^=bit;j^=bit;if(i<j){double t=r[i];r[i]=r[j];r[j]=t;}}for(int l=2;l<=n;l<<=1){double ang=-2*Math.PI/l,cr=Math.cos(ang),ci=Math.sin(ang);for(int i=0;i<n;i+=l){double wr=1,wi=0;for(int j=0;j<l/2;j++){int a=i+j,b=a+l/2;double tr=wr*r[b]-wi*im[b],ti=wr*im[b]+wi*r[b];r[b]=r[a]-tr;im[b]=im[a]-ti;r[a]+=tr;im[a]+=ti;double t=wr*cr-wi*ci;wi=wr*ci+wi*cr;wr=t;}}}}
 public static double median(double[] a){double[] b=a.clone();Arrays.sort(b);int n=b.length;return n%2==0?(b[n/2-1]+b[n/2])/2:b[n/2];}
 public static double cents(double f,double t){return 1200*Math.log(f/t)/Math.log(2);}
 public static boolean stable(List<Frame> frames,int required){if(frames.size()<required)return false;double[] a=new double[required];for(int i=0;i<required;i++){Frame f=frames.get(frames.size()-required+i);if(!f.good)return false;a[i]=f.hz;}double m=median(a);for(double f:a)if(Math.abs(cents(f,m))>8)return false;return true;}
}
