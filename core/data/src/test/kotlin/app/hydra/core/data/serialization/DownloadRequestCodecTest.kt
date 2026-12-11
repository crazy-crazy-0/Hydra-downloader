package app.hydra.core.data.serialization

import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.Preset
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DownloadRequestCodecTest {
    @Test
    fun `round trips every field that matters`() {
        val request =
            DownloadRequest(
                url = "https://example.com/v",
                preset = Preset.P720,
                subtitleLanguages = listOf("en", "ta"),
                embedSubtitles = true,
                trimStartMs = 1_000L,
                trimEndMs = 5_000L,
                rateLimitBps = 2_000_000L,
            )
        val decoded = DownloadRequestCodec.decode(DownloadRequestCodec.encode(request), request.url)
        assertThat(decoded).isEqualTo(request)
    }

    @Test
    fun `corrupt json falls back to a best preset request`() {
        val decoded = DownloadRequestCodec.decode("{not json", "https://example.com/v")
        assertThat(decoded.preset).isEqualTo(Preset.BEST)
        assertThat(decoded.url).isEqualTo("https://example.com/v")
    }
}
