package com.example.data.repository

import com.example.data.local.LetterProjectDao
import com.example.data.local.SampleTemplates
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.LetterProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LetterRepository(private val dao: LetterProjectDao) {
    val projects: Flow<List<LetterProject>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun seedIfEmpty() {
        if (dao.count() == 0) {
            SampleTemplates.initialProjects().forEach { project ->
                dao.insert(project.toEntity())
            }
        }
    }

    suspend fun saveProject(project: LetterProject): Long {
        val updated = project.copy(updatedAt = System.currentTimeMillis())
        return if (updated.id == 0L) {
            dao.insert(updated.toEntity())
        } else {
            dao.update(updated.toEntity())
            updated.id
        }
    }

    suspend fun deleteProject(id: Long) {
        dao.deleteById(id)
    }
}
