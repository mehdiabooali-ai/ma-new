package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.jalali.JalaliDate

@Entity(
  tableName = "installments",
  indices = [
    Index(value = ["isPaid", "dueEpochDay"]),
    Index(value = ["seriesId"]),
  ],
)
data class InstallmentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val seriesId: String,
  val title: String,
  val amountToman: Long,
  val installmentNumber: Int,
  val totalInstallments: Int,
  val dueYear: Int,
  val dueMonth: Int,
  val dueDay: Int,
  val dueEpochDay: Long,
  val isPaid: Boolean = false,
  val paidAtMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  fun toJalaliDate(): JalaliDate = JalaliDate(dueYear, dueMonth, dueDay)
}
