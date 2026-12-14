package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryType

data class BrandEntry(
    val categoryName: String,
    val categoryType: CategoryType,
    val walletAliases: List<String> = emptyList()
)

/**
 * Kamus merek, tempat, dan layanan populer di Indonesia (300+ entri),
 * dipetakan ke kategori serta dompet relevan (bila ada).
 */
object BrandDictionary {

    val entries: Map<String, BrandEntry> = buildMap {
        fun addAll(
            categoryName: String,
            type: CategoryType = CategoryType.EXPENSE,
            walletAliases: List<String> = emptyList(),
            vararg keys: String
        ) {
            val entry = BrandEntry(categoryName, type, walletAliases)
            for (k in keys) {
                put(k, entry)
            }
        }

        // === MAKAN & MINUMAN: Layanan antar & dompet terkait ===
        addAll("Makan", CategoryType.EXPENSE, listOf("gopay"), "gofood", "gomart")
        addAll("Makan", CategoryType.EXPENSE, listOf("ovo"), "grabfood", "grabmart")
        addAll("Makan", CategoryType.EXPENSE, listOf("shopeepay"), "shopeefood")

        // === MAKAN & MINUMAN: Kopi, teh, minuman, resto, fast food (90+ entri) ===
        addAll(
            "Makan",
            CategoryType.EXPENSE,
            emptyList(),
            "starbucks", "sbux", "kopi kenangan", "kopken", "janji jiwa", "janjijiwa",
            "fore", "fore coffee", "tomoro", "tomoro coffee", "point coffee", "flash coffee",
            "tuku", "kopi tuku", "kulo", "kedai kopi kulo", "lain hati", "animo",
            "chatime", "mixue", "haus", "esteh indonesia", "es teh indonesia", "koi", "koi the",
            "xing fu tang", "gulu gulu", "kokumi", "menantea", "teazzi", "tong tji",
            "mcd", "mcdonalds", "kfc", "burger king", "bk", "wendys", "carl jr",
            "pizza hut", "phd", "dominos", "papa johns", "hokben", "hoka hoka bento",
            "solaria", "yoshinoya", "marugame", "marugame udon", "pepper lunch", "shaburi",
            "kintan", "hanamasa", "gyukaku", "ss", "spesial sambal", "waroeng ss",
            "richese", "richeese", "richeese factory", "wingstop", "aw", "a&w",
            "cfc", "texas chicken", "sabana", "hisana", "dcrepes", "crepes",
            "jco", "dunkin", "krispy kreme", "breadtalk", "mako", "holland bakery",
            "tous les jours", "paris baguette", "roti o", "rotio", "roti boy", "rotiboy",
            "bakmi gm", "mie gacoan", "gacoan", "wizzmie", "kober", "upnormal",
            "warung upnormal", "padang sederhana", "sederhana", "pagi sore", "natrabu",
            "sate khas senayan", "bebek kaleyo", "kaleyo", "bebek slamet", "ayam berkah",
            "warteg", "warteg bahari", "kharisma bahari", "angkringan", "burjo",
            "warmindo", "kantin", "pujasera", "foodcourt", "baskin robbins", "cold stone",
            "dairy queen", "sour sally", "llao llao", "chigo", "moon chicken", "lawless"
        )

        // === TRANSPORT & BBM & PERJALANAN (75+ entri) ===
        addAll("Transport", CategoryType.EXPENSE, listOf("gopay"), "gojek", "goride", "gocar", "gosend", "gobox", "gobluebird")
        addAll("Transport", CategoryType.EXPENSE, listOf("ovo"), "grab", "grabbike", "grabcar", "grabexpress")
        addAll(
            "Transport",
            CategoryType.EXPENSE,
            emptyList(),
            "maxim", "indrive", "bluebird", "silverbird", "mybluebird",
            "krl", "commuter line", "commuterline", "kai", "kai access", "kereta api",
            "whoosh", "kcic", "mrt", "mrt jakarta", "lrt", "lrt jabodebek", "lrt jakarta",
            "transjakarta", "tj", "busway", "jaklingko", "mikrotrans", "damri",
            "rosalia indah", "sinar jaya", "harapan jaya", "primajasa", "agm", "poharyanto",
            "cititrans", "xtrans", "baraya", "daytrans", "jackal holidays", "bhinneka shuttle",
            "pertamina", "mypertamina", "spbu", "pom bensin", "pertalite", "pertamax",
            "pertamax turbo", "dexlite", "pertamina dex", "shell", "shell vpower",
            "bp", "bp akr", "vivo", "revvo",
            "jasamarga", "jasa marga", "tol", "etoll", "e-toll", "flazz", "emoney",
            "e-money", "brizzi", "tapcash", "garuda", "garuda indonesia", "citilink",
            "lion air", "batik air", "super air jet", "airasia", "pelita air", "transnusa",
            "soetta", "soekarno hatta", "halim", "juanda", "ngurah rai", "kualanamu",
            "pelni", "asdp", "ferizy", "planet ban", "shop and drive", "astra otoservice",
            "ahass", "bengkel resmi", "auto2000", "nasmoco", "proban"
        )

        // === TAGIHAN, UTILITAS, TELCO, ISP, KEUANGAN (65+ entri) ===
        addAll(
            "Tagihan",
            CategoryType.EXPENSE,
            emptyList(),
            "pln", "pln mobile", "listrik pln", "token pln",
            "pdam", "pam jaya", "aetra", "palyja", "pgn", "bright gas",
            "telkomsel", "my telkomsel", "mytelkomsel", "simpati", "kartu as", "halo", "byu", "by.u",
            "indosat", "im3", "tri", "three", "bima+", "xl", "xl axiata", "myxl", "axis", "axisnet",
            "smartfren", "indihome", "telkom", "biznet", "firstmedia", "first media",
            "myrepublic", "cbn", "oxygen", "mnc play", "iconnet", "starlink", "orbit",
            "bpjs", "bpjs kesehatan", "bpjs ketenagakerjaan", "jkn", "mobile jkn",
            "prudential", "allianz", "axa", "axa mandiri", "manulife", "aia", "sequis", "jasindo",
            "kredivo", "akulaku", "indodana", "home credit", "adira", "fif", "fifgroup",
            "baf", "wom finance", "oto finance", "acc", "taf", "bca finance",
            "samsat", "signal samsat", "pajak", "pbb", "npwp", "djp",
            "icloud", "google one", "gdrive", "dropbox", "onedrive", "chatgpt", "openai", "claude", "canva", "adobe"
        )
        addAll("Tagihan", CategoryType.EXPENSE, listOf("shopeepay"), "spaylater", "shopee paylater")

        // === BELANJA, MINIMARKET, MARKETPLACE, RETAIL (80+ entri) ===
        addAll("Belanja", CategoryType.EXPENSE, listOf("shopeepay"), "shopee", "shopee mall")
        addAll(
            "Belanja",
            CategoryType.EXPENSE,
            emptyList(),
            "tokopedia", "tokped", "tiktok shop", "tiktokshop", "lazada", "blibli",
            "bukalapak", "zalora", "sociolla", "bhinneka", "jd id",
            "indomaret", "klikindomaret", "alfamart", "alfagift", "alfamidi",
            "lawson", "familymart", "circle k", "circlek", "mor", "bright store",
            "superindo", "transmart", "hypermart", "lottemart", "lotte grosir",
            "ranch market", "farmers market", "hero", "giant", "foodhall", "grand lucky",
            "aeon", "hari hari", "tip top", "naga swalayan", "yogya", "toserba yogya", "borma",
            "ikea", "informa", "ace hardware", "ace", "azko", "mr diy", "mrdiy", "miniso",
            "koko", "oh some", "ohsome", "kkv", "daiso", "muji", "decathlon",
            "uniqlo", "zara", "h&m", "hm", "pull and bear", "stradivarius", "bershka",
            "mango", "cotton on", "giordano", "executive", "the executive", "erigo",
            "3second", "greenlight", "eiger", "consina", "rei", "areia",
            "sports station", "planet sports", "foot locker", "atmos", "converse", "nike", "adidas",
            "erafone", "ibox", "digimap", "samsung store", "mi store", "xiaomi store",
            "gramedia" // buku juga bisa pendidikan, tapi toko retail umum; pendidikan di bawah untuk buku/kursus
        )

        // === HIBURAN, STREAMING, BIOSKOP, GAME, TRAVEL (55+ entri) ===
        addAll("Hiburan", CategoryType.EXPENSE, listOf("gopay"), "gotix")
        addAll(
            "Hiburan",
            CategoryType.EXPENSE,
            emptyList(),
            "netflix", "spotify", "youtube", "youtube premium", "yt premium",
            "disney", "disney+", "hotstar", "vidio", "viu", "iqiyi", "wetv", "iflix",
            "hbo", "hbo go", "max", "prime video", "apple tv", "apple music", "joox", "resso",
            "xxi", "cinema xxi", "mtix", "m-tix", "cgv", "cinepolis", "flix", "tix id", "tixid",
            "steam", "epic games", "playstation", "psn", "ps store", "nintendo", "eshop", "xbox",
            "mobile legends", "mobilelegends", "mlbb", "free fire", "freefire", "pubg",
            "pubgm", "genshin", "genshin impact", "valorant", "roblox", "codm", "honkai",
            "codashop", "unipin", "itemku", "lapakgaming",
            "timezone", "funworld", "amazonia", "kidzania", "dufan", "ancol", "taman safari",
            "ragunan", "trans studio", "jatim park", "traveloka", "tiket.com", "tiketcom",
            "agoda", "booking.com", "airbnb", "oyo", "reddoorz", "bobobox", "loket", "loket.com",
            "celebrity fitness", "fitness first", "fithub", "gold gym"
        )

        // === KESEHATAN, APOTEK, RS, KLINIK (30+ entri) ===
        addAll(
            "Kesehatan",
            CategoryType.EXPENSE,
            emptyList(),
            "halodoc", "alodokter", "klikdokter", "kimia farma", "apotek k24", "k24",
            "century", "guardian", "watsons", "viva apotek", "roxy apotek",
            "prodia", "pramita", "parahita", "bumame",
            "siloam", "hermina", "mitra keluarga", "mayapada", "pondok indah", "rspi",
            "rscm", "rsud", "puskesmas", "klinik", "dental", "optik melawai", "optik seis"
        )

        // === PENDIDIKAN & KURSUS (20+ entri) ===
        addAll(
            "Pendidikan",
            CategoryType.EXPENSE,
            emptyList(),
            "ruangguru", "zenius", "quipper", "pahamify", "brain academy",
            "udemy", "coursera", "edx", "skillshare", "dicoding", "buildwithangga",
            "hacktiv8", "purwadhika", "binar", "myskill", "revou", "duolingo",
            "english first", "ef", "lia", "wall street english", "periplus", "kinokuniya", "togamas"
        )
    }

