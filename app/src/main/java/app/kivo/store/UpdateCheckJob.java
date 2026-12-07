package app.kivo.store;
import android.app.*;import android.app.job.*;import android.content.*;import android.content.pm.*;import org.json.*;import java.io.*;import java.security.*;import java.util.*;
/** Background update + sentinel check (Phases 4.1 and 2.6): once a day, using the
 *  last verified catalogues saved on the phone (it does not sync in the
 *  background), it counts real updates — same signer, newer version — for apps
 *  installed from the signed catalogues, warns if a followed app disappeared
 *  from its catalogue or changed signer there, and posts one notification.
 *  Tapping it opens Kivo on "Mis apps". */
public class UpdateCheckJob extends JobService {
 static final String CHANNEL="kivo-updates";
 public static void schedule(Context context){
  JobScheduler scheduler=(JobScheduler)context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
  if(scheduler==null)return;
  for(JobInfo pending:scheduler.getAllPendingJobs())if(pending.getId()==41)return;
  JobInfo info=new JobInfo.Builder(41,new ComponentName(context,UpdateCheckJob.class))
   .setPeriodic(24L*3600*1000).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_NONE).build();
  scheduler.schedule(info);
 }
 @Override public boolean onStartJob(JobParameters params){
  new Thread(()->{
   try{run();}catch(Exception ignored){}
   jobFinished(params,false);
  }).start();
  return true;
 }
 @Override public boolean onStopJob(JobParameters params){return false;}
 JSONArray readCatalog(String name){
  try{File f=new File(getFilesDir(),name);InputStream in=f.isFile()?new FileInputStream(f):getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){if(out.size()+n>32*1024*1024)break;out.write(b,0,n);}in.close();return new JSONArray(out.toString("UTF-8"));}catch(Exception e){return new JSONArray();}
 }
 static String signers(PackageManager pm,PackageInfo info){
  try{android.content.pm.Signature[] ss=android.os.Build.VERSION.SDK_INT>=28?info.signingInfo.getApkContentsSigners():info.signatures;if(ss==null||ss.length==0)return "";List<String> hashes=new ArrayList<>();for(android.content.pm.Signature s:ss)hashes.add(hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray())));Collections.sort(hashes);return String.join(",",hashes);}catch(Exception e){return "";}
 }
 static String hex(byte[] bytes){StringBuilder s=new StringBuilder();for(byte x:bytes)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 void run()throws Exception{
  Map<String,JSONObject> byPackage=new HashMap<>();
  for(JSONArray catalog:new JSONArray[]{readCatalog("fdroid-catalog.json"),readCatalog("izzy-catalog.json")})
   for(int i=0;i<catalog.length();i++){JSONObject e=catalog.optJSONObject(i);if(e!=null&&!e.optString("package").isEmpty())byPackage.put(e.optString("package"),e);}
  PackageManager pm=getPackageManager();
  int flags=android.os.Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  Set<String> blocked=getSharedPreferences("kivo",0).getStringSet("updateBlocked",Collections.emptySet());
  int updates=0;
  for(PackageInfo info:pm.getInstalledPackages(0)){
   JSONObject entry=byPackage.get(info.packageName);if(entry==null||blocked.contains(info.packageName))continue;
   JSONArray assets=entry.optJSONArray("assets");if(assets==null||assets.length()==0)continue;
   long latest=0;for(int i=0;i<assets.length();i++)latest=Math.max(latest,assets.optJSONObject(i).optLong("id"));
   long installed=android.os.Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;
   if(latest<=installed)continue;
   JSONArray signers=assets.optJSONObject(0).optJSONArray("signers");if(signers==null)continue;
   List<String> list=new ArrayList<>();for(int i=0;i<signers.length();i++)list.add(signers.optString(i));
   if(Sentinel.joinSigners(list).equals(signers(pm,pm.getPackageInfo(info.packageName,flags))))updates++;
  }
  List<String> alerts=new ArrayList<>();
  SecureStore secure=new SecureStore(getSharedPreferences("kivo",0));
  JSONArray tracked=new JSONArray(secure.get("tracked","[]"));
  for(int i=0;i<tracked.length();i++){
   JSONObject item=tracked.optJSONObject(i);if(item==null)continue;
   String repo=item.optString("repo"),pkg=item.optString("package");if(pkg.isEmpty()||(!repo.startsWith("fdroid/")&&!repo.startsWith("izzy/")))continue;
   JSONObject entry=byPackage.get(pkg);
   String indexSigner="";
   if(entry!=null){JSONArray signers=entry.optJSONArray("signers");if(signers==null&&entry.optJSONArray("assets")!=null&&entry.optJSONArray("assets").length()>0)signers=entry.optJSONArray("assets").optJSONObject(0).optJSONArray("signers");if(signers!=null){List<String> list=new ArrayList<>();for(int j=0;j<signers.length();j++)list.add(signers.optString(j));indexSigner=Sentinel.joinSigners(list);}}
   String installedSigner="";try{installedSigner=signers(pm,pm.getPackageInfo(pkg,flags));}catch(Exception e){continue;}
   String message=Sentinel.message(Sentinel.evaluate(true,entry!=null,installedSigner,indexSigner),item.optString("name",pkg));
   if(!message.isEmpty())alerts.add(message);
  }
  NotificationManager manager=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
  if(manager==null)return;
  manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Actualizaciones de Kivo",NotificationManager.IMPORTANCE_DEFAULT));
  Intent open=new Intent(this,MainActivity.class).putExtra("showLibrary",true).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent pending=PendingIntent.getActivity(this,41,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  if(updates>0){
   Notification notification=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_download_done)
    .setContentTitle("Kivo: "+updates+(updates==1?" actualización verificada":" actualizaciones verificadas"))
    .setContentText("Hay versiones nuevas y comprobadas de tus apps. Toca para revisarlas.")
    .setContentIntent(pending).setAutoCancel(true).build();
   manager.notify(4101,notification);
  }
  if(!alerts.isEmpty()){
   Notification notification=new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.stat_sys_warning)
    .setContentTitle("Kivo: aviso sobre tus apps")
    .setContentText(alerts.get(0))
    .setStyle(new Notification.BigTextStyle().bigText(String.join("\n\n",alerts)))
    .setContentIntent(pending).setAutoCancel(true).build();
   manager.notify(4102,notification);
  }
 }
}
