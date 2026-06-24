package com.example.viewmodel

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = AttendanceRepository(database.attendanceDao())

    // --- State Managers ---
    val userRole = MutableStateFlow("Teacher") // "Teacher", "Student", "Guest"
    val loggedInTeacher = MutableStateFlow<Teacher?>(null)
    val loggedInStudent = MutableStateFlow<Student?>(null)

    val allClasses: StateFlow<List<StudentClass>> = repository.allClasses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStudents: StateFlow<List<Student>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedClass = MutableStateFlow<StudentClass?>(null)
    
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val selectedDateString = MutableStateFlow(sdf.format(Date()))

    // Current student list for selected class
    val currentStudents: StateFlow<List<Student>> = selectedClass
        .flatMapLatest { studentClass ->
            if (studentClass != null) {
                repository.getStudentsForClass(studentClass.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current attendance records for selected class on selected date
    val currentAttendanceRecords: StateFlow<List<AttendanceRecord>> = combine(
        selectedClass,
        selectedDateString
    ) { studentClass, dateStr ->
        studentClass to dateStr
    }.flatMapLatest { (studentClass, dateStr) ->
        if (studentClass != null) {
            repository.getAttendanceForClassOnDate(studentClass.id, dateStr)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All historic attendance records for reports
    val classAttendanceHistory: StateFlow<List<AttendanceRecord>> = selectedClass
        .flatMapLatest { studentClass ->
            if (studentClass != null) {
                repository.getAttendanceForClass(studentClass.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Create Notification Channel
        createNotificationChannel()
        // Try to pre-login template teacher for easier demo flow
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // If seeder is still running, check periodically
                var limit = 0
                while (limit < 10) {
                    val teacher = repository.getTeacherByEmail("teacher@hajri.com")
                    if (teacher != null) {
                        loggedInTeacher.value = teacher
                        break
                    }
                    Thread.sleep(500)
                    limit++
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- Authentication ---
    fun setRole(role: String) {
        userRole.value = role
        if (role == "Teacher") {
            viewModelScope.launch(Dispatchers.IO) {
                val t = repository.getTeacherByEmail("teacher@hajri.com")
                if (t != null) {
                    loggedInTeacher.value = t
                }
            }
            loggedInStudent.value = null
        } else if (role == "Student") {
            loggedInTeacher.value = null
            // Select template student
            viewModelScope.launch(Dispatchers.IO) {
                repository.allStudents.collectLatest { list ->
                    if (list.isNotEmpty() && loggedInStudent.value == null) {
                        loggedInStudent.value = list.first()
                    }
                }
            }
        }
    }

    fun loginTeacher(email: String, success: () -> Unit, fail: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val teacher = repository.getTeacherByEmail(email)
            if (teacher != null) {
                loggedInTeacher.value = teacher
                userRole.value = "Teacher"
                viewModelScope.launch(Dispatchers.Main) { success() }
            } else {
                // If it doesn't exist, create a dynamic profile
                val name = email.split("@").first().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                val newTeacher = Teacher(email, name, "Engineering", "+1 234-567")
                repository.insertTeacher(newTeacher)
                loggedInTeacher.value = newTeacher
                userRole.value = "Teacher"
                viewModelScope.launch(Dispatchers.Main) { success() }
            }
        }
    }

    fun selectStudentLogin(student: Student) {
        loggedInStudent.value = student
        userRole.value = "Student"
        // Also automatically pre-select the student's class to view reports!
        viewModelScope.launch(Dispatchers.IO) {
            val classes = database.attendanceDao().getAllClasses().first()
            val matched = classes.find { it.id == student.classId }
            if (matched != null) {
                selectedClass.value = matched
            }
        }
    }

    fun logout() {
        loggedInTeacher.value = null
        loggedInStudent.value = null
        userRole.value = "Guest"
    }

    // --- Class & Student Creation ---
    fun addNewClass(className: String, section: String, subjectName: String, schedule: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val newClass = StudentClass(
                className = className,
                section = section,
                subjectName = subjectName,
                scheduleTime = schedule
            )
            val newId = repository.insertClass(newClass)
            if (selectedClass.value == null) {
                selectedClass.value = newClass.copy(id = newId)
            }
            triggerNotification("Class Created", "Successfully added course $className ($section)")
        }
    }

    fun addNewStudent(name: String, rollNo: String, email: String) {
        val currentC = selectedClass.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val s = Student(classId = currentC.id, name = name, rollNumber = rollNo, email = email)
            repository.insertStudent(s)
            triggerNotification("Student Registered", "Registered $name under roll number $rollNo")
        }
    }

    fun deleteClass(studentClass: StudentClass) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteClass(studentClass)
            if (selectedClass.value?.id == studentClass.id) {
                selectedClass.value = null
            }
        }
    }

    fun deleteStudent(student: Student) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteStudent(student)
        }
    }

    // --- Core Attendance Actions ---
    fun markAttendance(studentId: Long, status: String) {
        val currentC = selectedClass.value ?: return
        val dateStr = selectedDateString.value
        viewModelScope.launch(Dispatchers.IO) {
            val existingRecords = currentAttendanceRecords.value
            val match = existingRecords.find { it.studentId == studentId }
            val record = AttendanceRecord(
                id = match?.id ?: 0,
                studentId = studentId,
                classId = currentC.id,
                dateString = dateStr,
                status = status
            )
            repository.upsertAttendanceRecord(record)
        }
    }

    fun markAllAs(status: String) {
        val currentC = selectedClass.value ?: return
        val dateStr = selectedDateString.value
        val students = currentStudents.value
        if (students.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val existingRecords = currentAttendanceRecords.value
            val list = students.map { student ->
                val match = existingRecords.find { it.studentId == student.id }
                AttendanceRecord(
                    id = match?.id ?: 0,
                    studentId = student.id,
                    classId = currentC.id,
                    dateString = dateStr,
                    status = status
                )
            }
            repository.upsertAttendanceRecords(list)
            triggerNotification("Attendance Saved", "Entire class marked as $status for $dateStr")
        }
    }

    fun changeDate(offsetDays: Int) {
        val sdfFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        try {
            val current = sdfFormat.parse(selectedDateString.value) ?: Date()
            val cal = Calendar.getInstance()
            cal.time = current
            cal.add(Calendar.DATE, offsetDays)
            selectedDateString.value = sdfFormat.format(cal.time)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setSpecificDate(date: String) {
        selectedDateString.value = date
    }

    // --- CSV & PDF Export Code ---
    fun exportToCSV(context: Context): Uri? {
        val cls = selectedClass.value ?: return null
        val students = currentStudents.value
        val history = classAttendanceHistory.value

        if (students.isEmpty()) {
            Toast.makeText(context, "No students to export", Toast.LENGTH_SHORT).show()
            return null
        }

        // Get unique dates
        val dates = history.map { it.dateString }.distinct().sorted()

        val csvBuilder = StringBuilder()
        // Header Row: Roll Number, Name, Emails, [Dates...], Present %
        csvBuilder.append("Roll Number,Student Name,Email Address")
        for (date in dates) {
            csvBuilder.append(",$date")
        }
        csvBuilder.append(",Present %,Absent %,Late %\n")

        // Rows
        for (student in students) {
            csvBuilder.append("\"${student.rollNumber}\",\"${student.name}\",\"${student.email}\"")
            val studHistory = history.filter { it.studentId == student.id }
            var presentCount = 0
            var absentCount = 0
            var lateCount = 0

            for (date in dates) {
                val record = studHistory.find { it.dateString == date }
                val status = record?.status ?: "-"
                csvBuilder.append(",$status")

                when (status) {
                    "Present" -> presentCount++
                    "Absent" -> absentCount++
                    "Late" -> lateCount++
                }
            }

            val total = studHistory.size
            if (total > 0) {
                val pPct = (presentCount * 100) / total
                val aPct = (absentCount * 100) / total
                val lPct = (lateCount * 100) / total
                csvBuilder.append(",$pPct%,$aPct%,$lPct%\n")
            } else {
                csvBuilder.append(",0%,0%,0%\n")
            }
        }

        return try {
            val dir = File(context.cacheDir, "exports")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "Hajri_Report_${cls.className.replace(" ", "_")}.csv")
            FileOutputStream(file).use { out ->
                out.write(csvBuilder.toString().toByteArray())
            }
            triggerNotification("CSV Report Generated", "Ready to share CSV Report for ${cls.className}")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportToPDF(context: Context): Uri? {
        val cls = selectedClass.value ?: return null
        val students = currentStudents.value
        val history = classAttendanceHistory.value

        if (students.isEmpty()) {
            Toast.makeText(context, "No student data found", Toast.LENGTH_SHORT).show()
            return null
        }

        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 standard width in points
        val pageHeight = 842 // A4 standard height in points
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val textPaint = Paint()

        // Background Frame Color
        paint.color = Color.parseColor("#F5F7FA")
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), paint)

        // Top Decorative Gradient Header Box
        paint.color = Color.parseColor("#1A365D") // Indigo
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 150f, paint)

        // Header Title
        textPaint.color = Color.WHITE
        textPaint.textSize = 24f
        textPaint.isFakeBoldText = true
        canvas.drawText("HAJRI ATTENDANCE SUMMARY", 40f, 65f, textPaint)

        // Header Sub-details
        textPaint.textSize = 12f
        textPaint.isFakeBoldText = false
        textPaint.color = Color.parseColor("#D9E2EC")
        canvas.drawText("Course: ${cls.subjectName} (${cls.className}) - ${cls.section}", 40f, 95f, textPaint)
        canvas.drawText("Schedule: ${cls.scheduleTime}", 40f, 115f, textPaint)
        canvas.drawText("Report Generated: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}", 40f, 135f, textPaint)

        // Draw Table headers
        var yPos = 190f
        paint.color = Color.parseColor("#E4E7EB")
        canvas.drawRect(30f, yPos, (pageWidth - 30).toFloat(), yPos + 30f, paint)

        textPaint.color = Color.parseColor("#243E56")
        textPaint.isFakeBoldText = true
        textPaint.textSize = 10f
        canvas.drawText("ROLL NUMBER", 40f, yPos + 18f, textPaint)
        canvas.drawText("STUDENT NAME", 140f, yPos + 18f, textPaint)
        canvas.drawText("PRESENT", 320f, yPos + 18f, textPaint)
        canvas.drawText("ABSENT", 380f, yPos + 18f, textPaint)
        canvas.drawText("LATE", 440f, yPos + 18f, textPaint)
        canvas.drawText("RATIO (%)", 500f, yPos + 18f, textPaint)

        // Draw Table Row Divider
        paint.color = Color.parseColor("#BCCCDC")
        paint.strokeWidth = 1f
        canvas.drawLine(30f, yPos + 30f, (pageWidth - 30).toFloat(), yPos + 30f, paint)

        yPos += 30f
        textPaint.isFakeBoldText = false
        textPaint.color = Color.parseColor("#486581")

        for (student in students) {
            if (yPos > pageHeight - 80) break // Simple pagination prevention

            val studHistory = history.filter { it.studentId == student.id }
            val presents = studHistory.count { it.status == "Present" }
            val absents = studHistory.count { it.status == "Absent" }
            val lates = studHistory.count { it.status == "Late" }
            val total = studHistory.size
            val ratio = if (total > 0) ((presents + lates * 0.5) * 100 / total).toInt() else 0

            // Alternate backgrounds
            paint.color = if (students.indexOf(student) % 2 == 0) Color.WHITE else Color.parseColor("#F0F4F8")
            canvas.drawRect(30f, yPos, (pageWidth - 30).toFloat(), yPos + 25f, paint)

            canvas.drawText(student.rollNumber, 40f, yPos + 16f, textPaint)
            textPaint.isFakeBoldText = true
            textPaint.color = Color.parseColor("#102A43")
            canvas.drawText(student.name, 140f, yPos + 16f, textPaint)
            textPaint.isFakeBoldText = false
            textPaint.color = Color.parseColor("#486581")

            canvas.drawText(presents.toString(), 335f, yPos + 16f, textPaint)
            canvas.drawText(absents.toString(), 395f, yPos + 16f, textPaint)
            canvas.drawText(lates.toString(), 450f, yPos + 16f, textPaint)

            // Dynamic color for attendance ratio
            val ratioColor = when {
                ratio >= 80 -> "#243E56" // Green (using dark text colors here or system standard)
                ratio >= 50 -> "#627D98" // Yellow / Grey
                else -> "#9E2A2B" // Red
            }
            textPaint.color = Color.parseColor(ratioColor)
            textPaint.isFakeBoldText = true
            canvas.drawText("$ratio%", 508f, yPos + 16f, textPaint)
            textPaint.isFakeBoldText = false
            textPaint.color = Color.parseColor("#486581")

            yPos += 25f
        }

        // Draw Footer
        paint.color = Color.parseColor("#1A365D")
        canvas.drawRect(30f, pageHeight - 50f, (pageWidth - 30).toFloat(), pageHeight - 48f, paint)

        textPaint.color = Color.parseColor("#829AB1")
        textPaint.textSize = 8f
        canvas.drawText("Hajri Attendance Tracker - Created elegantly with Kotlin & Compose PDF Engine.", 40f, pageHeight - 35f, textPaint)
        canvas.drawText("Confidential Academic Report", (pageWidth - 170).toFloat(), pageHeight - 35f, textPaint)

        pdfDocument.finishPage(page)

        return try {
            val dir = File(context.cacheDir, "exports")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "Hajri_Report_${cls.className.replace(" ", "_")}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()
            triggerNotification("PDF Report Generated", "PDF downloaded successfully for ${cls.className}")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    fun shareFile(context: Context, fileUri: Uri, fileType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = fileType
            putExtra(Intent.EXTRA_STREAM, fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Hajri PDF Report via:")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    // --- Local Reminders (System Notifications) ---
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Hajri Notifications"
            val descriptionText = "Channel for attendance logging alerts and class reminders"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("AttendanceChannel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun triggerNotification(title: String, message: String) {
        try {
            val context = getApplication<Application>()
            val builder = NotificationCompat.Builder(context, "AttendanceChannel")
                .setSmallIcon(android.R.drawable.ic_menu_today) // System fallback icon
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun requestAttendanceReminder() {
        triggerNotification(
            "Take Attendance Reminder!",
            "It is time to mark attendance for today's classes! Open Hajri now to record student presents/absents."
        )
    }
}
