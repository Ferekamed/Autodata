package com.example.data.remote

import java.util.Calendar
import java.util.Locale

enum class ChassisFormatType {
    INCOMPLETE,
    PRE_ISO_CLASSIC,
    ISO_3779_17,
}

data class WmiEntry(
    val prefix: String,
    val make: String,
    val countryTr: String,
    val countryEn: String,
    val marketNote: String = "",
    val modernOnly: Boolean = false,
)

data class OpenVinDecodePreview(
    val normalizedVin: String,
    val formatType: ChassisFormatType,
    val wmi: String,
    val vds: String,
    val vis: String,
    val detectedMake: String?,
    val originCountryTr: String?,
    val originCountryEn: String?,
    val marketNote: String,
    val eraModelsByYearHint: String,
    val primaryYear: Int?,
    val alternateYear: Int?,
    val yearCode: Char?,
    val isNorthAmericanCheckDigitValid: Boolean?,
    val isSearchable: Boolean,
)

/**
 * Open-source VIN & Pre-ISO Classic Chassis Decoder (1980 -> Present & Future Years).
 * Supports:
 * 1) Classic Pre-ISO 3779 short chassis numbers (6-16 chars, e.g. 1980-1996 Turkish/European cars)
 * 2) Standard 17-char ISO 3779 / ISO 3780 VINs (1980-2039+ cycles)
 * 3) Year-by-year Turkish market model resolution across domestic, European, Asian, US & EV brands.
 */
object OpenVinStandardDecoder {

    private val ISO_17_REGEX = Regex("^[A-HJ-NPR-Z0-9]{17}$")
    private val CLASSIC_6_TO_16_REGEX = Regex("^[A-Z0-9\\-]{6,16}$")

    // ISO 3779 Model Year cycle (1980-2009 and 2010-2039+)
    private val YEAR_CODES = listOf(
        'A' to 1980, 'B' to 1981, 'C' to 1982, 'D' to 1983, 'E' to 1984,
        'F' to 1985, 'G' to 1986, 'H' to 1987, 'J' to 1988, 'K' to 1989,
        'L' to 1990, 'M' to 1991, 'N' to 1992, 'P' to 1993, 'R' to 1994,
        'S' to 1995, 'T' to 1996, 'V' to 1997, 'W' to 1998, 'X' to 1999,
        'Y' to 2000, '1' to 2001, '2' to 2002, '3' to 2003, '4' to 2004,
        '5' to 2005, '6' to 2006, '7' to 2007, '8' to 2008, '9' to 2009,
    ).toMap()

    // Classic pre-17-char Turkish & European chassis prefixes (1980-1996)
    private val CLASSIC_PREFIX_RULES = listOf(
        Triple("131A", "Tofaş / Fiat", "Murat 131 / Şahin / Doğan / Kartal (1980-1990)"),
        Triple("131B", "Tofaş / Fiat", "Şahin / Doğan L / SL / Kartal (1988-1995)"),
        Triple("131", "Tofaş / Fiat", "Murat 131 / Şahin / Doğan / Kartal (1980-1996)"),
        Triple("160A", "Tofaş / Fiat", "Tempra / Tipo (1990-1999)"),
        Triple("154", "Fiat", "Regata / Croma (1983-1994)"),
        Triple("146", "Fiat", "Uno (1983-1995)"),
        Triple("123", "Mercedes-Benz", "W123 200D / 230E / 240D (1980-1985)"),
        Triple("124", "Mercedes-Benz", "W124 200E / 230E / 250D / 300D (1984-1995)"),
        Triple("201", "Mercedes-Benz", "W201 190E / 190D (1982-1993)"),
        Triple("WDB123", "Mercedes-Benz", "W123 Serisi (1980-1985)"),
        Triple("WDB124", "Mercedes-Benz", "W124 Serisi (1984-1995)"),
        Triple("WDB201", "Mercedes-Benz", "190E / 190D W201 (1982-1993)"),
        Triple("R12", "Oyak-Renault", "Renault 12 TS / GTS / Toros (1980-1999)"),
        Triple("L42", "Oyak-Renault", "Renault 9 Broadway / Spring / Fairway (1985-1999)"),
        Triple("B37", "Oyak-Renault", "Renault 11 Flash / GTS (1983-1995)"),
        Triple("B53", "Oyak-Renault", "Renault 19 Europa (1989-2000)"),
        Triple("B29", "Renault", "Renault 21 Concorde / Manager (1986-1995)"),
        Triple("E30", "BMW", "3 Serisi E30 (1982-1994)"),
        Triple("E28", "BMW", "5 Serisi E28 (1981-1988)"),
        Triple("E34", "BMW", "5 Serisi E34 (1988-1996)"),
        Triple("E36", "BMW", "3 Serisi E36 (1990-1999)"),
        Triple("17", "Volkswagen", "Golf Mk1 / Jetta Mk1 (1980-1984)"),
        Triple("19", "Volkswagen", "Golf Mk2 / Jetta Mk2 (1983-1992)"),
        Triple("32B", "Volkswagen", "Passat B2 / Santana (1980-1988)"),
        Triple("31", "Volkswagen", "Passat B3 (1988-1993)"),
        Triple("2105", "Lada", "Lada 2105 / Nova (1980-1996)"),
        Triple("2108", "Lada", "Lada Samara (1984-1999)"),
        Triple("2121", "Lada", "Lada Niva 4x4 (1980-2000+)"),
    )

