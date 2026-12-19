package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.data.model.UserRole
import com.example.ui.FinanceUiState
import com.example.ui.theme.ExpenseRed

@Composable
fun LegacySettingsScreen(
  uiState: FinanceUiState,
  onOpenShopProfile: () -> Unit,
  onOpenShopAccounts: () -> Unit,
  onAddAccountClick: () -> Unit = {},
  onOpenIndustryCatalog: () -> Unit,
  onLoadDemoData: () -> Unit,
  onResetData: () -> Unit,
  onSwitchRole: () -> Unit = {},
  onOpenEmployeePermissions: () -> Unit = {},
  onOpenTrialActivation: () -> Unit = {},
  onToggleSimulateLock: () -> Unit = {},
  onSelectAppMode: (AppMode) -> Unit = {},
  onToggleLanguage: () -> Unit = {},
  onOpenPendingScreenshots: () -> Unit = {},
  onExportStock: () -> Unit = {},
  onImportStock: () -> Unit = {},
  onOpenAuthDialog: () -> Unit = {},
  onToggleFbrTaxMode: () -> Unit = {},
  onOpenFbrTaxReport: () -> Unit = {},
  onOpenModeSelection: () -> Unit = {},
  onLogout: () -> Unit = {},
  onSelectBusinessCategory: (com.example.ui.components.BusinessCategoryItem) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val isUrdu = uiState.appLanguage == AppLanguage.URDU
  val profile = uiState.businessProfile
  val unconfiguredAccount = if (isUrdu) "درج نہیں" else "Not configured"
  val subscription = uiState.subscriptionState
  var showResetDialog by remember { mutableStateOf(false) }
  var showApkDownloadGuideDialog by remember { mutableStateOf(false) }

  if (showApkDownloadGuideDialog) {
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    AlertDialog(
      onDismissRequest = { showApkDownloadGuideDialog = false },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("📥", fontSize = 22.sp)
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (isUrdu) "تازہ ترین APK ڈاؤنلوڈ" else "Download Latest Version APK", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
      },
      text = {
        Column {
          Text(
            text = "تازہ ترین APK ڈاؤنلوڈ کرنے کے 2 آسان طریقے:",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBEDBC8)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "طریقہ نمبر 1 (براہ راست AI Studio مینیو سے):",
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = "اسکرین کے اوپر دائیں کونے میں تھری ڈاٹس (⋮) یا Settings مینیو دبائیں، اور 'Download APK' یا 'Export ZIP' منتخب کریں۔",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                lineHeight = 15.sp
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFF0FDF4),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "طریقہ نمبر 2 (لائیو کلاؤڈ ویب لنک):",
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = Color(0xFF166534)
              )
              Text(
                text = "https://ais-pre-7sa2hnvnrl37a37rlup4rw-584336949178.asia-east1.run.app",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF15803D)
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val clip = android.content.ClipData.newPlainText("App URL", "https://ais-pre-7sa2hnvnrl37a37rlup4rw-584336949178.asia-east1.run.app")
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(context, "لائیو ایپ لنک کاپی ہو گیا! ✓", Toast.LENGTH_SHORT).show()
            showApkDownloadGuideDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Text("کاپی لنک (Copy Link)")
        }
      },
      dismissButton = {
        TextButton(onClick = { showApkDownloadGuideDialog = false }) {
          Text("بند کریں (Close)")
        }
      }
    )
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Factory Reset All App Data?") },
      text = { Text("Are you sure you want to permanently clear all transactions, bills, accounts, and inventory boxes? This cannot be undone.") },
      confirmButton = {
        Button(
          onClick = {
            showResetDialog = false
            onResetData()
            Toast.makeText(context, "All local data wiped successfully!", Toast.LENGTH_SHORT).show()
          },
          colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
        ) {
          Text("Yes, Wipe All Data")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
      }
    )
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .padding(horizontal = 16.dp),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 6.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item { Spacer(modifier = Modifier.height(6.dp)) }

    // 0. User Account, Cloud Sync & Device Recovery Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenAuthDialog() }
          .testTag("auth_account_settings_card")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center
            ) {
              Text(text = "☁️", fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "Device Account & Local Data",
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                  shape = RoundedCornerShape(4.dp),
                  color = Color(0xFF10B981)
                ) {
                  Text(
                    text = "LOCAL",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                  )
                }
              }
              Text(
                text = "Mobile: ${uiState.userAccount.mobileNumber} • Region: ${uiState.userAccount.lastLoginRegion}",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
              )
              Text(
                text = "ڈیٹا اسی ڈیوائس پر محفوظ ہے؛ دوسری ڈیوائس کے لیے بیک اپ بنائیں",
                fontSize = 10.5.sp,
                color = Color(0xFF818CF8)
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary
          ) {
            Text(
              text = "DEVICE PROFILE",
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
          }
        }
      }
    }

    // 1. Shop Profile Summary Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenShopProfile() }
          .testTag("shop_profile_summary_card")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color.White),
              contentAlignment = Alignment.Center
            ) {
              Text(text = profile.logoEmoji.ifBlank { "🏪" }, fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = profile.businessName.ifBlank { "Arshad Finance & Traders" },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
              Text(
                text = "Owner: ${profile.ownerName.ifBlank { "Muhammad Arshad" }}",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.9f)
              )
              if (profile.phone.isNotBlank()) {
                Text(
                  text = "📞 ${profile.phone}",
                  fontSize = 11.sp,
                  color = Color.White.copy(alpha = 0.8f)
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.2f)
          ) {
            Text(
              text = "EDIT",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
          }
        }
      }
    }

    // 2. CRITICAL SECTION: Shop Payment Accounts & Digital Wallets (JazzCash, EasyPaisa, Bank)
    item {
      Text(
        text = "SHOP PAYMENT & BANK ACCOUNTS (دکان کے بینک و والٹ اکاؤنٹس)",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    // Direct Prominent Action: "+ Add New Shop Account / Wallet"
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primary,
                Color(0xFF059669)
              )
            )
          )
          .clickable { onAddAccountClick() }
          .testTag("btn_add_shop_account_settings")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = CircleShape,
              color = Color.White,
              modifier = Modifier.size(38.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "+ Add New Shop Account / Wallet",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
              )
              Text(
                text = "نیا بینک، والٹ یا کیش دراز اکاؤنٹ شامل کریں",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.9f)
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.White.copy(alpha = 0.25f)
          ) {
            Text(
              text = "+ نیا کھاتہ",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
      }
    }

    // Carousel of Configured Accounts
    item {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(uiState.accounts) { acc ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.width(190.dp)
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = Color(acc.colorHex).copy(alpha = 0.12f)
                ) {
                  Text(
                    text = acc.accountType,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(acc.colorHex),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
                Text(text = "💳", fontSize = 14.sp)
              }

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = acc.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
              )

              Text(
                text = "${uiState.currencySymbol} ${"%,.0f".format(acc.balance)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF059669)
              )

              Spacer(modifier = Modifier.height(2.dp))

              Text(
                text = acc.accountNumber,
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
              )
            }
          }
        }

        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF99C9AB)),
            modifier = Modifier
              .width(120.dp)
              .height(98.dp)
              .clickable { onAddAccountClick() }
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
              Spacer(modifier = Modifier.height(4.dp))
              Text(text = "+ نیا اکاؤنٹ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF10B981).copy(alpha = 0.12f),
                modifier = Modifier.size(38.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Receiving Bank & Wallets",
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "جاز کیش، ایزی پیسہ و بینک کی تفصیلات",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Button(
              onClick = onOpenShopAccounts,
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
              Text(text = "Change (تبدیل کریں)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Display Current Configured Accounts
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              // JazzCash Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(text = "🔴", fontSize = 12.sp)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = "JazzCash:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = profile.jazzCashNumber.ifBlank { unconfiguredAccount },
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              // Easypaisa Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(text = "🟢", fontSize = 12.sp)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = "Easypaisa:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = profile.easyPaisaNumber.ifBlank { unconfiguredAccount },
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              // SadaPay / NayaPay Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(text = "📱", fontSize = 12.sp)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = "SadaPay / Raast:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = profile.sadaPayNumber.ifBlank { unconfiguredAccount },
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              // Bank Account Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(text = "🏦", fontSize = 12.sp)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = profile.bankName.ifBlank { "Meezan Bank" } + ":", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  text = profile.bankAccountNumber.ifBlank { unconfiguredAccount },
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }
    }

    // 3. STEP 1: Local Auth & Owner/Employee Multi-Role Access Control
    item {
      Text(
        text = "ROLES & EMPLOYEE ACCESS CONTROL (مالک و ملازم کنٹرول)",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          SettingsMenuItem(
            icon = Icons.Default.SwitchAccount,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "Active User Role: ${if (uiState.userRole == UserRole.OWNER) "OWNER (مالک)" else "EMPLOYEE (ملازم)"}",
            subtitle = if (uiState.userRole == UserRole.OWNER) "Full access to profits, reset, and controls" else "Restricted to Billing Cart & POS only",
            onClick = onSwitchRole
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.AdminPanelSettings,
            iconTint = Color(0xFF8B5CF6),
            title = "Employee Master Toggle Panel",
            subtitle = "Control permissions: Add Products, Discounts, Profits visibility",
            onClick = onOpenEmployeePermissions
          )
        }
      }
    }

    // Best For All Businesses Showcase in Settings
    item {
      com.example.ui.components.BestForBusinessShowcase(
        appLanguage = uiState.appLanguage,
        selectedCategory = profile.shopType,
        onSelectCategory = { cat ->
          onSelectBusinessCategory(cat)
          android.widget.Toast.makeText(context, if (isUrdu) "کاروبار کی قسم: ${cat.urduTitle} منتخب ہو گئی!" else "Shop type set to ${cat.englishTitle}!", android.widget.Toast.LENGTH_SHORT).show()
        }
      )
    }

    // 4. STEP 2: Trial & Offline Activation System
    item {
      Text(
        text = if (isUrdu) "لائسنس و آف لائن ایکٹیویشن (TRIAL & LICENSE)" else "TRIAL & OFFLINE ACTIVATION",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (subscription.isActivated) Color(0xFF10B981).copy(alpha = 0.12f) else Color(0xFFD97706).copy(alpha = 0.12f),
                modifier = Modifier.size(38.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (subscription.isActivated) Icons.Default.Key else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (subscription.isActivated) Color(0xFF10B981) else Color(0xFFD97706),
                    modifier = Modifier.size(20.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = if (subscription.isActivated) {
                    if (isUrdu) "ادا شدہ کاروباری رسائی ✓" else "Paid business access ✓"
                  } else if (subscription.remainingDays > 0) {
                    if (isUrdu) "${subscription.remainingDays} دن کا مفت ٹرائل باقی ہے" else "${subscription.remainingDays} Days Free Trial"
                  } else {
                    if (isUrdu) "ٹرائل ختم ہو چکا ہے (ایکٹیویٹ کریں)" else "Trial Expired (Please Activate)"
                  },
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = if (subscription.isActivated) {
                    "${subscription.plan} • ${subscription.remainingDays} days remaining"
                  } else if (subscription.remainingDays > 0) {
                    if (isUrdu) "تمام فیچرز بغیر کسی پابندی کے فعال ہیں" else "${subscription.remainingDays} days remaining with full access"
                  } else {
                    if (isUrdu) "براہ کرم کوڈ درج کر کے ایکٹیویٹ کریں" else "0 days remaining - Enter key to unlock"
                  },
                  fontSize = 11.sp,
                  color = if (subscription.isActivated) Color(0xFF10B981) else Color(0xFFD97706)
                )
              }
            }

            Button(
              onClick = onOpenTrialActivation,
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
            ) {
              Text(text = if (isUrdu) "پلان اور ادائیگی" else "Plans & payment", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))


        }
      }
    }

    // 5. STEP 3: General App Mode Selector (Three-in-One)
    item {
      Text(
        text = "APP MODE SELECTOR (تھری ان ون موڈ سلیکٹر)",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(text = "Select Application Workflow Mode:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            // Mode 1: Retail Shop POS
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (uiState.appMode == AppMode.BUSINESS_RETAIL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              modifier = Modifier.weight(1f).clickable { onSelectAppMode(AppMode.BUSINESS_RETAIL) }
            ) {
              Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "🏪", fontSize = 18.sp)
                Text(text = "Retail Shop", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (uiState.appMode == AppMode.BUSINESS_RETAIL) Color.White else MaterialTheme.colorScheme.onSurface)
                Text(text = "POS & Stock", fontSize = 9.sp, color = if (uiState.appMode == AppMode.BUSINESS_RETAIL) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }

            // Mode 2: Service Mode
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (uiState.appMode == AppMode.SERVICE_BASED) Color(0xFF8B5CF6) else MaterialTheme.colorScheme.surface,
              modifier = Modifier.weight(1f).clickable { onSelectAppMode(AppMode.SERVICE_BASED) }
            ) {
              Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "🛠️", fontSize = 18.sp)
                Text(text = "Service Mode", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (uiState.appMode == AppMode.SERVICE_BASED) Color.White else MaterialTheme.colorScheme.onSurface)
                Text(text = "Labor & Time", fontSize = 9.sp, color = if (uiState.appMode == AppMode.SERVICE_BASED) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }

            // Mode 3: Personal Khata
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (uiState.appMode == AppMode.PERSONAL_KHATA) Color(0xFF10B981) else MaterialTheme.colorScheme.surface,
              modifier = Modifier.weight(1f).clickable { onSelectAppMode(AppMode.PERSONAL_KHATA) }
            ) {
              Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "👤", fontSize = 18.sp)
                Text(text = "Personal", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (uiState.appMode == AppMode.PERSONAL_KHATA) Color.White else MaterialTheme.colorScheme.onSurface)
                Text(text = "Income & Log", fontSize = 9.sp, color = if (uiState.appMode == AppMode.PERSONAL_KHATA) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }

    // 6. STEP 4: Bilingual UI & Regional Settings
    item {
      Text(
        text = "LANGUAGE & LOCALIZATION (زبان کی ترتیبات)",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          SettingsMenuItem(
            icon = Icons.Default.Language,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "App Language: ${if (uiState.appLanguage == AppLanguage.URDU) "اردو (Urdu RTL)" else "English (LTR)"}",
            subtitle = "Tap to toggle between Urdu and English anytime",
            onClick = onToggleLanguage
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Store,
            iconTint = Color(0xFF6366F1),
            title = when (uiState.appMode) {
              AppMode.BUSINESS_RETAIL -> "Usage Mode: Shop, Mart & Retail POS (دکان موڈ)"
              AppMode.SERVICE_BASED -> "Usage Mode: Services & Repairing (سروس موڈ)"
              AppMode.PERSONAL_KHATA -> "Usage Mode: Personal Khata & Finance (ذاتی کھاتہ)"
            },
            subtitle = "Tap to switch usage mode (Shop / Service / Personal)",
            onClick = onOpenModeSelection
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Lock,
            iconTint = Color(0xFFDC2626),
            title = "Account Logout (لاگ آؤٹ اور نیا اکاؤنٹ)",
            subtitle = "Logged in as ${uiState.userAccount.ownerName} (${uiState.userAccount.mobileNumber})",
            onClick = onLogout
          )
        }
      }
    }

    // 7. STEP 5 & 6: POS, FBR Tax & Pending Screenshot Approvals
    item {
      Text(
        text = "POS, TAX & PAYMENT APPROVALS",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          // FBR Sales Tax Toggle
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onToggleFbrTaxMode() }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFEF3C7), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text("FBR Tax Deduction (ایف بی آر ٹیکس موڈ)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(
                  if (uiState.isFbrTaxMode) "ON: Applies configured sales-tax rate to POS sales" else "OFF: Standard non-tax receipt mode",
                  fontSize = 10.5.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Switch(
              checked = uiState.isFbrTaxMode,
              onCheckedChange = { onToggleFbrTaxMode() }
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.ReceiptLong,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "FBR Tax Statement & Deduction Audit (ایف بی آر رپورٹ)",
            subtitle = "Daily, Weekly, Monthly, Yearly tax audit & product breakdown download",
            onClick = onOpenFbrTaxReport
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.ReceiptLong,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "Pending Screenshot Approvals",
            subtitle = "Review customer JazzCash / EasyPaisa receipts (${uiState.pendingScreenshotInvoices.size} pending)",
            onClick = onOpenPendingScreenshots
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Print,
            iconTint = Color(0xFF10B981),
            title = "Thermal Printer Setup (58mm / 80mm)",
            subtitle = "Configure ESC/POS Bluetooth and Network slip printer",
            onClick = {
              Toast.makeText(context, "Thermal Printer (58mm/80mm) ready!", Toast.LENGTH_SHORT).show()
            }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.RocketLaunch,
            iconTint = Color(0xFF8B5CF6),
            title = "Load Pakistani Shop Catalog",
            subtitle = "Food, Grocery, Pharmacy, Cloth & Boutique items",
            onClick = onOpenIndustryCatalog
          )
        }
      }
    }

    // 8. Reports & Bulk Inventory Utilities
    item {
      Text(
        text = "DATA BACKUP & INVENTORY CSV/TEXT",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          SettingsMenuItem(
            icon = Icons.Default.PictureAsPdf,
            iconTint = Color(0xFFE11D48),
            title = "Export Full Khata Statement (PDF/Text)",
            subtitle = "Download complete customer and sales ledger report",
            onClick = {
              Toast.makeText(context, "Exporting Ledger Report... ✓", Toast.LENGTH_SHORT).show()
            }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Download,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "Download Inventory / Export Report",
            subtitle = "Export local stock items into CSV / Text file",
            onClick = onExportStock
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Upload,
            iconTint = MaterialTheme.colorScheme.secondary,
            title = "Upload Bulk Inventory (Mock 10 Items)",
            subtitle = "Simulate reading structured text to seed stock items",
            onClick = onImportStock
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.Refresh,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "1-Click Pakistani Demo Data",
            subtitle = "Preload customers, stock items, and daily sales",
            onClick = {
              onLoadDemoData()
              Toast.makeText(context, "Demo Data Loaded! ✓", Toast.LENGTH_SHORT).show()
            }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.surface)
          SettingsMenuItem(
            icon = Icons.Default.CleaningServices,
            iconTint = Color(0xFFDC2626),
            title = "Factory Reset All Local Data",
            subtitle = "Wipe all local boxes and start fresh",
            onClick = { showResetDialog = true }
          )
        }
      }
    }

    // 9. Version & APK Update Guide
    item {
      Text(
        text = if (isUrdu) "ایپ ورژن اور APK اپ ڈیٹ" else "APP VERSION & APK UPDATE",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF10B981).copy(alpha = 0.12f),
                modifier = Modifier.size(42.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "APK Download",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(24.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "Arshad Finance",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF10B981)
                  ) {
                    Text(
                      text = if (isUrdu) "تازہ ترین ✓" else "LATEST ✓",
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                  }
                }
                Text(
                  text = if (isUrdu) "لاگ اِن، بزنس موڈ، FBR اسٹیٹمنٹ اور پلانز" else "Login, Business Modes, FBR Statements & Plans",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = if (isUrdu) "نئی تبدیلیاں" else "What's New",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "• مکمل لاگ ان اور سائن اپ سسٹم (سوشل / بین الاقوامی فون سپورٹ)\n• بزنس موڈ سلیکشن (Personal Khata, Shop & Mart, Service Mode)\n• ایف بی آر ٹیکس کٹوتی (Daily, Weekly, Monthly, Yearly) اور اسٹیٹمنٹ ڈاؤنلوڈ\n• ٹرائل ورژن اور قیمت کے پیکجز (300 روپے/ماہ، 3000 روپے/سال)\n• ٹیکسٹ کنٹراسٹ اور ہائی وزیبلٹی ڈسپلے میں اضافہ",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp)
          )

          Spacer(modifier = Modifier.height(8.dp))

          Button(
            onClick = {
              showApkDownloadGuideDialog = true
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isUrdu) "تازہ ترین APK ڈاؤنلوڈ / اپ ڈیٹ گائیڈ" else "Download APK / Update Guide",
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp
            )
          }
        }
      }
    }

    // 10. Developer Footer
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Arshad Finance & Traders",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = if (isUrdu) "مکمل POS، بلنگ، متعدد صارفین اور سبسکرپشن کھاتہ" else "All-in-One POS, Billing, Multi-Role & Subscription Khata",
          fontSize = 10.5.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = "Lead Developer: Muhammad Arshad",
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
        )
      }
    }

    item { Spacer(modifier = Modifier.height(70.dp)) }
  }
}

