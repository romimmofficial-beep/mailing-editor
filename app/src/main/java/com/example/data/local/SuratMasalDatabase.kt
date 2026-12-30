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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    val htmlContent: String = "",
    val originalDocxPath: String? = null,
    val exactReplacementsJson: String = "[]",
    val pageMarginCss: String? = null,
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
    htmlContent = htmlContent,
    originalDocxPath = originalDocxPath,
    exactReplacements = FieldCodec.decodeExactReplacements(exactReplacementsJson),
    pageMarginCss = pageMarginCss,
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
    htmlContent = htmlContent,
    originalDocxPath = originalDocxPath,
    exactReplacementsJson = FieldCodec.encodeExactReplacements(exactReplacements),
    pageMarginCss = pageMarginCss,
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
    version = 2,
    exportSchema = false
)
abstract class SuratMasalDatabase : RoomDatabase() {
    abstract fun letterProjectDao(): LetterProjectDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE letter_projects ADD COLUMN htmlContent TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE letter_projects ADD COLUMN originalDocxPath TEXT")
                db.execSQL("ALTER TABLE letter_projects ADD COLUMN exactReplacementsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE letter_projects ADD COLUMN pageMarginCss TEXT")
            }
        }

        @Volatile
        private var instance: SuratMasalDatabase? = null

        fun getInstance(context: Context): SuratMasalDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SuratMasalDatabase::class.java,
                    "suratmasal.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