    // Override gramedia -> Pendidikan (lebih spesifik untuk buku/ATK)
    val brandEntries: Map<String, BrandEntry> = entries + mapOf(
        "gramedia" to BrandEntry("Pendidikan", CategoryType.EXPENSE, emptyList())
    )

    val allBrandSingleWords: Set<String> by lazy {
        buildSet {
            brandEntries.keys.forEach { key ->
                key.split(' ').forEach { token ->
                    if (token.isNotBlank()) add(token)
                }
            }
        }
    }

    val sortedBrandPhrases: List<Pair<String, BrandEntry>> by lazy {
        brandEntries.entries
            .map { it.key to it.value }
            .sortedByDescending { it.first.length }
    }

    val singleWordBrands: Map<String, BrandEntry> by lazy {
        brandEntries.filterKeys { !it.contains(' ') }
    }

    val multiWordBrandPatterns: List<Triple<String, Regex, BrandEntry>> by lazy {
        brandEntries.entries
            .filter { it.key.contains(' ') }
            .sortedByDescending { it.key.length }
            .map { (k, v) -> Triple(k, Regex("""\b${Regex.escape(k)}\b"""), v) }
    }

    val walletMappedSingleBrands: Map<String, BrandEntry> by lazy {
        brandEntries.filter { (k, v) -> !k.contains(' ') && v.walletAliases.isNotEmpty() }
    }

    val walletMappedMultiBrandPatterns: List<Triple<String, Regex, BrandEntry>> by lazy {
        brandEntries.entries
            .filter { (k, v) -> k.contains(' ') && v.walletAliases.isNotEmpty() }
            .sortedByDescending { it.key.length }
            .map { (k, v) -> Triple(k, Regex("""\b${Regex.escape(k)}\b"""), v) }
    }

    /**
     * Memicu inisialisasi kamus dan pola regex lebih awal di background thread.
     */
    fun warmUp() {
        entries.size
        multiWordBrandPatterns.size
        walletMappedSingleBrands.size
        walletMappedMultiBrandPatterns.size
    }
}
