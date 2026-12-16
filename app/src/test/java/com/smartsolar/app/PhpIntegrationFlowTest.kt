package com.smartsolar.app

import android.app.Application
import android.net.Uri
import android.security.NetworkSecurityPolicy
import androidx.test.core.app.ApplicationProvider
import com.smartsolar.app.data.local.SessionPreferencesManager
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.ApprovalStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderItem
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.SolarAssumptions
import com.smartsolar.app.domain.model.SolarDesignResult
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.UserRole
import com.smartsolar.app.ui.viewmodel.ClientViewModel
import com.smartsolar.app.ui.viewmodel.EngineerViewModel
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhpIntegrationFlowTest {

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private lateinit var app: Application
    private lateinit var container: AppContainer

    private data class FakeUser(
        val id: Long,
        var name: String,
        val email: String,
        var phone: String,
        var city: String,
        var address: String,
        val password: String,
        val role: String,
        var approvalStatus: String,
        var status: String = "available",
        var age: Int = 0,
        var qualification: String = "",
        var specialization: String = "",
        var experienceYears: Int = 0,
        var bio: String = "",
        var previousWorks: String = "",
        var storeName: String = "",
        var businessType: String = "",
        var storeDescription: String = "",
        var commercialRegister: String = "",
        var avatar: String = ""
    )

    private val usersByEmail = ConcurrentHashMap<String, FakeUser>()
    private val sessionsByCookie = ConcurrentHashMap<String, FakeUser>()
    private val products = mutableListOf<JSONObject>()
    private val storedOrders = mutableListOf<JSONObject>()
    private val storedInstallations = mutableListOf<JSONObject>()
    private val storedMaintenance = mutableListOf<JSONObject>()
    private val storedDesigns = mutableListOf<JSONObject>()
    private val storedNotifications = mutableListOf<JSONObject>()
    private val storedProductRatings = mutableListOf<JSONObject>()
    private val storedSellerRatings = mutableListOf<JSONObject>()
    private val recordedRequests = java.util.concurrent.CopyOnWriteArrayList<String>()
    private var rejectArchiveOnOrders = false
    private var rejectUpdateOnServices = false
    private var rejectInstallationsDetail = false
    private var simulateInstallationsHtmlCode: Int? = null
    private var simulateHttp500WithJsonOnCreate = false
    private var strictVendorOrderBackend = false
    private var sellerRatingsRequiresCreateAction = false
    private var engineerAvailabilityOnServer = "available"
    private var nextUserId = 100L
    private var nextProductId = 500L
    private val authRequestCount = AtomicInteger(0)

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        container = AppContainer(app)
        storedSellerRatings.clear()
        rejectInstallationsDetail = false
        simulateInstallationsHtmlCode = null
        simulateHttp500WithJsonOnCreate = false
        strictVendorOrderBackend = false
        sellerRatingsRequiresCreateAction = false
        runBlocking {
            container.sessionPreferences.clearSession()
            container.sessionPreferences.resetServerConfigToDefault()
        }
        authRequestCount.set(0)
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/solar-admin/api/") { exchange ->
            handleApiRequest(exchange)
        }
        server.start()
        val port = server.address.port
        baseUrl = "http://127.0.0.1:$port/solar-admin/api/"
    }

    @After
    fun tearDown() {
        runBlocking {
            kotlinx.coroutines.withTimeoutOrNull(5_000L) {
                container.sessionPreferences.clearSession()
                container.sessionPreferences.resetServerConfigToDefault()
            }
        }
        server.stop(0)
    }

    @Test
    fun `default config targets local PHP server IP and allows cleartext HTTP`() = runBlocking {
        val defaultConfig = container.sessionPreferences.getCurrentServerConfig()
        assertEquals(SessionPreferencesManager.DEFAULT_API_BASE_URL, defaultConfig.baseUrl)
        assertTrue(NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted("10.46.17.35"))
        assertTrue(NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted("127.0.0.1"))
    }

    @Test
    fun `customer registers with official auth contract logs in via PHPSESSID and updates profile`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        val regRes = container.authRepository.registerCustomer(
            fullName = "خالد منصور الحميري",
            email = "khaled@solar.test",
            phone = "777123456",
            city = "صنعاء",
            password = "secret123",
            address = "شارع الزبيري - جولة كنتاكي"
        )
        assertTrue("Expected success on customer registration, got $regRes", regRes is NetworkResult.Success)
        val session = (regRes as NetworkResult.Success).data
        assertEquals(UserRole.CLIENT, session.role)
        assertEquals(ApprovalStatus.APPROVED, session.approvalStatus)
        assertEquals("صنعاء", session.city)
        assertEquals("شارع الزبيري - جولة كنتاكي", session.address)
        assertTrue(session.isAuthenticated)

        // Subsequent profile fetch (action=me) & update (action=update_profile) rely on persisted PHPSESSID cookie
        val updateRes = container.authRepository.updateProfile(
            fullName = "خالد منصور السبيعي",
            phone = "+967711222333",
            city = "عدن",
            address = "كريتر - شارع أروى"
        )
        assertTrue(updateRes is NetworkResult.Success)
        val updated = (updateRes as NetworkResult.Success).data
        assertEquals("خالد منصور السبيعي", updated.fullName)
        assertEquals("عدن", updated.city)
        assertEquals("كريتر - شارع أروى", updated.address)

        val refreshed = container.authRepository.refreshProfile()
        assertTrue(refreshed is NetworkResult.Success)
        assertEquals("عدن", (refreshed as NetworkResult.Success).data.city)
    }

    @Test
    fun `engineer application sends official fields blocks pending needs_completion rejected and unlocks on approval`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        val regRes = container.authRepository.registerEngineer(
            fullName = "م. طارق الأهدل",
            age = 34,
            email = "tariq.eng@solar.test",
            phone = "733445566",
            city = "تعز",
            password = "engPass123",
            specialization = "أنظمة الطاقة الهجينة",
            qualification = "بكالوريوس هندسة كهربائية",
            yearsExperience = 8,
            availability = EngineerAvailability.BUSY,
            bio = "خبرة في تنفيذ محطات الطاقة الشمسية التجارية",
            previousProjects = "مشروع بئر زراعي 80 كيلوواط",
            avatarUri = null,
            portfolioUris = emptyList(),
            certificateUris = emptyList()
        )
        assertTrue(regRes is NetworkResult.Success)
        val pendingSession = (regRes as NetworkResult.Success).data
        assertEquals(UserRole.ENGINEER, pendingSession.role)
        assertEquals(ApprovalStatus.PENDING, pendingSession.approvalStatus)
        assertEquals(EngineerAvailability.BUSY, pendingSession.availability)
        assertEquals(34, pendingSession.age)
        assertEquals("تعز", pendingSession.city)
        assertEquals("مشروع بئر زراعي 80 كيلوواط", pendingSession.previousProjects)

        // Login while pending -> strictly blocked
        val pendingLogin = container.authRepository.login("tariq.eng@solar.test", "engPass123", true)
        assertTrue(pendingLogin is NetworkResult.Error)
        assertEquals(
            NetworkErrorType.FORBIDDEN_OR_PENDING_APPROVAL,
            (pendingLogin as NetworkResult.Error).type
        )

        // Admin marks needs_completion -> strictly blocked
        usersByEmail["tariq.eng@solar.test"]!!.approvalStatus = "needs_completion"
        val incompleteLogin = container.authRepository.login("tariq.eng@solar.test", "engPass123", true)
        assertTrue(incompleteLogin is NetworkResult.Error)
        assertEquals(
            NetworkErrorType.FORBIDDEN_OR_PENDING_APPROVAL,
            (incompleteLogin as NetworkResult.Error).type
        )

        // Admin rejects -> strictly blocked
        usersByEmail["tariq.eng@solar.test"]!!.approvalStatus = "rejected"
        val rejectedLogin = container.authRepository.login("tariq.eng@solar.test", "engPass123", true)
        assertTrue(rejectedLogin is NetworkResult.Error)
        assertEquals(
            NetworkErrorType.FORBIDDEN_OR_PENDING_APPROVAL,
            (rejectedLogin as NetworkResult.Error).type
        )

        // Admin approves -> allowed into Engineer dashboard with availability preserved
        usersByEmail["tariq.eng@solar.test"]!!.approvalStatus = "approved"
        val approvedLogin = container.authRepository.login("tariq.eng@solar.test", "engPass123", true)
        assertTrue("Expected approved login success, got $approvedLogin", approvedLogin is NetworkResult.Success)
        val approvedSession = (approvedLogin as NetworkResult.Success).data
        assertEquals(UserRole.ENGINEER, approvedSession.role)
        assertEquals(ApprovalStatus.APPROVED, approvedSession.approvalStatus)
        assertEquals(EngineerAvailability.BUSY, approvedSession.availability)
        assertTrue(approvedSession.isAuthenticated)
    }

    @Test
    fun `seller application saves store fields as pending blocks unapproved login and scopes seller products`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        val regRes = container.authRepository.registerVendor(
            vendorName = "سعيد باوزير",
            email = "saeed.vendor@solar.test",
            phone = "780112233",
            city = "المكلا - حضرموت",
            storeAddress = "شارع الستين - مبنى 22",
            password = "vendorPass123",
            storeName = "متجر النخبة للطاقة",
            businessType = "ألواح وبطاريات ليثيوم",
            storeDescription = "موزع معتمد لألواح الطاقة والانفرترات",
            commercialRegister = "1010456789",
            storeAvatarUri = null,
            storeImageUri = null
        )
        assertTrue(regRes is NetworkResult.Success)
        val pendingVendor = (regRes as NetworkResult.Success).data
        assertEquals(UserRole.VENDOR, pendingVendor.role)
        assertEquals(ApprovalStatus.PENDING, pendingVendor.approvalStatus)
        assertEquals("ألواح وبطاريات ليثيوم", pendingVendor.businessType)
        assertEquals("المكلا - حضرموت", pendingVendor.city)
        assertEquals("شارع الستين - مبنى 22", pendingVendor.address)

        // Blocked while pending
        val pendingLogin = container.authRepository.login("saeed.vendor@solar.test", "vendorPass123", true)
        assertTrue(pendingLogin is NetworkResult.Error)
        assertEquals(
            NetworkErrorType.FORBIDDEN_OR_PENDING_APPROVAL,
            (pendingLogin as NetworkResult.Error).type
        )

        // Approved by admin -> can log in & create/manage own products
        usersByEmail["saeed.vendor@solar.test"]!!.approvalStatus = "approved"
        val approvedLogin = container.authRepository.login("saeed.vendor@solar.test", "vendorPass123", true)
        assertTrue(approvedLogin is NetworkResult.Success)
        val activeVendor = (approvedLogin as NetworkResult.Success).data
        assertEquals(UserRole.VENDOR, activeVendor.role)
        assertEquals(ApprovalStatus.APPROVED, activeVendor.approvalStatus)

        val createRes = container.catalogRepository.saveVendorProduct(
            productId = null,
            name = "لوح شمسي 580 واط",
            description = "لوح مونو كريستال عالي الكفاءة",
            category = ProductCategory.SOLAR_PANELS,
            price = 85000.0,
            stock = 15,
            imageUri = null,
            wattage = "580W",
            warranty = "25 سنة",
            status = "available"
        )
        assertTrue(createRes is NetworkResult.Success)
        val vendorProducts = container.catalogRepository.fetchProducts(mine = true)
        assertTrue(vendorProducts is NetworkResult.Success)
        val list = (vendorProducts as NetworkResult.Success).data
        assertEquals(1, list.size)
        assertEquals(activeVendor.userId, list.first().vendorId)
        assertEquals("لوح شمسي 580 واط", list.first().name)
        assertEquals("580W", list.first().wattage)
        assertEquals("25 سنة", list.first().warranty)
        assertEquals("available", list.first().status)
        assertEquals(4.8, list.first().sellerRatingAvg, 0.01)
        assertEquals(12, list.first().sellerRatingCount)

        // Verify search uses ?q= parameter
        val searched = container.catalogRepository.fetchProducts(searchQuery = "580")
        assertTrue(searched is NetworkResult.Success)
        assertEquals(1, (searched as NetworkResult.Success).data.size)
        assertTrue(recordedRequests.any { it.contains("products.php") && it.contains("mine=1") })
        assertTrue(recordedRequests.any { it.contains("products.php") && it.contains("q=580") })
    }

    @Test
    fun `surfaces real PHP 400 error message immediately with single request and zero fallback retries`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        val firstReg = container.authRepository.registerCustomer(
            fullName = "أحمد صالح",
            email = "dup@solar.test",
            phone = "770001111",
            city = "صنعاء",
            password = "secret123",
            address = "حي حدة"
        )
        assertTrue(firstReg is NetworkResult.Success)

        val beforeDupCalls = authRequestCount.get()
        val dupReg = container.authRepository.registerCustomer(
            fullName = "أحمد صالح",
            email = "dup@solar.test",
            phone = "770001111",
            city = "صنعاء",
            password = "secret123",
            address = "حي حدة"
        )
        val afterDupCalls = authRequestCount.get()

        assertTrue(dupReg is NetworkResult.Error)
        val dupErr = dupReg as NetworkResult.Error
        assertEquals(NetworkErrorType.VALIDATION_ERROR, dupErr.type)
        assertTrue("Expected PHP 400 message in ${dupErr.arabicMessage}", dupErr.arabicMessage.contains("البريد الإلكتروني مسجل مسبقاً"))
        // Strictly 1 HTTP call for register_customer — no blind action/form retries
        assertEquals(1, afterDupCalls - beforeDupCalls)
    }

    @Test
    fun `verifies updated PHP contract keys for engineers installations maintenance solar_designs and ratings over local mock HTTP`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        // 1. engineers.php?available=1 and POST status
        val availEngs = container.servicesRepository.fetchEngineers(EngineerAvailability.AVAILABLE)
        assertTrue(availEngs is NetworkResult.Success)
        assertTrue(recordedRequests.any { it.contains("engineers.php") && it.contains("available=1") })

        val statusRes = container.servicesRepository.updateEngineerAvailability(EngineerAvailability.UNAVAILABLE)
        assertTrue(statusRes is NetworkResult.Success)
        assertEquals(EngineerAvailability.UNAVAILABLE, (statusRes as NetworkResult.Success).data)
        assertEquals("inactive", engineerAvailabilityOnServer)

        // 2. installations.php address & system_capacity + preferred_engineer_id + accept_task + update_status(completed)
        val instRes = container.servicesRepository.createInstallationRequest(
            location = "صنعاء - شارع الخمسين",
            systemDetails = "5 kWp",
            description = "تركيب منظومة منزلية",
            requestedDate = "2026-12-01",
            engineerId = 10L,
            phone = "777123456",
            roofType = "مسطح خرساني"
        )
        assertTrue(instRes is NetworkResult.Success)
        val createdTask = (instRes as NetworkResult.Success).data
        assertEquals("صنعاء - شارع الخمسين", createdTask.location)
        assertEquals("5 kWp", createdTask.systemDetails)
        assertEquals(10L, createdTask.engineerId)

        val acceptRes = container.servicesRepository.updateTaskStatus(
            task = createdTask,
            action = "accept_task",
            newStatus = TaskStatus.ACCEPTED,
            technicalReport = "تم استلام المهمة"
        )
        assertTrue(acceptRes is NetworkResult.Success)
        assertEquals("تم استلام المهمة", (acceptRes as NetworkResult.Success).data.technicalReport)

        // 3. maintenance.php issue_title, issue_description, address, phone, priority, preferred_engineer_id
        val maintRes = container.servicesRepository.createMaintenanceRequest(
            systemDetails = "3 kWp",
            issueType = "عطل في الانفرتر",
            faultDetails = "لا يشحن البطاريات",
            location = "عدن - المنصورة",
            requestedDate = "2026-12-02",
            engineerId = 10L,
            phone = "777123456",
            priority = "high"
        )
        assertTrue(maintRes is NetworkResult.Success)
        val maintTask = (maintRes as NetworkResult.Success).data
        assertEquals("عطل في الانفرتر", maintTask.issueType)
        assertTrue(maintTask.description.contains("لا يشحن البطاريات"))

        // Complete both via update_status (completed for install, resolved for maintenance)
        val completeInst = container.servicesRepository.updateTaskStatus(
            task = createdTask,
            action = "update_status",
            newStatus = TaskStatus.COMPLETED,
            technicalReport = "تم التركيب"
        )
        assertTrue(completeInst is NetworkResult.Success)
        assertEquals(TaskStatus.COMPLETED, (completeInst as NetworkResult.Success).data.status)

        val completeMaint = container.servicesRepository.updateTaskStatus(
            task = maintTask,
            action = "update_status",
            newStatus = TaskStatus.COMPLETED,
            technicalReport = "تم الإصلاح"
        )
        assertTrue(completeMaint is NetworkResult.Success)
        assertEquals(TaskStatus.COMPLETED, (completeMaint as NetworkResult.Success).data.status)

        // 4. solar_designs.php design_name, daily_consumption_kwh & recommended_kw, panels_count, batteries_count, inverter_size_kw save + list
        val design = SolarDesignResult(
            totalLoadWatts = 2000.0,
            dailyConsumptionKwh = 10.0,
            recommendedSystemKwp = 2.6,
            panelCount = 5,
            panelWattage = 550,
            requiredBatteryCapacityWh = 8000.0,
            requiredBatteryAhAtSystemVoltage = 166.0,
            batteryCount = 2,
            singleBatterySpecLabel = "48V 100Ah",
            recommendedInverterWatts = 3000,
            estimatedTotalCostYer = 1200000.0,
            assumptions = SolarAssumptions()
        )
        val savedDesign = container.servicesRepository.saveSolarDesign("منزل صنعاء", design)
        assertTrue("Expected design save success, got $savedDesign", savedDesign is NetworkResult.Success)
        assertEquals("منزل صنعاء", (savedDesign as NetworkResult.Success).data.title)
        assertEquals(10.0, savedDesign.data.dailyKwh, 0.01)

        val fetchedDesigns = container.servicesRepository.fetchSavedSolarDesigns()
        assertTrue(fetchedDesigns is NetworkResult.Success)
        assertEquals(1, (fetchedDesigns as NetworkResult.Success).data.size)

        // 5. ratings.php POST uses request_id, and ratings list comes from engineers.php (zero GET ratings.php calls)
        val rateRes = container.servicesRepository.submitEngineerRating(
            engineerId = 10L,
            serviceId = createdTask.id,
            serviceType = ServiceType.INSTALLATION,
            stars = 5,
            comment = "عمل ممتاز"
        )
        assertTrue(rateRes is NetworkResult.Success)

        val getRatings = container.servicesRepository.fetchEngineerRatings(10L)
        assertTrue("Expected embedded ratings from engineers.php, got $getRatings", getRatings is NetworkResult.Success)
        val ratingsList = (getRatings as NetworkResult.Success).data
        assertEquals(1, ratingsList.size)
        assertEquals("عمل ممتاز", ratingsList.first().comment)
        assertTrue(
            "Expected zero GET requests to engineer ratings.php",
            recordedRequests.none { it.startsWith("GET ") && it.contains("/ratings.php") }
        )
    }

    @Test
    fun `customer registers and updates profile with avatar image via multipart`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)
        val avatarFile = File(app.cacheDir, "test_avatar.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
        }
        val avatarUri = Uri.fromFile(avatarFile)

        val regRes = container.authRepository.registerCustomer(
            fullName = "أمل عبد الله",
            email = "amal@solar.test",
            phone = "777555444",
            city = "إب",
            password = "pass1234",
            address = "العدين",
            avatarUri = avatarUri
        )
        assertTrue("Expected multipart registration success, got $regRes", regRes is NetworkResult.Success)
        val session = (regRes as NetworkResult.Success).data
        assertTrue(session.avatarUrl.contains("avatar_"))

        val updatedRes = container.authRepository.updateProfile(
            fullName = "أمل علي",
            phone = "777555444",
            city = "إب",
            address = "وسط المدينة",
            avatarUri = avatarUri
        )
        assertTrue(updatedRes is NetworkResult.Success)
        assertTrue((updatedRes as NetworkResult.Success).data.avatarUrl.contains("avatar_updated"))
        avatarFile.delete()
        Unit
    }

    @Test
    fun `supports client photo upload, order & request edit-delete, design delete, and engineer scoping-status sync`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)
        val photoFile = File(app.cacheDir, "test_service.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }
        val photoUri = Uri.fromFile(photoFile)

        // 1. Installation & Maintenance with image + edit + delete
        val instCreate = container.servicesRepository.createInstallationRequest(
            location = "تعز - الحوبان",
            systemDetails = "5 kW",
            description = "سطح المنزل",
            requestedDate = "2026-12-10",
            engineerId = 10L,
            siteImageUri = photoUri
        )
        assertTrue("Expected install multipart success, got $instCreate", instCreate is NetworkResult.Success)
        val instTask = (instCreate as NetworkResult.Success).data
        assertTrue(instTask.imageUrl.contains("install_img"))
        assertEquals(10L, instTask.engineerId)

        val instEdit = container.servicesRepository.updateInstallationRequest(
            id = instTask.id,
            location = "تعز - المسبح",
            systemDetails = "6 kW",
            description = "تم تعديل السعة",
            requestedDate = "2026-12-12"
        )
        assertTrue(instEdit is NetworkResult.Success)
        assertEquals("تعز - المسبح", (instEdit as NetworkResult.Success).data.location)

        val maintCreate = container.servicesRepository.createMaintenanceRequest(
            systemDetails = "3 kW",
            issueType = "عطل لوح",
            faultDetails = "كسر في الزجاج الأمامي",
            location = "صنعاء",
            requestedDate = "2026-12-11",
            engineerId = 10L,
            faultImageUri = photoUri
        )
        assertTrue(maintCreate is NetworkResult.Success)
        val maintTask = (maintCreate as NetworkResult.Success).data
        assertTrue(maintTask.imageUrl.contains("maint_img"))

        // 2. EngineerViewModel discovers tasks where engineer_id=10 even when user_id=101, and updates availability
        val engVm = EngineerViewModel(container.servicesRepository, container.sessionPreferences)
        engVm.loadAssignedTasks(currentUserId = 101L, currentEngineerId = 0L, currentEmail = "adel@solar.test")
        var attempts = 0
        while (engVm.tasksState.value is NetworkResult.Loading && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val engTasksRes = engVm.tasksState.value
        assertTrue("Expected engineer tasks loaded, got $engTasksRes", engTasksRes is NetworkResult.Success)
        val engTasks = (engTasksRes as NetworkResult.Success).data
        assertEquals(2, engTasks.size)

        engVm.updateAvailability(EngineerAvailability.UNAVAILABLE)
        attempts = 0
        while (engVm.availabilityUpdateResult.value is NetworkResult.Loading && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(EngineerAvailability.UNAVAILABLE, engVm.availabilityState.value)

        // Completing a task via EngineerViewModel sends action=update_status (never action=complete)
        engVm.updateTaskProgress(
            task = instTask,
            newStatus = TaskStatus.COMPLETED,
            report = "مكتمل بالكامل",
            currentUserId = 101L,
            currentEngineerId = 10L,
            currentEmail = "adel@solar.test"
        )
        attempts = 0
        while (engVm.taskActionResult.value is NetworkResult.Loading && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue(engVm.taskActionResult.value is NetworkResult.Success)
        assertEquals(TaskStatus.COMPLETED, (engVm.taskActionResult.value as NetworkResult.Success).data.status)

        // 3. Delete installation & maintenance requests (supported OR graceful cancel fallback)
        val delMaint = container.servicesRepository.deleteMaintenanceRequest(maintTask.id)
        assertTrue(delMaint is NetworkResult.Success)
        val delInst = container.servicesRepository.deleteInstallationRequest(instTask.id)
        assertTrue(delInst is NetworkResult.Success)

        // 4. Order seller fetch, status update, edit & delete
        storedOrders.add(
            JSONObject()
                .put("id", 901)
                .put("order_number", "ORD-901")
                .put("shipping_address", "صنعاء - التحرير")
                .put("phone", "777111222")
                .put("total_amount", 150000.0)
                .put("status", "pending")
        )
        val sellerOrders = container.catalogRepository.fetchOrders("seller")
        assertTrue(sellerOrders is NetworkResult.Success)
        assertEquals(1, (sellerOrders as NetworkResult.Success).data.first.size)

        val ordStatus = container.catalogRepository.updateOrderStatus(901L, com.smartsolar.app.domain.model.OrderStatus.SHIPPED)
        assertTrue(ordStatus is NetworkResult.Success)
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.SHIPPED, (ordStatus as NetworkResult.Success).data.status)

        val ordUpdate = container.catalogRepository.updateOrder(901L, "صنعاء - السبعين", "مساءً")
        assertTrue(ordUpdate is NetworkResult.Success)
        val ordDel = container.catalogRepository.deleteOrder(901L)
        assertTrue(ordDel is NetworkResult.Success)
        assertTrue(storedOrders.isEmpty())

        // 5. Solar design delete
        storedDesigns.add(JSONObject().put("id", 15).put("title", "تصميم قديم"))
        val delDesign = container.servicesRepository.deleteSolarDesign(15L)
        assertTrue(delDesign is NetworkResult.Success)
        assertTrue(storedDesigns.isEmpty())

        photoFile.delete()
        Unit
    }

    @Test
    fun `verifies archive fallback without cancel, update error propagation without duplicate create, product ratings, solar design update, and notification delete`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        // 1. Archive -> fallback to delete (never cancel)
        storedOrders.add(JSONObject().put("id", 910).put("order_number", "ORD-910").put("total_amount", 25000.0).put("status", "delivered"))
        rejectArchiveOnOrders = true
        recordedRequests.clear()
        val orderDel = container.catalogRepository.deleteOrder(910L, allowCancelFallback = false)
        assertTrue("Expected fallback delete success, got $orderDel", orderDel is NetworkResult.Success)
        assertTrue(storedOrders.isEmpty())
        rejectArchiveOnOrders = false

        // 2. Service update rejects with 400 -> propagates real error and NEVER creates duplicate request
        storedInstallations.add(JSONObject().put("id", 701).put("address", "صنعاء").put("system_capacity", "5 kW").put("status", "pending"))
        storedMaintenance.add(JSONObject().put("id", 702).put("issue_title", "عطل").put("issue_description", "وصف").put("address", "صنعاء").put("status", "pending"))
        rejectUpdateOnServices = true
        val instBeforeCount = storedInstallations.size
        val maintBeforeCount = storedMaintenance.size
        val instUpdateErr = container.servicesRepository.updateInstallationRequest(
            id = 701L,
            location = "عدن",
            systemDetails = "8 kW",
            description = "تعديل",
            requestedDate = "2026-12-20"
        )
        val maintUpdateErr = container.servicesRepository.updateMaintenanceRequest(
            id = 702L,
            systemDetails = "5 kW",
            issueType = "عطل جديد",
            faultDetails = "تفاصيل العطل المعدل",
            location = "عدن",
            requestedDate = "2026-12-21"
        )
        assertTrue(instUpdateErr is NetworkResult.Error)
        assertTrue(maintUpdateErr is NetworkResult.Error)
        assertEquals(instBeforeCount, storedInstallations.size)
        assertEquals(maintBeforeCount, storedMaintenance.size)
        rejectUpdateOnServices = false

        // Also archive/delete service tasks cleanly without cancel
        val instArchive = container.servicesRepository.deleteInstallationRequest(701L, allowCancelFallback = false)
        val maintArchive = container.servicesRepository.deleteMaintenanceRequest(702L, allowCancelFallback = false)
        assertTrue(instArchive is NetworkResult.Success)
        assertTrue(maintArchive is NetworkResult.Success)
        assertTrue(storedInstallations.none { it.optLong("id") == 701L })
        assertTrue(storedMaintenance.none { it.optLong("id") == 702L })

        // 3. product_ratings.php POST + GET
        val rateProd = container.catalogRepository.submitProductRating(
            productId = 501L,
            orderId = 910L,
            stars = 5,
            comment = "منتج ممتاز وبطارية أصلية"
        )
        assertTrue("Expected product rating submit success, got $rateProd", rateProd is NetworkResult.Success)
        val fetchedRatings = container.catalogRepository.fetchProductRatings(501L)
        assertTrue(fetchedRatings is NetworkResult.Success)
        val summary = (fetchedRatings as NetworkResult.Success).data
        assertEquals(1, summary.ratingsCount)
        assertEquals(5.0, summary.averageRating, 0.01)
        assertEquals("منتج ممتاز وبطارية أصلية", summary.ratings.first().comment)

        // 4. solar_designs.php action=update with appliances
        storedDesigns.add(JSONObject().put("id", 31).put("design_name", "تصميم قديم").put("daily_consumption_kwh", 5.0))
        val appliances = listOf(
            com.smartsolar.app.domain.model.ApplianceLoad(id = "a1", name = "ثلاجة", powerWatts = 200.0, quantity = 1, dailyHours = 12.0),
            com.smartsolar.app.domain.model.ApplianceLoad(id = "a2", name = "إنارة", powerWatts = 150.0, quantity = 1, dailyHours = 8.0)
        )
        val updatedResult = com.smartsolar.app.domain.calculator.SolarSystemCalculator.calculate(appliances, SolarAssumptions())
        val designUpd = container.servicesRepository.updateSolarDesign(31L, "منظومة محدثة", updatedResult, appliances)
        assertTrue("Expected solar design update success, got $designUpd", designUpd is NetworkResult.Success)
        val updatedDesign = (designUpd as NetworkResult.Success).data
        assertEquals("منظومة محدثة", updatedDesign.title)
        assertEquals(2, updatedDesign.appliances.size)
        assertTrue(updatedDesign.estimatedCostYer > 0.0)

        // 5. notifications.php delete + delete_all
        storedNotifications.add(JSONObject().put("id", 1).put("title", "إشعار 1").put("message", "رسالة 1").put("is_read", 0))
        storedNotifications.add(JSONObject().put("id", 2).put("title", "إشعار 2").put("message", "رسالة 2").put("is_read", 1))
        val delOneNotif = container.servicesRepository.deleteNotification(1L)
        assertTrue(delOneNotif is NetworkResult.Success)
        assertEquals(1, storedNotifications.size)
        val delAllNotifs = container.servicesRepository.deleteAllNotifications()
        assertTrue(delAllNotifs is NetworkResult.Success)
        assertTrue(storedNotifications.isEmpty())
    }

    @Test
    fun `handles installations HTML error, detail-before-edit flows, seller ratings, settings fields, and per-user local hide`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)

        // 1. installations.php HTML error returns clean Arabic message without raw HTML tags (200 -> INVALID_SERVER_RESPONSE, 500 -> SERVER_ERROR)
        simulateInstallationsHtmlCode = 200
        val html200Res = container.servicesRepository.createInstallationRequest(
            location = "صنعاء - حدة",
            systemDetails = "5 kW",
            description = "تركيب جديد",
            requestedDate = "",
            engineerId = null,
            phone = "777123456"
        )
        assertTrue("Expected error for HTTP 200 HTML response, got $html200Res", html200Res is NetworkResult.Error)
        val err200 = html200Res as NetworkResult.Error
        assertEquals(NetworkErrorType.INVALID_SERVER_RESPONSE, err200.type)
        assertFalse(err200.arabicMessage.contains("<br"))
        assertFalse(err200.arabicMessage.contains("<b>"))

        simulateInstallationsHtmlCode = 500
        val html500Res = container.servicesRepository.createInstallationRequest(
            location = "صنعاء - حدة",
            systemDetails = "5 kW",
            description = "تركيب جديد",
            requestedDate = "",
            engineerId = null,
            phone = "777123456"
        )
        assertTrue("Expected error for HTTP 500 HTML response, got $html500Res", html500Res is NetworkResult.Error)
        val err500 = html500Res as NetworkResult.Error
        assertEquals(NetworkErrorType.SERVER_ERROR, err500.type)
        assertFalse(err500.arabicMessage.contains("<br"))
        assertFalse(err500.arabicMessage.contains("<b>"))
        simulateInstallationsHtmlCode = null

        // 2. settings.php parses all 12 platform settings fields
        val connRes = container.servicesRepository.testServerConnection()
        assertTrue("Expected settings connection success, got $connRes", connRes is NetworkResult.Success)
        val settings = (connRes as NetworkResult.Success).data!!
        assertEquals("Smart Solar Yemen", settings.siteName)
        assertEquals("support@smartsolar.ye", settings.siteEmail)
        assertEquals("777000111", settings.sitePhone)
        assertEquals("صنعاء - شارع الزبيري", settings.siteAddress)
        assertEquals(true, settings.requireEngineerApproval)
        assertEquals(true, settings.requireVendorApproval)
        assertEquals(false, settings.requireCommercialRegister)
        assertEquals("YER", settings.currency)
        assertEquals("uploads/logo.png", settings.logoUrl)
        assertEquals("uploads/bg.jpg", settings.backgroundUrl)
        assertEquals("uploads/dash.jpg", settings.dashboardBgUrl)
        assertEquals("جميع الحقوق محفوظة لسمارت سولار", settings.footerText)

        // 3. Detail-before-edit for service task (failure propagates Error; success pre-fills) + order detail + update
        storedInstallations.add(
            JSONObject()
                .put("id", 750)
                .put("address", "صنعاء - حدة شارع 14")
                .put("system_capacity", "10 kW")
                .put("roof_type", "هنجر معدني")
                .put("phone", "777444555")
                .put("preferred_date", "2026-12-25")
                .put("notes", "ملاحظات التفصيل")
                .put("status", "pending")
        )
        storedOrders.add(
            JSONObject()
                .put("id", 950)
                .put("order_number", "ORD-950")
                .put("seller_id", 201)
                .put("seller_name", "متجر النخبة للطاقة")
                .put("shipping_address", "صنعاء - التحرير القديم")
                .put("phone", "777888999")
                .put("notes", "التوصيل صباحاً")
                .put("total_amount", 220000.0)
                .put("status", "completed")
                .put("can_rate", true)
                .put("is_rated", false)
        )
        storedOrders.add(
            JSONObject()
                .put("id", 951)
                .put("order_number", "ORD-951")
                .put("seller_id", 201)
                .put("seller_name", "متجر النخبة للطاقة")
                .put("shipping_address", "عدن - خور مكسر")
                .put("phone", "777000222")
                .put("notes", "ملاحظة أصلية")
                .put("total_amount", 95000.0)
                .put("status", "pending")
        )

        val vmStore = androidx.lifecycle.ViewModelStore()
        val clientVm = androidx.lifecycle.ViewModelProvider(
            vmStore,
            ClientViewModel.factory(container)
        )[ClientViewModel::class.java]
        try {
            clientVm.bindClientUser(55L)

            // Detail error propagates instead of blank fallback
            rejectInstallationsDetail = true
            clientVm.loadServiceTaskForEdit(
                ServiceTask(id = 750L, requestNumber = "#750", serviceType = ServiceType.INSTALLATION, location = "", systemDetails = "", description = "")
            )
            var attempts = 0
            while (clientVm.taskDetailForEdit.value is NetworkResult.Loading && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue(clientVm.taskDetailForEdit.value is NetworkResult.Error)
            rejectInstallationsDetail = false

            // Detail success loads full fields
            clientVm.loadServiceTaskForEdit(
                ServiceTask(id = 750L, requestNumber = "#750", serviceType = ServiceType.INSTALLATION, location = "", systemDetails = "", description = "")
            )
            attempts = 0
            while (clientVm.taskDetailForEdit.value is NetworkResult.Loading && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue(clientVm.taskDetailForEdit.value is NetworkResult.Success)
            val detailedTask = (clientVm.taskDetailForEdit.value as NetworkResult.Success).data
            assertEquals("هنجر معدني", detailedTask.roofType)
            assertEquals("2026-12-25", detailedTask.requestedDate)
            assertEquals("ملاحظات التفصيل", detailedTask.description)

            // Order detail + update
            clientVm.loadOrderForEdit(951L)
            attempts = 0
            while (clientVm.orderDetailForEdit.value is NetworkResult.Loading && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue(clientVm.orderDetailForEdit.value is NetworkResult.Success)
            val detailedOrder = (clientVm.orderDetailForEdit.value as NetworkResult.Success).data
            assertEquals("عدن - خور مكسر", detailedOrder.shippingAddress)
            assertEquals("ملاحظة أصلية", detailedOrder.notes)

            clientVm.updateClientOrder(detailedOrder, "عدن - المنصورة", "الاتصال قبل الوصول")
            attempts = 0
            while (clientVm.orderActionState.value == null || clientVm.orderActionState.value is NetworkResult.Loading) {
                if (attempts >= 100) break
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue(clientVm.orderActionState.value is NetworkResult.Success)
            assertTrue(recordedRequests.any { it.contains("orders.php") && it.contains("action=detail") && it.contains("id=951") })

            // 4. Seller ratings: submit rate_seller + fetchSellerRatings
            val completedOrder = Order(
                id = 950L,
                orderNumber = "ORD-950",
                sellerId = 201L,
                sellerName = "متجر النخبة للطاقة",
                totalAmount = 220000.0,
                status = OrderStatus.COMPLETED,
                canRate = true,
                isRated = false,
                createdAt = "",
                items = listOf(OrderItem(productId = 501L, productName = "لوح", sellerId = 201L, sellerName = "متجر النخبة للطاقة", quantity = 2, unitPrice = 110000.0))
            )
            clientVm.submitSellerRating(completedOrder, 5, "بائع ممتاز والتوصيل سريع")
            attempts = 0
            while (clientVm.sellerRatingSubmitState.value == null || clientVm.sellerRatingSubmitState.value is NetworkResult.Loading) {
                if (attempts >= 100) break
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue("Expected seller rating success, got ${clientVm.sellerRatingSubmitState.value}", clientVm.sellerRatingSubmitState.value is NetworkResult.Success)
            val fetchedSellerRatings = container.catalogRepository.fetchSellerRatings(201L)
            assertTrue(fetchedSellerRatings is NetworkResult.Success)
            val sellerSummary = (fetchedSellerRatings as NetworkResult.Success).data
            assertEquals("متجر النخبة للطاقة", sellerSummary.sellerName)
            assertEquals(1, sellerSummary.ratingsCount)
            assertEquals(5.0, sellerSummary.averageRating, 0.01)
            assertEquals("بائع ممتاز والتوصيل سريع", sellerSummary.ratings.first().comment)

            // 5. Per-user local hide persistence without server DELETE
            attempts = 0
            while ((clientVm.ordersState.value is NetworkResult.Loading ||
                    clientVm.notificationsState.value is NetworkResult.Loading) && attempts < 100
            ) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            recordedRequests.clear()
            val cancelledOrder = Order(
                id = 952L,
                orderNumber = "ORD-952",
                totalAmount = 50000.0,
                status = OrderStatus.CANCELLED,
                createdAt = ""
            )
            val cancelledTask = ServiceTask(
                id = 752L,
                requestNumber = "#752",
                serviceType = ServiceType.MAINTENANCE,
                status = TaskStatus.CANCELLED,
                location = "صنعاء",
                systemDetails = "3 kW",
                description = "ملغي"
            )
            clientVm.hideCancelledOrder(cancelledOrder, userId = 55L)
            clientVm.hideCancelledServiceTask(cancelledTask, userId = 55L)
            val expectedOrderKey = SessionPreferencesManager.hiddenOrderKey(952L)
            val expectedTaskKey = SessionPreferencesManager.hiddenServiceKey("maintenance", 752L)
            var user55Hidden = container.sessionPreferences.hiddenCancelledKeysFlow(55L).first()
            attempts = 0
            while ((expectedOrderKey !in user55Hidden || expectedTaskKey !in user55Hidden) && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                user55Hidden = container.sessionPreferences.hiddenCancelledKeysFlow(55L).first()
                attempts++
            }
            val user99Hidden = container.sessionPreferences.hiddenCancelledKeysFlow(99L).first()
            assertTrue(expectedOrderKey in user55Hidden)
            assertTrue(expectedTaskKey in user55Hidden)
            assertTrue(user99Hidden.isEmpty())
            assertTrue(recordedRequests.none { it.contains("orders.php") || it.contains("maintenance.php") })
        } finally {
            vmStore.clear()
        }
    }

    @Test
    fun `recovers valid HTTP 500 JSON on installation maintenance and order creation without duplicate requests`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)
        simulateHttp500WithJsonOnCreate = true
        storedInstallations.clear()
        storedMaintenance.clear()
        storedOrders.clear()
        recordedRequests.clear()

        // 1. Auto-assign installation without image under HTTP 500 + embedded warning/JSON
        val instRes = container.servicesRepository.createInstallationRequest(
            location = "صنعاء - شارع الخمسين",
            systemDetails = "5 kW",
            description = "تركيب مع تعيين تلقائي",
            requestedDate = "2026-12-20",
            engineerId = null,
            phone = "777123456"
        )
        assertTrue("Expected HTTP 500 JSON recovery success for installation, got $instRes", instRes is NetworkResult.Success)
        assertEquals(1, storedInstallations.size)
        assertEquals("awaiting_assignment", (instRes as NetworkResult.Success).data.assignmentStatus)
        assertEquals(1, recordedRequests.count { it.contains("installations.php") })

        // 2. Auto-assign maintenance without image under HTTP 500 + embedded JSON
        val maintRes = container.servicesRepository.createMaintenanceRequest(
            systemDetails = "3 kW",
            issueType = "انخفاض الشحن",
            faultDetails = "البطارية تفصل ليلاً",
            location = "تعز - الحوبان",
            requestedDate = "2026-12-21",
            engineerId = null,
            phone = "777222333"
        )
        assertTrue("Expected HTTP 500 JSON recovery success for maintenance, got $maintRes", maintRes is NetworkResult.Success)
        assertEquals(1, storedMaintenance.size)
        assertEquals(1, recordedRequests.count { it.contains("maintenance.php") })

        // 3. Order creation under HTTP 500 + flat JSON
        val orderRes = container.catalogRepository.createOrder(
            shippingAddress = "عدن - خور مكسر",
            phone = "777444555",
            notes = "التوصيل عصراً",
            cartItems = listOf(
                com.smartsolar.app.domain.model.CartItem(
                    productId = 501L,
                    productName = "لوح 550W",
                    imageUrl = "",
                    unitPrice = 125000.0,
                    quantity = 2,
                    availableStock = 10,
                    vendorId = 201L
                )
            )
        )
        assertTrue("Expected HTTP 500 JSON recovery success for order, got $orderRes", orderRes is NetworkResult.Success)
        assertEquals(1, storedOrders.size)
        assertEquals(1, recordedRequests.count { it.contains("orders.php") })
        simulateHttp500WithJsonOnCreate = false
    }

    @Test
    fun `vendor order status fallbacks handle completed-delivered and cancel-action while blocking backwards transitions`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)
        strictVendorOrderBackend = true
        storedOrders.clear()
        storedOrders.add(
            JSONObject()
                .put("id", 980)
                .put("order_number", "ORD-980")
                .put("shipping_address", "صنعاء")
                .put("total_amount", 100000.0)
                .put("status", "processing")
        )
        storedOrders.add(
            JSONObject()
                .put("id", 981)
                .put("order_number", "ORD-981")
                .put("shipping_address", "تعز")
                .put("total_amount", 75000.0)
                .put("status", "pending")
        )

        val vendorVm = com.smartsolar.app.ui.viewmodel.VendorViewModel(container.catalogRepository)
        vendorVm.loadVendorOrders()
        var attempts = 0
        while (vendorVm.ordersState.value is NetworkResult.Loading && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        val loadedOrders = (vendorVm.ordersState.value as NetworkResult.Success).data
        val processingOrder = loadedOrders.first { it.id == 980L }
        val pendingOrder = loadedOrders.first { it.id == 981L }

        // 1. Backwards transition processing -> pending is blocked locally without hitting server
        recordedRequests.clear()
        vendorVm.updateOrderStatus(processingOrder, OrderStatus.PENDING)
        assertTrue(vendorVm.orderStatusUpdateState.value is NetworkResult.Error)
        assertEquals(NetworkErrorType.VALIDATION_ERROR, (vendorVm.orderStatusUpdateState.value as NetworkResult.Error).type)
        assertTrue(recordedRequests.none { it.contains("orders.php") })
        vendorVm.clearOrderStatusUpdateState()

        // 2. PROCESSING -> COMPLETED succeeds via fallback to delivered when backend rejects "completed"
        vendorVm.updateOrderStatus(processingOrder, OrderStatus.COMPLETED)
        attempts = 0
        while ((vendorVm.orderStatusUpdateState.value == null || vendorVm.orderStatusUpdateState.value is NetworkResult.Loading) && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        assertTrue("Expected COMPLETED/DELIVERED fallback success, got ${vendorVm.orderStatusUpdateState.value}", vendorVm.orderStatusUpdateState.value is NetworkResult.Success)
        val completedMerged = (vendorVm.orderStatusUpdateState.value as NetworkResult.Success).data
        assertEquals(OrderStatus.DELIVERED, completedMerged.status)
        vendorVm.clearOrderStatusUpdateState()

        // 3. Terminal order blocks further updates
        vendorVm.updateOrderStatus(completedMerged, OrderStatus.SHIPPED)
        assertTrue(vendorVm.orderStatusUpdateState.value is NetworkResult.Error)
        vendorVm.clearOrderStatusUpdateState()

        // 4. PENDING -> CANCELLED falls back to action=cancel with default cancellation_reason
        vendorVm.updateOrderStatus(pendingOrder, OrderStatus.CANCELLED)
        attempts = 0
        while ((vendorVm.orderStatusUpdateState.value == null || vendorVm.orderStatusUpdateState.value is NetworkResult.Loading) && attempts < 100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        assertTrue("Expected cancel fallback success, got ${vendorVm.orderStatusUpdateState.value}", vendorVm.orderStatusUpdateState.value is NetworkResult.Success)
        assertEquals(OrderStatus.CANCELLED, (vendorVm.orderStatusUpdateState.value as NetworkResult.Success).data.status)
        strictVendorOrderBackend = false
    }

    @Test
    fun `seller ratings route through seller_ratings php for delivered and multi-seller orders with create fallback`() = runBlocking {
        container.sessionPreferences.saveServerConfig(baseUrl, 15)
        sellerRatingsRequiresCreateAction = true
        storedSellerRatings.clear()
        recordedRequests.clear()

        val vmStore = androidx.lifecycle.ViewModelStore()
        val clientVm = androidx.lifecycle.ViewModelProvider(
            vmStore,
            ClientViewModel.factory(container)
        )[ClientViewModel::class.java]
        try {
            clientVm.bindClientUser(60L)
            val deliveredMultiSeller = Order(
                id = 990L,
                orderNumber = "ORD-990",
                sellerId = 201L,
                sellerName = "متجر النخبة",
                totalAmount = 300000.0,
                status = OrderStatus.DELIVERED,
                canRate = false,
                isRated = false,
                createdAt = "2026-12-10 10:00:00",
                items = listOf(
                    OrderItem(productId = 1L, productName = "لوح 550W", sellerId = 201L, sellerName = "متجر النخبة", quantity = 1, unitPrice = 180000.0),
                    OrderItem(productId = 2L, productName = "بطارية", sellerId = 202L, sellerName = "متجر الطاقة", quantity = 1, unitPrice = 120000.0)
                )
            )

            // Rate first seller (201) -> hits seller_ratings.php with action=create fallback
            clientVm.submitSellerRating(deliveredMultiSeller, 201L, "متجر النخبة", 5, "التزام ممتاز")
            var attempts = 0
            while ((clientVm.sellerRatingSubmitState.value == null || clientVm.sellerRatingSubmitState.value is NetworkResult.Loading) && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue("Expected rating success for seller 201, got ${clientVm.sellerRatingSubmitState.value}", clientVm.sellerRatingSubmitState.value is NetworkResult.Success)
            assertTrue(recordedRequests.any { it.contains("seller_ratings.php") })
            assertTrue(recordedRequests.none { it.contains("/ratings.php") })

            // Duplicate rating of same seller 201 is blocked locally
            clientVm.clearSellerRatingSubmitState()
            clientVm.submitSellerRating(deliveredMultiSeller, 201L, "متجر النخبة", 4, "مكرر")
            assertTrue(clientVm.sellerRatingSubmitState.value is NetworkResult.Error)

            // Second seller (202) in same DELIVERED order remains rateable independently
            clientVm.clearSellerRatingSubmitState()
            clientVm.submitSellerRating(deliveredMultiSeller, 202L, "متجر الطاقة", 4, "جيد جداً")
            attempts = 0
            while ((clientVm.sellerRatingSubmitState.value == null || clientVm.sellerRatingSubmitState.value is NetworkResult.Loading) && attempts < 100) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertTrue("Expected rating success for seller 202, got ${clientVm.sellerRatingSubmitState.value}", clientVm.sellerRatingSubmitState.value is NetworkResult.Success)
            assertEquals(2, storedSellerRatings.size)
        } finally {
            sellerRatingsRequiresCreateAction = false
            vmStore.clear()
        }
    }

    private fun handleApiRequest(exchange: HttpExchange) {
        val rawBody = exchange.requestBody.readBytes().toString(StandardCharsets.UTF_8)
        val path = exchange.requestURI.path
        val query = exchange.requestURI.rawQuery.orEmpty()
        val method = exchange.requestMethod
        recordedRequests.add("$method $path?$query")
        val contentType = exchange.requestHeaders.getFirst("Content-Type").orEmpty()
        val cookieId = parseSessionCookie(exchange.requestHeaders.getFirst("Cookie"))

        val htmlCode = simulateInstallationsHtmlCode
        if (path.endsWith("installations.php") && htmlCode != null) {
            val html = "<br /><b>Fatal error</b>: Unknown error in installations.php"
            val htmlBytes = html.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(htmlCode, htmlBytes.size.toLong())
            exchange.responseBody.use { it.write(htmlBytes) }
            return
        }

        val (statusCode, jsonResponse, newCookieId) = when {
            path.endsWith("auth.php") -> {
                authRequestCount.incrementAndGet()
                handleAuth(query, contentType, rawBody, cookieId)
            }
            path.endsWith("products.php") -> handleProducts(query, contentType, rawBody, cookieId)
            path.endsWith("orders.php") -> handleOrders(method, query, rawBody)
            path.endsWith("engineers.php") -> handleEngineers(method, query, rawBody)
            path.endsWith("installations.php") -> handleInstallations(method, query, contentType, rawBody)
            path.endsWith("maintenance.php") -> handleMaintenance(method, query, contentType, rawBody)
            path.endsWith("solar_designs.php") -> handleSolarDesigns(method, rawBody)
            path.endsWith("product_ratings.php") -> handleProductRatings(method, query, rawBody)
            path.endsWith("seller_ratings.php") -> handleSellerRatings(method, query, rawBody)
            path.endsWith("ratings.php") -> handleRatings(method, query, rawBody)
            path.endsWith("notifications.php") -> handleNotifications(method, rawBody)
            path.endsWith("settings.php") -> handleSettings()
            else -> Triple(404, JSONObject().put("ok", false).put("message", "Not found"), null)
        }

        if (newCookieId != null) {
            exchange.responseHeaders.add("Set-Cookie", "PHPSESSID=$newCookieId; Path=/; HttpOnly")
        }
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        val bytes = jsonResponse.toString().toByteArray(StandardCharsets.UTF_8)
        exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun handleAuth(
        query: String,
        contentType: String,
        rawBody: String,
        cookieId: String?
    ): Triple<Int, JSONObject, String?> {
        val queryAction = Regex("(?:^|&)action=([^&]+)").find(query)?.groupValues?.get(1) ?: ""

        return when {
            queryAction == "me" -> {
                val user = cookieId?.let { sessionsByCookie[it] }
                    ?: return Triple(401, JSONObject().put("ok", false).put("session_expired", true), null)
                Triple(200, JSONObject().put("ok", true).put("data", JSONObject().put("user", user.toJson())), null)
            }
            queryAction == "logout" -> {
                if (cookieId != null) sessionsByCookie.remove(cookieId)
                Triple(200, JSONObject().put("ok", true).put("message", "تم تسجيل الخروج"), null)
            }
            contentType.contains("multipart/form-data", ignoreCase = true) -> {
                val fields = parseMultipartTextFields(contentType, rawBody)
                val action = fields["action"] ?: queryAction
                if (action == "update_profile") {
                    val user = cookieId?.let { sessionsByCookie[it] }
                        ?: return Triple(401, JSONObject().put("ok", false).put("session_expired", true), null)
                    user.name = fields["name"] ?: user.name
                    user.phone = fields["phone"] ?: user.phone
                    user.city = fields["city"] ?: user.city
                    user.address = fields["address"] ?: user.address
                    user.avatar = "uploads/avatar_updated_${user.id}.jpg"
                    return Triple(
                        200,
                        JSONObject().put("ok", true).put("message", "تم التحديث").put("data", JSONObject().put("user", user.toJson())),
                        null
                    )
                }
                val email = fields["email"].orEmpty()
                if (usersByEmail.containsKey(email)) {
                    return Triple(400, JSONObject().put("ok", false).put("message", "البريد الإلكتروني مسجل مسبقاً"), null)
                }
                when (action) {
                    "register_customer" -> {
                        val userId = ++nextUserId
                        val user = FakeUser(
                            id = userId,
                            name = fields["name"] ?: "",
                            email = email,
                            phone = fields["phone"] ?: "",
                            city = fields["city"] ?: "",
                            address = fields["address"] ?: "",
                            password = fields["password"] ?: "",
                            role = "customer",
                            approvalStatus = "approved",
                            avatar = "uploads/avatar_$userId.jpg"
                        )
                        usersByEmail[email] = user
                        Triple(
                            200,
                            JSONObject().put("ok", true).put("message", "تم إنشاء الحساب").put("data", JSONObject().put("user", user.toJson())),
                            null
                        )
                    }
                    "register_engineer" -> {
                        val user = FakeUser(
                            id = ++nextUserId,
                            name = fields["name"] ?: "",
                            email = email,
                            phone = fields["phone"] ?: "",
                            city = fields["city"] ?: "",
                            address = "",
                            password = fields["password"] ?: "",
                            role = "engineer",
                            approvalStatus = "pending",
                            status = fields["status"] ?: "available",
                            age = fields["age"]?.toIntOrNull() ?: 0,
                            qualification = fields["qualification"] ?: "",
                            specialization = fields["specialization"] ?: "",
                            experienceYears = fields["experience_years"]?.toIntOrNull() ?: 0,
                            bio = fields["bio"] ?: "",
                            previousWorks = fields["previous_works"] ?: ""
                        )
                        usersByEmail[email] = user
                        Triple(
                            200,
                            JSONObject()
                                .put("ok", true)
                                .put("requiresApproval", true)
                                .put("message", "تم استلام طلب المهندس وهو قيد المراجعة")
                                .put("data", JSONObject().put("requiresApproval", true).put("user", user.toJson())),
                            null
                        )
                    }
                    "register_seller" -> {
                        val user = FakeUser(
                            id = ++nextUserId,
                            name = fields["name"] ?: "",
                            email = email,
                            phone = fields["phone"] ?: "",
                            city = fields["city"] ?: "",
                            address = fields["address"] ?: "",
                            password = fields["password"] ?: "",
                            role = "seller",
                            approvalStatus = "pending",
                            storeName = fields["store_name"] ?: "",
                            businessType = fields["business_type"] ?: "",
                            storeDescription = fields["store_description"] ?: "",
                            commercialRegister = fields["commercial_register"] ?: ""
                        )
                        usersByEmail[email] = user
                        Triple(
                            200,
                            JSONObject()
                                .put("ok", true)
                                .put("requiresApproval", true)
                                .put("message", "تم استلام طلب البائع وهو قيد المراجعة")
                                .put("data", JSONObject().put("requiresApproval", true).put("user", user.toJson())),
                            null
                        )
                    }
                    else -> Triple(400, JSONObject().put("ok", false).put("message", "الإجراء المطلوب غير مدعوم"), null)
                }
            }
            else -> {
                val body = JSONObject(rawBody.ifBlank { "{}" })
                val effectiveAction = body.optString("action", queryAction)
                when (effectiveAction) {
                    "update_profile" -> {
                        val user = cookieId?.let { sessionsByCookie[it] }
                            ?: return Triple(401, JSONObject().put("ok", false).put("session_expired", true), null)
                        user.name = body.optString("name", user.name)
                        user.phone = body.optString("phone", user.phone)
                        user.city = body.optString("city", user.city)
                        user.address = body.optString("address", user.address)
                        Triple(
                            200,
                            JSONObject().put("ok", true).put("message", "تم التحديث").put("data", JSONObject().put("user", user.toJson())),
                            null
                        )
                    }
                    "register_customer" -> {
                        val email = body.optString("email")
                        if (usersByEmail.containsKey(email)) {
                            return Triple(400, JSONObject().put("ok", false).put("message", "البريد الإلكتروني مسجل مسبقاً"), null)
                        }
                        val user = FakeUser(
                            id = ++nextUserId,
                            name = body.optString("name"),
                            email = email,
                            phone = body.optString("phone"),
                            city = body.optString("city"),
                            address = body.optString("address"),
                            password = body.optString("password"),
                            role = "customer",
                            approvalStatus = "approved"
                        )
                        usersByEmail[email] = user
                        // Simulate PHP saving in users table without returning token -> triggers single auto-login
                        Triple(
                            200,
                            JSONObject().put("ok", true).put("message", "تم إنشاء الحساب").put("data", JSONObject().put("user", user.toJson())),
                            null
                        )
                    }
                    "login" -> {
                        val email = body.optString("email")
                        val password = body.optString("password")
                        val user = usersByEmail[email]
                        if (user == null || user.password != password) {
                            return Triple(400, JSONObject().put("ok", false).put("message", "بيانات الدخول غير صحيحة"), null)
                        }
                        val sid = "sess_${user.id}"
                        sessionsByCookie[sid] = user
                        Triple(
                            200,
                            JSONObject()
                                .put("ok", true)
                                .put("data", JSONObject().put("user", user.toJson())),
                            sid
                        )
                    }
                    else -> Triple(400, JSONObject().put("ok", false).put("message", "الإجراء المطلوب غير مدعوم"), null)
                }
            }
        }
    }

    private fun handleProducts(
        query: String,
        contentType: String,
        rawBody: String,
        cookieId: String?
    ): Triple<Int, JSONObject, String?> {
        val user = cookieId?.let { sessionsByCookie[it] }
        return if (contentType.contains("multipart/form-data", ignoreCase = true)) {
            if (user == null) {
                return Triple(401, JSONObject().put("ok", false).put("session_expired", true), null)
            }
            val fields = parseMultipartTextFields(contentType, rawBody)
            val product = JSONObject()
                .put("id", (++nextProductId).toString())
                .put("vendor_id", user.id.toString())
                .put("seller_id", user.id.toString())
                .put("seller_name", user.name)
                .put("seller_rating_avg", 4.8)
                .put("seller_rating_count", 12)
                .put("name", fields["name"] ?: "")
                .put("description", fields["description"] ?: "")
                .put("category", fields["category"] ?: "")
                .put("price", fields["price"] ?: "0")
                .put("stock", fields["stock"] ?: "0")
                .put("wattage", fields["wattage"] ?: "")
                .put("warranty", fields["warranty"] ?: "")
                .put("status", fields["status"] ?: "available")
                .put("is_featured", "1")
            products.add(product)
            Triple(200, JSONObject().put("ok", true).put("data", product), null)
        } else {
            val mineFlag = Regex("(?:^|&)mine=([^&]+)").find(query)?.groupValues?.get(1)
            val qFilter = Regex("(?:^|&)q=([^&]+)").find(query)?.groupValues?.get(1)
            val arr = JSONArray()
            var matching = products.toList()
            if (mineFlag == "1" && user != null) {
                matching = matching.filter { it.optString("vendor_id") == user.id.toString() }
            }
            if (!qFilter.isNullOrBlank()) {
                val decoded = java.net.URLDecoder.decode(qFilter, "UTF-8")
                matching = matching.filter { it.optString("name").contains(decoded, ignoreCase = true) }
            }
            matching.forEach { arr.put(it) }
            Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        }
    }

    private fun handleOrders(method: String, query: String, rawBody: String): Triple<Int, JSONObject, String?> {
        if (method == "GET") {
            val action = Regex("(?:^|&)action=([^&]+)").find(query)?.groupValues?.get(1).orEmpty()
            val detailId = Regex("(?:^|&)id=([^&]+)").find(query)?.groupValues?.get(1)?.toLongOrNull()
            if (action == "detail" && detailId != null) {
                val existing = storedOrders.firstOrNull { it.optLong("id") == detailId }
                    ?: return Triple(404, JSONObject().put("ok", false).put("message", "الطلب غير موجود"), null)
                return Triple(200, JSONObject().put("ok", true).put("data", existing), null)
            }
            val role = Regex("(?:^|&)role=([^&]+)").find(query)?.groupValues?.get(1).orEmpty()
            val arr = JSONArray()
            if (role == "seller" || role == "customer" || role.isBlank()) {
                storedOrders.forEach { arr.put(it) }
            }
            return Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        }
        val body = JSONObject(rawBody.ifBlank { "{}" })
        val action = body.optString("action")
        val id = body.optLong("id")
        return when (action) {
            "update" -> {
                val existing = storedOrders.firstOrNull { it.optLong("id") == id }
                    ?: return Triple(404, JSONObject().put("ok", false).put("message", "الطلب غير موجود"), null)
                existing.put("shipping_address", body.optString("shipping_address", existing.optString("shipping_address")))
                if (body.has("phone")) {
                    existing.put("phone", body.optString("phone", existing.optString("phone")))
                }
                existing.put("notes", body.optString("notes", existing.optString("notes")))
                Triple(200, JSONObject().put("ok", true).put("message", "تم تحديث الطلب").put("data", existing), null)
            }
            "update_status" -> {
                val existing = storedOrders.firstOrNull { it.optLong("id") == id }
                    ?: return Triple(404, JSONObject().put("ok", false).put("message", "الطلب غير موجود"), null)
                val requestedStatus = body.optString("status", existing.optString("status"))
                if (strictVendorOrderBackend) {
                    if (requestedStatus == "completed") {
                        return Triple(400, JSONObject().put("ok", false).put("message", "حالة الطلب غير مدعومة، استخدم delivered"), null)
                    }
                    if (requestedStatus == "cancelled") {
                        return Triple(400, JSONObject().put("ok", false).put("message", "استخدم إجراء الإلغاء لإلغاء الطلب"), null)
                    }
                }
                existing.put("status", requestedStatus)
                Triple(200, JSONObject().put("ok", true).put("message", "تم تحديث حالة الطلب").put("data", existing), null)
            }
            "archive" -> {
                if (rejectArchiveOnOrders) {
                    Triple(400, JSONObject().put("ok", false).put("message", "الإجراء غير مدعوم"), null)
                } else {
                    storedOrders.removeAll { it.optLong("id") == id }
                    Triple(200, JSONObject().put("ok", true).put("message", "تمت أرشفة الطلب").put("data", true), null)
                }
            }
            "cancel" -> {
                if (strictVendorOrderBackend) {
                    val existing = storedOrders.firstOrNull { it.optLong("id") == id }
                        ?: return Triple(404, JSONObject().put("ok", false).put("message", "الطلب غير موجود"), null)
                    val reason = body.optString("cancellation_reason").ifBlank { body.optString("reason") }
                    if (reason.isBlank()) {
                        return Triple(400, JSONObject().put("ok", false).put("message", "يرجى ذكر سبب الإلغاء"), null)
                    }
                    existing.put("status", "cancelled")
                    Triple(200, JSONObject().put("ok", true).put("message", "تم إلغاء الطلب").put("data", existing), null)
                } else {
                    storedOrders.removeAll { it.optLong("id") == id }
                    Triple(200, JSONObject().put("ok", true).put("message", "تم إلغاء الطلب").put("data", true), null)
                }
            }
            "delete" -> {
                storedOrders.removeAll { it.optLong("id") == id }
                Triple(200, JSONObject().put("ok", true).put("message", "تم حذف الطلب").put("data", true), null)
            }
            else -> {
                val created = JSONObject()
                    .put("id", 999)
                    .put("order_number", "ORD-999")
                    .put("status", "pending")
                    .put("total_amount", 250000.0)
                storedOrders.add(created)
                if (simulateHttp500WithJsonOnCreate) {
                    Triple(500, JSONObject().put("ok", true).put("order_id", 999).put("order_number", "ORD-999").put("status", "pending").put("message", "تم إنشاء الطلب"), null)
                } else {
                    Triple(200, JSONObject().put("ok", true).put("data", created), null)
                }
            }
        }
    }

    private fun handleEngineers(method: String, query: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "GET") {
            val ratingsArr = JSONArray().put(
                JSONObject()
                    .put("id", 1)
                    .put("engineer_id", 10)
                    .put("client_name", "صالح اليماني")
                    .put("request_id", 77)
                    .put("service_type", "installation")
                    .put("stars", 5)
                    .put("comment", "عمل ممتاز")
            )
            val arr = JSONArray().put(
                JSONObject()
                    .put("id", "10")
                    .put("user_id", "101")
                    .put("name", "م. عادل")
                    .put("email", "adel@solar.test")
                    .put("rating_avg", 5.0)
                    .put("rating_count", 1)
                    .put("status", engineerAvailabilityOnServer)
                    .put("ratings", ratingsArr)
            )
            Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        } else {
            val body = JSONObject(rawBody)
            val status = body.optString("status", body.optString("availability", "available"))
            engineerAvailabilityOnServer = status
            Triple(200, JSONObject().put("ok", true).put("data", JSONObject().put("status", status)), null)
        }
    }

    private fun handleInstallations(method: String, query: String, contentType: String, rawBody: String): Triple<Int, JSONObject, String?> {
        if (method != "POST") {
            val action = Regex("(?:^|&)action=([^&]+)").find(query)?.groupValues?.get(1).orEmpty()
            val detailId = Regex("(?:^|&)id=([^&]+)").find(query)?.groupValues?.get(1)?.toLongOrNull()
            if (action == "detail" && detailId != null) {
                if (rejectInstallationsDetail) {
                    return Triple(404, JSONObject().put("ok", false).put("message", "تعذر تحميل تفاصيل طلب التركيب"), null)
                }
                val existing = storedInstallations.firstOrNull { it.optLong("id") == detailId }
                    ?: return Triple(404, JSONObject().put("ok", false).put("message", "طلب التركيب غير موجود"), null)
                return Triple(200, JSONObject().put("ok", true).put("data", existing), null)
            }
            val arr = JSONArray()
            storedInstallations.forEach { arr.put(it) }
            return Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        }
        val fields = if (contentType.contains("multipart/form-data", ignoreCase = true)) {
            parseMultipartTextFields(contentType, rawBody)
        } else {
            null
        }
        val body = if (fields == null) JSONObject(rawBody.ifBlank { "{}" }) else null
        val action = fields?.get("action") ?: body!!.optString("action")
        return when (action) {
            "create" -> {
                val addr = fields?.get("address") ?: body!!.getString("address")
                val cap = fields?.get("system_capacity") ?: body!!.getString("system_capacity")
                val engId = fields?.get("preferred_engineer_id")?.toLongOrNull()
                    ?: fields?.get("engineer_id")?.toLongOrNull()
                    ?: body?.optLong("preferred_engineer_id", 0L)?.takeIf { it > 0L }
                    ?: body?.optLong("engineer_id", 0L)?.takeIf { it > 0L }
                val roofType = fields?.get("roof_type") ?: body?.optString("roof_type").orEmpty()
                val phone = fields?.get("phone") ?: body?.optString("phone").orEmpty()
                val preferredDate = fields?.get("preferred_date") ?: body?.optString("preferred_date").orEmpty()
                val notes = fields?.get("notes") ?: body?.optString("notes").orEmpty()
                val imgUrl = if (fields != null) "uploads/install_img_77.png" else ""
                val autoMode = body?.optBoolean("auto_assign", false) == true || fields?.get("auto_assign") == "1"
                val item = JSONObject()
                    .put("id", 77)
                    .put("address", addr)
                    .put("system_capacity", cap)
                    .put("roof_type", roofType)
                    .put("phone", phone)
                    .put("preferred_date", preferredDate)
                    .put("notes", notes)
                    .put("status", if (autoMode && engId == null) "awaiting_assignment" else "pending")
                    .put("assignment_mode", if (autoMode && engId == null) "auto" else "manual")
                    .put("assignment_status", if (autoMode && engId == null) "awaiting_assignment" else "pending")
                    .put("image_url", imgUrl)
                if (engId != null) item.put("preferred_engineer_id", engId)
                storedInstallations.removeAll { it.optLong("id") == 77L }
                storedInstallations.add(item)
                if (simulateHttp500WithJsonOnCreate) {
                    Triple(500, JSONObject().put("ok", true).put("request_id", 77).put("assignment_status", item.optString("assignment_status")).put("status", item.optString("status")).put("message", "تم إرسال الطلب"), null)
                } else {
                    Triple(200, JSONObject().put("ok", true).put("data", item), null)
                }
            }
            "update" -> {
                if (rejectUpdateOnServices) {
                    return Triple(400, JSONObject().put("ok", false).put("message", "لا يمكن تعديل هذا الطلب بعد الاعتماد"), null)
                }
                val targetId = fields?.get("id")?.toLongOrNull() ?: body!!.optLong("id")
                val addr = fields?.get("address") ?: body!!.optString("address")
                val cap = fields?.get("system_capacity") ?: body!!.optString("system_capacity")
                val roofType = fields?.get("roof_type") ?: body?.optString("roof_type").orEmpty()
                val preferredDate = fields?.get("preferred_date") ?: body?.optString("preferred_date").orEmpty()
                val notes = fields?.get("notes") ?: body?.optString("notes").orEmpty()
                val item = storedInstallations.firstOrNull { it.optLong("id") == targetId } ?: JSONObject().put("id", targetId)
                item.put("address", addr).put("system_capacity", cap)
                if (roofType.isNotBlank()) item.put("roof_type", roofType)
                if (preferredDate.isNotBlank()) item.put("preferred_date", preferredDate)
                if (notes.isNotBlank()) item.put("notes", notes)
                Triple(200, JSONObject().put("ok", true).put("data", item), null)
            }
            "archive", "delete" -> {
                val targetId = body!!.optLong("id")
                storedInstallations.removeAll { it.optLong("id") == targetId }
                Triple(200, JSONObject().put("ok", true).put("data", true), null)
            }
            "update_status" -> {
                val targetId = body!!.optLong("id")
                val st = body.getString("status")
                val notes = body.optString("engineer_notes")
                val item = storedInstallations.firstOrNull { it.optLong("id") == targetId } ?: JSONObject().put("id", targetId)
                item.put("status", st).put("engineer_notes", notes)
                Triple(200, JSONObject().put("ok", true).put("data", item), null)
            }
            else -> {
                assertEquals("accept_task", action)
                val notes = body!!.getString("engineer_notes")
                Triple(
                    200,
                    JSONObject().put("ok", true).put(
                        "data",
                        JSONObject().put("id", body.getLong("id")).put("status", "accepted").put("engineer_notes", notes)
                    ),
                    null
                )
            }
        }
    }

    private fun handleMaintenance(method: String, query: String, contentType: String, rawBody: String): Triple<Int, JSONObject, String?> {
        if (method != "POST") {
            val action = Regex("(?:^|&)action=([^&]+)").find(query)?.groupValues?.get(1).orEmpty()
            val detailId = Regex("(?:^|&)id=([^&]+)").find(query)?.groupValues?.get(1)?.toLongOrNull()
            if (action == "detail" && detailId != null) {
                val existing = storedMaintenance.firstOrNull { it.optLong("id") == detailId }
                    ?: return Triple(404, JSONObject().put("ok", false).put("message", "طلب الصيانة غير موجود"), null)
                return Triple(200, JSONObject().put("ok", true).put("data", existing), null)
            }
            val arr = JSONArray()
            storedMaintenance.forEach { arr.put(it) }
            return Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        }
        val fields = if (contentType.contains("multipart/form-data", ignoreCase = true)) {
            parseMultipartTextFields(contentType, rawBody)
        } else {
            null
        }
        val body = if (fields == null) JSONObject(rawBody.ifBlank { "{}" }) else null
        val action = fields?.get("action") ?: body!!.optString("action", "create")
        return when (action) {
            "update" -> {
                if (rejectUpdateOnServices) {
                    return Triple(400, JSONObject().put("ok", false).put("message", "تعذر تعديل طلب الصيانة"), null)
                }
                val targetId = fields?.get("id")?.toLongOrNull() ?: body!!.optLong("id")
                val addr = fields?.get("address") ?: body!!.optString("address")
                val item = storedMaintenance.firstOrNull { it.optLong("id") == targetId } ?: JSONObject().put("id", targetId)
                item.put("address", addr)
                Triple(200, JSONObject().put("ok", true).put("data", item), null)
            }
            "archive", "delete" -> {
                val targetId = body!!.optLong("id")
                storedMaintenance.removeAll { it.optLong("id") == targetId }
                Triple(200, JSONObject().put("ok", true).put("data", true), null)
            }
            "update_status" -> {
                val targetId = body!!.optLong("id")
                val st = body.getString("status")
                assertEquals("resolved", st)
                val notes = body.optString("engineer_notes")
                val item = storedMaintenance.firstOrNull { it.optLong("id") == targetId } ?: JSONObject().put("id", targetId)
                item.put("status", st).put("engineer_notes", notes)
                Triple(200, JSONObject().put("ok", true).put("data", item), null)
            }
            else -> {
                val title = fields?.get("issue_title") ?: body!!.getString("issue_title")
                val desc = fields?.get("issue_description") ?: body!!.getString("issue_description")
                val addr = fields?.get("address") ?: body!!.getString("address")
                val engId = fields?.get("preferred_engineer_id")?.toLongOrNull()
                    ?: fields?.get("engineer_id")?.toLongOrNull()
                    ?: body?.optLong("preferred_engineer_id", 0L)?.takeIf { it > 0L }
                    ?: body?.optLong("engineer_id", 0L)?.takeIf { it > 0L }
                val imgUrl = if (fields != null) "uploads/maint_img_88.png" else ""
                val item = JSONObject()
                    .put("id", 88)
                    .put("issue_title", title)
                    .put("issue_description", desc)
                    .put("address", addr)
                    .put("image_url", imgUrl)
                if (engId != null) item.put("preferred_engineer_id", engId)
                storedMaintenance.removeAll { it.optLong("id") == 88L }
                storedMaintenance.add(item)
                if (simulateHttp500WithJsonOnCreate) {
                    Triple(500, JSONObject().put("ok", true).put("request_id", 88).put("issue_title", title).put("issue_description", desc).put("address", addr).put("message", "تم إرسال طلب الصيانة"), null)
                } else {
                    Triple(200, JSONObject().put("ok", true).put("data", item), null)
                }
            }
        }
    }

    private fun handleSolarDesigns(method: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "POST") {
            val body = JSONObject(rawBody)
            val action = body.optString("action")
            if (action == "delete") {
                val id = body.optLong("id")
                storedDesigns.removeAll { it.optLong("id") == id }
                return Triple(200, JSONObject().put("ok", true).put("data", true), null)
            }
            val designName = body.optString("design_name").trim()
            if (designName.isEmpty() || !body.has("daily_consumption_kwh")) {
                return Triple(422, JSONObject().put("ok", false).put("message", "يرجى إدخال اسم التصميم وحساب الاستهلاك اليومي."), null)
            }
            val kwh = body.getDouble("daily_consumption_kwh")
            val kw = body.getDouble("recommended_kw")
            val targetId = if (action == "update") body.optLong("id", 15L) else 15L
            val savedJson = JSONObject()
                .put("id", targetId)
                .put("design_name", designName)
                .put("daily_consumption_kwh", kwh)
                .put("recommended_kw", kw)
                .put("panels_count", body.optInt("panels_count"))
                .put("batteries_count", body.optInt("batteries_count"))
                .put("inverter_size_kw", body.optDouble("inverter_size_kw"))
                .put("estimated_cost", body.optDouble("estimated_cost"))
            if (body.has("appliances")) {
                savedJson.put("appliances", body.getJSONArray("appliances"))
            }
            storedDesigns.removeAll { it.optLong("id") == targetId }
            storedDesigns.add(savedJson)
            Triple(
                200,
                JSONObject().put("ok", true).put("data", savedJson),
                null
            )
        } else {
            val arr = JSONArray().put(
                JSONObject().put("id", 15).put("design_name", "منزل صنعاء")
                    .put("daily_consumption_kwh", 10.0).put("recommended_kw", 2.6)
                    .put("panels_count", 5).put("panel_watts", 550)
                    .put("batteries_count", 2).put("inverter_size_kw", 3.0)
            )
            Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        }
    }

    private fun handleSellerRatings(method: String, query: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "GET") {
            val sellerId = Regex("(?:^|&)seller_id=([^&]+)").find(query)?.groupValues?.get(1)?.toLongOrNull()
                ?: return Triple(400, JSONObject().put("ok", false).put("message", "معرف البائع مطلوب"), null)
            val matching = storedSellerRatings.filter { it.optLong("seller_id") == sellerId }
            val arr = JSONArray().apply { matching.forEach { put(it) } }
            val avg = if (matching.isEmpty()) 0.0 else matching.map { it.optInt("stars") }.average()
            Triple(
                200,
                JSONObject()
                    .put("ok", true)
                    .put(
                        "data",
                        JSONObject()
                            .put("seller_id", sellerId)
                            .put("seller_name", "متجر النخبة للطاقة")
                            .put("rating_avg", avg)
                            .put("rating_count", matching.size)
                            .put("ratings", arr)
                    ),
                null
            )
        } else {
            val body = JSONObject(rawBody)
            val action = body.optString("action")
            if (sellerRatingsRequiresCreateAction && action == "rate_seller") {
                return Triple(400, JSONObject().put("ok", false).put("message", "الإجراء غير مدعوم، استخدم action=create"), null)
            }
            if (action != "rate_seller" && action != "create") {
                return Triple(400, JSONObject().put("ok", false).put("message", "إجراء غير مدعوم"), null)
            }
            val sellerId = body.optLong("seller_id")
            val orderId = body.optLong("order_id")
            val stars = body.optInt("stars")
            assertTrue(sellerId > 0L)
            assertTrue(orderId > 0L)
            assertTrue(stars in 1..5)
            val duplicate = storedSellerRatings.any {
                it.optLong("seller_id") == sellerId && it.optLong("order_id") == orderId
            }
            if (duplicate) {
                return Triple(400, JSONObject().put("ok", false).put("message", "تم تقييم هذا البائع لهذا الطلب مسبقاً"), null)
            }
            val review = JSONObject()
                .put("id", storedSellerRatings.size + 1)
                .put("seller_id", sellerId)
                .put("order_id", orderId)
                .put("customer_name", "عميل")
                .put("stars", stars)
                .put("comment", body.optString("comment"))
                .put("created_at", "2026-12-10 12:00:00")
            storedSellerRatings.add(review)
            val matching = storedSellerRatings.filter { it.optLong("seller_id") == sellerId }
            val avg = matching.map { it.optInt("stars") }.average()
            Triple(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("message", "تم حفظ تقييم البائع بنجاح")
                    .put(
                        "data",
                        JSONObject()
                            .put("id", review.getInt("id"))
                            .put("seller_id", sellerId)
                            .put("seller_name", "متجر النخبة للطاقة")
                            .put("order_id", orderId)
                            .put("stars", stars)
                            .put("comment", body.optString("comment"))
                            .put("rating_avg", avg)
                            .put("rating_count", matching.size)
                    ),
                null
            )
        }
    }

    private fun handleRatings(method: String, @Suppress("UNUSED_PARAMETER") query: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "GET") {
            Triple(405, JSONObject().put("ok", false).put("message", "Method GET not allowed"), null)
        } else {
            val body = JSONObject(rawBody)
            assertTrue(body.has("request_id"))
            Triple(200, JSONObject().put("ok", true).put("message", "تم حفظ التقييم"), null)
        }
    }

    private fun handleSettings(): Triple<Int, JSONObject, String?> {
        return Triple(
            200,
            JSONObject()
                .put("ok", true)
                .put(
                    "data",
                    JSONObject()
                        .put("site_name", "Smart Solar Yemen")
                        .put("site_email", "support@smartsolar.ye")
                        .put("site_phone", "777000111")
                        .put("site_address", "صنعاء - شارع الزبيري")
                        .put("require_engineer_approval", 1)
                        .put("require_vendor_approval", 1)
                        .put("require_commercial_register", 0)
                        .put("currency", "YER")
                        .put("logo_url", "uploads/logo.png")
                        .put("background_url", "uploads/bg.jpg")
                        .put("dashboard_bg_url", "uploads/dash.jpg")
                        .put("footer_text", "جميع الحقوق محفوظة لسمارت سولار")
                ),
            null
        )
    }

    private fun handleProductRatings(method: String, query: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "GET") {
            val productId = Regex("(?:^|&)product_id=([^&]+)").find(query)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val matching = storedProductRatings.filter { it.optLong("product_id") == productId }
            val arr = JSONArray().apply { matching.forEach { put(it) } }
            val avg = if (matching.isEmpty()) 0.0 else matching.map { it.optInt("stars") }.average()
            Triple(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("rating_avg", avg)
                    .put("rating_count", matching.size)
                    .put("ratings", arr),
                null
            )
        } else {
            val body = JSONObject(rawBody)
            val productId = body.optLong("product_id")
            val orderId = body.optLong("order_id")
            val stars = body.optInt("stars")
            val item = JSONObject()
                .put("id", storedProductRatings.size + 1)
                .put("product_id", productId)
                .put("order_id", orderId)
                .put("user_id", 101)
                .put("user_name", "عميل تجريبي")
                .put("stars", stars)
                .put("comment", body.optString("comment"))
                .put("created_at", "2026-12-10 12:00:00")
            storedProductRatings.add(item)
            val matching = storedProductRatings.filter { it.optLong("product_id") == productId }
            val avg = matching.map { it.optInt("stars") }.average()
            Triple(
                200,
                JSONObject()
                    .put("ok", true)
                    .put("message", "تم إرسال تقييم المنتج بنجاح")
                    .put("rating_avg", avg)
                    .put("rating_count", matching.size)
                    .put("ratings", JSONArray().apply { matching.forEach { put(it) } }),
                null
            )
        }
    }

    private fun handleNotifications(method: String, rawBody: String): Triple<Int, JSONObject, String?> {
        return if (method == "GET") {
            val arr = JSONArray().apply { storedNotifications.forEach { put(it) } }
            Triple(200, JSONObject().put("ok", true).put("data", arr), null)
        } else {
            val body = JSONObject(rawBody)
            when (body.optString("action")) {
                "mark_read" -> {
                    val id = body.optLong("id")
                    storedNotifications.firstOrNull { it.optLong("id") == id }?.put("is_read", 1)
                    Triple(200, JSONObject().put("ok", true).put("data", true), null)
                }
                "mark_all_read" -> {
                    storedNotifications.forEach { it.put("is_read", 1) }
                    Triple(200, JSONObject().put("ok", true).put("data", true), null)
                }
                "delete" -> {
                    val id = body.optLong("id")
                    storedNotifications.removeAll { it.optLong("id") == id }
                    Triple(200, JSONObject().put("ok", true).put("message", "تم حذف الإشعار").put("data", true), null)
                }
                "delete_all" -> {
                    storedNotifications.clear()
                    Triple(200, JSONObject().put("ok", true).put("message", "تم حذف جميع الإشعارات").put("data", true), null)
                }
                else -> Triple(400, JSONObject().put("ok", false).put("message", "إجراء غير مدعوم"), null)
            }
        }
    }

    private fun parseSessionCookie(cookieHeader: String?): String? {
        if (cookieHeader.isNullOrBlank()) return null
        return Regex("PHPSESSID=([^;\\s]+)").find(cookieHeader)?.groupValues?.get(1)
    }

    private fun parseMultipartTextFields(contentType: String, rawBody: String): Map<String, String> {
        val boundary = Regex("boundary=([^;\\s]+)").find(contentType)?.groupValues?.get(1)?.trim('"')
            ?: return emptyMap()
        val result = mutableMapOf<String, String>()
        val parts = rawBody.split("--$boundary")
        for (part in parts) {
            val nameMatch = Regex("name=\"([^\"]+)\"").find(part) ?: continue
            val fieldName = nameMatch.groupValues[1]
            val headerEnd = part.indexOf("\r\n\r\n")
            if (headerEnd != -1) {
                val value = part.substring(headerEnd + 4).trimEnd('\r', '\n')
                result[fieldName] = value
            }
        }
        return result
    }

    private fun FakeUser.toJson(): JSONObject = JSONObject()
        .put("id", id.toString())
        .put("name", name)
        .put("email", email)
        .put("phone", phone)
        .put("city", city)
        .put("address", address)
        .put("role", role)
        .put("approval_status", approvalStatus)
        .put("status", status)
        .put("avatar", avatar)
        .put("age", age.toString())
        .put("qualification", qualification)
        .put("specialization", specialization)
        .put("experience_years", experienceYears.toString())
        .put("bio", bio)
        .put("previous_works", previousWorks)
        .put("store_name", storeName)
        .put("business_type", businessType)
        .put("store_description", storeDescription)
        .put("commercial_register", commercialRegister)
}
