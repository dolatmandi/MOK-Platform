package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.BetmoMusicalLoader
import com.example.ui.components.FloatingMusicalAtmosphere
import com.example.ui.components.LuxuryDarkGoldBrush
import com.example.ui.components.LuxuryGoldButton
import com.example.ui.components.MetallicGoldBrush
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.TextPrimary

@Composable
fun ForceChangePasswordScreen(
    username: String,
    isLoading: Boolean,
    errorMessage: String?,
    onSubmitNewPassword: (newPassword: String, confirmPassword: String) -> Unit
) {
    // Strictly prevent bypassing or dismissing the mandatory first-login rotation step
    BackHandler(enabled = true) {}

    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val hasMinLength = newPassword.length >= 12
    val passwordsMatch = newPassword.isNotEmpty() && newPassword == confirmPassword
    val canSubmit = !isLoading && hasMinLength && passwordsMatch

    val screenColors = com.example.ui.theme.rememberMokResolvedColors(
        componentId = "screen_force_change_password",
        sectionId = com.example.ui.theme.MokThemeSections.ADMIN,
        defaultContainerColor = WarmWhite,
        defaultBackgroundColor = LuxuryBlack,
        defaultTitleColor = TextPrimary,
        defaultTextColor = TextPrimary,
        defaultBorderColor = GoldAccent
    )
    val hasScreenBg = com.example.ui.theme.LocalMokScreenComponentId.current != null &&
        (screenColors.hasBackgroundOverride || screenColors.hasCustomGradient)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (hasScreenBg) Modifier else Modifier.background(LuxuryDarkGoldBrush))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        FloatingMusicalAtmosphere(darkTheme = true)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (screenColors.hasSurfaceOverride) screenColors.containerColor else WarmWhite
            ),
            border = BorderStroke(
                1.8.dp,
                if (screenColors.hasBorderOverride) androidx.compose.ui.graphics.SolidColor(screenColors.borderColor) else MetallicGoldBrush
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LuxuryBlack,
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(36.dp)
                    )
                }

                MokText(
                    text = "به امنیت حساب مدیریت خود خوش آمدید",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("force_change_password_title")
                )

                if (username.isNotBlank()) {
                    Surface(
                        color = GoldLight.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        MokText(
                            text = "حساب مدیریت: $username",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                MokText(
                    text = "برای محافظت از اطلاعات و تنظیمات MOK، لطفاً رمز اولیه را با یک رمز اختصاصی و امن جایگزین کنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { MokText("۱. رمز جدید") },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showNew = !showNew }) {
                            Icon(
                                imageVector = if (showNew) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showNew) "پنهان کردن رمز جدید" else "نمایش رمز جدید"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_new_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { MokText("۲. تکرار رمز جدید") },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showConfirm = !showConfirm }) {
                            Icon(
                                imageVector = if (showConfirm) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showConfirm) "پنهان کردن تکرار رمز" else "نمایش تکرار رمز"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_confirm_password_input")
                )

                Surface(
                    color = CreamBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PasswordRuleRow(
                            satisfied = hasMinLength,
                            text = "حداقل ۱۲ کاراکتر امن داشته باشد"
                        )
                        PasswordRuleRow(
                            satisfied = passwordsMatch,
                            text = "رمز جدید و تکرار آن با یکدیگر مطابقت داشته باشند"
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MokText(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                LuxuryGoldButton(
                    onClick = { onSubmitNewPassword(newPassword, confirmPassword) },
                    enabled = canSubmit,
                    darkStyle = true,
                    height = 52.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_change_password_submit")
                ) {
                    if (isLoading) {
                        BetmoMusicalLoader()
                        Spacer(Modifier.width(8.dp))
                        MokText("در حال ثبت رمز جدید...")
                    } else {
                        MokText("ثبت رمز جدید و ادامه", fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordRuleRow(
    satisfied: Boolean,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) SuccessGreen else DeepGold.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
        MokText(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) SuccessGreen else DarkBrown.copy(alpha = 0.8f)
        )
    }
}
