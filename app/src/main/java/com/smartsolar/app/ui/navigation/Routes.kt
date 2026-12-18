package com.smartsolar.app.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val PENDING_APPROVAL = "pending_approval"
    const val SERVER_SETTINGS = "server_settings"

    // Client Flow
    const val CLIENT_HOME = "client_home"
    const val CLIENT_PRODUCTS = "client_products"
    const val CLIENT_PRODUCT_DETAIL = "client_product_detail"
    const val CLIENT_SELLER_RATINGS = "client_seller_ratings/{sellerId}"
    const val CLIENT_CART = "client_cart"
    const val CLIENT_CHECKOUT = "client_checkout"
    const val CLIENT_ORDERS = "client_orders"
    const val CLIENT_CALCULATOR = "client_calculator"
    const val CLIENT_INSTALLATION_REQUEST = "client_installation_request"
    const val CLIENT_ENGINEERS = "client_engineers"
    const val CLIENT_MAINTENANCE_REQUEST = "client_maintenance_request"
    const val CLIENT_NOTIFICATIONS = "client_notifications"
    const val CLIENT_PROFILE = "client_profile"

    fun clientSellerRatings(sellerId: Long): String = "client_seller_ratings/$sellerId"

    // Engineer Flow
    const val ENGINEER_HOME = "engineer_home"
    const val ENGINEER_TASKS = "engineer_tasks"
    const val ENGINEER_TASK_DETAIL = "engineer_task_detail"
    const val ENGINEER_RATINGS = "engineer_ratings"
    const val ENGINEER_PROFILE = "engineer_profile"

    // Vendor Flow
    const val VENDOR_HOME = "vendor_home"
    const val VENDOR_PRODUCTS = "vendor_products"
    const val VENDOR_PRODUCT_FORM = "vendor_product_form"
    const val VENDOR_ORDERS = "vendor_orders"
    const val VENDOR_RATINGS = "vendor_ratings"
    const val VENDOR_EARNINGS = "vendor_earnings"
    const val VENDOR_PROFILE = "vendor_profile"
}
