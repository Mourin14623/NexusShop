package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    viewModel: ShoppingViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val cartTotal by viewModel.cartTotal.collectAsState()
    val cartList by viewModel.cartItems.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    // Stepper logic: 0 = Address details, 1 = Payment type, 2 = Authorizing transaction
    var activeStep by remember { mutableStateOf(0) }

    // Shipping state inputs
    var fullName by remember { mutableStateOf(currentUser?.fullName ?: "") }
    var shippingAddress by remember { mutableStateOf(currentUser?.address ?: "") }
    var phoneNumber by remember { mutableStateOf(currentUser?.phone ?: "") }
    var addressError by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Selected payment type state: "Credit Card", "PayPal", "Google Pay", "Bank Wire"
    var paymentMethod by remember { mutableStateOf("Credit Card") }

    // UPI/Wallet specific states
    var selectedUpiApp by remember { mutableStateOf("Google Pay") }
    var upiId by remember { mutableStateOf("") }
    var upiError by remember { mutableStateOf(false) }

    // Credit Card forms
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var cardholderName by remember { mutableStateOf("") }
    var cardFormError by remember { mutableStateOf(false) }

    // Simulated loading states
    var isProcessingPayment by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (activeStep > 0 && !isProcessingPayment) {
                            activeStep -= 1
                        } else {
                            viewModel.navigateBack()
                        }
                    }) {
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            // STEPPERS DESIGN
            StepperHeader(activeStep = activeStep)

            // Dynamic forms
            Box(
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                when (activeStep) {
                    0 -> {
                        // Section: Shipping Destination
                        AddressStepLayout(
                            fullName = fullName,
                            onNameChange = { fullName = it },
                            address = shippingAddress,
                            onAddressChange = {
                                shippingAddress = it
                                addressError = false
                            },
                            phone = phoneNumber,
                            onPhoneChange = { phoneNumber = it },
                            addressError = addressError,
                            cartTotal = cartTotal,
                            onNext = {
                                if (shippingAddress.isBlank() || fullName.isBlank() || phoneNumber.isBlank()) {
                                    addressError = true
                                } else {
                                    activeStep = 1
                                }
                            }
                        )
                    }
                    1 -> {
                        // Section: Payment Gateways selection
                        PaymentStepLayout(
                            selectedMethod = paymentMethod,
                            onSelect = { method ->
                                paymentMethod = method
                                if (method == "UPI" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    try {
                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } catch (e: Throwable) {
                                        e.printStackTrace()
                                    }
                                }
                            },
                            cardNumber = cardNumber,
                            onCardChange = { cardNumber = it; cardFormError = false },
                            cardExpiry = cardExpiry,
                            onExpiryChange = { cardExpiry = it; cardFormError = false },
                            cardCvv = cardCvv,
                            onCvvChange = { cardCvv = it; cardFormError = false },
                            cardholderName = cardholderName,
                            onCardholderChange = { cardholderName = it; cardFormError = false },
                            cardFormError = cardFormError,
                            selectedUpiApp = selectedUpiApp,
                            onSelectUpiApp = { selectedUpiApp = it },
                            upiId = upiId,
                            onUpiIdChange = { upiId = it; upiError = false },
                            upiError = upiError,
                            onUpiErrorChange = { upiError = it },
                            cartTotal = cartTotal,
                            onComplete = {
                                if (paymentMethod == "Credit Card" && (cardNumber.length < 12 || cardExpiry.isEmpty() || cardCvv.length < 3 || cardholderName.isEmpty())) {
                                    cardFormError = true
                                    viewModel.showToast("Please fill in valid Credit Card details.")
                                } else if (paymentMethod == "UPI" && upiId.isBlank()) {
                                    upiError = true
                                    viewModel.showToast("Please enter your UPI ID.")
                                } else {
                                    coroutineScope.launch {
                                        activeStep = 2
                                        isProcessingPayment = true
                                        
                                        if (paymentMethod == "UPI") {
                                            viewModel.showToast("Initiating payment via $selectedUpiApp...")
                                            // Trigger UPI deep link and push notifications
                                            redirectToUpiApp(context, selectedUpiApp, upiId, cartTotal)
                                            sendUpiNotification(context, selectedUpiApp, upiId, cartTotal)
                                        }
                                        
                                        // Simulate network bank transaction authorization delay
                                        delay(2500)
                                        isProcessingPayment = false
                                        viewModel.processCheckout(
                                            paymentMethod = if (paymentMethod == "UPI") "UPI ($selectedUpiApp)" else paymentMethod,
                                            address = shippingAddress,
                                            phone = phoneNumber
                                        )
                                    }
                                }
                            }
                        )
                    }
                    2 -> {
                        // Section: Authorization loader
                        ProcessingStageLayout(
                            paymentCategory = paymentMethod,
                            totalAmount = cartTotal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StepperHeader(activeStep: Int) {
    val steps = listOf("Shipping", "Payment", "Confirm")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            // Circle symbol
            val isCurrent = idx == activeStep
            val isDone = idx < activeStep
            val circleColor = if (isCurrent) MaterialTheme.colorScheme.primary
            else if (isDone) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant

            val textColor = if (isCurrent) MaterialTheme.colorScheme.primary
            else if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(circleColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Finished",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = (idx + 1).toString(),
                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = textColor
                )

                if (idx < steps.size - 1) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Divider(
                        modifier = Modifier
                            .width(16.dp)
                            .height(1.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressStepLayout(
    fullName: String,
    onNameChange: (String) -> Unit,
    address: String,
    onAddressChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    addressError: Boolean,
    cartTotal: Double,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Shipping Information",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Enter the destination where we should dispatch your e-commerce items.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = onNameChange,
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                label = { Text("Shipping Address") },
                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                isError = addressError && address.isBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text("Phone Number") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_phone_input"),
                shape = RoundedCornerShape(12.dp)
            )

            if (addressError && (address.isBlank() || fullName.isBlank() || phone.isBlank())) {
                Text(
                    text = "All delivery fields are vital and must not be blank.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Summary bar + trigger
        Column(modifier = Modifier.padding(vertical = 24.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Payable Sum Total:", fontWeight = FontWeight.Bold)
                    Text("₹${String.format("%.2f", cartTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("address_next_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PROCEED TO PAYMENTS", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentStepLayout(
    selectedMethod: String,
    onSelect: (String) -> Unit,
    cardNumber: String,
    onCardChange: (String) -> Unit,
    cardExpiry: String,
    onExpiryChange: (String) -> Unit,
    cardCvv: String,
    onCvvChange: (String) -> Unit,
    cardholderName: String,
    onCardholderChange: (String) -> Unit,
    cardFormError: Boolean,
    selectedUpiApp: String,
    onSelectUpiApp: (String) -> Unit,
    upiId: String,
    onUpiIdChange: (String) -> Unit,
    upiError: Boolean,
    onUpiErrorChange: (Boolean) -> Unit,
    cartTotal: Double,
    onComplete: () -> Unit
) {
    val methods = listOf(
        PaymentOp("Credit Card", Icons.Default.CreditCard, "Visa, MasterCard, Amex"),
        PaymentOp("UPI", Icons.Default.Smartphone, "PayPal, Google Pay, PhonePe, BHIM Pay, Paytm"),
        PaymentOp("Google Pay", Icons.Default.QrCodeScanner, "Express fast checkout"),
        PaymentOp("Bank Wire", Icons.Default.AccountBalance, "Standard wire details")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Select Payment Gateway",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Payment rows
            methods.forEach { method ->
                val active = method.title == selectedMethod
                val border = if (active) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelect(method.title) }
                        .testTag("payment_method_${method.title}"),
                    shape = RoundedCornerShape(12.dp),
                    border = border,
                    colors = CardDefaults.cardColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = active,
                            onClick = { onSelect(method.title) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(method.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(method.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(method.desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Context-sensitive payment inputs
            AnimatedContent(targetState = selectedMethod, label = "Payment Inputs") { method ->
                when (method) {
                    "Credit Card" -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Card Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = cardNumber,
                                    onValueChange = onCardChange,
                                    label = { Text("16-Digit Card Number") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("card_number_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = cardExpiry,
                                        onValueChange = onExpiryChange,
                                        label = { Text("MM/YY") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("card_expiry_input"),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    OutlinedTextField(
                                        value = cardCvv,
                                        onValueChange = onCvvChange,
                                        label = { Text("CVV") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("card_cvv_input"),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = cardholderName,
                                    onValueChange = onCardholderChange,
                                    label = { Text("Cardholder Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cardholder_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                if (cardFormError) {
                                    Text(
                                        text = "Please verify your card constraints.",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    "UPI" -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().testTag("upi_card_container")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Choose UPI/Wallet App",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                val upiApps = listOf("PayPal", "Google Pay", "PhonePe", "BHIM Pay", "Paytm")
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    upiApps.forEach { app ->
                                        val isSelectedApp = app == selectedUpiApp
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelectedApp) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                                    else Color.Transparent
                                                )
                                                .clickable { onSelectUpiApp(app) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelectedApp,
                                                onClick = { onSelectUpiApp(app) },
                                                modifier = Modifier.size(24.dp).testTag("upi_radio_$app")
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = app,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelectedApp) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = upiId,
                                    onValueChange = { 
                                        onUpiIdChange(it)
                                        onUpiErrorChange(false)
                                    },
                                    label = { Text("Enter UPI ID / Wallet Email (e.g. user@app)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_id_input"),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                if (upiError) {
                                    Text(
                                        text = "Please enter your UPI ID or wallet identifier",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    "Google Pay" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Stars, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Fast One-Tap Authorization via Google Pay balance.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "Bank Wire" -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Standard Clearinghouse Routing Details", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row {
                                    Text("Bank Name: ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text("Nexus Shop Federal Clearing Bank", style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    Text("Routing #: ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text("021000021 (Simulated)", style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    Text("Account #: ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text("120938482939", style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Your order will be instantly registered in processing queue and dispatch as soon as the simulated wire hits our core server.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Summary bar + trigger
        Column(modifier = Modifier.padding(vertical = 24.dp)) {
            Button(
                onClick = onComplete,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pay_confirm_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("PLACE ORDER (₹${String.format("%.2f", cartTotal)})", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProcessingStageLayout(paymentCategory: String, totalAmount: Double) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
                strokeWidth = 4.dp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "Authorizing Transaction...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Securing $paymentCategory payment channel of ₹${String.format("%.2f", totalAmount)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Please do not close this window or return to shopping bag.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class PaymentOp(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val desc: String
)

fun sendUpiNotification(context: Context, upiAppName: String, upiId: String, amount: Double) {
    try {
        val channelId = "upi_payments_channel"
        val channelName = "UPI Payments Gateway"
        
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notification channel for digital UPI merchant checkouts"
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("UPI Payment Required")
            .setContentText("Complete ₹${String.format("%.2f", amount)} payment on $upiAppName ($upiId)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Approve the payment of ₹${String.format("%.2f", amount)} request raised by Nexus E-Shop on your $upiAppName address: $upiId.")
            )
            
        notificationManager.notify(1001, notificationBuilder.build())
    } catch (e: Throwable) {
        e.printStackTrace()
    }
}

fun redirectToUpiApp(context: Context, upiAppName: String, upiId: String, amount: Double) {
    try {
        val payeeVpa = "nexusshop@oksbi"
        val payeeName = "Nexus E-Shop Ltd"
        val transactionRef = "TXN${System.currentTimeMillis()}"
        val paymentUriString = "upi://pay?pa=$payeeVpa&pn=$payeeName&tr=$transactionRef&am=${String.format("%.2f", amount)}&cu=INR"
        
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            data = android.net.Uri.parse(paymentUriString)
        }

        when (upiAppName) {
            "PayPal" -> {
                intent.setPackage("com.paypal.android.p2pmobile")
                intent.data = android.net.Uri.parse("https://www.paypal.com")
            }
            "Google Pay" -> intent.setPackage("com.google.android.apps.nbu.paisa.user")
            "PhonePe" -> intent.setPackage("com.phonepe.app")
            "BHIM Pay" -> intent.setPackage("in.org.npci.upiapp")
            "Paytm" -> intent.setPackage("net.one97.paytm")
        }

        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(intent)
        } catch (e: Throwable) {
            val genericIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse(paymentUriString)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(genericIntent)
            } catch (ex: Throwable) {
                ex.printStackTrace()
            }
        }
    } catch (e: Throwable) {
        e.printStackTrace()
    }
}
