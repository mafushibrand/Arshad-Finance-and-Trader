package com.example.ui.components

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Owner-controlled presentation preferences for the Home storefront. */
object HomeExperiencePrefs {
  private const val FILE = "arshad_home_experience"
  const val SLIDER_ENABLED = "slider_enabled"
  const val OFFER_ENABLED = "offer_enabled"
  const val OFFER_TITLE = "offer_title"
  const val OFFER_DISCOUNT = "offer_discount"
  const val BANNER_IMAGE_URL = "banner_image_url"
  const val DEMO_ENABLED = "demo_products_enabled"
  private const val SLIDES = "home_slides_json"
  private const val TOUR_SLIDES = "feature_tour_slides_json"
  const val TOUR_AUTOPLAY = "feature_tour_autoplay"

  fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
  fun enabled(context: Context, key: String, default: Boolean = true) =
    prefs(context).getBoolean(key, default)
  fun text(context: Context, key: String, default: String = "") =
    prefs(context).getString(key, default) ?: default
  fun put(context: Context, key: String, value: Boolean) {
    prefs(context).edit().putBoolean(key, value).apply()
  }
  fun put(context: Context, key: String, value: String) {
    prefs(context).edit().putString(key, value).apply()
  }
 fun defaults(personal:Boolean=false)=if(personal) listOf(HomePromoSlideConfig("khata","Your money, clearly tracked","اپنے پیسوں کا حساب","Track income and expenses","آمدن اور اخراجات","View khata","کھاتہ دیکھیں",action="KHATA")) else listOf(
 HomePromoSlideConfig("pos","Sell smarter, every day","ہر روز بہتر فروخت","Fast checkout and clear bills","تیز فروخت اور واضح بل","Start a sale","فروخت شروع کریں",action="POS"),
 HomePromoSlideConfig("products","Your products, in one place","آپ کی مصنوعات ایک جگہ","Search stock and prices","اسٹاک اور قیمتیں تلاش کریں","Explore products","مصنوعات دیکھیں",action="PRODUCTS"),
 HomePromoSlideConfig("services","Grow with services","سروسز کے ساتھ ترقی","Manage jobs and customers","کام اور گاہک منظم کریں","Explore services","سروسز دیکھیں",action="SERVICES"),
 HomePromoSlideConfig("sale","Special Offer • 20% OFF","خصوصی آفر • 20% رعایت","Sale products are waiting","رعایتی مصنوعات موجود ہیں","Shop Sale","سیل دیکھیں",isSale=true,action="PRODUCTS"))
 fun tourDefaults() = listOf(
   HomePromoSlideConfig("tour-khata", "Personal Khata", "ذاتی کھاتہ", "Track money given and received, balances and receipts.", "دی گئی اور وصول کی گئی رقم، بقایا اور رسیدیں سنبھالیں۔", action="KHATA"),
   HomePromoSlideConfig("tour-sales", "Sales and stock", "فروخت اور اسٹاک", "Bill products and services. Keep real-time stock on hand.", "سامان اور خدمات کے بل بنائیں اور اسٹاک پر نظر رکھیں۔", action="POS"),
   HomePromoSlideConfig("tour-cash", "Khata and Roznamcha", "کھاتہ اور روزنامچہ", "Manage customer balances, daily cash and expenses.", "گاہکوں کے حساب، روزانہ کیش اور اخراجات سنبھالیں۔", action="KHATA"),
   HomePromoSlideConfig("tour-products", "Shop products", "شاپ کی مصنوعات", "Browse the Digital Shop product catalog.", "ڈیجیٹل شاپ میں مصنوعات کا کیٹلاگ دیکھیں۔", isSale=true),
   HomePromoSlideConfig("tour-services", "Book services", "سروسز بک کریں", "Explore services, availability and bookings.", "سروسز، دستیابی اور بکنگ دیکھیں۔", isSale=true, action="SERVICES"),
   HomePromoSlideConfig("tour-studio", "Reports and Business Studio", "رپورٹس اور بزنس اسٹوڈیو", "Review business results and design invoices, letters and cards.", "کاروباری رپورٹیں دیکھیں اور انوائس، خط اور کارڈ بنائیں۔", action="SERVICES")
 )
 fun slides(c:Context,personal:Boolean=false) = readSlides(c, SLIDES, defaults(personal))
 fun tourSlides(c:Context) = readSlides(c, TOUR_SLIDES, tourDefaults())
 private fun readSlides(c:Context,key:String,fallback:List<HomePromoSlideConfig>):List<HomePromoSlideConfig>{val raw=prefs(c).getString(key,null)?:return fallback;return runCatching{val a=JSONArray(raw);(0 until a.length()).mapNotNull{i->val o=a.optJSONObject(i)?:return@mapNotNull null;HomePromoSlideConfig(o.optString("id",UUID.randomUUID().toString()),o.optString("titleEn"),o.optString("titleUr"),o.optString("subtitleEn"),o.optString("subtitleUr"),o.optString("buttonEn"),o.optString("buttonUr"),o.optString("imageUri"),o.optBoolean("isSale"),o.optBoolean("enabled",true),o.optString("action","PRODUCTS"))}.filter{it.enabled}}.getOrDefault(fallback)}
 fun saveSlides(c:Context,xs:List<HomePromoSlideConfig>) = writeSlides(c,SLIDES,xs)
 fun saveTourSlides(c:Context,xs:List<HomePromoSlideConfig>) = writeSlides(c,TOUR_SLIDES,xs)
 private fun writeSlides(c:Context,key:String,xs:List<HomePromoSlideConfig>){val a=JSONArray();xs.forEach{x->a.put(JSONObject().put("id",x.id).put("titleEn",x.titleEn).put("titleUr",x.titleUr).put("subtitleEn",x.subtitleEn).put("subtitleUr",x.subtitleUr).put("buttonEn",x.buttonEn).put("buttonUr",x.buttonUr).put("imageUri",x.imageUri).put("isSale",x.isSale).put("enabled",x.enabled).put("action",x.action))};prefs(c).edit().putString(key,a.toString()).apply()}
}


data class HomePromoSlideConfig(val id:String,val titleEn:String="",val titleUr:String="",val subtitleEn:String="",val subtitleUr:String="",val buttonEn:String="",val buttonUr:String="",val imageUri:String="",val isSale:Boolean=false,val enabled:Boolean=true,val action:String="PRODUCTS")
