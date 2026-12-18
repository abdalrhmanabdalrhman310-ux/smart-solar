package com.smartsolar.app

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.smartsolar.app.domain.model.ApprovalStatus
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ServerConfig
import com.smartsolar.app.domain.model.UserRole
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.ui.screens.auth.AuthScreen
import com.smartsolar.app.ui.screens.client.ClientOrdersScreen
import com.smartsolar.app.ui.screens.client.NotificationsScreen
import com.smartsolar.app.ui.screens.client.ProductDetailsScreen
import com.smartsolar.app.ui.screens.client.SellerRatingsScreen
import com.smartsolar.app.ui.screens.client.SolarCalculatorScreen
import com.smartsolar.app.ui.screens.onboarding.PendingApprovalScreen
import com.smartsolar.app.ui.screens.onboarding.WelcomeScreen
import com.smartsolar.app.ui.screens.settings.ServerSettingsScreen
import com.smartsolar.app.ui.screens.vendor.VendorOrdersScreen
import com.smartsolar.app.ui.screens.vendor.VendorProductFormScreen
import com.smartsolar.app.ui.theme.SmartSolarTheme
import com.smartsolar.app.ui.viewmodel.AppSessionViewModel
import com.smartsolar.app.ui.viewmodel.AuthViewModel
import com.smartsolar.app.ui.viewmodel.ClientViewModel
import com.smartsolar.app.ui.viewmodel.VendorViewModel
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class SolarScreensRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `auth screen switches between login client engineer and vendor tabs and shows guest browse`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        val authVm = AuthViewModel(container.authRepository)

        composeTestRule.setContent {
            SmartSolarTheme {
                AuthScreen(
                    authViewModel = authVm,
                    serverConfig = ServerConfig(),
                    sessionExpiredBanner = null,
                    onDismissSessionExpiredBanner = {},
                    onAuthSuccess = {},
                    onOpenServerSettings = {},
                    onContinueAsGuest = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_browse_guest_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_email_input").assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_tab_client_register").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("client_reg_avatar_picker").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("client_reg_city_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("client_reg_address_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("client_reg_confirm_password_input").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_server_status_banner").performScrollTo()
        composeTestRule.onNodeWithTag("auth_tab_engineer_register").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("eng_reg_age_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("eng_reg_city_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("eng_reg_confirm_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("eng_reg_spec_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("eng_reg_status_available").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("eng_reg_projects_input").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_server_status_banner").performScrollTo()
        composeTestRule.onNodeWithTag("auth_tab_vendor_register").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vendor_reg_store_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_reg_business_type_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_reg_city_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_reg_address_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_reg_description_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_reg_confirm_password_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `welcome screen offers direct guest browsing and pending screen handles needs_completion`() {
        var browsedGuest = false
        composeTestRule.setContent {
            SmartSolarTheme {
                WelcomeScreen(
                    onStartOnboarding = {},
                    onBrowseGuest = { browsedGuest = true },
                    onGoToLogin = {},
                    onOpenServerSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("welcome_guest_browse_button").performScrollTo().performClick()
        assertTrue(browsedGuest)
    }

    @Test
    fun `pending approval screen displays needs_completion guidance`() {
        composeTestRule.setContent {
            SmartSolarTheme {
                PendingApprovalScreen(
                    session = UserSession(
                        userId = 55L,
                        fullName = "م. خالد",
                        role = UserRole.ENGINEER,
                        approvalStatus = ApprovalStatus.NEEDS_COMPLETION
                    ),
                    onRefreshStatus = {},
                    onLogout = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("حسابك يحتاج إلى استكمال البيانات").assertIsDisplayed()
    }

    @Test
    fun `solar calculator adds appliance and displays engineering results with YER estimate`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        val clientVm = ClientViewModel(
            container.sessionPreferences,
            container.catalogRepository,
            container.servicesRepository
        )

        composeTestRule.setContent {
            SmartSolarTheme {
                SolarCalculatorScreen(
                    clientViewModel = clientVm,
                    onRequestInstallationWithDesign = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_device_name_input").performScrollTo().performTextInput("مضخة مياه")
        composeTestRule.onNodeWithTag("calc_watts_input").performScrollTo().performTextInput("1000")
        composeTestRule.onNodeWithTag("calc_hours_input").performScrollTo().performTextInput("4")
        composeTestRule.onNodeWithTag("calc_add_appliance_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1000 واط").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("4.00 كيلوواط/ساعة").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("تكلفة تقديرية استرشادية (ر.ي)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("calc_saved_designs_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("التصاميم المحفوظة").performScrollTo().assertIsDisplayed()

        // Also enter second appliance row simultaneously and verify combined consumption
        composeTestRule.onNodeWithTag("calc_device_name_input_1").performScrollTo().performTextInput("إنارة")
        composeTestRule.onNodeWithTag("calc_watts_input_1").performScrollTo().performTextInput("100")
        composeTestRule.onNodeWithTag("calc_hours_input_1").performScrollTo().performTextInput("5")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1100 واط").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("4.50 كيلوواط/ساعة").performScrollTo().assertIsDisplayed()

        // Switch to direct total consumption mode and calculate directly
        composeTestRule.onNodeWithTag("calc_mode_direct").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_direct_kwh_input").performScrollTo().performTextInput("10")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("10.00 كيلوواط/ساعة").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `server settings screen renders all 11 php endpoints`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        val appSessionVm = AppSessionViewModel(
            container.sessionPreferences,
            container.networkFactory,
            container.authRepository,
            container.servicesRepository
        )

        composeTestRule.setContent {
            SmartSolarTheme {
                ServerSettingsScreen(
                    appSessionViewModel = appSessionVm,
                    serverConfig = ServerConfig(),
                    onBackClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("server_url_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("auth.php (GET", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("مؤكد من المواصفات")[0].performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("solar_designs.php (GET", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `MainActivity launches SplashScreen without crashing`() {
        androidx.test.core.app.ActivityScenario.launch(com.example.MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                org.junit.Assert.assertNotNull(activity)
            }
        }
    }

    @Test
    fun `client orders screen renders hide only for cancelled orders and tasks, and supports seller and product rating`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("orders.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {
                          "id": 101,
                          "order_number": "ORD-101",
                          "seller_id": 50,
                          "seller_name": "متجر الشمس",
                          "total_amount": 120000,
                          "status": "completed",
                          "can_rate": true,
                          "is_rated": false,
                          "shipping_address": "صنعاء - حدة",
                          "created_at": "2026-12-01 10:00:00",
                          "items": [{"product_id": 55, "product_name": "لوح 550 واط", "quantity": 2, "unit_price": 60000, "subtotal": 120000}]
                        },
                        {
                          "id": 102,
                          "order_number": "ORD-102",
                          "total_amount": 40000,
                          "status": "pending",
                          "shipping_address": "تعز - المسبح",
                          "created_at": "2026-12-02 11:00:00",
                          "items": [{"product_id": 56, "product_name": "منظم شحن", "quantity": 1, "unit_price": 40000, "subtotal": 40000}]
                        },
                        {
                          "id": 103,
                          "order_number": "ORD-103",
                          "total_amount": 25000,
                          "status": "cancelled",
                          "shipping_address": "عدن",
                          "created_at": "2026-12-03 11:00:00",
                          "items": []
                        },
                        {
                          "id": 104,
                          "order_number": "ORD-104",
                          "total_amount": 180000,
                          "status": "delivered",
                          "shipping_address": "صنعاء - السبعين",
                          "created_at": "2026-12-04 12:00:00",
                          "items": [
                            {"product_id": 57, "product_name": "لوح 600 واط", "seller_id": 50, "seller_name": "متجر الشمس", "quantity": 1, "unit_price": 100000, "subtotal": 100000},
                            {"product_id": 58, "product_name": "بطارية جيل", "seller_id": 60, "seller_name": "متجر الأمل", "quantity": 1, "unit_price": 80000, "subtotal": 80000}
                          ]
                        }
                      ]
                    }
                """.trimIndent()
                path.endsWith("installations.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {"id": 201, "request_number": "INS-201", "address": "صنعاء", "system_capacity": "5 kW", "status": "completed", "created_at": "2026-12-01 09:00:00"},
                        {"id": 202, "request_number": "INS-202", "address": "إب", "system_capacity": "3 kW", "status": "pending", "created_at": "2026-12-02 09:00:00"},
                        {"id": 203, "request_number": "INS-203", "address": "عدن", "system_capacity": "4 kW", "status": "cancelled", "created_at": "2026-12-03 09:00:00"}
                      ]
                    }
                """.trimIndent()
                path.endsWith("maintenance.php") -> """{"ok": true, "data": []}"""
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val clientVm = ClientViewModel(container.sessionPreferences, container.catalogRepository, container.servicesRepository)
            val session = UserSession(userId = 10L, fullName = "عميل اختبار", role = UserRole.CLIENT, token = "tok_10")

            composeTestRule.setContent {
                SmartSolarTheme {
                    ClientOrdersScreen(
                        session = session,
                        clientViewModel = clientVm,
                        onOpenServerSettings = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("rate_seller_button_101").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()

            // Completed order 101 has rate seller CTA and NO hide button; pending 102 has edit and NO hide; cancelled 103 has hide button; delivered multi-seller 104 has per-seller rating CTAs
            composeTestRule.onNodeWithTag("rate_seller_button_101").assertIsDisplayed()
            assertTrue(composeTestRule.onAllNodesWithTag("hide_order_button_101").fetchSemanticsNodes().isEmpty())
            assertTrue(composeTestRule.onAllNodesWithTag("hide_order_button_102").fetchSemanticsNodes().isEmpty())

            // Inspect completed order 101 while it is composed in the LazyColumn viewport
            composeTestRule.onNodeWithTag("track_order_button_101").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("قيّم المنتج").assertIsDisplayed()
            composeTestRule.onNodeWithText("إغلاق").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag("hide_order_button_103").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("rate_seller_button_104_50").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("rate_seller_button_104_60").performScrollTo().assertIsDisplayed()

            // Switch to Services tab -> ONLY cancelled task 203 has hide button (NOT completed 201 or pending 202)
            composeTestRule.onNodeWithTag("orders_tab_services").performClick()
            composeTestRule.waitForIdle()
            assertTrue(composeTestRule.onAllNodesWithTag("hide_service_task_button_201").fetchSemanticsNodes().isEmpty())
            assertTrue(composeTestRule.onAllNodesWithTag("hide_service_task_button_202").fetchSemanticsNodes().isEmpty())
            composeTestRule.onNodeWithTag("hide_service_task_button_203").performScrollTo().assertIsDisplayed()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    @Test
    fun `product details screen shows reviews and rate button for verified buyer`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("product_ratings.php") -> """
                    {
                      "ok": true,
                      "rating_avg": 4.5,
                      "rating_count": 1,
                      "ratings": [
                        {"id": 1, "product_id": 55, "order_id": 100, "user_name": "خالد", "stars": 5, "comment": "أداء ممتاز", "created_at": "2026-12-01 12:00:00"}
                      ]
                    }
                """.trimIndent()
                path.endsWith("orders.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {
                          "id": 101,
                          "order_number": "ORD-101",
                          "total_amount": 120000,
                          "status": "delivered",
                          "items": [{"product_id": 55, "product_name": "لوح 550 واط", "quantity": 2, "unit_price": 60000, "subtotal": 120000}]
                        }
                      ]
                    }
                """.trimIndent()
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val clientVm = ClientViewModel(container.sessionPreferences, container.catalogRepository, container.servicesRepository)
            val product = Product(
                id = 55L,
                vendorId = 50L,
                vendorName = "سعيد التاجر",
                storeName = "متجر النور",
                name = "لوح 550 واط",
                description = "لوح شمسي أحادي البلورة عالي الكفاءة",
                category = ProductCategory.SOLAR_PANELS,
                price = 60000.0,
                stock = 10,
                wattage = "550W",
                warranty = "10 سنوات",
                averageRating = 4.5,
                ratingsCount = 1,
                sellerRatingAvg = 4.8,
                sellerRatingCount = 12
            )
            val session = UserSession(userId = 10L, fullName = "عميل اختبار", role = UserRole.CLIENT, token = "tok_10")
            var clickedSellerId = 0L

            composeTestRule.setContent {
                SmartSolarTheme {
                    ProductDetailsScreen(
                        product = product,
                        clientViewModel = clientVm,
                        onBackClick = {},
                        onOpenCart = {},
                        session = session,
                        onOpenSellerRatings = { sid, _ -> clickedSellerId = sid }
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("product_rate_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("القدرة: 550W").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("الضمان: 10 سنوات").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("product_view_seller_ratings_button").performScrollTo().performClick()
            assertTrue(clickedSellerId == 50L)
            composeTestRule.onNodeWithTag("product_rate_button").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("أداء ممتاز").performScrollTo().assertIsDisplayed()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    @Test
    fun `solar calculator opens saved design for editing`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("solar_designs.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {
                          "id": 44,
                          "design_name": "منظومة المكتب",
                          "total_load_watts": 900,
                          "daily_consumption_kwh": 4.5,
                          "recommended_kw": 1.3,
                          "panels_count": 3,
                          "panel_watts": 550,
                          "batteries_count": 1,
                          "inverter_size_kw": 2.0,
                          "estimated_cost": 350000,
                          "appliances": [{"name": "حاسوب", "watts": 300, "hours": 8, "quantity": 1}]
                        }
                      ]
                    }
                """.trimIndent()
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val clientVm = ClientViewModel(container.sessionPreferences, container.catalogRepository, container.servicesRepository)
            val session = UserSession(userId = 10L, fullName = "عميل اختبار", role = UserRole.CLIENT, token = "tok_10")

            composeTestRule.setContent {
                SmartSolarTheme {
                    SolarCalculatorScreen(
                        session = session,
                        clientViewModel = clientVm,
                        onRequestInstallationWithDesign = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("calc_open_design_44").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("calc_edit_design_44").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("calc_open_design_44").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("calc_update_active_design_button").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("calc_cancel_active_edit_button").performScrollTo().assertIsDisplayed()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    @Test
    fun `notifications screen displays per-item delete and delete-all controls`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("notifications.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {"id": 9, "title": "تحديث الطلب", "message": "تم تعيين مهندس", "type": "service", "is_read": 0, "created_at": "2026-12-03 10:00:00"}
                      ]
                    }
                """.trimIndent()
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val clientVm = ClientViewModel(container.sessionPreferences, container.catalogRepository, container.servicesRepository)
            val session = UserSession(userId = 10L, fullName = "عميل اختبار", role = UserRole.CLIENT, token = "tok_10")

            composeTestRule.setContent {
                SmartSolarTheme {
                    NotificationsScreen(
                        session = session,
                        clientViewModel = clientVm,
                        onBackClick = {},
                        onOpenServerSettings = {}
                    )
                }
            }
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("delete_notification_9").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("notifications_delete_all").assertIsDisplayed()
            composeTestRule.onNodeWithTag("delete_notification_9").assertIsDisplayed()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    @Test
    fun `seller ratings screen displays seller summary and reviews from seller_ratings php`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("seller_ratings.php") -> """
                    {
                      "ok": true,
                      "seller_id": 50,
                      "seller_name": "متجر النور للطاقة",
                      "rating_avg": 4.9,
                      "rating_count": 2,
                      "ratings": [
                        {"id": 7, "seller_id": 50, "order_id": 101, "customer_name": "عبدالله", "stars": 5, "comment": "بائع موثوق وتوصيل سريع", "created_at": "2026-12-08 14:00:00"}
                      ]
                    }
                """.trimIndent()
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val clientVm = ClientViewModel(container.sessionPreferences, container.catalogRepository, container.servicesRepository)

            composeTestRule.setContent {
                SmartSolarTheme {
                    SellerRatingsScreen(
                        sellerId = 50L,
                        initialSellerName = "متجر النور للطاقة",
                        clientViewModel = clientVm,
                        onBackClick = {},
                        onOpenServerSettings = {}
                    )
                }
            }
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("seller_rating_card_7").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("متجر النور للطاقة").assertIsDisplayed()
            composeTestRule.onNodeWithText("بائع موثوق وتوصيل سريع").assertIsDisplayed()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    @Test
    fun `vendor product form renders wattage warranty and auto stock availability pill`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        val vendorVm = VendorViewModel(container.catalogRepository)
        val session = UserSession(userId = 20L, fullName = "بائع", role = UserRole.VENDOR, token = "tok_20")

        composeTestRule.setContent {
            SmartSolarTheme {
                VendorProductFormScreen(
                    session = session,
                    editingProduct = null,
                    vendorViewModel = vendorVm,
                    onBackClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vendor_product_wattage_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("vendor_product_warranty_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("حالة التوفر (تلقائية حسب المخزون)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("نفد المخزون").performScrollTo().assertIsDisplayed()
        org.junit.Assert.assertEquals(0, composeTestRule.onAllNodesWithTag("vendor_product_status_available").fetchSemanticsNodes().size)
        org.junit.Assert.assertEquals(0, composeTestRule.onAllNodesWithTag("vendor_product_status_unavailable").fetchSemanticsNodes().size)
    }

    @Test
    fun `vendor orders screen blocks backwards transitions and locks terminal orders`() {
        val (server, baseUrl) = startLocalJsonServer { path ->
            when {
                path.endsWith("orders.php") -> """
                    {
                      "ok": true,
                      "data": [
                        {
                          "id": 301,
                          "order_number": "ORD-301",
                          "customer_name": "عميل نشط",
                          "total_amount": 95000,
                          "status": "processing",
                          "items": [{"product_id": 10, "product_name": "لوح 550W", "quantity": 1, "unit_price": 95000, "subtotal": 95000}]
                        },
                        {
                          "id": 302,
                          "order_number": "ORD-302",
                          "customer_name": "عميل مكتمل",
                          "total_amount": 120000,
                          "status": "completed",
                          "items": [{"product_id": 11, "product_name": "انفرتر 3KW", "quantity": 1, "unit_price": 120000, "subtotal": 120000}]
                        }
                      ]
                    }
                """.trimIndent()
                else -> """{"ok": true, "data": []}"""
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        val container = AppContainer(app)
        try {
            runBlocking { container.sessionPreferences.saveServerConfig(baseUrl, 15) }
            val vendorVm = VendorViewModel(container.catalogRepository)

            composeTestRule.setContent {
                SmartSolarTheme {
                    VendorOrdersScreen(
                        vendorViewModel = vendorVm,
                        onOpenServerSettings = {}
                    )
                }
            }

            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                composeTestRule.onAllNodesWithTag("vendor_order_card_301").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()

            // Processing order 301 -> disables backwards "pending", enables forward "shipped" & "completed"
            composeTestRule.onNodeWithTag("vendor_order_card_301").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("vendor_order_status_pending").performScrollTo().assertIsNotEnabled()
            composeTestRule.onNodeWithTag("vendor_order_status_shipped").performScrollTo().assertIsEnabled()
            composeTestRule.onNodeWithTag("vendor_order_status_completed").performScrollTo().assertIsEnabled()
            composeTestRule.onNodeWithText("إغلاق").performClick()
            composeTestRule.waitForIdle()

            // Completed order 302 -> shows terminal lock note and disables stage transitions
            composeTestRule.onNodeWithTag("vendor_order_card_302").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("تم إغلاق هذا الطلب", substring = true).assertIsDisplayed()
            composeTestRule.onNodeWithTag("vendor_order_status_shipped").performScrollTo().assertIsNotEnabled()
            composeTestRule.onNodeWithText("إغلاق").performClick()
        } finally {
            server.stop(0)
            runBlocking { container.sessionPreferences.resetServerConfigToDefault() }
        }
    }

    private fun startLocalJsonServer(responder: (String) -> String): Pair<HttpServer, String> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/solar-admin/api/") { exchange ->
            val path = exchange.requestURI.path
            val bytes = responder(path).toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        return server to "http://127.0.0.1:${server.address.port}/solar-admin/api/"
    }
}
