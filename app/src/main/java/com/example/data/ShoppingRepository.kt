package com.example.data

import kotlinx.coroutines.flow.Flow

class ShoppingRepository(private val database: ECommerceDatabase) {
    private val userDao = database.userDao()
    private val productDao = database.productDao()
    private val reviewDao = database.reviewDao()
    private val orderDao = database.orderDao()
    private val cartDao = database.cartDao()
    private val wishlistDao = database.wishlistDao()

    // Users
    suspend fun getUserByEmail(email: String): User? = userDao.getUserByEmail(email)
    suspend fun getUserById(userId: Long): User? = userDao.getUserById(userId)
    suspend fun registerUser(user: User): Long = userDao.registerUser(user)
    suspend fun updateUser(user: User) = userDao.updateUser(user)

    // Products
    fun getAllProductsFlow(): Flow<List<Product>> = productDao.getAllProductsFlow()
    suspend fun getAllProducts(): List<Product> = productDao.getAllProducts()
    suspend fun getProductById(productId: Long): Product? = productDao.getProductById(productId)
    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)
    suspend fun insertProduct(product: Product): Long = productDao.insertProduct(product)

    // Prepopulate initial goods if the store is empty
    suspend fun prepopulateProductsIfNeeded() {
        if (productDao.getAllProducts().isEmpty()) {
            val defaultProducts = listOf(
                Product(
                    title = "Nexus Pro Wireless Headphones",
                    description = "Experience rich, high-fidelity sound, custom active noise cancelling, and premium memory-foam touch points designed for 40 hours of uninterrupted playback. Perfect for audio professionals and casual music enthusiasts alike.",
                    price = 299.99,
                    imageUrl = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80",
                    category = "Audio",
                    rating = 4.8,
                    reviewCount = 142,
                    stock = 15
                ),
                Product(
                    title = "Vanguard Chrono Smartwatch",
                    description = "A stunning combination of aerospace titanium grade durability and hybrid-LED mechanics. Integrates 24-patch biometric trackers, direct wrist-satellite communication, and elegant customizable interfaces.",
                    price = 349.50,
                    imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=600&q=80",
                    category = "Wearables",
                    rating = 4.6,
                    reviewCount = 89,
                    stock = 8
                ),
                Product(
                    title = "Heritage Leather Pack",
                    description = "Handcrafted in Florence from full-grain vegetable-tanned leather. Features fully reinforced laptop safety pockets, dynamic copper clasps, and comfortable ergonomic shoulder cushions for absolute modern transit security.",
                    price = 189.00,
                    imageUrl = "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80",
                    category = "Bags",
                    rating = 4.9,
                    reviewCount = 53,
                    stock = 5
                ),
                Product(
                    title = "AeroKeys Mechanical Keyboard",
                    description = "Expertly tactile keyboard boasting aerospace-grade aluminum construction, hot-swappable custom linear jade switches, double-shot keycaps, and a fully programmable dynamic underglow matrix.",
                    price = 145.00,
                    imageUrl = "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80",
                    category = "Tech",
                    rating = 4.7,
                    reviewCount = 211,
                    stock = 20
                ),
                Product(
                    title = "Artisan Espresso Connoisseur",
                    description = "A barista’s masterpiece scaled for the home counter. Features dual brass boilers, integrated custom micro-burr grinder, pre-infusion pressure profiling indicators, and solid brass steam levers.",
                    price = 699.00,
                    imageUrl = "https://images.unsplash.com/photo-1517256064527-09c53b2d0bc6?auto=format&fit=crop&w=600&q=80",
                    category = "Home",
                    rating = 4.5,
                    reviewCount = 37,
                    stock = 4
                ),
                Product(
                    title = "Studio Aura Spruce Acoustic Guitar",
                    description = "Crafted with dynamic select Sitka spruce and Indian Rosewood backboard, giving rich symphonic projection and beautiful balanced undertones. Includes modern internal piezo pickup preamp.",
                    price = 450.00,
                    imageUrl = "https://images.unsplash.com/photo-1510915361894-db8b60106cb1?auto=format&fit=crop&w=600&q=80",
                    category = "Instruments",
                    rating = 4.9,
                    reviewCount = 74,
                    stock = 3
                ),
                Product(
                    title = "HydroPulse Ergonomic Flask",
                    description = "Triple-walled vacuum insulation keeping cold drinks icy for 36 hours. Constructed with 18/8 food-grade stainless steel and finished is a stunning aesthetic powder coat with magnetic modular lids.",
                    price = 39.95,
                    imageUrl = "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=600&q=80",
                    category = "Fitness",
                    rating = 4.4,
                    reviewCount = 120,
                    stock = 45
                ),
                Product(
                    title = "Elysian Amber Soy Candle Set",
                    description = "A trio of artisanal, hand-poured essential oil candles in warm amber glass jars. Notes of cedarwood, fig leaves, and warm vanilla create a calming sanctuary in any space. 45-hour clean burn time.",
                    price = 48.00,
                    imageUrl = "https://images.unsplash.com/photo-1603006905003-be475563bc59?auto=format&fit=crop&w=600&q=80",
                    category = "Home",
                    rating = 4.8,
                    reviewCount = 49,
                    stock = 12
                )
            )
            productDao.insertProducts(defaultProducts)
        }
    }

    // Reviews
    fun getReviewsForProduct(productId: Long): Flow<List<Review>> = reviewDao.getReviewsForProduct(productId)
    suspend fun insertReview(review: Review): Long = reviewDao.insertReview(review)

    // Orders
    fun getOrdersForUser(userId: Long): Flow<List<Order>> = orderDao.getOrdersForUser(userId)
    fun getAllOrders(): Flow<List<Order>> = orderDao.getAllOrders()
    suspend fun insertOrder(order: Order): Long = orderDao.insertOrder(order)

    // Cart
    fun getCartForUser(userId: Long): Flow<List<CartItem>> = cartDao.getCartForUser(userId)
    suspend fun addToCart(userId: Long, productId: Long, quantity: Int = 1) {
        val existing = cartDao.getCartItem(userId, productId)
        if (existing != null) {
            existing.quantity += quantity
            cartDao.insertOrUpdateCartItem(existing)
        } else {
            cartDao.insertOrUpdateCartItem(CartItem(userId = userId, productId = productId, quantity = quantity))
        }
    }
    suspend fun updateCartItemQuantity(userId: Long, productId: Long, quantity: Int) {
        val existing = cartDao.getCartItem(userId, productId)
        if (existing != null) {
            if (quantity <= 0) {
                cartDao.deleteCartItem(existing)
            } else {
                existing.quantity = quantity
                cartDao.insertOrUpdateCartItem(existing)
            }
        }
    }
    suspend fun deleteCartItem(userId: Long, productId: Long) {
        val existing = cartDao.getCartItem(userId, productId)
        if (existing != null) {
            cartDao.deleteCartItem(existing)
        }
    }
    suspend fun clearCart(userId: Long) = cartDao.clearCart(userId)

    // Wishlist
    fun getWishlistForUser(userId: Long): Flow<List<WishlistItem>> = wishlistDao.getWishlistForUser(userId)
    suspend fun isProductInWishlist(userId: Long, productId: Long): Boolean {
        return wishlistDao.getWishlistItem(userId, productId) != null
    }
    suspend fun addToWishlist(userId: Long, productId: Long) {
        if (!isProductInWishlist(userId, productId)) {
            wishlistDao.insertWishlist(WishlistItem(userId = userId, productId = productId))
        }
    }
    suspend fun removeFromWishlist(userId: Long, productId: Long) {
        wishlistDao.removeWishlistItem(userId, productId)
    }
}
