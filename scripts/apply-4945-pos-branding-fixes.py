from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/'app/src/main/java/com/example/ui/dialogs/PremiumShopProfileDialog.kt'
s=p.read_text(encoding='utf-8')
for imp,anchor in [('import androidx.compose.foundation.layout.padding\\n','import androidx.compose.foundation.layout.fillMaxWidth\\n'),('import androidx.compose.foundation.layout.height\\n','import androidx.compose.foundation.layout.fillMaxWidth\\n')]:
    if imp.strip() not in s:
        if anchor not in s: raise SystemExit('Shop profile layout import anchor missing')
        s=s.replace(anchor,anchor+imp,1)
p.write_text(s,encoding='utf-8')
p=root/'app/src/main/java/com/example/ui/screens/PremiumPosCounterScreen.kt'
s=p.read_text(encoding='utf-8')
if 'import com.example.ui.dialogs.InvoiceDetailDialog' not in s:
    s=s.replace('import com.example.ui.dialogs.ThermalSlipDialog\\n','import com.example.ui.dialogs.ThermalSlipDialog\\nimport com.example.ui.dialogs.InvoiceDetailDialog\\n',1)
old='PosToolsDashboard(uiState, onBack={advanced=false}, onAddProduct=onAddNewProduct, onClassic={showClassic=true}, onOpenStock=onOpenStock, onOpenReports=onOpenReports, onOpenAccounts=onOpenAccounts, onOpenSettings=onOpenSettings)'
new=old[:-1]+', onResumeCart=onResumeCart)'
if old in s:s=s.replace(old,new,1)
old='''  onOpenSettings: () -> Unit
) {
  var tab by rememberSaveable { mutableIntStateOf(0) }'''
new='''  onOpenSettings: () -> Unit,
  onResumeCart: ((String,(String?)->Unit)->Unit)? = null
) {
  var tab by rememberSaveable { mutableIntStateOf(0) }
  var selectedInvoice by remember { mutableStateOf<Invoice?>(null) }
  var resumeMessage by remember { mutableStateOf("") }'''
if old in s:s=s.replace(old,new,1)
old='ListTile(invoice.invoiceNumber,invoice.customerName+" • "+invoice.paymentStatus,Icons.Default.ReceiptLong,state.money(invoice.netTotal()))'
new='ListTile(invoice.invoiceNumber,invoice.customerName+" • "+invoice.paymentStatus,Icons.Default.ReceiptLong,state.money(invoice.netTotal()),click={selectedInvoice=invoice})'
if old in s:s=s.replace(old,new,1)
old='''        state.businessRecords.filter{it.kind=="POS_DRAFT"&&it.status=="OPEN"}.take(20).forEach { draft -> ListTile(draft.title,state.word("Saved draft • resume from sale screen","محفوظ ڈرافٹ • سیل اسکرین سے دوبارہ کھولیں"),Icons.Default.PauseCircle) }'''
new='''        if(resumeMessage.isNotBlank()) Text(resumeMessage,color=MaterialTheme.colorScheme.primary)
        state.businessRecords.filter{it.kind=="POS_DRAFT"&&it.status=="OPEN"}.take(20).forEach { draft -> ListTile(draft.title,state.word("Tap to resume this held bill","اس محفوظ بل کو دوبارہ کھولنے کے لیے دبائیں"),Icons.Default.PauseCircle,click={onResumeCart?.invoke(draft.id){resumeMessage=it ?: state.word("Bill resumed","بل دوبارہ کھول دیا گیا")}}) }'''
if old in s:s=s.replace(old,new,1)
anchor='''    }
  }
}

@Composable
private fun PosToolAction'''
replacement='''    }
  }
  selectedInvoice?.let { invoice ->
    InvoiceDetailDialog(invoice=invoice,businessProfile=state.businessProfile,currencySymbol=state.currencySymbol,
      onEditInvoice={},onDeleteInvoice={},onDismiss={selectedInvoice=null},canEdit=false)
  }
}

@Composable
private fun PosToolAction'''
if anchor in s:s=s.replace(anchor,replacement,1)
for c in ['onResumeCart=onResumeCart','click={selectedInvoice=invoice}','InvoiceDetailDialog(invoice=invoice','onResumeCart?.invoke(draft.id)']:
    if c not in s: raise SystemExit('POS action patch verification missing: '+c)
p.write_text(s,encoding='utf-8')
print('Applied missing shop preview imports and clickable POS invoice/held-cart details.')
