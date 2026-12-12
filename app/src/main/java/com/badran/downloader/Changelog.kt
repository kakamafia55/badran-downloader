package com.badran.downloader

/** The running version, and the short list of what changed in it. */
object AppInfo {
    const val VERSION = "1.5.11"
}

object Changelog {

    /** Shown once per version, right after the app opens on the new build. */
    fun notes(version: String): List<Pair<String, String>> = when {
        version == "1.5.11" -> listOf(
            "Account stories are off the home screen for now. The code is still there, ready to come back the moment the platforms answer." to
                "ستوري الحساب اتشال من الرئيسية مؤقتًا. الكود لسه موجود وجاهز يرجع أول ما المنصات تستجيب.",
            "A link that gives nothing now says why it may have given nothing, and the failure messages are in Arabic too instead of English only." to
                "الرابط اللي مفيش منه حاجة بقى يقول السبب المحتمل، ورسايل الفشل بقت بالعربي كمان مش إنجليزي بس."
        )
        version == "1.5.10" -> listOf(
            "Instagram opens the story viewer itself now, so the app reads the picture the viewer draws instead of the profile: the size filter no longer throws the story away, and the highest-resolution copy is the one saved." to
                "انستجرام بقى بيفتح عارض الستوري بنفسه، فالتطبيق بيقرا الصورة اللي العارض بيرسمها بدل البروفايل: فلتر المقاس مبقالوش بيرمي الستوري، وأعلى دقة هي اللي بتتحفظ.",
            "The account-stories card picks the platform with three icons instead of written names, with a violet frame on the chosen one." to
                "كارت ستوري الحساب بيختار المنصة بتلات أيقونات بدل الأسماء المكتوبة، والمختار عليه إطار بنفسجي."
        )
        version == "1.5.9" -> listOf(
            "Instagram sends the stories address to the profile, so the app now presses the story ring itself and then collects what the viewer draws." to
                "انستجرام بيحوّل رابط الستوري للبروفايل، فالتطبيق بقى يدوس على حلقة الستوري بنفسه وبعدين يجمع اللي بيتعرض.",
            "Profile thumbnails are no longer counted as stories: only large images and videos from the story viewer are listed, so the reel grid stops showing up as a story." to
                "صور شبكة البروفايل مبقتش تتحسب ستوري: بس الصور والفيديوهات الكبيرة من عارض الستوري هي اللي بتتسجل، فشبكة الريلز مبقتش تظهر كأنها ستوري.",
            "If pressing the ring does not open the viewer, the app asks Instagram's own stories endpoint with your session and lists what it returns." to
                "لو الضغط على الحلقة مفتحش العارض، التطبيق بيسأل endpoint الستوري بتاع انستجرام بجلستك وبيعرض اللي بيرجع.",
            "The platform picker in the account stories card is now three icons instead of written names, with a violet frame on the chosen one." to
                "اختيار المنصة في كارت ستوري الحساب بقى تلات أيقونات بدل الأسماء المكتوبة، والمختار عليها إطار بنفسجي."
        )
        version == "1.5.8" -> listOf(
            "Account stories open as a card right above the button: pick Instagram, Facebook or TikTok first, then type the account name (with or without @) or paste the full link, and the app collects from that platform." to
                "ستوري الحساب بقى كارت فوق الزرار: اختار انستجرام أو فيسبوك أو تيك توك الأول، وبعدها اكتب اسم الحساب (بـ@ أو من غيرها) أو الصق الرابط كامل، والتطبيق يجمع من المنصة دي.",
            "The stories page now gets your saved session before it loads, and Diagnostics records the page address, its title and what the page actually drew - so an empty result can be traced." to
                "صفحة الستوري بقت بتاخد جلستك قبل ما تتحمل، والتشخيص بيسجل عنوان الصفحة وعنوانها اللي ظاهر وإيه اللي الصفحة رسمته فعلاً - فالنتيجة الفاضية بقى ليها تفسير."
        )
        version == "1.5.7" -> listOf(
            "Type an account name in the link box and the app opens that account's stories, instead of telling you the name is not a link." to
                "لو كتبت اسم حساب في خانة اللينك، التطبيق بيفتح ستوري الحساب ده على طول، بدل ما يقولك إن الاسم مش رابط.",
            "Stories are listed the moment they appear instead of waiting out the whole window, and the message when there is nothing says the account has no active story." to
                "الستوري بيظهر أول ما يتلقط بدل ما يستنى المدة كلها، والرسالة لما مفيش حاجة بتقول إن الحساب مالوش ستوري نشط."
        )
        version == "1.5.6" -> listOf(
            "Account stories build the page from the name you type, and accept a full stories link pasted instead. A name that cannot be one is refused with a line, not opened." to
                "ستوري الحساب بيبني الصفحة من الاسم اللي تكتبه، وبيقبل رابط ستوري كامل لو لصقته. والاسم اللي مش صالح بيترفض برسالة بدل ما يفتح صفحة.",
            "The in-app browser no longer turns a bare word into a page: it says it is not a web address instead of showing Webpage not available." to
                "المتصفح جوه التطبيق مبقالوش بيحوّل كلمة لوحدها لصفحة: بيقول إنها مش عنوان موقع بدل شاشة Webpage not available."
        )
        version == "1.5.5" -> listOf(
            "Account stories now read the page the same way a photo post does: the app opens the account's stories page with your session, off screen, and lists everything it finds." to
                "ستوري الحساب بقى بيقرا الصفحة بنفس طريقة منشور الصور: التطبيق بيفتح صفحة ستوري الحساب بجلستك، من غير ما يعرضها، وبيعرض كل اللي لقاه.",
            "When nothing shows up, the message says so plainly instead of asking you to sign in again." to
                "لما مفيش حاجة تظهر، الرسالة بتقول كده بوضوح بدل ما تطلب منك تسجل دخول تاني."
        )
        version == "1.5.4" -> listOf(
            "The stray NUMBERS label is gone from the Stats screen, and the duplicate STORAGE and STATUSES labels that sat above their own titles are gone too." to
                "اتشالت كلمة NUMBERS الزيادة من شاشة الإحصائيات، وكمان STORAGE و STATUSES اللي كانوا مكررين فوق عناوينهم.",
            "Search works with Arabic now: the words reach the engine in a form it can read, so a name in Arabic finds that name instead of unrelated videos." to
                "البحث بقى شغال بالعربي: الكلام بيوصل للمحرك بشكل صحيح، فالاسم بالعربي بيلاقي الاسم بدل فيديوهات ملهاش علاقة.",
            "A playlist or a search result now downloads from its own address instead of a bare video id." to
                "أي فيديو من قائمة تشغيل أو من نتايج البحث بقى بيتحمّل من عنوانه الصح بدل رقم الفيديو لوحده."
        )
        version == "1.5.3" -> listOf(
            "File counts read correctly now: 1 file, 2 files, 9 files - not \"1 files\"." to
                "عدد الملفات بقى مظبوط: ملف واحد، ملفين، 9 ملفات - مش \"1 files\".",
            "The bottom bar steps out of the way on Stats, Storage, Statuses, the player and the platform screens, so it never shows the wrong tab." to
                "الشريط السفلي بيختفي في شاشات الإحصائيات والتخزين والحالات والمشغل والمنصات، فمش بيوري تبويب غلط."
        )
        version == "1.5.2" -> listOf(
            "The direct download link is kept only for public platforms (YouTube, X, Pinterest). Instagram, Facebook and TikTok posts keep their own link instead, because their media address expires within hours." to
                "رابط التحميل المباشر بقى بيتحفظ للمنصات العامة بس (يوتيوب و X وبينترست). منشورات انستجرام وفيسبوك وتيك توك بيفضل معاها لينك المنشور نفسه، لأن رابط الميديا بتاعهم بيخلص بعد ساعات.",
            "Old saved links from earlier versions are cleaned up on the first open." to
                "أي روابط قديمة متخزنة من نسخ سابقة بتتنضف أول ما التطبيق يفتح."
        )
        version == "1.5.1" -> listOf(
            "A screen for your numbers: how many videos, photos and audio files you saved, the size of each kind and the total, with a bar for each one." to
                "شاشة لأرقامك: كام فيديو وصورة وملف صوت حفظتهم، وحجم كل نوع والإجمالي، ومع كل نوع شريط بيوضح نسبته.",
            "The Stats button is at the top of the Downloads screen, and in Settings under Your numbers." to
                "زرار الإحصائيات في أعلى شاشة التحميلات، وكمان في الإعدادات تحت إحصائياتك.",
            "The app lock row now says plainly whether it is on or off and what it does." to
                "سطر قفل التطبيق بقى بيقول بوضوح هو مفعّل ولا متوقف وبيعمل إيه."
        )
        version == "1.5.0" -> listOf(
            "An account's stories: type the account name and the app lists its stories, you tick the ones you want and download them with the session you already signed in with." to
                "ستوري حساب كامل: اكتب اسم الحساب والتطبيق يعرض ستوريه، تعلّم على اللي عايزه وتنزله بالجلسة اللي مسجل بيها دخول.",
            "Preview before downloading: play the link inside the app and save nothing until you tap download." to
                "معاينة قبل التحميل: شغّل اللينك جوه التطبيق ومفيش حاجة بتتحفظ غير لما تدوس تحميل.",
            "When a link is in your clipboard, the app asks \"Download it?\" with one tap." to
                "لما يكون في لينك في الحافظة، التطبيق يسألك \"تحمّله؟\" بدوسة واحدة.",
            "Copy the direct download link from any finished download." to
                "انسخ رابط التحميل المباشر من أي تحميل خلص.",
            "Subtitles ride along when the site has them." to
                "الترجمة/السبتايتل بتنزل مع الفيديو لو الموقع فيه.",
            "Search YouTube from inside the app and download straight from the results." to
                "ابحث في يوتيوب من جوه التطبيق ونزّل من النتايج على طول.",
            "A small X inside the link box clears it in one tap, and only shows when there is something to clear." to
                "زرار X صغير جوه خانة اللينك بيمسحها بضغطة، وبيظهر بس لما يكون في كلام يتمسح."
        )
        version == "1.4.2" -> listOf(
            "Playlist downloads now use the quality you pick (1080p, 720p, 480p or MP3) instead of always the highest one." to
                "تحميل قوائم التشغيل بقى بالجودة اللي تختارها (1080p أو 720p أو 480p أو MP3) بدل ما كان بينزل أعلى جودة دايمًا.",
            "The quality sheet speaks Arabic too, like the rest of the app." to
                "شاشة الجودة بقت بتتكلم عربي كمان، زي باقي التطبيق."
        )
        version == "1.4.1" -> listOf(
            "YouTube works like every other platform again: the old refusal is gone, and a link downloads normally." to
                "يوتيوب رجع زي أي منصة تانية: رسالة الرفض القديمة اتشالت، واللينك بينزل عادي.",
            "If YouTube asks for verification, the app says so plainly instead of blaming the platform." to
                "لو يوتيوب طلب تحقق، التطبيق بيقول ده بصراحة بدل ما يلوم المنصة."
        )
        version == "1.4.0" -> listOf(
            "Pick the quality before downloading: 1080p, 720p, 480p or MP3 only." to
                "اختار الجودة قبل التحميل: 1080p أو 720p أو 480p أو MP3 بس.",
            "YouTube playlists: paste a playlist link and the app lists every video, with ticks, so you can download the ones you want or all of them." to
                "قوائم تشغيل يوتيوب: الصق لينك القائمة والتطبيق يعرض كل فيديو بعلامات اختيار، تنزل اللي عايزه أو كله.",
            "More than one link at a time goes into a queue and downloads in order." to
                "أكتر من لينك مرة واحدة بيدخلوا طابور وبينزلوا بالترتيب.",
            "A dropped connection retries by itself up to three times instead of failing." to
                "لو النت قطع، التحميل بيعيد المحاولة لوحده لحد 3 مرات بدل ما يفشل.",
            "X (Twitter) and Pinterest links are supported." to
                "لينكات X (تويتر) وبينترست بقت مدعومة."
        )
        version == "1.3.37" -> listOf(
            "The little bar under the name is now the start of a light that runs around BADRAN DOWNLOADER, over and over, for as long as the app is open." to
                "الشرطة الصغيرة تحت الاسم بقت بداية ضوء بيلف حوالين BADRAN DOWNLOADER، مرارًا، طول ما التطبيق فاتح.",
            "The extra line under the Downloads title is gone." to
                "الخط الزيادة اللي كان تحت عنوان التحميلات اتشال."
        )
        version == "1.3.36" -> listOf(
            "Only the post's own photos are collected now: the app reads inside the post itself, ignores avatars, icons and small renditions, and takes the sharpest version of each image." to
                "بقت صور المنشور نفسه بس: التطبيق بيقرا جوه المنشور، وبيتجاهل الأفاتار والأيقونات والنسخ الصغيرة، وبياخد أعلى جودة لكل صورة.",
            "Every photo you save now shows up in Recent and in Downloads, with its thumbnail, size and source, like any video." to
                "كل صورة بتحفظها بقت تظهر في Recent وفي التحميلات، بصورتها المصغرة وحجمها ومصدرها، زي أي فيديو.",
            "A violet light now travels around the name on the home screen, and a thin one runs under Downloads." to
                "بقى في ضوء بنفسجي بيلف حوالين الاسم في الرئيسية، وخط رفيع بيجري تحت Downloads."
        )
        version == "1.3.35" -> listOf(
            "Instagram and Facebook posts now open inside the app: the photos appear right under the fetch box, you tick the ones you want, and one button downloads them." to
                "منشورات انستجرام وفيسبوك بقت بتفتح جوه التطبيق: الصور بتظهر تحت مربع الفيتش، تعلّم على اللي عايزه، وزرار واحد بينزلهم.",
            "No platform page is shown and nothing to tap: the app reads the post off screen, then shows you the result." to
                "مفيش صفحة منصة بتظهر ومفيش خطوة زيادة: التطبيق بيقرا المنشور من غير ما يعرضه وبعدين بيوريك النتيجة.",
            "Tick more than one photo and download them together, or pick a video the same way." to
                "تقدر تعلّم على أكتر من صورة وتنزلهم مع بعض، أو تختار فيديو بنفس الطريقة."
        )
        version == "1.3.34" -> listOf(
            "Every photo and video the page carries now shows as a thumbnail. Tap the one you want, then SAVE - or SAVE ALL for the whole post." to
                "كل صورة وفيديو في الصفحة بقت بتظهر كصورة صغيرة. دوس على اللي عايزه وبعدين حفظ، أو حفظ الكل للمنشور كله.",
            "The app no longer waits on Instagram's media endpoint, which answers with a login page: a photo goes straight to the in-app page that works." to
                "التطبيق مبقالوش بيستنى endpoint انستجرام اللي بيرد بصفحة تسجيل دخول: الصورة بتروح مباشرة لصفحة التطبيق اللي شغالة."
        )
        version == "1.3.33" -> listOf(
            "Saving a photo now works: images go to Pictures/Badran, where Android allows them, and the file keeps its real format (png or jpg) instead of being renamed to jpg." to
                "حفظ الصور بقى شغال: الصور بتروح Pictures/Badran لأن أندرويد بيرفض مجلد Download للصور، والملف بيفضل بصيغته الحقيقية (png أو jpg) بدل ما يتسمى jpg غلط.",
            "When saving fails, the app now records the real reason in Diagnostics instead of saying only that it failed." to
                "لو الحفظ فشل، التطبيق بقى بيسجل السبب الحقيقي في التشخيص بدل ما يقول فشل وبس.",
            "The in-app page is now the way in for photos, and the button says Open it in the app." to
                "صفحة التطبيق بقت هي الطريق للصور، والزرار بقى اسمه افتح المنشور جوه التطبيق.",
            "Audio downloads now save under Music/Badran." to
                "تحميلات الصوت بقت بتتحفظ في Music/Badran."
        )
        version == "1.3.32" -> listOf(
            "Photos and carousels now come from Instagram's own media endpoint with your saved session: every image in the post is listed, and the one you pick is saved to the gallery." to
                "الصور والكاروسيل بقت بتيجي من endpoint انستجرام نفسه بجلستك المحفوظة: كل صورة في المنشور بتظهر، واللي تختارها بتتحفظ في المعرض.",
            "The in-app page now reads what it actually drew (image and video addresses) instead of the raw page, and shows how many items it found." to
                "صفحة التطبيق بقت بتقرا اللي اترسم فعلًا (عناوين الصور والفيديو) بدل الصفحة الخام، وبتقول كام عنصر لقت.",
            "When a photo still can't be read, the message says exactly that instead of the old video-only wording." to
                "لو الصورة لسه ما اتقريتش، الرسالة بتقول ده بالظبط بدل كلام الفيديو القديم."
        )
        version == "1.3.31" -> listOf(
            "Photo posts now download: when a link has no video, the app takes the largest image the page offers, saves it to the gallery and shows it in your downloads like anything else." to
                "منشورات الصور بقت بتتحمل: لو اللينك مفيش فيه فيديو، التطبيق بياخد أكبر صورة في الصفحة ويحفظها في المعرض وتظهر في التحميلات زي أي حاجة تانية.",
            "A photo no longer reads as an error. The card says Photo and the download works the same way." to
                "الصورة مبقتش تظهر كخطأ. الكارت بيقول Photo والتحميل بيشتغل بنفس الطريقة."
        )
        version == "1.3.30" -> listOf(
            "Signing out now deletes the saved session file and the browser copy of it, and a session that is no longer valid is removed when the app starts." to
                "تسجيل الخروج بقى بيمسح ملف الجلسة ونسخة المتصفح كمان، وأي جلسة باطلة بتتمسح أول ما التطبيق يفتح.",
            "When a story can't be read, a button opens it inside the app on your tap, and you can save it from there. Nothing is opened without you asking." to
                "لما الستوري ما يتقريش، فيه زرار بيفتحها جوه التطبيق لما تطلبه، وتقدر تحفظها من هناك. مفيش حاجة بتتفتح من غير طلبك.",
            "Every attempt starts from the link you shared: a target from an earlier link is never reused." to
                "كل محاولة بتبدأ من اللينك اللي انت شاركته، ومفيش هدف قديم بيتعاد استخدامه."
        )
        version == "1.3.29" -> listOf(
            "Instagram sign-in: the engine now sends the same browser identity the session was created with, so a saved session is accepted instead of refused." to
                "تسجيل دخول انستجرام: المحرك بقى بيبعت نفس هوية المتصفح اللي الجلسة اتعملت بيه، فالجلسة المحفوظة بتتقبل بدل ما تترفض.",
            "Diagnostics now shows the exact command sent to the engine, the cookie file it used, and every saved cookie's domain, name and expiry (no values)." to
                "التشخيص بقى بيوضح الأمر اللي اتبعت للمحرك، وملف الكوكيز المستخدم، وكل كوكي بالدومين والاسم والانتهاء (من غير قيم).",
            "The diagnostics log no longer repeats the same rejected link dozens of times." to
                "سجل التشخيص مش هيكرر نفس اللينك المرفوض عشرات المرات.",
            "The release tag now comes from the app version itself, so a build can never publish under the previous version's link." to
                "وسم الإصدار بقى بيتاخد من نسخة التطبيق نفسها، فمستحيل بناء يتنشر على لينك النسخة اللي قبلها."
        )
        version == "1.3.28" -> listOf(
            "One clean launch screen: the system splash holds until the app is drawn, then fades out. A link found on one platform can no longer resolve to a different one." to
                "شاشة بداية واحدة نضيفة: سبلاش النظام بيفضل لحد ما التطبيق يظهر وبعدها بيعمل fade. ولينك من منصة مش بيتحول لمنصة تانية.",
            "The home banner is bigger and brighter, on a soft violet gradient instead of flat black." to
                "البانر في الرئيسية بقى أكبر وأوضح، على تدرّج بنفسجي هادي بدل الأسود المسطح.",
            "If a share link can't be resolved, the app now hands the original link to the engine instead of stopping, and the sign-in screen says clearly whether the session was saved." to
                "لو اللينك ما اتحلّش، التطبيق بيبعت اللينك الأصلي للمحرك بدل ما يقف، وشاشة الدخول بتقول بوضوح هل الجلسة اتحفظت.",
            "Share-link reading now goes up to 3 MB of the page and stops at the first match, and the sign-in screen only reports success when a real session cookie exists." to
                "قراءة صفحة اللينك بقت لحد 3 ميجا وتوقف أول ما تلاقي اللينك، وشاشة الدخول مش بتقول تم غير لما الجلسة تكون موجودة فعلًا.",
            "Cookies fix: the saved Instagram/Facebook session is flushed, checked for a real session cookie, and passed to the downloader. Settings no longer says connected without one." to
                "إصلاح الكوكيز: الجلسة بتتحفظ صح، وبتتأكد إن فيها sessionid، وبتتبعت للتحميل. والإعدادات مش هتقول متصل من غير جلسة حقيقية.",
            "The engine line is gone from the home screen, and the copyright now reads ENG-Mohamed Badran © <year>." to
                "سطر المحرك اتشال من الرئيسية، والحقوق بقت ENG-Mohamed Badran © السنة.",
            "In-app updates fixed: GitHub redirects are followed properly and a failed download now says why." to
                "تحديث التطبيق من جواه اتصلّح: بيتابع تحويلات GitHub صح، ولو التنزيل فشل بيقول السبب.",
            "New app icon: the same mark, 10% thinner, with a cleaner notification icon and a refreshed splash." to
                "أيقونة جديدة: نفس العلامة بس أنحف 10%، مع أيقونة إشعار أنضف وشاشة بداية محدّثة.",
            "Sharing opens a small popup right above the share button with the app icons, instead of a bottom sheet." to
                "المشاركة بقت بوب-أب صغيرة فوق زرار الشير فيها أيقونات التطبيقات، بدل الشيت اللي تحت.",
            "Fixed: WhatsApp, Instagram, Facebook and TikTok buttons were missing from the share sheet on Android 11 and newer." to
                "إصلاح: زراير واتساب وانستجرام وفيسبوك وتيك توك كانت مش ظاهرة في شيت الشير على أندرويد 11 وأحدث.",
            "The home banner is smaller, and the copyright line now sits at the end of the home page too." to
                "البانر بقى أصغر، وسطر الحقوق بقى في آخر الصفحة الرئيسية كمان.",
            "Coming back from the background no longer freezes: the biometric check no longer runs on the main thread." to
                "الرجوع من الخلفية مش بيعلّق التطبيق: فحص البصمة مش بيشتغل على الـmain thread.",
            "Story sharing to Instagram and Facebook now checks the video and converts it to MP4 H.264/AAC first, so it stops hanging. Videos over 60 seconds say so instead of waiting." to
                "شير الستوري لانستجرام وفيسبوك بقى بيفحص الفيديو ويحوّله MP4 H.264/AAC الأول، فمش بيعلّق. والفيديو الأطول من 60 ثانية بيقولك بصراحة.",
            "The full horizontal logo now sits at the top of the home screen as a clean banner." to
                "الشعار الأفقي بقى بانر في أعلى الصفحة الرئيسية.",
            "New logo everywhere: launcher icon, splash screen, the mark at the top of the app, and a clean notification icon." to
                "اللوجو الجديد في كل حتة: أيقونة التطبيق، شاشة البداية، العلامة فوق التطبيق، وأيقونة إشعار نضيفة.",
            "Sharing opens a small sheet inside the app with WhatsApp, Instagram story, Facebook story and TikTok, each sent the way that app expects." to
                "المشاركة بقت شيت جوه التطبيق فيه واتساب وستوري انستجرام وستوري فيسبوك وتيك توك، وكل واحد بيتبعت بالطريقة اللي بيطلبها.",
            "Share links are followed to the real post with a plain web request only - the app never opens the platform inside itself." to
                "لينكات الشير بتتوصل للبوست الحقيقي بطلب ويب عادي بس - التطبيق مش بيفتح المنصة جوه نفسه أبدًا.",
            "Copyright line at the end of Settings, with the year taken from the phone." to
                "سطر حقوق النشر في آخر الإعدادات، والسنة بتتقرأ من تاريخ الموبايل.",
            "Sharing fixed: videos are sent as real mp4 video, so Instagram, WhatsApp and stories accept them." to
                "المشاركة اتصلحت: الفيديو بيتبعت mp4 حقيقي، فواتساب وإنستجرام والستوري بيقبلوه.",
            "Every video download is checked for a real video track before it is saved." to
                "كل تحميل فيديو بيتأكد إن فيه صورة متحركة فعلًا قبل ما يتحفظ.",
            "The downloads list was rebuilt: long-press any download for share, copy link, rename or delete." to
                "قائمة التحميلات اتبنت من جديد: دوسة مطوّلة على أي تحميل تفتح مشاركة ونسخ اللينك وإعادة تسمية وحذف.",
            "Delete asks first, and removes the file from the phone as well." to
                "الحذف بيسأل الأول، وبيمسح الملف من الموبايل كمان.",
            "New: download count and used space at the top of the list." to
                "جديد: عدد التحميلات والمساحة المستخدمة فوق القائمة.",
            "New: press and hold the app icon for a Paste link shortcut." to
                "جديد: دوسة مطوّلة على أيقونة التطبيق فيها اختصار لصق لينك."
        )
        version == "1.3.5" -> listOf(
            "Sharing fixed: videos are sent as real mp4 video, so Instagram, WhatsApp and stories accept them." to
                "المشاركة اتصلحت: الفيديو بيتبعت mp4 حقيقي، فواتساب وإنستجرام والستوري بيقبلوه.",
            "Every video download is checked for a real video track before it is saved." to
                "كل تحميل فيديو بيتأكد إن فيه صورة متحركة فعلًا قبل ما يتحفظ.",
            "The downloads list was rebuilt: long-press any download for share, copy link, rename or delete." to
                "قائمة التحميلات اتبنت من جديد: دوسة مطوّلة على أي تحميل تفتح مشاركة ونسخ اللينك وإعادة تسمية وحذف.",
            "Delete asks first, and removes the file from the phone as well." to
                "الحذف بيسأل الأول، وبيمسح الملف من الموبايل كمان.",
            "New: download count and used space at the top of the list." to
                "جديد: عدد التحميلات والمساحة المستخدمة فوق القائمة.",
            "New: this screen, so you can see what changed after every update." to
                "جديد: الشاشة دي، عشان تشوف اللي اتغير بعد كل تحديث.",
            "New: press and hold the app icon for a Paste link shortcut." to
                "جديد: دوسة مطوّلة على أيقونة التطبيق فيها اختصار لصق لينك."
        )
        else -> emptyList()
    }
}
