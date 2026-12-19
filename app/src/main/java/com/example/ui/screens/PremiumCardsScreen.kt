package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.*
import com.example.ui.dialogs.ThermalSlipDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
fun CardsScreen(
  uiState: FinanceUiState,
  onAddAccountClick: () -> Unit,
  onDeleteAccount: (Account) -> Unit,
  onSendClick: (Account?) -> Unit = {},
  onReceiveClick: (Account?) -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onUpdateAccount: (Account) -> Unit = {},
  onTransferClick: (Account?) -> Unit = {},
  modifier: Modifier = Modifier
) {
  var selectedAccount by remember { mutableStateOf<Account?>(null) }
  var deleteAccount by remember { mutableStateOf<Account?>(null) }
  var editAccount by remember { mutableStateOf<Account?>(null) }
  var editName by remember { mutableStateOf("") }
  var editType by remember { mutableStateOf("") }
  var editNumber by remember { mutableStateOf("") }
  val groups = uiState.accounts.groupBy { account ->
    val type = account.accountType.lowercase(Locale.ROOT)
    when {
      "cash" in type || "نقد" in type -> 0
      listOf("wallet", "easypaisa", "jazzcash", "sadapay", "nayapay", "والٹ").any(type::contains) -> 1
      listOf("bank", "checking", "savings", "بینک").any(type::contains) -> 2
      else -> 3
    }
  }
  val groupNames = listOf(uiState.word("Cash", "نقد"), uiState.word("Mobile wallets", "موبائل والٹس"),
    uiState.word("Bank accounts", "بینک اکاؤنٹس"), uiState.word("Other accounts", "دیگر اکاؤنٹس"))
  var accountGroup by rememberSaveable { mutableIntStateOf(-1) }
  val groupIcons = listOf(Icons.Default.Payments, Icons.Default.PhoneAndroid, Icons.Default.AccountBalance, Icons.Default.CreditCard)
  PremiumPage(uiState.word("Accounts & wallets", "اکاؤنٹس اور والٹس"), uiState.businessProfile.businessName, Icons.Default.AccountBalanceWallet,
    modifier, uiState.word("Add account", "نیا اکاؤنٹ"), onAddAccountClick) {
    item {
      OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(uiState.word("Total balance", "کل بیلنس"), style = MaterialTheme.typography.labelLarge)
          Text(uiState.money(uiState.accounts.sumOf { it.balance }), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          if (uiState.accounts.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = { onReceiveClick(null) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
              Text(uiState.word("Receive", "وصول"))
            }
            if (uiState.features.expenses) OutlinedButton(onClick = { onSendClick(null) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
              Text(uiState.word("Pay", "ادائیگی"))
            }
            if (uiState.accounts.size > 1) OutlinedButton(onClick = { onTransferClick(null) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
              Text(uiState.word("Transfer", "منتقلی"))
            }
          }
        }
      }
    }
    if (groups.isNotEmpty()) item {
      val available = listOf(-1) + groups.keys.sorted()
      FilterRow(available.map { if (it == -1) uiState.word("All", "تمام") else groupNames[it] },
        available.indexOf(accountGroup).coerceAtLeast(0)) { accountGroup = available[it] }
    }
    if (groups.isEmpty()) item {
      Text(uiState.word("Add a cash, wallet or bank account to record payments.", "ادائیگیاں درج کرنے کے لیے نقد، والٹ یا بینک اکاؤنٹ شامل کریں۔"))
      PremiumButton(uiState.word("Add account", "نیا اکاؤنٹ شامل کریں"), onAddAccountClick)
    }
    groupNames.forEachIndexed { index, label ->
      val accounts = groups[index].orEmpty()
      if (accounts.isNotEmpty() && (accountGroup == -1 || accountGroup !in groups || accountGroup == index)) {
        item {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(uiState.money(accounts.sumOf { it.balance }), style = MaterialTheme.typography.bodyMedium)
          }
        }
        items(accounts, key = { it.id }) { account ->
          ListTile(account.name, account.accountType, groupIcons[index], uiState.money(account.balance),
            click = { selectedAccount = account })
        }
      }
    }
    item {
      ListTile(uiState.word("Account settings", "اکاؤنٹ کی ترتیبات"), "", Icons.Default.Settings, click = onOpenSettings)
    }
  }
  selectedAccount?.let { account ->
    val history = uiState.transactions.filter {
      it.accountName == account.name || it.type == TransactionType.TRANSFER && it.recipientInfo == account.name
    }.sortedByDescending { it.dateMillis }
    AlertDialog(onDismissRequest = { selectedAccount = null }, title = { Text(account.name) }, text = {
      Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(account.accountType + " • " + uiState.money(account.balance), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      FilledTonalButton(onClick = { selectedAccount = null; onReceiveClick(account) }, modifier = Modifier.fillMaxWidth()) {
        Text(uiState.word("Receive payment", "ادائیگی وصول کریں"))
      }
      if (uiState.features.expenses) OutlinedButton(onClick = { selectedAccount = null; onSendClick(account) }, modifier = Modifier.fillMaxWidth()) {
        Text(uiState.word("Record payment", "ادائیگی درج کریں"))
      }
      if (uiState.accounts.size > 1) OutlinedButton(onClick = { selectedAccount = null; onTransferClick(account) }, modifier = Modifier.fillMaxWidth()) {
        Text(uiState.word("Transfer between accounts", "اکاؤنٹس کے درمیان رقم منتقل کریں"))
      }
      HorizontalDivider()
      Text(uiState.word("Recent account activity", "اکاؤنٹ کی حالیہ سرگرمیاں"), fontWeight = FontWeight.SemiBold)
      if(history.isEmpty()) Text(uiState.word("No transactions recorded yet.", "ابھی کوئی لین دین درج نہیں۔"), color = MaterialTheme.colorScheme.onSurfaceVariant)
      history.take(8).forEach { tx ->
        val incoming = when (tx.type) {
          TransactionType.INCOME -> true
          TransactionType.EXPENSE -> false
          TransactionType.TRANSFER -> tx.recipientInfo == account.name
        }
        val signedAmount = kotlin.math.abs(tx.amount) * if (incoming) 1 else -1
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Column(Modifier.weight(1f)) {
            Text(com.example.business.AppBrand.shortReceiptReferences(tx.title), style = MaterialTheme.typography.bodyMedium)
            Text(com.example.business.LedgerPeriods.date(tx.dateMillis, urdu = uiState.appLanguage == com.example.data.model.AppLanguage.URDU),
              style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(com.example.business.LedgerPeriods.signed(signedAmount, uiState.currencySymbol),
            style = MaterialTheme.typography.labelLarge, color = com.example.ui.components.ledgerAmountColor(signedAmount))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    } }, confirmButton = { TextButton(onClick = { editName=account.name;editType=account.accountType;editNumber=account.accountNumber;editAccount=account;selectedAccount=null }) { Text(uiState.word("Edit", "ترمیم")) } }, dismissButton = { Row {
      TextButton(onClick = { deleteAccount = account; selectedAccount = null }) { Text(uiState.word("Delete", "حذف"), color=MaterialTheme.colorScheme.error) }
      TextButton(onClick = { selectedAccount=null }) { Text(uiState.word("Close", "بند")) }
    } })
  }
  deleteAccount?.let { account ->
    AlertDialog(onDismissRequest = { deleteAccount = null },
      title = { Text(uiState.word("Delete account?", "اکاؤنٹ حذف کریں؟")) },
      text = { Text(account.name) },
      confirmButton = { TextButton(onClick = { deleteAccount = null; onDeleteAccount(account) }) { Text(uiState.word("Delete", "حذف")) } },
      dismissButton = { TextButton(onClick = { deleteAccount = null }) { Text(uiState.word("Cancel", "منسوخ")) } })
  }
  editAccount?.let { account ->
    AlertDialog(onDismissRequest = { editAccount=null }, title={Text(uiState.word("Edit account","اکاؤنٹ میں ترمیم"))}, text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(editName,{editName=it},label={Text(uiState.word("Account name","اکاؤنٹ کا نام"))},singleLine=true)
      OutlinedTextField(editType,{editType=it},label={Text(uiState.word("Account type","اکاؤنٹ کی قسم"))},singleLine=true)
      OutlinedTextField(editNumber,{editNumber=it},label={Text(uiState.word("Account / card number","اکاؤنٹ / کارڈ نمبر"))},singleLine=true)
      Text(uiState.word("Balance is protected from manual editing; use transactions to change it.","بیلنس کو براہ راست تبدیل نہیں کیا جا سکتا؛ لین دین کے ذریعے تبدیل کریں۔"),style=MaterialTheme.typography.bodySmall)
    }},confirmButton={TextButton(onClick={if(editName.isNotBlank()&&editType.isNotBlank()){onUpdateAccount(account.copy(name=editName.trim(),accountType=editType.trim(),accountNumber=editNumber.trim()));editAccount=null}}){Text(uiState.word("Save changes","تبدیلیاں محفوظ کریں"))}},dismissButton={TextButton(onClick={editAccount=null}){Text(uiState.word("Cancel","منسوخ"))}})
  }
}
