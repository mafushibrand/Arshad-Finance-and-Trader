from pathlib import Path
import sys
root=Path(sys.argv[1])

def patch(rel,old,new,label):
    p=root/rel
    s=p.read_text(encoding="utf-8")
    if old in s: s=s.replace(old,new,1)
    elif new not in s: raise SystemExit("Missing auth QA anchor: "+label+" ("+rel+")")
    p.write_text(s,encoding="utf-8")
    print("PATCH",label)

helper='''package com.example.business

object AuthOtpPolicy {
  fun isValid(input: String, expected: String): Boolean =
    expected.length == 4 && expected.all(Char::isDigit) && input.trim() == expected
}
'''
(root/"app/src/main/java/com/example/business/AuthOtpPolicy.kt").write_text(helper,encoding="utf-8")

patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''  var password by remember { mutableStateOf("") }
''',
"",
"Remove unused fake password field")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''  var generatedOtp by remember { mutableStateOf("7861") }
  var isCloudRestoring by remember { mutableStateOf(false) }''',
'''  var generatedOtp by remember { mutableStateOf("") }''',
"Remove hardcoded OTP and fake cloud restoring state")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''                AuthMode.VERIFY_OTP -> if (isUrdu) "او ٹی پی ویریفکیشن کوڈ" else "Verify Mobile OTP"
                AuthMode.FORGOT_PASSWORD -> if (isUrdu) "پاسورڈ ریکوری کوڈ" else "Recover Password via SMS"''',
'''                AuthMode.VERIFY_OTP -> if (isUrdu) "ڈیمو کوڈ کی تصدیق" else "Verify local demo code"
                AuthMode.FORGOT_PASSWORD -> if (isUrdu) "پاسورڈ مدد" else "Password help"''',
"Use truthful auth mode titles")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''                "سیکیورٹی لوکیشن: ${currentAccount.lastLoginRegion} • موبائل گم ہونے پر تمام ریکارڈ کلاؤڈ سے فوری بحال ہو جائے گا۔"
              else
                "Active Region: ${currentAccount.lastLoginRegion} • Cloud Auto-Sync enabled for device loss recovery."''',
'''                "آپ کا کاروباری ڈیٹا اسی ڈیوائس پر محفوظ ہے۔ دوسری ڈیوائس پر منتقل کرنے کے لیے انکرپٹڈ بیک اپ استعمال کریں۔"
              else
                "Business data is stored on this device. Use an encrypted backup to move it to another device."''',
"Remove unimplemented cloud auto sync claim")
password_block = "\n".join([
'          OutlinedTextField(',
'            value = password,',
'            onValueChange = { password = it },',
'            label = { Text(if (isUrdu) "پاسورڈ / خفیہ پن" else "Password / PIN") },',
'            placeholder = { Text("••••••••") },',
'            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },',
'            visualTransformation = PasswordVisualTransformation(),',
'            singleLine = true,',
'            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),',
'            shape = RoundedCornerShape(12.dp),',
'            textStyle = InputFieldStyles.textStyle,',
'            colors = InputFieldStyles.colors(),',
'            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")',
'          )',
'',
'          Spacer(modifier = Modifier.height(14.dp))',
'',
])
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",password_block,"          Spacer(modifier = Modifier.height(14.dp))\n\n","Remove unused password input that was not validated")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              isCloudRestoring = true
              Toast.makeText(context, if (isUrdu) "کلاؤڈ سے تمام ڈیٹا بحال کیا جا رہا ہے..." else "Restoring business data from cloud...", Toast.LENGTH_SHORT).show()
              onLoginSuccess(mobileNumber, shopName, cityRegion)''',
'''              Toast.makeText(context, if (isUrdu) "اسی ڈیوائس کا کاروباری ورک اسپیس کھولا جا رہا ہے۔" else "Opening the business workspace stored on this device.", Toast.LENGTH_SHORT).show()
              onLoginSuccess(mobileNumber, shopName, cityRegion)''',
"Login truthfully opens local workspace")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''text = if (isUrdu) "لاگ اِن و کلاؤڈ ڈیٹا بحال کریں" else "Login & Restore Cloud Backup",''',
'''text = if (isUrdu) "اس ڈیوائس پر جاری رکھیں" else "Continue on this device",''',
"Replace false cloud restore action label")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              generatedOtp = "${(1000..9999).random()}"
              mode = AuthMode.VERIFY_OTP
              Toast.makeText(context, "Verification code sent to $mobileNumber: $generatedOtp", Toast.LENGTH_LONG).show()''',
'''              generatedOtp = (1000..9999).random().toString()
              otpCodeInput = ""
              mode = AuthMode.VERIFY_OTP
              Toast.makeText(context, if (isUrdu) "ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp منسلک نہیں۔" else "A demo code was generated on this device; SMS/WhatsApp delivery is not configured.", Toast.LENGTH_LONG).show()''',
"Generate local demo OTP without claiming SMS")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              "آپ کے نمبر $mobileNumber پر 4 ہندسوں کا ویریفکیشن کوڈ بھیج دیا گیا ہے۔ برائے مہربانی کوڈ درج کریں:"
            else
              "A 4-digit verification code has been dispatched to $mobileNumber. Enter the OTP code below:"''',
