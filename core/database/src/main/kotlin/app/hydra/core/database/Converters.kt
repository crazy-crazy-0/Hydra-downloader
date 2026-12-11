package app.hydra.core.database

import androidx.room.TypeConverter
import app.hydra.core.model.EngineInstallStatus
import app.hydra.core.model.EngineModule
import app.hydra.core.model.ErrorCode
import app.hydra.core.model.HistoryStatus
import app.hydra.core.model.JobState
import app.hydra.core.model.PauseReason

/** Enums are stored as stable string names, never ordinals (§54). */
public class Converters {
    @TypeConverter
    public fun jobStateToString(value: JobState?): String? = value?.name

    @TypeConverter
    public fun stringToJobState(value: String?): JobState? =
        value?.let { name ->
            JobState.entries.firstOrNull { it.name == name }
        }

    @TypeConverter
    public fun pauseReasonToString(value: PauseReason?): String? = value?.name

    @TypeConverter
    public fun stringToPauseReason(value: String?): PauseReason? =
        value?.let { name ->
            PauseReason.entries.firstOrNull { it.name == name }
        }

    @TypeConverter
    public fun errorCodeToString(value: ErrorCode?): String? = value?.name

    @TypeConverter
    public fun stringToErrorCode(value: String?): ErrorCode? =
        value?.let { name ->
            ErrorCode.entries.firstOrNull { it.name == name }
        }

    @TypeConverter
    public fun historyStatusToString(value: HistoryStatus?): String? = value?.name

    @TypeConverter
    public fun stringToHistoryStatus(value: String?): HistoryStatus? =
        value?.let { name ->
            HistoryStatus.entries.firstOrNull { it.name == name }
        }

    @TypeConverter
    public fun engineModuleToString(value: EngineModule?): String? = value?.name

    @TypeConverter
    public fun stringToEngineModule(value: String?): EngineModule? =
        value?.let { name ->
            EngineModule.entries.firstOrNull { it.name == name }
        }

    @TypeConverter
    public fun installStatusToString(value: EngineInstallStatus?): String? = value?.name

    @TypeConverter
    public fun stringToInstallStatus(value: String?): EngineInstallStatus? =
        value?.let { name ->
            EngineInstallStatus.entries.firstOrNull { it.name == name }
        }
}
