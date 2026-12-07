package app.kivo.store;
import android.content.*;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Settings: account (only needed for reviews), appearance, downloads, the
 *  backup export/import (4.5), the new-phone kit (4.9), catalogue sync and the
 *  positioning texts (5.3) in "Acerca de". */
final class SettingsScreen {
 final MainActivity host;final KivoUi ui;final ScrollView view;final LinearLayout body;
 SettingsScreen(MainActivity host,KivoUi ui){
  this.host=host;this.ui=ui;
  view=new ScrollView(host);view.setBackgroundColor(Ui.bg());
  body=Ui.column(host);Ui.pad(body,host,16);view.addView(body);
 }
 void refresh(){
  if(body==null)return;body.removeAllViews();
  body.addView(Ui.title(host,"Ajustes"));
  // Account — optional, only for verified reviews
  TextView accountTitle=Ui.heading(host,"Cuenta para reseñas");accountTitle.setLayoutParams(Ui.wrapTop(16,host));body.addView(accountTitle);
  JSONObject auth=ui.authState;
  if(auth.optBoolean("connected")){
   body.addView(Ui.body(host,"Sesión iniciada como "+auth.optString("login")+"."));
   body.addView(Ui.caption(host,auth.optBoolean("canReview")?"Puedes publicar reseñas de las apps que instalaste desde Kivo.":"Las reseñas se activan cuando una instalación queda verificada."));
   Button out=Ui.button(host,"Cerrar sesión",false);out.setLayoutParams(Ui.wrapTop(8,host));out.setOnClickListener(v->host.logout());body.addView(out);
  } else {
   body.addView(Ui.body(host,"No necesitas cuenta para buscar, descargar ni actualizar. La cuenta solo sirve para publicar reseñas verificadas."));
   body.addView(Ui.caption(host,"Al conectar se te pedirá permiso para publicar tus reseñas en un registro público a tu nombre; nada más se comparte."));
   Button in=Ui.button(host,"Conectar cuenta",true);in.setLayoutParams(Ui.wrapTop(8,host));in.setOnClickListener(v->host.login());body.addView(in);
  }
  if(!ui.communityState.optBoolean("configured")){
   Button connect=Ui.button(host,"Activar el registro de reseñas",false);connect.setLayoutParams(Ui.wrapTop(8,host));connect.setOnClickListener(v->host.communitySetup());body.addView(connect);
  }
  // Appearance
  TextView lookTitle=Ui.heading(host,"Apariencia");lookTitle.setLayoutParams(Ui.wrapTop(20,host));body.addView(lookTitle);
  String mode=host.prefs.getString("themeMode","system");
  LinearLayout themeRow=Ui.row(host);body.addView(themeRow);
  for(String[] t:new String[][]{{"system","Sistema"},{"light","Claro"},{"dark","Oscuro"}}){
   Button chip=Ui.chip(host,t[1],t[0].equals(mode));
   chip.setOnClickListener(v->{host.prefs.edit().putString("themeMode",t[0]).apply();boolean dark=t[0].equals("dark")||t[0].equals("system")&&(host.getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;host.theme(dark);refresh();});
   themeRow.addView(chip);
  }
  body.addView(Ui.caption(host,"Tamaño del texto"));
  LinearLayout sizeRow=Ui.row(host);body.addView(sizeRow);
  int scale=host.prefs.getInt("textScale",100);
  for(int value:new int[]{90,100,110,120,130}){Button chip=Ui.chip(host,value+"%",value==scale);chip.setOnClickListener(v->{host.prefs.edit().putInt("textScale",value).apply();host.textScale(value);refresh();});sizeRow.addView(chip);}
  body.addView(switchRow("Contraste alto","contrast"));
  body.addView(switchRow("Reducir movimiento","reduceMotion"));
  // Downloads
  TextView downloadsTitle=Ui.heading(host,"Descargas");downloadsTitle.setLayoutParams(Ui.wrapTop(20,host));body.addView(downloadsTitle);
  body.addView(switchRow("Descargar solo con Wi-Fi","wifiOnly"));
  Button sync=Ui.button(host,"Actualizar los catálogos ahora",false);sync.setLayoutParams(Ui.wrapTop(10,host));
  sync.setOnClickListener(v->{host.refresh();host.fdroid.sync();host.izzy.sync();ui.toast("Actualizando catálogos…");});body.addView(sync);
  // Backup (4.5)
  TextView backupTitle=Ui.heading(host,"Tu lista y tu configuración");backupTitle.setLayoutParams(Ui.wrapTop(20,host));body.addView(backupTitle);
  body.addView(Ui.caption(host,"La copia guarda las apps que sigues, tus bloqueos de actualización y tus ajustes. No incluye cuentas ni contraseñas."));
  LinearLayout backupRow=Ui.row(host);backupRow.setLayoutParams(Ui.wrapTop(8,host));body.addView(backupRow);
  Button export=Ui.button(host,"Exportar copia",true);export.setOnClickListener(v->host.startExportBackup());backupRow.addView(export);
  Button importButton=Ui.button(host,"Importar copia",false);importButton.setOnClickListener(v->host.startImportBackup());backupRow.addView(importButton);
  // New-phone kit (4.9)
  TextView kitTitle=Ui.heading(host,"Teléfono nuevo");kitTitle.setLayoutParams(Ui.wrapTop(20,host));body.addView(kitTitle);
  body.addView(Ui.body(host,"Un paquete de apps esenciales para estrenar teléfono: ábrelo, instala las que quieras y comparte la lista con quien la necesite."));
  LinearLayout kitRow=Ui.row(host);kitRow.setLayoutParams(Ui.wrapTop(8,host));body.addView(kitRow);
  Button openKit=Ui.button(host,"Ver el kit",true);openKit.setOnClickListener(v->ui.showCollection("kit"));kitRow.addView(openKit);
  Button shareKit=Ui.button(host,"Compartir la lista",false);shareKit.setOnClickListener(v->shareKit());kitRow.addView(shareKit);
  // About (5.3)
  TextView aboutTitle=Ui.heading(host,"Acerca de Kivo");aboutTitle.setLayoutParams(Ui.wrapTop(24,host));body.addView(aboutTitle);
  body.addView(Ui.body(host,"Kivo es la tienda del dueño del teléfono."));
  body.addView(Ui.body(host,"Sin cuenta obligatoria: la cuenta solo existe si quieres publicar reseñas."));
  body.addView(Ui.body(host,"Sin rastreo ni anuncios: nadie paga por salir primero; el orden lo decides tú."));
  body.addView(Ui.body(host,"Funciona en teléfonos sin servicios de Google y en equipos modestos."));
  body.addView(Ui.body(host,"Cada archivo se comprueba antes de instalar: su huella, su firma y que encaje con tu teléfono. Si una app que sigues desaparece del catálogo verificado o cambia de firma, Kivo te avisa."));
  body.addView(Ui.caption(host,"Kivo "+KivoVersion.VERSION_NAME+" · Software libre (GPL-3.0). El código es público y auditable."));
 }
 View switchRow(String label,String key){
  LinearLayout row=Ui.row(host);row.setLayoutParams(Ui.wrapTop(8,host));
  TextView text=Ui.body(host,label);text.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));row.addView(text);
  Switch toggle=new Switch(host);toggle.setChecked(host.prefs.getBoolean(key,false));
  toggle.setOnCheckedChangeListener((b,checked)->{if(key.equals("wifiOnly"))host.wifiOnly(checked);else host.prefs.edit().putBoolean(key,checked).apply();});
  row.addView(toggle);return row;
 }
 void shareKit(){
  CuratedCollections.Def kit=host.uiCollections().find("kit");
  StringBuilder text=new StringBuilder("Mis apps esenciales (con Kivo, la tienda del dueño del teléfono):\n");
  if(kit!=null){
   List<JSONObject> entries=CatalogModel.allEntries(host);
   for(String repo:kit.repos)for(JSONObject e:entries)if(e.optString("repo").equals(repo))text.append("• ").append(e.optString("name")).append("\n");
   Set<String> seen=new HashSet<>();
   for(String pkg:kit.packages)for(JSONObject e:entries)if(e.optString("package").equals(pkg)&&seen.add(pkg))text.append("• ").append(e.optString("name")).append("\n");
  }
  Intent share=new Intent(Intent.ACTION_SEND);share.setType("text/plain");share.putExtra(Intent.EXTRA_TEXT,text.toString());
  host.startActivity(Intent.createChooser(share,"Compartir la lista"));
 }
}
