package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object GrowthCatalog {

    val ReferralCategories = listOf("Engineering", "Design", "Product", "Education", "Business", "Operations")
    val WorkModes = listOf("Remote", "Hybrid", "On-site")
    val ExperienceLevels = listOf("Entry", "Mid-level", "Senior", "Lead")

    fun todayKey(): String = formatDateKey(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatDateKey(cal.time)
    }

    private fun formatDateKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun dailyGoalsFor(user: UserProfile): List<DailyGoalDefinition> {
        val checkIn = DailyGoalDefinition(
            id = "daily_checkin",
            title = "Daily studio check-in",
            subtitle = "Keep your learning streak alive today",
            xpReward = 20,
            creditReward = 5,
        )
        val roleGoal = when (user.role) {
            UserRole.STUDENT -> DailyGoalDefinition(
                id = "student_study_plan",
                title = "Review one tutoring or skill slot",
                subtitle = "Plan your next learning milestone in Explore",
                xpReward = 30,
                creditReward = 10,
            )
            UserRole.TEACHER -> DailyGoalDefinition(
                id = "teacher_lesson_prep",
                title = "Refine a lesson takeaway or note",
                subtitle = "Check pending students or prepare homework",
                xpReward = 35,
                creditReward = 10,
            )
            UserRole.SKILL_SHARER -> DailyGoalDefinition(
                id = "sharer_workshop_pulse",
                title = "Refresh a workshop practice tip",
                subtitle = "Support peers exploring Skill Share",
                xpReward = 35,
                creditReward = 10,
            )
        }
        val communityGoal = if (user.workingProfessional) {
            DailyGoalDefinition(
                id = "pro_referral_check",
                title = "Review company referral leads",
                subtitle = "Help someone land an interview and earn perks",
                xpReward = 40,
                creditReward = 15,
            )
        } else {
            DailyGoalDefinition(
                id = "profile_trust_step",
                title = "Strengthen your trust profile",
                subtitle = "Update a bio line or verify a credential",
                xpReward = 25,
                creditReward = 10,
            )
        }
        val reflectionGoal = DailyGoalDefinition(
            id = "daily_reflection",
            title = "Log a 1-minute learning takeaway",
            subtitle = "Write down one skill or idea you practiced",
            xpReward = 25,
            creditReward = 10,
        )
        return listOf(checkIn, roleGoal, communityGoal, reflectionGoal)
    }

    val Badges: List<BadgeDefinition> = listOf(
        BadgeDefinition("first_step", "First Step", "Complete 1 daily goal"),
        BadgeDefinition("streak_3", "3-Day Spark", "Reach a 3-day streak"),
        BadgeDefinition("streak_7", "7-Day Habit", "Reach a 7-day streak"),
        BadgeDefinition("verified_docs", "Trusted ID", "Complete doc checklist"),
        BadgeDefinition("working_pro", "Pro Referrer", "Enable Working Pro toggle"),
        BadgeDefinition("first_perk", "Perk Earner", "Earn 100+ lifetime credits"),
    )

    val RedeemablePerks: List<PerkCatalogItem> = listOf(
        PerkCatalogItem(
            id = "discount_50",
            title = "₹50 Off Home Tutoring",
            description = "Instant discount code valid toward any upcoming 1:1 tutoring booking.",
            costCredits = 50,
            tag = "₹50 Voucher",
            category = PerkCategory.DISCOUNTS,
            valueLabel = "₹50 value",
        ),
        PerkCatalogItem(
            id = "discount_100",
            title = "₹100 Off Skill Workshop",
            description = "Save on photography, music, coding, or weekend baking workshops.",
            costCredits = 95,
            tag = "₹100 Voucher",
            category = PerkCategory.DISCOUNTS,
            valueLabel = "₹100 value",
        ),
        PerkCatalogItem(
            id = "gift_card_100",
            title = "₹100 Gift Card Request",
            description = "Logs a gift card redemption request in your Wallet ledger (simulated).",
            costCredits = 100,
            tag = "Gift Card",
            category = PerkCategory.VOUCHERS,
            valueLabel = "₹100 value",
            isSimulatedPayout = true,
        ),
        PerkCatalogItem(
            id = "upi_perk_250",
            title = "₹250 UPI Work Perk Voucher",
            description = "Convert referral & streak credits into a UPI perk payout record (simulated).",
            costCredits = 250,
            tag = "UPI Perk",
            category = PerkCategory.VOUCHERS,
            valueLabel = "₹250 value",
            isSimulatedPayout = true,
        ),
        PerkCatalogItem(
            id = "streak_freeze",
            title = "Streak Shield",
            description = "Protects your daily momentum badge during a busy travel or exam day.",
            costCredits = 40,
            tag = "Habit",
            category = PerkCategory.BOOSTS,
            valueLabel = "1 Shield",
        ),
        PerkCatalogItem(
            id = "featured_profile",
            title = "Featured Profile Highlight",
            description = "Gives your profile a bright golden spotlight tag across listings.",
            costCredits = 80,
            tag = "Visibility",
            category = PerkCategory.BOOSTS,
            valueLabel = "7 Days",
        ),
        PerkCatalogItem(
            id = "priority_referral",
            title = "Priority Referral Pass",
            description = "Highlights your intro note at the top of Working Professional queues.",
            costCredits = 150,
            tag = "Career",
            category = PerkCategory.BOOSTS,
            valueLabel = "Priority",
        ),
    )

    fun voucherCodeFor(perkId: String, uid: String): String {
        val prefix = perkId.take(4).uppercase().replace("_", "")
        val suffix = ((perkId + uid).hashCode() and 0x7FFFFFFF).toString(36).uppercase().take(4).padEnd(4, 'X')
        return "SS-$prefix-$suffix"
    }

    val FeaturedSpotlights: List<SpotlightOffer> = listOf(
        SpotlightOffer(
            id = "spotlight_referrals",
            eyebrow = "FEATURED • WORK PERKS",
            title = "Refer a peer, earn up to 250 perk credits",
            subtitle = "Turn on Working Professional in your profile to post openings from your company.",
            ctaLabel = "Explore Referrals",
            opensReferrals = true,
        ),
        SpotlightOffer(
            id = "spotlight_tutoring",
            eyebrow = "SPOTLIGHT • TUTORING",
            title = "Weekend revision workshops open now",
            subtitle = "Book a focused 1:1 Home Tutoring session and keep your daily streak growing.",
            ctaLabel = "Browse Tutoring",
            targetDivision = Division.HOME_TUTORING,
        ),
        SpotlightOffer(
            id = "spotlight_skillshare",
            eyebrow = "SPOTLIGHT • SKILL SHARE",
            title = "Hands-on peer craft & coding swaps",
            subtitle = "Trade practical know-how with fellow makers and unlock XP milestones.",
            ctaLabel = "Browse Skills",
            targetDivision = Division.SKILL_SHARE,
        ),
    )

    fun computeUnlockedBadges(
        existing: List<String>,
        streakCount: Int,
        verificationStatus: VerificationStatus,
        workingProfessional: Boolean,
        lifetimePerkEarned: Int,
        completedAnyGoal: Boolean,
    ): List<String> {
        val next = existing.toMutableSet()
        if (completedAnyGoal) next.add("first_step")
        if (streakCount >= 3) next.add("streak_3")
        if (streakCount >= 7) next.add("streak_7")
        if (verificationStatus == VerificationStatus.CHECKLIST_COMPLETE) next.add("verified_docs")
        if (workingProfessional) next.add("working_pro")
        if (lifetimePerkEarned >= 100) next.add("first_perk")
        return next.toList().take(30)
    }

    fun badgeById(id: String): BadgeDefinition? = Badges.firstOrNull { it.id == id }
}
