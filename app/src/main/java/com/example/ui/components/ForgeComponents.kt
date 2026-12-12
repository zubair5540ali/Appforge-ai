package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ElectricVioletBright
import com.example.ui.theme.LocalAppForgeExtras
import com.example.ui.theme.RoyalPurpleDeep

@Composable
fun ForgeBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = LocalAppForgeExtras.current.isDark
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                if (isDark) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ElectricViolet.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.08f),
                            radius = size.maxDimension * 0.55f,
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                RoyalPurpleDeep.copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.1f, size.height * 0.72f),
                            radius = size.maxDimension * 0.5f,
                        )
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ElectricVioletBright.copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.1f),
                            radius = size.maxDimension * 0.5f,
                        )
                    )
                }
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = LocalAppForgeExtras.current.glassBorder,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val extras = LocalAppForgeExtras.current
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = extras.glassSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (extras.isDark) 2.dp else 4.dp,
        shadowElevation = if (extras.isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun ForgeGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val extras = LocalAppForgeExtras.current
    val shape = RoundedCornerShape(14.dp)
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .heightIn(min = 50.dp)
            .minimumInteractiveComponentSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(
                    brush = if (enabled) extras.primaryGradient else Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant,
                        )
                    ),
                    shape = shape,
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun GoldBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Default.AutoAwesome,
) {
    val extras = LocalAppForgeExtras.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(extras.goldSubtle)
            .border(1.dp, extras.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extras.goldAccent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = extras.goldAccent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun AiNoticeBanner(
    modifier: Modifier = Modifier,
    customText: String? = null,
) {
    val strings = LocalAppStrings.current
    val extras = LocalAppForgeExtras.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(extras.goldSubtle)
            .border(1.dp, extras.goldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "AI mode notice",
            tint = extras.goldAccent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = customText ?: strings.sampleAiNotice,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalAppForgeExtras.current
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else extras.glassSurface,
        label = "pillBg",
    )
    val fg by animateColorAsState(
        if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "pillFg",
    )
    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) Color.Transparent else extras.glassBorder,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

fun highlightSyntax(code: String, language: String): AnnotatedString {
    val keywordColor = Color(0xFFC084FC)
    val stringColor = Color(0xFF34D399)
    val commentColor = Color(0xFF6B7280)
    val annotationColor = ChampagneGold
    val tagColor = Color(0xFF60A5FA)

    val keywords = when (language) {
        "kotlin", "gradle" -> listOf(
            "package", "import", "class", "data", "object", "fun", "val", "var",
            "override", "return", "if", "else", "when", "for", "true", "false",
            "null", "private", "public", "suspend", "remember", "plugins", "android", "dependencies",
        )
        "java" -> listOf(
            "package", "import", "public", "private", "class", "extends", "void",
            "return", "if", "else", "new", "true", "false", "null",
        )
        "js", "jsx" -> listOf(
            "import", "export", "default", "function", "const", "let", "var",
            "return", "if", "else", "true", "false", "null",
        )
        else -> emptyList()
    }

    return buildAnnotatedString {
        append(code)
        if (keywords.isNotEmpty()) {
            val pattern = Regex("\\b(${keywords.joinToString("|")})\\b")
            pattern.findAll(code).forEach { match ->
                addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), match.range.first, match.range.last + 1)
            }
        }
        // Annotations like @Composable
        Regex("@[A-Za-z0-9_]+").findAll(code).forEach { match ->
            addStyle(SpanStyle(color = annotationColor), match.range.first, match.range.last + 1)
        }
        // XML / HTML tags
        if (language == "xml" || language == "html" || language == "jsx") {
            Regex("</?[A-Za-z0-9_:-]+>?").findAll(code).forEach { match ->
                addStyle(SpanStyle(color = tagColor), match.range.first, match.range.last + 1)
            }
        }
        // Strings
        Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(code).forEach { match ->
            addStyle(SpanStyle(color = stringColor), match.range.first, match.range.last + 1)
        }
        // Single line comments
        Regex("//.*").findAll(code).forEach { match ->
            addStyle(SpanStyle(color = commentColor), match.range.first, match.range.last + 1)
        }
    }
}
