# توثيق التكامل الكامل بين تطبيق Smart Solar و PHP API (`solar-admin/api/`)

> **تنبيه هام حول بيئة البناء السحابية:**  
> لم تتوفر ملفات خادم PHP (`solar-admin/api/*.php`) أو قاعدة بيانات MySQL محلياً داخل بيئة البناء السحابية، لذلك تم تنفيذ المطابقة بناءً على مواصفات العقد الفعلي الموثق لملفات PHP وتم التحقق من الطرفيات محلياً عبر اختبارات الوحدة، واختبارات خادم HTTP الوهمي (`MockWebServer`)، واختبارات واجهة Compose عبر `Robolectric`. **اختبارات التكامل الحية مع خادم XAMPP وقاعدة بيانات MySQL (`solar_platform`) لم تُنفذ في هذه البيئة ويجب تنفيذها على الشبكة المحلية وفق القائمة أسفله.**

---

## 1. جدول المطابقة الشامل بين التطبيق و PHP API

| الملف (`solar-admin/api/`) | الطريقة | الإجراءات / المعاملات المرسلة من التطبيق | الحقول المرسلة / المستقبلة | ملاحظات التوافق |
|---|---|---|---|---|
| `auth.php` | GET / POST (JSON & Multipart) | `login`, `register_customer`, `register_engineer`, `register_seller`, `me`, `update_profile`, `logout` | العميل: `name, email, phone, city, address, password`<br>المهندس: `name, age, experience_years, email, phone, qualification, specialization, city, status, bio, previous_works, avatar, portfolio_images[], certificates, password`<br>البائع: `name, store_name, business_type, commercial_register, email, phone, city, address, store_description, avatar, store_image, password` | متوافق 100%؛ مفتاح رفع الشهادات هو **`certificates`** |
| `products.php` | GET / POST (JSON / Multipart) | `GET ?category=&q=&mine=1`<br>`POST action=create/update/delete` | البحث: **`q`** \| منتجات البائع: **`mine=1`**<br>المنتج (استجابة): `id, seller_id, seller_name, store_name, name, description, category, price, stock, image_url, rating_avg, rating_count` | متوافق؛ يعرض التطبيق اسم المتجر واسم البائع المميز (`seller_name`) ومتوسط التقييم وعدد المراجعات |
| `orders.php` | GET / POST (JSON) | `GET ?role=`<br>`POST action=create / update / update_status / request_cancel / archive / delete` | الإرسال: `shipping_address, phone, notes, items[{product_id, quantity}]`<br>الإلغاء: `id, reason (cancellation_reason)` \| الأرشفة: `id`<br>الحالات: `pending, confirmed, processing, shipped, delivered, cancelled`<br>الاستجابة: `customer_name, customer_phone, seller_total, total_amount, status, created_at, reviewed_at, processing_at, shipped_at, delivered_at, status_history[], cancellation_status, cancellation_reason, cancellation_admin_note, cancellation_requested_at, cancellation_decided_at, items` | متوافق؛ يدعم 5 مراحل حقيقية للشراء وطلب إلغاء بموافقة المدير، وأرشفة/إخفاء الطلبات المنتهية (`delivered` / `cancelled`) من سجل العميل دون مسح قاعدة البيانات |
| `engineers.php` | GET / POST (JSON) | `GET ?available=1`<br>`POST action=update_availability` | التحديث اليدوي: **`status`** (`available` أو `inactive` فقط)<br>الاستجابة: `active_tasks_count, last_assigned_at, rating_avg, rating_count, portfolio_image_urls, certificate_urls, ratings[]` | متوافق؛ حالة **`busy`** تلقائية من النظام، ويعرض التطبيق عدد المهام النشطة `active_tasks_count` مع قواعد التوزيع العادل |
| `installations.php` | GET / POST (JSON / Multipart) | `GET ?role=` \| `GET ?action=detail&id=`<br>`POST action=create / update / accept_task / update_status / request_cancel / archive / delete` | الإنشاء/التعديل: `system_capacity, roof_type, address, phone, preferred_date, notes, preferred_engineer_id, auto_assign, assignment_mode`<br>الإلغاء: `id, reason` \| الأرشفة: `id`<br>التحديث: `id, status, engineer_notes`<br>الحالات: `pending, under_review, awaiting_assignment, assigned, accepted, in_progress, completed, cancelled` | متوافق؛ عند غياب `preferred_engineer_id` يرسل التطبيق `auto_assign=true` و `assignment_mode="auto"`، والتعديل لا ينشئ تكراراً عند رفض الخادم، والأرشفة متاحة فقط بعد `completed` أو `cancelled` |
| `maintenance.php` | GET / POST (JSON / Multipart) | `GET ?role=` \| `GET ?action=detail&id=`<br>`POST action=create / update / accept_task / update_status / request_cancel / archive / delete` | الإنشاء/التعديل: `issue_title, issue_description, address, phone, preferred_date, priority (low/medium/high), preferred_engineer_id, auto_assign, assignment_mode`<br>الإلغاء: `id, reason` \| الأرشفة: `id`<br>التحديث: `id, status, engineer_notes`<br>الحالات: `pending, under_review, awaiting_assignment, assigned, accepted, in_progress, resolved, cancelled` | متوافق؛ يدعم `preferred_date`، والتعيين التلقائي العادل، وجلب التفاصيل للتعديل، وطلب الإلغاء بموافقة الإدارة، وأرشفة الطلبات المنتهية (`resolved` / `cancelled`) فقط |
| `solar_designs.php` | GET / POST (JSON) | `GET` (جلب التصاميم المحفوظة)<br>`POST action=save / update / delete` | `id`, **`design_name`**, **`daily_consumption_kwh`**, **`recommended_kw`**, **`panels_count`**, **`batteries_count`**, **`inverter_size_kw`** (بالكيلوواط), **`estimated_cost`**, **`appliances[]`**, **`notes`** | متوافق؛ يدعم حفظ وتعديل (`action=update`) مصفوفة الأجهزة والتكلفة التقديرية وإعادة فتح التصميم داخل الحاسبة أو تحويله لطلب تركيب |
| `ratings.php` | **POST (JSON) فقط** | `POST action=create` *(لا توجد طلبات GET)* | الإرسال: `service_type, request_id, stars, comment`<br>الاستجابة: `rating_avg, rating_count` | التقييمات تُقرأ من `engineers.php`؛ والتقييم مسموح فقط لتركيب `completed` أو صيانة `resolved` |
| `product_ratings.php` | GET / POST (JSON) | `GET ?product_id=`<br>`POST action=create` | الإرسال: `product_id, order_id, stars (1..5), comment`<br>الاستجابة: `ratings[], rating_avg, rating_count` | نقطة جديدة لعرض تقييمات ومراجعات المنتج والسماح بالتقييم فقط لمن اشترى المنتج في طلب حالته `delivered` |
| `notifications.php` | GET / POST (JSON) | `GET`, `POST action=mark_read / mark_all_read / delete / delete_all` | `id, title, message, type, event_type, reference_type, reference_id, is_read, created_at` | يدعم تعليم القراءة وحذف إشعار مفرد (`delete`) أو حذف جميع الإشعارات (`delete_all`) عند توفر الدعم على الخادم |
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
بينما قد ترجع ملفات أخرى غلافاً إضافياً مثل `data.orders` أو `data.engineers` أو `data.request` أو حقولاً إحصائية على المستوى الأعلى مثل `rating_avg` و `rating_count` في `ratings.php`. يقوم المعترض الشبكي (`phpResponseNormalizationInterceptor`) بما يلي:
- تحويل `data: [...]` تلقائياً إلى `data: {"items": [...]}` مع الإبقاء على دعم الحقول المسماة (`engineers`, `orders`, `installations`, `maintenance`, `designs`, `notifications`, `ratings`, `reviews`, `product_ratings`, `products`, `requests`, `rows`).
- ترقية الحقول الإضافية خارج `data` (مثل `rating_avg`, `rating_count`, `average_rating`, `ratings_count`, `unread_count`, `total_sales`) إلى داخل `data` عندما يكون كائناً أو إنشاء غلاف آمن عند غيابه.
- فك تغليف الكائنات المفردة المغلفة مثل `data: {"installation": {...}}` أو `data: {"solar_design": {...}}` أو `data: {"product_rating": {...}}` لغير `auth.php` إلى `data: {...}`.
- معالجة الأرقام والقيم المنطقية المرسلة كنصوص (`"1"`, `"0"`, `"450.5"`) عبر `LenientPhpMoshiAdapters`.

