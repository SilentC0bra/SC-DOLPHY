# SC Dolphy

**SC Dolphy** is a fork of [Dolphy](https://github.com/unvoiddd/Dolphy-App) by [unvoiddd](https://github.com/unvoiddd): an
Android multi-tool for infrared, Bluetooth/BLE, NFC, local network work and device emulation, with a Python
plugin system. Most tools need no root. This fork is maintained by [SilentC0bra](https://github.com/SilentC0bra)
and stays under **GNU GPL v3.0** with the original attribution intact.

Package: `com.silentcobra.scdolphy` · Android 8.0 (API 26) or newer · installs next to the original Dolphy.

## What this fork changes

The tool set comes from upstream Dolphy 2.8. This fork changes the identity, removes the disruption
modules, and adds the SC layer on top.

- **Identity:** name, package id, SC monogram launcher icon (adaptive + monochrome, every density), and a
  dark navy / cyan theme as the default look. The other accents and the theme picker are unchanged.
- **No disruption modules.** The IR jammer, IR storm, BLE advertising spam (all payload types and presets),
  bond spam, Bluetooth L2CAP stress, LAN chaos, the spam foreground service, the spam widget, the
  kitchen-sink tile and the plugin hooks that exposed them are **deleted from the code**, not hidden.
  The Bluetooth tab is a plain tool list.
- **Arabic and French UI** on top of the original English and Russian, with the app following the system
  language by default and a language picker in Settings. Arabic switches the layout to right-to-left.
- **Smart home hub:** pinned favourite tools with gold stars, plus a device readiness card.
- **SC plugin store** hosted in this repository, plus an AI plugin generator.
- **Hardware report, update checker against this repository's releases, and backup/restore** of settings,
  favourites, NFC history and the plugin list.

## The hub: pinned tools and device readiness

Open the **الوظائف / Functions** tab in the bottom bar (the puzzle-piece icon). Everything below happens on
that screen.

**Pinning a tool**

1. Press and hold a tool card (tile layout) or a tool row (list layout).
2. A menu opens. Tap **تثبيت / Pin**.
3. The tool moves into the pinned row at the top of the same screen, with a **gold star** in the top-right
   corner of its card (in list layout, a small gold star sits before the chevron).
4. To unpin: press and hold the tool again and tap **إلغاء التثبيت / Unpin**. A pinned tool can be unpinned
   from either the pinned row or its own section.

A normal tap on a card opens the tool; only the long press opens the menu. The pinned row keeps the order
you pinned them in, so the tools you use most stay one tap away.

**Device readiness card**

Directly above the pinned row, at the top of the same screen, the card lists what the tools can actually do
on this phone right now: infrared emitter, NFC (hardware present and on), Bluetooth (plus the Android 12+
connect permission), fine location, and NFC access. Each row shows a green check or a red cross with a short
reason, and the counter reads **n/m ready**. Tap **التفاصيل / Details** to open the hardware report for the
full picture.

## Tools

- **Infrared:** Flipper remotes and universal remotes, from the bundled IR database. Needs an IR blaster.
- **Bluetooth / BLE:** BLE scanner (NRF), Dolphy Chat over Bluetooth, HID keyboard, scooter tools.
- **NFC:** tag reading and writing, NFC tools.
- **Network:** LAN scanner, network diagnostics (ping, DNS, ports, TLS), smart TV casting.
- **Network suite:** Wi-Fi security audit, Wi-Fi heatmap, network inventory with new-device alerts, tracker
  finder and hidden camera finder (details below).
- **Flipper files:** export a saved remote as `.ir`, import `.ir`/`.sub`/`.nfc`, share by file or QR, and pull
  the latest Flipper-IRDB into the app (details below).
- **Other:** QR tools, hardware report, AI plugin generator.
- **Plugins:** the SC store and any `.dolphyplugin` file you install.

## Network suite

One card in the Functions tab opens five tools. All of them work with what the phone can see on its own; none
of them sends anything anywhere.

- **Wi-Fi security audit** reads the connected network: encryption (open, WEP, WPA, WPA2, WPA3), WPS where the
  phone reports it, signal strength, whether the channel is crowded by neighbours, whether a strong 5 GHz
  network is in range, and the security type of every nearby network.
- **Wi-Fi heatmap** is a 6x4 grid. Stand where a cell is, tap it, and the app averages ten RSSI samples over
  five seconds and colours the cell. Saved maps keep the SSID, the date and the number of points.
- **Network inventory** sweeps your /24 subnet (reachability, reverse name, a small port probe), remembers every
  device it has seen and marks the ones appearing for the first time. "Forget known" resets the baseline.
- **Tracker finder** scans Bluetooth advertisements for Apple Find My, Tile, Samsung SmartTag, Chipolo and
  Google Fast Pair beacons. A tag seen repeatedly over several minutes is flagged as possibly following you.
- **Hidden camera finder** looks for camera ports (RTSP 554/8554, Dahua 37777), camera-like host names and web
  server banners, and lists Wi-Fi names that look like cameras.

The network tools need the nearby Wi-Fi devices and location permissions, the tracker scan needs Bluetooth
scanning, and they only see devices that answer: a host behind guest-network isolation, or one that drops
pings, will not appear. The camera results are hints, not proof.

## Plugin store

The store catalog lives in this repository: [`plugin-store/index.json`](plugin-store/index.json) and the
plugin files in [`plugin-store/plugins/`](plugin-store/plugins). The app reads that index by default. The
community catalog (`krishna3163/Dolphy-app-Plugins`) is still available as a second source you can switch to
in the store screen.

Shipped plugins are reviewed and minimal: Wi-Fi Scanner (`wifi`), Radio Lab (`bluetooth`), Integration Hooks
(hooks only). Each entry in the index records the file, its size, its SHA-256 and the permissions it declares.

## AI plugin generator

Open it from the **AI plugin generator** card in the Functions tab. Describe the tool you want in Arabic or
English, pick a provider and generate.

- **Providers:** Gemini, OpenAI and Claude, one interface, model selectable per provider.
- **Your key, your device:** the generator needs your own API key. The free route is Google AI Studio
  (Gemini free tier, no card). Keys are encrypted with an AES-256 key in the Android keystore and stored on
  this device only. Nothing is embedded in the app, nothing is sent anywhere except to the provider you
  picked.
- **Reviewed before it runs:** the generated file is written to app-private storage and is **not** installed
  until you read the code and the validation report and tap **Approve and install**.
- **Local only:** a generated plugin runs on the device that generated it. It cannot be published to the
  store and cannot be shared off the device; both paths are blocked in code.
- **A small runtime, not a word list:** a generated plugin runs with a reduced Python builtin set and can
  import only `json, math, time, random, re, datetime, string, collections, itertools, functools`. It is
  handed a limited API object that can draw its own screen, keep settings and show a toast, and nothing
  else: there is no shell, root, Shizuku, Java reflection, file or HTTP method on it. `os`, `subprocess`,
  `socket`, `eval`, `exec`, `compile`, `getattr` and `open()` are refused by the validator and absent at
  runtime. A generated plugin asks for no device permission at all.
- **Disclaimer:** the developer is not responsible for any illegal use of generated plugins.

## Flipper files and the IR database

Both live in the IR section of the Functions tab.

- **Export:** any saved remote can be written out as a Flipper `.ir` file (raw entries with frequency and duty
  cycle), shared through the system sheet, or shown as a QR code. Remotes too large for a scannable QR code say
  so and point at export instead.
- **Import:** `.ir`, `.sub` and `.nfc` files are copied into app storage, listed with type and size, previewed as
  text, shared out or deleted. `.sub` and `.nfc` are file handling only - a phone has no sub-GHz radio, so those
  files can be managed but not transmitted.
- **IR database:** the app ships a small database; "Update database" downloads the current
  [Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB) from GitHub into app storage, then you can search it
  by brand or model and import any remote into your own list. It is a public GitHub download, it stays free, and
  you can remove the downloaded copy at any time.

## Languages

English, Arabic, French and Russian. The app follows the system language on first start; change it any time
in Settings. Arabic renders right-to-left. Some plugin-supplied strings stay in the language the plugin
ships with.

## Build

Kotlin + Jetpack Compose, Gradle 8.11.1, Android Gradle Plugin 8.9.1, Chaquopy with Python 3.11.
Compiles against SDK 36, targets SDK 36, minimum Android 8.0 (API 26). Use JDK 17 and Android SDK 36.

```sh
gradle :app:testDebugUnitTest :app:assembleRelease
```

Output: `app/build/outputs/apk/release/`. The GitHub Actions workflow
([`.github/workflows/build-release.yml`](.github/workflows/build-release.yml)) runs the same unit tests and
builds the signed release APK.

Release signing uses one key per app, kept only in the repository's Actions secrets. Every update keeps the
package name and the same signing certificate, so builds install over each other.

## License and credits

- Original project: **Dolphy** by [unvoiddd](https://github.com/unvoiddd), GNU GPL v3.0.
- Base: **Dolphy 2.8**, from the author's official source archive (the author's GitHub account was
  suspended, so upstream is not reachable on GitHub).
- This fork: GNU GPL v3.0, see [LICENSE](LICENSE). Attribution to unvoiddd is kept, and this fork's source
  stays public.
- Bundled collections (for example Flipper-IRDB) keep their own licenses and notices.

## Responsible use

SC Dolphy is for working with your own devices and networks, or ones you are explicitly authorised to test.
Every transmission tool here (infrared, Bluetooth, NFC, network) can affect other people's equipment. The
disruption modules of the original app are not part of this fork, and they are not coming back.

---

# SC Dolphy — النسخة العربية

**SC Dolphy** نسخة معدّلة (fork) من تطبيق [Dolphy](https://github.com/unvoiddd/Dolphy-App) للمطوّر
[unvoiddd](https://github.com/unvoiddd): أداة أندرويد متعددة الاستخدامات للأشعة تحت الحمراء، البلوتوث و BLE،
NFC، الشبكات المحلية ومحاكاة الأجهزة، مع نظام إضافات بلغة Python. أغلب الأدوات ما تحتاجش روت. هذه النسخة
يشرف عليها [SilentC0bra](https://github.com/SilentC0bra) وتبقى تحت رخصة **GNU GPL v3.0** مع حفظ حقوق
المطوّر الأصلي.

اسم الحزمة: `com.silentcobra.scdolphy` · أندرويد 8.0 (API 26) فأكثر · تتثبت جنب Dolphy الأصلي.

## شنو تبدّل في هذه النسخة

مجموعة الأدوات من Dolphy 2.8 الأصلية. هذه النسخة تبدّل الهوية، تحيّد وحدات الإزعاج، وتزيد طبقة SC فوقها.

- **الهوية:** الاسم، اسم الحزمة، أيقونة SC (طبقات adaptive و monochrome، لكل الكثافات)، وثيم كحلي/سماوي
  افتراضي. باقي الألوان ومبدّل الثيم كما كانو.
- **بلا وحدات إزعاج.** مشوّش الأشعة، IR storm، سبام إعلانات BLE بكل أنواعه، bond spam، ضغط L2CAP،
  LAN chaos، خدمة السبام، الودجت، البلاطة، ووصلات الإضافات التي كانت تفتحها: **محذوفة من الكود**، ماشي مخفية.
  تبويب البلوتوث ولّى قائمة أدوات عادية.
- **واجهة عربية وفرنسية** فوق الإنجليزية والروسية الأصلية، والتطبيق يتبع لغة النظام في البداية، مع مبدّل
  لغة في الإعدادات. العربية تقلب الواجهة من اليمين لليسار.
- **الصفحة الرئيسية الذكية:** أدوات مفضلة بنجمة ذهبية، وبطاقة جاهزية الجهاز.
- **متجر إضافات SC** مستضاف في هذا الريبو، ومولّد إضافات بالذكاء الاصطناعي.
- **تقرير الجهاز، مفحص التحديثات** من إصدارات هذا الريبو، **والنسخ الاحتياطي والاسترجاع** للإعدادات
  والمفضلة وسجل NFC وقائمة الإضافات.

## الصفحة الرئيسية: التثبيت وجاهزية الجهاز

افتح تبويب **الوظائف** في الشريط السفلي (أيقونة القطعة). كل ما يلي في نفس الشاشة.

**كيف تثبّت أداة**

1. اضغط **مطولا** على بطاقة الأداة (في وضع البلاطات) أو على سطرها (في وضع القائمة).
2. يطلعلك منيو. اضغط **تثبيت**.
3. الأداة تطلع في الصف العلوي من نفس الشاشة، ومعاها **نجمة ذهبية** في ركن البطاقة (وفي وضع القائمة نجمة
   صغيرة قبل السهم).
4. باش تلغي التثبيت: اضغط مطولا مرة أخرى واختر **إلغاء التثبيت**.

الضغطة العادية تفتح الأداة؛ المنيو يجي غير بالضغط المطوّل. الصف المثبّت يحافظ على ترتيب التثبيت، يعني
الأدوات اللي تستعملها بزاف تبقى على بعد ضغطة وحدة.

**بطاقة جاهزية الجهاز**

فوق الصف المثبّت مباشرة، في أعلى نفس الشاشة، البطاقة تعرض واش الأدوات تقدر تدير في هذا التيليفون درك:
مُصدِر الأشعة تحت الحمراء، NFC (موجود وشاعل)، البلوتوث (مع إذن الاتصال في أندرويد 12+)، الموقع الدقيق،
وإذن NFC. كل سطر فيه علامة صح خضراء ولا خطأ أحمر مع سبب قصير، والعدّاد يقرا **n/m جاهز**. اضغط
**التفاصيل** باش تفتح تقرير الجهاز الكامل.

## الأدوات

- **الأشعة تحت الحمراء:** ريموتات Flipper والريموتات العامة، من قاعدة الأشعة المرفقة. تحتاج مُصدِر أشعة.
- **البلوتوث / BLE:** ماسح BLE (NRF)، دردشة Dolphy، كيبورد HID، أدوات السكوتر.
- **NFC:** قراءة وكتابة الوسوم، أدوات NFC.
- **الشبكة:** ماسح الشبكة المحلية، تشخيص الشبكة (ping، DNS، منافذ، TLS)، بث على تلفاز ذكي.
- **حزمة الشبكات:** تدقيق أمان الواي فاي، خريطة التغطية، جرد الأجهزة مع تنبيه الجديد، كاشف المتتبعات
  وكاشف الكاميرات المخفية (التفاصيل تحت).
- **ملفات Flipper:** صدّر ريموت محفوظ كـ`.ir`، استورد `.ir`/`.sub`/`.nfc`، شارك بالملف ولا بـQR، ونزّل آخر
  Flipper-IRDB للتطبيق (التفاصيل تحت).
- **أخرى:** أدوات QR، تقرير الجهاز، مولّد الإضافات.
- **الإضافات:** متجر SC وأي ملف `.dolphyplugin` تثبته.

## حزمة الشبكات

بطاقة وحدة في تبويب الوظائف تفتح خمس أدوات. كلها تخدم بالموجود في التيليفون، وما تبعث والو لوين ما كان.

- **تدقيق أمان الواي فاي:** التشفير (مفتوح، WEP، WPA، WPA2، WPA3)، WPS إذا التيليفون يعرضو، قوة الإشارة،
  واش القناة مزدحمة بالجيران، واش كاين واي فاي 5 GHz قوي في المدى، ونوع الحماية تاع كل شبكة قريبة.
- **خريطة التغطية:** شبكة 6×4. قف في البلاصة، اضغط الخانة، والتطبيق يجمع عشر قياسات على خمس ثواني ويلوّن
  الخانة. الخرائط المحفوظة تحفظ اسم الشبكة والتاريخ وعدد النقاط.
- **جرد الأجهزة:** يفحص شبكتك (الوصول، الاسم العكسي، فحص منافذ صغير)، يثبت كل جهاز شافو، ويعلّم الجديد.
  "انسى المعروفين" يعاود يبدا من الصفر.
- **كاشف المتتبعات:** يفحص إعلانات البلوتوث على AirTag و Tile و SmartTag و Chipolo و Google Fast Pair.
  الوسم اللي يبان بزاف على مدة دقائق يتعلّم عليه كاحتمال يتبعك.
- **كاشف الكاميرات المخفية:** يقلب على منافذ الكاميرات (RTSP 554/8554، Dahua 37777)، أسماء الأجهزة اللي
  تشبه الكاميرات، وأعلام الويب، ويكتب أسماء الواي فاي المشبوهة.

أدوات الشبكة تحتاج إذن الأجهزة القريبة والموقع، وكاشف المتتبعات يحتاج إذن البلوتوث، وما يشوفوش غير الأجهزة
اللي ترد: جهاز معزول في شبكة الضيوف ولا واحد يخفي الـping ما يبانش. نتائج الكاميرات مؤشرات ماشي دليل.

## متجر الإضافات

كتالوج المتجر في هذا الريبو: [`plugin-store/index.json`](plugin-store/index.json) والملفات في
[`plugin-store/plugins/`](plugin-store/plugins). التطبيق يقرا هذا الكتالوج افتراضيا. كتالوج المجتمع
(`krishna3163/Dolphy-app-Plugins`) يبقى متوفر كمصدر ثاني تبدّل ليه من شاشة المتجر.

الإضافات المرسلة في المتجر مراجعة وبأقل صلاحيات: Wi-Fi Scanner (`wifi`)، Radio Lab (`bluetooth`)،
Integration Hooks (بدون صلاحيات حساسة). كل عنصر في الكتالوج فيه اسم الملف وحجمه و SHA-256 والصلاحيات.

## مولّد الإضافات بالذكاء الاصطناعي

تفتحو من بطاقة **مولد الإضافات** في تبويب الوظائف. اكتب واش تحب بالعربية ولا الإنجليزية، اختر المزوّد،
وولّد.

- **المزوّدون:** Gemini و OpenAI و Claude، بواجهة وحدة، والموديل تختارو لكل مزوّد.
- **مفتاحك، وجهازك:** المولّد يحتاج مفتاحك أنت. الطريق المجاني هو Google AI Studio (طبقة Gemini المجانية،
  بلا بطاقة). المفاتيح تتخزن مشفرة بمفتاح AES-256 في Android keystore وفي هذا الجهاز برك. ماكانش مفتاح
  مدمج في التطبيق، وما يتنشرش والو غير للمزوّد اللي تخترو.
- **مراجعة قبل التشغيل:** الملف المولّد يتكتب في تخزين التطبيق الخاص، وما يتثبتش حتى تقرا الكود وتقرير
  الفحص وتضغط **موافق وثبّت**.
- **محلي فقط:** الإضافة المولدة تخدم في الجهاز اللي ولّدها. ما تتنشرش في المتجر وما تتشاركش خارج الجهاز؛
  الطريقين مسدودين في الكود.
- **بيئة صغيرة، ماشي قائمة كلمات ممنوعة:** الإضافة المولدة تخدم بمجموعة builtins مخفّضة في Python،
  وما تقدر تستورد غير `json, math, time, random, re, datetime, string, collections, itertools, functools`.
  وتعطى كائن API محدود يرسم شاشتها ويحفظ إعداداتها ويطلّع toast، وما عندو شيل ولا روت ولا Shizuku ولا
  انعكاس Java ولا ملفات ولا HTTP. `os`، `subprocess`، `socket`، `eval`، `exec`، `compile`، `getattr` و
  `open()` مرفوضين في الفحص وغائبين في وقت التشغيل. الإضافة المولدة ما تطلبش حتى صلاحية جهاز.
- **إخلاء المسؤولية:** المطوّر غير مسؤول عن أي استخدام غير قانوني للإضافات المولّدة.

## ملفات Flipper وقاعدة الأشعة

زوجهم في قسم الأشعة في تبويب الوظائف.

- **التصدير:** أي ريموت محفوظ يتكتب كملف Flipper `.ir` (مدخلات raw مع التردد ودورة العمل)، يتشارك من منيو
  النظام، ولا يبان كرمز QR. الريموت الكبير على QR يقولك ويوجهك للتصدير.
- **الاستيراد:** ملفات `.ir` و `.sub` و `.nfc` تتنقل لتخزين التطبيق، تتعرض بالنوع والحجم، تتقرا كنص، تتشارك
  ولا تتحذف. `.sub` و `.nfc` إدارة ملفات برك - التيليفون ماعندوش راديو sub-GHz، يعني يتعاملو معاهم وما
  يتبعتوش.
- **قاعدة الأشعة:** التطبيق فيه قاعدة صغيرة؛ "حدّث القاعدة" ينزّل [Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB)
  الحالية من GitHub لتخزين التطبيق، ومن بعد تقلب على الماركة ولا الموديل وتستورد أي ريموت لقائمتك. تنزيل
  عمومي مجاني، وتقدر تحذف النسخة المنزّلة وقت ما تحب.

## اللغات

الإنجليزية والعربية والفرنسية والروسية. التطبيق يتبع لغة النظام في أول تشغيل، وتبدّلها وقت ما تحب من
الإعدادات. العربية من اليمين لليسار. بعض نصوص الإضافات تبقى باللغة اللي جات بيها الإضافة.

## البناء

Kotlin + Jetpack Compose، Gradle 8.11.1، Android Gradle Plugin 8.9.1، Chaquopy مع Python 3.11. يُبنى
بـ SDK 36 ويستهدف SDK 36، وأقل نسخة أندرويد 8.0 (API 26). استعمل JDK 17 و Android SDK 36.

```sh
gradle :app:testDebugUnitTest :app:assembleRelease
```

المخرج في `app/build/outputs/apk/release/`. سير GitHub Actions
([`.github/workflows/build-release.yml`](.github/workflows/build-release.yml)) يشغّل نفس اختبارات الوحدة
ويبني الـAPK الموقّع.

التوقيع بمفتاح واحد لكل تطبيق، محفوظ في أسرار الـActions في الريبو برك. كل تحديث يحافظ على اسم الحزمة
ونفس شهادة التوقيع، يعني النسخ تتثبت فوق بعضاها.

## الرخصة والحقوق

- المشروع الأصلي: **Dolphy** للمطوّر [unvoiddd](https://github.com/unvoiddd)، رخصة GNU GPL v3.0.
- الأساس: **Dolphy 2.8** من الأرشيف الرسمي للمطوّر (حسابو في GitHub موقوف، يعني المصدر الأصلي ما يتلقاش).
- هذه النسخة: GNU GPL v3.0، شوف [LICENSE](LICENSE). حقوق unvoiddd محفوظة، ومصدر هذه النسخة يبقى عمومي.
- المجموعات المرفقة (مثل Flipper-IRDB) تبقى تحت رخصها وإشعاراتها.

## الاستعمال المسؤول

SC Dolphy لأجهزتك وشبكاتك، ولا اللي عندك إذن صريح تجربها. كل أداة إرسال هنا (أشعة، بلوتوث، NFC، شبكة)
تقدر تأثر على أجهزة ناس آخرين. وحدات الإزعاج تاع التطبيق الأصلي ماهيش في هذه النسخة، وما ترجعش.
