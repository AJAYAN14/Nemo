package com.jian.nemo.core.data.di

import com.jian.nemo.core.data.repository.GrammarRepositoryImpl
import com.jian.nemo.core.data.repository.GrammarWrongAnswerRepositoryImpl
import com.jian.nemo.core.data.repository.SettingsRepositoryImpl
import com.jian.nemo.core.data.repository.SessionRepositoryImpl
import com.jian.nemo.core.data.repository.StudyRecordRepositoryImpl
import com.jian.nemo.core.data.repository.WordRepositoryImpl
import com.jian.nemo.core.data.repository.WrongAnswerRepositoryImpl
import com.jian.nemo.core.domain.repository.GrammarRepository
import com.jian.nemo.core.domain.repository.GrammarWrongAnswerRepository
import com.jian.nemo.core.domain.repository.SettingsRepository
import com.jian.nemo.core.domain.repository.DictionarySyncManager
import com.jian.nemo.core.data.manager.DictionarySyncManagerImpl
import com.jian.nemo.core.domain.repository.SessionRepository
import com.jian.nemo.core.domain.repository.StudyRecordRepository
import com.jian.nemo.core.domain.repository.WordRepository
import com.jian.nemo.core.domain.repository.WrongAnswerRepository
import com.jian.nemo.core.data.repository.AuthRepositoryImpl
import com.jian.nemo.core.data.repository.AudioRepositoryImpl
import com.jian.nemo.core.domain.repository.AuthRepository
import com.jian.nemo.core.domain.repository.AudioRepository
import com.jian.nemo.core.domain.repository.ContentReportRepository
import com.jian.nemo.core.data.repository.ContentReportRepositoryImpl
import com.jian.nemo.core.data.repository.ConfigRepositoryImpl
import com.jian.nemo.core.data.repository.ContentRepositoryImpl
import com.jian.nemo.core.data.repository.ContentUpdateApplierImpl
import com.jian.nemo.core.domain.repository.ConfigRepository
import com.jian.nemo.core.domain.repository.ContentRepository
import com.jian.nemo.core.domain.repository.ContentUpdateApplier
import com.jian.nemo.core.domain.repository.AIWorkshopRepository
import com.jian.nemo.core.data.repository.AIWorkshopRepositoryImpl
import com.jian.nemo.core.data.manager.CloudBackupManager
import com.jian.nemo.core.data.manager.DataExportManager
import com.jian.nemo.core.data.cache.DefaultLibraryPreloadCache
import com.jian.nemo.core.domain.repository.DataExportRepository
import com.jian.nemo.core.domain.repository.LibraryPreloadCache
import com.jian.nemo.core.domain.repository.UserScopedCacheCleaner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton
import com.jian.nemo.core.domain.repository.WordRelationRepository
import com.jian.nemo.core.data.repository.WordRelationRepositoryImpl
import com.jian.nemo.core.domain.repository.TestRecordRepository
import com.jian.nemo.core.data.repository.TestRecordRepositoryImpl
import com.jian.nemo.core.domain.repository.AvatarStorageRepository
import com.jian.nemo.core.data.repository.DefaultAvatarStorageRepository
import com.jian.nemo.core.data.sync.RealtimeSyncEngine
import com.jian.nemo.core.domain.sync.RealtimeSyncController
import com.jian.nemo.core.data.repository.NotificationRepositoryImpl
import com.jian.nemo.core.domain.repository.NotificationRepository
import com.jian.nemo.core.data.util.AIClient
import com.jian.nemo.core.domain.service.AIService

