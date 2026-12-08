package com.example.ui.components
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.AppMode
import kotlinx.coroutines.delay
@OptIn(ExperimentalFoundationApi::class)
@Composable fun HomePromoBannerSlider(appMode:AppMode,isUrdu:Boolean,onPosClick:()->Unit,onProductsClick:()->Unit,onServicesClick:()->Unit,onKhataClick:()->Unit,bannerImageUri:String=""){
 val c=LocalContext.current;val enabled=HomeExperiencePrefs.enabled(c,HomeExperiencePrefs.SLIDER_ENABLED,true);val xs=remember(appMode){HomeExperiencePrefs.slides(c,appMode==AppMode.PERSONAL_KHATA)}.filter{it.enabled};if(!enabled||xs.isEmpty())return
 val pager=rememberPagerState(pageCount={xs.size});LaunchedEffect(pager,xs.size){while(true){delay(5000);pager.animateScrollToPage((pager.currentPage+1)%xs.size)}}
 fun click(a:String):()->Unit=when(a){"POS"->onPosClick;"SERVICES"->onServicesClick;"KHATA"->onKhataClick;else->onProductsClick}
 Column(Modifier.fillMaxWidth().testTag("home_promo_banner_slider"),verticalArrangement=Arrangement.spacedBy(8.dp)){
 HorizontalPager(state=pager,modifier=Modifier.fillMaxWidth().height(190.dp),pageSpacing=10.dp){i->val x=xs[i];val img=x.imageUri.ifBlank{if(x.id=="sale")"" else bannerImageUri}
 Card(onClick=click(x.action),modifier=Modifier.fillMaxSize().testTag("home_promo_banner_$i"),shape=RoundedCornerShape(25.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primary),elevation=CardDefaults.cardElevation(5.dp)){
 Box(Modifier.fillMaxSize()){
 if(img.isNotBlank())AsyncImage(img,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)else AsyncImage(when(i%3){0->com.example.R.drawable.af_demo_grocery;1->com.example.R.drawable.af_demo_fashion;else->com.example.R.drawable.af_demo_electronics},null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
 val hasText=listOf(x.titleEn,x.titleUr,x.subtitleEn,x.subtitleUr,x.buttonEn,x.buttonUr).any{it.isNotBlank()};if(hasText)Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xD9002016),Color(0xA6002418),Color(0x12002418)))))
 if(x.isSale)Surface(Modifier.align(Alignment.TopEnd).padding(14.dp),shape=RoundedCornerShape(50),color=MaterialTheme.colorScheme.primary){Text(if(isUrdu)"سیل" else "SALE",Modifier.padding(horizontal=13.dp,vertical=6.dp),color=Color.White,fontWeight=FontWeight.ExtraBold)}
 if(hasText)Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.78f).padding(20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
 val title=if(isUrdu)x.titleUr.ifBlank{x.titleEn}else x.titleEn.ifBlank{x.titleUr};if(title.isNotBlank())Text(title,color=MaterialTheme.colorScheme.primaryContainer,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.ExtraBold,maxLines=2)
 val sub=if(isUrdu)x.subtitleUr.ifBlank{x.subtitleEn}else x.subtitleEn.ifBlank{x.subtitleUr};if(sub.isNotBlank())Text(sub,color=Color.White,style=MaterialTheme.typography.bodyMedium,maxLines=2)
 val btn=if(isUrdu)x.buttonUr.ifBlank{x.buttonEn}else x.buttonEn.ifBlank{x.buttonUr};if(btn.isNotBlank())Surface(shape=RoundedCornerShape(50),color=MaterialTheme.colorScheme.primaryContainer){Text(btn,Modifier.padding(horizontal=16.dp,vertical=9.dp),color=MaterialTheme.colorScheme.onPrimaryContainer,fontWeight=FontWeight.Bold)}
 }
 }}
 }
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){repeat(xs.size){i->val active=pager.currentPage==i;Box(Modifier.padding(horizontal=3.dp).size(if(active)22.dp else 7.dp,7.dp).clip(CircleShape).background(if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant).testTag("home_promo_dot_$i"))}}
 }
}
