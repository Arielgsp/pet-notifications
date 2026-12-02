package com.petnotifications

import androidx.annotation.StringRes

/** Globo «Lo que viene» (pedido de Cowork, 02/12). El orden se muestra en Ajustes. */
enum class UpcomingStyle(@StringRes val labelRes: Int) {
    PAPER(R.string.upcoming_style_paper),
    CLOUD(R.string.upcoming_style_cloud),
    ROSE(R.string.upcoming_style_rose),
    EVEN_CLOUD(R.string.upcoming_style_even),
    BUBBLE(R.string.upcoming_style_bubble);

    companion object {
        /** El del plan gratis, provisorio: Ariel decide cuál después de verlos en el celular. */
        val DEFAULT = PAPER

        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
