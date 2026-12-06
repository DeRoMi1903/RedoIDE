package com.deromi.redoide.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BillingManager(context: Context) : PurchasesUpdatedListener {

    companion object {
        const val PREMIUM_WEEKLY_SKU = "redoide_premium_weekly"
        const val DEFAULT_PRICE_TEXT = "100 ₽ / неделя"
    }

    private val prefs = context.getSharedPreferences("redoide_billing", Context.MODE_PRIVATE)

    private val _isPremium = MutableStateFlow(prefs.getBoolean("is_premium", false))
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    private val _priceText = MutableStateFlow(DEFAULT_PRICE_TEXT)
    val priceText: StateFlow<String> = _priceText.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var productDetails: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    init {
        connectToPlayBilling()
    }

    fun connectToPlayBilling() {
        if (billingClient.isReady) {
            querySubscriptionDetails()
            queryActivePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    querySubscriptionDetails()
                    queryActivePurchases()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Will reconnect on next user action
            }
        })
    }

    private fun querySubscriptionDetails() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PREMIUM_WEEKLY_SKU)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val details = detailsList.first()
                productDetails = details
                val offer = details.subscriptionOfferDetails?.firstOrNull()
                val formatted = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                if (!formatted.isNullOrBlank()) {
                    _priceText.value = "$formatted / неделя"
                }
            }
        }
    }

    private fun queryActivePurchases() {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasActive = purchases.any {
                    it.products.contains(PREMIUM_WEEKLY_SKU) &&
                        it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                setPremium(hasActive)
                purchases.filter { !it.isAcknowledged && it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { acknowledge(it) }
            }
        }
    }

    fun launchWeeklySubscription(activity: Activity) {
        val details = productDetails
        val offerToken = details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (details == null || offerToken == null) {
            _statusMessage.value =
                "Google Play Billing: продукт '$PREMIUM_WEEKLY_SKU' (100 ₽/нед) ещё не опубликован в Play Console."
            return
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
            .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun launchRuStoreSubscription(activity: Activity) {
        val ruStoreIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.rustore.ru/catalog/app/${activity.packageName}")
        )
        runCatching {
            activity.startActivity(ruStoreIntent)
            _statusMessage.value = "Открыт RuStore для оформления подписки (100 ₽ / неделя)."
        }.onFailure {
            _statusMessage.value = "Не удалось открыть RuStore. Установите приложение RuStore."
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    setPremium(true)
                    if (!purchase.isAcknowledged) {
                        acknowledge(purchase)
                    }
                    _statusMessage.value = "RedoIDE Premium активирован!"
                }
            }
        } else if (result.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _statusMessage.value = "Оформление подписки отменено."
        } else {
            _statusMessage.value = "Ошибка оплаты: ${result.debugMessage}"
        }
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { }
    }

    private fun setPremium(active: Boolean) {
        _isPremium.value = active
        prefs.edit().putBoolean("is_premium", active).apply()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