    private val WMI_REGISTRY = listOf(
        // Türkiye Yerli Üretim / Turkish Manufacturing
        WmiEntry("NLT", "Togg", "Türkiye", "Turkey", "T10X / T10F EV", modernOnly = true),
        WmiEntry("NM0", "Ford Otosan", "Türkiye", "Turkey", "Taunus / Transit / Connect / Courier / Puma"),
        WmiEntry("NM1", "Oyak-Renault", "Türkiye", "Turkey", "R12 Toros / R9 / R19 / Megane / Clio / Symbol"),
        WmiEntry("NM4", "Tofaş / Fiat", "Türkiye", "Turkey", "Şahin-Doğan / Tempra / Tipo / Palio / Linea / Egea / Doblo / Fiorino"),
        WmiEntry("NMT", "Toyota Türkiye", "Türkiye", "Turkey", "Corolla / Verso / C-HR"),
        WmiEntry("NLH", "Hyundai Assan", "Türkiye", "Turkey", "Accent / Matrix / i10 / i20 / Bayon"),
        WmiEntry("NLN", "Karsan / Ticari", "Türkiye", "Turkey", "J9 / J10 / Jest / Atak"),
        WmiEntry("NLA", "Honda Türkiye", "Türkiye", "Turkey", "Civic Sedan / City"),
        WmiEntry("NLC", "Anadolu Isuzu", "Türkiye", "Turkey", "D-Max / NPR / NQR"),
        WmiEntry("NLE", "Mercedes-Benz Türk", "Türkiye", "Turkey", "Axor / Actros / Travego / Tourismo"),

        // Volkswagen Group (VAG)
        WmiEntry("WVW", "Volkswagen", "Almanya", "Germany", "Golf / Passat / Polo / Jetta / Bora / Arteon"),
        WmiEntry("WVG", "Volkswagen SUV", "Almanya", "Germany", "Tiguan / Touareg / T-Roc / T-Cross / Taigo"),
        WmiEntry("WV1", "Volkswagen Ticari", "Almanya", "Germany", "Caddy / Crafter / Transporter"),
        WmiEntry("WV2", "Volkswagen Ticari", "Almanya", "Germany", "Caravelle / Multivan / Transporter"),
        WmiEntry("3VW", "Volkswagen (Meksika)", "Meksika", "Mexico", "Jetta / Beetle / Tiguan"),
        WmiEntry("WAU", "Audi", "Almanya", "Germany", "80 / 100 / A3 / A4 / A6 / Q2 / Q3 / Q5 / Q7"),
        WmiEntry("WUA", "Audi Sport", "Almanya", "Germany", "RS / S / R8"),
        WmiEntry("TRU", "Audi (Macaristan)", "Macaristan", "Hungary", "TT / Q3 / A3 Sedan"),
        WmiEntry("TMB", "Škoda", "Çekya", "Czechia", "Favorit / Felicia / Octavia / Superb / Fabia / Kamiq / Kodiaq"),
        WmiEntry("VSS", "SEAT / CUPRA", "İspanya", "Spain", "Ibiza / Toledo / Cordoba / Leon / Ateca / Formentor"),
        WmiEntry("WP0", "Porsche", "Almanya", "Germany", "911 / 944 / Boxster / Taycan / Panamera"),
        WmiEntry("WP1", "Porsche SUV", "Almanya", "Germany", "Cayenne / Macan"),

        // Stellantis / Fransız & İtalyan & Opel
        WmiEntry("VF1", "Renault", "Fransa", "France", "R5 / R9 / R11 / R12 / R19 / R21 / Clio / Megane / Austral"),
        WmiEntry("UU1", "Dacia", "Romanya", "Romania", "Nova / Solenza / Logan / Sandero / Duster / Jogger"),
        WmiEntry("VF3", "Peugeot", "Fransa", "France", "205 / 405 / 106 / 206 / 306 / 307 / 308 / 3008 / 5008"),
        WmiEntry("VR3", "Peugeot", "Fransa", "France", "208 / 308 / 408 / 2008 / 3008 / 5008", modernOnly = true),
        WmiEntry("VF7", "Citroën", "Fransa", "France", "BX / ZX / Saxo / Xsara / C3 / C4 / C5 / Berlingo"),
        WmiEntry("VR7", "Citroën / DS", "Fransa", "France", "C4 / C4 X / C5 X / C5 Aircross", modernOnly = true),
        WmiEntry("VR1", "DS Automobiles", "Fransa", "France", "DS 3 / DS 4 / DS 7 / DS 9", modernOnly = true),
        WmiEntry("W0L", "Opel", "Almanya", "Germany", "Kadett / Ascona / Vectra / Astra / Corsa / Omega / Insignia"),
        WmiEntry("W0V", "Opel", "Almanya", "Germany", "Astra K/L / Corsa / Crossland / Grandland", modernOnly = true),
        WmiEntry("VXK", "Opel (Stellantis)", "Fransa", "France", "Corsa F / Mokka B", modernOnly = true),
        WmiEntry("VXE", "Opel (Stellantis)", "Fransa", "France", "Combo / Vivaro", modernOnly = true),
        WmiEntry("ZFA", "Fiat", "İtalya", "Italy", "Uno / Tipo / Tempra / Punto / Panda / 500 / Bravo / Egea"),
        WmiEntry("ZAR", "Alfa Romeo", "İtalya", "Italy", "33 / 75 / 155 / 156 / 159 / Giulietta / Giulia / Tonale"),
        WmiEntry("ZLA", "Lancia", "İtalya", "Italy", "Delta / Dedra / Thema / Ypsilon"),
        WmiEntry("ZAM", "Maserati", "İtalya", "Italy", "Biturbo / Ghibli / Levante / Grecale"),

        // Mercedes-Benz, BMW, MINI, Volvo, JLR
        WmiEntry("WDB", "Mercedes-Benz", "Almanya", "Germany", "W123 / W124 / W201 / W202 / W210 / W211 / C / E / S"),
        WmiEntry("WDD", "Mercedes-Benz", "Almanya", "Germany", "A / B / C / CLA / E / S-Class (2006-2019)"),
        WmiEntry("WDC", "Mercedes-Benz SUV", "Almanya", "Germany", "ML / GLK / GLA / GLC / GLE"),
        WmiEntry("WDF", "Mercedes-Benz Ticari", "Almanya", "Germany", "Vito / Sprinter / Viano"),
        WmiEntry("W1K", "Mercedes-Benz", "Almanya", "Germany", "Yeni Nesil A / C / E / EQ Serisi", modernOnly = true),
        WmiEntry("W1N", "Mercedes-Benz SUV", "Almanya", "Germany", "Yeni Nesil GLA / GLB / GLC / GLE / EQA", modernOnly = true),
        WmiEntry("W1V", "Mercedes-Benz Ticari", "Almanya", "Germany", "Yeni Nesil Vito / Sprinter", modernOnly = true),
        WmiEntry("WBA", "BMW", "Almanya", "Germany", "E21 / E30 / E34 / E36 / E46 / E39 / E90 / F30 / G20 / X Serisi"),
        WmiEntry("WBS", "BMW M", "Almanya", "Germany", "M2 / M3 / M4 / M5"),
        WmiEntry("WBY", "BMW i", "Almanya", "Germany", "i3 / i4 / i5 / iX / iX1", modernOnly = true),
        WmiEntry("WMW", "MINI", "Birleşik Krallık", "United Kingdom", "Cooper / Countryman / Clubman"),
        WmiEntry("YV1", "Volvo", "İsveç", "Sweden", "240 / 740 / 850 / S40 / S60 / S80 / S90 / V40"),
        WmiEntry("YV4", "Volvo SUV", "İsveç", "Sweden", "XC40 / XC60 / XC90 / EX30", modernOnly = true),
        WmiEntry("SAL", "Land Rover", "Birleşik Krallık", "United Kingdom", "Defender / Discovery / Freelander / Range Rover"),
        WmiEntry("SAJ", "Jaguar", "Birleşik Krallık", "United Kingdom", "XJ / X-Type / S-Type / XE / XF / F-Pace"),
        WmiEntry("YS3", "Saab", "İsveç", "Sweden", "900 / 9000 / 9-3 / 9-5"),

        // Ford Europe / Global
        WmiEntry("WF0", "Ford Avrupa", "Almanya / Avrupa", "Germany / Europe", "Taunus / Escort / Sierra / Scorpio / Fiesta / Focus / Mondeo / Kuga"),
        WmiEntry("1FA", "Ford ABD", "ABD", "USA", "Mustang / Taurus / Fusion"),
        WmiEntry("1FM", "Ford SUV", "ABD", "USA", "Explorer / Bronco"),

        // Japon & Kore Markaları
        WmiEntry("JT1", "Toyota", "Japonya", "Japan", "Corolla AE80-AE111 / Carina / Corona / Starlet (1980-2001)"),
        WmiEntry("JTD", "Toyota", "Japonya", "Japan", "Yaris / Prius / Auris / Corolla"),
        WmiEntry("JTE", "Toyota SUV", "Japonya", "Japan", "Land Cruiser / 4Runner"),
        WmiEntry("JTM", "Toyota SUV", "Japonya", "Japan", "RAV4 / bZ4X"),
        WmiEntry("JTH", "Lexus", "Japonya", "Japan", "IS / ES / NX / RX"),
        WmiEntry("SB1", "Toyota Avrupa", "Birleşik Krallık", "United Kingdom", "Carina E / Avensis / Corolla / Auris"),
        WmiEntry("MR0", "Toyota Tayland", "Tayland", "Thailand", "Hilux"),
        WmiEntry("JHM", "Honda", "Japonya", "Japan", "Civic EF/EG/EK / Accord / Prelude / CR-V (1980+)"),
        WmiEntry("SHH", "Honda UK", "Birleşik Krallık", "United Kingdom", "Civic Hatchback / 5D"),
        WmiEntry("SHS", "Honda UK SUV", "Birleşik Krallık", "United Kingdom", "CR-V"),
        WmiEntry("JN1", "Nissan", "Japonya", "Japan", "Sunny / Bluebird / Primera / Micra / Almera / Terrano"),
        WmiEntry("SJN", "Nissan UK", "Birleşik Krallık", "United Kingdom", "Primera / Micra / Qashqai / Juke"),
        WmiEntry("VSK", "Nissan İspanya", "İspanya", "Spain", "Navara / Pathfinder"),
        WmiEntry("JMZ", "Mazda", "Japonya", "Japan", "323 / 626 / 929 / Mazda3 / Mazda6 / CX-5 / MX-5"),
        WmiEntry("JF1", "Subaru", "Japonya", "Japan", "Leone / Legacy / Impreza / Forester / XV"),
        WmiEntry("JF2", "Subaru SUV", "Japonya", "Japan", "Forester / Outback / Crosstrek"),
        WmiEntry("JMB", "Mitsubishi", "Japonya", "Japan", "Colt / Lancer / Galant / Carisma / Pajero / Outlander"),
        WmiEntry("MMB", "Mitsubishi Tayland", "Tayland", "Thailand", "L200 / Space Star"),
        WmiEntry("JSA", "Suzuki", "Japonya", "Japan", "Swift / Samurai / Vitara / Baleno / Jimny"),
        WmiEntry("TSM", "Suzuki Macaristan", "Macaristan", "Hungary", "Swift / SX4 / Vitara / S-Cross"),
        WmiEntry("KMH", "Hyundai", "Güney Kore", "South Korea", "Pony / Excel / Accent / Elantra / Sonata / Tucson / Santa Fe"),
        WmiEntry("KMF", "Hyundai Ticari", "Güney Kore", "South Korea", "H100 / Starex"),
        WmiEntry("TMA", "Hyundai Çekya", "Çekya", "Czechia", "i30 / Tucson / Kona EV"),
        WmiEntry("KNA", "Kia", "Güney Kore", "South Korea", "Pride / Sephia / Rio / Cerato / Picanto / Stonic / EV6"),
        WmiEntry("KND", "Kia SUV", "Güney Kore", "South Korea", "Sportage / Sorento / Niro"),
        WmiEntry("U5Y", "Kia Slovakya", "Slovakya", "Slovakia", "Ceed / Sportage / Venga"),
        WmiEntry("KL1", "Chevrolet / Daewoo", "Güney Kore", "South Korea", "Nexia / Espero / Nubira / Kalos / Lacetti / Cruze / Aveo / Captiva"),

        // Yeni Nesil Elektrikli & Çin Menşeli (Türkiye 2022 - 2027+)
        WmiEntry("LVV", "Chery", "Çin", "China", "Alia / Tiggo / Omoda 5 / Tiggo 7 Pro / Tiggo 8 Pro", modernOnly = true),
        WmiEntry("LGX", "BYD", "Çin", "China", "Atto 3 / Seal U / Dolphin / Han / Seal", modernOnly = true),
        WmiEntry("LSJ", "MG (SAIC)", "Çin", "China", "ZS / HS / MG4 / Marvel R", modernOnly = true),
        WmiEntry("L6T", "Geely / Lynk&Co", "Çin", "China", "Familia / Emgrand / Coolray", modernOnly = true),
        WmiEntry("LNB", "BAIC / Skywell", "Çin", "China", "ET5 / BE11", modernOnly = true),
        WmiEntry("XP7", "Tesla (Berlin)", "Almanya", "Germany", "Model Y (Gigafactory Berlin)", modernOnly = true),
        WmiEntry("LRW", "Tesla (Shanghai)", "Çin", "China", "Model 3 / Model Y", modernOnly = true),
        WmiEntry("5YJ", "Tesla (ABD)", "ABD", "USA", "Model S / Model 3 / Model X", modernOnly = true),
        WmiEntry("7SA", "Tesla SUV (ABD)", "ABD", "USA", "Model Y / Model X", modernOnly = true),

        // Doğu Avrupa & ABD
        WmiEntry("XTA", "Lada (AvtoVAZ)", "Rusya", "Russia", "2105 / Samara / Vega / Niva"),
        WmiEntry("1C4", "Jeep / Chrysler", "ABD", "USA", "Compass / Renegade / Cherokee / Wrangler"),
        WmiEntry("ZFF", "Ferrari", "İtalya", "Italy", "Ferrari"),
    )

