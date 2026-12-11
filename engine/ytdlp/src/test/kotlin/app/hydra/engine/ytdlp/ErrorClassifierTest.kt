package app.hydra.engine.ytdlp

import app.hydra.core.model.ErrorAction
import app.hydra.core.model.ErrorCode
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** §62 error mapping. */
class ErrorClassifierTest {

    @Test
    fun `403 offers an engine update`() {
        val error = ErrorClassifier.classify(null, "ERROR: unable to download video data: HTTP Error 403: Forbidden")
        assertThat(error.code).isEqualTo(ErrorCode.HTTP_403)
        assertThat(error.action).isEqualTo(ErrorAction.UPDATE_ENGINE)
        assertThat(error.retryable).isTrue()
    }

    @Test
    fun `429 is retryable`() {
        assertThat(ErrorClassifier.classify(null, "HTTP Error 429: Too Many Requests").code)
            .isEqualTo(ErrorCode.HTTP_429)
    }

    @Test
    fun `drm is terminal`() {
        val error = ErrorClassifier.classify(null, "This video is DRM protected")
        assertThat(error.code).isEqualTo(ErrorCode.DRM_PROTECTED)
        assertThat(error.retryable).isFalse()
    }

    @Test
    fun `known code wins over text`() {
        assertThat(ErrorClassifier.classify("DISK_FULL", "something else").code).isEqualTo(ErrorCode.DISK_FULL)
    }

    @Test
    fun `unknown text is reported`() {
        val error = ErrorClassifier.classify(null, "kaboom")
        assertThat(error.code).isEqualTo(ErrorCode.UNKNOWN)
        assertThat(error.action).isEqualTo(ErrorAction.REPORT)
    }
}
