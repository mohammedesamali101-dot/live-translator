package com.example.livetranslator

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    private val cameraPermission = Manifest.permission.CAMERA
    private val cameraPermissionGranted = mutableStateOf(false)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            cameraPermissionGranted.value = granted
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        cameraPermissionGranted.value = ContextCompat.checkSelfPermission(
            this,
            cameraPermission
        ) == PackageManager.PERMISSION_GRANTED

        setContent {
            MaterialTheme {
                LiveTranslatorApp(cameraPermissionGranted.value)
            }
        }

        if (!cameraPermissionGranted.value) {
            permissionLauncher.launch(cameraPermission)
        }
    }
}

private data class LanguageOption(val code: String, val name: String)

private val targetLanguages = listOf(
    LanguageOption(TranslateLanguage.ARABIC, "Arabic"),
    LanguageOption(TranslateLanguage.ENGLISH, "English"),
    LanguageOption(TranslateLanguage.FRENCH, "French"),
    LanguageOption(TranslateLanguage.GERMAN, "German"),
    LanguageOption(TranslateLanguage.HINDI, "Hindi"),
    LanguageOption(TranslateLanguage.ITALIAN, "Italian"),
    LanguageOption(TranslateLanguage.JAPANESE, "Japanese"),
    LanguageOption(TranslateLanguage.KOREAN, "Korean"),
    LanguageOption(TranslateLanguage.PORTUGUESE, "Portuguese"),
    LanguageOption(TranslateLanguage.SPANISH, "Spanish"),
    LanguageOption(TranslateLanguage.TURKISH, "Turkish")
)

private val sourceLanguages = listOf(
    LanguageOption(TranslateLanguage.ENGLISH, "English"),
    LanguageOption(TranslateLanguage.FRENCH, "French"),
    LanguageOption(TranslateLanguage.GERMAN, "German"),
    LanguageOption(TranslateLanguage.HINDI, "Hindi"),
    LanguageOption(TranslateLanguage.ITALIAN, "Italian"),
    LanguageOption(TranslateLanguage.PORTUGUESE, "Portuguese"),
    LanguageOption(TranslateLanguage.SPANISH, "Spanish"),
    LanguageOption(TranslateLanguage.TURKISH, "Turkish")
)

@Composable
fun LiveTranslatorApp(hasPermission: Boolean) {
    var sourceLanguage by remember {
        mutableStateOf(LanguageOption(TranslateLanguage.ENGLISH, "English"))
    }
    var targetLanguage by remember {
        mutableStateOf(LanguageOption(TranslateLanguage.ENGLISH, "English"))
    }
    var recognizedText by remember { mutableStateOf("Point the camera at text") }
    var translatedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Ready") }

    val context = LocalContext.current
    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val processing = remember { AtomicBoolean(false) }
    val translator = remember(sourceLanguage.code, targetLanguage.code) {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLanguage.code)
            .setTargetLanguage(targetLanguage.code)
            .build()
        Translation.getClient(options)
    }

    DisposableEffect(translator, recognizer) {
        onDispose {
            recognizer.close()
            translator.close()
            executor.shutdown()
        }
    }

    LaunchedEffect(translator) {
        status = "Downloading language model..."
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener { status = "Model ready" }
            .addOnFailureListener { status = "Model download failed" }
    }

    fun translate(text: String) {
        translator.translate(text)
            .addOnSuccessListener { translated ->
                translatedText = translated
                status = "Live"
            }
            .addOnFailureListener { status = "Translation failed" }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                recognizer = recognizer,
                executor = executor,
                processing = processing,
                onTextFound = { text ->
                    val cleanText = text.replace(Regex("\\s+"), " ").trim()
                    if (cleanText.isNotEmpty() && cleanText != recognizedText) {
                        recognizedText = cleanText
                        translate(cleanText)
                    }
                }
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Camera permission is required", color = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
                .statusBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LanguageSelector(
                    label = "From",
                    languages = sourceLanguages,
                    selectedLanguage = sourceLanguage,
                    onLanguageChanged = { sourceLanguage = it },
                    modifier = Modifier.weight(1f)
                )
                LanguageSelector(
                    label = "To",
                    languages = targetLanguages,
                    selectedLanguage = targetLanguage,
                    onLanguageChanged = { targetLanguage = it },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xEE151515), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = status,
                    color = Color(0xFFB9C7FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = recognizedText,
                    color = Color.White,
                    fontSize = 15.sp
                )
                Text(
                    text = translatedText.ifEmpty { "Translation..." },
                    color = Color(0xFF8FFFD7),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LanguageSelector(
    label: String,
    languages: List<LanguageOption>,
    selectedLanguage: LanguageOption,
    onLanguageChanged: (LanguageOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("$label: ${selectedLanguage.name}")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            languages.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.name) },
                    onClick = {
                        onLanguageChanged(language)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier,
    recognizer: TextRecognizer,
    executor: ExecutorService,
    processing: AtomicBoolean,
    onTextFound: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).also { view ->
                previewView = view
            }
        }
    )

    LaunchedEffect(previewView) {
        val view = previewView ?: return@LaunchedEffect
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(view.surfaceProvider)
        }

        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { imageAnalysis ->
                imageAnalysis.setAnalyzer(executor) { imageProxy ->
                    if (!processing.compareAndSet(false, true)) {
                        imageProxy.close()
                        return@setAnalyzer
                    }

                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val image = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        recognizer.process(image)
                            .addOnSuccessListener { result ->
                                onTextFound(result.text)
                            }
                            .addOnCompleteListener {
                                processing.set(false)
                                imageProxy.close()
                            }
                    } else {
                        processing.set(false)
                        imageProxy.close()
                    }
                }
            }

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        } catch (_: Exception) {
            // Camera binding failures are reported by the system.
        }
    }
}
