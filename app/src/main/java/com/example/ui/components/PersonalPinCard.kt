package com.example.ui.components

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarmWhite
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

data class PersonalPinUiState(
    val hasPin: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinUpdatedAt: String = "",
    val pinUpdatedBy: String = "",
    val isLocked: Boolean = false,
    val attemptsRemaining: Int = 5,
    val viewLimitationNote: String = "پین شخصی به‌صورت یک‌طرفه (هش‌شده با bcrypt) ذخیره می‌شود و متن اصلی آن قابل بازیابی یا نمایش مجدد نیست.",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

private enum class PinDialogMode {
    SET,
    VERIFY,
    CHANGE,
    DISABLE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalPinCard(
    pinState: PersonalPinUiState,
    onRefresh: () -> Unit,
    onVerifyPin: (pin: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSetOrChangePin: (newPin: String, currentPin: String, currentPassword: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onDisablePin: (currentPin: String, currentPassword: String, onResult: (Boolean, String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDialog by remember { mutableStateOf<PinDialogMode?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }

    BetmoLuxuryGlassCard(
        shape = RoundedCornerShape(18.dp),
        borderStroke = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth().testTag("profile_personal_pin_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (pinState.pinEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "پین شخصی",
                    tint = if (pinState.isLocked) ErrorRed else DeepGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    MokText(
                        text = "پین شخصی (اختیاری)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    val statusText = when {
                        pinState.isLocked -> "موقتاً قفل (ورود عادی فعال است)"
                        pinState.pinEnabled -> "فعال"
                        else -> "تنظیم‌نشده"
                    }
                    MokText(
                        text = "وضعیت: $statusText",
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            pinState.isLocked -> ErrorRed
                            pinState.pinEnabled -> SuccessGreen
                            else -> DeepGold
                        },
                        modifier = Modifier.testTag("profile_pin_status_text")
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("profile_pin_refresh_btn")
                ) {
                    if (pinState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepGold)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی وضعیت پین", tint = DarkBrown)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CreamBg,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MokText(
                        text = "تنظیم پین کاملاً اختیاری است و هیچ‌گاه جایگزین ورود عادی با رمز عبور نمی‌شود. در صورت قفل یا غیرفعال شدن پین، دسترسی عادی به حساب شما بدون تغییر باقی می‌ماند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    if (pinState.pinEnabled) {
                        MokText(
                            text = pinState.viewLimitationNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                        if (pinState.pinUpdatedAt.isNotBlank()) {
                            MokText(
                                text = "آخرین تغییر: ${pinState.pinUpdatedAt.take(19).replace('T', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            if (feedbackMessage != null) {
                MokText(
                    text = feedbackMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (feedbackError) ErrorRed else SuccessGreen,
                    modifier = Modifier.testTag("profile_pin_feedback_text")
                )
            }
            if (pinState.errorMessage != null) {
                MokText(
                    text = pinState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!pinState.pinEnabled) {
                    Button(
                        onClick = {
                            feedbackMessage = null
                            activeDialog = PinDialogMode.SET
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_pin_set_btn")
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("تنظیم پین شخصی")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            feedbackMessage = null
                            activeDialog = PinDialogMode.VERIFY
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_pin_verify_btn")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("بررسی پین")
                    }
                    Button(
                        onClick = {
                            feedbackMessage = null
                            activeDialog = PinDialogMode.CHANGE
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown, contentColor = WarmWhite),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_pin_change_btn")
                    ) {
                        Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        MokText("تغییر پین")
                    }
                    OutlinedButton(
                        onClick = {
                            feedbackMessage = null
                            activeDialog = PinDialogMode.DISABLE
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_pin_disable_btn")
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = ErrorRed)
                        Spacer(Modifier.width(6.dp))
                        MokText("غیرفعال‌سازی پین", color = ErrorRed)
                    }
                }
            }
        }
    }

    activeDialog?.let { mode ->
        PersonalPinDialog(
            mode = mode,
            onDismiss = { activeDialog = null },
            onVerifyPin = { pin, done ->
                onVerifyPin(pin) { ok, msg ->
                    feedbackMessage = msg
                    feedbackError = !ok
                    if (ok) activeDialog = null
                    done(ok, msg)
                }
            },
            onSetOrChangePin = { newPin, currentPin, currentPassword, done ->
                onSetOrChangePin(newPin, currentPin, currentPassword) { ok, msg ->
                    feedbackMessage = msg
                    feedbackError = !ok
                    if (ok) activeDialog = null
                    done(ok, msg)
                }
            },
            onDisablePin = { currentPin, currentPassword, done ->
                onDisablePin(currentPin, currentPassword) { ok, msg ->
                    feedbackMessage = msg
                    feedbackError = !ok
                    if (ok) activeDialog = null
                    done(ok, msg)
                }
            }
        )
    }
}

@Composable
private fun PersonalPinDialog(
    mode: PinDialogMode,
    onDismiss: () -> Unit,
    onVerifyPin: (pin: String, done: (Boolean, String) -> Unit) -> Unit,
    onSetOrChangePin: (newPin: String, currentPin: String, currentPassword: String, done: (Boolean, String) -> Unit) -> Unit,
    onDisablePin: (currentPin: String, currentPassword: String, done: (Boolean, String) -> Unit) -> Unit
) {
    var usePasswordForAuth by remember { mutableStateOf(false) }
    var currentCredential by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showSecrets by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val title = when (mode) {
        PinDialogMode.SET -> "تنظیم پین شخصی"
        PinDialogMode.VERIFY -> "بررسی محافظت‌شده پین"
        PinDialogMode.CHANGE -> "تغییر پین شخصی"
        PinDialogMode.DISABLE -> "غیرفعال‌سازی پین شخصی"
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = ParchmentCream,
        title = { MokText(title, color = TextPrimary, fontWeight = FontWeight.Normal) },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
            ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (mode == PinDialogMode.VERIFY) {
                        MokText(
                            text = "به دلیل ذخیره‌سازی امن به‌صورت هش یک‌طرفه، متن پین فعلی قابل نمایش نیست؛ با وارد کردن آن می‌توانید صحت آن را بررسی کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepGold
                        )
                    }
                    if (mode == PinDialogMode.CHANGE || mode == PinDialogMode.DISABLE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !usePasswordForAuth,
                                onClick = { usePasswordForAuth = false; currentCredential = ""; localError = null },
                                label = { MokText("با پین فعلی") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = usePasswordForAuth,
                                onClick = { usePasswordForAuth = true; currentCredential = ""; localError = null },
                                label = { MokText("با رمز عبور حساب") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        OutlinedTextField(
                            value = currentCredential,
                            onValueChange = { currentCredential = it; localError = null },
                            label = { MokText(if (usePasswordForAuth) "رمز عبور فعلی حساب" else "پین فعلی") },
                            singleLine = true,
                            visualTransformation = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (usePasswordForAuth) KeyboardType.Password else KeyboardType.NumberPassword
                            ),
                            trailingIcon = {
                                IconButton(onClick = { showSecrets = !showSecrets }) {
                                    Icon(
                                        if (showSecrets) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showSecrets) "پنهان کردن" else "نمایش"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pin_dialog_current_input")
                        )
                    }
                    if (mode == PinDialogMode.SET || mode == PinDialogMode.CHANGE || mode == PinDialogMode.VERIFY) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩' }.take(8); localError = null },
                            label = { MokText(if (mode == PinDialogMode.VERIFY) "پین شخصی (۴ تا ۸ رقم)" else "پین جدید (۴ تا ۸ رقم)") },
                            singleLine = true,
                            visualTransformation = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = {
                                IconButton(onClick = { showSecrets = !showSecrets }) {
                                    Icon(
                                        if (showSecrets) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showSecrets) "پنهان کردن" else "نمایش"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pin_dialog_new_input")
                        )
                    }
                    if (mode == PinDialogMode.SET || mode == PinDialogMode.CHANGE) {
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { confirmPin = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' || ch in '٠'..'٩' }.take(8); localError = null },
                            label = { MokText("تکرار پین جدید") },
                            singleLine = true,
                            visualTransformation = if (showSecrets) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth().testTag("pin_dialog_confirm_input")
                        )
                    }
                    if (localError != null) {
                        MokText(localError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    localError = null
                    when (mode) {
                        PinDialogMode.VERIFY -> {
                            if (newPin.trim().length !in 4..8) {
                                localError = "پین باید بین ۴ تا ۸ رقم باشد."
                                return@Button
                            }
                            busy = true
                            onVerifyPin(newPin.trim()) { ok, msg ->
                                busy = false
                                if (!ok) localError = msg
                            }
                        }
                        PinDialogMode.SET, PinDialogMode.CHANGE -> {
                            if (newPin.trim().length !in 4..8) {
                                localError = "پین باید بین ۴ تا ۸ رقم باشد."
                                return@Button
                            }
                            if (newPin.trim() != confirmPin.trim()) {
                                localError = "پین جدید و تکرار آن یکسان نیست."
                                return@Button
                            }
                            if (mode == PinDialogMode.CHANGE && currentCredential.isBlank()) {
                                localError = if (usePasswordForAuth) "رمز عبور فعلی الزامی است." else "پین فعلی الزامی است."
                                return@Button
                            }
                            busy = true
                            onSetOrChangePin(
                                newPin.trim(),
                                if (mode == PinDialogMode.CHANGE && !usePasswordForAuth) currentCredential.trim() else "",
                                if (mode == PinDialogMode.CHANGE && usePasswordForAuth) currentCredential else ""
                            ) { ok, msg ->
                                busy = false
                                if (!ok) localError = msg
                            }
                        }
                        PinDialogMode.DISABLE -> {
                            if (currentCredential.isBlank()) {
                                localError = if (usePasswordForAuth) "رمز عبور فعلی الزامی است." else "پین فعلی الزامی است."
                                return@Button
                            }
                            busy = true
                            onDisablePin(
                                if (!usePasswordForAuth) currentCredential.trim() else "",
                                if (usePasswordForAuth) currentCredential else ""
                            ) { ok, msg ->
                                busy = false
                                if (!ok) localError = msg
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == PinDialogMode.DISABLE) ErrorRed else DarkBrown,
                    contentColor = WarmWhite
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("pin_dialog_submit_btn")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = WarmWhite)
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    MokText(
                        when (mode) {
                            PinDialogMode.SET -> "فعال‌سازی"
                            PinDialogMode.VERIFY -> "بررسی"
                            PinDialogMode.CHANGE -> "ذخیره تغییر"
                            PinDialogMode.DISABLE -> "غیرفعال‌سازی"
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                MokText("انصراف", color = DarkBrown)
            }
        }
    )
}
