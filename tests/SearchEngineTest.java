package app.kivo.store;
import java.util.*;
/** Ports the pure-logic cases of the retired web UI suites (search-intent, simple-needs,
 *  catalog-experience) to the native SearchEngine: same behaviours, no DOM. */
public class SearchEngineTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static SearchEngine.App app(String name,String repo,String description,String... topics){SearchEngine.App a=new SearchEngine.App();a.name=name;a.repo=repo;a.description=description;a.topics.addAll(Arrays.asList(topics));return a;}
 public static void main(String[] args){
  check(SearchEngine.fold("Música Galería").equals("musica galeria"),"fold quita acentos");
  check(SearchEngine.fold(null).equals(""),"fold nulo");
  SearchEngine.App pipe=app("NewPipe","TeamNewPipe/NewPipe","Watch videos online","android-app");pipe.source="github";
  SearchEngine.App notes=app("Notas simples","fdroid/org.example.notes","Works offline. No account required. Ad-free notes.","notes");notes.source="fdroid";notes.longDescription="Works offline, no account required, ad-free.";
  SearchEngine.App radio=app("RadioDroid","fdroid/net.programmierecke.radiodroid2","Listen to radio stations","radio");radio.source="fdroid";
  check(SearchEngine.needMatch(pipe,"quiero ver videos"),"necesidad videos encuentra NewPipe");
  check(SearchEngine.needMatch(radio,"escuchar la radio"),"necesidad radio en español");
  check(!SearchEngine.needMatch(pipe,"escuchar la radio"),"NewPipe no es radio");
  check(SearchEngine.needMatch(notes,"notas sin conexion"),"offline declarado coincide");
  check(!SearchEngine.needMatch(pipe,"videos sin conexion"),"offline no declarado se excluye");
  check(SearchEngine.needMatch(notes,"notas sin cuenta"),"sin cuenta declarado coincide");
  check(!SearchEngine.needMatch(radio,"radio sin anuncios"),"sin anuncios no declarado se excluye");
  SearchEngine.Facts facts=SearchEngine.declaredFacts(notes);
  check(facts.offlineKnown&&facts.noAccountKnown&&facts.noAdsKnown,"hechos declarados detectados");
  check(facts.offline.equals("Según descripción")&&facts.account.equals("Declara que no requiere"),"textos de hechos");
  SearchEngine.App adsApp=app("Con anuncios","fdroid/org.example.ads","Simple tool");adsApp.source="fdroid";adsApp.antiFeatures.add("Ads");
  check(SearchEngine.declaredFacts(adsApp).ads.equals("Incluye anuncios"),"anti-feature Ads sin nombrar la fuente");
  check(!SearchEngine.needMatch(adsApp,"app sin anuncios"),"con Ads no pasa el filtro sin anuncios");
  check(SearchEngine.searchScore(pipe,"NewPipe")==1000,"score exacto");
  check(SearchEngine.searchScore(pipe,"new")==800,"score prefijo");
  check(SearchEngine.searchScore(pipe,"pipe")==600,"score contenido");
  check(SearchEngine.searchScore(pipe,"watch")==0,"score sin relación en el nombre");
  List<SearchEngine.App> pool=Arrays.asList(pipe,notes,radio);
  List<String> vocab=SearchEngine.searchWords(pool);
  SearchEngine.Plan plan=SearchEngine.searchPlan("radiio",pool,vocab);
  check(plan.term.equals("radio")&&"radiio".equals(plan.original),"plan corrige un error tipográfico con una sola candidata");
  SearchEngine.Plan direct=SearchEngine.searchPlan("radio",pool,vocab);
  check(direct.term.equals("radio")&&direct.original.isEmpty(),"plan sin corrección cuando hay coincidencias");
  check(SearchEngine.searchSuggestions("new",pool).equals(Arrays.asList("NewPipe")),"sugerencias por nombre");
  check(SearchEngine.searchSuggestions("n",pool).isEmpty(),"sugerencias exigen 2 caracteres");
  check(SearchEngine.group(pipe).equals("Multimedia"),"grupo multimedia por temas");
  SearchEngine.App calc=app("Calculadora","owner/calc","Calculator for maths","calculator");
  check(SearchEngine.group(calc).equals("Herramientas"),"grupo por defecto");
  check(SearchEngine.matchesCollection(calc,"study",Arrays.asList("arm64-v8a"),34),"colección estudiar");
  check(SearchEngine.matchesCollection(notes,"organize",Arrays.asList("arm64-v8a"),34),"colección organizarme");
  check(SearchEngine.matchesCollection(notes,"offline",Arrays.asList("arm64-v8a"),34),"colección sin conexión");
  SearchEngine.App small=app("Mini","owner/mini","Tiny tool");SearchEngine.Asset asset=new SearchEngine.Asset();asset.id=7;asset.name="mini.apk";asset.size=8L*1048576;small.assets.add(asset);
  check(SearchEngine.matchesCollection(small,"small",Arrays.asList("arm64-v8a"),34),"colección ligeras por tamaño del APK recomendado");
  check(SearchEngine.formatSize(8L*1048576).equals("8.0 MB"),"formato de tamaño como la UI anterior");
  SearchEngine.App gh=app("Multi","owner/multi","Video app");SearchEngine.Asset arm=new SearchEngine.Asset();arm.id=1;arm.name="app-arm64-v8a.apk";SearchEngine.Asset x86=new SearchEngine.Asset();x86.id=2;x86.name="app-x86_64.apk";gh.assets.add(x86);gh.assets.add(arm);
  check(SearchEngine.recommended(gh,Arrays.asList("arm64-v8a"),34)==arm,"recomendado elige la ABI del teléfono");
  SearchEngine.App signed=app("Doble","fdroid/org.example.doble","Tool");signed.source="fdroid";signed.pkg="org.example.doble";SearchEngine.Asset sa=new SearchEngine.Asset();sa.id=50;sa.size=1000;signed.assets.add(sa);
  SearchEngine.App unsigned=new SearchEngine.App();unsigned.name="Doble";unsigned.repo="owner/doble";unsigned.pkg="org.example.doble";unsigned.source="github";SearchEngine.Asset ua=new SearchEngine.Asset();ua.id=60;ua.size=1000;unsigned.assets.add(ua);
  List<SearchEngine.Unified> unified=SearchEngine.unified(Arrays.asList(unsigned,signed),Collections.emptyMap(),Arrays.asList("arm64-v8a"),34);
  check(unified.size()==1&&unified.get(0).best==signed&&unified.get(0).variants==2,"unificado: una ficha y gana el índice firmado");
  Map<String,String> installed=new HashMap<>();installed.put("org.example.doble","owner/doble");
  List<SearchEngine.Unified> unified2=SearchEngine.unified(Arrays.asList(signed,unsigned),installed,Arrays.asList("arm64-v8a"),34);
  check(unified2.get(0).best==unsigned,"unificado: manda la variante compatible con lo instalado");
  check(SearchEngine.needExplanation("app sin internet").contains("solo fichas que lo declaran"),"explicación de necesidades con declaración");
  System.out.println("SearchEngineTest OK");
 }
}
