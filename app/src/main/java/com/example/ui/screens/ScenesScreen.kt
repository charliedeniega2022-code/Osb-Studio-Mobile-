package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SceneBackdrop
import com.example.data.SceneEntity
import com.example.data.SourceEntity
import com.example.data.SourceType
import com.example.ui.StudioUiState
import com.example.ui.components.SceneBackdropImage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyAmber
import com.example.ui.theme.TallyAmberContainer
import com.example.ui.theme.TallyCrimson

@Composable
fun ScenesScreen(
    uiState: StudioUiState,
    onSelectProgram: (Long) -> Unit,
    onStagePreview: (Long) -> Unit,
    onCreateScene: (String, SceneBackdrop) -> Unit,
    onDuplicateScene: (SceneEntity) -> Unit,
    onRenameScene: (SceneEntity, String) -> Unit,
    onDeleteScene: (SceneEntity) -> Unit,
    onOpenOverlayEditor: (SceneEntity) -> Unit,
    onAddSource: (Long, String, SourceType) -> Unit,
    onToggleSourceVisibility: (SourceEntity) -> Unit,
    onDeleteSource: (SourceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeScene = uiState.programScene
    val previewScene = uiState.previewScene
    var inspectedSceneId by remember(uiState.scenes) {
        mutableStateOf(activeScene?.id ?: uiState.scenes.firstOrNull()?.id ?: 0L)
    }
    val inspectedScene = uiState.scenes.firstOrNull { it.id == inspectedSceneId } ?: activeScene
    val sourcesForInspected = inspectedScene?.let { scene ->
        uiState.allSources.filter { it.sceneId == scene.id }
    } ?: emptyList()

    var showCreateSceneDialog by remember { mutableStateOf(false) }
    var sceneToRename by remember { mutableStateOf<SceneEntity?>(null) }
    var showAddSourceDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScenesListPane(
                    scenes = uiState.scenes,
                    programSceneId = activeScene?.id,
                    previewSceneId = if (uiState.preferences.studioModeEnabled) previewScene?.id else null,
                    inspectedSceneId = inspectedScene?.id,
                    onInspect = { inspectedSceneId = it },
                    onSendProgram = onSelectProgram,
                    onStagePreview = onStagePreview,
                    onAddSceneClick = { showCreateSceneDialog = true },
                    onRenameClick = { sceneToRename = it },
                    onDuplicateClick = onDuplicateScene,
                    onDeleteClick = onDeleteScene,
                    onEditOverlayClick = onOpenOverlayEditor,
                    modifier = Modifier.weight(1f)
                )
                SourcesPane(
                    scene = inspectedScene,
                    sources = sourcesForInspected,
                    onAddSourceClick = { showAddSourceDialog = true },
                    onEditOverlayClick = { inspectedScene?.let(onOpenOverlayEditor) },
                    onToggleVisibility = onToggleSourceVisibility,
                    onDeleteSource = onDeleteSource,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.scenes_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Button(
                            onClick = { showCreateSceneDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = StudioObsidian
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_scene_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_scene))
                        }
                    }
                }

                items(uiState.scenes, key = { it.id }) { scene ->
                    SceneCard(
                        scene = scene,
                        isProgram = scene.id == activeScene?.id,
                        isPreview = uiState.preferences.studioModeEnabled && scene.id == previewScene?.id,
                        isInspected = scene.id == inspectedScene?.id,
                        sourceCount = uiState.allSources.count { it.sceneId == scene.id },
                        onClick = {
                            inspectedSceneId = scene.id
                            onSelectProgram(scene.id)
                        },
                        onStagePreview = {
                            inspectedSceneId = scene.id
                            onStagePreview(scene.id)
                        },
                        onRename = { sceneToRename = scene },
                        onDuplicate = { onDuplicateScene(scene) },
                        onDelete = { onDeleteScene(scene) },
                        onEditOverlay = { onOpenOverlayEditor(scene) }
                    )
                }

                if (inspectedScene != null) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.label_sources),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioTextSecondary
                                )
                                Text(
                                    text = inspectedScene.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldBright
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenOverlayEditor(inspectedScene) },
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Overlay", color = StudioTextPrimary)
                                }
                                OutlinedButton(
                                    onClick = { showAddSourceDialog = true },
                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_source_button")
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_add_source), color = EmeraldBright)
                                }
                            }
                        }
                    }

                    items(sourcesForInspected, key = { it.id }) { source ->
                        SourceRowCard(
                            source = source,
                            onToggleVisibility = { onToggleSourceVisibility(source) },
                            onDelete = { onDeleteSource(source) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateSceneDialog) {
        CreateSceneDialog(
            onDismiss = { showCreateSceneDialog = false },
            onCreate = { name, backdrop ->
                onCreateScene(name, backdrop)
                showCreateSceneDialog = false
            }
        )
    }

    sceneToRename?.let { scene ->
        RenameSceneDialog(
            initialName = scene.name,
            onDismiss = { sceneToRename = null },
            onConfirm = { newName ->
                onRenameScene(scene, newName)
                sceneToRename = null
            }
        )
    }

    if (showAddSourceDialog && inspectedScene != null) {
        AddSourceDialog(
            onDismiss = { showAddSourceDialog = false },
            onAdd = { name, type ->
                onAddSource(inspectedScene.id, name, type)
                showAddSourceDialog = false
            }
        )
    }
}

@Composable
private fun ScenesListPane(
    scenes: List<SceneEntity>,
    programSceneId: Long?,
    previewSceneId: Long?,
    inspectedSceneId: Long?,
    onInspect: (Long) -> Unit,
    onSendProgram: (Long) -> Unit,
    onStagePreview: (Long) -> Unit,
    onAddSceneClick: () -> Unit,
    onRenameClick: (SceneEntity) -> Unit,
    onDuplicateClick: (SceneEntity) -> Unit,
    onDeleteClick: (SceneEntity) -> Unit,
    onEditOverlayClick: (SceneEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.scenes_title), style = MaterialTheme.typography.headlineSmall)
                Button(
                    onClick = onAddSceneClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = StudioObsidian
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_add_scene))
                }
            }
        }
        items(scenes, key = { it.id }) { scene ->
            SceneCard(
                scene = scene,
                isProgram = scene.id == programSceneId,
                isPreview = scene.id == previewSceneId,
                isInspected = scene.id == inspectedSceneId,
                sourceCount = 0,
                onClick = {
                    onInspect(scene.id)
                    onSendProgram(scene.id)
                },
                onStagePreview = {
                    onInspect(scene.id)
                    onStagePreview(scene.id)
                },
                onRename = { onRenameClick(scene) },
                onDuplicate = { onDuplicateClick(scene) },
                onDelete = { onDeleteClick(scene) },
                onEditOverlay = { onEditOverlayClick(scene) }
            )
        }
    }
}

