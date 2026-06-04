package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import com.example.ui.components.InteractiveRatingBar
import com.example.ui.theme.GoldRating
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.DoramaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoramaDetailScreen(
    dorama: DoramaEntity,
    viewModel: DoramaViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customLists by viewModel.customLists.collectAsState()
    
    var userWatched by remember(dorama.id) { mutableStateOf(dorama.userWatched) }
    var lastEpInput by remember(dorama.id) { mutableStateOf(dorama.lastWatchedEpisode.toString()) }
    var userRating by remember(dorama.id) { mutableStateOf(dorama.userRating ?: 0f) }
    var userNotes by remember(dorama.id) { mutableStateOf(dorama.userNotes ?: "") }
    var userRec by remember(dorama.id) { mutableStateOf(dorama.userRecommendation) } // "Loved it", "Meh", "Skip"

    var showListSelectorDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("dorama_detail_screen")
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top backdrop image with floating icons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            AsyncImage(
                model = dorama.backdropPath ?: "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=1200",
                contentDescription = dorama.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            
            // Back/Close floating action
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .testTag("detail_close_button")
            ) {
                Icon(imageVector = Icons.Outlined.Close, contentDescription = "Fechar Details", tint = Color.White)
            }

            // Backdrop ambient gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.95f)),
                            startY = 100f
                        )
                    )
            )

            // Title info floating overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = dorama.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Filled.Star, contentDescription = "TMDb", tint = GoldRating, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${dorama.rating} (TMDb / MDL)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Surface(
                        color = RosePrimary,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = dorama.category,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Subcontents
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Actions block: Favorite, Download, Add to Custom List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Favorite
                IconButtonWithLabel(
                    icon = if (dorama.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (dorama.isFavorite) "Favoritado" else "Favoritar",
                    onClick = { viewModel.toggleFavorite(dorama.id) },
                    tint = if (dorama.isFavorite) RosePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Custom List
                IconButtonWithLabel(
                    icon = Icons.Outlined.BookmarkAdd,
                    label = "Salvar em Lista",
                    onClick = { showListSelectorDialog = true }
                )

                // Download Toggle
                val isDownloaded = dorama.isDownloaded
                IconButtonWithLabel(
                    icon = if (isDownloaded) Icons.Filled.SystemUpdateAlt else Icons.Outlined.DownloadForOffline,
                    label = if (isDownloaded) "Baixado ✓" else "Baixar Offline",
                    onClick = { viewModel.toggleDownload(dorama.id) },
                    tint = if (isDownloaded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Divider()

            // Original Title, release date & status
            Column {
                Text(text = "Título Original", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(text = dorama.originalTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(text = "Lançamento", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(text = dorama.releaseDate, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Column {
                        Text(text = "Episódios", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Text(text = dorama.episodesCount.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Column {
                        Text(text = "Status", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Surface(
                            color = if (dorama.status == "Completed") Color(0xFF4CAF50).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = dorama.status,
                                fontWeight = FontWeight.Bold,
                                color = if (dorama.status == "Completed") Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Gêneros Row tags
            Column {
                Text(text = "Gêneros", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (genre in dorama.genreIds.split(",")) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = genre.trim(),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Synopsis
            Column {
                Text(text = "Sinopse", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                Text(
                    text = dorama.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }

            Divider()

            // User Progress Log Section
            Text(text = "Histórico & Anotações Pessoais ✏️", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Switch Watched
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Marcar como Assistido", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Salvar progresso de visualização", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = userWatched,
                            onCheckedChange = { userWatched = it },
                            modifier = Modifier.testTag("watched_switch")
                        )
                    }

                    if (userWatched) {
                        // Current episode input textfield
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Último episódio assistido:", fontSize = 13.sp)
                            OutlinedTextField(
                                value = lastEpInput,
                                onValueChange = { 
                                    if (it.isEmpty() || it.toIntOrNull() != null) {
                                        lastEpInput = it 
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .width(80.dp)
                                    .testTag("episode_input"),
                                shape = RoundedCornerShape(8.dp),
                                textStyle = LocalTextStyle.current.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            )
                        }

                        // Rating star scroll interactive
                        Column {
                            Text(
                                text = "Sua Avaliação: ${if (userRating > 0) String.format("%.0f/5 Estrelas", userRating) else "Não avaliado"}",
                                fontSize = 13.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            InteractiveRatingBar(
                                rating = userRating,
                                onRatingChanged = { userRating = it },
                                modifier = Modifier.testTag("user_rating_bar")
                            )
                        }

                        // Recommendation feedback sentiment rows
                        Column {
                            Text(text = "Sua Recomendação Geral:", fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val recs = listOf("Loved it" to "Amei ❤️", "Meh" to "Ok 😐", "Skip" to "Ehh.. 👎")
                                for ((key, label) in recs) {
                                    val isChosen = userRec == key
                                    OutlinedButton(
                                        onClick = { userRec = if (isChosen) null else key },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isChosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                                            contentColor = if (isChosen) RosePrimary else MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = if (isChosen) BorderStroke(1.dp, RosePrimary) else null,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        // Review Comments Notes TextField input
                        Column {
                            Text(text = "Comentários & Anotações:", fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                            OutlinedTextField(
                                value = userNotes,
                                onValueChange = { userNotes = it },
                                placeholder = { Text("O que achou deste dorama? (Trilha sonora, atores, enredo...)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp)
                                    .testTag("user_notes_field"),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    // Save Progress CTA Button
                    Button(
                        onClick = {
                            val epNum = lastEpInput.toIntOrNull() ?: 0
                            viewModel.updateProgress(
                                id = dorama.id,
                                watched = userWatched,
                                lastEpisode = epNum,
                                rating = if (userRating > 0f) userRating else null,
                                notes = if (userNotes.isNotEmpty()) userNotes else null,
                                recommendation = userRec
                            )
                            onClose()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_progress_button")
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = "Salvar")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Salvar Progresso")
                    }
                }
            }
        }
    }

    // Modal List Selector dialog to append current Dorama inside a custom saved list
    if (showListSelectorDialog) {
        AlertDialog(
            onDismissRequest = { showListSelectorDialog = false },
            title = { Text("Salvar em Lista Personalizada", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    if (customLists.isEmpty()) {
                        Text("Você não tem listas customizadas criadas. Vá na aba 'Minhas Listas' para criar uma nova!", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("Selecione uma lista para adicionar este dorama:", fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 240.dp)) {
                            items(customLists) { list ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.selectCustomList(list.id)
                                            viewModel.addDoramaToActiveList(dorama.id)
                                            // Reset active custom list selection, to prevent navigation focus shift
                                            viewModel.selectCustomList(null)
                                            showListSelectorDialog = false
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                ) {
                                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(list.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showListSelectorDialog = false }) {
                    Text("Concluir")
                }
            }
        )
    }
}

@Composable
fun IconButtonWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .width(84.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
