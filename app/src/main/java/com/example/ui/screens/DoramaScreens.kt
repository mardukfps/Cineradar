package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.DoramaEntity
import com.example.ui.components.DoramaGridCard
import com.example.ui.components.InteractiveRatingBar
import com.example.ui.theme.GoldRating
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.DoramaViewModel

@Composable
fun DashboardScreen(
    viewModel: DoramaViewModel,
    onDoramaSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allVideos by viewModel.allDoramas.collectAsState()
    val recommendations by viewModel.recommendations.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResult by viewModel.searchResult.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()

    val categories = listOf("Todos", "K-Drama", "J-Drama", "C-Drama")
    val genres = listOf("Todos", "Drama", "Romance", "Comedy", "Thriller", "Action", "Fantasy")

    val catalogList = if (searchQuery.isNotEmpty()) {
        searchResult
    } else {
        allVideos.filter {
            (selectedCategory == "Todos" || it.category == selectedCategory) &&
            (selectedGenre == "Todos" || it.genreIds.contains(selectedGenre, ignoreCase = true)) &&
            (!isOfflineMode || it.isDownloaded)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp)
    ) {
        // Advanced Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text(text = if (isOfflineMode) "Buscar doramas baixados..." else "Busca avançada (TMDb / Locais)...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Busca") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Limpar")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_field"),
                shape = RoundedCornerShape(24.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Offline Banner indicator
        if (isOfflineMode) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageUrl = null, imageVector = Icons.Default.CloudOff, contentDescription = "Offline", tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Modo Offline Ativo",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 14.sp
                            )
                            Text(
                                "Exibindo apenas produções baixadas localmente no aparelho.",
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Personalized Recommendations Feed Banner
        if (searchQuery.isEmpty() && recommendations.isNotEmpty()) {
            item {
                Text(
                    text = "Dicas Inteligentes para Você ✨",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    items(recommendations) { doc ->
                        Box(
                            modifier = Modifier
                                .width(280.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .clickable { onDoramaSelected(doc.id) }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = doc.posterPath ?: "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500",
                                    contentDescription = doc.title,
                                    modifier = Modifier
                                        .width(70.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                
                                Spacer(modifier = Modifier.width(12.dp))
                                
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "Recomendado por IA",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = doc.title,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = doc.overview,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Category Selection Headers Row
        if (searchQuery.isEmpty()) {
            item {
                Text(
                    text = "Explorar Categorias",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setCategory(category) },
                            label = { Text(text = category, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Genres Selection Row chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    items(genres) { genre ->
                        val isSelected = selectedGenre == genre
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setGenre(genre) },
                            label = { Text(text = genre, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Resultados da Busca (${searchResult.size})",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }

        // Catalog List Grid
        if (catalogList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isOfflineMode) "Nenhum dorama baixado corresponde aos filtros." else "Nenhuma produção encontrada.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            // Displaying Grid with Custom Rows because Native LazyColumn/LazyVerticalGrid nesting does not share scrolling easily!
            val chunked = catalogList.chunked(2)
            items(chunked) { rowList ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (dorama in rowList) {
                        DoramaGridCard(
                            dorama = dorama,
                            onClick = { onDoramaSelected(dorama.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowList.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListScreen(
    viewModel: DoramaViewModel,
    onDoramaSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favorites.collectAsState()
    val watched by viewModel.watched.collectAsState()
    val customLists by viewModel.customLists.collectAsState()
    val activeCustomList by viewModel.activeCustomList.collectAsState()
    val activeListDoramas by viewModel.activeCustomListDoramas.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    var newListDesc by remember { mutableStateOf("") }

    var selectedTab by remember { mutableStateOf(0) } // 0 = Watched, 1 = Favorites, 2 = Custom Lists

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("mylist_screen")
    ) {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0; viewModel.selectCustomList(null) }) {
                Text(text = "Assistidos (${watched.size})", modifier = Modifier.padding(vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1; viewModel.selectCustomList(null) }) {
                Text(text = "Favoritos (${favorites.size})", modifier = Modifier.padding(vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }) {
                Text(text = "Listas Custom (${customLists.size})", modifier = Modifier.padding(vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(16.dp)
        ) {
            when (selectedTab) {
                0 -> { // Watched view list
                    if (watched.isEmpty()) {
                        EmptyListPlaceholder("Você ainda não marcou nenhum dorama como assistido.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(watched) { dorama ->
                                HorizontalDoramaRow(dorama, onDoramaSelected)
                            }
                        }
                    }
                }
                1 -> { // Favorites view list
                    if (favorites.isEmpty()) {
                        EmptyListPlaceholder("Sua lista de favoritos está vazia.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(favorites) { dorama ->
                                HorizontalDoramaRow(dorama, onDoramaSelected)
                            }
                        }
                    }
                }
                2 -> { // Custom Lists view manager
                    if (activeCustomList != null) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { viewModel.selectCustomList(null) }) {
                                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Voltar")
                                }
                                Text(
                                    text = activeCustomList!!.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                IconButton(onClick = { viewModel.deleteList(activeCustomList!!.id) }) {
                                    Icon(imageVector = Icons.Outlined.Delete, contentDescription = "Deletar Lista", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text(
                                text = activeCustomList!!.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
                            )
                            
                            if (activeListDoramas.isEmpty()) {
                                EmptyListPlaceholder("Nenhum dorama adicionado nesta lista.")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(activeListDoramas) { dorama ->
                                        HorizontalDoramaRow(dorama, onDoramaSelected)
                                    }
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (customLists.isEmpty()) {
                                EmptyListPlaceholder("Crie listas personalizadas para organizar seus doramas!")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(customLists) { list ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.selectCustomList(list.id) },
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(list.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(list.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Mais", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                    item { Spacer(modifier = Modifier.height(72.dp)) } // Padding for fab
                                }
                            }

                            // Floating action button inside lists tab
                            FloatingActionButton(
                                onClick = { showAddDialog = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 16.dp)
                                    .testTag("create_list_fab")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Nova Lista", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Criar Nova Lista", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        label = { Text("Nome da Lista") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = newListDesc,
                        onValueChange = { newListDesc = it },
                        label = { Text("Descrição detalhada") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newListName.isNotBlank()) {
                            viewModel.createList(newListName, newListDesc)
                            newListName = ""
                            newListDesc = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Criar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun NotificationsScreen(
    viewModel: DoramaViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.notifications.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("notifications_screen")
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Avisos & Lançamentos 🔔",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (logs.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearAllNotifications() }) {
                        Text("Limpar tudo", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillParentMaxSize()
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageUrl = null, imageVector = Icons.Default.NotificationsNone, contentDescription = "Sem alertas", modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Tudo limpo por aqui!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Novos episódios e lançamentos aparecerão aqui.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }
            }
        } else {
            items(logs) { log ->
                val isUnread = !log.isRead
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.readNotification(log.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnread) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    border = if (isUnread) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (log.type == "NEW_EPISODE") Icons.Default.PlayCircleOutline else Icons.Default.MovieFilter,
                            contentDescription = log.type,
                            tint = if (log.type == "NEW_EPISODE") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(log.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (isUnread) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(log.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            val sdf = java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                            val dateString = sdf.format(java.util.Date(log.timestamp))
                            Text(dateString, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: DoramaViewModel,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.traktProfile.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val allVideos by viewModel.allDoramas.collectAsState()

    var traktUsername by remember { mutableStateOf("") }
    val localContext = LocalContext.current

    val unreadNotifications by viewModel.notifications.map { list -> list.any { !it.isRead } }
        .collectAsState(initial = false)

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(syncStatus) {
        if (syncStatus != null) {
            snackbarHostState.showSnackbar(syncStatus!!)
            viewModel.clearSyncStatus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Trakt Synchronization Hub
            item {
                Text("Sincronização Trakt.tv 📡", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (profile != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.AccountCircle, contentDescription = "Perfil", modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(text = "Conectado", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Text(text = "@${profile!!.username}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                                TextButton(onClick = { viewModel.disconnectTrakt() }) {
                                    Text("Desconectar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Button(
                                onClick = { viewModel.syncWithTrakt() },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sincronizando progresso...")
                                } else {
                                    Icon(imageVector = Icons.Default.Sync, contentDescription = "Sincronizar")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Sincronizar Progresso com Nuvem")
                                }
                            }
                        } else {
                            Text(
                                "Mantenha o progresso dos seus doramas, histórico de episódios e observações de notas sincronizados entre seus dispositivos usando o Trakt.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = traktUsername,
                                onValueChange = { traktUsername = it },
                                label = { Text("Nome de usuário do Trakt") },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Nome da conta") }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (traktUsername.isNotBlank()) {
                                        viewModel.connectTrakt(traktUsername)
                                        traktUsername = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = Icons.Default.Link, contentDescription = "Conectar")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Vincular conta Trakt")
                            }
                        }
                    }
                }
            }

            // Developer Testing Levers / Emulators for notifications
            item {
                Text("Simulador de Atualizações ⚡", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Dispare atualizações simuladas para testar o sistema de notificações de novos episódios e novos doramas lançados.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        // Scenario 1: New Episode
                        Button(
                            onClick = {
                                val squash = allVideos.find { it.id == "squi_1006" }
                                if (squash != null) {
                                    viewModel.simulateEpisodeRelease("squi_1006")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                        ) {
                            Icon(imageVector = Icons.Default.PlaylistAddCheck, contentDescription = "Simulate")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simular Novo Ep: Round 6")
                        }

                        // Scenario 2: New Title addition
                        Button(
                            onClick = {
                                viewModel.simulateNewTitleRelease(
                                    title = "Alquimia das Almas (Alchemy of Souls)",
                                    genres = "Fantasy,Action,Romance",
                                    category = "K-Drama"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                        ) {
                            Icon(imageVector = Icons.Default.NewReleases, contentDescription = "Simulate")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simular Lançamento: Alquimia das Almas")
                        }
                    }
                }
            }
        }
    }
}

// Subordinate components
@Composable
fun HorizontalDoramaRow(
    dorama: DoramaEntity,
    onClick: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(dorama.id) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(8.dp).fillMaxWidth()) {
            AsyncImage(
                model = dorama.posterPath ?: "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500",
                contentDescription = dorama.title,
                modifier = Modifier
                    .width(56.dp)
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).align(Alignment.CenterVertically)) {
                Text(dorama.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(dorama.category, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                
                if (dorama.userWatched) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Assistido", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ep. ${dorama.lastWatchedEpisode}/${dorama.episodesCount}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (dorama.userRating != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(imageVector = Icons.Filled.Star, contentDescription = "Estrela", modifier = Modifier.size(12.dp), tint = GoldRating)
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(text = dorama.userRating.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Ir", modifier = Modifier.align(Alignment.CenterVertically), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyListPlaceholder(message: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = Icons.Outlined.FolderOpen, contentDescription = "Sem dados", modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

// Simple dynamic image load icon helper
@Composable
fun Icon(imageUrl: String?, imageVector: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier) {
    Icon(imageVector = imageVector, contentDescription = contentDescription, tint = tint, modifier = modifier)
}
