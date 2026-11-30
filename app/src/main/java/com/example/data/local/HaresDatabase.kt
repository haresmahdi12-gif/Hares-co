package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

object SyncState {
    const val PENDING_UPSERT = "PENDING_UPSERT"
    const val PENDING_DELETE = "PENDING_DELETE"
    const val SYNCED = "SYNCED"
}

enum class UserRole {
    MAIN_ADMIN,
    CO_ADMIN,
    USER;

    val canManageUsers: Boolean
        get() = this == MAIN_ADMIN || this == CO_ADMIN

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

@Entity(tableName = "staff_users")
data class StaffUserEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val workspaceName: String = "",
    val username: String,
    val displayName: String,
    val passwordSalt: String,
    val passwordHash: String,
    val role: String,
    val active: Boolean,
    val createdBy: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    val safeRole: UserRole get() = UserRole.fromRaw(role)
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val name: String,
    val phone: String,
    val accountNumber: String,
    val category: String,
    val currency: String,
    val note: String,
    val priorBalance: Double = 0.0,
    val totalDebit: Double,
    val totalCredit: Double,
    val transactionCount: Long,
    val archived: Boolean,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "bank_cards")
data class BankCardEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val senderAccountId: String,
    val senderName: String,
    val cardHolderName: String,
    val cardNumber: String,
    val bankName: String,
    val requiredAmount: Double,
    val currency: String,
    val localImagePath: String,
    val note: String,
    val registrationDateMillis: Long,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val accountId: String,
    val accountName: String,
    val type: String,
    val txCategory: String = "CURRENCY",
    val amount: Double,
    val currency: String,
    val note: String,
    val entryDateMillis: Long,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val goodsName: String = "",
    val goodsUnit: String = "",
    val goodsQuantity: Double = 0.0,
    val goodsUnitPrice: Double = 0.0,
    val fxGroupId: String = "",
    val fxCounterCurrency: String = "",
    val fxRate: Double = 0.0,
    val fxCounterAmount: Double = 0.0
)

