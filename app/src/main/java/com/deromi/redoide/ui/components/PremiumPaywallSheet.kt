package com.deromi.redoide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumPaywallSheet(
    priceText: String,
    isPremium: Boolean,
    statusMessage: String?,
    onSubscribeClick: () -> Unit,
    onSubscribeRuStoreClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF161B22),
        contentColor = Color(0xFFE6EDF3)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "RedoIDE Premium",
                color = Color(0xFFD2A8FF),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Функции, которых никогда не было в мобильных IDE",
                color = Color(0xFF8B949E),
                fontSize = 13.sp
            )

            Spacer(Modifier.height(16.dp))

            PremiumFeatureRow(
                icon = Icons.Default.History,
                title = "Машина времени кода",
                desc = "Слайдер истории правок с мгновенным откатом к любой секунде."
            )
            PremiumFeatureRow(
                icon = Icons.Default.Visibility,
                title = "Рентген выполнения (X-Ray)",
                desc = "Живой инспектор переменных, циклов и функций прямо рядом с кодом."
            )
            PremiumFeatureRow(
                icon = Icons.Default.AutoFixHigh,
                title = "Авто-лечение ошибок",
                desc = "Исправление SyntaxError и CS1002 в одно касание из консоли."
            )
            PremiumFeatureRow(
                icon = Icons.Default.Mic,
                title = "Голос → Код",
                desc = "Диктовка логики на русском/английском прямо в редактор."
            )
            PremiumFeatureRow(
                icon = Icons.Default.PictureInPictureAlt,
                title = "Плавающая мини-консоль (PiP)",
                desc = "Запуск скриптов поверх других приложений."
            )

            if (!statusMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = statusMessage,
                    color = Color(0xFF58A6FF),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF21262D), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = onSubscribeClick,
                enabled = !isPremium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD2A8FF),
                    contentColor = Color(0xFF0D1117)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (isPremium) "Подписка активна" else "Google Play • $priceText",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!isPremium) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSubscribeRuStoreClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0077FF),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Оплатить через RuStore • 100 ₽ / неделя",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PremiumFeatureRow(
    icon: ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD2A8FF))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Color(0xFFE6EDF3), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = Color(0xFF8B949E), fontSize = 12.sp)
        }
    }
}
