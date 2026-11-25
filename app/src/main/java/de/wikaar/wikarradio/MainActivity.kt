package de.wikaar.wikarradio
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val Navy=Color(0xFF071525); private val Panel=Color(0xFF102A45); private val Cyan=Color(0xFF19BDEB)
private fun continent(country:String):String {
 val c=country.trim().lowercase()
 val groups=mapOf(
 "Europe" to listOf("germany","deutschland","france","united kingdom","england","italy","spain","poland","netherlands","belgium","switzerland","austria","ukraine","russia","sweden","norway","finland","denmark","portugal","greece","czech","romania","hungary","ireland","bulgaria","croatia","serbia","slovakia","slovenia","latvia","lithuania","estonia","iceland","luxembourg","cyprus","moldova","belarus","albania","montenegro","malta"),
 "Asia" to listOf("china","japan","india","south korea","korea","indonesia","thailand","vietnam","malaysia","singapore","philippines","pakistan","bangladesh","sri lanka","nepal","taiwan","israel","turkey","iran","iraq","saudi arabia","uae","qatar","kuwait","jordan","lebanon","armenia","azerbaijan","georgia","kazakhstan","uzbekistan","mongolia","cambodia","myanmar"),
 "North America" to listOf("united states","usa","canada","mexico","cuba","jamaica","haiti","dominican","panama","costa rica","guatemala","honduras","el salvador","nicaragua","bahamas","barbados","puerto rico"),
 "South America" to listOf("brazil","argentina","chile","peru","colombia","venezuela","ecuador","bolivia","paraguay","uruguay","guyana","suriname"),
 "Africa" to listOf("south africa","nigeria","egypt","kenya","ghana","morocco","algeria","tunisia","ethiopia","uganda","tanzania","senegal","cameroon","angola","zambia","zimbabwe","mozambique","madagascar","rwanda","sudan","libya"),
 "Oceania" to listOf("australia","new zealand","fiji","papua new guinea","samoa","tonga","vanuatu"))
 return groups.entries.firstOrNull{(_,names)->names.any{c==it||c.contains(it)}}?.key?:"Other"
}
private fun tr(k:String,l:String):String {
 val m=mapOf(
 "now" to listOf("NOW PLAYING","СЕЙЧАС ИГРАЕТ","JETZT LÄUFT"),"choose" to listOf("Choose your radio","Выберите радиостанцию","Wähle einen Sender"),
 "world" to listOf("Stations from around the world","Радиостанции со всего мира","Sender aus aller Welt"),"search" to listOf("Search stations worldwide","Поиск радиостанций","Sender weltweit suchen"),
 "allCountries" to listOf("All countries","Все страны","Alle Länder"),"allContinents" to listOf("All continents","Все континенты","Alle Kontinente"),
 "favorites" to listOf("Favorites","Избранное","Favoriten"),"popular" to listOf("Popular stations","Популярные станции","Beliebte Sender"),
 "results" to listOf("Search results","Результаты поиска","Suchergebnisse"),"saved" to listOf("saved","сохранено","gespeichert"),
 "emptyFav" to listOf("No favorites yet. Tap ♥ on a station to save it.","Пока нет избранного. Нажмите ♥ у станции.","Noch keine Favoriten. Tippe auf ♥ zum Speichern."),
 "empty" to listOf("No stations found.","Станции не найдены.","Keine Sender gefunden."),"settings" to listOf("Settings","Настройки","Einstellungen"),
 "language" to listOf("Language","Язык","Sprache"),"wallpaper" to listOf("Choose wallpaper","Выбрать обои","Hintergrundbild wählen"),
 "clearWallpaper" to listOf("Remove wallpaper","Убрать обои","Hintergrund entfernen"),"diagnose" to listOf("Check stream","Проверить поток","Stream prüfen"),
 "checking" to listOf("Checking…","Проверка…","Prüfe…"),"online" to listOf("Stream responds","Поток отвечает","Stream antwortet"),
 "offline" to listOf("Stream unavailable","Поток недоступен","Stream nicht erreichbar"),"theme" to listOf("Theme","Тема","Design"),
 "country" to listOf("Country","Страна","Land"),"continent" to listOf("Continent","Континент","Kontinent"))
 return m[k]?.get(when(l){"ru"->1;"de"->2;else->0})?:k
}
class MainActivity:ComponentActivity(){
 private var controller:MediaController?=null
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val token=SessionToken(this,ComponentName(this,RadioPlaybackService::class.java))
  val future=MediaController.Builder(this,token).buildAsync(); future.addListener({controller=future.get()},MoreExecutors.directExecutor())
  val prefs=getSharedPreferences("wikar-radio-settings",MODE_PRIVATE); val db=FavoritesDatabase.get(this)
  setContent {
   val repo= remember{RadioRepository()}; val scope= rememberCoroutineScope()
   val favRows by db.favoritesDao().observeAll().collectAsState(initial= emptyList()); val favIds=remember(favRows){favRows.map{it.id}.toSet()}
   var stations by remember{mutableStateOf<List<RadioStation>>(emptyList())}; var selected by remember{mutableStateOf<RadioStation?>(null)}
   var query by remember{mutableStateOf("")}; var country by remember{mutableStateOf("All")}; var cont by remember{mutableStateOf("All")}
   var favOnly by remember{mutableStateOf(false)}; var countryMenu by remember{mutableStateOf(false)}; var contMenu by remember{mutableStateOf(false)}
   var settings by remember{mutableStateOf(false)}; var langMenu by remember{mutableStateOf(false)}
   var loading by remember{mutableStateOf(true)}; var error by remember{mutableStateOf<String?>(null)}; var diag by remember{mutableStateOf<String?>(null)}; var checking by remember{mutableStateOf(false)}
   var dark by remember{mutableStateOf(prefs.getBoolean("dark_theme",true))}; var lang by remember{mutableStateOf(prefs.getString("language","en")?:"en")}
   var wallpaper by remember{mutableStateOf(prefs.getString("wallpaper_uri",null))}
   val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->if(uri!=null){try{contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};wallpaper=uri.toString();prefs.edit().putString("wallpaper_uri",wallpaper).apply()}}
   LaunchedEffect(query){delay(450);loading=true;error=null;try{stations=if(query.isBlank())repo.popularStations() else repo.search(query.trim())}catch(e:Exception){error=e.localizedMessage?:"Network error"};loading=false}
   val countries=remember(stations){stations.map{it.country}.filter{it.isNotBlank()}.distinct().sorted()}
   val source=if(favOnly)favRows.map{it.toRadioStation()}else stations
   val shown=source.filter{s->(country=="All"||s.country==country)&&(cont=="All"||continent(s.country)==cont)&&(query.isBlank()||s.name.contains(query,true)||s.country.contains(query,true)||s.tags.contains(query,true))}
   MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=Cyan,background=Navy,surface=Panel)else lightColorScheme(primary=Color(0xFF078BC7))){
    Box(Modifier.fillMaxSize()){
     if(!wallpaper.isNullOrBlank()){AsyncImage(model=Uri.parse(wallpaper),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop);Box(Modifier.fillMaxSize().background(if(dark)Color(0xCC071525)else Color(0xCCFFFFFF)))}
     Surface(Modifier.fillMaxSize(),color=Color.Transparent){
      Column(Modifier.fillMaxSize().padding(15.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Radio,null,tint=Cyan,modifier=Modifier.size(32.dp));Spacer(Modifier.width(8.dp));Text("Wikar ",fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Radio",fontSize=25.sp,fontWeight=FontWeight.Bold,color=Cyan);Spacer(Modifier.weight(1f));TextButton(onClick={settings=true}){Text("⚙")};TextButton(onClick={dark=!dark;prefs.edit().putBoolean("dark_theme",dark).apply()}){Text(if(dark)"☀" else "☾")}}
       Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=.94f))){
        Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally){
         Text(tr("now",lang),color=Cyan,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(7.dp));Text(selected?.name?:tr("choose",lang),fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=1)
         Text(selected?.let{listOf(it.country,it.tags).filter(String::isNotBlank).joinToString(" · ")}?:tr("world",lang),color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1)
         Spacer(Modifier.height(8.dp));FilledIconButton(onClick={selected?.let{playStation(it)}},enabled=selected!=null,modifier=Modifier.size(52.dp)){Icon(Icons.Default.PlayArrow,null)}
         Text(if(selected==null)"Ready" else if(selected!!.streamUrl.startsWith("https://"))"HTTPS" else "HTTP fallback",color=Cyan,fontSize=11.sp)
         if(diag!=null)Text(diag!!,fontSize=12.sp,color=Cyan)
         if(selected!=null)TextButton(enabled=!checking,onClick={val stream=selected!!.streamUrl;checking=true;diag=tr("checking",lang);scope.launch{
          val ok=withContext(Dispatchers.IO){try{val c=URL(stream).openConnection() as HttpURLConnection;c.connectTimeout=5000;c.readTimeout=5000;c.requestMethod="GET";c.setRequestProperty("Range","bytes=0-0");val code=c.responseCode;c.disconnect();code in 200..399}catch(_:Exception){false}}
          diag=tr(if(ok)"online" else "offline",lang);checking=false
         }}){Text(tr("diagnose",lang))}
        }
       }
       Spacer(Modifier.height(10.dp));OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text(tr("search",lang))},leadingIcon={Icon(Icons.Default.Search,null)})
       Row(verticalAlignment=Alignment.CenterVertically){
        Box{OutlinedButton(onClick={countryMenu=true},contentPadding=PaddingValues(horizontal=8.dp,vertical=3.dp)){Text(if(country=="All")"${tr("country",lang)}: all" else country,maxLines=1)}
         DropdownMenu(expanded=countryMenu,onDismissRequest={countryMenu=false}){DropdownMenuItem(text={Text(tr("allCountries",lang))},onClick={country="All";countryMenu=false});countries.forEach{c->DropdownMenuItem(text={Text(c)},onClick={country=c;countryMenu=false})}}
        }
        Spacer(Modifier.width(5.dp))
        Box{OutlinedButton(onClick={contMenu=true},contentPadding=PaddingValues(horizontal=8.dp,vertical=3.dp)){Text(if(cont=="All")"${tr("continent",lang)}: all" else cont,maxLines=1)}
         DropdownMenu(expanded=contMenu,onDismissRequest={contMenu=false}){listOf("All","Europe","Asia","North America","South America","Africa","Oceania","Other").forEach{c->DropdownMenuItem(text={Text(if(c=="All")tr("allContinents",lang)else c)},onClick={cont=c;contMenu=false})}}
        }
       }
       Row(verticalAlignment=Alignment.CenterVertically){FilterChip(selected=favOnly,onClick={favOnly=!favOnly},label={Text("♥ ${tr("favorites",lang)}")});Spacer(Modifier.weight(1f));Text("${shown.size} · ${favIds.size} ${tr("saved",lang)}",color=Cyan,fontSize=12.sp)}
       Text(if(favOnly)tr("favorites",lang)else if(query.isBlank())tr("popular",lang)else tr("results",lang),fontSize=18.sp,fontWeight=FontWeight.Bold)
       if(loading&&!favOnly)LinearProgressIndicator(Modifier.fillMaxWidth());error?.let{Text(it,color=MaterialTheme.colorScheme.error,fontSize=12.sp)}
       if(shown.isEmpty()&&!loading)Text(if(favOnly)tr("emptyFav",lang)else tr("empty",lang),Modifier.padding(14.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
       LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(vertical=7.dp)){
        items(shown,key={it.id}){s->Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=.94f)),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth().clickable{selected=s;diag=null;playStation(s)}){
         Row(Modifier.padding(11.dp),verticalAlignment=Alignment.CenterVertically){AsyncImage(model=s.favicon.takeIf{it.startsWith("http")},contentDescription=null,modifier=Modifier.size(34.dp),contentScale=ContentScale.Fit);Spacer(Modifier.width(9.dp));Column(Modifier.weight(1f)){Text(s.name,fontWeight=FontWeight.SemiBold,maxLines=1);Text(s.country.ifBlank{"Worldwide"}+" · "+continent(s.country),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp,maxLines=1)}
          IconButton(onClick={scope.launch{if(s.id in favIds)db.favoritesDao().remove(s.id)else db.favoritesDao().save(FavoriteStation.from(s))}}){Icon(if(s.id in favIds)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(s.id in favIds)Color(0xFFFF6685)else Cyan)}
         }
        }}
       }
      }
     }
     if(settings)AlertDialog(onDismissRequest={settings=false},title={Text(tr("settings",lang))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text(tr("language",lang),fontWeight=FontWeight.Bold);Box{OutlinedButton(onClick={langMenu=true}){Text(when(lang){"ru"->"Русский";"de"->"Deutsch";else->"English"})};DropdownMenu(expanded=langMenu,onDismissRequest={langMenu=false}){listOf("en" to "English","ru" to "Русский","de" to "Deutsch").forEach{(code,name)->DropdownMenuItem(text={Text(name)},onClick={lang=code;prefs.edit().putString("language",code).apply();langMenu=false})}}}
      Text(tr("theme",lang),fontWeight=FontWeight.Bold);Row(verticalAlignment=Alignment.CenterVertically){Text(if(dark)"Dark" else "Light");Spacer(Modifier.width(12.dp));Switch(checked=dark,onCheckedChange={dark=it;prefs.edit().putBoolean("dark_theme",it).apply()})}
      Button(onClick={picker.launch(arrayOf("image/*"))}){Text(tr("wallpaper",lang))}
      if(!wallpaper.isNullOrBlank())TextButton(onClick={wallpaper=null;prefs.edit().remove("wallpaper_uri").apply()}){Text(tr("clearWallpaper",lang))}
     }},confirmButton={TextButton(onClick={settings=false}){Text("OK")}})
    }
   }
  }
 }
 private fun playStation(s:RadioStation){val item=MediaItem.Builder().setUri(s.streamUrl).setMediaId(s.id).setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(s.name).setArtist(s.country).build()).build();controller?.setMediaItem(item);controller?.prepare();controller?.play()}
 override fun onDestroy(){controller?.release();super.onDestroy()}
}
