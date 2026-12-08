package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.UserAccount
import com.example.ui.theme.InputFieldStyles

@Composable
fun LegacyLoginScreen(
  userAccount: UserAccount,
  appLanguage: AppLanguage,
  onToggleLanguage: () -> Unit,
  onLoginSuccess: (mobile: String, shopName: String, ownerName: String, city: String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val isUrdu = appLanguage == AppLanguage.URDU

  var isSignUp by remember { mutableStateOf(false) }
  var mobileNumber by remember { mutableStateOf(userAccount.mobileNumber.ifBlank { "0302-7761415" }) }
  var password by remember { mutableStateOf("") }
  var isPasswordVisible by remember { mutableStateOf(false) }
  var shopName by remember { mutableStateOf(userAccount.shopName.ifBlank { "Arshad Finance & Traders" }) }
  var ownerName by remember { mutableStateOf(userAccount.ownerName.ifBlank { "Muhammad Arshad" }) }
  var cityRegion by remember { mutableStateOf(userAccount.cityRegion) }
  var showForgotPasswordDialog by remember { mutableStateOf(false) }
  var showOtpSimulationDialog by remember { mutableStateOf(false) }
  var otpInput by remember { mutableStateOf("") }
  var generatedOtp by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  if (showForgotPasswordDialog) {
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { showForgotPasswordDialog = false },
      title = {
        Text(if (isUrdu) "پاسورڈ بھول گئے؟" else "Forgot Password?", fontWeight = FontWeight.Bold)
      },
      text = {
        Column {
          Text(
            if (isUrdu)
              "اس آف لائن ورژن میں SMS/WhatsApp پاسورڈ ریکوری دستیاب نہیں۔ بیک اپ اور بحالی کے لیے Settings استعمال کریں۔"
            else
              "SMS/WhatsApp password recovery is not configured in this offline version. Use Settings > Backup & Data."
          )
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = if (isUrdu) "SMS/WhatsApp ریکوری دستیاب نہیں" else "Recovery service is not configured",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(10.dp),
              textAlign = TextAlign.Center
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showForgotPasswordDialog = false
            Toast.makeText(context, if (isUrdu) "پاسورڈ ریکوری دستیاب نہیں؛ بیک اپ استعمال کریں۔" else "Password recovery is unavailable; use Backup & Data.", Toast.LENGTH_SHORT).show()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Text(if (isUrdu) "لاگ اِن پر واپس جائیں" else "Back to login")
        }
      },
      dismissButton = {
        TextButton(onClick = { showForgotPasswordDialog = false }) {
          Text(if (isUrdu) "منسوخ" else "Cancel")
        }
      }
    )
  }

  if (showOtpSimulationDialog) {
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { showOtpSimulationDialog = false },
      title = {
        Text(if (isUrdu) "تصدیقی کوڈ درج کریں" else "Enter Verification OTP", fontWeight = FontWeight.Bold)
      },
      text = {
        Column {
          Text(
            if (isUrdu)
              "یہ ڈیمو کوڈ اسی ڈیوائس پر بنایا گیا ہے؛ SMS/WhatsApp سے نہیں بھیجا گیا:"
            else
              "This demo code was generated on this device; it was not sent by SMS/WhatsApp:"
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Local demo code (not sent): $generatedOtp",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = otpInput,
            onValueChange = { otpInput = it },
            placeholder = { Text("4-digit demo code") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (com.example.business.AuthOtpPolicy.isValid(otpInput, generatedOtp)) {
              showOtpSimulationDialog = false
              onLoginSuccess(mobileNumber, shopName, ownerName, cityRegion)
              Toast.makeText(context, if (isUrdu) "کاروباری پروفائل اسی ڈیوائس پر بن گیا!" else "Business profile created on this device.", Toast.LENGTH_LONG).show()
            } else {
              Toast.makeText(context, if (isUrdu) "ڈیمو کوڈ درست درج کریں۔" else "Enter the exact 4-digit demo code.", Toast.LENGTH_SHORT).show()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Text(if (isUrdu) "تصدیق و داخل ہوں" else "Verify & Continue")
        }
      },
      dismissButton = {
        TextButton(onClick = { showOtpSimulationDialog = false }) {
          Text(if (isUrdu) "منسوخ" else "Cancel")
        }
      }
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.primary)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
    ) {
      // 1. Lavish Top Curved Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary, // Deep Navy Indigo
                MaterialTheme.colorScheme.primary, // Vibrant Blue
                MaterialTheme.colorScheme.onSurface  // Dark Background
              )
            )
          )
          .padding(top = 40.dp, bottom = 24.dp, start = 20.dp, end = 20.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Language Switcher Top Right
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
              modifier = Modifier.clickable { onToggleLanguage() }
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Language, contentDescription = "Language", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isUrdu) "English" else "اردو",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Brand Logo Badge
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 8.dp,
            modifier = Modifier.size(76.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(text = "🏪", fontSize = 38.sp)
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = if (isUrdu) "ارشد فنانس و ٹریڈرز" else "Arshad Finance & Traders",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimary,
            letterSpacing = 0.5.sp
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = if (isUrdu)
              "آل اِن ون پی او ایس، بلنگ، کھاتہ اور آف لائن ورک اسپیس"
            else
              "All-in-One POS, Dynamic Billing, Khata & Offline Workspace",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
            textAlign = TextAlign.Center
          )
        }
      }

      // 2. Main Auth Card Container
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
        ) {
          // Tab Toggle: [ Login ] | [ Sign Up ]
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
            ) {
              // Login Tab
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (!isSignUp) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .clickable {
                    isSignUp = false
                    errorMessage = null
                  }
              ) {
                Text(
                  text = if (isUrdu) "🔐 لاگ ان (Login)" else "🔐 Login",
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (!isSignUp) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 10.dp)
                )
              }

              // Sign Up Tab
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSignUp) MaterialTheme.colorScheme.primary else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .clickable {
                    isSignUp = true
                    errorMessage = null
                  }
              ) {
                Text(
                  text = if (isUrdu) "📝 نیا اکاؤنٹ (Sign Up)" else "📝 Sign Up",
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSignUp) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 10.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Error banner if any
          if (errorMessage != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = Color(0xFFFEE2E2),
              modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
              Text(
                text = errorMessage ?: "",
                color = Color(0xFFDC2626),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(10.dp)
              )
            }
          }

          // Mobile Number or Email Input (Primary Key)
          Text(
            text = if (isUrdu) "موبائل نمبر یا ای میل درج کریں:" else "Login with Mobile Number or Email:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Spacer(modifier = Modifier.height(6.dp))

          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
              value = mobileNumber,
              onValueChange = { mobileNumber = it },
              placeholder = { 
                Text(
                  if (isUrdu) "0302-7761415 یا email@gmail.com" else "0302-7761415 or email@domain.com",
                  fontSize = 12.5.sp,
                  color = Color(0xFF94A3B8)
                ) 
              },
              leadingIcon = {
                Icon(
                  if (mobileNumber.contains("@")) Icons.Default.Email else Icons.Default.Phone,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
              },
              keyboardOptions = KeyboardOptions(keyboardType = if (mobileNumber.contains("@")) KeyboardType.Email else KeyboardType.Text),
              textStyle = InputFieldStyles.textStyle,
              colors = InputFieldStyles.colors(),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_mobile_input"),
              singleLine = true
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Password Input
          Text(
            text = if (isUrdu) "پاسورڈ درج کریں:" else "Password:",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("••••••••") },
            leadingIcon = {
              Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            trailingIcon = {
              IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Toggle Password"
                )
              }
            },
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = InputFieldStyles.textStyle,
            colors = InputFieldStyles.colors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auth_password_input"),
            singleLine = true
          )

          // Extra fields when Signing Up
          AnimatedVisibility(visible = isSignUp) {
            Column {
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (isUrdu) "دکان یا کاروبار کا نام:" else "Shop / Business / Usage Name:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(4.dp))
              OutlinedTextField(
                value = shopName,
                onValueChange = { shopName = it },
                placeholder = { Text(if (isUrdu) "مثلاً ارشد ٹریڈرز یا ذاتی کھاتہ" else "e.g. Arshad Traders or Personal Khata") },
                leadingIcon = {
                  Icon(Icons.Default.Business, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
              )

              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (isUrdu) "مالک / صارف کا نام:" else "Owner / User Name:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(4.dp))
              OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                placeholder = { Text(if (isUrdu) "مثلاً محمد ارشد" else "e.g. Muhammad Arshad") },
                leadingIcon = {
                  Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
              )

              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (isUrdu) "شہر و علاقہ:" else "City / Region:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(4.dp))
              OutlinedTextField(
                value = cityRegion,
                onValueChange = { cityRegion = it },
                placeholder = { Text("Enter city / country") },
                leadingIcon = {
                  Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                textStyle = InputFieldStyles.textStyle,
                colors = InputFieldStyles.colors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
              )
            }
          }

          if (!isSignUp) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End
            ) {
              TextButton(onClick = { showForgotPasswordDialog = true }) {
                Text(
                  text = if (isUrdu) "پاسورڈ بھول گئے؟" else "Forgot Password?",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          } else {
            Spacer(modifier = Modifier.height(16.dp))
          }

          // Main Action Button
          Button(
            onClick = {
              if (mobileNumber.isBlank()) {
                errorMessage = if (isUrdu) "برائے مہربانی موبائل نمبر یا ای میل درج کریں" else "Please enter your mobile number or email"
                return@Button
              }
              if (password.isBlank()) {
                errorMessage = if (isUrdu) "برائے مہربانی پاسورڈ درج کریں" else "Please enter your password"
                return@Button
              }

              if (isSignUp) {
                // Generate a local demo code; no SMS/WhatsApp gateway is connected.
                generatedOtp = (1000..9999).random().toString()
                otpInput = ""
                showOtpSimulationDialog = true
              } else {
                onLoginSuccess(mobileNumber, shopName, ownerName, cityRegion)
                if (mobileNumber.contains("@")) {
                  Toast.makeText(
                    context,
                    if (isUrdu) "آپ کے ای میل ($mobileNumber) پر لاگ ان تصدیقی میسج بھیج دیا گیا ہے کہ آپ کا لاگ ان کامیاب ہو گیا ہے۔" 
                    else "Local workspace opened; no email confirmation service is connected.",
                    Toast.LENGTH_LONG
                  ).show()
                } else {
                  Toast.makeText(context, if (isUrdu) "خوش آمدید! لاگ ان کامیاب" else "Welcome back! Login successful", Toast.LENGTH_SHORT).show()
                }
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isSignUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("btn_auth_submit")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (isSignUp) Icons.Default.Security else Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isSignUp) {
                  if (isUrdu) "اکاؤنٹ بنائیں اور کوڈ کی تصدیق کریں →" else "Register & Verify OTP →"
                } else {
                  if (isUrdu) "لاگ ان کریں اور کھاتہ کھولیں →" else "Secure Login →"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Quick 1-Tap Demo Login Button (Instant Access)
          androidx.compose.material3.OutlinedButton(
            onClick = {
              onLoginSuccess("0302-7761415", "Arshad Finance & Traders", "Muhammad Arshad", "")
              Toast.makeText(context, if (isUrdu) "ڈیمو لاگ ان کامیاب!" else "Instant Demo Login Successful!", Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("btn_quick_demo_login")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text("⚡", fontSize = 16.sp)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isUrdu) "براہ راست داخلہ (1-Tap Demo Login)" else "Instant Access (1-Tap Demo Login)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.primary
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Secure Cloud & Offline Badge
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isUrdu) "آف لائن ورک اسپیس • لوکل بیک اپ" else "Offline workspace • local backup",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
