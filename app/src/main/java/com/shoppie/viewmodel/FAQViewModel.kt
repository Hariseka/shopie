package com.shoppie.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shoppie.data.SupabaseClient
import com.shoppie.data.models.FAQ
import com.shoppie.data.models.Question
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FAQViewModel(application: Application) : AndroidViewModel(application) {
    private val supabase = SupabaseClient.client

    private val _faqs = MutableStateFlow<List<FAQ>>(emptyList())
    val faqs: StateFlow<List<FAQ>> = _faqs.asStateFlow()

    private val _userQuestions = MutableStateFlow<List<Question>>(emptyList())
    val userQuestions: StateFlow<List<Question>> = _userQuestions.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadFAQs() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                val faqs = supabase.postgrest.from("faqs")
                    .select()
                    .decodeList<FAQ>()
                _faqs.value = faqs
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load FAQs"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadUserQuestions(userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                val questions = supabase.postgrest.from("questions")
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<Question>()
                _userQuestions.value = questions.sortedByDescending { it.created_at }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load questions"
            }
        }
    }

    fun addFAQ(faq: FAQ) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("faqs").insert(faq)
                loadFAQs()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to add FAQ"
            }
        }
    }

    fun updateFAQ(faq: FAQ) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                faq.id?.let { id ->
                    supabase.postgrest.from("faqs")
                        .update(faq) {
                            filter {
                                eq("id", id)
                            }
                        }
                    loadFAQs()
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update FAQ"
            }
        }
    }

    fun deleteFAQ(faqId: Long) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("faqs")
                    .delete {
                        filter {
                            eq("id", faqId)
                        }
                    }
                loadFAQs()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete FAQ"
            }
        }
    }

    fun submitQuestion(userId: String, question: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                val newQuestion = Question(
                    user_id = userId,
                    question = question,
                    status = "waiting"
                )
                supabase.postgrest.from("questions").insert(newQuestion)
                loadUserQuestions(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to submit question"
            }
        }
    }

    fun updateQuestionAnswer(questionId: Long, answer: String, userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("questions")
                    .update(mapOf(
                        "answer" to answer,
                        "status" to "answered"
                    )) {
                        filter {
                            eq("id", questionId)
                        }
                    }
                loadUserQuestions(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update answer"
            }
        }
    }

    fun deleteQuestion(questionId: Long, userId: String) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                supabase.postgrest.from("questions")
                    .delete {
                        filter {
                            eq("id", questionId)
                        }
                    }
                loadUserQuestions(userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to delete question"
            }
        }
    }

    fun loadAllQuestions() {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                val questions = supabase.postgrest.from("questions")
                    .select()
                    .decodeList<Question>()
                _userQuestions.value = questions.sortedByDescending { it.created_at }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to load questions"
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

