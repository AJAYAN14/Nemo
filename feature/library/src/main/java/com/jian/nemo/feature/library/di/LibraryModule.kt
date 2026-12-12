package com.jian.nemo.feature.library.di

import com.jian.nemo.feature.library.data.preferences.CategoryLearningPreferences
import com.jian.nemo.feature.library.data.preferences.CategoryLearningPreferencesImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryModule {

    @Binds
    @Singleton
    abstract fun bindCategoryLearningPreferences(
        impl: CategoryLearningPreferencesImpl
    ): CategoryLearningPreferences
}
