package com.shoppie.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shoppie.data.models.CartItemWithProduct
import com.shoppie.ui.screens.*
import com.shoppie.viewmodel.AuthViewModel
import com.shoppie.viewmodel.CartViewModel
import com.shoppie.viewmodel.OrderViewModel

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object ProductCatalog : Screen("product_catalog")
    object Cart : Screen("cart")
    object Orders : Screen("orders")
    object FAQ : Screen("faq")
    object Profile : Screen("profile")
    object Checkout : Screen("checkout")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    startDestination: String
) {
    val currentUserId by authViewModel.currentUserId.collectAsState()
    val isAdmin by authViewModel.isAdmin.collectAsState()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.ProductCatalog.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                viewModel = authViewModel
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.ProductCatalog.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                viewModel = authViewModel
            )
        }

        composable(Screen.ProductCatalog.route) {
            val cartViewModel: CartViewModel = viewModel()
            ProductCatalogScreen(
                userId = currentUserId ?: "",
                isAdmin = isAdmin,
                onAddToCart = { productId ->
                    currentUserId?.let { userId ->
                        cartViewModel.addToCart(userId, productId)
                    }
                }
            )
        }

        composable(Screen.Cart.route) {
            val cartViewModel: CartViewModel = viewModel()
            CartScreen(
                userId = currentUserId ?: "",
                onCheckout = { cartItems ->
                    navController.navigate("${Screen.Checkout.route}/${cartItems.size}")
                },
                viewModel = cartViewModel
            )
        }

        composable(Screen.Orders.route) {
            OrdersScreen(userId = currentUserId ?: "")
        }

        composable(Screen.FAQ.route) {
            FAQScreen(
                userId = currentUserId ?: "",
                isAdmin = isAdmin
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                userId = currentUserId ?: "",
                isAdmin = isAdmin,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable("${Screen.Checkout.route}/{itemCount}") { backStackEntry ->
            val cartViewModel: CartViewModel = viewModel()
            val orderViewModel: OrderViewModel = viewModel()
            val cartItems by cartViewModel.cartItems.collectAsState()
            
            CheckoutScreen(
                cartItems = cartItems,
                userId = currentUserId ?: "",
                onCheckoutComplete = {
                    navController.navigate(Screen.Orders.route) {
                        popUpTo(Screen.ProductCatalog.route) { inclusive = false }
                    }
                },
                onCancel = {
                    navController.popBackStack()
                },
                cartViewModel = cartViewModel,
                orderViewModel = orderViewModel
            )
        }
    }
}

