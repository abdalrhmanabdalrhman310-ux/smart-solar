package com.smartsolar.app.data.remote

/**
 * Central PHP API integration contract aligned with:
 * - MySQL database: solar_platform (users, engineers, products, orders, order_items,
 *   installations, maintenance, solar_designs, settings, notifications, ratings)
 * - PHP API folder: solar-admin/api/
 *
 * All endpoint filenames, official actions, and documentation live here so that any
 * server-side mismatch can be verified or adjusted in one single location.
 */
object PhpEndpointContract {

    const val FILE_BOOTSTRAP = "_bootstrap.php"
    const val FILE_AUTH = "auth.php"
    const val FILE_PRODUCTS = "products.php"
    const val FILE_ORDERS = "orders.php"
    const val FILE_SETTINGS = "settings.php"
    const val FILE_SOLAR_DESIGNS = "solar_designs.php"
    const val FILE_ENGINEERS = "engineers.php"
    const val FILE_INSTALLATIONS = "installations.php"
    const val FILE_MAINTENANCE = "maintenance.php"
    const val FILE_RATINGS = "ratings.php"
    const val FILE_NOTIFICATIONS = "notifications.php"

    // Official confirmed actions for auth.php
    const val ACTION_LOGIN = "login"
    const val ACTION_REGISTER_CUSTOMER = "register_customer"
    const val ACTION_REGISTER_ENGINEER = "register_engineer"
    const val ACTION_REGISTER_SELLER = "register_seller"
    const val ACTION_ME = "me"
    const val ACTION_UPDATE_PROFILE = "update_profile"
    const val ACTION_LOGOUT = "logout"

    // Confirmed service task actions (installations.php & maintenance.php)
    const val ACTION_ACCEPT_TASK = "accept_task"
    const val ACTION_UPDATE_STATUS = "update_status"
    const val ACTION_COMPLETE_TASK = "complete"

    data class EndpointSpec(
        val phpFile: String,
        val mysqlTables: String,
        val supportedMethods: String,
        val purposeArabic: String,
        val actionsSummary: String,
        val fieldsSummary: String,
        val authRequirement: String,
        val expectedResponse: String,
        val expectedErrors: String,
        val isConfirmedBySpec: Boolean,
        val requiresPhpConfirmationNote: String
    )

