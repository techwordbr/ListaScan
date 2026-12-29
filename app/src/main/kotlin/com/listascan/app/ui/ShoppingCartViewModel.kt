package com.listascan.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.listascan.app.data.CartItem
import com.listascan.app.data.CartRepository
import com.listascan.app.data.CategoryClassifier
import com.listascan.app.data.ParsedPriceTag
import com.listascan.app.data.ProductCategory
import com.listascan.app.util.PriceSpeaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartUiState(
  val items: List<CartItem> = emptyList(),
  val selectedCategory: ProductCategory? = null,
  val voiceEnabled: Boolean = true,
  val autoAddEnabled: Boolean = true,
) {
  val totalPrice: Double
    get() = items.sumOf { it.subtotal }

  val totalUnits: Int
    get() = items.sumOf { it.quantity }

  val itemCount: Int
    get() = items.size

  val filteredItems: List<CartItem>
    get() = if (selectedCategory == null) items else items.filter { it.category == selectedCategory }

  val filteredTotalPrice: Double
    get() = filteredItems.sumOf { it.subtotal }

  val filteredTotalUnits: Int
    get() = filteredItems.sumOf { it.quantity }

  val activeCategories: List<ProductCategory>
    get() = ProductCategory.entries.filter { cat -> items.any { it.category == cat } }

  val groupedFilteredItems: Map<ProductCategory, List<CartItem>>
    get() = ProductCategory.entries
      .mapNotNull { category ->
        val list = filteredItems.filter { it.category == category }
        if (list.isEmpty()) null else category to list
      }
      .toMap()

  fun countForCategory(category: ProductCategory): Int = items.count { it.category == category }
}

class ShoppingCartViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = CartRepository(application)
  private val speaker = PriceSpeaker(application)

  private val _uiState = MutableStateFlow(
    CartUiState(
      items = repository.loadItems(),
      voiceEnabled = repository.isVoiceEnabled(),
      autoAddEnabled = repository.isAutoAddEnabled(),
    )
  )
  val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

  fun selectCategory(category: ProductCategory?) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun addScannedTag(tag: ParsedPriceTag): CartItem {
    val item = CartItem(
      name = tag.displayNameOrFallback(),
      price = tag.price,
      quantity = 1,
      category = tag.category,
      measure = tag.measure,
      unitPriceInfo = tag.unitPriceInfo,
      extraDetails = tag.extraDetails,
      barcode = tag.barcode,
      rawTagText = tag.rawText,
    )
    updateItems { listOf(item) + it }
    if (_uiState.value.voiceEnabled) {
      speaker.announceItemAdded(item)
    }
    return item
  }

  fun addManualItem(
    name: String,
    price: Double,
    quantity: Int,
    category: ProductCategory?,
    measure: String,
    unitPriceInfo: String,
    extraDetails: List<String>,
  ): CartItem {
    val cleanName = name.trim().ifBlank { "Item avulso" }
    val resolvedCategory = category ?: CategoryClassifier.classify(cleanName)
    val item = CartItem(
      name = cleanName,
      price = price,
      quantity = quantity.coerceAtLeast(1),
      category = resolvedCategory,
      measure = measure.trim(),
      unitPriceInfo = unitPriceInfo.trim(),
      extraDetails = extraDetails.map { it.trim() }.filter { it.isNotBlank() },
    )
    updateItems { listOf(item) + it }
    return item
  }

  fun updateItem(updated: CartItem) {
    updateItems { current ->
      current.map { if (it.id == updated.id) updated else it }
    }
  }

  fun incrementQuantity(id: String) {
    updateItems { current ->
      current.map { if (it.id == id) it.copy(quantity = it.quantity + 1) else it }
    }
  }

  fun decrementQuantity(id: String) {
    updateItems { current ->
      current.map {
        if (it.id == id && it.quantity > 1) it.copy(quantity = it.quantity - 1) else it
      }
    }
  }

  fun toggleChecked(id: String) {
    updateItems { current ->
      current.map { if (it.id == id) it.copy(checked = !it.checked) else it }
    }
  }

  fun removeItem(id: String): CartItem? {
    val removed = _uiState.value.items.firstOrNull { it.id == id } ?: return null
    updateItems { current -> current.filterNot { it.id == id } }
    return removed
  }

  fun restoreItem(item: CartItem) {
    updateItems { current ->
      if (current.any { it.id == item.id }) current else listOf(item) + current
    }
  }

  fun clearCart() {
    _uiState.update { it.copy(selectedCategory = null) }
    updateItems { emptyList() }
  }

  fun toggleVoice() {
    val next = !_uiState.value.voiceEnabled
    _uiState.update { it.copy(voiceEnabled = next) }
    repository.setVoiceEnabled(next)
  }

  fun toggleAutoAdd() {
    val next = !_uiState.value.autoAddEnabled
    _uiState.update { it.copy(autoAddEnabled = next) }
    repository.setAutoAddEnabled(next)
  }

  private fun updateItems(transform: (List<CartItem>) -> List<CartItem>) {
    var updatedList: List<CartItem> = emptyList()
    _uiState.update { state ->
      updatedList = transform(state.items)
      // Reset selectedCategory back to null if the user deleted the last item in that category
      val nextFilter = state.selectedCategory?.takeIf { cat -> updatedList.any { it.category == cat } }
      state.copy(items = updatedList, selectedCategory = nextFilter)
    }
    viewModelScope.launch(Dispatchers.IO) {
      repository.saveItems(updatedList)
    }
  }

  override fun onCleared() {
    speaker.shutdown()
    super.onCleared()
  }
}
