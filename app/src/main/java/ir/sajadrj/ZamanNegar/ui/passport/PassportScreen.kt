package ir.sajadrj.ZamanNegar.ui.passport

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import ir.sajadrj.ZamanNegar.ui.map.MapViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportScreen(
    viewModel: MapViewModel = hiltViewModel(),
    onNavigateToLandmark: (Landmark) -> Unit
) {
    val savedLandmarks by viewModel.savedLandmarks.collectAsState()
    val visitedCount = savedLandmarks.count { it.isVisited }
    val rank = viewModel.getExplorerRank(visitedCount, savedLandmarks.size)

    var editingLandmark by remember { mutableStateOf<Landmark?>(null) }
    var noteText by remember { mutableStateOf("") }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("پاسپورت کاوشگر زمان") })
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // کارت رتبه و آمار کاوشگر
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MilitaryTech,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rank,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "نشان‌شده: ${savedLandmarks.size} مکان  |  مهر بازدید: $visitedCount مکان",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // بخش مدال‌ها و دستاوردهای افتخار (Badges)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("مدال‌های افتخار کاوشگر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            BadgeItem("تازه‌کار", unlocked = savedLandmarks.isNotEmpty())
                            BadgeItem("تاریخ‌دان", unlocked = visitedCount >= 3)
                            BadgeItem("جهانگرد کهن", unlocked = visitedCount >= 7)
                            BadgeItem("استاد زمان", unlocked = visitedCount >= 15)
                        }
                    }
                }

                if (savedLandmarks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "هنوز هیچ مکان تاریخی را نشان‌گذاری نکرده‌اید.\nروی نقشه کاوش کنید!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(savedLandmarks, key = { it.wikiPageId }) { item ->
                            SavedLandmarkCard(
                                landmark = item,
                                onClick = { onNavigateToLandmark(item) },
                                onDeleteClick = { viewModel.removeSavedLandmark(item) },
                                onEditNoteClick = {
                                    editingLandmark = item
                                    noteText = item.userNotes ?: ""
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // دیالوگ ویرایش یادداشت شخصی
    if (editingLandmark != null) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { editingLandmark = null },
                title = { Text("یادداشت شخصی برای ${editingLandmark?.title}") },
                text = {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("خاطره یا یادداشت شما...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        editingLandmark?.let { landmark ->
                            viewModel.bookmarkSelectedLandmark(isVisited = landmark.isVisited, userNotes = noteText)
                        }
                        editingLandmark = null
                    }) {
                        Text("ذخیره یادداشت")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingLandmark = null }) {
                        Text("انصراف")
                    }
                }
            )
        }
    }
}

@Composable
private fun BadgeItem(title: String, unlocked: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = if (unlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun SavedLandmarkCard(
    landmark: Landmark,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onEditNoteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = landmark.imageUrl,
                    contentDescription = landmark.title,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = landmark.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = landmark.summary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditNoteClick) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "یادداشت",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Icon(
                    imageVector = if (landmark.isVisited) Icons.Default.CheckCircle else Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = if (landmark.isVisited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                )
            }
            if (!landmark.userNotes.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = "📝 ${landmark.userNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
