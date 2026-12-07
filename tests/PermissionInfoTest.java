package app.kivo.store;
import java.util.*;
public class PermissionInfoTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] args){
  check(PermissionInfo.explain("android.permission.ACCESS_FINE_LOCATION").level==2,"ubicación exacta muy sensible");
  check(PermissionInfo.explain("android.permission.INTERNET").level==0,"internet habitual");
  check(PermissionInfo.explain("android.permission.READ_CONTACTS").text.contains("contactos"),"contactos en español llano");
  check(PermissionInfo.explain("android.permission.INTERNET").text.equals("Conectarse a internet"),"texto exacto internet");
  PermissionInfo.Info unknown=PermissionInfo.explain("android.permission.SOME_FUTURE_ONE");
  check(unknown.level==1&&unknown.text.contains("some future one"),"permiso desconocido: nivel prudente y nombre legible");
  List<String> fresh=PermissionInfo.newPermissions(Arrays.asList("android.permission.INTERNET"),Arrays.asList("android.permission.INTERNET","android.permission.CAMERA","android.permission.ACCESS_FINE_LOCATION"));
  check(fresh.size()==2&&fresh.get(0).equals("android.permission.ACCESS_FINE_LOCATION"),"permisos nuevos ordenados por gravedad");
  check(PermissionInfo.newPermissions(Arrays.asList("android.permission.CAMERA"),Arrays.asList("android.permission.CAMERA")).isEmpty(),"sin permisos nuevos");
  check(PermissionInfo.worstLevel(null)==-1,"nivel desconocido cuando no hay datos");
  check(PermissionInfo.worstLevel(Arrays.asList("android.permission.INTERNET","android.permission.RECORD_AUDIO"))==2,"peor nivel del conjunto");
  check(PermissionInfo.levelName(2).equals("Muy sensible")&&PermissionInfo.levelName(0).equals("Habitual"),"nombres de nivel del semáforo");
  System.out.println("PermissionInfoTest OK");
 }
}
