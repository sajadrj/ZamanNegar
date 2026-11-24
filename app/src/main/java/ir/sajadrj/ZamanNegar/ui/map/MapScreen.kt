package ir.sajadrj.ZamanNegar.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Tour
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import ir.sajadrj.ZamanNegar.domain.model.TourRoute
import ir.sajadrj.ZamanNegar.domain.model.TourWaypoint
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

val sampleTours = listOf(
    TourRoute(
        id = "rasht_1",
        title = "تور پیاده‌روی بافت تاریخی رشت",
        city = "رشت",
        description = "میدان شهرداری، سبزه میدان و بناهای قاجاری",
        waypoints = listOf(
            TourWaypoint("میدان شهرداری رشت", 37.2808, 49.5832, "قلب تپنده تاریخ مدرن رشت"),
            TourWaypoint("سبزه میدان", 37.2831, 49.5791, "میدان تاریخی و فرهنگی رشت"),
            TourWaypoint("مسجد حاج صمد خان", 37.2790, 49.5850, "مسجد دوره قاجار")
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var showTourDialog by remember { mutableStateOf(false) }
    var selectedTour by remember { mutableStateOf<TourRoute?>(null) }

    Scaffold(
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // دکمه تورهای تاریخی
                FloatingActionButton(
                    onClick = { showTourDialog = true },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Icon(Icons.Default.Tour, contentDescription = "تورها")
                }
                // دکمه دانلود نقشه آفلاین
                FloatingActionButton(
                    onClick = {
                        mapViewRef?.let { map ->
                            val center = map.mapCenter
                            viewModel.exploreCoordinates(center.latitude, center.longitude)
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Download, contentDescription = "کش آفلاین")
                }
                // دکمه کاوش
                ExtendedFloatingActionButton(
                    onClick = {
                        val center = mapViewRef?.mapCenter
                        if (center != null) {
                            viewModel.exploreCoordinates(center.latitude, center.longitude)
                        }
                    },
                    icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                    text = { Text("اینجا چه خبر بوده؟") }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)

                        isHorizontalMapRepetitionEnabled = false
                        isVerticalMapRepetitionEnabled = false
                        setMinZoomLevel(2.5)

                        controller.setZoom(2.5)
                        val targetPoint = GeoPoint(37.2808, 49.5832)
                        controller.setCenter(targetPoint)
                        mapViewRef = this

                        postDelayed({
                            controller.animateTo(targetPoint, 14.5, 3500L)
                        }, 500)
                    }
                },
                update = { mapView ->
                    mapView.overlays.clear()
                    
                    selectedTour?.waypoints?.forEach { wp ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(wp.lat, wp.lng)
                            title = "🎯 ${wp.title}"
                            snippet = wp.description
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        }
                        mapView.overlays.add(marker)
                    }

                    if (selectedTour == null) {
                        val filteredLandmarks = if (state.selectedCategory == null) {
                            state.landmarks
                        } else {
                            state.landmarks.filter { it.category == state.selectedCategory }
                        }
                        filteredLandmarks.forEach { landmark ->
                            val marker = Marker(mapView).apply {
                                position = GeoPoint(landmark.lat, landmark.lng)
                                title = landmark.title
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                setOnMarkerClickListener { _, _ ->
                                    viewModel.selectLandmark(landmark)
                                    true
                                }
                            }
                            mapView.overlays.add(marker)
                        }
                    }
                    mapView.invalidate()
                }
            )

            if (state.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }

            // فیلترهای موضوعی بالا
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val categories = listOf("همه", "مسجد و مذهبی", "پل تاریخی", "عمارت و خانه", "بازار و کاروانسرا", "قلعه و تپه")
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = if (state.isLoading) 20.dp else 12.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = (cat == "همه" && state.selectedCategory == null) || (state.selectedCategory == cat)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTour = null
                                viewModel.setCategoryFilter(if (cat == "همه") null else cat)
                            },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            state.statusMessage?.let { msg ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    tonalElevation = 4.dp
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // دکمه لغو تور فعال روی نقشه
            if (selectedTour != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 64.dp)
                        .clickable { selectedTour = null },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = "خروج از تور: ${selectedTour?.title} (تپ کنید)",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            state.selectedLandmark?.let { landmark ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    LandmarkDetailCard(
                        landmark = landmark,
                        onSaveClick = { viewModel.bookmarkSelectedLandmark(isVisited = false) },
                        onVisitClick = { viewModel.bookmarkSelectedLandmark(isVisited = true) },
                        onDeleteClick = { viewModel.removeSavedLandmark(landmark) },
                        onClose = { viewModel.selectLandmark(null) }
                    )
                }
            }
        }
    }

    // دیالوگ انتخاب تورهای تاریخی
    if (showTourDialog) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showTourDialog = false },
                title = { Text("تورهای پیاده‌روی تاریخی") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sampleTours.forEach { tour ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTour = tour
                                        showTourDialog = false
                                        val firstWp = tour.waypoints.firstOrNull()
                                        if (firstWp != null) {
                                            mapViewRef?.controller?.animateTo(GeoPoint(firstWp.lat, firstWp.lng), 15.0, 1500L)
                                        }
                                    },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(text = tour.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(text = tour.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTourDialog = false }) {
                        Text("بستن")
                    }
                }
            )
        }
    }
}

@Composable
private fun LandmarkDetailCard(
    landmark: Landmark,
    onSaveClick: () -> Unit,
    onVisitClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onClose: () -> Unit
) {
    val scrollState = rememberScrollState()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header (Pinned & Always Visible)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = landmark.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "بستن", modifier = Modifier.size(20.dp))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Content (Summary text)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .heightIn(max = 280.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = landmark.summary.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Action Buttons (Pinned & Always Visible at bottom)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (landmark.isSaved) "ذخیره شد" else "نشان‌گذاری", style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = onVisitClick,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (landmark.isVisited) "بازدید شد" else "ثبت بازدید", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (landmark.isSaved || landmark.isVisited) {
                    OutlinedButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف از پاسپورت", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
