package app.kivo.store;
import java.util.*;
/** Plain-Spanish explanation of Android permissions with a sensitivity level
 *  (0 habitual, 1 sensible, 2 muy sensible). Pure and JVM-testable: the texts are
 *  read from the APK itself (signed index or inspected manifest), never from
 *  developer self-declarations. Phase 2.4/2.5 of the Kivo plan. */
public final class PermissionInfo {
 private PermissionInfo(){}
 public static final class Info{public final String text;public final int level;Info(String text,int level){this.text=text;this.level=level;}}
 static final Map<String,Info> KNOWN=new HashMap<>();
 static void add(String permission,String text,int level){KNOWN.put(permission,new Info(text,level));}
 static{
  add("android.permission.INTERNET","Conectarse a internet",0);
  add("android.permission.ACCESS_NETWORK_STATE","Ver si hay conexión a internet",0);
  add("android.permission.ACCESS_WIFI_STATE","Ver el estado de la Wi-Fi",0);
  add("android.permission.CHANGE_WIFI_STATE","Cambiar el estado de la Wi-Fi",1);
  add("android.permission.ACCESS_FINE_LOCATION","Saber tu ubicación exacta (GPS)",2);
  add("android.permission.ACCESS_COARSE_LOCATION","Saber tu ubicación aproximada",1);
  add("android.permission.ACCESS_BACKGROUND_LOCATION","Saber tu ubicación aunque la app esté cerrada",2);
  add("android.permission.CAMERA","Usar la cámara y hacer fotos o vídeos",1);
  add("android.permission.RECORD_AUDIO","Grabar audio con el micrófono",2);
  add("android.permission.READ_CONTACTS","Leer tus contactos",2);
  add("android.permission.WRITE_CONTACTS","Modificar tus contactos",2);
  add("android.permission.READ_CALL_LOG","Leer tu historial de llamadas",2);
  add("android.permission.READ_PHONE_STATE","Ver el estado e identidad del teléfono",1);
  add("android.permission.READ_PHONE_NUMBERS","Leer tu número de teléfono",2);
  add("android.permission.CALL_PHONE","Hacer llamadas directamente",1);
  add("android.permission.SEND_SMS","Enviar mensajes SMS",2);
  add("android.permission.RECEIVE_SMS","Recibir y leer tus SMS",2);
  add("android.permission.READ_SMS","Leer tus SMS",2);
  add("android.permission.READ_EXTERNAL_STORAGE","Leer tus archivos y fotos guardados",1);
  add("android.permission.WRITE_EXTERNAL_STORAGE","Guardar y modificar archivos en el teléfono",1);
  add("android.permission.READ_MEDIA_IMAGES","Ver tus fotos",1);
  add("android.permission.READ_MEDIA_VIDEO","Ver tus vídeos",1);
  add("android.permission.READ_MEDIA_AUDIO","Escuchar tu música y audios guardados",1);
  add("android.permission.MANAGE_EXTERNAL_STORAGE","Acceder a todos tus archivos sin límites",2);
  add("android.permission.BODY_SENSORS","Leer datos de salud de tus sensores",2);
  add("android.permission.ACTIVITY_RECOGNITION","Detectar tu actividad física (pasos, ejercicio)",1);
  add("android.permission.BLUETOOTH","Conectarse a dispositivos Bluetooth cercanos",0);
  add("android.permission.BLUETOOTH_CONNECT","Conectarse a dispositivos Bluetooth cercanos",0);
  add("android.permission.BLUETOOTH_SCAN","Buscar dispositivos Bluetooth cercanos",1);
  add("android.permission.NFC","Usar NFC (pagos y tarjetas sin contacto)",0);
  add("android.permission.VIBRATE","Hacer vibrar el teléfono",0);
  add("android.permission.WAKE_LOCK","Evitar que el teléfono se duerma mientras trabaja",0);
  add("android.permission.FOREGROUND_SERVICE","Seguir funcionando en segundo plano con aviso visible",0);
  add("android.permission.POST_NOTIFICATIONS","Mostrarte notificaciones",0);
  add("android.permission.RECEIVE_BOOT_COMPLETED","Arrancar sola cuando enciendes el teléfono",1);
  add("android.permission.SCHEDULE_EXACT_ALARM","Programar alarmas a una hora exacta",0);
  add("android.permission.USE_BIOMETRIC","Usar tu huella o tu cara para entrar",0);
  add("android.permission.USE_FINGERPRINT","Usar tu huella para entrar",0);
  add("android.permission.REQUEST_INSTALL_PACKAGES","Pedir instalar otras aplicaciones",2);
  add("android.permission.REQUEST_DELETE_PACKAGES","Pedir desinstalar otras aplicaciones",2);
  add("android.permission.QUERY_ALL_PACKAGES","Ver la lista de todas tus apps instaladas",1);
  add("android.permission.SYSTEM_ALERT_WINDOW","Mostrar ventanas encima de otras apps",2);
  add("android.permission.WRITE_SETTINGS","Cambiar ajustes del sistema",2);
  add("android.permission.GET_ACCOUNTS","Ver las cuentas registradas en el teléfono",1);
  add("android.permission.READ_CALENDAR","Leer tu calendario",1);
  add("android.permission.WRITE_CALENDAR","Modificar tu calendario",1);
  add("android.permission.ACCESS_MEDIA_LOCATION","Ver dónde se hicieron tus fotos",1);
  add("android.permission.NEARBY_WIFI_DEVICES","Detectar dispositivos Wi-Fi cercanos",1);
  add("android.permission.BIND_ACCESSIBILITY_SERVICE","Controlar la pantalla como servicio de accesibilidad",2);
  add("android.permission.PACKAGE_USAGE_STATS","Ver cuánto usas cada app",1);
 }
 public static Info explain(String permission){
  Info known=KNOWN.get(permission);if(known!=null)return known;
  String shortName=permission==null?"":permission.substring(permission.lastIndexOf('.')+1).replace('_',' ').toLowerCase(Locale.ROOT);
  return new Info("Permiso de Android: "+shortName,1);
 }
 public static String levelName(int level){return level>=2?"Muy sensible":level==1?"Sensible":"Habitual";}
 /** Permissions present in the candidate but not in the installed version, worst first. */
 public static List<String> newPermissions(Collection<String> installed,Collection<String> candidate){
  Set<String> before=new HashSet<>(installed==null?Collections.emptyList():installed);List<String> out=new ArrayList<>();
  if(candidate!=null)for(String p:candidate)if(p!=null&&!before.contains(p)&&!out.contains(p))out.add(p);
  out.sort((a,b)->{int byLevel=Integer.compare(explain(b).level,explain(a).level);return byLevel!=0?byLevel:a.compareTo(b);});return out;
 }
 /** Worst level in a permission list; -1 when the list is unknown (null). */
 public static int worstLevel(Collection<String> permissions){if(permissions==null)return -1;int worst=0;for(String p:permissions)worst=Math.max(worst,explain(p).level);return worst;}
}
