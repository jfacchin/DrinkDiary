package com.example.drinkdiary.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// the app's local database, saved on the phone as drink_diary.db.
// bump the version and add a migration whenever the Drink fields change
@Database(entities = [Drink::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class DrinkDatabase : RoomDatabase() {

    // room writes the code for this, we just ask for it
    abstract fun drinkDao(): DrinkDao

    companion object {
        // only one copy of the database for the whole app
        @Volatile
        private var instance: DrinkDatabase? = null

        // version 2 removed the unused gps columns (latitude, longitude).
        // older phones can't drop a column, so this copies every drink into a new
        // table without them. saved drinks are kept
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drinks_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `type` TEXT NOT NULL, `cafe` TEXT NOT NULL, " +
                        "`price` REAL NOT NULL, `rating` INTEGER NOT NULL, " +
                        "`wouldOrderAgain` INTEGER NOT NULL, `notes` TEXT NOT NULL, " +
                        "`photoUri` TEXT, `allergens` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `drinks_new` (id, name, type, cafe, price, rating, " +
                        "wouldOrderAgain, notes, photoUri, allergens, createdAt) " +
                        "SELECT id, name, type, cafe, price, rating, " +
                        "wouldOrderAgain, notes, photoUri, allergens, createdAt FROM `drinks`"
                )
                db.execSQL("DROP TABLE `drinks`")
                db.execSQL("ALTER TABLE `drinks_new` RENAME TO `drinks`")
            }
        }

        // opens the database the first time it's needed, then hands back the same copy
        fun getDatabase(context: Context): DrinkDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DrinkDatabase::class.java,
                    "drink_diary.db"
                ).addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
