# ShadowCam

تطبيق Android بـKotlin وJetpack Compose بطابع احترافي أسود/أحمر، تموجات ضوئية، شريط تنقل عائم مستدير، ودعم واجهتي العربية RTL والإنجليزية LTR.

## تسجيل الفيديو

يستخدم زر التسجيل CameraX داخل التطبيق، ولا يفتح تطبيق الكاميرا الافتراضي. يمكن اختيار الكاميرا الأمامية أو الخلفية وثلاثة مستويات للجودة: 720p و1080p و4K، مع تشغيل الصوت أو إيقافه. قد تستخدم CameraX جودة أدنى عند عدم دعم الدقة المختارة من الكاميرا.

يُحفَظ التسجيل افتراضيًا في `Movies/ShadowCam`، ويمكن اختيار `DCIM/ShadowCam`. يقرأ المعرض فيديوهات ShadowCam الفعلية، ويعرض صورة مصغرة مأخوذة من الفيديو، والمدة والحجم، ويفتح الفيديو بمشغل Android. تستخدم الفيديوهات الخاصة مخزنًا داخل مساحة التطبيق و`FileProvider` لتمرير إذن قراءة مؤقت للمشغل الخارجي.

يبدأ المستخدم التسجيل والتطبيق ظاهر، وتُبقي الخدمة الأمامية إشعار Android مستمرًا مع زر إيقاف. يمكنها مواصلة التسجيل بعد الانتقال للخلفية أو قفل الشاشة على الأجهزة التي تسمح بذلك. تظل مؤشرات استخدام الكاميرا والميكروفون ظاهرة وفق النظام. لا يخفي التطبيق الإشعار أو مؤشرات الخصوصية، وقد تمنع إعدادات النظام أو الشركة المصنّعة التصوير عند إطفاء الشاشة؛ لذلك يلزم اختبار ذلك على الهاتف المستهدف.

يحتاج التسجيل إلى إذن الكاميرا، وإذن الميكروفون عند تفعيل الصوت. وعلى Android 13 فما بعد، يطلب التطبيق إذن الإشعارات لإظهار حالة التسجيل.

## الإعدادات

يحفظ التطبيق اختيار الجودة والكاميرا والصوت ومجلد التخزين واللغة والوضع الداكن. يتوفر إخفاء مجلد ShadowCam من تطبيقات المعرض: عند تفعيله ينقل التطبيق تسجيلاته العامة الحالية إلى مساحة خاصة غير مفهرسة ثم يحفظ التسجيلات الجديدة هناك؛ وعند تعطيله يعيدها إلى مجلد `Movies` أو `DCIM` المحدد. يتم النقل لفيديوهات MediaStore التي يملكها التطبيق، ويظل العرض داخل معرض ShadowCam ممكنًا.

تتوفر العربية والإنجليزية. يتغير اتجاه تخطيط Compose مع اللغة. يستخدم التطبيق إعداد لغة Android لكل تطبيق على Android 13 فما بعد، ويطبق ترجمة الواجهة داخليًا على الإصدارات الأقدم. يغيّر الوضع الداكن ألوان الثيم والأسطح ويحفظ الاختيار.

## البناء والاختبار

افتح المشروع في Android Studio ثم شغّل وحدة `app`، أو استخدم:

```bash
./gradlew assembleDebug
```

يعتمد التسجيل على CameraX 1.6.2 وخدمة أمامية بنوعي `camera` و`microphone`. يتطلب اختبار التصوير والاستمرار أثناء قفل الشاشة جهاز Android فعليًا. كما يجب اختبار نقل الملفات والتشغيل الخارجي على Android 8 إلى أحدث إصدار مستهدف؛ سلوك بعض مسارات التخزين قد يختلف حسب إصدار Android ومزود MediaStore على الجهاز.

## مراجع Android الرسمية

- [CameraX video capture](https://developer.android.com/media/camera/camerax/video-capture)
- [App languages](https://developer.android.com/guide/topics/resources/app-languages)
- [FileDescriptorOutputOptions](https://developer.android.com/reference/androidx/camera/video/FileDescriptorOutputOptions)
- [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files)
- [Foreground services](https://developer.android.com/develop/background-work/services/foreground-services)
- [قيود بدء خدمة أمامية من الخلفية](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- [أنواع خدمات Android 14 الأمامية](https://developer.android.com/about/versions/14/changes/fgs-types-required)
