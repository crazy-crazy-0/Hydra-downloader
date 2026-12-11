package app.hydra.engine.ytdlp

import app.hydra.core.model.AudioFormat
import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.Preset
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

/** §39.1 option mapping. */
class YtDlpJobBuilderTest {
    private fun options(request: DownloadRequest): kotlinx.serialization.json.JsonObject =
        Json
            .parseToJsonElement(YtDlpJobBuilder.jobJson(request, "/work"))
            .jsonObject["options"]!!
            .jsonObject

    @Test
    fun `preset maps to a format selector`() {
        assertThat(options(DownloadRequest(url = "u", preset = Preset.P1080))["format"]!!.jsonPrimitive.content)
            .isEqualTo("bv*[height<=1080]+ba/b[height<=1080]")
    }

    @Test
    fun `audio preset extracts audio`() {
        val options =
            options(
                DownloadRequest(url = "u", preset = Preset.MP3, audioFormat = AudioFormat.FLAC),
            )
        assertThat(options["extractaudio"]!!.jsonPrimitive.content).isEqualTo("true")
        assertThat(options["audioformat"]!!.jsonPrimitive.content).isEqualTo("flac")
    }

    @Test
    fun `subtitle options are emitted only when requested`() {
        val withSubs = options(DownloadRequest(url = "u", subtitleLanguages = listOf("en", "hi")))
        assertThat(withSubs["writesubtitles"]!!.jsonPrimitive.content).isEqualTo("true")
        val without = options(DownloadRequest(url = "u"))
        assertThat(without["writesubtitles"]).isNull()
    }
}