    private val WMI_MAP = WMI_REGISTRY.associateBy { it.prefix }

    fun decodePreview(rawInput: String): OpenVinDecodePreview {
        val cleaned = rawInput.trim().uppercase(Locale.ROOT).replace(" ", "")
        val isIso17 = ISO_17_REGEX.matches(cleaned)
        val isClassic = !isIso17 && CLASSIC_6_TO_16_REGEX.matches(cleaned)

        val formatType = when {
            isIso17 -> ChassisFormatType.ISO_3779_17
            isClassic -> ChassisFormatType.PRE_ISO_CLASSIC
            else -> ChassisFormatType.INCOMPLETE
        }

        val wmi = cleaned.take(3)
        val entry = if (wmi.length == 3) lookupWmi(wmi) else null
        val classicMatch = CLASSIC_PREFIX_RULES.firstOrNull { (prefix, _, _) ->
            cleaned.startsWith(prefix) || cleaned.replace("-", "").startsWith(prefix)
        }

        val vds = if (cleaned.length >= 9) cleaned.substring(3, 9) else cleaned.drop(3)
        val vis = if (cleaned.length >= 17) cleaned.substring(9, 17) else ""

        val yearChar = if (cleaned.length >= 10) cleaned[9] else null
        val baseYear = if (isIso17 || cleaned.length >= 17) yearChar?.let { YEAR_CODES[it] } else null
        val (primaryYear, alternateYear) = resolveModelYears(
            baseYear = baseYear,
            pos7 = cleaned.getOrNull(6),
            entry = entry,
        )

        val detectedMake = classicMatch?.second ?: entry?.make
        val marketNote = classicMatch?.third ?: entry?.marketNote.orEmpty()
        val eraModelsHint = resolveTurkishModelsByYear(
            make = detectedMake,
            wmi = wmi,
            year = primaryYear,
            classicMatch = classicMatch,
        )

        val checkDigitValid = if (isIso17 && (wmi.firstOrNull() in listOf('1', '2', '3', '4', '5', '7'))) {
            validateIsoCheckDigit(cleaned)
        } else {
            null
        }

        val fallbackCountry = if (entry == null && wmi.isNotEmpty()) inferRegionFromFirstChar(wmi[0]) else null

        return OpenVinDecodePreview(
            normalizedVin = cleaned,
            formatType = formatType,
            wmi = wmi,
            vds = vds,
            vis = vis,
            detectedMake = detectedMake,
            originCountryTr = entry?.countryTr ?: if (classicMatch != null) "Klasik / Yerel Üretim" else fallbackCountry?.first,
            originCountryEn = entry?.countryEn ?: if (classicMatch != null) "Classic / Regional Plant" else fallbackCountry?.second,
            marketNote = marketNote,
            eraModelsByYearHint = eraModelsHint,
            primaryYear = primaryYear,
            alternateYear = alternateYear,
            yearCode = yearChar,
            isNorthAmericanCheckDigitValid = checkDigitValid,
            isSearchable = isIso17 || isClassic,
        )
    }

