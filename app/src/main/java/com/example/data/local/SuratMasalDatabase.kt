package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.FieldCodec
import com.example.data.model.LetterProject
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "letter_projects")
data class LetterProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val letterheadTitle: String,
    val letterheadSubtitle: String,
    val letterheadAddress: String,
    val bodyTemplate: String,
    val fontStyle: String,
    val fieldsJson: String,
    val rowsJson: String,
    val sourceFileName: String?,
    val updatedAt: Long
)

fun LetterProjectEntity.toDomain(): LetterProject = LetterProject(
    id = id,
    title = title,
    category = category,
    letterheadTitle = letterheadTitle,
    letterheadSubtitle = letterheadSubtitle,
    letterheadAddress = letterheadAddress,
    bodyTemplate = bodyTemplate,
    fontStyle = fontStyle,
    fields = FieldCodec.decodeFields(fieldsJson),
    rows = FieldCodec.decodeRows(rowsJson),
    sourceFileName = sourceFileName,
    updatedAt = updatedAt
)

fun LetterProject.toEntity(): LetterProjectEntity = LetterProjectEntity(
    id = id,
    title = title,
    category = category,
    letterheadTitle = letterheadTitle,
    letterheadSubtitle = letterheadSubtitle,
    letterheadAddress = letterheadAddress,
    bodyTemplate = bodyTemplate,
    fontStyle = fontStyle,
    fieldsJson = FieldCodec.encodeFields(fields),
    rowsJson = FieldCodec.encodeRows(rows),
    sourceFileName = sourceFileName,
    updatedAt = updatedAt
)

@Dao
interface LetterProjectDao {
    @Query("SELECT * FROM letter_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LetterProjectEntity>>

    @Query("SELECT COUNT(*) FROM letter_projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LetterProjectEntity): Long

    @Update
    suspend fun update(entity: LetterProjectEntity)

    @Query("DELETE FROM letter_projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [LetterProjectEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SuratMasalDatabase : RoomDatabase() {
    abstract fun letterProjectDao(): LetterProjectDao

    companion object {
        @Volatile
        private var instance: SuratMasalDatabase? = null

        fun getInstance(context: Context): SuratMasalDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SuratMasalDatabase::class.java,
                    "suratmasal.db"
                ).build().also { instance = it }
            }
        }
    }
}
