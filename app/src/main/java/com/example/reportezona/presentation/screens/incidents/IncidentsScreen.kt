package com.example.reportezona.presentation.screens.incidents

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.reportezona.domain.model.IncidentCategory
import com.example.reportezona.domain.model.IncidentReport
import com.example.reportezona.domain.model.IncidentStatus
import com.example.reportezona.domain.model.UserRole
import com.example.reportezona.util.LocationUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentsScreen(
    viewModel: IncidentsViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToContact: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val session by viewModel.currentUserSession.collectAsStateWithLifecycle()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbarHostState = remember { SnackbarHostState() }

    // Estados para diálogos de confirmación
    var showLogoutDialog by remember { mutableStateOf(false) }
    var incidentToDeleteId by remember { mutableStateOf<String?>(null) }

    // Solicitar permiso de notificaciones en Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ReporteZona", fontWeight = FontWeight.Bold)
                        val roleText = if (session?.role == UserRole.OPERADOR) "MODO OPERADOR" else "MODO CIUDADANO"
                        Text(roleText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateToContact) {
                        Icon(Icons.Default.SupportAgent, contentDescription = "Contacto")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshFromServer() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
                    }
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        },
        floatingActionButton = {
            if (session?.role == UserRole.CIUDADANO || session?.role == null) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openCreateDialog(context) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nuevo Reporte") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(52.dp)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Fila horizontal de chips de filtro por estado
            ScrollableTabRow(
                selectedTabIndex = when (uiState.selectedFilter) {
                    null -> 0
                    IncidentStatus.PENDIENTE -> 1
                    IncidentStatus.EN_PROCESO -> 2
                    IncidentStatus.RESUELTO -> 3
                },
                edgePadding = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = uiState.selectedFilter == null,
                    onClick = { viewModel.setFilter(null) },
                    label = { Text("Todos (${uiState.incidents.size})") }
                )
                FilterChip(
                    selected = uiState.selectedFilter == IncidentStatus.PENDIENTE,
                    onClick = { viewModel.setFilter(IncidentStatus.PENDIENTE) },
                    label = { Text("Pendiente") }
                )
                FilterChip(
                    selected = uiState.selectedFilter == IncidentStatus.EN_PROCESO,
                    onClick = { viewModel.setFilter(IncidentStatus.EN_PROCESO) },
                    label = { Text("En Proceso") }
                )
                FilterChip(
                    selected = uiState.selectedFilter == IncidentStatus.RESUELTO,
                    onClick = { viewModel.setFilter(IncidentStatus.RESUELTO) },
                    label = { Text("Resuelto") }
                )
            }

            val displayedIncidents = if (uiState.selectedFilter == null) {
                uiState.incidents
            } else {
                uiState.incidents.filter { it.status == uiState.selectedFilter }
            }

            if (displayedIncidents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inbox,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Sin reportes registrados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No hay incidencias en este filtro o la lista está vacía.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(displayedIncidents, key = { it.id }) { incident ->
                        IncidentCardItem(
                            incident = incident,
                            userRole = session?.role ?: UserRole.CIUDADANO,
                            onStatusChanged = { newStatus -> viewModel.updateStatus(incident.id, newStatus) },
                            onDeleteRequest = { incidentToDeleteId = incident.id }
                        )
                    }
                }
            }
        }

        // Modal Bottom Sheet de Creación (Ciudadano)
        if (formState.showDialog) {
            CreateIncidentBottomSheet(
                formState = formState,
                sheetState = sheetState,
                onDismiss = { viewModel.dismissCreateDialog() },
                onCategorySelected = { viewModel.updateCategory(it) },
                onDescriptionChanged = { viewModel.updateDescription(it) },
                onRequestCameraUri = { ctx -> viewModel.prepareCameraUri(ctx) },
                onPhotoCaptured = { viewModel.onPhotoCaptured(context) },
                onFetchLocation = { viewModel.fetchLocation(context) },
                onAcknowledgeDuplicate = { viewModel.acknowledgeDuplicate() },
                onSubmit = { viewModel.saveIncident() }
            )
        }

        // Diálogo de confirmación para Cerrar Sesión
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { Text("Cerrar Sesión") },
                text = { Text("¿Estás seguro de que deseas salir de ReporteZona?") },
                confirmButton = {
                    TextButton(onClick = {
                        showLogoutDialog = false
                        viewModel.logout(onNavigateToLogin)
                    }) {
                        Text("Sí, Salir", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        // Diálogo de confirmación para Eliminar Incidencia
        if (incidentToDeleteId != null) {
            AlertDialog(
                onDismissRequest = { incidentToDeleteId = null },
                title = { Text("Eliminar Incidencia") },
                text = { Text("¿Estás seguro de eliminar este reporte permanentemente?") },
                confirmButton = {
                    TextButton(onClick = {
                        incidentToDeleteId?.let { viewModel.deleteIncident(it) }
                        incidentToDeleteId = null
                    }) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { incidentToDeleteId = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
fun IncidentCardItem(
    incident: IncidentReport,
    userRole: UserRole,
    onStatusChanged: (IncidentStatus) -> Unit,
    onDeleteRequest: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Nivel 1: Header (Categoría / StatusBadge + Acciones Operador)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status = incident.status)
                if (userRole == UserRole.OPERADOR) {
                    IconButton(onClick = onDeleteRequest, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Nivel 2: Contenido Principal (Categoría y Descripción)
            Column {
                Text(
                    text = incident.category.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = incident.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Imagen adjunta opcional
            if (!incident.photoUri.isNullOrEmpty()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(incident.photoUri).crossfade(true).build(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            // Nivel 3: Región Común / Metadatos (Gestalt - Separado visualmente con surfaceContainerLowest)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(incident.timestamp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )

                    if (incident.isPendingSync) {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                                Text("Pendiente", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Sincronizado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Acciones exclusivas del Modo Operador (Ley de Fitts: Botones táctiles cómodos >= 48dp)
            if (userRole == UserRole.OPERADOR) {
                val lat = incident.latitude
                val lng = incident.longitude
                if (lat != null && lng != null) {
                    val context = LocalContext.current
                    OutlinedButton(
                        onClick = {
                            val label = Uri.encode("${incident.category.displayName}: ${incident.description}")
                            val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
                            val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                            context.startActivity(mapIntent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Ver en mapa", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ver en Mapa (%.4f, %.4f)".format(Locale.US, lat, lng),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncidentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = incident.status == st,
                            onClick = { onStatusChanged(st) },
                            label = { Text(st.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: IncidentStatus) {
    val (containerColor, contentColor, icon) = when (status) {
        IncidentStatus.PENDIENTE -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.Schedule
        )
        IncidentStatus.EN_PROCESO -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.Autorenew
        )
        IncidentStatus.RESUELTO -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Default.CheckCircle
        )
    }
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = contentColor
            )
            Text(
                text = status.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateIncidentBottomSheet(
    formState: CreateIncidentFormState,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onCategorySelected: (IncidentCategory) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onRequestCameraUri: (Context) -> Uri,
    onPhotoCaptured: () -> Unit,
    onFetchLocation: () -> Unit,
    onAcknowledgeDuplicate: () -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> if (success) onPhotoCaptured() }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) takePictureLauncher.launch(onRequestCameraUri(context))
        else Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            onFetchLocation()
        } else {
            Toast.makeText(context, "Permiso de ubicación denegado", Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Registrar Incidencia Urbana", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // Tarjeta de aviso de duplicados amigable
            if (formState.potentialDuplicates.isNotEmpty() && !formState.userAcknowledgedDuplicate) {
                val match = formState.potentialDuplicates.first()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "¡Reporte similar encontrado a menos de 50m!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ya existe un reporte activo de ${match.category.displayName} cerca: \"${match.description}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = onAcknowledgeDuplicate) {
                                Text("Es un problema distinto, continuar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (formState.impactWarning) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("¡Movimiento brusco o impacto detectado!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column {
                Text("Categoría:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IncidentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = formState.category == cat,
                            onClick = { onCategorySelected(cat) },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
            }

            // Sección de Fotografía (Fitts: Altura mínima 48dp)
            val photo = formState.savedPhotoPath ?: formState.tempPhotoUri
            if (photo != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(photo).crossfade(true).build(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    OutlinedButton(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cambiar foto", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tomar Fotografía (Obligatorio)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            // Sección de Ubicación GPS (Nielsen: Visibilidad del estado del sistema con éxito verde)
            if (formState.latitude != null && formState.longitude != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Column {
                                Text("GPS Capturado con éxito", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("%.4f, %.4f".format(Locale.US, formState.latitude, formState.longitude), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        TextButton(onClick = {
                            if (LocationUtils.hasLocationPermission(context)) onFetchLocation()
                            else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }) {
                            Text("Actualizar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = {
                        if (LocationUtils.hasLocationPermission(context)) onFetchLocation()
                        else locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !formState.isFetchingLocation
                ) {
                    if (formState.isFetchingLocation) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Obteniendo GPS...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Obtener Ubicación GPS (Obligatorio)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedTextField(
                value = formState.description,
                onValueChange = onDescriptionChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Descripción del incidente (Obligatorio)") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Botón Principal de Envío (Fitts: Altura de 52dp, fácil alcance con el pulgar)
            Button(
                onClick = onSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = formState.isValid && !formState.isSaving,
                shape = RoundedCornerShape(14.dp)
            ) {
                if (formState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Guardar y Enviar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
