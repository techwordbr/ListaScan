package com.listascan.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.listascan.app.data.CartItem
import com.listascan.app.data.ParsedPriceTag
import com.listascan.app.scanner.PriceTagAnalyzer
import com.listascan.app.scanner.ScanStabilityTracker
import com.listascan.app.ui.components.LiquidGlassBackdrop
import com.listascan.app.ui.components.LiquidGlassBadge
import com.listascan.app.ui.components.LiquidGlassIconButton
import com.listascan.app.ui.components.LiquidGlassPill
import com.listascan.app.ui.components.LiquidGlassPrimaryButton
import com.listascan.app.ui.components.LiquidGlassSurface
import com.listascan.app.ui.components.icon
import com.listascan.app.util.PriceFormatter
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private const val REQUIRED_STABLE_FRAMES = 3
private const val SAME_TAG_COOLDOWN_MS = 4500L
private const val CONFIRMATION_BANNER_MS = 2800L

@Composable
fun ScannerScreen(
  uiState: CartUiState,
  onBack: () -> Unit,
  onTagAdded: (ParsedPriceTag) -> CartItem,
  onUndoAdded: (CartItem) -> Unit,
  onEditItem: (CartItem) -> Unit,
  onToggleVoice: () -> Unit,
  onToggleAutoAdd: () -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionRequested by remember { mutableStateOf(false) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
    permissionRequested = true
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  if (!hasCameraPermission) {
    CameraPermissionGlassScreen(
      permissionRequested = permissionRequested,
      onBack = onBack,
      onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
      onOpenSettings = {
        val intent = Intent(
          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
          Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
      },
    )
    return
  }

  var torchEnabled by remember { mutableStateOf(false) }
  var detectedTag by remember { mutableStateOf<ParsedPriceTag?>(null) }
  var stableFrames by remember { mutableIntStateOf(0) }
  var lastAddedItem by remember { mutableStateOf<CartItem?>(null) }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var cameraRetryCount by remember { mutableIntStateOf(0) }
  val stabilityTracker = remember {
    ScanStabilityTracker(
      requiredStableFrames = REQUIRED_STABLE_FRAMES,
      sameTagCooldownMs = SAME_TAG_COOLDOWN_MS,
    )
  }

  fun commitTag(tag: ParsedPriceTag) {
    val added = onTagAdded(tag)
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    lastAddedItem = added
    stabilityTracker.markCommitted(tag, System.currentTimeMillis())
    stableFrames = 0
  }

  LaunchedEffect(lastAddedItem?.id) {
    if (lastAddedItem != null) {
      delay(CONFIRMATION_BANNER_MS)
      lastAddedItem = null
    }
  }

  val onFrameParsed: (ParsedPriceTag?) -> Unit = remember(uiState.autoAddEnabled) {
    { tag ->
      val result = stabilityTracker.onFrame(
        tag = tag,
        autoAddEnabled = uiState.autoAddEnabled,
        inConfirmationWindow = lastAddedItem != null,
        nowMs = System.currentTimeMillis(),
      )
      detectedTag = result.bestTag
      stableFrames = result.stableFrames
      if (result.shouldAutoAdd && result.tagToCommit != null) {
        val added = onTagAdded(result.tagToCommit)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        lastAddedItem = added
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    // 1. Live CameraX preview + ML Kit OCR analyzer
    key(cameraRetryCount) {
      CameraPreviewView(
        torchEnabled = torchEnabled,
        onTagDetected = onFrameParsed,
        onCameraError = { msg -> cameraError = msg },
        modifier = Modifier.fillMaxSize(),
      )
    }

    // 2. Optical Liquid Glass Viewfinder Reticle
    LiquidGlassViewfinderOverlay(
      hasDetection = detectedTag != null,
      isConfirmed = lastAddedItem != null,
      modifier = Modifier.fillMaxSize(),
    )

    // 3. Top Floating Liquid Glass Controls
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LiquidGlassIconButton(
        onClick = onBack,
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Voltar ao carrinho",
        cameraOverlay = true,
      )

      // Live Running Total Liquid Glass Pill
      LiquidGlassSurface(
        shape = CircleShape,
        cameraOverlay = true,
        shadowElevation = 6.dp,
        onClick = onBack,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ShoppingCart,
            contentDescription = null,
            tint = Color(0xFF4ADE80),
            modifier = Modifier.size(17.dp),
          )
          val countText = if (uiState.itemCount == 1) "1 item" else "${uiState.itemCount} itens"
          Text(
            text = "$countText • ${PriceFormatter.formatBrl(uiState.totalPrice)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LiquidGlassIconButton(
          onClick = onToggleVoice,
          icon = if (uiState.voiceEnabled) {
            Icons.AutoMirrored.Rounded.VolumeUp
          } else {
            Icons.AutoMirrored.Rounded.VolumeOff
          },
          contentDescription = if (uiState.voiceEnabled) "Desativar voz" else "Ativar voz",
          cameraOverlay = true,
          active = uiState.voiceEnabled,
        )
        LiquidGlassIconButton(
          onClick = { torchEnabled = !torchEnabled },
          icon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
          contentDescription = if (torchEnabled) "Desligar lanterna" else "Ligar lanterna",
          cameraOverlay = true,
          active = torchEnabled,
          activeTint = Color(0xFFFFD60A),
        )
      }
    }

    // Floating Glass Guidance Pill above reticle
    LiquidGlassSurface(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = 68.dp, start = 16.dp, end = 16.dp),
      shape = CircleShape,
      cameraOverlay = true,
      shadowElevation = 4.dp,
    ) {
      Text(
        text = "Enquadre a etiqueta com nome, peso e preço",
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
      )
    }

    // Optional Camera Error Glass Card
    cameraError?.let { errorMessage ->
      LiquidGlassSurface(
        modifier = Modifier
          .align(Alignment.Center)
          .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(26.dp),
        cameraOverlay = true,
        shadowElevation = 12.dp,
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = Color(0xFFFF6961),
            modifier = Modifier.size(34.dp),
          )
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          LiquidGlassPrimaryButton(
            text = "Tentar novamente",
            onClick = {
              cameraError = null
              cameraRetryCount++
            },
          )
        }
      }
    }

    // 4. Floating Apple Liquid Glass Bottom Detection Dock
    ScannerGlassBottomDock(
      detectedTag = detectedTag,
      lastAddedItem = lastAddedItem,
      autoAddEnabled = uiState.autoAddEnabled,
      stabilityProgress = stableFrames.toFloat() / REQUIRED_STABLE_FRAMES.toFloat(),
      onToggleAutoAdd = onToggleAutoAdd,
      onAddNow = { tag -> commitTag(tag) },
      onUndoAdded = { item ->
        onUndoAdded(item)
        lastAddedItem = null
        stabilityTracker.clearCooldown()
      },
      onEditAdded = { item ->
        lastAddedItem = null
        onEditItem(item)
      },
      onScanNext = {
        lastAddedItem = null
      },
      onBackToCart = onBack,
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }
}

