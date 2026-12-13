package com.nnoidea.fitnez2.ui.components.navigation

import com.nnoidea.fitnez2.BuildConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.navigation.AppPage
import java.time.LocalDate

@Composable
fun PredictiveSidePanel(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onVersionClick: () -> Unit = {},
    predictiveProgress: Float = 0f,
    today: LocalDate = LocalDate.now(),
) {
    ModalDrawerSheet(
        modifier = modifier
            .width(320.dp)
            .graphicsLayer {
                if (predictiveProgress > 0f) {
                    val scale = 1f - (predictiveProgress * 0.08f)
                    scaleX = scale
                    scaleY = scale
                    translationX = -size.width * predictiveProgress * 0.25f
                    shape = RoundedCornerShape(16.dp * predictiveProgress)
                    clip = true
                }
            }
    ) {
        Column(
            modifier =
                Modifier.fillMaxHeight()
                    .padding(horizontal = 12.dp)
                    .verticalScroll(rememberScrollState())
        ) {
            // The closed drawer stays composed. Only run the animation while its header is visible.
            var titleVisible by remember { mutableStateOf(false) }
            Spacer(modifier = Modifier.height(32.dp))
            DrawerBrandHeader(
                season = if (titleVisible) seasonalThemeFor(today) else null,
                modifier = Modifier.onVisibilityChanged(minFractionVisible = 0f) { titleVisible = it }
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))

            DrawerNavItem(
                label = AppPage.Timeline.label(),
                icon = AppPage.Timeline.icon,
                selected = currentRoute == AppPage.Timeline.route,
                onClick = { onItemClick(AppPage.Timeline.route) }
            )

            DrawerNavItem(
                label = AppPage.Monthly.label(),
                icon = AppPage.Monthly.icon,
                selected = currentRoute == AppPage.Monthly.route,
                onClick = { onItemClick(AppPage.Monthly.route) }
            )

            DrawerNavItem(
                label = AppPage.Graph.label(),
                icon = AppPage.Graph.icon,
                selected = currentRoute == AppPage.Graph.route,
                onClick = { onItemClick(AppPage.Graph.route) }
            )

            Spacer(modifier = Modifier.weight(1f))

            // Footer Section
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            DrawerNavItem(
                label = AppPage.Settings.label(),
                icon = AppPage.Settings.icon,
                selected = currentRoute == AppPage.Settings.route,
                onClick = { onItemClick(AppPage.Settings.route) }
            )
            DrawerNavItem(
                label = BuildConfig.VERSION_NAME,
                icon = Icons.Default.Info,
                onClick = onVersionClick,
                modifier = Modifier.testTag("drawer_version_button")
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun DrawerBrandHeader(season: SeasonalTheme?, modifier: Modifier = Modifier) {
    var titleWidth by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxWidth()) {
        if (season != null) {
            SeasonalTitleArt(season, titleWidth, Modifier.matchParentSize())
        }
        DrawerWordmark(
            modifier = Modifier.onSizeChanged { titleWidth = it.width }.padding(16.dp)
        )
    }
}

@Composable
private fun DrawerWordmark(modifier: Modifier = Modifier) {
    val appName = globalLocalization.labelAppName
    val baseName = appName.dropLastWhile { it.isDigit() }
    val versionDigits = appName.takeLastWhile { it.isDigit() }
    val accentBrush = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary
        )
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(baseName)
                }
                if (versionDigits.isNotEmpty()) {
                    withStyle(
                        SpanStyle(
                            brush = accentBrush,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            baselineShift = BaselineShift(0.32f)
                        )
                    ) {
                        append(versionDigits)
                    }
                }
            },
            style = MaterialTheme.typography.displaySmall,
            letterSpacing = (-1.2).sp
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accentBrush)
        )
    }
}

@Composable
private fun DrawerNavItem(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        },
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
            )
        },
        modifier = modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}
