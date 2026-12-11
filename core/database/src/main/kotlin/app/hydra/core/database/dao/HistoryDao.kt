package app.hydra.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import app.hydra.core.database.entity.HistoryEntity
import app.hydra.core.model.HistoryStatus
import kotlinx.coroutines.flow.Flow

/** History archive queries (§55). */
@Dao
public interface HistoryDao {

    @Query(
        """
        SELECT * FROM history
        WHERE (:status IS NULL OR status = :status)
          AND (:site IS NULL OR site = :site)
          AND (:query = '' OR title LIKE '%' || :query || '%'
               OR uploader LIKE '%' || :query || '%'
               OR site LIKE '%' || :query || '%')
        ORDER BY
          CASE WHEN :sort = 'OLDEST' THEN completedAt END ASC,
          CASE WHEN :sort = 'NEWEST' THEN completedAt END DESC,
          CASE WHEN :sort = 'SIZE' THEN sizeBytes END DESC,
          CASE WHEN :sort = 'TITLE' THEN title END COLLATE NOCASE ASC
        """,
    )
    public fun pagingSource(
        query: String,
        status: HistoryStatus?,
        site: String?,
        sort: String,
    ): PagingSource<Int, HistoryEntity>

    @Query("SELECT * FROM history WHERE id = :id")
    public fun observeById(id: Long): Flow<HistoryEntity?>

    @Insert
    public suspend fun insert(entity: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id IN (:ids)")
    public suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM history")
    public suspend fun count(): Int

    /** Full-text search over the FTS4 mirror; used by the search bar once it is wired to FTS. */
    @Query(
        """
        SELECT h.* FROM history h
        JOIN history_fts f ON h.id = f.rowid
        WHERE history_fts MATCH :query
        ORDER BY h.completedAt DESC
        """,
    )
    public suspend fun search(query: String): List<HistoryEntity>
}
