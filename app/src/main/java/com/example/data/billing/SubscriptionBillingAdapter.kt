package com.example.data.billing

import com.example.data.firebase.AutoDataRepository
import com.example.model.SubscriptionStatus

data class CommercialPlan(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val priceDisplay: String,
    val durationDays: Int,
    val badgeTr: String,
    val badgeEn: String,
)

/**
 * Modular Billing Gateway ready to integrate with Google Play Billing Library,
 * Stripe, or Iyzico checkout endpoints in production.
 */
interface BillingGateway {
    fun getAvailablePlans(): List<CommercialPlan>
    suspend fun purchasePlan(userId: String, plan: CommercialPlan): Result<Unit>
}

class ModularSubscriptionGateway(
    private val repository: AutoDataRepository,
) : BillingGateway {

    override fun getAvailablePlans(): List<CommercialPlan> = listOf(
        CommercialPlan(
            id = "autodata_pro_monthly",
            titleTr = "Aylık Pro Servis Lisansı",
            titleEn = "Monthly Pro Workshop License",
            priceDisplay = "₺499 / ay",
            durationDays = 30,
            badgeTr = "Esnek",
            badgeEn = "Flexible",
        ),
        CommercialPlan(
            id = "autodata_pro_annual",
            titleTr = "Yıllık Kurumsal Pro Lisans",
            titleEn = "Annual Enterprise Pro License",
            priceDisplay = "₺4.490 / yıl",
            durationDays = 365,
            badgeTr = "%25 Tasarruf",
            badgeEn = "Save 25%",
        ),
    )

    override suspend fun purchasePlan(userId: String, plan: CommercialPlan): Result<Unit> {
        // Production hook: verify Google Play Billing purchaseToken / Iyzico webhook before updating Firestore
        return repository.updateSubscriptionLicense(
            userId = userId,
            status = SubscriptionStatus.ACTIVE_PRO,
            durationDays = plan.durationDays,
        )
    }
}
