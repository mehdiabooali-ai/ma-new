package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstallmentDao {

  @Query(
    """
    SELECT * FROM installments
    WHERE isPaid = 0
    ORDER BY dueEpochDay ASC, installmentNumber ASC, id ASC
    """
  )
  fun observeUnpaidInstallments(): Flow<List<InstallmentEntity>>

  @Query(
    """
    SELECT * FROM installments
    WHERE isPaid = 1
    ORDER BY COALESCE(paidAtMillis, createdAtMillis) DESC, dueEpochDay DESC, id DESC
    """
  )
  fun observePaidInstallments(): Flow<List<InstallmentEntity>>

  @Query("SELECT COUNT(*) FROM installments")
  fun observeTotalCount(): Flow<Int>

  @Query("SELECT * FROM installments WHERE id = :id")
  fun observeInstallmentById(id: Long): Flow<InstallmentEntity?>

  @Query(
    """
    SELECT * FROM installments
    WHERE seriesId = :seriesId
    ORDER BY installmentNumber ASC, dueEpochDay ASC
    """
  )
  fun observeSeriesInstallments(seriesId: String): Flow<List<InstallmentEntity>>

  @Query(
    """
    SELECT * FROM installments
    WHERE isPaid = 0
    ORDER BY dueEpochDay ASC, installmentNumber ASC, id ASC
    LIMIT :limit
    """
  )
  suspend fun getUpcomingUnpaidSync(limit: Int): List<InstallmentEntity>

  @Query(
    """
    SELECT * FROM installments
    WHERE isPaid = 0
    ORDER BY dueEpochDay ASC, installmentNumber ASC, id ASC
    """
  )
  suspend fun getAllUnpaidSync(): List<InstallmentEntity>

  @Query("SELECT COUNT(*) FROM installments WHERE isPaid = 0")
  suspend fun getUnpaidCountSync(): Int

  @Query("SELECT * FROM installments WHERE id = :id")
  suspend fun getByIdSync(id: Long): InstallmentEntity?

  @Query("SELECT id FROM installments WHERE seriesId = :seriesId")
  suspend fun getIdsBySeriesIdSync(seriesId: String): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<InstallmentEntity>): List<Long>

  @Query("UPDATE installments SET isPaid = :isPaid, paidAtMillis = :paidAtMillis WHERE id = :id")
  suspend fun updatePaidStatus(id: Long, isPaid: Boolean, paidAtMillis: Long?)

  @Query("DELETE FROM installments WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM installments WHERE seriesId = :seriesId")
  suspend fun deleteBySeriesId(seriesId: String)
}
