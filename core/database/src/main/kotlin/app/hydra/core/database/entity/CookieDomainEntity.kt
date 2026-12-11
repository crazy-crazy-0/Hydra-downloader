package app.hydra.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Index of cookie sets held in the encrypted vault; never the cookies themselves (§69). */
@Entity(tableName = "cookie_domains")
public data class CookieDomainEntity(
    @PrimaryKey val domain: String,
    val vaultFile: String,
    val count: Int,
    val expiresAt: Long?,
    val updatedAt: Long,
)
