package com.listascan.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.listascan.app.ui.theme.LocalLiquidGlassColors

/**
 * Ambient luminous fluid mesh background behind Apple Liquid Glass surfaces.
 */
@Composable
fun LiquidGlassBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalLiquidGlassColors.current
  Box(modifier = modifier.fillMaxSize()) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(glass.backdropBaseTop, glass.backdropBaseBottom),
        )
      )

      val alphaBoost = if (glass.isDark) 0.34f else 0.24f

      // Top-left luminous blue ambient orb
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glass.orbPrimary.copy(alpha = alphaBoost),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.14f, size.height * 0.10f),
          radius = size.width * 0.85f,
        ),
        center = Offset(size.width * 0.14f, size.height * 0.10f),
        radius = size.width * 0.85f,
      )

      // Center-right emerald-aqua refraction orb
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glass.orbSecondary.copy(alpha = alphaBoost * 0.9f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.92f, size.height * 0.34f),
          radius = size.width * 0.78f,
        ),
        center = Offset(size.width * 0.92f, size.height * 0.34f),
        radius = size.width * 0.78f,
      )

      // Lower-left soft iridescent violet orb
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glass.orbTertiary.copy(alpha = alphaBoost * 0.82f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.22f, size.height * 0.84f),
          radius = size.width * 0.82f,
        ),
        center = Offset(size.width * 0.22f, size.height * 0.84f),
        radius = size.width * 0.82f,
      )
    }

    content()
  }
}

/**
 * Core Apple Liquid Glass surface with optical gradient refraction, specular rim border,
 * and subtle upper specular lens highlight.
 */
@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  elevated: Boolean = false,
  cameraOverlay: Boolean = false,
  tintColor: Color? = null,
  shadowElevation: Dp = if (elevated) 10.dp else 4.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalLiquidGlassColors.current

  val topFill = when {
    tintColor != null -> tintColor.copy(alpha = if (glass.isDark) 0.36f else 0.22f)
    cameraOverlay -> glass.cameraGlassFillTop
    elevated -> glass.glassElevatedTop
    else -> glass.glassFillTop
  }
  val bottomFill = when {
    tintColor != null -> tintColor.copy(alpha = if (glass.isDark) 0.20f else 0.12f)
    cameraOverlay -> glass.cameraGlassFillBottom
    elevated -> glass.glassElevatedBottom
    else -> glass.glassFillBottom
  }

  val borderBrush = Brush.linearGradient(
    colors = if (cameraOverlay) {
      listOf(glass.cameraGlassBorderTop, glass.cameraGlassBorderBottom, glass.cameraGlassBorderTop.copy(alpha = 0.4f))
    } else {
      listOf(glass.glassBorderTop, glass.glassBorderBottom, glass.glassBorderTop.copy(alpha = 0.55f))
    },
  )

  val interactionSource = remember { MutableInteractionSource() }
  val shadowColor = if (glass.isDark) Color.Black.copy(alpha = 0.5f) else Color(0xFF0F172A).copy(alpha = 0.14f)

  val baseModifier = modifier
    .shadow(
      elevation = shadowElevation,
      shape = shape,
      ambientColor = shadowColor,
      spotColor = shadowColor,
    )
    .clip(shape)
    .background(
      brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill)),
      shape = shape,
    )
    .drawBehind {
      // Subtle top optical glass sheen
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            if (cameraOverlay) Color.White.copy(alpha = 0.16f) else glass.glassInnerHighlight,
            Color.Transparent,
          ),
          startY = 0f,
          endY = size.height * 0.42f,
        )
      )
    }
    .border(width = 1.dp, brush = borderBrush, shape = shape)
    .then(
      if (onClick != null) {
        Modifier.clickable(
          interactionSource = interactionSource,
          indication = ripple(color = MaterialTheme.colorScheme.primary),
          onClick = onClick,
        )
      } else {
        Modifier
      }
    )

  Box(modifier = baseModifier, content = content)
}

