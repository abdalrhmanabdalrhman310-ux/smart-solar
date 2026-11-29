# توثيق التكامل الكامل بين تطبيق Smart Solar و PHP API (`solar-admin/api/`)

> **تنبيه هام حول بيئة البناء السحابية:**  
> لم تتوفر ملفات خادم PHP (`solar-admin/api/*.php`) أو قاعدة بيانات MySQL محلياً داخل بيئة البناء السحابية، لذلك تم تنفيذ المطابقة بناءً على مواصفات العقد الفعلي الموثق لملفات PHP وتم التحقق من الطرفيات محلياً عبر اختبارات الوحدة، واختبارات خادم HTTP الوهمي (`MockWebServer`)، واختبارات واجهة Compose عبر `Robolectric`. **اختبارات التكامل الحية مع خادم XAMPP وقاعدة بيانات MySQL (`solar_platform`) لم تُنفذ في هذه البيئة ويجب تنفيذها على الشبكة المحلية وفق القائمة أسفله.**

---

## 1. جدول المطابقة الشامل بين التطبيق و PHP API

| الملف (`solar-admin/api/`) | الطريقة | الإجراءات / المعاملات المرسلة من التطبيق | الحقول المرسلة / المستقبلة | ملاحظات التوافق |
|---|---|---|---|---|
| `auth.php` | GET / POST (JSON & Multipart) | `login`, `register_customer`, `register_engineer`, `register_seller`, `me`, `update_profile`, `logout` | العميل: `name, email, phone, city, address, password`<br>المهندس: `name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificates, password`<br>البائع: `name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password` | متوافق 100%؛ مفتاح رفع الشهادات هو **`certificates`** |
| `products.php` | GET / POST (JSON / Multipart) | `GET ?category=&q=&mine=1`<br>`POST action=create/update/delete` | البحث: **`q`** \| منتجات البائع: **`mine=1`**<br>المنتج (استجابة): `id, seller_id, seller_name, store_name, name, description, category, price, stock, image_url` | متوافق؛ يعرض التطبيق اسم المتجر واسم البائع المميز (`seller_name`) في تفاصيل المنتج |
| `orders.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create` | الإرسال: `shipping_address, phone, notes, items[{product_id, quantity}]`<br>الاستجابة: `customer_name, customer_phone, seller_total, total_amount, status, items` | متوافق؛ يدعم `data: [...]` و `data: {"orders": [...]}` ويعرض **`seller_total`** و **`customer_phone`** للبائع |
| `engineers.php` | GET / POST (JSON) | `GET ?available=1`<br>`POST action=update_availability` | التحديث اليدوي: **`status`** (`available` أو `inactive` فقط)<br>الاستجابة: `rating_avg, rating_count, portfolio_image_urls, certificate_urls, ratings[]` | متوافق؛ حالة **`busy`** تلقائية من النظام ولا تُرسل يدوياً، والتقييمات مضمنة داخل `ratings` |
| `installations.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create / accept_task / update_status` | الإنشاء (7 حقول): `system_capacity, roof_type, address, phone, preferred_date, notes, preferred_engineer_id`<br>التحديث: `id, status, engineer_notes`<br>الحالات: `pending, assigned, accepted, in_progress, completed, cancelled` | متوافق؛ أُزيل إجراء `complete` ويُستخدم **`update_status`** دائماً، مع دعم `engineer_accepted` و `assigned` |
| `maintenance.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create / accept_task / update_status` | الإنشاء (6 حقول): `issue_title, issue_description, address, phone, priority (low/medium/high), preferred_engineer_id`<br>التحديث: `id, status, engineer_notes`<br>الحالات: `pending, assigned, in_progress, resolved, cancelled` | متوافق؛ تم حذف `system_capacity` و `preferred_date` من طلب الصيانة، وتُعتمد حالة **`resolved`** للإكمال والتقييم |
| `solar_designs.php` | GET / POST (JSON) | `GET` (جلب التصاميم المحفوظة)<br>`POST action=save` | **`design_name`**, **`daily_consumption_kwh`**, **`recommended_kw`**, **`panels_count`**, **`batteries_count`**, **`inverter_size_kw`** (بالكيلوواط), **`estimated_cost`**, **`appliances`**, **`notes`** | متوافق؛ يدعم حفظ مصفوفة الأجهزة والتكلفة التقديرية وعرضها وتحويل التصميم لطلب تركيب |
| `ratings.php` | **POST (JSON) فقط** | `POST action=create` *(لا توجد طلبات GET)* | الإرسال: `service_type, request_id, stars, comment`<br>الاستجابة: `rating_avg, rating_count` | التقييمات تُقرأ من `engineers.php`؛ والتقييم مسموح فقط لتركيب `completed` أو صيانة `resolved` |
| `notifications.php` | GET / POST (JSON) | `GET`, `POST action=mark_read` | `id, title, message, type, is_read, created_at` | يدعم تعليم إشعار مفرد أو **"تحديد الكل كمقروء"** في شاشة الإشعارات |
| `settings.php` & `_bootstrap.php` | GET | `GET` عند بدء التطبيق ومن شاشة إعدادات الخادم | `site_name, require_engineer_approval, require_vendor_approval, require_commercial_register, currency` | تتم مزامنة **`currency`** تلقائياً في `YemenLocaleUtils` مع تنبيه كهرماني إذا اختلفت عن `YER` |

---

