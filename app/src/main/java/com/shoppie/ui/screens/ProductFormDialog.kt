@file:OptIn(ExperimentalMaterial3Api::class)

package com.shoppie.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shoppie.data.models.Product
import com.shoppie.viewmodel.ProductViewModel
import kotlinx.coroutines.launch
import java.io.InputStream

@Composable
fun ProductFormDialog(
    product: Product?,
    userId: String,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit,
    viewModel: ProductViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var name by remember { mutableStateOf(product?.name ?: "") }
    var price by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var stock by remember { mutableStateOf(product?.stock?.toString() ?: "0") }
    var category by remember { mutableStateOf(product?.category ?: "") }
    var description by remember { mutableStateOf(product?.description ?: "") }
    var imageUrl by remember { mutableStateOf(product?.image_url ?: "") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }
    var uploadSuccess by remember { mutableStateOf(false) }
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            scope.launch {
                isUploadingImage = true
                try {
                    val inputStream: InputStream? = context.contentResolver.openInputStream(it)
                    inputStream?.use { stream ->
                        val imageBytes = stream.readBytes()
                        val mimeType = context.contentResolver.getType(it) ?: "image/jpeg"
                        val extension = when {
                            mimeType.contains("png") -> "png"
                            mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
                            else -> "jpg"
                        }
                        val uploadedUrl = viewModel.uploadProductImage(
                            imageBytes = imageBytes,
                            userId = userId,
                            productId = product?.id,
                            fileExtension = extension
                        )
                        if (uploadedUrl != null && uploadedUrl.isNotEmpty()) {
                            imageUrl = uploadedUrl
                            uploadError = null
                            uploadSuccess = true
                            viewModel.clearError()
                        } else {
                            val error = viewModel.errorMessage.value ?: "Gagal upload gambar. Pastikan koneksi internet stabil."
                            uploadError = error
                            uploadSuccess = false
                        }
                    } ?: run {
                        uploadError = "Tidak dapat membaca file gambar"
                    }
                } catch (e: Exception) {
                    uploadError = "Error: ${e.message}"
                    e.printStackTrace()
                } finally {
                    isUploadingImage = false
                }
            }
        }
    }
    
    val categories = listOf(
        "Elektronik",
        "Fashion",
        "Makanan & Minuman",
        "Kesehatan & Kecantikan",
        "Olahraga",
        "Buku",
        "Rumah Tangga",
        "Lainnya"
    )
    
    val canSave = remember(name, price, isUploadingImage) {
        name.isNotEmpty() && (price.toDoubleOrNull() ?: 0.0) > 0.0 && !isUploadingImage
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product == null) "Tambah Produk" else "Edit Produk") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Produk *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { if (it.all { char -> char.isDigit() || char == '.' }) price = it },
                        label = { Text("Harga *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        prefix = { Text("Rp ") }
                    )
                }
                item {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { if (it.all { char -> char.isDigit() }) stock = it },
                        label = { Text("Stok *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            readOnly = true,
                            label = { Text("Kategori") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        category = cat
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Deskripsi") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedImageUri != null || imageUrl.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            ) {
                                if (selectedImageUri != null) {
                                    AsyncImage(
                                        model = selectedImageUri,
                                        contentDescription = "Selected Image",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else if (imageUrl.isNotEmpty()) {
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = "Product Image",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                
                                if (isUploadingImage) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                        }
                        
                        Button(
                            onClick = { 
                                uploadError = null
                                imagePickerLauncher.launch("image/*") 
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isUploadingImage
                        ) {
                            if (isUploadingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mengupload...")
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (selectedImageUri != null || imageUrl.isNotEmpty()) "Ganti Gambar" else "Pilih Gambar")
                            }
                        }
                        
                        if (uploadError != null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uploadError ?: "Error",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        
                        if (uploadSuccess && imageUrl.isNotEmpty() && !isUploadingImage && uploadError == null) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✓ Gambar berhasil diupload",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        
                        // URL input field - hidden from user, only used internally
                        // The imageUrl is automatically set after upload
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceValue = price.toDoubleOrNull() ?: 0.0
                    val stockValue = stock.toIntOrNull() ?: 0
                    val finalImageUrl = if (imageUrl.isNotEmpty()) imageUrl else null
                    
                    if (name.isNotEmpty() && priceValue > 0) {
                        val newProduct = Product(
                            id = product?.id,
                            seller_id = userId,
                            name = name,
                            price = priceValue,
                            stock = stockValue,
                            category = category.ifEmpty { null },
                            description = description.ifEmpty { null },
                            image_url = finalImageUrl
                        )
                        onSave(newProduct)
                    }
                },
                enabled = canSave
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
