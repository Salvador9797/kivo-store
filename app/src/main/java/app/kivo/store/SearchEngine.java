package app.kivo.store;
import java.text.Normalizer;import java.util.*;import java.util.regex.*;
/** Pure catalogue logic ported from the former web UI (app.js): folding, typo-tolerant
 *  search plans, "por necesidades" matching in ES/EN, categories, practical collections,
 *  unified deduplication and recommended-asset choice. No Android, no JSON: fully JVM-testable.
 *  Source labels were removed on purpose (Salvador's decision: users see apps, not sources);
 *  the trust policy still prefers signed-index entries when deduplicating. */
public final class SearchEngine {
 private SearchEngine(){}
 public static final class Asset{public long id;public String name="";public long size;public int minSdk=1;public int maxSdk=10000;public List<String> abis=new ArrayList<>();public String digest="";public long versionCode;}
 public static final class App{
  public String name="",repo="",pkg="",description="",longDescription="",category="",source="github",license="",version="",date="",createdAt="",addedAt="";
  public List<String> topics=new ArrayList<>(),antiFeatures=new ArrayList<>();public List<Asset> assets=new ArrayList<>();
  public boolean indexed,available=true;public long stars;
 }
 public static final class Facts{public boolean offlineKnown,noAccountKnown,noAdsKnown;public String offline="Sin confirmar",account="Sin confirmar",ads="Sin confirmar",tracking="Sin confirmar";}
 public static final class Plan{public String term="";public String original="";}
 public static final class Unified{public App best;public int variants;public long addedAt,updatedAt;}