---

## 3. قراءة التقييمات من `engineers.php` وإرسالها عبر `ratings.php`
وفق العقد الفعلي للخادم:
- يدعم `ratings.php` طلبات **`POST`** فقط (`action=create` بالحقول `service_type`, `request_id`, `stars`, `comment`) ويرجع المتوسط المحدث `rating_avg` وعدد التقييمات `rating_count`.
- لا يرسل التطبيق أي طلب `GET` إلى `ratings.php` نهائياً؛ وبدلاً من ذلك يقرأ تقييمات كل مهندس مباشرة من المصفوفة المضمنة `ratings[]` داخل استجابة `engineers.php` (سواء في قائمة المهندسين للعميل أو في شاشة تقييمات المهندس).
- زر تقييم المهندس في طلبات العميل يظهر فقط للطلبات غير المقيمة التي وصلت لحالتها النهائية (`completed` لطلبات التركيب أو `resolved` لطلبات الصيانة).

---

## 4. المواصفات الإضافية المطلوبة على خادم PHP و MySQL

### أ. التوزيع التلقائي العادل للمهندسين (`installations.php` و `maintenance.php`)
- عند استلام `preferred_engineer_id = null` (أو إرسال `auto_assign = true` و `assignment_mode = "auto"`):
  1. تحديد المهندسين النشطين والمتاحين فقط (`approval_status = 'approved'` و `status = 'available'`).
  2. مراعاة تطابق تخصص المهندس مع نوع الخدمة (تركيب / صيانة).
  3. الترتيب تصاعدياً حسب عدد المهام النشطة (`active_tasks_count ASC`).
  4. عند التساوي، إعطاء الأولوية لمن مضى على آخر مهمة مسندة إليه أطول وقت (`last_assigned_at ASC NULLS FIRST`).
  5. إسناد الطلب لمهندس واحد فقط ومنع إسناده لأكثر من مهندس، وتسجيل `engineer_id`, `engineer_name`, `assigned_at`, `auto_assigned = true`, `assignment_status = 'assigned'`, `status = 'assigned'`.
  6. في حال عدم توفر أي مهندس متاح، يُحفظ الطلب بحالة `status = 'awaiting_assignment'` و `assignment_status = 'awaiting_assignment'` دون توقف الطلب بانتظار المدير.

