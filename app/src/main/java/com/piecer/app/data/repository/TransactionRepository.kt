package com.piecer.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.piecer.app.data.local.PiecerDatabase
import com.piecer.app.data.local.dao.CategoryTotal
import com.piecer.app.data.local.dao.PeriodSummary
import com.piecer.app.data.local.dao.PieceDao
import com.piecer.app.data.local.dao.RecurringDao
import com.piecer.app.data.local.dao.TransactionDao
import com.piecer.app.data.local.entity.TransactionEntity
import com.piecer.app.data.local.entity.TransactionType
import com.piecer.app.widget.PiecerWidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface TransactionRepository {
    fun observeAll(): Flow<List<TransactionEntity>>
    fun observeById(id: Long): Flow<TransactionEntity?>
    fun observeByDateRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>
    fun observeTotalByTypeAndDateRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Long>
    fun observePeriodSummary(startMillis: Long, endMillis: Long): Flow<PeriodSummary>
    fun observeTotalByCategory(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CategoryTotal>>
    suspend fun insert(transaction: TransactionEntity): Long
    suspend fun update(transaction: TransactionEntity)
    suspend fun delete(transaction: TransactionEntity)
    suspend fun deleteById(id: Long)
    suspend fun undoSavedTransactions(transactionIds: List<Long>, recurringId: Long? = null)
}

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val database: PiecerDatabase,
    private val transactionDao: TransactionDao,
    private val pieceDao: PieceDao,
    private val recurringDao: RecurringDao,
    @ApplicationContext private val context: Context
) : TransactionRepository {
    override fun observeAll(): Flow<List<TransactionEntity>> = transactionDao.observeAll()

    override fun observeById(id: Long): Flow<TransactionEntity?> = transactionDao.observeById(id)

    override fun observeByDateRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionEntity>> = transactionDao.observeByDateRange(startMillis, endMillis)

    override fun observeTotalByTypeAndDateRange(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<Long> = transactionDao.observeTotalByTypeAndDateRange(type, startMillis, endMillis)

    override fun observePeriodSummary(startMillis: Long, endMillis: Long): Flow<PeriodSummary> =
        transactionDao.observePeriodSummary(startMillis, endMillis)

    override fun observeTotalByCategory(
        type: TransactionType,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CategoryTotal>> = transactionDao.observeTotalByCategory(type, startMillis, endMillis)

    override suspend fun insert(transaction: TransactionEntity): Long {
        val id = transactionDao.insert(transaction)
        PiecerWidgetUpdater.updateAllWidgets(context)
        return id
    }

    override suspend fun update(transaction: TransactionEntity) {
        transactionDao.update(transaction)
        PiecerWidgetUpdater.updateAllWidgets(context)
    }

    override suspend fun delete(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
        PiecerWidgetUpdater.updateAllWidgets(context)
    }

    override suspend fun deleteById(id: Long) {
        transactionDao.deleteById(id)
        PiecerWidgetUpdater.updateAllWidgets(context)
    }

    override suspend fun undoSavedTransactions(transactionIds: List<Long>, recurringId: Long?) {
        if (transactionIds.isEmpty() && recurringId == null) return
        database.withTransaction {
            transactionIds.forEach { txId ->
                pieceDao.deleteAllocationsByTransactionId(txId)
                transactionDao.deleteById(txId)
            }
            if (recurringId != null) {
                recurringDao.deleteById(recurringId)
            }
        }
        PiecerWidgetUpdater.updateAllWidgets(context)
    }
}
