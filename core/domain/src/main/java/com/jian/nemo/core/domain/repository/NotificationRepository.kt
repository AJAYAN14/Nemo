package com.jian.nemo.core.domain.repository

import com.jian.nemo.core.domain.model.AppNotification

/**
 * 远程公告与通知仓库接口
 */
interface NotificationRepository {

    /**
     * 获取第一条未读且有效的远程通知
     */
    suspend fun getActiveNotification(): AppNotification?

    /**
     * 标记指定通知为已读
     */
    suspend fun dismiss(id: String)
}
