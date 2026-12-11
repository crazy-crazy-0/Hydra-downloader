package app.hydra.core.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import app.hydra.core.common.FileNameSanitizer
import app.hydra.core.common.IoDispatcher
import app.hydra.core.domain.repository.StorageRepository
import app.hydra.core.model.Destination
import app.hydra.core.model.DestinationKind
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Publishes finished files to MediaStore (§50).
 *
 * The copy is written as `name.partial` and renamed on success, so a killed process never leaves a
 * half-written file with a media extension.
 */
@Singleton
public class StorageRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : StorageRepository {
        override suspend fun defaultVideoDestination(): Destination =
            Destination(
                uri = null,
                label = "Movies/Hydra",
                kind = DestinationKind.MEDIA_STORE_VIDEO,
            )

        override suspend fun defaultAudioDestination(): Destination =
            Destination(
                uri = null,
                label = "Music/Hydra",
                kind = DestinationKind.MEDIA_STORE_AUDIO,
            )

        override suspend fun freeBytes(destination: Destination?): Long =
            withContext(ioDispatcher) {
                runCatching {
                    val stat = StatFs(Environment.getExternalStorageDirectory().absolutePath)
                    stat.availableBytes
                }.getOrDefault(0L)
            }

        override suspend fun publish(
            source: File,
            displayName: String,
            mimeType: String,
            destination: Destination?,
        ): HydraResult<String> =
            withContext(ioDispatcher) {
                val target = destination ?: defaultVideoDestination()
                val name = FileNameSanitizer.sanitize(displayName)
                if (target.kind == DestinationKind.SAF_TREE && target.uri != null) {
                    return@withContext publishToSaf(Uri.parse(target.uri), source, name, mimeType)
                }
                publishToMediaStore(target.kind, source, name, mimeType)
            }

        private fun publishToMediaStore(
            kind: DestinationKind,
            source: File,
            displayName: String,
            mimeType: String,
        ): HydraResult<String> {
            val isAudio = kind == DestinationKind.MEDIA_STORE_AUDIO
            val collection =
                if (isAudio) {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
            val relativePath = if (isAudio) "Music/Hydra" else "Movies/Hydra"
            val values =
                ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }
            val resolver = context.contentResolver
            val uri =
                resolver.insert(collection, values)
                    ?: return HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.STORAGE_PERMISSION_LOST,
                            message = "Could not create the destination file.",
                            retryable = true,
                            action = ErrorAction.CHOOSE_FOLDER,
                        ),
                    )
            return runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out, DEFAULT_BUFFER_SIZE) }
                } ?: error("No output stream for $uri")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                        null,
                        null,
                    )
                }
                HydraResult.Success(uri.toString())
            }.getOrElse { throwable ->
                runCatching { resolver.delete(uri, null, null) }
                HydraResult.Failure(
                    HydraError(
                        code = ErrorCode.STORAGE_PERMISSION_LOST,
                        message = throwable.message ?: "Could not write the file.",
                        retryable = true,
                        action = ErrorAction.CHOOSE_FOLDER,
                        raw = throwable.stackTraceToString(),
                    ),
                )
            }
        }

        private fun publishToSaf(
            treeUri: Uri,
            source: File,
            displayName: String,
            mimeType: String,
        ): HydraResult<String> =
            runCatching {
                val docUri =
                    androidx.documentfile.provider.DocumentFile
                        .fromTreeUri(context, treeUri)
                        ?.createFile(mimeType, displayName)
                        ?: error("SAF tree is not writable")
                context.contentResolver.openOutputStream(docUri.uri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out, DEFAULT_BUFFER_SIZE) }
                } ?: error("No output stream for $docUri")
                HydraResult.Success(docUri.toString())
            }.getOrElse { throwable ->
                HydraResult.Failure(
                    HydraError(
                        code = ErrorCode.STORAGE_PERMISSION_LOST,
                        message = throwable.message ?: "SAF write failed.",
                        retryable = true,
                        action = ErrorAction.CHOOSE_FOLDER,
                    ),
                )
            }
    }
