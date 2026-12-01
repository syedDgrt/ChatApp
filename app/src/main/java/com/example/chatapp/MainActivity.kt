package com.example.chatapp

import android.Manifest

import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast


import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import com.example.chatapp.ui.theme.ChatAppTheme

import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

import coil.compose.AsyncImage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


// =====================================================
// MAIN ACTIVITY
// =====================================================

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)

        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
        }

        enableEdgeToEdge()

        // =================================================
        // NOTIFICATION PERMISSION
        // Android 13+
        // =================================================

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        Manifest.permission.POST_NOTIFICATIONS
                    ),
                    100
                )
            }
        }

        setContent {

            ChatAppTheme {

                AppNavigation()
            }
        }
    }
}


// =====================================================
// NAVIGATION
// =====================================================

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {

        // =================================================
        // LOGIN
        // =================================================

        composable("login") {

            LoginScreen(

                onLoginSuccess = {

                    navController.navigate("home") {

                        popUpTo("login") {
                            inclusive = true
                        }
                    }
                }
            )
        }


        // =================================================
        // HOME
        // =================================================

        composable("home") {

            HomeScreen(

                onUserClick = { userId ->

                    navController.navigate(
                        "chat/$userId"
                    )
                },

                onAIChatClick = {

                    navController.navigate(
                        "ai_chat"
                    )
                },

                onLogout = {

                    FirebaseAuth
                        .getInstance()
                        .signOut()

                    navController.navigate("login") {

                        popUpTo(0)
                    }
                }
            )
        }


        // =================================================
        // NORMAL CHAT
        // =================================================

        composable("chat/{userId}") {

                backStackEntry ->

            val userId =
                backStackEntry.arguments
                    ?.getString("userId")
                    ?: ""

            ChatScreen(

                userId = userId,

                onBack = {

                    navController.popBackStack()
                }
            )
        }


        // =================================================
        // AI CHAT 🤖
        // =================================================

        composable("ai_chat") {

            AIChatScreen(

                onBack = {

                    navController.popBackStack(
                        "home",
                        false
                    )
                }
            )
        }
    }
}


