package com.jian.nemo.core.domain.repository

interface UserScopedCacheCleaner {
    suspend fun clearUserScopedCache()
}
