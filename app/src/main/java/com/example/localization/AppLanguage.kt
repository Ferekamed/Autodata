package com.example.localization

import java.util.Locale

/**
 * Extensible localization architecture.
 * Future locales (DE, RU, AR) can be added as additional modes/maps in [AppStrings].
 */
enum class LanguageMode(val code: String, val badgeLabel: String) {
    TR("tr", "TR"),
    BILINGUAL("tr_en", "TR+EN"),
    EN("en", "EN");

    companion object {
        fun fromCode(code: String?): LanguageMode =
            entries.firstOrNull { it.code == code } ?: BILINGUAL
    }
}

fun biText(tr: String, en: String, mode: LanguageMode): String = when (mode) {
    LanguageMode.TR -> tr
    LanguageMode.EN -> en
    LanguageMode.BILINGUAL -> if (tr.equals(en, ignoreCase = true)) tr else "$tr / $en"
}

fun normalizeTurkishSearch(input: String): String {
    return input.trim()
        .lowercase(Locale.ROOT)
        .replace('ç', 'c')
        .replace('ğ', 'g')
        .replace('ı', 'i')
        .replace('İ', 'i')
        .replace('ö', 'o')
        .replace('ş', 's')
        .replace('ü', 'u')
}

object AppStrings {
    fun appTitle(mode: LanguageMode) = "Auto Data Pro"

    fun authSubtitle(mode: LanguageMode) = biText(
        tr = "Ticari Otomotiv Teknik Servis, Şasi & OEM Veri Terminali",
        en = "Commercial Automotive Technical Service, VIN & OEM Terminal",
        mode = mode,
    )

    fun authGoogleNote(mode: LanguageMode) = biText(
        tr = "Doğrulanmış Google hesabı ile güvenli servis lisansı ve bulut önbellek senkronizasyonu",
        en = "Secure service license & cloud cache sync via verified Google account",
        mode = mode,
    )

    fun signInWithGoogle(mode: LanguageMode) = biText(
        tr = "Google ile Giriş Yap",
        en = "Sign in with Google",
        mode = mode,
    )

    fun vinSearchTitle(mode: LanguageMode) = biText(
        tr = "1) Şasi No / VIN Sorgula",
        en = "1) Query Chassis / VIN",
        mode = mode,
    )

    fun vinPlaceholder(mode: LanguageMode) = biText(
        tr = "Klasik (6–16 hane: 131A4-0245819) veya 17 haneli VIN (WVWZZZAUZJW123456)",
        en = "Classic (6–16 chars: 131A4-0245819) or 17-char VIN (WVWZZZAUZJW123456)",
        mode = mode,
    )

    fun oemSearchTitle(mode: LanguageMode) = biText(
        tr = "2) OEM Parça Kodu Sorgula",
        en = "2) Query OEM Part Code",
        mode = mode,
    )

    fun oemPlaceholder(mode: LanguageMode) = biText(
        tr = "OEM parça kodu girin (örn. 5G0821105A, 03N115562B)",
        en = "Enter OEM part code (e.g. 5G0821105A, 03N115562B)",
        mode = mode,
    )

    fun searchAction(mode: LanguageMode) = biText(
        tr = "Sorgula",
        en = "Search",
        mode = mode,
    )

    fun cacheFirstHint(mode: LanguageMode) = biText(
        tr = "1980'den günümüze ve gelecek yıllara kadar Türkiye pazarına giren araçlar; ISO 3779, NHTSA vPIC, Wikimedia ve Gemini Canlı Arama ile önbelleğe kaydedilir.",
        en = "Supports Turkish-market vehicles from 1980 through current & future years via ISO 3779, NHTSA vPIC, Wikimedia & Gemini Search.",
        mode = mode,
    )

    fun recentQueries(mode: LanguageMode) = biText(
        tr = "Önbellekteki Son Sorgular",
        en = "Cached Recent Queries",
        mode = mode,
    )

    fun tabOverviewTires(mode: LanguageMode) = biText(
        tr = "Kimlik & Lastik",
        en = "ID & Tires",
        mode = mode,
    )

    fun tabFluids(mode: LanguageMode) = biText(
        tr = "Yağ & Sıvılar",
        en = "Oil & Fluids",
        mode = mode,
    )

    fun tabMaintenance(mode: LanguageMode) = biText(
        tr = "Bakım & KM",
        en = "Service & KM",
        mode = mode,
    )

    fun tabSkeleton(mode: LanguageMode) = biText(
        tr = "İskelet & Parça",
        en = "Skeleton & OEM",
        mode = mode,
    )

    fun exteriorTab(mode: LanguageMode) = biText(
        tr = "Dış Kaporta İskeleti",
        en = "Exterior Body Skeleton",
        mode = mode,
    )

    fun interiorTab(mode: LanguageMode) = biText(
        tr = "İç Kabin İskeleti",
        en = "Interior Cabin Skeleton",
        mode = mode,
    )

    fun partSearchPlaceholder(mode: LanguageMode) = biText(
        tr = "Parça Adı Yaz (örn: sol ön çamurluk, tampon, torpido, fender)",
        en = "Type Part Name (e.g. front left fender, bumper, dashboard)",
        mode = mode,
    )

    fun copyCode(mode: LanguageMode) = biText(
        tr = "Kodu Kopyala",
        en = "Copy Code",
        mode = mode,
    )

    fun copiedFeedback(mode: LanguageMode) = biText(
        tr = "OEM kodu panoya kopyalandı",
        en = "OEM code copied to clipboard",
        mode = mode,
    )

    fun enterCurrentKm(mode: LanguageMode) = biText(
        tr = "Güncel Kilometre (KM)",
        en = "Current Mileage (KM)",
        mode = mode,
    )

    fun paywallTitle(mode: LanguageMode) = biText(
        tr = "Auto Data Pro Ticari Lisans",
        en = "Auto Data Pro Commercial License",
        mode = mode,
    )

    fun upgradeToPro(mode: LanguageMode) = biText(
        tr = "Pro Üyeliğe Yükselt",
        en = "Upgrade to Pro",
        mode = mode,
    )

    fun compatibleVehiclesTitle(mode: LanguageMode) = biText(
        tr = "Uyumlu Araçlar (Türkiye Pazarı)",
        en = "Compatible Vehicles (TR Market)",
        mode = mode,
    )

    fun crossReferencesTitle(mode: LanguageMode) = biText(
        tr = "Muadil / Referans Kodlar",
        en = "Cross-Reference Codes",
        mode = mode,
    )
}
