package com.xinjinshao.photoexifeditor

import android.content.Intent
import android.os.Bundle
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.location.Geocoder
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        if (!Places.isInitialized() && BuildConfig.MAPS_API_KEY.isNotBlank()) {
            Places.initialize(applicationContext, BuildConfig.MAPS_API_KEY)
        }
        setContent { PhotoExifTheme { ExifEditorApp(viewModel) } }
    }
}

private val Primary = Color(0xFF6750A4)
private val PrimaryPressed = Color(0xFF4F378B)
private val PrimaryContainer = Color(0xFFEADDFF)
private val PrimaryContainerSoft = Color(0xFFF0E8FF)
private val Background = Color(0xFFF8F7FC)
private val Surface = Color(0xFFFFFFFF)
private val SurfaceVariant = Color(0xFFFBF9FF)
private val InputBackground = Color(0xFFFAF8FD)
private val OutlineStrong = Color(0xFFDAD4E2)
private val TextColor = Color(0xFF201D2B)
private val TextMuted = Color(0xFF605C70)
private val TextMuted2 = Color(0xFF7E7989)
private val ErrorColor = Color(0xFFB3261E)
private val ButtonShape = RoundedCornerShape(16.dp)
private val CardShape = RoundedCornerShape(20.dp)
private val TextFieldShape = RoundedCornerShape(14.dp)
private val ControlHeight = 52.dp
private val SearchControlHeight = 60.dp
private const val MapDefaultZoom = 12

@Composable
private fun PhotoExifTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Primary,
            onPrimary = Color.White,
            primaryContainer = PrimaryContainer,
            onPrimaryContainer = PrimaryPressed,
            background = Background,
            onBackground = TextColor,
            surface = Surface,
            onSurface = TextColor,
            surfaceVariant = SurfaceVariant,
            onSurfaceVariant = TextMuted,
            outline = OutlineStrong,
            error = ErrorColor,
        ),
        content = content,
    )
}

@Composable
private fun panelTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Primary,
    unfocusedBorderColor = OutlineStrong,
    focusedLabelColor = Primary,
    unfocusedLabelColor = TextMuted,
    cursorColor = Primary,
    focusedContainerColor = InputBackground,
    unfocusedContainerColor = InputBackground,
)

@Composable
private fun PrimaryPanelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = ControlHeight,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Primary,
            contentColor = Color.White,
            disabledContainerColor = PrimaryContainer,
            disabledContentColor = TextMuted,
        ),
        content = content,
    )
}

@Composable
private fun SecondaryPanelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = ControlHeight,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height),
        shape = ButtonShape,
        border = BorderStroke(1.dp, PrimaryContainer),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PrimaryContainerSoft,
            contentColor = Primary,
            disabledContainerColor = SurfaceVariant,
            disabledContentColor = TextMuted2,
        ),
        content = content,
    )
}

@Composable
private fun PanelTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = ButtonShape,
        colors = ButtonDefaults.textButtonColors(contentColor = Primary, disabledContentColor = TextMuted2),
        content = content,
    )
}

@Composable
fun ExifEditorApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showMap by remember { mutableStateOf(false) }
    var confirmFolderSave by remember { mutableStateOf(false) }
    var batchFields by remember(state.folderUri) { mutableStateOf(emptySet<ExifField>()) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            vm.selectImage(it)
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            vm.selectFolder(it)
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryPanelButton(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.single_image)) }
                SecondaryPanelButton(onClick = { folderPicker.launch(null) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.choose_folder)) }
            }
            if (state.selectedUri == null) EmptyCard()
            else {
                Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = CardShape) {
                    AsyncImage(
                        model = state.selectedUri,
                        contentDescription = stringResource(R.string.current_photo),
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f),
                        contentScale = ContentScale.Crop,
                    )
                    Text(
                        if (state.folderUri == null) stringResource(R.string.editing_single) else stringResource(R.string.folder_summary, state.folderImageCount),
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                EditorFields(state.data, vm::update, onMap = { showMap = true })
                if (state.folderUri != null) {
                    BatchFieldSelector(batchFields) { field, checked ->
                        batchFields = if (checked) batchFields + field else batchFields - field
                    }
                }
                PrimaryPanelButton(
                    onClick = { vm.save(false) },
                    enabled = !state.loading && valid(state.data),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.save_current)) }
                if (state.folderUri != null) {
                    SecondaryPanelButton(
                        onClick = { confirmFolderSave = true },
                        enabled = !state.loading && valid(state.data) && batchFields.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.apply_all, state.folderImageCount)) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (state.loading) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .16f)), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
    if (showMap) MapPickerDialog(state.data, onDismiss = { showMap = false }) { lat, lon ->
        vm.update(state.data.copy(latitude = lat.toString(), longitude = lon.toString()))
        showMap = false
    }
    if (confirmFolderSave) AlertDialog(
        onDismissRequest = { confirmFolderSave = false },
        title = { Text(stringResource(R.string.batch_confirm_title)) },
        text = {
            Text(stringResource(R.string.batch_confirm_message, batchFields.size, state.folderImageCount))
        },
        confirmButton = { PanelTextButton(onClick = { confirmFolderSave = false; vm.save(true, batchFields) }) { Text(stringResource(R.string.confirm_apply)) } },
        dismissButton = { PanelTextButton(onClick = { confirmFolderSave = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun BatchFieldSelector(selected: Set<ExifField>, onChange: (ExifField, Boolean) -> Unit) {
    val fields = listOf(
        ExifField.DATE_TIME to stringResource(R.string.date_time),
        ExifField.GPS to stringResource(R.string.gps_location),
        ExifField.MAKE to stringResource(R.string.camera_make),
        ExifField.MODEL to stringResource(R.string.camera_model),
        ExifField.DESCRIPTION to stringResource(R.string.image_description),
    )
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = CardShape) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.batch_fields), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.batch_fields_hint), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            fields.forEach { (field, label) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = field in selected, onCheckedChange = { onChange(field, it) })
                    Text(label)
                }
            }
        }
    }
}

