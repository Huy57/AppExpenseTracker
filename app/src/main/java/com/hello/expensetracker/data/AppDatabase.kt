package com.hello.expensetracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Expense::class, Category::class, RecurringExpense::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun categoryDao(): CategoryDao
    abstract fun recurringExpenseDao(): RecurringExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        iconName TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        isDefault INTEGER NOT NULL DEFAULT 0,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                """)
                db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Food', 'Home', '#4285F4', 1, 0)")
                db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Transport', 'Place', '#EA4335', 1, 1)")
                db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Shopping', 'ShoppingCart', '#FBBC04', 1, 2)")
                db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Bills', 'Notifications', '#34A853', 1, 3)")
                db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Others', 'List', '#9334E6', 1, 4)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS recurring_expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        amount REAL NOT NULL,
                        category TEXT NOT NULL,
                        note TEXT NOT NULL DEFAULT '',
                        frequency TEXT NOT NULL,
                        nextDate TEXT NOT NULL,
                        isActive INTEGER NOT NULL DEFAULT 1
                    )
                """)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE expenses ADD COLUMN receiptImagePath TEXT DEFAULT NULL")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Food', 'Home', '#4285F4', 1, 0)")
                            db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Transport', 'Place', '#EA4335', 1, 1)")
                            db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Shopping', 'ShoppingCart', '#FBBC04', 1, 2)")
                            db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Bills', 'Notifications', '#34A853', 1, 3)")
                            db.execSQL("INSERT INTO categories (name, iconName, colorHex, isDefault, sortOrder) VALUES ('Others', 'List', '#9334E6', 1, 4)")
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
