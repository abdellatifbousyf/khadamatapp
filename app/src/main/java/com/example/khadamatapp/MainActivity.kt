package com.example.khadamatapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// ============================================
// الثوابت والألوان
// ============================================
val Blue700 = Color(0xFF1976D2)
val Orange500 = Color(0xFFFF9800)
val LightBlue = Color(0xFFE3F2FD)
val GrayLight = Color(0xFFF5F5F5)
val GrayText = Color(0xFF757575)
val White = Color.White

// ============================================
// نماذج البيانات
// ============================================
data class Category(val id: String = "", val name: String = "", val icon: String = "")
data class Usta(val id: String = "", val name: String = "", val rating: Double = 0.0, val price: String = "", val distance: String = "", val category: String = "", val phone: String = "")
data class UserProfile(val uid: String = "", val email: String = "", val name: String = "", val phone: String = "", val gender: String = "", val userType: String = "", val city: String = "")

// ============================================
// النشاط الرئيسي
// ============================================
class MainActivity : ComponentActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance() // ✅ طريقة صحيحة

        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue700, secondary = Orange500)) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNavigation(auth, db)
                }
            }
        }
    }
}

// ============================================
// نظام التنقل
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(auth: FirebaseAuth, db: FirebaseFirestore) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                onNavigateToRegister = { navController.navigate("user_type") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") },
                onLoginSuccess = { navController.navigate("home") },
                auth = auth
            )
        }
        composable("user_type") {
            UserTypeSelectionScreen(
                onClientSelected = { navController.navigate("register/client") },
                onUstaSelected = { navController.navigate("register/usta") }
            )
        }
        composable(route = "register/{userType}", arguments = listOf(navArgument("userType") { type = NavType.StringType })) { backStackEntry ->
            val userType = backStackEntry.arguments?.getString("userType") ?: "client"
            RegisterScreen(userType = userType, onNavigateToProfile = { navController.navigate("profile_setup") }, auth = auth, db = db)
        }
        composable("profile_setup") {
            ProfileSetupScreen(onComplete = { navController.navigate("home") }, auth = auth, db = db)
        }
        composable("home") {
            HomeScreen(db = db, onCategoryClick = { categoryName -> navController.navigate("services/$categoryName") }, onProfileClick = { navController.navigate("profile") }, onLogout = { auth.signOut(); navController.navigate("login") { popUpTo("home") { inclusive = true } } })
        }
        composable(route = "services/{categoryName}", arguments = listOf(navArgument("categoryName") { type = NavType.StringType })) { backStackEntry ->
            val categoryName = backStackEntry.arguments?.getString("categoryName") ?: "خدمات"
            ServiceListScreen(categoryName = categoryName, db = db, onBackClick = { navController.popBackStack() }, onBookClick = { usta -> navController.navigate("booking/${usta.id}") })
        }
        composable(route = "booking/{ustaId}", arguments = listOf(navArgument("ustaId") { type = NavType.StringType })) { backStackEntry ->
            val ustaId = backStackEntry.arguments?.getString("ustaId") ?: ""
            BookingScreen(ustaId = ustaId, db = db, onBack = { navController.popBackStack() })
        }
        composable("profile") {
            ProfileScreen(auth = auth, db = db, onBack = { navController.popBackStack() }, onLogout = { auth.signOut(); navController.navigate("login") { popUpTo("profile") { inclusive = true } } })
        }
        composable("forgot_password") {
            ForgotPasswordScreen(auth = auth, onBack = { navController.popBackStack() })
        }
    }
}

// ============================================
// 1️⃣ شاشة تسجيل الدخول
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onNavigateToRegister: () -> Unit, onNavigateToForgotPassword: () -> Unit, onLoginSuccess: () -> Unit, auth: FirebaseAuth) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(GrayLight)) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            item {
                Icon(imageVector = Icons.Filled.HomeWork, contentDescription = null, modifier = Modifier.size(100.dp), tint = Blue700)
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = "خدمات منزلية", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Blue700)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "سجل الدخول للمتابعة", style = MaterialTheme.typography.bodyMedium, color = GrayText)
                Spacer(modifier = Modifier.height(48.dp))

                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) })
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })

                // ✅ إصلاح: استخدام Row بدل Modifier.align
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onNavigateToForgotPassword) { Text("هل نسيت كلمة المرور؟", color = Blue700, fontSize = 14.sp) }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(onClick = { isLoading = true; auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { task -> isLoading = false; if (task.isSuccessful) { Toast.makeText(context, "تم تسجيل الدخول", Toast.LENGTH_SHORT).show(); onLoginSuccess() } else { Toast.makeText(context, "خطأ: ${task.exception?.message}", Toast.LENGTH_LONG).show() } } }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp), enabled = !isLoading && email.isNotEmpty() && password.isNotEmpty()) {
                    if (isLoading) CircularProgressIndicator(color = White, modifier = Modifier.size(24.dp)) else Text("تسجيل الدخول", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(onClick = onNavigateToRegister, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)) { Text("إنشاء حساب جديد", fontSize = 16.sp, color = Blue700) }
            }
        }
    }
}

