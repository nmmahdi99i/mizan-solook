package com.solook.mizan.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solook.mizan.ui.components.MizanCard
import com.solook.mizan.ui.theme.MizanThemeExtras

@Composable
fun ToolsHubScreen(
    onNavigateToTasbih: () -> Unit,
    onNavigateToDuas: () -> Unit,
    onNavigateToJournal: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = MizanThemeExtras.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tools_header") {
            Column {
                Text(
                    text = "ابزارها و تنظیمات",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "همراه کاملاً آفلاین برای ذکر، قرائت دعا، یادداشت خصوصی و بکاپ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "tool_tasbih") {
            ToolHubItemCard(
                title = "تسبیح‌شمار هوشمند",
                subtitle = "حالت ویژه تسبیحات حضرت زهرا (۳۴-۳۳-۳۳) با ویبره مرحله‌ای + ذکر آزاد و ثبت خودکار",
                icon = Icons.Rounded.TouchApp,
                accentColor = extras.axisPeace,
                onClick = onNavigateToTasbih
            )
        }

        item(key = "tool_duas") {
            ToolHubItemCard(
                title = "ادعیه و اذکار منتخب آفلاین",
                subtitle = "زیارت عاشورا، ناد علی، آیت‌الکرسی، چهار قل، دعای عهد و آیات شهاب با حالت مطالعه شب",
                icon = Icons.Rounded.MenuBook,
                accentColor = extras.axisConnection,
                onClick = onNavigateToDuas
            )
        }

        item(key = "tool_journal") {
            ToolHubItemCard(
                title = "دفترچه خصوصی تلنگرها و خواب‌ها",
                subtitle = "ثبت تجربه‌های باطنی، خواب‌ها و یادداشت‌های شخصی پشت قفل بیومتریک یا رمز عددی",
                icon = Icons.Rounded.Lock,
                accentColor = extras.axisMetaphysical,
                onClick = onNavigateToJournal
            )
        }

        item(key = "tool_settings") {
            ToolHubItemCard(
                title = "تنظیمات، اوقات شرعی و بکاپ JSON",
                subtitle = "انتخاب شهر یا مختصات دستی، تم روشن/تاریک، مرز روز شرعی، حالت محتاطانه و پشتیبان‌گیری",
                icon = Icons.Rounded.Settings,
                accentColor = extras.goldAccent,
                onClick = onNavigateToSettings
            )
        }

        item(key = "tools_privacy_note") {
            Spacer(modifier = Modifier.height(4.dp))
            MizanCard(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "حریم خصوصی ۱۰۰٪ آفلاین",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "اپلیکیشن «میزان سلوک» فاقد هرگونه مجوز اینترنت است. تمام آمارها، لغزش‌ها و یادداشت‌های شما منحصراً در حافظه داخلی گوشی خودتان نگهداری می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToolHubItemCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    MizanCard(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
