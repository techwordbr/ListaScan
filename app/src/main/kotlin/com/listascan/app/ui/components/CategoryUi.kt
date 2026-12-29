package com.listascan.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import com.listascan.app.data.ProductCategory

fun ProductCategory.icon(): ImageVector = when (this) {
  ProductCategory.ALIMENTACAO -> Icons.Rounded.Restaurant
  ProductCategory.BEBIDAS -> Icons.Rounded.LocalBar
  ProductCategory.HIGIENE_PESSOAL -> Icons.Rounded.Spa
  ProductCategory.LIMPEZA -> Icons.Rounded.CleaningServices
  ProductCategory.PET -> Icons.Rounded.Pets
  ProductCategory.OUTROS -> Icons.Rounded.Category
}