@Composable
private fun CameraPreviewView(
  torchEnabled: Boolean,
  onTagDetected: (ParsedPriceTag?) -> Unit,
  onCameraError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val mainExecutor = remember { ContextCompat.getMainExecutor(context) }

  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
  var isDisposed by remember { mutableStateOf(false) }

  val latestCallback = remember { mutableStateOf(onTagDetected) }
  latestCallback.value = onTagDetected

  val latestErrorCallback = remember { mutableStateOf(onCameraError) }
  latestErrorCallback.value = onCameraError

  val analyzer = remember {
    PriceTagAnalyzer(
      onTagDetected = { parsed ->
        mainExecutor.execute {
          if (!isDisposed) {
            latestCallback.value(parsed)
          }
        }
      },
      onAnalyzerError = { message ->
        mainExecutor.execute {
          if (!isDisposed) {
            latestErrorCallback.value(message)
          }
        }
      },
    )
  }

  LaunchedEffect(torchEnabled, boundCamera) {
    runCatching {
      boundCamera?.cameraControl?.enableTorch(torchEnabled)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      isDisposed = true
      runCatching { cameraProviderRef?.unbindAll() }
      analyzer.close()
      runCatching { analysisExecutor.shutdown() }
    }
  }

  AndroidView(
    modifier = modifier.pointerInput(Unit) {
      detectTapGestures { offset ->
        val view = previewViewRef ?: return@detectTapGestures
        val camera = boundCamera ?: return@detectTapGestures
        runCatching {
          val factory = view.meteringPointFactory
          val point = factory.createPoint(offset.x, offset.y)
          val action = FocusMeteringAction.Builder(point).build()
          camera.cameraControl.startFocusAndMetering(action)
        }
      }
    },
    factory = { ctx ->
      val previewView = PreviewView(ctx).apply {
        layoutParams = ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
        scaleType = PreviewView.ScaleType.FILL_CENTER
        implementationMode = PreviewView.ImplementationMode.PERFORMANCE
      }
      previewViewRef = previewView

      runCatching {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
        cameraProviderFuture.addListener(
          {
            if (isDisposed) return@addListener
            runCatching {
              val cameraProvider = cameraProviderFuture.get()
              cameraProviderRef = cameraProvider

              val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }

              val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(
                  ResolutionStrategy(
                    Size(1280, 720),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                  )
                )
                .build()

              val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                  it.setAnalyzer(analysisExecutor, analyzer)
                }

              val selector = when {
                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> throw IllegalStateException("Nenhuma câmera disponível neste aparelho.")
              }

              cameraProvider.unbindAll()
              boundCamera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                imageAnalysis,
              )
              boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }.onFailure { err ->
              latestErrorCallback.value("Não foi possível abrir a câmera: ${err.localizedMessage ?: "tente novamente"}")
            }
          },
          mainExecutor,
        )
      }.onFailure { err ->
        latestErrorCallback.value("Falha ao inicializar câmera: ${err.localizedMessage ?: "tente novamente"}")
      }

      previewView
    },
  )
}

