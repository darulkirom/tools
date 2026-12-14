package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveDocumentCodec
import com.tools.domain.saveeditor.SaveFormat

/**
 * In-process registry for trusted, built-in parser adapters.
 * Downloaded modules are not allowed to inject executable code into the app.
 */
class SaveCodecRegistry(codecs: Iterable<SaveDocumentCodec>) {
    private val codecsByFormat: Map<SaveFormat, SaveDocumentCodec> =
        codecs.associateBy { it.format }.also { registered ->
            require(registered.size == codecs.count()) { "Codec untuk format yang sama terdaftar lebih dari sekali." }
        }

    fun codecFor(format: SaveFormat): SaveDocumentCodec? = codecsByFormat[format]

    fun supportedFormats(): Set<SaveFormat> = codecsByFormat.keys
}