// ============================================
// 2️⃣ شاشة اختيار نوع المستخدم
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserTypeSelectionScreen(onClientSelected: () -> Unit, onUstaSelected: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(GrayLight)) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(imageVector = Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(80.dp), tint = Blue700)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "أهلاً بك!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Blue700)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "اختر نوع الحساب للمتابعة", style = MaterialTheme.typography.bodyLarge, color = GrayText)
            Spacer(modifier = Modifier.height(48.dp))

            Card(modifier = Modifier.fillMaxWidth().height(120.dp).clickable(onClick = onClientSelected).padding(bottom = 16.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = White), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column { Text(text = "عميل", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Blue700); Spacer(modifier = Modifier.height(4.dp)); Text(text = "أبحث عن خدمات منزلية", style = MaterialTheme.typography.bodyMedium, color = GrayText) }
                    Icon(imageVector = Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(48.dp), tint = Blue700)
                }
            }
            Card(modifier = Modifier.fillMaxWidth().height(120.dp).clickable(onClick = onUstaSelected), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = White), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column { Text(text = "مقدم خدمة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Orange500); Spacer(modifier = Modifier.height(4.dp)); Text(text = "أقدم خدماتي للعملاء", style = MaterialTheme.typography.bodyMedium, color = GrayText) }
                    Icon(imageVector = Icons.Filled.Work, contentDescription = null, modifier = Modifier.size(48.dp), tint = Orange500)
                }
            }
        }
    }
}

// ============================================
// 3️⃣ شاشة التسجيل
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(userType: String, onNavigateToProfile: () -> Unit, auth: FirebaseAuth, db: FirebaseFirestore) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("إنشاء حساب جديد") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White)) }) { paddingValues ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp).background(GrayLight), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Text(text = if (userType == "client") "حساب عميل" else "حساب مقدم خدمة", style = MaterialTheme.typography.titleMedium, color = if (userType == "client") Blue700 else Orange500, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) })
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) })
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
                OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("تأكيد كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })

                Button(onClick = { if (password != confirmPassword) { Toast.makeText(context, "كلمات المرور غير متطابقة", Toast.LENGTH_SHORT).show(); return@Button }; isLoading = true; auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task -> isLoading = false; if (task.isSuccessful) { val uid = auth.currentUser?.uid; if (uid != null) { val user = mapOf("uid" to uid, "email" to email, "name" to name, "userType" to userType); db.collection("users").document(uid).set(user).addOnSuccessListener { Toast.makeText(context, "تم إنشاء الحساب", Toast.LENGTH_SHORT).show(); onNavigateToProfile() } } } else { Toast.makeText(context, "خطأ: ${task.exception?.message}", Toast.LENGTH_LONG).show() } } }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp), enabled = !isLoading && name.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                    if (isLoading) CircularProgressIndicator(color = White, modifier = Modifier.size(24.dp)) else Text("متابعة", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================
// 4️⃣ شاشة إعداد الملف الشخصي - ✅ تم الإصلاح
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(onComplete: () -> Unit, auth: FirebaseAuth, db: FirebaseFirestore) {
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("إعداد الملف الشخصي") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White)) }) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp).background(GrayLight), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(24.dp))
            Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(80.dp), tint = Blue700)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "أكمل معلوماتك الشخصية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) })
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) })

            // ✅ إصلاح: استخدام Row بدل Modifier.align(Alignment.Start)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Text(text = "الجنس", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                FilterChip(selected = gender == "male", onClick = { gender = "male" }, label = { Text("ذكر") })
                FilterChip(selected = gender == "female", onClick = { gender = "female" }, label = { Text("أنثى") })
            }
            Spacer(modifier = Modifier.height(32.dp))

            Button(onClick = { isLoading = true; val uid = auth.currentUser?.uid; if (uid != null) { val profile = mapOf("phone" to phone, "city" to city, "gender" to gender); db.collection("users").document(uid).update(profile).addOnSuccessListener { isLoading = false; Toast.makeText(context, "تم الحفظ", Toast.LENGTH_SHORT).show(); onComplete() } }; isLoading = false }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp), enabled = !isLoading && phone.isNotEmpty() && city.isNotEmpty() && gender.isNotEmpty()) {
                if (isLoading) CircularProgressIndicator(color = White, modifier = Modifier.size(24.dp)) else Text("إكمال", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================
// 5️⃣ الشاشة الرئيسية
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: FirebaseFirestore, onCategoryClick: (String) -> Unit, onProfileClick: () -> Unit, onLogout: () -> Unit) {
    val categories = listOf(Category("1", "السباكة", "Plumbing"), Category("2", "الكهرباء", "ElectricalServices"), Category("3", "التنظيف", "CleaningServices"), Category("4", "تكييف", "AcUnit"), Category("5", "الدهان", "Brush"), Category("6", "النقل", "DeliveryDining"))

    Scaffold(topBar = { TopAppBar(title = { Text("خدمات منزلية") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White), actions = { IconButton(onClick = onProfileClick) { Icon(Icons.Filled.Person, contentDescription = "الملف الشخصي", tint = White) }; IconButton(onClick = onLogout) { Icon(Icons.Filled.Logout, contentDescription = "خروج", tint = White) } }) }) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(16.dp).fillMaxSize()) {
            Text(text = "مرحباً بك! 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(text = "ما الخدمة التي تحتاجها؟", style = MaterialTheme.typography.bodyMedium, color = GrayText)
            Spacer(modifier = Modifier.height(24.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(categories, key = { it.id }) { category -> CategoryCard(name = category.name, icon = getIconByName(category.icon), onClick = { onCategoryClick(category.name) }) }
            }
        }
    }
}

// ============================================
// 6️⃣ صفحة قائمة الخدمات
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceListScreen(categoryName: String, db: FirebaseFirestore, onBackClick: () -> Unit, onBookClick: (Usta) -> Unit) {
    val ustas = listOf(Usta("1", "أحمد محمد", 4.8, "150 درهم", "0.5 كم", categoryName, "0600000000"), Usta("2", "كريم علي", 4.5, "200 درهم", "1.2 كم", categoryName, "0600000001"), Usta("3", "يوسف حسن", 4.9, "180 درهم", "2.0 كم", categoryName, "0600000002"))

    Scaffold(topBar = { TopAppBar(title = { Text(categoryName) }, navigationIcon = { IconButton(onClick = onBackClick) { Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White, navigationIconContentColor = White)) }) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(16.dp).fillMaxSize()) {
            Text(text = "قائمة المتخصصين", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) { items(ustas, key = { it.id }) { usta -> UstaCard(usta = usta, onClick = { onBookClick(usta) }) } }
        }
    }
}

