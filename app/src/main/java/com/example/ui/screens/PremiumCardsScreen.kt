package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
  var editAccount by remember { mutableStateOf<Account?>(null) }
  var editName by remember { mutableStateOf("") }
  var editType by remember { mutableStateOf("") }
  var editNumber by remember { mutableStateOf("") }
  var advanced by rememberSaveable { mutableStateOf(false) }
  if (advanced) {
    BackHandler { advanced = false }
    Column(modifier.fillMaxSize().background(Cream)) {
      TextButton(onClick = { advanced = false }, modifier = Modifier.padding(horizontal = 16.dp)) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(8.dp)); Text(uiState.word("Back to overview", "خلاصے پر واپس")) }
      LegacyCardsScreen(uiState = uiState, onAddAccountClick = onAddAccountClick, onDeleteAccount = onDeleteAccount, onSendClick = onSendClick, onReceiveClick = onReceiveClick, onOpenSettings = onOpenSettings, modifier = Modifier.weight(1f))
    }
    return
  }
  PremiumPage(uiState.word("Cash & accounts", "کیش اور اکاؤنٹس"), uiState.word("Keep every payment in one place", "ہر ادائیگی کا حساب ایک جگہ"), Icons.Default.AccountBalanceWallet,
    modifier, uiState.word("Add account", "نیا اکاؤنٹ"), onAddAccountClick, footer = {
      Column(Modifier.padding(16.dp)) { PremiumButton(uiState.word("Add account", "نیا اکاؤنٹ شامل کریں"), onAddAccountClick) }
    }) {
    item { Metric(uiState.word("Available balance", "دستیاب بیلنس"), uiState.money(uiState.totalBalance)) }
    items(uiState.accounts, key = { it.id }) { account -> ListTile(account.name, account.accountType, Icons.Default.AccountBalanceWallet, uiState.money(account.balance), Mint, { selectedAccount = account }) {
      TextButton(onClick = { onReceiveClick(account) }) { Icon(Icons.Default.SouthWest, null); Text(uiState.word("Receive", "وصول کریں")) }
      if (uiState.features.expenses) TextButton(onClick = { onSendClick(account) }) { Icon(Icons.Default.NorthEast, null); Text(uiState.word("Pay", "ادائیگی")) }
      TextButton(onClick = { onTransferClick(account) }) { Icon(Icons.Default.SwapHoriz, null); Text(uiState.word("Transfer", "منتقلی")) }
    } }
    item { AdvancedButton(uiState) { advanced = true } }
  }
  selectedAccount?.let { account ->
    val history = uiState.transactions.filter { it.accountName == account.name || it.recipientInfo == account.name }.sortedByDescending { it.dateMillis }
    AlertDialog(onDismissRequest = { selectedAccount = null }, title = { Text(account.name) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(account.accountType + " • " + uiState.money(account.balance), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(uiState.word("Recent account activity", "اکاؤنٹ کی حالیہ سرگرمیاں"), fontWeight = FontWeight.SemiBold)
      if(history.isEmpty()) Text(uiState.word("No transactions recorded yet.", "ابھی کوئی لین دین درج نہیں۔"), color = MaterialTheme.colorScheme.onSurfaceVariant)
      history.take(8).forEach { tx -> Text("${tx.title} • ${tx.type.name} • ${uiState.money(tx.amount)}") }
    } }, confirmButton = { TextButton(onClick = { editName=account.name;editType=account.accountType;editNumber=account.accountNumber;editAccount=account;selectedAccount=null }) { Text(uiState.word("Edit", "ترمیم")) } }, dismissButton = { Row {
      TextButton(onClick = { onDeleteAccount(account); selectedAccount=null }) { Text(uiState.word("Delete", "حذف"), color=MaterialTheme.colorScheme.error) }
      TextButton(onClick = { selectedAccount=null }) { Text(uiState.word("Close", "بند")) }
    } })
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
