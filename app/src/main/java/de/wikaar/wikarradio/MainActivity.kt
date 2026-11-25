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
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private val Navy=Color(0xFF071525); private val Panel=Color(0xFF102A45); private val Cyan=Color(0xFF19BDEB)

private val StationSaver = listSaver<RadioStation?, String>(
 save={s->if(s==null)emptyList() else listOf(s.id,s.name,s.country,s.tags,s.streamUrl,s.favicon)},
 restore={l->if(l.size==6)RadioStation(l[0],l[1],l[2],l[3],l[4],l[5]) else null})

/** Ranged GET that follows redirects manually (also http→https, which HttpURLConnection refuses to follow). */
private fun streamResponds(start:String):Boolean{
 var address=start
 repeat(5){
  val c=try{URL(address).openConnection() as HttpURLConnection}catch(_:Exception){return false}
  try{
   c.instanceFollowRedirects=false;c.connectTimeout=5000;c.readTimeout=5000;c.requestMethod="GET"
   c.setRequestProperty("Range","bytes=0-0");c.setRequestProperty("User-Agent","WikarRadio/0.4.1")
   val code=c.responseCode
   if(code in 300..399){val location=c.getHeaderField("Location")?:return false;address=URL(URL(address),location).toString()}
   else return code in 200..299||code==416
  }catch(e:IOException){
   // SHOUTcast v1 answers "ICY 200 OK" — the server is alive even if the status line is non-standard.
   return e.message?.contains("ICY",true)==true
  }finally{c.disconnect()}
 }
 return false
}

