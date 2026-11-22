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

    // Official confirmed actions for auth.php (Section 7 of system specification)
    const val ACTION_LOGIN = "login"
    const val ACTION_REGISTER_CUSTOMER = "register_customer"
    const val ACTION_REGISTER_ENGINEER = "register_engineer"
    const val ACTION_REGISTER_SELLER = "register_seller"
    const val ACTION_ME = "me"
    const val ACTION_UPDATE_PROFILE = "update_profile"
    const val ACTION_LOGOUT = "logout"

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
            fieldsSummary = "العميل: name, email, phone, city, address, password | المهندس: name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificate_images[], password | البائع: name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password",
            authRequirement = "login والتسجيل: مفتوحة | me / update_profile / logout: تتطلب جلسة PHPSESSID أو Token",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {\"user\": {...}, \"token\": \"...\"}}",
            expectedErrors = "400 (بيانات ناقصة/مكررة/إجراء غير مدعوم)، 401 (جلسة منتهية)، 403 (قيد المراجعة/مرفوض/يحتاج استكمال)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "مؤكدة ومطابقة لمواصفات auth.php المعتمدة (ok/message/data + actions الرسمية السبعة)."
        ),
        EndpointSpec(
            phpFile = FILE_PRODUCTS,
            mysqlTables = "products",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "عرض المنتجات وتفاصيلها، تصفية حسب التصنيف أو البحث، إضافة/تعديل/حذف منتجات البائع",
            actionsSummary = "GET: جلب القائمة | POST: create / update / delete",
            fieldsSummary = "category, search, vendor_id | للمنتج: id, name, description, category, price, stock, image",
            authRequirement = "العرض: متاح للجميع (حتى بدون تسجيل دخول) | التعديل والحذف: يتطلب حساب بائع مفعل",
            expectedResponse = "{\"ok\": true, \"data\": {\"products\": [...]}}",
            expectedErrors = "400، 401، 403، 404",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة أسماء action ومعاملات التصفية (category, search, vendor_id) وعمليات CRUD في products.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_ORDERS,
            mysqlTables = "orders, order_items, products",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إنشاء طلب شراء من السلة، التحقق من المخزون، عرض طلبات العميل وطلبات البائع",
            actionsSummary = "GET: جلب الطلبات | POST: create",
            fieldsSummary = "shipping_address, phone, notes, items[{product_id, quantity}]",
            authRequirement = "يتطلب تسجيل دخول (عميل للشراء والعرض، أو بائع لطلبات متجره)",
            expectedResponse = "{\"ok\": true, \"data\": {\"orders\": [...], \"total_sales\": ...}}",
            expectedErrors = "400 (نقص مخزون أو حقول)، 401، 403",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة بنية مصفوفة items وأسماء حقول الطلب وحالته في orders.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_INSTALLATIONS,
            mysqlTables = "installations",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إرسال طلبات التركيب من العميل، عرض مهام التركيب للمهندس، قبول المهمة وتحديث الحالة والتقرير الفني",
            actionsSummary = "GET: list | POST: create / accept / update_status / complete",
            fieldsSummary = "location, system_details, description, requested_date, engineer_id, id, status, technical_report",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": {\"installations\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة أسماء الإجراءات (create / accept / update_status / complete) في installations.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_MAINTENANCE,
            mysqlTables = "maintenance",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إرسال طلبات الصيانة، متابعة الأعطال، قبول وتحديث مهام الصيانة للمهندس",
            actionsSummary = "GET: list | POST: create / accept / update_status / complete",
            fieldsSummary = "system_details, issue_type, fault_details, location, requested_date, engineer_id, id, status, technical_report",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": {\"maintenance\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة أسماء حقول العطل وإجراءات المهندس في maintenance.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_SOLAR_DESIGNS,
            mysqlTables = "solar_designs",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "حفظ تصاميم المنظومة الشمسية من الحاسبة وعرض التصاميم المحفوظة",
            actionsSummary = "GET: list | POST: save",
            fieldsSummary = "title, total_load_watts, daily_kwh, system_kwp, panel_count, panel_watts, battery_capacity_wh, battery_count, inverter_watts, assumptions_note",
            authRequirement = "يتطلب تسجيل دخول لحفظ التصميم على الخادم",
            expectedResponse = "{\"ok\": true, \"data\": {\"designs\": [...]}}",
            expectedErrors = "400، 401",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة أسماء الأعمدة في جدول solar_designs وملف solar_designs.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_ENGINEERS,
            mysqlTables = "engineers, users",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "استعراض المهندسين المعتمدين، التصفية حسب التوفر، تحديث حالة المهندس (متاح/مشغول/غير متاح)",
            actionsSummary = "GET: جلب القائمة | POST: update_availability",
            fieldsSummary = "availability / status, experience_years, previous_works, portfolio_images, certificate_images",
            authRequirement = "العرض: متاح للجميع | تحديث التوفر: يتطلب حساب مهندس معتمد",
            expectedResponse = "{\"ok\": true, \"data\": {\"engineers\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة أسماء حقول الشهادات والصور وإجراء تحديث الحالة في engineers.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_RATINGS,
            mysqlTables = "ratings, engineers, installations, maintenance",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "عرض تقييمات المهندس وإرسال تقييم العميل (1-5 نجوم + تعليق)",
            actionsSummary = "GET: ?engineer_id= | POST: create",
            fieldsSummary = "engineer_id, service_id, service_type, stars, comment",
            authRequirement = "العرض: متاح للجميع | التقييم: يتطلب حساب عميل",
            expectedResponse = "{\"ok\": true, \"data\": {\"ratings\": [...]}}",
            expectedErrors = "400، 401، 409 (تقييم مكرر)",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة ربط التقييم برقم الخدمة (service_id, service_type) في ratings.php الفعلي."
        ),
        EndpointSpec(
            phpFile = FILE_NOTIFICATIONS,
            mysqlTables = "notifications",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "جلب إشعارات المستخدم وتعليم الإشعار كمقروء",
            actionsSummary = "GET: list | POST: mark_read",
            fieldsSummary = "id, title, message, type, is_read",
            authRequirement = "يتطلب تسجيل دخول",
            expectedResponse = "{\"ok\": true, \"data\": {\"notifications\": [...]}}",
            expectedErrors = "401",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "تحتاج لمطابقة إجراء تعليم الإشعار كمقروء (mark_read) في notifications.php الفعلي."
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
            requiresPhpConfirmationNote = "تحتاج لمطابقة مفاتيح الإعدادات في settings.php الفعلي."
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
            requiresPhpConfirmationNote = "تحقق من أن _bootstrap.php يُرجع استجابة مناسبة أو استخدم settings.php لاختبار الاتصال."
        )
    )
}
