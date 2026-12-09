package com.example.data.model

/**
 * Structural definitions for Kermanshah Music Community Organizations Platform (BTMO).
 * Zero fabricated personal identities, zero fake social handles, zero BETMO/بهتما occurrences.
 */
object SeedData {

    const val DEFAULT_PHONE = "+989183596901"

    val defaultContactSettings = ContactSettings(
        id = "default",
        academyName = "MOK | تشکل‌های موسیقی کرمانشاه",
        teacherName = "",
        primaryPhone = DEFAULT_PHONE,
        supportText = "هرجا سؤال یا مشکلی داشتید، با ما تماس بگیرید.",
        aboutText = "MOK پیونددهنده، راهنما و زیرساخت ارتباطی تشکل‌های مستقل موسیقی کرمانشاه است؛ هر تشکل هویت مستقل خود را دارد.",
        workingHours = "",
        address = "کرمانشاه — دانشگاه آزاد اسلامی و تشکل‌های همکار",
        socialLinks = ""
    )

    val defaultOrganizations: List<OrganizationItem> = listOf(
        OrganizationItem(
            id = "org_student_school",
            name = "انجمن موسیقی دانش‌آموزی",
            shortTitle = "انجمن دانش‌آموزی",
            categoryType = "انجمن",
            description = "تشکل مستقل دانش‌آموزان علاقه‌مند و مستعد موسیقی در استان کرمانشاه برای شناسایی، هدایت، معرفی و اجرای آثار دانش‌آموزی.",
            services = "معرفی گروه‌های دانش‌آموزی، اتصال به سفیران مدارس، هماهنگی اجرا در شب‌های موسیقی کرمانشاه و پیوند با سرای نوازندگان.",
            activities = "اجراهای فصلی مدارس، هم‌نوازی گروهی و شرکت در طرح‌های استعدادیابی.",
            contactInfo = "از طریق دبیرخانه انجمن یا پشتیبانی مرکزی MOK",
            membershipLink = "",
            sectorKey = "STUDENT_SCHOOL",
            sortOrder = 1,
            active = true
        ),
        OrganizationItem(
            id = "org_university_student",
            name = "انجمن موسیقی دانشجویی",
            shortTitle = "انجمن دانشجویی",
            categoryType = "انجمن",
            description = "کانون مستقل دانشجویان فعال موسیقی در دانشگاه‌های کرمانشاه جهت برگزاری اجراهای دانشگاهی، نشست‌های تخصصی و تولید آثار گروهی.",
            services = "تخصیص پلاتو تمرین، هماهنگی اجراهای دانشجویی، دسترسی به کلوب‌ها و بخش تخصصی.",
            activities = "کنسرت‌های دانشجویی، پژوهش موسیقی و کارگاه‌های تحلیلی.",
            contactInfo = "از طریق کانون‌های موسیقی دانشگاهی یا پشتیبانی MOK",
            membershipLink = "",
            sectorKey = "UNIVERSITY",
            sortOrder = 2,
            active = true
        ),
        OrganizationItem(
            id = "org_civic",
            name = "انجمن موسیقی شهروندی",
            shortTitle = "انجمن شهروندی",
            categoryType = "انجمن",
            description = "شبکه آزاد شهروندان، مخاطبان و فعالان مستقل موسیقی کرمانشاه برای مشارکت در رویدادها، پویش‌های اجتماعی و برنامه‌های فرهنگی.",
            services = "معرفی برنامه‌های شهری، عضویت شهروندی، دسترسی به برگریزان و ثبت‌نام تماشاگران.",
            activities = "شب‌های موسیقی کرمانشاه، پویش‌های رنگی و هم‌افزایی فرهنگی.",
            contactInfo = "پشتیبانی تشکل‌های موسیقی کرمانشاه",
            membershipLink = "",
            sectorKey = "CIVIC",
            sortOrder = 3,
            active = true
        ),
        OrganizationItem(
            id = "org_institutes",
            name = "آموزشگاه‌های آزاد موسیقی",
            shortTitle = "آموزشگاه‌های آزاد",
            categoryType = "آموزشگاه",
            description = "شبکه آموزشگاه‌های آزاد موسیقی همکار در استان کرمانشاه جهت معرفی دوره‌ها، کارگاه‌ها و معرفی هنرجویان به صحنه‌های اجرا.",
            services = "اعلام کارگاه‌های تخصصی، معرفی هنرجویان به طرح‌ها و اتصال به خانه‌های تخصصی ساز.",
            activities = "برگزاری مسترکلاس‌ها و اجراهای هنرجویی.",
            contactInfo = "دفاتر آموزشگاه‌های همکار و پشتیبانی MOK",
            membershipLink = "",
            sectorKey = "INDEPENDENT",
            sortOrder = 4,
            active = true
        ),
        OrganizationItem(
            id = "org_azad_uni",
            name = "دانشگاه آزاد اسلامی",
            shortTitle = "دانشگاه آزاد اسلامی",
            categoryType = "دانشگاه",
            description = "فعالیت‌ها، کانون‌ها و برنامه‌های رسمی موسیقی در واحدهای دانشگاه آزاد اسلامی استان کرمانشاه.",
            services = "هماهنگی تالارها، کارگاه‌ها و حمایت از گروه‌های موسیقی دانشگاه آزاد.",
            activities = "جشنواره‌های دانشگاهی، شب‌های موسیقی و تولید آثار گروهی دانشجویی.",
            contactInfo = "حوزه فرهنگی دانشگاه آزاد اسلامی کرمانشاه",
            membershipLink = "",
            sectorKey = "UNIVERSITY",
            sortOrder = 5,
            active = true
        ),
        OrganizationItem(
            id = "org_azad_kanoon_honari",
            name = "کانون هنری دانشگاه آزاد",
            shortTitle = "کانون هنری دانشگاه آزاد",
            categoryType = "دانشگاه",
            description = "صفحه اختصاصی کانون هنری دانشگاه آزاد اسلامی کرمانشاه برای هماهنگی گروه‌های موسیقی دانشجویی، تمرین‌ها و اجراهای فرهنگی دانشگاهی.",
            services = "هماهنگی اجراهای دانشجویی، دسترسی به کلوب‌ها و سرای نوازندگان، عضویت عمومی و تخصصی دانشجویی.",
            activities = "جشنواره‌های دانشجویی، اجراهای صحنه‌ای و هم‌افزایی با تشکل‌های کرمانشاه.",
            contactInfo = "دبیرخانه کانون هنری دانشگاه آزاد اسلامی کرمانشاه",
            membershipLink = "",
            sectorKey = "UNIVERSITY",
            sortOrder = 6,
            active = true
        ),
        OrganizationItem(
            id = "org_applied_science",
            name = "دانشگاه علمی‌کاربردی",
            shortTitle = "دانشگاه علمی‌کاربردی",
            categoryType = "دانشگاه",
            description = "تشکل‌ها و گروه‌های مهارتی موسیقی در مراکز علمی‌کاربردی کرمانشاه با تمرکز بر مهارت اجرایی و تولید موسیقی.",
            services = "معرفی مراکز علمی‌کاربردی، کارگاه‌های مهارت‌محور و همکاری در پروژه‌های گروهی.",
            activities = "ورکشاپ‌های اجرایی، مستندسازی آثار و اتصال به کلوب‌ها و باشگاه‌های موسیقی.",
            contactInfo = "مراکز علمی‌کاربردی همکار در کرمانشاه",
            membershipLink = "",
            sectorKey = "UNIVERSITY",
            sortOrder = 7,
            active = true
        ),
        OrganizationItem(
            id = "org_musicians",
            name = "تشکل نوازندگان و موزیسین‌ها",
            shortTitle = "نوازندگان و موزیسین‌ها",
            categoryType = "تشکل تخصصی",
            description = "تشکل تخصصی نوازندگان، خوانندگان و موزیسین‌های استان کرمانشاه متصل به گروه‌نوازی، کلوب‌ها و سراهای نوازندگان.",
            services = "عضویت در گروه‌نوازی، دسترسی به کلوب‌های ۶ سبک و پیوند با ۹ سرای تخصصی ساز.",
            activities = "هم‌نوازی گروهی، پروژه مشترک، حضور در شب‌های موسیقی کرمانشاه و برگریزان.",
            contactInfo = "از طریق دبیرخانه تشکل نوازندگان یا پشتیبانی MOK",
            membershipLink = "",
            sectorKey = "MUSICIANS",
            sortOrder = 8,
            active = true
        )
    )

    val publicAssociationActivities: List<Pair<String, String>> = listOf(
        "معرفی و پیگیری فعالیت‌های هنری دانش‌آموزان" to "شناسایی و هدایت دانش‌آموزان علاقه‌مند به هنر موسیقی در مدارس و اتصال به انجمن‌های دانش‌آموزی.",
        "حمایت از شب‌های موسیقی کرمانشاه و اجراهای شهری" to "برگزاری اجراهای جمعی و معرفی آثار برگزیده هنرجویان و گروه‌های محلی برای عموم شهروندان.",
        "پویش‌های فرهنگی و آموزشی (اون با من و پویش‌های رنگی)" to "ترویج فرهنگ شنیداری، همبستگی هنری و کارگاه‌های آزاد آشنایی با سازها برای خانواده‌ها و علاقه‌مندان."
    )

