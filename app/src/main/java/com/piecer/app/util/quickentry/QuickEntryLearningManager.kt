package com.piecer.app.util.quickentry

import com.piecer.app.data.local.entity.CategoryEntity
import com.piecer.app.data.local.entity.WalletEntity
import com.piecer.app.data.preferences.SettingsRepository
import com.piecer.app.data.repository.CategoryRepository
import com.piecer.app.data.repository.TransactionRepository
import com.piecer.app.data.repository.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuickEntryLearningManager @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val walletRepository: WalletRepository,
    private val settingsRepository: SettingsRepository
) {
    @Volatile
    var historyKeywordMap: Map<String, Map<String, Int>> = emptyMap()
        private set

    @Volatile
    var historyWalletMap: Map<String, Map<String, Int>> = emptyMap()
        private set

    @Volatile
    var historyAmountMap: Map<String, Long> = emptyMap()
        private set

    @Volatile
    var historySuggestions: List<QuickEntryHistorySuggestion> = emptyList()
        private set

    @Volatile
    private var initialized = false

    suspend fun ensureInitialized() {
        if (initialized) return
        refreshHistoryIndex()
        initialized = true
    }

    suspend fun refreshHistoryIndex() {
        val settings = settingsRepository.getSettings()
        if (!settings.quickEntryLearningEnabled) {
            historyKeywordMap = emptyMap()
            historyWalletMap = emptyMap()
            historyAmountMap = emptyMap()
            historySuggestions = emptyList()
            return
        }
        val transactions = transactionRepository.observeAll().first()
        val categories = categoryRepository.observeAll().first()
        val wallets = walletRepository.observeAll().first()
        withContext(Dispatchers.Default) {
            val catsById = categories.associateBy { it.id }
            val walletsById = wallets.associateBy { it.id }
            historyKeywordMap = CategoryResolver.buildHistoryKeywordMap(transactions, catsById)
            historyWalletMap = CategoryResolver.buildHistoryWalletMap(transactions, walletsById)
            historyAmountMap = CategoryResolver.buildHistoryAmountMap(transactions)
            historySuggestions = QuickEntrySuggestionMatcher.buildFromTransactions(
                transactions = transactions,
                categoriesById = catsById,
                walletsById = walletsById
            )
        }
    }

    suspend fun learnFromSave(
        note: String,
        chosenCategoryId: Long?,
        predictedCategoryId: Long?,
        categories: List<CategoryEntity>,
        walletId: Long?,
        wallets: List<WalletEntity> = emptyList(),
        amount: Long? = null
    ) {
        if (walletId != null) {
            settingsRepository.setLastUsedWalletId(walletId)
        }
        val settings = settingsRepository.getSettings()
        if (!settings.quickEntryLearningEnabled) return

        val keyword = if (note.isNotBlank()) CategoryResolver.extractPrimaryNoteKeyword(note) else ""
        if (chosenCategoryId != null && chosenCategoryId != predictedCategoryId && keyword.isNotEmpty()) {
            val chosenCat = categories.firstOrNull { it.id == chosenCategoryId }
            if (chosenCat != null) {
                settingsRepository.saveQuickEntryCorrection(keyword, chosenCat.name)
            }
        }
        if (walletId != null && keyword.isNotEmpty()) {
            val chosenWallet = wallets.firstOrNull { it.id == walletId }
            if (chosenWallet != null) {
                settingsRepository.saveQuickEntryWalletPreference(keyword, chosenWallet.name)
            }
        }
        if (amount != null && amount > 0L && keyword.isNotEmpty()) {
            settingsRepository.saveQuickEntryAmountPreference(keyword, amount)
        }
        refreshHistoryIndex()
    }

    suspend fun resetLearning() {
        settingsRepository.clearQuickEntryCorrections()
        historyKeywordMap = emptyMap()
        historyWalletMap = emptyMap()
        historyAmountMap = emptyMap()
        historySuggestions = emptyList()
    }
}
