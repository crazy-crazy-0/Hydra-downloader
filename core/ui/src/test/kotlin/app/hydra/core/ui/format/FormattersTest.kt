package app.hydra.core.ui.format

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormattersTest {

    @Test
    fun `formats bytes in binary units`() {
        assertThat(Formatters.bytes(512L)).isEqualTo("512 B")
        assertThat(Formatters.bytes(1536L)).isEqualTo("1.5 KB")
        assertThat(Formatters.bytes(1024L * 1024 * 250)).isEqualTo("250 MB")
    }

    @Test
    fun `unknown size renders a dash`() {
        assertThat(Formatters.bytes(null)).isEqualTo("—")
    }

    @Test
    fun `formats durations`() {
        assertThat(Formatters.duration(30_000L)).isEqualTo("00:30")
        assertThat(Formatters.duration(1_845_000L)).isEqualTo("30:45")
        assertThat(Formatters.duration(4_000_000L)).isEqualTo("1:06:40")
    }

    @Test
    fun `formats eta`() {
        assertThat(Formatters.eta(130L)).isEqualTo("2m 10s")
        assertThat(Formatters.eta(45L)).isEqualTo("45s")
        assertThat(Formatters.eta(null)).isEqualTo("—")
    }

    @Test
    fun `computes percentage`() {
        assertThat(Formatters.percent(50, 200)).isEqualTo("25%")
        assertThat(Formatters.percent(10, null)).isEqualTo("—")
    }
}