@Composable
private fun EmptyCard() {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Surface), shape = CardShape) {
        Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.empty_description), color = TextMuted)
        }
    }
}

@Composable
private fun EditorFields(data: ExifData, update: (ExifData) -> Unit, onMap: () -> Unit) {
    val context = LocalContext.current
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = CardShape) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.capture_info), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = data.dateTime,
                onValueChange = { update(data.copy(dateTime = it)) },
                label = { Text(stringResource(R.string.date_time)) },
                supportingText = { Text(stringResource(R.string.date_format)) },
                isError = data.dateTime.isNotBlank() && !validDate(data.dateTime),
                singleLine = true,
                shape = TextFieldShape,
                colors = panelTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryPanelButton(
                onClick = {
                    showDateTimePicker(context, data.dateTime) {
                        update(data.copy(dateTime = it))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.choose_date_time)) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    data.latitude,
                    { update(data.copy(latitude = it)) },
                    label = { Text(stringResource(R.string.latitude)) },
                    singleLine = true,
                    shape = TextFieldShape,
                    colors = panelTextFieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    data.longitude,
                    { update(data.copy(longitude = it)) },
                    label = { Text(stringResource(R.string.longitude)) },
                    singleLine = true,
                    shape = TextFieldShape,
                    colors = panelTextFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }
            SecondaryPanelButton(onClick = onMap, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.choose_on_map)) }
            PanelTextButton(onClick = { update(data.copy(latitude = "", longitude = "")) }) { Text(stringResource(R.string.clear_gps)) }
            Text(stringResource(R.string.other_exif), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(data.make, { update(data.copy(make = it)) }, label = { Text(stringResource(R.string.camera_make)) }, singleLine = true, shape = TextFieldShape, colors = panelTextFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(data.model, { update(data.copy(model = it)) }, label = { Text(stringResource(R.string.camera_model)) }, singleLine = true, shape = TextFieldShape, colors = panelTextFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(data.description, { update(data.copy(description = it)) }, label = { Text(stringResource(R.string.image_description)) }, shape = TextFieldShape, colors = panelTextFieldColors(), modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun validDate(value: String): Boolean = try {
    LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); true
} catch (_: DateTimeParseException) { false }

private fun showDateTimePicker(context: android.content.Context, currentValue: String, onValue: (String) -> Unit) {
    val parsed = try {
        LocalDateTime.parse(currentValue, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
    } catch (_: DateTimeParseException) {
        LocalDateTime.now()
    }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    onValue(
                        LocalDateTime.of(year, month + 1, day, hour, minute, parsed.second)
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                    )
                },
                parsed.hour,
                parsed.minute,
                true,
            ).show()
        },
        parsed.year,
        parsed.monthValue - 1,
        parsed.dayOfMonth,
    ).show()
}

private fun valid(data: ExifData): Boolean {
    val dateOk = data.dateTime.isBlank() || validDate(data.dateTime)
    val lat = data.latitude.toDoubleOrNull()
    val lon = data.longitude.toDoubleOrNull()
    val gpsOk = (data.latitude.isBlank() && data.longitude.isBlank()) || (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0)
    return dateOk && gpsOk
}

private data class PlaceSuggestion(
    val placeId: String,
    val title: String,
    val subtitle: String,
    val latLng: LatLng? = null,
)