'''              "یہ ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp سے نہیں بھیجا گیا۔ کوڈ درج کریں:"
            else
              "This demo code was generated on this device; it was not sent by SMS/WhatsApp. Enter the code below:"''',
"Disclose local-only demo verification")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''text = "Demo WhatsApp/SMS OTP: $generatedOtp",''',
'''text = "Local demo code (not sent): $generatedOtp",''',
"Label OTP as local demo code")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''            placeholder = { Text("7861") },''',
'''            placeholder = { Text("4-digit demo code") },''',
"Remove fixed OTP placeholder")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              if (otpCodeInput.trim() == generatedOtp || otpCodeInput.isNotBlank()) {
                Toast.makeText(context, if (isUrdu) "اکاؤنٹ کامیابی سے رجسٹر ہو گیا!" else "Account verified & registered!", Toast.LENGTH_SHORT).show()''',
'''              if (com.example.business.AuthOtpPolicy.isValid(otpCodeInput, generatedOtp)) {
                Toast.makeText(context, if (isUrdu) "کاروباری پروفائل اسی ڈیوائس پر بن گیا!" else "Business profile created on this device.", Toast.LENGTH_SHORT).show()''',
"Require exact generated OTP and remove false phone verification claim")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              errorMessage = if (isUrdu) "غلط او ٹی پی کوڈ!" else "Invalid OTP code entered."''',
'''              errorMessage = if (isUrdu) "ڈیمو کوڈ درست درج کریں۔" else "Enter the exact 4-digit demo code shown above."''',
"Explain exact OTP mismatch")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              "اپنا رجسٹرڈ موبائل نمبر درج کریں، آپ کو واٹس ایپ یا ایس ایم ایس پر نیا پاسورڈ پن مل جائے گا۔"
            else
              "Enter your registered mobile number to receive a temporary recovery PIN via WhatsApp/SMS."''',
'''              "اس آف لائن ورژن میں کلاؤڈ پاسورڈ ریکوری دستیاب نہیں۔ آپ کا ڈیٹا اسی ڈیوائس پر محفوظ ہے؛ بیک اپ اور بحالی کے لیے Settings استعمال کریں۔"
            else
              "Cloud password recovery is not configured in this offline version. Your data remains on this device; use Settings > Backup & Data to restore a saved backup."''',
"Remove fake SMS password recovery promise")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''              Toast.makeText(context, "Recovery PIN sent to $mobileNumber via SMS/WhatsApp!", Toast.LENGTH_LONG).show()
              mode = AuthMode.LOGIN''',
'''              mode = AuthMode.LOGIN
              Toast.makeText(context, if (isUrdu) "SMS/WhatsApp ریکوری دستیاب نہیں؛ بیک اپ اور بحالی استعمال کریں۔" else "SMS/WhatsApp recovery is unavailable; use Backup & Data.", Toast.LENGTH_LONG).show()''',
"Remove fake recovery PIN delivery")
patch("app/src/main/java/com/example/ui/dialogs/AuthDialog.kt",
'''Text(if (isUrdu) "ریکوری کوڈ حاصل کریں ➔" else "Send Recovery PIN ➔", fontWeight = FontWeight.Bold)''',
'''Text(if (isUrdu) "لاگ اِن پر واپس جائیں" else "Back to login", fontWeight = FontWeight.Bold)''',
"Correct recovery action label")

