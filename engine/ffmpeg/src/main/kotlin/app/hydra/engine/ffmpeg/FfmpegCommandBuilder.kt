package app.hydra.engine.ffmpeg

import app.hydra.core.model.AudioFormat
import java.io.File

/** Builds FFmpeg argument lists for the operations in §40. */
public object FfmpegCommandBuilder {
    /** Merges separate video and audio streams into one container. */
    public fun merge(
        video: File,
        audio: File,
        output: File,
        container: String = "mp4",
    ): List<String> =
        listOf(
            "-y",
            "-i",
            video.absolutePath,
            "-i",
            audio.absolutePath,
            "-c",
            "copy",
            "-movflags",
            "+faststart",
            "-f",
            container,
            output.absolutePath,
        )

    /** Extracts or converts the audio track. */
    public fun extractAudio(
        input: File,
        output: File,
        format: AudioFormat,
        bitrateKbps: Int? = null,
    ): List<String> =
        buildList {
            add("-y")
            add("-i")
            add(input.absolutePath)
            add("-vn")
            when (format) {
                AudioFormat.MP3 -> {
                    add("-c:a")
                    add("libmp3lame")
                    add("-q:a")
                    add("2")
                }

                AudioFormat.M4A -> {
                    add("-c:a")
                    add("aac")
                    add("-b:a")
                    add("${bitrateKbps ?: 192}k")
                }

                AudioFormat.OPUS -> {
                    add("-c:a")
                    add("libopus")
                    add("-b:a")
                    add("${bitrateKbps ?: 128}k")
                }

                AudioFormat.FLAC -> {
                    add("-c:a")
                    add("flac")
                }

                AudioFormat.WAV -> {
                    add("-c:a")
                    add("pcm_s16le")
                }
            }
            add(output.absolutePath)
        }

    /** Stream-copy trim; fast but cuts on keyframes. */
    public fun trimFast(
        input: File,
        output: File,
        startMs: Long,
        endMs: Long,
    ): List<String> =
        listOf(
            "-y",
            "-ss",
            seconds(startMs),
            "-to",
            seconds(endMs),
            "-i",
            input.absolutePath,
            "-c",
            "copy",
            "-avoid_negative_ts",
            "make_zero",
            output.absolutePath,
        )

    /** Frame-accurate trim; re-encodes video. */
    public fun trimAccurate(
        input: File,
        output: File,
        startMs: Long,
        endMs: Long,
    ): List<String> =
        listOf(
            "-y",
            "-i",
            input.absolutePath,
            "-ss",
            seconds(startMs),
            "-to",
            seconds(endMs),
            "-c:v",
            "libx264",
            "-preset",
            "veryfast",
            "-crf",
            "20",
            "-c:a",
            "aac",
            output.absolutePath,
        )

    /** Attaches a cover image to an audio file. */
    public fun embedThumbnail(
        input: File,
        cover: File,
        output: File,
    ): List<String> =
        listOf(
            "-y",
            "-i",
            input.absolutePath,
            "-i",
            cover.absolutePath,
            "-map",
            "0:a",
            "-map",
            "1:v",
            "-c",
            "copy",
            "-disposition:v",
            "attached_pic",
            output.absolutePath,
        )

    /** Probes a file's streams and format. */
    public fun probe(input: File): List<String> =
        listOf(
            "-v",
            "error",
            "-show_entries",
            "format=duration:stream=codec_type,width,height,duration",
            "-of",
            "default=noprint_wrappers=1",
            input.absolutePath,
        )

    private fun seconds(millis: Long): String =
        // FFmpeg only accepts a dot decimal separator, so never use the default locale here.
        String.format(java.util.Locale.ROOT, "%.3f", millis / 1000.0)
}
