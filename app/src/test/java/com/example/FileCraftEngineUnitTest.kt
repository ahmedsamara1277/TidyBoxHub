package com.example

import com.example.engine.FileCraftEngine
import com.example.engine.HashingEngine
import com.example.model.ImageSimilarityThreshold
import com.example.model.RuleType
import com.example.model.SafFileItem
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.UndoMoveEntry
import com.example.model.rulesFromJson
import com.example.model.rulesToJson
import com.example.model.undoBatchesFromJson
import com.example.model.undoBatchesToJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class FileCraftEngineUnitTest {

    @Test
    fun customRules_keywordsWithArabicComma_matchCorrectly() {
        val rule = SortingRule(
            type = RuleType.FILENAME_KEYWORDS,
            rawValue = "عقد، هوية, حكم",
            targetFolder = "Legal_Docs"
        )
        assertTrue(rule.matches("عقد_إيجار.pdf", "Root/عقد_إيجار.pdf"))
        assertTrue(rule.matches("صورة_هوية.jpg", "Root/صورة_هوية.jpg"))
        assertFalse(rule.matches("vacation_photo.jpg", "Root/vacation_photo.jpg"))
    }

    @Test
    fun customRules_extensionsAndPathFragment_matchCorrectly() {
        val extRule = SortingRule(
            type = RuleType.FILE_EXTENSIONS,
            rawValue = "pdf, .DOCX",
            targetFolder = "Documents"
        )
        assertTrue(extRule.matches("Report.PDF", "Root/Report.PDF"))
        assertTrue(extRule.matches("Contract.docx", "Root/Contract.docx"))
        assertFalse(extRule.matches("image.png", "Root/image.png"))

        val pathRule = SortingRule(
            type = RuleType.PATH_FRAGMENT,
            rawValue = "Downloads/2024, الشؤون القانونية",
            targetFolder = "Archive_2024"
        )
        assertTrue(pathRule.matches("scan.jpg", "Root/Downloads/2024/scan.jpg"))
        assertTrue(pathRule.matches("memo.txt", "Root/قسم الشؤون القانونية/memo.txt"))
        assertFalse(pathRule.matches("scan.jpg", "Root/Photos/2023/scan.jpg"))
    }

    @Test
    fun rulesJson_roundTrip_matchesDesktopSchema() {
        val rules = listOf(
            SortingRule(type = RuleType.FILENAME_KEYWORDS, rawValue = "عقد، توكيل", targetFolder = "Legal"),
            SortingRule(type = RuleType.FILE_EXTENSIONS, rawValue = "pdf, jpg", targetFolder = "Scans")
        )
        val json = rulesToJson(rules)
        val decoded = rulesFromJson(json)
        assertEquals(2, decoded.size)
        assertEquals(RuleType.FILENAME_KEYWORDS, decoded[0].type)
        assertEquals("عقد، توكيل", decoded[0].rawValue)
        assertEquals("Legal", decoded[0].targetFolder)
        assertEquals(RuleType.FILE_EXTENSIONS, decoded[1].type)
    }

    @Test
    fun hashingEngine_identicalContentProducesSameFullHash() {
        val payloadA = "FileCraft Studio identical content payload".repeat(500).toByteArray()
        val payloadB = "FileCraft Studio identical content payload".repeat(500).toByteArray()
        val payloadC = "FileCraft Studio different content payload".repeat(500).toByteArray()

        val hashA = HashingEngine.fullContentHash(ByteArrayInputStream(payloadA)) { false }
        val hashB = HashingEngine.fullContentHash(ByteArrayInputStream(payloadB)) { false }
        val hashC = HashingEngine.fullContentHash(ByteArrayInputStream(payloadC)) { false }

        assertEquals(hashA, hashB)
        assertFalse(hashA == hashC)
        assertEquals(6, HashingEngine.shortPathHash("Root/Folder/sample.pdf").length)
    }

    @Test
    fun undoBatchJson_roundTrip_preservesEntries() {
        val batch = UndoBatch(
            id = "b1",
            timestampLabel = "12:00:00",
            operationName = "الفرز الذكي",
            entries = listOf(
                UndoMoveEntry(
                    treeUriString = "content://com.android.externalstorage.documents/tree/primary%3ADocuments",
                    currentParentDocId = "primary:Documents/Legal_and_IDs",
                    originalParentDocId = "primary:Documents",
                    originalName = "contract.pdf",
                    currentName = "contract.pdf"
                )
            )
        )
        val decoded = undoBatchesFromJson(undoBatchesToJson(listOf(batch)))
        assertEquals(1, decoded.size)
        assertEquals("الفرز الذكي", decoded[0].operationName)
        assertEquals("contract.pdf", decoded[0].entries[0].originalName)
    }

    @Test
    fun perceptualDHash_andHammingSimilarity_computeAccurately() {
        val gradientA = IntArray(72) { idx -> (idx % 9) * 28 }
        val gradientB = IntArray(72) { idx -> ((idx % 9) * 28) + (if (idx % 2 == 0) 2 else 0) }
        val inverted = IntArray(72) { idx -> 255 - (idx % 9) * 28 }

        val hashA = HashingEngine.computeDHashFromLuminance(gradientA)
        val hashB = HashingEngine.computeDHashFromLuminance(gradientB)
        val hashInv = HashingEngine.computeDHashFromLuminance(inverted)

        assertEquals(0, HashingEngine.hammingDistance(hashA, hashB))
        assertEquals(100, HashingEngine.similarityPercent(hashA, hashB))
        assertTrue(HashingEngine.hammingDistance(hashA, hashInv) > 32)
        assertTrue(HashingEngine.similarityPercent(hashA, hashInv) < 50)
    }

    @Test
    fun clusterSimilarImages_keepsBestResolutionAsOriginal_andGroupsNearDuplicates() {
        val sampleHigh = FileCraftEngine.Companion.HashedImageSample(
            file = SafFileItem("tree", "doc1", "root", "photo_orig.png", "Root/photo_orig.png", 2_500_000L, "image/png"),
            dHash = 0b10101010_10101010L,
            width = 4000,
            height = 3000
        )
        val sampleCompressed = FileCraftEngine.Companion.HashedImageSample(
            file = SafFileItem("tree", "doc2", "root", "photo_wa.jpg", "Root/photo_wa.jpg", 180_000L, "image/jpeg"),
            dHash = 0b10101010_10101011L, // 1 bit difference => 98% match
            width = 1280,
            height = 960
        )
        val sampleDifferent = FileCraftEngine.Companion.HashedImageSample(
            file = SafFileItem("tree", "doc3", "root", "receipt.jpg", "Root/receipt.jpg", 320_000L, "image/jpeg"),
            dHash = 0x0F0F0F0F_0F0F0F0FL,
            width = 1600,
            height = 1200
        )

        val groups = FileCraftEngine.clusterSimilarImages(
            listOf(sampleCompressed, sampleDifferent, sampleHigh),
            ImageSimilarityThreshold.HIGH_95
        )
        assertEquals(1, groups.size)
        assertEquals(2, groups[0].items.size)
        assertEquals("photo_orig.png", groups[0].items[0].file.name)
        assertTrue(groups[0].items[0].isBestOriginal)
        assertFalse(groups[0].items[0].selectedForDeletion)
        assertEquals("photo_wa.jpg", groups[0].items[1].file.name)
        assertFalse(groups[0].items[1].isBestOriginal)
        assertTrue(groups[0].items[1].selectedForDeletion)
        assertTrue(groups[0].items[1].similarityPercent >= 95)

        assertTrue(FileCraftEngine.isImageFile("scan.webp", ""))
        assertFalse(FileCraftEngine.isImageFile("contract.pdf", "application/pdf"))
    }
}