    val defaultPositions: List<PositionConfig> = listOf(
        PositionConfig(
            id = "pos_public",
            positionKey = "PUBLIC",
            title = "جامعه عمومی",
            subtitle = "فضای یکپارچه برای دانش‌آموزان، والدین، دانشجویان، شهروندان و علاقه‌مندان",
            intro = "دسته‌بندی جامعه عمومی یک فضای واحد و یکپارچه برای تمامی شهروندان، دانش‌آموزان، والدین، دانشجویان، اعضای تشکل‌های آزاد و علاقه‌مندان موسیقی کرمانشاه است؛ با امکان مشاهده فضاها، رویدادها، کارگاه‌های آزاد، برگریزان، مراکز تخصصی و آشنایی با BTMO و ثبت‌نام تماشاگران.",
            conditions = "بدون نیاز به سابقه تخصصی؛ دسترسی به مشاهده فضاها و ثبت‌نام به‌عنوان تماشاگر (ثبت‌نام کارگاه‌ها، پویش‌ها و اجراهای اختصاصی محدود به دسته‌بندی‌های واجد شرایط است).",
            services = "مشاهده تالارها، کلوب‌ها، باشگاه‌ها، برگریزان، رویدادها و شب‌های موسیقی کرمانشاه، ثبت‌نام تماشاگر، مشاهده فعالیت‌های انجمن و آشنایی با BTMO.",
            sortOrder = 1,
            active = true
        ),
        PositionConfig(
            id = "pos_specialized",
            positionKey = "SPECIALIZED",
            title = "جامعه اختصاصی",
            subtitle = "مخصوص دانش‌آموزان واجد شرایط و مستعد موسیقی",
            intro = "دسته‌بندی جامعه اختصاصی منحصراً برای دانش‌آموزان واجد شرایط (دبستان، متوسطه اول و متوسطه دوم) طراحی شده است تا پس از ثبت مشخصات تحصیلی و بررسی مدارک، از خدمات ویژه دانش‌آموزی، کارگاه‌های تخصصی، پویش‌ها و طرح‌های استعدادیابی بهره‌مند شوند.",
            conditions = "ویژه دانش‌آموزان واجد شرایط در استان کرمانشاه؛ نیازمند ثبت مقطع تحصیلی، پایه، نام مدرسه، نوع مدرسه و شهر محل تحصیل و بررسی مدیریت (ثبت درخواست به معنای تأیید فوری نیست).",
            services = "خدمات ویژه دانش‌آموزی، دسترسی به کارگاه‌ها و پویش‌های اختصاصی، حضور در برنامه‌های تشکل دانش‌آموزی و آشنایی با BTMO.",
            sortOrder = 2,
            active = true
        ),
        PositionConfig(
            id = "pos_atlas",
            positionKey = "ATLAS",
            title = "اطلس هنرمندان",
            subtitle = "هنرجویان موسیقی مشغول آموزش خارج از BTMO",
            intro = "دسته‌بندی اطلس هنرمندان ویژه هنرجویانی است که در آموزشگاه‌ها یا نزد اساتید خارج از BTMO در حال فراگیری موسیقی هستند. دسترسی این دسته‌بندی نسبت به انجلسها محدودتر بوده و امکان مشاهده فضاها، تالارها، کلوب‌ها و فعالیت‌ها را دارد (ورود به چت کلوب‌ها مخصوص انجلسهاست).",
            conditions = "ثبت ساز تخصصی، مدت آموزش، محل آموزش و تشکل/مجموعه مقصد؛ بررسی و تعیین وضعیت توسط مدیریت انجام می‌شود.",
            services = "مشاهده تالارها، کلوب‌ها، سرای نوازندگان و فعالیت‌ها، حضور در رویدادها و کارگاه‌ها، به‌علاوه دسترسی به بخش آشنایی با BTMO.",
            sortOrder = 3,
            active = true
        ),
        PositionConfig(
            id = "pos_angels",
            positionKey = "ANGELS",
            title = "انجلسها (Angels)",
            subtitle = "اعضای فعال و تأییدشده BTMO با دسترسی کامل و دسته‌بندی رنگی",
            intro = "انجلسها دسته‌بندی اعضای فعال و تأییدشده BTMO با دسترسی کامل به تالارها، کلوب‌ها، گفتگوی کلوب‌ها، سرای نوازندگان، برگریزان، کارگاه‌ها و برنامه‌های انحصاری، پویش‌ها، طرح‌ها و مرکز مهارت‌آموزی موسیقی است.",
            conditions = "عضویت در انجلسها نیازمند ثبت درخواست تخصصی (ساز و سابقه موسیقی و تشکل وابسته)، بررسی و تأیید وضعیت کاربری و تعیین دسته رنگی انجلس (طلایی، قرمز، آبی، سبز یا تیره) توسط مدیریت است.",
            services = "دسترسی کامل به چت کلوب‌ها، مرکز مهارت‌آموزی و مدارک مهارتی، طرح‌های انحصاری، برنامه‌های ویژه انجلسها و آشنایی با BTMO.",
            sortOrder = 4,
            active = true
        )
    )

    val defaultFloors: List<ElevatorFloor> = listOf(
        ElevatorFloor(id = "floor_1", floorNumber = 1, title = "اجراها، تالارها، کلوب‌ها و باشگاه‌ها", sectionName = "اجراها", intro = "معرفی تالارهای اجرا، کلوب‌ها و باشگاه‌های موسیقی در کرمانشاه", services = "معرفی تالارها، کلوب‌ها، باشگاه‌ها و هماهنگی صحنه‌ها", audience = "جامعه عمومی، تخصصی و انجلسها", routeKey = "PERFORMANCES", sortOrder = 1, active = true),
        ElevatorFloor(id = "floor_2", floorNumber = 2, title = "سرای نوازندگان (خانه‌های ساز)", sectionName = "سرای نوازندگان", intro = "خانه‌های تخصصی ۹ ساز جهت هم‌نوازی، گفتگو و تولید اثر", services = "انتخاب خانه ساز اصلی و ورود به فضای تخصصی", audience = "نوازندگان و خوانندگان", routeKey = "SARAYE_NAVAZANDEGAN", sortOrder = 2, active = true),
        ElevatorFloor(id = "floor_3", floorNumber = 3, title = "کلوب‌ها و باشگاه‌های موسیقی", sectionName = "کلوب‌ها", intro = "کلوب سنتی، پاپ، راک، کلاسیک، تلفیقی و محلی و باشگاه‌های تخصصی", services = "آشنایی با کلوب‌ها و باشگاه‌ها (گفتگوی کلوب مخصوص انجلسها)", audience = "اعضای کلوب‌ها و انجلسها", routeKey = "CLUBS", sortOrder = 3, active = true),
        ElevatorFloor(id = "floor_4", floorNumber = 4, title = "تشکل‌های جامعه موسیقی", sectionName = "تشکل‌ها", intro = "انجمن‌های دانش‌آموزی، دانشجویی، شهروندی، آموزشگاه‌ها و دانشگاه‌ها", services = "معرفی تشکل‌های مستقل و ثبت درخواست عضویت", audience = "اعضا و متقاضیان عضویت", routeKey = "COMMUNITY", sortOrder = 4, active = true),
        ElevatorFloor(id = "floor_5", floorNumber = 5, title = "۴ دسته‌بندی و پورتال‌های ویژه", sectionName = "دسته‌بندی‌ها", intro = "جامعه عمومی، جامعه اختصاصی، اطلس هنرمندان و انجلسها", services = "تعیین دسته‌بندی، پورتال سفیران، اطلس و Golden Angels", audience = "تمامی کاربران", routeKey = "POSITIONS", sortOrder = 5, active = true),
        ElevatorFloor(id = "floor_6", floorNumber = 6, title = "برگریزان — اجراهای برتر ماه", sectionName = "برگریزان", intro = "نمایش برگزیدگان ماهانه، آرشیو ماه‌های گذشته و واکنش‌های مخاطبان", services = "مشاهده آثار برگزیده ماهانه و شرکت در رقابت ماهانه", audience = "عموم مخاطبان", routeKey = "BARG_RIZAN", sortOrder = 6, active = true),
        ElevatorFloor(id = "floor_7", floorNumber = 7, title = "برنامه‌ها: رویدادها، کارگاه‌ها، طرح‌ها و پویش‌ها", sectionName = "برنامه‌ها", intro = "شب‌های موسیقی کرمانشاه، کارگاه‌های رایگان و غیررایگان، ارک موسیقی و پویش‌ها", services = "ثبت‌نام شرکت‌کنندگان، تماشاگران، کارگاه‌ها و طرح‌ها", audience = "شرکت‌کنندگان و تماشاگران", routeKey = "PROGRAMS", sortOrder = 7, active = true),
        ElevatorFloor(id = "floor_8", floorNumber = 8, title = "گروه‌نوازی و پویش اون با من", sectionName = "گروه‌نوازی", intro = "ساختار چهارلایه گروه‌نوازی (Water، Crust، Mantle، Core) و پویش محوری «اون با من»", services = "انتخاب مسیر گروه‌نوازی و مشارکت در پویش‌های موسیقی", audience = "تمامی علاقه‌مندان و نوازندگان", routeKey = "BAND", sortOrder = 8, active = true),
        ElevatorFloor(id = "floor_9", floorNumber = 9, title = "فروشگاه‌ها و خدمات ساز", sectionName = "فروشگاه‌ها", intro = "معرفی مراکز تأمین ساز، تعمیرات و خدمات موسیقی", services = "آدرس، معرفی محصولات و ارتباط با فروشگاه‌ها", audience = "هنرجویان و نوازندگان", routeKey = "STORES", sortOrder = 9, active = true),
        ElevatorFloor(id = "floor_10", floorNumber = 10, title = "ARC MUSIC و مراکز همکار", sectionName = "ARC MUSIC", intro = "ساختار مستقل ARC MUSIC، مراکز همکار و مدارک موسیقی", services = "بخش‌های تخصصی ARC MUSIC و معرفی مراکز همکار", audience = "متقاضیان ویژه و سفیران", routeKey = "ARC_MUSIC", sortOrder = 10, active = true)
    )

