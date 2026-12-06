package com.deromi.redoide.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deromi.redoide.data.IdeSettings
import com.deromi.redoide.ui.theme.IdeThemePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: IdeSettings,
    theme: IdeThemePalette,
    onUpdateSettings: (IdeSettings) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = theme.surface,
        contentColor = theme.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Настройки IDE",
                color = theme.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Размер шрифта редактора: ${settings.fontSizeSp.toInt()} sp",
                color = theme.text,
                fontSize = 14.sp
            )
            Slider(
                value = settings.fontSizeSp,
                onValueChange = { onUpdateSettings(settings.copy(fontSizeSp = it)) },
                valueRange = 11f..22f,
                colors = SliderDefaults.colors(
                    thumbColor = theme.primary,
                    activeTrackColor = theme.primary
                )
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Показывать номера строк", color = theme.text, fontSize = 15.sp)
                Switch(
                    checked = settings.showLineNumbers,
                    onCheckedChange = { onUpdateSettings(settings.copy(showLineNumbers = it)) }
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Автосохранение файлов", color = theme.text, fontSize = 15.sp)
                Switch(
                    checked = settings.autoSave,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoSave = it)) }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
