package com.example.chatapp

import android.widget.Toast

import androidx.activity.compose.BackHandler

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

import kotlinx.coroutines.launch


data class AIMessage(
    val text: String,
    val isUser: Boolean
)


@Composable
fun AIChatScreen(
    onBack: () -> Unit
) {

    val context = LocalContext.current

    var messageText by remember {
        mutableStateOf("")
    }

    var isLoading by remember {
        mutableStateOf(false)
    }

    val messages = remember {
        mutableStateListOf(
            AIMessage(
                "Hi! I'm ChatApp AI 🤖\nHow can I help you?",
                false
            )
        )
    }

    val coroutineScope = rememberCoroutineScope()

    val model = remember {
        Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel(
            "gemini-3.8-flash"
        )
    }


    // ==========================================
    // ANDROID SYSTEM BACK BUTTON
    // ==========================================

    BackHandler {
        onBack()
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.background
            )
    ) {


        // ==========================================
        // TOP BAR
        // ==========================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    horizontal = 8.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {


            // ======================================
            // BACK BUTTON
            // ======================================

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clickable {

                        Toast.makeText(
                            context,
                            "Back clicked",
                            Toast.LENGTH_SHORT
                        ).show()

                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back"
                )
            }


            // ======================================
            // AI PROFILE
            // ======================================

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary
                    ),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "AI",
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }


            // ======================================
            // AI NAME
            // ======================================

            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
            ) {

                Text(
                    text = "ChatApp AI",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "AI Assistant",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }


        // ==========================================
        // MESSAGES
        // ==========================================

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),

            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            items(messages) { message ->

                Row(
                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement =
                        if (message.isUser) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                ) {

                    Box(
                        modifier = Modifier
                            .clip(
                                RoundedCornerShape(16.dp)
                            )
                            .background(
                                if (message.isUser) {
                                    MaterialTheme
                                        .colorScheme
                                        .primary
                                } else {
                                    MaterialTheme
                                        .colorScheme
                                        .surfaceVariant
                                }
                            )
                            .padding(
                                horizontal = 14.dp,
                                vertical = 10.dp
                            )
                    ) {

                        Text(
                            text = message.text,

                            color =
                                if (message.isUser) {
                                    MaterialTheme
                                        .colorScheme
                                        .onPrimary
                                } else {
                                    MaterialTheme
                                        .colorScheme
                                        .onSurfaceVariant
                                }
                        )
                    }
                }
            }


            // ======================================
            // AI LOADING
            // ======================================

            if (isLoading) {

                item {

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.Start
                    ) {

                        Box(
                            modifier = Modifier
                                .clip(
                                    RoundedCornerShape(16.dp)
                                )
                                .background(
                                    MaterialTheme
                                        .colorScheme
                                        .surfaceVariant
                                )
                                .padding(
                                    horizontal = 14.dp,
                                    vertical = 10.dp
                                )
                        ) {

                            Text(
                                text =
                                    "ChatApp AI is typing..."
                            )
                        }
                    }
                }
            }
        }


        // ==========================================
        // MESSAGE INPUT
        // ==========================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            OutlinedTextField(
                value = messageText,

                onValueChange = {
                    messageText = it
                },

                modifier =
                    Modifier.weight(1f),

                placeholder = {
                    Text("Ask ChatApp AI...")
                },

                singleLine = true,

                enabled = !isLoading
            )


            // ======================================
            // SEND BUTTON
            // ======================================

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clickable {

                        if (
                            messageText.isNotBlank() &&
                            !isLoading
                        ) {

                            val userMessage =
                                messageText.trim()

                            messages.add(
                                AIMessage(
                                    text = userMessage,
                                    isUser = true
                                )
                            )

                            messageText = ""

                            isLoading = true

                            coroutineScope.launch {

                                try {

                                    val response =
                                        model.generateContent(
                                            userMessage
                                        )

                                    val aiResponse =
                                        response.text
                                            ?: "Sorry, I couldn't generate a response."

                                    messages.add(
                                        AIMessage(
                                            text = aiResponse,
                                            isUser = false
                                        )
                                    )

                                } catch (e: Exception) {

                                    messages.add(
                                        AIMessage(
                                            text =
                                                "Sorry, something went wrong.\n\n" +
                                                        e.message,
                                            isUser = false
                                        )
                                    )
                                }

                                isLoading = false
                            }
                        }
                    },

                contentAlignment = Alignment.Center
            ) {

                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send"
                )
            }
        }
    }
}