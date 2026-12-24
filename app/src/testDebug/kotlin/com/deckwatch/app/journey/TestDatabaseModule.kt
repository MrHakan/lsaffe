package com.deckwatch.app.journey

import android.content.Context
import com.deckwatch.core.database.DeckWatchDatabase
import com.deckwatch.core.database.createInMemoryDeckWatchDatabase
import com.deckwatch.core.database.di.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * The production graph with one binding swapped: the same schema and DAOs, unencrypted and in
 * memory, because SQLCipher's native library does not load on the JVM.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DeckWatchDatabase =
        createInMemoryDeckWatchDatabase(context)
}