    fun resolveTurkishModelsByYear(
        make: String?,
        wmi: String,
        year: Int?,
        classicMatch: Triple<String, String, String>? = null,
    ): String {
        if (classicMatch != null) return classicMatch.third
        val y = year ?: return ""
        return when (wmi) {
            "NM4", "ZFA" -> when {
                y in 1980..1989 -> "Murat 131 / Şahin / Doğan / Kartal / Uno / Regata ($y)"
                y in 1990..1999 -> "Şahin S / Doğan SLX / Tempra / Tipo / Palio / Siena ($y)"
                y in 2000..2015 -> "Albea / Palio / Linea / Doblo / Fiorino / Punto ($y)"
                else -> "Fiat Egea Sedan-HB-Cross / Doblo / Fiorino / 500 ($y)"
            }
            "NM1", "VF1" -> when {
                y in 1980..1989 -> "Renault 12 TS-GTS / R9 Broadway / R11 Flash / R21 ($y)"
                y in 1990..1999 -> "R12 Toros / R9 Broadway / R19 Europa / Megane I / Clio I ($y)"
                y in 2000..2012 -> "Clio II-III / Symbol / Megane II / Fluence / Laguna ($y)"
                else -> "Clio IV-V / Megane IV / Taliant / Austral / Captur ($y)"
            }
            "NM0", "WF0" -> when {
                y in 1980..1993 -> "Ford Taunus / Escort / Sierra / Transit ($y)"
                y in 1994..2004 -> "Escort / Fiesta / Focus I / Mondeo / Transit Connect ($y)"
                else -> "Focus / Fiesta / Puma / Kuga / Transit Courier ($y)"
            }
            "WVW", "WVG" -> when {
                y in 1980..1991 -> "Golf Mk1-Mk2 / Jetta Mk2 / Passat B2-B3 / Polo ($y)"
                y in 1992..2004 -> "Golf Mk3-Mk4 / Bora / Passat B4-B5 / Polo ($y)"
                y in 2005..2015 -> "Golf V-VI-VII / Jetta / Passat B6-B7 / Tiguan ($y)"
                else -> "Golf VII-VIII / Passat B8-B9 / Polo / T-Roc / Tiguan / ID Serisi ($y)"
            }
            "WDB", "WDD", "W1K", "W1N" -> when {
                y in 1980..1993 -> "W123 / W124 (200E-300D) / W201 190E-190D ($y)"
                y in 1994..2007 -> "W202-W203 C-Serisi / W210-W211 E-Serisi ($y)"
                else -> "A / B / C (W204-W206) / E (W212-W214) / CLA / GLA / EQ ($y)"
            }
            "WBA", "WBS", "WBY" -> when {
                y in 1980..1994 -> "E21 / E30 3-Serisi / E28 / E34 5-Serisi ($y)"
                y in 1995..2011 -> "E36 / E46 / E90 3-Serisi / E39 / E60 5-Serisi ($y)"
                else -> "F30 / G20 3-Serisi / F10 / G30 5-Serisi / 1-Serisi / X1-X5 / iX ($y)"
            }
            "W0L", "W0V", "VXK" -> when {
                y in 1980..1995 -> "Kadett D-E / Ascona / Vectra A / Corsa A-B / Astra F ($y)"
                y in 1996..2015 -> "Astra G-H-J / Corsa C-D-E / Vectra B-C / Insignia ($y)"
                else -> "Astra K-L / Corsa F / Mokka / Crossland / Grandland ($y)"
            }
            "JT1", "NMT", "JTD", "SB1" -> when {
                y in 1980..1997 -> "Corolla AE80-AE101 / Carina / Corona ($y)"
                y in 1998..2012 -> "Corolla E110-E150 / Avensis / Yaris / Auris ($y)"
                else -> "Corolla Hybrid / C-HR / Yaris / RAV4 / Corolla Cross ($y)"
            }
            "NLH", "KMH", "TMA" -> when {
                y in 1990..2005 -> "Excel / Accent / Elantra / Sonata ($y)"
                y in 2006..2017 -> "Accent Era-Blue / Getz / i20 / i30 / Tucson ($y)"
                else -> "i10 / i20 / Bayon / i30 / Tucson / Kona / Ioniq ($y)"
            }
            "NLT" -> "Togg T10X / T10F ($y)"
            "LVV" -> "Chery Omoda 5 / Tiggo 7 Pro / Tiggo 8 Pro ($y)"
            "LGX" -> "BYD Atto 3 / Seal U / Dolphin / Seal ($y)"
            "LSJ" -> "MG ZS / HS / MG4 Electric ($y)"
            "XP7", "LRW", "5YJ", "7SA" -> "Tesla Model Y / Model 3 ($y)"
            else -> if (!make.isNullOrBlank()) "$make Türkiye Pazarı ($y)" else ""
        }
    }

