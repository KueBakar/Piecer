package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.DebtDirection
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.data.local.entity.WalletEntity
import java.time.ZoneId

enum class QuickEntryFlag {
    AMBIGUOUS_M,
    LARGE_AMOUNT,
    NO_AMOUNT,
    NO_CATEGORY,
    MULTI_AMOUNT_AMBIGUOUS
}

enum class CategoryMatchSource {
    USER_CORRECTION,
    HISTORY,
    BUILTIN_PHRASE,
    BUILTIN_KEYWORD,
    DIRECT_NAME,
    FUZZY_NAME
}

enum class WalletMatchSource {
    DIRECT_NAME,
    ALIAS,
    BRAND_SUGGESTION,
    LEARNED_PREFERENCE,
    HISTORY,
    FUZZY_NAME,
    LAST_USED
}

data class CategoryCandidate(
    val categoryId: Long,
    val categoryName: String,
    val score: Float,
    val source: CategoryMatchSource,
    val reason: String = ""
)

data class WalletCandidate(
    val walletId: Long,
    val walletName: String,
    val score: Float,
    val source: WalletMatchSource,
    val reason: String = ""
)

data class AmountUnitCandidate(
    val unitLabel: String,
    val multiplier: Long,
    val amount: Long,
    val score: Float
)

enum class DebtIntentAction {
    CREATE,
    PAYMENT
}

data class DebtIntent(
    val action: DebtIntentAction,
    val direction: DebtDirection,
    val personName: String,
    val amount: Long?,
    val walletId: Long? = null,
    val walletName: String? = null,
    val dateMillis: Long? = null,
    val note: String = "",
    val reasons: List<String> = emptyList()
)

data class ParsedEntry(
    val amount: Long?,
    val type: TransactionType,
    val categoryCandidates: List<CategoryCandidate>,
    val categoryId: Long?,
    val walletId: Long?,
    val toWalletId: Long?,
    val walletName: String?,
    val toWalletName: String?,
    val dateMillis: Long?,
    val note: String,
    val confidence: Float,
    val flags: Set<QuickEntryFlag>,
    val walletCandidates: List<WalletCandidate> = emptyList(),
    val amountUnitCandidates: List<AmountUnitCandidate> = emptyList(),
    val suggestedAmount: Long? = null,
    val suggestedAmountReason: String? = null,
    val reasons: List<String> = emptyList()
)

data class QuickEntryParseResult(
    val entries: List<ParsedEntry>,
    val normalizedText: String,
    val debtIntent: DebtIntent? = null
)

data class QuickEntryContext(
    val categories: List<CategoryEntity> = emptyList(),
    val wallets: List<WalletEntity> = emptyList(),
    val lastUsedWalletId: Long? = null,
    val userCorrections: Map<String, String> = emptyMap(),
    val historyKeywordMap: Map<String, Map<String, Int>> = emptyMap(),
    val walletCorrections: Map<String, String> = emptyMap(),
    val historyWalletMap: Map<String, Map<String, Int>> = emptyMap(),
    val learnedAmountMap: Map<String, Long> = emptyMap(),
    val historyAmountMap: Map<String, Long> = emptyMap(),
    val learningEnabled: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val zoneId: ZoneId = ZoneId.systemDefault()
)
