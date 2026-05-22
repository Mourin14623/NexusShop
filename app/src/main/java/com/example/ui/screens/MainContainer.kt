package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainContainer(
    viewModel: ShoppingViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val navStack by viewModel.navigationStack.collectAsState()
    val cartList by viewModel.cartItems.collectAsState()

    // Aggregate quantities for cart badge decoration
    val cartSize = remember(cartList) {
        cartList.sumOf { it.cartItem.quantity }
    }

    // Capture standard hardware back clicks
    BackHandler(enabled = navStack.size > 1) {
        viewModel.navigateBack()
    }

    // Manage toasts/messages
    val toastMessage by viewModel.uiToastMessage.collectAsState()
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(3000)
            viewModel.dismissToast()
        }
    }

    Scaffold(
        bottomBar = {
            // Respect standard window insets for bottom home sliders with explicit border divider
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                NavigationBar(
                    modifier = Modifier.testTag("main_bottom_nav"),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 0.dp
                ) {
                // Home button
                NavigationBarItem(
                    selected = currentScreen is Screen.Home,
                    onClick = { viewModel.navigateToHomeDirectly() },
                    icon = {
                        Icon(
                            imageVector = if (currentScreen is Screen.Home) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_home_btn")
                )

                // Cart button with badge
                NavigationBarItem(
                    selected = currentScreen is Screen.Cart,
                    onClick = {
                        // Reset navigation stack to a clear Cart route
                        viewModel.navigateToHomeDirectly()
                        viewModel.navigateTo(Screen.Cart)
                    },
                    icon = {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (currentScreen is Screen.Cart) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                contentDescription = "Cart"
                            )
                            CartBadge(
                                count = cartSize,
                                modifier = Modifier.offset(x = 6.dp, y = (-4).dp)
                            )
                        }
                    },
                    label = { Text("Cart", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_cart_btn")
                )

                // Orders button
                NavigationBarItem(
                    selected = currentScreen is Screen.Orders,
                    onClick = {
                        viewModel.navigateToHomeDirectly()
                        viewModel.navigateTo(Screen.Orders)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentScreen is Screen.Orders) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Orders"
                        )
                    },
                    label = { Text("Orders", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_orders_btn")
                )

                // Account button
                NavigationBarItem(
                    selected = currentScreen is Screen.Account || currentScreen is Screen.LoginRegister,
                    onClick = {
                        viewModel.navigateToHomeDirectly()
                        viewModel.navigateTo(Screen.Account)
                    },
                    icon = {
                        Icon(
                            imageVector = if (currentScreen is Screen.Account) Icons.Filled.Person else Icons.Outlined.Person,
                            contentDescription = "Account"
                        )
                    },
                    label = { Text("Account", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_account_btn")
                )
            }
        }
    },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Dynamic Screen Resolver with elegant slide transitions
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    slideInHorizontally { width -> width / 3 } + fadeIn() with
                            slideOutHorizontally { width -> -width / 3 } + fadeOut()
                },
                label = "Screen Transitions"
            ) { target ->
                when (target) {
                    is Screen.Home -> HomeScreen(viewModel = viewModel)
                    is Screen.ProductDetail -> ProductDetailScreen(productId = target.productId, viewModel = viewModel)
                    is Screen.Cart -> CartScreen(viewModel = viewModel)
                    is Screen.Checkout -> CheckoutScreen(viewModel = viewModel)
                    is Screen.Orders -> OrdersScreen(viewModel = viewModel)
                    is Screen.Account -> AccountScreen(viewModel = viewModel)
                    is Screen.LoginRegister -> LoginRegisterScreen(viewModel = viewModel)
                    is Screen.AdminPanel -> AdminPanelScreen(viewModel = viewModel)
                    is Screen.AdminProductEdit -> AdminProductEditScreen(productId = target.productId, viewModel = viewModel)
                }
            }

            // Elegant overlay Toast system
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .padding(bottom = 8.dp)
            ) {
                toastMessage?.let { text ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.inverseSurface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.dismissToast() }
                            .testTag("app_toast")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = text,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1.0f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
