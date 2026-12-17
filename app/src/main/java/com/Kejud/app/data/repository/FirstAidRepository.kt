package com.kejud.app.data.repository

import com.kejud.app.data.local.FirstAidDao
import com.kejud.app.data.local.SeedData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class FirstAidContent(
    val doSteps: List<String>,
    val dontSteps: List<String>,
    val myth: String?,
    val seekHelp: String?,
    val bathSafety: String?
)

interface FirstAidRepository {
    fun observe(): Flow<FirstAidContent>
}

/** Panduan dibaca dari Room (luring). Bila tabel kosong, jatuh ke isi seed sehingga panduan tidak pernah kosong. */
class RoomFirstAidRepository(private val dao: FirstAidDao) : FirstAidRepository {
    override fun observe(): Flow<FirstAidContent> = dao.observeAll().map { rows ->
        val source = rows.ifEmpty { SeedData.firstAid }
        fun section(s: String) = source.filter { it.section == s }.sortedBy { it.stepOrder }.map { it.text }
        FirstAidContent(
            doSteps = section(SeedData.DO),
            dontSteps = section(SeedData.DONT),
            myth = section(SeedData.MYTH).firstOrNull(),
            seekHelp = section(SeedData.SEEK_HELP).firstOrNull(),
            bathSafety = section(SeedData.BATH).firstOrNull()
        )
    }
}
