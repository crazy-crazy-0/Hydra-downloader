package app.hydra.core.data.mapper

import app.hydra.core.database.entity.HistoryEntity
import app.hydra.core.model.HistoryItem

/** Maps history rows to domain items. */
public object HistoryMapper {
    public fun toDomain(entity: HistoryEntity): HistoryItem =
        HistoryItem(
            id = entity.id,
            jobId = entity.jobId,
            title = entity.title,
            uploader = entity.uploader,
            site = entity.site,
            url = entity.url,
            completedAt = entity.completedAt,
            status = entity.status,
            primaryUri = entity.primaryUri,
            thumbPath = entity.thumbPath,
            sizeBytes = entity.sizeBytes,
            durationMs = entity.durationMs,
            engineVersionsJson = entity.engineVersionsJson,
            optionsJson = entity.optionsJson,
        )

    public fun toEntity(item: HistoryItem): HistoryEntity =
        HistoryEntity(
            id = item.id,
            jobId = item.jobId,
            title = item.title,
            uploader = item.uploader,
            site = item.site,
            url = item.url,
            completedAt = item.completedAt,
            status = item.status,
            primaryUri = item.primaryUri,
            thumbPath = item.thumbPath,
            sizeBytes = item.sizeBytes,
            durationMs = item.durationMs,
            engineVersionsJson = item.engineVersionsJson,
            optionsJson = item.optionsJson,
        )
}
