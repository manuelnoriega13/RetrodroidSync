package dev.manuelnoriega.retrodroidsync.presentation.console

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddConsoleDialog(
    onDismiss: () -> Unit,
    onSelectFolder: () -> Unit,
    onSelectAetherStates: () -> Unit,
    onSelectAetherMemcards: () -> Unit,
    selectedFolderUri: String?,
    onConfirm: (name: String, emulatorName: String, localUri: String) -> Unit
) {
    var name by remember { mutableStateOf("DCIM Backup") }
    var emulatorName by remember { mutableStateOf("dcim") }
    var localUri by remember { mutableStateOf("DCIM") }

    // Sincronizar el campo de texto si el usuario elige una carpeta con el selector de SAF
    LaunchedEffect(selectedFolderUri) {
        selectedFolderUri?.let { localUri = it }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Vincular Consola / Emulador",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Puedes seleccionar una carpeta usando el selector SAF, escribir la ruta física de forma manual, o usar los accesos directos rápidos para el emulador de PS2.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre descriptivo (Ej. PS2 - Aether)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = emulatorName,
                    onValueChange = { emulatorName = it },
                    label = { Text("ID de Emulador Backend (Ej. aethersx2)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = localUri,
                    onValueChange = { localUri = it },
                    label = { Text("Ruta física o URI (Ej. Android/data/...)") },
                    placeholder = { Text("Ej. Android/data/xyz.aetherx2.android") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Sección de Accesos Rápidos
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(12.dp)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Accesos Rápidos AetherSX2 (PS2)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    name = "AetherSX2 States"
                                    emulatorName = "aethersx2"
                                    onSelectAetherStates()
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text("Vincular States", style = MaterialTheme.typography.labelSmall)
                            }
                            
                            FilledTonalButton(
                                onClick = {
                                    name = "AetherSX2 Memory"
                                    emulatorName = "aethersx2"
                                    onSelectAetherMemcards()
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text("Vincular MemCards", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onSelectFolder,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Explorar Carpeta (SAF)")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank() && emulatorName.isNotBlank() && localUri.isNotBlank()) {
                                onConfirm(name, emulatorName, localUri)
                            }
                        },
                        enabled = name.isNotBlank() && emulatorName.isNotBlank() && localUri.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Guardar y Vincular")
                    }
                }
            }
        }
    }
}
