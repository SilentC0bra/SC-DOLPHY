package com.droid.dolphy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Height of the floating bottom bar, published by the main scaffold.
 *
 * The bar is drawn over the screens instead of beside them, so a scrollable
 * screen has to reserve room for it or its last row ends up underneath the bar
 * where nothing can reach it.
 */
val LocalBottomBarHeight = staticCompositionLocalOf { 96.dp }

/** Room a scrollable screen should leave under its content so the last row clears the bar. */
@Composable
fun bottomBarContentPadding(): Dp = LocalBottomBarHeight.current + 24.dp
