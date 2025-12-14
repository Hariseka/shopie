package com.shoppie

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shoppie.viewmodel.CartViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shoppie.ui.navigation.NavGraph
import com.shoppie.ui.navigation.Screen
import com.shoppie.ui.theme.ShoppieTheme
import com.shoppie.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShoppieTheme {
                MainScreen()
            }
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val cartViewModel: CartViewModel = viewModel()
    val isAuthenticated by authViewModel.isAuthenticated.collectAsState()
    val currentUserId by authViewModel.currentUserId.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val cartItems by cartViewModel.cartItems.collectAsState()
    val cartItemCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    LaunchedEffect(Unit) {
        authViewModel.checkAuthStatus()
    }

    LaunchedEffect(currentUserId) {
        currentUserId?.let {
            cartViewModel.loadCart(it)
        }
    }

    val startDestination = if (isAuthenticated == true) {
        Screen.ProductCatalog.route
    } else {
        Screen.Login.route
    }

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated == true && currentRoute == Screen.Login.route) {
            navController.navigate(Screen.ProductCatalog.route) {
                popUpTo(Screen.Login.route) { inclusive = true }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (isAuthenticated == true && currentRoute != Screen.Login.route && currentRoute != Screen.Register.route && currentRoute != null && !currentRoute.startsWith(Screen.Checkout.route)) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = "Produk") },
                        label = { Text("Produk") },
                        selected = currentRoute == Screen.ProductCatalog.route,
                        onClick = { navController.navigate(Screen.ProductCatalog.route) }
                    )
                    NavigationBarItem(
                        icon = {
                            Box {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Keranjang")
                                if (cartItemCount > 0) {
                                    Badge(
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Text(
                                            text = if (cartItemCount > 99) "99+" else cartItemCount.toString(),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        },
                        label = { Text("Keranjang") },
                        selected = currentRoute == Screen.Cart.route,
                        onClick = { navController.navigate(Screen.Cart.route) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.List, contentDescription = "Pesanan") },
                        label = { Text("Pesanan") },
                        selected = currentRoute == Screen.Orders.route,
                        onClick = { navController.navigate(Screen.Orders.route) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Info, contentDescription = "FAQ") },
                        label = { Text("FAQ") },
                        selected = currentRoute == Screen.FAQ.route,
                        onClick = { navController.navigate(Screen.FAQ.route) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profil") },
                        label = { Text("Profil") },
                        selected = currentRoute == Screen.Profile.route,
                        onClick = { navController.navigate(Screen.Profile.route) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavGraph(
                navController = navController,
                authViewModel = authViewModel,
                startDestination = startDestination
            )
        }
    }
}