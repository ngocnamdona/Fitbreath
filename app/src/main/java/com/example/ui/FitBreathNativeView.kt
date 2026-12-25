package com.example.ui

import android.media.ToneGenerator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStorage
import com.example.model.playBeep
import com.example.model.triggerVibrate
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.RedAccent
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.delay

enum class AppTab(val title: String, val icon: ImageVector) {
    BREATHING("Hít thở", Icons.Default.SelfImprovement),
    GYM("Tập Gym", Icons.Default.FitnessCenter),
    STATS("Thống kê", Icons.Default.BarChart)
}

enum class BreathPhase(val label: String, val seconds: Int, val targetScale: Float) {
    INHALE("Hít vào", 4, 1.5f),
    HOLD_IN("Giữ hơi", 4, 1.5f),
    EXHALE("Thở ra", 4, 0.8f),
    HOLD_OUT("Nghỉ", 4, 0.8f)
}

data class WorkoutItem(val name: String, val muscleGroup: String, val setsReps: String)

@Composable
fun FitBreathNativeContent(
    storage: AppStorage,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(AppTab.BREATHING) }
    var totalBreathSec by remember { mutableIntStateOf(storage.totalBreathSeconds) }
    var totalGymSets by remember { mutableIntStateOf(storage.totalGymSetsDone) }
    var soundOn by remember { mutableStateOf(storage.soundEnabled) }
    var vibrateOn by remember { mutableStateOf(storage.vibrationEnabled) }

    val onAddBreathSecond: () -> Unit = {
        totalBreathSec += 1
        storage.totalBreathSeconds = totalBreathSec
    }

    val onAddGymSet: () -> Unit = {
        totalGymSets += 1
        storage.totalGymSetsDone = totalGymSets
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = DarkSurface,
                    modifier = Modifier.testTag("nav_rail")
                ) {
                    Spacer(Modifier.weight(1f))
                    AppTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.title) },
                            label = { Text(tab.title) },
                            modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MainTabContent(
                        selectedTab, true, totalBreathSec, totalGymSets,
                        soundOn, vibrateOn,
                        onToggleSound = { soundOn = it; storage.soundEnabled = it },
                        onToggleVibrate = { vibrateOn = it; storage.vibrationEnabled = it },
                        onAddBreathSecond = onAddBreathSecond,
                        onAddGymSet = onAddGymSet,
                        onResetData = {
                            totalBreathSec = 0
                            totalGymSets = 0
                            storage.resetAll()
                        }
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = DarkBackground,
                bottomBar = {
                    NavigationBar(
                        containerColor = DarkSurface,
                        modifier = Modifier.testTag("bottom_nav")
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title) },
                                modifier = Modifier.testTag("bottom_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    MainTabContent(
                        selectedTab, false, totalBreathSec, totalGymSets,
                        soundOn, vibrateOn,
                        onToggleSound = { soundOn = it; storage.soundEnabled = it },
                        onToggleVibrate = { vibrateOn = it; storage.vibrationEnabled = it },
                        onAddBreathSecond = onAddBreathSecond,
                        onAddGymSet = onAddGymSet,
                        onResetData = {
                            totalBreathSec = 0
                            totalGymSets = 0
                            storage.resetAll()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    tab: AppTab,
    isWideScreen: Boolean,
    totalBreathSec: Int,
    totalGymSets: Int,
    soundOn: Boolean,
    vibrateOn: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onAddBreathSecond: () -> Unit,
    onAddGymSet: () -> Unit,
    onResetData: () -> Unit
) {
    when (tab) {
        AppTab.BREATHING -> BreathingScreen(soundOn, vibrateOn, onAddBreathSecond)
        AppTab.GYM -> GymScreen(isWideScreen, soundOn, vibrateOn, onAddGymSet)
        AppTab.STATS -> StatsScreen(
            totalBreathSec, totalGymSets, soundOn, vibrateOn,
            onToggleSound, onToggleVibrate, onResetData
        )
    }
}

@Composable
fun BreathingScreen(
    soundOn: Boolean,
    vibrateOn: Boolean,
    onTickSecond: () -> Unit
) {
    val context = LocalContext.current
    var isRunning by remember { mutableStateOf(false) }
    var currentPhase by remember { mutableStateOf(BreathPhase.INHALE) }
    var secondsLeft by remember { mutableIntStateOf(currentPhase.seconds) }

    val scale by animateFloatAsState(
        targetValue = if (isRunning) currentPhase.targetScale else 1f,
        animationSpec = tween(durationMillis = currentPhase.seconds * 1000),
        label = "breathScale"
    )

    LaunchedEffect(isRunning) {
        if (isRunning) {
            val phases = BreathPhase.entries
            var index = 0
            while (isRunning) {
                currentPhase = phases[index]
                playBeep(soundOn, ToneGenerator.TONE_PROP_BEEP)
                triggerVibrate(context, vibrateOn, 120L)

                for (sec in currentPhase.seconds downTo 1) {
                    secondsLeft = sec
                    delay(1000L)
                    onTickSecond()
                }
                index = (index + 1) % phases.size
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Box Breathing (4-4-4-4)",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Giảm căng thẳng & tập trung sâu",
                color = Color(0xFFAAAAAA),
                fontSize = 14.sp
            )
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .scale(scale)
                    .background(TealPrimary.copy(alpha = 0.55f), CircleShape)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isRunning) currentPhase.label else "Sẵn sàng",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
                if (isRunning) {
                    Text(
                        text = "$secondsLeft",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Button(
            onClick = { isRunning = !isRunning },
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(54.dp)
                .testTag("toggle_breath_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) RedAccent else TealPrimary
            )
        ) {
            Text(
                text = if (isRunning) "Dừng lại" else "Bắt đầu tập",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun GymScreen(
    isWideScreen: Boolean,
    soundOn: Boolean,
    vibrateOn: Boolean,
    onCompleteSet: () -> Unit
) {
    val context = LocalContext.current
    val workouts = remember {
        listOf(
            WorkoutItem("Hít đất (Push-up)", "Ngực & Tay sau", "4 hiệp x 15 lần"),
            WorkoutItem("Kéo xà (Pull-up)", "Lưng & Tay trước", "4 hiệp x 8 lần"),
            WorkoutItem("Squat (Gánh đùi)", "Chân & Mông", "4 hiệp x 12 lần"),
            WorkoutItem("Plank", "Bụng / Core", "3 hiệp x 60 giây"),
            WorkoutItem("Vai ngang (Lateral Raise)", "Vai", "3 hiệp x 15 lần")
        )
    }

    var restSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning, restSeconds) {
        if (isTimerRunning && restSeconds > 0) {
            delay(1000L)
            restSeconds -= 1
            if (restSeconds == 0) {
                isTimerRunning = false
                playBeep(soundOn, ToneGenerator.TONE_PROP_ACK)
                triggerVibrate(context, vibrateOn, 400L)
            }
        }
    }

    val startRest: (Int) -> Unit = { seconds ->
        restSeconds = seconds
        isTimerRunning = true
        onCompleteSet()
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            WorkoutListSection(workouts, Modifier.weight(1.2f))
            RestTimerCard(
                restSeconds, isTimerRunning, startRest,
                { isTimerRunning = false },
                Modifier.weight(0.8f)
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RestTimerCard(
                restSeconds, isTimerRunning, startRest,
                { isTimerRunning = false },
                Modifier.fillMaxWidth()
            )
            WorkoutListSection(workouts, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WorkoutListSection(workouts: List<WorkoutItem>, modifier: Modifier) {
    Column(modifier = modifier) {
        Text("Bài tập hôm nay", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(workouts) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("workout_card_${item.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(item.muscleGroup, color = Color(0xFFAAAAAA), fontSize = 13.sp)
                        }
                        Text(item.setsReps, color = TealPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestTimerCard(
    secondsLeft: Int,
    isRunning: Boolean,
    onStart: (Int) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.testTag("rest_timer_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Nghỉ giữa hiệp (Bấm để tính +1 hiệp)", color = Color(0xFFAAAAAA), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (secondsLeft > 0) "${secondsLeft}s" else "00s",
                color = if (isRunning) TealPrimary else Color.White,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onStart(30) },
                    modifier = Modifier.testTag("timer_preset_30")
                ) { Text("30s") }
                Button(
                    onClick = { onStart(60) },
                    modifier = Modifier.testTag("timer_preset_60")
                ) { Text("60s") }
                Button(
                    onClick = { onStart(90) },
                    modifier = Modifier.testTag("timer_preset_90")
                ) { Text("90s") }
            }
            if (isRunning) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("timer_cancel_btn")
                ) { Text("Hủy", color = RedAccent) }
            }
        }
    }
}

@Composable
fun StatsScreen(
    totalBreathSec: Int,
    totalGymSets: Int,
    soundOn: Boolean,
    vibrateOn: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onResetData: () -> Unit
) {
    val minutes = totalBreathSec / 60
    val seconds = totalBreathSec % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Thống kê & Cài đặt", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Thời gian hít thở", "${minutes}p ${seconds}s", TealPrimary, Modifier.weight(1f))
            StatCard("Tổng hiệp Gym", "$totalGymSets hiệp", BlueAccent, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        Text("Tùy chọn phản hồi", color = Color(0xFFAAAAAA), fontSize = 14.sp)

        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Âm thanh báo nhịp thở / hết giờ nghỉ", color = Color.White)
                    Switch(
                        checked = soundOn,
                        onCheckedChange = onToggleSound,
                        modifier = Modifier.testTag("sound_switch")
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF333333))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rung nhẹ khi đổi nhịp / hết giờ nghỉ", color = Color.White)
                    Switch(
                        checked = vibrateOn,
                        onCheckedChange = onToggleVibrate,
                        modifier = Modifier.testTag("vibrate_switch")
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onResetData,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedAccent),
            modifier = Modifier.fillMaxWidth().testTag("reset_data_btn")
        ) {
            Text("Xóa và đặt lại toàn bộ thống kê")
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, accentColor: Color, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, color = Color(0xFFAAAAAA), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(value, color = accentColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}
