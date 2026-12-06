package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.SettingsDataStore
import com.example.data.WhatsAppRepository
import com.example.ui.components.ActiveCallOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ContactInfoScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WhatsAppClassicTheme
import com.example.viewmodel.WhatsAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
  const val HOME = "home"
  const val CHAT = "chat/{chatId}"
  const val CONTACT_INFO = "contact/{chatId}"
  const val PROFILE = "profile"
  const val SETTINGS = "settings"

  fun chat(chatId: String) = "chat/$chatId"

  fun contactInfo(chatId: String) = "contact/$chatId"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    )
    setContent {
      WhatsAppClassicTheme {
        WhatsAppAppRoot()
      }
    }
  }
}

@Composable
fun WhatsAppAppRoot(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedWhatsAppHost(currentUser = user)
    }
  }
}

@Composable
private fun AuthenticatedWhatsAppHost(currentUser: FirebaseUser) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val vm: WhatsAppViewModel =
    viewModel(
      key = currentUser.uid,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val repo = WhatsAppRepository(db = db, auth = Firebase.auth)
            val settingsStore = SettingsDataStore(app)
            WhatsAppViewModel(
              repository = repo,
              settingsStore = settingsStore,
              currentUserId = currentUser.uid,
              currentUser = currentUser,
            )
          }
        },
    )

  val navController = rememberNavController()
  val activeCall by vm.activeCall.collectAsStateWithLifecycle()

  val handleSignOut: () -> Unit = {
    signOut(credentialManager = credentialManager, scope = scope)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    NavHost(
      navController = navController,
      startDestination = Routes.HOME,
      modifier = Modifier.fillMaxSize(),
    ) {
      composable(Routes.HOME) {
        HomeScreen(
          viewModel = vm,
          currentUser = currentUser,
          onOpenChat = { chatId -> navController.navigate(Routes.chat(chatId)) },
          onOpenProfile = { navController.navigate(Routes.PROFILE) },
          onOpenSettings = { navController.navigate(Routes.SETTINGS) },
          onSignOut = handleSignOut,
        )
      }

      composable(
        route = Routes.CHAT,
        arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
      ) { backStackEntry ->
        val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
        ChatScreen(
          chatId = chatId,
          viewModel = vm,
          onBack = { navController.popBackStack() },
          onOpenContactInfo = { id -> navController.navigate(Routes.contactInfo(id)) },
        )
      }

      composable(
        route = Routes.CONTACT_INFO,
        arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
      ) { backStackEntry ->
        val chatId = backStackEntry.arguments?.getString("chatId").orEmpty()
        ContactInfoScreen(
          chatId = chatId,
          viewModel = vm,
          onBack = { navController.popBackStack() },
          onChatDeleted = {
            navController.popBackStack(Routes.HOME, inclusive = false)
          },
        )
      }

      composable(Routes.PROFILE) {
        ProfileScreen(
          viewModel = vm,
          currentUser = currentUser,
          onBack = { navController.popBackStack() },
        )
      }

      composable(Routes.SETTINGS) {
        SettingsScreen(
          viewModel = vm,
          onBack = { navController.popBackStack() },
          onOpenProfile = { navController.navigate(Routes.PROFILE) },
          onSignOut = handleSignOut,
        )
      }
    }

    activeCall?.let { callState ->
      BackHandler { vm.endActiveCall() }
      ActiveCallOverlay(
        callState = callState,
        onToggleMute = { vm.toggleCallMute() },
        onToggleSpeaker = { vm.toggleCallSpeaker() },
        onHangUp = { vm.endActiveCall() },
      )
    }
  }
}
