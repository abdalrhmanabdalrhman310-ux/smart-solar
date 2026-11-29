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

    // Confirmed service & resource actions
    const val ACTION_ACCEPT_TASK = "accept_task"
    const val ACTION_UPDATE_STATUS = "update_status"
    const val ACTION_COMPLETE_TASK = "complete"
    const val ACTION_UPDATE = "update"
    const val ACTION_DELETE = "delete"
    const val ACTION_CANCEL = "cancel"
    const val ACTION_MARK_ALL_READ = "mark_all_read"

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
            purposeArabic = "تسجيل الدخول، إنشاء حساب عميل (مع صورة اختيارية)، طلب انضمام مهندس، طلب انضمام بائع، جلب وتحديث الملف الشخصي، تسجيل الخروج",
            actionsSummary = "login | register_customer | register_engineer | register_seller | me | update_profile | logout",
            fieldsSummary = "العميل: name, email, phone, city, address, password, avatar? | المهندس: name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificates, password | البائع: name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password",
            authRequirement = "login والتسجيل: مفتوحة | me / update_profile / logout: تتطلب جلسة PHPSESSID أو Token",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {\"user\": {...}, \"token\": \"...\"}}",
            expectedErrors = "400 (بيانات ناقصة/مكررة/إجراء غير مدعوم)، 401 (جلسة منتهية)، 403 (قيد المراجعة/مرفوض/يحتاج استكمال)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "مؤكدة ومطابقة لـ auth.php (بما في ذلك مفتاح رفع الشهادات certificates والصورة الشخصية للعميل)."
        ),
        EndpointSpec(
            phpFile = FILE_PRODUCTS,
            mysqlTables = "products",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "عرض المنتجات وتفاصيلها، البحث عبر q، جلب منتجات البائع عبر mine=1، إضافة/تعديل/حذف منتجات البائع",
            actionsSummary = "GET: ?category=&q=&mine=1 | POST: create / update / delete",
            fieldsSummary = "البحث والتصفية: category, q, mine=1 | الاستجابة: seller_id, seller_name, store_name | للمنتج: id, name, description, category, price, stock, image",
            authRequirement = "العرض: متاح للجميع | mine=1 والتعديل والحذف: يتطلب حساب بائع مفعل",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"products\": [...]}}",
            expectedErrors = "400، 401، 403، 404",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة معامل البحث q ومعامل منتجات البائع mine=1 وحقول seller_id/seller_name/store_name مع PHP."
        ),
        EndpointSpec(
            phpFile = FILE_ORDERS,
            mysqlTables = "orders, order_items, products",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إنشاء طلب شراء من السلة، التحقق من المخزون، عرض وتعديل وحذف طلبات العميل وطلبات البائع",
            actionsSummary = "GET: جلب الطلبات | POST: create / update / delete",
            fieldsSummary = "shipping_address, phone, notes, items[{product_id, quantity}] | الاستجابة: user_id, customer_name, customer_phone, seller_total",
            authRequirement = "يتطلب تسجيل دخول (عميل للشراء والعرض والتعديل/الحذف، أو بائع لطلبات متجره)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"orders\": [...], \"total_sales\": ...}}",
            expectedErrors = "400 (نقص مخزون أو حقول)، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يدعم التطبيق استجابة orders.php مع حقول customer_name و customer_phone و seller_total وتعديل/حذف الطلبات المعلقة."
        ),
        EndpointSpec(
            phpFile = FILE_INSTALLATIONS,
            mysqlTables = "installations",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "إرسال وتعديل وحذف طلبات التركيب مع صورة موقع اختيارية، عرض مهام التركيب للمهندس (بما فيها preferred_engineer_id)، قبول المهمة وتحديث الحالة",
            actionsSummary = "GET: list | POST: create / update / delete / accept_task / update_status / complete",
            fieldsSummary = "system_capacity, roof_type, address, phone, preferred_date, notes, preferred_engineer_id, image?, id, status, engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"installations\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة system_capacity و roof_type و phone و preferred_date و preferred_engineer_id و accept_task و engineer_notes."
        ),
        EndpointSpec(
            phpFile = FILE_MAINTENANCE,
            mysqlTables = "maintenance",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "إرسال وتعديل وحذف طلبات الصيانة مع صورة عطل اختيارية، قبول وتحديث مهام الصيانة للمهندس وحلها (resolved)",
            actionsSummary = "GET: list | POST: create / update / delete / accept_task / update_status / complete",
            fieldsSummary = "issue_title, issue_description, address, phone, priority, preferred_engineer_id, image?, id, status (pending/assigned/in_progress/resolved/cancelled), engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"maintenance\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة issue_title و issue_description و address و phone و priority و preferred_engineer_id وحالة resolved."
        ),
        EndpointSpec(
            phpFile = FILE_SOLAR_DESIGNS,
            mysqlTables = "solar_designs",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "حفظ تصاميم المنظومة الشمسية من الحاسبة واسترجاع التصاميم المحفوظة وعرض تفاصيلها",
            actionsSummary = "GET: list | POST: save",
            fieldsSummary = "design_name, daily_consumption_kwh, recommended_kw, panels_count, batteries_count, inverter_size_kw, estimated_cost, appliances, notes, created_at",
            authRequirement = "يتطلب تسجيل دخول لحفظ واسترجاع التصاميم من الخادم",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"designs\": [...]}}",
            expectedErrors = "400، 401",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة design_name و inverter_size_kw و panels_count و batteries_count و estimated_cost في الحفظ والقراءة."
        ),
        EndpointSpec(
            phpFile = FILE_ENGINEERS,
            mysqlTables = "engineers, users",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "استعراض المهندسين المعتمدين وتقييماتهم، التصفية عبر available=1، تحديث حالة المهندس عبر الحقل status (available/inactive)",
            actionsSummary = "GET: ?available=1 | POST: update_availability",
            fieldsSummary = "status (available/inactive), rating_avg, rating_count, portfolio_image_urls, certificate_urls, ratings[]",
            authRequirement = "العرض: متاح للجميع | تحديث التوفر: يتطلب حساب مهندس معتمد",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"engineers\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة available=1 وحقل التحديث status (available/inactive) والتقييمات المضمنة داخل engineers.php."
        ),
        EndpointSpec(
            phpFile = FILE_RATINGS,
            mysqlTables = "ratings, engineers, installations, maintenance",
            supportedMethods = "POST (JSON)",
            purposeArabic = "إرسال تقييم العميل للمهندس (POST عبر request_id و service_type) وتُقرأ قائمة التقييمات من engineers.php",
            actionsSummary = "POST: create",
            fieldsSummary = "engineer_id, request_id, service_type, stars, comment | الاستجابة: rating_avg, rating_count",
            authRequirement = "التقييم: يتطلب حساب عميل مكتمل/محلول الطلب",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {\"rating_avg\": ..., \"rating_count\": ...}}",
            expectedErrors = "400، 401، 409 (تقييم مكرر)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "ratings.php مخصص لإرسال التقييمات (POST فقط) وتُجلب المراجعات من حقل ratings في engineers.php."
        ),
        EndpointSpec(
            phpFile = FILE_NOTIFICATIONS,
            mysqlTables = "notifications",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "جلب إشعارات المستخدم وتعليم الإشعار أو جميع الإشعارات كمقروءة",
            actionsSummary = "GET: list | POST: mark_read / mark_all_read",
            fieldsSummary = "id, title, message, type, is_read",
            authRequirement = "يتطلب تسجيل دخول",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"notifications\": [...]}}",
            expectedErrors = "401",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يدعم التطبيق استجابة القائمة المباشرة في data مع إجراء mark_read و mark_all_read."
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
