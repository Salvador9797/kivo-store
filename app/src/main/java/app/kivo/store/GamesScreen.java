package app.kivo.store;
import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Games: the existing itch.io integration rendered natively — Android and web
 *  feeds, APK-checked games, the user's own downloads and the game detail with
 *  per-asset install. Event payloads match the native layer exactly: feeds and
 *  transfers are JSONArrays, states are plain strings, auth is {connected, login}. */
final class GamesScreen {
 final MainActivity host;final KivoUi ui;final ScrollView view;final LinearLayout body;
 JSONArray feedItems=new JSONArray(),webItems=new JSONArray(),checkedGames=new JSONArray();
 JSONObject auth=new JSONObject();
 String feedState="Pulsa Actualizar para cargar el catálogo de juegos.",webState="Pulsa Actualizar para cargar los juegos web.",scanState="";
 String mode="android";boolean feedLoaded,detailMode;JSONObject currentGame;
 GamesScreen(MainActivity host,KivoUi ui){
  this.host=host;this.ui=ui;
  view=new ScrollView(host);view.setBackgroundColor(Ui.bg());
  body=Ui.column(host);Ui.pad(body,host,16);view.addView(body);
 }
 void onShow(){if(!feedLoaded){feedLoaded=true;host.loadItchFeed(false);host.loadItchFeed(true);host.inspectItchGames();}}
 void refresh(){render();}
 boolean back(){if(detailMode){detailMode=false;currentGame=null;render();return true;}return false;}
 void openDetail(long gameId){
  for(int i=0;i<checkedGames.length();i++){JSONObject g=checkedGames.optJSONObject(i);if(g!=null&&g.optLong("gameId")==gameId){currentGame=g;detailMode=true;render();return;}}
 }
 void onEvent(String type,Object value){
  try{
   switch(type){
    case "itchItems":feedItems=(JSONArray)value;break;
    case "itchWebItems":webItems=(JSONArray)value;break;
    case "itchState":feedState="ready".equals(value)?"Catálogo de juegos cargado.":"loading".equals(value)?"Cargando juegos…":"No se pudo cargar el catálogo de juegos.";break;
    case "itchWebState":webState="ready".equals(value)?"Juegos web cargados.":"loading".equals(value)?"Cargando juegos web…":"No se pudieron cargar los juegos web.";break;
    case "itchApks":checkedGames=(JSONArray)value;break;
    case "itchScanState":scanState=String.valueOf(value);break;
    case "itchAuth":auth=(JSONObject)value;break;
    case "itchTransfers":ui.itchTransfersData=(JSONArray)value;break;
    default:break;
   }
  }catch(Exception ignored){}
  render();
 }
 void render(){
  if(body==null)return;body.removeAllViews();
  if(detailMode&&currentGame!=null){renderDetail();return;}
  body.addView(Ui.title(host,"Juegos"));
  body.addView(Ui.caption(host,"Juegos independientes con APK comprobado antes de instalar, igual que las apps."));
  LinearLayout account=Ui.row(host);account.setLayoutParams(Ui.wrapTop(12,host));body.addView(account);
  if(auth.optBoolean("connected")){
   TextView who=Ui.body(host,"Tu biblioteca de juegos está conectada"+(auth.optString("login").isEmpty()?"":": "+auth.optString("login")));who.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));account.addView(who);
   Button out=Ui.button(host,"Desconectar",false);out.setOnClickListener(v->host.disconnectItch());account.addView(out);
  } else {
   TextView who=Ui.body(host,"Conecta tu biblioteca para instalar los juegos que ya son tuyos.");who.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));account.addView(who);
   Button in=Ui.button(host,"Conectar",true);in.setOnClickListener(v->host.connectItch());account.addView(in);
  }
  LinearLayout modes=Ui.row(host);modes.setLayoutParams(Ui.wrapTop(12,host));body.addView(modes);
  for(String[] m:new String[][]{{"android","Para Android"},{"web","Para jugar en el navegador"},{"checked","Con APK comprobado"}}){Button chip=Ui.chip(host,m[1],m[0].equals(mode));chip.setOnClickListener(v->{mode=m[0];render();});modes.addView(chip);}
  Button refresh=Ui.button(host,"Actualizar",false);refresh.setLayoutParams(Ui.wrapTop(8,host));
  refresh.setOnClickListener(v->{if(mode.equals("web"))host.loadItchFeed(true);else if(mode.equals("checked"))host.inspectItchGames();else host.loadItchFeed(false);});body.addView(refresh);
  if(mode.equals("checked")){
   body.addView(Ui.caption(host,scanState.equals("loading")?"Comprobando APK de los juegos destacados…":scanState.equals("ready")?"Comprobación terminada.":scanState.equals("partial")?"Comprobación terminada con algunos errores.":scanState.equals("error")?"La comprobación falló: conecta tu biblioteca y reintenta.":""));
   if(checkedGames.length()==0)body.addView(Ui.body(host,"Aún no hay juegos con APK comprobado en esta pasada."));
   for(int i=0;i<checkedGames.length();i++){JSONObject g=checkedGames.optJSONObject(i);if(g!=null)body.addView(gameRow(g,true));}
  } else {
   JSONArray items=mode.equals("web")?webItems:feedItems;
   body.addView(Ui.caption(host,mode.equals("web")?webState:feedState));
   for(int i=0;i<items.length();i++){JSONObject g=items.optJSONObject(i);if(g!=null)body.addView(gameRow(g,false));}
  }
  JSONArray transfers=ui.itchTransfersData;
  if(transfers!=null&&transfers.length()>0){
   TextView title=Ui.heading(host,"Tus descargas de juegos");title.setLayoutParams(Ui.wrapTop(18,host));body.addView(title);
   for(int i=0;i<transfers.length();i++){JSONObject t=transfers.optJSONObject(i);if(t!=null)body.addView(transferRow(t));}
  }
 }
 View gameRow(JSONObject g,boolean checked){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,10);row.setBackgroundColor(Ui.surface());row.setLayoutParams(Ui.wrapTop(8,host));
  ImageView cover=Ui.iconView(host,52);row.addView(cover);Ui.loadItchImage(host,g.optInt("index"),"feed",cover);
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));texts.setPadding(Ui.dp(host,10),0,0,0);row.addView(texts);
  texts.addView(Ui.body(host,checked?g.optString("name"):g.optString("plainTitle")));
  if(checked){JSONArray assets=g.optJSONArray("assets");long total=0;if(assets!=null)for(int i=0;i<assets.length();i++)total+=assets.optJSONObject(i).optLong("size");texts.addView(Ui.caption(host,(assets==null?0:assets.length())+" APK · "+Ui.sizeText(total)));}
  int index=g.optInt("index");long gameId=g.optLong("gameId");
  row.setOnClickListener(v->{if(checked){currentGame=g;detailMode=true;render();}else if(mode.equals("web"))host.itchOpenWeb(index);else host.itchOpen(index);});
  return row;
 }
 View transferRow(JSONObject t){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,10);row.setBackgroundColor(Ui.surface());row.setLayoutParams(Ui.wrapTop(8,host));
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(texts);
  texts.addView(Ui.body(host,t.optString("name")));
  String state=t.optString("state");long total=t.optLong("total"),bytes=t.optLong("bytes");
  String label=state.equals("ready")?"Descargado · listo para instalar":state.equals("downloading")?"Descargando "+(total>0?(bytes*100/Math.max(1,total))+"%":""):state.equals("verifying")?"Comprobando el archivo…":state.equals("failed")?"La descarga falló; vuelve a abrir el juego para reintentar":state.equals("cancelled")?"Descarga cancelada":state;
  texts.addView(Ui.caption(host,label+(total>0?" · "+Ui.sizeText(total):"")));
  long gameId=t.optLong("gameId"),assetId=t.optLong("assetId");
  if(state.equals("ready")){Button install=Ui.button(host,"Instalar",true);install.setOnClickListener(v->host.installItchDownload(gameId));row.addView(install);}
  if(state.equals("downloading")||state.equals("verifying")||state.equals("queued")){Button cancel=Ui.button(host,"Cancelar",false);cancel.setOnClickListener(v->host.cancelItchDownload(assetId));row.addView(cancel);}
  return row;
 }
 void renderDetail(){
  JSONObject g=currentGame;
  Button back=Ui.button(host,"← Volver a Juegos",false);back.setOnClickListener(v->{detailMode=false;currentGame=null;render();});body.addView(back);
  TextView title=Ui.title(host,g.optString("name"));title.setLayoutParams(Ui.wrapTop(12,host));body.addView(title);
  if(!g.optString("description").isEmpty())body.addView(Ui.body(host,g.optString("description")));
  Button page=Ui.button(host,"Ver la página del juego",false);page.setLayoutParams(Ui.wrapTop(10,host));String link=g.optString("link");page.setOnClickListener(v->{try{host.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(link)));}catch(Exception ignored){}});body.addView(page);
  JSONArray assets=g.optJSONArray("assets");
  TextView assetsTitle=Ui.heading(host,"Archivos para Android");assetsTitle.setLayoutParams(Ui.wrapTop(16,host));body.addView(assetsTitle);
  if(assets==null||assets.length()==0){body.addView(Ui.body(host,"Este juego no ofrece un APK para este teléfono."));return;}
  long gameId=g.optLong("gameId");
  for(int i=0;i<assets.length();i++){JSONObject a=assets.optJSONObject(i);if(a==null)continue;LinearLayout row=Ui.row(host);row.setLayoutParams(Ui.wrapTop(6,host));TextView name=Ui.body(host,a.optString("name")+" · "+Ui.sizeText(a.optLong("size")));name.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(name);long assetId=a.optLong("id");Button install=Ui.button(host,"Descargar e instalar",true);install.setOnClickListener(v->host.downloadItchGame(gameId,assetId));row.addView(install);body.addView(row);}
 }
}
