package com.example.util
/** Fixed-field content for one selected transaction; no ledger/history collection is accepted. */
object TransactionReceiptContent {
 fun build(businessName:String,receiptRef:String,partyLabel:String,partyName:String,transactionLabel:String,transactionValue:String,amountLabel:String,amount:String,dateLabel:String,date:String,accountLabel:String="Account",account:String="",detailsLabel:String="Details",details:String="",balanceLabel:String="Balance",balance:String="",stamp:String):String=buildString {
  appendLine(businessName);appendLine("Receipt No: "+receiptRef);appendLine(partyLabel+": "+partyName)
  appendLine(transactionLabel+": "+transactionValue);appendLine(amountLabel+": "+amount);appendLine(dateLabel+": "+date)
  if(account.isNotBlank())appendLine(accountLabel+": "+account)
  if(details.isNotBlank())appendLine(detailsLabel+": "+details)
  if(balance.isNotBlank())appendLine(balanceLabel+": "+balance)
  appendLine("Stamp: "+stamp)
 }
}
