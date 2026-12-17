package com.kejud.app.data.repository

import com.kejud.app.data.local.RiskAssessmentDao
import com.kejud.app.data.local.RiskAssessmentEntity
import com.kejud.app.domain.model.RiskAssessmentResult
import com.kejud.app.domain.model.UrgencyLevel

interface RiskAssessmentRepository {
    suspend fun save(result: RiskAssessmentResult)
    suspend fun latestUrgency(): UrgencyLevel?
}

class RoomRiskAssessmentRepository(private val dao: RiskAssessmentDao) : RiskAssessmentRepository {

    override suspend fun save(result: RiskAssessmentResult) {
        dao.insert(
            RiskAssessmentEntity(
                evaluatedAt = result.evaluatedAt,
                windowDays = result.windowDays,
                conditionLevel = result.conditionLevel.name,
                treeNode = result.treeNode,
                sawScore = result.sawScore,
                urgencyLevel = result.urgencyLevel.name,
                safetyRuleApplied = result.safetyRuleApplied,
                explainableFactors = result.explainableFactors.joinToString("\n"),
                recommendationText = result.recommendationText
            )
        )
    }

    override suspend fun latestUrgency(): UrgencyLevel? =
        dao.latest()?.let { e -> runCatching { UrgencyLevel.valueOf(e.urgencyLevel) }.getOrNull() }
}
