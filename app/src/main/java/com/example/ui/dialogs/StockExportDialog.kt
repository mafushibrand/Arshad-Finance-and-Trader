package com.example.ui.dialogs

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.InventoryItem
import com.example.ui.theme.IncomeGreen
import com.example.util.BusinessProfile
import com.example.util.StockExportImportUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StockExportDialog(
  items: List<InventoryItem>,
  currencySymbol: String,
  businessProfile: BusinessProfile,
  isUrdu: Boolean = false,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  fun w(en:String,ur:String)=if(isUrdu)ur else en
  val scrollState = rememberScrollState()
  var searchQuery by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
  var lowStockOnly by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
  val filteredItems = remember(items,searchQuery,lowStockOnly) { items.filter { item ->
    (searchQuery.isBlank() || item.name.contains(searchQuery,true) || item.barcode.contains(searchQuery,true) || item.category.contains(searchQuery,true)) &&
      (!lowStockOnly || item.currentStock <= item.lowStockThreshold)
  } }

  val calendar = Calendar.getInstance()
  val dayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(calendar.time)
  val yearStr = SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.time)
  val dateFormatted = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(calendar.time)

  val totalQuantity = filteredItems.sumOf { it.currentStock }
  val totalValuation = filteredItems.sumOf { it.currentStock * it.costPrice }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        // Keep the export sheet inside the available screen height. Its content
        // remains scrollable, so the format and download actions never fall
        // below the visible dialog on shorter phones or with large font sizes.
        .heightIn(max = 720.dp)
        .clip(RoundedCornerShape(24.dp))
        .testTag("stock_export_dialog"),
      color = MaterialTheme.colorScheme.surface
    ) {
      Column(
        modifier = Modifier
          .padding(20.dp)
          .verticalScroll(scrollState)
      ) {
        // Top Header with Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFE0F2FE)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Download Stock",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = w("Download Stock List","اسٹاک لسٹ ڈاؤن لوڈ کریں"),
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              )
              Text(
                text = w("Download your stock list in multiple formats","اسٹاک لسٹ مختلف فارمیٹس میں ڈاؤن لوڈ کریں"),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }

          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Report Top Header Preview Info Card
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "🏬 ${businessProfile.businessName}",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              )
              Text(
                text = "YEAR: $yearStr",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFBBF24)
                )
              )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
              text = "📅 Date: $dateFormatted ($dayName) • ${filteredItems.size} Products",
              style = MaterialTheme.typography.bodySmall.copy(
                color = Color.White.copy(alpha = 0.85f)
              )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text(
                  text = "Total Units",
                  style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.7f))
                )
                Text(
                  text = String.format("%,.0f Qty", totalQuantity),
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                  )
                )
              }

              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = w("Stock cost valuation", "اسٹاک کی لاگت کے مطابق مالیت"),
                  style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.7f))
                )
                Text(
                  text = "$currencySymbol ${String.format("%,.0f", totalValuation)}",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreen
                  )
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value=searchQuery,onValueChange={searchQuery=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text(w("Search product, barcode or category","پروڈکٹ، بارکوڈ یا قسم تلاش کریں"))},leadingIcon={Icon(Icons.Default.Storage,null)})
        FilterChip(selected=lowStockOnly,onClick={lowStockOnly=!lowStockOnly},label={Text(w("Low stock only","صرف کم اسٹاک"))})
        Text(w("Preview • ${filteredItems.size} products","پیش منظر • ${filteredItems.size} پروڈکٹس"),fontWeight=FontWeight.Bold)
        if(filteredItems.isEmpty()) Text(w("No products match these filters.","ان فلٹرز کے مطابق کوئی پروڈکٹ نہیں۔"),color=MaterialTheme.colorScheme.error)
        filteredItems.take(10).forEachIndexed { index,item ->
          Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("${index+1}. ${item.name}",fontWeight=FontWeight.SemiBold);Text("${item.category} • ${item.barcode}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
            Column(horizontalAlignment=Alignment.End) { Text("${item.currentStock} ${item.unit}",fontWeight=FontWeight.Bold);Text(w("Sale value: ","فروخت کی مالیت: ")+"$currencySymbol ${String.format("%,.0f",item.currentStock*item.salePrice)}",style=MaterialTheme.typography.bodySmall) }
          }
          if(index<filteredItems.take(10).lastIndex) androidx.compose.material3.HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
        }
        if(filteredItems.size>10) Text(w("Showing first 10 items in preview; export includes all filtered products.","پیش منظر میں پہلے ۱۰ آئٹمز؛ ایکسپورٹ میں تمام فلٹر شدہ پروڈکٹس شامل ہوں گے۔"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = w("Select export format","ایکسپورٹ فارمیٹ منتخب کریں"),
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 1. PDF Document
        ExportOptionTile(
          icon = Icons.Default.Description,
          iconBg = Color(0xFFFEE2E2),
          iconTint = Color(0xFFDC2626),
          title = "PDF Report (.pdf)",
          subtitle = "Shop Header, Sr#, Qty, Cost & Sale Price, Developer Footer",
          badge = "PRINT READY",
          onClick = {
            StockExportImportUtils.exportStockToPdf(context, filteredItems, currencySymbol, businessProfile)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Excel (.csv / .xlsx)
        ExportOptionTile(
          icon = Icons.Default.TableChart,
          iconBg = Color(0xFFDCFCE7),
          iconTint = Color(0xFF16A34A),
          title = "Excel Workbook (.xlsx)",
          subtitle = "Native Excel workbook with numeric stock, cost, sale and profit columns",
          badge = "EXCEL / SHEETS",
          onClick = {
            StockExportImportUtils.exportStockToXlsx(context, filteredItems, currencySymbol, businessProfile)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Image PNG
        ExportOptionTile(
          icon = Icons.Default.Image,
          iconBg = Color(0xFFFEF3C7),
          iconTint = Color(0xFFD97706),
          title = "Stock Report Image (.png)",
          subtitle = "High-definition photo graphic card for quick sharing",
          badge = "HQ IMAGE",
          onClick = {
            StockExportImportUtils.exportStockToImage(context, filteredItems, currencySymbol, businessProfile, Bitmap.CompressFormat.PNG)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Image JPEG
        ExportOptionTile(
          icon = Icons.Default.Image,
          iconBg = Color(0xFFF3E8FF),
          iconTint = Color(0xFF9333EA),
          title = "Compressed Photo (.jpeg / .jpg)",
          subtitle = "Small file size image for fast messaging and saving",
          badge = "JPEG",
          onClick = {
            StockExportImportUtils.exportStockToImage(context, filteredItems, currencySymbol, businessProfile, Bitmap.CompressFormat.JPEG)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5. WhatsApp Formatted Text
        ExportOptionTile(
          icon = Icons.Default.Send,
          iconBg = Color(0xFFD1FAE5),
          iconTint = Color(0xFF059669),
          title = "WhatsApp Text Report",
          subtitle = "Directly send formatted stock list with emojis to WhatsApp",
          badge = "WHATSAPP",
          onClick = {
            StockExportImportUtils.exportStockToWhatsAppText(context, filteredItems, currencySymbol, businessProfile)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 6. JSON Backup
        ExportOptionTile(
          icon = Icons.Default.Storage,
          iconBg = Color(0xFFE0E7FF),
          iconTint = MaterialTheme.colorScheme.primary,
          title = "Stock Data Export (.json)",
          subtitle = "Export the filtered stock records only; this is not a full app backup",
          badge = "STOCK DATA",
          onClick = {
            StockExportImportUtils.exportStockToJson(context, filteredItems, businessProfile)
            onDismiss()
          }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Prominent Developer Footer in Dialog
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "🌟 Developed by Muhammad Arshad, 0302-7761415",
              style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp
              )
            )
            Text(
              text = "All export files include Sr#, Date, Day, Year, Cost, Sale and Shop header",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
              )
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExportOptionTile(
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  title: String,
  subtitle: String,
  badge: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(46.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(iconBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(24.dp))
    }

    Spacer(modifier = Modifier.width(14.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp
          )
        )

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontSize = 9.sp
            )
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 11.5.sp
        )
      )
    }
  }
}