@Entity(tableName = "vouchers")
data class VoucherEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val accountId: String,
    val accountName: String,
    val depositorAccountId: String = "",
    val depositorName: String,
    val bankCardId: String = "",
    val cardHolderName: String = "",
    val bankTag: String,
    val receiptCode: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val currency: String,
    val status: String,
    val note: String,
    val localImagePath: String,
    val entryDateMillis: Long,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val workspaceId: String = "ws_main",
    val invoiceNumber: String,
    val accountId: String,
    val accountName: String,
    val invoiceType: String,
    val itemsJson: String,
    val subtotal: Double,
    val discount: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val currency: String,
    val note: String,
    val entryDateMillis: Long,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface StaffUserDao {
    @Query("SELECT * FROM staff_users ORDER BY createdAtMillis ASC")
    fun observeAllUsers(): Flow<List<StaffUserEntity>>

    @Query("SELECT * FROM staff_users WHERE workspaceId = :workspaceId ORDER BY createdAtMillis ASC")
    fun observeUsersForWorkspace(workspaceId: String): Flow<List<StaffUserEntity>>

    @Query("SELECT COUNT(*) FROM staff_users")
    fun observeUserCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM staff_users")
    suspend fun getUserCount(): Int

    @Query("SELECT COUNT(*) FROM staff_users WHERE role = 'MAIN_ADMIN'")
    fun observeMainAdminCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM staff_users WHERE role = 'MAIN_ADMIN'")
    suspend fun getMainAdminCount(): Int

    @Query("SELECT * FROM staff_users ORDER BY createdAtMillis ASC")
    suspend fun getAllUsersOnce(): List<StaffUserEntity>

    @Query("SELECT * FROM staff_users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): StaffUserEntity?

    @Query("SELECT * FROM staff_users WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): StaffUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: StaffUserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<StaffUserEntity>)

    @Query("DELETE FROM staff_users WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE workspaceId = :workspaceId AND syncState != 'PENDING_DELETE' ORDER BY name COLLATE NOCASE ASC")
    fun observeActiveAccounts(workspaceId: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllRaw(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE workspaceId = :workspaceId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(workspaceId: String): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE workspaceId = :workspaceId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(workspaceId: String): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}

@Dao
interface BankCardDao {
    @Query("SELECT * FROM bank_cards WHERE workspaceId = :workspaceId AND syncState != 'PENDING_DELETE' ORDER BY registrationDateMillis DESC, createdAtMillis DESC")
    fun observeAllBankCards(workspaceId: String): Flow<List<BankCardEntity>>

    @Query("SELECT * FROM bank_cards WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BankCardEntity?

    @Query("SELECT * FROM bank_cards WHERE workspaceId = :workspaceId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(workspaceId: String): List<BankCardEntity>

    @Query("SELECT * FROM bank_cards WHERE workspaceId = :workspaceId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(workspaceId: String): List<BankCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: BankCardEntity)

    @Query("DELETE FROM bank_cards WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId AND syncState != 'PENDING_DELETE' ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    fun observeAllTransactions(workspaceId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE accountId = :accountId AND syncState != 'PENDING_DELETE'")
    suspend fun getByAccountId(accountId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE fxGroupId = :fxGroupId AND fxGroupId != '' AND syncState != 'PENDING_DELETE'")
    suspend fun findByFxGroupId(fxGroupId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(workspaceId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(workspaceId: String): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}

@Dao
interface VoucherDao {
    @Query("SELECT * FROM vouchers WHERE workspaceId = :workspaceId AND syncState != 'PENDING_DELETE' ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    fun observeAllVouchers(workspaceId: String): Flow<List<VoucherEntity>>

    @Query("SELECT * FROM vouchers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VoucherEntity?

    @Query("SELECT * FROM vouchers WHERE workspaceId = :workspaceId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(workspaceId: String): List<VoucherEntity>

    @Query("SELECT * FROM vouchers WHERE workspaceId = :workspaceId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(workspaceId: String): List<VoucherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(voucher: VoucherEntity)

    @Query("DELETE FROM vouchers WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices WHERE workspaceId = :workspaceId AND syncState != 'PENDING_DELETE' ORDER BY entryDateMillis DESC, createdAtMillis DESC")
    fun observeAllInvoices(workspaceId: String): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE workspaceId = :workspaceId AND syncState = 'PENDING_UPSERT'")
    suspend fun getPendingUpserts(workspaceId: String): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE workspaceId = :workspaceId AND syncState = 'PENDING_DELETE'")
    suspend fun getPendingDeletes(workspaceId: String): List<InvoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}

@Database(
    entities = [
        StaffUserEntity::class,
        AccountEntity::class,
        BankCardEntity::class,
        TransactionEntity::class,
        VoucherEntity::class,
        InvoiceEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class HaresDatabase : RoomDatabase() {
    abstract fun staffUserDao(): StaffUserDao
    abstract fun accountDao(): AccountDao
    abstract fun bankCardDao(): BankCardDao
    abstract fun transactionDao(): TransactionDao
    abstract fun voucherDao(): VoucherDao
    abstract fun invoiceDao(): InvoiceDao

    companion object {
        @Volatile
        private var INSTANCE: HaresDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `invoices` (
                        `id` TEXT NOT NULL,
                        `invoiceNumber` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `invoiceType` TEXT NOT NULL,
                        `itemsJson` TEXT NOT NULL,
                        `subtotal` REAL NOT NULL,
                        `discount` REAL NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `paidAmount` REAL NOT NULL,
                        `currency` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `entryDateMillis` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `priorBalance` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `txCategory` TEXT NOT NULL DEFAULT 'CURRENCY'")
                db.execSQL("ALTER TABLE `vouchers` ADD COLUMN `depositorAccountId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vouchers` ADD COLUMN `bankCardId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vouchers` ADD COLUMN `cardHolderName` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `bank_cards` (
                        `id` TEXT NOT NULL,
                        `senderAccountId` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `cardHolderName` TEXT NOT NULL,
                        `cardNumber` TEXT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `requiredAmount` REAL NOT NULL,
                        `currency` TEXT NOT NULL,
                        `localImagePath` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `registrationDateMillis` INTEGER NOT NULL,
                        `syncState` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `staff_users` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")
                db.execSQL("ALTER TABLE `staff_users` ADD COLUMN `workspaceName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `accounts` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")
                db.execSQL("ALTER TABLE `bank_cards` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `goodsName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `goodsUnit` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `goodsQuantity` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `goodsUnitPrice` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxGroupId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxCounterCurrency` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxRate` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `fxCounterAmount` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `vouchers` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT 'ws_main'")

                // Convert legacy single-currency priorBalance on accounts into explicit per-currency [OPENING] transactions
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `transactions` (
                        `id`, `workspaceId`, `accountId`, `accountName`, `type`, `txCategory`,
                        `amount`, `currency`, `note`, `entryDateMillis`, `syncState`,
                        `createdAtMillis`, `updatedAtMillis`,
                        `goodsName`, `goodsUnit`, `goodsQuantity`, `goodsUnitPrice`,
                        `fxGroupId`, `fxCounterCurrency`, `fxRate`, `fxCounterAmount`
                    )
                    SELECT
                        'tx_open_' || `id`,
                        `workspaceId`,
                        `id`,
                        `name`,
                        CASE WHEN `priorBalance` >= 0 THEN 'DEBIT' ELSE 'CREDIT' END,
                        'CURRENCY',
                        ABS(`priorBalance`),
                        `currency`,
                        CASE WHEN `note` != '' THEN '[OPENING] ' || `note` ELSE '[OPENING]' END,
                        `createdAtMillis`,
                        'PENDING_UPSERT',
                        `createdAtMillis`,
                        `updatedAtMillis`,
                        '', '', 0.0, 0.0,
                        '', '', 0.0, 0.0
                    FROM `accounts`
                    WHERE ABS(`priorBalance`) > 0.005 AND `syncState` != 'PENDING_DELETE'
                    """.trimIndent()
                )
                db.execSQL("UPDATE `accounts` SET `priorBalance` = 0.0 WHERE ABS(`priorBalance`) > 0.005")
            }
        }

        fun getInstance(context: Context): HaresDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HaresDatabase::class.java,
                    "hares_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