@Composable
private fun SourcesPane(
    scene: SceneEntity?,
    sources: List<SourceEntity>,
    onAddSourceClick: () -> Unit,
    onEditOverlayClick: () -> Unit,
    onToggleVisibility: (SourceEntity) -> Unit,
    onDeleteSource: (SourceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.label_sources), style = MaterialTheme.typography.titleSmall, color = StudioTextSecondary)
                    Text(scene?.name ?: "Select a scene", style = MaterialTheme.typography.titleMedium)
                }
                if (scene != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditOverlayClick, border = BorderStroke(1.dp, StudioBorder), modifier = Modifier.height(48.dp)) {
                            Text("Overlay", color = StudioTextPrimary)
                        }
                        OutlinedButton(onClick = onAddSourceClick, border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f)), modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", color = EmeraldBright)
                        }
                    }
                }
            }
        }
        items(sources, key = { it.id }) { source ->
            SourceRowCard(
                source = source,
                onToggleVisibility = { onToggleVisibility(source) },
                onDelete = { onDeleteSource(source) }
            )
        }
    }
}

@Composable
private fun SceneCard(
    scene: SceneEntity,
    isProgram: Boolean,
    isPreview: Boolean,
    isInspected: Boolean,
    sourceCount: Int,
    onClick: () -> Unit,
    onStagePreview: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEditOverlay: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val backdrop = SceneBackdrop.fromKey(scene.backdropType)
    val borderColor = when {
        isProgram -> EmeraldPrimary
        isPreview -> TallyAmber
        isInspected -> StudioTextSecondary.copy(alpha = 0.45f)
        else -> StudioBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("scene_card_${scene.id}"),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(if (isProgram || isPreview) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                SceneBackdropImage(
                    backdrop = backdrop,
                    contentDescription = backdrop.displayName,
                    modifier = Modifier.fillMaxSize()
                )
                if (backdrop.usesCamera) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = scene.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isProgram) {
                        StatusChip(label = stringResource(R.string.label_active_program), color = EmeraldBright, bg = EmeraldContainer)
                    } else if (isPreview) {
                        StatusChip(label = stringResource(R.string.label_staged_preview), color = TallyAmber, bg = TallyAmberContainer)
                    } else {
                        Text(
                            text = if (sourceCount > 0) "${backdrop.displayName} • $sourceCount sources" else backdrop.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_scene_options),
                        tint = StudioTextSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(StudioSurfaceHigh)
                ) {
                    DropdownMenuItem(
                        text = { Text("Stage to Preview") },
                        onClick = { menuExpanded = false; onStagePreview() }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit Text Overlay") },
                        leadingIcon = { Icon(Icons.Default.Subtitles, null, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onEditOverlay() }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = TallyCrimson) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = TallyCrimson, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color
) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SourceRowCard(
    source: SourceEntity,
    onToggleVisibility: () -> Unit,
    onDelete: () -> Unit
) {
    val type = SourceType.fromKey(source.type)
    val icon = when (type) {
        SourceType.CAMERA -> Icons.Default.Videocam
        SourceType.MICROPHONE -> Icons.Default.Mic
        SourceType.TEXT_OVERLAY -> Icons.Default.Subtitles
        SourceType.BACKDROP_IMAGE -> Icons.Default.Image
        SourceType.DEVICE_AUDIO -> Icons.Default.GraphicEq
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (source.isVisible) EmeraldBright else StudioTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (source.isVisible) StudioTextPrimary else StudioTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = source.subtitle.ifBlank { type.displayName },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (source.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = stringResource(R.string.cd_toggle_source_visibility),
                    tint = if (source.isVisible) EmeraldBright else StudioTextMuted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_source),
                    tint = StudioTextMuted
                )
            }
        }
    }
}

