package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. AppConfig Entity
@Entity(tableName = "admin_config")
data class AdminConfig(
    @PrimaryKey val id: String = "config",
    val baseUsdtRate: Double = 4600.0,
    val thresholdUsdtAmount: Double = 50.0,
    val lowCoursUsdtRate: Double = 4500.0, // Discounted rate for high amounts
    val minAmount: Double = 10.0,
    val maxAmount: Double = 2000.0,
    val limitWarningAmount: Double = 500.0,
    val whatsappNumber: String = "+261348912345",
    val availableDevises: String = "USDT,BTC,ETH,BNB",
    val availableWallets: String = "TRC20,ERC20,BEP20",
    val adminMobileMoneyAccounts: String = "Mvola - EAGLE FANEVA (034 56 789 12); Orange Money - EAGLE FANEVA (032 65 432 10); Airtel Money - EAGLE FANEVA (033 98 765 43)",
    val adminCryptoAddresses: String = "USDT (TRC20): TXqEAGLEFANEVA99xxYYzz112233; USDT (ERC20): 0xEA9fE123f456789123456789BCdf1D; BTC: 1EAGLEFANEVA1111222233334444"
)

// 2. TransactionRecord Entity
@Entity(tableName = "transaction_records")
data class TransactionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionType: String, // "DEPOT" or "RETRAIT"
    val clientName: String,
    val clientPhone: String,
    val clientEmail: String,
    val currency: String,
    val network: String,
    val amountCrypto: Double,
    val amountMga: Double,
    val clientWalletAddress: String, // Client wallet to receive (for DEPOT), empty for RETRAIT
    val adminPayoutNumberUsed: String, // Which admin number/account the client utilized
    val clientPhoneRegisteredInBot: String, // Client phone number for payment
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val timestamp: Long = System.currentTimeMillis(),
    val proofImagePath: String? = null // Mock or local path of uploaded screenshot proof
)

// 3. RegisteredNumber Entity (Client can save multiple payment phone numbers)
@Entity(tableName = "registered_numbers")
data class RegisteredNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val activationCode: String,
    val isActivated: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

// 4. DAOs
@Dao
interface AdminConfigDao {
    @Query("SELECT * FROM admin_config WHERE id = 'config' LIMIT 1")
    fun getConfigFlow(): Flow<AdminConfig?>

    @Query("SELECT * FROM admin_config WHERE id = 'config' LIMIT 1")
    suspend fun getConfig(): AdminConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateConfig(config: AdminConfig)
}

@Dao
interface TransactionRecordDao {
    @Query("SELECT * FROM transaction_records ORDER BY timestamp DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionRecord): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionRecord)

    @Query("DELETE FROM transaction_records WHERE id = :id")
    suspend fun deleteTransaction(id: Long)
}

@Dao
interface RegisteredNumberDao {
    @Query("SELECT * FROM registered_numbers ORDER BY timestamp DESC")
    fun getRegisteredNumbersFlow(): Flow<List<RegisteredNumber>>

    @Query("SELECT * FROM registered_numbers WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): RegisteredNumber?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNumber(number: RegisteredNumber): Long

    @Update
    suspend fun updateNumber(number: RegisteredNumber)
}

// 5. Database Class
@Database(
    entities = [AdminConfig::class, TransactionRecord::class, RegisteredNumber::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun adminConfigDao(): AdminConfigDao
    abstract fun transactionRecordDao(): TransactionRecordDao
    abstract fun registeredNumberDao(): RegisteredNumberDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "eagle_faneva_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