test='''package com.example

import com.example.business.AuthOtpPolicy
import org.junit.Assert.*
import org.junit.Test

class AuthOtpPolicyTest {
  @Test fun onlyExactFourDigitGeneratedCodeIsAccepted() {
    assertTrue(AuthOtpPolicy.isValid("4821","4821"))
    assertTrue(AuthOtpPolicy.isValid(" 4821 ","4821"))
    assertFalse(AuthOtpPolicy.isValid("4822","4821"))
    assertFalse(AuthOtpPolicy.isValid("1234",""))
    assertFalse(AuthOtpPolicy.isValid("12345","12345"))
    assertFalse(AuthOtpPolicy.isValid("abcd","abcd"))
    assertFalse(AuthOtpPolicy.isValid("","4821"))
  }
}
'''
(root/"app/src/test/java/com/example/AuthOtpPolicyTest.kt").write_text(test,encoding="utf-8")

# Correct Settings and legacy landing copy: cloud sync is not implemented.
patch("app/src/main/java/com/example/ui/screens/SettingsScreen.kt",
'''text = "Cloud Sync & Recovery",''',
'''text = "Device Account & Local Data",''',
"Rename cloud account card")
patch("app/src/main/java/com/example/ui/screens/SettingsScreen.kt",
'''text = "ACTIVE",''',
'''text = "LOCAL",''',
"Remove false active cloud status")
patch("app/src/main/java/com/example/ui/screens/SettingsScreen.kt",
'''text = "موبائل تبدیل یا گم ہونے پر 100% کلاؤڈ ڈیٹا بحال کریں",''',
'''text = "ڈیٹا اسی ڈیوائس پر محفوظ ہے؛ دوسری ڈیوائس کے لیے بیک اپ بنائیں",''',
"Remove false Urdu cloud restore claim")
patch("app/src/main/java/com/example/ui/screens/SettingsScreen.kt",
'''text = "LOGIN / SYNC",''',
'''text = "DEVICE PROFILE",''',
"Rename account action")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''              "آل ان ون پی او ایس، بلنگ، کھاتہ اور لوکل/کلاؤڈ سنک"
            else
              "All-in-One POS, Dynamic Billing, Khata & Cloud Sync"''',
'''              "آل اِن ون پی او ایس، بلنگ، کھاتہ اور آف لائن ورک اسپیس"
            else
              "All-in-One POS, Dynamic Billing, Khata & Offline Workspace"''',
"Remove legacy cloud sync marketing claim")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''text = if (isUrdu) "100% محفوظ کلاؤڈ بیک اپ و آف لائن کام کی سہولت" else "100% Secure Offline & Cloud Auto-Sync",''',
'''text = if (isUrdu) "آف لائن ورک اسپیس • لوکل بیک اپ" else "Offline workspace • local backup",''',
"Remove false secure cloud sync badge")

print("PATCH local authentication regression tests")


# Remove stale fixed credentials and false recovery claims from the legacy login implementation.
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''  var password by remember { mutableStateOf("123456") }''',
'''  var password by remember { mutableStateOf("") }''',
"Remove legacy fixed password")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''  var otpInput by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }''',
'''  var otpInput by remember { mutableStateOf("") }
  var generatedOtp by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }''',
