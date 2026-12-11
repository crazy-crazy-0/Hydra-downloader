package app.hydra.feature.preview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.hydra.core.domain.repository.MediaRepository
import app.hydra.core.domain.usecase.EnqueueUseCase
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.model.AudioFormat
import app.hydra.core.model.DownloadRequest
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.MediaInfo
import app.hydra.core.model.Preset
import app.hydra.core.ui.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Tabs on the Preview screen (§24.2). */
public enum class PreviewTab {
    FORMAT,
    SUBTITLES,
    TRIM,
    OPTIONS,
}

/** Preview state. */
public data class PreviewUiState(
    val url: String = "",
    val media: MediaInfo? = null,
    val isLoading: Boolean = true,
    val error: HydraError? = null,
    val tab: PreviewTab = PreviewTab.FORMAT,
    val preset: Preset = Preset.BEST,
    val audioOnly: Boolean = false,
    val selectedFormatId: String? = null,
    val selectedSubtitles: Set<String> = emptySet(),
    val writeAutoSubtitles: Boolean = false,
    val embedSubtitles: Boolean = false,
    val embedMetadata: Boolean = true,
    val embedThumbnail: Boolean = true,
    val trimStartMs: Long? = null,
    val trimEndMs: Long? = null,
    val accurateTrim: Boolean = false,
    val isEnqueuing: Boolean = false,
) {
    /** Rough size estimate from the chosen format, or the largest reported one. */
    public val estimatedBytes: Long?
        get() {
            val formats = media?.formats.orEmpty()
            if (formats.isEmpty()) return null
            val chosen = formats.firstOrNull { it.formatId == selectedFormatId }
            return (chosen ?: formats.maxByOrNull { it.sizeBytes ?: 0L })?.sizeBytes
        }
}

/** Preview intents. */
public sealed interface PreviewEvent {
    public data object Retry : PreviewEvent

    public data class TabSelected(
        val tab: PreviewTab,
    ) : PreviewEvent

    public data class PresetSelected(
        val preset: Preset,
    ) : PreviewEvent

    public data class AudioOnlyChanged(
        val audioOnly: Boolean,
    ) : PreviewEvent

    public data class FormatSelected(
        val formatId: String,
    ) : PreviewEvent

    public data class SubtitleToggled(
        val language: String,
    ) : PreviewEvent

    public data class AutoSubtitlesChanged(
        val enabled: Boolean,
    ) : PreviewEvent

    public data class EmbedSubtitlesChanged(
        val enabled: Boolean,
    ) : PreviewEvent

    public data class EmbedMetadataChanged(
        val enabled: Boolean,
    ) : PreviewEvent

    public data class EmbedThumbnailChanged(
        val enabled: Boolean,
    ) : PreviewEvent

    public data class TrimChanged(
        val startMs: Long?,
        val endMs: Long?,
    ) : PreviewEvent

    public data class AccurateTrimChanged(
        val enabled: Boolean,
    ) : PreviewEvent

    public data object Download : PreviewEvent
}

/** Preview effects. */
public sealed interface PreviewEffect {
    public data class Enqueued(
        val jobId: Long,
    ) : PreviewEffect

    public data class ShowError(
        val error: HydraError,
    ) : PreviewEffect
}

/** Metadata preview and download configuration (§24.2). */
@HiltViewModel
public class PreviewViewModel
    @Inject
    constructor(
        private val mediaRepository: MediaRepository,
        private val enqueueUseCase: EnqueueUseCase,
        observeSettings: ObserveSettingsUseCase,
        savedStateHandle: SavedStateHandle,
    ) : MviViewModel<PreviewUiState, PreviewEvent, PreviewEffect>(
            PreviewUiState(url = savedStateHandle.get<String>("url").orEmpty()),
        ) {
        init {
            load()
            viewModelScope.launch {
                val settings = observeSettings().first()
                reduce {
                    copy(
                        preset = settings.defaultPreset,
                        embedMetadata = settings.embedMetadata,
                        embedThumbnail = settings.embedThumbnail,
                        embedSubtitles = settings.embedSubs,
                        selectedSubtitles = settings.subtitleLangs.toSet(),
                    )
                }
            }
        }

        override fun onEvent(event: PreviewEvent) {
            when (event) {
                PreviewEvent.Retry -> {
                    load(forceRefresh = true)
                }

                is PreviewEvent.TabSelected -> {
                    reduce { copy(tab = event.tab) }
                }

                is PreviewEvent.PresetSelected -> {
                    reduce {
                        copy(
                            preset = event.preset,
                            audioOnly = event.preset == Preset.MP3 || event.preset == Preset.AUDIO_BEST,
                        )
                    }
                }

                is PreviewEvent.AudioOnlyChanged -> {
                    reduce { copy(audioOnly = event.audioOnly) }
                }

                is PreviewEvent.FormatSelected -> {
                    reduce { copy(selectedFormatId = event.formatId) }
                }

                is PreviewEvent.SubtitleToggled -> {
                    reduce {
                        val next = selectedSubtitles.toMutableSet()
                        if (!next.add(event.language)) next.remove(event.language)
                        copy(selectedSubtitles = next)
                    }
                }

                is PreviewEvent.AutoSubtitlesChanged -> {
                    reduce { copy(writeAutoSubtitles = event.enabled) }
                }

                is PreviewEvent.EmbedSubtitlesChanged -> {
                    reduce { copy(embedSubtitles = event.enabled) }
                }

                is PreviewEvent.EmbedMetadataChanged -> {
                    reduce { copy(embedMetadata = event.enabled) }
                }

                is PreviewEvent.EmbedThumbnailChanged -> {
                    reduce { copy(embedThumbnail = event.enabled) }
                }

                is PreviewEvent.TrimChanged -> {
                    reduce { copy(trimStartMs = event.startMs, trimEndMs = event.endMs) }
                }

                is PreviewEvent.AccurateTrimChanged -> {
                    reduce { copy(accurateTrim = event.enabled) }
                }

                PreviewEvent.Download -> {
                    download()
                }
            }
        }

        private fun load(forceRefresh: Boolean = false) {
            val url = state.value.url
            reduce { copy(isLoading = true, error = null) }
            viewModelScope.launch {
                when (val result = mediaRepository.resolve(url, forceRefresh)) {
                    is HydraResult.Success -> reduce { copy(isLoading = false, media = result.value, error = null) }
                    is HydraResult.Failure -> reduce { copy(isLoading = false, error = result.error) }
                }
            }
        }

        private fun download() {
            val current = state.value
            val media = current.media ?: return
            reduce { copy(isEnqueuing = true) }
            viewModelScope.launch {
                val request =
                    DownloadRequest(
                        url = current.url,
                        preset = current.preset,
                        formatSelector = current.selectedFormatId,
                        audioFormat = AudioFormat.MP3,
                        subtitleLanguages = current.selectedSubtitles.toList(),
                        writeAutoSubtitles = current.writeAutoSubtitles,
                        embedSubtitles = current.embedSubtitles,
                        embedMetadata = current.embedMetadata,
                        embedThumbnail = current.embedThumbnail,
                        trimStartMs = current.trimStartMs,
                        trimEndMs = current.trimEndMs,
                        accurateTrim = current.accurateTrim,
                    )
                val jobId =
                    enqueueUseCase(
                        url = current.url,
                        title = media.title,
                        thumbnailUrl = media.thumbnailUrl,
                        request = request,
                    )
                reduce { copy(isEnqueuing = false) }
                emit(PreviewEffect.Enqueued(jobId))
            }
        }
    }
