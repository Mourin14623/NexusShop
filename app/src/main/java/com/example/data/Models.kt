package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val userId: Long = 0,
    val email: String,
    val passwordHash: String,
    val fullName: String,
    val phone: String = "",
    val address: String = "",
    val isAdmin: Boolean = false
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val price: Double,
    val imageUrl: String,
    val category: String,
    val rating: Double,
    val reviewCount: Int,
    val stock: Int
)

@Entity(tableName = "reviews")
data class Review(
    @PrimaryKey(autoGenerate = true) val reviewId: Long = 0,
    val productId: Long,
    val userName: String,
    val rating: Int, // 1 to 5
    val comment: String,
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val orderId: Long = 0,
    val userId: Long,
    val itemsSummary: String, // Summary of ordered items (e.g. "iPhone 15 Pro x1, Leather Case x2")
    val totalPrice: Double,
    val date: Long = System.currentTimeMillis(),
    val status: String = "Processing", // e.g., "Processing", "Shipped", "Delivered"
    val paymentMethod: String,
    val shippingAddress: String
)

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val cartId: Long = 0,
    val userId: Long,
    val productId: Long,
    var quantity: Int
)

@Entity(tableName = "wishlist_items")
data class WishlistItem(
    @PrimaryKey(autoGenerate = true) val wishlistId: Long = 0,
    val userId: Long,
    val productId: Long,
    val dateAdded: Long = System.currentTimeMillis()
)
