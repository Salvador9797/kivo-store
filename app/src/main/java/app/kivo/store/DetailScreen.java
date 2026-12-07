package app.kivo.store;
import android.content.pm.*;import android.text.TextUtils;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** App detail: one download action with the right APK, plain-language facts,
 *  permissions with a traffic light (2.4), new-permission warnings on update (2.5),
 *  the no-digest warning (2.1), version history with rollback guidance (4.6),
 *  data estimate before downloading (4.8) and verified-install reviews. */
final class DetailScreen {
 final MainActivity host;final KivoUi ui;
 JSONObject entry;String repo="";LinearLayout actionArea,permissionArea,reviewArea,translationArea,historyArea;
 DetailScreen(MainActivity host,KivoUi ui){this.host=host;this.ui=ui;}
 View build(JSONObject value){
  entry=value;repo=value.optString("repo");
  ScrollView scroll=new ScrollView(host);scroll.setBackgroundColor(Ui.bg());
  LinearLayout col=Ui.column(host);Ui.pad(col,host,16);scroll.addView(col);
  Button back=Ui.button(host,"← Volver",false);back.setOnClickListener(v->ui.closeDetail());col.addView(back);
  LinearLayout head=Ui.row(host);head.setLayoutParams(Ui.wrapTop(12,host));col.addView(head);
  ImageView icon=Ui.iconView(host,64);head.addView(icon);Ui.loadIcon(host,repo,icon);
  LinearLayout titles=Ui.column(host);titles.setPadding(Ui.dp(host,12),0,0,0);head.addView(titles);
  SearchEngine.App app=CatalogModel.toApp(entry);
  titles.addView(Ui.title(host,app.name));
  StringBuilder meta=new StringBuilder();
  if(!app.version.isEmpty())meta.append("Versión ").append(app.version);
  SearchEngine.Asset recommended=SearchEngine.recommended(app,Arrays.asList(android.os.Build.SUPPORTED_ABIS),android.os.Build.VERSION.SDK_INT);
  if(recommended!=null&&recommended.size>0){if(meta.length()>0)meta.append(" · ");meta.append(Ui.sizeText(recommended.size));}
  if(!app.license.isEmpty()){if(meta.length()>0)meta.append(" · ");meta.append("Licencia ").append(app.license);}
  String publisher=CatalogModel.publicPublisher(entry);if(!publisher.isEmpty()){if(meta.length()>0)meta.append(" · ");meta.append(publisher);}
  if(meta.length()>0)titles.addView(Ui.caption(host,meta.toString()));
  actionArea=Ui.column(host);actionArea.setLayoutParams(Ui.wrapTop(14,host));col.addView(actionArea);
  // Plain-language facts (declared data only, source-neutral wording)
  SearchEngine.Facts facts=SearchEngine.declaredFacts(app);
  TextView factsTitle=Ui.heading(host,"Lo que declara esta app");factsTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(factsTitle);
  col.addView(Ui.body(host,"Sin conexión: "+facts.offline+" · Sin cuenta: "+facts.account));
  col.addView(Ui.body(host,"Anuncios: "+facts.ads+" · Seguimiento: "+facts.tracking));
  col.addView(Ui.caption(host,"Datos declarados en su ficha y en el catálogo verificado; no es una prueba de funcionamiento."));
  // Description + translation
  String description=!app.longDescription.isEmpty()?app.longDescription:app.description;
  if(!description.isEmpty()){
   TextView descTitle=Ui.heading(host,"Descripción");descTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(descTitle);
   TextView desc=Ui.body(host,description);desc.setMaxLines(14);desc.setEllipsize(TextUtils.TruncateAt.END);col.addView(desc);
   Button more=Ui.button(host,"Leer completa",false);more.setOnClickListener(v->{desc.setMaxLines(Integer.MAX_VALUE);more.setVisibility(View.GONE);});col.addView(more);
   Button translate=Ui.button(host,"Traducir al español",false);translate.setLayoutParams(Ui.wrapTop(8,host));translate.setOnClickListener(v->host.translate(repo));col.addView(translate);
   translationArea=Ui.column(host);col.addView(translationArea);
  }
  // Screenshots (catalogue media, hash-verified by the existing pipeline)
  JSONArray shots=entry.optJSONArray("screenshots");
  if(shots!=null&&shots.length()>0){
   TextView shotsTitle=Ui.heading(host,"Capturas");shotsTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(shotsTitle);
   HorizontalScrollView strip=new HorizontalScrollView(host);LinearLayout stripRow=Ui.row(host);strip.addView(stripRow);col.addView(strip);
   for(int i=0;i<shots.length();i++){final int index=i;ImageView shot=new ImageView(host);shot.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(host,150),Ui.dp(host,300)));shot.setScaleType(ImageView.ScaleType.FIT_CENTER);Ui.loadMedia(host,repo,index,shot);shot.setOnClickListener(v->host.showScreenshots(repo,index));stripRow.addView(shot);}
  }
  // Permissions (2.4)
  TextView permTitle=Ui.heading(host,"Permisos que pide");permTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(permTitle);
  permissionArea=Ui.column(host);col.addView(permissionArea);
  // History (4.6)
  TextView historyTitle=Ui.heading(host,"Versiones");historyTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(historyTitle);
  historyArea=Ui.column(host);col.addView(historyArea);buildHistory();
  // Reviews
  TextView reviewTitle=Ui.heading(host,"Reseñas verificadas");reviewTitle.setLayoutParams(Ui.wrapTop(18,host));col.addView(reviewTitle);
  col.addView(Ui.caption(host,"Aquí solo opina quien instaló la app desde Kivo con la firma comprobada."));
  reviewArea=Ui.column(host);col.addView(reviewArea);
  if(!repo.startsWith("fdroid/")&&!repo.startsWith("izzy/")&&!repo.startsWith("itch/")){
   Button hide=Ui.button(host,"Ocultar de mi catálogo",false);hide.setLayoutParams(Ui.wrapTop(20,host));hide.setOnClickListener(v->{host.remove(repo);ui.closeDetail();});col.addView(hide);
  }
  refreshDynamic();
  return scroll;
 }
 void refreshEntry(){JSONObject fresh=CatalogModel.entryFor(host,repo);if(fresh!=null&&fresh!=entry){entry=fresh;View parent=(View)ui.detailLayer.getChildAt(0);ui.detailLayer.removeAllViews();ui.detailLayer.addView(build(fresh));}}
 void refreshDynamic(){if(entry==null)return;buildAction();buildPermissions();buildReviews();buildTranslation();}
 // ---------- action area ----------
 JSONObject assetById(long id){JSONArray assets=entry.optJSONArray("assets");if(assets!=null)for(int i=0;i<assets.length();i++){JSONObject a=assets.optJSONObject(i);if(a!=null&&a.optLong("id")==id)return a;}return null;}
 JSONObject downloadForRepo(){for(int i=0;i<ui.downloadsData.length();i++){JSONObject d=ui.downloadsData.optJSONObject(i);if(d!=null&&d.optString("repo").equals(repo))return d;}return null;}
 void buildAction(){
  if(actionArea==null)return;actionArea.removeAllViews();
  JSONObject verified=ui.verifiedByRepo.get(repo);
  if(verified!=null)actionArea.addView(Ui.caption(host,"Instalación comprobada por Kivo: "+verified.optString("version")+" · huella "+(verified.optBoolean("hashFromPublisher")?"publicada por el autor":"guardada en la primera instalación verificada")));
  JSONObject download=downloadForRepo();
  if(download!=null){
   String state=download.optString("state");
   if(Arrays.asList("queued","waiting","downloading").contains(state)){
    long total=download.optLong("total"),bytes=download.optLong("bytes");
    actionArea.addView(Ui.body(host,"Descargando… "+(total>0?(bytes*100/Math.max(1,total))+"% ("+Ui.sizeText(bytes)+" de "+Ui.sizeText(total)+")":Ui.sizeText(bytes))));
    if(!download.optString("error").isEmpty())actionArea.addView(Ui.caption(host,download.optString("error")));
    Button cancel=Ui.button(host,"Cancelar descarga",false);long id=download.optLong("id");cancel.setOnClickListener(v->host.cancelDownload(id));actionArea.addView(cancel);return;
   }
   if(state.equals("ready")&&!download.optBoolean("installed")){
    Button install=Ui.button(host,"Instalar ahora",true);long id=download.optLong("id");install.setOnClickListener(v->host.installDownload(id));actionArea.addView(install);
    Button cancel=Ui.button(host,"Cancelar",false);cancel.setOnClickListener(v->host.cancelDownload(id));actionArea.addView(cancel);return;
   }
   if(state.equals("failed")){
    actionArea.addView(Ui.body(host,"La descarga falló: "+download.optString("error")));
    Button retry=Ui.button(host,"Reintentar",true);long id=download.optLong("id");retry.setOnClickListener(v->host.retryDownload(id));actionArea.addView(retry);return;
   }
  }
  JSONObject inspection=ui.inspections.get(repo);
  String pkg=entry.optString("package");if(pkg.isEmpty()&&inspection!=null)pkg=inspection.optString("package");
  JSONObject row=pkg.isEmpty()?null:CatalogModel.installedRow(host,pkg);
  boolean installed=(inspection!=null&&inspection.optBoolean("nativeInstalled"))||(row!=null&&row.optBoolean("installed"));
  boolean updateAvailable=(inspection!=null&&inspection.optBoolean("updateAvailable"))||(row!=null&&row.optBoolean("updateAvailable"));
  long bestId=host.bestAsset(entry.optJSONArray("assets"));
  if(installed&&updateAvailable&&bestId>0){
   Button update=Ui.button(host,"Actualizar"+(entry.optString("version").isEmpty()?"":" a "+entry.optString("version")),true);
   update.setOnClickListener(v->confirmDownload(bestId,true));actionArea.addView(update);
  } else if(installed){
   actionArea.addView(Ui.body(host,"Ya la tienes instalada"+(row!=null&&!row.optString("installedVersion").isEmpty()?": "+row.optString("installedVersion"):"")+"."));
   LinearLayout rowButtons=Ui.row(host);actionArea.addView(rowButtons);
   final String pkgFinal=pkg;
   Button open=Ui.button(host,"Abrir",true);open.setOnClickListener(v->host.openInstalled(pkgFinal));rowButtons.addView(open);
   Button uninstall=Ui.button(host,"Desinstalar",false);uninstall.setOnClickListener(v->host.uninstallInstalled(pkgFinal));rowButtons.addView(uninstall);
   if(row!=null&&row.optBoolean("fileReady")){Button saved=Ui.button(host,"Instalar el APK guardado",false);saved.setOnClickListener(v->host.installSaved(repo));actionArea.addView(saved);}
  } else if(entry.optBoolean("indexed")){
   actionArea.addView(Ui.body(host,"Todavía no se ha comprobado si esta app publica un APK válido para tu teléfono."));
   Button check=Ui.button(host,"Comprobar ahora",true);check.setOnClickListener(v->{host.resolve(repo);ui.toast("Comprobando la ficha…");});actionArea.addView(check);
   String error=ui.resolveErrors.containsKey(repo)?ui.resolveErrors.get(repo).optString("message"):"";
   if(!error.isEmpty())actionArea.addView(Ui.caption(host,error));
  } else if(bestId>0&&entry.optBoolean("available",true)){
   Button get=Ui.button(host,"Descargar e instalar",true);get.setOnClickListener(v->confirmDownload(bestId,false));actionArea.addView(get);
  } else {
   actionArea.addView(Ui.body(host,"Esta app no ofrece ahora un APK compatible con tu teléfono."));
  }
  if(inspection!=null&&!inspection.optString("notice").isEmpty())actionArea.addView(Ui.caption(host,inspection.optString("notice")));
 }
 /** Confirmation dialog: size + data estimate (4.8), no-digest warning (2.1), new permissions (2.5). */
 void confirmDownload(long assetId,boolean update){
  JSONObject asset=assetById(assetId);if(asset==null)return;
  StringBuilder message=new StringBuilder();
  long size=asset.optLong("size");
  if(size>0)message.append("Tamaño: ").append(Ui.sizeText(size)).append(" de tu paquete de datos.\n");
  if(host.prefs.getBoolean("wifiOnly",false))message.append("Tus descargas están limitadas a Wi-Fi.\n");
  boolean signedIndex=repo.startsWith("fdroid/")||repo.startsWith("izzy/");
  if(!signedIndex&&asset.optString("digest").isEmpty()){
   boolean pinned=!host.prefGet("hash:"+repo).isEmpty();
   message.append(pinned?"Este archivo no trae huella publicada por el autor; se comparará con la huella guardada de tu primera instalación verificada.\n":"Este archivo no trae huella publicada por el autor: la comprobación se apoya en la conexión segura y en la identidad inspeccionada. La huella de esta instalación quedará guardada para las próximas.\n");
  }
  if(update){
   List<String> fresh=newPermissions(assetId);
   if(fresh!=null&&!fresh.isEmpty()){message.append("\nEsta actualización pide ").append(fresh.size()).append(fresh.size()==1?" permiso nuevo:\n":" permisos nuevos:\n");for(String p:fresh)message.append("• ").append(PermissionInfo.explain(p).text).append(" (").append(PermissionInfo.levelName(PermissionInfo.explain(p).level).toLowerCase(Locale.ROOT)).append(")\n");}
   else if(fresh!=null)message.append("\nEsta actualización no pide permisos nuevos.\n");
  }
  new android.app.AlertDialog.Builder(host).setTitle(update?"Actualizar "+entry.optString("name"):"Descargar "+entry.optString("name"))
   .setMessage(message.toString().trim()).setPositiveButton(update?"Actualizar":"Descargar",(d,w)->host.download(repo,assetId)).setNegativeButton("Cancelar",null).show();
 }
 /** Candidate permissions minus the installed app's; null when either side is unknown. */
 List<String> newPermissions(long assetId){
  List<String> candidate=candidatePermissions(assetId);String pkg=entry.optString("package");
  if(candidate==null||pkg.isEmpty())return null;
  try{PackageInfo info=host.getPackageManager().getPackageInfo(pkg,PackageManager.GET_PERMISSIONS);List<String> installed=info.requestedPermissions==null?Collections.emptyList():Arrays.asList(info.requestedPermissions);return PermissionInfo.newPermissions(installed,candidate);}catch(Exception e){return null;}
 }
 List<String> candidatePermissions(long assetId){
  JSONObject asset=assetById(assetId);JSONArray perms=asset==null?null:asset.optJSONArray("permissions");
  if(perms==null)perms=entry.optJSONArray("permissions");
  if(perms==null)return null;List<String> out=new ArrayList<>();for(int i=0;i<perms.length();i++)out.add(perms.optString(i));return out;
 }
 // ---------- permissions (2.4) ----------
 void buildPermissions(){
  if(permissionArea==null)return;permissionArea.removeAllViews();
  long bestId=host.bestAsset(entry.optJSONArray("assets"));
  List<String> perms=bestId>0?candidatePermissions(bestId):candidatePermissions(-1);
  if(perms==null){permissionArea.addView(Ui.caption(host,"Se leen del propio archivo al comprobar la ficha; si aún no constan, Kivo los verificará antes de instalar."));return;}
  if(perms.isEmpty()){permissionArea.addView(Ui.body(host,"No pide ningún permiso especial."));return;}
  int worst=PermissionInfo.worstLevel(perms);
  TextView summary=Ui.body(host,"Nivel general: "+PermissionInfo.levelName(worst));summary.setTextColor(worst>=2?Ui.danger():worst==1?Ui.warn():Ui.ok());permissionArea.addView(summary);
  for(String p:perms){PermissionInfo.Info info=PermissionInfo.explain(p);LinearLayout row=Ui.row(host);TextView dot=Ui.text(host,"● ",13,info.level>=2?Ui.danger():info.level==1?Ui.warn():Ui.ok());row.addView(dot);row.addView(Ui.body(host,info.text));row.addView(Ui.caption(host,"  · "+PermissionInfo.levelName(info.level)));permissionArea.addView(row);}
 }
 // ---------- history (4.6) ----------
 void buildHistory(){
  if(historyArea==null)return;historyArea.removeAllViews();
  String pkg=entry.optString("package");long installedCode=0;
  if(!pkg.isEmpty())try{installedCode=MainActivity.code(host.getPackageManager().getPackageInfo(pkg,0));}catch(Exception ignored){}
  JSONArray history=entry.optJSONArray("history");
  if(history!=null&&history.length()>0){
   historyArea.addView(Ui.caption(host,"Versiones anteriores del catálogo verificado. Android no permite instalar una versión anterior encima de la actual: para volver atrás hay que desinstalar primero (se pierden los datos de la app)."));
   for(int i=0;i<history.length();i++){
    JSONObject h=history.optJSONObject(i);if(h==null)continue;JSONArray assets=h.optJSONArray("assets");if(assets==null||assets.length()==0)continue;
    JSONObject asset=assets.optJSONObject(0);long assetId=asset.optLong("id");long code=h.optLong("versionCode");
    LinearLayout row=Ui.row(host);row.setLayoutParams(Ui.wrapTop(6,host));
    TextView label=Ui.body(host,"v"+h.optString("version")+(h.optString("date").isEmpty()?"":" · "+h.optString("date"))+(asset.optLong("size")>0?" · "+Ui.sizeText(asset.optLong("size")):""));
    label.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(label);
    final long installedCodeCopy=installedCode;final long codeCopy=code;final long assetIdCopy=assetId;
    Button install=Ui.button(host,installedCode>code?"Volver a esta versión":"Instalar",false);
    install.setOnClickListener(v->{if(installedCodeCopy>codeCopy)rollbackDialog(pkg);else host.download(repo,assetIdCopy);});
    row.addView(install);historyArea.addView(row);
   }
   return;
  }
  if(repo.startsWith("fdroid/")||repo.startsWith("izzy/")){historyArea.addView(Ui.caption(host,"El catálogo guardado solo trae la versión más reciente de esta app."));return;}
  Button load=Ui.button(host,"Ver versiones anteriores",false);
  load.setOnClickListener(v->{load.setEnabled(false);load.setText("Consultando…");host.searches.execute(()->{try{JSONArray releases=host.get("repos/"+repo+"/releases?per_page=30").getJSONArray("items");host.runOnUiThread(()->showGithubHistory(releases));}catch(Exception e){host.runOnUiThread(()->{load.setText("No se pudo consultar el historial");});}});});
  historyArea.addView(load);
 }
 void showGithubHistory(JSONArray releases){
  historyArea.removeAllViews();
  String pkg=entry.optString("package");long installedCode=0;
  if(!pkg.isEmpty())try{installedCode=MainActivity.code(host.getPackageManager().getPackageInfo(pkg,0));}catch(Exception ignored){}
  final long installedCodeCopy=installedCode;
  historyArea.addView(Ui.caption(host,"Publicaciones anteriores del autor. Android no permite instalar una versión anterior encima de la actual: para volver atrás hay que desinstalar primero (se pierden los datos de la app)."));
  int shown=0;
  for(int i=0;i<releases.length();i++){
   JSONObject release=releases.optJSONObject(i);if(release==null)continue;JSONArray assets=release.optJSONArray("assets");if(assets==null)continue;
   JSONArray apks=new JSONArray();for(int j=0;j<assets.length();j++){JSONObject a=assets.optJSONObject(j);if(a!=null&&a.optString("name").toLowerCase(Locale.ROOT).endsWith(".apk")&&a.optLong("size")<500L*1024*1024){JSONObject v=new JSONObject();try{v.put("id",a.getLong("id"));v.put("name",a.getString("name"));v.put("size",a.optLong("size"));v.put("digest",a.optString("digest"));}catch(Exception ignored){}apks.put(v);}}
   if(apks.length()==0)continue;shown++;
   long bestId=host.bestAsset(apks);JSONObject chosen=null;for(int j=0;j<apks.length();j++)if(apks.optJSONObject(j).optLong("id")==bestId)chosen=apks.optJSONObject(j);
   LinearLayout row=Ui.row(host);row.setLayoutParams(Ui.wrapTop(6,host));
   TextView label=Ui.body(host,release.optString("tag_name")+(release.optString("published_at").isEmpty()?"":" · "+release.optString("published_at").substring(0,Math.min(10,release.optString("published_at").length())))+(chosen!=null&&chosen.optLong("size")>0?" · "+Ui.sizeText(chosen.optLong("size")):""));
   label.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(label);
   final JSONObject releaseCopy=release;final long chosenId=bestId;
   Button install=Ui.button(host,"Instalar esta versión",false);
   install.setOnClickListener(v->{if(installedCodeCopy>0)rollbackDialog(pkg);else host.downloadGithubRelease(repo,releaseCopy,chosenId);});
   row.addView(install);historyArea.addView(row);
   if(shown>=15)break;
  }
  if(shown==0)historyArea.addView(Ui.body(host,"No hay publicaciones anteriores con APK."));
 }
 void rollbackDialog(String pkg){
  new android.app.AlertDialog.Builder(host).setTitle("Volver a una versión anterior")
   .setMessage("Android no permite instalar una versión anterior encima de la actual. El camino es: desinstalar la app (se pierden sus datos y ajustes) y después instalar aquí la versión anterior. ¿Quieres desinstalarla ahora?")
   .setPositiveButton("Desinstalar",(d,w)->host.uninstallInstalled(pkg)).setNegativeButton("Cancelar",null).show();
 }
 // ---------- reviews + translation ----------
 void buildReviews(){
  if(reviewArea==null)return;reviewArea.removeAllViews();
  JSONObject data=ui.communityData.get(repo),eligibility=ui.eligibilityData.get(repo);
  if(data!=null&&data.optInt("count")>0){
   reviewArea.addView(Ui.body(host,"★ "+String.format(Locale.US,"%.1f",data.optDouble("average"))+" · "+data.optInt("count")+" reseñas de instalaciones verificadas"));
   JSONArray reviews=data.optJSONArray("reviews");if(reviews!=null)for(int i=0;i<Math.min(10,reviews.length());i++){JSONObject r=reviews.optJSONObject(i);if(r==null)continue;StringBuilder starRow=new StringBuilder();for(int s=0;s<Math.max(1,r.optInt("rating"));s++)starRow.append("★");reviewArea.addView(Ui.body(host,starRow.toString()+" "+r.optString("login")));if(!r.optString("text").isEmpty())reviewArea.addView(Ui.caption(host,r.optString("text")));}
  } else if(data!=null)reviewArea.addView(Ui.caption(host,"Todavía no hay reseñas verificadas de esta app."));
  if(eligibility!=null&&!eligibility.optBoolean("eligible")&&!eligibility.optString("reason").isEmpty())reviewArea.addView(Ui.caption(host,eligibility.optString("reason")));
  JSONObject post=ui.reviewPosts.get(repo);
  if(post!=null&&post.optString("state").equals("error"))reviewArea.addView(Ui.caption(host,"No se publicó: "+post.optString("error")));
  if(post!=null&&post.optString("state").equals("published"))reviewArea.addView(Ui.caption(host,"Tu reseña está publicada."));
  LinearLayout form=Ui.column(host);form.setLayoutParams(Ui.wrapTop(10,host));reviewArea.addView(form);
  RatingBar stars=new RatingBar(host);stars.setNumStars(5);stars.setStepSize(1);
  try{JSONObject draft=new JSONObject(host.prefs.getString("reviewDraft:"+repo,"{}"));stars.setRating(draft.optInt("rating",0));}catch(Exception ignored){}
  form.addView(stars);
  EditText text=new EditText(host);text.setHint("Tu opinión (opcional)");text.setTextColor(Ui.text());text.setHintTextColor(Ui.muted());text.setMinLines(2);
  try{text.setText(new JSONObject(host.prefs.getString("reviewDraft:"+repo,"{}")).optString("text",""));}catch(Exception ignored){}
  form.addView(text);
  Button publish=Ui.button(host,"Publicar reseña",true);
  publish.setOnClickListener(v->{int rating=Math.round(stars.getRating());String body=text.getText().toString().trim();try{host.prefs.edit().putString("reviewDraft:"+repo,new JSONObject().put("rating",rating).put("text",body).toString()).apply();}catch(Exception ignored){}host.communityWrite(repo,rating,body);});
  form.addView(publish);
 }
 void buildTranslation(){
  if(translationArea==null)return;translationArea.removeAllViews();
  JSONObject t=ui.translations.get(repo);if(t==null)return;
  if(t.optBoolean("busy")){translationArea.addView(Ui.caption(host,"Traduciendo…"));return;}
  if(!t.optString("error").isEmpty()){translationArea.addView(Ui.caption(host,t.optString("error")));return;}
  if(!t.optString("text").isEmpty()){TextView title=Ui.heading(host,"Traducción al español");title.setLayoutParams(Ui.wrapTop(10,host));translationArea.addView(title);translationArea.addView(Ui.body(host,t.optString("text")));if(!t.optString("note").isEmpty())translationArea.addView(Ui.caption(host,t.optString("note")));}
 }
}