// ============================================
// 7️⃣ صفحة الحجز
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(ustaId: String, db: FirebaseFirestore, onBack: () -> Unit) {
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("حجز خدمة") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White)) }) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(16.dp).fillMaxSize()) {
            Text(text = "اختر التاريخ والوقت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("التاريخ") }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(12.dp))
            OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("الوقت") }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(12.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), shape = RoundedCornerShape(12.dp), minLines = 3)
            Button(onClick = { isLoading = true; val booking = mapOf("ustaId" to ustaId, "date" to date, "time" to time, "notes" to notes, "status" to "pending"); db.collection("bookings").add(booking).addOnSuccessListener { isLoading = false; Toast.makeText(context, "تم الحجز", Toast.LENGTH_SHORT).show(); onBack() } }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)) { Text("تأكيد الحجز", fontSize = 16.sp) }
        }
    }
}

// ============================================
// 8️⃣ صفحة الملف الشخصي
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(auth: FirebaseAuth, db: FirebaseFirestore, onBack: () -> Unit, onLogout: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("الملف الشخصي") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White)) }) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(24.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(100.dp), tint = Blue700)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = auth.currentUser?.email ?: "", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onLogout, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Orange500)) { Text("تسجيل الخروج", fontSize = 16.sp) }
        }
    }
}

// ============================================
// 9️⃣ صفحة نسيت كلمة المرور
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(auth: FirebaseAuth, onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(topBar = { TopAppBar(title = { Text("استعادة كلمة المرور") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = White) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Blue700, titleContentColor = White)) }) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(24.dp).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(32.dp))
            Icon(imageVector = Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(80.dp), tint = Blue700)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "أدخل بريدك الإلكتروني", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(32.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { isLoading = true; auth.sendPasswordResetEmail(email).addOnCompleteListener { task -> isLoading = false; if (task.isSuccessful) { Toast.makeText(context, "تم الإرسال", Toast.LENGTH_SHORT).show(); onBack() } } }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)) { Text("إرسال", fontSize = 16.sp) }
        }
    }
}

// ============================================
// المكونات المساعدة
// ============================================
@Composable
fun CategoryCard(name: String, icon: ImageVector, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().aspectRatio(1.2f).clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).background(LightBlue, RoundedCornerShape(16.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(48.dp), tint = Blue700)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun UstaCard(usta: Usta, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(usta.name, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(usta.price, color = Blue700, fontWeight = FontWeight.Bold) }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFFC107)); Spacer(modifier = Modifier.width(4.dp)); Text("${usta.rating}", color = GrayText, fontSize = 14.sp) }; Text(usta.distance, color = GrayText, fontSize = 14.sp) }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Text("احجز الآن", color = Blue700) }
        }
    }
}

@Composable
fun getIconByName(iconName: String): ImageVector {
    return when (iconName) {
        "Plumbing" -> Icons.Filled.Plumbing
        "ElectricalServices" -> Icons.Filled.ElectricalServices
        "CleaningServices" -> Icons.Filled.CleaningServices
        "AcUnit" -> Icons.Filled.AcUnit
        "Brush" -> Icons.Filled.Brush
        "DeliveryDining" -> Icons.Filled.DeliveryDining
        else -> Icons.Filled.Build
    }
}