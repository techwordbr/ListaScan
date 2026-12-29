package com.listascan.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.listascan.app.data.CartItem
import com.listascan.app.data.ProductCategory
import com.listascan.app.ui.components.LiquidGlassBackdrop
import com.listascan.app.ui.components.LiquidGlassBadge
import com.listascan.app.ui.components.LiquidGlassIconButton
import com.listascan.app.ui.components.LiquidGlassPill
import com.listascan.app.ui.components.LiquidGlassPrimaryButton
import com.listascan.app.ui.components.LiquidGlassSurface
import com.listascan.app.ui.components.icon
import com.listascan.app.ui.theme.LocalLiquidGlassColors
import com.listascan.app.util.PriceFormatter
import kotlinx.coroutines.launch

@Composable
fun CartScreen(
  uiState: CartUiState,
  onOpenScanner: () -> Unit,
  onAddManualClick: () -> Unit,
  onSelectCategory: (ProductCategory?) -> Unit,
  onEditItem: (CartItem) -> Unit,
  onIncrementQuantity: (String) -> Unit,
  onDecrementQuantity: (String) -> Unit,
  onToggleChecked: (String) -> Unit,
  onRemoveItem: (String) -> CartItem?,
  onRestoreItem: (CartItem) -> Unit,
  onClearCart: () -> Unit,
  onToggleVoice: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var showClearDialog by remember { mutableStateOf(false) }

  LiquidGlassBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding(),
    ) {
      // Apple Liquid Glass Header Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "ListaScan",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Carrinho de compras",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LiquidGlassIconButton(
            onClick = onToggleVoice,
            icon = if (uiState.voiceEnabled) {
              Icons.AutoMirrored.Rounded.VolumeUp
            } else {
              Icons.AutoMirrored.Rounded.VolumeOff
            },
            contentDescription = if (uiState.voiceEnabled) "Desativar voz" else "Ativar voz",
            active = uiState.voiceEnabled,
          )
          if (uiState.items.isNotEmpty()) {
            LiquidGlassIconButton(
              onClick = { showClearDialog = true },
              icon = Icons.Rounded.DeleteSweep,
              contentDescription = "Limpar carrinho",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      if (uiState.items.isEmpty()) {
        EmptyCartGlassState(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
          onOpenScanner = onOpenScanner,
          onAddManualClick = onAddManualClick,
        )
      } else {
        val groupedItems = uiState.groupedFilteredItems

        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(
            start = 10.dp,
            end = 10.dp,
            top = 4.dp,
            bottom = 128.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "summary_card") {
            CartGlassSummaryCard(
              totalPrice = uiState.totalPrice,
              itemCount = uiState.itemCount,
              totalUnits = uiState.totalUnits,
              selectedCategory = uiState.selectedCategory,
              filteredTotalPrice = uiState.filteredTotalPrice,
              filteredItemCount = uiState.filteredItems.size,
            )
          }

          item(key = "category_filter_bar") {
            CategoryGlassFilterBar(
              activeCategories = uiState.activeCategories,
              selectedCategory = uiState.selectedCategory,
              totalCount = uiState.itemCount,
              countForCategory = uiState::countForCategory,
              onSelectCategory = onSelectCategory,
            )
          }

          groupedItems.forEach { (category, categoryItems) ->
            item(key = "header_${category.name}") {
              CategoryGlassSectionHeader(
                category = category,
                itemCount = categoryItems.size,
                sectionTotal = categoryItems.sumOf { it.subtotal },
              )
            }

            items(
              items = categoryItems,
              key = { it.id },
            ) { item ->
              CartGlassItemCard(
                item = item,
                onToggleChecked = { onToggleChecked(item.id) },
                onIncrement = { onIncrementQuantity(item.id) },
                onDecrement = { onDecrementQuantity(item.id) },
                onEdit = { onEditItem(item) },
                onDelete = {
                  val removed = onRemoveItem(item.id)
                  if (removed != null) {
                    scope.launch {
                      snackbarHostState.currentSnackbarData?.dismiss()
                      val result = snackbarHostState.showSnackbar(
                        message = "${removed.name} removido",
                        actionLabel = "Desfazer",
                        duration = SnackbarDuration.Short,
                      )
                      if (result == SnackbarResult.ActionPerformed) {
                        onRestoreItem(removed)
                      }
                    }
                  }
                },
              )
            }
          }
        }
      }
    }

    // Snackbar floating above Liquid Glass bottom dock
    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 94.dp, start = 16.dp, end = 16.dp),
    ) { data ->
      Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.background,
        actionColor = MaterialTheme.colorScheme.primary,
      )
    }

    // Floating iOS 26 Liquid Glass Bottom Dock
    if (uiState.items.isNotEmpty()) {
      LiquidGlassSurface(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        shape = CircleShape,
        elevated = true,
        shadowElevation = 14.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          LiquidGlassPrimaryButton(
            text = "Escanear preço",
            icon = Icons.Rounded.DocumentScanner,
            onClick = onOpenScanner,
            modifier = Modifier.weight(1f),
          )
          LiquidGlassIconButton(
            onClick = onAddManualClick,
            icon = Icons.Rounded.Add,
            contentDescription = "Adicionar item manualmente",
            size = 48.dp,
            iconSize = 24.dp,
            active = true,
          )
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      shape = RoundedCornerShape(28.dp),
      icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
      title = { Text("Limpar carrinho?", fontWeight = FontWeight.SemiBold) },
      text = { Text("Todos os ${uiState.itemCount} itens da sua lista serão removidos.") },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearCart()
          }
        ) {
          Text("Limpar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text("Cancelar")
        }
      },
    )
  }
}

