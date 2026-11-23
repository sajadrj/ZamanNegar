package ir.sajadrj.ZamanNegar.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    Scaffold(
        floatingActionButton = {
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
                        controller.setZoom(14.5)
                        controller.setCenter(GeoPoint(37.2808, 49.5832))
                        mapViewRef = this
                    }
                },
                update = { mapView ->
                    mapView.overlays.clear()
                    state.landmarks.forEach { landmark ->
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

            state.statusMessage?.let { msg ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp),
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

            state.selectedLandmark?.let { landmark ->
                ModalBottomSheet(
                    onDismissRequest = { viewModel.selectLandmark(null) }
                ) {
                    LandmarkDetailSheet(
                        landmark = landmark,
                        onSaveClick = { viewModel.bookmarkSelectedLandmark(isVisited = false) },
                        onVisitClick = { viewModel.bookmarkSelectedLandmark(isVisited = true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LandmarkDetailSheet(
    landmark: Landmark,
    onSaveClick: () -> Unit,
    onVisitClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        landmark.imageUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = landmark.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
        }

        Text(
            text = landmark.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = landmark.summary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSaveClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (landmark.isSaved) "ذخیره شد" else "نشان‌گذاری")
            }

            Button(
                onClick = onVisitClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (landmark.isVisited) "بازدید شده" else "ثبت بازدید")
            }
        }
    }
}