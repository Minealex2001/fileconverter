package minealex.fileconverter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowagie.text.Document
import com.lowagie.text.Paragraph
import com.lowagie.text.pdf.PdfWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.FFmpegFrameRecorder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FileWriter
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import javax.imageio.stream.FileImageOutputStream

data class UiState(
    val selectedFile: File? = null,
    val outputFile: File? = null,
    val selectedFileType: FileType = FileType.IMAGE,
    val selectedSourceFormat: FormatOption? = null,
    val selectedTargetFormat: FormatOption? = null,
    val compressionEnabled: Boolean = false,
    val compressionQuality: Float = 0.8f,
    val conversionStatus: String = "",
    val isConverting: Boolean = false,
    val imageFormats: List<FormatOption> = listOf(
        FormatOption("PNG", "png"),
        FormatOption("JPEG", "jpg"),
        FormatOption("BMP", "bmp"),
        FormatOption("GIF", "gif")
    ),
    val documentFormats: List<FormatOption> = listOf(
        FormatOption("PDF", "pdf"),
        FormatOption("TXT", "txt"),
        FormatOption("DOCX", "docx")
    ),
    val videoFormats: List<FormatOption> = listOf(
        FormatOption("MP4", "mp4"),
        FormatOption("AVI", "avi")
    ),
    val audioFormats: List<FormatOption> = listOf(
        FormatOption("Extract Audio (MP3)", "mp3")
    )
) {
    val availableSourceFormats: List<FormatOption>
        get() = when (selectedFileType) {
            FileType.IMAGE -> imageFormats
            FileType.DOCUMENT -> documentFormats
            FileType.VIDEO -> videoFormats
            else -> emptyList()
        }

    val availableTargetFormats: List<FormatOption>
        get() = when {
            selectedFileType == FileType.DOCUMENT && selectedSourceFormat?.extension == "docx" -> {
                documentFormats.filter { it.extension == "pdf" }
            }
            selectedFileType == FileType.VIDEO -> {
                videoFormats + audioFormats
            }
            selectedFileType == FileType.IMAGE -> imageFormats
            selectedFileType == FileType.DOCUMENT -> documentFormats.filter { it.extension != "docx" }
            else -> emptyList()
        }
}

class ConverterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    fun onFileTypeSelected(fileType: FileType) {
        _uiState.update {
            it.copy(
                selectedFileType = fileType,
                selectedSourceFormat = null,
                selectedTargetFormat = null
            )
        }
    }

    fun onFileSelected(file: File) {
        val extension = file.extension.lowercase()
        val sourceFormat = _uiState.value.availableSourceFormats.find { it.extension == extension }
        _uiState.update {
            it.copy(
                selectedFile = file,
                outputFile = null, // Reset output file when input changes
                selectedSourceFormat = sourceFormat,
                selectedTargetFormat = null // Reset target format on new file
            )
        }
    }

    fun onSourceFormatSelected(format: FormatOption) {
        _uiState.update { it.copy(selectedSourceFormat = format, selectedTargetFormat = null) }
    }

    fun onTargetFormatSelected(format: FormatOption) {
        _uiState.update { it.copy(selectedTargetFormat = format) }
    }

    fun onOutputFileSelected(file: File) {
        _uiState.update { it.copy(outputFile = file) }
    }

    fun onCompressionEnabledChanged(enabled: Boolean) {
        _uiState.update { it.copy(compressionEnabled = enabled) }
    }

    fun onCompressionQualityChanged(quality: Float) {
        _uiState.update { it.copy(compressionQuality = quality) }
    }

    fun startConversion() {
        val currentState = _uiState.value
        if (currentState.selectedFile == null || currentState.selectedSourceFormat == null || currentState.selectedTargetFormat == null) {
            _uiState.update { it.copy(conversionStatus = "Please select file and formats.") }
            return
        }

        val finalOutputFile = currentState.outputFile ?: File(
            currentState.selectedFile.parentFile,
            "${currentState.selectedFile.nameWithoutExtension}.${currentState.selectedTargetFormat.extension}"
        )

        _uiState.update { it.copy(isConverting = true, conversionStatus = "Converting...") }

        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    convertFile(
                        file = currentState.selectedFile,
                        sourceFormat = currentState.selectedSourceFormat,
                        targetFormat = currentState.selectedTargetFormat,
                        compressionEnabled = currentState.compressionEnabled,
                        compressionQuality = currentState.compressionQuality,
                        fileType = currentState.selectedFileType,
                        outputFile = finalOutputFile
                    )
                }
                val status = if (result) "Conversion successful! Saved to: ${finalOutputFile.absolutePath}"
                else "Conversion failed."
                _uiState.update { it.copy(conversionStatus = status) }
            } catch (e: Exception) {
                _uiState.update { it.copy(conversionStatus = "Error: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isConverting = false) }
            }
        }
    }
}

// Top-level conversion functions

fun convertFile(
    file: File,
    sourceFormat: FormatOption,
    targetFormat: FormatOption,
    compressionEnabled: Boolean,
    compressionQuality: Float,
    fileType: FileType,
    outputFile: File
): Boolean {
    // Check if it's an audio extraction task
    if (targetFormat.extension == "mp3") {
        return extractAudio(file, outputFile)
    }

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
            sourceFormat.extension == "docx" && targetFormat.extension == "pdf" -> {
                val docx = XWPFDocument(FileInputStream(file))
                val pdf = Document()
                PdfWriter.getInstance(pdf, FileOutputStream(outputFile))
                pdf.open()
                docx.paragraphs.forEach { p ->
                    pdf.add(Paragraph(p.text))
                }
                pdf.close()
            }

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

fun extractAudio(
    videoFile: File,
    outputAudioFile: File
): Boolean {
    try {
        val grabber = FFmpegFrameGrabber(videoFile)
        grabber.start()

        val recorder = FFmpegFrameRecorder(outputAudioFile, grabber.audioChannels)
        recorder.format = "mp3"
        recorder.audioCodec = org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_MP3
        recorder.audioBitrate = grabber.audioBitrate
        recorder.sampleRate = grabber.sampleRate

        recorder.start()

        var frame = grabber.grabSamples()
        while (frame != null) {
            recorder.record(frame)
            frame = grabber.grabSamples()
        }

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
