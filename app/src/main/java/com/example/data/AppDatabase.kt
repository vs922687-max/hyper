package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Teacher::class, StudentClass::class, Student::class, AttendanceRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hajri_database"
                )
                    .addCallback(AppDatabaseCallback(scope))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.attendanceDao())
                }
            }
        }

        suspend fun populateDatabase(dao: AttendanceDao) {
            // Seed a default Teacher
            val defaultTeacher = Teacher(
                email = "teacher@hajri.com",
                name = "Dr. Shashi Prakash",
                department = "Computer Science",
                phone = "+1 (555) 765-4321"
            )
            dao.insertTeacher(defaultTeacher)

            // Seed 3 Student Classes
            val classAId = dao.insertClass(
                StudentClass(
                    className = "Computer Science A",
                    section = "Section 2A",
                    subjectName = "Mobile Application Development",
                    scheduleTime = "Mon, Wed (09:00 AM - 10:30 AM)"
                )
            )

            val classBId = dao.insertClass(
                StudentClass(
                    className = "Web Architecture",
                    section = "Section 4C",
                    subjectName = "Cloud Systems & DevOps",
                    scheduleTime = "Tue, Thu (11:00 AM - 12:30 PM)"
                )
            )

            val classCId = dao.insertClass(
                StudentClass(
                    className = "Database Management",
                    section = "Section 3B",
                    subjectName = "Relational & NoSQL Systems",
                    scheduleTime = "Wed, Fri (02:00 PM - 03:30 PM)"
                )
            )

            // Seed Students for Class A (Mobile App Dev)
            val studentsA = listOf(
                Student(classId = classAId, name = "Aaliyah Sharma", rollNumber = "CS-2026-01", email = "aaliyah@hajri.com"),
                Student(classId = classAId, name = "Aarav Rawat", rollNumber = "CS-2026-02", email = "aarav@hajri.com"),
                Student(classId = classAId, name = "Kabir Deshmukh", rollNumber = "CS-2026-03", email = "kabir@hajri.com"),
                Student(classId = classAId, name = "Meera Sen", rollNumber = "CS-2026-04", email = "meera@hajri.com"),
                Student(classId = classAId, name = "Reyansh Nair", rollNumber = "CS-2026-05", email = "reyansh@hajri.com"),
                Student(classId = classAId, name = "Sanya Varma", rollNumber = "CS-2026-06", email = "sanya@hajri.com"),
                Student(classId = classAId, name = "Vivaan Gupta", rollNumber = "CS-2026-07", email = "vivaan@hajri.com")
            )
            for (stud in studentsA) dao.insertStudent(stud)

            // Seed Students for Class B (Web Architecture)
            val studentsB = listOf(
                Student(classId = classBId, name = "Ananya Reddy", rollNumber = "IT-2026-11", email = "ananya.r@hajri.com"),
                Student(classId = classBId, name = "Devansh Malhotra", rollNumber = "IT-2026-12", email = "devansh@hajri.com"),
                Student(classId = classBId, name = "Ishaan Dutt", rollNumber = "IT-2026-13", email = "ishaan@hajri.com"),
                Student(classId = classBId, name = "Kiara Joshi", rollNumber = "IT-2026-14", email = "kiara@hajri.com"),
                Student(classId = classBId, name = "Rohan Mehta", rollNumber = "IT-2026-15", email = "rohan@hajri.com")
            )
            for (stud in studentsB) dao.insertStudent(stud)

            // Seed Students for Class C (DB Management)
            val studentsC = listOf(
                Student(classId = classCId, name = "Aditya Kulkarni", rollNumber = "DB-2026-21", email = "aditya@hajri.com"),
                Student(classId = classCId, name = "Diya Pillai", rollNumber = "DB-2026-22", email = "diya@hajri.com"),
                Student(classId = classCId, name = "Pranav Patil", rollNumber = "DB-2026-23", email = "pranav@Patil.com"),
                Student(classId = classCId, name = "Sneha Bhat", rollNumber = "DB-2026-24", email = "sneha@hajri.com")
            )
            for (stud in studentsC) dao.insertStudent(stud)
        }
    }
}
