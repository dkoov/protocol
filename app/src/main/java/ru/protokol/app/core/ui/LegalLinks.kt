package ru.protokol.app.core.ui

import ru.protokol.app.BuildConfig

/** Документы на сервере: те же адреса указываются в RuStore. */
object LegalLinks {
    private val base = BuildConfig.API_BASE_URL.removeSuffix("/").removeSuffix("v1")

    val privacy: String = base + "legal/privacy"
    val terms: String = base + "legal/terms"
}
