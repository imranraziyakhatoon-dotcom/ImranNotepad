@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.imranalam.notepad

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = NoteStore(this)
        setContent {
            MaterialTheme {
                App(store)
            }
        }
    }
}

private enum class Screen { Splash, Home, Editor }

@Composable
fun App(store: NoteStore) {
    var screen by remember { mutableStateOf(Screen.Splash) }
    val notes = remember { mutableStateListOf<Note>().apply { addAll(store.load()) } }
    var editing by remember { mutableStateOf<Note?>(null) }

    fun persist() = store.save(notes.toList())

    Crossfade(targetState = screen, animationSpec = tween(500), label = "screens") { s ->
        when (s) {
            Screen.Splash -> SplashScreen { screen = Screen.Home }

            Screen.Home -> HomeScreen(
                notes = notes,
                onOpen = { editing = it; screen = Screen.Editor },
                onNew = { editing = null; screen = Screen.Editor }
            )

            Screen.Editor -> EditorScreen(
                initial = editing,
                onSave = { title, content, color ->
                    if (title.isNotBlank() || content.isNotBlank()) {
                        val old = editing
                        if (old == null) {
                            notes.add(0, Note(System.currentTimeMillis(), title, content, color, System.currentTimeMillis()))
                        } else {
                            val idx = notes.indexOfFirst { it.id == old.id }
                            if (idx >= 0) {
                                notes.removeAt(idx)
                                notes.add(0, old.copy(title = title, content = content, colorIndex = color, updated = System.currentTimeMillis()))
                            }
                        }
                        persist()
                    }
                },
                onDelete = {
                    editing?.let { old -> notes.removeAll { it.id == old.id } }
                    persist()
                    screen = Screen.Home
                },
                onBack = { screen = Screen.Home }
            )
        }
    }
}

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val scale = remember { Animatable(0.5f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        launch { alpha.animateTo(1f, tween(1000)) }
        delay(2800)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Indigo, Violet, Pink))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.scale(scale.value).alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Imran Notepad", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Likho. Save karo. Yaad rakho.", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
        }

        Text(
            "Made by Imran Alam",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp)
                .alpha(alpha.value)
        )
    }
}

@Composable
fun HomeScreen(notes: List<Note>, onOpen: (Note) -> Unit, onNew: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = notes.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true)
    }

    Scaffold(
        containerColor = BgLight,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                containerColor = Indigo,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Naya Note", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Indigo, Violet, Pink)),
                        RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text("Mere Notes", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("${notes.size} notes", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Notes search karo...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = null) }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Indigo.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (notes.isEmpty()) "Abhi koi note nahi hai.\nNeeche \"Naya Note\" dabao!" else "Kuch nahi mila",
                            color = InkDark.copy(alpha = 0.6f),
                            fontSize = 16.sp
                        )
                    }
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { note ->
                        NoteCard(note) { onOpen(note) }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteCard(note: Note, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = NoteColors[note.colorIndex % NoteColors.size]),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (note.title.isNotBlank()) {
                Text(note.title, color = InkDark, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
            }
            if (note.content.isNotBlank()) {
                Text(note.content, color = InkDark.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 7, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Text(formatDate(note.updated), color = InkDark.copy(alpha = 0.5f), fontSize = 11.sp)
        }
    }
}

@Composable
fun EditorScreen(
    initial: Note?,
    onSave: (String, String, Int) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var color by remember { mutableStateOf(initial?.colorIndex ?: 0) }

    BackHandler {
        onSave(title, content, color)
        onBack()
    }

    val bg = NoteColors[color % NoteColors.size]
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
        cursorColor = Indigo
    )

    Column(Modifier.fillMaxSize().background(bg)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onSave(title, content, color); onBack() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = InkDark)
            }
            Spacer(Modifier.weight(1f))
            if (initial != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = InkDark)
                }
            }
            IconButton(
                onClick = {
                    onSave(title, content, color)
                    Toast.makeText(context, "Note save ho gaya ✓", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.clip(CircleShape).background(Indigo)
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save", tint = Color.White)
            }
            Spacer(Modifier.size(8.dp))
        }

        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NoteColors.forEachIndexed { i, c ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(if (i == color) 3.dp else 1.dp, if (i == color) Indigo else InkDark.copy(alpha = 0.25f), CircleShape)
                        .clickable { color = i }
                )
            }
        }

        TextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Title", fontSize = 26.sp, fontWeight = FontWeight.Bold) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        TextField(
            value = content,
            onValueChange = { content = it },
            placeholder = { Text("Yahan likhna shuru karo...", fontSize = 17.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
            colors = fieldColors,
            modifier = Modifier.fillMaxSize()
        )
    }
}

fun formatDate(ms: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ms))