    val allEndpoints: List<EndpointSpec> = listOf(
        EndpointSpec(
            phpFile = FILE_AUTH,
            mysqlTables = "users, engineers",
            supportedMethods = "GET / POST (JSON & Multipart)",
            purposeArabic = "تسجيل الدخول، إنشاء حساب عميل، طلب انضمام مهندس، طلب انضمام بائع، جلب وتحديث الملف الشخصي، تسجيل الخروج",
            actionsSummary = "login | register_customer | register_engineer | register_seller | me | update_profile | logout",
            fieldsSummary = "العميل: name, email, phone, city, address, password | المهندس: name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificates, password | البائع: name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password",
            authRequirement = "login والتسجيل: مفتوحة | me / update_profile / logout: تتطلب جلسة PHPSESSID أو Token",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {\"user\": {...}, \"token\": \"...\"}}",
            expectedErrors = "400 (بيانات ناقصة/مكررة/إجراء غير مدعوم)، 401 (جلسة منتهية)، 403 (قيد المراجعة/مرفوض/يحتاج استكمال)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "مؤكدة ومطابقة لـ auth.php (بما في ذلك مفتاح رفع الشهادات certificates)."
        ),
        EndpointSpec(
            phpFile = FILE_PRODUCTS,
            mysqlTables = "products",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "عرض المنتجات وتفاصيلها، البحث عبر q، جلب منتجات البائع عبر mine=1، إضافة/تعديل/حذف منتجات البائع",
            actionsSummary = "GET: ?category=&q=&mine=1 | POST: create / update / delete",
            fieldsSummary = "البحث والتصفية: category, q, mine=1 | للمنتج: id, name, description, category, price, stock, image",
            authRequirement = "العرض: متاح للجميع | mine=1 والتعديل والحذف: يتطلب حساب بائع مفعل",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"products\": [...]}}",
            expectedErrors = "400، 401، 403، 404",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة معامل البحث q ومعامل منتجات البائع mine=1 مع PHP."
        ),
        EndpointSpec(
            phpFile = FILE_ORDERS,
            mysqlTables = "orders, order_items, products",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إنشاء طلب شراء من السلة، التحقق من المخزون، عرض طلبات العميل وطلبات البائع",
            actionsSummary = "GET: جلب الطلبات | POST: create",
            fieldsSummary = "shipping_address, phone, notes, items[{product_id, quantity}]",
            authRequirement = "يتطلب تسجيل دخول (عميل للشراء والعرض، أو بائع لطلبات متجره)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"orders\": [...], \"total_sales\": ...}}",
            expectedErrors = "400 (نقص مخزون أو حقول)، 401، 403",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "يدعم التطبيق استجابة القائمة المباشرة في data مع مطابقة حقول الطلب في orders.php."
        ),
        EndpointSpec(
            phpFile = FILE_INSTALLATIONS,
            mysqlTables = "installations",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إرسال طلبات التركيب من العميل، عرض مهام التركيب للمهندس، قبول المهمة (accept_task) وتحديث الحالة والملاحظات (engineer_notes)",
            actionsSummary = "GET: list | POST: create / accept_task / update_status / complete",
            fieldsSummary = "address, system_capacity, description, requested_date, engineer_id, id, status, engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"installations\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة address و system_capacity و accept_task و engineer_notes."
        ),
        EndpointSpec(
            phpFile = FILE_MAINTENANCE,
            mysqlTables = "maintenance",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إرسال طلبات الصيانة، متابعة الأعطال، قبول وتحديث مهام الصيانة للمهندس",
            actionsSummary = "GET: list | POST: create / accept_task / update_status / complete",
            fieldsSummary = "address, system_capacity, issue_title, issue_description, requested_date, engineer_id, id, status, engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"maintenance\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة issue_title و issue_description و address و accept_task و engineer_notes."
        ),
        EndpointSpec(
            phpFile = FILE_SOLAR_DESIGNS,
            mysqlTables = "solar_designs",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "حفظ تصاميم المنظومة الشمسية من الحاسبة واسترجاع التصاميم المحفوظة وعرض تفاصيلها",
            actionsSummary = "GET: list | POST: save",
            fieldsSummary = "title, total_load_watts, daily_consumption_kwh, recommended_kw, panel_count, panel_watts, battery_capacity_wh, battery_count, inverter_watts, assumptions_note",
            authRequirement = "يتطلب تسجيل دخول لحفظ واسترجاع التصاميم من الخادم",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"designs\": [...]}}",
            expectedErrors = "400، 401",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة daily_consumption_kwh و recommended_kw في الحفظ والقراءة."
        ),
        EndpointSpec(
            phpFile = FILE_ENGINEERS,
            mysqlTables = "engineers, users",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "استعراض المهندسين المعتمدين، التصفية عبر available=1، تحديث حالة المهندس عبر الحقل status",
            actionsSummary = "GET: ?available=1 | POST: update_availability",
            fieldsSummary = "status (available/busy/unavailable), experience_years, previous_works, portfolio_images, certificates",
            authRequirement = "العرض: متاح للجميع | تحديث التوفر: يتطلب حساب مهندس معتمد",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"engineers\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة available=1 وحقل التحديث status في engineers.php."
        ),
        EndpointSpec(
            phpFile = FILE_RATINGS,
            mysqlTables = "ratings, engineers, installations, maintenance",
            supportedMethods = "POST (JSON) — GET غير مدعوم حالياً في PHP",
            purposeArabic = "إرسال تقييم العميل للمهندس (POST عبر request_id) مع عرض التقييم العام من بيانات المهندس",
            actionsSummary = "POST: create | (GET ?engineer_id= يحتاج دعماً إضافياً في PHP)",
            fieldsSummary = "engineer_id, request_id, service_type, stars, comment",
            authRequirement = "التقييم: يتطلب حساب عميل مكتمل",
            expectedResponse = "{\"ok\": true, \"message\": \"...\"}",
            expectedErrors = "400، 401، 405 (عند طلب GET غير مدعوم)، 409 (تقييم مكرر)",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تمت مطابقة request_id للإرسال. جلب قائمة التقييمات عبر GET غير مدعوم في ratings.php الحالي؛ يتعامل التطبيق معه بأمان مع توضيح التعديل المقترح على PHP."
        ),
        EndpointSpec(
            phpFile = FILE_NOTIFICATIONS,
            mysqlTables = "notifications",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "جلب إشعارات المستخدم وتعليم الإشعار كمقروء",
            actionsSummary = "GET: list | POST: mark_read",
            fieldsSummary = "id, title, message, type, is_read",
            authRequirement = "يتطلب تسجيل دخول",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"notifications\": [...]}}",
            expectedErrors = "401",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "يدعم التطبيق استجابة القائمة المباشرة في data مع إجراء mark_read."
        ),
        EndpointSpec(
            phpFile = FILE_SETTINGS,
            mysqlTables = "settings",
            supportedMethods = "GET",
            purposeArabic = "جلب إعدادات المنصة العامة وفحص الاتصال بالخادم",
            actionsSummary = "GET",
            fieldsSummary = "site_name, require_engineer_approval, require_vendor_approval, require_commercial_register, currency",
            authRequirement = "مفتوحة لفحص الاتصال",
            expectedResponse = "{\"ok\": true, \"data\": {...}}",
            expectedErrors = "404 / 500",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "يُستخدم للتحقق من الاتصال وقراءة إعدادات المنصة."
        ),
        EndpointSpec(
            phpFile = FILE_BOOTSTRAP,
            mysqlTables = "settings, users",
            supportedMethods = "GET",
            purposeArabic = "تهيئة الجلسة والتحقق البديل من جاهزية الخادم",
            actionsSummary = "GET",
            fieldsSummary = "-",
            authRequirement = "مفتوحة",
            expectedResponse = "HTTP 200 JSON / OK",
            expectedErrors = "404 / 500",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "نقطة فحص بديلة في حال تعذر settings.php."
        )
    )
}
