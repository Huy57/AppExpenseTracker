package com.hello.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.billingclient.api.ProductDetails
import com.hello.expensetracker.ui.components.themedGlassCard
import com.hello.expensetracker.ui.components.themedGlassEffect
import com.hello.expensetracker.ui.theme.LocalGlassColors

data class FeatureRow(
    val name: String,
    val free: Boolean,
    val pro: Boolean,
    val vip: Boolean
)

private val features = listOf(
    FeatureRow("Basic expense tracking", free = true, pro = true, vip = true),
    FeatureRow("5 default categories", free = true, pro = true, vip = true),
    FeatureRow("Budget tracking", free = true, pro = true, vip = true),
    FeatureRow("Dark mode & themes", free = true, pro = true, vip = true),
    FeatureRow("Unlimited transactions", free = false, pro = true, vip = true),
    FeatureRow("Analytics & charts", free = false, pro = true, vip = true),
    FeatureRow("Export CSV", free = false, pro = true, vip = true),
    FeatureRow("Edit transactions", free = false, pro = true, vip = true),
    FeatureRow("Monthly statistics", free = false, pro = true, vip = true),
    FeatureRow("Date range filters", free = false, pro = true, vip = true),
    FeatureRow("Budget alerts", free = false, pro = true, vip = true),
    FeatureRow("Custom categories", free = false, pro = false, vip = true),
    FeatureRow("Recurring expenses", free = false, pro = false, vip = true),
    FeatureRow("App Lock (PIN/Fingerprint)", free = false, pro = false, vip = true),
    FeatureRow("PDF reports", free = false, pro = false, vip = true),
    FeatureRow("Backup & Restore", free = false, pro = false, vip = true),
    FeatureRow("All future features", free = false, pro = false, vip = true),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeBottomSheet(
    products: List<ProductDetails>,
    isPro: Boolean,
    isVip: Boolean,
    onDismiss: () -> Unit,
    onPurchase: (ProductDetails) -> Unit,
    onRetry: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(products) {
        if (products.isEmpty()) {
            hasTimedOut = false
            kotlinx.coroutines.delay(8000)
            if (products.isEmpty()) hasTimedOut = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // Header with glass gold gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFFD700).copy(alpha = 0.85f),
                                Color(0xFFFFA500).copy(alpha = 0.75f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.10f))
                        ),
                        RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Star, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Upgrade Your Experience", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White)
                    Text("Choose the plan that works for you", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Feature comparison table with glass background
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                // Table header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedGlassCard(RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Feature", modifier = Modifier.weight(1.4f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Free", modifier = Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Text("PRO", modifier = Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, color = Color(0xFF1A73E8))
                        Text("VIP", modifier = Modifier.weight(0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, color = Color(0xFFFFD700))
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Feature rows
                features.forEach { feature ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(feature.name, modifier = Modifier.weight(1.4f), fontSize = 12.sp)
                        FeatureCheck(feature.free, Modifier.weight(0.6f))
                        FeatureCheck(feature.pro, Modifier.weight(0.6f))
                        FeatureCheck(feature.vip, Modifier.weight(0.6f))
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Purchase buttons with glass styling
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (products.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (hasTimedOut) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Unable to load prices. Check your connection.", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { hasTimedOut = false; onRetry() }) { Text("Retry") }
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Loading prices...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    }
                } else {
                    val proProduct = products.find { it.productId == "pro_version" }
                    val vipProduct = products.find { it.productId == "lifetime_vip" }
                    val tipProduct = products.find { it.productId == "tip_coffee" }

                    if (!isPro && proProduct != null) {
                        Button(
                            onClick = { onPurchase(proProduct) },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1A73E8).copy(alpha = 0.85f)
                            )
                        ) {
                            Text("Upgrade to PRO - ${proProduct.oneTimePurchaseOfferDetails?.formattedPrice}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    if (!isVip && vipProduct != null) {
                        Button(
                            onClick = { onPurchase(vipProduct) },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD700).copy(alpha = 0.85f),
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.Star, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Lifetime VIP - ${vipProduct.oneTimePurchaseOfferDetails?.formattedPrice}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }

                    if (isVip) {
                        Text("You are a VIP member! All features unlocked.", textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700), modifier = Modifier.fillMaxWidth())
                    } else if (isPro) {
                        Text("You are a PRO member! Upgrade to VIP for more features.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
                    }

                    if (tipProduct != null) {
                        TextButton(onClick = { onPurchase(tipProduct) }, modifier = Modifier.fillMaxWidth()) {
                            Text("☕ Buy me a coffee - ${tipProduct.oneTimePurchaseOfferDetails?.formattedPrice}", fontSize = 14.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FeatureCheck(available: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (available) {
            Icon(Icons.Default.Check, null, tint = Color(0xFF34A853), modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.Default.Close, null, tint = Color(0xFFCCCCCC), modifier = Modifier.size(18.dp))
        }
    }
}
