package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.model.AiAgent
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentEditDialog(
    initial: AiAgent,
    onSave: (AiAgent) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    var draft by remember(initial) { mutableStateOf(initial) }
    var tempText by remember(initial) { mutableStateOf(initial.temperature.toString()) }
    var tokensText by remember(initial) { mutableStateOf(initial.maxOutputTokens.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("إعدادات الوكيل", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(draft.name, { draft = draft.copy(name = it) }, "اسم الوكيل")
                WirdTextField(draft.goal, { draft = draft.copy(goal = it) }, "التخصص والوصف", singleLine = false, minLines = 2)

                Text("المزود", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdFilterChip("Google", selected = draft.provider == "google", onClick = { draft = draft.copy(provider = "google") })
                    WirdFilterChip("OpenRouter", selected = draft.provider == "openrouter", onClick = { draft = draft.copy(provider = "openrouter") })
                }

                WirdTextField(draft.model, { draft = draft.copy(model = it) }, "معرف النموذج")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdTextField(tempText, { tempText = it }, "الحرارة (0.0-1.0)", modifier = Modifier.weight(1f))
                    WirdTextField(tokensText, { tokensText = it.filter(Char::isDigit) }, "أقصى الرموز", modifier = Modifier.weight(1f))
                }

                Text("صلاحيات الكتابة", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdRepository.allAgentResources.filter { it != "ai/activity" }.forEach { res ->
                        val checked = res in draft.writeResources
                        WirdFilterChip(
                            label = res,
                            selected = checked,
                            onClick = {
                                val next = if (checked) draft.writeResources - res else draft.writeResources + res
                                draft = draft.copy(writeResources = next)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { draft = draft.copy(allowAgentConsult = !draft.allowAgentConsult) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = draft.allowAgentConsult,
                        onCheckedChange = { draft = draft.copy(allowAgentConsult = it) }
                    )
                    Text("السماح باستشارة وكيل آخر", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = "حفظ الوكيل",
                        onClick = {
                            onSave(
                                draft.copy(
                                    temperature = tempText.toDoubleOrNull()?.coerceIn(0.0, 2.0) ?: 0.2,
                                    maxOutputTokens = tokensText.toIntOrNull()?.coerceIn(256, 32768) ?: 4096
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WirdSoftButton(text = "إلغاء", onClick = onDismiss)
                }
            }
        }
    }
}
