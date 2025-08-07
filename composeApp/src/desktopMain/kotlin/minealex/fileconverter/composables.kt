package minealex.fileconverter

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.extended.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun Header() {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Extended.CompareArrows,
                contentDescription = "Converter Icon",
                modifier = Modifier.padding(end = 12.dp).size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                "File Converter",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun FileTypeSelector(
    selectedFileType: FileType,
    onFileTypeSelected: (FileType) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Step 1: Select file type",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Image button with icon
                val imageSelected = selectedFileType == FileType.IMAGE
                ElevatedButton(
                    onClick = { onFileTypeSelected(FileType.IMAGE) },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = if (imageSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (imageSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = if (imageSelected) 4.dp else 1.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Extended.Image, contentDescription = "Image")
                        Text("IMAGE")
                    }
                }

                // Document button with icon
                val docSelected = selectedFileType == FileType.DOCUMENT
                ElevatedButton(
                    onClick = { onFileTypeSelected(FileType.DOCUMENT) },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = if (docSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                        contentColor = if (docSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = if (docSelected) 4.dp else 1.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Extended.Description, contentDescription = "Document")
                        Text("DOCUMENT")
                    }
                }

                // Video button with icon
                val videoSelected = selectedFileType == FileType.VIDEO
                ElevatedButton(
                    onClick = { onFileTypeSelected(FileType.VIDEO) },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = if (videoSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface,
                        contentColor = if (videoSelected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = if (videoSelected) 4.dp else 1.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Extended.Movie, contentDescription = "Video")
                        Text("VIDEO")
                    }
                }

                // Other button with icon
                val otherSelected = selectedFileType == FileType.OTHER
                ElevatedButton(
                    onClick = { onFileTypeSelected(FileType.OTHER) },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = if (otherSelected) Color.Gray else MaterialTheme.colorScheme.surface,
                        contentColor = if (otherSelected) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = if (otherSelected) 4.dp else 1.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.Extended.MoreHoriz, contentDescription = "Other")
                        Text("OTHER")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatDropDown(
    selectedFormat: FormatOption?,
    availableFormats: List<FormatOption>,
    onFormatSelected: (FormatOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = isExpanded,
        onExpandedChange = { isExpanded = !isExpanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedFormat?.name ?: "Select format",
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) }
        )
        ExposedDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            availableFormats.forEach { format ->
                DropdownMenuItem(
                    text = { Text(format.name) },
                    onClick = {
                        onFormatSelected(format)
                        isExpanded = false
                    },
                    leadingIcon = {
                        val icon = when (format.extension) {
                            "png", "jpg", "bmp", "gif" -> Icons.Extended.Image
                            "pdf" -> Icons.Extended.PictureAsPdf
                            "txt" -> Icons.Extended.Description
                            "mp4", "avi" -> Icons.Extended.Movie
                            else -> Icons.Extended.InsertDriveFile
                        }
                        Icon(icon, contentDescription = format.name)
                    }
                )
            }
        }
    }
}
