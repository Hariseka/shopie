package com.shoppie.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shoppie.data.models.FAQ
import com.shoppie.data.models.Question
import com.shoppie.viewmodel.FAQViewModel

@Composable
fun FAQScreen(
    userId: String,
    isAdmin: Boolean = false,
    viewModel: FAQViewModel = viewModel()
) {
    val faqs by viewModel.faqs.collectAsState()
    val userQuestions by viewModel.userQuestions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var showQuestionDialog by remember { mutableStateOf(false) }
    var showFAQDialog by remember { mutableStateOf(false) }
    var questionText by remember { mutableStateOf("") }
    var faqQuestion by remember { mutableStateOf("") }
    var faqAnswer by remember { mutableStateOf("") }
    var selectedQuestion by remember { mutableStateOf<Question?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadFAQs()
        if (isAdmin) {
            viewModel.loadAllQuestions()
        } else {
            viewModel.loadUserQuestions(userId)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "Pertanyaan Umum",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                items(faqs) { faq ->
                    FAQCard(
                        faq = faq,
                        isAdmin = isAdmin,
                        onDelete = {
                            viewModel.deleteFAQ(faq.id ?: 0L)
                        }
                    )
                }
                
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isAdmin) "Semua Pertanyaan" else "Pertanyaan Saya",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                items(userQuestions) { question ->
                    QuestionCard(
                        question = question,
                        isAdmin = isAdmin,
                        onAnswer = {
                            selectedQuestion = question
                            faqAnswer = question.answer ?: ""
                        }
                    )
                }
            }
        }
        
        if (!isAdmin) {
            FloatingActionButton(
                onClick = { showQuestionDialog = true },
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Pertanyaan")
            }
        }
    }
    
    if (showFAQDialog && isAdmin) {
        AlertDialog(
            onDismissRequest = { showFAQDialog = false },
            title = { Text("Tambah FAQ") },
            text = {
                Column {
                    OutlinedTextField(
                        value = faqQuestion,
                        onValueChange = { faqQuestion = it },
                        label = { Text("Pertanyaan") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = faqAnswer,
                        onValueChange = { faqAnswer = it },
                        label = { Text("Jawaban") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addFAQ(FAQ(question = faqQuestion, answer = faqAnswer))
                        faqQuestion = ""
                        faqAnswer = ""
                        showFAQDialog = false
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFAQDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
    
    if (selectedQuestion != null && isAdmin) {
        AlertDialog(
            onDismissRequest = { selectedQuestion = null },
            title = { Text("Jawab Pertanyaan") },
            text = {
                Column {
                    Text(
                        text = selectedQuestion!!.question,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = faqAnswer,
                        onValueChange = { faqAnswer = it },
                        label = { Text("Jawaban") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedQuestion?.id?.let { qId ->
                            viewModel.updateQuestionAnswer(qId, faqAnswer, userId)
                        }
                        faqAnswer = ""
                        selectedQuestion = null
                    }
                ) {
                    Text("Simpan Jawaban")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedQuestion = null }) {
                    Text("Batal")
                }
            }
        )
    }
    
    if (showQuestionDialog) {
        AlertDialog(
            onDismissRequest = { showQuestionDialog = false },
            title = { Text("Ajukan Pertanyaan") },
            text = {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Pertanyaan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitQuestion(userId, questionText)
                        questionText = ""
                        showQuestionDialog = false
                    }
                ) {
                    Text("Kirim")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuestionDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun FAQCard(
    faq: FAQ,
    isAdmin: Boolean = false,
    onDelete: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = faq.question,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = faq.answer ?: "No answer available",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun QuestionCard(
    question: Question,
    isAdmin: Boolean = false,
    onAnswer: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = question.question,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (question.answer != null) {
                Text(
                    text = question.answer,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = "Menunggu jawaban...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAdmin && question.answer == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onAnswer) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Jawab")
                }
            }
        }
    }
}