### ب. طلبات الإلغاء بموافقة الإدارة (`action=request_cancel`)
- لا يقوم العميل بحذف السجل نهائياً من قاعدة البيانات؛ بدلاً من ذلك يرسل التطبيق:
  - `POST installations.php` / `maintenance.php` / `orders.php` مع `{"action": "request_cancel", "id": <ID>, "reason": "<سبب الإلغاء>"}`.
- يمنع الخادم طلب الإلغاء للطلبات المكتملة (`completed`, `resolved`, `delivered`) أو الملغاة مسبقاً (`cancelled`)، ويقبلها للطلبات غير المكتملة أو قيد التنفيذ.
- يُسجل الطلب في لوحة إدارة النظام بحالة `cancellation_status = "pending"`, `cancellation_reason`, `cancellation_requested_at`، ثم يقرر المدير `approved` (تحويل حالة الطلب إلى `cancelled` وإرجاع المخزون لطلبات الشراء عند الاعتماد) أو `rejected` مع `cancellation_admin_note` و `cancellation_decided_at`.

### ج. سجل المراحل والتوقيت (`status_history[]` وتوقيت الخادم)
- جميع أوقات الإنشاء والتحديث (`created_at`, `reviewed_at`, `assigned_at`, `accepted_at`, `started_at`, `completed_at`, `processing_at`, `shipped_at`, `delivered_at`) تُولّد وتُحفظ من **ساعة خادم PHP/MySQL** فقط.
- الحقل `status_history` مصفوفة عناصر:
  ```json
  { "status": "assigned", "label": "تم تعيين المهندس", "timestamp": "2026-12-03 14:20:00", "note": "...", "updated_by": "النظام التلقائي" }
  ```

### د. أحداث الإشعارات وحذفها (`notifications.php`)
- توليد إشعارات حقيقية من الخادم مع الحقول الاختيارية `event_type`, `reference_type`, `reference_id` عند الأحداث التالية:
  - `engineer_assigned`, `task_accepted`, `task_in_progress`, `task_completed`
  - `cancel_requested`, `cancel_approved`, `cancel_rejected`
  - `order_confirmed`, `order_processing`, `order_shipped`, `order_delivered`
- دعم إجراءات حذف الإشعارات للعميل والمهندس والبائع عبر `POST notifications.php`:
  - `{"action": "delete", "id": <notification_id>}` لحذف إشعار محدد.
  - `{"action": "delete_all"}` لحذف جميع إشعارات المستخدم الحالي.

### هـ. حذف/أرشفة الطلبات المنتهية من سجل العميل (`action=archive`)
- يظهر زر «حذف» في حساب العميل فقط للطلبات المنتهية (`delivered` أو `cancelled` للشراء، و`completed` / `resolved` / `cancelled` للتركيب والصيانة).
- يرسل التطبيق أولاً `POST` مع `{"action": "archive", "id": <ID>}` (مع احتياطي `action=delete` فقط إذا أرجع الخادم أن `archive` غير مدعوم، ولا يحوّلها أبداً إلى `cancel`).
- على جانب PHP/MySQL يُوصى بإضافة عمود `client_hidden TINYINT(1) NOT NULL DEFAULT 0` في جداول `orders` و `installations` و `maintenance` وضبط `client_hidden = 1` عند `action=archive` واستبعاد `client_hidden = 1` من استعلام `role=customer` مع بقاء السجل كاملاً في لوحة الإدارة.

