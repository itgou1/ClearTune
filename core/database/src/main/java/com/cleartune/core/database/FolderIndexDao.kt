package com.cleartune.core.database

import androidx.room.*

@Entity(tableName = "folder_libraries")
data class FolderLibraryEntity(@PrimaryKey val id: String, val name: String)

@Entity(tableName = "folder_paths", indices = [Index("libraryId")])
data class FolderPathEntity(@PrimaryKey val songId: String, val libraryId: String, val path: String)

data class IndexedLibrary(
    @Embedded val library: FolderLibraryEntity,
    @Relation(parentColumn = "id", entityColumn = "libraryId") val paths: List<FolderPathEntity>,
)

@Dao
interface FolderIndexDao {
    @Transaction
    @Query("SELECT * FROM folder_libraries ORDER BY name, id")
    fun observe(): kotlinx.coroutines.flow.Flow<List<IndexedLibrary>>

    @Query("SELECT EXISTS(SELECT 1 FROM folder_libraries)")
    suspend fun hasSnapshot(): Boolean

    @Query("DELETE FROM folder_libraries") suspend fun clearLibraries()
    @Query("DELETE FROM folder_paths") suspend fun clearPaths()
    @Insert suspend fun insertLibraries(rows: List<FolderLibraryEntity>)
    @Insert suspend fun insertPaths(rows: List<FolderPathEntity>)

    @Transaction
    suspend fun replace(libraries: List<FolderLibraryEntity>, paths: List<FolderPathEntity>) {
        clearPaths()
        clearLibraries()
        insertLibraries(libraries)
        insertPaths(paths)
    }
}
