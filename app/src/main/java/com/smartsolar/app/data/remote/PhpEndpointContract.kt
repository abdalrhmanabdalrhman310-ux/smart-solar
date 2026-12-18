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
    const val FILE_SELLER_RATINGS = "seller_ratings.php"
    const val FILE_PRODUCT_RATINGS = "product_ratings.php"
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
    const val ACTION_DETAIL = "detail"
    const val ACTION_ARCHIVE = "archive"
    const val ACTION_DELETE = "delete"
    const val ACTION_DELETE_ALL = "delete_all"
    const val ACTION_CANCEL = "cancel"
    const val ACTION_REQUEST_CANCEL = "request_cancel"
    const val ACTION_MARK_ALL_READ = "mark_all_read"
    const val ACTION_RATE_SELLER = "rate_seller"
    const val ACTION_CONFIRM_RECEIPT = "confirm_receipt"
    const val ACTION_CONFIRM_COMPLETION = "confirm_completion"
    const val ACTION_REJECT_TASK = "reject_task"
    const val ACTION_SUBMIT_REPORT = "submit_report"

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
            fieldsSummary = "البحث والتصفية: category, q, mine=1 | الاستجابة: seller_id, seller_name, store_name, seller_rating_avg, seller_rating_count | للمنتج: id, name, description, category, price, stock, wattage, warranty, status, image, rating_avg, rating_count",
            authRequirement = "العرض: متاح للجميع | mine=1 والتعديل والحذف: يتطلب حساب بائع مفعل",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"products\": [...]}}",
            expectedErrors = "400، 401، 403، 404",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة معامل البحث q ومعامل منتجات البائع mine=1 وحقول المنتج والبائع وتقييمات البائع مع PHP."
        ),
        EndpointSpec(
            phpFile = FILE_ORDERS,
            mysqlTables = "orders, order_items, products",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "إنشاء طلب شراء من السلة، التحقق من المخزون، جلب التفاصيل، متابعة المراحل، التعديل في pending، طلب الإلغاء، ومتابعة حالة التقييم",
            actionsSummary = "GET: list / ?action=detail&id= | POST: create / update / update_status / request_cancel",
            fieldsSummary = "shipping_address, phone, notes, items[{product_id, quantity}], cancellation_reason | الاستجابة: user_id, seller_id, seller_name, customer_name, customer_phone, seller_total, can_rate, is_rated, status_history[], cancellation_status",
            authRequirement = "يتطلب تسجيل دخول (عميل للشراء والمتابعة وطلب الإلغاء، أو بائع لطلبات متجره)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"orders\": [...], \"total_sales\": ...}}",
            expectedErrors = "400 (نقص مخزون أو حقول)، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "الطلبات الملغاة تُخفى محلياً في قائمة العميل دون حذف السجل الإداري من قاعدة البيانات، والتعديل يتم عبر shipping_address و notes في حالة pending."
        ),
        EndpointSpec(
            phpFile = FILE_INSTALLATIONS,
            mysqlTables = "installations",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "إرسال وتعديل وطلب إلغاء وأرشفة طلبات التركيب، التعيين التلقائي العادل أو اختيار مهندس، متابعة 6 مراحل بالوقت والتاريخ، وقبول/تحديث المهمة للمهندس",
            actionsSummary = "GET: list / detail | POST: create / update / request_cancel / archive / delete / accept_task / update_status",
            fieldsSummary = "system_capacity, roof_type, address, phone, preferred_date, notes, preferred_engineer_id, auto_assign, assignment_mode, cancellation_reason | الاستجابة: assignment_status, status_history[], cancellation_status, engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"installations\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يدعم التعيين التلقائي والتعديل المباشر وطلب الإلغاء وأرشفة الطلبات المنتهية فقط."
        ),
        EndpointSpec(
            phpFile = FILE_MAINTENANCE,
            mysqlTables = "maintenance",
            supportedMethods = "GET / POST (JSON / Multipart)",
            purposeArabic = "إرسال وتعديل وطلب إلغاء وأرشفة طلبات الصيانة، التعيين التلقائي العادل أو اختيار مهندس، متابعة 6 مراحل، وقبول وحل المهمة (resolved)",
            actionsSummary = "GET: list / detail | POST: create / update / request_cancel / archive / delete / accept_task / update_status",
            fieldsSummary = "issue_title, issue_description, address, phone, preferred_date, priority, preferred_engineer_id, auto_assign, assignment_mode, cancellation_reason | الاستجابة: assignment_status, status_history[], cancellation_status, engineer_notes",
            authRequirement = "يتطلب تسجيل دخول (عميل أو مهندس معتمد)",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"maintenance\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يدعم التعيين التلقائي وطلب الإلغاء بموافقة المدير والتعديل المباشر وأرشفة الطلبات المنتهية فقط."
        ),
        EndpointSpec(
            phpFile = FILE_SOLAR_DESIGNS,
            mysqlTables = "solar_designs",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "حفظ وتعديل وحذف واسترجاع تصاميم المنظومة الشمسية مع قائمة الأجهزة المحفوظة",
            actionsSummary = "GET: list | POST: save / update / delete",
            fieldsSummary = "id, design_name, total_load_watts, daily_consumption_kwh, recommended_kw, panels_count, batteries_count, inverter_size_kw, estimated_cost, appliances[], notes, created_at",
            authRequirement = "يتطلب تسجيل دخول لحفظ واسترجاع وتعديل التصاميم من الخادم",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"designs\": [...]}}",
            expectedErrors = "400، 401",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يتطلب دعم action=update وحقل appliances في solar_designs.php لإعادة فتح وتعديل التصميم بدقة."
        ),
        EndpointSpec(
            phpFile = FILE_ENGINEERS,
            mysqlTables = "engineers, users",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "استعراض المهندسين المعتمدين وتقييماتهم وعدد مهامهم النشطة، التصفية عبر available=1، تحديث حالة المهندس عبر الحقل status (available/inactive)",
            actionsSummary = "GET: ?available=1 | POST: update_availability",
            fieldsSummary = "status (available/inactive), active_tasks_count, last_assigned_at, rating_avg, rating_count, portfolio_image_urls, certificate_urls, ratings[]",
            authRequirement = "العرض: متاح للجميع | تحديث التوفر: يتطلب حساب مهندس معتمد",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"engineers\": [...]}}",
            expectedErrors = "400، 401، 403",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "تمت مطابقة available=1 وحقل active_tasks_count وحالة التوفر (available/inactive) والتقييمات المضمنة داخل engineers.php."
        ),
        EndpointSpec(
            phpFile = FILE_RATINGS,
            mysqlTables = "ratings, engineers, users, installations, maintenance",
            supportedMethods = "POST (JSON)",
            purposeArabic = "إرسال تقييمات المهندسين بعد اكتمال طلبات التركيب أو الصيانة (مع جلب تقييمات المهندس عبر engineers.php)",
            actionsSummary = "POST: create (للمهندس)",
            fieldsSummary = "engineer_id, request_id, service_type, stars, comment",
            authRequirement = "يتطلب حساب عميل مكتمل الطلب",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {...}}",
            expectedErrors = "400، 401، 403، 409 (تقييم مكرر)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "مخصص لتقييم المهندسين عبر request_id و service_type."
        ),
        EndpointSpec(
            phpFile = FILE_SELLER_RATINGS,
            mysqlTables = "seller_ratings, users, orders",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "عرض وإرسال تقييمات البائعين المرتبطة بطلبات الشراء المسلمة أو المكتملة",
            actionsSummary = "GET: ?seller_id=ID | POST: action=rate_seller أو create",
            fieldsSummary = "seller_id, order_id, stars (1..5), comment | الاستجابة: seller_id, seller_name, rating_avg, rating_count, ratings[]",
            authRequirement = "العرض: متاح للجميع | الإرسال: يتطلب حساب عميل بطلب مسلم أو مكتمل",
            expectedResponse = "{\"ok\": true, \"message\": \"...\", \"data\": {\"rating_avg\": ..., \"rating_count\": ..., \"ratings\": [...]}}",
            expectedErrors = "400، 401، 403، 409 (تقييم مكرر)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "نقطة API الخاصة بتقييم البائعين المرتبطة بالطلبات المكتملة والمسلمة."
        ),
        EndpointSpec(
            phpFile = FILE_PRODUCT_RATINGS,
            mysqlTables = "product_ratings, products, orders, order_items",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "جلب تقييمات ومراجعات المنتج وإرسال تقييم من عميل اشترى المنتج واكتمل تسليم طلبه",
            actionsSummary = "GET: ?product_id= | POST: create",
            fieldsSummary = "product_id, order_id, stars (1..5), comment | الاستجابة: ratings[], rating_avg, rating_count",
            authRequirement = "العرض: متاح للجميع | التقييم: يتطلب عميل مسجل اشترى المنتج بحالة delivered",
            expectedResponse = "{\"ok\": true, \"data\": {\"ratings\": [...], \"rating_avg\": 4.8, \"rating_count\": 5}}",
            expectedErrors = "400، 401، 403 (غير مشتري/غير مكتمل)، 409 (تقييم مكرر)",
            isConfirmedBySpec = false,
            requiresPhpConfirmationNote = "نقطة API جديدة يجب إضافتها في solar-admin/api/product_ratings.php مع جدول product_ratings."
        ),
        EndpointSpec(
            phpFile = FILE_NOTIFICATIONS,
            mysqlTables = "notifications",
            supportedMethods = "GET / POST (JSON)",
            purposeArabic = "جلب إشعارات المستخدم وتعليمها كمقروءة وحذف إشعار محدد أو حذف جميع الإشعارات",
            actionsSummary = "GET: list | POST: mark_read / mark_all_read / delete / delete_all",
            fieldsSummary = "id, title, message, type, event_type, reference_type, reference_id, is_read, created_at",
            authRequirement = "يتطلب تسجيل دخول",
            expectedResponse = "{\"ok\": true, \"data\": [...] أو {\"notifications\": [...]}}",
            expectedErrors = "401، 400 (إجراء غير مدعوم في الخادم)",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يتطلب دعم action=delete و action=delete_all في notifications.php لإكمال حذف الإشعارات."
        ),
        EndpointSpec(
            phpFile = FILE_SETTINGS,
            mysqlTables = "settings",
            supportedMethods = "GET",
            purposeArabic = "جلب إعدادات المنصة العامة وفحص الاتصال بالخادم",
            actionsSummary = "GET",
            fieldsSummary = "site_name, site_email, site_phone, site_address, require_engineer_approval, require_vendor_approval, require_commercial_register, currency, logo_url, background_url, dashboard_bg_url, footer_text",
            authRequirement = "مفتوحة لفحص الاتصال",
            expectedResponse = "{\"ok\": true, \"data\": {...}}",
            expectedErrors = "404 / 500",
            isConfirmedBySpec = true,
            requiresPhpConfirmationNote = "يُستخدم للتحقق من الاتصال وقراءة إعدادات المنصة وبيانات التواصل والتذييل."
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