### و. تقييم المنتجات للمشترين (`product_ratings.php` + `products.php`)
- إضافة جدول `product_ratings (id, product_id, order_id, user_id, stars, comment, created_at)` مع قيد فريد `(product_id, order_id, user_id)`.
- في `products.php`: إرجاع `rating_avg` و `rating_count` (أو `average_rating` / `ratings_count`) ضمن بيانات كل منتج.
- في `product_ratings.php`:
  - `GET ?product_id=<ID>`: يرجع قائمة المراجعات ومتوسط التقييم وعددها.
  - `POST` مع `{"action": "create", "product_id": <ID>, "order_id": <ORDER_ID>, "stars": 1..5, "comment": "..."}`: يتحقق من ملكية العميل للطلب وأن حالته `delivered` واحتوائه على المنتج، ثم يحفظ التقييم ويعيد التقييمات المحدثة.

### ز. تعديل التصاميم المحفوظة وحفظ الأجهزة (`solar_designs.php`)
- إضافة دعم `action=update` في `solar_designs.php` لقبول `id`, `design_name`, `total_load_watts`, `daily_consumption_kwh`, `recommended_kw`, `panels_count`, `batteries_count`, `inverter_size_kw`, `estimated_cost`, `appliances[]`, `notes` مع التحقق من ملكية المستخدم (`user_id`).
- حفظ وإرجاع مصفوفة `appliances` (JSON column أو جدول فرعي) و `estimated_cost` حتى يتمكن العميل من إعادة فتح التصميم في الحاسبة وتعديله وحفظه بنفس المعرّف.
- دعم `preferred_date` (حقل `DATE`) في `maintenance.php` أسوةً بـ `installations.php`.

---

## 5. قائمة فحص التكامل الحي اليدوية مع XAMPP (26 سيناريو)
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
12. إضافة منتجات إلى سلة المشتريات والتحقق من المخزون ومنع تجاوز الكمية المتوفرة وإنشاء طلب (`orders.php`) مع حفظ سعر المنتج وقت الطلب وظهور `customer_phone` و `seller_total` في واجهة البائع.
13. استخدام حاسبة الطاقة الشمسية وحفظ التصميم (`solar_designs.php`) عبر `design_name`, `daily_consumption_kwh`, `recommended_kw`, `inverter_size_kw`, `estimated_cost`, `appliances`.
14. استرجاع التصاميم المحفوظة من الخادم وعرض تفاصيلها والتحويل إلى طلب تركيب.
15. جلب المهندسين المتاحين عبر `engineers.php?available=1` وعرض `active_tasks_count` والتقييمات المضمنة `ratings[]` ومنع اختيار المهندس المشغول/غير المتاح.
16. إرسال طلب تركيب أو صيانة بدون اختيار مهندس والتحقق من التعيين التلقائي العادل (`auto_assign=true`, `assignment_mode=auto`) أو حالة `awaiting_assignment` عند انشغال الجميع.
17. فتح تعديل طلب تركيب/صيانة سابق والتحقق من تحميل البيانات الكاملة عبر `action=detail` وتعديل الحقول المطلوبة والمهندس المفضل دون إعادة الإدخال الكامل.
18. قبول المهمة في واجهة المهندس عبر `action=accept_task` والانتقال لحالة `accepted` حتى للمهام المعينة تلقائياً (`assigned` / `under_review`).
19. تحديث حالة المهمة وحفظ الملاحظات الفنية عبر `action=update_status` حتى `completed` للتركيب أو `resolved` للصيانة وظهور كل مرحلة ووقتها في واجهة متابعة العميل.
20. تحديث حالة طلب الشراء من حساب البائع عبر المراحل الخمس (`pending`, `confirmed`, `processing`, `shipped`, `delivered`) وظهورها بتوقيت الخادم للعميل.
21. إرسال طلب إلغاء (`action=request_cancel`) مع كتابة السبب لطلب شراء/تركيب/صيانة والتحقق من منعه بعد الاكتمال/التسليم وظهوره في لوحة المدير.
22. اعتماد أو رفض طلب الإلغاء من لوحة المدير وظهور قرار الإدارة وملاحظته في حساب العميل مع بقاء السجل في قاعدة البيانات.
23. تحديث حالة توفر المهندس اليدوية في `engineers.php` بين `available` و `inactive` فقط.
24. إرسال تقييم المهندس بعد `completed` (تركيب) أو `resolved` (صيانة) عبر `POST ratings.php` بحقل `request_id` وتحديث المتوسط `rating_avg`.
25. التحقق من أن تاريخ ووقت إنشاء الطلبات يُؤخذ من الخادم ويظهر بصيغة واضحة، بينما تاريخ الزيارة يستخدم أداة اختيار التاريخ.
26. جلب الإشعارات (`notifications.php`) عند أحداث التعيين والإلغاء والشراء وتعليم إشعار مفرد أو الكل كمقروء (`mark_read`).

