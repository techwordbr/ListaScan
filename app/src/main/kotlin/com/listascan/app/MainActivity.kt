package com.listascan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.listascan.app.data.CartItem
import com.listascan.app.ui.CartScreen
import com.listascan.app.ui.ScannerScreen
import com.listascan.app.ui.ShoppingCartViewModel
import com.listascan.app.ui.components.ItemEditorSheet
import com.listascan.app.ui.theme.ListaScanTheme

private enum class AppScreen {
  CART,
  SCANNER,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ListaScanTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          ListaScanApp()
        }
      }
    }
  }
}

@Composable
private fun ListaScanApp(
  viewModel: ShoppingCartViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var currentScreen by remember { mutableStateOf(AppScreen.CART) }
  var editingItem by remember { mutableStateOf<CartItem?>(null) }
  var showManualAddSheet by remember { mutableStateOf(false) }

  BackHandler(enabled = currentScreen == AppScreen.SCANNER) {
    currentScreen = AppScreen.CART
  }

  Crossfade(
    targetState = currentScreen,
    label = "screen_transition",
  ) { screen ->
    when (screen) {
      AppScreen.CART -> {
        CartScreen(
          uiState = uiState,
          onOpenScanner = { currentScreen = AppScreen.SCANNER },
          onAddManualClick = { showManualAddSheet = true },
          onSelectCategory = viewModel::selectCategory,
          onEditItem = { item -> editingItem = item },
          onIncrementQuantity = viewModel::incrementQuantity,
          onDecrementQuantity = viewModel::decrementQuantity,
          onToggleChecked = viewModel::toggleChecked,
          onRemoveItem = viewModel::removeItem,
          onRestoreItem = viewModel::restoreItem,
          onClearCart = viewModel::clearCart,
          onToggleVoice = viewModel::toggleVoice,
        )
      }

      AppScreen.SCANNER -> {
        ScannerScreen(
          uiState = uiState,
          onBack = { currentScreen = AppScreen.CART },
          onTagAdded = viewModel::addScannedTag,
          onUndoAdded = { item -> viewModel.removeItem(item.id) },
          onEditItem = { item ->
            currentScreen = AppScreen.CART
            editingItem = item
          },
          onToggleVoice = viewModel::toggleVoice,
          onToggleAutoAdd = viewModel::toggleAutoAdd,
        )
      }
    }
  }

  if (showManualAddSheet) {
    ItemEditorSheet(
      initialItem = null,
      isNewItem = true,
      onDismiss = { showManualAddSheet = false },
      onSave = { name, price, quantity, category, measure, unitPriceInfo, extraDetails ->
        viewModel.addManualItem(
          name = name,
          price = price,
          quantity = quantity,
          category = category,
          measure = measure,
          unitPriceInfo = unitPriceInfo,
          extraDetails = extraDetails,
        )
        showManualAddSheet = false
      },
    )
  }

  editingItem?.let { currentItem ->
    ItemEditorSheet(
      initialItem = currentItem,
      isNewItem = false,
      onDismiss = { editingItem = null },
      onSave = { name, price, quantity, category, measure, unitPriceInfo, extraDetails ->
        viewModel.updateItem(
          currentItem.copy(
            name = name,
            price = price,
            quantity = quantity,
            category = category,
            measure = measure,
            unitPriceInfo = unitPriceInfo,
            extraDetails = extraDetails,
          )
        )
        editingItem = null
      },
    )
  }
}
