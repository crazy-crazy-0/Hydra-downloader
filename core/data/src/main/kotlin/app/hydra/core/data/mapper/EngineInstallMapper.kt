package app.hydra.core.data.mapper

import app.hydra.core.database.entity.EngineInstallEntity
import app.hydra.core.model.EngineInstall

/** Maps engine install log rows. */
public object EngineInstallMapper {
    public fun toDomain(entity: EngineInstallEntity): EngineInstall =
        EngineInstall(
            id = entity.id,
            module = entity.module,
            version = entity.version,
            path = entity.path,
            sha256 = entity.sha256,
            installedAt = entity.installedAt,
            status = entity.status,
        )

    public fun toEntity(install: EngineInstall): EngineInstallEntity =
        EngineInstallEntity(
            id = install.id,
            module = install.module,
            version = install.version,
            path = install.path,
            sha256 = install.sha256,
            installedAt = install.installedAt,
            status = install.status,
        )
}
