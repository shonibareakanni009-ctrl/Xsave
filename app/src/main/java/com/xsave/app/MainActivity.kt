package com.xsave.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xsave.app.data.AppEntry
import com.xsave.app.data.WhitelistStore
import com.xsave.app.ui.theme.XsaveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            XsaveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0B0F0E)
                ) {
                    XsaveHome()
                }
            }
        }
    }

    override fun onBackPressed() {
        // Stay on launcher — do not leave home
    }
}

@Composable
fun XsaveHome() {
    val context = LocalContext.current
    val store = remember { WhitelistStore(context) }
    var allowedPackages by remember { mutableStateOf(store.getAllowedPackages()) }
    var showSettings by remember { mutableStateOf(false) }

    val apps = remember(allowedPackages) {
        loadAllowedApps(context.packageManager, allowedPackages)
    }

    if (showSettings) {
        SettingsScreen(
            current = allowedPackages,
            onSave = { packages ->
                store.setAllowedPackages(packages)
                allowedPackages = packages
                showSettings = false
            },
            onBack = { showSettings = false }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 40.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Xsave",
                        color = Color(0xFFE8F5E9),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Power saving mode",
                        color = Color(0xFF81C784),
                        fontSize = 14.sp
                    )
                }
                TextButton(onClick = { showSettings = true }) {
                    Text("Apps", color = Color(0xFF81C784))
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No apps selected",
                            color = Color(0xFFB0BEC5),
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { showSettings = true }) {
                            Text("Choose apps")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(apps) { app ->
                        AppIcon(app = app) {
                            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(launch)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppIcon(app: AppEntry, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(Color(0xFF1B2E24), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.label.take(1).uppercase(),
                color = Color(0xFFA5D6A7),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.label,
            color = Color(0xFFE0E0E0),
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
fun SettingsScreen(
    current: Set<String>,
    onSave: (Set<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val allApps = remember {
        loadLaunchableApps(context.packageManager)
    }
    var selected by remember { mutableStateOf(current.toMutableSet()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("Back", color = Color(0xFF81C784))
            }
            Text(
                text = "Allowed apps",
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = { onSave(selected) }) {
                Text("Save", color = Color(0xFF81C784))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(allApps) { app ->
                val checked = selected.contains(app.packageName)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (checked) Color(0xFF1B2E24) else Color(0xFF121816),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            selected = selected.toMutableSet().apply {
                                if (checked) remove(app.packageName) else add(app.packageName)
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.label,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (checked) {
                        Text("✓", color = Color(0xFF81C784))
                    }
                }
            }
        }
    }
}

private fun loadLaunchableApps(pm: PackageManager): List<AppEntry> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == "com.xsave.app") return@mapNotNull null
            val label = info.loadLabel(pm).toString()
            AppEntry(pkg, label)
        }
        .sortedBy { it.label.lowercase() }
}

private fun loadAllowedApps(pm: PackageManager, allowed: Set<String>): List<AppEntry> {
    if (allowed.isEmpty()) return emptyList()
    return allowed.mapNotNull { pkg ->
        try {
            val appInfo: ApplicationInfo = pm.getApplicationInfo(pkg, 0)
            val label = pm.getApplicationLabel(appInfo).toString()
            AppEntry(pkg, label)
        } catch (_: Exception) {
            null
        }
    }.sortedBy { it.label.lowercase() }
}
