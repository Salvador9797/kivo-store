package app.kivo.store;
import java.util.*;
/** Export/import model (Phase 4.5): the user's followed catalogue entries, blocked
 *  updates and preferences, sanitized before they ever reach storage or a file.
 *  Pure and JVM-testable; JSON serialization lives in the Android layer. */
public final class BackupData {
 private BackupData(){}
 public static final int MAX_REPOS=1000,MAX_PACKAGES=2000,MAX_SETTINGS=64;
 public static final class Data{
  public final List<String> repos=new ArrayList<>();
  public final List<String> packages=new ArrayList<>();
  public final List<String> blockedUpdates=new ArrayList<>();
  public final Map<String,String> settings=new TreeMap<>();
 }
 static boolean validRepoKey(String value){return value!=null&&value.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")&&!value.contains("..")&&value.length()<=160;}
 static boolean validPackage(String value){return value!=null&&value.matches("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+");}
 public static List<String> sanitizeRepos(List<String> in){
  List<String> out=new ArrayList<>();if(in==null)return out;Set<String> seen=new HashSet<>();
  for(String value:in)if(validRepoKey(value)&&seen.add(value.toLowerCase(Locale.ROOT))){out.add(value);if(out.size()>=MAX_REPOS)break;}return out;
 }
 public static List<String> sanitizePackages(List<String> in){
  List<String> out=new ArrayList<>();if(in==null)return out;Set<String> seen=new HashSet<>();
  for(String value:in)if(validPackage(value)&&seen.add(value)){out.add(value);if(out.size()>=MAX_PACKAGES)break;}return out;
 }
 /** Only the preference keys the export format owns; anything else is dropped. */
 static final Set<String> SETTING_KEYS=new HashSet<>(Arrays.asList("wifiOnly","themeMode","textScale","contrast","reduceMotion"));
 public static Map<String,String> sanitizeSettings(Map<String,String> in){
  Map<String,String> out=new TreeMap<>();if(in==null)return out;
  for(Map.Entry<String,String> e:in.entrySet())if(SETTING_KEYS.contains(e.getKey())&&e.getValue()!=null&&e.getValue().length()<=32)out.put(e.getKey(),e.getValue());
  return out;
 }
 public static Data sanitize(Data in){
  Data out=new Data();if(in==null)return out;
  out.repos.addAll(sanitizeRepos(in.repos));out.packages.addAll(sanitizePackages(in.packages));
  out.blockedUpdates.addAll(sanitizePackages(in.blockedUpdates));out.settings.putAll(sanitizeSettings(in.settings));return out;
 }
}
