package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.CategoryType
import com.piecer.app.data.local.entity.DebtDirection
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import com.piecer.app.data.local.entity.WalletType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class QuickEntrySmartEngineTest {

    private val zone = ZoneId.of("Asia/Jakarta")
    // Jumat, 27 November 2026
    private val today = LocalDate.of(2026, 11, 27)
    private val nowMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

    private val catMakan = CategoryEntity(1L, "Makan", CategoryType.EXPENSE, "restaurant", "coral", true)
    private val catTransport = CategoryEntity(2L, "Transport", CategoryType.EXPENSE, "directions_car", "coral", true)
    private val catTagihan = CategoryEntity(3L, "Tagihan", CategoryType.EXPENSE, "receipt_long", "coral", true)
    private val catBelanja = CategoryEntity(4L, "Belanja", CategoryType.EXPENSE, "shopping_bag", "coral", true)
    private val catHiburan = CategoryEntity(5L, "Hiburan", CategoryType.EXPENSE, "movie", "coral", true)
    private val catKesehatan = CategoryEntity(6L, "Kesehatan", CategoryType.EXPENSE, "medical_services", "coral", true)
    private val catPendidikan = CategoryEntity(7L, "Pendidikan", CategoryType.EXPENSE, "school", "coral", true)
    private val catLainnyaExp = CategoryEntity(8L, "Lainnya", CategoryType.EXPENSE, "more_horiz", "coral", true)

    private val catGaji = CategoryEntity(10L, "Gaji", CategoryType.INCOME, "payments", "mint", true)
    private val catBonus = CategoryEntity(11L, "Bonus", CategoryType.INCOME, "card_giftcard", "mint", true)
    private val catHadiah = CategoryEntity(12L, "Hadiah", CategoryType.INCOME, "redeem", "mint", true)
    private val catLainnyaInc = CategoryEntity(13L, "Lainnya", CategoryType.INCOME, "more_horiz", "mint", true)

    private val categories = listOf(
        catMakan, catTransport, catTagihan, catBelanja, catHiburan, catKesehatan, catPendidikan, catLainnyaExp,
        catGaji, catBonus, catHiburan, catHadiah, catLainnyaInc
    ).distinctBy { it.id }

    private val walletTunai = WalletEntity(1L, "Tunai", WalletType.CASH, 0L, "wallet", "ink", 1L)
    private val walletGopay = WalletEntity(2L, "GoPay", WalletType.EWALLET, 0L, "ewallet", "mint", 1L)
    private val walletBca = WalletEntity(3L, "BCA", WalletType.BANK, 0L, "bank", "ink", 1L)
    private val walletOvo = WalletEntity(4L, "OVO", WalletType.EWALLET, 0L, "ewallet", "mint", 1L)
    private val walletShopeePay = WalletEntity(5L, "ShopeePay", WalletType.EWALLET, 0L, "ewallet", "mint", 1L)

    private val wallets = listOf(walletTunai, walletGopay, walletBca, walletOvo, walletShopeePay)

    private fun ctx(lastUsedWalletId: Long? = null) = QuickEntryContext(
        categories = categories,
        wallets = wallets,
        lastUsedWalletId = lastUsedWalletId,
        nowMillis = nowMillis,
        zoneId = zone
    )

    private data class SmartCase(
        val group: String,
        val input: String,
        val expectedType: TransactionType = TransactionType.EXPENSE,
        val expectedAmount: Long? = null,
        val expectedCategoryId: Long? = null,
        val expectedWalletId: Long? = null,
        val expectedToWalletId: Long? = null,
        val expectedDate: LocalDate? = null,
        val expectedFlag: QuickEntryFlag? = null,
        val expectedEntriesCount: Int = 1
    )

    @Test
    fun brandDictionary_hasAtLeast300Entries() {
        assertTrue(
            "Kamus merek harus >= 300 entri, aktual: ${BrandDictionary.brandEntries.size}",
            BrandDictionary.brandEntries.size >= 300
        )
    }

    @Test
    fun tableDriven_300PlusSmartSentences_andPerformance() {
        val cases = buildList {
            // 1. Kasus inti & regresi (18)
            add(SmartCase("Inti", "beli bakso 20k", TransactionType.EXPENSE, 20_000L, catMakan.id))
            add(SmartCase("Inti", "aku dpt 1m", TransactionType.INCOME, 1_000_000L, null, expectedFlag = QuickEntryFlag.AMBIGUOUS_M))
            add(SmartCase("Inti", "nyewa mobil 10 hari tunai 1jt", TransactionType.EXPENSE, 1_000_000L, catTransport.id, walletTunai.id))
            add(SmartCase("Inti", "geprek 10k", TransactionType.EXPENSE, 10_000L, catMakan.id))
            add(SmartCase("Inti", "parkir 2k", TransactionType.EXPENSE, 2_000L, catTransport.id))
            add(SmartCase("Inti", "jajan cimol 5k", TransactionType.EXPENSE, 5_000L, catMakan.id))
            add(SmartCase("Inti", "gaji 5jt", TransactionType.INCOME, 5_000_000L, catGaji.id))
            add(SmartCase("Inti", "dikasih ortu 500rb", TransactionType.INCOME, 500_000L, catHadiah.id))
            add(SmartCase("Inti", "bayar wifi 350rb kemarin", TransactionType.EXPENSE, 350_000L, catTagihan.id, expectedDate = today.minusDays(1)))
            add(SmartCase("Inti", "dua puluh ribu bakso", TransactionType.EXPENSE, 20_000L, catMakan.id))
            add(SmartCase("Inti", "seratus lima puluh ribu servis motor", TransactionType.EXPENSE, 150_000L, catTransport.id))
            add(SmartCase("Inti", "geprek 10k es teh 3k parkir 2k pakai gopay", TransactionType.EXPENSE, 10_000L, catMakan.id, walletGopay.id, expectedEntriesCount = 3))
            add(SmartCase("Inti", "3x15k nasi goreng", TransactionType.EXPENSE, 45_000L, catMakan.id))
            add(SmartCase("Inti", "makan 2 porsi 40rb", TransactionType.EXPENSE, 40_000L, catMakan.id))
            add(SmartCase("Inti", "transfer dari bca ke gopay 100rb", TransactionType.TRANSFER, 100_000L, null, walletBca.id, walletGopay.id))
            add(SmartCase("Inti", "kopi", TransactionType.EXPENSE, null, catMakan.id, expectedFlag = QuickEntryFlag.NO_AMOUNT))
            add(SmartCase("Inti", "tf 1,5jt", TransactionType.EXPENSE, 1_500_000L, null))
            add(SmartCase("Inti", "isi bensin 50000", TransactionType.EXPENSE, 50_000L, catTransport.id))

            // 2. Angka tambahan (20)
            add(SmartCase("Angka", "bakso 20rban", TransactionType.EXPENSE, 20_000L, catMakan.id))
            add(SmartCase("Angka", "sewa rumah 2 jeti", TransactionType.EXPENSE, 2_000_000L, catTagihan.id))
            add(SmartCase("Angka", "laptop 2jtan", TransactionType.EXPENSE, 2_000_000L, catBelanja.id))
            add(SmartCase("Angka", "kopi rp 25.000,-", TransactionType.EXPENSE, 25_000L, catMakan.id))
            add(SmartCase("Angka", "parkir 25.000 rupiah", TransactionType.EXPENSE, 25_000L, catTransport.id))
            add(SmartCase("Angka", "servis motor tiga ratus ribu", TransactionType.EXPENSE, 300_000L, catTransport.id))
            add(SmartCase("Angka", "soto dua ratus lima puluh", TransactionType.EXPENSE, 250L, catMakan.id))
            add(SmartCase("Angka", "gaji setengah juta", TransactionType.INCOME, 500_000L, catGaji.id))
            add(SmartCase("Angka", "belanja seratus ribuan", TransactionType.EXPENSE, 100_000L, catBelanja.id))
            add(SmartCase("Angka", "kopi 25rb x 3", TransactionType.EXPENSE, 75_000L, catMakan.id))
            add(SmartCase("Angka", "makan 25k minum 10k total 80rb", TransactionType.EXPENSE, 80_000L, catMakan.id))
            add(SmartCase("Angka", "bonus 1m", TransactionType.INCOME, 1_000_000L, catBonus.id, expectedFlag = QuickEntryFlag.AMBIGUOUS_M))
            add(SmartCase("Angka", "parkir goceng", TransactionType.EXPENSE, 5_000L, catTransport.id))
            add(SmartCase("Angka", "jajan ceban", TransactionType.EXPENSE, 10_000L, catMakan.id))
            add(SmartCase("Angka", "gorengan noban", TransactionType.EXPENSE, 20_000L, catMakan.id))
            add(SmartCase("Angka", "bensin gocap", TransactionType.EXPENSE, 50_000L, catTransport.id))
            add(SmartCase("Angka", "es teh 3.500", TransactionType.EXPENSE, 3_500L, catMakan.id))
            add(SmartCase("Angka", "listrik 1,2jt", TransactionType.EXPENSE, 1_200_000L, catTagihan.id))
            add(SmartCase("Angka", "pulsa 50ribu", TransactionType.EXPENSE, 50_000L, catTagihan.id))
            add(SmartCase("Angka", "indomaret rp15000", TransactionType.EXPENSE, 15_000L, catBelanja.id))

            // 3. Tanggal dan waktu (16)
            add(SmartCase("Tanggal", "bakso 20k kemarin sore", TransactionType.EXPENSE, 20_000L, catMakan.id, expectedDate = today.minusDays(1)))
            add(SmartCase("Tanggal", "kopi 18k tadi pagi", TransactionType.EXPENSE, 18_000L, catMakan.id, expectedDate = today))
            add(SmartCase("Tanggal", "nonton xxi 50k jumat kemarin", TransactionType.EXPENSE, 50_000L, catHiburan.id, expectedDate = today.with(TemporalAdjusters.previous(DayOfWeek.FRIDAY))))
            add(SmartCase("Tanggal", "bensin 30k 3 hari lalu", TransactionType.EXPENSE, 30_000L, catTransport.id, expectedDate = today.minusDays(3)))
            add(SmartCase("Tanggal", "belanja 200k 2 minggu lalu", TransactionType.EXPENSE, 200_000L, catBelanja.id, expectedDate = today.minusWeeks(2)))
            add(SmartCase("Tanggal", "bayar kos 1jt awal bulan", TransactionType.EXPENSE, 1_000_000L, catTagihan.id, expectedDate = today.withDayOfMonth(1)))
            add(SmartCase("Tanggal", "pln 100k tgl 3 kemarin", TransactionType.EXPENSE, 100_000L, catTagihan.id, expectedDate = today.withDayOfMonth(3)))
            add(SmartCase("Tanggal", "nongkrong 45k akhir pekan", TransactionType.EXPENSE, 45_000L, catMakan.id, expectedDate = today.with(TemporalAdjusters.previous(DayOfWeek.SATURDAY))))
            add(SmartCase("Tanggal", "bakso 20k kemarin malam", TransactionType.EXPENSE, 20_000L, catMakan.id, expectedDate = today.minusDays(1)))
            add(SmartCase("Tanggal", "kopi 15k tadi siang", TransactionType.EXPENSE, 15_000L, catMakan.id, expectedDate = today))
            add(SmartCase("Tanggal", "makan 25k hari ini", TransactionType.EXPENSE, 25_000L, catMakan.id, expectedDate = today))
            add(SmartCase("Tanggal", "bensin 50k kemarin lusa", TransactionType.EXPENSE, 50_000L, catTransport.id, expectedDate = today.minusDays(2)))
            add(SmartCase("Tanggal", "indomaret 40k minggu lalu", TransactionType.EXPENSE, 40_000L, catBelanja.id, expectedDate = today.minusWeeks(1)))
            add(SmartCase("Tanggal", "indihome 350k bulan lalu", TransactionType.EXPENSE, 350_000L, catTagihan.id, expectedDate = today.minusMonths(1)))
            add(SmartCase("Tanggal", "tiket kereta 150k besok", TransactionType.EXPENSE, 150_000L, catTransport.id, expectedDate = today.plusDays(1)))
            add(SmartCase("Tanggal", "hotel 500k lusa", TransactionType.EXPENSE, 500_000L, catHiburan.id, expectedDate = today.plusDays(2)))

            // 4. Kamus Merek & Tempat (100+ entri representatif lintas kategori + dompet terkait)
            val makanBrands = listOf(
                "gofood" to walletGopay.id, "grabfood" to walletOvo.id, "shopeefood" to walletShopeePay.id,
                "starbucks" to null, "kopi kenangan" to null, "janji jiwa" to null, "fore" to null,
                "tomoro" to null, "tuku" to null, "chatime" to null, "mixue" to null, "haus" to null,
                "mcd" to null, "kfc" to null, "burger king" to null, "pizza hut" to null, "hokben" to null,
                "solaria" to null, "yoshinoya" to null, "marugame" to null, "pepper lunch" to null,
                "richeese" to null, "wingstop" to null, "jco" to null, "breadtalk" to null,
                "mako" to null, "holland bakery" to null, "roti o" to null, "bakmi gm" to null,
                "mie gacoan" to null, "upnormal" to null, "pagi sore" to null, "bebek kaleyo" to null,
                "warteg" to null, "angkringan" to null
            )
            makanBrands.forEachIndexed { idx, (brand, expectedW) ->
                add(SmartCase("Merek-Makan", "$brand ${(idx + 1) * 10}k", TransactionType.EXPENSE, ((idx + 1) * 10L) * 1_000L, catMakan.id, expectedW))
            }

            val transportBrands = listOf(
                "gojek" to walletGopay.id, "goride" to walletGopay.id, "gocar" to walletGopay.id,
                "grab" to walletOvo.id, "grabbike" to walletOvo.id, "grabcar" to walletOvo.id,
                "maxim" to null, "indrive" to null, "bluebird" to null, "krl" to null,
                "commuter line" to null, "kai" to null, "whoosh" to null, "mrt" to null,
                "lrt" to null, "transjakarta" to null, "damri" to null, "pertamina" to null,
                "shell" to null, "bp" to null, "vivo" to null, "pertalite" to null, "pertamax" to null,
                "garuda" to null, "citilink" to null, "lion air" to null, "planet ban" to null, "ahass" to null
            )
            transportBrands.forEachIndexed { idx, (brand, expectedW) ->
                add(SmartCase("Merek-Transport", "$brand ${(idx + 1) * 5}rb", TransactionType.EXPENSE, ((idx + 1) * 5L) * 1_000L, catTransport.id, expectedW))
            }

            val tagihanBrands = listOf(
                "pln" to null, "pdam" to null, "telkomsel" to null, "indosat" to null,
                "xl" to null, "axis" to null, "smartfren" to null, "indihome" to null,
                "biznet" to null, "firstmedia" to null, "myrepublic" to null, "cbn" to null,
                "bpjs" to null, "prudential" to null, "allianz" to null, "kredivo" to null,
                "akulaku" to null, "spaylater" to walletShopeePay.id, "samsat" to null, "chatgpt" to null
            )
            tagihanBrands.forEachIndexed { idx, (brand, expectedW) ->
                add(SmartCase("Merek-Tagihan", "$brand ${(idx + 2) * 20}k", TransactionType.EXPENSE, ((idx + 2) * 20L) * 1_000L, catTagihan.id, expectedW))
            }

            val belanjaBrands = listOf(
                "shopee" to walletShopeePay.id, "tokopedia" to null, "lazada" to null, "blibli" to null,
                "indomaret" to null, "alfamart" to null, "alfamidi" to null, "lawson" to null,
                "familymart" to null, "superindo" to null, "transmart" to null, "hypermart" to null,
                "ikea" to null, "informa" to null, "mr diy" to null, "miniso" to null,
                "uniqlo" to null, "zara" to null, "decathlon" to null, "erafone" to null,
                "ibox" to null, "sociolla" to null, "zalora" to null, "aeon" to null
            )
            belanjaBrands.forEachIndexed { idx, (brand, expectedW) ->
                add(SmartCase("Merek-Belanja", "$brand ${(idx + 1) * 25}k", TransactionType.EXPENSE, ((idx + 1) * 25L) * 1_000L, catBelanja.id, expectedW))
            }

            val hiburanBrands = listOf(
                "netflix" to null, "spotify" to null, "youtube premium" to null, "disney" to null,
                "vidio" to null, "viu" to null, "xxi" to null, "cgv" to null, "cinepolis" to null,
                "steam" to null, "playstation" to null, "codashop" to null, "unipin" to null,
                "timezone" to null, "dufan" to null, "traveloka" to null, "tiket.com" to null,
                "agoda" to null, "oyo" to null, "reddoorz" to null
            )
            hiburanBrands.forEachIndexed { idx, (brand, expectedW) ->
                add(SmartCase("Merek-Hiburan", "$brand ${(idx + 1) * 15}k", TransactionType.EXPENSE, ((idx + 1) * 15L) * 1_000L, catHiburan.id, expectedW))
            }

            val kesehatanBrands = listOf(
                "halodoc", "alodokter", "kimia farma", "k24", "century", "guardian",
                "watsons", "prodia", "siloam", "hermina", "mitra keluarga", "mayapada",
                "puskesmas", "optik melawai", "apotek"
            )
            kesehatanBrands.forEachIndexed { idx, brand ->
                add(SmartCase("Merek-Kesehatan", "$brand ${(idx + 1) * 30}k", TransactionType.EXPENSE, ((idx + 1) * 30L) * 1_000L, catKesehatan.id))
            }

            val pendidikanBrands = listOf(
                "ruangguru", "zenius", "udemy", "coursera", "dicoding", "duolingo",
                "gramedia", "periplus", "kinokuniya", "english first"
            )
            pendidikanBrands.forEachIndexed { idx, brand ->
                add(SmartCase("Merek-Pendidikan", "$brand ${(idx + 1) * 40}k", TransactionType.EXPENSE, ((idx + 1) * 40L) * 1_000L, catPendidikan.id))
            }

            // 5. Gaul & Typo ringan (25)
            add(SmartCase("GaulTypo", "ngopi 22k", TransactionType.EXPENSE, 22_000L, catMakan.id))
            add(SmartCase("GaulTypo", "jajan 10k", TransactionType.EXPENSE, 10_000L, catMakan.id))
            add(SmartCase("GaulTypo", "nongkrong 55k", TransactionType.EXPENSE, 55_000L, catMakan.id))
            add(SmartCase("GaulTypo", "ngecas listrik 50k", TransactionType.EXPENSE, 50_000L, catTagihan.id))
            add(SmartCase("GaulTypo", "topup game 20k", TransactionType.EXPENSE, 20_000L, catHiburan.id))
            add(SmartCase("GaulTypo", "nyewa motor 80k", TransactionType.EXPENSE, 80_000L, catTransport.id))
            add(SmartCase("GaulTypo", "indomart 30k", TransactionType.EXPENSE, 30_000L, catBelanja.id))
            add(SmartCase("GaulTypo", "alfamrt 25k", TransactionType.EXPENSE, 25_000L, catBelanja.id))
            add(SmartCase("GaulTypo", "starbuks 55k", TransactionType.EXPENSE, 55_000L, catMakan.id))
            add(SmartCase("GaulTypo", "tokopdia 100k", TransactionType.EXPENSE, 100_000L, catBelanja.id))
            add(SmartCase("GaulTypo", "transjakrta 3500", TransactionType.EXPENSE, 3_500L, catTransport.id))
            add(SmartCase("GaulTypo", "indihme 300k", TransactionType.EXPENSE, 300_000L, catTagihan.id))
            add(SmartCase("GaulTypo", "netflx 186k", TransactionType.EXPENSE, 186_000L, catHiburan.id))
            add(SmartCase("GaulTypo", "spotfy 55k", TransactionType.EXPENSE, 55_000L, catHiburan.id))
            add(SmartCase("GaulTypo", "pertamna 50k", TransactionType.EXPENSE, 50_000L, catTransport.id))
            add(SmartCase("GaulTypo", "telkomsle 100k", TransactionType.EXPENSE, 100_000L, catTagihan.id))
            add(SmartCase("GaulTypo", "ngemil 15k", TransactionType.EXPENSE, 15_000L, catMakan.id))
            add(SmartCase("GaulTypo", "ngafe 40k", TransactionType.EXPENSE, 40_000L, catMakan.id))
            add(SmartCase("GaulTypo", "ngebensin 30k", TransactionType.EXPENSE, 30_000L, catTransport.id))
            add(SmartCase("GaulTypo", "ngojol 18k", TransactionType.EXPENSE, 18_000L, catTransport.id))
            add(SmartCase("GaulTypo", "nyuci motor 20k", TransactionType.EXPENSE, 20_000L, catTransport.id))
            add(SmartCase("GaulTypo", "nyervis motor 120k", TransactionType.EXPENSE, 120_000L, catTransport.id))
            add(SmartCase("GaulTypo", "nyalon 75k", TransactionType.EXPENSE, 75_000L, catTransport.id))
            add(SmartCase("GaulTypo", "ngobat 35k", TransactionType.EXPENSE, 35_000L, catKesehatan.id))
            add(SmartCase("GaulTypo", "ngekos 800k", TransactionType.EXPENSE, 800_000L, catTagihan.id))

            // 6. Pemasukan & Transfer & Multi-entri (50+ kasus agar total >= 300)
            val incomeAndTransfer = listOf(
                SmartCase("PemasukanTransfer", "gaji bulanan 8jt bca", TransactionType.INCOME, 8_000_000L, catGaji.id, walletBca.id),
                SmartCase("PemasukanTransfer", "dapat bonus 2jt", TransactionType.INCOME, 2_000_000L, catBonus.id),
                SmartCase("PemasukanTransfer", "dapat thr 5jt bca", TransactionType.INCOME, 5_000_000L, catBonus.id, walletBca.id),
                SmartCase("PemasukanTransfer", "dapat angpao 200rb tunai", TransactionType.INCOME, 200_000L, catHadiah.id, walletTunai.id),
                SmartCase("PemasukanTransfer", "cashback shopee 15k", TransactionType.INCOME, 15_000L, catLainnyaInc.id, walletShopeePay.id),
                SmartCase("PemasukanTransfer", "refund tokopedia 75rb", TransactionType.INCOME, 75_000L, catLainnyaInc.id),
                SmartCase("PemasukanTransfer", "transfer masuk 1jt bca", TransactionType.INCOME, 1_000_000L, catLainnyaInc.id, walletBca.id),
                SmartCase("PemasukanTransfer", "pindah dari bca ke ovo 250rb", TransactionType.TRANSFER, 250_000L, null, walletBca.id, walletOvo.id),
                SmartCase("PemasukanTransfer", "kirim dari gopay ke bca 500k", TransactionType.TRANSFER, 500_000L, null, walletGopay.id, walletBca.id),
                SmartCase("PemasukanTransfer", "trf dari tunai ke bca 1jt", TransactionType.TRANSFER, 1_000_000L, null, walletTunai.id, walletBca.id)
            )
            addAll(incomeAndTransfer)

            // Tambahkan variasi kalimat harian sampai >= 305 kasus
            val extraDaily = listOf(
                "nasi padang 25k" to catMakan.id,
                "mie ayam 15k" to catMakan.id,
                "soto ayam 18k" to catMakan.id,
                "sate ayam 30k" to catMakan.id,
                "pecel lele 22k" to catMakan.id,
                "nasi goreng 20k" to catMakan.id,
                "bubur ayam 12k" to catMakan.id,
                "gado gado 16k" to catMakan.id,
                "martabak manis 35k" to catMakan.id,
                "pisang goreng 10k" to catMakan.id,
                "air galon 20k" to catMakan.id,
                "es jeruk 7k" to catMakan.id,
                "teh tarik 12k" to catMakan.id,
                "boba 25k" to catMakan.id,
                "dimsum 28k" to catMakan.id,
                "sushi 90k" to catMakan.id,
                "ramen 55k" to catMakan.id,
                "steak 120k" to catMakan.id,
                "kebab 20k" to catMakan.id,
                "seblak 15k" to catMakan.id,
                "batagor 12k" to catMakan.id,
                "siomay 15k" to catMakan.id,
                "tambal ban 15k" to catTransport.id,
                "ganti oli 65k" to catTransport.id,
                "cuci mobil 50k" to catTransport.id,
                "bayar tol 22k" to catTransport.id,
                "bayar parkir 5k" to catTransport.id,
                "isi pertalite 30k" to catTransport.id,
                "isi pertamax 50k" to catTransport.id,
                "tiket pesawat 900k" to catTransport.id,
                "tiket bus 45k" to catTransport.id,
                "sewa mobil 400k" to catTransport.id,
                "token listrik 100k" to catTagihan.id,
                "tagihan air 85k" to catTagihan.id,
                "bayar pdam 90k" to catTagihan.id,
                "paket data 75k" to catTagihan.id,
                "bayar bpjs 150k" to catTagihan.id,
                "cicilan motor 750k" to catTagihan.id,
                "sewa kos 900k" to catTagihan.id,
                "iuran bulanan 50k" to catTagihan.id,
                "beli baju 120k" to catBelanja.id,
                "beli sepatu 350k" to catBelanja.id,
                "beli celana 180k" to catBelanja.id,
                "beli kado 100k" to catBelanja.id,
                "belanja bulanan 600k" to catBelanja.id,
                "skincare 150k" to catBelanja.id,
                "sunscreen 85k" to catBelanja.id,
                "sabun 25k" to catBelanja.id,
                "sampo 35k" to catBelanja.id,
                "deterjen 40k" to catBelanja.id,
                "nonton bioskop 50k" to catHiburan.id,
                "tiket konser 500k" to catHiburan.id,
                "karaoke 120k" to catHiburan.id,
                "biliar 60k" to catHiburan.id,
                "gym 300k" to catHiburan.id,
                "staycation 450k" to catHiburan.id,
                "beli obat 45k" to catKesehatan.id,
                "beli vitamin 80k" to catKesehatan.id,
                "dokter gigi 250k" to catKesehatan.id,
                "cek darah 175k" to catKesehatan.id,
                "rumah sakit 400k" to catKesehatan.id,
                "masker 20k" to catKesehatan.id,
                "bayar spp 500k" to catPendidikan.id,
                "bayar ukt 3jt" to catPendidikan.id,
                "beli buku 95k" to catPendidikan.id,
                "alat tulis 30k" to catPendidikan.id,
                "kursus 250k" to catPendidikan.id,
                "les 200k" to catPendidikan.id
            )
            for ((phrase, catId) in extraDaily) {
                val expectedAmt = NumberParser.findAllNumbers(phrase).firstOrNull()?.value
                add(SmartCase("Harian", phrase, TransactionType.EXPENSE, expectedAmt, catId))
            }
        }

        assertTrue("Jumlah kasus tabel harus >= 300, aktual: ${cases.size}", cases.size >= 300)

        val context = ctx()
        // Warmup JIT
        repeat(20) { QuickEntryPipeline.parse("gofood bakso 20k kemarin", context) }

        val passByGroup = linkedMapOf<String, Int>()
        val totalByGroup = linkedMapOf<String, Int>()
        val failures = mutableListOf<String>()

        val startNs = System.nanoTime()
        for (c in cases) {
            totalByGroup[c.group] = (totalByGroup[c.group] ?: 0) + 1
            val res = QuickEntryPipeline.parse(c.input, context)
            val first = res.entries.firstOrNull()

            var ok = first != null && res.entries.size == c.expectedEntriesCount
            if (ok && first != null) {
                if (first.type != c.expectedType) ok = false
                if (first.amount != c.expectedAmount) ok = false
                if (first.categoryId != c.expectedCategoryId) ok = false
                if (c.expectedWalletId != null && first.walletId != c.expectedWalletId) ok = false
                if (c.expectedToWalletId != null && first.toWalletId != c.expectedToWalletId) ok = false
                if (c.expectedDate != null) {
                    val expectedMillis = c.expectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
                    if (first.dateMillis != expectedMillis) ok = false
                }
                if (c.expectedFlag != null && c.expectedFlag !in first.flags) ok = false
            }

            if (ok) {
                passByGroup[c.group] = (passByGroup[c.group] ?: 0) + 1
            } else {
                failures += "[${c.group}] '${c.input}' -> got type=${first?.type}, amt=${first?.amount}, cat=${first?.categoryId}, wallet=${first?.walletId}, flags=${first?.flags}"
            }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val avgMs = elapsedMs / cases.size

        for ((group, total) in totalByGroup) {
            val passed = passByGroup[group] ?: 0
            println("GROUP_PASS: $group = $passed/$total")
        }
        println("BENCHMARK: ${cases.size} kalimat dalam ${"%.2f".format(elapsedMs)} ms (rata-rata ${"%.3f".format(avgMs)} ms/kalimat)")

        assertTrue("Ada kasus gagal (${failures.size}):\n${failures.take(10).joinToString("\n")}", failures.isEmpty())
        assertTrue("Kinerja rata-rata harus < 20 ms/kalimat, aktual: $avgMs ms", avgMs < 20.0)
    }

    @Test
    fun debtIntent_parsesAllFourPatternsWithoutCreatingTransactionEntries() {
        val context = ctx()

        val r1 = QuickEntryPipeline.parse("pinjemin Budi 50rb", context)
        assertTrue(r1.entries.isEmpty())
        assertNotNull(r1.debtIntent)
        assertEquals(DebtIntentAction.CREATE, r1.debtIntent?.action)
        assertEquals(DebtDirection.OWE_ME, r1.debtIntent?.direction)
        assertEquals("Budi", r1.debtIntent?.personName)
        assertEquals(50_000L, r1.debtIntent?.amount)

        val r2 = QuickEntryPipeline.parse("utang ke Ani 100rb", context)
        assertTrue(r2.entries.isEmpty())
        assertEquals(DebtIntentAction.CREATE, r2.debtIntent?.action)
        assertEquals(DebtDirection.I_OWE, r2.debtIntent?.direction)
        assertEquals("Ani", r2.debtIntent?.personName)
        assertEquals(100_000L, r2.debtIntent?.amount)

        val r3 = QuickEntryPipeline.parse("bayar utang ke Ani 50rb", context)
        assertTrue(r3.entries.isEmpty())
        assertEquals(DebtIntentAction.PAYMENT, r3.debtIntent?.action)
        assertEquals(DebtDirection.I_OWE, r3.debtIntent?.direction)
        assertEquals("Ani", r3.debtIntent?.personName)
        assertEquals(50_000L, r3.debtIntent?.amount)

        val r4 = QuickEntryPipeline.parse("Budi bayar 20rb", context)
        assertTrue(r4.entries.isEmpty())
        assertEquals(DebtIntentAction.PAYMENT, r4.debtIntent?.action)
        assertEquals(DebtDirection.OWE_ME, r4.debtIntent?.direction)
        assertEquals("Budi", r4.debtIntent?.personName)
        assertEquals(20_000L, r4.debtIntent?.amount)
    }

    @Test
    fun personalLearning_suggestsAmountAndWalletAndReasons() {
        val historyTxs = listOf(
            TransactionEntity(1L, 18_000L, TransactionType.EXPENSE, catMakan.id, walletGopay.id, null, nowMillis, "Kopi", nowMillis),
            TransactionEntity(2L, 18_000L, TransactionType.EXPENSE, catMakan.id, walletGopay.id, null, nowMillis, "Kopi susu", nowMillis)
        )
        val context = ctx().copy(
            userCorrections = mapOf("kopi" to "Makan"),
            walletCorrections = mapOf("kopi" to "GoPay"),
            learnedAmountMap = mapOf("kopi" to 18_000L),
            historyAmountMap = CategoryResolver.buildHistoryAmountMap(historyTxs)
        )

        val r = QuickEntryPipeline.parse("kopi", context)
        val entry = r.entries.first()
        assertNull(entry.amount)
        assertEquals(18_000L, entry.suggestedAmount)
        assertEquals("Rp18.000 seperti biasa", entry.suggestedAmountReason)
        assertEquals(walletGopay.id, entry.walletId)
        assertTrue(entry.reasons.any { it.contains("terakhir kali kamu pilih Makan") })
        assertTrue(entry.reasons.any { it.contains("Rp18.000 seperti biasa") })
    }

    @Test
    fun ambiguity_returnsUpTo3CandidatesWithScoresForCategoryWalletAndUnitM() {
        val context = ctx().copy(
            walletCorrections = mapOf("bakso" to "OVO"),
            historyWalletMap = mapOf("bakso" to mapOf("BCA" to 3, "Tunai" to 1))
        )
        val r = QuickEntryPipeline.parse("bakso 1m gopay", context)
        val entry = r.entries.first()
        assertTrue(QuickEntryFlag.AMBIGUOUS_M in entry.flags)
        assertEquals(2, entry.amountUnitCandidates.size)
        assertEquals(1_000_000L, entry.amountUnitCandidates[0].amount)
        assertEquals(1_000_000_000L, entry.amountUnitCandidates[1].amount)
        assertTrue(entry.walletCandidates.size in 1..3)
        assertEquals(walletGopay.id, entry.walletCandidates.first().walletId)
        assertTrue(entry.categoryCandidates.size in 1..3)
        assertTrue(entry.reasons.any { it.contains("bakso: Makan (kamus)") })
        assertTrue(entry.reasons.any { it.contains("gopay: dompet GoPay (nama dompet)") })
    }
}
