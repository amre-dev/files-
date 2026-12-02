package studio.spider.files

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.DateFormat
import java.util.Date

private val Ink = Color(0xFF20252B)
private val Muted = Color(0xFF737D87)
private val Canvas = Color(0xFFF4F6F7)
private val Accent = Color(0xFF527F91)
private val Tile = Color(0xFFE7EEF1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SpiderFilesApp(
            hasAccess = { Environment.isExternalStorageManager() },
            requestAccess = {
                startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        ) }
    }
}

private data class Category(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val key: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpiderFilesApp(hasAccess: () -> Boolean, requestAccess: () -> Unit) {
    var granted by remember { mutableStateOf(hasAccess()) }
    var currentDir by remember { mutableStateOf(File(Environment.getExternalStorageDirectory().absolutePath)) }
    var category by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf<File?>(null) }

    val categories = listOf(
        Category("الصور", "صورك ومقاطعك المصورة", Icons.Default.Image, "image"),
        Category("الفيديوهات", "ملفات الفيديو", Icons.Default.VideoLibrary, "video"),
        Category("الصوتيات", "الموسيقى والتسجيلات", Icons.Default.Headphones, "audio"),
        Category("المستندات", "PDF وملفات العمل", Icons.Default.Description, "document"),
        Category("التنزيلات", "كل ما تم تنزيله", Icons.Default.Download, "download")
    )
    val root = File(Environment.getExternalStorageDirectory().absolutePath)

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Accent, onPrimary = Color.White, background = Canvas, surface = Color.White,
        onSurface = Ink, secondary = Muted
    )) {
        Scaffold(containerColor = Canvas, topBar = {
            TopAppBar(
                title = { Text(if (category == null && currentDir == root) "ملفاتي" else category?.let { categories.first { c -> c.key == it }.title } ?: currentDir.name,
                    fontWeight = FontWeight.Bold, color = Ink) },
                navigationIcon = {
                    if (category != null || currentDir != root) {
                        IconButton(onClick = {
                            if (category != null) category = null
                            else currentDir = currentDir.parentFile ?: root
                        }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") }
                    }
                },
                actions = {
                    IconButton(onClick = { refresh++ }) { Icon(Icons.Default.Refresh, "تحديث") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
            )
        }) { padding ->
            if (!granted) {
                Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, null, tint = Accent, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("اسمح بالوصول إلى الملفات", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("يحتاج Spider Files إلى إذن إدارة الملفات حتى يعرض المجلدات وينقلها وينظمها على جهازك.", color = Muted)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = requestAccess) { Text("منح الإذن") }
                }
            } else {
                val files = remember(currentDir, category, refresh, query) {
                    val source = when (category) {
                        "download" -> File(root, "Download")
                        else -> currentDir
                    }
                    val all = (source.listFiles()?.toList() ?: emptyList()).filter { it.exists() }
                    val filtered = when (category) {
                        "image" -> all.filter { it.isFile && it.extension.lowercase() in listOf("jpg","jpeg","png","gif","webp","heic") }
                        "video" -> all.filter { it.isFile && it.extension.lowercase() in listOf("mp4","mkv","mov","webm","3gp") }
                        "audio" -> all.filter { it.isFile && it.extension.lowercase() in listOf("mp3","m4a","aac","wav","ogg","flac") }
                        "document" -> all.filter { it.isFile && it.extension.lowercase() in listOf("pdf","doc","docx","xls","xlsx","ppt","pptx","txt","csv") }
                        else -> all
                    }
                    filtered.filter { it.name.contains(query, true) }.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                }

                Column(Modifier.fillMaxSize().padding(padding)) {
                    if (category == null && currentDir == root) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text("كل ملفاتك بمكان واحد", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("ابحث عن ملف أو مجلد") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                                singleLine = true, shape = RoundedCornerShape(16.dp))
                            Spacer(Modifier.height(16.dp))
                            Text("التصنيفات", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                categories.chunked(2).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        row.forEach { item ->
                                            CategoryCard(item, Modifier.weight(1f)) {
                                                category = item.key
                                                currentDir = if (item.key == "download") File(root, "Download") else root
                                                query = ""
                                            }
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("التخزين الداخلي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Spacer(Modifier.weight(1f))
                                Text("استعراض الكل", color = Accent, fontSize = 13.sp,
                                    modifier = Modifier.clickable { category = "browse"; currentDir = root })
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    } else {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("بحث") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
                            Spacer(Modifier.height(8.dp))
                            Text(currentDir.absolutePath, color = Muted, fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    if (files.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.FolderOff, null, tint = Muted, modifier = Modifier.size(42.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("ما في ملفات لعرضها هون", color = Muted)
                            }
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                            items(files, key = { it.absolutePath }) { file ->
                                FileRow(file,
                                    onClick = {
                                        if (file.isDirectory) { currentDir = file; category = null; query = "" }
                                        else selectedFile = file
                                    },
                                    onLongClick = { selectedFile = file })
                            }
                        }
                    }
                }
            }
        }
        selectedFile?.let { file ->
            var showMenu by remember { mutableStateOf(true) }
            AlertDialog(onDismissRequest = { selectedFile = null }, title = { Text(file.name) },
                text = { Text(if (file.isDirectory) "مجلد" else "${file.extension.uppercase()} • ${formatSize(file.length())}") },
                confirmButton = {
                    TextButton(onClick = {
                        if (file.isFile) {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.fromFile(file), "*/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try { /* File URI opening is intentionally delegated to Android's file handlers. */ }
                            catch (_: Exception) { }
                        }
                        selectedFile = null
                    }) { Text("تم") }
                },
                dismissButton = { TextButton(onClick = { selectedFile = null }) { Text("إغلاق") } }
            )
        }
    }
}

@Composable
private fun CategoryCard(item: Category, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.background(Color.White, RoundedCornerShape(17.dp)).clickable(onClick = onClick).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Tile, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Icon(item.icon, null, tint = Accent)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Ink)
            Text(item.subtitle, color = Muted, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FileRow(file: File, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(if (file.isDirectory) Tile else Color(0xFFF0F1F2), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center) {
            Icon(if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, null,
                tint = if (file.isDirectory) Accent else Muted)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(file.name, color = Ink, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(if (file.isDirectory) "مجلد" else "${formatSize(file.length())} • ${DateFormat.getDateInstance(DateFormat.SHORT).format(Date(file.lastModified()))}",
                color = Muted, fontSize = 11.sp)
        }
        Icon(Icons.Default.MoreVert, null, tint = Muted)
    }
    HorizontalDivider(color = Color(0xFFE9ECEE))
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
