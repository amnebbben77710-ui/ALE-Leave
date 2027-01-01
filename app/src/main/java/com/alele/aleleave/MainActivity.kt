package com.alele.aleleave

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Ink = Color(0xFF101014)
private val Panel = Color(0xFF1D1B20)
private val Panel2 = Color(0xFF28252B)
private val Gold = Color(0xFFD8AD55)
private val Muted = Color(0xFFB9B2A5)
private val SeatEmpty = Color(0xFF37333A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ALELeaveApp() }
    }
}

private data class Room(
    val id: Int,
    val name: String,
    val topic: String,
    val seats: Int,
    val locked: Boolean,
    val password: String,
    val host: String,
    val listeners: Int,
    val systemEnabled: Boolean = true,
    val occupied: Set<Int> = setOf(1, 2, 4)
)

@Composable
fun ALELeaveApp() {
    val rooms = remember {
        mutableStateListOf(
            Room(1, "السهرانين", "تعرف على أصدقاء جدد", 10, false, "", "مضيف الغرفة", 128),
            Room(2, "مجلس الأصدقاء", "جلسة ودية وموسيقى", 15, false, "", "صاحب الغرفة", 76),
            Room(3, "استراحة النجوم", "غرفة خاصة للأصدقاء", 5, true, "1234", "المضيف", 24),
            Room(4, "عالم الموسيقى", "شاركنا الاستماع", 20, false, "", "المضيف", 91)
        )
    }
    var page by remember { mutableStateOf("rooms") }
    var selectedRoomId by remember { mutableIntStateOf(-1) }
    var pendingRoom by remember { mutableStateOf<Room?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var showAdmin by remember { mutableStateOf(false) }
    var systemAll by remember { mutableStateOf(true) }
    var cycleSeconds by remember { mutableLongStateOf(12L * 60L * 60L) }
    val favorites = remember { mutableStateListOf<Int>() }

    LaunchedEffect(showAdmin) {
        while (showAdmin) {
            delay(1000)
            cycleSeconds = if (cycleSeconds <= 1L) 12L * 60L * 60L else cycleSeconds - 1L
        }
    }

    val selectedRoom = rooms.firstOrNull { it.id == selectedRoomId }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Gold, onPrimary = Ink, background = Ink, surface = Panel,
        onBackground = Color.White, onSurface = Color.White, secondary = Gold
    )) {
        if (selectedRoom != null) {
            RoomScreen(
                room = selectedRoom,
                onBack = { selectedRoomId = -1 },
                onToggleSeat = { seat ->
                    val index = rooms.indexOfFirst { it.id == selectedRoom.id }
                    if (index >= 0) {
                        val current = rooms[index]
                        val changed = current.occupied.toMutableSet()
                        if (seat in changed) changed.remove(seat) else changed.add(seat)
                        rooms[index] = current.copy(occupied = changed)
                    }
                },
                onToggleFavorite = {
                    if (selectedRoom.id in favorites) favorites.remove(selectedRoom.id)
                    else favorites.add(selectedRoom.id)
                },
                isFavorite = selectedRoom.id in favorites
            )
        } else if (showAdmin) {
            OwnerPanel(
                rooms = rooms,
                systemAll = systemAll,
                onSystemAll = { enabled ->
                    systemAll = enabled
                    rooms.indices.forEach { i -> rooms[i] = rooms[i].copy(systemEnabled = enabled) }
                },
                onRoomSystem = { id, enabled ->
                    val index = rooms.indexOfFirst { it.id == id }
                    if (index >= 0) rooms[index] = rooms[index].copy(systemEnabled = enabled)
                },
                cycleSeconds = cycleSeconds,
                onBack = { showAdmin = false }
            )
        } else {
            Scaffold(
                containerColor = Ink,
                bottomBar = {
                    NavigationBar(containerColor = Panel) {
                        NavigationBarItem(selected = page == "rooms", onClick = { page = "rooms" }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") })
                        NavigationBarItem(selected = page == "favorites", onClick = { page = "favorites" }, icon = { Icon(Icons.Default.Favorite, null) }, label = { Text("المفضلة") })
                        NavigationBarItem(selected = page == "wallet", onClick = { page = "wallet" }, icon = { Icon(Icons.Default.Star, null) }, label = { Text("النقاط") })
                        NavigationBarItem(selected = page == "profile", onClick = { page = "profile" }, icon = { Icon(Icons.Default.Person, null) }, label = { Text("حسابي") })
                    }
                },
                floatingActionButton = {
                    if (page == "rooms") FloatingActionButton(onClick = { showCreate = true }, containerColor = Gold, contentColor = Ink) {
                        Icon(Icons.Default.Add, contentDescription = "إنشاء غرفة")
                    }
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    Header()
                    when (page) {
                        "rooms" -> RoomDirectory(rooms, onRoom = { room ->
                            if (room.locked) {
                                pendingRoom = room
                                passwordInput = ""
                                showPassword = true
                            } else selectedRoomId = room.id
                        })
                        "favorites" -> RoomDirectory(rooms.filter { it.id in favorites }, onRoom = { selectedRoomId = it.id }, title = "الغرف المفضلة")
                        "wallet" -> WalletScreen()
                        else -> ProfileScreen(onAdmin = { showAdmin = true })
                    }
                }
            }
        }

        if (showCreate) {
            CreateRoomDialog(onDismiss = { showCreate = false }, onCreate = { name, topic, seats, locked, pass ->
                val nextId = (rooms.maxOfOrNull { it.id } ?: 0) + 1
                rooms.add(0, Room(nextId, name, topic, seats, locked, pass, "أنت", 1, systemAll, emptySet()))
                showCreate = false
            })
        }

        if (showPassword && pendingRoom != null) {
            AlertDialog(
                onDismissRequest = { showPassword = false },
                containerColor = Panel,
                title = { Text("غرفة مقفلة", color = Gold) },
                text = {
                    Column {
                        Text("أدخل كلمة مرور الغرفة للمتابعة", color = Muted)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("كلمة المرور") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (passwordInput == pendingRoom?.password) {
                            selectedRoomId = pendingRoom!!.id
                            showPassword = false
                            pendingRoom = null
                        }
                    }) { Text("دخول", color = Gold) }
                },
                dismissButton = { TextButton(onClick = { showPassword = false }) { Text("إلغاء") } }
            )
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("ALE LEAVE", color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text("مجتمعك الصوتي", color = Muted, fontSize = 12.sp)
        }
        Surface(color = Panel2, shape = RoundedCornerShape(50)) {
            Text("نسخة تجريبية", color = Gold, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), fontSize = 11.sp)
        }
    }
}

