package com.zhenxiang.superimage.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhenxiang.superimage.R

@Composable
internal fun CerolynnHubTopBar(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_cerolynn_logo),
                contentDescription = "Logo Cerolynn AI",
                tint = Color.Unspecified,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Creative & Offline AI Studio",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                painter = painterResource(id = R.drawable.ic_gear_24),
                contentDescription = stringResource(id = R.string.settings),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
internal fun CategoryBubbleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
    val textColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = textColor
        )
    }
}

@Composable
internal fun GlowingBookFeatureCard(
    feature: FeatureCardItem,
    assignedCategories: Set<String>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEditCategoriesClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "card_press_sink"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.45f else 0.24f,
        label = "card_glow_alpha"
    )
    val cardShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .shadow(
                elevation = if (isPressed) 2.dp else 10.dp,
                shape = cardShape,
                ambientColor = feature.accentColor.copy(alpha = 0.45f),
                spotColor = feature.accentColor.copy(alpha = 0.55f)
            )
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(feature.accentColor.copy(alpha = 0.65f), MaterialTheme.colorScheme.outline, feature.secondaryGlow.copy(alpha = 0.45f))
                ),
                shape = cardShape
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(feature.accentColor.copy(alpha = glowAlpha), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.2f), size.width * 0.65f),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.2f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(feature.secondaryGlow.copy(alpha = glowAlpha * 0.75f), Color.Transparent), Offset(size.width * 0.15f, size.height * 0.85f), size.width * 0.55f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.15f, size.height * 0.85f)
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0C1018))
            ) {
                BeforeAfterIllustrationCanvas(feature.previewStyle, feature.accentColor, feature.secondaryGlow, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Sebelum", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                }
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(feature.accentColor.copy(alpha = 0.28f)).border(0.8.dp, feature.accentColor.copy(alpha = 0.7f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("✦ Sesudah", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f)).border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape).clickable(onClick = onEditCategoriesClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(id = R.drawable.ic_tag_24), contentDescription = "Atur Kategori", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(feature.badge, style = MaterialTheme.typography.labelSmall, color = feature.accentColor, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp)) {
                Text(feature.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(4.dp))
                Text(feature.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (assignedCategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Kategori: ${assignedCategories.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = feature.accentColor.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BeforeAfterIllustrationCanvas(style: PreviewStyle, accent: Color, secondary: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val midX = size.width * 0.5f
        drawRect(Brush.linearGradient(listOf(Color(0xFF141822), accent.copy(alpha = 0.14f)), Offset.Zero, Offset(midX, size.height)), size = Size(midX, size.height))
        drawRect(Brush.linearGradient(listOf(accent.copy(alpha = 0.34f), secondary.copy(alpha = 0.28f), Color(0xFF131B2E)), Offset(midX, 0f), Offset(size.width, size.height)), topLeft = Offset(midX, 0f), size = Size(size.width - midX, size.height))
        val center = Offset(midX, size.height * 0.54f)
        drawCircle(accent.copy(alpha = 0.22f), size.minDimension * 0.36f, center)
        drawCircle(secondary.copy(alpha = 0.35f), size.minDimension * 0.20f, center)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(midX, 0f), Offset(midX, size.height), 2.dp.toPx())
    }
}
