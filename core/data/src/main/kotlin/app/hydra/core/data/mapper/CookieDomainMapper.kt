package app.hydra.core.data.mapper

import app.hydra.core.database.entity.CookieDomainEntity
import app.hydra.core.model.CookieDomain

/** Maps the cookie vault index. */
public object CookieDomainMapper {
    public fun toDomain(entity: CookieDomainEntity): CookieDomain =
        CookieDomain(
            domain = entity.domain,
            count = entity.count,
            expiresAt = entity.expiresAt,
            updatedAt = entity.updatedAt,
        )
}
