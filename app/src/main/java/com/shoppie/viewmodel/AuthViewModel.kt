package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.UserProfile
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _isAuthenticated = MutableStateFlow<Boolean?>(null)
    val isAuthenticated: StateFlow<Boolean?> = _isAuthenticated.asStateFlow()

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _currentUserEmail = MutableStateFlow<String?>(null)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    companion object {
        private const val ADMIN_EMAIL = "admin@gmail.com"
        private const val ADMIN_PASSWORD = "Admin1234"
    }

    init {
        checkAuthStatus()
    }

    fun checkAuthStatus() {
        viewModelScope.launch {
            try {
                val session = supabase.auth.currentSessionOrNull()
                _isAuthenticated.value = session != null
                val userId = session?.user?.id?.toString()
                val userEmail = session?.user?.email
                _currentUserId.value = userId
                _currentUserEmail.value = userEmail
                _isAdmin.value = userEmail?.equals(ADMIN_EMAIL, ignoreCase = true) == true
            } catch (e: Exception) {
                _isAuthenticated.value = false
                _isAdmin.value = false
                _errorMessage.value = "Error checking auth: ${e.message}"
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                
                // Normalize email
                val normalizedEmail = email.trim().lowercase()
                
                // Check if admin login
                val isAdminLogin = normalizedEmail == ADMIN_EMAIL.lowercase() && password == ADMIN_PASSWORD
                
                if (isAdminLogin) {
                    // Try login first
                    try {
                        supabase.auth.signInWith(Email) {
                            this.email = ADMIN_EMAIL
                            this.password = ADMIN_PASSWORD
                        }
                    } catch (loginError: Exception) {
                        // If login fails, try to create admin account
                        try {
                            supabase.auth.signUpWith(Email) {
                                this.email = ADMIN_EMAIL
                                this.password = ADMIN_PASSWORD
                            }
                            // Wait a bit for account creation
                            kotlinx.coroutines.delay(1000)
                            // Try login after signup
                            supabase.auth.signInWith(Email) {
                                this.email = ADMIN_EMAIL
                                this.password = ADMIN_PASSWORD
                            }
                        } catch (signUpError: Exception) {
                            // If both fail, show error
                            throw Exception("Gagal login admin. Error: ${signUpError.message ?: loginError.message}")
                        }
                    }
                } else {
                    // Regular user login
                    supabase.auth.signInWith(Email) {
                        this.email = normalizedEmail
                        this.password = password
                    }
                }
                
                // Get session after login
                val session = supabase.auth.currentSessionOrNull()
                if (session == null) {
                    throw Exception("Login berhasil tapi session tidak ditemukan. Coba lagi.")
                }
                
                _isAuthenticated.value = true
                val userId = session.user?.id?.toString()
                val userEmail = session.user?.email
                _currentUserId.value = userId
                _currentUserEmail.value = userEmail
                _isAdmin.value = userEmail?.equals(ADMIN_EMAIL, ignoreCase = true) == true
                
                // Create admin profile if needed
                if (_isAdmin.value && userId != null) {
                    createAdminProfile(userId)
                }
            } catch (e: Exception) {
                val errorMsg = when {
                    e.message?.contains("Invalid login credentials") == true -> "Email atau password salah"
                    e.message?.contains("Email not confirmed") == true -> "Email belum dikonfirmasi. Cek email Anda."
                    e.message?.contains("User already registered") == true -> "Email sudah terdaftar. Gunakan password yang benar."
                    else -> e.message ?: "Login gagal: ${e.javaClass.simpleName}"
                }
                _errorMessage.value = errorMsg
                _isAuthenticated.value = false
                _isAdmin.value = false
            }
        }
    }

    fun register(email: String, password: String, name: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                
                // Don't allow registering with admin email
                if (email.trim().lowercase() == ADMIN_EMAIL.lowercase()) {
                    throw Exception("Email ini tidak dapat digunakan untuk registrasi")
                }
                
                supabase.auth.signUpWith(Email) {
                    this.email = email.trim().lowercase()
                    this.password = password
                }
                
                val session = supabase.auth.currentSessionOrNull()
                _isAuthenticated.value = session != null
                val userId = session?.user?.id?.toString()
                _currentUserId.value = userId
                val userEmail = session?.user?.email
                _currentUserEmail.value = userEmail
                _isAdmin.value = false
                
                // Create user profile
                userId?.let {
                    createUserProfile(it, name, email)
                }
            } catch (e: Exception) {
                val errorMsg = when {
                    e.message?.contains("User already registered") == true -> "Email sudah terdaftar. Silakan login."
                    e.message?.contains("Password") == true -> "Password terlalu lemah. Minimal 6 karakter."
                    else -> e.message ?: "Registrasi gagal: ${e.javaClass.simpleName}"
                }
                _errorMessage.value = errorMsg
                _isAuthenticated.value = false
            }
        }
    }

    private suspend fun createUserProfile(userId: String, name: String, email: String) {
        try {
            supabase.postgrest.from("user_profiles").insert(
                mapOf(
                    "id" to userId, // id is the primary key (UUID)
                    "full_name" to name,
                    "phone" to null,
                    "photo_url" to null
                )
            )
        } catch (e: Exception) {
            // Profile creation failed, but user is registered
        }
    }

    private suspend fun createAdminProfile(userId: String) {
        try {
            // Check if profile exists
            val existing = supabase.postgrest.from("user_profiles")
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeList<UserProfile>()
            
            if (existing.isEmpty()) {
                supabase.postgrest.from("user_profiles").insert(
                    mapOf(
                        "id" to userId,
                        "full_name" to "Administrator",
                        "phone" to null,
                        "photo_url" to null
                    )
                )
            }
        } catch (e: Exception) {
            // Profile creation failed
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                supabase.auth.signOut()
                _isAuthenticated.value = false
                _currentUserId.value = null
                _currentUserEmail.value = null
                _isAdmin.value = false
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Logout failed"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