    val defaultHouses: List<InstrumentHouse> = listOf(
        InstrumentHouse("house_violin", "خانه ویولن", "ویولن", "فضای تخصصی نوازندگان ویولن ایرانی و کلاسیک برای هم‌اندیشی و پروژه‌های مشترک.", "نوازندگان می‌توانند یک خانه ساز اصلی را برای فعالیت تخصصی و گفتگو انتخاب کنند.", "هماهنگ‌کننده خانه ویولن", "", 1, true),
        InstrumentHouse("house_piano", "خانه پیانو", "پیانو", "تجمع تخصصی پیانیست‌ها، آکومپانیمنت و تنظیم آثار گروهی.", "ویژه نوازندگان پیانو — گفتگو، تمرین مشترک و معرفی آثار به برگریزان.", "هماهنگ‌کننده خانه پیانو", "", 2, true),
        InstrumentHouse("house_guitar", "خانه گیتار", "گیتار", "فضای تخصصی گیتاریست‌های کلاسیک، فلامنکو، پاپ و الکتریک.", "اشتراک تکنیک، پارتیتور و تشکیل آنسامبل‌های گیتار.", "هماهنگ‌کننده خانه گیتار", "", 3, true),
        InstrumentHouse("house_flute", "خانه فلوت", "فلوت", "محفل نوازندگان فلوت و سازهای بادی چوبی جهت اجراهای مجلسی و ارکسترال.", "هماهنگی پارت‌های بادی برای پروژه‌های گروهی تشکل‌ها.", "هماهنگ‌کننده خانه فلوت", "", 4, true),
        InstrumentHouse("house_vocals", "خانه آواز و خوانندگان", "آواز", "فضای تخصصی خوانندگان موسیقی سنتی، پاپ، کلاسیک و کردی/محلی کرمانشاه.", "همکاری خوانندگان با خانه‌های ساز در تولید قطعات مشترک.", "هماهنگ‌کننده خانه آواز", "", 5, true),
        InstrumentHouse("house_santoor", "خانه سنتور", "سنتور", "محفل تخصصی سنتورنوازان موسیقی اصیل ایرانی و گروه‌نوازی سنتی.", "تبادل تجربه مضراب‌گذاری، کوک و اجرای گروهی.", "هماهنگ‌کننده خانه سنتور", "", 6, true),
        InstrumentHouse("house_tar_setar", "خانه تار و سه‌تار", "تار و سه‌تار", "فضای تخصصی نوازندگان تار و سه‌تار در ردیف‌نوازی و موسیقی معاصر.", "برگزاری هم‌نوازی‌ها و ارسال آثار تأییدشده به برگریزان.", "هماهنگ‌کننده خانه تار و سه‌تار", "", 7, true),
        InstrumentHouse("house_daf", "خانه دف", "دف", "کانون دف‌نوازان کرمانشاه برای گروه‌نوازی آیینی، مقامی و سنتی.", "تنظیم ریتم‌های گروهی و حضور در شب‌های موسیقی کرمانشاه.", "هماهنگ‌کننده خانه دف", "", 8, true),
        InstrumentHouse("house_percussion", "خانه سازهای کوبه‌ای", "سازهای کوبه‌ای", "فضای تخصصی نوازندگان تنبک، کاخن، درامز و پرکاشن.", "هماهنگی ریتم‌سکشن پروژه‌های موسیقی استان.", "هماهنگ‌کننده خانه کوبه‌ای", "", 9, true)
    )

    val defaultClubs: List<GenreClub> = listOf(
        GenreClub("club_traditional", "کلوب سنتی", "موسیقی سنتی", "گردهمایی علاقه‌مندان و گروه‌های موسیقی اصیل ایرانی و ردیف‌دستگاهی در کلوب‌ها و باشگاه‌ها.", "مشاهده فعالیت‌ها برای همه اعضا؛ اتاق گفتگوی کلوب ویژه اعضای تأییدشده انجلسها است.", "سرپرست کلوب سنتی", "", 1, true),
        GenreClub("club_pop", "کلوب پاپ", "موسیقی پاپ", "فضای تخصصی ترانه‌سرایی، آهنگسازی، تنظیم و اجرای موسیقی پاپ معاصر.", "تشکیل تیم‌های ترانه، ملودی و تنظیم در بستر تشکل‌ها (گفتگوی کلوب ویژه انجلسها).", "سرپرست کلوب پاپ", "", 2, true),
        GenreClub("club_rock", "کلوب راک", "موسیقی راک", "کانون گروه‌ها و علاقه‌مندان راک، آلترناتیو و موسیقی الکتریک.", "هماهنگی بندها، پلاتوهای تمرین و اجراهای باشگاهی (گفتگوی کلوب ویژه انجلسها).", "سرپرست کلوب راک", "", 3, true),
        GenreClub("club_classic", "کلوب کلاسیک", "موسیقی کلاسیک", "فضای تخصصی رپرتوار کلاسیک، موسیقی مجلسی و آنسامبل‌های سازی.", "تمرین مشترک رپرتوار و آماده‌سازی اجراهای تالاری (گفتگوی کلوب ویژه انجلسها).", "سرپرست کلوب کلاسیک", "", 4, true),
        GenreClub("club_fusion", "کلوب تلفیقی", "موسیقی تلفیقی", "آزمایشگاه تلفیق موسیقی ایرانی، کردی و سبک‌های جهانی.", "فرصت همکاری میان اعضای خانه‌های ساز مختلف (گفتگوی کلوب ویژه انجلسها).", "سرپرست کلوب تلفیقی", "", 5, true),
        GenreClub("club_folk", "کلوب محلی", "موسیقی محلی", "حفظ، بازآفرینی و اجرای موسیقی غنی بومی، مقامی و کردی کرمانشاه.", "پژوهش و اجرای آثار اصیل منطقه‌ای با نظارت تشکل‌ها (گفتگوی کلوب ویژه انجلسها).", "سرپرست کلوب محلی", "", 6, true)
    )

    val chatRules7: List<String> = listOf(
        "۱. احترام متقابل میان تمامی اعضا، اساتید و تشکل‌های جامعه موسیقی الزامی است.",
        "۲. موضوع گفتگو منحصراً باید مرتبط با موسیقی، آموزش، هماهنگی تمرین و تولید آثار باشد.",
        "۳. ارسال محتوای غیراخلاقی، توهین‌آمیز، سیاسی یا تبلیغات تجاری بدون هماهنگی ممنوع است.",
        "۴. رعایت حقوق مالکیت معنوی و ذکر نام صاحب اثر هنگام بازنشر فایل‌های صوتی و تصویری الزامی است.",
        "۵. هماهنگی تمرین‌های حضوری و تولید آثار گروهی باید در چارچوب و تحت نظارت تشکل تأییدشده انجام شود.",
        "۶. انتشار اطلاعات شخصی دیگران بدون رضایت صریح اکیداً ممنوع است.",
        "۷. پلتفرم حق نظارت، بررسی گزارش‌های تخلف و محدودسازی دسترسی کاربران متخلف را برای حفظ امنیت جامعه دارد."
    )

