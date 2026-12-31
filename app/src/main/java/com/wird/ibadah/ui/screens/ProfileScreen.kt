package com.wird.ibadah.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.UserProfile
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val app = state.appState
    val profile = app.profile
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setProfilePhotoFromUri(uri)
    }

    val decodedAvatar = remember(profile.photo) {
        if (profile.photo.startsWith("data:image/")) {
            runCatching {
                val b64 = profile.photo.substringAfter("base64,", "")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    val earnedCount = remember(app) { AchievementEngine.generateAchievements(app).count { it.done } }
    val totalDhikr = app.dhikrCounters.sumOf { it.total.coerceAtLeast(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_profile_courtyard,
                eyebrow = "الهوية والمسيرة",
                title = "بطاقة المسلم",
                subtitle = "بطاقتك الشخصية وقيمك وأورادك اليومية في مكان واحد.",
                creditLabel = "Wikimedia Commons — Courtyard",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Islamic_courtyards",
                trailingAction = {
                    WirdSoftButton(
                        text = "الإعدادات",
                        icon = Icons.Outlined.Settings,
                        onClick = { viewModel.navigate(WirdRoute.SETTINGS) }
                    )
                }
            )
        }

        // Identity Card
        item {
            WirdGlassCard(
                goldBorder = true,
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { viewModel.openContextMenu("profile", "self") }
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(colors.accentDeep, colors.gold))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (decodedAvatar != null) {
                            Image(
                                bitmap = decodedAvatar,
                                contentDescription = "الصورة الشخصية",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val letter = profile.name.trim().firstOrNull()?.toString() ?: "م"
                            Text(
                                text = letter,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.displayLarge,
                                color = Color(0xFFF6FBFA)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profile.name.ifBlank { "مسلم يطلب السكينة" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Text(
                            text = profile.title.ifBlank { "رفيق وِرد اليومي" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.gold
                        )
                        val loc = listOf(profile.city, profile.country).filter { it.isNotBlank() }.joinToString("، ")
                        if (loc.isNotBlank()) {
                            Text(loc, style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                    }
                }

                if (profile.motto.isNotBlank()) {
                    Text(
                        text = "«${profile.motto}»",
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.accent
                    )
                }
                if (profile.about.isNotBlank()) {
                    Text(profile.about, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = "تعديل البطاقة",
                        icon = Icons.Outlined.Edit,
                        onClick = { showEditDialog = true },
                        modifier = Modifier.weight(1f).testTag("profile_edit_button")
                    )
                    WirdSoftButton(
                        text = "الصورة",
                        icon = Icons.Outlined.PhotoCamera,
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    if (profile.photo.isNotBlank()) {
                        WirdSoftButton(text = "حذف", danger = true, onClick = { viewModel.removeProfilePhoto() })
                    }
                }
            }
        }

        // 11 Stat Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(totalDhikr), "التسبيحات", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(earnedCount), "الإنجازات", Modifier.weight(1f), highlightGold = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(app.duaReadings.size), "قراءات الأدعية", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(app.quranFavorites.size), "الآيات المفضلة", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(app.challenges.size), "التحديات", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(app.reflections.size), "التأملات", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(app.ideaNotes.size), "الأفكار", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(app.dailyPlan.tasks.size), "مهام اليومي", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(app.nightSessions.size), "العبادات الليلية", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(state.privateStats.days), "أيام السجل السري", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.formatDurationMinutes(state.privateStats.elapsedSeconds), "وقت العبادة", Modifier.weight(1f))
                }
            }
        }

        // Expandable Metadata Accordions
        item {
            ProfileFieldGroup(
                title = "الهوية والمكان",
                fields = listOf(
                    "الاسم" to profile.name,
                    "الوصف" to profile.title,
                    "المدينة" to profile.city,
                    "البلد" to profile.country,
                    "المنطقة الزمنية" to profile.zone,
                    "التركيز الحالي" to profile.focus
                )
            )
        }
        item {
            ProfileFieldGroup(
                title = "الأوراد والقرآن",
                fields = listOf(
                    "خطة القرآن" to profile.quranPlan,
                    "السورة المفضلة" to profile.favoriteSurah,
                    "الذكر الأقرب" to profile.preferredDhikr,
                    "القسم المفضل" to profile.favoriteSection,
                    "هدفي في وِرد" to profile.appGoal
                )
            )
        }
        item {
            ProfileFieldGroup(
                title = "الحياة والعمل والقيم",
                fields = listOf(
                    "العمل / المهنة" to profile.occupation,
                    "التعليم" to profile.education,
                    "الدور الأسري" to profile.familyRole,
                    "الصحة" to profile.healthFocus,
                    "التعلم" to profile.learningFocus,
                    "هدف الحياة" to profile.lifeGoal,
                    "نقاط القوة" to profile.strengths,
                    "القيم" to profile.values,
                    "المشروع الشخصي" to profile.personalProject,
                    "الروتين اليومي" to profile.dailyRoutine
                )
            )
        }
        item {
            ProfileFieldGroup(
                title = "الالتزام والهدوء والامتنان",
                fields = listOf(
                    "عهد والتزام" to profile.commitment,
                    "مساحة الصمت" to profile.silence,
                    "المراجعة والمحاسبة" to profile.review,
                    "السكينة" to profile.calm,
                    "النية" to profile.intention,
                    "الامتنان" to profile.gratitude
                )
            )
        }
    }

    if (showEditDialog) {
        ProfileEditDialog(
            initial = profile,
            onSave = {
                viewModel.saveProfile(it)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }
}

@Composable
private fun ProfileFieldGroup(
    title: String,
    fields: List<Pair<String, String>>
) {
    val colors = LocalWirdColors.current
    var expanded by remember { mutableStateOf(false) }
    val filledCount = fields.count { it.second.isNotBlank() }

    WirdGlassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    "${ArabicFormatting.number(filledCount)} / ${ArabicFormatting.number(fields.size)} مكتملة",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = title,
                tint = colors.muted
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surfaceStrong,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.gold)
                            Text(value.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEditDialog(
    initial: UserProfile,
    onSave: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    var draft by remember(initial) { mutableStateOf(initial) }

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
                Text("تعديل بطاقة المسلم", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(draft.name, { draft = draft.copy(name = it) }, "الاسم")
                WirdTextField(draft.title, { draft = draft.copy(title = it) }, "الوصف")
                WirdTextField(draft.motto, { draft = draft.copy(motto = it) }, "الشعار الشخصي")
                WirdTextField(draft.about, { draft = draft.copy(about = it) }, "نبذة شخصية", singleLine = false, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdTextField(draft.city, { draft = draft.copy(city = it) }, "المدينة", modifier = Modifier.weight(1f))
                    WirdTextField(draft.country, { draft = draft.copy(country = it) }, "البلد", modifier = Modifier.weight(1f))
                }
                WirdTextField(draft.focus, { draft = draft.copy(focus = it) }, "التركيز الحالي")
                WirdTextField(draft.quranPlan, { draft = draft.copy(quranPlan = it) }, "خطة القرآن")
                WirdTextField(draft.favoriteSurah, { draft = draft.copy(favoriteSurah = it) }, "السورة المفضلة")
                WirdTextField(draft.preferredDhikr, { draft = draft.copy(preferredDhikr = it) }, "الذكر المفضل")
                WirdTextField(draft.appGoal, { draft = draft.copy(appGoal = it) }, "هدفي في وِرد")
                WirdTextField(draft.occupation, { draft = draft.copy(occupation = it) }, "العمل / المهنة")
                WirdTextField(draft.education, { draft = draft.copy(education = it) }, "التعليم")
                WirdTextField(draft.familyRole, { draft = draft.copy(familyRole = it) }, "الدور الأسري")
                WirdTextField(draft.healthFocus, { draft = draft.copy(healthFocus = it) }, "التركيز الصحي")
                WirdTextField(draft.learningFocus, { draft = draft.copy(learningFocus = it) }, "التركيز العلمي")
                WirdTextField(draft.lifeGoal, { draft = draft.copy(lifeGoal = it) }, "هدف الحياة")
                WirdTextField(draft.strengths, { draft = draft.copy(strengths = it) }, "نقاط القوة")
                WirdTextField(draft.values, { draft = draft.copy(values = it) }, "القيم")
                WirdTextField(draft.personalProject, { draft = draft.copy(personalProject = it) }, "المشروع الشخصي")
                WirdTextField(draft.dailyRoutine, { draft = draft.copy(dailyRoutine = it) }, "الروتين اليومي")
                WirdTextField(draft.commitment, { draft = draft.copy(commitment = it) }, "الالتزام")
                WirdTextField(draft.silence, { draft = draft.copy(silence = it) }, "مساحة الصمت")
                WirdTextField(draft.review, { draft = draft.copy(review = it) }, "المراجعة")
                WirdTextField(draft.calm, { draft = draft.copy(calm = it) }, "السكينة")
                WirdTextField(draft.intention, { draft = draft.copy(intention = it) }, "النية")
                WirdTextField(draft.gratitude, { draft = draft.copy(gratitude = it) }, "الامتنان")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = "حفظ البطاقة",
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1f).testTag("profile_save_button")
                    )
                    WirdSoftButton(text = "إلغاء", onClick = onDismiss)
                }
            }
        }
    }
}