 public static String fold(String text){return Normalizer.normalize(text==null?"":text,Normalizer.Form.NFD).replaceAll("[\\u0300-\\u036f]","").toLowerCase(Locale.ROOT);}
 static boolean oneEdit(String a,String b){if(a.equals(b))return true;if(Math.abs(a.length()-b.length())>1)return false;int i=0,j=0,changes=0;while(i<a.length()&&j<b.length()){if(a.charAt(i)==b.charAt(j)){i++;j++;continue;}if(++changes>1)return false;if(a.length()==b.length()){if(i+1<a.length()&&j+1<b.length()&&a.charAt(i)==b.charAt(j+1)&&a.charAt(i+1)==b.charAt(j)){i+=2;j+=2;}else{i++;j++;}}else if(a.length()>b.length())i++;else j++;}return changes+(i<a.length()||j<b.length()?1:0)<=1;}
 public static List<String> searchWords(List<App> apps){Set<String> words=new LinkedHashSet<>(Arrays.asList("musica peliculas cine fotos galeria notas juegos archivos contrasenas calculadora escanear mapas navegador radio podcast youtube videos".split(" ")));for(App a:apps){String joined=fold(a.name+" "+group(a)+" "+String.join(" ",a.topics));for(String w:joined.split("[^a-z0-9]+"))if(w.length()>=4&&w.length()<=32)words.add(w);}return new ArrayList<>(words);}
 public static Plan searchPlan(String term,List<App> pool,List<String> vocabulary){Plan plan=new Plan();plan.term=term==null?"":term;if(term==null||term.isEmpty()||term.length()>120)return plan;for(App a:pool)if(needMatch(a,term))return plan;String folded=fold(term);Matcher m=Pattern.compile("[a-z0-9]{4,32}").matcher(folded);StringBuffer corrected=new StringBuffer();while(m.find()){String t=m.group();String replacement=t;if(!vocabulary.contains(t)){List<String> matches=new ArrayList<>();for(String w:vocabulary)if(oneEdit(t,w))matches.add(w);if(matches.size()==1)replacement=matches.get(0);}m.appendReplacement(corrected,Matcher.quoteReplacement(replacement));}m.appendTail(corrected);if(!corrected.toString().equals(folded)){for(App a:pool)if(needMatch(a,corrected.toString())){plan.term=corrected.toString();plan.original=term;return plan;}}return plan;}
 public static List<String> searchSuggestions(String term,List<App> apps){List<String> out=new ArrayList<>();if(term==null||term.length()<2||term.length()>80)return out;String needle=fold(term);Set<String> seen=new HashSet<>();for(App a:apps)if(fold(a.name).contains(needle)&&seen.add(a.name)){out.add(a.name);if(out.size()>=5)break;}return out;}
 public static Facts declaredFacts(App a){
  Facts result=new Facts();String text=fold(a.description+" "+(isSignedIndex(a)?a.longDescription:""));
  boolean hasAds=a.antiFeatures.contains("Ads"),hasTracking=a.antiFeatures.contains("Tracking");
  boolean offline=Pattern.compile("\\b(works? offline|offline (?:use|mode|first|reader|player)|sin (?:conexion|internet)|no (?:internet|network) (?:connection |access )?(?:required|needed))\\b").matcher(text).find()&&!Pattern.compile("\\b(requires? (?:an? )?(?:internet|network)|does not work offline|not (?:available |work )?offline|requiere (?:conexion|internet)|no funciona sin conexion)\\b").matcher(text).find();
  boolean noAccount=Pattern.compile("\\b(no (?:account|registration|sign[ -]?up|login) (?:is )?(?:required|needed)|sin (?:cuenta|registro)|no (?:requiere|necesita) (?:una )?(?:cuenta|registro))\\b").matcher(text).find();
  boolean noAds=Pattern.compile("\\b(ad[ -]?free|no (?:ads|advertisements)|sin (?:anuncios|publicidad))\\b").matcher(text).find()&&!Pattern.compile("\\b(not ad[ -]?free|no es (?:libre de anuncios|sin publicidad))\\b").matcher(text).find();
  result.offlineKnown=offline;result.noAccountKnown=noAccount;result.noAdsKnown=noAds&&!hasAds;
  result.offline=offline?"Según descripción":"Sin confirmar";result.account=noAccount?"Declara que no requiere":"Sin confirmar";
  result.ads=hasAds?"Incluye anuncios":noAds?"Declara que no incluye":"Sin confirmar";result.tracking=hasTracking?"Incluye seguimiento":"Sin confirmar";return result;
 }
 static boolean isSignedIndex(App a){return "fdroid".equals(a.source)||"izzy".equals(a.source);}
 static final String[][] NEED_GROUPS={
  {"pelicula|peliculas|cine|series","movie","movies","cinema","film","pelicula","series"},
  {"tube|youtube","tube","youtube","newpipe","piped","invidious"},
  {"videos|video","video","tube","newpipe"},
  {"podcast|podcasts","podcast","podcasts"},
  {"radio|radios","radio"},
  {"mensajes|mensajeria|chat","messaging","messenger","chat","mensajeria"},
  {"navegador|navegadores","browser","navegador"},
  {"dibujar|dibujo|pintar","drawing","painting","sketch","dibujo"},
  {"pdf","pdf"},
  {"editar|edicion|editor","edit","editor","annotat","editar","edicion"},
  {"galeria|galerias|fotos|fotografias","gallery","photo","galeria","fotos"},
  {"musica|reproductor","music","musica","song","songs","musical"},
  {"notas|apuntes","note","notas","apuntes","notebook"},
  {"archivos|explorador","file manager","file explorer","archivos","explorador"},
  {"contrasenas|claves","password","credential","contrasena","claves"},
  {"calculadora|calcular","calculator","calculadora","calculate"},
  {"escanear|escaner","scan","escaner","escanear"},
  {"mapas|navegacion","map","navigation","mapas","navegacion"}};
 static final Set<String> IGNORED=new HashSet<>(Arrays.asList("quiero","necesito","busco","una","un","app","aplicacion","aplicaciones","para","de","del","el","la","los","las","y","o","ver","escuchar","reproducir","hacer","que","me","permita","pueda","poder","con","en","mi","mis"));
 public static boolean needMatch(App a,String query){
  if(query==null||query.isEmpty())return true;Facts facts=declaredFacts(a);String rest=fold(query);
  String text=fold(a.name+" "+a.repo+" "+a.description+" "+(isSignedIndex(a)?a.longDescription:"")+" "+String.join(" ",a.topics));
  String[][] gates={{"\\b(?:sin (?:conexion|internet)|offline)\\b","offline"},{"\\b(?:sin (?:anuncios|publicidad)|ad[ -]?free)\\b","ads"},{"\\b(?:sin (?:cuenta|registro))\\b","account"}};
  for(String[] gate:gates){Pattern p=Pattern.compile(gate[0]);if(p.matcher(rest).find()){boolean known=gate[1].equals("offline")?facts.offlineKnown:gate[1].equals("ads")?facts.noAdsKnown:facts.noAccountKnown;if(!known)return false;rest=p.matcher(rest).replaceAll(" ");}}
  String trimmed=rest.trim();if(!trimmed.isEmpty()&&text.contains(trimmed))return true;
  for(String[] group:NEED_GROUPS){Pattern p=Pattern.compile("\\b(?:"+group[0]+")\\b");if(p.matcher(rest).find()){boolean any=false;for(int i=1;i<group.length;i++)if(text.contains(group[i])){any=true;break;}if(!any)return false;rest=p.matcher(rest).replaceAll(" ");}}
  for(String token:rest.split("[^a-z0-9_./-]+"))if(!token.isEmpty()&&!IGNORED.contains(token)&&!text.contains(token))return false;
  return true;
 }
 public static int searchScore(App a,String query){String name=fold(a.name),term=fold(query).trim();if(name.equals(term))return 1000;if(name.startsWith(term))return 800;if(name.contains(term))return 600;int score=0;for(String t:term.split("[^a-z0-9]+"))if(!t.isEmpty()&&name.contains(t))score+=80;return score;}
 public static String needExplanation(String query){return Pattern.compile("sin (conexion|internet|anuncios|publicidad|cuenta|registro)|offline|ad.free").matcher(fold(query)).find()?"Se incluyen solo fichas que lo declaran. No es una prueba de funcionamiento.":"Relacionamos nombres, categorías y descripciones en español e inglés. Los resultados pertenecen al catálogo guardado.";}
 public static String group(App a){if(a.category!=null&&!a.category.isEmpty())return a.category;String t=(a.repo+" "+String.join(" ",a.topics)).toLowerCase(Locale.ROOT);if(Pattern.compile("wallpaper|theme|launcher|personalization|icon-pack").matcher(t).find())return "Personalización";if(Pattern.compile("gallery|photo|camera").matcher(t).find())return "Fotos";if(Pattern.compile("music|video|player|newpipe").matcher(t).find())return "Multimedia";if(Pattern.compile("message|chat|telegram").matcher(t).find())return "Comunicación";if(Pattern.compile("browser|privacy|vpn").matcher(t).find())return "Internet";return "Herramientas";}
 public static String assetAbi(String name){String n=(name==null?"":name).toLowerCase(Locale.ROOT);if(Pattern.compile("(?:arm64|aarch64)").matcher(n).find())return "arm64-v8a";if(Pattern.compile("(?:armeabi|arm[-_]?v?7|arm32|aarch32)").matcher(n).find())return "armeabi-v7a";if(Pattern.compile("(?:x86_64|x86-64|amd64)").matcher(n).find())return "x86_64";if(Pattern.compile("(?:x86|i[3-6]86)").matcher(n).find())return "x86";return "";}
 public static Asset recommended(App a,List<String> abis,int sdk){
  if(isSignedIndex(a)){List<Asset> compatible=new ArrayList<>();for(Asset x:a.assets)if((sdk==0||x.minSdk<=sdk)&&(sdk==0||x.maxSdk>=sdk)&&(x.abis.isEmpty()||abis.isEmpty()||!Collections.disjoint(x.abis,abis)))compatible.add(x);compatible.sort((x,y)->Long.compare(y.id,x.id));return compatible.isEmpty()?null:compatible.get(0);}
  List<Asset> compatible=new ArrayList<>();for(Asset x:a.assets){String named=assetAbi(x.name);if(named.isEmpty()||abis.isEmpty()||abis.contains(named))compatible.add(x);}
  compatible.sort((x,y)->Integer.compare(assetScore(y,abis),assetScore(x,abis)));return compatible.isEmpty()?null:compatible.get(0);
 }
 static int assetScore(Asset x,List<String> abis){String abi=assetAbi(x.name);if(!abi.isEmpty())return !abis.isEmpty()&&abi.equals(abis.get(0))?4:3;return Pattern.compile("universal",Pattern.CASE_INSENSITIVE).matcher(x.name).find()?5:1;}
 public static boolean matchesCollection(App a,String id,List<String> abis,int sdk){
  if(id==null||id.isEmpty())return true;String t=fold(a.name+" "+a.description+" "+String.join(" ",a.topics));
  switch(id){
   case "offline":return declaredFacts(a).offlineKnown;
   case "small":{Asset asset=recommended(a,abis,sdk);return !a.indexed&&a.available&&asset!=null&&asset.size>0&&asset.size<20L*1048576;}
   case "games":{for(String topic:a.topics)if(Pattern.compile("^(games?|gaming|android-game|android-games|juegos|juego)$").matcher(fold(topic)).matches())return true;return Pattern.compile("\\b(video game|mobile game|android game|videojuego|juego para android)\\b").matcher(t).find();}
   case "study":return Pattern.compile("\\b(education|educational|science|dictionary|calculator|flashcards?|pdf|diccionario|calculadora|aprender|estudiar)\\b").matcher(t).find();
   case "organize":return Pattern.compile("\\b(calendar|todo|to-do|tasks?|notes?|notebook|calendario|tareas|notas|agenda|organizer)\\b").matcher(t).find();
   default:return false;
  }
 }
 static final String[][] GAME_GENRES={{"puzzle","\\b(puzzle|puzzles|rompecabezas|sudoku|logic)\\b"},{"arcade","\\b(arcade|platformer|platform|plataformas)\\b"},{"strategy","\\b(strategy|strategic|chess|estrategia|ajedrez)\\b"},{"adventure","\\b(adventure|aventura|rpg|role.playing)\\b"},{"cards","\\b(card game|card games|solitaire|cards|solitario|juego de cartas)\\b"}};
 public static boolean gameGenreMatch(App a,String genre){if(genre==null||genre.equals("all"))return true;for(String[] g:GAME_GENRES)if(g[0].equals(genre))return Pattern.compile(g[1]).matcher(fold(a.name+" "+a.description+" "+a.longDescription+" "+String.join(" ",a.topics))).find();return false;}
 public static long popularity(App a,Map<String,Long> packageStars){if(a.source==null||a.source.isEmpty()||a.source.equals("github"))return a.stars;Long value=packageStars==null?null:packageStars.get(a.pkg);return value==null?0:value;}
 static long stamp(String value){if(value==null||value.isEmpty())return 0;try{return java.time.Instant.parse(value).toEpochMilli();}catch(Exception ignored){}try{return java.time.LocalDate.parse(value).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli();}catch(Exception ignored){}try{long n=Long.parseLong(value.trim());return n>0?n:0;}catch(Exception ignored){return 0;}}
 public static List<Unified> unified(List<App> list,Map<String,String> installedRepoByPackage,List<String> abis,int sdk){
  Map<String,List<App>> groups=new LinkedHashMap<>();for(App a:list){String key=a.pkg!=null&&!a.pkg.isEmpty()?"pkg:"+a.pkg:"repo:"+a.repo.toLowerCase(Locale.ROOT);groups.computeIfAbsent(key,k->new ArrayList<>()).add(a);}
  List<Unified> out=new ArrayList<>();for(List<App> items:groups.values()){App best=null;int bestScore=Integer.MIN_VALUE;for(App a:items){int score=dedupScore(a,installedRepoByPackage,abis,sdk);if(score>bestScore){bestScore=score;best=a;}}Unified u=new Unified();u.best=best;u.variants=items.size();long added=Long.MAX_VALUE,updated=0;for(App a:items){long s=stamp(!a.addedAt.isEmpty()?a.addedAt:a.createdAt);if(s>0)added=Math.min(added,s);updated=Math.max(updated,stamp(a.date));}u.addedAt=added==Long.MAX_VALUE?0:added;u.updatedAt=updated;out.add(u);}return out;
 }
 static int dedupScore(App a,Map<String,String> installedRepoByPackage,List<String> abis,int sdk){String installedRepo=a.pkg==null?null:installedRepoByPackage.get(a.pkg);int score=(installedRepo!=null&&installedRepo.equals(a.repo)?100:0)+(!a.indexed&&a.available&&recommended(a,abis,sdk)!=null?30:a.indexed?10:1)+(isSignedIndex(a)?2:0);return score;}
 public static String formatSize(long bytes){return String.format(Locale.US,"%.1f MB",(bytes==0?0:bytes)/1048576.0);}
}
