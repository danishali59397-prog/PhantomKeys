package com.phantom.keys.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ClipboardEntry::class,
        VaultEntry::class,
        TextExpander::class,
        UserWord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PhantomDatabase : RoomDatabase() {
    abstract fun phantomDao(): PhantomDao

    companion object {
        @Volatile
        private var INSTANCE: PhantomDatabase? = null

        fun getInstance(context: Context): PhantomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): PhantomDatabase {
            return Room.databaseBuilder(
                context,
                PhantomDatabase::class.java,
                "phantom_keys_local.db"
            )
                .addCallback(SeedCallback(context))
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }

        private class SeedCallback(private val context: Context) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    val dao = getInstance(context).phantomDao()
                    val defaults = listOf(
                        TextExpander(trigger = "/brb", expansion = "Be right back", description = "Quick away reply"),
                        TextExpander(trigger = "/omw", expansion = "On my way!", description = "Transit shorthand"),
                        TextExpander(trigger = "/ty", expansion = "Thank you so much!", description = "Polite appreciation"),
                        TextExpander(trigger = "/salam", expansion = "Assalam o Alaikum!", description = "Roman Urdu greeting"),
                        TextExpander(trigger = "/shrug", expansion = "¯\\_(ツ)_/¯", description = "Classic shrug")
                    )
                    defaults.forEach { dao.upsertExpander(it) }
                }
            }
        }
    }
}