@Composable
private fun CreateSceneDialog(
    onDismiss: () -> Unit,
    onCreate: (String, SceneBackdrop) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedBackdrop by remember { mutableStateOf(SceneBackdrop.CAMERA) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceHigh,
        title = { Text(stringResource(R.string.action_add_scene)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("Scene Name") },
                    placeholder = { Text("e.g., Interview Cam") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = StudioBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Scene Backdrop", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SceneBackdrop.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { backdrop ->
                                FilterChip(
                                    selected = selectedBackdrop == backdrop,
                                    onClick = { selectedBackdrop = backdrop },
                                    label = { Text(backdrop.displayName, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldContainer,
                                        selectedLabelColor = EmeraldBright
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.ifBlank { selectedBackdrop.displayName }, selectedBackdrop) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = StudioObsidian)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = StudioTextSecondary)
            }
        }
    )
}

@Composable
private fun RenameSceneDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceHigh,
        title = { Text("Rename Scene") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(36) },
                label = { Text("Scene Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = StudioObsidian)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = StudioTextSecondary)
            }
        }
    )
}

@Composable
private fun AddSourceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, SourceType) -> Unit
) {
    var selectedType by remember { mutableStateOf(SourceType.TEXT_OVERLAY) }
    var customName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceHigh,
        title = { Text(stringResource(R.string.action_add_source)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it.take(32) },
                    label = { Text("Source Label") },
                    placeholder = { Text(selectedType.displayName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SourceType.entries.forEach { type ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedType == type) EmeraldContainer else StudioSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selectedType == type) EmeraldPrimary else StudioBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = type }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedType == type) EmeraldBright else StudioTextPrimary
                            )
                            Text(
                                text = type.defaultSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(customName.ifBlank { selectedType.displayName }, selectedType) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = StudioObsidian)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = StudioTextSecondary)
            }
        }
    )
}
