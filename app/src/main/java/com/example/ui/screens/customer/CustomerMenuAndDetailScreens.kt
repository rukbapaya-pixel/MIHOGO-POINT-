package com.example.ui.screens.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PackageAddonEntity
import com.example.data.local.PackageEntity
import com.example.domain.util.Formatters
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.packageDrawableForKey
import com.example.ui.theme.CustomerAvocadoGreen
import com.example.ui.theme.CustomerPrimaryOrange

private enum class MenuFilter(val label: String) {
    ALL("All Packages"),
    POPULAR("Popular"),
    FEATURED("Featured"),
    WITH_JUICE("With Avocado Juice")
}

@Composable
fun CustomerMenuScreen(
    packages: List<PackageEntity>,
    onOpenPackage: (PackageEntity) -> Unit,
    onQuickAdd: (PackageEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MenuFilter.ALL) }

    val filtered = remember(packages, search, filter) {
        packages.filter { pkg ->
            val matchesQuery = search.isBlank() ||
                pkg.name.contains(search, ignoreCase = true) ||
                pkg.ingredients.contains(search, ignoreCase = true)
            val matchesFilter = when (filter) {
                MenuFilter.ALL -> true
                MenuFilter.POPULAR -> pkg.isPopular
                MenuFilter.FEATURED -> pkg.isFeatured
                MenuFilter.WITH_JUICE -> pkg.ingredients.contains("juice", ignoreCase = true)
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Mihogo Point Menu",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Live synchronized prices in Tanzanian Shillings (TZS)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search cassava, kachumbari, juice...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("menu_search_input")
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MenuFilter.entries) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.RestaurantMenu,
                    title = "No matching packages",
                    subtitle = "Try another filter or search term."
                )
            }
        } else {
            items(filtered, key = { it.id }) { pkg ->
                CustomerPackageCard(
                    pkg = pkg,
                    onClick = { onOpenPackage(pkg) },
                    onQuickAdd = { onQuickAdd(pkg) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackageDetailScreen(
    pkg: PackageEntity,
    availableAddons: List<PackageAddonEntity>,
    onBack: () -> Unit,
    onAddToCart: (quantity: Int, addons: List<PackageAddonEntity>, instructions: String) -> Unit
) {
    BackHandler { onBack() }

    var quantity by remember { mutableIntStateOf(1) }
    val selectedAddonIds = remember { mutableStateListOf<Long>() }
    var instructions by remember { mutableStateOf("") }

    val selectedAddons = availableAddons.filter { it.id in selectedAddonIds }
    val unitTotal = pkg.priceTzs + selectedAddons.sumOf { it.priceTzs }
    val grandTotal = unitTotal * quantity

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(pkg.name) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = packageDrawableForKey(pkg.imageKey)),
                contentDescription = pkg.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(MaterialTheme.shapes.medium)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(pkg.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = Formatters.formatTzs(pkg.priceTzs),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CustomerPrimaryOrange,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(pkg.description, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "Portion: ${pkg.portionSize}",
                style = MaterialTheme.typography.labelLarge,
                color = CustomerAvocadoGreen
            )
            Text(
                text = "Includes: ${pkg.ingredients}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Add-on Customization
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Customize Add-ons",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    availableAddons.forEach { addon ->
                        val checked = addon.id in selectedAddonIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) selectedAddonIds.add(addon.id)
                                        else selectedAddonIds.remove(addon.id)
                                    },
                                    modifier = Modifier.testTag("addon_checkbox_${addon.name}")
                                )
                                Text(addon.name, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                text = if (addon.priceTzs == 0L) "Free" else "+${Formatters.formatTzs(addon.priceTzs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CustomerAvocadoGreen
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Special Kitchen Instructions (e.g. extra crispy, light chili)") },
                modifier = Modifier.fillMaxWidth().testTag("special_instructions_input")
            )

            // Quantity Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quantity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (quantity > 1) quantity-- },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    IconButton(
                        onClick = { quantity++ },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                    }
                }
            }

            Button(
                onClick = { onAddToCart(quantity, selectedAddons, instructions) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_add_to_cart_button")
            ) {
                Text("Add to Cart • ${Formatters.formatTzs(grandTotal)}")
            }
        }
    }
}