/**
 * Circular Liquid Glass icon button (iOS 26 floating glass control style).
 */
@Composable
fun LiquidGlassIconButton(
  onClick: () -> Unit,
  icon: ImageVector,
  contentDescription: String,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
  iconSize: Dp = 20.dp,
  cameraOverlay: Boolean = false,
  active: Boolean = false,
  enabled: Boolean = true,
  tint: Color = if (cameraOverlay) Color.White else MaterialTheme.colorScheme.onSurface,
  activeTint: Color = if (cameraOverlay) Color(0xFF7DD3FC) else MaterialTheme.colorScheme.primary,
) {
  val effectiveTint by animateColorAsState(
    targetValue = when {
      !enabled -> tint.copy(alpha = 0.35f)
      active -> activeTint
      else -> tint
    },
    label = "glass_icon_tint",
  )

  LiquidGlassSurface(
    modifier = modifier.size(size),
    shape = CircleShape,
    elevated = !cameraOverlay,
    cameraOverlay = cameraOverlay,
    tintColor = if (active && !cameraOverlay) MaterialTheme.colorScheme.primary else null,
    shadowElevation = if (cameraOverlay) 2.dp else 4.dp,
    onClick = if (enabled) onClick else null,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = effectiveTint,
      modifier = Modifier
        .size(iconSize)
        .align(Alignment.Center),
    )
  }
}

/**
 * Capsule Liquid Glass filter / category pill (iOS 26 style).
 */
@Composable
fun LiquidGlassPill(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  cameraOverlay: Boolean = false,
) {
  val glass = LocalLiquidGlassColors.current

  val selectedFill = Brush.horizontalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.primary.copy(alpha = 0.84f),
    )
  )

  val interactionSource = remember { MutableInteractionSource() }

  if (selected) {
    Box(
      modifier = modifier
        .shadow(
          elevation = 6.dp,
          shape = CircleShape,
          ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
          spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        )
        .clip(CircleShape)
        .background(selectedFill, CircleShape)
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.15f))
          ),
          shape = CircleShape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = Color.White),
          onClick = onClick,
        )
        .padding(horizontal = 14.dp, vertical = 9.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
        }
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  } else {
    LiquidGlassSurface(
      modifier = modifier,
      shape = CircleShape,
      elevated = false,
      cameraOverlay = cameraOverlay,
      shadowElevation = if (glass.isDark) 2.dp else 3.dp,
      onClick = onClick,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (cameraOverlay) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
        }
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Medium,
          color = if (cameraOverlay) Color.White else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/**
 * Primary luminous Apple Liquid Glass capsule CTA button.
 */
@Composable
fun LiquidGlassPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .shadow(
        elevation = 10.dp,
        shape = CircleShape,
        ambientColor = accentColor.copy(alpha = 0.45f),
        spotColor = accentColor.copy(alpha = 0.45f),
      )
      .clip(CircleShape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            accentColor.copy(alpha = 0.95f),
            accentColor,
          )
        ),
        shape = CircleShape,
      )
      .drawBehind {
        // Curved glass top specular highlight
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.52f,
          )
        )
      }
      .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
          colors = listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.18f))
        ),
        shape = CircleShape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = Color.White),
        onClick = onClick,
      )
      .padding(horizontal = 22.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Compact translucent glass metadata badge (category, weight/kg, price/kg, offer).
 */
@Composable
fun LiquidGlassBadge(
  text: String,
  icon: ImageVector? = null,
  tintColor: Color,
  contentColor: Color,
  cameraOverlay: Boolean = false,
) {
  val bgAlpha = if (cameraOverlay) 0.28f else 0.16f
  val borderAlpha = if (cameraOverlay) 0.38f else 0.26f
  Row(
    modifier = Modifier
      .clip(CircleShape)
      .background(tintColor.copy(alpha = bgAlpha), CircleShape)
      .border(0.8.dp, tintColor.copy(alpha = borderAlpha), CircleShape)
      .padding(horizontal = 9.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(12.dp),
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      softWrap = true,
    )
  }
}