    private fun lookupWmi(wmi: String): WmiEntry? {
        return WMI_MAP[wmi] ?: WMI_REGISTRY.firstOrNull { wmi.startsWith(it.prefix.take(2)) && it.prefix.length == 2 }
    }

    private fun resolveModelYears(
        baseYear: Int?,
        pos7: Char?,
        entry: WmiEntry?,
    ): Pair<Int?, Int?> {
        if (baseYear == null) return null to null
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val maxFutureYear = currentYear + 2

        val cycle1 = baseYear             // 1980 .. 2009
        val cycle2 = baseYear + 30        // 2010 .. 2039
        val cycle3 = baseYear + 60        // 2040+

        val candidates = listOf(cycle1, cycle2, cycle3).filter { it in 1980..maxFutureYear }
        if (candidates.isEmpty()) return cycle2 to cycle1

        if (entry?.modernOnly == true) {
            val modern = candidates.lastOrNull { it >= 2015 } ?: cycle2
            return modern to null
        }

        val modernCandidate = candidates.lastOrNull { it >= 2010 }
        val classicCandidate = candidates.firstOrNull { it < 2010 }

        return if (pos7 != null && pos7.isDigit() && classicCandidate != null && modernCandidate != null) {
            modernCandidate to classicCandidate
        } else if (modernCandidate != null && classicCandidate != null) {
            modernCandidate to classicCandidate
        } else {
            (candidates.lastOrNull() ?: cycle2) to null
        }
    }

