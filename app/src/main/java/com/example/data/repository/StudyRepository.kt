package com.example.data.repository

import com.example.data.local.dao.StudyDao
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TestEntity
import com.example.data.local.entity.TopicEntity
import com.example.data.local.entity.TopicStatus
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class StudyRepository(private val studyDao: StudyDao) {

    val subjects: Flow<List<SubjectEntity>> = studyDao.observeSubjects()
    val topics: Flow<List<TopicEntity>> = studyDao.observeAllTopics()
    val sessions: Flow<List<StudySessionEntity>> = studyDao.observeStudySessions()
    val tests: Flow<List<TestEntity>> = studyDao.observeTests()

    suspend fun saveSubject(subject: SubjectEntity): Long {
        return if (subject.id == 0L) {
            studyDao.insertSubject(subject)
        } else {
            studyDao.updateSubject(subject)
            subject.id
        }
    }

    suspend fun deleteSubject(subject: SubjectEntity) = studyDao.deleteSubject(subject)

    suspend fun saveTopic(topic: TopicEntity): Long {
        return if (topic.id == 0L) {
            studyDao.insertTopic(topic)
        } else {
            studyDao.updateTopic(topic)
            topic.id
        }
    }

    suspend fun deleteTopic(topic: TopicEntity) = studyDao.deleteTopic(topic)

    suspend fun updateTopicStatus(topic: TopicEntity, newStatus: TopicStatus) {
        val now = System.currentTimeMillis()
        val updated = when (newStatus) {
            TopicStatus.NOT_STARTED -> topic.copy(
                status = TopicStatus.NOT_STARTED.name,
                lastRevisedAt = null,
                nextRevisionAt = null,
                revisionStage = 0,
            )
            TopicStatus.LEARNING -> topic.copy(
                status = TopicStatus.LEARNING.name,
                nextRevisionAt = now + TimeUnit.DAYS.toMillis(1),
                revisionStage = 0,
            )
            TopicStatus.REVISED -> advanceRevision(topic, now)
        }
        studyDao.updateTopic(updated)
    }

    suspend fun markTopicRevisedNow(topic: TopicEntity) {
        studyDao.updateTopic(advanceRevision(topic, System.currentTimeMillis()))
    }

    suspend fun deleteSession(session: StudySessionEntity) = studyDao.deleteStudySession(session)

    suspend fun saveTest(test: TestEntity): Long {
        return if (test.id == 0L) {
            studyDao.insertTest(test)
        } else {
            studyDao.updateTest(test)
            test.id
        }
    }

    suspend fun deleteTest(test: TestEntity) = studyDao.deleteTest(test)

    companion object {
        val REVISION_INTERVAL_DAYS = listOf(1, 3, 7, 14)

        fun advanceRevision(topic: TopicEntity, nowMillis: Long): TopicEntity {
            val nextStage = (topic.revisionStage + 1).coerceAtMost(REVISION_INTERVAL_DAYS.size)
            val days = REVISION_INTERVAL_DAYS[(nextStage - 1).coerceIn(0, REVISION_INTERVAL_DAYS.lastIndex)]
            return topic.copy(
                status = TopicStatus.REVISED.name,
                lastRevisedAt = nowMillis,
                nextRevisionAt = nowMillis + TimeUnit.DAYS.toMillis(days.toLong()),
                revisionStage = nextStage,
            )
        }

        fun nextIntervalLabel(stage: Int): String {
            return when (stage) {
                0 -> "1 day"
                1 -> "1 day"
                2 -> "3 days"
                3 -> "7 days"
                else -> "14 days"
            }
        }
    }
}
