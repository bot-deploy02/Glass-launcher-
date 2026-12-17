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
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Public
import androidx.compose.ui.platform.LocalContext
import com.example.icons.GlassAppIcon
import com.example.icons.GlassifyProcessor
import com.example.icons.InstalledAppInfo
import com.example.safety.CrashGuard
import com.example.ui.LauncherUiState
import com.example.ui.glass.LiquidGlassDivider
import com.example.ui.glass.LiquidGlassSurface
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.IceCyan
import com.example.ui.theme.IosSystemBlue
import kotlinx.coroutines.delay
import java.text.DecimalFormat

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
        enter = fadeIn(spring(stiffness = 420f)),
        exit = fadeOut(spring(stiffness = 460f))
    ) {
        BackHandler { onDismiss() }

        val context = LocalContext.current
        val prefs = uiState.prefs
        var query by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(visible) {
            if (visible) {
                delay(75L)
                runCatching { focusRequester.requestFocus() }
            } else {
                query = ""
            }
        }

        val suggestions = remember(uiState.installedApps) {
            uiState.installedApps.take(4)
        }

        val mathResult = remember(query) {
            evaluateSpotlightMath(query)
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
                    .animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { -it / 6 },
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { -it / 6 },
                            animationSpec = spring(stiffness = 460f)
                        )
                    )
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

                // Instant Math Result Card in Spotlight
                if (mathResult != null) {
                    LiquidGlassSurface(
                        config = prefs.glassConfig,
                        shape = RoundedCornerShape(22.dp),
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { query = mathResult }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = "Calculator Result",
                                    tint = IceCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "= $mathResult",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = FrostWhite
                                )
                            }
                            Text(
                                text = "Tap to use",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostWhite.copy(alpha = 0.65f)
                            )
                        }
                    }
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
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (mathResult != null) "Calculated above" else "No matching apps",
                                style = MaterialTheme.typography.titleMedium,
                                color = FrostWhite.copy(alpha = 0.78f)
                            )
                            if (query.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                LiquidGlassSurface(
                                    config = prefs.glassConfig,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            CrashGuard.safeCall("spotlight_web", Unit) {
                                                val url = "https://www.google.com/search?q=" + Uri.encode(query.trim())
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = IosSystemBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Search Web for \"${query.trim()}\"",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FrostWhite
                                        )
                                    }
                                }
                            }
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

private fun evaluateSpotlightMath(raw: String): String? {
    val clean = raw.replace(" ", "").trim()
    if (clean.length < 3 || clean.none { it in charArrayOf('+', '-', '*', '/', 'x', 'X') }) {
        return null
    }
    val expr = clean.replace('x', '*').replace('X', '*')
    return try {
        var pos = 0
        fun peek(): Char? = if (pos < expr.length) expr[pos] else null

        lateinit var parseExpr: () -> Double
        fun parseFactor(): Double {
            if (peek() == '-') {
                pos++
                return -parseFactor()
            }
            if (peek() == '+') {
                pos++
                return parseFactor()
            }
            if (peek() == '(') {
                pos++
                val v = parseExpr()
                if (peek() != ')') throw IllegalArgumentException("Missing ')'")
                pos++
                return v
            }
            val start = pos
            while (peek()?.let { it.isDigit() || it == '.' } == true) {
                pos++
            }
            if (pos == start) throw IllegalArgumentException("Expected number")
            return expr.substring(start, pos).toDouble()
        }

        fun parseTerm(): Double {
            var v = parseFactor()
            while (peek() == '*' || peek() == '/') {
                val op = expr[pos++]
                val rhs = parseFactor()
                v = if (op == '*') v * rhs else {
                    if (rhs == 0.0) throw IllegalArgumentException("Div by zero")
                    v / rhs
                }
            }
            return v
        }

        parseExpr = {
            var v = parseTerm()
            while (peek() == '+' || peek() == '-') {
                val op = expr[pos++]
                val rhs = parseTerm()
                v = if (op == '+') v + rhs else v - rhs
            }
            v
        }

        val value = parseExpr()
        if (pos != expr.length || value.isNaN() || value.isInfinite()) return null
        val fmt = DecimalFormat("#.######")
        fmt.format(value)
    } catch (_: Throwable) {
        null
    }
}
