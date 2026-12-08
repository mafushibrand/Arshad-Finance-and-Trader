package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.UserAccount
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InputFieldStyles
import com.example.ui.theme.Slate900

enum class AuthMode {
  LOGIN,
  SIGNUP,
  VERIFY_OTP,
  FORGOT_PASSWORD
}

@Composable
fun AuthDialog(
  currentAccount: UserAccount,
  appLanguage: AppLanguage = AppLanguage.URDU,
  onDismiss: () -> Unit,
  onLoginSuccess: (mobile: String, shopName: String, region: String) -> Unit
) {
  val context = LocalContext.current
  val isUrdu = appLanguage == AppLanguage.URDU

  var mode by remember { mutableStateOf(if (currentAccount.isLoggedIn) AuthMode.LOGIN else AuthMode.LOGIN) }
  var mobileNumber by remember { mutableStateOf(currentAccount.mobileNumber) }
  var shopName by remember { mutableStateOf(currentAccount.shopName) }
  var ownerName by remember { mutableStateOf(currentAccount.ownerName) }
  var cityRegion by remember { mutableStateOf(currentAccount.cityRegion) }
  var otpCodeInput by remember { mutableStateOf("") }
  var generatedOtp by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .clip(RoundedCornerShape(24.dp))
        .testTag("auth_dialog"),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Top row with close
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
              modifier = Modifier.size(36.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Security,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = when (mode) {
                AuthMode.LOGIN -> if (isUrdu) "لاگ اِن / لاگ آؤٹ اکاؤنٹ" else "User Account Login"
                AuthMode.SIGNUP -> if (isUrdu) "نیا دکان اکاؤنٹ بنائیں" else "Register Business Account"
                AuthMode.VERIFY_OTP -> if (isUrdu) "ڈیمو کوڈ کی تصدیق" else "Verify local demo code"
                AuthMode.FORGOT_PASSWORD -> if (isUrdu) "پاسورڈ مدد" else "Password help"
              },
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = Slate900
            )
          }

          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Region / Security Info Banner
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.background,
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Place, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isUrdu)
                "آپ کا کاروباری ڈیٹا اسی ڈیوائس پر محفوظ ہے۔ دوسری ڈیوائس پر منتقل کرنے کے لیے انکرپٹڈ بیک اپ استعمال کریں۔"
              else
                "Business data is stored on this device. Use an encrypted backup to move it to another device.",
              fontSize = 11.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (errorMessage != null) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFFEE2E2),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
          ) {
            Text(
              text = errorMessage ?: "",
              color = Color(0xFFDC2626),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        // Mode: LOGIN
        if (mode == AuthMode.LOGIN) {
          OutlinedTextField(
            value = mobileNumber,
            onValueChange = { mobileNumber = it },
            label = { Text(if (isUrdu) "موبائل نمبر (Primary Unique Key)" else "Mobile Number (Primary Key)") },
            placeholder = { Text("0302-7761415") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth().testTag("auth_mobile_input")
          )

          Spacer(modifier = Modifier.height(10.dp))

          Spacer(modifier = Modifier.height(14.dp))


          Button(
            onClick = {
              if (mobileNumber.isBlank()) {
                errorMessage = if (isUrdu) "برائے مہربانی اپنا موبائل نمبر درج کریں۔" else "Please enter your mobile number."
                return@Button
              }
              Toast.makeText(context, if (isUrdu) "اسی ڈیوائس کا کاروباری ورک اسپیس کھولا جا رہا ہے۔" else "Opening the business workspace stored on this device.", Toast.LENGTH_SHORT).show()
              onLoginSuccess(mobileNumber, shopName, cityRegion)
              onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_login_btn")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isUrdu) "اس ڈیوائس پر جاری رکھیں" else "Continue on this device",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            TextButton(onClick = { mode = AuthMode.FORGOT_PASSWORD }) {
              Text(if (isUrdu) "پاسورڈ بھول گئے؟" else "Forgot Password?", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = { mode = AuthMode.SIGNUP }) {
              Text(if (isUrdu) "نیا اکاؤنٹ بنائیں" else "New Registration", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
            }
          }
        }

        // Mode: SIGNUP
        if (mode == AuthMode.SIGNUP) {
          OutlinedTextField(
            value = shopName,
            onValueChange = { shopName = it },
            label = { Text(if (isUrdu) "دکان یا بزنس کا نام" else "Business / Shop Name") },
            placeholder = { Text("Arshad Traders") },
            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = mobileNumber,
            onValueChange = { mobileNumber = it },
            label = { Text(if (isUrdu) "موبائل نمبر (WhatsApp/SMS)" else "Owner Mobile Number") },
            placeholder = { Text("0302-7761415") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = cityRegion,
            onValueChange = { cityRegion = it },
            label = { Text(if (isUrdu) "شہر / ملک" else "City / Country") },
            placeholder = { Text("") },
            leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              if (mobileNumber.isBlank() || shopName.isBlank()) {
                errorMessage = if (isUrdu) "تمام معلومات درج کریں۔" else "Please complete all fields."
                return@Button
              }
              generatedOtp = (1000..9999).random().toString()
              otpCodeInput = ""
              mode = AuthMode.VERIFY_OTP
              Toast.makeText(context, if (isUrdu) "ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp منسلک نہیں۔" else "A demo code was generated on this device; SMS/WhatsApp delivery is not configured.", Toast.LENGTH_LONG).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Text(if (isUrdu) "او ٹی پی ویریفکیشن کوڈ بھیجیں ➔" else "Generate OTP Code ➔", fontWeight = FontWeight.Bold)
          }

          TextButton(onClick = { mode = AuthMode.LOGIN }) {
            Text(if (isUrdu) "پہلے سے اکاؤنٹ ہے؟ لاگ اِن کریں" else "Already have an account? Login", fontSize = 12.sp)
          }
        }

        // Mode: VERIFY_OTP
        if (mode == AuthMode.VERIFY_OTP) {
          Text(
            text = if (isUrdu)
              "یہ ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp سے نہیں بھیجا گیا۔ کوڈ درج کریں:"
            else
              "This demo code was generated on this device; it was not sent by SMS/WhatsApp. Enter the code below:",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(10.dp))

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.padding(vertical = 4.dp)
          ) {
            Text(
              text = "Local demo code (not sent): $generatedOtp",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = otpCodeInput,
            onValueChange = { otpCodeInput = it },
            label = { Text("Enter 4-Digit Code") },
            placeholder = { Text("4-digit demo code") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth(0.6f)
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              if (com.example.business.AuthOtpPolicy.isValid(otpCodeInput, generatedOtp)) {
                Toast.makeText(context, if (isUrdu) "کاروباری پروفائل اسی ڈیوائس پر بن گیا!" else "Business profile created on this device.", Toast.LENGTH_SHORT).show()
                onLoginSuccess(mobileNumber, shopName, cityRegion)
                onDismiss()
              } else {
                errorMessage = if (isUrdu) "ڈیمو کوڈ درست درج کریں۔" else "Enter the exact 4-digit demo code shown above."
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Text(if (isUrdu) "تصدیق مکمل کریں ✅" else "Verify & Complete Signup ✅", fontWeight = FontWeight.Bold)
          }
        }

        // Mode: FORGOT_PASSWORD
        if (mode == AuthMode.FORGOT_PASSWORD) {
          Text(
            text = if (isUrdu)
              "اس آف لائن ورژن میں کلاؤڈ پاسورڈ ریکوری دستیاب نہیں۔ آپ کا ڈیٹا اسی ڈیوائس پر محفوظ ہے؛ بیک اپ اور بحالی کے لیے Settings استعمال کریں۔"
            else
              "Cloud password recovery is not configured in this offline version. Your data remains on this device; use Settings > Backup & Data to restore a saved backup.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = mobileNumber,
            onValueChange = { mobileNumber = it },
            label = { Text("Mobile Number") },
            placeholder = { Text("0302-7761415") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(12.dp),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              mode = AuthMode.LOGIN
              Toast.makeText(context, if (isUrdu) "SMS/WhatsApp ریکوری دستیاب نہیں؛ بیک اپ اور بحالی استعمال کریں۔" else "SMS/WhatsApp recovery is unavailable; use Backup & Data.", Toast.LENGTH_LONG).show()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Text(if (isUrdu) "لاگ اِن پر واپس جائیں" else "Back to login", fontWeight = FontWeight.Bold)
          }

          TextButton(onClick = { mode = AuthMode.LOGIN }) {
            Text(if (isUrdu) "واپس لاگ اِن پر جائیں" else "Back to Login", fontSize = 12.sp)
          }
        }
      }
    }
  }
}