"Add generated OTP state to legacy login")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''              "آپ کے رجسٹرڈ موبائل نمبر $mobileNumber پر پاسورڈ بحالی کا کوڈ ایس ایم ایس اور واٹس ایپ کے ذریعے بھیج دیا گیا ہے۔"
            else
              "A password recovery code has been sent via SMS/WhatsApp to $mobileNumber."''',
'''              "اس آف لائن ورژن میں SMS/WhatsApp پاسورڈ ریکوری دستیاب نہیں۔ بیک اپ اور بحالی کے لیے Settings استعمال کریں۔"
            else
              "SMS/WhatsApp password recovery is not configured in this offline version. Use Settings > Backup & Data."''',
"Remove legacy fake recovery delivery")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''              text = "Temporary Recovery PIN: 7861",''',
'''              text = if (isUrdu) "SMS/WhatsApp ریکوری دستیاب نہیں" else "Recovery service is not configured",''',
"Remove legacy hardcoded recovery PIN")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''            showForgotPasswordDialog = false
            password = "PIN-7861-RESET"
            Toast.makeText(context, if (isUrdu) "پاسورڈ ری سیٹ ہو گیا" else "Password reset successful!", Toast.LENGTH_SHORT).show()''',
'''            showForgotPasswordDialog = false
            Toast.makeText(context, if (isUrdu) "پاسورڈ ریکوری دستیاب نہیں؛ بیک اپ استعمال کریں۔" else "Password recovery is unavailable; use Backup & Data.", Toast.LENGTH_SHORT).show()''',
"Remove legacy fake password reset")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''              "موبائل نمبر $mobileNumber کی تصدیق کیلئے کوڈ (OTP) بھیجا گیا ہے:"
            else
              "Verification OTP has been sent to $mobileNumber:"''',
'''              "یہ ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp سے نہیں بھیجا گیا:"
            else
              "This demo code was generated on this device; it was not sent by SMS/WhatsApp:"''',
"Correct legacy OTP delivery claim")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''            text = "Auto-generated OTP: 7861",''',
'''            text = "Local demo code (not sent): $generatedOtp",''',
"Remove legacy fixed OTP")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''            placeholder = { Text("7861") },''',
'''            placeholder = { Text("4-digit demo code") },''',
"Remove legacy OTP placeholder")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''            if (otpInput.trim() == "7861" || otpInput.trim().length >= 4) {
              showOtpSimulationDialog = false
              onLoginSuccess(mobileNumber, shopName, ownerName, cityRegion)
              Toast.makeText(context, if (isUrdu) "اکاؤنٹ کامیابی سے بن گیا!" else "Account created & verified!", Toast.LENGTH_LONG).show()''',
'''            if (com.example.business.AuthOtpPolicy.isValid(otpInput, generatedOtp)) {
              showOtpSimulationDialog = false
              onLoginSuccess(mobileNumber, shopName, ownerName, cityRegion)
              Toast.makeText(context, if (isUrdu) "کاروباری پروفائل اسی ڈیوائس پر بن گیا!" else "Business profile created on this device.", Toast.LENGTH_LONG).show()''',
"Require exact OTP in legacy route")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''              Toast.makeText(context, if (isUrdu) "غلط کوڈ، 7861 درج کریں" else "Invalid OTP, please enter 7861", Toast.LENGTH_SHORT).show()''',
'''              Toast.makeText(context, if (isUrdu) "ڈیمو کوڈ درست درج کریں۔" else "Enter the exact 4-digit demo code.", Toast.LENGTH_SHORT).show()''',
"Remove legacy fixed OTP error")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''                // Show simulated OTP for new registration
                showOtpSimulationDialog = true''',
'''                // Generate a local demo code; no SMS/WhatsApp gateway is connected.
                generatedOtp = (1000..9999).random().toString()
                otpInput = ""
                showOtpSimulationDialog = true''',
"Generate random local demo OTP in legacy route")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''                    else "Login confirmation sent to $mobileNumber!",''',
'''                    else "Local workspace opened; no email confirmation service is connected.",''',
"Remove legacy fake email confirmation")
patch("app/src/main/java/com/example/ui/screens/LoginScreen.kt",
'''Text(if (isUrdu) "لاگ ان کریں" else "Use PIN to Login")''',
'''Text(if (isUrdu) "لاگ اِن پر واپس جائیں" else "Back to login")''',
"Correct legacy recovery button")
