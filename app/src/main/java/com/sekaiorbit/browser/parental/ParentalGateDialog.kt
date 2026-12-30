package com.sekaiorbit.browser.parental

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sekaiorbit.browser.ui.OrbitDialog
import com.sekaiorbit.browser.ui.OrbitOutlinedTextField
import com.sekaiorbit.browser.ui.theme.LocalOrbitColors

@Composable
fun ParentalGateDialog(
    areaLabel: String,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOrbitColors.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lockedOut = now < lockoutUntil
    LaunchedEffect(lockedOut) {
        while (System.currentTimeMillis() < lockoutUntil) {
            delay(500)
            now = System.currentTimeMillis()
        }
    }

    OrbitDialog(
        title = "Parental Lock ($areaLabel)",
        onDismiss = onDismiss,
        confirmText = "Unlock",
        confirmEnabled = pin.isNotBlank() && !lockedOut,
        onConfirm = {
            if (ParentalControls.verifyPin(context, pin)) {
                onUnlocked()
            } else {
                failedAttempts += 1
                if (failedAttempts >= 3) {
                    lockoutUntil = System.currentTimeMillis() + 15_000L
                    failedAttempts = 0
                    now = System.currentTimeMillis()
                }
                error = true
                pin = ""
            }
        }
    ) {
        Column {
            Text(
                text = "Enter your parental control PIN to open $areaLabel.",
                color = colors.secondaryText,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            OrbitOutlinedTextField(
                value = pin,
                onValueChange = { pin = it; error = false },
                label = "PIN",
                isError = error,
                enabled = !lockedOut,
                modifier = Modifier.fillMaxWidth()
            )
            if (lockedOut) {
                Text(
                    "Too many attempts. Try again in ${((lockoutUntil - now) / 1000 + 1)}s.",
                    color = colors.colorError,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else if (error) {
                Text("Incorrect PIN", color = colors.colorError, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
