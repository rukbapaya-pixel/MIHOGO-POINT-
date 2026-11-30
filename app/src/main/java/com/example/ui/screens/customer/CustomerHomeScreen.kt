package com.example.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PackageEntity
import com.example.data.repository.ActiveUserSession
import com.example.data.repository.CartSummary
import com.example.data.repository.PriceSyncBanner
import com.example.domain.util.Formatters
import com.example.ui.components.StatusBadge
import com.example.ui.components.packageDrawableForKey
import com.example.ui.theme.CustomerAmberSoft
import com.example.ui.theme.CustomerAvocadoGreen
import com.example.ui.theme.CustomerAvocadoSoft
import com.example.ui.theme.CustomerPrimaryOrange

@Composable
fun CustomerHomeScreen(
    session: ActiveUserSession,
    packages: List<PackageEntity>,
    cartSummary: CartSummary,
    specialOfferBanner: String,
    livePriceAlert: PriceSyncBanner?,
    onDismissPriceAlert: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenPackage: (PackageEntity) -> Unit,
    onQuickAdd: (PackageEntity) -> Unit
) {
    val featured = packages.filter { it.isFeatured }
    val popular = packages.filter { it.isPopular }.ifEmpty { packages }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting + Account Pill + Cart Indicator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Karibu, ${session.user.fullName.substringBefore(" ")}!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = session.user.phoneNormalized,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenCart,
                    modifier = Modifier.testTag("home_cart_button")
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = "Cart", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${cartSummary.items.sumOf { it.quantity }} • ${Formatters.formatTzs(cartSummary.totalTzs)}")
                }
            }
        }

        // Real-time price sync notification banner
        if (livePriceAlert != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CustomerAmberSoft),
                    border = BorderStroke(1.dp, CustomerPrimaryOrange),
                    modifier = Modifier.fillMaxWidth().clickable { onDismissPriceAlert() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = CustomerPrimaryOrange)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Price Update: ${livePriceAlert.packageName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            val desc = if (livePriceAlert.oldPriceTzs != null) {
                                "${Formatters.formatTzs(livePriceAlert.oldPriceTzs)} → ${Formatters.formatTzs(livePriceAlert.newPriceTzs)} (Tap to dismiss)"
                            } else {
                                "New package at ${Formatters.formatTzs(livePriceAlert.newPriceTzs)}"
                            }
                            Text(desc, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Hero Brand Banner
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_mihogo),
                        contentDescription = "Mihogo Point Fresh Cassava",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Black.copy(alpha = 0.78f), Color.Black.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(
                            text = "MIHOGO POINT • FRESHLY FRIED",
                            containerColor = CustomerPrimaryOrange,
                            contentColor = Color.White
                        )
                        Text(
                            text = "Crispy Golden\nMihogo ya Kukaanga",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("hero_order_now_button")
                        ) {
                            Text("Order Now")
                        }
                    }
                }
            }
        }

        // Special Offer Strip
        if (specialOfferBanner.isNotBlank()) {
            item {
                Surface(
                    color = CustomerAvocadoSoft,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CustomerAvocadoGreen.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = CustomerAvocadoGreen)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = specialOfferBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CustomerAvocadoGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Featured Packages Carousel
        if (featured.isNotEmpty()) {
            item {
                Text(
                    text = "Featured Combos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(featured, key = { it.id }) { pkg ->
                        FeaturedPackageCard(
                            pkg = pkg,
                            onClick = { onOpenPackage(pkg) },
                            onQuickAdd = { onQuickAdd(pkg) }
                        )
                    }
                }
            }
        }

        // Popular Packages List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Popular Mihogo Packages",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "See Full Menu →",
                    style = MaterialTheme.typography.labelLarge,
                    color = CustomerPrimaryOrange,
                    modifier = Modifier.clickable { onOpenMenu() }
                )
            }
        }

        items(popular, key = { "pop_${it.id}" }) { pkg ->
            CustomerPackageCard(
                pkg = pkg,
                onClick = { onOpenPackage(pkg) },
                onQuickAdd = { onQuickAdd(pkg) }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun FeaturedPackageCard(
    pkg: PackageEntity,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(230.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(124.dp)) {
                Image(
                    painter = painterResource(id = packageDrawableForKey(pkg.imageKey)),
                    contentDescription = pkg.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                pkg.offerBadge?.let { badge ->
                    StatusBadge(
                        text = badge,
                        containerColor = CustomerPrimaryOrange,
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(pkg.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = pkg.ingredients,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.formatTzs(pkg.priceTzs),
                        style = MaterialTheme.typography.titleMedium,
                        color = CustomerPrimaryOrange,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalButton(
                        onClick = onQuickAdd,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = "Add ${pkg.name}", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerPackageCard(
    pkg: PackageEntity,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("package_card_${pkg.name}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(165.dp)) {
                Image(
                    painter = painterResource(id = packageDrawableForKey(pkg.imageKey)),
                    contentDescription = pkg.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                pkg.offerBadge?.let { badge ->
                    StatusBadge(
                        text = badge,
                        containerColor = CustomerAvocadoGreen,
                        contentColor = Color.White,
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                ) {
                    Text(
                        text = Formatters.formatTzs(pkg.priceTzs),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pkg.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = pkg.portionSize,
                        style = MaterialTheme.typography.labelMedium,
                        color = CustomerAvocadoGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = pkg.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Includes: ${pkg.ingredients}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onClick,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Customize")
                    }
                    Button(
                        onClick = onQuickAdd,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_to_cart_${pkg.name}")
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Cart")
                    }
                }
            }
        }
    }
}
