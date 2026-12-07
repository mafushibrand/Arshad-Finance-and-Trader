#!/usr/bin/env python3
from pathlib import Path
import sys

root = Path(sys.argv[1])
profile = root / "app/src/main/java/com/example/ui/dialogs/PremiumShopProfileDialog.kt"
p = profile.read_text(encoding="utf-8")
old = "if(advanced){LegacyShopProfileDialog(currentProfile,onSaveProfile,onDismiss);return}"
new = "if(advanced){LegacyShopProfileDialog(profile,onSaveProfile,onDismiss);return}"
if old in p:
    p = p.replace(old, new, 1)
elif new not in p:
    raise SystemExit("Shop profile advanced-editor handoff anchor missing")
profile.write_text(p, encoding="utf-8")

cards = root / "app/src/main/java/com/example/ui/screens/CardsScreen.kt"
s = cards.read_text(encoding="utf-8")
replacements = [
    ('title = { Text("Delete Account?") }', 'title = { Text(uiState.word("Delete Account?", "اکاؤنٹ حذف کریں؟")) }'),
    ('text = { Text("Are you sure you want to remove \'${accountToDelete?.name}\'? Past transactions will remain safe.") }', 'text = { Text(uiState.word("Are you sure you want to remove \'${accountToDelete?.name}\'? Past transactions will remain safe.", "کیا آپ \'${accountToDelete?.name}\' حذف کرنا چاہتے ہیں؟ پچھلا لین دین محفوظ رہے گا۔")) }'),
    ('Toast.makeText(context, "Account removed", Toast.LENGTH_SHORT).show()', 'Toast.makeText(context, uiState.word("Account removed", "اکاؤنٹ حذف کر دیا گیا"), Toast.LENGTH_SHORT).show()'),
    ('Text("Delete")', 'Text(uiState.word("Delete", "حذف کریں"))'),
    ('Text("Cancel")', 'Text(uiState.word("Cancel", "منسوخ"))'),
    ('text = "Accounts & Wallets",', 'text = uiState.word("Accounts & Wallets", "اکاؤنٹس اور والٹس"),'),
    ('text = "PKR • والٹس",', 'text = uiState.currencySymbol + " • " + uiState.word("Accounts", "اکاؤنٹس"),'),
    ('text = "JazzCash, Easypaisa, Bank, SadaPay, NayaPay & Cash",', 'text = uiState.word("JazzCash, Easypaisa, Bank, SadaPay, NayaPay & Cash", "جاز کیش، ایزی پیسہ، بینک، سدا پے، نیا پے اور کیش"),'),
    ('text = "Add Account",', 'text = uiState.word("Add Account", "اکاؤنٹ شامل کریں"),'),
    ('text = "TOTAL LIQUID BALANCE (کل دستیاب رقم)",', 'text = uiState.word("TOTAL LIQUID BALANCE", "کل دستیاب رقم"),'),
    ('Text("Send / Pay",', 'Text(uiState.word("Send / Pay", "رقم بھیجیں / ادا کریں"),'),
    ('Text("Receive",', 'Text(uiState.word("Receive", "رقم وصول کریں"),'),
    ('listOf("All" to "All (${uiState.accounts.size})", "Wallets" to "📱 Wallets", "Banks" to "🏦 Banks", "Cash" to "💵 Cash")', 'listOf("All" to uiState.word("All (${uiState.accounts.size})", "تمام (${uiState.accounts.size})"), "Wallets" to "📱 "+uiState.word("Wallets", "والٹس"), "Banks" to "🏦 "+uiState.word("Banks", "بینک"), "Cash" to "💵 "+uiState.word("Cash", "کیش"))'),
    ('onDelete = { accountToDelete = account }\n      )', 'onDelete = { accountToDelete = account },\n        isUrdu = uiState.appLanguage == com.example.data.model.AppLanguage.URDU\n      )'),
]
for old, new in replacements:
    if old in s:
        s = s.replace(old, new, 1)
    elif new not in s:
        raise SystemExit("Accounts & Wallets localization anchor missing: " + old[:100])
s = s.replace(
    '  onDelete: () -> Unit\n) {',
    '  onDelete: () -> Unit,\n  isUrdu: Boolean = false\n) {',
    1
)
s = s.replace(
    '  val nameLower = account.name.lowercase()',
    '  val nameLower = account.name.lowercase()\n  fun t(en: String, ur: String) = if (isUrdu) ur else en',
    1
)
s = s.replace('text = badgeLabel,', '''text = when (badgeLabel) {
                "JAZZCASH WALLET" -> t("JAZZCASH WALLET", "جاز کیش والٹ")
                "EASYPAISA MERCHANT" -> t("EASYPAISA MERCHANT", "ایزی پیسہ مرچنٹ")
                "COMMERCIAL BANK" -> t("COMMERCIAL BANK", "بینک اکاؤنٹ")
                "SADAPAY WALLET" -> t("SADAPAY WALLET", "سدا پے والٹ")
                "NAYAPAY WALLET" -> t("NAYAPAY WALLET", "نیا پے والٹ")
                "CASH IN HAND" -> t("CASH IN HAND", "نقد رقم")
                else -> badgeLabel
              },''', 1)
s = s.replace('contentDescription = "Delete",', 'contentDescription = t("Delete", "حذف کریں"),', 1)
s = s.replace('ClipData.newPlainText("Account Number", account.accountNumber)', 'ClipData.newPlainText(t("Account Number", "اکاؤنٹ نمبر"), account.accountNumber)', 1)
s = s.replace('Toast.makeText(context, "Copied: ${account.accountNumber}", Toast.LENGTH_SHORT).show()', 'Toast.makeText(context, t("Copied: ${account.accountNumber}", "کاپی ہو گیا: ${account.accountNumber}"), Toast.LENGTH_SHORT).show()', 1)
s = s.replace('text = "Balance",', 'text = t("Balance", "بیلنس"),', 1)
s = s.replace('Text("Send", fontSize = 11.sp', 'Text(t("Send", "بھیجیں"), fontSize = 11.sp', 1)
s = s.replace('Text("Receive", fontSize = 11.sp', 'Text(t("Receive", "وصول کریں"), fontSize = 11.sp', 1)
cards.write_text(s, encoding="utf-8")
print("Applied profile edit-state handoff fix and bilingual Accounts & Wallets labels.")
