package com.example.indirimkodu

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.example.indirimkodu.databinding.ActivityMainBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.notification.FcmTopics
import kotlinx.coroutines.launch

/**
 * Tek Activity + Navigation Component. Üç görevi var:
 *  1) Alt menüyü yalnızca ana sekmelerde (Ana sayfa / Kaydedilenler / Profil) göstermek,
 *  2) Oturum açılınca ana sayfaya, çıkış yapılınca giriş ekranına yönlendirmek (tek doğru kaynak: Firebase oturumu),
 *  3) Kenardan kenara (edge-to-edge) ekranda sistem çubuklarına pay bırakmak.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private var bottomInset = 0

    private val topLevelDestinations =
        setOf(R.id.homeFragment, R.id.savedFragment, R.id.profileFragment)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInsets()

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        navController = navHost.navController

        setupBottomNavigation()

        // Açılışta giriş ekranı görünmeden doğru yere git, sonra değişiklikleri dinle
        val authRepository = appContainer.authRepository
        handleAuthState(authRepository.isLoggedIn)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                authRepository.observeAuthState().collect { user ->
                    handleAuthState(user != null)
                    if (user != null) {
                        FcmTopics.subscribe()
                        launch { runCatching { authRepository.ensureCurrentUserDocument() } }
                    } else {
                        FcmTopics.unsubscribe()
                    }
                }
            }
        }
    }

    private fun setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            bottomInset = bars.bottom
            updateBottomPadding()
            insets // tüketmiyoruz: alt menü kendi alt boşluğunu kendisi ekler
        }
    }

    /** Alt menü görünürken boşluğu o ekler; gizliyken içeriğe biz ekleriz. */
    private fun updateBottomPadding() {
        binding.navHost.updatePadding(bottom = if (binding.bottomNav.isVisible) 0 else bottomInset)
    }

    private fun setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId != navController.currentDestination?.id) {
                navController.navigate(item.itemId, null, navOptions {
                    launchSingleTop = true
                    popUpTo(R.id.homeFragment) { inclusive = false }
                })
            }
            true
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val isTopLevel = destination.id in topLevelDestinations
            binding.bottomNav.isVisible = isTopLevel
            if (isTopLevel) binding.bottomNav.menu.findItem(destination.id)?.isChecked = true
            updateBottomPadding()
        }
    }

    private fun handleAuthState(isLoggedIn: Boolean) {
        val current = navController.currentDestination?.id ?: return
        if (isLoggedIn && current == R.id.loginFragment) {
            navController.navigate(R.id.homeFragment, null, navOptions {
                popUpTo(R.id.loginFragment) { inclusive = true }
            })
        } else if (!isLoggedIn && current != R.id.loginFragment) {
            navController.navigate(R.id.loginFragment, null, navOptions {
                popUpTo(R.id.nav_graph) { inclusive = true }
            })
        }
    }
}
