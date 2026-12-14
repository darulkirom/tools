package com.tools.data.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveFormatDetectorTest {
    @Test fun detectsJsonFromContentRatherThanExtension() {
        val result = SaveFormatDetector.detect("""{"coins":120}""".toByteArray(), "save.dat")
        assertEquals(DetectedSaveFormat.JSON, result.format)
        assertEquals(DetectionConfidence.HIGH, result.confidence)
    }

    @Test fun detectsSqliteSignature() {
        val result = SaveFormatDetector.detect("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
        assertEquals(DetectedSaveFormat.SQLITE, result.format)
    }

    @Test fun detectsZipAndGzipMagicBytes() {
        assertEquals(
            DetectedSaveFormat.ZIP,
            SaveFormatDetector.detect(byteArrayOf(0x50, 0x4B, 0x03, 0x04)).format,
        )
        assertEquals(
            DetectedSaveFormat.GZIP,
            SaveFormatDetector.detect(byteArrayOf(0x1F, 0x8B.toByte())).format,
        )
    }

    @Test fun detectsXmlAndIniText() {
        assertEquals(
            DetectedSaveFormat.XML,
            SaveFormatDetector.detect("<?xml version=\"1.0\"?><save/>".toByteArray()).format,
        )
        assertEquals(
            DetectedSaveFormat.INI,
            SaveFormatDetector.detect("[player]\ncoins=100".toByteArray()).format,
        )
    }

    @Test fun ambiguousDatIsNotClaimedAsProtobuf() {
        val result = SaveFormatDetector.detect(byteArrayOf(0x01, 0x02, 0x03, 0x04), "save.dat")
        assertEquals(DetectedSaveFormat.PROTOBUF_CANDIDATE, result.format)
        assertEquals(DetectionConfidence.LOW, result.confidence)
        assertTrue(result.requiresSchema)
    }

    @Test fun arbitraryBinaryIsReportedAsUnknown() {
        val result = SaveFormatDetector.detect(byteArrayOf(0x00, 0x01, 0x02))
        assertEquals(DetectedSaveFormat.UNKNOWN_BINARY, result.format)
        assertFalse(result.confidence == DetectionConfidence.HIGH)
    }
}
