package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "teachers")
data class Teacher(
    @PrimaryKey val email: String,
    val name: String,
    val department: String,
    val phone: String
)

@Entity(tableName = "classes")
data class StudentClass(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val className: String,
    val section: String,
    val subjectName: String,
    val scheduleTime: String
)

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = StudentClass::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val name: String,
    val rollNumber: String,
    val email: String
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentClass::class,
            parentColumns = ["id"],
            childColumns = ["classId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val classId: Long,
    val dateString: String, // e.g., "2026-06-21"
    val status: String,    // "Present", "Absent", "Late"
    val timestamp: Long = System.currentTimeMillis()
)
