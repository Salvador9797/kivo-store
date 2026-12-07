package app.kivo.store;
import android.content.pm.*;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Installed apps and updates, built on InstalledApps.snapshot (a JSONArray of
 *  per-package rows): batch update, per-app update blocking (4.7), saved APKs,
 *  and the sentinel (2.6): an app installed from a signed index that disappears
 *  from it or whose signer changes there produces a plain-language alert. */
final class LibraryScreen {
 final MainActivity host;final KivoUi ui;final ScrollView view;final LinearLayout body;final LinearLayout sentinelArea;
 LibraryScreen(MainActivity host,KivoUi ui){
  this.host=host;this.ui=ui;
  view=new ScrollView(host);view.setBackgroundColor(Ui.bg());
  body=Ui.column(host);Ui.pad(body,host,16);view.addView(body);
  sentinelArea=Ui.column(host);
 }
 void refresh(){
  if(body==null)return;body.removeAllViews();
  body.addView(Ui.title(host,"Mis apps"));
  body.addView(sentinelArea);computeSentinel();
  JSONArray apps=host.installedApps.snapshot;if(apps==null)apps=new JSONArray();
  List<JSONObject> updates=new ArrayList<>(),saved=new ArrayList<>();
  for(int i=0;i<apps.length();i++){JSONObject a=apps.optJSONObject(i);if(a==null)continue;if(a.optBoolean("updateAvailable"))updates.add(a);if(a.optBoolean("fileReady"))saved.add(a);}
  LinearLayout actions=Ui.row(host);actions.setLayoutParams(Ui.wrapTop(12,host));body.addView(actions);
  Button check=Ui.button(host,ui.updateChecking?"Comprobando…":"Comprobar actualizaciones",true);check.setEnabled(!ui.updateChecking);check.setOnClickListener(v->host.checkUpdates());actions.addView(check);
  int updateCount=0;for(JSONObject u:updates)if(!u.optBoolean("updateBlocked"))updateCount++;
  if(updateCount>0){
   final List<JSONObject> ready=updates;
   Button all=Ui.button(host,"Actualizar todo ("+updateCount+")",false);
   all.setOnClickListener(v->{JSONArray repos=new JSONArray();for(JSONObject u:ready)if(!u.optBoolean("updateBlocked")&&!u.optString("repo").isEmpty())repos.put(u.optString("repo"));host.batchUpdates(repos.toString());});
   actions.addView(all);
  }
  if(ui.inventoryScanning)body.addView(Ui.caption(host,"Revisando tus apps instaladas…"));
  if(!updates.isEmpty()){
   TextView title=Ui.heading(host,"Actualizaciones verificadas");title.setLayoutParams(Ui.wrapTop(16,host));body.addView(title);
   for(JSONObject u:updates)body.addView(updateRow(u));
  }
  if(!saved.isEmpty()){
   TextView title=Ui.heading(host,"APK guardados en Kivo");title.setLayoutParams(Ui.wrapTop(16,host));body.addView(title);
   for(JSONObject a:saved){LinearLayout row=Ui.row(host);row.setLayoutParams(Ui.wrapTop(6,host));TextView name=Ui.body(host,a.optString("name"));name.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(name);Button install=Ui.button(host,"Instalar",true);String repo=a.optString("repo");install.setOnClickListener(v->host.installSaved(repo));row.addView(install);body.addView(row);}
  }
  TextView allTitle=Ui.heading(host,"Instaladas y seguidas");allTitle.setLayoutParams(Ui.wrapTop(16,host));body.addView(allTitle);
  int shown=0;for(int i=0;i<apps.length();i++){JSONObject a=apps.optJSONObject(i);if(a!=null){body.addView(appRow(a));shown++;}}
  if(shown==0)body.addView(Ui.body(host,"Todavía no sigues ninguna app. Abre una ficha y descárgala desde Kivo para seguirla aquí."));
 }
 View updateRow(JSONObject u){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,10);row.setBackgroundColor(Ui.surface());row.setLayoutParams(Ui.wrapTop(8,host));
  ImageView icon=Ui.iconView(host,40);row.addView(icon);Ui.loadInstalledIcon(host,u.optString("package"),icon);
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));texts.setPadding(Ui.dp(host,10),0,0,0);row.addView(texts);
  texts.addView(Ui.body(host,u.optString("name")));
  texts.addView(Ui.caption(host,u.optString("installedVersion")+" → "+u.optString("latestVersion")+(u.optBoolean("updateBlocked")?" · actualización bloqueada":"")));
  String pkg=u.optString("package");
  if(!u.optBoolean("updateBlocked")){Button update=Ui.button(host,"Actualizar",true);update.setOnClickListener(v->{JSONObject e=CatalogModel.entryFor(host,u.optString("repo"));if(e!=null)ui.showDetail(e);});row.addView(update);}
  Button block=Ui.button(host,u.optBoolean("updateBlocked")?"Desbloquear":"Bloquear",false);
  block.setOnClickListener(v->{boolean was=u.optBoolean("updateBlocked");host.setUpdateBlocked(pkg,!was);ui.toast(was?"Actualizaciones desbloqueadas para esta app":"No se actualizará esta app hasta que la desbloquees");refresh();});
  row.addView(block);
  return row;
 }
 View appRow(JSONObject a){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,8);row.setLayoutParams(Ui.wrapTop(4,host));
  ImageView icon=Ui.iconView(host,36);row.addView(icon);if(a.optBoolean("installed"))Ui.loadInstalledIcon(host,a.optString("package"),icon);else Ui.loadIcon(host,a.optString("repo"),icon);
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));texts.setPadding(Ui.dp(host,10),0,0,0);row.addView(texts);
  texts.addView(Ui.body(host,a.optString("name")));
  texts.addView(Ui.caption(host,(a.optBoolean("installed")?"Instalada · "+a.optString("installedVersion"):"No instalada")+(a.optBoolean("updateAvailable")?" · actualización disponible":"")));
  String repo=a.optString("repo");
  row.setOnClickListener(v->{JSONObject e=CatalogModel.entryFor(host,repo);if(e!=null)ui.showDetail(e);});
  return row;
 }
 /** Sentinel (2.6): for apps followed from a signed index, compares the installed
  *  signer against that index's current entry on disk. */
 void computeSentinel(){
  new Thread(()->{
   List<String> alerts=new ArrayList<>();
   try{
    JSONArray tracked=new JSONArray(host.secureSnapshot().getOrDefault("tracked","[]"));
    PackageManager pm=host.getPackageManager();
    int flags=android.os.Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
    for(int i=0;i<tracked.length();i++){
     JSONObject item=tracked.optJSONObject(i);if(item==null)continue;
     String repo=item.optString("repo"),pkg=item.optString("package");if(pkg.isEmpty())continue;
     boolean izzy=repo.startsWith("izzy/");if(!izzy&&!repo.startsWith("fdroid/"))continue;
     JSONObject entry=(izzy?host.izzy.entries:host.fdroid.entries).get(repo);
     String indexSigner="";
     if(entry!=null){JSONArray signers=entry.optJSONArray("signers");if(signers!=null){List<String> list=new ArrayList<>();for(int j=0;j<signers.length();j++)list.add(signers.optString(j));indexSigner=Sentinel.joinSigners(list);}}
     String installedSigner="";try{installedSigner=host.signers(pm.getPackageInfo(pkg,flags));}catch(Exception e){continue;}
     Sentinel.Alert alert=Sentinel.evaluate(true,entry!=null,installedSigner,indexSigner);
     String message=Sentinel.message(alert,item.optString("name",pkg));if(!message.isEmpty())alerts.add(message);
    }
   }catch(Exception ignored){}
   host.runOnUiThread(()->{
    sentinelArea.removeAllViews();
    if(!alerts.isEmpty()){
     TextView title=Ui.heading(host,"Avisos sobre tus apps");title.setTextColor(Ui.warn());sentinelArea.addView(title);
     for(String alert:alerts){TextView t=Ui.body(host,"⚠ "+alert);t.setLayoutParams(Ui.wrapTop(6,host));sentinelArea.addView(t);}
     sentinelArea.addView(Ui.caption(host,"Comprobado contra el último catálogo verificado guardado en tu teléfono."));
    }
   });
  }).start();
 }
}