@Composable
private fun MapPickerDialog(data: ExifData, onDismiss: () -> Unit, onSelect: (Double, Double) -> Unit) {
    val initial = LatLng(data.latitude.toDoubleOrNull() ?: 25.2048, data.longitude.toDoubleOrNull() ?: 55.2708)
    var selected by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    var searchMessage by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf(emptyList<PlaceSuggestion>()) }
    var searching by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val placesClient = remember {
        if (Places.isInitialized()) Places.createClient(context) else null
    }
    val scope = rememberCoroutineScope()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.map_title), style = MaterialTheme.typography.headlineSmall)
                Row(
                    Modifier.fillMaxWidth().zIndex(2f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            searchMessage = null
                            suggestions = emptyList()
                        },
                        placeholder = { Text(stringResource(R.string.search_location)) },
                        singleLine = true,
                        shape = TextFieldShape,
                        colors = panelTextFieldColors(),
                        modifier = Modifier.weight(1f).height(SearchControlHeight),
                    )
                    PrimaryPanelButton(
                        enabled = query.isNotBlank() && !searching,
                        height = SearchControlHeight,
                        modifier = Modifier.width(112.dp),
                        onClick = {
                            scope.launch {
                                searching = true
                                suggestions = emptyList()
                                val result = searchLocations(context, placesClient, query, selected)
                                searching = false
                                suggestions = result
                                searchMessage = if (suggestions.isEmpty()) context.getString(R.string.location_not_found) else null
                            }
                        },
                    ) { Text(if (searching) stringResource(R.string.searching) else stringResource(R.string.search)) }
                }
                searchMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                suggestions.take(3).forEach { suggestion ->
                    SecondaryPanelButton(
                        enabled = !searching,
                        onClick = {
                            scope.launch {
                                searching = true
                                val point = suggestion.latLng ?: fetchPlaceLatLng(placesClient, suggestion.placeId)
                                searching = false
                                if (point == null) {
                                    searchMessage = context.getString(R.string.location_not_found)
                                } else {
                                    selected = point
                                    query = suggestion.title
                                    suggestions = emptyList()
                                    searchMessage = null
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().zIndex(2f),
                    ) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text(suggestion.title, style = MaterialTheme.typography.bodyMedium)
                            if (suggestion.subtitle.isNotBlank()) {
                                Text(suggestion.subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.select_place), style = MaterialTheme.typography.labelMedium)
                    }
                }
                OsmMapView(selected, onPoint = { selected = it }, modifier = Modifier.fillMaxWidth().height(360.dp).zIndex(0f))
                Text("${"%.6f".format(selected.latitude)}, ${"%.6f".format(selected.longitude)}")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PanelTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    PanelTextButton(onClick = { onSelect(selected.latitude, selected.longitude) }) { Text(stringResource(R.string.use_location)) }
                }
            }
        }
    }
}

@Composable
private fun OsmMapView(
    focusPoint: LatLng,
    onPoint: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnPoint = rememberUpdatedState(onPoint)
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 2.0
            maxZoomLevel = 19.0
            controller.setZoom(MapDefaultZoom.toDouble())
        }
    }
    val marker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            isDraggable = true
            setOnMarkerDragListener(
                object : Marker.OnMarkerDragListener {
                    override fun onMarkerDrag(marker: Marker?) = Unit
                    override fun onMarkerDragStart(marker: Marker?) = Unit
                    override fun onMarkerDragEnd(marker: Marker?) {
                        marker?.position?.let { currentOnPoint.value(LatLng(it.latitude, it.longitude)) }
                    }
                },
            )
        }
    }
    val mapEventsOverlay = remember(mapView) {
        MapEventsOverlay(
            object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                    currentOnPoint.value(LatLng(point.latitude, point.longitude))
                    return true
                }

                override fun longPressHelper(point: GeoPoint): Boolean = false
            },
        )
    }
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_DESTROY -> mapView.onDetach()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (!mapView.overlays.contains(mapEventsOverlay)) mapView.overlays.add(mapEventsOverlay)
        if (!mapView.overlays.contains(marker)) mapView.overlays.add(marker)
        mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
        }
    }
    LaunchedEffect(focusPoint.latitude, focusPoint.longitude) {
        val point = GeoPoint(focusPoint.latitude, focusPoint.longitude)
        marker.position = point
        mapView.controller.setCenter(point)
        if (mapView.zoomLevelDouble < MapDefaultZoom) mapView.controller.setZoom(MapDefaultZoom.toDouble())
        mapView.invalidate()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceVariant),
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { it.invalidate() },
        )
    }
}