## 2. معالجة استجابات JSON (`NetworkClientFactory.normalizePhpJsonBody`)
بعض ملفات PHP ترجع البيانات مباشرة داخل `data` على شكل مصفوفة:
```json
{
  "ok": true,
  "data": [ ... ]
}
```
بينما قد ترجع ملفات أخرى غلافاً إضافياً مثل `data.orders` أو `data.engineers` أو حقولاً إحصائية على المستوى الأعلى مثل `rating_avg` و `rating_count` في `ratings.php`. يقوم المعترض الشبكي (`phpResponseNormalizationInterceptor`) بما يلي:
- تحويل `data: [...]` تلقائياً إلى `data: {"items": [...]}` مع الإبقاء على دعم الحقول المسماة (`engineers`, `orders`, `installations`, `maintenance`, `designs`, `notifications`, `ratings`, `products`).
- ترقية الحقول الإضافية خارج `data` (مثل `rating_avg`, `rating_count`, `unread_count`, `total_sales`) إلى داخل `data` عندما يكون كائناً أو إنشاء غلاف آمن عند غيابه.
- فك تغليف الكائنات المفردة المغلفة مثل `data: {"installation": {...}}` لغير `auth.php` إلى `data: {...}`.
- معالجة الأرقام والقيم المنطقية المرسلة كنصوص (`"1"`, `"0"`, `"450.5"`) عبر `LenientPhpMoshiAdapters`.

---

## 3. قراءة التقييمات من `engineers.php` وإرسالها عبر `ratings.php`
وفق العقد الفعلي للخادم:
- يدعم `ratings.php` طلبات **`POST`** فقط (`action=create` بالحقول `service_type`, `request_id`, `stars`, `comment`) ويرجع المتوسط المحدث `rating_avg` وعدد التقييمات `rating_count`.
- لا يرسل التطبيق أي طلب `GET` إلى `ratings.php` نهائياً؛ وبدلاً من ذلك يقرأ تقييمات كل مهندس مباشرة من المصفوفة المضمنة `ratings[]` داخل استجابة `engineers.php` (سواء في قائمة المهندسين للعميل أو في شاشة تقييمات المهندس).
- زر تقييم المهندس في طلبات العميل يظهر فقط للطلبات غير المقيمة التي وصلت لحالتها النهائية (`completed` لطلبات التركيب أو `resolved` لطلبات الصيانة).

---

## 4. قائمة فحص التكامل الحي اليدوية مع XAMPP (22 سيناريو)
يرجى تنفيذ الاختبارات التالية على خادم XAMPP الفعلي والتأكد من مطابقتها:
1. فحص الاتصال بالخادم (`settings.php` / `_bootstrap.php`) والتحقق من ظهور اسم المنصة ومزامنة العملة (`currency`).
2. تصفح المنتجات كزائر بدون تسجيل دخول (`products.php`).
3. البحث عن منتج باستخدام `?q=` وتصفية التصنيف وعرض اسم المتجر والبائع (`products.php`).
4. إنشاء حساب عميل (`register_customer`) وتسجيل الدخول التلقائي.
5. تعديل الملف الشخصي للعميل (`update_profile`) والتحقق عبر `me`.
6. طلب انضمام مهندس مع رفع الشهادات عبر المفتاح `certificates` وظهور شاشة انتظار المراجعة.
7. منع دخول المهندس عند حالات `pending` / `needs_completion` / `rejected`.
8. تفعيل المهندس من لوحة المدير PHP ثم تسجيل دخوله بنجاح.
9. طلب انضمام بائع (اسم المتجر، النشاط التجاري، السجل التجاري، المدينة، العنوان) ومنعه قبل الاعتماد.
10. تفعيل البائع من لوحة المدير PHP ثم تسجيل دخوله بنجاح.
11. إضافة/تعديل/حذف منتج للبائع وجلب منتجاته عبر `products.php?mine=1`.
12. إضافة منتجات إلى سلة المشتريات والتحقق من المخزون وإنشاء طلب (`orders.php`) والتحقق من ظهور `customer_phone` و `seller_total` في واجهة البائع.
13. استخدام حاسبة الطاقة الشمسية وحفظ التصميم (`solar_designs.php`) عبر `design_name`, `daily_consumption_kwh`, `recommended_kw`, `inverter_size_kw`, `estimated_cost`, `appliances`.
14. استرجاع التصاميم المحفوظة من الخادم وعرض تفاصيلها والتحويل إلى طلب تركيب.
15. جلب المهندسين المتاحين عبر `engineers.php?available=1` وعرض التقييمات المضمنة `ratings[]` ومنع اختيار المهندس المشغول/غير المتاح.
16. إرسال طلب تركيب (`installations.php`) بالحقول السبعة (`system_capacity`, `roof_type`, `address`, `phone`, `preferred_date`, `notes`, `preferred_engineer_id`).
17. إرسال طلب صيانة (`maintenance.php`) بالحقول الستة (`issue_title`, `issue_description`, `address`, `phone`, `priority`, `preferred_engineer_id`).
18. قبول المهمة في واجهة المهندس عبر `action=accept_task` والانتقال لحالة `assigned` / `accepted`.
19. تحديث حالة المهمة وحفظ الملاحظات الفنية عبر `action=update_status` فقط حتى `completed` للتركيب أو `resolved` للصيانة.
20. تحديث حالة توفر المهندس اليدوية في `engineers.php` بين `available` و `inactive` فقط.
21. إرسال تقييم المهندس بعد `completed` (تركيب) أو `resolved` (صيانة) عبر `POST ratings.php` بحقل `request_id` وتحديث المتوسط `rating_avg`.
22. جلب الإشعارات (`notifications.php`) وتعليم إشعار مفرد أو الكل كمقروء (`mark_read`).
