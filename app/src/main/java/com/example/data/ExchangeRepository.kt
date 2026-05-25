package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class ExchangeRepository(private val database: AppDatabase) {

    private val configDao = database.adminConfigDao()
    private val transactionDao = database.transactionRecordDao()
    private val registeredNumberDao = database.registeredNumberDao()

    // 1. Config Flows & Commands
    val adminConfigFlow: Flow<AdminConfig> = configDao.getConfigFlow()
        .map { existing ->
            existing ?: AdminConfig()
        }

    suspend fun getOrInitializeConfig(): AdminConfig {
        val current = configDao.getConfig()
        return if (current == null) {
            val defaultVal = AdminConfig()
            configDao.updateConfig(defaultVal)
            defaultVal
        } else {
            current
        }
    }

    suspend fun saveConfig(config: AdminConfig) {
        configDao.updateConfig(config)
    }

    // 2. Transaction Flow & Commands
    val allTransactions: Flow<List<TransactionRecord>> = transactionDao.getAllTransactionsFlow()

    suspend fun createTransaction(transaction: TransactionRecord): Long {
        return transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionRecord) {
        transactionDao.updateTransaction(transaction)
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteTransaction(id)
    }

    // 3. Registered Number flow & commands
    val allRegisteredNumbers: Flow<List<RegisteredNumber>> = registeredNumberDao.getRegisteredNumbersFlow()

    suspend fun getRegisteredNumberByPhone(phone: String): RegisteredNumber? {
        return registeredNumberDao.getByPhone(phone)
    }

    suspend fun registerNumber(number: RegisteredNumber): Long {
        return registeredNumberDao.insertNumber(number)
    }

    suspend fun updateRegisteredNumber(number: RegisteredNumber) {
        registeredNumberDao.updateNumber(number)
    }
}
