@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.User
import com.heto.obrait.net.friendly

/** Phone + code login, the way the API and the site do it (the code arrives on WhatsApp). */
@Composable
fun LoginScreen(
    onSendCode: suspend (String) -> Unit,
    onVerify: suspend (String, String) -> User?,
    onDone: (User) -> Unit,
    onBack: () -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var stage by remember { mutableIntStateOf(0) } // 0 = phone, 1 = code
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("أوبرايت", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(
            if (stage == 0) "اكتب رقمك وهنبعتلك كود على واتساب" else "الكود وصل على واتساب",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        if (stage == 0) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                label = { Text("رقم الموبايل") },
                placeholder = { Text("01xxxxxxxxx") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
        } else {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text("الكود") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                scope.launch {
                    busy = true; error = null
                    try {
                        if (stage == 0) {
                            if (phone.length < 8) { error = "اكتب رقم صح"; return@launch }
                            onSendCode(phone)
                            stage = 1
                        } else {
                            if (code.length != 6) { error = "الكود ٦ أرقام"; return@launch }
                            val u = onVerify(phone, code)
                            if (u != null) onDone(u) else error = "الكود مش صح"
                        }
                    } catch (e: Throwable) {
                        error = e.friendly()
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(50),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text(if (stage == 0) "ابعت الكود" else "أكد الكود")
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { if (stage == 1) { stage = 0; error = null } else onBack() }) {
            Text(if (stage == 1) "غيّر الرقم" else "بعدين")
        }
    }
}