private suspend fun searchLocations(
    context: android.content.Context,
    client: PlacesClient?,
    query: String,
    biasCenter: LatLng,
): List<PlaceSuggestion> {
    val placesSuggestions = searchPlaces(client, query, biasCenter).getOrDefault(emptyList())
    if (placesSuggestions.isNotEmpty()) return placesSuggestions
    val onlineSuggestions = nominatimSuggestions(query)
    if (onlineSuggestions.isNotEmpty()) return onlineSuggestions
    return geocodeSuggestions(context, query)
}

private suspend fun searchPlaces(
    client: PlacesClient?,
    query: String,
    biasCenter: LatLng,
): Result<List<PlaceSuggestion>> = withContext(Dispatchers.IO) {
    if (client == null) return@withContext Result.failure(IllegalStateException("Places API is not initialized"))
    runCatching {
        val request = FindAutocompletePredictionsRequest.builder()
            .setQuery(query.trim())
            .setLocationBias(
                RectangularBounds.newInstance(
                    LatLng((biasCenter.latitude - 1.0).coerceAtLeast(-90.0), (biasCenter.longitude - 1.0).coerceAtLeast(-180.0)),
                    LatLng((biasCenter.latitude + 1.0).coerceAtMost(90.0), (biasCenter.longitude + 1.0).coerceAtMost(180.0)),
                ),
            )
            .build()
        client.findAutocompletePredictions(request).await().autocompletePredictions.map { prediction ->
            PlaceSuggestion(
                placeId = prediction.placeId,
                title = prediction.getPrimaryText(null).toString(),
                subtitle = prediction.getSecondaryText(null).toString(),
            )
        }
    }
}

private suspend fun nominatimSuggestions(query: String): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
    runCatching {
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        val url = URL("https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=5&q=$encoded")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "PhotoExifEditor/0.1 Android")
            setRequestProperty("Accept-Language", Locale.getDefault().toLanguageTag())
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching emptyList()
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val results = JSONArray(body)
            buildList {
                for (index in 0 until results.length()) {
                    val item = results.getJSONObject(index)
                    val lat = item.optString("lat").toDoubleOrNull() ?: continue
                    val lon = item.optString("lon").toDoubleOrNull() ?: continue
                    val displayName = item.optString("display_name")
                    val title = item.optJSONObject("address")?.let { address ->
                        address.optString("city")
                            .ifBlank { address.optString("town") }
                            .ifBlank { address.optString("county") }
                            .ifBlank { address.optString("state") }
                    }.orEmpty().ifBlank {
                        displayName.substringBefore(",").ifBlank { query.trim() }
                    }
                    val subtitle = displayName.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() && it != title }
                        .take(3)
                        .joinToString(", ")
                    add(
                        PlaceSuggestion(
                            placeId = "",
                            title = title,
                            subtitle = subtitle,
                            latLng = LatLng(lat, lon),
                        ),
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(emptyList())
}

@Suppress("DEPRECATION")
private suspend fun geocodeSuggestions(
    context: android.content.Context,
    query: String,
): List<PlaceSuggestion> = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext emptyList()
    runCatching {
        Geocoder(context, Locale.getDefault())
            .getFromLocationName(query.trim(), 5)
            .orEmpty()
            .mapNotNull { address ->
                val latLng = LatLng(address.latitude, address.longitude)
                val addressLine = address.getAddressLine(0).orEmpty()
                val title = address.featureName
                    ?: address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
                    ?: query.trim()
                val subtitle = listOfNotNull(
                    address.locality?.takeIf { it != title },
                    address.adminArea?.takeIf { it != title },
                    address.countryName,
                ).distinct().joinToString(", ").ifBlank {
                    addressLine
                }
                if (!matchesQuery(query, title, subtitle, addressLine)) return@mapNotNull null
                PlaceSuggestion(
                    placeId = "",
                    title = title,
                    subtitle = subtitle,
                    latLng = latLng,
                )
            }
    }.getOrDefault(emptyList())
}

private fun matchesQuery(query: String, vararg values: String): Boolean {
    val normalizedQuery = query.trim().lowercase(Locale.ROOT)
    if (normalizedQuery.isBlank()) return false
    return values.any { value ->
        value.lowercase(Locale.ROOT).contains(normalizedQuery)
    }
}

private suspend fun fetchPlaceLatLng(client: PlacesClient?, placeId: String): LatLng? = withContext(Dispatchers.IO) {
    if (client == null) return@withContext null
    runCatching {
        val request = FetchPlaceRequest.builder(placeId, listOf(Place.Field.LAT_LNG)).build()
        client.fetchPlace(request).await().place.latLng
    }.getOrNull()
}
