package com.nnoidea.fitnez2.core

/**
 * Single source of truth for font mode values persisted in settings and applied by the theme.
 */
object FontMode {
    const val SYSTEM = "system"
    const val ROUNDED = "rounded"

    val ALL = listOf(SYSTEM, ROUNDED)
}
