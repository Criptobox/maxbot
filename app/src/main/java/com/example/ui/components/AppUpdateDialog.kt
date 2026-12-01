package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.automation.AppUpdateManager
import com.example.automation.AppUpdateUiState
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline

@Composable
fun AppUpdateDialog(
    updateState: AppUpdateUiState,
    configuredRepo: String,
    onCheckUpdates: (String) -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val effectiveInitialRepo = remember(configuredRepo) {
        AppUpdateManager.resolveEffectiveRepo(configuredRepo)
    }
    var repoInput by remember(effectiveInitialRepo) {
        mutableStateOf(effectiveInitialRepo)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = EmeraldMint
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Actualizaciones de la App")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ObsidianCardElevated,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Versión instalada: v${BuildConfig.VERSION_NAME} (Compilación #${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricAmber
                        )
                        Text(
                            text = "Cada vez que subas archivos a GitHub, la nube compila un nuevo APK y esta app te avisa para instalarlo directo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repositorio GitHub (usuario/repo)") },
                    placeholder = { Text("Ej: juliorivero/maxbot-ads") },
                    singleLine = true,
                    supportingText = {
                        Text(
                            text = if (BuildConfig.GITHUB_REPO.isNotBlank()) {
                                "Detectado automáticamente desde tu GitHub."
                            } else {
                                "Pega el enlace de tu repositorio o usuario/repo."
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input")
                )

                when (updateState) {
                    AppUpdateUiState.Idle,
                    AppUpdateUiState.NoRepoConfigured -> {
                        Text(
                            text = "Escribe tu repositorio de GitHub arriba y toca 'Buscar actualización'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AppUpdateUiState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = EmeraldMint,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Buscando nueva compilación en GitHub...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    is AppUpdateUiState.UpToDate -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldMint
                                )
                                Text(
                                    text = "Ya tienes la última versión (v${updateState.currentVersion}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmeraldMint
                                )
                            }
                        }
                    }

                    is AppUpdateUiState.UpdateAvailable -> {
                        val rel = updateState.release
                        val sizeText = AppUpdateManager.formatSizeMb(rel.apkSizeBytes)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "🚀 Nueva versión disponible: ${rel.tagName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldMint,
                                    fontWeight = FontWeight.Bold
                                )
                                if (sizeText.isNotBlank()) {
                                    Text(
                                        text = "Archivo: ${rel.apkFileName} ($sizeText)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (rel.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = rel.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    is AppUpdateUiState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Descargando ${updateState.release.tagName}... ${updateState.progressPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricAmber
                            )
                            LinearProgressIndicator(
                                progress = { updateState.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = EmeraldMint
                            )
                        }
                    }

                    is AppUpdateUiState.ReadyToInstall -> {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "✅ APK ${updateState.release.tagName} descargado",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldMint,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (updateState.needsInstallPermission) {
                                        "Activa 'Permitir desde esta fuente' una sola vez en tu teléfono y luego toca Instalar."
                                    } else {
                                        "Todo listo para actualizar MaxBot Ads directamente sin perder tus datos."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    is AppUpdateUiState.Error -> {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is AppUpdateUiState.UpdateAvailable -> {
                    Button(
                        onClick = onDownloadAndInstall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldMint,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier.testTag("download_update_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Descargar e instalar", fontWeight = FontWeight.Bold)
                    }
                }

                is AppUpdateUiState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        Button(
                            onClick = onOpenUnknownSourcesSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricAmber,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("grant_install_permission_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Permitir e instalar", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onInstallReadyApk,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldMint,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier.testTag("install_apk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Instalar ahora", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is AppUpdateUiState.Downloading -> {
                    TextButton(onClick = onDismiss) {
                        Text("Minimizar")
                    }
                }

                else -> {
                    Button(
                        onClick = { onCheckUpdates(repoInput) },
                        enabled = updateState !is AppUpdateUiState.Checking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("check_updates_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buscar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (updateState is AppUpdateUiState.UpdateAvailable ||
                    updateState is AppUpdateUiState.ReadyToInstall
                ) {
                    OutlinedButton(onClick = { onCheckUpdates(repoInput) }) {
                        Text("Reintentar")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }
        }
    )
}
