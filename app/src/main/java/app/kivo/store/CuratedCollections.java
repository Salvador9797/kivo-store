package app.kivo.store;
import android.content.Context;import org.json.*;import java.io.*;import java.util.*;
/** Editorial collections (Phase 4.2/4.4/5.4): curated lists in Spanish, fed by a
 *  versioned file in the repo (assets/collections.json), no server. The practical
 *  collections (study/organize/offline/small/games) stay rule-based in SearchEngine;
 *  these are explicit selections by repo slug or package, verified against the
 *  bundled catalogue. Users see collection names, never where an app comes from. */
final class CuratedCollections {
 static final class Def{String id="",title="";final Set<String> repos=new HashSet<>(),packages=new HashSet<>();}
 final List<Def> defs=new ArrayList<>();
 CuratedCollections(Context context){
  try(InputStream in=context.getAssets().open("collections.json")){
   JSONArray list=new JSONArray(MainActivity.read(in,200000));
   for(int i=0;i<list.length();i++){JSONObject o=list.getJSONObject(i);Def d=new Def();d.id=o.getString("id");d.title=o.getString("title");JSONArray repos=o.optJSONArray("repos");if(repos!=null)for(int j=0;j<repos.length();j++)d.repos.add(repos.getString(j).toLowerCase(Locale.ROOT));JSONArray packages=o.optJSONArray("packages");if(packages!=null)for(int j=0;j<packages.length();j++)d.packages.add(packages.getString(j));defs.add(d);}
  }catch(Exception ignored){}
 }
 Def find(String id){for(Def d:defs)if(d.id.equals(id))return d;return null;}
 boolean matches(SearchEngine.App app,String id){
  if(SearchEngine.matchesCollection(app,id,Arrays.asList(android.os.Build.SUPPORTED_ABIS),android.os.Build.VERSION.SDK_INT))return true;
  Def d=find(id);if(d==null)return false;
  return d.repos.contains(app.repo.toLowerCase(Locale.ROOT))||(!app.pkg.isEmpty()&&d.packages.contains(app.pkg));
 }
 /** Entries of a collection resolved against the live catalogue model, for the kit installer. */
 List<JSONObject> entries(MainActivity host,String id){
  List<JSONObject> out=new ArrayList<>();Def d=find(id);if(d==null)return out;
  for(JSONObject entry:CatalogModel.allEntries(host)){String repo=entry.optString("repo"),pkg=entry.optString("package");if(d.repos.contains(repo.toLowerCase(Locale.ROOT))||(!pkg.isEmpty()&&d.packages.contains(pkg)))out.add(entry);}
  return out;
 }
}
