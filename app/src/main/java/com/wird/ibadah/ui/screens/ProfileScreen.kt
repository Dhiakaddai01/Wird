package com.wird.ibadah.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DhikrStats
import com.wird.ibadah.model.UserProfile
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.tr

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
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

    val totalDhikr = DhikrStats.totalSaved(app)
    val activeChallengesCount = app.challenges.count { !it.paused }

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
                eyebrow = tr("الهوية والمسيرة", "Identity & Journey"),
                title = tr("بطاقة المسلم", "Muslim Card"),
                subtitle = tr("بطاقتك الشخصية وأورادك اليومية في مكان واحد.", "Your personal card and daily worship summary in one place."),
                creditLabel = "Wikimedia Commons — Courtyard",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Islamic_courtyards",
                trailingAction = {
                    WirdSoftButton(
                        text = tr("الإعدادات", "Settings"),
                        icon = IslamicIcons.RosetteGear,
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
                                contentDescription = tr("الصورة الشخصية", "Profile photo"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val letter = profile.name.trim().firstOrNull()?.toString() ?: tr("م", "M")
                            Text(
                                text = letter,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.displayLarge,
                                color = Color(0xFFF6FBFA)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = profile.name.ifBlank { tr("مسلم يطلب السكينة", "Seeking serenity") },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        if (profile.motto.isNotBlank()) {
                            Text(
                                text = "«${profile.motto}»",
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accent
                            )
                        }
                    }
                }

                if (profile.about.isNotBlank()) {
                    Text(profile.about, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = tr("تعديل البطاقة", "Edit card"),
                        icon = IslamicIcons.QalamScroll,
                        onClick = { showEditDialog = true },
                        modifier = Modifier.weight(1f).testTag("profile_edit_button")
                    )
                    WirdSoftButton(
                        text = tr("الصورة", "Photo"),
                        icon = IslamicIcons.Camera,
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    if (profile.photo.isNotBlank()) {
                        WirdSoftButton(text = tr("حذف", "Remove"), danger = true, onClick = { viewModel.removeProfilePhoto() })
                    }
                }
            }
        }

        // Spiritual Worship Summary Tiles (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(totalDhikr, lang), tr("التسبيحات", "Tasbih"), Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(app.duaReadings.size, lang), tr("قراءات الأدعية", "Dua reads"), Modifier.weight(1f), highlightGold = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(app.quranFavorites.size, lang), tr("الآيات المفضلة", "Saved verses"), Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(activeChallengesCount, lang), tr("التحديات النشطة", "Active challenges"), Modifier.weight(1f))
                }
            }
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
private fun ProfileEditDialog(
    initial: UserProfile,
    onSave: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    var name by remember(initial) { mutableStateOf(initial.name) }
    var about by remember(initial) { mutableStateOf(initial.about) }
    var motto by remember(initial) { mutableStateOf(initial.motto) }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(tr("تعديل بطاقة المسلم", "Edit Muslim Card"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = tr("الاسم", "Name"),
                    testTag = "profile_name_input"
                )
                WirdTextField(
                    value = about,
                    onValueChange = { about = it },
                    label = tr("الوصف", "About"),
                    singleLine = false,
                    minLines = 3,
                    testTag = "profile_about_input"
                )
                WirdTextField(
                    value = motto,
                    onValueChange = { motto = it },
                    label = tr("شعار شخصي", "Personal motto"),
                    testTag = "profile_motto_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = tr("حفظ البطاقة", "Save card"),
                        onClick = {
                            onSave(
                                initial.copy(
                                    name = name.trim(),
                                    about = about.trim(),
                                    motto = motto.trim()
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("profile_save_button")
                    )
                    WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = onDismiss)
                }
            }
        }
    }
}
