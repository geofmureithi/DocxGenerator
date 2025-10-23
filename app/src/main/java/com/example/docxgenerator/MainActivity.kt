package com.example.docxgenerator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.docxgenerator.lib.AndroidDocBuilder
import com.example.docxgenerator.lib.RustLog
import com.example.docxgenerator.ui.theme.DocxGeneratorTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.*


class MainActivity : ComponentActivity() {
    val WRITE_REQUEST_CODE = 1235
    val READ_REQUEST_CODE = 1236
    val doc = AndroidDocBuilder();
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permissionW = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        if (permissionW != PackageManager.PERMISSION_GRANTED) {
            Log.i("DocumentBuilder", "Permission to write denied")
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), WRITE_REQUEST_CODE)
        }

        val permissionR = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
        if (permissionR != PackageManager.PERMISSION_GRANTED) {
            Log.i("DocumentBuilder", "Permission to read denied")
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), READ_REQUEST_CODE)
        }

        // Check if the Recorders ("/storage/emulated/0/Recorders/") directory exists, and if not then create it
        val folder = File(Environment.getExternalStorageDirectory().path.toString() + "/WDocuments")
        if (folder.exists()) {
            if (folder.isDirectory) {
                // The Recorders directory exists
            } else {
                // Create the Recorders directory
                folder.mkdir()
            }
        } else {
            // Create the Recorders directory
            folder.mkdir()
        }

        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("fr")).format(Date())

        setContent {
            var userText by rememberSaveable { mutableStateOf("") }
            val selectedImages = remember { mutableStateListOf<Uri>() }
            
            val saveFileLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
            ) { uri ->
                uri?.let {
                    // Generate document to temp file first
                    val tempFile = File(cacheDir, "temp_doc.docx")
                    doc.generateDocx(tempFile.absolutePath)
                    
                    // Copy temp file to selected location
                    contentResolver.openOutputStream(uri)?.use { outputStream ->
                        tempFile.inputStream().use { inputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    
                    // Clean up temp file
                    tempFile.delete()
                    
                    // Open the saved file
                    openFile(uri)
                }
            }
            
            DocxGeneratorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colors.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        TextField(
                            value = userText,
                            onValueChange = { userText = it },
                            placeholder = { Text("Type your content here...") },
                            singleLine = false,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.3F)
                        )
                        val galleryLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.GetContent()) {
                            it?.let { uri ->
                                selectedImages.add(uri)
                            }
                        }
                        
                        // Display selected images
                        if (selectedImages.isNotEmpty()) {
                            Text(
                                text = "Selected Images (${selectedImages.size})",
                                style = MaterialTheme.typography.subtitle2,
                                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                            ) {
                                items(selectedImages) { imageUri ->
                                    Card(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(120.dp)
                                    ) {
                                        Image(
                                            painter = rememberAsyncImagePainter(imageUri),
                                            contentDescription = "Selected image",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                galleryLauncher.launch("image/*")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp)
                        ) {
                            Text(text = "Add Image")
                        }

                        Button(
                            onClick = {
                                if (userText.isNotBlank()) {
                                    doc.addText(userText)
                                }
                                // Add all selected images to document
                                selectedImages.forEach { imageUri ->
                                    FileUtils().getPath(this@MainActivity, imageUri)?.let { path ->
                                        doc.addImage(path, 400, 300)
                                    }
                                }
                                saveFileLauncher.launch("${timeStamp}_doc.docx")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp)
                        ) {
                            Text(text = "Generate Document")
                        }

                    }

                }
            }

        }
    }

    fun openFile(uri: Uri) {
        val viewFile = Intent(Intent.ACTION_VIEW)
        viewFile.setDataAndType(uri, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        viewFile.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(viewFile)
    }

    @Deprecated("Should change this")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        when (requestCode) {

            WRITE_REQUEST_CODE -> {
                if (grantResults.isEmpty() || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                    Log.i("DocumentBuilder", "Permission has been denied by user")
                } else {
                    Log.i("DocumentBuilder", "Permission has been granted by user")
                }
            }
            READ_REQUEST_CODE -> {
                if (grantResults.isEmpty() || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                    Log.i("DocumentBuilder", "Permission has been denied by user")
                } else {
                    Log.i("DocumentBuilder", "Permission has been granted by user")
                }
            }
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }
    companion object {
        // Used to load the 'audio_lib' library on application startup.
        init {
            System.loadLibrary("docx_lib");
            RustLog.initialiseLogging();
        }
    }
}
