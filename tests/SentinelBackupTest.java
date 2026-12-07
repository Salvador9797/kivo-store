package app.kivo.store;
import java.util.*;
public class SentinelBackupTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 public static void main(String[] args){
  check(Sentinel.evaluate(false,false,"a","b")==Sentinel.Alert.NONE,"sin índice firmado no hay centinela");
  check(Sentinel.evaluate(true,false,"a","a")==Sentinel.Alert.REMOVED_FROM_INDEX,"retirada del índice avisa");
  check(Sentinel.evaluate(true,true,"a","b")==Sentinel.Alert.SIGNER_CHANGED,"cambio de firma avisa");
  check(Sentinel.evaluate(true,true,"a","a")==Sentinel.Alert.NONE,"misma firma no avisa");
  check(Sentinel.evaluate(true,true,"","b")==Sentinel.Alert.NONE,"sin firma instalada conocida no se inventa el aviso");
  check(Sentinel.joinSigners(Arrays.asList("b","a")).equals("a,b"),"firmas unidas ordenadas como la tubería");
  check(Sentinel.message(Sentinel.Alert.SIGNER_CHANGED,"Mi App").contains("no cambia de firma"),"mensaje del centinela en español llano");
  BackupData.Data raw=new BackupData.Data();
  raw.repos.addAll(Arrays.asList("Owner/Repo","fdroid/org.example.app","sin-formato","Owner/Repo","itch/12345"));
  raw.packages.addAll(Arrays.asList("org.example.app","mal paquete","org.example.app"));
  raw.blockedUpdates.add("org.example.app");
  raw.settings.put("wifiOnly","true");raw.settings.put("claveAjena","x");
  BackupData.Data clean=BackupData.sanitize(raw);
  check(clean.repos.size()==3,"repos saneados y sin duplicados: "+clean.repos);
  check(clean.packages.size()==1&&clean.blockedUpdates.size()==1,"paquetes saneados");
  check(clean.settings.size()==1&&clean.settings.containsKey("wifiOnly"),"ajustes limitados a las claves propias");
  check(BackupData.sanitize(null).repos.isEmpty(),"saneado de nulo seguro");
  System.out.println("SentinelBackupTest OK");
 }
}
