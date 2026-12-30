package com.whistlelab;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {
 final String[] notes={"Auto (C5–C6)","1 · C5","2 · D5","3 · E5","4 · F5","5 · G5","6 · A5","7 · B5","8 · C6"};
 final double[] targets={0,523.2511,587.3295,659.2551,698.4565,783.9909,880,987.7666,1046.5023};
 EditText serial,comment; Spinner note,rest; ProgressBar progress; TextView status,live,history; Button record,report,clear; volatile boolean running=false; String saved=""; int count=0; volatile long generation=0;
 final int bg=0xff101b25, fg=0xffe6eef5, muted=0xff9fb2c4, accent=0xff53d4b5;
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 void label(LinearLayout l,String s){TextView t=text(s,13,muted);t.setPadding(0,dp(12),0,dp(4));l.addView(t);}
 Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);return b;}
 Spinner spinner(String[] values){Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,values){@Override public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(fg);t.setPadding(dp(8),dp(12),dp(8),dp(12));return t;}};a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
 if(Build.VERSION.SDK_INT>=35)getWindow().getDecorView().setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
 saved=getPreferences(0).getString("report","");count=getPreferences(0).getInt("count",0);
 ScrollView sc=new ScrollView(this);sc.setBackgroundColor(bg);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(22),dp(20),dp(22),dp(28));sc.addView(l);setContentView(sc);
 l.addView(text("WHISTLE LAB V2",14,accent));l.addView(text("Acoustic test bench",28,fg));l.addView(text("One guided exercise per whistle. Follow the prompts and breathe during breaks.",14,muted));
 label(l,"Whistle serial ID");serial=new EditText(this);serial.setSingleLine(true);serial.setTextColor(fg);serial.setHintTextColor(muted);serial.setHint("V8, 2V1, 3V1…");l.addView(serial);
 label(l,"Intended note");note=spinner(notes);l.addView(note);label(l,"Breathing break");rest=spinner(new String[]{"3 seconds","5 seconds","8 seconds"});l.addView(rest);
 label(l,"Optional observations");comment=new EditText(this);comment.setTextColor(fg);comment.setHintTextColor(muted);comment.setHint("Hiss, ringing, tone quality…");l.addView(comment);
 status=text("Ready for next whistle",28,accent);status.setPadding(0,dp(22),0,dp(6));l.addView(status);live=text("— Hz",36,fg);l.addView(live);progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);l.addView(progress);
 record=button("Record whistle");record.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));record.setTextColor(bg);l.addView(record);record.setOnClickListener(v->{if(running){cancel();return;}if(serial.getText().toString().trim().isEmpty()){serial.setError("Enter a serial ID");return;}if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},12);return;}start();});
 report=button("Report / copy / share");l.addView(report);report.setOnClickListener(v->showReport());history=text("",14,muted);l.addView(history);clear=button("Clear saved session");l.addView(clear);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Delete all test results?").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{saved="";count=0;persist();}).show());persist();}
 void persist(){getPreferences(0).edit().putString("report",saved).putInt("count",count).apply();history.setText(count+" captured test(s) · stored locally");report.setEnabled(count>0&&!running);clear.setEnabled(count>0&&!running);}
 @Override public void onRequestPermissionsResult(int req,String[] p,int[] g){super.onRequestPermissionsResult(req,p,g);if(req==12&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED&&!serial.getText().toString().trim().isEmpty())start();else status.setText("Microphone permission required");}
 void enable(boolean enabled){serial.setEnabled(enabled);note.setEnabled(enabled);rest.setEnabled(enabled);comment.setEnabled(enabled);record.setText(enabled?"Record whistle":"Cancel recording");persist();}
 void cancel(){generation++;running=false;status.setText("Cancelled · ready for next whistle");live.setText("— Hz");progress.setProgress(0);enable(true);}
 @Override protected void onStop(){super.onStop();if(running)cancel();}
 String fmt(double x,int d){return Double.isFinite(x)?String.format(Locale.US,"%."+d+"f",x):"NA";}
 String clean(String s){return s.replace('\n',' ').replace('\r',' ').replace('\t',' ').trim();}
 final String[] phaseNames={"Quiet baseline","Blow very gently","Rest and breathe","Blow normally","Rest and breathe","Blow firmly","Rest and breathe","Gradually increase to firm","Gradually reduce to gentle","Stop blowing"};
 final int[] breakOptions={3,5,8};
 void start(){
  if(running)return;
  final String id=clean(serial.getText().toString()),memo=clean(comment.getText().toString());
  int ni=note.getSelectedItemPosition();
  if(ni==0){String u=id.toUpperCase(Locale.US);if(u.matches("[1-8]V[0-9]+"))ni=u.charAt(0)-'0';else if(u.matches("V[0-9]+"))ni=1;}
  final int selected=ni,br=breakOptions[rest.getSelectedItemPosition()];final long token=++generation;
  running=true;enable(false);progress.setProgress(0);status.setText("Preparing microphone…");live.setText("— Hz");
  new Thread(()->capture(token,id,memo,selected,br)).start();
 }
 boolean active(long t){return running&&generation==t;}
 static class Sample { final double time;final int phase;final Analyzer.Frame f;Sample(double t,int p,Analyzer.Frame f){time=t;phase=p;this.f=f;} }
 int phaseAt(double t,int[] ends){for(int i=0;i<ends.length;i++)if(t<ends[i])return i;return ends.length-1;}
 void capture(long token,String id,String memo,int ni,int br){
  AudioRecord ar=null;String error="Recording incomplete";java.io.File wav=null;java.io.RandomAccessFile file=null;boolean complete=false;
  try{
   final int sr=48000;int min=AudioRecord.getMinBufferSize(sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)throw new Exception("48 kHz recording unsupported");
   AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);boolean raw="true".equals(am.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED));
   ar=new AudioRecord(raw?MediaRecorder.AudioSource.UNPROCESSED:MediaRecorder.AudioSource.VOICE_RECOGNITION,sr,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,Analyzer.N*8));
   if(ar.getState()!=AudioRecord.STATE_INITIALIZED)throw new Exception("Microphone initialization failed");
   int[] dur={2,3,br,3,br,3,br,4,3,3},ends=new int[dur.length];int total=0;for(int i=0;i<dur.length;i++){total+=dur[i];ends[i]=total;}final int seconds=total;
   java.io.File dir=getExternalFilesDir(null);if(dir==null)dir=getFilesDir();
   wav=new java.io.File(dir,"whistle_"+id.replaceAll("[^A-Za-z0-9_-]","_")+"_"+System.currentTimeMillis()+".wav");
   file=new java.io.RandomAccessFile(wav,"rw");file.setLength(0);file.write(new byte[44]);
   ar.startRecording();if(ar.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new Exception("Microphone not recording");
   runOnUiThread(()->{if(active(token)){status.setText(phaseNames[0]);live.setText("2 seconds");}});
   List<Sample> samples=new ArrayList<>();short[] pcm=new short[Analyzer.N];byte[] bytes=new byte[Analyzer.N*2];long captured=0;double target=targets[ni];
   while(active(token)&&captured<(long)seconds*sr){
    int want=(int)Math.min(pcm.length,(long)seconds*sr-captured),pos=0;
    while(pos<want&&active(token)){int n=ar.read(pcm,pos,want-pos);if(n<=0)throw new Exception("Microphone read failed");pos+=n;}
    if(!active(token))break;
    for(int i=0;i<want;i++){bytes[2*i]=(byte)pcm[i];bytes[2*i+1]=(byte)(pcm[i]>>8);}file.write(bytes,0,want*2);
    double t=(captured+want*.5)/sr;captured+=want;
    if(want<pcm.length)Arrays.fill(pcm,want,pcm.length,(short)0);
    Analyzer.Frame f=Analyzer.analyze(pcm,sr,target);
    samples.add(new Sample(t,phaseAt(t,ends),f));
    final double elapsed=(double)captured/sr;final int p=phaseAt(elapsed,ends);final int left=(int)Math.ceil(ends[p]-elapsed);
    runOnUiThread(()->{if(active(token)){status.setText(phaseNames[p]);status.setTextColor(p==2||p==4||p==6||p==9?muted:accent);live.setText(Math.max(0,left)+" s · "+(f.dominantShare>.08?fmt(f.dominantHz,1)+" Hz":"— Hz")+(f.clip>=1?" · CLIPPING":""));progress.setProgress((int)(1000*elapsed/seconds));}});
   }
   if(!active(token))return;
   file.seek(0);writeWavHeader(file,(int)captured*2,sr);file.close();file=null;complete=true;
   final String result=makeGuidedReport(id,memo,ni,br,samples,raw,wav.getName());
   runOnUiThread(()->{if(active(token)){running=false;saved+=result;count++;status.setTextColor(accent);status.setText("Captured ✓ Ready for next whistle");live.setText("Exercise complete");progress.setProgress(1000);comment.setText("");serial.selectAll();enable(true);}});
   return;
  }catch(Exception ex){error=ex.getMessage()==null?"Recording failed":ex.getMessage();}
  finally{if(ar!=null){try{ar.stop();}catch(Exception ex){}ar.release();}if(file!=null)try{file.close();}catch(Exception ex){}if(!complete&&wav!=null)wav.delete();}
  final String msg=error;runOnUiThread(()->{if(active(token)){running=false;status.setText(msg);enable(true);}});
 }
 void le(java.io.RandomAccessFile f,int x,int n)throws java.io.IOException{for(int i=0;i<n;i++)f.write((x>>(8*i))&255);}
 void writeWavHeader(java.io.RandomAccessFile f,int n,int sr)throws java.io.IOException{f.writeBytes("RIFF");le(f,36+n,4);f.writeBytes("WAVEfmt ");le(f,16,4);le(f,1,2);le(f,1,2);le(f,sr,4);le(f,sr*2,4);le(f,2,2);le(f,16,2);f.writeBytes("data");le(f,n,4);}
 interface Metric{double get(Analyzer.Frame f);}
 double med(List<Sample> a,Metric m){double[] x=a.stream().mapToDouble(z->m.get(z.f)).filter(Double::isFinite).toArray();return x.length==0?Double.NaN:Analyzer.median(x);}
 String makeGuidedReport(String id,String memo,int ni,int br,List<Sample> samples,boolean raw,String wav){
  double baseline=med(filter(samples,0),f->f.rms),gate=Math.max(-65,baseline+8);
  List<Sample> normal=new ArrayList<>();for(Sample z:samples)if(z.phase==3&&z.f.good&&z.f.rms>=gate)normal.add(z);
  double nominal=med(normal,f->f.hz);int closest=1;if(Double.isFinite(nominal))for(int i=2;i<targets.length;i++)if(Math.abs(Analyzer.cents(nominal,targets[i]))<Math.abs(Analyzer.cents(nominal,targets[closest])))closest=i;
  double target=ni>0?targets[ni]:Double.isFinite(nominal)?targets[closest]:Double.NaN;
  StringBuilder b=new StringBuilder("\n--- GUIDED TEST V2 ---\nserial: ").append(id).append("\ntime: ").append(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US).format(new Date())).append("\ntarget: ").append(ni>0?notes[ni]:Double.isFinite(nominal)?notes[closest]+" (inferred)":"unknown").append("\ntarget_hz: ").append(fmt(target,3)).append("\nrest_seconds: ").append(br).append("\nsource: ").append(raw?"UNPROCESSED":"VOICE_RECOGNITION").append("\nwav: ").append(wav).append("\nbackground_dbfs: ").append(fmt(baseline,1)).append("\nobservations: ").append(memo).append("\n");
  for(int p=0;p<phaseNames.length;p++){
   List<Sample> all=filter(samples,p),tonal=new ArrayList<>(),audible=new ArrayList<>();int high=0,clip=0;
   for(Sample z:all){if(z.f.clip>=1)clip++;if(z.f.rms>=gate){audible.add(z);if(z.f.dominantShare>=.08&&Double.isFinite(target)&&z.f.dominantHz>target*1.5)high++;if(z.f.good)tonal.add(z);}}
   double hz=med(tonal,f->f.hz);
   b.append("phase ").append(p).append(": ").append(phaseNames[p]).append("; frames=").append(all.size()).append("; audible=").append(audible.size()).append("; tonal=").append(tonal.size()).append("; high_dominant=").append(high).append("; clipped=").append(clip).append("; fundamental_hz=").append(fmt(hz,2)).append("; cents=").append(fmt(hz>0&&target>0?Analyzer.cents(hz,target):Double.NaN,1)).append("; dominant_hz=").append(fmt(med(tonal,f->f.dominantHz),2)).append("; level_dbfs=").append(fmt(med(audible,f->f.rms),1)).append("; residual_dbc=").append(fmt(med(tonal,f->f.noise),1)).append("; H3_dbc=").append(fmt(med(tonal,f->f.harmonics[2]),1)).append("\n");
  }
  b.append("timeline_csv (all frames; 171ms; estimated fundamental can be uncertain; target peak independent; 0 means undetected):\nsec,phase,dbfs,clip_pct,f0_hz,dominant_hz,dominant_share,target_peak_hz,target_H3_dbc,H2,H3,H4,H5,H6,H7,H8,residual_dbc,extra_hz,extra_dbc,confidence,tonal\n");
  for(Sample z:samples){Analyzer.Frame f=z.f;boolean audible=f.rms>=gate;
   b.append(fmt(z.time,3)).append(",").append(z.phase).append(",").append(fmt(f.rms,1)).append(",").append(fmt(f.clip,2)).append(",").append(audible?fmt(f.hz,2):"0").append(",").append(audible?fmt(f.dominantHz,2):"0").append(",").append(fmt(f.dominantShare,3)).append(",").append(audible?fmt(f.targetHz,2):"0").append(",").append(audible?fmt(f.targetH3Db,1):"NA");
   for(int h=1;h<8;h++)b.append(",").append(audible&&f.good?fmt(f.harmonics[h],1):"NA");
   b.append(",").append(audible&&f.good?fmt(f.noise,1):"NA").append(",").append(audible?fmt(f.extraHz,1):"0").append(",").append(audible?fmt(f.extraDb,1):"NA").append(",").append(fmt(f.confidence,3)).append(",").append(audible&&f.good?1:0).append("\n");
  }return b.toString();
 }
 List<Sample> filter(List<Sample> a,int p){List<Sample> out=new ArrayList<>();for(Sample z:a)if(z.phase==p)out.add(z);return out;}
 void showReport(){String out="WHISTLE LAB REPORT v2\nDevice: "+Build.MANUFACTURER+" "+Build.MODEL+"\nMethod: continuous 48 kHz PCM, 8192-sample Hann FFT zero padded to 16384; broad 100–10000 Hz search, target only a diagnostic reference. All frames retained. Relative microphone spectrum only; pressure is prompted, not measured. Residual includes hiss and competing tones; widened exclusion reduces leakage. Older V1 entries may follow.\n"+saved;ScrollView sc=new ScrollView(this);TextView t=new TextView(this);t.setText(out);t.setTextIsSelectable(true);t.setPadding(dp(16),dp(12),dp(16),dp(12));sc.addView(t);new AlertDialog.Builder(this).setTitle("Whistle test report").setView(sc).setNegativeButton("Close",null).setNeutralButton("Share",(d,w)->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,out);startActivity(Intent.createChooser(i,"Share report"));}).setPositiveButton("Copy",(d,w)->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Whistle report",out));Toast.makeText(this,"Report copied",Toast.LENGTH_SHORT).show();}).show();}
}