@Composable
private fun CartGlassSummaryCard(
  totalPrice: Double,
  itemCount: Int,
  totalUnits: Int,
  selectedCategory: ProductCategory?,
  filteredTotalPrice: Double,
  filteredItemCount: Int,
) {
  val glass = LocalLiquidGlassColors.current
  LiquidGlassSurface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    elevated = true,
    shadowElevation = 10.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 22.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (selectedCategory != null) {
            "TOTAL • ${selectedCategory.displayName.uppercase()}"
          } else {
            "TOTAL ESTIMADO"
          },
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.8.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val shownCount = if (selectedCategory != null) filteredItemCount else itemCount
        val itemLabel = if (shownCount == 1) "1 item" else "$shownCount itens"
        val unitLabel = if (selectedCategory == null && totalUnits != itemCount) " • $totalUnits un." else ""
        LiquidGlassBadge(
          text = "$itemLabel$unitLabel",
          tintColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.primary,
        )
      }

      Text(
        text = PriceFormatter.formatBrl(if (selectedCategory != null) filteredTotalPrice else totalPrice),
        style = MaterialTheme.typography.displaySmall.copy(
          fontSize = 38.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = glass.glassSuccess,
      )

      if (selectedCategory != null) {
        Text(
          text = "Carrinho completo: ${PriceFormatter.formatBrl(totalPrice)} ($itemCount itens)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun CategoryGlassFilterBar(
  activeCategories: List<ProductCategory>,
  selectedCategory: ProductCategory?,
  totalCount: Int,
  countForCategory: (ProductCategory) -> Int,
  onSelectCategory: (ProductCategory?) -> Unit,
) {
  LazyRow(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item(key = "chip_all") {
      LiquidGlassPill(
        text = "Todos ($totalCount)",
        icon = Icons.Rounded.Apps,
        selected = selectedCategory == null,
        onClick = { onSelectCategory(null) },
      )
    }

    items(activeCategories, key = { it.name }) { category ->
      val count = countForCategory(category)
      LiquidGlassPill(
        text = "${category.displayName} ($count)",
        icon = category.icon(),
        selected = selectedCategory == category,
        onClick = {
          onSelectCategory(if (selectedCategory == category) null else category)
        },
      )
    }
  }
}

@Composable
private fun CategoryGlassSectionHeader(
  category: ProductCategory,
  itemCount: Int,
  sectionTotal: Double,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LiquidGlassSurface(
        modifier = Modifier.size(30.dp),
        shape = CircleShape,
        tintColor = MaterialTheme.colorScheme.primary,
        shadowElevation = 2.dp,
      ) {
        Icon(
          imageVector = category.icon(),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .size(16.dp)
            .align(Alignment.Center),
        )
      }
      Text(
        text = category.displayName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = if (itemCount == 1) "1 item" else "$itemCount itens",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = PriceFormatter.formatBrl(sectionTotal),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CartGlassItemCard(
  item: CartItem,
  onToggleChecked: () -> Unit,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val glass = LocalLiquidGlassColors.current
  val checkFill by animateColorAsState(
    targetValue = if (item.checked) glass.glassSuccess else Color.Transparent,
    label = "check_fill",
  )

  LiquidGlassSurface(
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (item.checked) 0.66f else 1f),
    shape = RoundedCornerShape(22.dp),
    elevated = false,
    shadowElevation = 5.dp,
    onClick = onEdit,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      // Full-width product title row (never squeezed to half-width, never abbreviated with "...")
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier
            .padding(top = 2.dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(checkFill, CircleShape)
            .border(
              width = 1.6.dp,
              color = if (item.checked) glass.glassSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
              shape = CircleShape,
            )
            .clickable(onClick = onToggleChecked),
          contentAlignment = Alignment.Center,
        ) {
          if (item.checked) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "Marcado",
              tint = Color.White,
              modifier = Modifier.size(15.dp),
            )
          }
        }

        Spacer(Modifier.width(10.dp))

        Text(
          text = item.name,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
          softWrap = true,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
      }

      // Dedicated price row (clear, full-width, never competes with product title)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = PriceFormatter.formatBrl(item.subtotal),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = glass.glassSuccess,
        )
        if (item.quantity > 1) {
          Text(
            text = "${item.quantity} × ${PriceFormatter.formatBrl(item.price)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Full-width glass metadata pills (Category, Weight/kg, Unit price, Promo/Atacado)
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LiquidGlassBadge(
          text = item.category.displayName,
          icon = item.category.icon(),
          tintColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.primary,
        )
        if (item.measure.isNotBlank()) {
          LiquidGlassBadge(
            text = item.measure,
            icon = Icons.Rounded.Scale,
            tintColor = glass.glassSuccess,
            contentColor = glass.glassSuccess,
          )
        }
        if (item.unitPriceInfo.isNotBlank()) {
          LiquidGlassBadge(
            text = item.unitPriceInfo,
            icon = Icons.Rounded.Sell,
            tintColor = MaterialTheme.colorScheme.onSurfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        item.extraDetails.forEach { detail ->
          LiquidGlassBadge(
            text = detail,
            icon = Icons.Rounded.LocalOffer,
            tintColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.tertiary,
          )
        }
      }

      HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
      )

      // Bottom row: Liquid Glass quantity pill stepper + edit/delete glass icons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LiquidGlassSurface(
          shape = CircleShape,
          elevated = false,
          shadowElevation = 2.dp,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = item.quantity > 1, onClick = onDecrement),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Diminuir quantidade",
                tint = if (item.quantity > 1) {
                  MaterialTheme.colorScheme.onSurface
                } else {
                  MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              text = item.quantity.toString(),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onIncrement),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Aumentar quantidade",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LiquidGlassIconButton(
            onClick = onEdit,
            icon = Icons.Rounded.Edit,
            contentDescription = "Editar item",
            size = 34.dp,
            iconSize = 16.dp,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LiquidGlassIconButton(
            onClick = onDelete,
            icon = Icons.Rounded.DeleteOutline,
            contentDescription = "Remover item",
            size = 34.dp,
            iconSize = 17.dp,
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyCartGlassState(
  modifier: Modifier = Modifier,
  onOpenScanner: () -> Unit,
  onAddManualClick: () -> Unit,
) {
  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center,
  ) {
    LiquidGlassSurface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 48.dp),
      shape = RoundedCornerShape(32.dp),
      elevated = true,
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        LiquidGlassSurface(
          modifier = Modifier.size(84.dp),
          shape = CircleShape,
          tintColor = MaterialTheme.colorScheme.primary,
          shadowElevation = 6.dp,
        ) {
          Icon(
            imageVector = Icons.Rounded.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(38.dp)
              .align(Alignment.Center),
          )
        }

        Text(
          text = "Seu carrinho está vazio",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
          text = "Aponte a câmera para a etiqueta de preço no mercado para capturar nome, peso/kg, categoria e somar tudo automaticamente.",
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(4.dp))

        LiquidGlassPrimaryButton(
          text = "Escanear primeira etiqueta",
          icon = Icons.Rounded.DocumentScanner,
          onClick = onOpenScanner,
          modifier = Modifier.fillMaxWidth(),
        )

        LiquidGlassPill(
          text = "Adicionar manualmente",
          icon = Icons.Rounded.Add,
          selected = false,
          onClick = onAddManualClick,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