    val defaultChatRooms: List<ChatRoom> = listOf(
        ChatRoom(id = "room_house_violin", title = "گفتگوی خانه ویولن", roomType = "HOUSE", scopeKey = "house_violin", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_piano", title = "گفتگوی خانه پیانو", roomType = "HOUSE", scopeKey = "house_piano", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_guitar", title = "گفتگوی خانه گیتار", roomType = "HOUSE", scopeKey = "house_guitar", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_flute", title = "گفتگوی خانه فلوت", roomType = "HOUSE", scopeKey = "house_flute", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_vocals", title = "گفتگوی خانه آواز و خوانندگان", roomType = "HOUSE", scopeKey = "house_vocals", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_santoor", title = "گفتگوی خانه سنتور", roomType = "HOUSE", scopeKey = "house_santoor", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_tar_setar", title = "گفتگوی خانه تار و سه‌تار", roomType = "HOUSE", scopeKey = "house_tar_setar", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_daf", title = "گفتگوی خانه دف", roomType = "HOUSE", scopeKey = "house_daf", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_house_percussion", title = "گفتگوی خانه سازهای کوبه‌ای", roomType = "HOUSE", scopeKey = "house_percussion", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_traditional", title = "اتاق کلوب سنتی", roomType = "CLUB", scopeKey = "club_traditional", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_pop", title = "اتاق کلوب پاپ", roomType = "CLUB", scopeKey = "club_pop", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_rock", title = "اتاق کلوب راک", roomType = "CLUB", scopeKey = "club_rock", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_classic", title = "اتاق کلوب کلاسیک", roomType = "CLUB", scopeKey = "club_classic", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_fusion", title = "اتاق کلوب موسیقی تلفیقی", roomType = "CLUB", scopeKey = "club_fusion", memberIds = emptyList(), createdBy = "system", active = true),
        ChatRoom(id = "room_club_folk", title = "اتاق کلوب موسیقی محلی کرمانشاه", roomType = "CLUB", scopeKey = "club_folk", memberIds = emptyList(), createdBy = "system", active = true)
    )

    val defaultEventCategories: List<EventCategory> = listOf(
        EventCategory("cat_music_nights", "شب‌های موسیقی", "music-nights", "برنامه‌ها و رویدادهای صحنه‌ای شب‌های موسیقی کرمانشاه", "music_note", 1L, true),
        EventCategory("cat_festivals", "جشنواره‌های موسیقی", "festivals", "جشنواره‌های استانی، منطقه‌ای و تخصصی موسیقی", "celebration", 2L, true),
        EventCategory("cat_live_performances", "اجراهای زنده", "live-performances", "کنسرت‌ها، رسیتال‌ها و اجراهای صحنه‌ای مستقل", "mic", 3L, true),
        EventCategory("cat_halls_programs", "برنامه‌های تالارها", "halls-programs", "رویدادهای تالارهای فرهنگ و هنر و تالارهای همکار", "theater_comedy", 4L, true),
        EventCategory("cat_clubs_events", "رویدادهای باشگاه‌ها", "clubs-events", "برنامه‌های تخصصی باشگاه‌های موسیقی", "groups", 5L, true),
        EventCategory("cat_band_programs", "برنامه‌های گروه‌نوازی", "band-programs", "همایش‌ها و اجراهای گروه‌نوازی و آنسامبل‌ها", "library_music", 6L, true),
        EventCategory("cat_educational", "برنامه‌های آموزشی", "educational", "نشست‌ها و رویدادهای آموزشی عمومی و تخصصی", "school", 7L, true),
        EventCategory("cat_workshops_courses", "کارگاه‌ها و دوره‌ها", "workshops-courses", "مسترکلاس‌ها، کارگاه‌های مهارت‌آموزی و دوره‌های کاربردی", "cast_for_education", 8L, true),
        EventCategory("cat_free_chairs", "کرسی‌های آزاداندیشی", "free-chairs", "کرسی‌های گفتگو، نقد و بررسی و آزاداندیشی موسیقی", "forum", 9L, true),
        EventCategory("cat_other_cultural", "سایر رویدادهای فرهنگی و هنری", "other-cultural", "سایر برنامه‌های فرهنگی، هنری و اجتماعی مرتبط", "event", 10L, true)
    )

    val defaultHomeEventsDisplayConfig = HomeEventsDisplayConfig(
        showHomeWidget = true,
        primaryEventId = "event_kermanshah_nights",
        showPoster = true,
        showShortDescription = true,
        showLocation = true,
        showTicketButton = true,
        showRegistrationButton = true,
        showDetailsButton = true,
        infoBlockOrder = listOf("POSTER", "COUNTDOWN", "DESCRIPTION", "LOCATION", "ACTIONS")
    )

    val defaultEvents: List<MusicEvent> = listOf(
        MusicEvent(
            id = "event_kermanshah_nights",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            description = "رویداد دوره‌ای معرفی و اجرای مشترک گروه‌ها، تک‌نوازان و تشکل‌های موسیقی استان کرمانشاه با دو مسیر ثبت‌نام برای شرکت‌کنندگان اجرایی و تماشاگران.",
            location = "تالار فرهنگ و هنر کرمانشاه",
            dateText = "پنجشنبه ۲۲ خرداد",
            timeText = "۱۹:۳۰",
            artistsSummary = "نمایندگان خانه‌های ساز، کلوب‌ها و انجمن‌های همکار",
            imageUrl = "",
            registrationLink = "",
            videoLink = "",
            participantFormHint = "مشخصات ساز یا سبک، عنوان قطعه پیشنهادی و تشکل معرف خود را وارد کنید.",
            spectatorFormHint = "نام و نام خانوادگی، شماره تماس و تعداد همراهان برای رزرو صندلی تماشاگر.",
            status = EventLifecycleStatus.PUBLISHED.key,
            subtitle = "اجرای مشترک گروه‌ها و تشکل‌های موسیقی استان",
            shortDescription = "رویداد صحنه‌ای هم‌نوازی گروه‌های برتر تشکل‌ها، کلوب‌ها و باشگاه‌های موسیقی کرمانشاه در تالار اصلی.",
            categoryId = "cat_music_nights",
            organizer = "شورای هماهنگی تشکل‌های موسیقی کرمانشاه",
            organizationId = "org_civic",
            startEpochMs = System.currentTimeMillis() + 14L * 86_400_000L,
            endEpochMs = System.currentTimeMillis() + 14L * 86_400_000L + 3L * 3_600_000L,
            timezoneId = "Asia/Tehran",
            city = "کرمانشاه",
            fullAddress = "کرمانشاه — بلوار شهید بهشتی، مجتمع فرهنگ و هنر",
            venueNotes = "پذیرش شرکت‌کنندگان از ساعت ۱۸:۰۰ انجام می‌شود.",
            organizerPhone = "+989183596901",
            supportPhone = "+989183596901",
            ticketUrl = "https://mok.ir/tickets/kermanshah-nights",
            capacityText = "۴۵۰ نفر",
            attendanceConditions = "ثبت‌نام شرکت‌کننده ویژه اعضای تخصصی و تماشاگران برای عموم آزاد است.",
            registrationEnabled = true,
            priorityOrder = 1L,
            featuredOnHome = true,
            createdBy = "owner"
        )
    )

    val defaultWorkshops: List<Workshop> = listOf(
        Workshop(
            id = "ws_ensemble_kermanshah",
            title = "کارگاه رایگان هم‌نوازی و اصول اجرای صحنه‌ای",
            instructor = "اساتید همکار تشکل‌های کرمانشاه",
            free = true,
            priceText = "رایگان",
            dateText = "ثبت‌نام جاری",
            timeText = "۱۶:۰۰",
            location = "پلاتو مرکزی تشکل‌ها",
            conditions = "آزاد برای علاقه‌مندان و اعضای تشکل‌ها (آشنایی مقدماتی با یک ساز یا آواز)",
            description = "آماده‌سازی گروه‌ها و هنرجویان برای حضور در شب‌های موسیقی کرمانشاه و آشنایی با اجراهای گروهی.",
            active = true
        ),
        Workshop(
            id = "ws_free_rhythm_kermanshah",
            title = "کارگاه رایگان آشنایی با ریتم، دف و موسیقی بومی",
            instructor = "انجمن موسیقی شهروندی و دانش‌آموزی",
            free = true,
            priceText = "رایگان",
            dateText = "پنجشنبه‌ها — ثبت‌نام آزاد",
            timeText = "۱۵:۳۰",
            location = "تالار فرهنگ کرمانشاه",
            conditions = "رایگان و مناسب عموم علاقه‌مندان، دانش‌آموزان و خانواده‌ها",
            description = "نشست آموزشی و تجربه‌محور جهت آشنایی با وزن‌خوانی، ریتم‌های مقامی و هم‌خوانی.",
            active = true
        ),
        Workshop(
            id = "ws_sound_production",
            title = "کارگاه تخصصی صدابرداری و تولید اثر گروهی",
            instructor = "تیم فنی ARC MUSIC",
            free = false,
            priceText = "۹۵۰,۰۰۰ تومان (دارای گواهی مهارتی)",
            dateText = "دوره تخصصی ماهانه",
            timeText = "۱۷:۰۰",
            location = "استودیو همکار کرمانشاه",
            conditions = "ویژه اعضای جامعه اختصاصی، اطلس هنرمندان و انجلسهای تأییدشده",
            description = "آموزش عملی ضبط، میکس پایه و آماده‌سازی فایل نهایی برای انتشار در برگریزان.",
            active = true
        ),
        Workshop(
            id = "ws_paid_arrangement",
            title = "مسترکلاس آهنگسازی، تنظیم و پارتیتورنویسی",
            instructor = "مرکز مهارت‌آموزی موسیقی",
            free = false,
            priceText = "۱,۲۰۰,۰۰۰ تومان",
            dateText = "ظرفیت محدود — ثبت‌نام تخصصی",
            timeText = "۱۸:۳۰",
            location = "مرکز تخصصی موسیقی MOK",
            conditions = "مخصوص اعضای جامعه اختصاصی و انجلسها؛ با امکان دریافت مدرک مهارتی",
            description = "کارگاه پیشرفته تنظیم قطعات چندصدایی، ارکستراسیون و آماده‌سازی رپرتوار اجرایی.",
            active = true
        )
    )

    val defaultVenues: List<Venue> = listOf(
        Venue(
            id = "venue_club_traditional",
            venueType = "CLUB",
            genreKey = "traditional",
            name = "کلوب سنتی",
            activityType = "کلوب تخصصی ردیف و سازهای اصیل",
            address = "کرمانشاه — بخش کلوب‌های MOK",
            capacity = "۴۰ عضو فعال در هر نشست",
            styles = "ردیف‌دستگاهی، تار، سنتور، دف و آواز اصیل",
            upcomingPrograms = "نشست هم‌نوازی هفتگی و آماده‌سازی شب‌های موسیقی",
            description = "کلوب سنتی فضای گردهمایی نوازندگان و گروه‌های موسیقی اصیل است. مشاهده فضا برای اعضا آزاد بوده و گفتگوی کلوب ویژه اعضای تأییدشده انجلسهاست.",
            active = true
        ),
        Venue(
            id = "venue_club_pop",
            venueType = "CLUB",
            genreKey = "pop",
            name = "کلوب پاپ",
            activityType = "کلوب ترانه، ملودی و تنظیم معاصر",
            address = "کرمانشاه — بخش کلوب‌های MOK",
            capacity = "۴۵ عضو فعال",
            styles = "پاپ معاصر، کیبورد، گیتار، آواز پاپ",
            upcomingPrograms = "پروژه تولید تک‌آهنگ‌های گروهی",
            description = "بستر همکاری ترانه‌سرایان، خوانندگان و تنظیم‌کنندگان پاپ با پشتیبانی کلوب‌ها (اتاق گفتگو منحصراً ویژه انجلسها).",
            active = true
        ),
        Venue(
            id = "venue_club_rock",
            venueType = "CLUB",
            genreKey = "rock",
            name = "کلوب راک",
            activityType = "کلوب گروه‌ها و بندهای آلترناتیو و راک",
            address = "کرمانشاه — پلاتوی بندهای مستقل",
            capacity = "۳۰ عضو فعال",
            styles = "راک، آلترناتیو، گیتار الکتریک، بیس و درامز",
            upcomingPrograms = "تمرین و اجرای بندهای مستقل در شب‌های موسیقی",
            description = "مرکز هم‌اندیشی و تمرین بندهای راک کرمانشاه در چارچوب تشکل‌ها (گفتگوی کلوب منحصراً ویژه انجلسها).",
            active = true
        ),
        Venue(
            id = "venue_club_classic",
            venueType = "CLUB",
            genreKey = "classic",
            name = "کلوب کلاسیک",
            activityType = "کلوب آنسامبل و موسیقی مجلسی",
            address = "کرمانشاه — پلاتوی آنسامبل کلاسیک",
            capacity = "۳۵ عضو فعال",
            styles = "کوارتت زهی، پیانو، فلوت و رپرتوار کلاسیک",
            upcomingPrograms = "رسیتال فصلی و تمرین ارکستر مجلسی",
            description = "فضای تخصصی مطالعه و اجرای رپرتوار کلاسیک برای هنرجویان و نوازندگان.",
            active = true
        ),
        Venue(
            id = "venue_society_traditional",
            venueType = "SOCIETY",
            genreKey = "traditional",
            name = "باشگاه موسیقی سنتی",
            activityType = "باشگاه شبکه‌سازی و برنامه‌ریزی گروه‌های سنتی",
            address = "کرمانشاه — دبیرخانه تشکل‌های سنتی",
            capacity = "گروه‌های تأییدشده تشکل‌ها",
            styles = "تولید اثر گروهی، هم‌نوازی‌های استانی",
            upcomingPrograms = "معرفی گروه‌های جدید به تالار فرهنگ و برگریزان",
            description = "باشگاه موسیقی سنتی مسئول ساماندهی گروه‌های هم‌نواز، پشتیبانی تمرینی و پیوند با سایر تشکل‌هاست.",
            active = true
        ),
        Venue(
            id = "venue_society_pop",
            venueType = "SOCIETY",
            genreKey = "pop",
            name = "باشگاه موسیقی پاپ",
            activityType = "باشگاه حمایت از تیم‌های تولید و اجرای پاپ",
            address = "کرمانشاه — مجتمع تشکل‌های همکار",
            capacity = "تیم‌های اجرایی پاپ",
            styles = "تنظیم گروهی، اجرای زنده و استیج",
            upcomingPrograms = "جشنواره فصلی پاپ دانشجویی و شهروندی",
            description = "باشگاه موسیقی پاپ پیونددهنده خوانندگان، نوازندگان و استودیوهای همکار در تمام تشکل‌هاست.",
            active = true
        ),
        Venue(
            id = "venue_society_rock",
            venueType = "SOCIETY",
            genreKey = "rock",
            name = "باشگاه موسیقی راک",
            activityType = "باشگاه پشتیبانی پلاتو و تجهیزات گروه‌های راک",
            address = "کرمانشاه — پلاتوی تخصصی گروه‌نوازی",
            capacity = "گروه‌های ۳ تا ۶ نفره",
            styles = "راک، فیوژن، پرکاشن و امپلیفایر",
            upcomingPrograms = "رقابت ماهانه گروه‌های منتخب در برگریزان",
            description = "باشگاه موسیقی راک خدمات رزرو پلاتو، هماهنگی صدابرداری و اتصال گروه‌های موسیقی راک به اجراهای رسمی را فراهم می‌کند.",
            active = true
        )
    )

    val defaultMediaItems: List<MediaItem> = listOf(
        MediaItem(
            id = "media_kermanshah_showcase_1",
            title = "گزیده هم‌نوازی شب‌های موسیقی کرمانشاه",
            description = "اجرای منتخب گروه‌های مشترک خانه‌های ساز و کلوب محلی.",
            mediaType = "APARAT",
            sourceUrl = "https://www.aparat.com",
            embedUrl = "",
            thumbnailUrl = "",
            duration = "۰۴:۳۰",
            categoryId = "menu_barg_rizan",
            sourceSection = "رویدادها",
            instrumentTag = "دف و تار",
            genreTag = "موسیقی محلی",
            viewCount = 148L,
            approved = true,
            featured = true,
            active = true,
            sortOrder = 1L
        )
    )

    // Strictly empty until Admin explicitly adds real platform links in Admin Panel
    val defaultSocialLinks: List<SocialLinkItem> = emptyList()

    val mainMenuCategories: List<CategoryNode> = listOf(
        CategoryNode("menu_community", "", "MAIN_MENU", "تشکل‌ها", "community", "بخش تولید و ارائه (گروه‌نوازی، کلوب، سرا) و بخش تجربه موسیقی (باشگاه) در انجمن‌های دانش‌آموزی، دانشجویی، شهروندی و آزاد", "", 1, true),
        CategoryNode("menu_stores", "", "MAIN_MENU", "فروشگاه‌ها", "stores", "معرفی فروشگاه‌های ساز، تجهیزات و لوازم موسیقی", "", 2, true),
        CategoryNode("menu_music_services", "", "MAIN_MENU", "مراکز خدمات موسیقی", "music-services", "سفارش نقاشی روی ساز، خدمات خانه‌کاری برای نوازندگان، اکسسوری‌های دارای طرح موسیقی و خدمات همکار", "", 3, true),
        CategoryNode("menu_houses", "", "MAIN_MENU", "سراهای نوازندگان", "houses", "خانه‌های تخصصی ۹ ساز برای هم‌نوازی، تمرین و تولید اثر", "", 4, true),
        CategoryNode("menu_clubs", "", "MAIN_MENU", "کلوب‌ها", "clubs", "کلوب‌های سنتی، پاپ، راک، کلاسیک، تلفیقی و محلی", "", 5, true),
        CategoryNode("menu_performances", "", "MAIN_MENU", "اجراها و فضاها", "performances", "بخش اجرا شامل تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها + برگریزان", "", 6, true),
        CategoryNode("menu_programs", "", "MAIN_MENU", "برنامه‌ها", "programs", "شب‌های موسیقی کرمانشاه، کارگاه‌ها، پویش اون با من، ARC MUSIC و کلینیک موزیک", "", 7, true)
    )

    val homeInstrumentCategories: List<CategoryNode> = listOf(
        CategoryNode("inst_violinists", "menu_home", "HOME_INSTRUMENT", "ویولن و ویولنیست‌ها", "violinists", "معرفی نوازندگان ویولن و خانه تخصصی ویولن", "", 1, true),
        CategoryNode("inst_pianists", "menu_home", "HOME_INSTRUMENT", "پیانو و پیانیست‌ها", "pianists", "معرفی نوازندگان پیانو و خانه تخصصی پیانو", "", 2, true),
        CategoryNode("inst_guitarists", "menu_home", "HOME_INSTRUMENT", "گیتار و گیتاریست‌ها", "guitarists", "معرفی نوازندگان گیتار و خانه تخصصی گیتار", "", 3, true),
        CategoryNode("inst_flutists", "menu_home", "HOME_INSTRUMENT", "فلوت و فلوت‌نوازان", "flutists", "معرفی نوازندگان فلوت و خانه تخصصی فلوت", "", 4, true),
        CategoryNode("inst_singers", "menu_home", "HOME_INSTRUMENT", "آواز و خوانندگان", "singers", "معرفی خوانندگان و خانه تخصصی آواز", "", 5, true),
        CategoryNode("inst_santoor", "menu_home", "HOME_INSTRUMENT", "سنتورنوازان", "santoor-players", "معرفی نوازندگان سنتور و خانه تخصصی سنتور", "", 6, true),
        CategoryNode("inst_tar_setar", "menu_home", "HOME_INSTRUMENT", "تار و سه‌تارنوازان", "tar-setar-players", "معرفی نوازندگان تار و سه‌تار", "", 7, true),
        CategoryNode("inst_daf", "menu_home", "HOME_INSTRUMENT", "دف‌نوازان", "daf-players", "معرفی نوازندگان دف و گروه‌های مقامی", "", 8, true),
        CategoryNode("inst_percussion", "menu_home", "HOME_INSTRUMENT", "سازهای کوبه‌ای", "percussionists", "معرفی نوازندگان سازهای کوبه‌ای", "", 9, true)
    )

    // Note: مرکز مهارت‌آموزی موسیقی is deliberately REMOVED from general Community groups
    // and placed exclusively inside the Angels (انجلز) track!
    val communityGroups: List<CategoryNode> = listOf(
        CategoryNode("comm_student_school", "menu_community", "COMMUNITY_GROUP", "انجمن موسیقی دانش‌آموزی", "student-school-music", "شبکه معرفی و فعالیت‌های موسیقایی دانش‌آموزان", "", 1, true),
        CategoryNode("comm_university_student", "menu_community", "COMMUNITY_GROUP", "انجمن موسیقی دانشجویی", "university-student-music", "انجمن‌های موسیقی دانشجویی و رویدادهای دانشگاهی", "", 2, true),
        CategoryNode("comm_civic", "menu_community", "COMMUNITY_GROUP", "انجمن موسیقی شهروندی", "civic-music", "جامعه شهروندی علاقه‌مندان و فعالان موسیقی", "", 3, true),
        CategoryNode("comm_institutes", "menu_community", "COMMUNITY_GROUP", "آموزشگاه‌های آزاد موسیقی", "private-institutes", "معرفی آموزشگاه‌های آزاد موسیقی همکار", "", 4, true),
        CategoryNode("comm_azad_uni", "menu_community", "COMMUNITY_GROUP", "دانشگاه آزاد اسلامی", "azad-university", "فعالیت‌ها و برنامه‌های موسیقی در دانشگاه آزاد اسلامی", "", 5, true),
        CategoryNode("comm_applied_science", "menu_community", "COMMUNITY_GROUP", "دانشگاه علمی‌کاربردی", "applied-science-uni", "معرفی بخش‌ها و انجمن‌های موسیقی دانشگاه علمی‌کاربردی", "", 6, true)
    )

    val communitySubsections: List<Pair<String, String>> = listOf(
        "intro" to "معرفی",
        "atlas" to "اطلس",
        "membership" to "عضویت",
        "angels" to "انجلز (Angels)",
        "society" to "جامعه",
        "hall" to "گروه‌نوازی",
        "barg_rizan" to "برگریزان",
        "association" to "باشگاه",
        "club" to "کلوب"
    )

    val arcMusicSubsections: List<CategoryNode> = listOf(
        CategoryNode("arc_about", "menu_arc_music", "ARC_MUSIC", "شرح ARC MUSIC", "arc-about", "معرفی کامل ساختار، اهداف و مأموریت بخش مستقل ARC MUSIC", "", 1, true),
        CategoryNode("arc_departure", "menu_arc_music", "ARC_MUSIC", "عزیمت", "arc-departure", "اطلاعات، فراخوان‌ها و مسیرهای اجرایی برنامه عزیمت", "", 2, true),
        CategoryNode("arc_contest", "menu_arc_music", "ARC_MUSIC", "مسابقه", "arc-contest", "معرفی مسابقات موسیقی، شرایط شرکت و لینک‌های ثبت‌نام", "", 3, true),
        CategoryNode("arc_btmo_about", "menu_arc_music", "ARC_MUSIC", "شرح MOK", "arc-btmo-about", "آشنایی جامع با پلتفرم پیونددهنده MOK", "", 4, true),
        CategoryNode("arc_atlas_request", "menu_arc_music", "ARC_MUSIC", "تقاضای اطلس MOK", "arc-atlas-request", "فرم و اطلاعات ثبت تقاضای اطلس MOK", "", 5, true),
        CategoryNode("arc_angels_request", "menu_arc_music", "ARC_MUSIC", "تقاضای انجلز MOK", "arc-angels-request", "فرم و اطلاعات تقاضای عضویت و همکاری در انجلز MOK", "", 6, true),
        CategoryNode("arc_btmo_link", "menu_arc_music", "ARC_MUSIC", "لینک MOK", "arc-btmo-link", "لینک‌های رسمی و دسترسی سریع به سامانه‌های MOK", "", 7, true)
    )

    val venueTypes: List<Pair<String, String>> = listOf(
        "HALL" to "تالارها",
        "CLUB" to "کلوب‌ها",
        "SOCIETY" to "باشگاه‌ها",
        "HOUSE" to "خانه‌ها"
    )

    val performanceGenres: List<Pair<String, String>> = listOf(
        "intro" to "معرفی",
        "traditional" to "موسیقی سنتی",
        "pop" to "موسیقی پاپ",
        "pop_traditional" to "موسیقی پاپ سنتی",
        "rock" to "موسیقی راک",
        "classic" to "موسیقی کلاسیک",
        "fusion" to "موسیقی تلفیقی",
        "folk" to "موسیقی محلی",
        "chamber" to "موسیقی مجلسی",
        "general" to "عمومی"
    )

    val campaignColors: List<Triple<String, String, String>> = listOf(
        Triple("RED", "پویش قرمز (RED)", "پویش‌های قرمز و ویژه MOK"),
        Triple("DARK", "پویش تیره (DARK)", "پویش‌های تخصصی و شبانه DARK"),
        Triple("BLUE", "پویش آبی (BLUE)", "پویش‌های همبستگی و آموزشی BLUE"),
        Triple("GREEN", "پویش سبز (GREEN)", "پویش‌های نوآورانه و رشد سبز")
    )

    val adminPermissionOptions: List<Pair<String, String>> = listOf(
        "PAGES" to "تشکل‌ها، صفحات و طبقات",
        "MEDIA" to "برگریزان و آپارات",
        "EVENTS" to "رویدادها، کارگاه‌ها و ARC MUSIC",
        "EVENTS_VIEW" to "مشاهده رویدادها و جزئیات",
        "EVENTS_CREATE" to "ایجاد رویداد جدید",
        "EVENTS_EDIT" to "ویرایش رویداد و زمان‌بندی",
        "EVENTS_PUBLISH" to "انتشار، توقف یا لغو رویداد",
        "EVENTS_POSTERS" to "مدیریت پوستر و گالری رویدادها",
        "EVENTS_DELETE" to "حذف یا بایگانی رویداد",
        "ARTISTS" to "هنرمندان، خانه‌ها و کلوب‌ها",
        "VENUES" to "بخش اجرا (فضاها) و فروشگاه‌ها",
        "CAMPAIGNS" to "پویش‌ها و لینک‌ها",
        "REQUESTS" to "درخواست‌ها، سفیران و تخلفات",
        "TIMERS" to "شمارش معکوس رویدادها",
        "CHAIRS" to "کرسی‌های آزاداندیشی",
        "USERS" to "مدیریت کاربران و نقش‌ها"
    )

    val defaultProducts: List<ProductItem> = listOf(
        ProductItem(
            id = "prod_house_violin_pack",
            ownerType = "HOUSE",
            ownerId = "house_violin",
            ownerTitle = "خانه ویولن",
            title = "پکیج پارتیتور و هم‌نوازی ویولن کرمانشاه",
            description = "مجموعه برگزیده نت‌ها و اتودهای تمرین گروهی برای اعضای خانه ویولن.",
            productType = "DIGITAL",
            categoryTitle = "پارتیتور و آموزش",
            priceText = "رایگان برای اعضا",
            saleStatus = "AVAILABLE",
            published = true,
            featuredInBargRizan = true,
            showcaseCategory = "HOUSE",
            showcaseRank = 1L,
            sortOrder = 1L,
            active = true
        ),
        ProductItem(
            id = "prod_club_folk_album",
            ownerType = "VENUE",
            ownerId = "club_folk",
            ownerTitle = "کلوب موسیقی محلی و مقامی",
            title = "گزیده آثار هم‌نوازی کلوب موسیقی محلی",
            description = "مجموعه منتخب تولیدات صوتی و مستند اجرایی کلوب موسیقی محلی کرمانشاه.",
            productType = "DIGITAL",
            categoryTitle = "آثار کلوب‌ها",
            priceText = "استعلام / ویژه اعضا",
            saleStatus = "INQUIRY",
            published = true,
            featuredInBargRizan = true,
            showcaseCategory = "CLUB",
            showcaseRank = 1L,
            sortOrder = 2L,
            active = true
        ),
        ProductItem(
            id = "prod_hall_stage_pass",
            ownerType = "VENUE",
            ownerId = "hall_main",
            ownerTitle = "تالارهای همکار",
            title = "بسته خدمات صدابرداری و ضبط کنسرت تالار",
            description = "خدمات فنی و ضبط صحنه‌ای ویژه گروه‌های اجرایی در تالارهای معرفی‌شده MOK.",
            productType = "SERVICE",
            categoryTitle = "خدمات تالارها",
            priceText = "هماهنگی با دبیرخانه",
            saleStatus = "INQUIRY",
            published = true,
            featuredInBargRizan = true,
            showcaseCategory = "HALL",
            showcaseRank = 1L,
            sortOrder = 3L,
            active = true
        ),
        ProductItem(
            id = "prod_society_ensemble",
            ownerType = "ORG",
            ownerId = "org_university_student",
            ownerTitle = "باشگاه‌ها و تشکل‌های دانشجویی",
            title = "بسته تمرین گروهی باشگاه موسیقی",
            description = "تخصیص ساعات پلاتو و مشاوره تنظیم برای گروه‌های باشگاه‌های همکار.",
            productType = "SERVICE",
            categoryTitle = "خدمات باشگاه‌ها",
            priceText = "ویژه اعضا",
            saleStatus = "AVAILABLE",
            published = true,
            featuredInBargRizan = true,
            showcaseCategory = "SOCIETY",
            showcaseRank = 1L,
            sortOrder = 4L,
            active = true
        )
    )

    val defaultOunBaManConfig = OunBaManConfig()

    val defaultRegistrationFormConfig = RegistrationFormConfig(
        enabled = true,
        fields = listOf(
            RegistrationFormField(
                id = "city",
                label = "شهر / شهرستان",
                placeholder = "مثلاً کرمانشاه",
                fieldType = "TEXT",
                step = 2,
                required = false,
                active = true
            ),
            RegistrationFormField(
                id = "skill_level",
                label = "سطح آشنایی موسیقی",
                placeholder = "علاقه‌مند / هنرجو / نوازنده حرفه‌ای",
                fieldType = "SELECT",
                step = 2,
                required = false,
                options = listOf("علاقه‌مند و مخاطب", "هنرجوی مقدماتی", "نوازنده / خواننده متوسط", "حرفه‌ای / مدرس"),
                active = true
            )
        )
    )

    val talentPlanPaths: List<Triple<String, String, String>> = listOf(
        Triple("کشف استعداد", "مسیر اولیه برای شناسایی گرایش موسیقایی، شنیدار و توانایی‌های پایه بدون نیاز به پیش‌زمینه تخصصی.", "مناسب تازه‌واردان و دانش‌آموزان"),
        Triple("شکوفایی استعداد", "هدایت علاقه‌مندانی که تجربه مقدماتی دارند به سمت انتخاب ساز، گروه و تجربه اجرایی.", "مناسب هنرجویان فعال"),
        Triple("پرورش استعداد", "برنامه‌ریزی تمرینی، کارگاه‌های تخصصی و حضور در خانه‌های ساز، کلوب‌ها و باشگاه‌ها.", "مناسب اعضای مستعد تشکل‌ها"),
        Triple("ساخت استعداد", "تولید اثر گروهی، ضبط حرفه‌ای، آماده‌سازی صحنه و معرفی به برگریزان و رویدادها.", "مناسب گروه‌ها و آثار آماده اجرا")
    )

    val btmoWorldSubPages: List<Triple<String, String, String>> = listOf(
        Triple("btmo_halls", "بخش اجرا: تالارها، کلوب‌ها، باشگاه‌ها و خانه‌ها", "معرفی فضاهای اجرا و تقویم برنامه‌های موسیقی"),
        Triple("btmo_diploma", "مدارک و گواهینامه‌های موسیقی", "آشنایی با مراکز صادرکننده مدارک رسمی و مهارتی موسیقی")
    )

    val partnerCenters: List<PartnerCenterInfo> = listOf(
        PartnerCenterInfo(
            id = "center_azad_uni",
            name = "دانشگاه آزاد اسلامی — واحد کرمانشاه",
            badge = "مرکز همکار دانشگاهی",
            shortIntro = "میزبانی تالارهای اجرا، جشنواره‌های دانشجویی و کانون هنری موسیقی در همکاری با تشکل‌های استان.",
            servicesAndCertificates = "ارائه گواهی‌نامه‌های مهارتی دانشگاهی، صدابرداری سالن و حمایت از گروه‌های دانشجویی.",
            conditions = "عضویت در کانون هنری یا تشکل‌های همکار دانشجویی و ثبت‌نام در دوره‌های مصوب.",
            routeKey = "AZAD_KANOON",
            accentHex = 0xFF1F4E5F
        ),
        PartnerCenterInfo(
            id = "center_student_assoc",
            name = "انجمن موسیقی دانش‌آموزی کرمانشاه",
            badge = "مرکز همکار مدارس",
            shortIntro = "شبکه رسمی استعدادیابی و پیوند دانش‌آموزان علاقه‌مند به موسیقی با سفیران و رابطین مدارس.",
            servicesAndCertificates = "معرفی‌نامه اجرایی، کارگاه‌های رایگان استعدادیابی و صدور گواهی شرکت در رویدادهای دانش‌آموزی.",
            conditions = "ویژه دانش‌آموزان دبستان، متوسطه اول و متوسطه دوم دارای معرفی یا ثبت‌نام در جایگاه اختصاصی.",
            routeKey = "SECTOR_STUDENT",
            accentHex = 0xFF2D6A4F
        ),
        PartnerCenterInfo(
            id = "center_skill_music",
            name = "مرکز مهارت‌آموزی و دیپلم موسیقی MOK",
            badge = "مرکز تخصصی مهارت",
            shortIntro = "مسیر ساختاریافته ارزشیابی فنی، دوره‌های تخصصی نوازندگی/تنظیم و آماده‌سازی دیپلم مهارت موسیقی.",
            servicesAndCertificates = "ارزیابی سطح عملی و نظری، هدایت اساتید منتخب و معرفی به مراکز آزمون دیپلم مهارتی.",
            conditions = "ویژه اعضای تأییدشده جایگاه «انجلسها» (Angels) پس از بررسی پرونده هنری.",
            routeKey = "ANGELS_SKILL_CENTER",
            accentHex = 0xFF8C1D24
        )
    )

    val certIssuingCenters: List<CertificateCenterInfo> = listOf(
        CertificateCenterInfo(
            id = "cert_applied_science",
            centerName = "دانشگاه علمی‌کاربردی — مراکز فرهنگ و هنر کرمانشاه",
            certificateTypes = "مدارک پودمانی، کاردانی و گواهینامه‌های تخصصی اجرا و آهنگسازی",
            applicationsAndValue = "معتبر برای سوابق حرفه‌ای تدریس، همکاری با گروه‌های رسمی و ارتقای رزومه هنری.",
            conditions = "داشتن حداقل دیپلم متوسطه یا گذراندن پیش‌نیازهای عملی دوره.",
            applicationSteps = "۱. انتخاب دوره در بخش برنامه‌ها  ۲. تکمیل ثبت‌نام کارگاه/طرح  ۳. شرکت در ارزیابی پایانی مرکز."
        ),
        CertificateCenterInfo(
            id = "cert_skill_diploma",
            centerName = "مراکز مجاز دیپلم مهارتی موسیقی (درگاه انجلز)",
            certificateTypes = "دیپلم مهارت نوازندگی ساز ایرانی/کلاسیک، آواز و مبانی آهنگسازی",
            applicationsAndValue = "تکمیل واحدهای مهارتی آموزش و پرورش و دریافت گواهی صلاحیت عملی.",
            conditions = "تأیید عضویت در جایگاه انجلسها و گذراندن ساعات عملی تعیین‌شده.",
            applicationSteps = "۱. ثبت درخواست در بخش انجلز  ۲. تأیید وضعیت و تعیین دسته رنگی  ۳. ورود به مرکز مهارت‌آموزی و آزمون."
        )
    )

    val defaultInternalBanners: List<InternalBanner> = listOf(
        InternalBanner(
            id = "banner_kermanshah_nights",
            title = "فراخوان شب‌های موسیقی کرمانشاه",
            subtitle = "ثبت‌نام گروه‌های اجرایی (اعضای تخصصی/اطلس/انجلس) و تماشاگران عمومی هم‌اکنون فعال است.",
            ctaLabel = "مشاهده و ثبت‌نام",
            placement = "ALL",
            targetRouteKey = "PROGRAMS",
            accentColorHex = 0xFF8C1D24,
            active = true,
            sortOrder = 1L
        ),
        InternalBanner(
            id = "banner_barg_rizan_month",
            title = "برگزیدگان",
            subtitle = "اجرای برتر را ببینید، واکنش بفرستید و در رقابت انتخاب برترین گروه شرکت کنید.",
            ctaLabel = "ورود به برگریزان",
            placement = "HOME",
            targetRouteKey = "BARG_RIZAN",
            accentColorHex = 0xFF1F4E5F,
            active = true,
            sortOrder = 2L
        )
    )

    val defaultBargRizanMonths: List<Pair<String, String>> = listOf(
        "esfand_1404" to "اسفند ۱۴۰۴",
        "bahman_1404" to "بهمن ۱۴۰۴",
        "dey_1404" to "دی ۱۴۰۴"
    )

    val defaultBargRizanEntries: List<BargRizanMonthlyEntry> = listOf(
        BargRizanMonthlyEntry(
            id = "br_esfand_1",
            monthKey = "esfand_1404",
            monthTitle = "اسفند ۱۴۰۴",
            isCurrentMonth = true,
            performerOrGroupName = "گروه هم‌نوازان زاگرس (خانه دف و تار)",
            title = "اجرای برگزیده «آوای بیستون» — منتخب اسفند ۱۴۰۴",
            intro = "قطعه تلفیقی و مقامی اجراشده توسط اعضای کلوب محلی و کانون هنری دانشگاه آزاد در شب‌های موسیقی کرمانشاه.",
            fullStory = "این اثر حاصل ۸ هفته تمرین مشترک در پلاتوی تشکل‌های کرمانشاه است که با ترکیب تار، دف و سازهای کوبه‌ای توانست بالاترین امتیاز هیئت داوران و استقبال مخاطبان برگریزان را کسب کند.",
            organizationTitle = "کانون هنری دانشگاه آزاد اسلامی",
            genreOrInstrument = "موسیقی محلی و سنتی • دف و تار",
            mediaId = "media_kermanshah_showcase_1",
            videoUrl = "https://www.aparat.com",
            likesCount = 84,
            commentsCount = 1,
            emojiCounts = mapOf("👏" to 32, "🔥" to 24, "❤️" to 41, "🎉" to 19),
            status = "APPROVED"
        ),
        BargRizanMonthlyEntry(
            id = "br_esfand_2",
            monthKey = "esfand_1404",
            monthTitle = "اسفند ۱۴۰۴",
            isCurrentMonth = true,
            performerOrGroupName = "کوارتت زهی سرای ویولن",
            title = "اجرای مجلسی «سایه‌های پاییزی» — رقیب برتر ماه",
            intro = "هم‌نوازی چهارنفره اعضای خانه ویولن و کلوب کلاسیک با تنظیم اختصاصی برای شب‌های موسیقی.",
            fullStory = "گروه دانشجویی سرای نوازندگان با اجرای دقیق رپرتوار مجلسی، در میان آثار منتخب اسفند ۱۴۰۴ جای گرفت و آماده همکاری در رویداد بهاره است.",
            organizationTitle = "انجمن موسیقی دانشجویی",
            genreOrInstrument = "موسیقی کلاسیک • ویولن و ویولنسل",
            mediaId = "media_kermanshah_showcase_1",
            videoUrl = "https://www.aparat.com",
            likesCount = 61,
            commentsCount = 0,
            emojiCounts = mapOf("👏" to 21, "🔥" to 15, "❤️" to 29, "🎉" to 12),
            status = "APPROVED"
        ),
        BargRizanMonthlyEntry(
            id = "br_bahman_1",
            monthKey = "bahman_1404",
            monthTitle = "بهمن ۱۴۰۴",
            isCurrentMonth = false,
            performerOrGroupName = "بند پاپ-راک کرماشان",
            title = "برگزیده بهمن ۱۴۰۴: «گذر از سکوت»",
            intro = "اجرای زنده اعضای باشگاه موسیقی راک و پاپ در تالار علامه امینی.",
            fullStory = "برگزیده دور دوم برگریزان ماهانه که پس از کسب تأییدیه مدیریت و نظرسنجی اعضا، در آرشیو دائمی برگریزان ثبت شد.",
            organizationTitle = "تشکل‌های مستقل و کلوب راک",
            genreOrInstrument = "راک و پاپ • گیتار الکتریک و درامز",
            mediaId = "media_kermanshah_showcase_1",
            videoUrl = "https://www.aparat.com",
            likesCount = 112,
            commentsCount = 0,
            emojiCounts = mapOf("👏" to 48, "🔥" to 53, "❤️" to 64, "🎉" to 27),
            status = "APPROVED"
        ),
        BargRizanMonthlyEntry(
            id = "br_dey_1",
            monthKey = "dey_1404",
            monthTitle = "دی ۱۴۰۴",
            isCurrentMonth = false,
            performerOrGroupName = "آنسامبل دانش‌آموزی طاق‌بستان",
            title = "برگزیده دی ۱۴۰۴: هم‌نوازی سنتور و آواز دانش‌آموزی",
            intro = "اجرای منتخب دانش‌آموزان جایگاه اختصاصی در افتتاحیه فصلی برگریزان.",
            fullStory = "نخستین گروه دانش‌آموزی برگزیده برگریزان که از مسیر کشف و پرورش استعداد ارک موسیقی به صحنه اصلی راه یافت.",
            organizationTitle = "انجمن موسیقی دانش‌آموزی",
            genreOrInstrument = "موسیقی سنتی • سنتور و آواز",
            mediaId = "media_kermanshah_showcase_1",
            videoUrl = "https://www.aparat.com",
            likesCount = 95,
            commentsCount = 0,
            emojiCounts = mapOf("👏" to 40, "🔥" to 31, "❤️" to 52, "🎉" to 25),
            status = "APPROVED"
        )
    )

    val defaultBargRizanComments: List<BargRizanComment> = listOf(
        BargRizanComment(
            id = "brc_init_1",
            entryId = "br_esfand_1",
            userId = "system",
            userName = "هیئت هنری MOK",
            body = "تنظیم بسیار پخته و هم‌نوازی دقیق ریتم و ملودی؛ تبریک به اعضای گروه زاگرس.",
            createdAtText = "اسفند ۱۴۰۴"
        )
    )

    val arcCoreSections: List<Triple<String, String, String>> = listOf(
        Triple("arc_learning", "Learning — BTMO و آموزش", "مسیر شکوفایی، پرورش و ساخت استعداد متصل به آموزش و منابع BTMO"),
        Triple("arc_training", "Training — شب‌های موسیقی کرمانشاه و اجرا", "معرفی شب‌های موسیقی کرمانشاه، کارگاه‌های عملی و اتصال به کلوب‌ها، باشگاه‌ها، تالارها و سراها"),
        Triple("arc_branding", "Branding — برند BTMO و ارک موسیقی", "مسیر کشف استعداد و ارک موسیقی با هویت و برند حرفه‌ای BTMO")
    )

    data class OunBaManDarkGenre(
        val key: String,
        val title: String,
        val description: String,
        val subLevels: List<String> = emptyList()
    )

    val ounBaManDarkGenres: List<OunBaManDarkGenre> = listOf(
        OunBaManDarkGenre("traditional", "سنتی", "ردیف‌نوازی، سازهای اصیل ایرانی و هم‌نوازی مقامی"),
        OunBaManDarkGenre("pop", "پاپ", "ملودی‌پردازی، تنظیم معاصر، ترانه و اجرای صحنه‌ای"),
        OunBaManDarkGenre("rock", "راک", "گروه‌نوازی الکتریک، آلترناتیو و تنظیم گروه‌های مستقل"),
        OunBaManDarkGenre("folk", "محلی", "موسیقی بومی و کردی کرمانشاه در رده‌های سنی مستقل", listOf("کودک", "نوجوان", "بزرگسال")),
        OunBaManDarkGenre("classic", "کلاسیک", "رپرتوار کلاسیک از تک‌نوازی تا اجرای ارکسترال", listOf("رسیتال", "دوئت", "ارکستر فیلارمونیک", "ارکستر سمفونیک")),
        OunBaManDarkGenre("fusion", "تلفیقی", "ترکیب خلاقانه موسیقی ایرانی، محلی و سبک‌های معاصر")
    )

    val defaultEventCountdownTimers: List<EventCountdownTimer> = listOf(
        EventCountdownTimer(
            id = "timer_kermanshah_nights",
            title = "جشنواره شب‌های موسیقی کرمانشاه",
            eventDateText = "پنجشنبه ۲۲ خرداد",
            eventTimeText = "۱۹:۳۰",
            targetEpochMs = System.currentTimeMillis() + 14L * 86_400_000L,
            description = "رویداد صحنه‌ای هم‌نوازی گروه‌های برتر تشکل‌ها، کلوب‌ها و باشگاه‌های موسیقی کرمانشاه در تالار اصلی.",
            location = "تالار فرهنگ و هنر کرمانشاه",
            contactPhone = "+989183596901",
            ticketUrl = "https://mok.ir/tickets/kermanshah-nights",
            categoryScope = CountdownScope.ALL.key,
            active = true,
            createdBy = "owner",
            sortOrder = 1L,
            eventId = "event_kermanshah_nights",
            displayTitle = "جشنواره شب‌های موسیقی کرمانشاه",
            subText = "شمارش معکوس رسمی تا آغاز شب‌های موسیقی کرمانشاه",
            showDays = true,
            showHours = true,
            showMinutes = true,
            showSeconds = true,
            displayPlacement = TimerDisplayPlacement.HOME_AND_EVENT.key
        ),
        EventCountdownTimer(
            id = "timer_band_showcase",
            title = "همایش گروه‌نوازی پاییزه و باشگاهی",
            eventDateText = "جمعه ۳۰ خرداد",
            eventTimeText = "۱۸:۰۰",
            targetEpochMs = System.currentTimeMillis() + 22L * 86_400_000L,
            description = "اجرای گروه‌های چهار لایه و سبک‌های تخصصی در تالار علامه امینی.",
            location = "تالار علامه امینی کرمانشاه",
            contactPhone = "+989183596901",
            ticketUrl = "",
            categoryScope = CountdownScope.BAND.key,
            active = true,
            createdBy = "owner",
            sortOrder = 2L,
            eventId = "",
            displayTitle = "همایش گروه‌نوازی پاییزه و باشگاهی",
            subText = "ثبت‌نام گروه‌های چهارلایه در جریان است",
            showDays = true,
            showHours = true,
            showMinutes = true,
            showSeconds = true,
            displayPlacement = TimerDisplayPlacement.HOME_AND_EVENT.key
        )
    )

    val defaultFreeThinkingChairs: List<FreeThinkingChair> = listOf(
        FreeThinkingChair(
            id = "chair_mok_education_future",
            title = "کرسی آزاداندیشی: آینده آموزش موسیقی در مدارس کرمانشاه",
            topic = "نقش تشکل‌های مستقل و سفیران مدارس در کشف استعداد دانش‌آموزان",
            description = "نشست آزاد گفتگو با حضور مدرسان، دانشجویان موسیقی، سفیران مدارس و فعالان تشکل‌های کرمانشاه برای بررسی موانع و فرصت‌های آموزش موسیقی.",
            dateText = "چهارشنبه ۲۸ خرداد",
            timeText = "۱۷:۰۰",
            location = "تالار گفتگوی خانه تشکل‌های MOK",
            moderatorName = "هیئت علمی تشکل‌های موسیقی",
            capacity = 50,
            status = "UPCOMING",
            allowSpeakerProposal = true,
            active = true,
            sortOrder = 1L
        ),
        FreeThinkingChair(
            id = "chair_mok_folk_preservation",
            title = "کرسی آزاداندیشی: هویت موسیقی مقامی و تلفیقی معاصر",
            topic = "تعادل میان حفظ اصالت تنبور و دف با تنظیم‌های نوین گروهی",
            description = "کرسی گفتگو و هم‌اندیشی میان نوازندگان پیشکسوت، گروه‌های دانشجویی و علاقه‌مندان به موسیقی تلفیقی.",
            dateText = "دوشنبه ۲ تیر",
            timeText = "۱۸:۳۰",
            location = "سالن نشست‌های کانون هنری کرمانشاه",
            moderatorName = "شورای کلوب موسیقی محلی",
            capacity = 40,
            status = "OPEN",
            allowSpeakerProposal = true,
            active = true,
            sortOrder = 2L
        )
    )

    val defaultClubPublicPrograms: List<ClubPublicProgram> = emptyList()

    val defaultMusicClinicProblems: List<MusicClinicProblemAxis> = listOf(
        MusicClinicProblemAxis(
            id = "clinic_prob_1",
            title = "ترس از اجرا و استرس هنگام اجرا",
            description = "ارزیابی ریشه‌های اضطراب صحنه، لرزش دست یا صدا و ارائه تکنیک‌های تدریجی برای حضور مطمئن در اجراهای حضوری و گروهی.",
            subgroups = listOf("اضطراب پیش از اجرا", "حفظ تمرکز مقابل جمع", "کنترل تنفس و تنش بدنی"),
            active = true,
            sortOrder = 1L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_2",
            title = "ناتوانی در حفظ ریتم و زمان‌بندی",
            description = "بررسی خطاهای تمپو، گم‌کردن ضرب و ناهماهنگی در گروه‌نوازی و طراحی تمرین‌های ریتمیک هدفمند با مترونوم و هم‌نوازی.",
            subgroups = listOf("ثبات سرعت (تمپو)", "تفکیک وزن‌های ریتمیک", "هم‌زمانی با گروه"),
            active = true,
            sortOrder = 2L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_3",
            title = "فراموشی نت‌ها و توالی قطعات",
            description = "شناسایی علت گسست حافظه موسیقایی در میانه قطعه و تقویت حافظه تحلیلی، حرکتی و شنیداری برای اجرای پیوسته.",
            subgroups = listOf("تحلیل فرم قطعه", "نقاط بازیابی هنگام اجرا", "حفظ ملودی و آکوردها"),
            active = true,
            sortOrder = 3L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_4",
            title = "ترس از شروع نوازندگی",
            description = "کمک به غلبه بر تردید، کمال‌گرایی بازدارنده یا وقفه‌های طولانی و ایجاد برنامه گام‌به‌گام برای بازگشت یا شروع نوازندگی.",
            subgroups = listOf("رفع کمال‌گرایی", "شروع ایمن پس از وقفه", "انتخاب رپرتوار هم‌سطح"),
            active = true,
            sortOrder = 4L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_5",
            title = "نیاز به مشاوره برای شروع آموزش موسیقی",
            description = "ارزیابی علاقه، سن، ظرفیت زمانی و توان شنیداری برای انتخاب ساز مناسب، مسیر استاندارد آموزش و برنامه یادگیری اصولی.",
            subgroups = listOf("انتخاب ساز متناسب", "مسیر یادگیری اصولی", "ارزیابی پیش‌نیازهای پایه"),
            active = true,
            sortOrder = 5L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_6",
            title = "فالش‌خوانی یا اجرای خارج از کوک",
            description = "بررسی دقیق شنیدار، جای‌گیری انگشتان یا کنترل حنجره و اصلاح انحراف‌های زیر و بمی در آواز و سازهای بدون پرده یا مضرابی.",
            subgroups = listOf("تربیت شنیداری و سلفژ", "تطبیق گام و کوک", "اصلاح اینتونیشن در آواز و ساز"),
            active = true,
            sortOrder = 6L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_7",
            title = "ناتوانی در اجرای صحیح قطعات",
            description = "عیب‌یابی موانع فنی، انگشت‌گذاری، آرشه‌کشی، مضراب یا پاساژهای دشوار که مانع تمیز و روان نواختن قطعات می‌شوند.",
            subgroups = listOf("اصلاح پوزیشن دست و بدن", "رفع گره‌های تکنیکی پاساژ", "تفکیک داینامیک و بیان"),
            active = true,
            sortOrder = 7L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_8",
            title = "تمرین نادرست و نیاز به اصلاح شیوه تمرین",
            description = "بازبینی روتین تمرین روزانه، حذف تکرارهای خطازا و جایگزینی آن با تقسیم‌بندی هوشمند قطعه و زمان‌بندی مؤثر.",
            subgroups = listOf("ساختاردهی تمرین روزانه", "تمرین آهسته و هدفمند", "پرهیز از خستگی و آسیب عضلانی"),
            active = true,
            sortOrder = 8L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_9",
            title = "ناآشنایی با تمرین‌های ذهنی و روش‌های آموزش ذهنی",
            description = "آشنایی با تصویرسازی شنیداری، پارتیتورخوانی ذهنی و تمرین بدون ساز برای تثبیت ملودی، ریتم و آگاهی از جزئیات قطعه.",
            subgroups = listOf("تصویرسازی موسیقایی", "شنیدار درونی پارتیتور", "تمرین ذهنی پیش از لمس ساز"),
            active = true,
            sortOrder = 9L
        ),
        MusicClinicProblemAxis(
            id = "clinic_prob_10",
            title = "نیاز به آمادگی ذهنی برای نوازندگی و اجرا",
            description = "تنظیم تمرکز، مدیریت فشار انتظار و ساخت آمادگی ذهنی پیش از آزمون، رسیتال یا حضور در گروه و صحنه‌های رسمی.",
            subgroups = listOf("روتین تمرکز پیش از صحنه", "مدیریت خطای لحظه‌ای", "تاب‌آوری ذهنی در اجرا"),
            active = true,
            sortOrder = 10L
        )
    )

    val defaultHouseSubscriptionConfigs: List<HouseSubscriptionConfig> by lazy {
        defaultHouses.map { h ->
            HouseSubscriptionConfig(
                houseId = h.id,
                monthlyFeeText = "",
                cardNumber = "",
                subscriptionEnabled = true,
                durationDays = 30
            )
        }
    }

    val defaultClubSubscriptionConfigs: List<ClubSubscriptionConfig> by lazy {
        defaultVenues.filter { it.venueType == "CLUB" }.map { c ->
            ClubSubscriptionConfig(
                clubId = c.id,
                monthlyFeeText = "",
                cardNumber = "",
                accountHolderName = "",
                contactMethod = "",
                capacityCount = 0,
                active = true,
                durationDays = 30
            )
        }
    }

    val defaultManagedHallBanners: List<ManagedHallBanner> = emptyList()

    val allInitialCategories: List<CategoryNode>
        get() = mainMenuCategories + homeInstrumentCategories + communityGroups + arcMusicSubsections
}