@Composable
private fun LiquidGlassViewfinderOverlay(
  hasDetection: Boolean,
  isConfirmed: Boolean,
  modifier: Modifier = Modifier,
) {
  val frameColor by animateColorAsState(
    targetValue = when {
      isConfirmed -> Color(0xFF30D158)
      hasDetection -> Color(0xFF64D2FF)
      else -> Color.White.copy(alpha = 0.88f)
    },
    label = "reticle_color",
  )

  Canvas(
    modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
  ) {
    val boxWidth = size.width * 0.90f
    val boxHeight = size.height * 0.27f
    val left = (size.width - boxWidth) / 2f
    val top = size.height * 0.20f
    val radius = 26.dp.toPx()

    drawRect(color = Color.Black.copy(alpha = 0.44f))

    drawRoundRect(
      color = Color.Transparent,
      topLeft = Offset(left, top),
      size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
      cornerRadius = CornerRadius(radius, radius),
      blendMode = BlendMode.Clear,
    )

    // Soft outer luminous halo
    drawRoundRect(
      color = frameColor.copy(alpha = 0.28f),
      topLeft = Offset(left - 2.dp.toPx(), top - 2.dp.toPx()),
      size = androidx.compose.ui.geometry.Size(boxWidth + 4.dp.toPx(), boxHeight + 4.dp.toPx()),
      cornerRadius = CornerRadius(radius + 2.dp.toPx(), radius + 2.dp.toPx()),
      style = Stroke(width = 5.dp.toPx()),
    )

    // Crisp specular glass rim
    drawRoundRect(
      color = frameColor,
      topLeft = Offset(left, top),
      size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
      cornerRadius = CornerRadius(radius, radius),
      style = Stroke(width = 2.2.dp.toPx()),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScannerGlassBottomDock(
  detectedTag: ParsedPriceTag?,
  lastAddedItem: CartItem?,
  autoAddEnabled: Boolean,
  stabilityProgress: Float,
  onToggleAutoAdd: () -> Unit,
  onAddNow: (ParsedPriceTag) -> Unit,
  onUndoAdded: (CartItem) -> Unit,
  onEditAdded: (CartItem) -> Unit,
  onScanNext: () -> Unit,
  onBackToCart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassSurface(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 10.dp, vertical = 10.dp),
    shape = RoundedCornerShape(30.dp),
    cameraOverlay = true,
    shadowElevation = 16.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Mode pill + Ver carrinho
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LiquidGlassPill(
          text = if (autoAddEnabled) "Adicionar automático" else "Modo manual",
          icon = Icons.Rounded.AutoAwesome,
          selected = autoAddEnabled,
          cameraOverlay = true,
          onClick = onToggleAutoAdd,
        )
        TextButton(onClick = onBackToCart) {
          Text(
            text = "Ver carrinho",
            color = Color(0xFF7DD3FC),
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      when {
        // State A: Just added confirmation
        lastAddedItem != null -> {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF30D158),
              )
              Text(
                text = "Adicionado em ${lastAddedItem.category.displayName}!",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4ADE80),
              )
            }

            // Full-width product name (no ellipsis, wraps naturally at card edge)
            Text(
              text = lastAddedItem.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              softWrap = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = PriceFormatter.formatBrl(lastAddedItem.price),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4ADE80),
              )
              val metaSummary = listOf(lastAddedItem.measure, lastAddedItem.unitPriceInfo)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
              if (metaSummary.isNotBlank()) {
                Text(
                  text = metaSummary,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.8f),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              LiquidGlassPill(
                text = "Desfazer",
                icon = Icons.AutoMirrored.Rounded.Undo,
                selected = false,
                cameraOverlay = true,
                onClick = { onUndoAdded(lastAddedItem) },
                modifier = Modifier.weight(1f),
              )
              LiquidGlassPill(
                text = "Editar",
                icon = Icons.Rounded.Edit,
                selected = false,
                cameraOverlay = true,
                onClick = { onEditAdded(lastAddedItem) },
                modifier = Modifier.weight(1f),
              )
              LiquidGlassPill(
                text = "Próximo",
                selected = true,
                cameraOverlay = true,
                onClick = onScanNext,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // State B: Live detected shelf price tag
        detectedTag != null -> {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "ETIQUETA DETECTADA",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF64D2FF),
              fontWeight = FontWeight.Bold,
            )

            // Full-width product name (no maxLines, no "..." ellipsis)
            Text(
              text = detectedTag.displayNameOrFallback(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              softWrap = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Text(
              text = PriceFormatter.formatBrl(detectedTag.price),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF4ADE80),
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              LiquidGlassBadge(
                text = detectedTag.category.displayName,
                icon = detectedTag.category.icon(),
                tintColor = Color(0xFF64D2FF),
                contentColor = Color(0xFFE0F2FE),
                cameraOverlay = true,
              )
              if (detectedTag.measure.isNotBlank()) {
                LiquidGlassBadge(
                  text = detectedTag.measure,
                  icon = Icons.Rounded.Scale,
                  tintColor = Color(0xFF30D158),
                  contentColor = Color(0xFFDCFCE7),
                  cameraOverlay = true,
                )
              }
              if (detectedTag.unitPriceInfo.isNotBlank()) {
                LiquidGlassBadge(
                  text = detectedTag.unitPriceInfo,
                  icon = Icons.Rounded.Sell,
                  tintColor = Color.White,
                  contentColor = Color.White.copy(alpha = 0.92f),
                  cameraOverlay = true,
                )
              }
              detectedTag.extraDetails.forEach { detail ->
                LiquidGlassBadge(
                  text = detail,
                  icon = Icons.Rounded.LocalOffer,
                  tintColor = Color(0xFFA78BFA),
                  contentColor = Color(0xFFEDE9FE),
                  cameraOverlay = true,
                )
              }
            }

            if (autoAddEnabled && stabilityProgress > 0f) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                  progress = { stabilityProgress.coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                  color = Color(0xFF30D158),
                  trackColor = Color.White.copy(alpha = 0.22f),
                )
                Text(
                  text = "Mantenha firme para adicionar automaticamente...",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.8f),
                )
              }
            }

            LiquidGlassPrimaryButton(
              text = "Adicionar • ${PriceFormatter.formatBrl(detectedTag.price)}",
              icon = Icons.Rounded.AddShoppingCart,
              onClick = { onAddNow(detectedTag) },
              accentColor = Color(0xFF0A84FF),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            )
          }
        }

        // State C: Ready / Searching
        else -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Aponte a câmera para a etiqueta de preço",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = Color.White,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Captura e soma automaticamente nome completo, categoria, peso/quilo e ofertas. Toque na tela para focar.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.78f),
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CameraPermissionGlassScreen(
  permissionRequested: Boolean,
  onBack: () -> Unit,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  LiquidGlassBackdrop {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        elevated = true,
        shadowElevation = 12.dp,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 30.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LiquidGlassSurface(
            modifier = Modifier.size(82.dp),
            shape = CircleShape,
            tintColor = MaterialTheme.colorScheme.primary,
          ) {
            Icon(
              imageVector = Icons.Rounded.CameraAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .size(38.dp)
                .align(Alignment.Center),
            )
          }

          Text(
            text = "Permissão de câmera necessária",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text = "Para ler etiquetas de preço do supermercado e adicionar os produtos automaticamente ao seu carrinho, permita o acesso à câmera.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(Modifier.height(6.dp))

          LiquidGlassPrimaryButton(
            text = "Permitir câmera",
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth(),
          )

          if (permissionRequested) {
            LiquidGlassPill(
              text = "Abrir configurações do app",
              selected = false,
              onClick = onOpenSettings,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          TextButton(onClick = onBack) {
            Text("Voltar para o carrinho")
          }
        }
      }
    }
  }
}
