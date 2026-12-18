package com.smartsolar.app

import com.smartsolar.app.data.remote.ApiBaseResponse
import com.smartsolar.app.data.remote.AuthPayloadDto
import com.smartsolar.app.data.remote.EngineerDto
import com.smartsolar.app.data.remote.EngineersPayloadDto
import com.smartsolar.app.data.remote.NetworkClientFactory
import com.smartsolar.app.data.remote.ProductsPayloadDto
import com.smartsolar.app.domain.model.ApprovalStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.UserRole
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhpApiParsingTest {

    private val moshi = NetworkClientFactory.buildMoshi()

    @Test
    fun `parses auth response for pending engineer approval`() {
        val json = """
            {
              "success": true,
              "message": "تم تسجيل المهندس بنجاح وبانتظار موافقة الإدارة",
              "data": {
                "token": "tok_123",
                "requiresApproval": true,
                "user": {
                  "id": 42,
                  "full_name": "أحمد محمد",
                  "email": "ahmed@solar.test",
                  "role": "engineer",
                  "approval_status": "pending"
                }
              }
            }
        """.trimIndent()

        val type = Types.newParameterizedType(ApiBaseResponse::class.java, AuthPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<AuthPayloadDto>>(type)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertTrue(parsed!!.isOperationSuccess())
        assertEquals(UserRole.ENGINEER, UserRole.fromApi(parsed.data?.user?.role))
        assertEquals(ApprovalStatus.PENDING, ApprovalStatus.fromApi(parsed.data?.user?.approvalStatus))
    }

    @Test
    fun `parses ok boolean and official customer seller engineer field aliases`() {
        val json = """
            {
              "ok": true,
              "message": "تم جلب البيانات",
              "data": {
                "user": {
                  "id": 77,
                  "name": "سالم باحميش",
                  "email": "salem@yemen.test",
                  "role": "customer",
                  "approval_status": "needs_completion",
                  "experience_years": "6",
                  "previous_works": "محطة 50 كيلوواط في عدن",
                  "status": "busy"
                }
              }
            }
        """.trimIndent()

        val type = Types.newParameterizedType(ApiBaseResponse::class.java, AuthPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<AuthPayloadDto>>(type)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertTrue(parsed!!.isOperationSuccess())
        val user = parsed.data?.resolvedUser()
        assertNotNull(user)
        assertEquals("سالم باحميش", user!!.name)
        assertEquals(UserRole.CLIENT, UserRole.fromApi(user.role))
        assertEquals(UserRole.VENDOR, UserRole.fromApi("seller"))
        assertEquals(ApprovalStatus.NEEDS_COMPLETION, ApprovalStatus.fromApi(user.approvalStatus))
        assertTrue(ApprovalStatus.isKnownApprovalValue("needs_completion"))
        assertFalse(ApprovalStatus.isKnownApprovalValue("busy"))
        assertEquals(6, user.experienceYears)
        assertEquals("محطة 50 كيلوواط في عدن", user.previousWorks)
        assertEquals(EngineerAvailability.BUSY, EngineerAvailability.fromApi(user.status))

        val engJson = """
            {
              "ok": true,
              "data": {
                "engineers": [
                  {
                    "id": "9",
                    "name": "م. ياسر الحالمي",
                    "city": "تعز",
                    "experience_years": "11",
                    "previous_works": "منظومات آبار زراعية",
                    "status": "inactive"
                  }
                ]
              }
            }
        """.trimIndent()
        val engType = Types.newParameterizedType(ApiBaseResponse::class.java, EngineersPayloadDto::class.java)
        val engResp = moshi.adapter<ApiBaseResponse<EngineersPayloadDto>>(engType).fromJson(engJson)
        val eng: EngineerDto? = (engResp?.data?.engineers ?: engResp?.data?.items)?.firstOrNull()
        assertNotNull(eng)
        assertEquals("م. ياسر الحالمي", eng!!.name)
        assertEquals(11, eng.experienceYears)
        assertEquals("منظومات آبار زراعية", eng.previousWorks)
        assertEquals(EngineerAvailability.UNAVAILABLE, EngineerAvailability.fromApi(eng.status))
        assertEquals(EngineerAvailability.UNAVAILABLE, EngineerAvailability.fromApi("unavailable"))
    }

    @Test
    fun `parses products list and maps Arabic or English categories`() {
        val json = """
            {
              "success": true,
              "data": {
                "products": [
                  {
                    "id": 10,
                    "vendor_id": 5,
                    "name": "لوح شمسي 550 واط",
                    "category": "solar_panels",
                    "price": 185.5,
                    "stock": 24,
                    "is_featured": true
                  }
                ]
              }
            }
        """.trimIndent()

        val type = Types.newParameterizedType(ApiBaseResponse::class.java, ProductsPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<ProductsPayloadDto>>(type)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        val item = parsed!!.data?.products?.firstOrNull()
        assertNotNull(item)
        assertEquals(ProductCategory.SOLAR_PANELS, ProductCategory.fromApi(item!!.category))
        assertEquals(24, item.stock)
    }

    @Test
    fun `detects session_expired response`() {
        val json = """
            {
              "ok": false,
              "session_expired": true,
              "message": "Session expired"
            }
        """.trimIndent()
        val type = Types.newParameterizedType(ApiBaseResponse::class.java, AuthPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<AuthPayloadDto>>(type)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertFalse(parsed!!.isOperationSuccess())
        assertEquals(true, parsed.sessionExpired)
    }

    @Test(expected = JsonEncodingException::class)
    fun `throws JsonEncodingException on malformed PHP HTML error`() {
        val htmlError = "<br /><b>Fatal error</b>: Uncaught Error in auth.php"
        val type = Types.newParameterizedType(ApiBaseResponse::class.java, AuthPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<AuthPayloadDto>>(type)
        adapter.fromJson(htmlError)
    }

    @Test
    fun `parses PHP stringified integers doubles and 0-1 booleans leniently`() {
        val json = """
            {
              "success": "1",
              "data": {
                "products": [
                  {
                    "id": "10",
                    "vendor_id": "5",
                    "name": "انفرتر هجين 5 كيلو",
                    "category": "inverters",
                    "price": "450.75",
                    "stock": "12",
                    "is_featured": "1"
                  },
                  {
                    "id": "11",
                    "vendor_id": "5",
                    "name": "لوح شمسي 400 واط",
                    "category": "solar_panels",
                    "price": "190",
                    "stock": "0",
                    "is_featured": "0"
                  }
                ]
              }
            }
        """.trimIndent()

        val type = Types.newParameterizedType(ApiBaseResponse::class.java, ProductsPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<ProductsPayloadDto>>(type)
        val parsed = adapter.fromJson(json)

        assertNotNull(parsed)
        assertTrue(parsed!!.isOperationSuccess())
        val item = parsed.data?.products?.firstOrNull()
        assertNotNull(item)
        assertEquals(10L, item!!.id)
        assertEquals(5L, item.vendorId)
        assertEquals(450.75, item.price ?: 0.0, 0.001)
        assertEquals(12, item.stock)
        assertEquals(true, item.isFeatured)
        val second = parsed.data.products.getOrNull(1)
        assertEquals(false, second?.isFeatured)
    }

    @Test
    fun `normalizes UTF-8 BOM and array data wrapper from PHP`() {
        val raw = "\uFEFF" + """
            {
              "success": true,
              "data": [
                {"id": "1", "name": "بطارية ليثيوم", "price": "320.0", "stock": "5"}
              ]
            }
        """.trimIndent()

        val normalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/products.php", raw)
        val type = Types.newParameterizedType(ApiBaseResponse::class.java, ProductsPayloadDto::class.java)
        val adapter = moshi.adapter<ApiBaseResponse<ProductsPayloadDto>>(type)
        val parsed = adapter.fromJson(normalized)

        assertNotNull(parsed)
        assertTrue(parsed!!.isOperationSuccess())
        assertEquals(1, parsed.data?.items?.size)
        assertEquals("بطارية ليثيوم", parsed.data?.items?.firstOrNull()?.name)
    }

    @Test
    fun `extracts Arabic error message and errors map from HTTP 400 JSON`() {
        val body = """{"ok":false,"message":"البريد الإلكتروني مستخدم مسبقاً","errors":{"email":["البريد مسجل"]}}"""
        val extracted = NetworkClientFactory.extractServerErrorDetails(body)
        assertFalse(extracted.sessionExpired)
        assertTrue(extracted.message.contains("البريد الإلكتروني مستخدم مسبقاً"))
        assertTrue(extracted.message.contains("البريد مسجل"))

        val htmlExtracted = NetworkClientFactory.extractServerErrorDetails("<html><body>Bad Request</body></html>")
        assertEquals("", htmlExtracted.message)
    }

    @Test
    fun `yemen locale utils validates Yemeni phones normalizes digits and formats YER`() {
        assertEquals("777123456", YemenLocaleUtils.cleanPhone("٧٧٧ ١٢٣-٤٥٦"))
        assertTrue(YemenLocaleUtils.isValidYemeniPhone("777123456"))
        assertTrue(YemenLocaleUtils.isValidYemeniPhone("+967711222333"))
        assertTrue(YemenLocaleUtils.isValidYemeniPhone("00967733445566"))
        assertTrue(YemenLocaleUtils.isValidYemeniPhone("01234567"))
        assertFalse(YemenLocaleUtils.isValidYemeniPhone("0501234567"))
        assertFalse(YemenLocaleUtils.isValidYemeniPhone("12345"))

        assertEquals("150,000 ر.ي", YemenLocaleUtils.formatYer(150000.0))
        assertTrue(YemenLocaleUtils.YEMEN_GOVERNORATES.contains("صنعاء"))
        assertTrue(YemenLocaleUtils.YEMEN_GOVERNORATES.contains("عدن"))
        assertEquals(21, YemenLocaleUtils.YEMEN_GOVERNORATES.size)
    }

    @Test
    fun `normalizes direct data array payloads for engineers orders installations maintenance solar_designs and notifications`() {
        val engineersRaw = """{"ok":true,"data":[{"id":"3","name":"م. فؤاد","status":"available","certificates":["uploads/cert1.jpg"]}]}"""
        val engNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/engineers.php", engineersRaw)
        val engResp = moshi.adapter<ApiBaseResponse<EngineersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, EngineersPayloadDto::class.java)
        ).fromJson(engNormalized)
        assertEquals(1, engResp?.data?.items?.size)
        assertEquals("available", engResp?.data?.items?.firstOrNull()?.status)
        assertEquals("uploads/cert1.jpg", engResp?.data?.items?.firstOrNull()?.certificates?.firstOrNull())

        val ordersRaw = """{"ok":true,"data":[{"id":"12","order_number":"ORD-12","total_amount":"250000","status":"pending"}]}"""
        val ordNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/orders.php", ordersRaw)
        val ordResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.OrdersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.OrdersPayloadDto::class.java)
        ).fromJson(ordNormalized)
        assertEquals(1, ordResp?.data?.items?.size)
        assertEquals("ORD-12", ordResp?.data?.items?.firstOrNull()?.orderNumber)

        val installRaw = """{"ok":true,"data":[{"id":"5","address":"صنعاء - حدة","system_capacity":"5 kW","engineer_notes":"تم المعاينة","status":"accepted"}]}"""
        val instNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", installRaw)
        val instResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTasksPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTasksPayloadDto::class.java)
        ).fromJson(instNormalized)
        val instItem = instResp?.data?.items?.firstOrNull()
        assertNotNull(instItem)
        assertEquals("صنعاء - حدة", instItem?.address)
        assertEquals("5 kW", instItem?.systemCapacity)
        assertEquals("تم المعاينة", instItem?.engineerNotes)

        val maintRaw = """{"ok":true,"data":[{"id":"8","address":"عدن","issue_title":"توقف الانفرتر","issue_description":"رمز خطأ 09","priority":"high","engineer_notes":"تم الإصلاح","status":"resolved"}]}"""
        val maintNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/maintenance.php", maintRaw)
        val maintResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTasksPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTasksPayloadDto::class.java)
        ).fromJson(maintNormalized)
        val maintItem = maintResp?.data?.items?.firstOrNull()
        assertEquals("توقف الانفرتر", maintItem?.issueTitle)
        assertEquals("رمز خطأ 09", maintItem?.issueDescription)
        assertEquals("high", maintItem?.priority)
        assertEquals("تم الإصلاح", maintItem?.engineerNotes)
        assertEquals(com.smartsolar.app.domain.model.TaskStatus.COMPLETED, com.smartsolar.app.domain.model.TaskStatus.fromApi(maintItem?.status))
        assertEquals(com.smartsolar.app.domain.model.TaskStatus.ACCEPTED, com.smartsolar.app.domain.model.TaskStatus.fromApi("engineer_accepted"))

        val designsRaw = """{"ok":true,"data":[{"id":"4","design_name":"منظومة منزل","total_load_watts":"2400","daily_consumption_kwh":"12.5","recommended_kw":"3.2","panels_count":"6","panel_watts":"550","battery_capacity_wh":"9600","batteries_count":"2","inverter_size_kw":"3.0","estimated_cost":"1500000"}]}"""
        val designsNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/solar_designs.php", designsRaw)
        val designsResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.SolarDesignsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.SolarDesignsPayloadDto::class.java)
        ).fromJson(designsNormalized)
        val designItem = designsResp?.data?.items?.firstOrNull()
        assertEquals("منظومة منزل", designItem?.designName)
        assertEquals(12.5, designItem?.dailyConsumptionKwh ?: 0.0, 0.001)
        assertEquals(3.2, designItem?.recommendedKw ?: 0.0, 0.001)
        assertEquals(6, designItem?.panelsCount)
        assertEquals(2, designItem?.batteriesCount)
        assertEquals(3.0, designItem?.inverterSizeKw ?: 0.0, 0.001)
        assertEquals(1500000.0, designItem?.estimatedCost ?: 0.0, 0.01)

        val notifRaw = """{"ok":true,"data":[{"id":"20","title":"تحديث طلب","message":"تم قبول طلبك","is_read":"0"}]}"""
        val notifNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/notifications.php", notifRaw)
        val notifResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.NotificationsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.NotificationsPayloadDto::class.java)
        ).fromJson(notifNormalized)
        assertEquals(1, notifResp?.data?.items?.size)
        assertEquals(false, notifResp?.data?.items?.firstOrNull()?.isRead)
    }

    @Test
    fun `normalizes scalar data boolean, solar_designs wrapper, requests wrapper, and engineer-image aliases`() {
        val availScalarRaw = """{"ok":true,"message":"تم تحديث الحالة","data":true}"""
        val availNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/engineers.php", availScalarRaw)
        val availResp = moshi.adapter<ApiBaseResponse<EngineerDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, EngineerDto::class.java)
        ).fromJson(availNormalized)
        assertTrue(availResp?.isOperationSuccess() == true)

        val designsWrappedRaw = """{"ok":true,"solar_designs":[{"id":"9","design_name":"تصميم مباشر","daily_consumption_kwh":"6.5","recommended_kw":"1.8","panels_count":"4","panel_watts":"550","battery_capacity_wh":"4800","batteries_count":"1","inverter_size_kw":"2.0"}]}"""
        val designsNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/solar_designs.php", designsWrappedRaw)
        val designsResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.SolarDesignsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.SolarDesignsPayloadDto::class.java)
        ).fromJson(designsNormalized)
        assertEquals(1, designsResp?.data?.solarDesigns?.size)
        assertEquals("تصميم مباشر", designsResp?.data?.solarDesigns?.firstOrNull()?.designName)

        val requestsWrappedRaw = """{"ok":true,"requests":[{"id":"31","preferred_engineer_id":"10","engineer_user_id":"101","address":"تعز","system_capacity":"5 kW","roof_type":"مسطح خرساني","image_url":"uploads/site_31.jpg","status":"pending"}]}"""
        val reqNormalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", requestsWrappedRaw)
        val reqResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTasksPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTasksPayloadDto::class.java)
        ).fromJson(reqNormalized)
        val task = reqResp?.data?.requests?.firstOrNull()
        assertNotNull(task)
        assertEquals(10L, task?.preferredEngineerId)
        assertEquals(101L, task?.engineerUserId)
        assertEquals("مسطح خرساني", task?.roofType)
        assertEquals("uploads/site_31.jpg", task?.imageUrl)
    }

    @Test
    fun `parses seller_id, customer fields, embedded engineer ratings, and ApiBaseResponse Any with scalar data`() {
        val prodJson = """
            {"ok":true,"data":{"products":[{"id":"7","seller_id":"99","seller_name":"أحمد التاجر","store_name":"طاقة المستقبل","name":"لوح 550W","price":"220000","stock":"10"}]}}
        """.trimIndent()
        val prodResp = moshi.adapter<ApiBaseResponse<ProductsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, ProductsPayloadDto::class.java)
        ).fromJson(prodJson)
        val prod = prodResp?.data?.products?.firstOrNull()
        assertNotNull(prod)
        assertEquals(99L, prod?.sellerId)
        assertEquals("أحمد التاجر", prod?.sellerName)

        val orderJson = """
            {"ok":true,"data":{"orders":[{"id":"44","order_number":"ORD-44","user_id":"15","customer_name":"خالد علي","customer_phone":"777888999","total_amount":"300000","seller_total":"180000","status":"processing"}]}}
        """.trimIndent()
        val orderResp = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.OrdersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.OrdersPayloadDto::class.java)
        ).fromJson(orderJson)
        val order = orderResp?.data?.orders?.firstOrNull()
        assertNotNull(order)
        assertEquals(15L, order?.userId)
        assertEquals("خالد علي", order?.customerName)
        assertEquals("777888999", order?.customerPhone)
        assertEquals(180000.0, order?.sellerTotal ?: 0.0, 0.01)

        val engJson = """
            {"ok":true,"data":{"engineers":[{"id":"10","user_id":"101","name":"م. عادل","rating_avg":"4.8","rating_count":"2","portfolio_image_urls":["uploads/p1.jpg"],"certificate_urls":["uploads/c1.jpg"],"ratings":[{"id":"1","engineer_id":"10","client_name":"فهد","stars":"5","comment":"ممتاز"}]}]}}
        """.trimIndent()
        val engResp = moshi.adapter<ApiBaseResponse<EngineersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, EngineersPayloadDto::class.java)
        ).fromJson(engJson)
        val eng = engResp?.data?.engineers?.firstOrNull()
        assertNotNull(eng)
        assertEquals(4.8, eng?.ratingAvg ?: 0.0, 0.01)
        assertEquals(2, eng?.ratingCount)
        assertEquals("uploads/p1.jpg", eng?.portfolioImageUrls?.firstOrNull())
        assertEquals("uploads/c1.jpg", eng?.certificateUrls?.firstOrNull())
        assertEquals("ممتاز", eng?.ratings?.firstOrNull()?.comment)

        val anyAdapter = moshi.adapter<ApiBaseResponse<Any>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, Any::class.java)
        )
        listOf(
            """{"ok":true,"data":true,"message":"تم"}""",
            """{"ok":true,"data":[],"message":"تم"}""",
            """{"ok":true,"data":{},"message":"تم"}""",
            """{"ok":true,"data":null,"message":"تم"}"""
        ).forEach { raw ->
            val normalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", raw)
            val parsedAny = anyAdapter.fromJson(normalized)
            assertTrue("Expected success for $raw", parsedAny?.isOperationSuccess() == true)
        }
    }

    @Test
    fun `maps all five vendor order statuses and normalizes seller_orders and rows wrappers`() {
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.PENDING, com.smartsolar.app.domain.model.OrderStatus.fromApi("pending"))
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.PROCESSING, com.smartsolar.app.domain.model.OrderStatus.fromApi("processing"))
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.SHIPPED, com.smartsolar.app.domain.model.OrderStatus.fromApi("shipped"))
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.DELIVERED, com.smartsolar.app.domain.model.OrderStatus.fromApi("delivered"))
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.COMPLETED, com.smartsolar.app.domain.model.OrderStatus.fromApi("completed"))
        assertEquals(com.smartsolar.app.domain.model.OrderStatus.CANCELLED, com.smartsolar.app.domain.model.OrderStatus.fromApi("cancelled"))

        val sellerOrdersRaw = """{"ok":true,"seller_orders":[{"id":"51","order_number":"ORD-51","customer_name":"سعيد","seller_total":"95000","status":"shipped"}],"total_sales":"95000"}"""
        val normalizedOrders = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/orders.php", sellerOrdersRaw)
        val parsedOrders = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.OrdersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.OrdersPayloadDto::class.java)
        ).fromJson(normalizedOrders)
        assertEquals(1, parsedOrders?.data?.sellerOrders?.size)
        assertEquals("shipped", parsedOrders?.data?.sellerOrders?.firstOrNull()?.status)
        assertEquals(95000.0, parsedOrders?.data?.totalSales ?: 0.0, 0.01)

        val rowsTaskRaw = """{"ok":true,"rows":[{"id":"61","engineer_id":"0","preferred_engineer_id":"10","address":"إب","status":"assigned"}]}"""
        val normalizedTasks = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", rowsTaskRaw)
        val parsedTasks = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTasksPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTasksPayloadDto::class.java)
        ).fromJson(normalizedTasks)
        val taskDto = parsedTasks?.data?.rows?.firstOrNull()
        assertNotNull(taskDto)
        val resolvedEngId = listOfNotNull(taskDto?.engineerId, taskDto?.assignedEngineerId, taskDto?.preferredEngineerId).firstOrNull { it > 0L }
        assertEquals(10L, resolvedEngId)
    }

    @Test
    fun `yemen locale utils formats server datetimes and converts date picker UTC millis safely`() {
        assertEquals("2026/12/03 • 02:35 م", YemenLocaleUtils.formatServerDateTime("2026-12-03 14:35:10"))
        assertEquals("2026/12/03 • 09:05 ص", YemenLocaleUtils.formatServerDateTime("2026-12-03 09:05:00"))
        assertEquals("2026/12/03", YemenLocaleUtils.formatServerDateTime("2026-12-03"))
        assertEquals("2026/12/15", YemenLocaleUtils.formatPreferredDate("٢٠٢٦-١٢-١٥"))

        val millis = YemenLocaleUtils.parseIsoDateToUtcMillis("2026-12-20")
        assertNotNull(millis)
        assertEquals("2026-12-20", YemenLocaleUtils.formatUtcMillisToIsoDate(millis!!))
    }

    @Test
    fun `parses auto_assign awaiting_assignment cancellation metadata and notification event types`() {
        val awaitingJson = """
            {
              "ok": true,
              "data": {
                "request": {
                  "id": "81",
                  "request_number": "INS-81",
                  "status": "awaiting_assignment",
                  "assignment_mode": "auto",
                  "assignment_status": "awaiting_assignment",
                  "auto_assigned": "0",
                  "cancellation_status": "pending",
                  "cancellation_reason": "تأجيل موعد التركيب",
                  "cancellation_requested_at": "2026-12-03 11:00:00",
                  "created_at": "2026-12-03 10:00:00",
                  "status_history": [
                    {"status": "pending", "label": "تم إرسال الطلب", "timestamp": "2026-12-03 10:00:00", "updated_by": "العميل"}
                  ]
                }
              }
            }
        """.trimIndent()

        val normalized = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", awaitingJson)
        val parsed = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTaskDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTaskDto::class.java)
        ).fromJson(normalized)

        val dto = parsed?.data
        assertNotNull(dto)
        assertEquals(81L, dto?.id)
        assertEquals("auto", dto?.assignmentMode)
        assertEquals("awaiting_assignment", dto?.assignmentStatus)
        assertEquals("pending", dto?.cancellationStatus)
        assertEquals("تأجيل موعد التركيب", dto?.cancellationReason)
        assertEquals(1, dto?.statusHistory?.size)

        val notifRaw = """
            {"ok":true,"data":[{"id":"33","title":"تعيين مهندس","message":"تم تعيين م. عادل تلقائياً","type":"service","event_type":"engineer_assigned","reference_type":"installation","reference_id":"81","is_read":"0","created_at":"2026-12-03 10:05:00"}]}
        """.trimIndent()
        val notifNorm = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/notifications.php", notifRaw)
        val notifParsed = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.NotificationsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.NotificationsPayloadDto::class.java)
        ).fromJson(notifNorm)
        val notif = notifParsed?.data?.items?.firstOrNull()
        assertNotNull(notif)
        assertEquals("engineer_assigned", notif?.eventType)
        assertEquals("installation", notif?.referenceType)
        assertEquals(81L, notif?.referenceId)
    }

    @Test
    fun `service task and order tracking builders strictly reflect server progression without faking unreached stages`() {
        val awaitingTask = com.smartsolar.app.domain.model.ServiceTask(
            id = 81L,
            requestNumber = "INS-81",
            serviceType = com.smartsolar.app.domain.model.ServiceType.INSTALLATION,
            status = com.smartsolar.app.domain.model.TaskStatus.AWAITING_ASSIGNMENT,
            assignmentStatus = "awaiting_assignment",
            createdAt = "2026-12-03 10:00:00"
        )
        val serviceSteps = awaitingTask.buildTrackingSteps()
        assertEquals(11, serviceSteps.size)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.COMPLETED, serviceSteps[0].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.WAITING, serviceSteps[1].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, serviceSteps[2].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, serviceSteps[3].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, serviceSteps[10].state)
        assertTrue(awaitingTask.canEditByClient)
        assertTrue(awaitingTask.canRequestCancellation)

        val completedTask = awaitingTask.copy(
            status = com.smartsolar.app.domain.model.TaskStatus.COMPLETED,
            engineerId = 10L,
            engineerName = "م. عادل",
            technicalReport = "تم التركيب والاختبار بنجاح"
        )
        assertFalse(completedTask.canEditByClient)
        assertFalse(completedTask.canRequestCancellation)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.COMPLETED, completedTask.buildTrackingSteps().last().state)

        val confirmedOrder = com.smartsolar.app.domain.model.Order(
            id = 55L,
            orderNumber = "ORD-55",
            totalAmount = 120000.0,
            status = com.smartsolar.app.domain.model.OrderStatus.CONFIRMED,
            createdAt = "2026-12-03 09:00:00",
            reviewedAt = "2026-12-03 09:30:00"
        )
        val orderSteps = confirmedOrder.buildTrackingSteps()
        assertEquals(5, orderSteps.size)
        assertEquals("تم استلام الطلب", orderSteps[0].title)
        assertEquals("تمت مراجعة الطلب", orderSteps[1].title)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.COMPLETED, orderSteps[0].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.CURRENT, orderSteps[1].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, orderSteps[2].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, orderSteps[3].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, orderSteps[4].state)
        assertTrue(confirmedOrder.canRequestCancellation)
        assertFalse(confirmedOrder.canHideFromClientList)
        assertFalse(confirmedOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.DELIVERED).canHideFromClientList)
        assertFalse(confirmedOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.COMPLETED).canHideFromClientList)
        assertTrue(confirmedOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.CANCELLED).canHideFromClientList)

        assertFalse(awaitingTask.canHideFromClientList)
        assertFalse(completedTask.canHideFromClientList)
        assertTrue(awaitingTask.copy(status = com.smartsolar.app.domain.model.TaskStatus.CANCELLED).canHideFromClientList)
    }

    @Test
    fun `parses product ratings summary, product rating fields, and solar design appliances`() {
        val rawRatings = """
            {
              "ok": true,
              "rating_avg": "4.75",
              "rating_count": "2",
              "reviews": [
                {
                  "id": "12",
                  "product_id": "55",
                  "order_id": "901",
                  "user_id": "10",
                  "user_name": "أحمد صالح",
                  "stars": "5",
                  "comment": "لوح ممتاز وكفاءة عالية",
                  "created_at": "2026-12-04 11:20:00"
                }
              ]
            }
        """.trimIndent()
        val normRatings = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/product_ratings.php?product_id=55", rawRatings)
        val parsedRatings = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ProductRatingsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ProductRatingsPayloadDto::class.java)
        ).fromJson(normRatings)
        assertNotNull(parsedRatings?.data)
        assertEquals(4.75, parsedRatings?.data?.ratingAvg ?: 0.0, 0.001)
        assertEquals(2, parsedRatings?.data?.ratingCount)
        assertEquals(1, parsedRatings?.data?.reviews?.size)
        assertEquals(901L, parsedRatings?.data?.reviews?.firstOrNull()?.orderId)
        assertEquals(5, parsedRatings?.data?.reviews?.firstOrNull()?.stars)

        val designJson = """
            {
              "ok": true,
              "data": {
                "solar_design": {
                  "id": "22",
                  "design_name": "منزل تعز",
                  "total_load_watts": "1200",
                  "daily_consumption_kwh": "6.5",
                  "recommended_kw": "1.8",
                  "panels_count": "4",
                  "batteries_count": "2",
                  "inverter_size_kw": "3.0",
                  "estimated_cost": "450000",
                  "appliances": [
                    {"name": "ثلاجة", "watts": "200", "hours": "12", "quantity": "1"}
                  ]
                }
              }
            }
        """.trimIndent()
        val normDesign = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/solar_designs.php", designJson)
        val parsedDesign = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.SolarDesignDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.SolarDesignDto::class.java)
        ).fromJson(normDesign)
        assertEquals(22L, parsedDesign?.data?.id)
        assertEquals(1, parsedDesign?.data?.appliances?.size)
        assertEquals("ثلاجة", parsedDesign?.data?.appliances?.firstOrNull()?.name)
        assertEquals(12.0, parsedDesign?.data?.appliances?.firstOrNull()?.hours ?: 0.0, 0.01)
    }

    @Test
    fun `parses extended products, seller ratings, order rating flags, platform settings, and HTML helpers`() {
        val prodJson = """
            {
              "ok": true,
              "data": {
                "products": [
                  {
                    "id": "18",
                    "seller_id": "52",
                    "seller_name": "مؤسسة الشمس الساطعة",
                    "name": "لوح 600 واط",
                    "category": "solar_panels",
                    "price": "195000",
                    "stock": "10",
                    "wattage": "600W",
                    "warranty": "12 سنة",
                    "status": "unavailable",
                    "seller_rating_avg": "4.6",
                    "seller_rating_count": "14"
                  }
                ]
              }
            }
        """.trimIndent()
        val prodParsed = moshi.adapter<ApiBaseResponse<ProductsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, ProductsPayloadDto::class.java)
        ).fromJson(prodJson)
        val prodDto = prodParsed?.data?.products?.firstOrNull()
        assertNotNull(prodDto)
        assertEquals("600W", prodDto?.wattage)
        assertEquals("12 سنة", prodDto?.warranty)
        assertEquals("unavailable", prodDto?.status)
        assertEquals(4.6, prodDto?.sellerRatingAvg ?: 0.0, 0.01)
        assertEquals(14, prodDto?.sellerRatingCount)

        val sellerRatingsRaw = """
            {
              "ok": true,
              "seller_id": "52",
              "seller_name": "مؤسسة الشمس الساطعة",
              "rating_avg": "4.8",
              "rating_count": "2",
              "ratings": [
                {"id": "1", "seller_id": "52", "order_id": "301", "customer_name": "سالم", "stars": "5", "comment": "شحن سريع", "created_at": "2026-12-10 09:00:00"}
              ]
            }
        """.trimIndent()
        val sellerNorm = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/seller_ratings.php?seller_id=52", sellerRatingsRaw)
        val sellerParsed = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.SellerRatingsPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.SellerRatingsPayloadDto::class.java)
        ).fromJson(sellerNorm)
        assertEquals(52L, sellerParsed?.data?.sellerId)
        assertEquals("مؤسسة الشمس الساطعة", sellerParsed?.data?.sellerName)
        assertEquals(4.8, sellerParsed?.data?.ratingAvg ?: 0.0, 0.01)
        assertEquals(2, sellerParsed?.data?.ratingCount)
        assertEquals("شحن سريع", sellerParsed?.data?.ratings?.firstOrNull()?.comment)

        val orderCompleted = com.smartsolar.app.domain.model.Order(
            id = 301L,
            orderNumber = "ORD-301",
            sellerId = 52L,
            sellerName = "مؤسسة الشمس الساطعة",
            totalAmount = 195000.0,
            status = com.smartsolar.app.domain.model.OrderStatus.COMPLETED,
            canRate = true,
            isRated = false,
            createdAt = "2026-12-09 10:00:00"
        )
        assertTrue(orderCompleted.canRateSeller)
        assertFalse(orderCompleted.isEditableByClient)
        assertFalse(orderCompleted.copy(isRated = true).canRateSeller)
        assertTrue(orderCompleted.status.isFinished)

        val settingsRaw = """
            {
              "ok": true,
              "site_name": "Smart Solar Yemen",
              "site_email": "support@smartsolar.test",
              "site_phone": "777000111",
              "site_address": "صنعاء - شارع الستين",
              "logo_url": "uploads/logo.png",
              "background_url": "uploads/bg.jpg",
              "dashboard_bg_url": "uploads/dash.jpg",
              "footer_text": "منصة الطاقة الشمسية الذكية",
              "currency": "ر.ي"
            }
        """.trimIndent()
        val settingsNorm = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/settings.php", settingsRaw)
        val settingsParsed = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.PlatformSettingsDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.PlatformSettingsDto::class.java)
        ).fromJson(settingsNorm)
        assertEquals("Smart Solar Yemen", settingsParsed?.data?.siteName)
        assertEquals("support@smartsolar.test", settingsParsed?.data?.siteEmail)
        assertEquals("777000111", settingsParsed?.data?.sitePhone)
        assertEquals("صنعاء - شارع الستين", settingsParsed?.data?.siteAddress)
        assertEquals("uploads/logo.png", settingsParsed?.data?.logoUrl)
        assertEquals("منصة الطاقة الشمسية الذكية", settingsParsed?.data?.footerText)

        assertTrue(NetworkClientFactory.looksLikeHtmlPayload("<br /><b>Fatal error</b>: undefined variable"))
        assertFalse(NetworkClientFactory.looksLikeHtmlPayload("""{"ok":true}"""))
        val recovered = NetworkClientFactory.extractTrailingJsonIfValid(
            "<br /><b>Warning</b>: Undefined index in installations.php<br />{\"ok\":true,\"data\":[]}"
        )
        assertEquals("{\"ok\":true,\"data\":[]}", recovered)
    }

    @Test
    fun `recovers flat PHP JSON envelopes on create responses and rejects error or session_expired envelopes`() {
        val flatOrderJson = """{"ok":true,"order_id":"901","order_number":"ORD-901","status":"pending","message":"تم إنشاء الطلب"}"""
        assertTrue(NetworkClientFactory.isJsonSuccessEnvelope(flatOrderJson))
        val normOrder = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/orders.php", flatOrderJson)
        val parsedOrder = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.OrderDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.OrderDto::class.java)
        ).fromJson(normOrder)
        assertTrue(parsedOrder?.isOperationSuccess() == true)
        assertEquals(901L, parsedOrder?.data?.id)
        assertEquals("ORD-901", parsedOrder?.data?.orderNumber)

        val flatInstallJson = """{"success":1,"request_id":"412","request_number":"INS-412","status":"awaiting_assignment","assignment_mode":"auto"}"""
        assertTrue(NetworkClientFactory.isJsonSuccessEnvelope(flatInstallJson))
        val normInstall = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/installations.php", flatInstallJson)
        val parsedInstall = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTaskDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTaskDto::class.java)
        ).fromJson(normInstall)
        assertTrue(parsedInstall?.isOperationSuccess() == true)
        assertEquals(412L, parsedInstall?.data?.id)
        assertEquals("INS-412", parsedInstall?.data?.requestNumber)

        val flatMaintJson = """{"ok":true,"request_id":"512","issue_title":"عطل بطارية","status":"pending"}"""
        val normMaint = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/maintenance.php", flatMaintJson)
        val parsedMaint = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.ServiceTaskDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.ServiceTaskDto::class.java)
        ).fromJson(normMaint)
        assertEquals(512L, parsedMaint?.data?.id)
        assertEquals("عطل بطارية", parsedMaint?.data?.issueTitle)

        assertFalse(NetworkClientFactory.isJsonSuccessEnvelope("""{"ok":false,"message":"فشل"}"""))
        assertFalse(NetworkClientFactory.isJsonSuccessEnvelope("""{"ok":true,"session_expired":true}"""))
        assertFalse(NetworkClientFactory.isJsonSuccessEnvelope("<br /><b>Fatal error</b>: Uncaught Exception"))
    }

    @Test
    fun `enforces vendor order stage transitions and supports delivered and multi-seller ratings`() {
        val processingOrder = com.smartsolar.app.domain.model.Order(
            id = 400L,
            orderNumber = "ORD-400",
            totalAmount = 50000.0,
            status = com.smartsolar.app.domain.model.OrderStatus.PROCESSING,
            createdAt = "2026-12-10 10:00:00"
        )
        assertFalse(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.PENDING))
        assertFalse(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.CONFIRMED))
        assertTrue(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.SHIPPED))
        assertTrue(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.DELIVERED))
        assertTrue(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.COMPLETED))
        assertTrue(processingOrder.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.CANCELLED))
        assertTrue(processingOrder.vendorTransitionBlockedReason(com.smartsolar.app.domain.model.OrderStatus.PENDING).contains("إرجاع"))

        val terminalCompleted = processingOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.COMPLETED)
        assertTrue(terminalCompleted.status.isTerminalForVendor)
        assertFalse(terminalCompleted.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.SHIPPED))
        assertFalse(terminalCompleted.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.CANCELLED))

        val terminalCancelled = processingOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.CANCELLED)
        assertTrue(terminalCancelled.status.isTerminalForVendor)
        assertFalse(terminalCancelled.canVendorTransitionTo(com.smartsolar.app.domain.model.OrderStatus.PROCESSING))

        val deliveredMultiSellerOrder = com.smartsolar.app.domain.model.Order(
            id = 401L,
            orderNumber = "ORD-401",
            sellerId = 10L,
            sellerName = "متجر النور",
            totalAmount = 150000.0,
            status = com.smartsolar.app.domain.model.OrderStatus.DELIVERED,
            canRate = false,
            isRated = false,
            ratedSellerIds = setOf(10L),
            createdAt = "2026-12-10 10:00:00",
            items = listOf(
                com.smartsolar.app.domain.model.OrderItem(
                    productId = 1L,
                    productName = "لوح 550W",
                    sellerId = 10L,
                    sellerName = "متجر النور",
                    quantity = 1,
                    unitPrice = 80000.0
                ),
                com.smartsolar.app.domain.model.OrderItem(
                    productId = 2L,
                    productName = "منظم شحن",
                    sellerId = 20L,
                    sellerName = "مؤسسة الشمس",
                    quantity = 1,
                    unitPrice = 70000.0
                )
            )
        )
        assertTrue(deliveredMultiSellerOrder.canRateSeller)
        val targets = deliveredMultiSellerOrder.sellerTargets()
        assertEquals(2, targets.size)
        assertTrue(targets.first { it.sellerId == 10L }.isRated)
        assertFalse(targets.first { it.sellerId == 20L }.isRated)
        assertFalse(deliveredMultiSellerOrder.canRateSellerFor(10L))
        assertTrue(deliveredMultiSellerOrder.canRateSellerFor(20L))
    }

    @Test
    fun `sanitizes PHP stock errors to hide numeric quantities and derives product availability strictly from stock`() {
        val rawStockError = "Available stock is only 3 items for product #12"
        val sanitized = com.smartsolar.app.data.repository.CatalogRepository.sanitizeStockErrorMessage(rawStockError)
        assertEquals(com.smartsolar.app.data.repository.CatalogRepository.INSUFFICIENT_STOCK_ARABIC_MESSAGE, sanitized)
        assertFalse(sanitized.contains("3"))

        val arabicStockError = "الكمية المتبقية في المخزون 2 فقط"
        assertEquals(
            com.smartsolar.app.data.repository.CatalogRepository.INSUFFICIENT_STOCK_ARABIC_MESSAGE,
            com.smartsolar.app.data.repository.CatalogRepository.sanitizeStockErrorMessage(arabicStockError)
        )

        val unrelatedError = "حدث خطأ في الاتصال بقاعدة البيانات"
        assertEquals(unrelatedError, com.smartsolar.app.data.repository.CatalogRepository.sanitizeStockErrorMessage(unrelatedError))

        val zeroStockProduct = com.smartsolar.app.domain.model.Product(
            id = 1L,
            name = "لوح شمسي",
            category = com.smartsolar.app.domain.model.ProductCategory.SOLAR_PANELS,
            description = "",
            price = 100000.0,
            stock = 0,
            status = "available"
        )
        assertFalse(zeroStockProduct.isAvailable)
        assertTrue(zeroStockProduct.isOutOfStock)

        val stockedProduct = zeroStockProduct.copy(stock = 5, status = "out_of_stock")
        assertTrue(stockedProduct.isAvailable)
        assertFalse(stockedProduct.isOutOfStock)
    }

    @Test
    fun `builds 11-stage service timeline, maps rejected status distinctly, and checks receipt and completion flags`() {
        assertEquals(
            com.smartsolar.app.domain.model.TaskStatus.REJECTED,
            com.smartsolar.app.domain.model.TaskStatus.fromApi("rejected")
        )
        assertEquals(
            com.smartsolar.app.domain.model.TaskStatus.REPORT_SUBMITTED,
            com.smartsolar.app.domain.model.TaskStatus.fromApi("report_submitted")
        )
        assertEquals(
            com.smartsolar.app.domain.model.TaskStatus.AWAITING_ADMIN_APPROVAL,
            com.smartsolar.app.domain.model.TaskStatus.fromApi("awaiting_admin_approval")
        )
        assertEquals(
            com.smartsolar.app.domain.model.TaskStatus.AWAITING_CLIENT_CONFIRMATION,
            com.smartsolar.app.domain.model.TaskStatus.fromApi("awaiting_client_confirmation")
        )

        val task = com.smartsolar.app.domain.model.ServiceTask(
            id = 77L,
            requestNumber = "INS-77",
            serviceType = com.smartsolar.app.domain.model.ServiceType.INSTALLATION,
            engineerId = 10L,
            engineerName = "م. سالم",
            status = com.smartsolar.app.domain.model.TaskStatus.AWAITING_CLIENT_CONFIRMATION,
            createdAt = "2026-12-10 08:00:00",
            reportSubmittedAt = "2026-12-11 12:00:00",
            adminApprovedAt = "2026-12-12 09:00:00"
        )
        val steps = task.buildTrackingSteps()
        assertEquals(11, steps.size)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.COMPLETED, steps[0].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.CURRENT, steps[9].state)
        assertEquals(com.smartsolar.app.domain.model.TrackingStepState.PENDING, steps[10].state)
        assertTrue(task.canConfirmCompletion)

        val shippedOrder = com.smartsolar.app.domain.model.Order(
            id = 500L,
            orderNumber = "ORD-500",
            totalAmount = 75000.0,
            status = com.smartsolar.app.domain.model.OrderStatus.DELIVERED,
            createdAt = "2026-12-10 10:00:00"
        )
        assertTrue(shippedOrder.canConfirmReceipt)
        assertFalse(shippedOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.COMPLETED).canConfirmReceipt)
        assertFalse(shippedOrder.copy(status = com.smartsolar.app.domain.model.OrderStatus.CANCELLED).canConfirmReceipt)
    }

    @Test
    fun `preserves server-driven vendor financials in orders wrapper and normalizes product ratings`() {
        val ordersRaw = """
            {
              "ok": true,
              "orders": [{"id": "88", "order_number": "ORD-88", "total_amount": "100000", "commission_amount": "8000", "commission_rate": "8", "net_amount": "92000", "status": "completed"}],
              "new_orders_count": "2",
              "processing_orders_count": "3",
              "completed_orders_count": "5",
              "total_sales": "500000",
              "gross_profit": "120000",
              "total_commission": "40000",
              "net_dues": "460000",
              "transactions": [{"id": "1", "order_id": "88", "order_number": "ORD-88", "gross_amount": "100000", "commission_amount": "8000", "net_amount": "92000", "status": "settled"}]
            }
        """.trimIndent()
        val normalizedOrders = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/orders.php", ordersRaw)
        val parsedOrders = moshi.adapter<ApiBaseResponse<com.smartsolar.app.data.remote.OrdersPayloadDto>>(
            Types.newParameterizedType(ApiBaseResponse::class.java, com.smartsolar.app.data.remote.OrdersPayloadDto::class.java)
        ).fromJson(normalizedOrders)
        val payload = parsedOrders?.data
        assertNotNull(payload)
        assertEquals(2, payload?.newOrdersCount)
        assertEquals(3, payload?.processingOrdersCount)
        assertEquals(5, payload?.completedOrdersCount)
        assertEquals(120000.0, payload?.grossProfit ?: 0.0, 0.01)
        assertEquals(40000.0, payload?.totalCommission ?: 0.0, 0.01)
        assertEquals(460000.0, payload?.netDues ?: 0.0, 0.01)
        assertEquals(1, payload?.transactions?.size)
        assertEquals(8.0, payload?.orders?.firstOrNull()?.commissionRate ?: 0.0, 0.01)
        assertEquals(92000.0, payload?.orders?.firstOrNull()?.netAmount ?: 0.0, 0.01)

        val flatRatingRaw = """{"ok":true,"product_id":"15","stars":"5","comment":"جودة ممتازة"}"""
        val normRating = NetworkClientFactory.normalizePhpJsonBody("/solar-admin/api/product_ratings.php", flatRatingRaw)
        assertTrue(normRating.contains("\"data\""))
        assertTrue(normRating.contains("\"comment\":\"جودة ممتازة\""))
    }
}
