package com.pingo.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

object PingoDatabaseFactory {
    fun create(context: Context, keyProvider: DatabaseKeyProvider): PingoDatabase = build(context, PingoDatabase.NAME) {
        keyProvider.loadOrCreate()
    }

    internal fun create(context: Context, name: String, passphrase: ByteArray): PingoDatabase = build(context, name) { passphrase }

    private fun build(context: Context, name: String, passphraseProvider: () -> ByteArray): PingoDatabase =
        Room.databaseBuilder(context, PingoDatabase::class.java, name)
            .openHelperFactory(LazySqlCipherFactory(passphraseProvider))
            .addMigrations(
                PingoMigrations.MIGRACAO_1_2,
                PingoMigrations.MIGRACAO_2_3,
                PingoMigrations.MIGRACAO_3_4,
                PingoMigrations.MIGRACAO_4_5,
                PingoMigrations.MIGRACAO_5_6,
                PingoMigrations.MIGRACAO_6_7,
                PingoMigrations.MIGRACAO_7_8,
            )
            .addCallback(ForeignKeysCallback)
            .build()

    private class LazySqlCipherFactory(private val passphraseProvider: () -> ByteArray) : SupportSQLiteOpenHelper.Factory {
        private val delegate: SupportOpenHelperFactory by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            System.loadLibrary("sqlcipher")
            SupportOpenHelperFactory(passphraseProvider())
        }

        override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper = delegate.create(configuration)
    }

    private object ForeignKeysCallback : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            db.setForeignKeyConstraintsEnabled(true)
        }
    }
}
