package minealex.fileconverter

enum class FileType {
    IMAGE, DOCUMENT, VIDEO, AUDIO, OTHER
}

data class FormatOption(val name: String, val extension: String)
