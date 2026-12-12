package com.jian.nemo.feature.library.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.jian.nemo.core.common.di.ApplicationScope
import com.jian.nemo.core.domain.repository.UserScopedCacheCleaner
import com.jian.nemo.feature.library.data.preferences.CategoryLearningPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CategoryPreferencesDataStore

@Module
@InstallIn(SingletonComponent::class)
object LibraryDataStoreModule {

    @Provides
    @Singleton
    @CategoryPreferencesDataStore
    fun provideCategoryPreferencesDataStore(
        @ApplicationContext context: Context,
        @ApplicationScope appScope: CoroutineScope
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = listOf(
                SharedPreferencesMigration(
                    context = context,
                    sharedPreferencesName = "category_learning_prefs"
                )
            ),
            scope = appScope,
            produceFile = { context.preferencesDataStoreFile("category_learning_prefs") }
        )
    }

    @Provides
    @IntoSet
    fun provideLibraryUserScopedCacheCleaner(
        categoryLearningPreferences: CategoryLearningPreferences
    ): UserScopedCacheCleaner {
        return object : UserScopedCacheCleaner {
            override suspend fun clearUserScopedCache() {
                categoryLearningPreferences.clearAll()
            }
        }
    }
}