// =====================================================
// LOGIN SCREEN
// =====================================================

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit
) {

    val context = LocalContext.current

    val credentialManager =
        CredentialManager.create(context)


    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center
    ) {

        Text(
            text = "ChatApp",
            style =
                MaterialTheme
                    .typography
                    .headlineMedium
        )


        Text(
            text = "Welcome Back!"
        )


        Spacer(
            modifier = Modifier.height(20.dp)
        )


        Button(

            onClick = {

                val googleIdOption =
                    GetGoogleIdOption.Builder()

                        .setServerClientId(context.getString(R.string.default_web_client_id))

                        .setFilterByAuthorizedAccounts(
                            false
                        )

                        .build()


                val request =
                    GetCredentialRequest.Builder()

                        .addCredentialOption(
                            googleIdOption
                        )

                        .build()


                CoroutineScope(
                    Dispatchers.Main
                ).launch {

                    try {

                        val result =
                            credentialManager.getCredential(
                                context = context,
                                request = request
                            )


                        val credential =
                            result.credential


                        val googleCredential =
                            GoogleIdTokenCredential
                                .createFrom(
                                    credential.data
                                )


                        val idToken =
                            googleCredential.idToken


                        val firebaseCredential =
                            GoogleAuthProvider.getCredential(
                                idToken,
                                null
                            )


                        FirebaseAuth
                            .getInstance()
                            .signInWithCredential(
                                firebaseCredential
                            )
                            .addOnCompleteListener { task ->

                                if (task.isSuccessful) {

                                    val user =
                                        FirebaseAuth
                                            .getInstance()
                                            .currentUser


                                    if (user != null) {

                                        // =================================================
                                        // SAVE USER + PROFILE PHOTO
                                        // =================================================

                                        val userData =
                                            hashMapOf(

                                                "name" to (
                                                        user.displayName
                                                            ?: "Unknown"
                                                        ),

                                                "email" to (
                                                        user.email
                                                            ?: ""
                                                        ),

                                                "uid" to user.uid,

                                                "photoUrl" to (
                                                        user.photoUrl
                                                            ?.toString()
                                                            ?: ""
                                                        )
                                            )


                                        FirebaseFirestore
                                            .getInstance()
                                            .collection("users")
                                            .document(user.uid)
                                            .set(userData)

                                            .addOnSuccessListener {

                                                Toast.makeText(
                                                    context,
                                                    "Login Success!",
                                                    Toast.LENGTH_SHORT
                                                ).show()

                                                onLoginSuccess()
                                            }
                                    }

                                } else {

                                    Toast.makeText(
                                        context,
                                        "Firebase Error: ${task.exception?.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }

                    } catch (
                        e: GetCredentialException
                    ) {

                        Toast.makeText(
                            context,
                            "Error: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },

            modifier =
                Modifier.fillMaxWidth()

        ) {

            Text(
                text = "Continue with Google"
            )
        }
    }
}


// =====================================================
// HOME SCREEN
// =====================================================

@Composable
fun HomeScreen(

    onUserClick: (String) -> Unit,

    onAIChatClick: () -> Unit,

    onLogout: () -> Unit
) {

    val users =
        remember {

            mutableStateListOf<
                    Map<String, String>
                    >()
        }


    var searchText by remember {

        mutableStateOf("")
    }


    val db =
        FirebaseFirestore
            .getInstance()


    // =================================================
    // REAL-TIME USER LIST
    // =================================================

    LaunchedEffect(Unit) {

        db.collection("users")

            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    return@addSnapshotListener
                }


                users.clear()


                if (snapshot != null) {

                    for (document in snapshot.documents) {

                        val uid =
                            document.getString("uid")
                                ?: ""


                        // HIDE CURRENT USER

                        if (
                            uid ==
                            FirebaseAuth
                                .getInstance()
                                .currentUser
                                ?.uid
                        ) {

                            continue
                        }


                        val user =
                            mapOf(

                                "name" to (
                                        document.getString("name")
                                            ?: "Unknown"
                                        ),

                                "email" to (
                                        document.getString("email")
                                            ?: ""
                                        ),

                                "uid" to uid,

                                "photoUrl" to (
                                        document.getString("photoUrl")
                                            ?: ""
                                        )
                            )


                        users.add(user)
                    }
                }
            }
    }


    // =================================================
    // SEARCHED USERS
    // =================================================

    val filteredUsers =
        users.filter { user ->

            val name =
                user["name"]
                    ?.lowercase()
                    ?: ""

            val email =
                user["email"]
                    ?.lowercase()
                    ?: ""

            val search =
                searchText
                    .lowercase()
                    .trim()


            name.contains(search) ||
                    email.contains(search)
        }


    // =================================================
    // HOME UI
    // =================================================

    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        // =================================================
        // TOP BAR
        // =================================================

        Row(

            modifier =
                Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.SpaceBetween,

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Text(

                text = "ChatApp Users",

                style =
                    MaterialTheme
                        .typography
                        .headlineSmall
            )


            Button(

                onClick = {

                    onLogout()
                }

            ) {

                Text(
                    text = "Logout"
                )
            }
        }


        Spacer(
            modifier = Modifier.height(15.dp)
        )


        // =================================================
        // AI CHAT BUTTON
        // =================================================

        Button(

            onClick = {

                onAIChatClick()
            },

            modifier =
                Modifier.fillMaxWidth()

        ) {

            Text(
                text = "🤖 ChatApp AI"
            )
        }


        Spacer(
            modifier = Modifier.height(15.dp)
        )


        // =================================================
        // SEARCH BOX
        // =================================================

        TextField(

            value = searchText,

            onValueChange = {

                searchText = it
            },

            modifier =
                Modifier.fillMaxWidth(),

            placeholder = {

                Text(
                    text = "Search users..."
                )
            },

            singleLine = true,

            shape =
                RoundedCornerShape(20.dp),

            colors =
                TextFieldDefaults.colors()
        )


        Spacer(
            modifier = Modifier.height(15.dp)
        )


        // =================================================
        // USER LIST
        // =================================================

        LazyColumn {

            items(filteredUsers) { user ->

                Row(

                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {

                            onUserClick(
                                user["uid"] ?: ""
                            )
                        }
                        .padding(12.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    if (
                        !user["photoUrl"]
                            .isNullOrEmpty()
                    ) {

                        AsyncImage(

                            model =
                                user["photoUrl"],

                            contentDescription =
                                "Profile picture",

                            modifier =
                                Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                        )

                    } else {

                        Box(

                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme
                                        .colorScheme
                                        .primary
                                ),

                            contentAlignment =
                                Alignment.Center
                        ) {

                            Text(

                                text =
                                    (user["name"] ?: "U")
                                        .first()
                                        .uppercase(),

                                color =
                                    Color.White
                            )
                        }
                    }


                    Spacer(
                        modifier =
                            Modifier.size(12.dp)
                    )


                    Column {

                        Text(

                            text =
                                user["name"]
                                    ?: "Unknown"
                        )


                        Text(

                            text =
                                user["email"]
                                    ?: ""
                        )
                    }
                }
            }
        }
    }
}


// =====================================================
// CHAT SCREEN
// =====================================================

@Composable
fun ChatScreen(

    userId: String,

    onBack: () -> Unit
) {

    val context =
        LocalContext.current


    val currentUser =
        FirebaseAuth
            .getInstance()
            .currentUser


    val db =
        FirebaseFirestore
            .getInstance()


    val messages =
        remember {

            mutableStateListOf<
                    Map<String, String>
                    >()
        }


    var messageText by remember {

        mutableStateOf("")
    }


    var otherUserName by remember {

        mutableStateOf("Chat")
    }


    var otherUserPhoto by remember {

        mutableStateOf("")
    }


    var otherUserTyping by remember {

        mutableStateOf(false)
    }


    val myUid =
        currentUser?.uid
            ?: ""


    val chatId =
        if (myUid < userId) {

            "${myUid}_${userId}"

        } else {

            "${userId}_${myUid}"
        }


    // =================================================
    // GET OTHER USER NAME + PHOTO
    // =================================================

    LaunchedEffect(userId) {

        db.collection("users")
            .document(userId)
            .get()

            .addOnSuccessListener { document ->

                otherUserName =
                    document.getString("name")
                        ?: "Chat"

                otherUserPhoto =
                    document.getString("photoUrl")
                        ?: ""
            }
    }


    // =================================================
    // LISTEN FOR TYPING
    // =================================================

    LaunchedEffect(userId) {

        if (currentUser == null) {

            return@LaunchedEffect
        }


        db.collection("chats")
            .document(chatId)

            .addSnapshotListener {

                    snapshot,
                    error ->

                if (error != null) {

                    return@addSnapshotListener
                }


                if (snapshot != null) {

                    val typingValue =
                        snapshot.getBoolean(
                            "typing_$userId"
                        )
                            ?: false


                    otherUserTyping =
                        typingValue
                }
            }
    }


    // =================================================
    // REAL-TIME MESSAGES
    // =================================================

    LaunchedEffect(userId) {

        if (currentUser == null) {

            return@LaunchedEffect
        }


        db.collection("chats")
            .document(chatId)
            .collection("messages")

            .orderBy(
                "timestamp",
                Query.Direction.ASCENDING
            )

            .addSnapshotListener {

                    snapshot,
                    error ->

                if (error != null) {

                    return@addSnapshotListener
                }


                messages.clear()


                if (snapshot != null) {

                    for (
                    document in
                    snapshot.documents
                    ) {

                        val senderId =
                            document.getString(
                                "senderId"
                            )
                                ?: ""


                        val text =
                            document.getString(
                                "text"
                            )
                                ?: ""


                        val timestamp =
                            document.getLong(
                                "timestamp"
                            )


                        val timeText =
                            if (timestamp != null) {

                                SimpleDateFormat(
                                    "hh:mm a",
                                    Locale.getDefault()
                                ).format(
                                    Date(timestamp)
                                )

                            } else {

                                ""
                            }


                        val read =
                            document.getBoolean(
                                "read"
                            )
                                ?: false


                        // MARK RECEIVED MESSAGE AS READ

                        if (
                            senderId != myUid &&
                            !read
                        ) {

                            document.reference.update(
                                "read",
                                true
                            )
                        }


                        val message =
                            mapOf(

                                "id" to document.id,

                                "senderId" to senderId,

                                "text" to text,

                                "time" to timeText,

                                "read" to read.toString()
                            )


                        messages.add(message)
                    }
                }
            }
    }


    // =================================================
    // STOP TYPING WHEN SCREEN CLOSES
    // =================================================

    DisposableEffect(userId) {

        onDispose {

            if (currentUser != null) {

                db.collection("chats")
                    .document(chatId)
                    .set(

                        mapOf(
                            "typing_$myUid" to false
                        ),

                        SetOptions.merge()
                    )
            }
        }
    }


    // =================================================
    // CHAT UI
    // =================================================

    Column(

        modifier =
            Modifier.fillMaxSize()
    ) {


        // =================================================
        // HEADER
        // =================================================

        Row(

            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {


            // BACK BUTTON

            Box(

                modifier = Modifier
                    .size(60.dp)
                    .clickable {

                        onBack()
                    }
                    .background(
                        MaterialTheme
                            .colorScheme
                            .primary,
                        RoundedCornerShape(12.dp)
                    ),

                contentAlignment =
                    Alignment.Center
            ) {

                Text(

                    text = "←",

                    color = Color.White
                )
            }


            Spacer(
                modifier =
                    Modifier.size(10.dp)
            )


            // CHAT PROFILE PHOTO

            if (otherUserPhoto.isNotEmpty()) {

                AsyncImage(

                    model =
                        otherUserPhoto,

                    contentDescription =
                        "Profile picture",

                    modifier =
                        Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                )

            } else {

                Box(

                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme
                                .colorScheme
                                .primary
                        ),

                    contentAlignment =
                        Alignment.Center
                ) {

                    Text(

                        text =
                            otherUserName
                                .firstOrNull()
                                ?.uppercase()
                                ?: "U",

                        color =
                            Color.White
                    )
                }
            }


            Spacer(
                modifier =
                    Modifier.size(10.dp)
            )


            // USER NAME + STATUS

            Column {

                Text(

                    text =
                        otherUserName,

                    style =
                        MaterialTheme
                            .typography
                            .titleLarge
                )


                if (otherUserTyping) {

                    Text(
                        text = "Typing..."
                    )

                } else {

                    Text(
                        text = "Online"
                    )
                }
            }
        }


        // =================================================
        // MESSAGES
        // =================================================

        LazyColumn(

            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp
                )
        ) {

            items(messages) { message ->


                val isMine =
                    message["senderId"] ==
                            currentUser?.uid


                val messageId =
                    message["id"]
                        ?: ""


                Row(

                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            vertical = 4.dp
                        ),

                    horizontalArrangement =
                        if (isMine) {

                            Arrangement.End

                        } else {

                            Arrangement.Start
                        }
                ) {


                    // MESSAGE BUBBLE

                    Box(

                        modifier = Modifier
                            .clip(
                                RoundedCornerShape(
                                    16.dp
                                )
                            )
                            .background(

                                if (isMine) {

                                    MaterialTheme
                                        .colorScheme
                                        .primary

                                } else {

                                    MaterialTheme
                                        .colorScheme
                                        .surfaceVariant
                                }
                            )
                            .pointerInput(messageId) {

                                detectTapGestures(

                                    onLongPress = {

                                        if (
                                            isMine &&
                                            messageId.isNotEmpty()
                                        ) {

                                            db.collection("chats")
                                                .document(chatId)
                                                .collection("messages")
                                                .document(messageId)
                                                .delete()

                                                .addOnSuccessListener {

                                                    Toast.makeText(
                                                        context,
                                                        "Message deleted",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                        }
                                    }
                                )
                            }
                            .padding(
                                horizontal = 14.dp,
                                vertical = 10.dp
                            )
                    ) {

                        Column {

                            Text(

                                text =
                                    message["text"]
                                        ?: "",

                                color =
                                    if (isMine) {

                                        Color.White

                                    } else {

                                        MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant
                                    }
                            )


                            Spacer(
                                modifier =
                                    Modifier.height(3.dp)
                            )


                            Text(

                                text =
                                    message["time"]
                                        ?: "",

                                style =
                                    MaterialTheme
                                        .typography
                                        .labelSmall,

                                color =
                                    if (isMine) {

                                        Color.White

                                    } else {

                                        MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant
                                    }
                            )


                            // SEEN STATUS

                            if (isMine) {

                                Spacer(
                                    modifier =
                                        Modifier.height(2.dp)
                                )


                                Text(

                                    text =
                                        if (
                                            message["read"] ==
                                            "true"
                                        ) {

                                            "Seen ✓✓"

                                        } else {

                                            "Sent ✓"
                                        },

                                    style =
                                        MaterialTheme
                                            .typography
                                            .labelSmall,

                                    color =
                                        Color.White
                                )
                            }


                            // DELETE HINT

                            if (isMine) {

                                Text(

                                    text =
                                        "Long press to delete",

                                    style =
                                        MaterialTheme
                                            .typography
                                            .labelSmall,

                                    color =
                                        Color.White
                                )
                            }
                        }
                    }
                }
            }
        }


        // =================================================
        // MESSAGE INPUT
        // =================================================

        Row(

            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),

            verticalAlignment =
                Alignment.CenterVertically
        ) {


            TextField(

                value =
                    messageText,

                onValueChange = {

                    messageText = it


                    // TYPING INDICATOR

                    if (currentUser != null) {

                        db.collection("chats")
                            .document(chatId)
                            .set(

                                mapOf(
                                    "typing_$myUid" to
                                            it.isNotEmpty()
                                ),

                                SetOptions.merge()
                            )
                    }

                },

                modifier =
                    Modifier.weight(1f),

                placeholder = {

                    Text(
                        text = "Type a message..."
                    )
                },

                shape =
                    RoundedCornerShape(24.dp),

                colors =
                    TextFieldDefaults.colors(),

                singleLine = true
            )


            Spacer(
                modifier =
                    Modifier.size(6.dp)
            )


            // SEND BUTTON

            Button(

                onClick = {

                    if (
                        messageText.isBlank() ||
                        currentUser == null
                    ) {

                        return@Button
                    }


                    val message =
                        hashMapOf(

                            "senderId" to myUid,

                            "receiverId" to userId,

                            "text" to messageText,

                            "timestamp" to
                                    System.currentTimeMillis(),

                            "read" to false
                        )


                    db.collection("chats")
                        .document(chatId)
                        .collection("messages")
                        .add(message)

                        .addOnSuccessListener {

                            messageText = ""


                            // STOP TYPING

                            db.collection("chats")
                                .document(chatId)
                                .set(

                                    mapOf(
                                        "typing_$myUid" to false
                                    ),

                                    SetOptions.merge()
                                )
                        }

                        .addOnFailureListener { error ->

                            Toast.makeText(

                                context,

                                "Message failed: ${error.message}",

                                Toast.LENGTH_SHORT

                            ).show()
                        }
                }

            ) {

                Text(
                    text = "Send"
                )
            }
        }
    }
}