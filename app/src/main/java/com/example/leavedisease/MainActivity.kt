package com.example.leavedisease

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.InputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    LeafDiseaseApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeafDiseaseApp() {
    val context = LocalContext.current
    val modelHelper = remember { TFLiteHelper(context) }

    var bitmapState by remember { mutableStateOf<Bitmap?>(null) }
    var prediction by remember { mutableStateOf("Upload a leaf image to diagnose") }

    // Cleanup model on disposal
    DisposableEffect(Unit) {
        onDispose { modelHelper.close() }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(it)
                val rawBitmap = BitmapFactory.decodeStream(inputStream)
                val convertedBitmap = rawBitmap.copy(Bitmap.Config.ARGB_8888, true)
                bitmapState = convertedBitmap

                prediction = modelHelper.predict(convertedBitmap)
            } catch (e: Exception) {
                prediction = "Error: ${e.localizedMessage}"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Leaf Disease Detection") })
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    bitmapState?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
                    } ?: Text("No Image Selected")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { launcher.launch("image/*") }) {
                Text("Select Leaf Image")
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "Diagnosis:", style = MaterialTheme.typography.labelLarge)
            Text(text = prediction, style = MaterialTheme.typography.headlineSmall)
        }
    }
}