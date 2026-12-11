package com.badran.downloader

/** The running version, and the short list of what changed in it. */
object AppInfo {
    const val VERSION = "1.3.8"
}

object Changelog {

    /** Shown once per version, right after the app opens on the new build. */
    fun notes(version: String): List<Pair<String, String>> = when {
        version == "1.3.8" -> listOf(
            "Share links (instagram.com/share, vm.tiktok.com) now open the real post, even when the platform only jumps to it in a browser." to
                "لينكات الشير (instagram.com/share و vm.tiktok.com) بتوصل للبوست الحقيقي، حتى لو المنصة بتنقل له جوه المتصفح بس.",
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
