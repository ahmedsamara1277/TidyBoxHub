# PROJECT DIRECTORY STRUCTURE
.
./firestore.rules
./firebase-blueprint.json
./app
./app/proguard-rules.pro
./app/build.gradle.kts
./app/src
./app/src/androidTest
./app/src/androidTest/java
./app/src/test
./app/src/test/java
./app/src/main
./app/src/main/res
./app/src/main/AndroidManifest.xml
./app/src/main/java
./web
./web/refund-policy.html
./web/index.html
./web/styles.css
./web/terms.html
./web/config.js
./web/account.html
./web/README.md
./web/assets
./web/assets/brands
./web/assets/brands/liquid-prism.png
./web/assets/brands/neon-vault.png
./web/assets/favicon.png
./web/brand-kit.html
./web/app.js
./web/privacy.html
./metadata.json
./PROJECT_CODEBASE_SNAPSHOT.md
./desktop
./desktop/requirements.txt
./desktop/build_windows.bat
./desktop/README.md
./desktop/build_macos.sh
./desktop/tidyboxhub_icon.ico
./desktop/filecraft_desktop.py
./firestore.test.js
./gradle
./gradle/libs.versions.toml
./gradle/wrapper
./gradle/wrapper/gradle-wrapper.jar
./gradle/wrapper/gradle-wrapper.properties
./gradlew
./public
./public/assets
./public/assets/aistudio
./public/assets/aistudio/Screenshot_20261209_041341_Files_79a66e97.jpg
./public/assets/aistudio/Mac_Files_Org2_cf59d774_cf59d774.py
./public/assets/aistudio/Screenshot_20261209_041348_Files_7a31ce72.jpg
./github
./github/workflows
./settings.gradle.kts
./firebase.json
./gradle.properties
./SECURITY.md
./src
./src/assets
./src/assets/images
./src/assets/images/tidyboxhub_brand_liquid_prism_1796715626280.jpg
./src/assets/images/tidyboxhub_brand_swiss_origami_1796715626086.jpg
./src/assets/images/tidyboxhub_icon_1796713113062.jpg
./src/assets/images/tidyboxhub_brand_executive_brass_1796715626218.jpg
./src/assets/images/tidyboxhub_brand_neon_vault_1796715625655.jpg

# PROJECT SOURCE CODE
-e \n\n========================================\nFILE: ./firebase-blueprint.json\n========================================
{
  "entities": {
    "UserProfile": {
      "title": "UserProfile",
      "description": "Authenticated TidyBoxHub user account, plan tier, and language preference.",
      "type": "object",
      "properties": {
        "userId": {
          "type": "string",
          "description": "Firebase Auth UID owning this account profile."
        },
        "displayName": {
          "type": "string",
          "description": "Display name shown in account drawer and desktop/web portal."
        },
        "email": {
          "type": "string",
          "format": "email",
          "description": "Google account email address (private to the owner)."
        },
        "planTier": {
          "type": "string",
          "enum": ["FREE", "PRO_MONTHLY", "PRO_ANNUAL", "LIFETIME", "TEAM"],
          "description": "Subscription or lifetime license tier. New client profiles must initialize as FREE."
        },
        "preferredLanguage": {
          "type": "string",
          "enum": ["ARABIC", "ENGLISH"],
          "description": "Preferred UI language synced across devices."
        },
        "createdAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp when the account profile was first created (FieldValue.serverTimestamp())."
        },
        "updatedAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp of the latest account profile update (FieldValue.serverTimestamp())."
        }
      },
      "required": ["userId", "displayName", "planTier", "preferredLanguage", "createdAt", "updatedAt"]
    },
    "UserDevice": {
      "title": "UserDevice",
      "description": "Registered device linked to a user's TidyBoxHub account (Android, macOS, Windows, or Web).",
      "type": "object",
      "properties": {
        "deviceName": {
          "type": "string",
          "description": "Human-readable device label (e.g., Pixel 8, MacBook Air)."
        },
        "platform": {
          "type": "string",
          "enum": ["ANDROID", "MACOS", "WINDOWS", "WEB"],
          "description": "Operating system platform of the registered device."
        },
        "appVersion": {
          "type": "string",
          "description": "Installed application version string."
        },
        "lastSeenAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp of last device check-in (FieldValue.serverTimestamp())."
        },
        "createdAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp when the device was registered (FieldValue.serverTimestamp())."
        }
      },
      "required": ["deviceName", "platform", "appVersion", "lastSeenAt", "createdAt"]
    },
    "CloudSortingRule": {
      "title": "CloudSortingRule",
      "description": "Priority-ordered file sorting rule synced across a user's devices.",
      "type": "object",
      "properties": {
        "ruleType": {
          "type": "string",
          "enum": ["FILENAME_KEYWORDS", "FILE_EXTENSIONS", "PATH_FRAGMENT"],
          "description": "Rule matching strategy matching RuleType enum names."
        },
        "rawValue": {
          "type": "string",
          "description": "Comma-separated keywords, extensions, or path fragments."
        },
        "targetFolder": {
          "type": "string",
          "description": "Destination subfolder name for matching files."
        },
        "priorityOrder": {
          "type": "integer",
          "description": "Zero-based evaluation priority order."
        },
        "createdAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp when the rule was created (FieldValue.serverTimestamp())."
        },
        "updatedAt": {
          "type": "string",
          "format": "date-time",
          "description": "Server timestamp of the last rule edit (FieldValue.serverTimestamp())."
        }
      },
      "required": ["ruleType", "rawValue", "targetFolder", "priorityOrder", "createdAt", "updatedAt"]
    }
  },
  "firestore": {
    "/users/{userId}": {
      "schema": { "$ref": "#/entities/UserProfile" },
      "description": "Private account profile and subscription metadata strictly isolated to owner userId."
    },
    "/users/{userId}/devices/{deviceId}": {
      "schema": { "$ref": "#/entities/UserDevice" },
      "description": "Registered devices associated with the owner's TidyBoxHub account."
    },
    "/users/{userId}/rules/{ruleId}": {
      "schema": { "$ref": "#/entities/CloudSortingRule" },
      "description": "Synced custom file-sorting rules belonging to the owner."
    }
  }
}
-e \n\n========================================\nFILE: ./app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt\n========================================
package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
  @Test
  fun useAppContext() {
    // Context of the app under test.
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
  }
}
-e \n\n========================================\nFILE: ./app/src/test/java/com/example/ExampleUnitTest.kt\n========================================
package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }
}
-e \n\n========================================\nFILE: ./app/src/test/java/com/example/FileCraftEngineUnitTest.kt\n========================================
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
-e \n\n========================================\nFILE: ./app/src/test/java/com/example/ExampleRobolectricTest.kt\n========================================
package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TidyBoxHub", appName)
  }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/FileCraftApp.kt\n========================================
