package app.kivo.store;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import java.util.*;import java.util.concurrent.*;
/** Small native view toolkit for the Kivo 1.0 UI: palette, text, buttons, chips,
 *  rows and asynchronous icon loading. Views are built in code, like Anira's. */
final class Ui {
 private Ui(){}
 static boolean dark=true;
 static int bg(){return dark?0xFF14111C:0xFFFCFBFF;}
 static int surface(){return dark?0xFF1E1A2B:0xFFF1EEF8;}
 static int surfaceAlt(){return dark?0xFF28223A:0xFFE7E2F2;}
 static int text(){return dark?0xFFF4F1FF:0xFF1B1726;}
 static int muted(){return dark?0xFFB7AED1:0xFF5E5670;}
 static int accent(){return dark?0xFF9D8CFF:0xFF5B4BC4;}
 static int accentText(){return dark?0xFF14111C:0xFFFFFFFF;}
 static int danger(){return dark?0xFFFF8A80:0xFFB3261E;}
 static int ok(){return dark?0xFF7CE3A1:0xFF1E7D46;}
 static int warn(){return dark?0xFFFFD479:0xFF8A6100;}
 static int dp(Context c,float value){return (int)(value*c.getResources().getDisplayMetrics().density+0.5f);}
 static float scale=1f;
 static TextView text(Context c,String value,float sp,int color){TextView t=new TextView(c);t.setText(value);t.setTextSize(sp*scale);t.setTextColor(color);t.setLineSpacing(0,1.15f);return t;}
 static TextView title(Context c,String value){TextView t=text(c,value,20,Ui.text());t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 static TextView heading(Context c,String value){TextView t=text(c,value,16,Ui.text());t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 static TextView body(Context c,String value){return text(c,value,14,Ui.text());}
 static TextView caption(Context c,String value){return text(c,value,12.5f,Ui.muted());}
 static Button button(Context c,String label,boolean primary){
  Button b=new Button(c);b.setText(label);b.setTextSize(14*scale);b.setAllCaps(false);
  GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(c,10));shape.setColor(primary?accent():surfaceAlt());b.setBackground(shape);
  b.setTextColor(primary?accentText():Ui.text());b.setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8));return b;
 }
 static Button chip(Context c,String label,boolean chosen){
  Button b=button(c,label,false);b.setTextSize(13*scale);
  GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(dp(c,18));shape.setColor(chosen?accent():surface());shape.setStroke(dp(c,1),chosen?accent():muted());b.setBackground(shape);
  b.setTextColor(chosen?accentText():Ui.text());return b;
 }
 static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
 static LinearLayout.LayoutParams wrap(){return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);}
 static LinearLayout.LayoutParams wrapTop(int topDp,Context c){LinearLayout.LayoutParams p=wrap();p.topMargin=dp(c,topDp);return p;}
 static void pad(View v,Context c,int all){v.setPadding(dp(c,all),dp(c,all),dp(c,all),dp(c,all));}
 static View divider(Context c){View v=new View(c);v.setBackgroundColor(surfaceAlt());v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,Math.max(1,dp(c,1))));return v;}
 static String sizeText(long bytes){return bytes>0?SearchEngine.formatSize(bytes):"";}
 static final ExecutorService ICON_JOBS=Executors.newFixedThreadPool(3);
 static final Map<String,Bitmap> ICON_CACHE=new java.util.concurrent.ConcurrentHashMap<>();
 static void loadIcon(MainActivity host,String repo,ImageView target){
  target.setTag(repo);Bitmap cached=ICON_CACHE.get(repo);if(cached!=null){target.setImageBitmap(cached);return;}
  target.setImageBitmap(null);
  ICON_JOBS.execute(()->{Bitmap bitmap=host.iconBitmap(repo);if(bitmap!=null)ICON_CACHE.put(repo,bitmap);host.runOnUiThread(()->{if(repo.equals(target.getTag())&&bitmap!=null)target.setImageBitmap(bitmap);});});
 }
 static void loadInstalledIcon(MainActivity host,String pkg,ImageView target){
  target.setTag("installed:"+pkg);Bitmap cached=ICON_CACHE.get("installed:"+pkg);if(cached!=null){target.setImageBitmap(cached);return;}
  ICON_JOBS.execute(()->{Bitmap bitmap=host.installedIconBitmap(pkg);if(bitmap!=null)ICON_CACHE.put("installed:"+pkg,bitmap);host.runOnUiThread(()->{if(("installed:"+pkg).equals(target.getTag())&&bitmap!=null)target.setImageBitmap(bitmap);});});
 }
 static void loadMedia(MainActivity host,String repo,int index,ImageView target){
  String key="media:"+repo+":"+index;target.setTag(key);Bitmap cached=ICON_CACHE.get(key);if(cached!=null){target.setImageBitmap(cached);return;}
  ICON_JOBS.execute(()->{Bitmap bitmap=host.mediaBitmap(repo,index);if(bitmap!=null)ICON_CACHE.put(key,bitmap);host.runOnUiThread(()->{if(key.equals(target.getTag())&&bitmap!=null)target.setImageBitmap(bitmap);});});
 }
 static void loadItchImage(MainActivity host,int index,String kind,ImageView target){
  String key="itch:"+kind+":"+index;target.setTag(key);Bitmap cached=ICON_CACHE.get(key);if(cached!=null){target.setImageBitmap(cached);return;}
  ICON_JOBS.execute(()->{Bitmap bitmap=host.itchImageBitmap(index,kind);if(bitmap!=null)ICON_CACHE.put(key,bitmap);host.runOnUiThread(()->{if(key.equals(target.getTag())&&bitmap!=null)target.setImageBitmap(bitmap);});});
 }
 static ImageView iconView(Context c,int sizeDp){ImageView v=new ImageView(c);v.setLayoutParams(new LinearLayout.LayoutParams(dp(c,sizeDp),dp(c,sizeDp)));v.setScaleType(ImageView.ScaleType.FIT_CENTER);return v;}
}
