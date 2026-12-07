package app.kivo.store;
import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Downloads: live states from the existing download pipeline, with install,
 *  cancel and retry, the Wi-Fi-only switch and clearing finished records. */
final class DownloadsScreen {
 final MainActivity host;final KivoUi ui;final ScrollView view;final LinearLayout body;
 DownloadsScreen(MainActivity host,KivoUi ui){
  this.host=host;this.ui=ui;
  view=new ScrollView(host);view.setBackgroundColor(Ui.bg());
  body=Ui.column(host);Ui.pad(body,host,16);view.addView(body);
 }
 void refresh(){
  if(body==null)return;body.removeAllViews();
  body.addView(Ui.title(host,"Descargas"));
  LinearLayout wifiRow=Ui.row(host);wifiRow.setLayoutParams(Ui.wrapTop(12,host));body.addView(wifiRow);
  TextView wifiLabel=Ui.body(host,"Descargar solo con Wi-Fi");wifiLabel.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));wifiRow.addView(wifiLabel);
  Switch wifi=new Switch(host);wifi.setChecked(host.prefs.getBoolean("wifiOnly",false));wifi.setOnCheckedChangeListener((b,checked)->host.wifiOnly(checked));wifiRow.addView(wifi);
  body.addView(Ui.caption(host,"Con datos móviles, Kivo estima el tamaño antes de descargar en cada ficha."));
  JSONArray downloads=ui.downloadsData;
  if(downloads==null||downloads.length()==0){TextView empty=Ui.body(host,"No hay descargas en curso ni recientes.");empty.setLayoutParams(Ui.wrapTop(14,host));body.addView(empty);return;}
  boolean anyFinished=false;
  for(int i=0;i<downloads.length();i++){JSONObject d=downloads.optJSONObject(i);if(d==null)continue;body.addView(downloadRow(d));String st=d.optString("state");if(st.equals("installed")||st.equals("failed")||st.equals("cancelled"))anyFinished=true;}
  if(anyFinished){Button clear=Ui.button(host,"Limpiar terminadas",false);clear.setLayoutParams(Ui.wrapTop(14,host));clear.setOnClickListener(v->host.clearDownloads());body.addView(clear);}
 }
 View downloadRow(JSONObject d){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,10);row.setBackgroundColor(Ui.surface());row.setLayoutParams(Ui.wrapTop(8,host));
  ImageView icon=Ui.iconView(host,40);row.addView(icon);Ui.loadIcon(host,d.optString("repo"),icon);
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));texts.setPadding(Ui.dp(host,10),0,0,0);row.addView(texts);
  texts.addView(Ui.body(host,d.optString("name")));
  String state=d.optString("state");long total=d.optLong("total"),bytes=d.optLong("bytes");
  String status;
  switch(state){
   case "queued":status="En cola";break;
   case "waiting":status="Esperando red adecuada";break;
   case "downloading":status="Descargando "+(total>0?(bytes*100/Math.max(1,total))+"% · "+Ui.sizeText(bytes)+" de "+Ui.sizeText(total):Ui.sizeText(bytes));break;
   case "ready":status="Lista para instalar";break;
   case "failed":status="Falló: "+d.optString("error");break;
   case "installed":status="Instalada";break;
   default:status=state;
  }
  texts.addView(Ui.caption(host,status));
  if(!d.optString("step").isEmpty())texts.addView(Ui.caption(host,d.optString("step")));
  long id=d.optLong("id");
  if(state.equals("ready")){Button install=Ui.button(host,"Instalar",true);install.setOnClickListener(v->host.installDownload(id));row.addView(install);}
  if(Arrays.asList("queued","waiting","downloading","ready").contains(state)){Button cancel=Ui.button(host,"Cancelar",false);cancel.setOnClickListener(v->host.cancelDownload(id));row.addView(cancel);}
  if(state.equals("failed")){Button retry=Ui.button(host,"Reintentar",true);retry.setOnClickListener(v->host.retryDownload(id));row.addView(retry);}
  String repo=d.optString("repo");
  row.setOnClickListener(v->{JSONObject e=CatalogModel.entryFor(host,repo);if(e!=null)ui.showDetail(e);});
  return row;
 }
}
