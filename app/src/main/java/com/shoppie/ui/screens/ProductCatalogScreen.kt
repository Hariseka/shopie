package com.shoppie.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.compose.rememberAsyncImagePainter
import com.shoppie.data.models.Product
import com.shoppie.viewmodel.ProductViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductCatalogScreen(
    userId: String,
    isAdmin: Boolean = false,
    onAddToCart: (Long) -> Unit,
    viewModel: ProductViewModel = viewModel()
) {
    val products by viewModel.products.collectAsState()
    val wishlistIds by viewModel.wishlistIds.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf<Product?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Product?>(null) }
    
    val scope = rememberCoroutineScope()
    
    val categories = remember { products.mapNotNull { it.category }.distinct() }
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { product ->
            val matchesSearch = searchQuery.isEmpty() || 
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.category?.contains(searchQuery, ignoreCase = true) == true
            val matchesCategory = selectedCategory == null || product.category == selectedCategory
            matchesSearch && matchesCategory
        }
    }

    var hasAddedSamples by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        viewModel.loadProducts()
        viewModel.loadWishlist(userId)
    }
    
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            viewModel.loadProducts()
        }
    }
    
    LaunchedEffect(products) {
        // Add sample products if database is empty (only once)
        if (products.isEmpty() && userId.isNotEmpty() && !hasAddedSamples) {
            hasAddedSamples = true
            viewModel.addSampleProducts(userId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Katalog Produk") },
                actions = {
                    if (isAdmin) {
                        IconButton(
                            onClick = { showAddDialog = true }
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Kelola Produk"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            
            // Category Filter
            if (categories.isNotEmpty()) {
                CategoryFilterChips(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { category -> 
                        selectedCategory = if (category == selectedCategory) null else category 
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
            if (isLoading && products.isEmpty()) {
                // Shimmer Loading
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(6) {
                        ShimmerProductCard()
                    }
                }
            } else if (filteredProducts.isEmpty()) {
                // Empty State
                EmptyState(
                    message = if (searchQuery.isNotEmpty() || selectedCategory != null) {
                        "Tidak ada produk yang ditemukan"
                    } else {
                        "Belum ada produk"
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProducts) { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = wishlistIds.contains(product.id?.toString() ?: ""),
                            isAdmin = isAdmin,
                            onWishlistToggle = {
                                product.id?.let { productId ->
                                    viewModel.toggleWishlist(userId, productId)
                                }
                            },
                            onAddToCart = {
                                product.id?.let { productId -> 
                                    onAddToCart(productId) 
                                }
                            },
                            onEdit = if (isAdmin) { { showEditDialog = product } } else null,
                            onDelete = if (isAdmin) { { showDeleteDialog = product } } else null
                        )
                    }
                }
            }
        }
    }
    
    // Admin Dialogs
    if (showAddDialog) {
        ProductFormDialog(
            product = null,
            userId = userId,
            onDismiss = { showAddDialog = false },
            onSave = { product ->
                scope.launch {
                    viewModel.addProduct(product, userId)
                    // Wait for product to be saved
                    delay(1500) // Wait longer to ensure product is saved and image_url is stored
                    viewModel.loadProducts()
                    showAddDialog = false
                }
            },
            viewModel = viewModel
        )
    }
    
    showEditDialog?.let { product ->
        ProductFormDialog(
            product = product,
            userId = userId,
            onDismiss = { showEditDialog = null },
            onSave = { updatedProduct ->
                scope.launch {
                    viewModel.updateProduct(updatedProduct)
                    // Wait for product to be updated
                    delay(1500) // Wait longer to ensure product is updated and image_url is stored
                    viewModel.loadProducts()
                    showEditDialog = null
                }
            },
            viewModel = viewModel
        )
    }
    
    showDeleteDialog?.let { product ->
        val productId = product.id
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Hapus Produk") },
            text = { Text("Apakah Anda yakin ingin menghapus produk \"${product.name}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (productId != null) {
                            viewModel.deleteProduct(productId)
                        }
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("Cari produk...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun CategoryFilterChips(
    categories: List<String>,
    selectedCategory: String?,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedCategory == null,
            onClick = { onCategorySelected("") },
            label = { Text("Semua") }
        )
        categories.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category) }
            )
        }
    }
}

@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "📦",
                style = MaterialTheme.typography.displayLarge
            )
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun ShimmerProductCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Gray.copy(alpha = shimmerAlpha),
                                Color.Gray.copy(alpha = shimmerAlpha * 0.5f)
                            )
                        )
                    )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(Color.Gray.copy(alpha = shimmerAlpha))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(14.dp)
                    .background(Color.Gray.copy(alpha = shimmerAlpha))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(Color.Gray.copy(alpha = shimmerAlpha))
            )
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    isWishlisted: Boolean,
    isAdmin: Boolean = false,
    onWishlistToggle: () -> Unit,
    onAddToCart: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (isWishlisted) 1.2f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "wishlist_scale"
    )
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (product.image_url != null && product.image_url.isNotEmpty()) {
                    // Debug: Log URL untuk troubleshooting
                    android.util.Log.d("ProductImage", "Loading image: ${product.image_url}")
                    
                    SubcomposeAsyncImage(
                        model = product.image_url,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        },
                        error = {
                            // Show error state with URL for debugging
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "❌",
                                        style = MaterialTheme.typography.displayMedium
                                    )
                                    Text(
                                        text = "Gagal memuat gambar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📦",
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
                
                // Action Buttons (Admin or Wishlist)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    if (isAdmin) {
                        // Admin Edit Button
                        Box(
                            modifier = Modifier
                                .background(
                                    Color.White.copy(alpha = 0.9f),
                                    CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            IconButton(
                                onClick = { onEdit?.invoke() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Admin Delete Button
                        Box(
                            modifier = Modifier
                                .background(
                                    Color.White.copy(alpha = 0.9f),
                                    CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            IconButton(
                                onClick = { onDelete?.invoke() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        // Wishlist Badge
                        Box(
                            modifier = Modifier
                                .background(
                                    Color.White.copy(alpha = 0.9f),
                                    CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            IconButton(
                                onClick = onWishlistToggle,
                                modifier = Modifier.scale(scale)
                            ) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Wishlist",
                                    tint = if (isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                
                // Stock Badge
                if (product.stock != null && product.stock <= 5 && product.stock > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Stok: ${product.stock}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            if (product.category != null) {
                Text(
                    text = product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = "Rp ${String.format("%,d", product.price.toInt())}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = onAddToCart,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Tambah ke Keranjang")
            }
        }
    }
}

