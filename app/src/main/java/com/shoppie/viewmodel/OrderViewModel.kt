package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.Order
import com.shoppie.data.models.OrderItem
import com.shoppie.data.models.Product
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrderViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadOrders(userId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                val orders = supabase.postgrest.from("orders")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<Order>()
                _orders.value = orders.sortedByDescending { it.created_at }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load orders"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun checkout(userId: String, cartItems: List<com.shoppie.data.models.CartItemWithProduct>, addressId: Long) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                
                val totalPrice = cartItems.sumOf { it.product?.price?.times(it.quantity) ?: 0.0 }
                
                // Create order
                val order = Order(
                    user_id = userId,
                    address_id = addressId,
                    status = "pending",
                    total_price = totalPrice
                )
                
                val createdOrders = supabase.postgrest.from("orders")
                    .insert(order)
                    .decodeList<Order>()
                val createdOrder = createdOrders.firstOrNull()
                
                // Create order items
                createdOrder?.id?.let { orderId ->
                    val orderItems = cartItems.map { cartItem ->
                        OrderItem(
                            order_id = orderId,
                            product_id = cartItem.product_id,
                            quantity = cartItem.quantity,
                            price = cartItem.product?.price ?: 0.0
                        )
                    }
                    
                    supabase.postgrest.from("order_items")
                        .insert(orderItems)
                    
                    // Clear cart
                    supabase.postgrest.from("cart_items")
                        .delete {
                            filter {
                                eq("user_id", userId)
                            }
                        }
                }
                
                loadOrders(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Checkout failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateOrderStatus(orderId: Long, status: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("orders")
                    .update(mapOf("status" to status)) {
                        filter {
                            eq("id", orderId)
                        }
                    }
                // Reload orders
                _orders.value.firstOrNull()?.user_id?.let { userId ->
                    loadOrders(userId)
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update order status"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

