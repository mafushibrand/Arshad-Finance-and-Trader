from pathlib import Path
import sys
p=Path(sys.argv[1])/"app/src/main/java/com/example/ui/screens/PremiumServicesScreen.kt"
s=p.read_text(encoding="utf-8")
if "Services studio & tools" in s:
    print("Premium Services studio already applied.")
else:
    old='''  var advanced by rememberSaveable { mutableStateOf(false) }
  if (advanced) {
    BackHandler { advanced = false }
    Column(modifier.fillMaxSize().background(Cream)) {
      TextButton(onClick = { advanced = false }, modifier = Modifier.padding(horizontal = 16.dp)) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(8.dp)); Text(uiState.word("Back to overview", "خلاصے پر واپس")) }
      LegacyServicesScreen(uiState = uiState, onAddOrUpdateService = onAddOrUpdateService, onDeleteService = onDeleteService, onToggleServiceDiscount = onToggleServiceDiscount, onToggleFeaturedService = onToggleFeaturedService, onSelectServiceCategory = onSelectServiceCategory, onUpdateShopBioData = onUpdateShopBioData, onAddServiceToCart = onAddServiceToCart, modifier = Modifier.weight(1f))
    }
    return
  }
  var search by rememberSaveable { mutableStateOf("") }
  var showEditor by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<ServiceItem?>(null) }
  var removal by remember { mutableStateOf<ServiceItem?>(null) }
'''
    new='''  var advanced by rememberSaveable { mutableStateOf(false) }
  var search by rememberSaveable { mutableStateOf("") }
  var showEditor by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<ServiceItem?>(null) }
  var removal by remember { mutableStateOf<ServiceItem?>(null) }
  if (advanced) {
    BackHandler { advanced = false }
    var advancedSearch by rememberSaveable { mutableStateOf("") }
    var showShopBio by remember { mutableStateOf(false) }
    var slipService by remember { mutableStateOf<ServiceItem?>(null) }
    val categories = listOf("ALL") + uiState.services.map { it.businessCategory }.distinct().sorted()
    val selectedCategory = categories.indexOf(uiState.selectedServiceCategory).coerceAtLeast(0)
    val activeCategory = categories[selectedCategory]
    val filtered = uiState.services.filter { service ->
      (activeCategory == "ALL" || service.businessCategory == activeCategory) &&
        (advancedSearch.isBlank() || service.name.contains(advancedSearch,true) || service.urduName.contains(advancedSearch,true) || service.description.contains(advancedSearch,true) || service.serviceType.contains(advancedSearch,true))
    }
    PremiumPage(uiState.word("Services studio & tools","سروسز مینجمنٹ اسٹوڈیو"),uiState.word("Manage categories, discounts, featured services and service slips","کیٹیگری، رعایت، نمایاں سروسز اور رسیدوں کا انتظام"),Icons.Default.Handyman,
      modifier,uiState.word("Shop profile","شاپ پروفائل"),{showShopBio=true},footer={Column(Modifier.padding(16.dp)){PremiumButton(uiState.word("Add new service","نئی سروس شامل کریں"),{editing=null;showEditor=true})}}) {
      item { TextButton(onClick={advanced=false}) { Icon(Icons.Default.ArrowBack,null); Spacer(Modifier.width(7.dp)); Text(uiState.word("Back to services","سروسز پر واپس")) } }
      item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Metric(uiState.word("All services","تمام سروسز"),uiState.services.size.toString(),MaterialTheme.colorScheme.primaryContainer,Modifier.weight(1f))
        Metric(uiState.word("Featured","نمایاں"),uiState.services.count { it.isFeatured }.toString(),MaterialTheme.colorScheme.secondaryContainer,Modifier.weight(1f))
        Metric(uiState.word("Discounts","رعایتیں"),uiState.services.count { it.isDiscountActive }.toString(),MaterialTheme.colorScheme.tertiaryContainer,Modifier.weight(1f))
      } }
      item { SearchBox(advancedSearch,uiState.word("Search service, category or description","سروس، کیٹیگری یا تفصیل تلاش کریں")){advancedSearch=it} }
      item { FilterRow(categories.map { if(it=="ALL") uiState.word("All categories","تمام کیٹیگریز") else it.replace('_',' ') },selectedCategory){index->onSelectServiceCategory(categories[index])} }
      if(filtered.isEmpty()) item { EmptyList(uiState.word("No services found","کوئی سروس نہیں ملی"),uiState.word("Add a service or change the category filter","سروس شامل کریں یا کیٹیگری فلٹر تبدیل کریں"),Icons.Default.Handyman) }
      items(filtered,key={it.id}) { service ->
        ListTile(if(uiState.appLanguage==AppLanguage.URDU) service.urduName.ifBlank { service.name } else service.name,
          "${service.businessCategory.replace('_',' ')} • ${service.unit} • ${service.description}",Icons.Default.Handyman,uiState.money(service.effectivePrice),Color(0xFFECE8FF),
          click={editing=service;showEditor=true},leadingEmoji=service.icon,imageUri=service.imageUri) {
          Row(Modifier.horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={onToggleFeaturedService(service.id)}) { Icon(if(service.isFeatured) Icons.Default.Star else Icons.Default.StarBorder,uiState.word("Featured","نمایاں"),tint=Forest) }
            IconButton(onClick={onToggleServiceDiscount(service.id,!service.isDiscountActive,if(service.isDiscountActive)null else service.discountPrice.takeIf { it>0 } ?: service.price*.9)}) { Icon(Icons.Default.LocalOffer,uiState.word("Discount","رعایت"),tint=if(service.isDiscountActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
            TextButton(onClick={onAddServiceToCart(service)}) { Icon(Icons.Default.AddShoppingCart,null); Text(uiState.word("Add to bill","بل میں شامل")) }
            IconButton(onClick={slipService=service}) { Icon(Icons.Default.ReceiptLong,uiState.word("Service slip","سروس رسید")) }
            IconButton(onClick={removal=service}) { Icon(Icons.Default.DeleteOutline,uiState.word("Delete","حذف"),tint=MaterialTheme.colorScheme.error) }
          }
        }
      }
    }
    if(showShopBio) ShopBioDataDialog(uiState.shopBioData,uiState.appLanguage==AppLanguage.URDU,{showShopBio=false}) { onUpdateShopBioData(it);showShopBio=false }
    slipService?.let { service -> InstantServiceSlipDialog(service,uiState.shopBioData,uiState.currencySymbol,uiState.appLanguage==AppLanguage.URDU){slipService=null} }
    if(showEditor) AddEditServiceDialog(editing,uiState.appLanguage==AppLanguage.URDU,uiState.currencySymbol,{showEditor=false},{onAddOrUpdateService(it);showEditor=false})
    removal?.let { service -> AlertDialog(onDismissRequest={removal=null},title={Text(uiState.word("Delete service?","سروس حذف کریں؟"))},text={Text(service.name)},confirmButton={TextButton(onClick={onDeleteService(service.id);removal=null}){Text(uiState.word("Delete","حذف"))}},dismissButton={TextButton(onClick={removal=null}){Text(uiState.word("Cancel","منسوخ"))}}) }
    return
  }
'''
    if old not in s: raise SystemExit("Services legacy advanced branch anchor mismatch")
    s=s.replace(old,new,1)
    p.write_text(s,encoding="utf-8")
    print("Replaced legacy Services More Tools with bilingual premium management studio.")
