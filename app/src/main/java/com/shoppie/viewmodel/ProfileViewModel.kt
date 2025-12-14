package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.ShippingAddress
import com.shoppie.data.models.UserProfile
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _shippingAddresses = MutableStateFlow<List<ShippingAddress>>(emptyList())
    val shippingAddresses: StateFlow<List<ShippingAddress>> = _shippingAddresses.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadProfile(userId: String) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                val profiles = supabase.postgrest.from("user_profiles")
                    .select {
                        filter {
                            eq("id", userId) // id is the primary key (UUID)
                        }
                    }
                    .decodeList<UserProfile>()
                _userProfile.value = profiles.firstOrNull()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load profile"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("user_profiles")
                    .update(profile) {
                        filter {
                            eq("id", profile.id)
                        }
                    }
                loadProfile(profile.id)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update profile"
            }
        }
    }

    fun loadShippingAddresses(userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                val addresses = supabase.postgrest.from("shipping_addresses")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<ShippingAddress>()
                _shippingAddresses.value = addresses.sortedByDescending { it.is_default }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load addresses"
            }
        }
    }

    fun addShippingAddress(address: ShippingAddress) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                // If this is set as default, unset others
                if (address.is_default) {
                    supabase.postgrest.from("shipping_addresses")
                        .update(mapOf("is_default" to false)) {
                            filter {
                                eq("user_id", address.user_id)
                            }
                        }
                }
                supabase.postgrest.from("shipping_addresses").insert(address)
                loadShippingAddresses(address.user_id)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add address"
            }
        }
    }

    fun updateShippingAddress(address: ShippingAddress) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                // If this is set as default, unset others
                if (address.is_default) {
                    val allAddresses = supabase.postgrest.from("shipping_addresses")
                        .select {
                            filter {
                                eq("user_id", address.user_id)
                            }
                        }
                        .decodeList<ShippingAddress>()
                    
                    allAddresses.filter { it.id != address.id }.forEach { addr ->
                        addr.id?.let { id ->
                            supabase.postgrest.from("shipping_addresses")
                                .update(mapOf("is_default" to false)) {
                                    filter {
                                        eq("id", id)
                                    }
                                }
                        }
                    }
                }
                address.id?.let { id ->
                    supabase.postgrest.from("shipping_addresses")
                        .update(address) {
                            filter {
                                eq("id", id)
                            }
                        }
                    loadShippingAddresses(address.user_id)
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update address"
            }
        }
    }

    fun deleteShippingAddress(addressId: Long, userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("shipping_addresses")
                    .delete {
                        filter {
                            eq("id", addressId)
                        }
                    }
                loadShippingAddresses(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete address"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

