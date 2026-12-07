package app.kivo.store;
import android.text.*;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
/** Home: unified catalogue, need-based search with suggestions and typo correction,
 *  collections and categories. One row per app, one download action per app;
 *  where an app comes from is never displayed (Salvador's decision). */
final class HomeScreen {
 final MainActivity host;final KivoUi ui;final LinearLayout view;final EditText searchBox;final LinearLayout body;
 String query="",collectionId="",category="Todas",sort="name";int limit=60;boolean lightOnly;
 static final String[][] PRACTICAL={{"study","Para estudiar"},{"organize","Organizarme"},{"offline","Sin conexión"},{"small","Apps ligeras"},{"games","Juegos"}};
 HomeScreen(MainActivity host,KivoUi ui){
  this.host=host;this.ui=ui;
  view=Ui.column(host);view.setBackgroundColor(Ui.bg());
  LinearLayout header=Ui.column(host);Ui.pad(header,host,14);view.addView(header);
  header.addView(Ui.title(host,"Kivo"));
  header.addView(Ui.caption(host,"La tienda del dueño del teléfono"));
  LinearLayout searchRow=Ui.row(host);searchRow.setLayoutParams(Ui.wrapTop(10,host));header.addView(searchRow);
  searchBox=new EditText(host);searchBox.setHint("Busca una app o di qué necesitas");searchBox.setSingleLine(true);searchBox.setTextSize(15*Ui.scale);searchBox.setTextColor(Ui.text());searchBox.setHintTextColor(Ui.muted());
  searchBox.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));searchRow.addView(searchBox);
  Button go=Ui.button(host,"Buscar",true);go.setOnClickListener(v->{query=searchBox.getText().toString().trim();limit=60;refresh();host.dismissKeyboard();});searchRow.addView(go);
  searchBox.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){query=s.toString().trim();limit=60;refresh();}});
  ScrollView scroll=new ScrollView(host);scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1f));view.addView(scroll);
  body=Ui.column(host);Ui.pad(body,host,14);scroll.addView(body);
 }
 void refresh(){
  if(body==null)return;body.removeAllViews();
  List<JSONObject> entries=CatalogModel.allEntries(host);
  List<SearchEngine.App> apps=new ArrayList<>();Map<SearchEngine.App,JSONObject> byApp=new IdentityHashMap<>();
  for(JSONObject e:entries){SearchEngine.App a=CatalogModel.toApp(e);apps.add(a);byApp.put(a,e);}
  // Collections row
  HorizontalScrollView collectionsScroll=new HorizontalScrollView(host);LinearLayout collectionsRow=Ui.row(host);collectionsScroll.addView(collectionsRow);body.addView(collectionsScroll);
  addCollectionChip(collectionsRow,"","Todas");
  for(String[] p:PRACTICAL)addCollectionChip(collectionsRow,p[0],p[1]);
  for(CuratedCollections.Def d:host.uiCollections().defs)addCollectionChip(collectionsRow,d.id,d.title);
  // Category + sort rows (only meaningful without a collection filter)
  List<String> categories=new ArrayList<>();categories.add("Todas");for(SearchEngine.App a:apps){String g=SearchEngine.group(a);if(!categories.contains(g))categories.add(g);}
  HorizontalScrollView catScroll=new HorizontalScrollView(host);LinearLayout catRow=Ui.row(host);catScroll.addView(catRow);body.addView(catScroll);
  for(String c:categories){Button chip=Ui.chip(host,c,c.equals(category));chip.setOnClickListener(v->{category=c;limit=60;refresh();});catRow.addView(chip);}
  LinearLayout sortRow=Ui.row(host);sortRow.setLayoutParams(Ui.wrapTop(6,host));body.addView(sortRow);
  for(String[] s:new String[][]{{"name","Nombre"},{"stars","Estrellas"},{"new","Novedades"}}){Button chip=Ui.chip(host,s[1],s[0].equals(sort));chip.setOnClickListener(v->{sort=s[0];refresh();});sortRow.addView(chip);}
  Button light=Ui.chip(host,"Menos de 20 MB",lightOnly);light.setOnClickListener(v->{lightOnly=!lightOnly;refresh();});sortRow.addView(light);
  // Filter + unify
  List<String> abis=Arrays.asList(android.os.Build.SUPPORTED_ABIS);int sdk=android.os.Build.VERSION.SDK_INT;
  List<SearchEngine.App> pool=new ArrayList<>();
  for(SearchEngine.App a:apps){
   if(!collectionId.isEmpty()&&!host.uiCollections().matches(a,collectionId))continue;
   if(!category.equals("Todas")&&!SearchEngine.group(a).equals(category))continue;
   if(lightOnly&&!SearchEngine.matchesCollection(a,"small",abis,sdk))continue;
   pool.add(a);
  }
  SearchEngine.Plan plan=SearchEngine.searchPlan(query,pool,SearchEngine.searchWords(apps));
  List<SearchEngine.App> filtered=new ArrayList<>();
  for(SearchEngine.App a:pool)if(SearchEngine.needMatch(a,plan.term))filtered.add(a);
  Map<String,String> installed=CatalogModel.installedRepoByPackage(host);
  List<SearchEngine.Unified> unified=SearchEngine.unified(filtered,installed,abis,sdk);
  unified.sort((x,y)->{
   if(!query.isEmpty()){int byScore=Integer.compare(SearchEngine.searchScore(y.best,plan.term),SearchEngine.searchScore(x.best,plan.term));if(byScore!=0)return byScore;}
   if(sort.equals("stars"))return Long.compare(SearchEngine.popularity(y.best,Collections.emptyMap()),SearchEngine.popularity(x.best,Collections.emptyMap()));
   if(sort.equals("new"))return Long.compare(y.updatedAt,x.updatedAt);
   return x.best.name.compareToIgnoreCase(y.best.name);
  });
  if(!query.isEmpty()){
   if(!plan.original.isEmpty())body.addView(Ui.caption(host,"Resultados para «"+plan.term+"» · buscaste «"+plan.original+"»"));
   body.addView(Ui.caption(host,SearchEngine.needExplanation(plan.term)));
   List<String> suggestions=SearchEngine.searchSuggestions(query,apps);
   if(!suggestions.isEmpty()){LinearLayout sugRow=Ui.row(host);for(String name:suggestions){Button chip=Ui.chip(host,name,false);chip.setOnClickListener(v->{searchBox.setText(name);query=name;refresh();});sugRow.addView(chip);}body.addView(sugRow);}
   TextView head=Ui.heading(host,"Resultados");head.setLayoutParams(Ui.wrapTop(10,host));body.addView(head);
   body.addView(Ui.caption(host,unified.size()+" coincidencias en el catálogo guardado"));
  } else if(collectionId.isEmpty()){
   TextView featuredTitle=Ui.heading(host,"Nuestras apps");featuredTitle.setLayoutParams(Ui.wrapTop(10,host));body.addView(featuredTitle);
   body.addView(Ui.caption(host,"Las apps de la casa, siempre verificadas y al día."));
   for(JSONObject featured:host.featuredEntries())body.addView(appRow(featured));
   TextView allTitle=Ui.heading(host,"Catálogo");allTitle.setLayoutParams(Ui.wrapTop(14,host));body.addView(allTitle);
  } else {
   String title=collectionTitle();TextView head=Ui.heading(host,title);head.setLayoutParams(Ui.wrapTop(10,host));body.addView(head);
  }
  int shown=0;
  for(SearchEngine.Unified u:unified){if(shown++>=limit)break;body.addView(appRow(byApp.get(u.best)));}
  if(unified.isEmpty())body.addView(Ui.body(host,"No hay coincidencias en el catálogo guardado. Prueba con otras palabras o busca más resultados."));
  if(unified.size()>limit){Button more=Ui.button(host,"Mostrar más",false);more.setOnClickListener(v->{limit+=60;refresh();});body.addView(more);}
  if(!query.isEmpty()){
   Button remote=Ui.button(host,ui.busy?"Buscando…":"Buscar más resultados en línea",true);remote.setEnabled(!ui.busy);remote.setLayoutParams(Ui.wrapTop(12,host));
   remote.setOnClickListener(v->host.search(query));body.addView(remote);
  }
  Button add=Ui.button(host,"Tengo el enlace de la app",false);add.setLayoutParams(Ui.wrapTop(8,host));add.setOnClickListener(v->addDialog());body.addView(add);
  Button discover=Ui.button(host,"Descubrir proyectos nuevos",false);discover.setLayoutParams(Ui.wrapTop(8,host));discover.setOnClickListener(v->host.browseGithub("new"));body.addView(discover);
 }
 void addCollectionChip(LinearLayout row,String id,String label){Button chip=Ui.chip(host,label,id.equals(collectionId));chip.setOnClickListener(v->{collectionId=id;limit=60;refresh();});row.addView(chip);}
 String collectionTitle(){for(String[] p:PRACTICAL)if(p[0].equals(collectionId))return p[1];CuratedCollections.Def d=host.uiCollections().find(collectionId);return d==null?"Colección":d.title;}
 void addDialog(){
  EditText field=new EditText(host);field.setHint("propietario/aplicación o su enlace");field.setSingleLine(true);
  new android.app.AlertDialog.Builder(host).setTitle("Añadir una app").setMessage("Pega el enlace del proyecto o escribe propietario/aplicación. Kivo comprobará si publica un APK válido.").setView(field)
   .setPositiveButton("Añadir",(d,w)->{String text=field.getText().toString().trim();if(!text.isEmpty())host.add(text);}).setNegativeButton("Cancelar",null).show();
 }
 View appRow(JSONObject entry){
  LinearLayout row=Ui.row(host);Ui.pad(row,host,10);row.setBackgroundColor(Ui.surface());row.setLayoutParams(Ui.wrapTop(8,host));
  ImageView icon=Ui.iconView(host,44);row.addView(icon);Ui.loadIcon(host,entry.optString("repo"),icon);
  LinearLayout texts=Ui.column(host);texts.setLayoutParams(new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));texts.setPadding(Ui.dp(host,10),0,0,0);row.addView(texts);
  SearchEngine.App app=CatalogModel.toApp(entry);
  texts.addView(Ui.body(host,app.name));
  if(!app.description.isEmpty()){TextView desc=Ui.caption(host,app.description);desc.setMaxLines(2);desc.setEllipsize(TextUtils.TruncateAt.END);texts.addView(desc);}
  SearchEngine.Asset recommended=SearchEngine.recommended(app,Arrays.asList(android.os.Build.SUPPORTED_ABIS),android.os.Build.VERSION.SDK_INT);
  StringBuilder meta=new StringBuilder();
  if(recommended!=null&&recommended.size>0)meta.append(Ui.sizeText(recommended.size));
  if(!app.version.isEmpty()){if(meta.length()>0)meta.append(" · ");meta.append("v").append(app.version);}
  JSONObject installedRow=app.pkg.isEmpty()?null:CatalogModel.installedRow(host,app.pkg);
  if(installedRow!=null&&installedRow.optBoolean("installed")){if(meta.length()>0)meta.append(" · ");meta.append(installedRow.optBoolean("updateAvailable")?"Actualización disponible":"Instalada");}
  if(meta.length()>0)texts.addView(Ui.caption(host,meta.toString()));
  row.setOnClickListener(v->ui.showDetail(entry));
  return row;
 }
}
