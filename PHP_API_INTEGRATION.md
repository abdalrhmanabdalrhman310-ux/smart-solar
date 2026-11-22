# توثيق التكامل الكامل بين تطبيق Smart Solar و PHP API (`solar-admin/api/`)

> **تنبيه هام حول بيئة البناء السحابية:**  
> لم تتوفر ملفات خادم PHP (`solar-admin/api/*.php`) أو قاعدة بيانات MySQL محلياً داخل بيئة البناء السحابية، لذلك تم تنفيذ المطابقة بناءً على مواصفات العقد الفعلي الموثق لملفات PHP وتم التحقق من الطرفيات محلياً عبر اختبارات وحدة واختبارات خادم HTTP وهمي محلي. **اختبارات التكامل الحية مع خادم XAMPP لم تُنفذ في هذه البيئة ويجب تنفيذها على الشبكة المحلية وفق القائمة أسفله.**

---

## 1. جدول المطابقة الشامل بين التطبيق و PHP API

| الملف (`solar-admin/api/`) | الطريقة | الإجراءات / المعاملات المرسلة من التطبيق | الحقول المرسلة / المستقبلة | ملاحظات التوافق |
|---|---|---|---|---|
| `auth.php` | GET / POST (JSON & Multipart) | `login`, `register_customer`, `register_engineer`, `register_seller`, `me`, `update_profile`, `logout` | العميل: `name, email, phone, city, address, password`<br>المهندس: `name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificates, password`<br>البائع: `name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password` | متوافق 100%؛ تم تصحيح مفتاح رفع الشهادات من `certificate_images[]` إلى **`certificates`** |
| `products.php` | GET / POST (JSON / Multipart) | `GET ?category=&q=&mine=1`<br>`POST action=create/update/delete` | البحث: **`q`**<br>منتجات البائع: **`mine=1`**<br>المنتج: `id, name, description, category, price, stock, image` | متوافق؛ تم استبدال `search` بـ `q` و `vendor_id` بـ `mine=1` |
| `orders.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create` | `shipping_address, phone, notes, items[{product_id, quantity}]` | يدعم `data: [...]` مباشرة أو `data: {"orders": [...]}` |
| `engineers.php` | GET / POST (JSON) | `GET ?available=1`<br>`POST action=update_availability` | تحديث الحالة: **`status`** (`available` / `busy` / `unavailable`) | متوافق؛ تم تصحيح `availability` إلى **`available=1`** (GET) و **`status`** (POST) |
| `installations.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create / accept_task / update_status / complete` | الإنشاء: **`address`**, **`system_capacity`**, `description, requested_date, engineer_id`<br>التحديث: `id, status`, **`engineer_notes`** | متوافق؛ تم تصحيح `accept` إلى **`accept_task`** و `technical_report` إلى **`engineer_notes`** |
| `maintenance.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create / accept_task / update_status / complete` | الإنشاء: **`issue_title`**, **`issue_description`**, **`address`**, **`system_capacity`**, `requested_date, engineer_id`<br>التحديث: `id, status`, **`engineer_notes`** | متوافق؛ يدعم التطبيق قراءة الحقول الأساسية والبديلة بأمان |
| `solar_designs.php` | GET / POST (JSON) | `GET` (جلب التصاميم المحفوظة)<br>`POST action=save` | `title, total_load_watts`, **`daily_consumption_kwh`**, **`recommended_kw`**, `panel_count, panel_watts, battery_capacity_wh, battery_count, inverter_watts, assumptions_note` | متوافق؛ تم إضافة قسم "التصاميم المحفوظة" في شاشة الحاسبة مع نافذة التفاصيل وطلب التركيب |
| `ratings.php` | POST (JSON) / *(GET غير مدعوم)* | `POST action=create`<br>`GET ?engineer_id=` *(اختياري)* | الإرسال: `engineer_id`, **`request_id`**, `service_type, stars, comment` | تم تصحيح `service_id` إلى **`request_id`**؛ وعند عدم دعم `GET` يعرض التطبيق إشعاراً واضحاً بدون تعطل |
| `notifications.php` | GET / POST (JSON) | `GET`, `POST action=mark_read` | `id, title, message, type, is_read, created_at` | يدعم `data: [...]` مباشرة أو مغلفة |
| `settings.php` & `_bootstrap.php` | GET | `GET` لفحص الاتصال وإعدادات المنصة | `site_name, require_engineer_approval, require_vendor_approval, require_commercial_register, currency` | يُستخدم لفحص الاتصال من شاشة إعدادات الخادم |

---

## 2. معالجة استجابات JSON (`NetworkClientFactory.normalizePhpJsonBody`)
بعض ملفات PHP ترجع البيانات مباشرة داخل `data` على شكل مصفوفة:
```json
{
  "ok": true,
  "data": [ ... ]
}
```
بينما قد ترجع ملفات أخرى غلافاً إضافياً مثل `data.orders` أو `data.engineers` أو كائناً وحيداً داخل `data`. يقوم المعترض الشبكي (`phpResponseNormalizationInterceptor`) بتحويل:
- `data: [...]` تلقائياً إلى `data: {"items": [...]}` مع الإبقاء على دعم الحقول المسماة (`engineers`, `orders`, `installations`, `maintenance`, `designs`, `notifications`, `ratings`, `products`).
- الكائنات المفردة المغلفة مثل `data: {"installation": {...}}` لغير `auth.php` إلى `data: {...}`.
- الحقول النصية للأرقام والمنطقيات (`"1"`, `"0"`, `"450.5"`) عبر `LenientPhpMoshiAdapters`.

