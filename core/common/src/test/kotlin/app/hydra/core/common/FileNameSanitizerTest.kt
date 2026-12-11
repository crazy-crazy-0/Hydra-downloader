package app.hydra.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** §51 sanitising pipeline. */
class FileNameSanitizerTest {

    @Test
    fun `replaces forbidden characters`() {
        assertThat(FileNameSanitizer.sanitize("a/b\\c:d*e?f\"g<h>i|j"))
            .isEqualTo("a_b_c_d_e_f_g_h_i_j")
    }

    @Test
    fun `collapses whitespace and trims trailing dots`() {
        assertThat(FileNameSanitizer.sanitize("  my   video...  ")).isEqualTo("my video")
    }

    @Test
    fun `normalises to nfc`() {
        val decomposed = "e\u0301clair"
        assertThat(FileNameSanitizer.sanitize(decomposed)).isEqualTo("\u00e9clair")
    }

    @Test
    fun `guards reserved names`() {
        assertThat(FileNameSanitizer.sanitize("CON")).isEqualTo("_CON")
    }

    @Test
    fun `falls back when everything is stripped`() {
        assertThat(FileNameSanitizer.sanitize("   ")).isEqualTo("hydra-download")
    }

    @Test
    fun `limits to 200 utf8 bytes without splitting a code point`() {
        val result = FileNameSanitizer.sanitize("\u00e9".repeat(150))
        assertThat(result.toByteArray(Charsets.UTF_8).size).isAtMost(200)
        assertThat(result.last()).isEqualTo('\u00e9')
    }

    @Test
    fun `validates extensions`() {
        assertThat(FileNameSanitizer.safeExtension(".MP4")).isEqualTo("mp4")
        assertThat(FileNameSanitizer.safeExtension("exe")).isEqualTo("bin")
    }

    @Test
    fun `adds a collision suffix before the extension`() {
        assertThat(FileNameSanitizer.withSuffix("clip.mp4", 2)).isEqualTo("clip (2).mp4")
    }
}