    private fun inferRegionFromFirstChar(c: Char): Pair<String, String>? = when (c) {
        in 'A'..'H' -> "Afrika" to "Africa"
        in 'J'..'R' -> "Asya" to "Asia"
        in 'S'..'Z' -> "Avrupa" to "Europe"
        in '1'..'5', '7' -> "Kuzey Amerika" to "North America"
        '6' -> "Okyanusya" to "Oceania"
        '8', '9' -> "Güney Amerika" to "South America"
        else -> null
    }

    fun validateIsoCheckDigit(vin: String): Boolean {
        if (vin.length != 17) return false
        val weights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)
        var sum = 0
        for (i in 0 until 17) {
            val value = transliterate(vin[i]) ?: return false
            sum += value * weights[i]
        }
        val remainder = sum % 11
        val expected = if (remainder == 10) 'X' else ('0' + remainder)
        return vin[8] == expected
    }

    private fun transliterate(c: Char): Int? = when (c) {
        in '0'..'9' -> c - '0'
        'A', 'J' -> 1
        'B', 'K', 'S' -> 2
        'C', 'L', 'T' -> 3
        'D', 'M', 'U' -> 4
        'E', 'N', 'V' -> 5
        'F', 'W' -> 6
        'G', 'P', 'X' -> 7
        'H', 'Y' -> 8
        'R', 'Z' -> 9
        else -> null
    }
}
