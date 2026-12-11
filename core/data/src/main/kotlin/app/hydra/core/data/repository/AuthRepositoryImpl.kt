package app.hydra.core.data.repository

import android.content.Context
import app.hydra.core.common.HydraClock
import app.hydra.core.common.IoDispatcher
import app.hydra.core.data.mapper.CookieDomainMapper
import app.hydra.core.data.vault.CookieVault
import app.hydra.core.database.dao.CookieDomainDao
import app.hydra.core.database.entity.CookieDomainEntity
import app.hydra.core.domain.repository.AuthRepository
import app.hydra.core.model.CookieDomain
import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Vault-backed cookie storage. */
@Singleton
public class AuthRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val cookieDomainDao: CookieDomainDao,
        private val vault: CookieVault,
        private val clock: HydraClock,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : AuthRepository {
        override fun observeDomains(): Flow<List<CookieDomain>> =
            cookieDomainDao.all().map { rows -> rows.map(CookieDomainMapper::toDomain) }

        override suspend fun importNetscapeCookies(
            domain: String,
            content: String,
        ): HydraResult<Int> =
            withContext(ioDispatcher) {
                val cookies =
                    content
                        .lineSequence()
                        .filter { it.isNotBlank() && !it.startsWith("#") }
                        .mapNotNull { line -> line.split('\t').takeIf { it.size >= 7 } }
                        .toList()
                if (cookies.isEmpty()) {
                    return@withContext HydraResult.Failure(
                        HydraError(
                            code = ErrorCode.UNSUPPORTED_URL,
                            message = "No cookies found. Export them in Netscape format.",
                            retryable = false,
                            action = ErrorAction.NONE,
                        ),
                    )
                }
                val vaultFile = File(vaultDir(), "$domain.txt.enc")
                vault.write(vaultFile, content)
                cookieDomainDao.upsert(
                    CookieDomainEntity(
                        domain = domain,
                        vaultFile = vaultFile.name,
                        count = cookies.size,
                        expiresAt = null,
                        updatedAt = clock.nowMillis(),
                    ),
                )
                HydraResult.Success(cookies.size)
            }

        override suspend fun cookieFileFor(url: String): String? =
            withContext(ioDispatcher) {
                val host = runCatching { java.net.URI(url).host }.getOrNull() ?: return@withContext null
                val row = cookieDomainDao.forHost(host) ?: return@withContext null
                val encrypted = File(vaultDir(), row.vaultFile)
                val plaintext = vault.read(encrypted) ?: return@withContext null
                // yt-dlp needs a plain file; it lives in app-private cache and is deleted after the job.
                val plain = File(context.cacheDir, "cookies-${row.domain}.txt")
                plain.writeText(plaintext)
                plain.absolutePath
            }

        override suspend fun clearAll() {
            withContext(ioDispatcher) {
                vaultDir().listFiles()?.forEach { vault.delete(it) }
                cookieDomainDao.deleteAll()
            }
        }

        private fun vaultDir(): File = File(context.filesDir, "vault/cookies").apply { mkdirs() }
    }
