package com.example.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.InstalledAppInfo
import com.example.ui.LauncherUiState
import com.example.ui.glass.LiquidGlassDivider
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IosSystemBlue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheet(
    visible: Boolean,
    uiState: LauncherUiState,
    processor: GlassifyProcessor,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenContextMenu: (InstalledAppInfo) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it / 5 },
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 350f)
        ) + fadeIn(spring(dampingRatio = 0.9f, stiffness = 350f)),
        exit = slideOutVertically(
            targetOffsetY = { -it / 6 },
            animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f)
        ) + fadeOut(spring(stiffness = 380f))
    ) {
        BackHandler { onDismiss() }

        val prefs = uiState.prefs
        var query by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(visible) {
            if (visible) {
                runCatching { focusRequester.requestFocus() }
            } else {
                query = ""
            }
        }

        val suggestions = remember(uiState.installedApps) {
            uiState.installedApps.take(4)
        }

        val filteredApps = remember(uiState.installedApps, query) {
            if (query.isBlank()) uiState.installedApps
            else {
                val q = query.trim().lowercase()
                uiState.installedApps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("app_drawer_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // Authentic iOS Spotlight Search Bar + Cancel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassSurface(
                        config = prefs.glassConfig,
                        shape = CircleShape,
                        elevated = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            placeholder = {
                                Text("Search", color = FrostWhite.copy(alpha = 0.65f))
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = FrostWhite.copy(alpha = 0.8f)
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear",
                                            tint = FrostWhite.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    filteredApps.firstOrNull()?.let {
                                        onDismiss()
                                        onLaunchApp(it)
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = FrostWhite,
                                unfocusedTextColor = FrostWhite,
                                cursorColor = IosSystemBlue,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("drawer_search_input")
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("drawer_close_button")
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Suggestions 4-icon Frosted Glass Card when query is empty
                if (query.isBlank() && suggestions.isNotEmpty()) {
                    LiquidGlassSurface(
                        config = prefs.glassConfig,
                        shape = RoundedCornerShape(24.dp),
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Suggestions",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = FrostWhite.copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                suggestions.forEach { app ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onDismiss()
                                                onLaunchApp(app)
                                            }
                                            .padding(4.dp)
                                    ) {
                                        GlassAppIcon(
                                            app = app,
                                            processor = processor,
                                            selectedPackPackage = prefs.selectedIconPackPackage,
                                            perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                                            glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                                            tintColorArgb = prefs.glassConfig.tintColorArgb,
                                            modifier = Modifier.size(54.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                            color = FrostWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Alphabetical Glass Results List (exact iOS Spotlight / A-Z list style)
                LiquidGlassSurface(
                    config = prefs.glassConfig,
                    shape = RoundedCornerShape(26.dp),
                    elevated = true,
                    blurMultiplier = 1.2f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (filteredApps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No Results",
                                style = MaterialTheme.typography.titleMedium,
                                color = FrostWhite.copy(alpha = 0.7f)
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredApps, key = { it.componentName }) { app ->
                                val haptic = LocalHapticFeedback.current
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                onDismiss()
                                                onLaunchApp(app)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onOpenContextMenu(app)
                                            }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassAppIcon(
                                        app = app,
                                        processor = processor,
                                        selectedPackPackage = prefs.selectedIconPackPackage,
                                        perAppIconOverride = prefs.perAppIconOverrides[app.componentName],
                                        glassifyEnabled = prefs.perAppGlassifyOverrides[app.componentName] ?: prefs.globalGlassifyEnabled,
                                        tintColorArgb = prefs.glassConfig.tintColorArgb,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = FrostWhite
                                        )
                                        Text(
                                            text = app.category.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FrostWhite.copy(alpha = 0.62f)
                                        )
                                    }
                                }
                                LiquidGlassDivider(
                                    alpha = 0.10f,
                                    modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
