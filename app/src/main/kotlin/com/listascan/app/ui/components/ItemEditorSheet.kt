package com.listascan.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.listascan.app.data.CartItem
import com.listascan.app.data.CategoryClassifier
import com.listascan.app.data.ProductCategory
import com.listascan.app.ui.theme.LocalLiquidGlassColors
import com.listascan.app.util.PriceFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemEditorSheet(
  initialItem: CartItem?,
  isNewItem: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    price: Double,
    quantity: Int,
    category: ProductCategory,
    measure: String,
    unitPriceInfo: String,
    extraDetails: List<String>,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val glass = LocalLiquidGlassColors.current
  val fieldShape = RoundedCornerShape(16.dp)

  var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
  var priceText by remember(initialItem) {
    mutableStateOf(initialItem?.let { PriceFormatter.formatDecimalInput(it.price) }.orEmpty())
  }
  var selectedCategory by remember(initialItem) {
    mutableStateOf(initialItem?.category ?: ProductCategory.ALIMENTACAO)
  }
  var userPickedCategory by remember(initialItem) { mutableStateOf(initialItem != null) }
  var measure by remember(initialItem) { mutableStateOf(initialItem?.measure.orEmpty()) }
  var unitPriceInfo by remember(initialItem) { mutableStateOf(initialItem?.unitPriceInfo.orEmpty()) }
  var extraText by remember(initialItem) {
    mutableStateOf(initialItem?.extraDetails?.joinToString(" • ").orEmpty())
  }
  var quantity by remember(initialItem) { mutableIntStateOf(initialItem?.quantity ?: 1) }
  var priceError by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = if (glass.isDark) {
      MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
    } else {
      MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp)
        .padding(bottom = 24.dp)
        .navigationBarsPadding()
        .imePadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (isNewItem) "Adicionar item ao carrinho" else "Editar item",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { nextName ->
          name = nextName
          if (!userPickedCategory && nextName.length >= 3) {
            val guessed = CategoryClassifier.classify(nextName)
            if (guessed != ProductCategory.OUTROS) {
              selectedCategory = guessed
            }
          }
        },
        label = { Text("Nome do produto") },
        placeholder = { Text("Ex: Arroz Tipo 1, Sabonete Dove...") },
        leadingIcon = { Icon(Icons.Rounded.ShoppingBag, contentDescription = null) },
        singleLine = true,
        shape = fieldShape,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
      )

      // Liquid Glass Category Selector Pills
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Categoria",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ProductCategory.entries.forEach { category ->
            LiquidGlassPill(
              text = category.displayName,
              icon = category.icon(),
              selected = selectedCategory == category,
              onClick = {
                selectedCategory = category
                userPickedCategory = true
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = priceText,
          onValueChange = {
            priceText = it
            priceError = false
          },
          label = { Text("Preço (R$)") },
          placeholder = { Text("0,00") },
          leadingIcon = { Icon(Icons.Rounded.AttachMoney, contentDescription = null) },
          isError = priceError,
          supportingText = if (priceError) {
            { Text("Informe um valor válido") }
          } else null,
          singleLine = true,
          shape = fieldShape,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1.1f),
        )

        OutlinedTextField(
          value = measure,
          onValueChange = { measure = it },
          label = { Text("Peso / Medida") },
          placeholder = { Text("5 kg, 500 g, 1 L") },
          leadingIcon = { Icon(Icons.Rounded.Scale, contentDescription = null) },
          singleLine = true,
          shape = fieldShape,
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = unitPriceInfo,
          onValueChange = { unitPriceInfo = it },
          label = { Text("Preço por kg / L") },
          placeholder = { Text("R$ 5,58/kg") },
          leadingIcon = { Icon(Icons.Rounded.Sell, contentDescription = null) },
          singleLine = true,
          shape = fieldShape,
          modifier = Modifier.weight(1f),
        )

        OutlinedTextField(
          value = extraText,
          onValueChange = { extraText = it },
          label = { Text("Oferta / Obs.") },
          placeholder = { Text("Oferta, Atacado...") },
          leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null) },
          singleLine = true,
          shape = fieldShape,
          modifier = Modifier.weight(1f),
        )
      }

      // Liquid Glass Quantity Row
      LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        elevated = false,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Quantidade",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          LiquidGlassSurface(
            shape = CircleShape,
            shadowElevation = 2.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .clickable(enabled = quantity > 1) { if (quantity > 1) quantity-- },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Rounded.Remove,
                  contentDescription = "Diminuir quantidade",
                  tint = if (quantity > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .clickable { quantity++ },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Rounded.Add,
                  contentDescription = "Aumentar quantidade",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      // Captured raw shelf tag inspection box
      if (initialItem != null && (initialItem.rawTagText.isNotBlank() || initialItem.barcode.isNotBlank())) {
        LiquidGlassSurface(
          shape = RoundedCornerShape(16.dp),
          shadowElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Informações lidas na etiqueta",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (initialItem.barcode.isNotBlank()) {
              Text(
                text = "Cód. barras: ${initialItem.barcode}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (initialItem.rawTagText.isNotBlank()) {
              Text(
                text = initialItem.rawTagText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(4.dp))

      LiquidGlassPrimaryButton(
        text = if (isNewItem) "Adicionar ao carrinho" else "Salvar alterações",
        onClick = {
          val parsedPrice = PriceFormatter.parseUserPrice(priceText)
          if (parsedPrice == null) {
            priceError = true
            return@LiquidGlassPrimaryButton
          }
          val extras = extraText
            .split("•", ",", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }

          onSave(
            name.trim().ifBlank { "Item avulso" },
            parsedPrice,
            quantity,
            selectedCategory,
            measure.trim(),
            unitPriceInfo.trim(),
            extras,
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      )
    }
  }
}
