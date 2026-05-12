package com.hello.expensetracker.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BillingManager(
    private val context: Context,
    private val onPurchaseSuccess: (String) -> Unit
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        Log.d("BillingManager", "onPurchasesUpdated: ${billingResult.responseCode}, ${billingResult.debugMessage}")
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        } else {
            Log.e("BillingManager", "Purchases update failed: ${billingResult.debugMessage}")
        }
    }

    private var billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private val _isBillingReady = MutableStateFlow(false)
    val isBillingReady = _isBillingReady.asStateFlow()

    private val _products = MutableStateFlow<List<ProductDetails>>(emptyList())
    val products = _products.asStateFlow()

    init {
        startConnection()
    }

    private fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _isBillingReady.value = true
                    Log.d("BillingManager", "Billing setup finished successfully")
                    queryPurchases()
                } else {
                    Log.e("BillingManager", "Billing setup failed: ${billingResult.responseCode}, ${billingResult.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d("BillingManager", "Billing service disconnected")
                _isBillingReady.value = false
            }
        })
    }

    fun queryPurchases() {
        if (!billingClient.isReady) {
            Log.d("BillingManager", "queryPurchases: BillingClient not ready")
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                Log.d("BillingManager", "queryPurchases: found ${purchases.size} purchases")
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            } else {
                Log.e("BillingManager", "queryPurchases failed: ${billingResult.debugMessage}")
            }
        }
    }

    fun queryProductDetails(productIds: List<String>, productType: String = BillingClient.ProductType.INAPP) {
        if (!billingClient.isReady) {
            Log.d("BillingManager", "queryProductDetails: BillingClient not ready")
            return
        }

        val productList = productIds.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it)
                .setProductType(productType)
                .build()
        }

        val queryProductDetailsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        Log.d("BillingManager", "queryProductDetails: querying for $productIds")
        billingClient.queryProductDetailsAsync(queryProductDetailsParams) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = queryProductDetailsResult.productDetailsList ?: emptyList()
                Log.d("BillingManager", "queryProductDetails: found ${list.size} products")
                _products.value = list
            } else {
                Log.e("BillingManager", "Query products failed: ${billingResult.responseCode}, ${billingResult.debugMessage}")
            }
        }
    }

    fun launchBillingFlow(activity: Activity, productDetails: ProductDetails) {
        if (!billingClient.isReady) {
            Log.e("BillingManager", "launchBillingFlow: BillingClient not ready")
            return
        }

        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        Log.d("BillingManager", "launchBillingFlow: launching for ${productDetails.productId}")
        val billingResult = billingClient.launchBillingFlow(activity, billingFlowParams)
        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.e("BillingManager", "Launch billing flow failed: ${billingResult.responseCode}, ${billingResult.debugMessage}")
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        Log.d("BillingManager", "handlePurchase: state=${purchase.purchaseState}, products=${purchase.products}")
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            if (!purchase.isAcknowledged) {
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.d("BillingManager", "Purchase acknowledged successfully")
                        purchase.products.forEach { productId ->
                            onPurchaseSuccess(productId)
                        }
                    } else {
                        Log.e("BillingManager", "Acknowledge purchase failed: ${billingResult.debugMessage}")
                    }
                }
            } else {
                // Already acknowledged, just grant entitlement
                Log.d("BillingManager", "Purchase already acknowledged, granting entitlement")
                purchase.products.forEach { productId ->
                    onPurchaseSuccess(productId)
                }
            }
        }
    }
}
