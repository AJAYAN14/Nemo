package com.jian.nemo.core.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.jian.nemo.core.common.Result
import com.jian.nemo.core.common.network.Dispatcher
import com.jian.nemo.core.common.network.NemoDispatchers
import com.jian.nemo.core.domain.model.AvatarStorageFailure
import com.jian.nemo.core.domain.model.AvatarStorageResult
import com.jian.nemo.core.domain.model.CameraCaptureTarget
import com.jian.nemo.core.domain.repository.AvatarStorageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 头像本地存储默认实现
 *
 * 所有跨进程 ContentResolver 取流、磁盘空间检查、FileProvider 准备及图片解码校验
 * 均在注入的 IO 调度器上执行。
 */
@Singleton
class DefaultAvatarStorageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(NemoDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
    private val avatarFileWriter: AvatarFileWriter,
    private val avatarImageCompressor: AvatarImageCompressor,
    private val userDao: com.jian.nemo.core.data.local.dao.UserDao
) : AvatarStorageRepository {

    companion object {
        private const val CAMERA_TEMP_DIR_NAME = "camera_avatars"
        private const val STAGING_TEMP_DIR_NAME = "avatar_staging"
        private const val MIRROR_DIR_NAME = "avatar_mirrors"
        private const val MAX_MIRROR_FILES = 5
    }

    override suspend fun saveAvatarFromUri(uriString: String): AvatarStorageResult =
        withContext(ioDispatcher) {
            val uri = Uri.parse(uriString)
            try {
                val knownSize = queryKnownSizeBytes(uri)
                if (knownSize != null && knownSize > AvatarFileWriter.DEFAULT_MAX_AVATAR_BYTES) {
                    return@withContext AvatarStorageResult.Failure(
                        AvatarStorageFailure.ImageTooLarge(
                            actualBytes = knownSize,
                            maxBytes = AvatarFileWriter.DEFAULT_MAX_AVATAR_BYTES
                        )
                    )
                }

                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext AvatarStorageResult.Failure(
                        AvatarStorageFailure.FileNotFound(uriString)
                    )

                val currentUserId = userDao.getCurrentUserSnapshot()?.id
                val stagingDir = File(context.cacheDir, STAGING_TEMP_DIR_NAME)
                val stagedResult = avatarFileWriter.writeFromStream(
                    targetDir = stagingDir,
                    inputStream = inputStream,
                    sourceDescriptor = uriString,
                    knownSizeBytes = knownSize,
                    fileNameProvider = { AvatarFileWriter.generateAvatarFileName(prefix = "stage") },
                    isValidImage = ::isDecodableImage
                )

                when (stagedResult) {
                    is AvatarStorageResult.Failure -> stagedResult
                    is AvatarStorageResult.Success -> {
                        val stagedFile = File(stagedResult.filePath)
                        try {
                            compressAndPersist(stagedFile, currentUserId)
                        } finally {
                            runCatching { stagedFile.delete() }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                AvatarStorageResult.Failure(AvatarStorageFailure.PermissionDenied)
            } catch (e: FileNotFoundException) {
                AvatarStorageResult.Failure(AvatarStorageFailure.FileNotFound(uriString))
            } catch (e: Exception) {
                AvatarStorageResult.Failure(AvatarStorageFailure.Unknown(e.message))
            }
        }

    override suspend fun prepareCameraCaptureTarget(): Result<CameraCaptureTarget> =
        withContext(ioDispatcher) {
            try {
                val tempDir = File(context.cacheDir, CAMERA_TEMP_DIR_NAME)
                if (!tempDir.exists() && !tempDir.mkdirs()) {
                    return@withContext Result.Error(IllegalStateException("Unable to create camera cache directory"))
                }
                val suffix = UUID.randomUUID().toString().replace("-", "").take(8)
                val tempFile = File(tempDir, "temp_avatar_${System.currentTimeMillis()}_$suffix.jpg")
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    tempFile
                )
                Result.Success(
                    CameraCaptureTarget(
                        filePath = tempFile.absolutePath,
                        contentUri = contentUri.toString()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.Error(e)
            }
        }

    override suspend fun finalizeCameraCapture(tempFilePath: String): AvatarStorageResult =
        withContext(ioDispatcher) {
            val tempFile = File(tempFilePath)
            if (!tempFile.exists()) {
                return@withContext AvatarStorageResult.Failure(
                    AvatarStorageFailure.FileNotFound(tempFile.absolutePath)
                )
            }
            val fileLength = tempFile.length()
            if (fileLength <= 0L) {
                runCatching { tempFile.delete() }
                return@withContext AvatarStorageResult.Failure(AvatarStorageFailure.InvalidImage)
            }
            if (fileLength > AvatarFileWriter.DEFAULT_MAX_AVATAR_BYTES) {
                runCatching { tempFile.delete() }
                return@withContext AvatarStorageResult.Failure(
                    AvatarStorageFailure.ImageTooLarge(
                        actualBytes = fileLength,
                        maxBytes = AvatarFileWriter.DEFAULT_MAX_AVATAR_BYTES
                    )
                )
            }
            val currentUserId = userDao.getCurrentUserSnapshot()?.id
            try {
                if (!isDecodableImage(tempFile)) {
                    AvatarStorageResult.Failure(AvatarStorageFailure.InvalidImage)
                } else {
                    compressAndPersist(tempFile, currentUserId)
                }
            } finally {
                runCatching { tempFile.delete() }
            }
        }

    private suspend fun compressAndPersist(
        sourceFile: File,
        currentUserId: String?
    ): AvatarStorageResult {
        val compressed = avatarImageCompressor.compress(sourceFile)
            ?: return AvatarStorageResult.Failure(AvatarStorageFailure.InvalidImage)

        val fileName = if (!currentUserId.isNullOrBlank()) {
            AvatarFileWriter.generateUserAvatarFileName(currentUserId, compressed.extension)
        } else {
            AvatarFileWriter.generateAvatarFileName(extension = compressed.extension)
        }

        val saveResult = avatarFileWriter.writeBytes(
            targetDir = context.filesDir,
            bytes = compressed.bytes,
            fileName = fileName
        )

        if (saveResult is AvatarStorageResult.Success && !currentUserId.isNullOrBlank()) {
            AvatarImageCompressor.SUPPORTED_EXTENSIONS
                .filter { it != compressed.extension }
                .forEach { oldExt ->
                    val oldFile = File(
                        context.filesDir,
                        AvatarFileWriter.generateUserAvatarFileName(currentUserId, oldExt)
                    )
                    if (oldFile.exists()) {
                        runCatching { oldFile.delete() }
                    }
                }
        }
        return saveResult
    }

    override suspend fun cleanupTempCapture(tempFilePath: String) =
        withContext(ioDispatcher) {
            if (tempFilePath.isBlank()) return@withContext
            val tempFile = File(tempFilePath)
            if (tempFile.exists()) {
                runCatching { tempFile.delete() }
            }
            Unit
        }

    override suspend fun seedRemoteAvatarMirror(remoteUrl: String, sourceFilePath: String) =
        withContext(ioDispatcher) {
            if (remoteUrl.isBlank() || sourceFilePath.isBlank()) return@withContext
            val sourceFile = File(sourceFilePath)
            if (!sourceFile.exists() || sourceFile.length() <= 0L) return@withContext

            val mirrorDir = File(context.filesDir, MIRROR_DIR_NAME)
            if (!mirrorDir.exists() && !mirrorDir.mkdirs()) return@withContext

            val targetFile = File(mirrorDir, "mirror_${sha256Prefix(remoteUrl)}.img")
            val tempFile = File(mirrorDir, "${targetFile.name}.${System.nanoTime()}.tmp")
            try {
                sourceFile.copyTo(tempFile, overwrite = true)
                if (targetFile.exists()) {
                    runCatching { targetFile.delete() }
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    runCatching { tempFile.delete() }
                }
                targetFile.setLastModified(System.currentTimeMillis())
                pruneOldMirrors(mirrorDir, keepFile = targetFile)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (tempFile.exists()) {
                    runCatching { tempFile.delete() }
                }
            }
            Unit
        }

    private fun pruneOldMirrors(dir: File, keepFile: File) {
        val mirrors = dir.listFiles { file ->
            file.isFile && file.name.startsWith("mirror_") && file.name.endsWith(".img")
        } ?: return
        if (mirrors.size <= MAX_MIRROR_FILES) return

        mirrors
            .filter { it.absolutePath != keepFile.absolutePath }
            .sortedByDescending { it.lastModified() }
            .drop(MAX_MIRROR_FILES - 1)
            .forEach { obsolete -> runCatching { obsolete.delete() } }
    }

    private fun sha256Prefix(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return buildString(24) {
            for (i in 0 until 12) {
                val hex = (digest[i].toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }

    private fun queryKnownSizeBytes(uri: Uri): Long? {
        val queriedSize = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && cursor.moveToFirst() && !cursor.isNull(sizeIndex)) {
                    cursor.getLong(sizeIndex)
                } else {
                    null
                }
            }
        }.getOrNull()

        if (queriedSize != null && queriedSize >= 0L) {
            return queriedSize
        }

        val afdSize = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length.takeIf { it >= 0L }
            }
        }.getOrNull()

        return afdSize
    }

    private fun isDecodableImage(file: File): Boolean {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth > 0 && options.outHeight > 0
    }
}
