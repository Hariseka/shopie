package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.Product
import com.shoppie.data.models.Wishlist
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ProductViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _wishlistIds = MutableStateFlow<Set<String>>(emptySet())
    val wishlistIds: StateFlow<Set<String>> = _wishlistIds.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        setupRealtimeSubscription()
    }

    private fun setupRealtimeSubscription() {
        viewModelScope.launch {
            try {

            } catch (e: Exception) {
                // Handle error silently, fallback to manual refresh
            }
        }
    }

    fun loadProducts() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                val products = supabase.postgrest.from("products")
                    .select()
                    .decodeList<Product>()
                _products.value = products
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load products"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadWishlist(userId: String) {
        viewModelScope.launch {
            try {
                val wishlists = supabase.postgrest.from("wishlists")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<Wishlist>()
                _wishlistIds.value = wishlists.mapNotNull { it.product_id?.toString() }.toSet()
            } catch (e: Exception) {
                // Handle error silently
            }
        }
    }

    fun toggleWishlist(userId: String, productId: Long) {
        viewModelScope.launch {
            try {
                val isWishlisted = _wishlistIds.value.contains(productId.toString())
                if (isWishlisted) {
                    // Remove from wishlist
                    supabase.postgrest.from("wishlists")
                        .delete {
                            filter {
                                eq("user_id", userId)
                                eq("product_id", productId)
                            }
                        }
                    _wishlistIds.value = _wishlistIds.value - productId.toString()
                } else {
                    // Add to wishlist
                    supabase.postgrest.from("wishlists")
                        .insert(Wishlist(user_id = userId, product_id = productId))
                    _wishlistIds.value = _wishlistIds.value + productId.toString()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update wishlist"
            }
        }
    }

    fun addProduct(product: Product, userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                _isLoading.value = true
                
                // Ensure image_url is included in the product
                var newProduct = product.copy(seller_id = userId)
                
                // Insert product with image_url
                val inserted = supabase.postgrest.from("products")
                    .insert(newProduct)
                    .decodeSingle<Product>()
                
                // If product was created and has image_url with UUID, update it with product_id
                if (inserted.id != null && product.image_url != null && product.image_url.contains("product-images")) {
                    // Check if URL contains UUID (for new products)
                    val urlParts = product.image_url.split("/")
                    val fileName = urlParts.lastOrNull()
                    if (fileName != null && fileName.contains("-") && fileName.length > 20) {
                        // This is likely a UUID filename, need to update URL with product_id
                        val extension = fileName.substringAfterLast(".")
                        val newFileName = "${inserted.id}.$extension"
                        val newFilePath = "$userId/$newFileName"
                        
                        // Get the old file path
                        val oldFilePath = "$userId/$fileName"
                        
                        try {
                            val bucket = supabase.storage.from("product-images")
                            
                            // Download old file
                            val oldFileBytes = bucket.downloadAuthenticated(oldFilePath)
                            
                            // Upload with new name (product_id)
                            bucket.upload(newFilePath, oldFileBytes, upsert = true)
                            
                            // Delete old file
                            try {
                                bucket.delete(oldFilePath)
                            } catch (e: Exception) {
                                // Ignore delete error
                            }
                            
                            // Update product with new image_url
                            val newImageUrl = bucket.publicUrl(newFilePath)
                            
                            supabase.postgrest.from("products")
                                .update(mapOf("image_url" to newImageUrl)) {
                                    filter {
                                        eq("id", inserted.id)
                                    }
                                }
                        } catch (e: Exception) {
                            // If rename fails, keep the original URL
                            _errorMessage.value = "Product created but image update failed: ${e.message}"
                        }
                    }
                }
                
                // Wait a bit to ensure insert is complete
                kotlinx.coroutines.delay(1000)
                
                // Refresh products list to show the new product
                loadProducts()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add product"
                _isLoading.value = false
                // Still refresh to sync state
                loadProducts()
            }
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                _isLoading.value = true
                product.id?.let { id ->
                    // Update product with all fields including image_url
                    supabase.postgrest.from("products")
                        .update(product) {
                            filter {
                                eq("id", id)
                            }
                        }
                    
                    // Wait a bit to ensure update is complete
                    kotlinx.coroutines.delay(800)
                    
                    // Refresh products list
                    loadProducts()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update product"
                _isLoading.value = false
                // Still refresh to sync state
                loadProducts()
            }
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                _isLoading.value = true
                
                // First, get product info to delete image from storage
                val product = try {
                    supabase.postgrest.from("products")
                        .select {
                            filter {
                                eq("id", productId)
                            }
                        }
                        .decodeSingle<Product>()
                } catch (e: Exception) {
                    null
                }
                
                // Delete image from storage if exists
                product?.image_url?.let { imageUrl ->
                    if (imageUrl.contains("product-images")) {
                        try {
                            // Extract file path from URL
                            // URL format: https://...supabase.co/storage/v1/object/public/product-images/{user_id}/{product_id}.jpg
                            val urlParts = imageUrl.split("/")
                            val fileName = urlParts.lastOrNull()
                            val userId = urlParts.getOrNull(urlParts.size - 2)
                            
                            if (fileName != null && userId != null) {
                                val filePath = "$userId/$fileName"
                                val bucket = supabase.storage.from("product-images")
                                bucket.delete(filePath)
                            }
                        } catch (e: Exception) {
                            // Log error but continue with product deletion
                            android.util.Log.e("ProductViewModel", "Failed to delete image: ${e.message}")
                        }
                    }
                }
                
                // Delete product from database
                supabase.postgrest.from("products")
                    .delete {
                        filter {
                            eq("id", productId)
                        }
                    }
                
                // Wait a bit to ensure deletion is complete
                kotlinx.coroutines.delay(800)
                
                // Refresh products list
                loadProducts()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete product"
                _isLoading.value = false
                // Still refresh to sync state
                loadProducts()
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    suspend fun uploadProductImage(imageBytes: ByteArray, userId: String, productId: Long?, fileExtension: String = "jpg"): String? {
        return try {
            _errorMessage.value = null
            // Path format: product-images/{user_id}/{product_id}.jpg or .png
            // According to policy: Path WAJIB: product-images/{user_id}/{product_id}.jpg
            val extension = if (fileExtension.lowercase() in listOf("jpg", "jpeg", "png")) {
                fileExtension.lowercase()
            } else {
                "jpg" // default to jpg
            }
            
            // For new products (productId is null), use UUID temporarily
            // For existing products, use product ID
            val fileName = if (productId != null) {
                "$productId.$extension"
            } else {
                "${UUID.randomUUID()}.$extension"
            }
            val filePath = "$userId/$fileName"
            val bucket = supabase.storage.from("product-images")
            
            // Upload image
            bucket.upload(filePath, imageBytes, upsert = true)
            
            // Get public URL using Supabase Storage API
            val publicUrl = bucket.publicUrl(filePath)
            
            publicUrl
        } catch (e: Exception) {
            val errorMsg = "Failed to upload image: ${e.message ?: e.toString()}"
            _errorMessage.value = errorMsg
            e.printStackTrace()
            null
        }
    }

    fun uploadProductImageUrl(imageUrl: String): String {
        // If it's already a valid URL, return it
        return if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
            imageUrl
        } else {
            // Otherwise, treat it as a path and construct URL
            imageUrl
        }
    }

    fun addSampleProducts(userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                
                val sampleProducts = listOf(
                    Product(
                        seller_id = userId,
                        name = "Smartphone Samsung Galaxy A54",
                        price = 4999000.0,
                        stock = 15,
                        category = "Elektronik",
                        description = "Smartphone dengan layar 6.4 inch, RAM 8GB, Storage 128GB, Kamera 50MP",
                        image_url = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=400"
                    ),
                    Product(
                        seller_id = userId,
                        name = "Laptop ASUS VivoBook 15",
                        price = 8999000.0,
                        stock = 8,
                        category = "Elektronik",
                        description = "Laptop 15.6 inch, Intel Core i5, RAM 8GB, SSD 512GB, Windows 11",
                        image_url = "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=400"
                    )
                )
                
                // Insert products one by one
                sampleProducts.forEach { product ->
                    try {
                        supabase.postgrest.from("products").insert(product)
                    } catch (e: Exception) {
                        // Continue if product already exists
                    }
                }
                
                loadProducts()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add sample products"
            }
        }
    }
}

