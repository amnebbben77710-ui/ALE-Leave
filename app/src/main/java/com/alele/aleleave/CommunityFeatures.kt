package com.alele.aleleave

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun RoomCommunityTools(roomName: String) {
    var expanded by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("إزعاج أو إساءة") }
    var submitted by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        OutlinedButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (expanded) "إخفاء أدوات المجتمع" else "أدوات المجتمع وقواعد الغرفة") }

        if (expanded) {
            Surface(color = Color(0xFF1D1B20), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("قواعد $roomName", color = Color(0xFFD8AD55), fontSize = 15.sp)
                    Text("• احترم جميع المشاركين.\n• تجنب الإزعاج والرسائل المتكررة.\n• لا تشارك معلوماتك الشخصية.\n• أبلغ عن المحتوى المخالف للمشرفين.", color = Color(0xFFB9B2A5), fontSize = 12.sp)
                    Text("فعاليات المجتمع", color = Color(0xFFD8AD55), fontSize = 14.sp)
                    Text("جلسة تعارف • تحدي معلومات • أمسية مواهب — مواعيد تجريبية", color = Color.White, fontSize = 12.sp)
                    TextButton(onClick = { showReport = true; submitted = false }) {
                        Text("الإبلاغ عن مشكلة في الغرفة", color = Color(0xFFD8AD55))
                    }
                }
            }
        }
    }

    if (showReport) {
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("إبلاغ تجريبي", color = Color(0xFFD8AD55)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("اختر سبب البلاغ. لن يُرسل إلى خادم في هذه النسخة.", color = Color(0xFFB9B2A5), fontSize = 12.sp)
                    listOf("إزعاج أو إساءة", "محتوى غير مناسب", "انتحال شخصية", "مشكلة تقنية").forEach { reason ->
                        Row {
                            RadioButton(selected = reportReason == reason, onClick = { reportReason = reason })
                            Text(reason, modifier = Modifier.padding(top = 12.dp), color = Color.White)
                        }
                    }
                    if (submitted) Text("تم تسجيل البلاغ محلياً للعرض التجريبي.", color = Color(0xFFD8AD55))
                }
            },
            confirmButton = {
                TextButton(onClick = { submitted = true }) { Text("إرسال تجريبي") }
            },
            dismissButton = {
                TextButton(onClick = { showReport = false }) { Text("إغلاق") }
            },
            containerColor = Color(0xFF1D1B20)
        )
    }
}
