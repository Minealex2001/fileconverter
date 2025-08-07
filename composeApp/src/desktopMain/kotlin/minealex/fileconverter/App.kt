package minealex.fileconverter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.extended.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.ui.tooling.preview.Preview
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import javax.imageio.IIOImage
import javax.imageio.ImageWriteParam
import javax.imageio.ImageWriter
import javax.imageio.stream.FileImageOutputStream
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.text.PDFTextStripper
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegFrameRecorder
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FileWriter

// Moved to model.kt

import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
@Preview
fun App(viewModel: ConverterViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val coroutineScope = rememberCoroutineScope()
        
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize()
        ) {
            // Main content area - scrollable
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Header()

                FileTypeSelector(
                    selectedFileType = uiState.selectedFileType,
                    onFileTypeSelected = viewModel::onFileTypeSelected
                )

                // File selection
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Step 2: Select input file", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = uiState.selectedFile?.path ?: "No file selected",
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.weight(1f),
                                leadingIcon = { Icon(Icons.Extended.AttachFile, "File") }
                            )
                            Button(onClick = {
                                val fileDialog = FileDialog(null as Frame?, "Select Input File", FileDialog.LOAD).apply {
                                    file = when (uiState.selectedFileType) {
                                        FileType.IMAGE -> "*.png;*.jpg;*.jpeg;*.bmp;*.gif"
                                        FileType.DOCUMENT -> "*.pdf;*.txt;*.doc;*.docx"
                                        FileType.VIDEO -> "*.mp4;*.avi;*.mov"
                                        else -> "*.*"
                                    }
                                    isVisible = true
                                }
                                if (fileDialog.file != null) {
                                    viewModel.onFileSelected(File(fileDialog.directory, fileDialog.file))
                                }
                            }) {
                                Icon(Icons.Extended.FolderOpen, "Browse", Modifier.padding(end = 8.dp))
                                Text("Browse")
                            }
                        }
                    }
                }

                // Format selection
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Step 3: From", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            FormatDropDown(
                                selectedFormat = uiState.selectedSourceFormat,
                                availableFormats = uiState.availableSourceFormats,
                                onFormatSelected = viewModel::onSourceFormatSelected
                            )
                        }
                    }
                    Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                         Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Step 4: To", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            FormatDropDown(
                                selectedFormat = uiState.selectedTargetFormat,
                                availableFormats = uiState.availableTargetFormats,
                                onFormatSelected = viewModel::onTargetFormatSelected
                            )
                        }
                    }
                }

                // Output file selection
                if (uiState.selectedFile != null && uiState.selectedTargetFormat != null) {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Step 5: Select output location (optional)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = uiState.outputFile?.path ?: "${uiState.selectedFile?.parentFile?.path}${File.separator}${uiState.selectedFile?.nameWithoutExtension}.${uiState.selectedTargetFormat?.extension}",
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    val fileDialog = FileDialog(null as Frame?, "Save Output File As", FileDialog.SAVE).apply {
                                        file = "${uiState.selectedFile?.nameWithoutExtension}.${uiState.selectedTargetFormat?.extension}"
                                        isVisible = true
                                    }
                                    if (fileDialog.file != null) {
                                        viewModel.onOutputFileSelected(File(fileDialog.directory, fileDialog.file))
                                    }
                                }) {
                                    Icon(Icons.Extended.Save, "Change", Modifier.padding(end = 8.dp))
                                    Text("Change")
                                }
                            }
                        }
                    }
                }

                // Compression options
                if (uiState.selectedFileType == FileType.IMAGE || uiState.selectedFileType == FileType.VIDEO) {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Step 6: Compression options", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Extended.Compress, "Compression", Modifier.padding(end = 12.dp))
                                Text("Enable compression", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Switch(checked = uiState.compressionEnabled, onCheckedChange = viewModel::onCompressionEnabledChanged)
                            }
                            if (uiState.compressionEnabled) {
                                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Quality:", style = MaterialTheme.typography.bodyMedium)
                                        Text(text = "${(uiState.compressionQuality * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = when {
                                            uiState.compressionQuality > 0.7f -> MaterialTheme.colorScheme.tertiary
                                            uiState.compressionQuality > 0.4f -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.error
                                        })
                                    }
                                    Slider(value = uiState.compressionQuality, onValueChange = viewModel::onCompressionQualityChanged, valueRange = 0.1f..1.0f, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
            
            // Convert Button and Status - stays at the bottom
            Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = viewModel::startConversion,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = uiState.selectedFile != null && uiState.selectedSourceFormat != null && uiState.selectedTargetFormat != null && !uiState.isConverting,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Extended.Bolt, "Convert", Modifier.padding(end = 8.dp))
                    Text("CONVERT", style = MaterialTheme.typography.titleMedium)
                }
                if (uiState.isConverting) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Converting...", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                    }
                }
                if (uiState.conversionStatus.isNotEmpty() && !uiState.isConverting) {
                    val isError = uiState.conversionStatus.startsWith("Error") || uiState.conversionStatus.contains("failed")
                    val isSuccess = uiState.conversionStatus.startsWith("Conversion successful")
                    
                    val statusIcon = when {
                        isError -> Icons.Extended.Error
                        isSuccess -> Icons.Extended.CheckCircle
                        else -> Icons.Extended.Warning
                    }
                    
                    val statusBgColor = when {
                        isError -> MaterialTheme.colorScheme.errorContainer
                        isSuccess -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }

                    val contentColor = when {
                        isError -> MaterialTheme.colorScheme.onErrorContainer
                        isSuccess -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = statusBgColor,
                            contentColor = contentColor
                        )
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(statusIcon, "Status", Modifier.padding(end = 12.dp))
                            Text(uiState.conversionStatus, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}


// All conversion logic has been moved to ConverterViewModel.kt