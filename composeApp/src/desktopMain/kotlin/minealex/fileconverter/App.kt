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

enum class FileType {
    IMAGE, DOCUMENT, VIDEO, OTHER
}

data class FormatOption(val name: String, val extension: String)

@Composable
@Preview
fun App() {
    MaterialTheme {
        val coroutineScope = rememberCoroutineScope()
        var selectedFile by remember { mutableStateOf<File?>(null) }
        var outputFile by remember { mutableStateOf<File?>(null) }
        var selectedFileType by remember { mutableStateOf(FileType.IMAGE) }
        var selectedSourceFormat by remember { mutableStateOf<FormatOption?>(null) }
        var selectedTargetFormat by remember { mutableStateOf<FormatOption?>(null) }
        var compressionEnabled by remember { mutableStateOf(false) }
        var compressionQuality by remember { mutableStateOf(0.8f) }
        var conversionStatus by remember { mutableStateOf("") }
        var isConverting by remember { mutableStateOf(false) }
        
        // Define format options for each file type
        val imageFormats = remember {
            listOf(
                FormatOption("PNG", "png"),
                FormatOption("JPEG", "jpg"),
                FormatOption("BMP", "bmp"),
                FormatOption("GIF", "gif")
            )
        }
        
        val documentFormats = remember {
            listOf(
                FormatOption("PDF", "pdf"),
                FormatOption("TXT", "txt")
            )
        }
        
        val videoFormats = remember {
            listOf(
                FormatOption("MP4", "mp4"),
                FormatOption("AVI", "avi")
            )
        }
        
        // Get available formats based on selected file type
        val availableSourceFormats = when (selectedFileType) {
            FileType.IMAGE -> imageFormats
            FileType.DOCUMENT -> documentFormats
            FileType.VIDEO -> videoFormats
            else -> emptyList()
        }
        
        val availableTargetFormats = when (selectedFileType) {
            FileType.IMAGE -> imageFormats
            FileType.DOCUMENT -> documentFormats
            FileType.VIDEO -> videoFormats
            else -> emptyList()
        }
        
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Enhanced header with card background and icon
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .shadow(4.dp, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF3F51B5) // Indigo color for header
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Simple file icon using Unicode
                    Text(
                        text = "📄 ↔️ 📁",
                        fontSize = 28.sp,
                        color = Color.White,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    
                    Text(
                        "File Converter",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            // File type selection with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF5F5F5) // Light gray background
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Step 1: Select file type",
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = Color(0xFF3F51B5) // Matching header color
                    )
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Image button with icon
                        Button(
                            onClick = { 
                                selectedFileType = FileType.IMAGE
                                selectedSourceFormat = null
                                selectedTargetFormat = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedFileType == FileType.IMAGE) 
                                    Color(0xFF4CAF50) // Green for image
                                else 
                                    Color(0xFFE0E0E0) // Light gray when not selected
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (selectedFileType == FileType.IMAGE) 4.dp else 1.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "🖼️",
                                    fontSize = 20.sp
                                )
                                Text(
                                    "IMAGE",
                                    color = if (selectedFileType == FileType.IMAGE) Color.White else Color.Black
                                )
                            }
                        }
                        
                        // Document button with icon
                        Button(
                            onClick = { 
                                selectedFileType = FileType.DOCUMENT
                                selectedSourceFormat = null
                                selectedTargetFormat = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedFileType == FileType.DOCUMENT) 
                                    Color(0xFF2196F3) // Blue for document
                                else 
                                    Color(0xFFE0E0E0) // Light gray when not selected
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (selectedFileType == FileType.DOCUMENT) 4.dp else 1.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "📄",
                                    fontSize = 20.sp
                                )
                                Text(
                                    "DOCUMENT",
                                    color = if (selectedFileType == FileType.DOCUMENT) Color.White else Color.Black
                                )
                            }
                        }
                        
                        // Video button with icon
                        Button(
                            onClick = { 
                                selectedFileType = FileType.VIDEO
                                selectedSourceFormat = null
                                selectedTargetFormat = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedFileType == FileType.VIDEO) 
                                    Color(0xFFF44336) // Red for video
                                else 
                                    Color(0xFFE0E0E0) // Light gray when not selected
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (selectedFileType == FileType.VIDEO) 4.dp else 1.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "🎬",
                                    fontSize = 20.sp
                                )
                                Text(
                                    "VIDEO",
                                    color = if (selectedFileType == FileType.VIDEO) Color.White else Color.Black
                                )
                            }
                        }
                        
                        // Other button with icon
                        Button(
                            onClick = { 
                                selectedFileType = FileType.OTHER
                                selectedSourceFormat = null
                                selectedTargetFormat = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedFileType == FileType.OTHER) 
                                    Color(0xFF9C27B0) // Purple for other
                                else 
                                    Color(0xFFE0E0E0) // Light gray when not selected
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .shadow(if (selectedFileType == FileType.OTHER) 4.dp else 1.dp, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "📦",
                                    fontSize = 20.sp
                                )
                                Text(
                                    "OTHER",
                                    color = if (selectedFileType == FileType.OTHER) Color.White else Color.Black
                                )
                            }
                        }
                    }
                }
            }
            
            // File selection with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF5F5F5) // Light gray background
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Step 2: Select input file",
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = Color(0xFF3F51B5) // Matching header color
                    )
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedFile?.absolutePath ?: "",
                            onValueChange = { },
                            readOnly = true,
                            modifier = Modifier
                                .weight(1f)
                                .shadow(1.dp, RoundedCornerShape(4.dp)),
                            placeholder = { Text("No file selected") },
                            shape = RoundedCornerShape(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color(0xFFBDBDBD),
                                focusedBorderColor = Color(0xFF3F51B5)
                            )
                        )
                        
                        Button(
                            onClick = {
                                val fileDialog = FileDialog(Frame(), "Select Input File", FileDialog.LOAD)
                                when (selectedFileType) {
                                    FileType.IMAGE -> fileDialog.setFile("*.png;*.jpg;*.jpeg;*.bmp;*.gif")
                                    FileType.DOCUMENT -> fileDialog.setFile("*.pdf;*.txt;*.doc;*.docx")
                                    FileType.VIDEO -> fileDialog.setFile("*.mp4;*.avi;*.mov")
                                    else -> fileDialog.setFile("*.*")
                                }
                                fileDialog.isVisible = true
                                
                                if (fileDialog.file != null) {
                                    val file = File(fileDialog.directory, fileDialog.file)
                                    selectedFile = file
                                    outputFile = null // Reset output file when input changes
                                    
                                    // Auto-detect source format from file extension
                                    val extension = file.extension.lowercase()
                                    selectedSourceFormat = availableSourceFormats.find { it.extension == extension }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF3F51B5) // Indigo to match header
                            ),
                            modifier = Modifier.shadow(2.dp, RoundedCornerShape(4.dp)),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("📂", fontSize = 16.sp) // Folder icon
                                Text("Browse")
                            }
                        }
                    }
                }
            }
            
            // Output file selection with enhanced styling
            if (selectedFile != null && selectedTargetFormat != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF5F5F5) // Light gray background
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Step 5: Select output location (optional)",
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = Color(0xFF3F51B5) // Matching header color
                        )
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = outputFile?.absolutePath ?: 
                                    "${selectedFile?.parentFile?.absolutePath}\\${selectedFile?.nameWithoutExtension}.${selectedTargetFormat?.extension}",
                                onValueChange = { },
                                readOnly = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .shadow(1.dp, RoundedCornerShape(4.dp)),
                                placeholder = { Text("Default output location") },
                                shape = RoundedCornerShape(4.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFBDBDBD),
                                    focusedBorderColor = Color(0xFF3F51B5)
                                )
                            )
                            
                            Button(
                                onClick = {
                                    val fileDialog = FileDialog(Frame(), "Save Output File As", FileDialog.SAVE)
                                    fileDialog.setFile("${selectedFile?.nameWithoutExtension}.${selectedTargetFormat?.extension}")
                                    fileDialog.isVisible = true
                                    
                                    if (fileDialog.file != null) {
                                        outputFile = File(fileDialog.directory, fileDialog.file)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF3F51B5) // Indigo to match header
                                ),
                                modifier = Modifier.shadow(2.dp, RoundedCornerShape(4.dp)),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("💾", fontSize = 16.sp) // Save icon
                                    Text("Change")
                                }
                            }
                        }
                    }
                }
            }
            
            // Source format selection with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF5F5F5) // Light gray background
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Step 3: Select source format",
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = Color(0xFF3F51B5) // Matching header color
                    )
                    
                    var sourceFormatExpanded by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedSourceFormat?.name ?: "",
                            onValueChange = { },
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(1.dp, RoundedCornerShape(4.dp)),
                            placeholder = { Text("Select source format") },
                            shape = RoundedCornerShape(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color(0xFFBDBDBD),
                                focusedBorderColor = Color(0xFF3F51B5)
                            ),
                            leadingIcon = {
                                Text(
                                    text = "🔍", // Search/select icon
                                    fontSize = 16.sp
                                )
                            },
                            trailingIcon = { 
                                IconButton(onClick = { sourceFormatExpanded = !sourceFormatExpanded }) {
                                    Text(
                                        text = if (sourceFormatExpanded) "🔼" else "🔽",
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        )
                        
                        DropdownMenu(
                            expanded = sourceFormatExpanded,
                            onDismissRequest = { sourceFormatExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            availableSourceFormats.forEach { format ->
                                DropdownMenuItem(
                                    text = { 
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Format-specific icon
                                            val icon = when {
                                                format.extension == "png" || format.extension == "jpg" || 
                                                format.extension == "bmp" || format.extension == "gif" -> "🖼️"
                                                format.extension == "pdf" -> "📑"
                                                format.extension == "txt" -> "📝"
                                                format.extension == "mp4" || format.extension == "avi" -> "🎬"
                                                else -> "📄"
                                            }
                                            Text(icon, fontSize = 16.sp)
                                            Text(format.name)
                                        }
                                    },
                                    onClick = { 
                                        selectedSourceFormat = format
                                        sourceFormatExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            
            // Target format selection with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF5F5F5) // Light gray background
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Step 4: Select target format",
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = Color(0xFF3F51B5) // Matching header color
                    )
                    
                    var targetFormatExpanded by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedTargetFormat?.name ?: "",
                            onValueChange = { },
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(1.dp, RoundedCornerShape(4.dp)),
                            placeholder = { Text("Select target format") },
                            shape = RoundedCornerShape(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color(0xFFBDBDBD),
                                focusedBorderColor = Color(0xFF3F51B5)
                            ),
                            leadingIcon = {
                                Text(
                                    text = "🎯", // Target icon
                                    fontSize = 16.sp
                                )
                            },
                            trailingIcon = { 
                                IconButton(onClick = { targetFormatExpanded = !targetFormatExpanded }) {
                                    Text(
                                        text = if (targetFormatExpanded) "🔼" else "🔽",
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        )
                        
                        DropdownMenu(
                            expanded = targetFormatExpanded,
                            onDismissRequest = { targetFormatExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            availableTargetFormats.forEach { format ->
                                DropdownMenuItem(
                                    text = { 
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Format-specific icon
                                            val icon = when {
                                                format.extension == "png" || format.extension == "jpg" || 
                                                format.extension == "bmp" || format.extension == "gif" -> "🖼️"
                                                format.extension == "pdf" -> "📑"
                                                format.extension == "txt" -> "📝"
                                                format.extension == "mp4" || format.extension == "avi" -> "🎬"
                                                else -> "📄"
                                            }
                                            Text(icon, fontSize = 16.sp)
                                            Text(format.name)
                                        }
                                    },
                                    onClick = { 
                                        selectedTargetFormat = format
                                        targetFormatExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            
            // Compression options with enhanced styling (only for images and videos)
            if (selectedFileType == FileType.IMAGE || selectedFileType == FileType.VIDEO) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF5F5F5) // Light gray background
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Step 6: Compression options",
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = Color(0xFF3F51B5) // Matching header color
                        )
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Compression icon
                            Text(
                                "🗜️",
                                fontSize = 20.sp,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            
                            Switch(
                                checked = compressionEnabled,
                                onCheckedChange = { compressionEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF3F51B5),
                                    checkedTrackColor = Color(0xFFBBDEFB),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color.LightGray
                                )
                            )
                            
                            Text(
                                "Enable compression",
                                fontWeight = if (compressionEnabled) FontWeight.Medium else FontWeight.Normal,
                                color = if (compressionEnabled) Color(0xFF3F51B5) else Color.Gray
                            )
                        }
                        
                        if (compressionEnabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, Color(0xFFBBDEFB), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Quality:")
                                    Text(
                                        "${(compressionQuality * 100).toInt()}%",
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            compressionQuality > 0.7f -> Color(0xFF4CAF50) // Green for high quality
                                            compressionQuality > 0.4f -> Color(0xFFFFA000) // Amber for medium quality
                                            else -> Color(0xFFF44336) // Red for low quality
                                        }
                                    )
                                }
                                
                                Slider(
                                    value = compressionQuality,
                                    onValueChange = { compressionQuality = it },
                                    valueRange = 0.1f..1.0f,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFF3F51B5),
                                        activeTrackColor = Color(0xFF3F51B5),
                                        inactiveTrackColor = Color.LightGray
                                    )
                                )
                                
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Low", fontSize = 12.sp, color = Color.Gray)
                                    Text("High", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
            
            // Format information note with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .shadow(2.dp, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFE3F2FD) // Light blue background
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Info icon
                    Text(
                        text = "ℹ️",
                        fontSize = 24.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    
                    Text(
                        text = when (selectedFileType) {
                            FileType.IMAGE -> "Supported image conversions: PNG, JPEG, BMP, and GIF formats with compression options for JPEG."
                            FileType.DOCUMENT -> "Supported document conversions: PDF to TXT and TXT to PDF. " +
                                    "PDF conversion preserves text content and formatting."
                            FileType.VIDEO -> "Supported video conversions: MP4 to AVI and AVI to MP4 with compression options. " +
                                    "Video conversion preserves audio and video quality based on compression settings."
                            else -> "Select a file type to see supported formats."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                        color = Color(0xFF0D47A1), // Dark blue text
                        fontSize = 14.sp
                    )
                }
            }
            
            // Convert button with enhanced styling
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .shadow(4.dp, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF5F5F5) // Light gray background
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = {
                            if (selectedFile != null && selectedSourceFormat != null && selectedTargetFormat != null) {
                                // Set the output file path
                                val finalOutputFile = outputFile ?: 
                                    File(selectedFile!!.parentFile, "${selectedFile!!.nameWithoutExtension}.${selectedTargetFormat!!.extension}")
                                
                                // Start conversion in background
                                isConverting = true
                                conversionStatus = "Converting..."
                                
                                coroutineScope.launch {
                                    try {
                                        val result = withContext(Dispatchers.IO) {
                                            convertFile(
                                                selectedFile!!,
                                                selectedSourceFormat!!,
                                                selectedTargetFormat!!,
                                                compressionEnabled,
                                                compressionQuality,
                                                selectedFileType,
                                                finalOutputFile
                                            )
                                        }
                                        conversionStatus = if (result) "Conversion successful! Saved to: ${finalOutputFile.absolutePath}" 
                                            else "Conversion failed."
                                    } catch (e: Exception) {
                                        conversionStatus = "Error: ${e.message}"
                                    } finally {
                                        isConverting = false
                                    }
                                }
                            } else {
                                conversionStatus = "Please select file and formats."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(if (selectedFile != null && selectedSourceFormat != null && selectedTargetFormat != null && !isConverting) 4.dp else 0.dp, RoundedCornerShape(28.dp)),
                        enabled = selectedFile != null && selectedSourceFormat != null && selectedTargetFormat != null && !isConverting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50), // Green for convert button
                            disabledContainerColor = Color(0xFFE0E0E0) // Light gray when disabled
                        ),
                        shape = RoundedCornerShape(28.dp) // Pill-shaped button
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            // Convert icon
                            Text(
                                text = "⚡",
                                fontSize = 24.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                "CONVERT",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    // Progress indicator with enhanced styling
                    if (isConverting) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Converting...",
                                color = Color(0xFF3F51B5),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color(0xFF4CAF50), // Green progress
                                trackColor = Color(0xFFE0E0E0) // Light gray track
                            )
                        }
                    }
                    
                    // Status message with enhanced styling
                    if (conversionStatus.isNotEmpty() && conversionStatus != "Converting...") {
                        val statusIcon = when {
                            conversionStatus.startsWith("Error") || conversionStatus.contains("failed") -> "❌" // Error icon
                            conversionStatus.startsWith("Conversion successful") -> "✅" // Success icon
                            else -> "⚠️" // Warning icon
                        }
                        
                        val statusColor = when {
                            conversionStatus.startsWith("Error") || conversionStatus.contains("failed") -> Color(0xFFF44336) // Red for error
                            conversionStatus.startsWith("Conversion successful") -> Color(0xFF4CAF50) // Green for success
                            else -> Color(0xFFFFA000) // Amber for warning
                        }
                        
                        val statusBgColor = when {
                            conversionStatus.startsWith("Error") || conversionStatus.contains("failed") -> Color(0xFFFFEBEE) // Light red background
                            conversionStatus.startsWith("Conversion successful") -> Color(0xFFE8F5E9) // Light green background
                            else -> Color(0xFFFFF8E1) // Light amber background
                        }
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            colors = CardDefaults.cardColors(
                                containerColor = statusBgColor
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = statusIcon,
                                    fontSize = 24.sp,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                                
                                Text(
                                    text = conversionStatus,
                                    color = statusColor,
                                    modifier = Modifier.fillMaxWidth(),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun convertFile(
    file: File,
    sourceFormat: FormatOption,
    targetFormat: FormatOption,
    compressionEnabled: Boolean,
    compressionQuality: Float,
    fileType: FileType,
    outputFile: File
): Boolean {
    return when (fileType) {
        FileType.IMAGE -> convertImage(file, sourceFormat, targetFormat, compressionEnabled, compressionQuality, outputFile)
        FileType.DOCUMENT -> convertDocument(file, sourceFormat, targetFormat, outputFile)
        FileType.VIDEO -> convertVideo(file, sourceFormat, targetFormat, compressionEnabled, compressionQuality, outputFile)
        else -> false
    }
}

fun convertImage(
    file: File,
    sourceFormat: FormatOption,
    targetFormat: FormatOption,
    compressionEnabled: Boolean,
    compressionQuality: Float,
    outputFile: File
): Boolean {
    try {
        val image = ImageIO.read(file)
        if (image == null) {
            return false
        }
        
        if (compressionEnabled && targetFormat.extension == "jpg") {
            // Use compression for JPEG
            val writer = ImageIO.getImageWritersByFormatName("jpg").next()
            val param = writer.defaultWriteParam
            param.compressionMode = ImageWriteParam.MODE_EXPLICIT
            param.compressionQuality = compressionQuality
            
            val outputStream = FileImageOutputStream(outputFile)
            writer.output = outputStream
            writer.write(null, IIOImage(image, null, null), param)
            outputStream.close()
            writer.dispose()
        } else {
            // Standard conversion without compression
            ImageIO.write(image, targetFormat.extension, outputFile)
        }
        
        return true
    } catch (e: Exception) {
        e.printStackTrace()
        return false
    }
}

fun convertDocument(
    file: File,
    sourceFormat: FormatOption,
    targetFormat: FormatOption,
    outputFile: File
): Boolean {
    try {
        when {
            // PDF to TXT conversion
            sourceFormat.extension == "pdf" && targetFormat.extension == "txt" -> {
                val document = PDDocument.load(file)
                val stripper = PDFTextStripper()
                val text = stripper.getText(document)
                
                FileWriter(outputFile).use { writer ->
                    writer.write(text)
                }
                
                document.close()
            }
            
            // TXT to PDF conversion
            sourceFormat.extension == "txt" && targetFormat.extension == "pdf" -> {
                val document = PDDocument()
                
                // Read text file content
                val text = file.readText()
                
                // Split text into lines
                val lines = text.split("\n")
                val lineHeight = 14f
                val fontSize = 12f
                val font = PDType1Font.HELVETICA
                
                // Define page dimensions and margins
                val pageWidth = 612f // Standard US Letter width in points
                val pageHeight = 792f // Standard US Letter height in points
                val marginX = 50f
                val marginY = 50f
                val textWidth = pageWidth - (2 * marginX)
                val textHeight = pageHeight - (2 * marginY)
                
                // Calculate how many lines can fit on a page
                val linesPerPage = ((textHeight - marginY) / lineHeight).toInt()
                
                // Process lines and create pages as needed
                var currentLine = 0
                
                while (currentLine < lines.size) {
                    // Create a new page
                    val page = PDPage()
                    document.addPage(page)
                    
                    val contentStream = PDPageContentStream(document, page)
                    contentStream.beginText()
                    contentStream.setFont(font, fontSize)
                    contentStream.newLineAtOffset(marginX, pageHeight - marginY)
                    
                    // Add lines to the current page
                    val endLine = minOf(currentLine + linesPerPage, lines.size)
                    for (i in currentLine until endLine) {
                        // Handle long lines by wrapping text
                        val line = lines[i]
                        contentStream.showText(line)
                        contentStream.newLineAtOffset(0f, -lineHeight)
                    }
                    
                    contentStream.endText()
                    contentStream.close()
                    
                    // Move to the next set of lines
                    currentLine = endLine
                }
                
                document.save(outputFile)
                document.close()
            }
            
            // For other document formats, we would need additional libraries
            else -> {
                // Fallback to simple copy for unsupported conversions
                Files.copy(file.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
        return true
    } catch (e: Exception) {
        e.printStackTrace()
        return false
    }
}

fun convertVideo(
    file: File,
    sourceFormat: FormatOption,
    targetFormat: FormatOption,
    compressionEnabled: Boolean,
    compressionQuality: Float,
    outputFile: File
): Boolean {
    try {
        // Initialize the grabber to read the source video
        val grabber = FFmpegFrameGrabber(file)
        grabber.start()
        
        // Get video metadata
        val width = grabber.imageWidth
        val height = grabber.imageHeight
        val frameRate = grabber.videoFrameRate
        val audioChannels = grabber.audioChannels
        
        // Calculate bitrate based on compression quality
        // Lower quality means lower bitrate
        val originalBitrate = grabber.videoBitrate
        // Use a default bitrate of 1Mbps if the source video doesn't have a bitrate set
        val effectiveBitrate = if (originalBitrate <= 0) 1000000 else originalBitrate
        
        val targetBitrate = if (compressionEnabled) {
            (effectiveBitrate * compressionQuality).toInt()
        } else {
            effectiveBitrate
        }
        
        // Initialize the recorder to write the target video
        val recorder = FFmpegFrameRecorder(outputFile, width, height, audioChannels)
        
        // Set video parameters
        recorder.videoCodec = when (targetFormat.extension) {
            "mp4" -> org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_H264
            "avi" -> org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_MPEG4
            else -> grabber.videoCodec
        }
        
        recorder.format = targetFormat.extension
        recorder.frameRate = frameRate
        recorder.videoBitrate = targetBitrate
        
        // Copy audio parameters
        recorder.audioCodec = grabber.audioCodec
        recorder.sampleRate = grabber.sampleRate
        recorder.audioBitrate = grabber.audioBitrate
        
        recorder.start()
        
        // Process each frame
        var frame = grabber.grabFrame()
        while (frame != null) {
            recorder.record(frame)
            frame = grabber.grabFrame()
        }
        
        // Clean up
        recorder.stop()
        recorder.release()
        grabber.stop()
        grabber.release()
        
        return true
    } catch (e: Exception) {
        e.printStackTrace()
        return false
    }
}