package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.engine.QuickFolderTarget
import com.example.engine.SafFileSystem
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppLanguage
import com.example.model.PdfExtractResult
import com.example.model.WorkspaceTab
import com.example.ui.components.ConsoleLogDock
import com.example.ui.components.DryRunPreviewDialog
import com.example.ui.components.PdfExtractResultsSheet
import com.example.ui.components.SimilarImagesReviewDialog
import com.example.ui.components.UndoJournalSheet
import com.example.ui.screens.CleanupScreen
import com.example.ui.screens.DedupScreen
import com.example.ui.screens.PdfScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SortScreen
import com.example.ui.strings.stringsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileCraftApp(
    viewModel: FileCraftViewModel = viewModel(),
    onOpenAccount: () -> Unit = {},
    onLanguageSynced: (AppLanguage) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.language)
    val layoutDirection = if (state.language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    var consoleExpanded by rememberSaveable { mutableStateOf(false) }
    var showUndoSheet by rememberSaveable { mutableStateOf(false) }
    var autoContinuePicking by rememberSaveable { mutableStateOf(true) }
    var pendingSaveTxtResult by remember { mutableStateOf<PdfExtractResult?>(null) }
    var pendingFolderSequence by remember { mutableStateOf<List<QuickFolderTarget>>(emptyList()) }
    var activePickMode by remember { mutableStateOf<PickContinueMode?>(null) }
    var queuedReopenAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(queuedReopenAction) {
        val action = queuedReopenAction ?: return@LaunchedEffect
        queuedReopenAction = null
        action()
    }

    lateinit var launchFolderUri: (Uri?) -> Unit
    lateinit var launchPickPhotos: () -> Unit
    lateinit var launchPickGallery: () -> Unit
    lateinit var launchPickFiles: () -> Unit

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addSafFolder(uri)
            if (pendingFolderSequence.isNotEmpty()) {
                val nextTarget = pendingFolderSequence.first()
                pendingFolderSequence = pendingFolderSequence.drop(1)
                queuedReopenAction = {
                    // Re-launch next mobile subfolder automatically
                    launchFolderUri(SafFileSystem.buildQuickFolderInitialUri(nextTarget))
                }
            } else if (autoContinuePicking && activePickMode == PickContinueMode.FOLDER) {
                queuedReopenAction = { launchFolderUri(null) }
            } else {
                activePickMode = null
            }
        } else {
            pendingFolderSequence = emptyList()
            activePickMode = null
        }
    }
    launchFolderUri = { initialUri -> folderPickerLauncher.launch(initialUri) }

    val pickPhotosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = true)
            if (autoContinuePicking && activePickMode == PickContinueMode.PHOTOS) {
                queuedReopenAction = { launchPickPhotos() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = remember { OpenGalleryImagesContract() }
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = true)
            if (autoContinuePicking && activePickMode == PickContinueMode.GALLERY) {
                queuedReopenAction = { launchPickGallery() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    val pickAnyFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedSourceUris(uris, isPhotoPicker = false)
            if (autoContinuePicking && activePickMode == PickContinueMode.FILES) {
                queuedReopenAction = { launchPickFiles() }
            } else {
                activePickMode = null
            }
        } else {
            activePickMode = null
        }
    }

    launchPickPhotos = {
        activePickMode = PickContinueMode.PHOTOS
        pickPhotosLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    launchPickGallery = {
        activePickMode = PickContinueMode.GALLERY
        pickGalleryLauncher.launch(strings.pickGalleryBtn)
    }
    launchPickFiles = {
        activePickMode = PickContinueMode.FILES
        pickAnyFilesLauncher.launch(arrayOf("*/*"))
    }

    val launchAddFolder: () -> Unit = {
        pendingFolderSequence = emptyList()
        activePickMode = PickContinueMode.FOLDER
        folderPickerLauncher.launch(null)
    }
    val launchQuickFolder: (QuickFolderTarget) -> Unit = { target ->
        pendingFolderSequence = emptyList()
        activePickMode = PickContinueMode.FOLDER
        folderPickerLauncher.launch(SafFileSystem.buildQuickFolderInitialUri(target))
    }
    val launchAllFoldersSequence: () -> Unit = {
        pendingFolderSequence = listOf(
            QuickFolderTarget.PICTURES,
            QuickFolderTarget.DOCUMENTS,
            QuickFolderTarget.DOWNLOADS
        )
        activePickMode = null
        folderPickerLauncher.launch(SafFileSystem.buildQuickFolderInitialUri(QuickFolderTarget.CAMERA))
    }

    val pickPdfFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addPickedPdfUris(uris)
        }
    }

    val saveTxtTargetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val target = pendingSaveTxtResult
        pendingSaveTxtResult = null
        if (uri != null && target != null) {
            viewModel.saveExtractedTxtToUri(target, uri)
        }
    }

    val saveAllTxtFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveAllExtractedTxtToFolder(uri)
        }
    }

    val saveMergedPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.saveMergedPdfToUri(uri)
        } else {
            viewModel.cancelPendingMergedPdf()
        }
    }

    val exportRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportRulesToUri(uri)
        }
    }

    val importRulesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importRulesFromUri(uri)
        }
    }

    LaunchedEffect(state.pendingMergedPdfSaveName) {
        val name = state.pendingMergedPdfSaveName
        if (!name.isNullOrBlank()) {
            saveMergedPdfLauncher.launch(name)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Back handler returns from secondary tabs to Dedup Home tab
    BackHandler(enabled = state.selectedTab != WorkspaceTab.DEDUP) {
        viewModel.selectTab(WorkspaceTab.DEDUP)
    }

    val navItems = listOf(
        Triple(WorkspaceTab.DEDUP, Icons.Filled.ContentCopy, strings.tabNames[WorkspaceTab.DEDUP]!!),
        Triple(WorkspaceTab.SORT, Icons.Filled.FolderCopy, strings.tabNames[WorkspaceTab.SORT]!!),
        Triple(WorkspaceTab.PDF, Icons.Filled.PictureAsPdf, strings.tabNames[WorkspaceTab.PDF]!!),
        Triple(WorkspaceTab.CLEANUP, Icons.Filled.CleaningServices, strings.tabNames[WorkspaceTab.CLEANUP]!!),
        Triple(WorkspaceTab.RULES, Icons.AutoMirrored.Filled.Rule, strings.tabNames[WorkspaceTab.RULES]!!)
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_tidyboxhub_mark),
                                        contentDescription = strings.appTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column {
                                        Text(
                                            text = strings.appTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.appSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showUndoSheet = true },
                                    modifier = Modifier.testTag("open_undo_sheet_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (state.undoBatches.isNotEmpty()) {
                                                Badge { Text("${state.undoBatches.size}") }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = strings.undoJournal
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val nextLang = if (state.language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
                                        viewModel.toggleLanguage()
                                        onLanguageSynced(nextLang)
                                    },
                                    modifier = Modifier.testTag("toggle_language_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Language,
                                        contentDescription = "Switch Language"
                                    )
                                }
                                IconButton(
                                    onClick = onOpenAccount,
                                    modifier = Modifier.testTag("open_account_sheet_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = strings.accountMenuDesc
                                    )
                                }
                            }
                        )

                        // Studio Status & Safety Control Strip
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = state.dryRunEnabled,
                                    onClick = { viewModel.toggleDryRun(!state.dryRunEnabled) },
                                    label = {
                                        Text(
                                            text = if (state.dryRunEnabled) strings.dryRunBadgeOn else strings.dryRunBadgeOff,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Preview,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    ),
                                    modifier = Modifier.testTag("dry_run_toggle_chip")
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.localOnlyBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Spacer(Modifier.weight(1f))

                                if (state.isBusy) {
                                    FilledTonalButton(
                                        onClick = { viewModel.requestStop() },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        ),
                                        modifier = Modifier.testTag("stop_process_button")
                                    ) {
                                        Icon(Icons.Filled.Stop, contentDescription = strings.stopProcess, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.stopProcess, style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    IconButton(
                                        onClick = { viewModel.resetOperation() },
                                        modifier = Modifier.testTag("reset_operation_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = strings.resetOperation
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ConsoleLogDock(
                            logs = state.logs,
                            isBusy = state.isBusy,
                            progress = state.progress,
                            progressLabel = state.progressLabel,
                            expanded = consoleExpanded,
                            strings = strings,
                            onToggleExpand = { consoleExpanded = !consoleExpanded },
                            onClearLogs = { viewModel.clearLogs() }
                        )
                        if (!isWideScreen) {
                            NavigationBar {
                                navItems.forEach { (tab, icon, label) ->
                                    NavigationBarItem(
                                        selected = state.selectedTab == tab,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            navItems.forEach { (tab, icon, label) ->
                                NavigationRailItem(
                                    selected = state.selectedTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier.widthIn(max = 760.dp)
                        when (state.selectedTab) {
                            WorkspaceTab.DEDUP -> DedupScreen(
                                state = state,
                                strings = strings,
                                onSelectMode = viewModel::updateDedupMode,
                                onSelectThreshold = viewModel::updateSimilarityThreshold,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onUpdateOptions = viewModel::updateDedupOptions,
                                onStartDedup = viewModel::startDedup,
                                modifier = contentModifier
                            )
                            WorkspaceTab.SORT -> SortScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onUpdateOptions = viewModel::updateSortOptions,
                                onStartSort = viewModel::startSmartSort,
                                modifier = contentModifier
                            )
                            WorkspaceTab.PDF -> PdfScreen(
                                state = state,
                                strings = strings,
                                onPickPdfFiles = { pickPdfFilesLauncher.launch(arrayOf("application/pdf")) },
                                onRemovePickedPdf = viewModel::removePickedPdf,
                                onClearPickedPdfs = viewModel::clearPickedPdfs,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onUpdateOptions = viewModel::updatePdfOptions,
                                onMergePdfs = viewModel::startPdfMerge,
                                onExtractTxt = viewModel::startPdfToTxt,
                                modifier = contentModifier
                            )
                            WorkspaceTab.CLEANUP -> CleanupScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onUpdateAutoEmpty = viewModel::updateCleanupOptions,
                                onFlatten = viewModel::startFlatten,
                                onCleanEmpty = viewModel::startCleanEmptyDirs,
                                modifier = contentModifier
                            )
                            WorkspaceTab.RULES -> RulesScreen(
                                state = state,
                                strings = strings,
                                onAddFolder = launchAddFolder,
                                onAddQuickFolder = launchQuickFolder,
                                onAddAllFoldersSeq = launchAllFoldersSequence,
                                autoContinuePicking = autoContinuePicking,
                                onToggleAutoContinue = { autoContinuePicking = it },
                                onRemoveFolder = viewModel::removeFolder,
                                onClearFolders = viewModel::clearFolders,
                                onPickPhotos = launchPickPhotos,
                                onPickGallery = launchPickGallery,
                                onPickFiles = launchPickFiles,
                                onRemovePickedFile = viewModel::removePickedSourceFile,
                                onClearPickedFiles = viewModel::clearPickedSourceFiles,
                                onAddRule = viewModel::addRule,
                                onRemoveRule = viewModel::removeRule,
                                onMoveRule = viewModel::moveRule,
                                onClearRules = viewModel::clearRules,
                                onExportJson = { exportRulesLauncher.launch("tidyboxhub_rules.json") },
                                onImportJson = { importRulesLauncher.launch(arrayOf("application/json", "*/*")) },
                                onUpdateOptions = viewModel::updateRulesOptions,
                                onStartRulesSort = viewModel::startCustomRulesSort,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }

            state.dryRunPlan?.let { plan ->
                DryRunPreviewDialog(
                    plan = plan,
                    strings = strings,
                    onDismiss = viewModel::dismissDryRun
                )
            }

            if (state.similarImageGroups.isNotEmpty()) {
                SimilarImagesReviewDialog(
                    groups = state.similarImageGroups,
                    strings = strings,
                    loadThumbnail = viewModel::loadThumbnailBitmap,
                    onToggleSelection = viewModel::toggleSimilarImageSelection,
                    onConfirmDelete = viewModel::confirmSimilarImageDeletion,
                    onDismiss = viewModel::dismissSimilarImageReview
                )
            }

            if (state.pdfExtractResults.isNotEmpty()) {
                PdfExtractResultsSheet(
                    results = state.pdfExtractResults,
                    strings = strings,
                    onCopyText = { text ->
                        clipboardManager.setText(AnnotatedString(text))
                        viewModel.showCopiedMessage(strings.pdfCopiedMsg)
                    },
                    onSaveSingleTxt = { res ->
                        pendingSaveTxtResult = res
                        saveTxtTargetLauncher.launch(res.suggestedTxtName)
                    },
                    onSaveAllToFolder = {
                        saveAllTxtFolderLauncher.launch(null)
                    },
                    onDismiss = viewModel::dismissPdfExtractResults
                )
            }

            if (showUndoSheet) {
                UndoJournalSheet(
                    batches = state.undoBatches,
                    strings = strings,
                    isBusy = state.isBusy,
                    onUndoBatch = { batch ->
                        showUndoSheet = false
                        viewModel.undoBatch(batch)
                    },
                    onDismiss = { showUndoSheet = false }
                )
            }
        }
    }
}

private enum class PickContinueMode {
    FOLDER,
    PHOTOS,
    GALLERY,
    FILES
}

private class OpenGalleryImagesContract : ActivityResultContract<String, List<Uri>>() {
    override fun createIntent(context: Context, input: String): Intent {
        val galleryPickIntent = Intent(Intent.ACTION_PICK).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        val canHandlePick = context.packageManager.resolveActivity(galleryPickIntent, 0) != null
        val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        return if (canHandlePick) {
            Intent.createChooser(galleryPickIntent, input).apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(getContentIntent))
            }
        } else {
            Intent.createChooser(getContentIntent, input)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val result = LinkedHashSet<Uri>()
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { result.add(it) }
            }
        }
        intent.data?.let { result.add(it) }
        return result.toList()
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/strings/LocalizedStrings.kt\n========================================
package com.example.ui.strings

import com.example.model.AppLanguage
import com.example.model.DedupMode
import com.example.model.ImageSimilarityThreshold
import com.example.model.RuleType
import com.example.model.UnmatchedPolicy
import com.example.model.WorkspaceTab

data class AppStrings(
    val appTitle: String,
    val appSubtitle: String,
    val localOnlyBadge: String,
    val dryRunBadgeOn: String,
    val dryRunBadgeOff: String,
    val stopProcess: String,
    val resetOperation: String,
    val undoJournal: String,
    val undoEmpty: String,
    val undoRestoreBtn: String,
    val consoleTitle: String,
    val consoleClear: String,
    val consoleEmpty: String,
    val foldersHeader: String,
    val addFolder: String,
    val clearFolders: String,
    val foldersEmptyTip: String,
    val quickFoldersTitle: String,
    val quickFolderCamera: String,
    val quickFolderDcim: String,
    val quickFolderPictures: String,
    val quickFolderDocuments: String,
    val quickFolderDownloads: String,
    val addAllFoldersSeqBtn: String,
    val autoContinuePickLabel: String,
    val foldersAndroidTip: String,
    val pickedSourcesHeader: String,
    val pickPhotosBtn: String,
    val pickGalleryBtn: String,
    val pickAnyFilesBtn: String,
    val clearPickedSourcesBtn: String,
    val pickedSourcesEmptyTip: String,
    val includeSubfolders: String,
    val autoCleanEmpty: String,
    val cleanEmptyOnStop: String,
    val dryRunDialogTitle: String,
    val dryRunConfirm: String,
    val dryRunCancel: String,
    val dryRunNoChanges: String,
    val tabNames: Map<WorkspaceTab, String>,
    // Tab 1: Dedup
    val dedupDesc: String,
    val dedupSimilarImagesDesc: String,
    val dedupRunBtn: String,
    val dedupModeExact: String,
    val dedupModeSimilarImages: String,
    val similarityThresholdLabel: String,
    val similarImagesRunBtn: String,
    val similarImagesReviewTitle: String,
    val similarImagesKeepBadge: String,
    val similarImagesMatchFmt: String,
    val similarImagesDeleteSelectedBtn: String,
    val dedupModeNames: Map<DedupMode, String>,
    val similarityThresholdNames: Map<ImageSimilarityThreshold, String>,
    // Tab 2: Sort
    val sortDesc: String,
    val sortSubfoldersDesc: String,
    val sortRunBtn: String,
    val sortCategoriesTitle: String,
    // Tab 3: PDF
    val pdfDesc: String,
    val pdfMergeBtn: String,
    val pdfToTxtBtn: String,
    val pdfSingleFilesHeader: String,
    val pdfAddSingleFile: String,
    val pdfClearFiles: String,
    val pdfSingleFilesEmptyTip: String,
    val pdfExtractResultTitle: String,
    val pdfSaveTxtBtn: String,
    val pdfSaveAllToFolderBtn: String,
    val pdfCopyTextBtn: String,
    val pdfCopiedMsg: String,
    val pdfNoTextWarning: String,
    val pdfPagesCountFmt: String,
    // Tab 4: Cleanup
    val cleanupDesc: String,
    val flattenBtn: String,
    val cleanEmptyBtn: String,
    // Tab 5: Rules
    val rulesDesc: String,
    val rulesListTitle: String,
    val ruleTypeLabel: String,
    val ruleValuesLabel: String,
    val ruleTargetLabel: String,
    val addRuleBtn: String,
    val clearRulesBtn: String,
    val exportJsonBtn: String,
    val importJsonBtn: String,
    val unmatchedLabel: String,
    val rulesRunBtn: String,
    val rulesEmptyTip: String,
    val ruleTypeNames: Map<RuleType, String>,
    val ruleHints: Map<RuleType, String>,
    val unmatchedNames: Map<UnmatchedPolicy, String>,
    // Account & Auth
    val authHeadline: String,
    val authSubtitle: String,
    val authPrivacyNote: String,
    val signInWithGoogleBtn: String,
    val authCheckingAccount: String,
    val accountMenuDesc: String,
    val accountSheetTitle: String,
    val planLabelFmt: String,
    val devicesTitle: String,
    val devicesEmpty: String,
    val removeDeviceDesc: String,
    val cloudSyncTitle: String,
    val cloudSyncDesc: String,
    val pushRulesBtn: String,
    val pullRulesBtn: String,
    val signOutBtn: String,
    val closeBtn: String,
    val syncSuccessMsg: String,
    val continueOfflineBtn: String,
    val cloudSyncUnavailableMsg: String
)

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.ARABIC -> ArabicStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

private val ArabicStrings = AppStrings(
    appTitle = "TidyBoxHub",
    appSubtitle = "هندسة ذكية لملفاتك — خصوصية محلية 100%",
    localOnlyBadge = "معالجة محلية 100%",
    dryRunBadgeOn = "معاينة آمنة: مفعلة",
    dryRunBadgeOff = "تنفيذ مباشر",
    stopProcess = "إيقاف العملية",
    resetOperation = "عملية جديدة",
    undoJournal = "سجل التراجع",
    undoEmpty = "لا توجد عمليات نقل مسجلة للتراجع بعد.",
    undoRestoreBtn = "تراجع واستعادة",
    consoleTitle = "سجل العمليات المباشر",
    consoleClear = "مسح",
    consoleEmpty = "السجل جاهز. اختر مجلدًا وابدأ إحدى العمليات.",
    foldersHeader = "المجلدات المستهدفة (يمكن إضافة عدة مجلدات معًا)",
    addFolder = "اختيار مجلد آخر",
    clearFolders = "تفريغ القائمة",
    foldersEmptyTip = "لم يتم تحديد أي مجلدات بعد. استخدم الاختصارات أدناه للفتح داخل المجلد الفرعي مباشرة.",
    quickFoldersTitle = "اختصارات سريعة لمجلدات الهاتف (اضغط لإضافة أكثر من مجلد):",
    quickFolderCamera = "الكاميرا (Camera)",
    quickFolderDcim = "DCIM",
    quickFolderPictures = "الصور (Pictures)",
    quickFolderDocuments = "المستندات (Documents)",
    quickFolderDownloads = "التنزيلات (Download)",
    addAllFoldersSeqBtn = "إضافة كل مجلدات الهاتف بالتتابع (ضغطة واحدة)",
    autoContinuePickLabel = "فتح التالي تلقائياً بعد كل اختيار (اضغط رجوع للانتهاء)",
    foldersAndroidTip = "تنبيه أندرويد: لا يمكن منح صلاحية للجذر الرئيسي للهاتف أو مجلد Download الرئيسي؛ افتح مجلدًا فرعيًا (مثل Camera أو Pictures) واضغط «استخدام هذا المجلد».",
    pickedSourcesHeader = "ملفات وصور محددة مباشرة (%d)",
    pickPhotosBtn = "منتقي الصور",
    pickGalleryBtn = "فتح الاستوديو",
    pickAnyFilesBtn = "اختيار ملفات",
    clearPickedSourcesBtn = "تفريغ الملفات",
    pickedSourcesEmptyTip = "أو اختر صورًا أو ملفات محددة مباشرة دون الحاجة لإضافة مجلد كامل.",
    includeSubfolders = "تضمين المجلدات الفرعية (فحص كل المحتويات المتداخلة)",
    autoCleanEmpty = "حذف المجلدات الفارغة تلقائيًا بعد اكتمال العملية",
    cleanEmptyOnStop = "عند الضغط على إيقاف: احذف المجلدات الفارغة الناتجة",
    dryRunDialogTitle = "معاينة الخطة الآمنة (Dry-Run)",
    dryRunConfirm = "تأكيد وتنفيذ الآن",
    dryRunCancel = "إلغاء",
    dryRunNoChanges = "لم يتم العثور على أي ملفات تتطلب إجراءً.",
    tabNames = mapOf(
        WorkspaceTab.DEDUP to "التكرارات",
        WorkspaceTab.SORT to "الفرز",
        WorkspaceTab.PDF to "PDF",
        WorkspaceTab.CLEANUP to "التنظيف",
        WorkspaceTab.RULES to "القواعد"
    ),
    dedupDesc = "فحص متعدد المراحل عبر عدة مجلدات معًا: مطابقة الحجم ← البصمة السريعة ← البصمة الكاملة للمحتوى (SHA-256) لضمان التطابق 100% دون الاعتماد على الاسم.",
    dedupSimilarImagesDesc = "فحص الصور المتطابقة والمتشابهة بصريًا عبر البصمة الإدراكية (dHash): يكتشف الصور المكررة حتى مع اختلاف الصيغة أو الضغط أو الدقة، مع معاينة مصغّرة لاختيار الأصل.",
    dedupRunBtn = "بدء فحص وحذف المكررات",
    dedupModeExact = "تطابق تام للملفات (SHA-256)",
    dedupModeSimilarImages = "فحص الصور المتطابقة بصريًا (dHash)",
    similarityThresholdLabel = "عتبة التطابق البصري",
    similarImagesRunBtn = "فحص الصور المتطابقة بصريًا",
    similarImagesReviewTitle = "مراجعة الصور المتطابقة والمتشابهة",
    similarImagesKeepBadge = "الأصل (احتفاظ)",
    similarImagesMatchFmt = "تطابق %d%%",
    similarImagesDeleteSelectedBtn = "حذف المحددة (%d)",
    dedupModeNames = mapOf(
        DedupMode.EXACT_CONTENT to "تطابق تام (SHA-256)",
        DedupMode.SIMILAR_IMAGES to "صور متطابقة بصريًا"
    ),
    similarityThresholdNames = mapOf(
        ImageSimilarityThreshold.STRICT_98 to "98%+ (تطابق بصري شبه تام)",
        ImageSimilarityThreshold.HIGH_95 to "95%+ (موصى به — صور مضغوطة)",
        ImageSimilarityThreshold.MEDIUM_90 to "90%+ (صور متقاربة)",
        ImageSimilarityThreshold.LOOSE_85 to "85%+ (تشابه واسع)"
    ),
    sortDesc = "تصنيف الملفات تلقائيًا داخل كل مجلد إلى: المستندات القانونية والهويات، الميديا والماسح الضوئي، والملفات العامة.",
    sortSubfoldersDesc = "تضمين المجلدات الفرعية (جمع وفرز الملفات المتداخلة إلى الجذر)",
    sortRunBtn = "بدء الفرز والتصنيف الذكي",
    sortCategoriesTitle = "مجلدات التصنيف التلقائي: Legal_and_IDs • Media_and_Scans • General_Files",
    pdfDesc = "معالجة ملفات PDF محليًا: يمكنك اختيار ملف PDF واحد أو عدة ملفات مباشرة لاستخراج النص أو الدمج، أو إضافة مجلدات كاملة للمعالجة المجمعة.",
    pdfMergeBtn = "دمج ملفات PDF",
    pdfToTxtBtn = "استخراج النصوص إلى TXT",
    pdfSingleFilesHeader = "ملفات PDF فردية (ملف واحد أو أكثر)",
    pdfAddSingleFile = "إضافة ملف PDF",
    pdfClearFiles = "تفريغ الملفات",
    pdfSingleFilesEmptyTip = "اختر ملف PDF واحدًا (مثلاً لتحويله إلى نص فورًا) أو عدة ملفات دون الحاجة لإرفاق المجلد بالكامل.",
    pdfExtractResultTitle = "نتائج استخراج النص (UTF-8)",
    pdfSaveTxtBtn = "حفظ TXT",
    pdfSaveAllToFolderBtn = "حفظ الكل في مجلد",
    pdfCopyTextBtn = "نسخ النص",
    pdfCopiedMsg = "تم نسخ النص إلى الحافظة",
    pdfNoTextWarning = "لم يتم العثور على طبقة نصية في هذا الملف (قد يكون صورة ممسوحة ضوئيًا).",
    pdfPagesCountFmt = "%d صفحة",
    cleanupDesc = "أدوات صيانة المجلدات: سحب كافة الملفات المتشعبة إلى المجلد الرئيسي (تسطيح)، أو حذف المجلدات الفارغة المتداخلة.",
    flattenBtn = "تسطيح المجلدات (سحب للخارج)",
    cleanEmptyBtn = "حذف المجلدات الفارغة",
    rulesDesc = "أنشئ قواعد فرز مخصصة بترتيب الأولوية من الأعلى للأسفل. أول قاعدة تطابق الملف تحدد مجلد الهدف.",
    rulesListTitle = "قواعد الفرز (بترتيب الأولوية)",
    ruleTypeLabel = "نوع القاعدة",
    ruleValuesLabel = "القيم (مفصولة بفواصل)",
    ruleTargetLabel = "مجلد الهدف",
    addRuleBtn = "إضافة قاعدة",
    clearRulesBtn = "تفريغ",
    exportJsonBtn = "حفظ JSON",
    importJsonBtn = "استيراد JSON",
    unmatchedLabel = "الملفات غير المطابقة",
    rulesRunBtn = "بدء الفرز حسب القواعد",
    rulesEmptyTip = "لا توجد قواعد مخصصة بعد. أضف قاعدة أعلاه أو استورد ملف JSON.",
    ruleTypeNames = mapOf(
        RuleType.FILENAME_KEYWORDS to "كلمات مفتاحية في الاسم",
        RuleType.FILE_EXTENSIONS to "امتدادات الملفات",
        RuleType.PATH_FRAGMENT to "جزء من المسار"
    ),
    ruleHints = mapOf(
        RuleType.FILENAME_KEYWORDS to "مثال: عقد، هوية، حكم",
        RuleType.FILE_EXTENSIONS to "مثال: pdf, docx, jpg",
        RuleType.PATH_FRAGMENT to "مثال: Downloads/2024, قسم الشؤون القانونية"
    ),
    unmatchedNames = mapOf(
        UnmatchedPolicy.KEEP_IN_PLACE to "إبقاء غير المطابقة في مكانها",
        UnmatchedPolicy.MOVE_TO_OTHER_FILES to "نقل غير المطابقة إلى Other_Files"
    ),
    authHeadline = "حسابك الموحد في TidyBoxHub",
    authSubtitle = "سجّل الدخول بحساب Google لمزامنة باقتك، أجهزة Mac وWindows وAndroid المسجلة، وقواعد التنظيم المخصصة سحابياً.",
    authPrivacyNote = "تبقى كل ملفاتك وصورك ومستندات PDF محلية 100% على جهازك ولا تُرفع للسحابة.",
    signInWithGoogleBtn = "تسجيل الدخول بحساب Google",
    authCheckingAccount = "جارٍ التحقق من الجلسة...",
    accountMenuDesc = "الحساب والاشتراك",
    accountSheetTitle = "الحساب والمزامنة السحابية",
    planLabelFmt = "الباقة الحالية: %s",
    devicesTitle = "الأجهزة المرتبطة",
    devicesEmpty = "لا توجد أجهزة مسجلة بعد.",
    removeDeviceDesc = "إزالة الجهاز",
    cloudSyncTitle = "مزامنة قواعد التنظيم (JSON)",
    cloudSyncDesc = "احفظ قواعدك المخصصة في حسابك لاستخدامها فوراً على Mac وWindows والويب.",
    pushRulesBtn = "رفع القواعد للسحابة",
    pullRulesBtn = "جلب القواعد للجهاز",
    signOutBtn = "تسجيل الخروج",
    closeBtn = "إغلاق",
    syncSuccessMsg = "تمت المزامنة السحابية بنجاح",
    continueOfflineBtn = "المتابعة دون حساب (الأدوات المحلية فقط)",
    cloudSyncUnavailableMsg = "المزامنة السحابية غير مفعّلة في هذا الإصدار؛ كل الأدوات المحلية تعمل بالكامل."
)

private val EnglishStrings = AppStrings(
    appTitle = "TidyBoxHub",
    appSubtitle = "Private File Engineering • Zero Cloud Uploads",
    localOnlyBadge = "100% Local-First",
    dryRunBadgeOn = "Dry-Run: ON",
    dryRunBadgeOff = "Direct Execution",
    stopProcess = "Stop Process",
    resetOperation = "New Operation",
    undoJournal = "Undo Journal",
    undoEmpty = "No file move batches recorded yet.",
    undoRestoreBtn = "Undo & Restore",
    consoleTitle = "Live Operations Console",
    consoleClear = "Clear",
    consoleEmpty = "Console ready. Add folders and launch any pipeline.",
    foldersHeader = "Target Folders (Multi-Folder Processing)",
    addFolder = "Choose Another Folder",
    clearFolders = "Clear All",
    foldersEmptyTip = "No folders selected yet. Use a quick shortcut below to open directly inside a subfolder.",
    quickFoldersTitle = "Quick mobile folder shortcuts (tap to add multiple):",
    quickFolderCamera = "Camera",
    quickFolderDcim = "DCIM",
    quickFolderPictures = "Pictures",
    quickFolderDocuments = "Documents",
    quickFolderDownloads = "Downloads",
    addAllFoldersSeqBtn = "Add All Phone Folders in Sequence (1-Tap)",
    autoContinuePickLabel = "Auto-reopen picker after each selection (Back to finish)",
    foldersAndroidTip = "Android tip: Storage root and Download root cannot be selected; open a subfolder (e.g., Camera or Pictures) and tap \"Use this folder\".",
    pickedSourcesHeader = "Directly Picked Files & Photos (%d)",
    pickPhotosBtn = "Photo Picker",
    pickGalleryBtn = "Open Gallery",
    pickAnyFilesBtn = "Pick Files",
    clearPickedSourcesBtn = "Clear Files",
    pickedSourcesEmptyTip = "Or pick specific photos or files directly without attaching a full folder.",
    includeSubfolders = "Include subdirectories (scan nested folders)",
    autoCleanEmpty = "Auto-delete empty folders after completion",
    cleanEmptyOnStop = "On Stop: delete resulting empty folders",
    dryRunDialogTitle = "Dry-Run Preview Plan",
    dryRunConfirm = "Confirm & Execute",
    dryRunCancel = "Cancel",
    dryRunNoChanges = "No files require changes for this operation.",
    tabNames = mapOf(
        WorkspaceTab.DEDUP to "Dedup",
        WorkspaceTab.SORT to "Sort",
        WorkspaceTab.PDF to "PDF",
        WorkspaceTab.CLEANUP to "Cleanup",
        WorkspaceTab.RULES to "Rules"
    ),
    dedupDesc = "Multi-stage duplicate detection across folders: File Size -> Partial Hash (8KB) -> Full Content Hash (SHA-256) for 100% content accuracy.",
    dedupSimilarImagesDesc = "Perceptual image similarity scan (64-bit dHash): finds visually identical and re-compressed photos regardless of format or resolution, with thumbnail review.",
    dedupRunBtn = "Scan & Remove Duplicates",
    dedupModeExact = "Exact Content (SHA-256)",
    dedupModeSimilarImages = "Similar Images (dHash)",
    similarityThresholdLabel = "Visual Similarity Threshold",
    similarImagesRunBtn = "Scan Visually Similar Images",
    similarImagesReviewTitle = "Review Similar Images",
    similarImagesKeepBadge = "Best Original (Keep)",
    similarImagesMatchFmt = "%d%% Match",
    similarImagesDeleteSelectedBtn = "Delete Selected (%d)",
    dedupModeNames = mapOf(
        DedupMode.EXACT_CONTENT to "Exact Content (SHA-256)",
        DedupMode.SIMILAR_IMAGES to "Similar Images (dHash)"
    ),
    similarityThresholdNames = mapOf(
        ImageSimilarityThreshold.STRICT_98 to "98%+ (Near-Identical)",
        ImageSimilarityThreshold.HIGH_95 to "95%+ (Recommended)",
        ImageSimilarityThreshold.MEDIUM_90 to "90%+ (Close Variants)",
        ImageSimilarityThreshold.LOOSE_85 to "85%+ (Broad Match)"
    ),
    sortDesc = "Automatically organize files in each folder into Legal_and_IDs, Media_and_Scans, and General_Files.",
    sortSubfoldersDesc = "Include subdirectories (gather and sort nested files to root)",
    sortRunBtn = "Start Smart Categorization",
    sortCategoriesTitle = "Target Folders: Legal_and_IDs • Media_and_Scans • General_Files",
    pdfDesc = "Process PDFs locally: pick a single PDF (or multiple files) directly to extract text or merge, or attach folders for batch subfolder processing.",
    pdfMergeBtn = "Merge PDFs",
    pdfToTxtBtn = "Extract Text to TXT",
    pdfSingleFilesHeader = "Individual PDF Files (1 or more)",
    pdfAddSingleFile = "Pick PDF File(s)",
    pdfClearFiles = "Clear Files",
    pdfSingleFilesEmptyTip = "Pick a single PDF directly (e.g., to convert to TXT) without attaching its entire parent folder.",
    pdfExtractResultTitle = "Extracted Text Results (UTF-8)",
    pdfSaveTxtBtn = "Save TXT",
    pdfSaveAllToFolderBtn = "Save All to Folder",
    pdfCopyTextBtn = "Copy Text",
    pdfCopiedMsg = "Text copied to clipboard",
    pdfNoTextWarning = "No text layer found in this PDF (it may be a scanned image).",
    pdfPagesCountFmt = "%d pages",
    cleanupDesc = "Folder maintenance tools: flatten nested files into the root folder, or remove empty subdirectories.",
    flattenBtn = "Flatten Folders",
    cleanEmptyBtn = "Delete Empty Subfolders",
    rulesDesc = "Build priority-ordered sorting rules from top to bottom. The first matching rule determines the target folder.",
    rulesListTitle = "Sorting Rules (Priority Order)",
    ruleTypeLabel = "Rule Type",
    ruleValuesLabel = "Values (comma-separated)",
    ruleTargetLabel = "Target Folder",
    addRuleBtn = "Add Rule",
    clearRulesBtn = "Clear",
    exportJsonBtn = "Save JSON",
    importJsonBtn = "Import JSON",
    unmatchedLabel = "Unmatched Files",
    rulesRunBtn = "Run Custom Rules Sort",
    rulesEmptyTip = "No custom rules yet. Add a rule above or import a JSON preset.",
    ruleTypeNames = mapOf(
        RuleType.FILENAME_KEYWORDS to "Filename Keywords",
        RuleType.FILE_EXTENSIONS to "File Extensions",
        RuleType.PATH_FRAGMENT to "Path Fragment"
    ),
    ruleHints = mapOf(
        RuleType.FILENAME_KEYWORDS to "e.g., contract, invoice, passport",
        RuleType.FILE_EXTENSIONS to "e.g., pdf, docx, jpg",
        RuleType.PATH_FRAGMENT to "e.g., Downloads/2024, Legal"
    ),
    unmatchedNames = mapOf(
        UnmatchedPolicy.KEEP_IN_PLACE to "Keep unmatched files in place",
        UnmatchedPolicy.MOVE_TO_OTHER_FILES to "Move unmatched to Other_Files"
    ),
    authHeadline = "Your TidyBoxHub Account",
    authSubtitle = "Sign in with Google to sync your plan tier, linked Mac/Windows/Android devices, and custom sorting rules.",
    authPrivacyNote = "Your personal files, photos, and PDFs always stay 100% offline on your device.",
    signInWithGoogleBtn = "Sign in with Google",
    authCheckingAccount = "Checking session...",
    accountMenuDesc = "Account & Plan",
    accountSheetTitle = "Account & Cloud Sync",
    planLabelFmt = "Active Plan: %s",
    devicesTitle = "Linked Devices",
    devicesEmpty = "No linked devices yet.",
    removeDeviceDesc = "Remove device",
    cloudSyncTitle = "Cloud Sorting Rules Sync",
    cloudSyncDesc = "Sync custom priority rules across macOS, Windows, Android, and your web portal.",
    pushRulesBtn = "Push Rules to Cloud",
    pullRulesBtn = "Pull Cloud Rules",
    signOutBtn = "Sign Out",
    closeBtn = "Close",
    syncSuccessMsg = "Cloud sync completed",
    continueOfflineBtn = "Continue Offline (Local Tools Only)",
    cloudSyncUnavailableMsg = "Cloud sync is not configured in this build; all local tools work offline."
)
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/CleanupScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@Composable
fun CleanupScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onUpdateAutoEmpty: (Boolean) -> Unit,
    onFlatten: () -> Unit,
    onCleanEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.cleanupDesc)

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.cleanupAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "cleanup_auto_empty_switch",
                    onCheckedChange = onUpdateAutoEmpty
                )
            }
        }

        Button(
            onClick = onFlatten,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("flatten_folders_button")
        ) {
            Icon(Icons.Filled.LayersClear, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.flattenBtn)
        }

        FilledTonalButton(
            onClick = onCleanEmpty,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("clean_empty_dirs_button")
        ) {
            Icon(Icons.Filled.FolderDelete, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.cleanEmptyBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/AuthScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.strings.AppStrings

@Composable
fun AuthScreen(
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    onContinueOffline: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingSession by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSession = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        IconButton(
            onClick = onToggleLanguage,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("auth_language_toggle")
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = "Switch Language"
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 2.dp,
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_tidyboxhub_mark),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                )

                Text(
                    text = strings.authHeadline,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.authSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.authPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isCheckingSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading || isCheckingSession) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        if (isCheckingSession) {
                            Spacer(Modifier.width(10.dp))
                            Text(strings.authCheckingAccount)
                        }
                    } else {
                        Text(
                            text = strings.signInWithGoogleBtn,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = onContinueOffline,
                    modifier = Modifier.testTag("continue_offline_button")
                ) {
                    Text(
                        text = strings.continueOfflineBtn,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/PdfScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onPickPdfFiles: () -> Unit,
    onRemovePickedPdf: (String) -> Unit,
    onClearPickedPdfs: () -> Unit,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?) -> Unit,
    onMergePdfs: () -> Unit,
    onExtractTxt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.pdfDesc)

        // Single or Multiple Individual PDF File Picker
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("picked_pdfs_card"),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.pdfSingleFilesHeader,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (state.pickedPdfFiles.isNotEmpty()) {
                        TextButton(
                            onClick = onClearPickedPdfs,
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("clear_picked_pdfs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.pdfClearFiles,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pdfClearFiles, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (state.pickedPdfFiles.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.pdfSingleFilesEmptyTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        state.pickedPdfFiles.forEach { pdf ->
                            val sizeLabel = if (pdf.sizeBytes >= 1024 * 1024) {
                                String.format(Locale.US, " (%.1f MB)", pdf.sizeBytes / (1024.0 * 1024.0))
                            } else if (pdf.sizeBytes > 0) {
                                String.format(Locale.US, " (%.0f KB)", pdf.sizeBytes / 1024.0)
                            } else ""
                            InputChip(
                                selected = true,
                                onClick = { if (!state.isBusy) onRemovePickedPdf(pdf.uriString) },
                                label = {
                                    Text(
                                        text = "${pdf.displayName}$sizeLabel",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove ${pdf.displayName}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = onPickPdfFiles,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_single_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NoteAdd,
                        contentDescription = strings.pdfAddSingleFile
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pdfAddSingleFile)
                }
            }
        }

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.pdfRecursive,
                    enabled = !state.isBusy,
                    testTag = "pdf_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.pdfAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "pdf_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it) }
                )
            }
        }

        Button(
            onClick = onMergePdfs,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("pdf_merge_button")
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.pdfMergeBtn)
        }

        FilledTonalButton(
            onClick = onExtractTxt,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("pdf_extract_txt_button")
        ) {
            Icon(Icons.Filled.Description, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.pdfToTxtBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/RulesScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import com.example.engine.QuickFolderTarget
import com.example.model.RuleType
import com.example.model.UnmatchedPolicy
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickGallery: () -> Unit,
    onPickFiles: () -> Unit,
    onRemovePickedFile: (String) -> Unit,
    onClearPickedFiles: () -> Unit,
    onAddRule: (RuleType, String, String) -> Unit,
    onRemoveRule: (String) -> Unit,
    onMoveRule: (Int, Int) -> Unit,
    onClearRules: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?, UnmatchedPolicy?) -> Unit,
    onStartRulesSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedType by remember { mutableStateOf(RuleType.FILENAME_KEYWORDS) }
    var valuesInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.rulesDesc)

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue,
            showFilePickers = true,
            pickedFiles = state.pickedFiles,
            onPickPhotos = onPickPhotos,
            onPickGallery = onPickGallery,
            onPickFiles = onPickFiles,
            onRemovePickedFile = onRemovePickedFile,
            onClearPickedFiles = onClearPickedFiles
        )

        // Rule Builder Card
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.ruleTypeLabel,
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RuleType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    text = strings.ruleTypeNames[type] ?: type.jsonKey,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("rule_type_${type.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = valuesInput,
                    onValueChange = { valuesInput = it },
                    label = { Text(strings.ruleValuesLabel) },
                    placeholder = { Text(strings.ruleHints[selectedType] ?: "") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_values_input")
                )

                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { targetInput = it },
                    label = { Text(strings.ruleTargetLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_target_input")
                )

                Button(
                    onClick = {
                        if (valuesInput.isNotBlank() && targetInput.isNotBlank()) {
                            onAddRule(selectedType, valuesInput, targetInput)
                            valuesInput = ""
                            targetInput = ""
                        }
                    },
                    enabled = !state.isBusy && valuesInput.isNotBlank() && targetInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_rule_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addRuleBtn)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addRuleBtn)
                }
            }
        }

        // Rules Priority List & JSON Preset Toolbar
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.rulesListTitle,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.width(8.dp))
                        Badge { Text("${state.rules.size}") }
                    }
                    if (state.rules.isNotEmpty()) {
                        TextButton(
                            onClick = onClearRules,
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("clear_rules_button")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.clearRulesBtn)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportJson,
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("import_rules_json_button")
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importJsonBtn)
                    }
                    OutlinedButton(
                        onClick = onExportJson,
                        enabled = !state.isBusy && state.rules.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_rules_json_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportJsonBtn)
                    }
                }

                if (state.rules.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.rulesEmptyTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    state.rules.forEachIndexed { idx, rule ->
                        ElevatedCard(
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${strings.ruleTypeNames[rule.type] ?: rule.type.jsonKey} → ${rule.targetFolder}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = rule.rawValue,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveRule(idx, -1) },
                                    enabled = !state.isBusy && idx > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up")
                                }
                                IconButton(
                                    onClick = { onMoveRule(idx, 1) },
                                    enabled = !state.isBusy && idx < state.rules.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down")
                                }
                                IconButton(
                                    onClick = { onRemoveRule(rule.id) },
                                    enabled = !state.isBusy
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete Rule",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Options & Unmatched Policy
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.rulesRecursive,
                    enabled = !state.isBusy,
                    testTag = "rules_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.rulesAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "rules_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it, null) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = strings.unmatchedLabel,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
                UnmatchedPolicy.entries.forEach { policy ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        RadioButton(
                            selected = state.rulesUnmatchedPolicy == policy,
                            onClick = { if (!state.isBusy) onUpdateOptions(null, null, policy) },
                            enabled = !state.isBusy
                        )
                        Text(
                            text = strings.unmatchedNames[policy] ?: policy.name,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        Button(
            onClick = onStartRulesSort,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_rules_sort_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.rulesRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/SortScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SortScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickGallery: () -> Unit,
    onPickFiles: () -> Unit,
    onRemovePickedFile: (String) -> Unit,
    onClearPickedFiles: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?) -> Unit,
    onStartSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ModuleDescriptionBanner(description = strings.sortDesc)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = {},
                label = { Text("Legal_and_IDs", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {},
                label = { Text("Media_and_Scans", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.PermMedia, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {},
                label = { Text("General_Files", style = MaterialTheme.typography.labelMedium) },
                leadingIcon = { Icon(Icons.Filled.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue,
            showFilePickers = true,
            pickedFiles = state.pickedFiles,
            onPickPhotos = onPickPhotos,
            onPickGallery = onPickGallery,
            onPickFiles = onPickFiles,
            onRemovePickedFile = onRemovePickedFile,
            onClearPickedFiles = onClearPickedFiles
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.sortSubfoldersDesc,
                    checked = state.sortRecursive,
                    enabled = !state.isBusy,
                    testTag = "sort_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.sortAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "sort_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it) }
                )
            }
        }

        Button(
            onClick = onStartSort,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_sort_button")
        ) {
            Icon(Icons.Filled.AutoAwesomeMotion, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.sortRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/screens/DedupScreen.kt\n========================================
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.model.DedupMode
import com.example.model.ImageSimilarityThreshold
import com.example.ui.FileCraftUiState
import com.example.ui.components.ModuleDescriptionBanner
import com.example.ui.components.MultiFolderPickerCard
import com.example.ui.components.OptionSwitchRow
import com.example.ui.strings.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DedupScreen(
    state: FileCraftUiState,
    strings: AppStrings,
    onSelectMode: (DedupMode) -> Unit,
    onSelectThreshold: (ImageSimilarityThreshold) -> Unit,
    onAddFolder: () -> Unit,
    onAddQuickFolder: (QuickFolderTarget) -> Unit,
    onAddAllFoldersSeq: () -> Unit,
    autoContinuePicking: Boolean,
    onToggleAutoContinue: (Boolean) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickGallery: () -> Unit,
    onPickFiles: () -> Unit,
    onRemovePickedFile: (String) -> Unit,
    onClearPickedFiles: () -> Unit,
    onUpdateOptions: (Boolean?, Boolean?, Boolean?) -> Unit,
    onStartDedup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSimilarMode = state.dedupMode == DedupMode.SIMILAR_IMAGES
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DedupMode.entries.forEach { mode ->
                        val icon = if (mode == DedupMode.EXACT_CONTENT) {
                            Icons.Filled.ContentCopy
                        } else {
                            Icons.Filled.Compare
                        }
                        FilterChip(
                            selected = state.dedupMode == mode,
                            onClick = { if (!state.isBusy) onSelectMode(mode) },
                            enabled = !state.isBusy,
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    text = strings.dedupModeNames[mode] ?: mode.name,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("dedup_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                if (isSimilarMode) {
                    Text(
                        text = strings.similarityThresholdLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ImageSimilarityThreshold.entries.forEach { threshold ->
                            FilterChip(
                                selected = state.similarityThreshold == threshold,
                                onClick = { if (!state.isBusy) onSelectThreshold(threshold) },
                                enabled = !state.isBusy,
                                label = {
                                    Text(
                                        text = strings.similarityThresholdNames[threshold] ?: "${threshold.minPercent}%+",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("similarity_threshold_${threshold.minPercent}")
                            )
                        }
                    }
                }
            }
        }

        ModuleDescriptionBanner(
            description = if (isSimilarMode) strings.dedupSimilarImagesDesc else strings.dedupDesc
        )

        MultiFolderPickerCard(
            folders = state.folders,
            strings = strings,
            isBusy = state.isBusy,
            onAddFolderClick = onAddFolder,
            onRemoveFolder = onRemoveFolder,
            onClearFolders = onClearFolders,
            onAddQuickFolder = onAddQuickFolder,
            onAddAllFoldersSeq = onAddAllFoldersSeq,
            autoContinuePicking = autoContinuePicking,
            onToggleAutoContinue = onToggleAutoContinue,
            showFilePickers = true,
            pickedFiles = state.pickedFiles,
            onPickPhotos = onPickPhotos,
            onPickGallery = onPickGallery,
            onPickFiles = onPickFiles,
            onRemovePickedFile = onRemovePickedFile,
            onClearPickedFiles = onClearPickedFiles
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                OptionSwitchRow(
                    label = strings.includeSubfolders,
                    checked = state.dedupRecursive,
                    enabled = !state.isBusy,
                    testTag = "dedup_recursive_switch",
                    onCheckedChange = { onUpdateOptions(it, null, null) }
                )
                OptionSwitchRow(
                    label = strings.autoCleanEmpty,
                    checked = state.dedupAutoEmpty,
                    enabled = !state.isBusy,
                    testTag = "dedup_auto_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, it, null) }
                )
                OptionSwitchRow(
                    label = strings.cleanEmptyOnStop,
                    checked = state.dedupEmptyOnStop,
                    enabled = !state.isBusy,
                    testTag = "dedup_stop_empty_switch",
                    onCheckedChange = { onUpdateOptions(null, null, it) }
                )
            }
        }

        Button(
            onClick = onStartDedup,
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("start_dedup_button")
        ) {
            Icon(
                imageVector = if (isSimilarMode) Icons.Filled.Compare else Icons.Filled.CleaningServices,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isSimilarMode) strings.similarImagesRunBtn else strings.dedupRunBtn)
        }

        Spacer(Modifier.height(16.dp))
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/FileCraftViewModel.kt\n========================================
package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.engine.FileCraftEngine
import com.example.model.AppLanguage
import com.example.model.DedupMode
import com.example.model.DryRunAction
import com.example.model.DryRunActionType
import com.example.model.DryRunPlan
import com.example.model.FolderEntry
import com.example.model.ImageSimilarityThreshold
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.PdfExtractResult
import com.example.model.PickedPdfFile
import com.example.model.PickedSourceFile
import com.example.model.RuleType
import com.example.model.SimilarImageGroup
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.UnmatchedPolicy
import com.example.model.WorkspaceTab
import com.example.model.rulesFromJson
import com.example.model.rulesToJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class FileCraftUiState(
    val language: AppLanguage = AppLanguage.ARABIC,
    val selectedTab: WorkspaceTab = WorkspaceTab.DEDUP,
    val dryRunEnabled: Boolean = true,
    val folders: List<FolderEntry> = emptyList(),
    val pickedFiles: List<PickedSourceFile> = emptyList(),
    val isBusy: Boolean = false,
    val progress: Float? = null,
    val progressLabel: String = "",
    val logs: List<LogEntry> = emptyList(),
    val dryRunPlan: DryRunPlan? = null,
    val undoBatches: List<UndoBatch> = emptyList(),
    val snackbarMessage: String? = null,

    // Tab 1: Dedup options & Similar Images
    val dedupMode: DedupMode = DedupMode.EXACT_CONTENT,
    val similarityThreshold: ImageSimilarityThreshold = ImageSimilarityThreshold.HIGH_95,
    val dedupRecursive: Boolean = true,
    val dedupAutoEmpty: Boolean = true,
    val dedupEmptyOnStop: Boolean = false,
    val similarImageGroups: List<SimilarImageGroup> = emptyList(),

    // Tab 2: Sort options
    val sortRecursive: Boolean = true,
    val sortAutoEmpty: Boolean = true,

    // Tab 3: PDF options & Individual PDFs
    val pickedPdfFiles: List<PickedPdfFile> = emptyList(),
    val pdfRecursive: Boolean = true,
    val pdfAutoEmpty: Boolean = true,
    val pdfExtractResults: List<PdfExtractResult> = emptyList(),
    val pendingMergedPdfSaveName: String? = null,

    // Tab 4: Cleanup options
    val cleanupAutoEmpty: Boolean = true,

    // Tab 5: Custom Rules
    val rules: List<SortingRule> = emptyList(),
    val rulesRecursive: Boolean = true,
    val rulesAutoEmpty: Boolean = true,
    val rulesUnmatchedPolicy: UnmatchedPolicy = UnmatchedPolicy.KEEP_IN_PLACE,
    val installDeviceId: String = ""
)

class FileCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = FileCraftEngine(application.applicationContext)
    private val prefs = PreferencesRepository(application.applicationContext)
    private val stopFlag = AtomicBoolean(false)
    private var activeJob: Job? = null
    private var cleanEmptyAfterStopPending = false
    private var pendingMergedPdfTempFile: File? = null

    private val _uiState = MutableStateFlow(FileCraftUiState())
    val uiState: StateFlow<FileCraftUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val lang = prefs.languageFlow.first()
            val dryRun = prefs.dryRunFlow.first()
            val savedRules = prefs.rulesFlow.first()
            val savedUris = prefs.folderUrisFlow.first()
            val savedUndo = prefs.undoBatchesFlow.first()
            val deviceId = prefs.getOrCreateDeviceId()

            val persistedSet = application.contentResolver.persistedUriPermissions
                .filter { it.isReadPermission && it.isWritePermission }
                .map { it.uri.toString() }
                .toSet()

            val validFolders = savedUris.filter { persistedSet.contains(it) }.map { uriStr ->
                val uri = Uri.parse(uriStr)
                FolderEntry(
                    uriString = uriStr,
                    displayName = engine.saf.getTreeDisplayName(uri),
                    hasPermission = true
                )
            }

            _uiState.update {
                it.copy(
                    language = lang,
                    dryRunEnabled = dryRun,
                    rules = savedRules,
                    folders = validFolders,
                    undoBatches = savedUndo,
                    installDeviceId = deviceId
                )
            }
        }
    }

    private fun timeNow(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    fun appendLog(level: LogLevel, message: String) {
        val prefix = message.substringBefore("]", "").let {
            if (message.startsWith("[") && it.isNotEmpty()) "$it]" else "[•]"
        }
        val entry = LogEntry(
            timestamp = timeNow(),
            prefix = prefix,
            message = message,
            level = level
        )
        _uiState.update { state ->
            val updated = (state.logs + entry).takeLast(400)
            state.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun selectTab(tab: WorkspaceTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch { prefs.setLanguage(next) }
    }

    fun toggleDryRun(enabled: Boolean) {
        _uiState.update { it.copy(dryRunEnabled = enabled) }
        viewModelScope.launch { prefs.setDryRunEnabled(enabled) }
    }

    fun addSafFolder(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            resolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Some providers grant transient permission without persistable flag
        }

        val uriStr = uri.toString()
        if (_uiState.value.folders.any { it.uriString == uriStr }) {
            appendLog(LogLevel.WARN, "[!] المجلد موجود بالفعل في القائمة.")
            return
        }
        val entry = FolderEntry(
            uriString = uriStr,
            displayName = engine.saf.getTreeDisplayName(uri),
            hasPermission = true
        )
        val updated = _uiState.value.folders + entry
        _uiState.update { it.copy(folders = updated) }
        appendLog(LogLevel.INFO, "[+] تمت إضافة المجلد: ${entry.displayName}")
        viewModelScope.launch { prefs.saveFolderUris(updated.map { it.uriString }) }
    }

    fun removeFolder(uriString: String) {
        val updated = _uiState.value.folders.filterNot { it.uriString == uriString }
        _uiState.update { it.copy(folders = updated) }
        viewModelScope.launch { prefs.saveFolderUris(updated.map { it.uriString }) }
    }

    fun clearFolders() {
        _uiState.update { it.copy(folders = emptyList()) }
        viewModelScope.launch { prefs.saveFolderUris(emptyList()) }
    }

    fun addPickedSourceUris(uris: List<Uri>, isPhotoPicker: Boolean) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        val current = _uiState.value.pickedFiles.toMutableList()
        var addedCount = 0
        for (uri in uris) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    if (!isPhotoPicker) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
                resolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
            }
            val uriStr = uri.toString()
            if (current.any { it.uriString == uriStr }) continue
            val (name, size, mime) = engine.saf.getSingleDocumentMetaWithMime(uri)
            current.add(
                PickedSourceFile(
                    uriString = uriStr,
                    displayName = name,
                    sizeBytes = size,
                    mimeType = if (isPhotoPicker && mime.isBlank()) "image/*" else mime,
                    isPhotoPicker = isPhotoPicker
                )
            )
            addedCount++
        }
        if (addedCount > 0) {
            _uiState.update { it.copy(pickedFiles = current) }
            val label = if (isPhotoPicker) "صورة" else "ملف"
            appendLog(LogLevel.INFO, "[+] تمت إضافة $addedCount $label للتحديد (الإجمالي: ${current.size}).")
        }
    }

    fun removePickedSourceFile(uriString: String) {
        _uiState.update { state ->
            state.copy(pickedFiles = state.pickedFiles.filterNot { it.uriString == uriString })
        }
    }

    fun clearPickedSourceFiles() {
        _uiState.update { it.copy(pickedFiles = emptyList()) }
    }

    fun addPickedPdfUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        val current = _uiState.value.pickedPdfFiles.toMutableList()
        var addedCount = 0
        for (uri in uris) {
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            val uriStr = uri.toString()
            if (current.any { it.uriString == uriStr }) {
                appendLog(LogLevel.WARN, "[!] ملف PDF موجود بالفعل في القائمة.")
                continue
            }
            val (name, size) = engine.saf.getSingleDocumentMeta(uri)
            current.add(PickedPdfFile(uriString = uriStr, displayName = name, sizeBytes = size))
            addedCount++
            appendLog(LogLevel.INFO, "[+] تمت إضافة ملف PDF: $name")
        }
        if (addedCount > 0) {
            _uiState.update { it.copy(pickedPdfFiles = current) }
        }
    }

    fun removePickedPdf(uriString: String) {
        _uiState.update { state ->
            state.copy(pickedPdfFiles = state.pickedPdfFiles.filterNot { it.uriString == uriString })
        }
    }

    fun clearPickedPdfs() {
        _uiState.update { it.copy(pickedPdfFiles = emptyList()) }
    }

    fun updateDedupMode(mode: DedupMode) {
        _uiState.update { it.copy(dedupMode = mode) }
    }

    fun updateSimilarityThreshold(threshold: ImageSimilarityThreshold) {
        _uiState.update { it.copy(similarityThreshold = threshold) }
    }

    fun updateDedupOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null, emptyOnStop: Boolean? = null) {
        _uiState.update {
            it.copy(
                dedupRecursive = recursive ?: it.dedupRecursive,
                dedupAutoEmpty = autoEmpty ?: it.dedupAutoEmpty,
                dedupEmptyOnStop = emptyOnStop ?: it.dedupEmptyOnStop
            )
        }
    }

    fun updateSortOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null) {
        _uiState.update {
            it.copy(
                sortRecursive = recursive ?: it.sortRecursive,
                sortAutoEmpty = autoEmpty ?: it.sortAutoEmpty
            )
        }
    }

    fun updatePdfOptions(recursive: Boolean? = null, autoEmpty: Boolean? = null) {
        _uiState.update {
            it.copy(
                pdfRecursive = recursive ?: it.pdfRecursive,
                pdfAutoEmpty = autoEmpty ?: it.pdfAutoEmpty
            )
        }
    }

    fun updateCleanupOptions(autoEmpty: Boolean) {
        _uiState.update { it.copy(cleanupAutoEmpty = autoEmpty) }
    }

    fun updateRulesOptions(
        recursive: Boolean? = null,
        autoEmpty: Boolean? = null,
        unmatchedPolicy: UnmatchedPolicy? = null
    ) {
        _uiState.update {
            it.copy(
                rulesRecursive = recursive ?: it.rulesRecursive,
                rulesAutoEmpty = autoEmpty ?: it.rulesAutoEmpty,
                rulesUnmatchedPolicy = unmatchedPolicy ?: it.rulesUnmatchedPolicy
            )
        }
    }

    fun addRule(type: RuleType, rawValue: String, targetFolder: String) {
        val cleanVal = rawValue.trim()
        val cleanTarget = targetFolder.trim()
        if (cleanVal.isEmpty() || cleanTarget.isEmpty()) return
        val newRule = SortingRule(type = type, rawValue = cleanVal, targetFolder = cleanTarget)
        val updated = _uiState.value.rules + newRule
        _uiState.update { it.copy(rules = updated) }
        appendLog(LogLevel.INFO, "[+] تمت إضافة قاعدة: ${type.jsonKey} -> $cleanTarget")
        viewModelScope.launch { prefs.saveRules(updated) }
    }

    fun removeRule(ruleId: String) {
        val updated = _uiState.value.rules.filterNot { it.id == ruleId }
        _uiState.update { it.copy(rules = updated) }
        viewModelScope.launch { prefs.saveRules(updated) }
    }

    fun moveRule(index: Int, offset: Int) {
        val list = _uiState.value.rules.toMutableList()
        val newIndex = index + offset
        if (index !in list.indices || newIndex !in list.indices) return
        val item = list.removeAt(index)
        list.add(newIndex, item)
        _uiState.update { it.copy(rules = list) }
        viewModelScope.launch { prefs.saveRules(list) }
    }

    fun clearRules() {
        _uiState.update { it.copy(rules = emptyList()) }
        viewModelScope.launch { prefs.saveRules(emptyList()) }
    }

    fun replaceRulesFromCloud(cloudRules: List<SortingRule>, syncedMsg: String) {
        _uiState.update { it.copy(rules = cloudRules, snackbarMessage = syncedMsg) }
        viewModelScope.launch { prefs.saveRules(cloudRules) }
    }

    fun exportRulesToUri(uri: Uri) {
        val rules = _uiState.value.rules
        if (rules.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "لا توجد قواعد لحفظها / No rules to export") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(rulesToJson(rules).toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                appendLog(LogLevel.SUCCESS, "[✓] تم حفظ ${rules.size} قاعدة بصيغة JSON.")
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ القواعد: ${e.message}")
            }
        }
    }

    fun importRulesFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonText = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: ""
                val imported = rulesFromJson(jsonText)
                val updated = _uiState.value.rules + imported
                _uiState.update { it.copy(rules = updated) }
                prefs.saveRules(updated)
                appendLog(LogLevel.SUCCESS, "[✓] تم استيراد ${imported.size} قاعدة بنجاح.")
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] تعذر استيراد القواعد: ${e.message}")
            }
        }
    }

    fun requestStop() {
        stopFlag.set(true)
        appendLog(LogLevel.WARN, "[⏹] تم طلب الإيقاف... سيتم إنهاء العملية الحالية بأمان.")
        if (cleanEmptyAfterStopPending) {
            val uris = _uiState.value.folders.map { Uri.parse(it.uriString) }
            viewModelScope.launch(Dispatchers.IO) {
                var removed = 0
                uris.forEach { removed += engine.saf.deleteEmptySubdirectories(it, emptySet()) { false } }
                if (removed > 0) {
                    appendLog(LogLevel.INFO, "[🧹] بعد الإيقاف: تم حذف $removed مجلد فارغ.")
                }
                cleanEmptyAfterStopPending = false
            }
        }
    }

    fun resetOperation() {
        if (_uiState.value.isBusy && !stopFlag.get()) {
            appendLog(LogLevel.WARN, "[!] توجد عملية جارية. اضغط إيقاف أولاً.")
            return
        }
        stopFlag.set(false)
        cleanEmptyAfterStopPending = false
        _uiState.update { it.copy(progress = null, progressLabel = "") }
        appendLog(LogLevel.INFO, "[🔄] تمت إعادة التعيين. يمكنك بدء عملية جديدة.")
    }

    fun dismissDryRun() {
        _uiState.update { it.copy(dryRunPlan = null) }
    }

    private fun requireFolders(): List<Uri>? {
        val folders = _uiState.value.folders
        if (folders.isEmpty()) {
            appendLog(LogLevel.ERROR, "[-] يرجى إضافة مجلد واحد صالح على الأقل.")
            _uiState.update { it.copy(snackbarMessage = "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder") }
            return null
        }
        return folders.map { Uri.parse(it.uriString) }
    }

    private fun launchJob(block: suspend () -> Unit) {
        if (_uiState.value.isBusy) {
            appendLog(LogLevel.WARN, "[!] توجد عملية جارية بالفعل.")
            return
        }
        stopFlag.set(false)
        activeJob = viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, progress = null, progressLabel = "") }
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                appendLog(LogLevel.ERROR, "[!] خطأ غير متوقع: ${e.message}")
            } finally {
                if (stopFlag.get()) {
                    appendLog(LogLevel.WARN, "[⏹] تم إيقاف العملية.")
                }
                _uiState.update { it.copy(isBusy = false, progress = null, progressLabel = "") }
            }
        }
    }

    private fun recordUndoBatch(batch: UndoBatch?) {
        if (batch == null) return
        val updated = listOf(batch) + _uiState.value.undoBatches
        _uiState.update { it.copy(undoBatches = updated.take(15)) }
        viewModelScope.launch { prefs.saveUndoBatches(updated.take(15)) }
    }

    // =========================================================================
    // PIPELINE TRIGGERS
    // =========================================================================

    fun startDedup() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        val picked = state.pickedFiles
        if (roots.isEmpty() && picked.size < 2) {
            val msg = if (picked.size == 1) {
                "أضف مجلداً أو اختر ملفين/صورتين على الأقل للمقارنة / Add a folder or pick at least 2 files/photos"
            } else {
                "يرجى إضافة مجلد أو اختيار صور/ملفات أولاً / Add a folder or pick photos/files first"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        cleanEmptyAfterStopPending = state.dedupEmptyOnStop
        if (state.dedupMode == DedupMode.SIMILAR_IMAGES) {
            launchJob {
                val groups = engine.scanSimilarImagesPlan(
                    rootUris = roots,
                    pickedFiles = picked,
                    recursive = state.dedupRecursive,
                    threshold = state.similarityThreshold,
                    isCancelled = { stopFlag.get() },
                    onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                    onLog = ::appendLog
                )
                if (stopFlag.get()) return@launchJob
                if (groups.isNotEmpty()) {
                    _uiState.update { it.copy(similarImageGroups = groups) }
                }
            }
            return
        }

        launchJob {
            val (dups, reclaimBytes) = engine.scanDuplicatesPlan(
                rootUris = roots,
                pickedFiles = picked,
                recursive = state.dedupRecursive,
                isCancelled = { stopFlag.get() },
                onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                onLog = ::appendLog
            )
            if (stopFlag.get()) return@launchJob
            if (dups.isEmpty()) {
                appendLog(LogLevel.SUCCESS, "[✓] لا توجد ملفات مكررة.")
                return@launchJob
            }

            if (state.dryRunEnabled) {
                val mb = reclaimBytes / (1024.0 * 1024.0)
                val actions = dups.map {
                    DryRunAction(
                        type = DryRunActionType.DELETE_DUPLICATE,
                        fileName = it.name,
                        detail = it.relativePath,
                        sizeBytes = it.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة حذف التكرارات (${dups.size})",
                            summary = "سيتم حذف ${dups.size} ملف مكرر وتوفير ${String.format(Locale.US, "%.2f", mb)} MB.",
                            actions = actions,
                            estimatedReclaimBytes = reclaimBytes,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    engine.executeDeduplication(roots, dups, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
                                }
                            }
                        )
                    )
                }
            } else {
                engine.executeDeduplication(roots, dups, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
            }
        }
    }

    fun toggleSimilarImageSelection(groupId: String, documentId: String) {
        _uiState.update { state ->
            val updatedGroups = state.similarImageGroups.map { group ->
                if (group.groupId != groupId) group
                else group.copy(
                    items = group.items.map { candidate ->
                        if (candidate.file.documentId == documentId) {
                            candidate.copy(selectedForDeletion = !candidate.selectedForDeletion)
                        } else {
                            candidate
                        }
                    }
                )
            }
            state.copy(similarImageGroups = updatedGroups)
        }
    }

    fun dismissSimilarImageReview() {
        _uiState.update { it.copy(similarImageGroups = emptyList()) }
    }

    fun confirmSimilarImageDeletion() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        val selected = state.similarImageGroups
            .flatMap { it.items }
            .filter { it.selectedForDeletion }
            .map { it.file }
        if (selected.isEmpty()) {
            dismissSimilarImageReview()
            return
        }
        dismissSimilarImageReview()
        val reclaimBytes = selected.sumOf { it.sizeBytes }
        if (state.dryRunEnabled) {
            val mb = reclaimBytes / (1024.0 * 1024.0)
            val actions = selected.map {
                DryRunAction(
                    type = DryRunActionType.DELETE_DUPLICATE,
                    fileName = it.name,
                    detail = it.relativePath,
                    sizeBytes = it.sizeBytes
                )
            }
            _uiState.update {
                it.copy(
                    dryRunPlan = DryRunPlan(
                        title = "معاينة حذف الصور المتطابقة (${selected.size})",
                        summary = "سيتم حذف ${selected.size} صورة متكررة وتوفير ${String.format(Locale.US, "%.2f", mb)} MB.",
                        actions = actions,
                        estimatedReclaimBytes = reclaimBytes,
                        executeAction = {
                            dismissDryRun()
                            launchJob {
                                engine.executeDeduplication(roots, selected, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
                            }
                        }
                    )
                )
            }
        } else {
            launchJob {
                engine.executeDeduplication(roots, selected, state.dedupAutoEmpty, { stopFlag.get() }, ::appendLog)
            }
        }
    }

    suspend fun loadThumbnailBitmap(treeUriString: String, documentId: String): Bitmap? =
        withContext(Dispatchers.IO) {
            if (treeUriString.isBlank()) {
                engine.saf.loadThumbnailBitmapDirect(Uri.parse(documentId), maxSizePx = 220)
            } else {
                engine.saf.loadThumbnailBitmap(Uri.parse(treeUriString), documentId, maxSizePx = 220)
            }
        }

    fun startSmartSort() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (roots.isEmpty()) {
            val msg = if (state.pickedFiles.isNotEmpty()) {
                "يرجى إضافة مجلد هدف واحد لحفظ الملفات المفرزة داخله / Add a destination folder for sorted files"
            } else {
                "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        launchJob {
            val planned = engine.planSmartSort(roots, state.pickedFiles, state.sortRecursive, { stopFlag.get() }, ::appendLog)
            if (stopFlag.get()) return@launchJob
            if (planned.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد ملفات جديدة للفرز.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = planned.map { (file, folder) ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = file.name,
                        detail = "-> $folder",
                        sizeBytes = file.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة الفرز الذكي (${planned.size} ملف)",
                            summary = "سيتم تصنيف ${planned.size} ملف إلى Legal_and_IDs و Media_and_Scans و General_Files.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeMovesWithUndo("الفرز الذكي", roots, planned, state.sortAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeMovesWithUndo("الفرز الذكي", roots, planned, state.sortAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun startPdfMerge() {
        val state = _uiState.value
        val picked = state.pickedPdfFiles
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (picked.size < 2 && roots.isEmpty()) {
            val msg = if (picked.size == 1) {
                "يرجى إضافة ملف PDF ثانٍ للدمج أو إضافة مجلد / Pick at least 2 PDFs or add a folder"
            } else {
                "يرجى إضافة مجلد أو ملفَي PDF على الأقل / Add a folder or at least 2 PDF files"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }

        launchJob {
            val groups = if (roots.isNotEmpty()) {
                engine.planPdfMerge(roots, state.pdfRecursive) { stopFlag.get() }
            } else emptyList()

            if (stopFlag.get()) return@launchJob

            val hasPickedMerge = picked.size >= 2
            if (!hasPickedMerge && groups.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد مجلدات تحتوي على أكثر من ملف PDF للدمج.")
                return@launchJob
            }

            val runMerge: suspend () -> Unit = {
                if (groups.isNotEmpty()) {
                    engine.executePdfMerge(roots, groups, state.pdfAutoEmpty, { stopFlag.get() }, ::appendLog)
                }
                if (hasPickedMerge && !stopFlag.get()) {
                    val tempFile = engine.mergePickedPdfsToTemp(picked, { stopFlag.get() }, ::appendLog)
                    if (tempFile != null) {
                        pendingMergedPdfTempFile?.delete()
                        pendingMergedPdfTempFile = tempFile
                        _uiState.update { it.copy(pendingMergedPdfSaveName = "TidyBoxHub_مدمج.pdf") }
                    }
                }
            }

            if (state.dryRunEnabled) {
                val actions = buildList {
                    groups.forEach { (_, dir, pdfs) ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.MERGE_PDF,
                                fileName = "${dir.name}_مدمج.pdf",
                                detail = "دمج ${pdfs.size} ملف PDF في ${dir.relativePath}"
                            )
                        )
                    }
                    if (hasPickedMerge) {
                        add(
                            DryRunAction(
                                type = DryRunActionType.MERGE_PDF,
                                fileName = "TidyBoxHub_مدمج.pdf",
                                detail = "دمج ${picked.size} ملف PDF محدد فرديًا"
                            )
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة دمج PDF (${actions.size})",
                            summary = "سيتم إنشاء ${actions.size} ملف PDF مدمج محليًا.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob { runMerge() }
                            }
                        )
                    )
                }
            } else {
                runMerge()
            }
        }
    }

    fun startPdfToTxt() {
        val state = _uiState.value
        val picked = state.pickedPdfFiles
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (picked.isEmpty() && roots.isEmpty()) {
            val msg = "يرجى إضافة ملف PDF واحد أو مجلد على الأقل / Pick a PDF file or add a folder"
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }

        launchJob {
            val folderPdfs = if (roots.isNotEmpty()) {
                engine.planPdfToTxt(roots, state.pdfRecursive) { stopFlag.get() }
            } else emptyList()

            if (stopFlag.get()) return@launchJob
            if (picked.isEmpty() && folderPdfs.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لم يتم العثور على ملفات PDF.")
                return@launchJob
            }

            val runExtract: suspend () -> Unit = {
                if (folderPdfs.isNotEmpty()) {
                    engine.executePdfToTxt(roots, folderPdfs, state.pdfAutoEmpty, { stopFlag.get() }, ::appendLog)
                }
                if (picked.isNotEmpty() && !stopFlag.get()) {
                    val extracted = engine.extractSinglePickedPdfs(
                        pickedPdfs = picked,
                        isCancelled = { stopFlag.get() },
                        onProgress = { p, lbl -> _uiState.update { it.copy(progress = p, progressLabel = lbl) } },
                        onLog = ::appendLog
                    )
                    if (extracted.isNotEmpty()) {
                        _uiState.update { it.copy(pdfExtractResults = extracted) }
                    }
                }
            }

            if (state.dryRunEnabled) {
                val actions = buildList {
                    picked.forEach { p ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.EXTRACT_TXT,
                                fileName = p.displayName.substringBeforeLast('.') + ".txt",
                                detail = "استخراج نص من ملف محدد: ${p.displayName}",
                                sizeBytes = p.sizeBytes
                            )
                        )
                    }
                    folderPdfs.forEach { pdf ->
                        add(
                            DryRunAction(
                                type = DryRunActionType.EXTRACT_TXT,
                                fileName = pdf.name.substringBeforeLast('.') + ".txt",
                                detail = "استخراج نص من ${pdf.name}",
                                sizeBytes = pdf.sizeBytes
                            )
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة استخراج النصوص (${actions.size} ملف)",
                            summary = "سيتم استخراج النصوص من ${actions.size} ملف PDF بصيغة UTF-8.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob { runExtract() }
                            }
                        )
                    )
                }
            } else {
                runExtract()
            }
        }
    }

    fun saveExtractedTxtToUri(result: PdfExtractResult, destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = engine.writeTextToUri(result.text, destUri)
            if (ok) {
                appendLog(LogLevel.SUCCESS, "[✓] تم حفظ الملف النصي: ${result.suggestedTxtName}")
                _uiState.update { it.copy(snackbarMessage = "تم حفظ ${result.suggestedTxtName}") }
            } else {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ: ${result.suggestedTxtName}")
            }
        }
    }

    fun saveAllExtractedTxtToFolder(treeUri: Uri) {
        val results = _uiState.value.pdfExtractResults
        if (results.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val saved = engine.writeExtractedResultsToFolder(results, treeUri, ::appendLog)
            _uiState.update { it.copy(snackbarMessage = "تم حفظ $saved/${results.size} ملف TXT") }
        }
    }

    fun dismissPdfExtractResults() {
        _uiState.update { it.copy(pdfExtractResults = emptyList()) }
    }

    fun saveMergedPdfToUri(destUri: Uri) {
        val tempFile = pendingMergedPdfTempFile
        pendingMergedPdfTempFile = null
        _uiState.update { it.copy(pendingMergedPdfSaveName = null) }
        if (tempFile == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = engine.writeTempFileToUri(tempFile, destUri)
            if (ok) {
                appendLog(LogLevel.SUCCESS, "[🎉] تم حفظ ملف PDF المدمج بنجاح.")
                _uiState.update { it.copy(snackbarMessage = "تم حفظ ملف PDF المدمج") }
            } else {
                appendLog(LogLevel.ERROR, "[!] تعذر حفظ ملف PDF المدمج.")
            }
        }
    }

    fun cancelPendingMergedPdf() {
        pendingMergedPdfTempFile?.delete()
        pendingMergedPdfTempFile = null
        _uiState.update { it.copy(pendingMergedPdfSaveName = null) }
    }

    fun showCopiedMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun startFlatten() {
        val roots = requireFolders() ?: return
        val state = _uiState.value
        launchJob {
            val files = engine.planFlatten(roots) { stopFlag.get() }
            if (stopFlag.get()) return@launchJob
            if (files.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لا توجد ملفات متداخلة للتسطيح.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = files.map { f ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = f.name,
                        detail = "سحب من ${f.relativePath} إلى الجذر",
                        sizeBytes = f.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة تسطيح المجلدات (${files.size} ملف)",
                            summary = "سيتم نقل ${files.size} ملف من المجلدات الفرعية إلى المجلد الرئيسي.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeFlatten(roots, files, state.cleanupAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeFlatten(roots, files, state.cleanupAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun startCleanEmptyDirs() {
        val roots = requireFolders() ?: return
        launchJob {
            engine.executeCleanEmptyDirs(roots, { stopFlag.get() }, ::appendLog)
        }
    }

    fun startCustomRulesSort() {
        val state = _uiState.value
        val roots = state.folders.map { Uri.parse(it.uriString) }
        if (roots.isEmpty()) {
            val msg = if (state.pickedFiles.isNotEmpty()) {
                "يرجى إضافة مجلد هدف واحد لحفظ الملفات المفرزة داخله / Add a destination folder for sorted files"
            } else {
                "يرجى إضافة مجلد واحد على الأقل / Please add at least one folder"
            }
            appendLog(LogLevel.ERROR, "[-] $msg")
            _uiState.update { it.copy(snackbarMessage = msg) }
            return
        }
        if (state.rules.isEmpty()) {
            appendLog(LogLevel.ERROR, "[-] لا توجد قواعد. أضف قاعدة واحدة على الأقل قبل بدء الفرز.")
            _uiState.update { it.copy(snackbarMessage = "أضف قاعدة واحدة على الأقل / Add at least one rule") }
            return
        }
        launchJob {
            val planned = engine.planCustomRulesSort(
                rootUris = roots,
                pickedFiles = state.pickedFiles,
                rules = state.rules,
                recursive = state.rulesRecursive,
                unmatchedPolicy = state.rulesUnmatchedPolicy,
                isCancelled = { stopFlag.get() }
            )
            if (stopFlag.get()) return@launchJob
            if (planned.isEmpty()) {
                appendLog(LogLevel.INFO, "[✓] لم تطابق أي ملفات القواعد المحددة.")
                return@launchJob
            }
            if (state.dryRunEnabled) {
                val actions = planned.map { (file, folder) ->
                    DryRunAction(
                        type = DryRunActionType.MOVE_FILE,
                        fileName = file.name,
                        detail = "-> $folder",
                        sizeBytes = file.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        dryRunPlan = DryRunPlan(
                            title = "معاينة فرز القواعد (${planned.size} ملف)",
                            summary = "سيتم نقل ${planned.size} ملف وفق ${state.rules.size} قاعدة.",
                            actions = actions,
                            executeAction = {
                                dismissDryRun()
                                launchJob {
                                    val batch = engine.executeMovesWithUndo("فرز القواعد المخصصة", roots, planned, state.rulesAutoEmpty, { stopFlag.get() }, ::appendLog)
                                    recordUndoBatch(batch)
                                }
                            }
                        )
                    )
                }
            } else {
                val batch = engine.executeMovesWithUndo("فرز القواعد المخصصة", roots, planned, state.rulesAutoEmpty, { stopFlag.get() }, ::appendLog)
                recordUndoBatch(batch)
            }
        }
    }

    fun undoBatch(batch: UndoBatch) {
        launchJob {
            engine.executeUndoBatch(batch, { stopFlag.get() }, ::appendLog)
            val remaining = _uiState.value.undoBatches.filterNot { it.id == batch.id }
            _uiState.update { it.copy(undoBatches = remaining) }
            prefs.saveUndoBatches(remaining)
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/components/FeatureDialogs.kt\n========================================
package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PdfExtractResult
import com.example.model.SimilarImageGroup
import com.example.ui.strings.AppStrings
import java.util.Locale

@Composable
fun SimilarImagesReviewDialog(
    groups: List<SimilarImageGroup>,
    strings: AppStrings,
    loadThumbnail: suspend (String, String) -> Bitmap?,
    onToggleSelection: (groupId: String, documentId: String) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedCount = groups.sumOf { g -> g.items.count { it.selectedForDeletion } }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "${strings.similarImagesReviewTitle} (${groups.size})",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(groups, key = { it.groupId }) { group ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            group.items.forEach { candidate ->
                                val thumbBitmap by produceState<Bitmap?>(
                                    initialValue = null,
                                    key1 = candidate.file.documentId
                                ) {
                                    value = loadThumbnail(
                                        candidate.file.treeUriString,
                                        candidate.file.documentId
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onToggleSelection(group.groupId, candidate.file.documentId)
                                        }
                                        .padding(4.dp)
                                        .testTag("similar_image_row_${candidate.file.documentId}")
                                ) {
                                    Checkbox(
                                        checked = candidate.selectedForDeletion,
                                        onCheckedChange = {
                                            onToggleSelection(group.groupId, candidate.file.documentId)
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val bmp = thumbBitmap
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = candidate.file.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.file.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sizeKb = candidate.file.sizeBytes / 1024.0
                                        val sizeText = if (sizeKb >= 1024) {
                                            String.format(Locale.US, "%.1f MB", sizeKb / 1024.0)
                                        } else {
                                            String.format(Locale.US, "%.0f KB", sizeKb)
                                        }
                                        Text(
                                            text = "${candidate.width}×${candidate.height} • $sizeText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (candidate.isBestOriginal) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(
                                                            text = strings.similarImagesKeepBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                }
                                            } else {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = String.format(
                                                            Locale.US,
                                                            strings.similarImagesMatchFmt,
                                                            candidate.similarityPercent
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = selectedCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_similar_delete_button")
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(String.format(Locale.US, strings.similarImagesDeleteSelectedBtn, selectedCount))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_similar_review_button")
            ) {
                Text(strings.dryRunCancel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfExtractResultsSheet(
    results: List<PdfExtractResult>,
    strings: AppStrings,
    onCopyText: (String) -> Unit,
    onSaveSingleTxt: (PdfExtractResult) -> Unit,
    onSaveAllToFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.pdfExtractResultTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                if (results.size > 1) {
                    FilledTonalButton(
                        onClick = onSaveAllToFolder,
                        modifier = Modifier.testTag("pdf_save_all_txt_folder_button")
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pdfSaveAllToFolderBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                items(results, key = { it.sourceUriString }) { res ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = res.suggestedTxtName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${res.sourceName} • " +
                                    String.format(Locale.US, strings.pdfPagesCountFmt, res.pageCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp, max = 180.dp)
                            ) {
                                val scroll = rememberScrollState()
                                Text(
                                    text = if (res.text.isBlank()) strings.pdfNoTextWarning else res.text.take(4000),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (res.text.isBlank()) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier
                                        .verticalScroll(scroll)
                                        .padding(10.dp)
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onCopyText(res.text) },
                                    enabled = res.text.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_copy_text_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.pdfCopyTextBtn)
                                }
                                Button(
                                    onClick = { onSaveSingleTxt(res) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_save_single_txt_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.pdfSaveTxtBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/components/AccountSheet.kt\n========================================
package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccountUiState
import com.example.data.CloudSortingRule
import com.example.data.UserDevice
import com.example.data.UserProfile
import com.example.ui.strings.AppStrings

@Composable
fun AccountSheet(
    profileState: AccountUiState<UserProfile?>,
    devicesState: AccountUiState<List<UserDevice>>,
    cloudRulesState: AccountUiState<List<CloudSortingRule>>,
    isSyncing: Boolean,
    strings: AppStrings,
    onPushRules: () -> Unit,
    onPullRules: (List<CloudSortingRule>) -> Unit,
    onRemoveDevice: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.accountSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when (profileState) {
                    AccountUiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(strings.authCheckingAccount)
                        }
                    }
                    is AccountUiState.Error -> {
                        Text(
                            text = profileState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    is AccountUiState.Success -> {
                        val profile = profileState.data
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = profile?.displayName ?: "TidyBoxHub User",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(
                                            text = profile?.planTier ?: "FREE",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (!profile?.email.isNullOrBlank()) {
                                    Text(
                                        text = profile?.email.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = strings.planLabelFmt.format(profile?.planTier ?: "FREE"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Cloud Rules Sync Section
                Text(
                    text = strings.cloudSyncTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = strings.cloudSyncDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val cloudRules = (cloudRulesState as? AccountUiState.Success)?.data.orEmpty()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onPushRules,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("push_rules_cloud_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pushRulesBtn, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onPullRules(cloudRules) },
                        enabled = !isSyncing && cloudRules.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pull_rules_cloud_btn")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.pullRulesBtn} (${cloudRules.size})", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HorizontalDivider()

                // Linked Devices Section
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.devicesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                when (devicesState) {
                    AccountUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    is AccountUiState.Error -> Text(
                        text = devicesState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    is AccountUiState.Success -> {
                        val devices = devicesState.data
                        if (devices.isEmpty()) {
                            Text(
                                text = strings.devicesEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            devices.forEach { device ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.deviceName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "${device.platform} • v${device.appVersion}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveDevice(device.id) },
                                            modifier = Modifier.testTag("remove_device_${device.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = strings.removeDeviceDesc
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOutBtn)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_account_sheet_button")
            ) {
                Text(strings.closeBtn)
            }
        }
    )
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/components/CommonComponents.kt\n========================================
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.QuickFolderTarget
import com.example.model.DryRunActionType
import com.example.model.DryRunPlan
import com.example.model.FolderEntry
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.PickedSourceFile
import com.example.model.UndoBatch
import com.example.ui.strings.AppStrings
import com.example.ui.theme.ConsoleBgDark
import com.example.ui.theme.ConsoleTextError
import com.example.ui.theme.ConsoleTextInfo
import com.example.ui.theme.ConsoleTextProgress
import com.example.ui.theme.ConsoleTextSuccess
import com.example.ui.theme.ConsoleTextWarn
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiFolderPickerCard(
    folders: List<FolderEntry>,
    strings: AppStrings,
    isBusy: Boolean,
    onAddFolderClick: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onClearFolders: () -> Unit,
    onAddQuickFolder: ((QuickFolderTarget) -> Unit)? = null,
    onAddAllFoldersSeq: (() -> Unit)? = null,
    autoContinuePicking: Boolean = false,
    onToggleAutoContinue: ((Boolean) -> Unit)? = null,
    showFilePickers: Boolean = false,
    pickedFiles: List<PickedSourceFile> = emptyList(),
    onPickPhotos: () -> Unit = {},
    onPickGallery: () -> Unit = {},
    onPickFiles: () -> Unit = {},
    onRemovePickedFile: (String) -> Unit = {},
    onClearPickedFiles: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.foldersHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (folders.isNotEmpty()) {
                    TextButton(
                        onClick = onClearFolders,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("clear_folders_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = strings.clearFolders,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.clearFolders, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (folders.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.foldersEmptyTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    folders.forEach { entry ->
                        InputChip(
                            selected = true,
                            onClick = { if (!isBusy) onRemoveFolder(entry.uriString) },
                            label = {
                                Text(
                                    text = entry.displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove ${entry.displayName}",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            if (onAddQuickFolder != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = strings.quickFoldersTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val quickItems = listOf(
                        Triple(QuickFolderTarget.CAMERA, strings.quickFolderCamera, Icons.Filled.PhotoCamera),
                        Triple(QuickFolderTarget.DCIM, strings.quickFolderDcim, Icons.Filled.PhotoLibrary),
                        Triple(QuickFolderTarget.PICTURES, strings.quickFolderPictures, Icons.Filled.Collections),
                        Triple(QuickFolderTarget.DOCUMENTS, strings.quickFolderDocuments, Icons.Filled.Description),
                        Triple(QuickFolderTarget.DOWNLOADS, strings.quickFolderDownloads, Icons.Filled.Download)
                    )
                    quickItems.forEach { (target, label, icon) ->
                        AssistChip(
                            onClick = { if (!isBusy) onAddQuickFolder(target) },
                            enabled = !isBusy,
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("quick_folder_${target.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.foldersAndroidTip,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            if (onAddAllFoldersSeq != null) {
                Button(
                    onClick = onAddAllFoldersSeq,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_all_folders_sequence_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderCopy,
                        contentDescription = strings.addAllFoldersSeqBtn
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.addAllFoldersSeqBtn)
                }
                Spacer(Modifier.height(8.dp))
            }

            FilledTonalButton(
                onClick = onAddFolderClick,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CreateNewFolder,
                    contentDescription = strings.addFolder
                )
                Spacer(Modifier.width(8.dp))
                Text(strings.addFolder)
            }

            if (onToggleAutoContinue != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isBusy) { onToggleAutoContinue(!autoContinuePicking) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .heightIn(min = 48.dp)
                        .testTag("auto_continue_pick_switch")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = if (autoContinuePicking) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.autoContinuePickLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = autoContinuePicking,
                        onCheckedChange = onToggleAutoContinue,
                        enabled = !isBusy
                    )
                }
            }

            if (showFilePickers) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.getDefault(), strings.pickedSourcesHeader, pickedFiles.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (pickedFiles.isNotEmpty()) {
                        TextButton(
                            onClick = onClearPickedFiles,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("clear_picked_files_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.clearPickedSourcesBtn,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.clearPickedSourcesBtn, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (pickedFiles.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.pickedSourcesEmptyTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    val visibleItems = pickedFiles.take(12)
                    val remaining = pickedFiles.size - visibleItems.size
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        visibleItems.forEach { file ->
                            InputChip(
                                selected = true,
                                onClick = { if (!isBusy) onRemovePickedFile(file.uriString) },
                                label = {
                                    Text(
                                        text = file.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (file.isPhotoPicker || file.mimeType.startsWith("image/")) {
                                            Icons.Filled.PhotoLibrary
                                        } else {
                                            Icons.Filled.InsertDriveFile
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove ${file.displayName}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        if (remaining > 0) {
                            AssistChip(
                                onClick = {},
                                label = { Text("+$remaining", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickPhotos,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_photos_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = strings.pickPhotosBtn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.pickPhotosBtn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onPickGallery,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = strings.pickGalleryBtn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.pickGalleryBtn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPickFiles,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_any_files_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NoteAdd,
                        contentDescription = strings.pickAnyFilesBtn,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.pickAnyFilesBtn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .heightIn(min = 48.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
fun ModuleDescriptionBanner(
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
fun ConsoleLogDock(
    logs: List<LogEntry>,
    isBusy: Boolean,
    progress: Float?,
    progressLabel: String,
    expanded: Boolean,
    strings: AppStrings,
    onToggleExpand: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(logs.size, expanded) {
        if (logs.isNotEmpty() && expanded) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Surface(
        color = ConsoleBgDark,
        tonalElevation = 4.dp,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isBusy) {
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("console_toggle_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = strings.consoleTitle,
                        tint = ConsoleTextProgress,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (progressLabel.isNotBlank()) progressLabel
                        else logs.lastOrNull()?.message ?: strings.consoleTitle,
                        color = ConsoleTextInfo,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (logs.isNotEmpty() && expanded) {
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_console_button")
                        ) {
                            Text(
                                text = strings.consoleClear,
                                color = ConsoleTextWarn,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = strings.consoleTitle,
                            tint = ConsoleTextInfo
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .background(ConsoleBgDark)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text(
                            text = strings.consoleEmpty,
                            color = ConsoleTextInfo,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(logs, key = { it.id }) { entry ->
                                val color = when (entry.level) {
                                    LogLevel.INFO -> ConsoleTextInfo
                                    LogLevel.SUCCESS -> ConsoleTextSuccess
                                    LogLevel.WARN -> ConsoleTextWarn
                                    LogLevel.ERROR -> ConsoleTextError
                                    LogLevel.PROGRESS -> ConsoleTextProgress
                                }
                                Text(
                                    text = "${entry.timestamp} ${entry.message}",
                                    color = color,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DryRunPreviewDialog(
    plan: DryRunPlan,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Preview,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(text = plan.title, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                if (plan.actions.isEmpty()) {
                    Text(strings.dryRunNoChanges, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(plan.actions.take(150)) { action ->
                            val icon = when (action.type) {
                                DryRunActionType.DELETE_DUPLICATE -> Icons.Filled.DeleteSweep
                                DryRunActionType.MOVE_FILE -> Icons.AutoMirrored.Filled.DriveFileMove
                                DryRunActionType.MERGE_PDF -> Icons.Filled.PictureAsPdf
                                DryRunActionType.EXTRACT_TXT -> Icons.Filled.Description
                                DryRunActionType.DELETE_EMPTY_DIR -> Icons.Filled.FolderDelete
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (action.type == DryRunActionType.DELETE_DUPLICATE)
                                        MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = action.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (action.sizeBytes > 0) {
                                    val kb = action.sizeBytes / 1024.0
                                    Text(
                                        text = if (kb >= 1024) String.format(Locale.US, "%.1f MB", kb / 1024.0)
                                        else String.format(Locale.US, "%.0f KB", kb),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = plan.executeAction,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("confirm_dry_run_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.dryRunConfirm)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_dry_run_button")
            ) {
                Text(strings.dryRunCancel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UndoJournalSheet(
    batches: List<UndoBatch>,
    strings: AppStrings,
    isBusy: Boolean,
    onUndoBatch: (UndoBatch) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = strings.undoJournal,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(strings.undoJournal, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(14.dp))
            if (batches.isEmpty()) {
                Text(
                    text = strings.undoEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(batches, key = { it.id }) { batch ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = batch.operationName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${batch.timestampLabel} • ${batch.entries.size} files",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onUndoBatch(batch) },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("undo_batch_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = strings.undoRestoreBtn,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.undoRestoreBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/theme/Color.kt\n========================================
package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// TidyBoxHub Swiss Origami Palette
val TealPrimaryLight = Color(0xFF2563EB)
val TealOnPrimaryLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFFDBEAFE)
val TealOnContainerLight = Color(0xFF1E3A8A)

val IndigoSecondaryLight = Color(0xFF0F172A)
val IndigoOnSecondaryLight = Color(0xFFFFFFFF)
val IndigoContainerLight = Color(0xFFE2E8F0)
val IndigoOnContainerLight = Color(0xFF0F172A)

val AmberTertiaryLight = Color(0xFFFF5A36)
val AmberOnTertiaryLight = Color(0xFFFFFFFF)
val AmberContainerLight = Color(0xFFFFEDD5)
val AmberOnContainerLight = Color(0xFF7C2D12)

val BackgroundLight = Color(0xFFFAFAFA)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceLight = Color(0xFF09090B)
val OnSurfaceVariantLight = Color(0xFF52525B)
val OutlineLight = Color(0xFFE4E4E7)

// Dark Obsidian Studio Palette
val TealPrimaryDark = Color(0xFF60A5FA)
val TealOnPrimaryDark = Color(0xFF0B1120)
val TealContainerDark = Color(0xFF1E3A8A)
val TealOnContainerDark = Color(0xFFDBEAFE)

val IndigoSecondaryDark = Color(0xFF93C5FD)
val IndigoOnSecondaryDark = Color(0xFF09090B)
val IndigoContainerDark = Color(0xFF18181B)
val IndigoOnContainerDark = Color(0xFFF4F4F5)

val AmberTertiaryDark = Color(0xFFFF785A)
val AmberOnTertiaryDark = Color(0xFF431407)
val AmberContainerDark = Color(0xFF7C2D12)
val AmberOnContainerDark = Color(0xFFFFEDD5)

val BackgroundDark = Color(0xFF09090B)
val SurfaceDark = Color(0xFF111115)
val SurfaceVariantDark = Color(0xFF18181B)
val OnSurfaceDark = Color(0xFFFAFAFA)
val OnSurfaceVariantDark = Color(0xFFA1A1AA)
val OutlineDark = Color(0xFF27272A)

// Console semantic colors
val ConsoleBgDark = Color(0xFF060A12)
val ConsoleTextInfo = Color(0xFF94A3B8)
val ConsoleTextSuccess = Color(0xFF34D399)
val ConsoleTextWarn = Color(0xFFFBBF24)
val ConsoleTextError = Color(0xFFF87171)
val ConsoleTextProgress = Color(0xFF38BDF8)
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/theme/Theme.kt\n========================================
package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = IndigoSecondaryDark,
    onSecondary = IndigoOnSecondaryDark,
    secondaryContainer = IndigoContainerDark,
    onSecondaryContainer = IndigoOnContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberOnContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = IndigoSecondaryLight,
    onSecondary = IndigoOnSecondaryLight,
    secondaryContainer = IndigoContainerLight,
    onSecondaryContainer = IndigoOnContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = AmberOnTertiaryLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight
)

val FileCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FileCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FileCraftTypography,
        shapes = FileCraftShapes,
        content = content
    )
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/theme/Type.kt\n========================================
package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

val FileCraftTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/AccountViewModel.kt\n========================================
package com.example.ui

import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRepository
import com.example.data.AccountUiState
import com.example.data.CloudSortingRule
import com.example.data.UserDevice
import com.example.data.UserProfile
import com.example.model.AppLanguage
import com.example.model.RuleType
import com.example.model.SortingRule
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountViewModel(
    private val repository: AccountRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
    private val initialLanguage: AppLanguage,
    private val installDeviceId: String
) : ViewModel() {

    private companion object {
        const val TAG = "AccountVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val profileState: StateFlow<AccountUiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, AccountUiState<UserProfile?>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load account profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    val devicesState: StateFlow<AccountUiState<List<UserDevice>>> = repository.observeDevices(currentUserId)
        .map<List<UserDevice>, AccountUiState<List<UserDevice>>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing devices", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load devices"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    val cloudRulesState: StateFlow<AccountUiState<List<CloudSortingRule>>> = repository.observeCloudRules(currentUserId)
        .map<List<CloudSortingRule>, AccountUiState<List<CloudSortingRule>>> { AccountUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing cloud rules", root)
            emit(AccountUiState.Error(root.message ?: "Failed to load cloud rules"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountUiState.Loading
        )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            val deviceName = listOf(Build.MANUFACTURER, Build.MODEL)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { "Android Device" }
            repository.ensureUserProfileAndRegisterDevice(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                language = initialLanguage,
                deviceId = installDeviceId,
                deviceName = deviceName,
                appVersion = "1.0"
            ).onFailure { err ->
                _syncMessage.value = err.localizedMessage
            }
        }
    }

    fun syncLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updatePreferredLanguage(currentUserId, language)
        }
    }

    fun pushRules(rules: List<SortingRule>, successText: String) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.pushRulesToCloud(currentUserId, rules)
            _isSyncing.value = false
            _syncMessage.value = res.fold(
                onSuccess = { successText },
                onFailure = { it.localizedMessage ?: "Cloud sync failed" }
            )
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.removeDevice(currentUserId, deviceId)
        }
    }

    fun consumeSyncMessage() {
        _syncMessage.value = null
    }

    fun toLocalSortingRules(cloudRules: List<CloudSortingRule>): List<SortingRule> {
        return cloudRules.mapNotNull { cr ->
            val type = enumValues<RuleType>().firstOrNull { it.name == cr.ruleType } ?: return@mapNotNull null
            SortingRule(
                id = cr.id.removePrefix("rule_").ifBlank { java.util.UUID.randomUUID().toString() },
                type = type,
                rawValue = cr.rawValue,
                targetFolder = cr.targetFolder
            )
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/ui/TidyBoxHubRoot.kt\n========================================
package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AccountRepository
import com.example.data.signOutWithCleanup
import com.example.model.AppLanguage
import com.example.ui.components.AccountSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.strings.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun TidyBoxHubRoot(
    authOverride: FirebaseAuth? = null,
    fileCraftViewModel: FileCraftViewModel = viewModel()
) {
    val context = LocalContext.current
    val auth = remember(authOverride, context) {
        authOverride ?: runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        }.getOrNull()
    }

    val fileState by fileCraftViewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(fileState.language)
    val layoutDirection = if (fileState.language == AppLanguage.ARABIC) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    var continueOffline by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(auth) {
        if (auth == null) {
            currentUser = null
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val user = currentUser
        if (auth == null || (user == null && continueOffline)) {
            FileCraftApp(
                viewModel = fileCraftViewModel,
                onOpenAccount = {
                    if (auth == null) {
                        fileCraftViewModel.showCopiedMessage(strings.cloudSyncUnavailableMsg)
                    } else {
                        continueOffline = false
                    }
                }
            )
        } else if (user == null) {
            AuthScreen(
                strings = strings,
                onToggleLanguage = fileCraftViewModel::toggleLanguage,
                onAuthSuccess = { currentUser = auth.currentUser },
                onContinueOffline = { continueOffline = true }
            )
        } else if (fileState.installDeviceId.isNotBlank()) {
            val uid = user.uid
            key(uid) {
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                val accountViewModel: AccountViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            AccountViewModel(
                                repository = AccountRepository(db, auth),
                                currentUserId = uid,
                                initialDisplayName = user.displayName ?: "TidyBoxHub User",
                                initialEmail = user.email,
                                initialLanguage = fileState.language,
                                installDeviceId = fileState.installDeviceId
                            )
                        }
                    }
                )

                val profileState by accountViewModel.profileState.collectAsStateWithLifecycle()
                val devicesState by accountViewModel.devicesState.collectAsStateWithLifecycle()
                val cloudRulesState by accountViewModel.cloudRulesState.collectAsStateWithLifecycle()
                val isSyncing by accountViewModel.isSyncing.collectAsStateWithLifecycle()
                val syncMessage by accountViewModel.syncMessage.collectAsStateWithLifecycle()
                var showAccountSheet by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(syncMessage) {
                    val msg = syncMessage
                    if (!msg.isNullOrBlank()) {
                        fileCraftViewModel.showCopiedMessage(msg)
                        accountViewModel.consumeSyncMessage()
                    }
                }

                FileCraftApp(
                    viewModel = fileCraftViewModel,
                    onOpenAccount = { showAccountSheet = true },
                    onLanguageSynced = { nextLang -> accountViewModel.syncLanguage(nextLang) }
                )

                if (showAccountSheet) {
                    AccountSheet(
                        profileState = profileState,
                        devicesState = devicesState,
                        cloudRulesState = cloudRulesState,
                        isSyncing = isSyncing,
                        strings = strings,
                        onPushRules = {
                            accountViewModel.pushRules(fileState.rules, strings.syncSuccessMsg)
                        },
                        onPullRules = { cloudRules ->
                            val localRules = accountViewModel.toLocalSortingRules(cloudRules)
                            fileCraftViewModel.replaceRulesFromCloud(localRules, strings.syncSuccessMsg)
                        },
                        onRemoveDevice = accountViewModel::removeDevice,
                        onSignOut = {
                            showAccountSheet = false
                            signOutWithCleanup(credentialManager, scope) {
                                currentUser = null
                            }
                        },
                        onDismiss = { showAccountSheet = false }
                    )
                }
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/MainActivity.kt\n========================================
package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.TidyBoxHubRoot
import com.example.ui.theme.FileCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FileCraftTheme {
                TidyBoxHubRoot()
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/model/FileCraftModels.kt\n========================================
package com.example.model

import java.util.UUID

enum class WorkspaceTab {
    DEDUP,
    SORT,
    PDF,
    CLEANUP,
    RULES
}

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

enum class RuleType(val jsonKey: String) {
    FILENAME_KEYWORDS("كلمات مفتاحية في الاسم"),
    FILE_EXTENSIONS("امتدادات الملفات"),
    PATH_FRAGMENT("جزء من المسار");

    companion object {
        fun fromJsonKey(key: String): RuleType? = entries.firstOrNull { it.jsonKey == key.trim() }
    }
}

enum class UnmatchedPolicy {
    KEEP_IN_PLACE,
    MOVE_TO_OTHER_FILES
}

data class SortingRule(
    val id: String = UUID.randomUUID().toString(),
    val type: RuleType,
    val rawValue: String,
    val targetFolder: String
) {
    fun compileTokens(): List<String> {
        val tokens = rawValue.replace("،", ",")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return when (type) {
            RuleType.FILE_EXTENSIONS -> tokens.map { tok ->
                val lower = tok.lowercase()
                if (lower.startsWith(".")) lower else ".$lower"
            }.distinct()
            RuleType.PATH_FRAGMENT -> tokens.map { it.lowercase().replace("\\", "/") }
            RuleType.FILENAME_KEYWORDS -> tokens.map { it.lowercase() }
        }
    }

    fun matches(fileName: String, relativePath: String): Boolean {
        val compiled = compileTokens()
        if (compiled.isEmpty()) return false
        return when (type) {
            RuleType.FILE_EXTENSIONS -> {
                val dotIdx = fileName.lastIndexOf('.')
                val ext = if (dotIdx >= 0) fileName.substring(dotIdx).lowercase() else ""
                ext.isNotEmpty() && compiled.contains(ext)
            }
            RuleType.PATH_FRAGMENT -> {
                val norm = relativePath.replace("\\", "/").lowercase()
                compiled.any { frag -> norm.contains(frag) }
            }
            RuleType.FILENAME_KEYWORDS -> {
                val lowerName = fileName.lowercase()
                compiled.any { kw -> lowerName.contains(kw) }
            }
        }
    }
}

private object MiniJson {
    fun escape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u%04x".format(ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    class Parser(private val src: String) {
        private var pos = 0

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumberOrLiteral()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            if (pos < src.length && src[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') break
                if (c == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumberOrLiteral(): String {
            val start = pos
            while (pos < src.length && src[pos] !in charArrayOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                pos++
            }
            return src.substring(start, pos)
        }
    }
}

fun rulesToJson(rules: List<SortingRule>): String {
    if (rules.isEmpty()) return "[]"
    val items = rules.joinToString(",\n") { r ->
        "  {\n" +
            "    \"type\": ${MiniJson.escape(r.type.jsonKey)},\n" +
            "    \"value\": ${MiniJson.escape(r.rawValue)},\n" +
            "    \"target\": ${MiniJson.escape(r.targetFolder)}\n" +
            "  }"
    }
    return "[\n$items\n]"
}

@Suppress("UNCHECKED_CAST")
fun rulesFromJson(jsonString: String): List<SortingRule> {
    if (jsonString.isBlank()) return emptyList()
    val parsed = MiniJson.Parser(jsonString).parseValue() as? List<*> ?: return emptyList()
    val result = mutableListOf<SortingRule>()
    for (entry in parsed) {
        val map = entry as? Map<String, Any?> ?: continue
        val type = RuleType.fromJsonKey(map["type"]?.toString().orEmpty()) ?: continue
        val value = map["value"]?.toString()?.trim().orEmpty()
        val target = map["target"]?.toString()?.trim().orEmpty()
        if (value.isNotEmpty() && target.isNotEmpty()) {
            result.add(SortingRule(type = type, rawValue = value, targetFolder = target))
        }
    }
    return result
}

data class FolderEntry(
    val uriString: String,
    val displayName: String,
    val hasPermission: Boolean = true
)

data class PickedPdfFile(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long
)

data class PickedSourceFile(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val isPhotoPicker: Boolean = false
)

data class PdfExtractResult(
    val sourceUriString: String,
    val sourceName: String,
    val suggestedTxtName: String,
    val pageCount: Int,
    val text: String
)

enum class DedupMode {
    EXACT_CONTENT,
    SIMILAR_IMAGES
}

enum class ImageSimilarityThreshold(val maxHammingDistance: Int, val minPercent: Int) {
    STRICT_98(1, 98),
    HIGH_95(3, 95),
    MEDIUM_90(6, 90),
    LOOSE_85(10, 85)
}

data class SimilarImageCandidate(
    val file: SafFileItem,
    val dHash: Long,
    val width: Int,
    val height: Int,
    val similarityPercent: Int,
    val isBestOriginal: Boolean,
    val selectedForDeletion: Boolean
)

data class SimilarImageGroup(
    val groupId: String = UUID.randomUUID().toString(),
    val items: List<SimilarImageCandidate>
)

data class SafFileItem(
    val treeUriString: String,
    val documentId: String,
    val parentDocumentId: String,
    val name: String,
    val relativePath: String,
    val sizeBytes: Long,
    val mimeType: String
)

enum class DryRunActionType {
    DELETE_DUPLICATE,
    MOVE_FILE,
    MERGE_PDF,
    EXTRACT_TXT,
    DELETE_EMPTY_DIR
}

data class DryRunAction(
    val type: DryRunActionType,
    val fileName: String,
    val detail: String,
    val sizeBytes: Long = 0L
)

data class DryRunPlan(
    val operationId: String = UUID.randomUUID().toString(),
    val title: String,
    val summary: String,
    val actions: List<DryRunAction>,
    val estimatedReclaimBytes: Long = 0L,
    val executeAction: () -> Unit
)

data class UndoMoveEntry(
    val treeUriString: String,
    val currentParentDocId: String,
    val originalParentDocId: String,
    val originalName: String,
    val currentName: String
)

data class UndoBatch(
    val id: String = UUID.randomUUID().toString(),
    val timestampLabel: String,
    val operationName: String,
    val entries: List<UndoMoveEntry>
)

fun undoBatchesToJson(batches: List<UndoBatch>): String {
    if (batches.isEmpty()) return "[]"
    val items = batches.joinToString(",") { batch ->
        val entriesJson = batch.entries.joinToString(",") { e ->
            "{\"treeUriString\":${MiniJson.escape(e.treeUriString)}," +
                "\"currentParentDocId\":${MiniJson.escape(e.currentParentDocId)}," +
                "\"originalParentDocId\":${MiniJson.escape(e.originalParentDocId)}," +
                "\"originalName\":${MiniJson.escape(e.originalName)}," +
                "\"currentName\":${MiniJson.escape(e.currentName)}}"
        }
        "{\"id\":${MiniJson.escape(batch.id)}," +
            "\"timestampLabel\":${MiniJson.escape(batch.timestampLabel)}," +
            "\"operationName\":${MiniJson.escape(batch.operationName)}," +
            "\"entries\":[$entriesJson]}"
    }
    return "[$items]"
}

@Suppress("UNCHECKED_CAST")
fun undoBatchesFromJson(jsonString: String): List<UndoBatch> {
    if (jsonString.isBlank()) return emptyList()
    val parsed = MiniJson.Parser(jsonString).parseValue() as? List<*> ?: return emptyList()
    val result = mutableListOf<UndoBatch>()
    for (item in parsed) {
        val obj = item as? Map<String, Any?> ?: continue
        val entriesRaw = obj["entries"] as? List<*> ?: continue
        val entries = entriesRaw.mapNotNull { rawEntry ->
            val e = rawEntry as? Map<String, Any?> ?: return@mapNotNull null
            UndoMoveEntry(
                treeUriString = e["treeUriString"]?.toString().orEmpty(),
                currentParentDocId = e["currentParentDocId"]?.toString().orEmpty(),
                originalParentDocId = e["originalParentDocId"]?.toString().orEmpty(),
                originalName = e["originalName"]?.toString().orEmpty(),
                currentName = e["currentName"]?.toString().orEmpty()
            )
        }
        if (entries.isNotEmpty()) {
            result.add(
                UndoBatch(
                    id = obj["id"]?.toString().orEmpty(),
                    timestampLabel = obj["timestampLabel"]?.toString().orEmpty(),
                    operationName = obj["operationName"]?.toString().orEmpty(),
                    entries = entries
                )
            )
        }
    }
    return result
}

enum class LogLevel {
    INFO,
    SUCCESS,
    WARN,
    ERROR,
    PROGRESS
}

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String,
    val prefix: String,
    val message: String,
    val level: LogLevel
)
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/data/AccountRepository.kt\n========================================
package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AppLanguage
import com.example.model.SortingRule
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val REPO_TAG = "AccountRepository"

class AccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "")
        return cleaned.take(128).ifEmpty { "default_id" }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    fun observeDevices(userId: String): Flow<List<UserDevice>> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId/devices"
        emitAll(
            db.collection("users").document(userId).collection("devices")
                .orderBy("lastSeenAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    fun observeCloudRules(userId: String): Flow<List<CloudSortingRule>> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId/rules"
        emitAll(
            db.collection("users").document(userId).collection("rules")
                .orderBy("priorityOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudSortingRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    suspend fun ensureUserProfileAndRegisterDevice(
        userId: String,
        displayName: String,
        email: String?,
        language: AppLanguage,
        deviceId: String,
        deviceName: String,
        appVersion: String
    ): Result<Unit> {
        val safeUserId = sanitizeId(userId)
        val safeDeviceId = sanitizeId(deviceId)
        var currentPath = "users/$safeUserId"
        return try {
            val uid = requireUserId()
            check(uid == safeUserId) { "Signed-in user mismatch" }

            val cleanName = displayName.trim().take(80).ifEmpty { "TidyBoxHub User" }
            val cleanEmail = email?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanDeviceName = deviceName.trim().take(80).ifEmpty { "Android Device" }
            val cleanVersion = appVersion.trim().take(32).ifEmpty { "1.0" }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "planTier" to "FREE",
                    "preferredLanguage" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.update(updateMap).await()
            }

            currentPath = "users/$uid/devices/$safeDeviceId"
            val deviceRef = userRef.collection("devices").document(safeDeviceId)
            val deviceSnap = deviceRef.get().await()
            if (!deviceSnap.exists()) {
                deviceRef.set(
                    mapOf(
                        "deviceName" to cleanDeviceName,
                        "platform" to "ANDROID",
                        "appVersion" to cleanVersion,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                deviceRef.update(
                    mapOf(
                        "deviceName" to cleanDeviceName,
                        "platform" to "ANDROID",
                        "appVersion" to cleanVersion,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Log.w(REPO_TAG, "Failed profile/device sync", e)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(userId: String, language: AppLanguage): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to language.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeDevice(userId: String, deviceId: String): Result<Unit> {
        val safeDeviceId = sanitizeId(deviceId)
        val path = "users/$userId/devices/$safeDeviceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).collection("devices").document(safeDeviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pushRulesToCloud(userId: String, rules: List<SortingRule>): Result<Unit> {
        var path = "users/$userId/rules"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val rulesCol = db.collection("users").document(uid).collection("rules")
            val existingDocs = rulesCol.get().await().documents.associateBy { it.id }

            val targetIds = linkedSetOf<String>()
            rules.take(500).forEachIndexed { index, rule ->
                val rawVal = rule.rawValue.trim().take(500)
                val target = rule.targetFolder.trim().take(120)
                if (rawVal.isEmpty() || target.isEmpty()) return@forEachIndexed
                val ruleDocId = sanitizeId("rule_${rule.id}")
                targetIds.add(ruleDocId)
                path = "users/$uid/rules/$ruleDocId"
                val docRef = rulesCol.document(ruleDocId)
                if (existingDocs.containsKey(ruleDocId)) {
                    docRef.update(
                        mapOf(
                            "ruleType" to rule.type.name,
                            "rawValue" to rawVal,
                            "targetFolder" to target,
                            "priorityOrder" to index.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "ruleType" to rule.type.name,
                            "rawValue" to rawVal,
                            "targetFolder" to target,
                            "priorityOrder" to index.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            existingDocs.keys.filterNot { targetIds.contains(it) }.forEach { staleId ->
                path = "users/$uid/rules/$staleId"
                rulesCol.document(staleId).delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/data/AccountModels.kt\n========================================
package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val planTier: String = "FREE",
    val preferredLanguage: String = "ENGLISH",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDevice(
    @DocumentId val id: String = "",
    val deviceName: String = "",
    val platform: String = "ANDROID",
    val appVersion: String = "1.0",
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSortingRule(
    @DocumentId val id: String = "",
    val ruleType: String = "FILENAME_KEYWORDS",
    val rawValue: String = "",
    val targetFolder: String = "",
    val priorityOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface AccountUiState<out T> {
    data object Loading : AccountUiState<Nothing>
    data class Success<T>(val data: T) : AccountUiState<T>
    data class Error(val message: String) : AccountUiState<Nothing>
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/data/PreferencesRepository.kt\n========================================
package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.rulesFromJson
import com.example.model.rulesToJson
import com.example.model.undoBatchesFromJson
import com.example.model.undoBatchesToJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "filecraft_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DRY_RUN_ENABLED = booleanPreferencesKey("dry_run_enabled")
        val RULES_JSON = stringPreferencesKey("custom_rules_json")
        val FOLDER_URIS_JSON = stringPreferencesKey("folder_uris_json")
        val UNDO_BATCHES_JSON = stringPreferencesKey("undo_batches_json")
        val DEVICE_ID = stringPreferencesKey("install_device_id")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        if (prefs[Keys.LANGUAGE] == AppLanguage.ENGLISH.name) AppLanguage.ENGLISH else AppLanguage.ARABIC
    }

    val dryRunFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DRY_RUN_ENABLED] ?: true
    }

    val rulesFlow: Flow<List<SortingRule>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.RULES_JSON]
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { rulesFromJson(raw) }.getOrDefault(emptyList())
    }

    val folderUrisFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.FOLDER_URIS_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    val undoBatchesFlow: Flow<List<UndoBatch>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.UNDO_BATCHES_JSON] ?: ""
        runCatching { undoBatchesFromJson(raw) }.getOrDefault(emptyList())
    }

    suspend fun getOrCreateDeviceId(): String {
        var resolved = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.DEVICE_ID].orEmpty()
            if (existing.isNotBlank()) {
                resolved = existing
            } else {
                val created = "android_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}"
                prefs[Keys.DEVICE_ID] = created
                resolved = created
            }
        }
        return resolved
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setDryRunEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DRY_RUN_ENABLED] = enabled }
    }

    suspend fun saveRules(rules: List<SortingRule>) {
        context.dataStore.edit { it[Keys.RULES_JSON] = rulesToJson(rules) }
    }

    suspend fun saveFolderUris(uris: List<String>) {
        val arr = JSONArray()
        uris.forEach { arr.put(it) }
        context.dataStore.edit { it[Keys.FOLDER_URIS_JSON] = arr.toString() }
    }

    suspend fun saveUndoBatches(batches: List<UndoBatch>) {
        context.dataStore.edit { it[Keys.UNDO_BATCHES_JSON] = undoBatchesToJson(batches.take(15)) }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/data/FirestoreErrorHandler.kt\n========================================
package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/data/GoogleAuthHelper.kt\n========================================
package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = resolveWebClientId(context)
    if (clientId == null) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activity = context as? Activity
                ?: error("Sign-in requires an Activity context.")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutWithCleanup(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/engine/FileCraftEngine.kt\n========================================
package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.model.DryRunAction
import com.example.model.DryRunActionType
import com.example.model.DryRunPlan
import com.example.model.ImageSimilarityThreshold
import com.example.model.LogLevel
import com.example.model.PdfExtractResult
import com.example.model.PickedPdfFile
import com.example.model.PickedSourceFile
import com.example.model.SafFileItem
import com.example.model.SimilarImageCandidate
import com.example.model.SimilarImageGroup
import com.example.model.SortingRule
import com.example.model.UndoBatch
import com.example.model.UndoMoveEntry
import com.example.model.UnmatchedPolicy
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileCraftEngine(private val context: Context) {

    val saf = SafFileSystem(context)

    @Volatile
    private var pdfBoxInitialized = false

    private fun ensurePdfBox() {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
    }

    private fun nowStamp(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    companion object {
        val LEGAL_KEYWORDS = listOf(
            "حكم", "طعن", "قضية", "استئناف", "نقض", "دعوى",
            "عقد", "هوية", "جواز", "توكيل", "مذكرة"
        )
        val MEDIA_EXTENSIONS = setOf(
            ".jpg", ".jpeg", ".png", ".webp", ".heic", ".bmp", ".tif", ".tiff", ".mp4", ".mp3", ".wav"
        )
        val IMAGE_EXTENSIONS = setOf(
            ".jpg", ".jpeg", ".png", ".webp", ".bmp", ".gif", ".heic", ".heif", ".tif", ".tiff"
        )

        data class HashedImageSample(
            val file: SafFileItem,
            val dHash: Long,
            val width: Int,
            val height: Int
        )

        fun isImageFile(name: String, mimeType: String): Boolean {
            if (mimeType.startsWith("image/", ignoreCase = true)) return true
            val dotIdx = name.lastIndexOf('.')
            val ext = if (dotIdx >= 0) name.substring(dotIdx).lowercase() else ""
            return ext in IMAGE_EXTENSIONS
        }

        fun clusterSimilarImages(
            samples: List<HashedImageSample>,
            threshold: ImageSimilarityThreshold
        ): List<SimilarImageGroup> {
            if (samples.size < 2) return emptyList()
            // Sort highest-resolution & largest file first so each cluster chooses the best anchor
            val ordered = samples.sortedWith(
                compareByDescending<HashedImageSample> { it.width.toLong() * it.height.toLong() }
                    .thenByDescending { it.file.sizeBytes }
                    .thenBy { it.file.relativePath.length }
                    .thenBy { it.file.relativePath }
            )
            val assigned = BooleanArray(ordered.size)
            val groups = mutableListOf<SimilarImageGroup>()
            val maxDist = threshold.maxHammingDistance

            for (i in ordered.indices) {
                if (assigned[i]) continue
                val anchor = ordered[i]
                val members = mutableListOf<HashedImageSample>()
                for (j in i until ordered.size) {
                    if (assigned[j]) continue
                    val candidate = ordered[j]
                    val dist = HashingEngine.hammingDistance(anchor.dHash, candidate.dHash)
                    if (dist <= maxDist) {
                        assigned[j] = true
                        members.add(candidate)
                    }
                }
                if (members.size > 1) {
                    val candidates = members.mapIndexed { idx, sample ->
                        val simPct = HashingEngine.similarityPercent(anchor.dHash, sample.dHash)
                        SimilarImageCandidate(
                            file = sample.file,
                            dHash = sample.dHash,
                            width = sample.width,
                            height = sample.height,
                            similarityPercent = simPct,
                            isBestOriginal = idx == 0,
                            selectedForDeletion = idx != 0
                        )
                    }
                    groups.add(SimilarImageGroup(items = candidates))
                } else {
                    assigned[i] = true
                }
            }
            return groups
        }
    }

    // =========================================================================
    // 1. MULTI-STAGE DEDUPLICATION (Size -> Partial Hash -> Full Content Hash)
    // =========================================================================
    suspend fun scanDuplicatesPlan(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): Pair<List<SafFileItem>, Long> = coroutineScope {
        onLog(LogLevel.INFO, "[+] بدء فحص التكرارات عبر ${rootUris.size} مجلد و ${pickedFiles.size} ملف محدد...")
        val allFiles = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L
            onLog(LogLevel.INFO, "    • ${saf.getTreeDisplayName(uri)}")
            val scanned = saf.scanFiles(uri, recursive, isCancelled) { count ->
                onLog(LogLevel.PROGRESS, "[…] مسح الملفات: $count ملف...")
            }
            allFiles.addAll(scanned)
        }
        for (picked in pickedFiles) {
            if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L
            val resolvedSize = if (picked.sizeBytes > 0L) picked.sizeBytes
            else saf.getSingleDocumentMetaWithMime(Uri.parse(picked.uriString)).second
            allFiles.add(
                SafFileItem(
                    treeUriString = "",
                    documentId = picked.uriString,
                    parentDocumentId = "",
                    name = picked.displayName,
                    relativePath = "Picked/${picked.displayName}",
                    sizeBytes = resolvedSize,
                    mimeType = picked.mimeType
                )
            )
        }
        onLog(LogLevel.SUCCESS, "[✓] تم مسح ${allFiles.size} ملف.")
        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        // Stage 1: Group by file size (> 0)
        val sizeGroups = allFiles.filter { it.sizeBytes > 0 }.groupBy { it.sizeBytes }
        val candidates = sizeGroups.values.filter { it.size > 1 }.flatten()
        if (candidates.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لا توجد أي ملفات مكررة (لا يوجد ملفان بنفس الحجم).")
            return@coroutineScope emptyList<SafFileItem>() to 0L
        }

        // Stage 2: Parallel partial hash (first 8KB + size)
        onLog(LogLevel.PROGRESS, "[…] البصمة السريعة لـ ${candidates.size} مرشح محتمل...")
        val semaphore = Semaphore(4)
        var donePartial = 0
        val partialPairs = candidates.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async item to null
                semaphore.withPermit {
                    val stream = if (item.treeUriString.isBlank()) {
                        saf.openDirectInputStream(Uri.parse(item.documentId))
                    } else {
                        saf.openInputStream(Uri.parse(item.treeUriString), item.documentId)
                    }
                    val hash = stream?.use { HashingEngine.partialHash(it, item.sizeBytes) }
                    donePartial++
                    if (donePartial % 100 == 0 || donePartial == candidates.size) {
                        onProgress(0.4f * donePartial / candidates.size, "[…] بصمة سريعة: $donePartial/${candidates.size}")
                    }
                    item to hash
                }
            }
        }.awaitAll()

        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        val fullCandidates = partialPairs
            .filter { it.second != null }
            .groupBy { it.second!! }
            .values
            .filter { it.size > 1 }
            .flatten()
            .map { it.first }

        if (fullCandidates.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لا توجد مكررات حقيقية (المرشحون اختلفوا في المحتوى).")
            return@coroutineScope emptyList<SafFileItem>() to 0L
        }

        // Stage 3: Parallel full content hash (SHA-256)
        onLog(LogLevel.PROGRESS, "[…] البصمة الكاملة للمحتوى لـ ${fullCandidates.size} ملف...")
        var doneFull = 0
        val fullPairs = fullCandidates.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async item to null
                semaphore.withPermit {
                    val stream = if (item.treeUriString.isBlank()) {
                        saf.openDirectInputStream(Uri.parse(item.documentId))
                    } else {
                        saf.openInputStream(Uri.parse(item.treeUriString), item.documentId)
                    }
                    val hash = stream?.use { HashingEngine.fullContentHash(it, isCancelled) }
                    doneFull++
                    if (doneFull % 50 == 0 || doneFull == fullCandidates.size) {
                        onProgress(0.4f + 0.5f * doneFull / fullCandidates.size, "[…] بصمة كاملة: $doneFull/${fullCandidates.size}")
                    }
                    item to hash
                }
            }
        }.awaitAll()

        if (isCancelled()) return@coroutineScope emptyList<SafFileItem>() to 0L

        val duplicatesToDelete = mutableListOf<SafFileItem>()
        var reclaimBytes = 0L
        fullPairs.filter { it.second != null }
            .groupBy { it.second!! }
            .values
            .filter { it.size > 1 }
            .forEach { group ->
                val sorted = group.map { it.first }
                    .sortedWith(compareBy({ it.treeUriString.isBlank() }, { it.relativePath.length }, { it.relativePath }))
                sorted.drop(1).forEach { dup ->
                    duplicatesToDelete.add(dup)
                    reclaimBytes += dup.sizeBytes
                }
            }

        onProgress(1f, "")
        return@coroutineScope duplicatesToDelete to reclaimBytes
    }

    fun executeDeduplication(
        rootUris: List<Uri>,
        duplicates: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        var deletedCount = 0
        var reclaimedBytes = 0L
        var readOnlySkipped = 0
        for (dup in duplicates) {
            if (isCancelled()) break
            val ok = if (dup.treeUriString.isBlank()) {
                saf.deleteDirectUri(Uri.parse(dup.documentId))
            } else {
                saf.deleteFile(Uri.parse(dup.treeUriString), dup.documentId)
            }
            if (ok) {
                deletedCount++
                reclaimedBytes += dup.sizeBytes
                onLog(LogLevel.WARN, "[-] تم حذف المكرر: ${dup.name}")
            } else {
                if (dup.treeUriString.isBlank()) {
                    readOnlySkipped++
                    onLog(LogLevel.WARN, "[!] ${dup.name} محمي للقراءة فقط من منتقي الصور.")
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر حذف: ${dup.name}")
                }
            }
        }
        val savedMb = reclaimedBytes / (1024.0 * 1024.0)
        onLog(
            LogLevel.SUCCESS,
            "[🎉] اكتملت إزالة التكرارات: حذف $deletedCount ملف وتوفير ${String.format(Locale.US, "%.2f", savedMb)} MB."
        )
        if (readOnlySkipped > 0) {
            onLog(
                LogLevel.INFO,
                "[💡] تم تخطي $readOnlySkipped عنصر محمي؛ أضف مجلد Pictures أو DCIM عبر الاختصارات لتفعيل الحذف المباشر."
            )
        }
        if (autoCleanEmpty && !isCancelled()) {
            var emptyRemoved = 0
            rootUris.forEach { uri ->
                emptyRemoved += saf.deleteEmptySubdirectories(uri, emptySet(), isCancelled)
            }
            if (emptyRemoved > 0) {
                onLog(LogLevel.INFO, "[🧹] تم حذف $emptyRemoved مجلد فارغ بعد إزالة المكررات.")
            }
        }
    }

    // =========================================================================
    // 1B. PERCEPTUAL SIMILAR IMAGES DETECTION (dHash 64-bit + Hamming Distance)
    // =========================================================================
    suspend fun scanSimilarImagesPlan(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        threshold: ImageSimilarityThreshold,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): List<SimilarImageGroup> = coroutineScope {
        onLog(
            LogLevel.INFO,
            "[🖼️] بدء فحص الصور المتشابهة بصريًا (${threshold.minPercent}%+) عبر ${rootUris.size} مجلد و ${pickedFiles.size} ملف..."
        )
        val imageFiles = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) return@coroutineScope emptyList()
            onLog(LogLevel.INFO, "    • ${saf.getTreeDisplayName(uri)}")
            val scanned = saf.scanFiles(uri, recursive, isCancelled) { count ->
                onLog(LogLevel.PROGRESS, "[…] مسح الملفات: $count ملف...")
            }
            imageFiles.addAll(scanned.filter { it.sizeBytes > 0 && isImageFile(it.name, it.mimeType) })
        }
        for (picked in pickedFiles) {
            if (isCancelled()) return@coroutineScope emptyList()
            if (picked.isPhotoPicker || isImageFile(picked.displayName, picked.mimeType)) {
                val resolvedSize = if (picked.sizeBytes > 0L) picked.sizeBytes
                else saf.getSingleDocumentMetaWithMime(Uri.parse(picked.uriString)).second
                imageFiles.add(
                    SafFileItem(
                        treeUriString = "",
                        documentId = picked.uriString,
                        parentDocumentId = "",
                        name = picked.displayName,
                        relativePath = "Picked/${picked.displayName}",
                        sizeBytes = resolvedSize,
                        mimeType = picked.mimeType.ifBlank { "image/*" }
                    )
                )
            }
        }

        if (isCancelled()) return@coroutineScope emptyList()
        if (imageFiles.size < 2) {
            onLog(LogLevel.SUCCESS, "[✓] تم العثور على ${imageFiles.size} صورة فقط — لا توجد صور كافية للمقارنة.")
            return@coroutineScope emptyList()
        }

        onLog(LogLevel.PROGRESS, "[…] حساب البصمة الإدراكية (dHash) لـ ${imageFiles.size} صورة...")
        val semaphore = Semaphore(4)
        var done = 0
        val samples = imageFiles.map { item ->
            async(Dispatchers.IO) {
                if (isCancelled()) return@async null
                semaphore.withPermit {
                    val decoded = if (item.treeUriString.isBlank()) {
                        saf.decodeImageBoundsAndDHashDirect(Uri.parse(item.documentId))
                    } else {
                        saf.decodeImageBoundsAndDHash(Uri.parse(item.treeUriString), item.documentId)
                    }
                    done++
                    if (done % 25 == 0 || done == imageFiles.size) {
                        onProgress(0.85f * done / imageFiles.size, "[…] تحليل الصور: $done/${imageFiles.size}")
                    }
                    decoded?.let { (dHash, w, h) ->
                        HashedImageSample(file = item, dHash = dHash, width = w, height = h)
                    }
                }
            }
        }.awaitAll().filterNotNull()

        if (isCancelled()) return@coroutineScope emptyList()

        onProgress(0.92f, "[…] تجميع الصور المتشابهة...")
        val groups = clusterSimilarImages(samples, threshold)
        onProgress(1f, "")
        if (groups.isEmpty()) {
            onLog(LogLevel.SUCCESS, "[✓] لم يتم العثور على صور متشابهة عند عتبة ${threshold.minPercent}%.")
        } else {
            val totalDupCandidates = groups.sumOf { g -> g.items.count { it.selectedForDeletion } }
            onLog(
                LogLevel.SUCCESS,
                "[✓] تم اكتشاف ${groups.size} مجموعة صور متشابهة ($totalDupCandidates صورة مرشحة للحذف)."
            )
        }
        return@coroutineScope groups
    }

    // =========================================================================
    // 2. SMART CATEGORIZATION (Legal_and_IDs, Media_and_Scans, General_Files)
    // =========================================================================
    fun planSmartSort(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): List<Pair<SafFileItem, String>> {
        val plan = mutableListOf<Pair<SafFileItem, String>>()
        val targetFolders = setOf("Legal_and_IDs", "Media_and_Scans", "General_Files")
        fun classify(name: String, mimeType: String, isPhotoPicker: Boolean): String {
            val lowerName = name.lowercase()
            val dotIdx = lowerName.lastIndexOf('.')
            val ext = if (dotIdx >= 0) lowerName.substring(dotIdx) else ""
            return when {
                LEGAL_KEYWORDS.any { lowerName.contains(it) } -> "Legal_and_IDs"
                isPhotoPicker || mimeType.startsWith("image/", true) || mimeType.startsWith("video/", true) ||
                    MEDIA_EXTENSIONS.contains(ext) ||
                    lowerName.contains("scan") ||
                    lowerName.contains("صورة") -> "Media_and_Scans"
                else -> "General_Files"
            }
        }
        for (uri in rootUris) {
            if (isCancelled()) break
            val rootName = saf.getTreeDisplayName(uri)
            val files = saf.scanFiles(uri, recursive, isCancelled)
            for (file in files) {
                if (isCancelled()) break
                // Skip files already inside target category folders
                val relAfterRoot = file.relativePath.removePrefix("$rootName/")
                val topSeg = relAfterRoot.substringBefore('/')
                if (relAfterRoot.contains('/') && targetFolders.contains(topSeg)) {
                    continue
                }
                plan.add(file to classify(file.name, file.mimeType, false))
            }
        }
        val destTree = rootUris.firstOrNull()?.toString().orEmpty()
        if (destTree.isNotEmpty()) {
            for (picked in pickedFiles) {
                if (isCancelled()) break
                val item = SafFileItem(
                    treeUriString = destTree,
                    documentId = picked.uriString,
                    parentDocumentId = "", // marker: direct picked URI
                    name = picked.displayName,
                    relativePath = "Picked/${picked.displayName}",
                    sizeBytes = picked.sizeBytes,
                    mimeType = picked.mimeType
                )
                plan.add(item to classify(picked.displayName, picked.mimeType, picked.isPhotoPicker))
            }
        }
        onLog(LogLevel.INFO, "[✓] تم تحليل ${plan.size} ملف للفرز الذكي.")
        return plan
    }

    fun executeMovesWithUndo(
        operationName: String,
        rootUris: List<Uri>,
        plannedMoves: List<Pair<SafFileItem, String>>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): UndoBatch? {
        val createdTargetDocIds = mutableMapOf<Pair<String, String>, String>()
        val undoEntries = mutableListOf<UndoMoveEntry>()
        var movedCount = 0

        for ((file, targetFolderName) in plannedMoves) {
            if (isCancelled()) break
            val treeUri = Uri.parse(file.treeUriString)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val key = file.treeUriString to targetFolderName
            val dstParentDocId = createdTargetDocIds.getOrPut(key) {
                saf.findOrCreateSubfolder(treeUri, rootDocId, targetFolderName) ?: ""
            }
            if (dstParentDocId.isEmpty()) {
                onLog(LogLevel.ERROR, "[!] تعذر إنشاء مجلد الهدف: $targetFolderName")
                continue
            }
            if (file.parentDocumentId == dstParentDocId) continue

            val desiredName = saf.resolveCollisionFreeName(
                treeUri = treeUri,
                dstParentDocId = dstParentDocId,
                originalName = file.name,
                uniqueKey = file.relativePath
            )
            if (file.parentDocumentId.isEmpty()) {
                val srcUri = Uri.parse(file.documentId)
                val copied = saf.copyDirectUriToFolder(srcUri, treeUri, dstParentDocId, desiredName, file.mimeType)
                if (copied) {
                    movedCount++
                    saf.deleteDirectUri(srcUri)
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر فرز الملف المحدد: ${file.name}")
                }
            } else {
                val ok = saf.moveFile(
                    treeUri = treeUri,
                    fileDocId = file.documentId,
                    srcParentDocId = file.parentDocumentId,
                    dstParentDocId = dstParentDocId,
                    currentName = file.name,
                    desiredName = desiredName,
                    mimeType = file.mimeType
                )
                if (ok) {
                    movedCount++
                    undoEntries.add(
                        UndoMoveEntry(
                            treeUriString = file.treeUriString,
                            currentParentDocId = dstParentDocId,
                            originalParentDocId = file.parentDocumentId,
                            originalName = file.name,
                            currentName = desiredName
                        )
                    )
                } else {
                    onLog(LogLevel.ERROR, "[!] خطأ في نقل ${file.name}")
                }
            }
        }

        onLog(LogLevel.SUCCESS, "[✓] تم نقل $movedCount ملف بنجاح ($operationName).")

        if (autoCleanEmpty && !isCancelled()) {
            val keepIds = createdTargetDocIds.values.toSet()
            var removed = 0
            rootUris.forEach { uri ->
                removed += saf.deleteEmptySubdirectories(uri, keepIds, isCancelled)
            }
            if (removed > 0) {
                onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
            }
        }

        return if (undoEntries.isNotEmpty()) {
            UndoBatch(
                timestampLabel = nowStamp(),
                operationName = operationName,
                entries = undoEntries
            )
        } else null
    }

    // =========================================================================
    // 3. PDF PROCESSING (Merge per subfolder + Extract Text to UTF-8 TXT)
    // =========================================================================
    fun planPdfMerge(
        rootUris: List<Uri>,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<Triple<Uri, SafDirNode, List<SafFileItem>>> {
        val groups = mutableListOf<Triple<Uri, SafDirNode, List<SafFileItem>>>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val dirs = saf.scanDirectoriesBottomUp(uri, recursive, isCancelled)
            for (dir in dirs) {
                if (isCancelled()) break
                val children = saf.listImmediateChildren(uri, dir.documentId)
                val pdfs = children
                    .filter { (_, name, meta) ->
                        !meta.third &&
                            name.lowercase().endsWith(".pdf") &&
                            !name.endsWith("_مدمج.pdf")
                    }
                    .sortedBy { it.second.lowercase() }
                    .map { (docId, name, meta) ->
                        SafFileItem(
                            treeUriString = uri.toString(),
                            documentId = docId,
                            parentDocumentId = dir.documentId,
                            name = name,
                            relativePath = "${dir.relativePath}/$name",
                            sizeBytes = meta.second,
                            mimeType = meta.first
                        )
                    }
                if (pdfs.size > 1) {
                    groups.add(Triple(uri, dir, pdfs))
                }
            }
        }
        return groups
    }

    fun executePdfMerge(
        rootUris: List<Uri>,
        groups: List<Triple<Uri, SafDirNode, List<SafFileItem>>>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        ensurePdfBox()
        var mergedCount = 0
        for ((treeUri, dir, pdfs) in groups) {
            if (isCancelled()) break
            val mergedName = "${dir.name}_مدمج.pdf"
            val tempOut = File.createTempFile("filecraft_merge_", ".pdf", context.cacheDir)
            try {
                val merger = PDFMergerUtility()
                merger.destinationFileName = tempOut.absolutePath
                val tempInputs = mutableListOf<File>()
                try {
                    for (pdf in pdfs) {
                        if (isCancelled()) break
                        val tmpIn = File.createTempFile("filecraft_src_", ".pdf", context.cacheDir)
                        saf.openInputStream(treeUri, pdf.documentId)?.use { input ->
                            tmpIn.outputStream().use { out -> input.copyTo(out) }
                        }
                        tempInputs.add(tmpIn)
                        merger.addSource(tmpIn)
                    }
                    if (!isCancelled()) {
                        merger.mergeDocuments(null)
                        val written = saf.createNewFileAndWrite(
                            treeUri = treeUri,
                            parentDocId = dir.documentId,
                            mimeType = "application/pdf",
                            displayName = mergedName
                        ) { out ->
                            tempOut.inputStream().use { inp -> inp.copyTo(out) }
                        }
                        if (written) {
                            mergedCount++
                            onLog(LogLevel.SUCCESS, "[✓] تم إنشاء ملف مدمج: $mergedName (${pdfs.size} ملفات)")
                        } else {
                            onLog(LogLevel.ERROR, "[!] تعذر حفظ الملف المدمج: $mergedName")
                        }
                    }
                } finally {
                    tempInputs.forEach { it.delete() }
                }
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] خطأ أثناء دمج $mergedName: ${e.message}")
            } finally {
                tempOut.delete()
            }
        }
        onLog(LogLevel.SUCCESS, "[🎉] اكتمل دمج الـ PDF: $mergedCount ملف مجمع.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
        }
    }

    fun planPdfToTxt(
        rootUris: List<Uri>,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<SafFileItem> {
        val pdfs = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val files = saf.scanFiles(uri, recursive, isCancelled)
            pdfs.addAll(files.filter { it.name.lowercase().endsWith(".pdf") })
        }
        return pdfs
    }

    fun executePdfToTxt(
        rootUris: List<Uri>,
        pdfs: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        ensurePdfBox()
        var converted = 0
        val stripper = PDFTextStripper()
        for (pdf in pdfs) {
            if (isCancelled()) break
            val treeUri = Uri.parse(pdf.treeUriString)
            val txtName = pdf.name.substringBeforeLast('.') + ".txt"
            try {
                val extractedText = saf.openInputStream(treeUri, pdf.documentId)?.use { input ->
                    PDDocument.load(input).use { doc ->
                        stripper.getText(doc)
                    }
                } ?: ""
                val written = saf.createNewFileAndWrite(
                    treeUri = treeUri,
                    parentDocId = pdf.parentDocumentId,
                    mimeType = "text/plain",
                    displayName = txtName
                ) { out ->
                    out.write(extractedText.toByteArray(Charsets.UTF_8))
                }
                if (written) {
                    converted++
                    onLog(LogLevel.SUCCESS, "[✓] تم استخراج النص: $txtName")
                } else {
                    onLog(LogLevel.ERROR, "[!] تعذر كتابة: $txtName")
                }
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] تعذر تحويل ${pdf.name}: ${e.message}")
            }
        }
        onLog(LogLevel.SUCCESS, "[✓] اكتمل استخراج النصوص: تم تحويل $converted ملف PDF إلى TXT.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ.")
        }
    }

    // =========================================================================
    // 3B. INDIVIDUAL / PICKED PDF FILES PROCESSING (Single or Multiple PDFs)
    // =========================================================================
    fun extractSinglePickedPdfs(
        pickedPdfs: List<PickedPdfFile>,
        isCancelled: () -> Boolean,
        onProgress: (Float?, String) -> Unit,
        onLog: (LogLevel, String) -> Unit
    ): List<PdfExtractResult> {
        ensurePdfBox()
        val results = mutableListOf<PdfExtractResult>()
        val stripper = PDFTextStripper()
        val total = pickedPdfs.size
        for ((idx, picked) in pickedPdfs.withIndex()) {
            if (isCancelled()) break
            onProgress(
                (idx + 0.5f) / total.coerceAtLeast(1),
                "[…] استخراج النص: ${picked.displayName} (${idx + 1}/$total)"
            )
            val uri = Uri.parse(picked.uriString)
            try {
                var pageCount = 0
                val text = saf.openDirectInputStream(uri)?.use { input ->
                    PDDocument.load(input).use { doc ->
                        pageCount = doc.numberOfPages
                        stripper.getText(doc)
                    }
                } ?: ""
                val txtName = picked.displayName.substringBeforeLast('.') + ".txt"
                if (text.isBlank()) {
                    onLog(
                        LogLevel.WARN,
                        "[!] الملف ${picked.displayName} لا يحتوي على طبقة نصية (قد يكون صورة ممسوحة ضوئيًا)."
                    )
                } else {
                    onLog(
                        LogLevel.SUCCESS,
                        "[✓] تم استخراج ${text.length} حرف ($pageCount صفحة) من ${picked.displayName}"
                    )
                }
                results.add(
                    PdfExtractResult(
                        sourceUriString = picked.uriString,
                        sourceName = picked.displayName,
                        suggestedTxtName = txtName,
                        pageCount = pageCount,
                        text = text
                    )
                )
            } catch (e: Exception) {
                onLog(LogLevel.ERROR, "[!] تعذر قراءة ${picked.displayName}: ${e.message}")
            }
        }
        onProgress(1f, "")
        return results
    }

    fun mergePickedPdfsToTemp(
        pickedPdfs: List<PickedPdfFile>,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): File? {
        if (pickedPdfs.size < 2) return null
        ensurePdfBox()
        val tempOut = File.createTempFile("filecraft_picked_merge_", ".pdf", context.cacheDir)
        val tempInputs = mutableListOf<File>()
        return try {
            val merger = PDFMergerUtility()
            merger.destinationFileName = tempOut.absolutePath
            for (pdf in pickedPdfs) {
                if (isCancelled()) break
                val tmpIn = File.createTempFile("filecraft_picked_src_", ".pdf", context.cacheDir)
                val copied = saf.openDirectInputStream(Uri.parse(pdf.uriString))?.use { input ->
                    tmpIn.outputStream().use { out -> input.copyTo(out) }
                    true
                } ?: false
                if (copied) {
                    tempInputs.add(tmpIn)
                    merger.addSource(tmpIn)
                } else {
                    tmpIn.delete()
                    onLog(LogLevel.ERROR, "[!] تعذر قراءة ${pdf.displayName}")
                }
            }
            if (isCancelled() || tempInputs.size < 2) {
                tempOut.delete()
                null
            } else {
                merger.mergeDocuments(null)
                onLog(LogLevel.SUCCESS, "[✓] تم دمج ${tempInputs.size} ملف PDF محليًا — جاهز للحفظ.")
                tempOut
            }
        } catch (e: Exception) {
            tempOut.delete()
            onLog(LogLevel.ERROR, "[!] تعذر دمج الملفات المحددة: ${e.message}")
            null
        } finally {
            tempInputs.forEach { it.delete() }
        }
    }

    fun writeTextToUri(text: String, destUri: Uri): Boolean {
        return try {
            saf.openDirectOutputStream(destUri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun writeTempFileToUri(tempFile: File, destUri: Uri): Boolean {
        return try {
            saf.openDirectOutputStream(destUri)?.use { out ->
                tempFile.inputStream().use { inp -> inp.copyTo(out) }
                out.flush()
                true
            } ?: false
        } catch (_: Exception) {
            false
        } finally {
            tempFile.delete()
        }
    }

    fun writeExtractedResultsToFolder(
        results: List<PdfExtractResult>,
        treeUri: Uri,
        onLog: (LogLevel, String) -> Unit
    ): Int {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        var saved = 0
        for (res in results) {
            val ok = saf.createNewFileAndWrite(
                treeUri = treeUri,
                parentDocId = rootDocId,
                mimeType = "text/plain",
                displayName = res.suggestedTxtName
            ) { out ->
                out.write(res.text.toByteArray(Charsets.UTF_8))
            }
            if (ok) {
                saved++
                onLog(LogLevel.SUCCESS, "[✓] تم حفظ: ${res.suggestedTxtName}")
            } else {
                onLog(LogLevel.ERROR, "[!] تعذر حفظ: ${res.suggestedTxtName}")
            }
        }
        return saved
    }

    // =========================================================================
    // 4. CLEANUP & FLATTENING
    // =========================================================================
    fun planFlatten(
        rootUris: List<Uri>,
        isCancelled: () -> Boolean
    ): List<SafFileItem> {
        val toMove = mutableListOf<SafFileItem>()
        for (uri in rootUris) {
            if (isCancelled()) break
            val rootDocId = DocumentsContract.getTreeDocumentId(uri)
            val files = saf.scanFiles(uri, recursive = true, isCancelled = isCancelled)
            toMove.addAll(files.filter { it.parentDocumentId != rootDocId })
        }
        return toMove
    }

    fun executeFlatten(
        rootUris: List<Uri>,
        filesToFlatten: List<SafFileItem>,
        autoCleanEmpty: Boolean,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): UndoBatch? {
        val undoEntries = mutableListOf<UndoMoveEntry>()
        var moved = 0
        for (file in filesToFlatten) {
            if (isCancelled()) break
            val treeUri = Uri.parse(file.treeUriString)
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val desiredName = saf.resolveCollisionFreeName(
                treeUri = treeUri,
                dstParentDocId = rootDocId,
                originalName = file.name,
                uniqueKey = file.relativePath
            )
            val ok = saf.moveFile(
                treeUri = treeUri,
                fileDocId = file.documentId,
                srcParentDocId = file.parentDocumentId,
                dstParentDocId = rootDocId,
                currentName = file.name,
                desiredName = desiredName,
                mimeType = file.mimeType
            )
            if (ok) {
                moved++
                undoEntries.add(
                    UndoMoveEntry(
                        treeUriString = file.treeUriString,
                        currentParentDocId = rootDocId,
                        originalParentDocId = file.parentDocumentId,
                        originalName = file.name,
                        currentName = desiredName
                    )
                )
            }
        }
        onLog(LogLevel.SUCCESS, "[✓] تم تسطيح ونقل $moved ملف إلى المجلدات الرئيسية.")
        if (autoCleanEmpty && !isCancelled()) {
            var removed = 0
            rootUris.forEach { removed += saf.deleteEmptySubdirectories(it, emptySet(), isCancelled) }
            if (removed > 0) onLog(LogLevel.INFO, "[🧹] تم حذف $removed مجلد فارغ بعد التسطيح.")
        }
        return if (undoEntries.isNotEmpty()) {
            UndoBatch(
                timestampLabel = nowStamp(),
                operationName = "تسطيح المجلدات",
                entries = undoEntries
            )
        } else null
    }

    fun executeCleanEmptyDirs(
        rootUris: List<Uri>,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ) {
        var total = 0
        for (uri in rootUris) {
            if (isCancelled()) break
            total += saf.deleteEmptySubdirectories(uri, emptySet(), isCancelled)
        }
        onLog(LogLevel.SUCCESS, "[✓] تم حذف $total مجلد فارغ في المجموع.")
    }

    // =========================================================================
    // 5. CUSTOM RULES SORTING
    // =========================================================================
    fun planCustomRulesSort(
        rootUris: List<Uri>,
        pickedFiles: List<PickedSourceFile> = emptyList(),
        rules: List<SortingRule>,
        recursive: Boolean,
        unmatchedPolicy: UnmatchedPolicy,
        isCancelled: () -> Boolean
    ): List<Pair<SafFileItem, String>> {
        val plan = mutableListOf<Pair<SafFileItem, String>>()
        val targetSet = rules.map { it.targetFolder.trim() }.toMutableSet()
        if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) {
            targetSet.add("Other_Files")
        }

        for (uri in rootUris) {
            if (isCancelled()) break
            val rootName = saf.getTreeDisplayName(uri)
            val files = saf.scanFiles(uri, recursive, isCancelled)
            for (file in files) {
                if (isCancelled()) break
                val relAfterRoot = file.relativePath.removePrefix("$rootName/")
                val topSeg = relAfterRoot.substringBefore('/')
                if (relAfterRoot.contains('/') && targetSet.contains(topSeg)) {
                    continue
                }
                val matchedRule = rules.firstOrNull { it.matches(file.name, file.relativePath) }
                val destFolder = matchedRule?.targetFolder
                    ?: if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) "Other_Files" else null
                if (destFolder != null) {
                    plan.add(file to destFolder)
                }
            }
        }
        val destTree = rootUris.firstOrNull()?.toString().orEmpty()
        if (destTree.isNotEmpty()) {
            for (picked in pickedFiles) {
                if (isCancelled()) break
                val relPath = "Picked/${picked.displayName}"
                val matchedRule = rules.firstOrNull { it.matches(picked.displayName, relPath) }
                val destFolder = matchedRule?.targetFolder
                    ?: if (unmatchedPolicy == UnmatchedPolicy.MOVE_TO_OTHER_FILES) "Other_Files" else null
                if (destFolder != null) {
                    val item = SafFileItem(
                        treeUriString = destTree,
                        documentId = picked.uriString,
                        parentDocumentId = "",
                        name = picked.displayName,
                        relativePath = relPath,
                        sizeBytes = picked.sizeBytes,
                        mimeType = picked.mimeType
                    )
                    plan.add(item to destFolder)
                }
            }
        }
        return plan
    }

    // =========================================================================
    // UNDO JOURNAL RESTORATION
    // =========================================================================
    fun executeUndoBatch(
        batch: UndoBatch,
        isCancelled: () -> Boolean,
        onLog: (LogLevel, String) -> Unit
    ): Int {
        var restored = 0
        for (entry in batch.entries.reversed()) {
            if (isCancelled()) break
            val treeUri = Uri.parse(entry.treeUriString)
            val currentDocId = saf.findChildByName(treeUri, entry.currentParentDocId, entry.currentName)
            if (currentDocId == null) {
                onLog(LogLevel.WARN, "[!] تعذر العثور على ${entry.currentName} للتراجع.")
                continue
            }
            val ok = saf.moveFile(
                treeUri = treeUri,
                fileDocId = currentDocId,
                srcParentDocId = entry.currentParentDocId,
                dstParentDocId = entry.originalParentDocId,
                currentName = entry.currentName,
                desiredName = entry.originalName,
                mimeType = "application/octet-stream"
            )
            if (ok) restored++
        }
        onLog(LogLevel.SUCCESS, "[↩️] تم التراجع عن ${batch.operationName}: استعادة $restored/${batch.entries.size} ملف.")
        return restored
    }
}
-e \n\n========================================\nFILE: ./app/src/main/java/com/example/engine/SafFileSystem.kt\n========================================
package com.example.engine

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import com.example.model.SafFileItem
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

enum class QuickFolderTarget(val docPath: String) {
    CAMERA("DCIM/Camera"),
    DCIM("DCIM"),
    PICTURES("Pictures"),
    DOCUMENTS("Documents"),
    DOWNLOADS("Download")
}

data class SafDirNode(
    val documentId: String,
    val parentDocumentId: String?,
    val name: String,
    val relativePath: String
)

object HashingEngine {

    fun partialHash(input: InputStream, sizeBytes: Long): String {
        val digest = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(8192)
        val read = input.read(buffer)
        if (read > 0) {
            digest.update(buffer, 0, read)
        }
        digest.update(sizeBytes.toString().toByteArray(Charsets.UTF_8))
        return digest.digest().toHexString()
    }

    fun fullContentHash(input: InputStream, isCancelled: () -> Boolean): String? {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            if (isCancelled()) return null
            val read = input.read(buffer)
            if (read == -1) break
            if (read > 0) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    fun shortPathHash(path: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val bytes = digest.digest(path.toByteArray(Charsets.UTF_8))
        return bytes.toHexString().take(6)
    }

    /**
     * Computes a 64-bit Difference Hash (dHash) from a 9x8 grayscale luminance array.
     * Row-major order: index = y * 9 + x, for y in 0..7 and x in 0..8.
     */
    fun computeDHashFromLuminance(luma9x8: IntArray): Long {
        require(luma9x8.size == 72) { "Expected 9x8 (72) luminance samples" }
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            val rowOffset = y * 9
            for (x in 0 until 8) {
                if (luma9x8[rowOffset + x] > luma9x8[rowOffset + x + 1]) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    fun similarityPercent(hashA: Long, hashB: Long): Int {
        val dist = hammingDistance(hashA, hashB)
        return (((64 - dist) / 64.0) * 100.0).roundToInt().coerceIn(0, 100)
    }

    private fun ByteArray.toHexString(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) {
            val i = b.toInt() and 0xFF
            if (i < 16) sb.append('0')
            sb.append(i.toString(16))
        }
        return sb.toString()
    }
}

class SafFileSystem(private val context: Context) {

    private val resolver: ContentResolver = context.contentResolver

    companion object {
        fun buildQuickFolderInitialUri(target: QuickFolderTarget): Uri? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
            return runCatching {
                DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:${target.docPath}"
                )
            }.getOrNull()
        }
    }

    fun getTreeDisplayName(treeUri: Uri): String {
        return try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
            treeDocId.substringAfterLast(':').ifBlank { treeUri.lastPathSegment ?: "Folder" }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed to read display name for $treeUri", e)
            treeUri.lastPathSegment ?: "Folder"
        }
    }

    fun listImmediateChildren(
        treeUri: Uri,
        parentDocId: String
    ): List<Triple<String, String, Triple<String, Long, Boolean>>> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )
        val items = mutableListOf<Triple<String, String, Triple<String, Long, Boolean>>>()
        try {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) ?: continue else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: continue else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    items.add(Triple(docId, name, Triple(mime, size, isDir)))
                }
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Error listing children for $parentDocId", e)
        }
        return items
    }

    fun scanFiles(
        treeUri: Uri,
        recursive: Boolean,
        isCancelled: () -> Boolean,
        onVisitedCount: ((Int) -> Unit)? = null
    ): List<SafFileItem> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = getTreeDisplayName(treeUri)
        val result = mutableListOf<SafFileItem>()
        val stack = ArrayDeque<Pair<String, String>>()
        stack.addLast(rootDocId to rootName)

        var visited = 0
        while (stack.isNotEmpty()) {
            if (isCancelled()) break
            val (currentDocId, currentPath) = stack.removeLast()
            val children = listImmediateChildren(treeUri, currentDocId)
            for ((docId, name, meta) in children) {
                if (isCancelled()) break
                val (mime, size, isDir) = meta
                val relPath = "$currentPath/$name"
                if (isDir) {
                    if (recursive) {
                        stack.addLast(docId to relPath)
                    }
                } else {
                    result.add(
                        SafFileItem(
                            treeUriString = treeUri.toString(),
                            documentId = docId,
                            parentDocumentId = currentDocId,
                            name = name,
                            relativePath = relPath,
                            sizeBytes = size,
                            mimeType = mime
                        )
                    )
                    visited++
                    if (onVisitedCount != null && visited % 250 == 0) {
                        onVisitedCount(visited)
                    }
                }
            }
        }
        return result
    }

    fun scanDirectoriesBottomUp(
        treeUri: Uri,
        recursive: Boolean,
        isCancelled: () -> Boolean
    ): List<SafDirNode> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = getTreeDisplayName(treeUri)
        val allDirs = mutableListOf<SafDirNode>()
        val queue = ArrayDeque<SafDirNode>()
        val rootNode = SafDirNode(rootDocId, null, rootName, rootName)
        queue.addLast(rootNode)
        allDirs.add(rootNode)

        while (queue.isNotEmpty()) {
            if (isCancelled()) break
            val current = queue.removeFirst()
            if (!recursive && current.documentId != rootDocId) continue
            val children = listImmediateChildren(treeUri, current.documentId)
            for ((docId, name, meta) in children) {
                if (isCancelled()) break
                if (meta.third) {
                    val childNode = SafDirNode(
                        documentId = docId,
                        parentDocumentId = current.documentId,
                        name = name,
                        relativePath = "${current.relativePath}/$name"
                    )
                    allDirs.add(childNode)
                    if (recursive) {
                        queue.addLast(childNode)
                    }
                }
            }
        }
        return allDirs
    }

    fun findOrCreateSubfolder(
        treeUri: Uri,
        parentDocId: String,
        folderPathName: String
    ): String? {
        val segments = folderPathName.replace("\\", "/")
            .split("/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        var currentParent = parentDocId
        for (segment in segments) {
            val existing = listImmediateChildren(treeUri, currentParent)
                .firstOrNull { (_, name, meta) -> meta.third && name == segment }
            if (existing != null) {
                currentParent = existing.first
            } else {
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, currentParent)
                val createdUri = try {
                    DocumentsContract.createDocument(
                        resolver,
                        parentUri,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        segment
                    )
                } catch (e: Exception) {
                    Log.e("SafFileSystem", "Failed to create folder $segment", e)
                    null
                } ?: return null
                currentParent = DocumentsContract.getDocumentId(createdUri)
            }
        }
        return currentParent
    }

    fun findChildByName(treeUri: Uri, parentDocId: String, name: String): String? {
        return listImmediateChildren(treeUri, parentDocId)
            .firstOrNull { (_, childName, _) -> childName == name }
            ?.first
    }

    fun resolveCollisionFreeName(
        treeUri: Uri,
        dstParentDocId: String,
        originalName: String,
        uniqueKey: String
    ): String {
        val existingNames = listImmediateChildren(treeUri, dstParentDocId).map { it.second }.toSet()
        if (!existingNames.contains(originalName)) return originalName
        val dotIdx = originalName.lastIndexOf('.')
        val base = if (dotIdx > 0) originalName.substring(0, dotIdx) else originalName
        val ext = if (dotIdx > 0) originalName.substring(dotIdx) else ""
        val suffix = HashingEngine.shortPathHash(uniqueKey)
        var candidate = "${base}_$suffix$ext"
        var counter = 1
        while (existingNames.contains(candidate)) {
            candidate = "${base}_${suffix}_$counter$ext"
            counter++
        }
        return candidate
    }

    fun moveFile(
        treeUri: Uri,
        fileDocId: String,
        srcParentDocId: String,
        dstParentDocId: String,
        currentName: String,
        desiredName: String,
        mimeType: String
    ): Boolean {
        if (srcParentDocId == dstParentDocId && currentName == desiredName) return true
        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, fileDocId)
        val srcParentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, srcParentDocId)
        val dstParentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dstParentDocId)

        // Try native SAF moveDocument first when name does not need to change
        if (currentName == desiredName) {
            try {
                val movedUri = DocumentsContract.moveDocument(
                    resolver,
                    fileUri,
                    srcParentUri,
                    dstParentUri
                )
                if (movedUri != null) return true
            } catch (_: Exception) {
                // Fallback to stream copy + delete
            }
        }

        val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
        val newUri = try {
            DocumentsContract.createDocument(resolver, dstParentUri, resolvedMime, desiredName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Create destination doc failed: $desiredName", e)
            null
        } ?: return false

        val copied = try {
            resolver.openInputStream(fileUri)?.use { input ->
                resolver.openOutputStream(newUri)?.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Copy failed for $currentName", e)
            false
        }

        if (!copied) {
            try {
                DocumentsContract.deleteDocument(resolver, newUri)
            } catch (_: Exception) {
            }
            return false
        }

        return try {
            DocumentsContract.deleteDocument(resolver, fileUri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Delete source after copy failed for $currentName", e)
            false
        }
    }

    fun deleteFile(treeUri: Uri, docId: String): Boolean {
        return try {
            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            DocumentsContract.deleteDocument(resolver, uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Delete failed for $docId", e)
            false
        }
    }

    fun deleteEmptySubdirectories(
        treeUri: Uri,
        keepDocIds: Set<String>,
        isCancelled: () -> Boolean
    ): Int {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val allDirs = scanDirectoriesBottomUp(treeUri, recursive = true, isCancelled = isCancelled)
        // Deepest paths first
        val sortedDirs = allDirs
            .filter { it.documentId != rootDocId }
            .sortedByDescending { it.relativePath.count { ch -> ch == '/' } }

        var deleted = 0
        for (dir in sortedDirs) {
            if (isCancelled()) break
            if (keepDocIds.contains(dir.documentId)) continue
            val children = listImmediateChildren(treeUri, dir.documentId)
            if (children.isEmpty()) {
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dir.documentId)
                try {
                    if (DocumentsContract.deleteDocument(resolver, uri)) {
                        deleted++
                    }
                } catch (_: Exception) {
                }
            }
        }
        return deleted
    }

    fun createNewFileAndWrite(
        treeUri: Uri,
        parentDocId: String,
        mimeType: String,
        displayName: String,
        writer: (OutputStream) -> Unit
    ): Boolean {
        val existingId = findChildByName(treeUri, parentDocId, displayName)
        if (existingId != null) {
            deleteFile(treeUri, existingId)
        }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val docUri = try {
            DocumentsContract.createDocument(resolver, parentUri, mimeType, displayName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed to create $displayName", e)
            null
        } ?: return false

        return try {
            resolver.openOutputStream(docUri)?.use { out ->
                writer(out)
                out.flush()
                true
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed to write $displayName", e)
            false
        }
    }

    fun openInputStream(treeUri: Uri, docId: String): InputStream? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        return try {
            resolver.openInputStream(docUri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open stream for $docId", e)
            null
        }
    }

    fun openDirectInputStream(uri: Uri): InputStream? {
        return try {
            resolver.openInputStream(uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open direct input stream for $uri", e)
            null
        }
    }

    fun openDirectOutputStream(uri: Uri): OutputStream? {
        return try {
            resolver.openOutputStream(uri)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Cannot open direct output stream for $uri", e)
            null
        }
    }

    fun getSingleDocumentMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "document.pdf"
        var size = 0L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val queriedName = cursor.getString(nameIdx)
                        if (!queriedName.isNullOrBlank()) name = queriedName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed querying metadata for $uri", e)
        }
        return name to size
    }

    fun decodeImageBoundsAndDHash(treeUri: Uri, docId: String): Triple<Long, Int, Int>? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > 128 && origH / sampleSize > 128) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            if (scaled !== decoded) {
                decoded.recycle()
            }
            try {
                val pixels = IntArray(72)
                scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
                val luma = IntArray(72) { idx ->
                    val c = pixels[idx]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    ((299 * r + 587 * g + 114 * b) / 1000)
                }
                val dHash = HashingEngine.computeDHashFromLuminance(luma)
                Triple(dHash, origW, origH)
            } finally {
                scaled.recycle()
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed computing dHash for $docId", e)
            null
        }
    }

    fun loadThumbnailBitmap(treeUri: Uri, docId: String, maxSizePx: Int = 240): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInputStream(treeUri, docId)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        val maxDim = max(origW, origH)
        while (maxDim / sampleSize > maxSizePx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return try {
            openInputStream(treeUri, docId)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed loading thumbnail for $docId", e)
            null
        }
    }

    fun getSingleDocumentMetaWithMime(uri: Uri): Triple<String, Long, String> {
        val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty()
        var name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null }
            ?: if (mime.startsWith("image/", ignoreCase = true)) "photo.jpg" else "file"
        var size = 0L
        try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val queriedName = cursor.getString(nameIdx)
                        if (!queriedName.isNullOrBlank()) name = queriedName
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed querying metadata for $uri", e)
        }
        if (size <= 0L) {
            size = runCatching {
                openDirectInputStream(uri)?.use { input ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val r = input.read(buf)
                        if (r <= 0) break
                        total += r
                    }
                    total
                } ?: 0L
            }.getOrDefault(0L)
        }
        return Triple(name, size, mime)
    }

    fun decodeImageBoundsAndDHashDirect(uri: Uri): Triple<Long, Int, Int>? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > 128 && origH / sampleSize > 128) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            val scaled = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            if (scaled !== decoded) decoded.recycle()
            try {
                val pixels = IntArray(72)
                scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
                val luma = IntArray(72) { idx ->
                    val c = pixels[idx]
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    ((299 * r + 587 * g + 114 * b) / 1000)
                }
                val dHash = HashingEngine.computeDHashFromLuminance(luma)
                Triple(dHash, origW, origH)
            } finally {
                scaled.recycle()
            }
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed computing direct dHash for $uri", e)
            null
        }
    }

    fun loadThumbnailBitmapDirect(uri: Uri, maxSizePx: Int = 240): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openDirectInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        val maxDim = max(origW, origH)
        while (maxDim / sampleSize > maxSizePx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return try {
            openDirectInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w("SafFileSystem", "Failed loading direct thumbnail for $uri", e)
            null
        }
    }

    fun deleteDirectUri(uri: Uri): Boolean {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            val deletedDoc = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
            if (deletedDoc) return true
        }
        return runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }

    fun copyDirectUriToFolder(
        srcUri: Uri,
        dstTreeUri: Uri,
        dstParentDocId: String,
        desiredName: String,
        mimeType: String
    ): Boolean {
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(dstTreeUri, dstParentDocId)
        val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
        val newUri = try {
            DocumentsContract.createDocument(resolver, parentUri, resolvedMime, desiredName)
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed creating dest file $desiredName", e)
            null
        } ?: return false

        val copied = try {
            openDirectInputStream(srcUri)?.use { input ->
                resolver.openOutputStream(newUri)?.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            Log.e("SafFileSystem", "Failed copying direct file $desiredName", e)
            false
        }
        if (!copied) {
            runCatching { DocumentsContract.deleteDocument(resolver, newUri) }
        }
        return copied
    }
}
-e \n\n========================================\nFILE: ./web/config.js\n========================================
/**
 * TidyBoxHub Web Configuration
 * Powered by Cloudflare Pages + Cloudflare R2 + Paddle (Merchant of Record) + Firebase.
 */
window.TIDYBOXHUB_CONFIG = {
  brandName: "TidyBoxHub",
  supportEmail: "ahmedsamara1277@gmail.com",
  defaultLanguage: "en", // "en" (Global default) or "ar"

  // Set "owner/repo" once pushed to GitHub (auto-filled during GitHub Pages deploy)
  // so macOS (.dmg), Windows (.exe), and Android (.apk) download directly from Releases.
  githubRepo: "ahmedsamara1277/TidyBoxHub",

  // Optional custom URLs (overrides GitHub Releases, e.g. Cloudflare R2 / Google Play)
  downloads: {
    macos: "",
    windows: "",
    android: ""
  },

  // Paddle (Merchant of Record) checkout links
  checkout: {
    proMonthly: "", // $7.99 / month
    proAnnual: "",  // $44.99 / year
    lifetime: "",   // $49.99 one-time
    teams: ""       // $4 / user / month
  },

  // Firebase Web client identifiers matching the provisioned Android backend
  firebase: {
    apiKey: "AIzaSyDuUDmr9_FE5OuaetbcS6nqge-dJgn-8g0",
    authDomain: "gen-lang-client-0897197190.firebaseapp.com",
    projectId: "gen-lang-client-0897197190",
    storageBucket: "gen-lang-client-0897197190.firebasestorage.app",
    messagingSenderId: "352499755255",
    appId: "1:352499755255:android:40d12a9a70a62b10308bf2",
    databaseId: "ai-studio-android-remixfil-b11ed2f9-004e-4635-b7eb-b66ea83e5291"
  }
};
-e \n\n========================================\nFILE: ./web/app.js\n========================================
(function () {
  const cfg = window.TIDYBOXHUB_CONFIG || { downloads: {}, checkout: {} };

  // Capture UTM launch attribution (Product Hunt / Show HN / Reddit)
  (function captureUtmParams() {
    try {
      const params = new URLSearchParams(window.location.search);
      const utmKeys = ["utm_source", "utm_medium", "utm_campaign", "utm_content"];
      const stored = JSON.parse(sessionStorage.getItem("tidyboxhub_utm") || "{}");
      let changed = false;
      utmKeys.forEach((k) => {
        const v = params.get(k);
        if (v) {
          stored[k] = v;
          changed = true;
        }
      });
      if (changed) sessionStorage.setItem("tidyboxhub_utm", JSON.stringify(stored));
    } catch (_e) {}
  })();

  function appendUtm(url) {
    try {
      const stored = JSON.parse(sessionStorage.getItem("tidyboxhub_utm") || "{}");
      const entries = Object.entries(stored);
      if (!entries.length) return url;
      const u = new URL(url, window.location.href);
      entries.forEach(([k, v]) => {
        if (!u.searchParams.has(k)) u.searchParams.set(k, v);
      });
      return u.toString();
    } catch (_e) {
      return url;
    }
  }

  const I18N = {
    en: {
      page_title: "TidyBoxHub — Private File Engineering & Offline PDF Studio",
      nav_features: "Features",
      nav_compare: "Compare",
      nav_downloads: "Downloads",
      nav_pricing: "Pricing",
      nav_faq: "FAQ",
      nav_account: "Account",
      nav_signin: "Sign In",
      nav_cta: "Download",
      hero_badge: "100% Local-First • Zero Cloud Uploads",
      hero_title_1: "Organize every folder.",
      hero_title_2: "Keep every file private.",
      hero_subtitle:
        "One fast desktop and mobile engine that unifies smart sorting rules, exact & visual photo deduplication, and offline PDF automation across macOS, Windows, and Android.",
      hero_cta_primary: "Download Free",
      hero_cta_secondary: "Lifetime License — $49.99",
      m1_label: "Uploaded to any server",
      m2_label: "Preview before disk writes",
      m3_label: "Full Undo Journal",
      sim_title: "Interactive Demo • ~/Downloads",
      sim_btn_chaos: "1. Unsorted",
      sim_btn_dry: "2. Dry-Run",
      sim_btn_clean: "3. Organized",
      sim_action_btn: "Run Dry-Run →",
      feat_kicker: "Built for Precision",
      feat_title: "Four paid utilities unified in one local engine",
      feat_subtitle: "Replace scattered folder organizers, duplicate photo finders, and cloud PDF subscriptions with one consistent workflow.",
      f1_title: "Byte-Exact SHA-256 / BLAKE2b",
      f1_desc: "Three-stage hashing pipeline (File Size, 8KB Partial Hash, Full Hash) detects exact duplicates regardless of filename.",
      f2_title: "Visual Photo Similarity (dHash)",
      f2_desc: "Perceptual 64-bit dHash catches resized and re-compressed duplicates while automatically preserving the highest-resolution original.",
      f3_title: "Offline PDF Automation",
      f3_desc: "Pick a single PDF for instant UTF-8 text extraction or batch merge folders locally with zero upload limits.",
      f4_title: "Smart Sort & Portable JSON Rules",
      f4_desc: "Auto-classify legal documents, IDs, and media, or share priority-ordered JSON rule packs across Mac, Windows, and Android.",
      f5_title: "Dry-Run + 1-Click Undo Journal",
      f5_desc: "Inspect every planned file move, merge, or deletion before execution, backed by a persistent one-click restore log.",
      f6_title: "Native Reliability Across OS",
      f6_desc: "Unlike browser apps blocked by Safari and Firefox, our native desktop and Android SAF apps run reliably on 100% of devices.",
      cmp_kicker: "Transparent Comparison",
      cmp_title: "How TidyBoxHub stacks up",
      cmp_subtitle: "A direct comparison against leading desktop organizers and cloud PDF suites.",
      cmp_col_feat: "Capability / Privacy",
      cmp_r1: "100% Local Processing (Zero Cloud)",
      cmp_r2: "Dry-Run Preview + 1-Click Undo",
      cmp_r3: "Visual Photo Similarity (dHash)",
      cmp_r4: "Offline PDF Merge & Text Extract",
      cmp_r5: "Supported Platforms",
      cmp_r6: "One-Time Lifetime Option",
      cmp_100: "Yes (100%)",
      cmp_yes: "Yes",
      cmp_no: "No",
      cmp_cloud: "Cloud Upload",
      cmp_yes_both: "Both Included",
      cmp_no_preview: "No Preview",
      cmp_no_rules: "No Sort Rules",
      cmp_mac_only: "Mac Only",
      cmp_win_only: "Windows Only",
      cmp_all_os: "Mac + Win + Android",
      cmp_web_cloud: "Web / Cloud",
      cmp_daily_limit: "Task / Size Caps",
      cmp_life_tidy: "$49.99 (3 devices)",
      cmp_life_fj: "$50 (Windows)",
      cmp_life_hazel: "$42 (Mac only)",
      cmp_life_cmm: "$89.95 (1 major ver.)",
      cmp_sub_only: "Subscription Only",
      dl_kicker: "Native Installers",
      dl_title: "Download TidyBoxHub for every device",
      dl_subtitle: "Fast native performance offline without browser file-picker restrictions.",
      dl_mac_title: "TidyBoxHub for Mac",
      dl_mac_desc: "Native macOS bundle (TidyBoxHub.dmg) with offline PyMuPDF processing and Finder integration.",
      dl_mac_btn: "Download .DMG",
      dl_win_title: "TidyBoxHub for Windows",
      dl_win_desc: "Single-file TidyBoxHub.exe with Windows long-path support and multi-folder automation.",
      dl_win_btn: "Download .EXE",
      dl_and_title: "TidyBoxHub for Android",
      dl_and_desc: "Material 3 Jetpack Compose app with bilingual UI and zero-permission Storage Access Framework.",
      dl_and_btn: "Get on Android",
      price_kicker: "Simple, Transparent Pricing",
      price_title: "Start free, or own it forever for $49.99",
      price_subtitle: "Desktop checkout managed by Paddle (Merchant of Record) with global VAT/GST handling built in.",
      bill_annual: "Annual",
      bill_monthly: "Monthly",
      bill_save: "Save 53% with Annual ($44.99/yr)",
      p1_name: "Free",
      p1_tag: "No harsh 2-task daily limit",
      p1_period: "forever",
      p1_f1: "Basic cleanup & exact dedup",
      p1_f2: "Reasonable PDF file size cap",
      p1_f3: "1 custom sorting rule",
      p1_f4: "Full Dry-Run preview included",
      p1_cta: "Download Free",
      p2_badge: "Most Popular",
      p2_name: "Pro",
      p2_tag: "Lower than Smallpdf & Sortio",
      p2_period_year: "/ year ($3.75/mo)",
      p2_period_month: "/ month",
      p2_f1: "Unlimited rules & folder batches",
      p2_f2: "Visual dHash duplicate photo finder",
      p2_f3: "Batch PDF merge & UTF-8 extract",
      p2_f4: "JSON rule import/export sync",
      p2_f5: "Covers Mac + Windows + Android",
      p2_cta: "Upgrade to Pro",
      p3_name: "Lifetime",
      p3_tag: "One-time desktop ownership",
      p3_period: "one-time",
      p3_f1: "Permanent key for 2–3 devices",
      p3_f2: "Works on Windows & macOS",
      p3_f3: "All Pro tools, zero recurring fees",
      p3_f4: "Minor updates for current version",
      p3_cta: "Buy Lifetime — $49.99",
      p4_name: "Team & Legal",
      p4_tag: "For law, medical & finance teams",
      p4_period: "/ user / mo ($39/yr)",
      p4_f1: "Centralized license management",
      p4_f2: "100% local zero-upload compliance",
      p4_f3: "Official B2B invoicing via Paddle",
      p4_f4: "Priority support & shared JSON packs",
      p4_cta: "Choose Team",
      faq_kicker: "FAQ",
      faq_title: "Clear answers on privacy & licensing",
      faq1_q: "Why ship native Mac, Windows, and Android apps instead of a browser-only tool?",
      faq1_a: "Safari and Firefox block direct folder access APIs (showDirectoryPicker), leaving roughly 23% of browser users unsupported. Native apps run reliably offline for 100% of users.",
      faq2_q: "Do my sensitive PDFs or photos ever leave my device?",
      faq2_a: "Never. Hashing, perceptual dHash photo comparison, PDF merging/extraction, and file sorting execute 100% locally on your CPU with zero server uploads.",
      faq3_q: "What is the difference between Pro Annual and Lifetime ($49.99)?",
      faq3_a: "Lifetime ($49.99 one-time) grants permanent ownership of the current major release on 2–3 personal Windows or Mac devices, while Pro includes ongoing upgrades across desktop and mobile.",
      faq4_q: "How do Dry-Run and the Undo Journal protect my folders?",
      faq4_a: "Dry-Run shows a complete preview of every planned move, merge, or deletion before touching disk, and every move batch is recorded in a local Undo Journal for 1-click restoration.",
      foot_account: "Account Portal",
      foot_privacy: "Privacy Policy",
      foot_terms: "Terms of Service",
      foot_refund: "Refund Policy",
      foot_contact: "Contact",
      foot_copy: "© 2026 TidyBoxHub. All rights reserved.",
      modal_close: "Close",
      modal_dl_title: "Configure Release URL",
      modal_dl_body: "Add your release URL in web/config.js to enable direct download for:",
      modal_pay_title: "Connect Paddle Checkout",
      modal_pay_body: "Add your Paddle checkout link in web/config.js to activate purchases for:"
    },
    ar: {
      page_title: "TidyBoxHub — هندسة الملفات الذكية ومعالجة PDF محلياً",
      nav_features: "المزايا",
      nav_compare: "المقارنة",
      nav_downloads: "التحميل",
      nav_pricing: "الأسعار",
      nav_faq: "الأسئلة",
      nav_account: "الحساب",
      nav_signin: "دخول",
      nav_cta: "حمّل التطبيق",
      hero_badge: "معالجة محلية 100% • صفر رفع للسحابة",
      hero_title_1: "رتّب كل مجلد.",
      hero_title_2: "واحفظ خصوصية كل ملف.",
      hero_subtitle:
        "محرك محلي فائق السرعة يجمع قواعد الفرز الذكية، كشف التكرارات والصور المتشابهة بصرياً، ومعالجة PDF الكاملة على Mac وWindows وAndroid دون اتصال.",
      hero_cta_primary: "تنزيل مجاني",
      hero_cta_secondary: "رخصة مدى الحياة — $49.99",
      m1_label: "بيانات تُرفع لأي خادم",
      m2_label: "معاينة قبل تعديل القرص",
      m3_label: "سجل تراجع فوري كامل",
      sim_title: "محاكاة تفاعلية • ~/Downloads",
      sim_btn_chaos: "1. قبل التنظيم",
      sim_btn_dry: "2. معاينة Dry-Run",
      sim_btn_clean: "3. بعد التنظيم",
      sim_action_btn: "تشغيل المعاينة ←",
      feat_kicker: "مصمم للدقة",
      feat_title: "أربع أدوات مدفوعة في محرك محلي واحد",
      feat_subtitle: "استغنِ عن تشتت برامج التنظيم وكشف التكرارات ومواقع PDF السحابية المكلفة.",
      f1_title: "تطابق تام SHA-256 / BLAKE2b",
      f1_desc: "فحص ثلاثي المراحل (الحجم، بصمة 8KB الجزئية، البصمة الكاملة) لاكتشاف التكرارات الحقيقية مهما تغير الاسم.",
      f2_title: "كشف الصور المتشابهة بصرياً (dHash)",
      f2_desc: "تقنية dHash تلتقط الصور المضغوطة والمعاد إرسالها مع الإبقاء تلقائياً على النسخة ذات الدقة الأعلى.",
      f3_title: "أتمتة PDF دون إنترنت",
      f3_desc: "اختر ملف PDF فردياً لاستخراج النص UTF-8 فوراً أو ادمج المجلدات محلياً دون حدود رفع.",
      f4_title: "فرز ذكي وقواعد JSON متزامنة",
      f4_desc: "تصنيف تلقائي للمستندات القانونية والهويات والميديا، مع مشاركة قواعد الأولوية بصيغة JSON عبر كل أجهزتك.",
      f5_title: "معاينة Dry-Run + تراجع بضغطة واحدة",
      f5_desc: "راجع كل عملية نقل أو دمج أو حذف قبل التنفيذ، مع سجل تراجع دائم لاستعادة الملفات فوراً.",
      f6_title: "موثوقية أصلية تتجاوز قيود المتصفح",
      f6_desc: "على عكس مواقع الويب التي يحجبها Safari وFirefox، تعمل تطبيقاتنا الأصلية بموثوقية 100% على كل الأجهزة.",
      cmp_kicker: "مقارنة شفافة",
      cmp_title: "كيف تتفوق TidyBoxHub على المنافسين",
      cmp_subtitle: "مقارنة مباشرة أمام أشهر برامج التنظيم وأدوات الـ PDF العالمية.",
      cmp_col_feat: "الميزة / الخصوصية",
      cmp_r1: "معالجة محلية 100% (صفر سحابة)",
      cmp_r2: "معاينة Dry-Run + تراجع فوري",
      cmp_r3: "كشف الصور المتشابهة بصرياً (dHash)",
      cmp_r4: "دمج واستخراج PDF دون إنترنت",
      cmp_r5: "المنصات المدعومة",
      cmp_r6: "خيار الشراء مدى الحياة",
      cmp_100: "نعم (100%)",
      cmp_yes: "نعم",
      cmp_no: "لا",
      cmp_cloud: "رفع سحابي",
      cmp_yes_both: "الاثنان معاً",
      cmp_no_preview: "بلا معاينة",
      cmp_no_rules: "بلا قواعد فرز",
      cmp_mac_only: "ماك فقط",
      cmp_win_only: "ويندوز فقط",
      cmp_all_os: "Mac + Win + Android",
      cmp_web_cloud: "ويب / سحابة",
      cmp_daily_limit: "حد مهام / حجم",
      cmp_life_tidy: "$49.99 (3 أجهزة)",
      cmp_life_fj: "$50 (ويندوز)",
      cmp_life_hazel: "$42 (ماك فقط)",
      cmp_life_cmm: "$89.95 (إصدار واحد)",
      cmp_sub_only: "اشتراك فقط",
      dl_kicker: "مثبتات أصلية",
      dl_title: "حمّل TidyBoxHub لجميع أجهزتك",
      dl_subtitle: "أداء محلي سريع دون إنترنت ودون قيود متصفحات الويب.",
      dl_mac_title: "TidyBoxHub لنظام Mac",
      dl_mac_desc: "حزمة أصلية (TidyBoxHub.dmg) تعمل محلياً مع محرك PyMuPDF وتكامل Finder.",
      dl_mac_btn: "تحميل .DMG",
      dl_win_title: "TidyBoxHub لنظام Windows",
      dl_win_desc: "ملف واحد TidyBoxHub.exe يدعم المسارات الطويلة ومعالجة المجلدات المتعددة.",
      dl_win_btn: "تحميل .EXE",
      dl_and_title: "TidyBoxHub لنظام Android",
      dl_and_desc: "تطبيق Jetpack Compose بواجهة عربية وإنجليزية مع صلاحيات SAF الآمنة تماماً.",
      dl_and_btn: "احصل عليه لأندرويد",
      price_kicker: "تسعير واضح وعادل",
      price_title: "ابدأ مجاناً، أو امتلكه مدى الحياة بـ $49.99",
      price_subtitle: "إدارة مدفوعات سطح المكتب عبر Paddle (Merchant of Record) لضمان الامتثال الضريبي العالمي.",
      bill_annual: "سنوي",
      bill_monthly: "شهري",
      bill_save: "وفّر 53% مع السنوي ($44.99/سنة)",
      p1_name: "المجانية",
      p1_tag: "دون حد يومي صارم لمهمتين",
      p1_period: "للأبد",
      p1_f1: "تنظيف أساسي وتطابق تام",
      p1_f2: "حد معقول لحجم ملفات PDF",
      p1_f3: "قاعدة فرز مخصصة واحدة",
      p1_f4: "معاينة كاملة Dry-Run",
      p1_cta: "تحميل مجاني",
      p2_badge: "الأكثر طلباً",
      p2_name: "الاحترافية (Pro)",
      p2_tag: "أقل سعراً من Smallpdf وSortio",
      p2_period_year: "/ سنة ($3.75/شهر)",
      p2_period_month: "/ شهر",
      p2_f1: "قواعد فرز ومجلدات غير محدودة",
      p2_f2: "كشف الصور المتشابهة dHash",
      p2_f3: "دمج واستخراج PDF بالدفعات",
      p2_f4: "استيراد/تصدير قواعد JSON",
      p2_f5: "يشمل Mac وWindows وAndroid",
      p2_cta: "اشترك في Pro",
      p3_name: "مدى الحياة",
      p3_tag: "ملكية دائمة لسطح المكتب",
      p3_period: "لمرة واحدة",
      p3_f1: "مفتاح دائم لـ 2–3 أجهزة",
      p3_f2: "يعمل على Windows وmacOS",
      p3_f3: "كل مزايا Pro بلا اشتراك شهري",
      p3_f4: "تحديثات فرعية للإصدار الحالي",
      p3_cta: "اشترِ مدى الحياة — $49.99",
      p4_name: "الفرق والقانوني",
      p4_tag: "لمكاتب المحاماة والمالية والطب",
      p4_period: "/ مستخدم / شهر ($39/سنة)",
      p4_f1: "إدارة تراخيص مركزية للفريق",
      p4_f2: "امتثال محلي 100% بلا رفع سحابي",
      p4_f3: "فواتير B2B رسمية عبر Paddle",
      p4_f4: "دعم أولوي وحزم JSON مشتركة",
      p4_cta: "خطة الشركات",
      faq_kicker: "الأسئلة الشائعة",
      faq_title: "إجابات واضحة حول الخصوصية والتراخيص",
      faq1_q: "لماذا تقدمون تطبيقات أصلية لـ Mac وWindows وAndroid بدلاً من تطبيق ويب فقط؟",
      faq1_a: "متصفحات Safari وFirefox تحجب واجهات الوصول المباشر للمجلدات، ما يترك 23% من المستخدمين بلا دعم؛ أما تطبيقاتنا الأصلية فتعمل بموثوقية 100% دون إنترنت.",
      faq2_q: "هل تغادر مستنداتي الحساسة أو صوري جهازي؟",
      faq2_a: "أبداً. جميع عمليات التجزئة، مقارنة الصور dHash، ودمج واستخراج PDF تتم 100% على معالج جهازك دون أي رفع سحابي.",
      faq3_q: "ما الفرق بين اشتراك Pro السنوي ورخصة مدى الحياة ($49.99)؟",
      faq3_a: "رخصة مدى الحياة ($49.99 دفعة واحدة) تمنحك ملكية دائمة للإصدار الحالي على 2–3 أجهزة Windows أو Mac، بينما تشمل Pro التحديثات المستمرة لجميع المنصات.",
      faq4_q: "كيف تحمي ميزة Dry-Run وسجل التراجع مجلداتي؟",
      faq4_a: "تعرض Dry-Run خطة كاملة لكل عملية نقل أو دمج أو حذف قبل المساس بالقرص، ويُحفظ كل نقل في سجل تراجع محلي للاستعادة بضغطة واحدة.",
      foot_account: "بوابة الحساب",
      foot_privacy: "سياسة الخصوصية",
      foot_terms: "شروط الاستخدام",
      foot_refund: "سياسة الاسترداد",
      foot_contact: "تواصل معنا",
      foot_copy: "© 2026 TidyBoxHub. جميع الحقوق محفوظة.",
      modal_close: "إغلاق",
      modal_dl_title: "إعداد رابط التحميل",
      modal_dl_body: "أضف رابط الإصدار في ملف web/config.js لتفعيل التحميل المباشر لـ:",
      modal_pay_title: "ربط بوابة الدفع Paddle",
      modal_pay_body: "أضف رابط الدفع من Paddle في ملف web/config.js لتفعيل الشراء لـ:"
    }
  };

  const SIM_STATES = {
    chaos: {
      progress: "18%",
      enStatus: "4 unsorted files • 1 visual duplicate • 410 KB reclaimable",
      arStatus: "4 ملفات غير منظمة • تكرار بصري مكتشف • 410 KB قابلة للتوفير",
      enNext: "Run Dry-Run →",
      arNext: "شغّل Dry-Run ←",
      nextStep: "dryrun",
      items: [
        { name: "Employment_Contract_2026.pdf", subEn: "Loose in Downloads/", subAr: "في المجلد العشوائي", badgeEn: "PDF", badgeAr: "PDF", cls: "" },
        { name: "IMG_8841_Original.jpg", subEn: "4032×3024 • 4.2 MB", subAr: "4032×3024 • 4.2 MB", badgeEn: "JPG", badgeAr: "JPG", cls: "" },
        { name: "IMG_8841_Compressed.jpg", subEn: "1280×960 • 410 KB", subAr: "1280×960 • 410 KB", badgeEn: "JPG", badgeAr: "JPG", cls: "" },
        { name: "Signed_Affidavit_Scan.pdf", subEn: "Unindexed legal scan", subAr: "مسح قانوني غير مفروز", badgeEn: "PDF", badgeAr: "PDF", cls: "" }
      ]
    },
    dryrun: {
      progress: "62%",
      enStatus: "Dry-Run: 0 disk writes • Review planned actions",
      arStatus: "Dry-Run: صفر تعديلات بعد • راجع الخطة المقترحة",
      enNext: "Execute Plan ✓",
      arNext: "تنفيذ الخطة ✓",
      nextStep: "clean",
      items: [
        { name: "Employment_Contract_2026.pdf", subEn: "Plan -> Move to Legal_and_IDs/", subAr: "خطة ← نقل إلى Legal_and_IDs/", badgeEn: "MOVE", badgeAr: "نقل", cls: "organized" },
        { name: "IMG_8841_Original.jpg", subEn: "Plan -> Keep highest resolution", subAr: "خطة ← إبقاء الدقة الأعلى", badgeEn: "KEEP", badgeAr: "احتفاظ", cls: "organized" },
        { name: "IMG_8841_Compressed.jpg", subEn: "97% dHash visual match -> Delete", subAr: "تطابق بصري 97% dHash ← حذف", badgeEn: "97% MATCH", badgeAr: "تطابق 97%", cls: "duplicate" },
        { name: "Signed_Affidavit_Scan.pdf", subEn: "Plan -> Merge + Extract UTF-8 TXT", subAr: "خطة ← دمج + استخراج نص TXT", badgeEn: "PDF+TXT", badgeAr: "PDF+TXT", cls: "organized" }
      ]
    },
    clean: {
      progress: "100%",
      enStatus: "Done in 0.4s • 410 KB reclaimed • Undo ready",
      arStatus: "اكتمل خلال 0.4 ثانية • تم توفير 410 KB • التراجع جاهز",
      enNext: "Replay Demo ↺",
      arNext: "إعادة العرض ↺",
      nextStep: "chaos",
      items: [
        { name: "Legal_and_IDs/ (2 PDFs)", subEn: "Indexed + UTF-8 text extracted", subAr: "مفروز + نص UTF-8 مستخرج", badgeEn: "SORTED", badgeAr: "مفروز", cls: "organized" },
        { name: "Media_and_Scans/IMG_8841_Original.jpg", subEn: "4032×3024 original preserved", subAr: "تم حفظ الدقة الأصلية فقط", badgeEn: "ORIGINAL", badgeAr: "الأصل", cls: "organized" },
        { name: "TidyBoxHub_Merged.pdf", subEn: "Merged locally (0 bytes uploaded)", subAr: "مدمج محلياً (صفر رفع)", badgeEn: "MERGED", badgeAr: "مدمج", cls: "organized" },
        { name: "Undo_Journal/batch_9a4f.json", subEn: "1-Click Undo checkpoint saved", subAr: "نقطة تراجع محفوظة", badgeEn: "UNDO READY", badgeAr: "تراجع جاهز", cls: "duplicate" }
      ]
    }
  };

  let savedLang = null;
  try {
    savedLang = localStorage.getItem("tidyboxhub_lang");
  } catch (_e) {}
  let currentLang = savedLang === "ar" || savedLang === "en" ? savedLang : (cfg.defaultLanguage === "ar" ? "ar" : "en");
  let billingMode = "annual";
  let currentSim = "chaos";

  function renderSimulator(mode) {
    currentSim = mode;
    const data = SIM_STATES[mode];
    const listEl = document.getElementById("simList");
    const statusEl = document.getElementById("simStatusText");
    const nextBtn = document.getElementById("simNextBtn");
    const fillEl = document.getElementById("simProgressFill");
    if (!listEl || !data) return;

    document.querySelectorAll(".sim-tab").forEach((b) => {
      b.classList.toggle("active", b.getAttribute("data-sim") === mode);
    });

    if (fillEl) fillEl.style.width = data.progress;

    listEl.innerHTML = data.items
      .map(
        (item, idx) => `
      <div class="sim-file ${item.cls}" style="animation-delay:${idx * 55}ms">
        <div>
          <strong class="mono" style="font-size:0.82rem; color:#fafafa;">${item.name}</strong>
          <div style="font-size:0.76rem; color:#a1a1aa;">${currentLang === "ar" ? item.subAr : item.subEn}</div>
        </div>
        <span class="sim-badge">${currentLang === "ar" ? item.badgeAr : item.badgeEn}</span>
      </div>`
      )
      .join("");

    if (statusEl) statusEl.textContent = currentLang === "ar" ? data.arStatus : data.enStatus;
    if (nextBtn) {
      nextBtn.textContent = currentLang === "ar" ? data.arNext : data.enNext;
      nextBtn.setAttribute("data-next-sim", data.nextStep);
    }
  }

  function applyLanguage(lang) {
    currentLang = lang;
    try {
      localStorage.setItem("tidyboxhub_lang", lang);
    } catch (_e) {}

    const dict = I18N[lang];
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === "ar" ? "rtl" : "ltr";

    const toggleLabel = document.getElementById("langToggleLabel");
    if (toggleLabel) toggleLabel.textContent = lang === "ar" ? "EN" : "العربية";

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (dict[key]) el.textContent = dict[key];
    });

    updateProPrice();
    renderSimulator(currentSim);
  }

  function updateProPrice() {
    const amountEl = document.getElementById("proPriceAmount");
    const periodEl = document.getElementById("proPricePeriod");
    const dict = I18N[currentLang];
    if (!amountEl || !periodEl) return;

    if (billingMode === "annual") {
      amountEl.textContent = "$44.99";
      periodEl.textContent = dict.p2_period_year;
    } else {
      amountEl.textContent = "$7.99";
      periodEl.textContent = dict.p2_period_month;
    }
  }

  function openHelperModal(title, body, codeSnippet) {
    const modal = document.getElementById("setupModal");
    document.getElementById("modalTitle").textContent = title;
    document.getElementById("modalBody").textContent = body;
    document.getElementById("modalCode").textContent = codeSnippet;
    modal.classList.add("open");
  }

  // Scroll progress bar + reveal observer
  window.addEventListener("scroll", () => {
    const bar = document.getElementById("scrollProgress");
    if (!bar) return;
    const h = document.documentElement;
    const max = h.scrollHeight - h.clientHeight;
    bar.style.width = max > 0 ? `${(h.scrollTop / max) * 100}%` : "0%";
  }, { passive: true });

  const revealEls = document.querySelectorAll("[data-reveal]");
  if ("IntersectionObserver" in window) {
    const io = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("revealed");
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    revealEls.forEach((el) => io.observe(el));
  } else {
    revealEls.forEach((el) => el.classList.add("revealed"));
  }

  document.getElementById("langToggleBtn")?.addEventListener("click", () => {
    applyLanguage(currentLang === "ar" ? "en" : "ar");
  });

  document.getElementById("billAnnualBtn")?.addEventListener("click", () => {
    billingMode = "annual";
    document.getElementById("billAnnualBtn").classList.add("active");
    document.getElementById("billMonthlyBtn").classList.remove("active");
    updateProPrice();
  });

  document.getElementById("billMonthlyBtn")?.addEventListener("click", () => {
    billingMode = "monthly";
    document.getElementById("billMonthlyBtn").classList.add("active");
    document.getElementById("billAnnualBtn").classList.remove("active");
    updateProPrice();
  });

  document.querySelectorAll(".sim-tab").forEach((btn) => {
    btn.addEventListener("click", () => renderSimulator(btn.getAttribute("data-sim")));
  });

  document.getElementById("simNextBtn")?.addEventListener("click", (e) => {
    const next = e.currentTarget.getAttribute("data-next-sim") || "dryrun";
    renderSimulator(next);
  });

  function resolveGithubRepo() {
    if (cfg.githubRepo && cfg.githubRepo.trim()) return cfg.githubRepo.trim();
    const host = window.location.hostname || "";
    if (host.endsWith(".github.io")) {
      const owner = host.split(".")[0];
      const seg = (window.location.pathname || "/").split("/").filter(Boolean)[0];
      if (owner && seg) return `${owner}/${seg}`;
    }
    return "";
  }

  function resolveDownloadUrl(platform) {
    const direct = (cfg.downloads && cfg.downloads[platform]) || "";
    if (direct.trim()) return direct.trim();
    const repo = resolveGithubRepo();
    if (!repo) return "";
    const assetMap = {
      macos: "TidyBoxHub.dmg",
      windows: "TidyBoxHub.exe",
      android: "TidyBoxHub-android.apk"
    };
    const asset = assetMap[platform];
    return asset ? `https://github.com/${repo}/releases/latest/download/${asset}` : "";
  }

  document.querySelectorAll("[data-download]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const platform = btn.getAttribute("data-download");
      const url = resolveDownloadUrl(platform);
      if (url) {
        window.open(appendUtm(url), "_blank", "noopener,noreferrer");
      } else {
        const dict = I18N[currentLang];
        const names = {
          macos: "TidyBoxHub.dmg (macOS)",
          windows: "TidyBoxHub.exe (Windows)",
          android: "TidyBoxHub-android.apk (Android)"
        };
        openHelperModal(
          dict.modal_dl_title,
          `${dict.modal_dl_body} ${names[platform] || platform}`,
          `// Set your GitHub repository in web/config.js:\ngithubRepo: "YOUR_GITHUB_USER/YOUR_REPO"`
        );
      }
    });
  });

  document.querySelectorAll("[data-checkout]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const plan = btn.getAttribute("data-checkout");
      const key = plan === "pro" ? (billingMode === "annual" ? "proAnnual" : "proMonthly") : plan;
      const url = (cfg.checkout && cfg.checkout[key]) || "";
      if (url.trim()) {
        window.open(appendUtm(url), "_blank", "noopener,noreferrer");
      } else {
        const dict = I18N[currentLang];
        openHelperModal(
          dict.modal_pay_title,
          `${dict.modal_pay_body} ${key}`,
          `checkout: {\n  ${key}: "https://buy.paddle.com/product/..."\n}`
        );
      }
    });
  });

  document.querySelectorAll(".faq-question").forEach((btn) => {
    btn.addEventListener("click", () => btn.closest(".faq-item")?.classList.toggle("open"));
  });

  document.getElementById("modalCloseBtn")?.addEventListener("click", () => {
    document.getElementById("setupModal")?.classList.remove("open");
  });
  document.getElementById("setupModal")?.addEventListener("click", (e) => {
    if (e.target === e.currentTarget) e.currentTarget.classList.remove("open");
  });

  if (cfg.supportEmail) {
    const mail = document.getElementById("supportMailLink");
    if (mail) mail.href = `mailto:${cfg.supportEmail}`;
  }

  applyLanguage(currentLang);
})();
-e \n\n========================================\nFILE: ./metadata.json\n========================================
{
  "name": "TidyBoxHub",
  "description": "TidyBoxHub — منظومة هندسة الملفات الذكية، كشف التكرارات والصور المتطابقة، ومعالجة PDF محلياً بخصوصية 100%.",
  "requestFramePermissions": [],
  "majorCapabilities": [
    "MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"
  ]
}-e \n\n========================================\nFILE: ./firestore.test.js\n========================================
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied read/write across users, devices, and rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rules").get());
});

test("UserProfile: owner create (FREE), valid partial update, and escalation/tamper guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching Kotlin payload (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update preserving userId, planTier, and createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ARABIC",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self-upgrade plan escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "LIFETIME",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject creating another user's profile with PRO tier
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      planTier: "PRO_ANNUAL",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or mutate Alice profile, devices, or rules", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      planTier: "FREE",
      preferredLanguage: "ENGLISH",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("devices").doc("dev_android_1").set({
      deviceName: "Pixel 9",
      platform: "ANDROID",
      appVersion: "1.0",
      lastSeenAt: created,
      createdAt: created,
    });
    await db.collection("users").doc(ALICE_UID).collection("rules").doc("rule_1").set({
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf, docx",
      targetFolder: "Documents",
      priorityOrder: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rules").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_1").update({
      targetFolder: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_android_1").delete()
  );
});

test("Devices & CloudRules: owner CRUD, list queries, and validation bounds pass/fail cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Device create + update + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("android_primary").set({
      deviceName: "Pixel 9 Pro",
      platform: "ANDROID",
      appVersion: "1.0",
      lastSeenAt: created,
      createdAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("android_primary").update({
      lastSeenAt: new Date(Date.now() - 1000),
      appVersion: "1.1",
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );

  // Cloud rule create + list + update + delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_contracts").set({
      ruleType: "FILENAME_KEYWORDS",
      rawValue: "contract, agreement",
      targetFolder: "Legal_and_IDs",
      priorityOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").orderBy("priorityOrder").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_contracts").update({
      priorityOrder: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_bad_ts").set({
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf",
      targetFolder: "PDFs",
      priorityOrder: 2,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject including explicit @DocumentId "id" key in rules payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rules").doc("rule_bad_id").set({
      id: "rule_bad_id",
      ruleType: "FILE_EXTENSIONS",
      rawValue: "pdf",
      targetFolder: "PDFs",
      priorityOrder: 2,
      createdAt: created,
      updatedAt: created,
    })
  );
});
-e \n\n========================================\nFILE: ./firebase.json\n========================================
{
  "firestore": [
    {
      "database": "ai-studio-android-remixfil-b11ed2f9-004e-4635-b7eb-b66ea83e5291",
      "rules": "firestore.rules"
    }
  ],
  "emulators": {
    "firestore": {
      "host": "127.0.0.1",
      "port": 8085
    },
    "ui": {
      "enabled": false
    }
  }
}
