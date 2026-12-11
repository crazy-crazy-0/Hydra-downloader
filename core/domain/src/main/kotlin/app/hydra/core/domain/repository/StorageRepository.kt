package app.hydra.core.domain.repository

import app.hydra.core.model.Destination
import app.hydra.core.model.HydraResult
import java.io.File

/** Publishing finished files to MediaStore or a SAF tree (§50). */
public interface StorageRepository {
    public suspend fun defaultVideoDestination(): Destination

    public suspend fun defaultAudioDestination(): Destination

    public suspend fun freeBytes(destination: Destination?): Long

    public suspend fun publish(
        source: File,
        displayName: String,
        mimeType: String,
        destination: Destination?,
    ): HydraResult<String>
}
