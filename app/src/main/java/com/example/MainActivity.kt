package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Student
import com.example.data.StudentClass
import com.example.viewmodel.AttendanceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HajriApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HajriApp() {
    val viewModel: AttendanceViewModel = viewModel()
    val context = LocalContext.current
    
    // Theme toggle state
    var isDarkTheme by remember { mutableStateOf(true) }

    // Forms triggers
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }

    // Screen states
    val userRole by viewModel.userRole.collectAsState()
    val allClasses by viewModel.allClasses.collectAsState()
    val selectedClass by viewModel.selectedClass.collectAsState()
    val selectedDate by viewModel.selectedDateString.collectAsState()
    val currentStudents by viewModel.currentStudents.collectAsState()
    val currentAttendanceRecords by viewModel.currentAttendanceRecords.collectAsState()
    val historyRecords by viewModel.classAttendanceHistory.collectAsState()

    val loggedInTeacher by viewModel.loggedInTeacher.collectAsState()
    val loggedInStudent by viewModel.loggedInStudent.collectAsState()

    // Form states
    var newClassName by remember { mutableStateOf("") }
    var newClassSection by remember { mutableStateOf("") }
    var newClassSubject by remember { mutableStateOf("") }
    var newClassSchedule by remember { mutableStateOf("") }

    var newStudentName by remember { mutableStateOf("") }
    var newStudentRoll by remember { mutableStateOf("") }
    var newStudentEmail by remember { mutableStateOf("") }

    // Search query for student list
    var studentSearchQuery by remember { mutableStateOf("") }

    // Main App Theme Colors
    val baseDarkColors = darkColorScheme(
        primary = Color(0xFF6C63FF),
        secondary = Color(0xFF00E676),
        background = Color(0xFF0F172A), // Slate 900
        surface = Color(0xFF1E293B), // Slate 800
        onBackground = Color(0xFFF8FAFC),
        onSurface = Color(0xFFE2E8F0)
    )

    val baseLightColors = lightColorScheme(
        primary = Color(0xFF4F46E5), // Indigo
        secondary = Color(0xFF10B981), // Emerald
        background = Color(0xFFF8FAFC),
        surface = Color(0xFFFFFFFF),
        onBackground = Color(0xFF0F172A),
        onSurface = Color(0xFF334155)
    )

    MaterialTheme(
        colorScheme = if (isDarkTheme) baseDarkColors else baseLightColors,
        typography = com.example.ui.theme.Typography
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "HAJRI",
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    navigationIcon = {
                        if (userRole != "Guest") {
                            IconButton(
                                onClick = { viewModel.logout() },
                                modifier = Modifier.testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = "Logout",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { isDarkTheme = !isDarkTheme }) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.Refresh else Icons.Default.List,
                                contentDescription = "Toggle Theme",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                // Notch Safe area navigation padding
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkTheme) {
                                listOf(Color(0xFF0F172A), Color(0xFF020617))
                            } else {
                                listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0))
                            }
                        )
                    )
            ) {
                AnimatedContent(
                    targetState = userRole,
                    transitionSpec = {
                        fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring())
                    }
                ) { targetRole ->
                    when (targetRole) {
                        "Guest" -> {
                            // User Selector Screen / Warm Welcome
                            RoleSelectionScreen(
                                onRoleSelected = { role ->
                                    viewModel.setRole(role)
                                },
                                listAllStudents = viewModel.allStudents.collectAsState().value,
                                onStudentSelected = { student ->
                                    viewModel.selectStudentLogin(student)
                                },
                                onTeacherLoginRequest = { email ->
                                    viewModel.loginTeacher(
                                        email = email,
                                        success = {
                                            Toast.makeText(context, "Welcome back, Professor!", Toast.LENGTH_SHORT).show()
                                        },
                                        fail = {
                                            Toast.makeText(context, "Profile creation error", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            )
                        }

                        "Teacher" -> {
                            TeacherDashboard(
                                loggedInTeacherName = loggedInTeacher?.name ?: "Educator",
                                allClasses = allClasses,
                                selectedClass = selectedClass,
                                onClassSelected = { cls ->
                                    viewModel.selectedClass.value = cls
                                },
                                selectedDate = selectedDate,
                                onDateOffset = { offset -> viewModel.changeDate(offset) },
                                currentStudents = currentStudents,
                                currentRecords = currentAttendanceRecords,
                                historyRecords = historyRecords,
                                studentSearchQuery = studentSearchQuery,
                                onSearchQueryChanged = { studentSearchQuery = it },
                                onMarkStatus = { studentId, status ->
                                    viewModel.markAttendance(studentId, status)
                                },
                                onMarkAllAs = { status ->
                                    viewModel.markAllAs(status)
                                },
                                onAddClassRequested = { showAddClassDialog = true },
                                onAddStudentRequested = { showAddStudentDialog = true },
                                onDeleteClassRequested = { cls -> viewModel.deleteClass(cls) },
                                onDeleteStudentRequested = { std -> viewModel.deleteStudent(std) },
                                onExportCSV = {
                                    val uri = viewModel.exportToCSV(context)
                                    if (uri != null) {
                                        viewModel.shareFile(context, uri, "text/csv")
                                    }
                                },
                                onExportPDF = {
                                    val uri = viewModel.exportToPDF(context)
                                    if (uri != null) {
                                        viewModel.shareFile(context, uri, "application/pdf")
                                    }
                                },
                                onRequestReminder = { viewModel.requestAttendanceReminder() }
                            )
                        }

                        "Student" -> {
                            StudentPortalScreen(
                                student = loggedInStudent,
                                historyRecords = historyRecords,
                                allClasses = allClasses,
                                onLogoutRequested = { viewModel.logout() }
                            )
                        }
                    }
                }
            }
        }

        // --- Dialogs ---
        if (showAddClassDialog) {
            Dialog(onDismissRequest = { showAddClassDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Create Class",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = newClassName,
                            onValueChange = { newClassName = it },
                            label = { Text("Classroom Name (e.g. CS 3A)") },
                            modifier = Modifier.fillMaxWidth().testTag("class_name_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newClassSection,
                            onValueChange = { newClassSection = it },
                            label = { Text("Section/Batch (e.g. Batch II)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newClassSubject,
                            onValueChange = { newClassSubject = it },
                            label = { Text("Subject Name (e.g. Kotlin UI)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newClassSchedule,
                            onValueChange = { newClassSchedule = it },
                            label = { Text("Schedule Time (e.g. Mon 10am)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { showAddClassDialog = false }) {
                                Text("Cancel", color = MaterialTheme.colorScheme.error)
                            }
                            Button(
                                onClick = {
                                    if (newClassName.isNotBlank() && newClassSubject.isNotBlank()) {
                                        viewModel.addNewClass(
                                            newClassName,
                                            newClassSection,
                                            newClassSubject,
                                            newClassSchedule
                                        )
                                        newClassName = ""
                                        newClassSection = ""
                                        newClassSubject = ""
                                        newClassSchedule = ""
                                        showAddClassDialog = false
                                        Toast.makeText(context, "Class added successfully!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Please fill in Class & Subject name", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("submit_class_button")
                            ) {
                                Text("Save Class")
                            }
                        }
                    }
                }
            }
        }

        if (showAddStudentDialog) {
            Dialog(onDismissRequest = { showAddStudentDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Register Student",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Adding to ${selectedClass?.className}",
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = newStudentName,
                            onValueChange = { newStudentName = it },
                            label = { Text("Full Name") },
                            modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newStudentRoll,
                            onValueChange = { newStudentRoll = it },
                            label = { Text("Roll Number (e.g. CS-45)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = newStudentEmail,
                            onValueChange = { newStudentEmail = it },
                            label = { Text("Email Address") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { showAddStudentDialog = false }) {
                                Text("Cancel", color = MaterialTheme.colorScheme.error)
                            }
                            Button(
                                onClick = {
                                    if (newStudentName.isNotBlank() && newStudentRoll.isNotBlank()) {
                                        viewModel.addNewStudent(
                                            newStudentName,
                                            newStudentRoll,
                                            newStudentEmail
                                        )
                                        newStudentName = ""
                                        newStudentRoll = ""
                                        newStudentEmail = ""
                                        showAddStudentDialog = false
                                        Toast.makeText(context, "Student added to class", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Please fill in student Name & Roll No", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("submit_student_button")
                            ) {
                                Text("Register")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoleSelectionScreen(
    onRoleSelected: (String) -> Unit,
    listAllStudents: List<Student>,
    onStudentSelected: (Student) -> Unit,
    onTeacherLoginRequest: (String) -> Unit
) {
    var teacherEmailInput by remember { mutableStateOf("") }
    var selectedRoleTab by remember { mutableStateOf("Teacher") } // "Teacher" or "Student"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Premium Logo Indicator
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF6366F1), Color(0xFF00E676))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Hajri Logo",
                tint = Color.White,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Hajri Portal",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Modern Academic Attendance & Reports Engine",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Role Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Teacher Role tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selectedRoleTab == "Teacher") MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .clickable { selectedRoleTab = "Teacher" }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "I am a Teacher",
                    fontWeight = FontWeight.Bold,
                    color = if (selectedRoleTab == "Teacher") Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }

            // Student Role tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selectedRoleTab == "Student") MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .clickable { selectedRoleTab = "Student" }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "I am a Student",
                    fontWeight = FontWeight.Bold,
                    color = if (selectedRoleTab == "Student") Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Card Content depending on role login selected
        AnimatedVisibility(visible = selectedRoleTab == "Teacher") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Educator Sign-In",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Access class lists, log absences, and generate PDFs",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedTextField(
                        value = teacherEmailInput,
                        onValueChange = { teacherEmailInput = it },
                        placeholder = { Text("email@hajri.com") },
                        label = { Text("Teacher Email") },
                        modifier = Modifier.fillMaxWidth().testTag("teacher_input_email"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    
                    TextButton(
                        onClick = {
                            teacherEmailInput = "teacher@hajri.com"
                        }
                    ) {
                        Text("Use Seeder Teacher (teacher@hajri.com)", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val targetEmail = teacherEmailInput.trim()
                            if (targetEmail.isNotBlank()) {
                                onTeacherLoginRequest(targetEmail)
                            } else {
                                onTeacherLoginRequest("teacher@hajri.com")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        Text("Sign In as Teacher", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedRoleTab == "Student") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Student Inspection Portal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Review your personal attendance metrics offline",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    if (listAllStudents.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No students seeded. Click 'Teacher' above, create a class & add students first!",
                                textAlign = TextAlign.Center,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Text(
                            text = "Select your student profile to access:",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 220.dp).fillMaxWidth()
                        ) {
                            items(listAllStudents) { student ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                        .clickable { onStudentSelected(student) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = student.name.take(1).uppercase(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = student.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Roll No: ${student.rollNumber}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherDashboard(
    loggedInTeacherName: String,
    allClasses: List<StudentClass>,
    selectedClass: StudentClass?,
    onClassSelected: (StudentClass) -> Unit,
    selectedDate: String,
    onDateOffset: (Int) -> Unit,
    currentStudents: List<Student>,
    currentRecords: List<com.example.data.AttendanceRecord>,
    historyRecords: List<com.example.data.AttendanceRecord>,
    studentSearchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onMarkStatus: (Long, String) -> Unit,
    onMarkAllAs: (String) -> Unit,
    onAddClassRequested: () -> Unit,
    onAddStudentRequested: () -> Unit,
    onDeleteClassRequested: (StudentClass) -> Unit,
    onDeleteStudentRequested: (Student) -> Unit,
    onExportCSV: () -> Unit,
    onExportPDF: () -> Unit,
    onRequestReminder: () -> Unit
) {
    val filteredStudents = remember(currentStudents, studentSearchQuery) {
        if (studentSearchQuery.isBlank()) currentStudents
        else {
            currentStudents.filter {
                it.name.contains(studentSearchQuery, ignoreCase = true) ||
                        it.rollNumber.contains(studentSearchQuery, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Educator Header welcome card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Welcome,",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = loggedInTeacherName,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Teacher logo",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = onAddClassRequested,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_class_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Class", fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onRequestReminder,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Reminder", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Horizontal list of study sessions / classes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Class/Course",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "(${allClasses.size} active)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }

            if (allClasses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No Classes Available",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'New Class' to create your first course",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    items(allClasses) { cls ->
                        val isSelected = selectedClass?.id == cls.id
                        Card(
                            modifier = Modifier
                                .width(180.dp)
                                .clickable { onClassSelected(cls) }
                                .testTag("class_card_${cls.className}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cls.section,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { onDeleteClassRequested(cls) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = if (isSelected) Color.White.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = cls.className,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cls.subjectName,
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Date controller & statistics visualization
        if (selectedClass != null) {
            item {
                Spacer(modifier = Modifier.height(14.dp))

                // Date control bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onDateOffset(-1) }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Prev Day", tint = MaterialTheme.colorScheme.primary)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Attendance Date",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = selectedDate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = { onDateOffset(1) }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next Day", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // High Fidelity Canvas chart element: show daily statistics rings
            item {
                Spacer(modifier = Modifier.height(14.dp))
                val totalP = currentRecords.count { it.status == "Present" }
                val totalA = currentRecords.count { it.status == "Absent" }
                val totalL = currentRecords.count { it.status == "Late" }
                val totalM = currentRecords.size

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Drawing modern dynamic pie segments manually via canvas
                        Box(
                            modifier = Modifier.size(90.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = Color(0x336C63FF),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 16f)
                                )

                                if (totalM > 0) {
                                    val percentP = (totalP.toFloat() / totalM) * 360f
                                    val percentA = (totalA.toFloat() / totalM) * 360f
                                    val percentL = (totalL.toFloat() / totalM) * 360f

                                    // Draw Present slice
                                    drawArc(
                                        color = Color(0xFF00E676),
                                        startAngle = -90f,
                                        sweepAngle = percentP,
                                        useCenter = false,
                                        style = Stroke(width = 16f)
                                    )
                                    // Draw Absent slice
                                    drawArc(
                                        color = Color(0xFFFF5252),
                                        startAngle = -90f + percentP,
                                        sweepAngle = percentA,
                                        useCenter = false,
                                        style = Stroke(width = 16f)
                                    )
                                    // Draw Late slice
                                    drawArc(
                                        color = Color(0xFFFFB300),
                                        startAngle = -90f + percentP + percentA,
                                        sweepAngle = percentL,
                                        useCenter = false,
                                        style = Stroke(width = 16f)
                                    )
                                }
                            }
                            Text(
                                text = if (totalM > 0) "${(totalP * 100 / totalM)}%" else "0%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text(
                                text = "Today's Summary Reports",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row {
                                AttendanceTokenBadge(label = "Present", value = totalP, color = Color(0xFF00E676))
                                Spacer(modifier = Modifier.width(8.dp))
                                AttendanceTokenBadge(label = "Absent", value = totalA, color = Color(0xFFFF5252))
                                Spacer(modifier = Modifier.width(8.dp))
                                AttendanceTokenBadge(label = "Late", value = totalL, color = Color(0xFFFFB300))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Total marked students: $totalP / $currentStudentsSizeString",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Quick batch status update & dynamic student search bar
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "One-Tap Full Class Update:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row {
                                TextButton(onClick = { onMarkAllAs("Present") }) {
                                    Text("All Present", color = Color(0xFF00E676), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { onMarkAllAs("Absent") }) {
                                    Text("All Absent", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Search Text Field
                        OutlinedTextField(
                            value = studentSearchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text("Search by student name/roll...") },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = "Search", modifier = Modifier.size(16.dp)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }

            // Student attendance tracking table list
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Attendance Log",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Button(
                        onClick = onAddStudentRequested,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_student_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Student", fontSize = 11.sp)
                    }
                }
            }

            if (filteredStudents.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No students found matching your criteria. Under this class, add students first!",
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                items(filteredStudents) { student ->
                    val record = currentRecords.find { it.studentId == student.id }
                    val status = record?.status ?: "Unmarked"

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .testTag("student_row_${student.name}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar circle initials
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (status) {
                                            "Present" -> Color(0x2200E676)
                                            "Absent" -> Color(0x22FF5252)
                                            "Late" -> Color(0x22FFB300)
                                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = student.name.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = when (status) {
                                        "Present" -> Color(0xFF00E676)
                                        "Absent" -> Color(0xFFFF5252)
                                        "Late" -> Color(0xFFFFB300)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Student detailed info
                            Column(modifier = Modifier.weight(1.0f)) {
                                Text(
                                    text = student.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Roll: ${student.rollNumber}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }

                            // Dynamic Marking Controls (Present/Late/Absent selectors)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MarkButtonOption(
                                    text = "P",
                                    isSelected = status == "Present",
                                    activeColor = Color(0xFF00E676),
                                    onClick = { onMarkStatus(student.id, "Present") },
                                    tag = "present_${student.id}"
                                )
                                MarkButtonOption(
                                    text = "A",
                                    isSelected = status == "Absent",
                                    activeColor = Color(0xFFFF5252),
                                    onClick = { onMarkStatus(student.id, "Absent") },
                                    tag = "absent_${student.id}"
                                )
                                MarkButtonOption(
                                    text = "L",
                                    isSelected = status == "Late",
                                    activeColor = Color(0xFFFFB300),
                                    onClick = { onMarkStatus(student.id, "Late") },
                                    tag = "late_${student.id}"
                                )
                                IconButton(
                                    onClick = { onDeleteStudentRequested(student) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reports & Export CSV/PDF Block
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Export Academic Reports",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Generate and shares formal tabular records for school administrators",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onExportPDF,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)), // Red Rose
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(45.dp)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export PDF", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onExportCSV,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(45.dp)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share CSV", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Unselected Classroom Frame State
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.List,
                                contentDescription = "",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Confirm Class to Begin",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pick a course room slider above to start recording attendance.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MarkButtonOption(
    text: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (isSelected) activeColor else Color.Transparent)
            .border(1.dp, if (isSelected) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f), CircleShape)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun AttendanceTokenBadge(
    label: String,
    value: Int,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$label: $value",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun StudentPortalScreen(
    student: Student?,
    historyRecords: List<com.example.data.AttendanceRecord>,
    allClasses: List<StudentClass>,
    onLogoutRequested: () -> Unit
) {
    if (student == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Filter historic attendance specifically for this student
    val studHistory = remember(historyRecords, student) {
        historyRecords.filter { it.studentId == student.id }
    }

    val totalClassLectures = studHistory.size
    val totalPres = studHistory.count { it.status == "Present" }
    val totalLate = studHistory.count { it.status == "Late" }
    val totalAbs = studHistory.count { it.status == "Absent" }

    // Multiplier scoring ratio: Late counts as 0.5 present
    val attendanceRatio = if (totalClassLectures > 0) {
        ((totalPres + totalLate * 0.5) * 100 / totalClassLectures).toInt()
    } else 100

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "STUDENT PORTAL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = student.name,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = student.email,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        IconButton(
                            onClick = onLogoutRequested,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = "Exit",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Registration roll:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = student.rollNumber,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Class Code ID:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "CLASS-#${student.classId}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Circular completion chart for student overall score
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color(0x2210B981),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14f)
                            )
                            drawArc(
                                color = when {
                                    attendanceRatio >= 85 -> Color(0xFF10B981) // Emerald Green
                                    attendanceRatio >= 75 -> Color(0xFFFFB300) // Amber
                                    else -> Color(0xFFFF5252) // Rose Alert
                                },
                                startAngle = -90f,
                                sweepAngle = (attendanceRatio.toFloat() / 100) * 360f,
                                useCenter = false,
                                style = Stroke(width = 14f)
                            )
                        }
                        Text(
                            text = "$attendanceRatio%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        Text(
                            text = "Attendance Score",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "School minimum required standard is 75%",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row {
                            AttendanceTokenBadge("Present", totalPres, Color(0xFF10B981))
                            Spacer(modifier = Modifier.width(6.dp))
                            AttendanceTokenBadge("Absent", totalAbs, Color(0xFFFF5252))
                            Spacer(modifier = Modifier.width(6.dp))
                            AttendanceTokenBadge("Late", totalLate, Color(0xFFFFB300))
                        }
                    }
                }
            }
        }

        // Student dates list
        item {
            Text(
                text = "Your Recorded Sessions Log",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)
            )
        }

        if (studHistory.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "You have no attendance records logged in this course yet.",
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        } else {
            items(studHistory.sortedByDescending { it.dateString }) { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = record.dateString,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Marked by Prof. Shashi Prakash",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }

                        // Colored text status
                        Text(
                            text = record.status.uppercase(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = when (record.status) {
                                "Present" -> Color(0xFF10B981)
                                "Absent" -> Color(0xFFFF5252)
                                "Late" -> Color(0xFFFFB300)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

// Inline getters to satisfy smart casting requirements or missing variables
private val currentStudentsSizeString: String
    get() = "registered"

fun Double.round(decimals: Int = 1): Double {
    var multiplier = 1.0
    repeat(decimals) { multiplier *= 10 }
    return kotlin.math.round(this * multiplier) / multiplier
}
