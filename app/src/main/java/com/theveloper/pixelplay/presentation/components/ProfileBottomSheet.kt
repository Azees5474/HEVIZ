package com.theveloper.pixelplay.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.components.glass.NeonPurpleBright
import com.theveloper.pixelplay.presentation.model.SettingsCategory
import com.theveloper.pixelplay.presentation.navigation.Screen
import com.theveloper.pixelplay.presentation.navigation.navigateSafely
import com.theveloper.pixelplay.presentation.viewmodel.StatsViewModel
import com.theveloper.pixelplay.presentation.viewmodel.AccountsViewModel
import com.theveloper.pixelplay.utils.formatListeningDurationCompact
import coil.compose.AsyncImage

private val SheetBackground = Color(0xFF120B1F) // 100% solid, fully opaque dark obsidian violet
private val CardBackground = Color(0xFF1A112B) // High contrast solid card background
private val CardBorderColor = Color(0xFF352254) // Crisp border
private val ChipUnselectedBg = Color(0xFF24173B)
private val ChipUnselectedBorder = Color(0xFF3B265E)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileBottomSheet(
    navController: NavController,
    onDismiss: () -> Unit,
    statsViewModel: StatsViewModel = hiltViewModel(),
    accountsViewModel: AccountsViewModel = hiltViewModel(),
) {
    val statsOverview by statsViewModel.homeOverview.collectAsStateWithLifecycle()
    val isYouTubeConnected by accountsViewModel.isYouTubeLoggedIn.collectAsStateWithLifecycle()
    val accountName by accountsViewModel.youTubeAccountName.collectAsStateWithLifecycle()
    val accountAvatarUrl by accountsViewModel.youTubeAccountAvatarUrl.collectAsStateWithLifecycle()
    val userName by accountsViewModel.userName.collectAsStateWithLifecycle()
    val preferredLanguages by accountsViewModel.preferredLanguages.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showEditNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var showAiGuideDialog by remember { mutableStateOf(false) }

    val availableLanguages = remember {
        listOf(
            "English", "Hindi", "Tamil", "Telugu", "Punjabi",
            "Malayalam", "Kannada", "Spanish", "Korean", "Japanese",
            "French", "German", "Arabic"
        )
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = Color(0xFF170E28),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD8D2E6),
            title = {
                Text(
                    text = "Edit Your Name",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Customize the greeting name displayed on your home screen and in personalized mixes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB5ADC8)
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 30) nameInput = it },
                        label = { Text("Your Name", color = Color(0xFFC4BCDA)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonPurpleBright,
                            unfocusedBorderColor = CardBorderColor,
                            focusedContainerColor = CardBackground,
                            unfocusedContainerColor = CardBackground
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.isNotBlank()) {
                            accountsViewModel.setUserName(nameInput.trim())
                        }
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonPurpleBright
                    )
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel", color = Color(0xFFB5ADC8))
                }
            }
        )
    }

    if (showAiGuideDialog) {
        AlertDialog(
            onDismissRequest = { showAiGuideDialog = false },
            containerColor = Color(0xFF170E28),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD8D2E6),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = NeonPurpleBright
                    )
                    Text(
                        text = "How to Use AI in VYBE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "VYBE includes built-in AI intelligence powered by Google Gemini, OpenAI, DeepSeek, and more. Here is the fast setup guide:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB5ADC8)
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "1. Get a Free Google Gemini API Key",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurpleBright
                            )
                            Text(
                                text = "Open Google AI Studio (aistudio.google.com) on your phone or PC browser. Sign in with your Google account, click 'Get API key', and copy your key. It is 100% free with no credit card required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDD7EA)
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "2. Enter Key in VYBE Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurpleBright
                            )
                            Text(
                                text = "Tap 'Open AI Settings' below. Keep 'Google Gemini' selected as your provider, paste your API key, and hit Save. The key is securely saved on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDD7EA)
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "3. Enjoy AI Superpowers",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurpleBright
                            )
                            Text(
                                text = "• AI Playlist Generator: Prompt anything like 'Midnight Tokyo Synthwave' to get a bespoke playlist.\n• Daily Smart Mix: AI curates your mix using your listening history.\n• Lyric Translation & Romanization: Live translation and Romaji/Pinyin for foreign songs.\n• Smart Mood Analysis: Automatically detects the mood and acoustic energy of your tracks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDDD7EA)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAiGuideDialog = false
                        onDismiss()
                        navController.navigateSafely(Screen.SettingsCategory.createRoute(SettingsCategory.AI_INTEGRATION.id))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurpleBright)
                ) {
                    Text("Open AI Settings", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiGuideDialog = false }) {
                    Text("Got it", color = Color(0xFFB5ADC8))
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = Color.White.copy(alpha = 0.45f)
            )
        },
        containerColor = SheetBackground,
        scrimColor = Color(0xF2000000), // 95% opaque black scrim - stops all background text bleed-through!
        contentColor = Color(0xFFF1EEF7),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Profile & Preferences",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C1948)),
                contentAlignment = Alignment.Center
            ) {
                if (isYouTubeConnected && !accountAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = accountAvatarUrl,
                        contentDescription = "YouTube Music profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = NeonPurpleBright,
                        modifier = Modifier.size(52.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // User Name with quick edit pen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                IconButton(
                    onClick = {
                        nameInput = userName
                        showEditNameDialog = true
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Name",
                        tint = NeonPurpleBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = if (isYouTubeConnected) "YouTube Music: $accountName" else "Tap the pencil to change your name",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB5ADC8),
            )

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    onDismiss()
                    navController.navigateSafely(Screen.Accounts.route)
                },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CardBackground,
                    contentColor = Color.White
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor)
            ) {
                Text(if (isYouTubeConnected) "Manage YouTube Music" else "Connect YouTube Music")
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = CardBorderColor)
            Spacer(modifier = Modifier.height(16.dp))

            // ── Preferred Languages Section (Up to 3) ───────────────────
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardBackground
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = NeonPurpleBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Preferred Languages",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (preferredLanguages.size == 3) NeonPurpleBright.copy(alpha = 0.25f) else ChipUnselectedBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (preferredLanguages.size == 3) NeonPurpleBright else ChipUnselectedBorder
                            )
                        ) {
                            Text(
                                text = "${preferredLanguages.size}/3 selected",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (preferredLanguages.size == 3) NeonPurpleBright else Color(0xFFC4BCDA),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Choose up to 3 languages to tailor your discovery, trending songs, and AI mixes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB5ADC8)
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableLanguages.forEach { lang ->
                            val isSelected = preferredLanguages.contains(lang)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) {
                                    NeonPurpleBright.copy(alpha = 0.28f)
                                } else {
                                    ChipUnselectedBg
                                },
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) NeonPurpleBright else ChipUnselectedBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        accountsViewModel.togglePreferredLanguage(lang)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = NeonPurpleBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = lang,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFFD4CCE6)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── AI Music Intelligence Section ───────────────────────────
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardBackground
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonPurpleBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AI Music Intelligence",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonPurpleBright.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "GEMINI / OPENAI",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurpleBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = "Generate custom playlists from prompts, smart Daily Mixes, live lyrics translations, and mood curation with Google Gemini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFB5ADC8)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAiGuideDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = NeonPurpleBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("How to Use", color = Color.White)
                        }

                        Button(
                            onClick = {
                                onDismiss()
                                navController.navigateSafely(Screen.SettingsCategory.createRoute(SettingsCategory.AI_INTEGRATION.id))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonPurpleBright
                            )
                        ) {
                            Text("Configure AI", color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Listening Statistics & Habits Section ───────────────────
            Text(
                text = "Listening Stats & Habits",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = NeonPurpleBright,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CardBackground
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, CardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val summary = statsOverview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${summary?.totalPlayCount ?: 0}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonPurpleBright
                            )
                            Text(
                                text = "Songs Played",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5ADC8)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val timeStr = summary?.let { formatListeningDurationCompact(it.totalDurationMs) } ?: "0m"
                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDF99F0)
                            )
                            Text(
                                text = "Listening Time",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB5ADC8)
                            )
                        }
                    }

                    HorizontalDivider(color = CardBorderColor)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                navController.navigateSafely(Screen.Stats.route)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.rounded_library_music_24),
                                contentDescription = null,
                                tint = NeonPurpleBright
                            )
                            Column {
                                Text(
                                    text = "View Full Listening Analytics",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Top artists, habits, daily streaks & history",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB5ADC8)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFB5ADC8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