class MainActivity:ComponentActivity(){
 private var controllerFuture:ListenableFuture<MediaController>?=null
 private var controller:MediaController?=null
 private var pendingStation:RadioStation?=null
 private val playbackError=mutableStateOf(false)
 private val playerListener=object:Player.Listener{
  override fun onPlayerError(error:PlaybackException){playbackError.value=true}
  override fun onIsPlayingChanged(isPlaying:Boolean){if(isPlaying)playbackError.value=false}
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val token=SessionToken(this,ComponentName(this,RadioPlaybackService::class.java))
  val future=MediaController.Builder(this,token).buildAsync(); controllerFuture=future
  future.addListener({
   val c=try{future.get()}catch(_:Exception){null}
   if(c!=null&&!isDestroyed){controller=c;c.addListener(playerListener);pendingStation?.let{pendingStation=null;playStation(it)}}
  },MoreExecutors.directExecutor())
  val prefs=getSharedPreferences(SETTINGS_PREFS,MODE_PRIVATE); val db=FavoritesDatabase.get(this)
  setContent {
   val repo= remember{RadioRepository()}; val scope= rememberCoroutineScope()
   val favFlow=remember{db.favoritesDao().observeAll()}
   val favRows by favFlow.collectAsState(initial= emptyList()); val favIds=remember(favRows){favRows.map{it.id}.toSet()}
   var stations by remember{mutableStateOf<List<RadioStation>>(emptyList())}; var selected by rememberSaveable(stateSaver=StationSaver){mutableStateOf<RadioStation?>(null)}
   var query by rememberSaveable{mutableStateOf("")}; var country by rememberSaveable{mutableStateOf("All")}; var cont by rememberSaveable{mutableStateOf("All")}
   var favOnly by rememberSaveable{mutableStateOf(false)}; var countryMenu by remember{mutableStateOf(false)}; var contMenu by remember{mutableStateOf(false)}
   var settings by rememberSaveable{mutableStateOf(false)}; var langMenu by remember{mutableStateOf(false)}
   var loading by remember{mutableStateOf(true)}; var error by remember{mutableStateOf<String?>(null)}; var diag by remember{mutableStateOf<String?>(null)}; var checking by remember{mutableStateOf(false)}
   var dark by remember{mutableStateOf(prefs.getBoolean("dark_theme",true))}; var lang by remember{mutableStateOf(prefs.getString("language","en")?:"en")}
   var wallpaper by remember{mutableStateOf(prefs.getString("wallpaper_uri",null))}
   val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->if(uri!=null){try{contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};wallpaper=uri.toString();prefs.edit().putString("wallpaper_uri",wallpaper).apply()}}
   val q=query.trim()
   LaunchedEffect(q){
    if(q.isNotEmpty())delay(450)
    loading=true;error=null
    try{stations=if(q.isEmpty())repo.popularStations() else repo.search(q);loading=false}
    catch(e:CancellationException){throw e}
    catch(e:Exception){error=e.localizedMessage?:tr("networkError",lang);loading=false}
   }
   val source=if(favOnly)favRows.map{it.toRadioStation()}else stations
   val countries=remember(source){source.map{it.country}.filter{it.isNotBlank()}.distinct().sorted()}
   val shown=source.filter{s->(country=="All"||s.country==country)&&(cont=="All"||continent(s.country)==cont)&&(q.isEmpty()||s.name.contains(q,true)||s.country.contains(q,true)||s.tags.contains(q,true))}
   val status=if(playbackError.value)tr("playError",lang) else diag
   MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=Cyan,background=Navy,surface=Panel)else lightColorScheme(primary=Color(0xFF078BC7))){
    Box(Modifier.fillMaxSize()){
     if(!wallpaper.isNullOrBlank()){AsyncImage(model=Uri.parse(wallpaper),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop);Box(Modifier.fillMaxSize().background(if(dark)Color(0xCC071525)else Color(0xCCFFFFFF)))}
     Surface(Modifier.fillMaxSize(),color=Color.Transparent){
      // safeDrawing keeps content clear of status/navigation bars (Android 15 forces edge-to-edge for targetSdk 35).
      Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(15.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Radio,null,tint=Cyan,modifier=Modifier.size(32.dp));Spacer(Modifier.width(8.dp));Text("Wikar ",fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Radio",fontSize=25.sp,fontWeight=FontWeight.Bold,color=Cyan);Spacer(Modifier.weight(1f));TextButton(onClick={settings=true}){Text("⚙")};TextButton(onClick={dark=!dark;prefs.edit().putBoolean("dark_theme",dark).apply()}){Text(if(dark)"☀" else "☾")}}
       Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=.94f))){
        Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally){
         Text(tr("now",lang),color=Cyan,fontSize=11.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(7.dp));Text(selected?.name?:tr("choose",lang),fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=1)
         Text(selected?.let{listOf(it.country,it.tags).filter(String::isNotBlank).joinToString(" · ")}?:tr("world",lang),color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1)
         Spacer(Modifier.height(8.dp));FilledIconButton(onClick={selected?.let{playStation(it)}},enabled=selected!=null,modifier=Modifier.size(52.dp)){Icon(Icons.Default.PlayArrow,null)}
         val current=selected
         Text(if(current==null)tr("ready",lang) else if(current.streamUrl.startsWith("https://",true))"HTTPS" else tr("httpFallback",lang),color=Cyan,fontSize=11.sp)
         if(status!=null)Text(status,fontSize=12.sp,color=Cyan)
         if(current!=null)TextButton(enabled=!checking,onClick={val stream=current.streamUrl;checking=true;diag=tr("checking",lang);scope.launch{
          val ok=withContext(Dispatchers.IO){streamResponds(stream)}
          diag=tr(if(ok)"online" else "offline",lang);checking=false
         }}){Text(tr("diagnose",lang))}
        }
       }
       Spacer(Modifier.height(10.dp));OutlinedTextField(value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text(tr("search",lang))},leadingIcon={Icon(Icons.Default.Search,null)})
       Row(verticalAlignment=Alignment.CenterVertically){
        Box{OutlinedButton(onClick={countryMenu=true},contentPadding=PaddingValues(horizontal=8.dp,vertical=3.dp)){Text(if(country=="All")"${tr("country",lang)}: ${tr("all",lang)}" else country,maxLines=1)}
         DropdownMenu(expanded=countryMenu,onDismissRequest={countryMenu=false}){DropdownMenuItem(text={Text(tr("allCountries",lang))},onClick={country="All";countryMenu=false});countries.forEach{c->DropdownMenuItem(text={Text(c)},onClick={country=c;countryMenu=false})}}
        }
        Spacer(Modifier.width(5.dp))
        Box{OutlinedButton(onClick={contMenu=true},contentPadding=PaddingValues(horizontal=8.dp,vertical=3.dp)){Text(if(cont=="All")"${tr("continent",lang)}: ${tr("all",lang)}" else tr(cont,lang),maxLines=1)}
         DropdownMenu(expanded=contMenu,onDismissRequest={contMenu=false}){listOf("All","Europe","Asia","North America","South America","Africa","Oceania","Other").forEach{c->DropdownMenuItem(text={Text(if(c=="All")tr("allContinents",lang)else tr(c,lang))},onClick={cont=c;contMenu=false})}}
        }
       }
       Row(verticalAlignment=Alignment.CenterVertically){FilterChip(selected=favOnly,onClick={favOnly=!favOnly},label={Text("♥ ${tr("favorites",lang)}")});Spacer(Modifier.weight(1f));Text("${shown.size} · ${favIds.size} ${tr("saved",lang)}",color=Cyan,fontSize=12.sp)}
       Text(if(favOnly)tr("favorites",lang)else if(q.isEmpty())tr("popular",lang)else tr("results",lang),fontSize=18.sp,fontWeight=FontWeight.Bold)
       if(loading&&!favOnly)LinearProgressIndicator(Modifier.fillMaxWidth());error?.let{Text(it,color=MaterialTheme.colorScheme.error,fontSize=12.sp)}
       if(shown.isEmpty()&&(favOnly||!loading))Text(if(favOnly)tr("emptyFav",lang)else tr("empty",lang),Modifier.padding(14.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
       LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(vertical=7.dp)){
        items(shown,key={it.id}){s->Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=.94f)),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth().clickable{selected=s;diag=null;playStation(s)}){
         Row(Modifier.padding(11.dp),verticalAlignment=Alignment.CenterVertically){AsyncImage(model=s.favicon.takeIf{it.startsWith("http")},contentDescription=null,modifier=Modifier.size(34.dp),contentScale=ContentScale.Fit);Spacer(Modifier.width(9.dp));Column(Modifier.weight(1f)){Text(s.name,fontWeight=FontWeight.SemiBold,maxLines=1);Text(s.country.ifBlank{tr("worldwide",lang)}+" · "+tr(continent(s.country),lang),color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp,maxLines=1)}
          IconButton(onClick={scope.launch{if(s.id in favIds)db.favoritesDao().remove(s.id)else db.favoritesDao().save(FavoriteStation.from(s))}}){Icon(if(s.id in favIds)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(s.id in favIds)Color(0xFFFF6685)else Cyan)}
         }
        }}
       }
      }
     }
     if(settings)AlertDialog(onDismissRequest={settings=false},title={Text(tr("settings",lang))},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text(tr("language",lang),fontWeight=FontWeight.Bold);Box{OutlinedButton(onClick={langMenu=true}){Text(when(lang){"ru"->"Русский";"de"->"Deutsch";else->"English"})};DropdownMenu(expanded=langMenu,onDismissRequest={langMenu=false}){listOf("en" to "English","ru" to "Русский","de" to "Deutsch").forEach{(code,name)->DropdownMenuItem(text={Text(name)},onClick={lang=code;prefs.edit().putString("language",code).apply();langMenu=false;RadioWidgetProvider.updateAll(this@MainActivity)})}}}
      Text(tr("theme",lang),fontWeight=FontWeight.Bold);Row(verticalAlignment=Alignment.CenterVertically){Text(if(dark)tr("dark",lang) else tr("light",lang));Spacer(Modifier.width(12.dp));Switch(checked=dark,onCheckedChange={dark=it;prefs.edit().putBoolean("dark_theme",it).apply()})}
      Button(onClick={picker.launch(arrayOf("image/*"))}){Text(tr("wallpaper",lang))}
      if(!wallpaper.isNullOrBlank())TextButton(onClick={wallpaper=null;prefs.edit().remove("wallpaper_uri").apply()}){Text(tr("clearWallpaper",lang))}
     }},confirmButton={TextButton(onClick={settings=false}){Text("OK")}})
    }
   }
  }
 }
 private fun playStation(s:RadioStation){
  val c=controller
  if(c==null){pendingStation=s;return} // controller still connecting: play as soon as it is ready
  playbackError.value=false
  c.setMediaItem(s.toMediaItem());c.prepare();c.play()
 }
 override fun onDestroy(){controller?.removeListener(playerListener);controller=null;controllerFuture?.let{MediaController.releaseFuture(it)};controllerFuture=null;super.onDestroy()}
}
