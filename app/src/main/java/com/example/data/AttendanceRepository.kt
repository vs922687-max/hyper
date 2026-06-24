package com.example.data

import kotlinx.coroutines.flow.Flow

class AttendanceRepository(private val dao: AttendanceDao) {

    // --- Teacher Actions ---
    suspend fun getTeacherByEmail(email: String): Teacher? = dao.getTeacherByEmail(email)
    suspend fun insertTeacher(teacher: Teacher) = dao.insertTeacher(teacher)

    // --- Classes Actions ---
    val allClasses: Flow<List<StudentClass>> = dao.getAllClasses()
    suspend fun insertClass(studentClass: StudentClass): Long = dao.insertClass(studentClass)
    suspend fun deleteClass(studentClass: StudentClass) = dao.deleteClass(studentClass)

    // --- Students Actions ---
    fun getStudentsForClass(classId: Long): Flow<List<Student>> = dao.getStudentsForClass(classId)
    val allStudents: Flow<List<Student>> = dao.getAllStudents()
    suspend fun insertStudent(student: Student): Long = dao.insertStudent(student)
    suspend fun deleteStudent(student: Student) = dao.deleteStudent(student)

    // --- Attendance Records Actions ---
    fun getAttendanceForClassOnDate(classId: Long, dateString: String): Flow<List<AttendanceRecord>> =
        dao.getAttendanceForClassOnDate(classId, dateString)

    fun getAttendanceForClass(classId: Long): Flow<List<AttendanceRecord>> =
        dao.getAttendanceForClass(classId)

    fun getAttendanceForStudent(studentId: Long): Flow<List<AttendanceRecord>> =
        dao.getAttendanceForStudent(studentId)

    suspend fun upsertAttendanceRecord(record: AttendanceRecord) = dao.insertAttendanceRecord(record)
    suspend fun upsertAttendanceRecords(records: List<AttendanceRecord>) = dao.insertAttendanceRecords(records)
    suspend fun clearAttendanceForClassOnDate(classId: Long, dateString: String) =
        dao.clearAttendanceForClassOnDate(classId, dateString)
}
