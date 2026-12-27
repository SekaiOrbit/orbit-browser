package com.sekaiorbit.browser.parental

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

    OrbitDialog(
        title = "Parental Lock ($areaLabel)",
        onDismiss = onDismiss,
        confirmText = "Unlock",
        confirmEnabled = pin.isNotBlank(),
        onConfirm = {
            if (ParentalControls.verifyPin(context, pin)) {
                onUnlocked()
            } else {
                error = true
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
                modifier = Modifier.fillMaxWidth()
            )
            if (error) {
                Text("Incorrect PIN", color = colors.colorError, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