/**
 * Repository 依赖注入模块
 *
 * 使用 @Binds 代替 @Provides（更高效）
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /**
     * 绑定Word Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindWordRepository(
        impl: WordRepositoryImpl
    ): WordRepository

    /**
     * 绑定Grammar Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindGrammarRepository(
        impl: GrammarRepositoryImpl
    ): GrammarRepository

    /**
     * 绑定StudyRecord Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindStudyRecordRepository(
        impl: StudyRecordRepositoryImpl
    ): StudyRecordRepository

    /**
     * 绑定WrongAnswer Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindWrongAnswerRepository(
        impl: WrongAnswerRepositoryImpl
    ): WrongAnswerRepository

    /**
     * 绑定GrammarWrongAnswer Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindGrammarWrongAnswerRepository(
        impl: GrammarWrongAnswerRepositoryImpl
    ): GrammarWrongAnswerRepository

    /**
     * 绑定Settings Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: SettingsRepositoryImpl
    ): SettingsRepository

    /**
     * 绑定 DictionarySyncManager
     */
    @Binds
    @Singleton
    abstract fun bindDictionarySyncManager(
        impl: DictionarySyncManagerImpl
    ): DictionarySyncManager

    /**
     * 绑定Session Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindSessionRepository(
        impl: SessionRepositoryImpl
    ): SessionRepository

    /**
     * 绑定Auth Repository实现
     */
    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAudioRepository(
        impl: AudioRepositoryImpl
    ): AudioRepository

    @Binds
    @Singleton
    abstract fun bindDataExportRepository(
        impl: DataExportManager
    ): DataExportRepository

    companion object {
    }

    @Binds
    @Singleton
    abstract fun bindGrammarTestRepository(
        impl: com.jian.nemo.core.data.repository.GrammarTestRepositoryImpl
    ): com.jian.nemo.core.domain.repository.GrammarTestRepository

    @Binds
    @Singleton
    abstract fun bindReviewLogRepository(
        impl: com.jian.nemo.core.data.repository.ReviewLogRepositoryImpl
    ): com.jian.nemo.core.domain.repository.ReviewLogRepository

    @Binds
    @Singleton
    abstract fun bindConfigRepository(
        impl: ConfigRepositoryImpl
    ): ConfigRepository

    @Binds
    @Singleton
    abstract fun bindContentRepository(
        impl: ContentRepositoryImpl
    ): ContentRepository

    @Binds
    @Singleton
    abstract fun bindContentUpdateApplier(
        impl: ContentUpdateApplierImpl
    ): ContentUpdateApplier

    @Binds
    @Singleton
    abstract fun bindFavoriteQuestionRepository(
        impl: com.jian.nemo.core.data.repository.FavoriteQuestionRepositoryImpl
    ): com.jian.nemo.core.domain.repository.FavoriteQuestionRepository

    @Binds
    @Singleton
    abstract fun bindContentReportRepository(
        impl: ContentReportRepositoryImpl
    ): ContentReportRepository

    @Binds
    @Singleton
    abstract fun bindAIWorkshopRepository(
        impl: AIWorkshopRepositoryImpl
    ): AIWorkshopRepository

    @Binds
    @Singleton
    abstract fun bindWordRelationRepository(
        impl: WordRelationRepositoryImpl
    ): WordRelationRepository

    @Binds
    @Singleton
    abstract fun bindTestRecordRepository(
        impl: TestRecordRepositoryImpl
    ): TestRecordRepository

    @Binds
    @Singleton
    abstract fun bindLibraryPreloadCache(
        impl: DefaultLibraryPreloadCache
    ): LibraryPreloadCache

    @Binds
    @Singleton
    abstract fun bindAvatarStorageRepository(
        impl: DefaultAvatarStorageRepository
    ): AvatarStorageRepository

    @Binds
    @Singleton
    abstract fun bindRealtimeSyncController(
        impl: RealtimeSyncEngine
    ): RealtimeSyncController

    @Binds
    @IntoSet
    abstract fun bindCloudBackupCacheCleaner(
        impl: CloudBackupManager
    ): UserScopedCacheCleaner

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(
        impl: NotificationRepositoryImpl
    ): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindAIService(
        impl: AIClient
    ): AIService
}
