package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsCategoryDao {

    @Query(
        """
        SELECT c.id, c.name, c.description, c.isAiCreated, c.createdAt,
               COUNT(a.id) AS messageCount
        FROM sms_categories c
        LEFT JOIN sms_category_assignments a ON a.categoryId = c.id
        GROUP BY c.id
        ORDER BY messageCount DESC, c.name ASC
        """
    )
    fun observeCategoriesWithCounts(): Flow<List<CategoryWithCount>>

    @Query(
        """
        SELECT c.id, c.name, c.description, c.isAiCreated, c.createdAt,
               COUNT(a.id) AS messageCount
        FROM sms_categories c
        LEFT JOIN sms_category_assignments a ON a.categoryId = c.id
        GROUP BY c.id
        ORDER BY messageCount DESC, c.name ASC
        """
    )
    suspend fun getCategoriesWithCounts(): List<CategoryWithCount>

    @Query("SELECT * FROM sms_categories ORDER BY name ASC")
    suspend fun getAllCategories(): List<SmsCategoryEntity>

    @Query("SELECT * FROM sms_categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): SmsCategoryEntity?

    @Query("SELECT * FROM sms_categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findCategoryByName(name: String): SmsCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(entity: SmsCategoryEntity): Long

    @Query("UPDATE sms_categories SET name = :name, description = :description WHERE id = :id")
    suspend fun updateCategory(id: Long, name: String, description: String)

    @Query("DELETE FROM sms_categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignment(assignment: SmsCategoryAssignmentEntity): Long

    @Query("DELETE FROM sms_category_assignments WHERE smsId = :smsId")
    suspend fun deleteAssignmentBySmsId(smsId: Long)

    @Query("SELECT smsId FROM sms_category_assignments")
    suspend fun getAllAssignedSmsIds(): List<Long>

    @Query(
        """
        SELECT m.id AS smsId, m.threadId, m.address, m.contactName, m.body, m.timestamp,
               m.isOutgoing, c.id AS categoryId, c.name AS categoryName,
               a.isAiAssigned, a.reason, a.assignedAt
        FROM sms_category_assignments a
        INNER JOIN sms_messages m ON m.id = a.smsId
        INNER JOIN sms_categories c ON c.id = a.categoryId
        WHERE (:categoryId IS NULL OR c.id = :categoryId)
        ORDER BY m.timestamp DESC
        LIMIT :limit
        """
    )
    fun observeCategorizedMessages(categoryId: Long?, limit: Int = 500): Flow<List<CategorizedSmsRow>>

    @Query(
        """
        SELECT m.id AS smsId, m.threadId, m.address, m.contactName, m.body, m.timestamp,
               m.isOutgoing, c.id AS categoryId, c.name AS categoryName,
               a.isAiAssigned, a.reason, a.assignedAt
        FROM sms_category_assignments a
        INNER JOIN sms_messages m ON m.id = a.smsId
        INNER JOIN sms_categories c ON c.id = a.categoryId
        WHERE (:categoryId IS NULL OR c.id = :categoryId)
        ORDER BY m.timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun getCategorizedMessages(categoryId: Long?, limit: Int = 500): List<CategorizedSmsRow>

    @Query(
        """
        SELECT m.id AS smsId, m.threadId, m.address, m.contactName, m.body, m.timestamp,
               m.isOutgoing, c.id AS categoryId, c.name AS categoryName,
               a.isAiAssigned, a.reason, a.assignedAt
        FROM sms_category_assignments a
        INNER JOIN sms_messages m ON m.id = a.smsId
        INNER JOIN sms_categories c ON c.id = a.categoryId
        WHERE m.threadId = :threadId
        ORDER BY m.timestamp DESC
        """
    )
    fun observeThreadCategorizedMessages(threadId: Long): Flow<List<CategorizedSmsRow>>

    @Query(
        """
        SELECT * FROM sms_messages
        WHERE (:startMs <= 0 OR timestamp >= :startMs)
          AND (:endMs <= 0 OR timestamp <= :endMs)
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun getSmsInRangeForCategorization(
        startMs: Long,
        endMs: Long,
        limit: Int = 500
    ): List<SmsMessage>
}
