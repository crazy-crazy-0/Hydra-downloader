package app.hydra.engine.ffmpeg

/** Parsed media facts used by the History row (§52). */
public data class ProbeResult(
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
    val hasVideo: Boolean,
    val hasAudio: Boolean,
)

/** Parses `ffprobe -of default=noprint_wrappers=1` key=value output. */
public object FfprobeParser {
    public fun parse(output: String): ProbeResult {
        val entries =
            output
                .lineSequence()
                .mapNotNull { line ->
                    val index = line.indexOf('=')
                    if (index <= 0) null else line.substring(0, index) to line.substring(index + 1)
                }.toList()

        val duration = entries.lastOrNull { it.first == "duration" }?.second?.toDoubleOrNull()
        val width = entries.lastOrNull { it.first == "width" }?.second?.toIntOrNull()
        val height = entries.lastOrNull { it.first == "height" }?.second?.toIntOrNull()
        val types = entries.filter { it.first == "codec_type" }.map { it.second }

        return ProbeResult(
            durationMs = duration?.let { (it * 1000).toLong() },
            width = width,
            height = height,
            hasVideo = types.contains("video"),
            hasAudio = types.contains("audio"),
        )
    }
}
