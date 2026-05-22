package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface Screen {
    object Home : Screen
    data class ProductDetail(val productId: Long) : Screen
    object Cart : Screen
    object Checkout : Screen
    object Orders : Screen
    object Account : Screen
    object LoginRegister : Screen
    object AdminPanel : Screen
    data class AdminProductEdit(val productId: Long?) : Screen
}

data class CartItemWithProduct(
    val cartItem: CartItem,
    val product: Product
)

class ShoppingViewModel(application: Application) : AndroidViewModel(application) {
    private val database = ECommerceDatabase.getDatabase(application)
    val repository = ShoppingRepository(database)

    // Navigation Stack
    private val _navigationStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val navigationStack: StateFlow<List<Screen>> = _navigationStack.asStateFlow()

    val currentScreen: StateFlow<Screen> = _navigationStack
        .map { it.lastOrNull() ?: Screen.Home }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Screen.Home)

    // User State
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Screen-specific state
    val allProducts: StateFlow<List<Product>> = repository.getAllProductsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtering & Searching state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Filtered Products List
    val filteredProducts: StateFlow<List<Product>> = combine(
        allProducts,
        _searchQuery,
        _selectedCategory
    ) { products, query, category ->
        var list = products
        if (!category.isNullOrEmpty() && category != "All") {
            list = list.filter { it.category.equals(category, ignoreCase = true) }
        }
        if (query.isNotEmpty()) {
            list = list.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.description.contains(query, ignoreCase = true)
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cart Items of Current User (or fallback to user ID = 0 for Guests so Guest can shop easily!)
    private val activeUserId: Flow<Long> = _currentUser.map { it?.userId ?: 0L }

    val cartItems: StateFlow<List<CartItemWithProduct>> = activeUserId
        .flatMapLatest { userId -> repository.getCartForUser(userId) }
        .combine(allProducts) { items, products ->
            items.mapNotNull { cartItem ->
                val prod = products.find { it.id == cartItem.productId }
                if (prod != null) CartItemWithProduct(cartItem, prod) else null
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Total Cart Value
    val cartTotal: StateFlow<Double> = cartItems.map { list ->
        list.sumOf { it.product.price * it.cartItem.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Orders State
    val userOrders: StateFlow<List<Order>> = activeUserId
        .flatMapLatest { userId -> repository.getOrdersForUser(userId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin: All orders across all customers
    val allCustomerOrders: StateFlow<List<Order>> = repository.getAllOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Wishlist State Flow
    val wishlistProducts: StateFlow<List<Product>> = activeUserId
        .flatMapLatest { userId -> repository.getWishlistForUser(userId) }
        .combine(allProducts) { wishlistItems, products ->
            wishlistItems.mapNotNull { item ->
                products.find { it.id == item.productId }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistedIds: StateFlow<Set<Long>> = wishlistProducts
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Real purchase verification set per user
    val purchasedProductIds: StateFlow<Set<Long>> = combine(userOrders, allProducts) { orders, products ->
        val purchased = mutableSetOf<Long>()
        // If user is guest, we can also let them review or restrict. The prompt says "products they have purchased".
        for (prod in products) {
            for (ord in orders) {
                if (ord.itemsSummary.contains(prod.title, ignoreCase = true)) {
                    purchased.add(prod.id)
                    break
                }
            }
        }
        purchased
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Review lists per Product
    private val _activeProductIdForReviews = MutableStateFlow<Long?>(null)
    val activeProductReviews: StateFlow<List<Review>> = _activeProductIdForReviews
        .flatMapLatest { productId ->
            if (productId != null) repository.getReviewsForProduct(productId)
            else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Authentication messages
    private val _authStateMessage = MutableStateFlow<String?>(null)
    val authStateMessage: StateFlow<String?> = _authStateMessage.asStateFlow()

    // Toast-like message state
    private val _uiToastMessage = MutableStateFlow<String?>(null)
    val uiToastMessage: StateFlow<String?> = _uiToastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.prepopulateProductsIfNeeded()
            // Create a default user so they can login or run right out of the box
            val demoUser = repository.getUserByEmail("demo@example.com")
            if (demoUser == null) {
                repository.registerUser(
                    User(
                        email = "demo@example.com",
                        passwordHash = "password123",
                        fullName = "Alice Developer",
                        phone = "+1 (555) 019-2834",
                        address = "1600 Amphitheatre Pkwy, Mountain View, CA",
                        isAdmin = false
                    )
                )
            }
            val adminUser = repository.getUserByEmail("admin@example.com")
            if (adminUser == null) {
                repository.registerUser(
                    User(
                        email = "admin@example.com",
                        passwordHash = "admin123",
                        fullName = "Administrator Core",
                        phone = "+1 (555) 999-0000",
                        address = "Nexus HQ Platform, Tech District Suite 9",
                        isAdmin = true
                    )
                )
            }
        }
    }

    // Navigation triggers
    fun navigateTo(screen: Screen) {
        _navigationStack.update { stack ->
            stack + screen
        }
    }

    fun navigateBack() {
        _navigationStack.update { stack ->
            if (stack.size > 1) {
                stack.dropLast(1)
            } else {
                stack
            }
        }
    }

    fun navigateToHomeDirectly() {
        _navigationStack.value = listOf(Screen.Home)
    }

    // Search and category setup
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun setActiveProductIdForReviews(productId: Long) {
        _activeProductIdForReviews.value = productId
    }

    // AUTH MANAGEMENT
    fun login(email: String, passwordHash: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authStateMessage.value = null
            val user = repository.getUserByEmail(email)
            if (user != null && user.passwordHash == passwordHash) {
                _currentUser.value = user
                showToast("Welcome back, ${user.fullName}!")
                onSuccess()
            } else {
                _authStateMessage.value = "Invalid email or password."
            }
        }
    }

    fun register(email: String, passwordHash: String, fullName: String, phone: String, address: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authStateMessage.value = null
            if (email.isEmpty() || passwordHash.isEmpty() || fullName.isEmpty()) {
                _authStateMessage.value = "All fields are required."
                return@launch
            }
            val existing = repository.getUserByEmail(email)
            if (existing != null) {
                _authStateMessage.value = "An account with this email already exists."
                return@launch
            }
            val newUser = User(
                email = email,
                passwordHash = passwordHash,
                fullName = fullName,
                phone = phone,
                address = address
            )
            val newId = repository.registerUser(newUser)
            _currentUser.value = newUser.copy(userId = newId)
            showToast("Account successfully created!")
            onSuccess()
        }
    }

    fun logout() {
        viewModelScope.launch {
            _currentUser.value = null
            showToast("Log out successful.")
        }
    }

    fun updateProfile(fullName: String, phone: String, address: String) {
        viewModelScope.launch {
            val current = _currentUser.value ?: return@launch
            val updated = current.copy(fullName = fullName, phone = phone, address = address)
            repository.updateUser(updated)
            _currentUser.value = updated
            showToast("Profile updated successfully!")
        }
    }

    // CART MANAGEMENT
    fun addToCart(product: Product) {
        viewModelScope.launch {
            val userId = _currentUser.value?.userId ?: 0L
            repository.addToCart(userId, product.id, 1)
            showToast("Added '${product.title}' to cart")
        }
    }

    fun updateCartQuantity(productId: Long, quantity: Int) {
        viewModelScope.launch {
            val userId = _currentUser.value?.userId ?: 0L
            repository.updateCartItemQuantity(userId, productId, quantity)
        }
    }

    fun removeFromCart(productId: Long) {
        viewModelScope.launch {
            val userId = _currentUser.value?.userId ?: 0L
            repository.deleteCartItem(userId, productId)
            showToast("Item removed from cart")
        }
    }

    fun clearCart(userId: Long) {
        viewModelScope.launch {
            repository.clearCart(userId)
            showToast("Cart cleared")
        }
    }

    // CHECKOUT & PAYMENT INTEGRATION (Simulate authentic network checkout gateway)
    fun processCheckout(paymentMethod: String, address: String, phone: String) {
        viewModelScope.launch {
            val userId = _currentUser.value?.userId ?: 0L
            val currentCart = cartItems.value
            val total = cartTotal.value

            if (currentCart.isEmpty()) {
                showToast("Your cart is empty.")
                return@launch
            }

            // Summarize the order components
            val summary = currentCart.joinToString { "${it.product.title} x${it.cartItem.quantity}" }

            // Deduct stock levels (inventory enforcement)
            currentCart.forEach { cartWithProduct ->
                val product = cartWithProduct.product
                val orderedQty = cartWithProduct.cartItem.quantity
                val updatedStock = maxOf(0, product.stock - orderedQty)
                repository.updateProduct(product.copy(stock = updatedStock))
            }

            // Create the real transaction Order row
            val order = Order(
                userId = userId,
                itemsSummary = summary,
                totalPrice = total,
                paymentMethod = paymentMethod,
                shippingAddress = address
            )
            repository.insertOrder(order)

            // Clear database cart table for user
            repository.clearCart(userId)

            showToast("Order Placed Successfully via $paymentMethod!")
            
            // Navigate to Home as root and Orders as current screen
            _navigationStack.value = listOf(Screen.Home, Screen.Orders)
        }
    }

    // REVIEW SYSTEM
    fun submitReview(productId: Long, rating: Int, comment: String) {
        viewModelScope.launch {
            val userName = _currentUser.value?.fullName ?: "Anonymous Customer"
            val review = Review(
                productId = productId,
                userName = userName,
                rating = rating,
                comment = comment
            )
            repository.insertReview(review)

            // Dynamic review aggregation metrics inside product profile
            val product = repository.getProductById(productId)
            if (product != null) {
                val newReviewCount = product.reviewCount + 1
                val newRating = ((product.rating * product.reviewCount) + rating) / newReviewCount
                repository.updateProduct(
                    product.copy(
                        reviewCount = newReviewCount,
                        rating = String.format("%.1f", newRating).toDoubleOrNull() ?: newRating
                    )
                )
            }
            showToast("Thank you for your rating & review!")
        }
    }

    // WISHLIST ACTIONS
    fun toggleWishlist(product: Product) {
        viewModelScope.launch {
            val userId = _currentUser.value?.userId
            if (userId == null) {
                showToast("Please log in to manage your wishlist!")
                navigateTo(Screen.LoginRegister)
                return@launch
            }
            val isCurrentlyWishlisted = wishlistedIds.value.contains(product.id)
            if (isCurrentlyWishlisted) {
                repository.removeFromWishlist(userId, product.id)
                showToast("Removed '${product.title}' from wishlist")
            } else {
                repository.addToWishlist(userId, product.id)
                showToast("Added '${product.title}' to wishlist")
            }
        }
    }

    // ADMIN PANEL ACTIONS
    fun adminAddProduct(title: String, description: String, price: Double, imageUrl: String, category: String, stock: Int) {
        viewModelScope.launch {
            val defaultUrl = if (imageUrl.trim().isEmpty()) {
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80"
            } else {
                imageUrl
            }
            repository.insertProduct(
                Product(
                    title = title,
                    description = description,
                    price = price,
                    imageUrl = defaultUrl,
                    category = category,
                    rating = 5.0,
                    reviewCount = 1,
                    stock = stock
                )
            )
            showToast("Product '$title' added successfully!")
            navigateBack()
        }
    }

    fun adminUpdateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
            showToast("Product '${product.title}' updated successfully!")
            navigateBack()
        }
    }

    fun adminUpdateStock(productId: Long, newStock: Int) {
        viewModelScope.launch {
            val product = repository.getProductById(productId)
            if (product != null) {
                repository.updateProduct(product.copy(stock = newStock))
                showToast("Stock for '${product.title}' updated to $newStock")
            }
        }
    }

    fun showToast(msg: String) {
        _uiToastMessage.value = msg
    }

    fun dismissToast() {
        _uiToastMessage.value = null
    }
}
