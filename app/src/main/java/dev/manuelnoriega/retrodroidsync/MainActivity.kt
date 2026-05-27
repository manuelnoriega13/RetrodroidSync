package dev.manuelnoriega.retrodroidsync

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import dev.manuelnoriega.retrodroidsync.presentation.console.AddConsoleDialog
import dev.manuelnoriega.retrodroidsync.presentation.console.ConsoleListScreen
import dev.manuelnoriega.retrodroidsync.presentation.main.MainViewModel
import dev.manuelnoriega.retrodroidsync.ui.theme.RetrodroidSyncTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    // Estado local para manejar la apertura del diálogo y la carpeta SAF seleccionada temporalmente
    private var showAddDialog by mutableStateOf(false)
    private var selectedFolderUri by mutableStateOf<String?>(null)

    // Lanzador para seleccionar un árbol de documentos (directorio) usando Storage Access Framework
    private val openDocumentTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            // Conceder permisos persistentes de lectura y escritura para la carpeta seleccionada
            val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            contentResolver.takePersistableUriPermission(it, takeFlags)
            
            selectedFolderUri = it.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Solicitar acceso a todos los archivos (MANAGE_EXTERNAL_STORAGE) en Android 11+
        checkAndRequestAllFilesAccess()

        setContent {
            RetrodroidSyncTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val consoleConfigs by viewModel.consoleConfigs.collectAsState()
                    val context = androidx.compose.ui.platform.LocalContext.current

                    // Observar y mostrar las notificaciones de éxito/error de sincronización en tiempo real
                    LaunchedEffect(Unit) {
                        viewModel.syncEvents.collect { message ->
                            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }

                    ConsoleListScreen(
                        consoleConfigs = consoleConfigs,
                        onAddConsoleClick = {
                            selectedFolderUri = null
                            showAddDialog = true
                        },
                        onForceSyncClick = { config ->
                            viewModel.forceSync(config)
                        },
                        onDeleteClick = { id ->
                            viewModel.deleteConsoleConfig(id)
                        }
                    )

                    if (showAddDialog) {
                        AddConsoleDialog(
                            onDismiss = { showAddDialog = false },
                            onSelectFolder = {
                                openDocumentTreeLauncher.launch(null)
                            },
                            onSelectAetherStates = {
                                val aetherStatesUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AAndroid%2Fdata%2Fxyz.aetherx2.android%2Ffiles%2Fsstates")
                                openDocumentTreeLauncher.launch(aetherStatesUri)
                            },
                            onSelectAetherMemcards = {
                                val aetherMemcardsUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AAndroid%2Fdata%2Fxyz.aetherx2.android%2Ffiles%2Fmemcards")
                                openDocumentTreeLauncher.launch(aetherMemcardsUri)
                            },
                            selectedFolderUri = selectedFolderUri,
                            onConfirm = { name, emulatorName, localUri ->
                                viewModel.addConsoleConfig(name, emulatorName, localUri)
                                showAddDialog = false
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Comprueba si la aplicación tiene acceso a todos los archivos (Android 11+)
     * y si no es así, redirige al usuario a los ajustes para concederlo.
     */
    private fun checkAndRequestAllFilesAccess() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            if (!android.os.Environment.isExternalStorageManager()) {
                try {
                    val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:${packageName}")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    startActivity(intent)
                }
            }
        }
    }
}