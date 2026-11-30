package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CustomerColorScheme = lightColorScheme(
    primary = CustomerPrimaryOrange,
    onPrimary = CustomerWhiteCard,
    primaryContainer = CustomerAmberSoft,
    onPrimaryContainer = CustomerCharcoalText,
    secondary = CustomerGoldenAmber,
    onSecondary = CustomerCharcoalText,
    secondaryContainer = CustomerWarmSurface,
    onSecondaryContainer = CustomerCharcoalText,
    tertiary = CustomerAvocadoGreen,
    onTertiary = CustomerWhiteCard,
    tertiaryContainer = CustomerAvocadoSoft,
    onTertiaryContainer = CustomerAvocadoGreen,
    background = CustomerCreamBackground,
    onBackground = CustomerCharcoalText,
    surface = CustomerWhiteCard,
    onSurface = CustomerCharcoalText,
    surfaceVariant = CustomerWarmSurface,
    onSurfaceVariant = CustomerMutedBrownText,
    outline = CustomerSoftBorder,
    error = CustomerErrorRed,
    onError = CustomerWhiteCard
)

private val OperationsColorScheme = lightColorScheme(
    primary = OpsActionBlue,
    onPrimary = OpsWhiteCard,
    primaryContainer = OpsBlueSoft,
    onPrimaryContainer = OpsSlateNavy,
    secondary = OpsSlateNavy,
    onSecondary = OpsWhiteCard,
    secondaryContainer = OpsCoolGrayBackground,
    onSecondaryContainer = OpsDarkSlateText,
    tertiary = OpsProfitGreen,
    onTertiary = OpsWhiteCard,
    tertiaryContainer = OpsGreenSoft,
    onTertiaryContainer = OpsProfitGreen,
    background = OpsCoolGrayBackground,
    onBackground = OpsDarkSlateText,
    surface = OpsWhiteCard,
    onSurface = OpsDarkSlateText,
    surfaceVariant = OpsCoolGrayBackground,
    onSurfaceVariant = OpsMutedSlateText,
    outline = OpsCardBorder,
    error = OpsExpenseRed,
    onError = OpsWhiteCard
)

val CustomerShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

val OperationsShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun MihogoCustomerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CustomerColorScheme,
        typography = CustomerTypography,
        shapes = CustomerShapes,
        content = content
    )
}

@Composable
fun MihogoOperationsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OperationsColorScheme,
        typography = OperationsTypography,
        shapes = OperationsShapes,
        content = content
    )
}
