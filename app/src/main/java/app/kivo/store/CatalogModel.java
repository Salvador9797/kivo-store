package app.kivo.store;
import org.json.*;import java.util.*;
/** Unified catalogue model (Phase 1.2): merges every internal index into one list of
 *  entries keyed by repo, converts them to SearchEngine.App for filtering/dedup, and
 *  keeps the source JSON behind each App for the detail screen. Source identity stays
 *  internal: the UI built on this model never displays where an app comes from. */
final class CatalogModel {
 private CatalogModel(){}
 static List<JSONObject> allEntries(MainActivity host){
  Map<String,JSONObject> byRepo=new LinkedHashMap<>();
  for(JSONObject o:host.directory.values())byRepo.put(o.optString("repo").toLowerCase(Locale.ROOT),o);
  for(JSONObject o:host.catalog.values())byRepo.put(o.optString("repo").toLowerCase(Locale.ROOT),o);
  for(JSONObject o:host.fdroid.entries.values())byRepo.put(o.optString("repo").toLowerCase(Locale.ROOT),o);
  for(JSONObject o:host.izzy.entries.values())byRepo.put(o.optString("repo").toLowerCase(Locale.ROOT),o);
  return new ArrayList<>(byRepo.values());
 }
 static SearchEngine.App toApp(JSONObject o){
  SearchEngine.App a=new SearchEngine.App();
  a.name=o.optString("name",o.optString("repo"));a.repo=o.optString("repo");a.pkg=o.optString("package");
  a.description=o.optString("description");a.longDescription=o.optString("longDescription");
  a.category=o.optString("category");a.source=o.optString("source","github");a.license=o.optString("license");
  a.version=o.optString("version");a.date=o.optString("date");a.createdAt=o.optString("createdAt");a.addedAt=o.optString("addedAt");
  a.indexed=o.optBoolean("indexed");a.available=o.optBoolean("available",true);a.stars=o.optLong("stars");
  JSONArray topics=o.optJSONArray("topics");if(topics!=null)for(int i=0;i<topics.length();i++)a.topics.add(topics.optString(i));
  Object anti=o.opt("antiFeatures");if(anti instanceof JSONArray){JSONArray arr=(JSONArray)anti;for(int i=0;i<arr.length();i++)a.antiFeatures.add(arr.optString(i));}else if(anti instanceof JSONObject){Iterator<String> keys=((JSONObject)anti).keys();while(keys.hasNext())a.antiFeatures.add(keys.next());}
  JSONArray assets=o.optJSONArray("assets");if(assets!=null)for(int i=0;i<assets.length();i++){JSONObject v=assets.optJSONObject(i);if(v==null)continue;SearchEngine.Asset asset=new SearchEngine.Asset();asset.id=v.optLong("id");asset.name=v.optString("name");asset.size=v.optLong("size");asset.digest=v.optString("digest");asset.minSdk=v.optInt("minSdk",1);asset.maxSdk=v.optInt("maxSdk",10000);asset.versionCode=v.optLong("id");JSONArray abis=v.optJSONArray("abis");if(abis!=null)for(int j=0;j<abis.length();j++)asset.abis.add(abis.optString(j));a.assets.add(asset);}
  return a;
 }
 static JSONObject entryFor(MainActivity host,String repo){
  for(JSONObject o:allEntries(host))if(o.optString("repo").equalsIgnoreCase(repo))return o;return null;
 }
 /** Brand names of internal sources must never reach the screen, including via metadata defaults. */
 static String publicPublisher(JSONObject entry){
  String publisher=entry.optString("publisher");if(publisher.equals("F-Droid")||publisher.equals("IzzyOnDroid")||publisher.equals("GitHub")||publisher.equals("itch.io"))return "";
  return publisher;
 }
 static Map<String,String> installedRepoByPackage(MainActivity host){
  Map<String,String> map=new HashMap<>();JSONArray rows=host.installedApps.snapshot;
  for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&row.optBoolean("installed")&&!row.optString("repo").isEmpty())map.put(row.optString("package"),row.optString("repo"));}
  return map;
 }
 static JSONObject installedRow(MainActivity host,String pkg){
  JSONArray rows=host.installedApps.snapshot;for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&row.optString("package").equals(pkg))return row;}return null;
 }
}