@Composable
private fun RoomDirectory(rooms: List<Room>, onRoom: (Room) -> Unit, title: String = "الغرف الصوتية") {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    val visibleRooms = rooms.filter { room ->
        (room.name.contains(query, ignoreCase = true) || room.topic.contains(query, ignoreCase = true) || room.host.contains(query, ignoreCase = true)) &&
        when (filter) {
            "مفتوحة" -> !room.locked
            "مقفلة" -> room.locked
            else -> true
        }
    }
    Column(Modifier.fillMaxSize()) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        Text("اكتشف الغرف وانضم إلى مجتمعك", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true, label = { Text("ابحث عن غرفة أو مضيف") },
            leadingIcon = { Icon(Icons.Default.Person, null, tint = Gold) }
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الكل", "مفتوحة", "مقفلة").forEach { option ->
                FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option) })
            }
        }
        if (visibleRooms.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("لا توجد غرف مطابقة", color = Muted) }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(visibleRooms, key = { it.id }) { room ->
                    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { onRoom(room) }) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(48.dp).background(Gold.copy(alpha = .14f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Mic, null, tint = Gold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(room.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text(room.topic, color = Muted, fontSize = 12.sp)
                                }
                                if (room.locked) Icon(Icons.Default.Lock, null, tint = Gold)
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("●  ${room.listeners} مستمع", color = Muted, fontSize = 12.sp)
                                Text("${room.occupied.size}/${room.seats} مقعد", color = Gold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomScreen(room: Room, onBack: () -> Unit, onToggleSeat: (Int) -> Unit, onToggleFavorite: () -> Unit, isFavorite: Boolean) {
    var micRequest by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf("أهلاً بالجميع 👋", "نورتوا الغرفة") }
    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Gold) }
            Column(Modifier.weight(1f)) {
                Text(room.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("${room.listeners} مستمع • ${room.topic}", color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = onToggleFavorite) { Icon(Icons.Default.Favorite, null, tint = if (isFavorite) Gold else Muted) }
        }
        Surface(color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("مقاعد المتحدثين", color = Gold, fontWeight = FontWeight.Bold)
                Text("واجهة المقاعد — الحجز محلي في هذه النسخة", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                val columns = 5
                val rows = (room.seats + columns - 1) / columns
                repeat(rows) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        repeat(columns) { col ->
                            val seat = row * columns + col + 1
                            if (seat <= room.seats) {
                                val occupied = seat in room.occupied
                                Column(Modifier.weight(1f).padding(3.dp).clickable { onToggleSeat(seat) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(39.dp).background(if (occupied) Gold.copy(alpha = .2f) else SeatEmpty, CircleShape), contentAlignment = Alignment.Center) {
                                        if (occupied) Icon(Icons.Default.Person, null, tint = Gold) else Text("+", color = Muted, fontSize = 20.sp)
                                    }
                                    Text(if (occupied) "متحدث" else "مقعد $seat", color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center)
                                }
                            } else Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        RoomCommunityTools(room.name)
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("محادثة الغرفة", color = Gold, fontWeight = FontWeight.Bold)
            Text("الدردشة تجريبية محلية", color = Muted, fontSize = 10.sp)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(messages) { item ->
                Surface(color = Panel2, shape = RoundedCornerShape(12.dp)) {
                    Text(item, color = Color.White, modifier = Modifier.fillMaxWidth().padding(10.dp), fontSize = 13.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = message, onValueChange = { message = it }, modifier = Modifier.weight(1f),
                singleLine = true, label = { Text("اكتب رسالة") }
            )
            IconButton(onClick = {
                if (message.isNotBlank()) { messages.add("أنت: ${message.trim()}"); message = "" }
            }) { Icon(Icons.Default.Add, contentDescription = "إرسال", tint = Gold) }
        }
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { micRequest = !micRequest }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) {
                Icon(Icons.Default.Mic, null)
                Spacer(Modifier.width(5.dp))
                Text(if (micRequest) "إلغاء طلب المايك" else "طلب التحدث")
            }
            OutlinedButton(onClick = { muted = !muted }, modifier = Modifier.weight(1f)) {
                Text(if (muted) "إلغاء الكتم" else "كتم محلي")
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(onDismiss: () -> Unit, onCreate: (String, String, Int, Boolean, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var seats by remember { mutableIntStateOf(10) }
    var locked by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("إنشاء غرفة", color = Gold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم الغرفة") }, singleLine = true)
                OutlinedTextField(topic, { topic = it }, label = { Text("وصف الغرفة") }, singleLine = true)
                Text("عدد المقاعد", color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(5, 10, 15).forEach { n -> FilterChip(selected = seats == n, onClick = { seats = n }, label = { Text("$n") }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(20, 25, 30).forEach { n -> FilterChip(selected = seats == n, onClick = { seats = n }, label = { Text("$n") }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(locked, { locked = it })
                    Text("غرفة بكلمة مرور", color = Color.White)
                }
                if (locked) OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank() && (!locked || password.isNotBlank())) onCreate(name, topic, seats, locked, password) }) { Text("إنشاء", color = Gold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun WalletScreen() {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("النقاط الافتراضية", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("رصيد تجريبي", color = Muted)
                Text("1,250 نقطة", color = Gold, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("نقاط للعرض والتجربة فقط — غير قابلة للبيع أو السحب أو التحويل", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ProfileScreen(onAdmin: () -> Unit) {
    var safetyExpanded by remember { mutableStateOf(true) }
    var hideUnknownMessages by remember { mutableStateOf(true) }
    var quietNotifications by remember { mutableStateOf(false) }
    var filterChat by remember { mutableStateOf(true) }
    var showBlocked by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("حسابي", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(Gold.copy(alpha = .18f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = Gold, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("مستخدم تجريبي", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("لم يتم ربط تسجيل الدخول بعد", color = Muted, fontSize = 12.sp)
                }
            }
        }
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("الخصوصية والأمان", color = Gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    TextButton(onClick = { safetyExpanded = !safetyExpanded }) {
                        Text(if (safetyExpanded) "إخفاء" else "عرض", color = Gold)
                    }
                }
                if (safetyExpanded) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تقييد رسائل الغرباء", color = Color.White)
                            Text("إعداد تجريبي لحماية الخصوصية", color = Muted, fontSize = 10.sp)
                        }
                        Switch(hideUnknownMessages, { hideUnknownMessages = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("وضع الهدوء", color = Color.White)
                            Text("إيقاف التنبيهات غير الضرورية — محلي", color = Muted, fontSize = 10.sp)
                        }
                        Switch(quietNotifications, { quietNotifications = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("فلترة الكلمات المسيئة", color = Color.White)
                            Text("واجهة إعداد محلية؛ الفلترة الخادمية غير مفعلة", color = Muted, fontSize = 10.sp)
                        }
                        Switch(filterChat, { filterChat = it })
                    }
                    OutlinedButton(onClick = { showBlocked = !showBlocked }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showBlocked) "إخفاء قائمة الحظر التجريبية" else "قائمة الحظر")
                    }
                    if (showBlocked) {
                        Text("لا يوجد مستخدمون محظورون في هذا النموذج.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) {
            Icon(Icons.Default.Settings, null)
            Spacer(Modifier.width(8.dp))
            Text("لوحة المالك التجريبية")
        }
        Text("إعدادات الخصوصية أعلاه محلية وغير محفوظة بعد إغلاق التطبيق. يلزم ربطها بحساب وخادم لتصبح فعالة بين الأجهزة.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun OwnerPanel(
    rooms: SnapshotStateList<Room>,
    systemAll: Boolean,
    onSystemAll: (Boolean) -> Unit,
    onRoomSystem: (Int, Boolean) -> Unit,
    cycleSeconds: Long,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Ink)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Gold) }
            Text("لوحة المالك", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("التحكم بالسيستم", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("تشغيل لجميع الغرف", color = Color.White)
                            Switch(systemAll, onSystemAll)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("مؤشر دورة 12 ساعة (للعرض فقط)", color = Muted, fontSize = 12.sp)
                        Text(formatTime(cycleSeconds), color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { Text("التحكم بكل غرفة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            items(rooms, key = { it.id }) { room ->
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(room.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(if (room.systemEnabled) "السيستم يعمل" else "السيستم متوقف", color = Muted, fontSize = 11.sp)
                        }
                        Switch(room.systemEnabled, { onRoomSystem(room.id, it) })
                    }
                }
            }
            item { Text("التبديلات والعداد محلية في هذه النسخة. يلزم خادم موثّق لتنفيذ التحكم الفعلي والتصفير المجدول.", color = Muted, fontSize = 11.sp) }
        }
    }
}

private fun formatTime(total: Long): String {
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}
