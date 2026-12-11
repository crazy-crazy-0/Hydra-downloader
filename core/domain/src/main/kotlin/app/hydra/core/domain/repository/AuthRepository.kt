package app.hydra.core.domain.repository

import app.hydra.core.model.CookieDomain
import app.hydra.core.model.HydraResult
import kotlinx.coroutines.flow.Flow

/** Cookie and credential handling; secrets never leave the encrypted vault (§69). */
public interface AuthRepository {
    public fun observeDomains(): Flow<List<CookieDomain>>

    public suspend fun importNetscapeCookies(
        domain: String,
        content: String,
    ): HydraResult<Int>

    public suspend fun cookieFileFor(url: String): String?

    public suspend fun clearAll()
}
