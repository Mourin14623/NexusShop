package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.data.Product
import com.example.ui.ShoppingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductEditScreen(
    productId: Long?,
    viewModel: ShoppingViewModel,
    modifier: Modifier = Modifier
) {
    val products by viewModel.allProducts.collectAsState()
    val isEditMode = productId != null

    // Find product if in edit mode
    val existingProduct = remember(products, productId) {
        if (productId != null) {
            products.find { it.id == productId }
        } else {
            null
        }
    }

    // State bindings
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var stockStr by remember { mutableStateOf("") }

    // Prefill form states on edit session
    LaunchedEffect(existingProduct) {
        if (existingProduct != null) {
            title = existingProduct.title
            description = existingProduct.description
            priceStr = existingProduct.price.toString()
            imageUrl = existingProduct.imageUrl
            category = existingProduct.category
            stockStr = existingProduct.stock.toString()
        }
    }

    var showErrorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Product" else "Add New Product", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Elegant Visual Image Preview Card
            if (imageUrl.trim().isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = rememberAsyncImagePainter(imageUrl),
                            contentDescription = "Cover Image Preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.3f))
                        )
                        Text(
                            text = "IMAGE PREVIEW DIRECT LINK",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Provide an image link below to show product preview", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Input Fields
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Product Title") },
                placeholder = { Text("e.g. Premium AirPods") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_field_title"),
                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Product Category") },
                placeholder = { Text("e.g. Audio, Wearables, Bags...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_field_category"),
                leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f).testTag("admin_field_price"),
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it },
                    label = { Text("Stock Level") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("admin_field_stock"),
                    leadingIcon = { Icon(Icons.Default.Inventory, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("Product Image URL Link") },
                placeholder = { Text("https://example.com/item.jpg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_field_image_url"),
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description Specification") },
                placeholder = { Text("Full specifications, features, sizes, details...") },
                minLines = 3,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth().testTag("admin_field_description"),
                leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                shape = RoundedCornerShape(12.dp)
            )

            if (showErrorMsg != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = showErrorMsg!!,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Trigger button
            Button(
                onClick = {
                    val price = priceStr.toDoubleOrNull()
                    val stock = stockStr.toIntOrNull()

                    if (title.isBlank() || description.isBlank() || category.isBlank()) {
                        showErrorMsg = "Please fill in product title, category, and description."
                    } else if (price == null || price <= 0.0) {
                        showErrorMsg = "Please supply a valid price greater than 0.00."
                    } else if (stock == null || stock < 0) {
                        showErrorMsg = "Please supply a valid inventory stock level number (0 or higher)."
                    } else {
                        showErrorMsg = null
                        if (isEditMode && existingProduct != null) {
                            viewModel.adminUpdateProduct(
                                existingProduct.copy(
                                    title = title,
                                    description = description,
                                    price = price,
                                    imageUrl = if (imageUrl.isBlank()) existingProduct.imageUrl else imageUrl,
                                    category = category,
                                    stock = stock
                                )
                            )
                        } else {
                            viewModel.adminAddProduct(
                                title = title,
                                description = description,
                                price = price,
                                imageUrl = imageUrl,
                                category = category,
                                stock = stock
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_product_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEditMode) "APPLY REVISIONS" else "SAVE NEW PRODUCT",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
