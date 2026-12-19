package com.example.ui.screens
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.ui.FinanceUiState
import com.example.ui.components.*
import java.util.UUID
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun HomeSliderManagerScreen(state:FinanceUiState, tour: Boolean = false){
 val c=LocalContext.current;val ur=state.appLanguage==AppLanguage.URDU
 fun t(a:String,b:String)=if(ur)b else a
 var autoplay by remember{mutableStateOf(HomeExperiencePrefs.enabled(c,HomeExperiencePrefs.TOUR_AUTOPLAY))}
 var enabled by remember{mutableStateOf(HomeExperiencePrefs.enabled(c,HomeExperiencePrefs.SLIDER_ENABLED,true))}
 var demo by remember{mutableStateOf(HomeExperiencePrefs.enabled(c,HomeExperiencePrefs.DEMO_ENABLED,true))}
 var xs by remember{mutableStateOf(if (tour) HomeExperiencePrefs.tourSlides(c) else HomeExperiencePrefs.slides(c,state.appMode.name=="PERSONAL_KHATA"))}
 var old by remember{mutableStateOf<HomePromoSlideConfig?>(null)};var dialog by remember{mutableStateOf(false)}
 var en by remember{mutableStateOf("")};var urT by remember{mutableStateOf("")};var sub by remember{mutableStateOf("")};var urS by remember{mutableStateOf("")};var btn by remember{mutableStateOf("")};var urB by remember{mutableStateOf("")};var image by remember{mutableStateOf("")};var sale by remember{mutableStateOf(false)};var action by remember{mutableStateOf("PRODUCTS")}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null){runCatching{c.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)};image=u.toString()}}
 fun save(v:List<HomePromoSlideConfig>){xs=v;if (tour) HomeExperiencePrefs.saveTourSlides(c,v) else HomeExperiencePrefs.saveSlides(c,v)}
 fun edit(x:HomePromoSlideConfig?){old=x;en=x?.titleEn.orEmpty();urT=x?.titleUr.orEmpty();sub=x?.subtitleEn.orEmpty();urS=x?.subtitleUr.orEmpty();btn=x?.buttonEn.orEmpty();urB=x?.buttonUr.orEmpty();image=x?.imageUri.orEmpty();sale=x?.isSale?:false;action=x?.action?:"PRODUCTS";dialog=true}
 LazyColumn(contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Text(if (tour) t("Feature tour ads","تعارفی اشتہارات") else t("Home sliders & demo controls","ہوم سلائیڈرز اور ڈیمو کنٹرول"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text(t("Add, edit, replace, reorder or remove banners. Image-only slides are supported.","بینرز شامل، تبدیل یا حذف کریں۔ صرف تصویر والا سلائیڈر بھی ممکن ہے۔"),style=MaterialTheme.typography.bodySmall)}
 if (tour) item { Row(verticalAlignment=Alignment.CenterVertically) { Text(t("Auto-play slides","سلائیڈز خود چلائیں"),Modifier.weight(1f)); Switch(autoplay,{autoplay=it;HomeExperiencePrefs.put(c,HomeExperiencePrefs.TOUR_AUTOPLAY,it)}) } }
 if (!tour) item{Card(shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(14.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(t("Show Home slider","ہوم سلائیڈر دکھائیں"),Modifier.weight(1f));Switch(enabled,{enabled=it;HomeExperiencePrefs.put(c,HomeExperiencePrefs.SLIDER_ENABLED,it)})};HorizontalDivider();Row(verticalAlignment=Alignment.CenterVertically){Text(t("Demo sample products","ڈیمو نمونہ پروڈکٹس"),Modifier.weight(1f));Switch(demo,{demo=it;HomeExperiencePrefs.put(c,HomeExperiencePrefs.DEMO_ENABLED,it)})}}}}
 item{Row(verticalAlignment=Alignment.CenterVertically){Text(if (tour) t("Feature Tour","تعارفی فیچرز") else t("Home banners","ہوم بینرز"),Modifier.weight(1f),style=MaterialTheme.typography.titleLarge);Button(onClick={edit(null)}){Icon(Icons.Default.Add,null);Text(t("Add","شامل کریں"))}}}
 items(xs,key={it.id}){x->Card(shape=RoundedCornerShape(18.dp)){Column(Modifier.padding(10.dp)){if(x.imageUri.isNotBlank())AsyncImage(x.imageUri,null,Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Fit);Text(x.titleEn.ifBlank{t("Image-only banner","صرف تصویر والا بینر")},fontWeight=FontWeight.Bold);Text(if(x.isSale)"SALE" else x.action,style=MaterialTheme.typography.labelSmall);Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick={val i=xs.indexOfFirst{it.id==x.id};if(i>0)save(xs.toMutableList().also{val v=it.removeAt(i);it.add(i-1,v)})}){Icon(Icons.Default.KeyboardArrowUp,null)};IconButton(onClick={val i=xs.indexOfFirst{it.id==x.id};if(i>=0&&i<xs.lastIndex)save(xs.toMutableList().also{val v=it.removeAt(i);it.add(i+1,v)})}){Icon(Icons.Default.KeyboardArrowDown,null)};Spacer(Modifier.weight(1f));IconButton(onClick={edit(x)}){Icon(Icons.Default.Edit,null)};IconButton(onClick={save(xs.filterNot{it.id==x.id})}){Icon(Icons.Default.Delete,null,tint=MaterialTheme.colorScheme.error)}}}}}
 if (tour) item { TextButton(onClick={save(HomeExperiencePrefs.tourDefaults())}) { Text(t("Restore default slides","اصل سلائیڈز بحال کریں")) } }
 item{OutlinedButton(onClick={save(emptyList())},Modifier.fillMaxWidth()){Icon(Icons.Default.DeleteSweep,null);Text(t("Remove all slides","تمام سلائیڈرز حذف کریں"))}}
 }
 if(dialog)AlertDialog(onDismissRequest={dialog=false},title={Text(t("Add / edit slide","سلائیڈر شامل / تبدیل کریں") )},text={Column(Modifier.heightIn(max=490.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
 OutlinedButton(onClick={picker.launch(arrayOf("image/*"))},Modifier.fillMaxWidth()){Icon(Icons.Default.Image,null);Text(t("Upload / replace image","تصویر اپ لوڈ / تبدیل کریں"))}
 if(image.isNotBlank())AsyncImage(image,null,Modifier.fillMaxWidth().height(90.dp),contentScale=ContentScale.Fit)
 OutlinedTextField(en,{en=it},label={Text(t("Heading (optional)","عنوان (اختیاری)"))},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(urT,{urT=it},label={Text(t("Urdu heading","اردو عنوان"))},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(sub,{sub=it},label={Text(t("Description (optional)","تفصیل (اختیاری)"))},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(urS,{urS=it},label={Text(t("Urdu description","اردو تفصیل"))},modifier=Modifier.fillMaxWidth())
 if (!tour) {
 OutlinedTextField(btn,{btn=it},label={Text(t("Button name (optional)","بٹن کا نام (اختیاری)"))},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(urB,{urB=it},label={Text(t("Urdu button","اردو بٹن"))},modifier=Modifier.fillMaxWidth())
 Row(verticalAlignment=Alignment.CenterVertically){Text(t("SALE banner","سیل بینر"),Modifier.weight(1f));Switch(sale,{sale=it})}
 var menu by remember{mutableStateOf(false)}
 ExposedDropdownMenuBox(expanded=menu,onExpandedChange={menu=it}){OutlinedTextField(value=action,onValueChange={},readOnly=true,label={Text(t("Button action","بٹن کا عمل"))},modifier=Modifier.menuAnchor().fillMaxWidth(),trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(menu)});ExposedDropdownMenu(expanded=menu,onDismissRequest={menu=false}){listOf("PRODUCTS","POS","SERVICES","KHATA").forEach{v->DropdownMenuItem(text={Text(v)},onClick={action=v;menu=false})}}}
 } else {
 Row(verticalAlignment=Alignment.CenterVertically){Text(t("Show advertisement label","اشتہار کا لیبل دکھائیں"),Modifier.weight(1f));Switch(sale,{sale=it})}
 }
 }},confirmButton={TextButton(onClick={val x=HomePromoSlideConfig(old?.id?:UUID.randomUUID().toString(),en,urT,sub,urS,btn,urB,image,sale,true,action);save(if(old==null)xs+x else xs.map{if(it.id==x.id)x else it});dialog=false}){Text(t("Save","محفوظ کریں"))}},dismissButton={TextButton(onClick={dialog=false}){Text(t("Cancel","منسوخ"))}})
}
