package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.CartItem
import com.shoppie.data.models.CartItemWithProduct
import com.shoppie.data.models.Product
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CartViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _cartItems = MutableStateFlow<List<CartItemWithProduct>>(emptyList())
    val cartItems: StateFlow<List<CartItemWithProduct>> = _cartItems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadCart(userId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                val items = supabase.postgrest.from("cart_items")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<CartItem>()
                
                // Load products for each cart item
                val itemsWithProducts = items.map { item ->
                    try {
                        val products = supabase.postgrest.from("products")
                            .select {
                                filter {
                                    eq("id", item.product_id)
                                }
                            }
                            .decodeList<Product>()
                        val product = products.firstOrNull()
                        CartItemWithProduct(
                            id = item.id,
                            user_id = item.user_id,
                            product_id = item.product_id,
                            quantity = item.quantity,
                            created_at = item.created_at,
                            product = product
                        )
                    } catch (e: Exception) {
                        CartItemWithProduct(
                            id = item.id,
                            user_id = item.user_id,
                            product_id = item.product_id,
                            quantity = item.quantity,
                            created_at = item.created_at,
                            product = null
                        )
                    }
                }
                _cartItems.value = itemsWithProducts
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load cart"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun addToCart(userId: String, productId: Long, quantity: Int = 1) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                // Check if item already exists
                val existingItems = supabase.postgrest.from("cart_items")
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("product_id", productId)
                        }
                    }
                    .decodeList<CartItem>()
                
                val existing = existingItems.firstOrNull()
                
                if (existing != null && existing.id != null) {
                    // Update quantity
                    supabase.postgrest.from("cart_items")
                        .update(mapOf("quantity" to (existing.quantity + quantity))) {
                            filter {
                                eq("id", existing.id)
                            }
                        }
                } else {
                    // Insert new
                    supabase.postgrest.from("cart_items")
                        .insert(CartItem(user_id = userId, product_id = productId, quantity = quantity))
                }
                loadCart(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add to cart"
            }
        }
    }

    fun updateQuantity(cartItemId: Long, userId: String, quantity: Int) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                if (quantity <= 0) {
                    deleteCartItem(cartItemId, userId)
                } else {
                    supabase.postgrest.from("cart_items")
                        .update(mapOf("quantity" to quantity)) {
                            filter {
                                eq("id", cartItemId)
                            }
                        }
                    loadCart(userId)
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update quantity"
            }
        }
    }

    fun deleteCartItem(cartItemId: Long, userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("cart_items")
                    .delete {
                        filter {
                            eq("id", cartItemId)
                        }
                    }
                loadCart(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete item"
            }
        }
    }

    fun clearCart(userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("cart_items")
                    .delete {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                loadCart(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to clear cart"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