@Composable
private fun SettingsMenuItem(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = iconTint.copy(alpha = 0.1f),
        modifier = Modifier.size(38.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(text = title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(text = subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }

    Icon(
      imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
      contentDescription = null,
      tint = Color(0xFFCBD5E1),
      modifier = Modifier.size(14.dp)
    )
  }
}


/** Owner-PIN protected local developer controls. This is a device-local support console, not a customer subscription bypass. */
@Composable
fun DeveloperConsoleScreen(
  state: com.example.data.model.SubscriptionState,
  language: AppLanguage,
  ownerPinConfigured: Boolean,
  credentialAvailable: () -> Boolean,
  importCredential: (android.net.Uri, (String?) -> Unit) -> Unit,
  validateOwnerPin: (String) -> Boolean,
  onSetDeveloperAccess: (Boolean) -> Boolean,
  onUpdatePricing: (Int, Int) -> Boolean,
  onSaveMerchant: (String, String, String, String) -> Boolean,
  onOpenWorkspace: () -> Unit,
  onUsePersonalKhata: () -> Unit,
  onBack: () -> Unit,
  onFeatureTour: (() -> Unit)? = null,
  onOpenOwnerQa: (() -> Unit)? = null,
  ownerMenuUnlocked: Boolean = false,
  onEditAds: (() -> Unit)? = null,
  onOpenRecovery: (() -> Unit)? = null
) {
  val ur = language == AppLanguage.URDU
  var pin by remember { mutableStateOf("") }
  var unlocked by remember { mutableStateOf(false) }
  var credentialReady by remember { mutableStateOf(credentialAvailable()) }
  var importing by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  val context = androidx.compose.ui.platform.LocalContext.current
  val credentialPicker = androidx.activity.compose.rememberLauncherForActivityResult(
    androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      importing = true
      importCredential(uri) { problem ->
        importing = false
        credentialReady = credentialAvailable()
        error = problem.orEmpty()
      }
    }
  }
  var monthly by remember(state.monthlyPricePkr) { mutableStateOf(state.monthlyPricePkr.toString()) }
  var yearly by remember(state.yearlyPricePkr) { mutableStateOf(state.yearlyPricePkr.toString()) }
  var merchantTitle by remember(state.merchantTitle) { mutableStateOf(state.merchantTitle) }
  var merchantContact by remember(state.merchantContact) { mutableStateOf(state.merchantContact) }
  var jazzCash by remember(state.merchantJazzCash) { mutableStateOf(state.merchantJazzCash) }
  var meezanIban by remember(state.merchantMeezanIban) { mutableStateOf(state.merchantMeezanIban) }
  androidx.activity.compose.BackHandler(onBack = onBack)
  Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(if (ur) "مالک / ڈیولپر کنسول" else "Owner / Developer Console", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      TextButton(onClick = onBack) { Text(if (ur) "واپس" else "Back") }
    }
    if (onOpenOwnerQa != null && !ownerMenuUnlocked) {
      Button(onClick = onOpenOwnerQa, modifier = Modifier.fillMaxWidth().testTag("console_open_owner_qa")) {
        Text(if (ur) "ڈیولپر PIN سے سائن اِن" else "Developer sign-in with PIN")
      }
    }
    OutlinedButton(onClick = onUsePersonalKhata, modifier = Modifier.fillMaxWidth().testTag("console_free_khata")) {
      Text(if (ur) "مفت ذاتی کھاتہ کھولیں" else "Open free Personal Khata")
    }
    if (onFeatureTour != null) {
      TextButton(onClick = onFeatureTour, modifier = Modifier.fillMaxWidth()) {
        Text(if (ur) "ایپ کا تعارف دیکھیں" else "Replay feature tour")
      }
    }
    if (onOpenRecovery != null) {
      OutlinedButton(onClick = onOpenRecovery, modifier = Modifier.fillMaxWidth().testTag("workspace_backup_access")) {
        Text(if (ur) "موجودہ ریکارڈ اور بیک اپ" else "Workspace records and backup")
      }
    }
    if (ownerMenuUnlocked && onEditAds != null) {
      Button(onClick = onEditAds, modifier = Modifier.fillMaxWidth().testTag("owner_edit_tour_ads")) {
        Text(if (ur) "تعارفی اشتہارات تبدیل کریں" else "Edit feature tour ads")
      }
    }
    if (ownerMenuUnlocked && state.hasBusinessAccess) {
      OutlinedButton(onClick = onOpenWorkspace, modifier = Modifier.fillMaxWidth()) {
        Text(if (ur) "کاروباری ورک اسپیس کھولیں" else "Open business workspace")
      }
    }
    if (!credentialReady) {
      Text(if (ur) "مکمل ٹیسٹنگ کی اجازت کے لیے اس تنصیب کی فون آئی ڈی استعمال کریں۔"
        else "This installation's phone ID is used to authorize full developer testing.")
      if (state.deviceId.isNotBlank()) androidx.compose.foundation.text.selection.SelectionContainer {
        Text(state.deviceId, style = MaterialTheme.typography.bodySmall)
      }

      OutlinedButton(onClick = {
        val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Phone ID", state.deviceId))
        error = if (ur) "فون آئی ڈی کاپی ہو گئی" else "Phone ID copied"
      }, modifier = Modifier.fillMaxWidth()) { Text(if (ur) "فون آئی ڈی کاپی کریں" else "Copy phone ID") }
      Button(onClick = { credentialPicker.launch(arrayOf("*/*")) }, enabled = !importing,
        modifier = Modifier.fillMaxWidth()) { Text(if (ur) "ڈیولپر فائل شامل کریں" else "Import developer file") }
      if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else if (!ownerMenuUnlocked && !unlocked && onOpenOwnerQa == null) {
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(if (ownerPinConfigured) (if (ur) "اپنا Owner PIN درج کریں" else "Enter your Owner PIN") else (if (ur) "اپنا نیا Owner PIN بنائیں (4–8 ہندسے)" else "Create your Owner PIN (4–8 digits)"), fontWeight = FontWeight.Bold)
          OutlinedTextField(value = pin, onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8); error = "" }, label = { Text(if (ur) "Owner PIN" else "Owner PIN") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
          Button(onClick = { if (validateOwnerPin(pin)) { unlocked = true; pin = ""; error = "" } else error = if (ur) "PIN درست نہیں یا عارضی طور پر بلاک ہے" else "PIN is invalid or temporarily locked" }, enabled = pin.length in 4..8, modifier = Modifier.fillMaxWidth()) { Text(if (ur) "تصدیق کریں" else "Unlock developer tools") }
          if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        }
      }
    } else if (ownerMenuUnlocked || unlocked) {
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(if (ur) "کاروباری رسائی" else "Business access", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(if (state.developerAccess) (if (ur) "Developer access فعال ہے" else "Developer access is ON") else (if (ur) "Developer access بند ہے" else "Developer access is OFF"))
          Button(onClick = { if (!onSetDeveloperAccess(!state.developerAccess)) error = if (ur) "صرف تصدیق شدہ Owner اسے تبدیل کر سکتا ہے" else "Owner verification required" else error = "" }, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.developerAccess) (if (ur) "Developer access بند کریں" else "Turn developer access OFF") else (if (ur) "Owner Developer access فعال کریں" else "Enable owner developer access"))
          }
          if (state.developerAccess) OutlinedButton(onClick = onOpenWorkspace, modifier = Modifier.fillMaxWidth()) {
            Text(if (ur) "ٹیسٹ کے لیے کاروبار کھولیں" else "Open business workspace for testing")
          }
          Text(if (ur) "یہ سہولت صرف اس فون کے موجودہ Owner session کے لیے ہے؛ app دوبارہ کھولنے پر دوبارہ PIN درکار ہوگا۔" else "This override is limited to the current owner session on this device; the PIN is required again after restarting the app.", style = MaterialTheme.typography.bodySmall)
        }
      }
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(if (ur) "پلان کی قیمتیں (PKR)" else "Plan pricing (PKR)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          OutlinedTextField(value = monthly, onValueChange = { monthly = it.filter(Char::isDigit).take(7) }, label = { Text(if (ur) "ماہانہ قیمت" else "Monthly price") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = yearly, onValueChange = { yearly = it.filter(Char::isDigit).take(8) }, label = { Text(if (ur) "سالانہ قیمت" else "Yearly price") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Button(onClick = { val ok = onUpdatePricing(monthly.toIntOrNull() ?: 0, yearly.toIntOrNull() ?: 0); error = if (ok) (if (ur) "قیمتیں محفوظ ہو گئیں" else "Prices saved") else (if (ur) "قیمت 1 سے 1,000,000 ماہانہ اور 12,000,000 سالانہ کے درمیان رکھیں" else "Enter valid prices within the allowed range") }, modifier = Modifier.fillMaxWidth()) { Text(if (ur) "قیمتیں محفوظ کریں" else "Save pricing") }
          Text(if (ur) "قیمتیں اسی فون پر محفوظ ہوتی ہیں۔ Signed activation جاری کرنے والے نظام میں بھی نئی قیمتیں sync کرنا ضروری ہے۔" else "Prices are stored on this device. The signed-license issuer must also be updated to match new prices.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(if (ur) "Payment receiving details" else "Payment receiving details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          OutlinedTextField(value = merchantTitle, onValueChange = { merchantTitle = it }, label = { Text(if (ur) "Account / business title" else "Account / business title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = merchantContact, onValueChange = { merchantContact = it }, label = { Text(if (ur) "WhatsApp / contact number" else "WhatsApp / contact number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = jazzCash, onValueChange = { jazzCash = it }, label = { Text("JazzCash number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = meezanIban, onValueChange = { meezanIban = it.uppercase() }, label = { Text("Meezan IBAN (PK...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Button(onClick = { val ok = onSaveMerchant(merchantTitle, merchantContact, jazzCash, meezanIban); error = if (ok) (if (ur) "Payment details محفوظ ہو گئیں" else "Payment details saved") else (if (ur) "نام، درست رابطہ اور کم از کم ایک درست JazzCash یا Meezan IBAN درج کریں" else "Enter a title, valid contact, and at least one valid JazzCash number or Meezan IBAN") }, modifier = Modifier.fillMaxWidth()) { Text(if (ur) "Payment details محفوظ کریں" else "Save payment details") }
          Text(if (ur) "یہ تفصیل صرف اسی فون پر محفوظ ہوگی۔ ادائیگی کی رسید share ہوگی؛ اصل business access پھر بھی signed activation سے جاری ہوگا۔" else "Details are stored on this device. Payment proof can be shared; business access still requires a signed activation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.primary)
    }
  }
}
