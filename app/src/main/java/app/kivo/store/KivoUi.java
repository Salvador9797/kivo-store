package app.kivo.store;
import android.content.res.Configuration;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Native UI controller (Phase 1): owns the root layout, the bottom navigation,
 *  the detail overlay and the routing of every internal event that used to cross
 *  the JS bridge. Screens are separate classes; this class only coordinates. */
final class KivoUi {
 final MainActivity host;final FrameLayout root;final FrameLayout content;final LinearLayout navBar;final FrameLayout detailLayer;final TextView toastView;
 final HomeScreen home;final GamesScreen games;final DownloadsScreen downloads;final LibraryScreen library;final SettingsScreen settings;final DetailScreen detail;
 final Map<String,Button> navButtons=new HashMap<>();
 String tab="home";boolean detailOpen;
 // Shared event state the screens read.
 final Map<String,JSONObject> inspections=new HashMap<>(),communityData=new HashMap<>(),eligibilityData=new HashMap<>(),translations=new HashMap<>(),reviewPosts=new HashMap<>(),verifiedByRepo=new HashMap<>(),resolveErrors=new HashMap<>();
 JSONObject authState=new JSONObject(),communityState=new JSONObject();
 JSONArray downloadsData=new JSONArray(),itchTransfersData=new JSONArray();
 boolean updateChecking,inventoryScanning=true,busy;
 KivoUi(MainActivity host){
  this.host=host;
  String mode=host.prefs.getString("themeMode","system");
  Ui.dark=mode.equals("dark")||mode.equals("system")&&(host.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
  Ui.scale=Math.max(90,Math.min(130,host.prefs.getInt("textScale",100)))/100f;
  root=new FrameLayout(host);root.setBackgroundColor(Ui.bg());
  LinearLayout main=Ui.column(host);root.addView(main,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
  content=new FrameLayout(host);content.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f));main.addView(content);
  navBar=Ui.row(host);navBar.setBackgroundColor(Ui.surface());navBar.setPadding(0,Ui.dp(host,4),0,Ui.dp(host,4));main.addView(navBar);
  home=new HomeScreen(host,this);games=new GamesScreen(host,this);downloads=new DownloadsScreen(host,this);library=new LibraryScreen(host,this);settings=new SettingsScreen(host,this);
  for(String[] item:new String[][]{{"home","Inicio"},{"games","Juegos"},{"downloads","Descargas"},{"library","Mis apps"},{"settings","Ajustes"}}){
   Button b=Ui.chip(host,item[1],item[0].equals(tab));b.setOnClickListener(v->showTab(item[0]));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);p.setMargins(Ui.dp(host,3),0,Ui.dp(host,3),0);b.setLayoutParams(p);navBar.addView(b);navButtons.put(item[0],b);
  }
  content.addView(home.view);content.addView(games.view);content.addView(downloads.view);content.addView(library.view);content.addView(settings.view);
  games.view.setVisibility(View.GONE);downloads.view.setVisibility(View.GONE);library.view.setVisibility(View.GONE);settings.view.setVisibility(View.GONE);
  detailLayer=new FrameLayout(host);detailLayer.setVisibility(View.GONE);detailLayer.setBackgroundColor(Ui.bg());root.addView(detailLayer,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
  detail=new DetailScreen(host,this);
  toastView=Ui.text(host,"",13,Ui.accentText());toastView.setBackgroundColor(Ui.accent());toastView.setPadding(Ui.dp(host,14),Ui.dp(host,8),Ui.dp(host,14),Ui.dp(host,8));toastView.setVisibility(View.GONE);
  FrameLayout.LayoutParams toastParams=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);toastParams.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;toastParams.bottomMargin=Ui.dp(host,72);root.addView(toastView,toastParams);
  host.theme(Ui.dark);
  if(!host.prefs.getBoolean("welcomeSeen",false))root.post(()->showWelcome());
 }
 View rootView(){return root;}
 void showWelcome(){
  new android.app.AlertDialog.Builder(host).setTitle("Kivo es la tienda del dueño del teléfono")
   .setMessage("Sin cuenta obligatoria: buscar, descargar y actualizar funciona sin registrarte.\n\nSin rastreo ni anuncios: nadie paga por salir primero en los resultados.\n\nFunciona también en teléfonos sin servicios de Google.\n\nY antes de instalar, Kivo comprueba el archivo: su huella, su firma y que encaje con tu teléfono.")
   .setPositiveButton("Empezar",(d,w)->host.prefs.edit().putBoolean("welcomeSeen",true).apply()).setCancelable(false).show();
 }
 void showTab(String id){
  tab=id;home.view.setVisibility(id.equals("home")?View.VISIBLE:View.GONE);games.view.setVisibility(id.equals("games")?View.VISIBLE:View.GONE);downloads.view.setVisibility(id.equals("downloads")?View.VISIBLE:View.GONE);library.view.setVisibility(id.equals("library")?View.VISIBLE:View.GONE);settings.view.setVisibility(id.equals("settings")?View.VISIBLE:View.GONE);
  for(Map.Entry<String,Button> e:navButtons.entrySet()){Button b=e.getValue();boolean chosen=e.getKey().equals(id);b.setBackgroundColor(0);Button fresh=Ui.chip(host,b.getText().toString(),chosen);b.setBackground(fresh.getBackground());b.setTextColor(chosen?Ui.accentText():Ui.text());}
  if(id.equals("games"))games.onShow();if(id.equals("library"))library.refresh();if(id.equals("downloads"))downloads.refresh();if(id.equals("home"))home.refresh();
 }
 void showCollection(String id){home.collectionId=id;home.limit=60;showTab("home");home.refresh();}
 void showDetail(JSONObject entry){detailOpen=true;detailLayer.setVisibility(View.VISIBLE);detailLayer.removeAllViews();detailLayer.addView(detail.build(entry));host.inspector.inspect(entry.optString("repo"));host.communityRead(entry.optString("repo"));}
 void closeDetail(){detailOpen=false;detailLayer.setVisibility(View.GONE);detailLayer.removeAllViews();}
 boolean back(){if(detailOpen){closeDetail();return true;}if(games.back())return true;if(!tab.equals("home")){showTab("home");return true;}return false;}
 void refreshAll(){home.refresh();library.refresh();downloads.refresh();settings.refresh();games.refresh();if(detailOpen)detail.refreshDynamic();}
 void applyTextScale(int percent){Ui.scale=Math.max(90,Math.min(130,percent))/100f;refreshAll();}
 void applyTheme(boolean dark){Ui.dark=dark;root.setBackgroundColor(Ui.bg());detailLayer.setBackgroundColor(Ui.bg());navBar.setBackgroundColor(Ui.surface());refreshAll();}
 final android.os.Handler toastHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 void toast(String message){
  if(message==null||message.isEmpty())return;
  toastView.setText(message);toastView.setVisibility(View.VISIBLE);toastHandler.removeCallbacksAndMessages(null);
  toastHandler.postDelayed(()->toastView.setVisibility(View.GONE),5500);
 }
 void onEvent(String type,Object value){
  try{
   switch(type){
    case "message":toast(String.valueOf(value));break;
    case "directory":case "catalog":case "fdroid":case "izzy":home.refresh();if(detailOpen)detail.refreshEntry();break;
    case "installed":library.refresh();home.refresh();if(detailOpen)detail.refreshDynamic();break;
    case "inventoryState":{JSONObject o=(JSONObject)value;inventoryScanning=o.optBoolean("scanning");library.refresh();break;}
    case "updateChecking":updateChecking=Boolean.TRUE.equals(value);library.refresh();break;
    case "downloads":downloadsData=(JSONArray)value;downloads.refresh();if(detailOpen)detail.refreshDynamic();break;
    case "settings":downloads.refresh();settings.refresh();break;
    case "navigate":if("downloads".equals(value))showTab("downloads");break;
    case "auth":authState=(JSONObject)value;settings.refresh();if(detailOpen)detail.refreshDynamic();break;
    case "communityState":communityState=(JSONObject)value;if(detailOpen)detail.refreshDynamic();break;
    case "community":{JSONObject o=(JSONObject)value;communityData.put(o.optString("repo"),o);if(detailOpen)detail.refreshDynamic();break;}
    case "communityEligibility":{JSONObject o=(JSONObject)value;eligibilityData.put(o.optString("repo"),o);if(detailOpen)detail.refreshDynamic();break;}
    case "reviewPost":{JSONObject o=(JSONObject)value;reviewPosts.put(o.optString("repo"),o);if(detailOpen)detail.refreshDynamic();break;}
    case "translation":{JSONObject o=(JSONObject)value;translations.put(o.optString("repo"),o);if(detailOpen)detail.refreshDynamic();break;}
    case "apkInspection":{JSONObject o=(JSONObject)value;inspections.put(o.optString("repo"),o);if(detailOpen)detail.refreshDynamic();break;}
    case "verified":{JSONArray a=(JSONArray)value;verifiedByRepo.clear();for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)verifiedByRepo.put(o.optString("repo"),o);}if(detailOpen)detail.refreshDynamic();break;}
    case "busy":busy=Boolean.TRUE.equals(value);home.refresh();break;
    case "searching":home.refresh();break;
    case "resolving":home.refresh();break;
    case "resolved":home.refresh();break;
    case "resolveError":{JSONObject o=(JSONObject)value;resolveErrors.put(o.optString("repo"),o);home.refresh();break;}
    case "installStep":downloads.refresh();if(detailOpen)detail.refreshDynamic();break;
    case "itchItems":case "itchWebItems":case "itchState":case "itchWebState":case "itchApks":case "itchScanState":case "itchTransfers":case "itchAuth":games.onEvent(type,value);break;
    case "itchOpenDetail":games.openDetail(((Number)value).longValue());break;
    default:break;
   }
  }catch(Exception ignored){}
 }
}
