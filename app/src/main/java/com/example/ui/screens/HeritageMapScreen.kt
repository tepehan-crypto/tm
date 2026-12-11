package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.catalog.TepehanCatalog
import com.example.data.model.HeritageCategory
import com.example.data.model.HeritagePlace
import com.example.ui.theme.ApricotGold
import com.example.ui.theme.HeritageTerracotta
import com.example.ui.theme.TepehanCobalt
import com.example.ui.theme.ValleyEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeritageMapScreen(
    onShareAboutPlace: (placeName: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Interactive Map, 1 = Cultural Guide
    var selectedCategory by remember { mutableStateOf<HeritageCategory?>(null) }
    var selectedPlace by remember { mutableStateOf<HeritagePlace?>(TepehanCatalog.heritagePlaces.first()) }

    val places = remember(selectedCategory) {
        if (selectedCategory == null) TepehanCatalog.heritagePlaces
        else TepehanCatalog.heritagePlaces.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp)
        ) {
            SegmentedButton(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("map_mode_tab")
            ) {
                Text("Tepehan Haritası")
            }
            SegmentedButton(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("guide_mode_tab")
            ) {
                Text("Tarih & Kültür Rehberi")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 720.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Tümü (${TepehanCatalog.heritagePlaces.size})") }
                )
            }
            items(HeritageCategory.entries) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.label) }
                )
            }
        }

        if (selectedTab == 0) {
            InteractiveTepehanMapView(
                places = places,
                selectedPlace = selectedPlace,
                onSelectPlace = { selectedPlace = it },
                onShareAboutPlace = onShareAboutPlace,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(places, key = { it.id }) { place ->
                    HeritageGuideCard(
                        place = place,
                        onShowOnMap = {
                            selectedPlace = place
                            selectedTab = 0
                        },
                        onShareAboutPlace = { onShareAboutPlace(place.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveTepehanMapView(
    places: List<HeritagePlace>,
    selectedPlace: HeritagePlace?,
    onSelectPlace: (HeritagePlace) -> Unit,
    onShareAboutPlace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val newZoom = (zoom * gestureZoom).coerceIn(1f, 2.6f)
                        zoom = newZoom
                        val maxPanX = size.width * (newZoom - 1f) * 0.5f + 80f
                        val maxPanY = size.height * (newZoom - 1f) * 0.5f + 80f
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
        ) {
            val mapWidthPx = with(density) { maxWidth.toPx() }
            val mapHeightPx = with(density) { maxHeight.toPx() }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h / 2f)

                fun transform(nx: Float, ny: Float): Offset {
                    val base = Offset(nx * w, ny * h)
                    return ((base - center) * zoom) + center + panOffset
                }

                // Topographic limestone & highland valley base
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE7E2D3), Color(0xFFDDE7D8), Color(0xFFEAE3D2))
                    )
                )

                // Topographic contour rings around Kubbe Dağı (top-left) and Nemrut ridge (bottom)
                val contourCenters = listOf(
                    Offset(0.24f, 0.24f) to 4,
                    Offset(0.36f, 0.84f) to 3,
                    Offset(0.80f, 0.35f) to 3
                )
                contourCenters.forEach { (normCenter, rings) ->
                    val c = transform(normCenter.x, normCenter.y)
                    for (r in 1..rings) {
                        drawCircle(
                            color = Color(0xFF9E947E).copy(alpha = 0.22f),
                            radius = (r * 48f) * zoom,
                            center = c,
                            style = Stroke(width = 1.5f)
                        )
                    }
                }

                // Grid coordinates
                for (i in 1..4) {
                    val f = i * 0.2f
                    drawLine(
                        color = Color(0xFF7B8594).copy(alpha = 0.14f),
                        start = transform(f, 0f),
                        end = transform(f, 1f),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = Color(0xFF7B8594).copy(alpha = 0.14f),
                        start = transform(0f, f),
                        end = transform(1f, f),
                        strokeWidth = 1f
                    )
                }

                // Şiro Çayı river valley curve
                val riverPath = Path().apply {
                    val p0 = transform(0.05f, 0.72f)
                    val p1 = transform(0.35f, 0.58f)
                    val p2 = transform(0.68f, 0.61f)
                    val p3 = transform(0.95f, 0.44f)
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                }
                drawPath(
                    path = riverPath,
                    color = Color(0xFF3E95E0).copy(alpha = 0.72f),
                    style = Stroke(width = 12f * zoom, cap = StrokeCap.Round)
                )

                // Cultural & scenic connecting roads
                val roadPath = Path().apply {
                    val r0 = transform(0.24f, 0.24f)
                    val r1 = transform(0.48f, 0.50f)
                    val r2 = transform(0.68f, 0.61f)
                    val r3 = transform(0.36f, 0.84f)
                    moveTo(r0.x, r0.y)
                    lineTo(r1.x, r1.y)
                    lineTo(r2.x, r2.y)
                    moveTo(r1.x, r1.y)
                    lineTo(r3.x, r3.y)
                }
                drawPath(
                    path = roadPath,
                    color = Color(0xFFC88A3B).copy(alpha = 0.55f),
                    style = Stroke(width = 4f * zoom, cap = StrokeCap.Round)
                )
            }

            // Interactive Pins
            places.forEach { place ->
                val center = Offset(mapWidthPx / 2f, mapHeightPx / 2f)
                val base = Offset(place.mapX * mapWidthPx, place.mapY * mapHeightPx)
                val pos = ((base - center) * zoom) + center + panOffset
                val isSelected = selectedPlace?.id == place.id
                val pinSizePx = with(density) { (if (isSelected) 48.dp else 40.dp).toPx() }

                val pinColor = when (place.category) {
                    HeritageCategory.HISTORICAL -> HeritageTerracotta
                    HeritageCategory.CULTURAL -> ApricotGold
                    HeritageCategory.NATURE -> ValleyEmerald
                    HeritageCategory.LANDMARK -> TepehanCobalt
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pos.x - pinSizePx / 2f).roundToInt(),
                                y = (pos.y - pinSizePx).roundToInt()
                            )
                        }
                        .clickable { onSelectPlace(place) }
                        .testTag("map_pin_${place.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pinColor,
                        shadowElevation = if (isSelected) 8.dp else 3.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = Color.White
                        ),
                        modifier = Modifier.size(if (isSelected) 46.dp else 38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(place.category),
                                contentDescription = place.name,
                                tint = Color.White,
                                modifier = Modifier.size(if (isSelected) 22.dp else 18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) Color(0xFF141D2E) else Color.White.copy(alpha = 0.9f),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = place.name.substringBefore(" ve ").take(20),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White else Color(0xFF141D2E),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Map Header Chip + Reset Zoom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xE6142038)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Explore,
                            contentDescription = null,
                            tint = ApricotGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tepehan • Şiro Çayı Havzası",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = {
                        zoom = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier
                        .background(Color(0xE6142038), CircleShape)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Filled.RestartAlt,
                        contentDescription = "Haritayı sıfırla",
                        tint = Color.White
                    )
                }
            }
        }

        // Selected Place Card
        selectedPlace?.let { place ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = place.imageRes),
                            contentDescription = place.name,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${place.latitude}° K, ${place.longitude}° D • ${place.era}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = place.description,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${Uri.encode(place.name)}")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    // Fallback if no map app installed
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Haritada Aç")
                        }
                        Button(
                            onClick = { onShareAboutPlace(place.name) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paylaş")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeritageGuideCard(
    place: HeritagePlace,
    onShowOnMap: () -> Unit,
    onShareAboutPlace: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box {
                Image(
                    painter = painterResource(id = place.imageRes),
                    contentDescription = place.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = place.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = place.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${place.subtitle} • ${place.era}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(text = place.description, style = MaterialTheme.typography.bodyMedium)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    place.culturalHighlights.forEach { highlight ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = highlight,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onShowOnMap,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Haritada Gör")
                    }
                    Button(
                        onClick = onShareAboutPlace,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Akışta Paylaş")
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: HeritageCategory): ImageVector {
    return when (category) {
        HeritageCategory.HISTORICAL -> Icons.Filled.AccountBalance
        HeritageCategory.CULTURAL -> Icons.Filled.Museum
        HeritageCategory.NATURE -> Icons.Filled.Landscape
        HeritageCategory.LANDMARK -> Icons.Filled.Explore
    }
}