---

## 3. قيد `GET ratings.php` والحل المقترح على PHP
ملف `ratings.php` الحالي في الخادم يدعم إرسال التقييم (`POST` باستخدام `request_id`) ولا يدعم طلب `GET ?engineer_id=...` لجلب قائمة تقييمات المهندس.  
في التطبيق:
- إذا أرجع `ratings.php` رمز HTTP 400 / 404 / 405 أو رسالة "غير مدعوم"، يلتقط التطبيق الحالة (`NetworkErrorType.ENDPOINT_UNSUPPORTED`) ويعرض رسالة توضيحية هادئة بدلاً من خطأ شبكي فادح، مع الاستمرار في عرض المتوسط العام `average_rating` و `ratings_count` القادمين من `engineers.php`.

**أقل تعديل مقترح على `ratings.php` (متوافق مع قاعدة البيانات الحالية بدون أي تغيير في الجداول):**
```php
if ($_SERVER['REQUEST_METHOD'] === 'GET') {
    $engineerId = isset($_GET['engineer_id']) ? (int)$_GET['engineer_id'] : 0;
    if ($engineerId <= 0) {
        http_response_code(400);
        echo json_encode(['ok' => false, 'message' => 'معرف المهندس مطلوب'], JSON_UNESCAPED_UNICODE);
        exit;
    }
    $stmt = $pdo->prepare("
        SELECT r.id, r.engineer_id, r.client_id, u.name AS client_name,
               r.request_id, r.service_type, r.stars, r.comment, r.created_at
        FROM ratings r
        LEFT JOIN users u ON u.id = r.client_id
        WHERE r.engineer_id = ?
        ORDER BY r.id DESC
    ");
    $stmt->execute([$engineerId]);
    echo json_encode(['ok' => true, 'data' => $stmt->fetchAll(PDO::FETCH_ASSOC)], JSON_UNESCAPED_UNICODE);
    exit;
}
```

---

## 4. قائمة فحص التكامل الحي اليدوية مع XAMPP (22 سيناريو)
يرجى تنفيذ الاختبارات التالية على خادم XAMPP الفعلي والتأكد من مطابقتها:
1. فحص الاتصال بالخادم (`settings.php` / `_bootstrap.php`).
2. تصفح المنتجات كزائر بدون تسجيل دخول (`products.php`).
3. البحث عن منتج باستخدام `?q=` وتصفية التصنيف (`products.php`).
4. إنشاء حساب عميل (`register_customer`) وتسجيل الدخول التلقائي.
5. تعديل الملف الشخصي للعميل (`update_profile`) والتحقق عبر `me`.
6. طلب انضمام مهندس مع رفع الشهادات عبر المفتاح `certificates` وظهور شاشة انتظار المراجعة.
7. منع دخول المهندس عند حالات `pending` / `needs_completion` / `rejected`.
8. تفعيل المهندس من لوحة المدير PHP ثم تسجيل دخوله بنجاح.
9. طلب انضمام بائع (اسم المتجر، النشاط التجاري، السجل التجاري، المدينة، العنوان) ومنعه قبل الاعتماد.
10. تفعيل البائع من لوحة المدير PHP ثم تسجيل دخوله بنجاح.
11. إضافة/تعديل/حذف منتج للبائع وجلب منتجاته عبر `products.php?mine=1`.
12. إضافة منتجات إلى سلة المشتريات والتحقق من المخزون وإنشاء طلب (`orders.php`).
13. استخدام حاسبة الطاقة الشمسية وحفظ التصميم (`solar_designs.php`) عبر `daily_consumption_kwh` و `recommended_kw`.
14. استرجاع التصاميم المحفوظة من الخادم وعرض تفاصيلها والتحويل إلى طلب تركيب.
15. جلب المهندسين المتاحين عبر `engineers.php?available=1` ومنع اختيار المهندس المشغول/غير المتاح.
16. إرسال طلب تركيب (`installations.php`) بحقول `address` و `system_capacity`.
17. إرسال طلب صيانة (`maintenance.php`) بحقول `issue_title` و `issue_description` و `address`.
18. قبول المهمة في واجهة المهندس عبر `action=accept_task`.
19. تحديث حالة المهمة وحفظ الملاحظات الفنية في `engineer_notes`.
20. تحديث حالة توفر المهندس في `engineers.php` عبر الحقل `status`.
21. إرسال تقييم المهندس بعد إكمال الخدمة في `ratings.php` عبر `request_id` ومنع التقييم المكرر.
22. جلب الإشعارات (`notifications.php`) وتعليمها كمقروءة (`mark_read`).
