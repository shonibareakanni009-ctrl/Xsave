package com.xsave.app

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xsave.app.admin.XsaveDeviceAdminReceiver
import com.xsave.app.data.AppEntry
import com.xsave.app.data.LockdownStore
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
                    XsaveRoot()
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Stay on launcher
    }
}

@Composable
fun XsaveRoot() {
    val context = LocalContext.current
    val lockdownStore = remember { LockdownStore(context) }
    var unlocked by remember { mutableStateOf(!lockdownStore.isLockdownEnabled()) }

    if (lockdownStore.isLockdownEnabled() && !unlocked) {
        PinScreen(
            onSuccess = { unlocked = true },
            store = lockdownStore
        )
    } else {
        XsaveHome(
            lockdownStore = lockdownStore,
            onLock = { unlocked = false }
        )
    }
}

@Composable
fun PinScreen(onSuccess: () -> Unit, store: LockdownStore) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Xsave Locked",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Enter PIN to continue",
            color = Color(0xFF81C784)
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = {
                pin = it.filter { c -> c.isDigit() }.take(6)
                error = false
            },
            label = { Text("PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            isError = error
        )
        if (error) {
            Text("Wrong PIN", color = Color(0xFFE57373), fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                if (store.verifyPin(pin)) onSuccess() else {
                    error = true
                    pin = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
        ) {
            Text("Unlock")
        }
    }
}

@Composable
fun XsaveHome(
    lockdownStore: LockdownStore,
    onLock: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { WhitelistStore(context) }
    var allowedPackages by remember { mutableStateOf(store.getAllowedPackages()) }
    var screen by remember { mutableStateOf("home") }

    val apps = remember(allowedPackages) {
        loadAllowedApps(context, allowedPackages)
    }

    when (screen) {
        "settings" -> SettingsScreen(
            current = allowedPackages,
            onSave = { packages ->
                store.setAllowedPackages(packages)
                allowedPackages = packages
                screen = "home"
            },
            onBack = { screen = "home" }
        )
        "lockdown" -> LockdownSettingsScreen(
            store = lockdownStore,
            onBack = { screen = "home" },
            onEnabled = { onLock() }
        )
        else -> {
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
                            text = if (lockdownStore.isLockdownEnabled()) "Lockdown active" else "Power saving mode",
                            color = Color(0xFF81C784),
                            fontSize = 14.sp
                        )
                    }
                    Row {
                        TextButton(onClick = { screen = "lockdown" }) {
                            Text("Lock", color = Color(0xFF81C784))
                        }
                        TextButton(onClick = { screen = "settings" }) {
                            Text("Apps", color = Color(0xFF81C784))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                if (apps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No apps selected", color = Color(0xFFB0BEC5))
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { screen = "settings" }) {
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
            if (app.iconBitmap != null) {
                Image(
                    bitmap = app.iconBitmap.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(48.dp)
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = Color(0xFFA5D6A7),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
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
    val allApps = remember { loadLaunchableApps(context) }
    var selected by remember { mutableStateOf(current.toMutableSet()) }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back", color = Color(0xFF81C784)) }
            Text("Allowed apps", color = Color.White, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { onSave(selected) }) { Text("Save", color = Color(0xFF81C784)) }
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
                    if (app.iconBitmap != null) {
                        Image(
                            bitmap = app.iconBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(app.label, color = Color.White, modifier = Modifier.weight(1f))
                    if (checked) Text("✓", color = Color(0xFF81C784))
                }
            }
        }
    }
}

@Composable
fun LockdownSettingsScreen(
    store: LockdownStore,
    onBack: () -> Unit,
    onEnabled: () -> Unit
) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf(store.getPin()) }
    var enabled by remember { mutableStateOf(store.isLockdownEnabled()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back", color = Color(0xFF81C784)) }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Lockdown mode", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "When enabled, a PIN is required to use Xsave and leaving allowed apps returns you home.",
            color = Color(0xFFB0BEC5),
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
            label = { Text("Set PIN (4–6 digits)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = enabled,
                onCheckedChange = { enabled = it },
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF2E7D32))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Enable lockdown", color = Color.White)
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = { requestDeviceAdmin(context) }) {
            Text("Enable Device Admin", color = Color(0xFF81C784))
        }
        TextButton(onClick = { openAccessibilitySettings(context) }) {
            Text("Enable Accessibility", color = Color(0xFF81C784))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (pin.length >= 4) {
                    store.setPin(pin)
                    store.setLockdownEnabled(enabled)
                    if (enabled) onEnabled() else onBack()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save")
        }
    }
}

private fun requestDeviceAdmin(context: Context) {
    val component = ComponentName(context, XsaveDeviceAdminReceiver::class.java)
    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Xsave uses device admin for lockdown mode.")
    }
    context.startActivity(intent)
}

private fun openAccessibilitySettings(context: Context) {
    context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 128
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 128
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

private fun loadLaunchableApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null
            val label = info.loadLabel(pm).toString()
            val icon = try {
                drawableToBitmap(info.loadIcon(pm))
            } catch (_: Exception) {
                null
            }
            AppEntry(pkg, label, icon)
        }
        .sortedBy { it.label.lowercase() }
}

private fun loadAllowedApps(context: Context, allowed: Set<String>): List<AppEntry> {
    if (allowed.isEmpty()) return emptyList()
    val pm = context.packageManager
    return allowed.mapNotNull { pkg ->
        try {
            val appInfo: ApplicationInfo = pm.getApplicationInfo(pkg, 0)
            val label = pm.getApplicationLabel(appInfo).toString()
            val icon = try {
                drawableToBitmap(pm.getApplicationIcon(appInfo))
            } catch (_: Exception) {
                null
            }
            AppEntry(pkg, label, icon)
        } catch (_: Exception) {
            null
        }
    }.sortedBy { it.label.lowercase() }
}
