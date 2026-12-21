package com.example.ui.localization

data class LanguageOption(
    val id: String,
    val label: String,
    val native: String,
    val rtl: Boolean = false
)

val APP_LANGUAGES = listOf(
    LanguageOption("en", "English", "English"),
    LanguageOption("hi_latn", "Hinglish", "Hinglish"),
    LanguageOption("hi", "Hindi", "हिन्दी"),
    LanguageOption("pa", "Punjabi", "ਪੰਜਾਬੀ"),
    LanguageOption("mr", "Marathi", "मराठी"),
    LanguageOption("gu", "Gujarati", "ગુજરાતી"),
    LanguageOption("ta", "Tamil", "தமிழ்"),
    LanguageOption("te", "Telugu", "తెలుగు"),
    LanguageOption("bn", "Bengali", "বাংলা"),
    LanguageOption("kn", "Kannada", "ಕನ್ನಡ"),
    LanguageOption("ur", "Urdu", "اردو", rtl = true),
    LanguageOption("ar", "Arabic", "العربية", rtl = true)
)

data class AppCopy(
    val appName: String = "Factory Hazri",
    val tagline: String = "Selfie • Geo-Fence • Multi-Company",
    val builtBy: String = "App build by PK",
    val createAccount: String = "Create Account",
    val loginTab: String = "Login",
    val fullName: String = "Full Name",
    val mobileNo: String = "Mobile Number",
    val emailOptional: String = "Email (Optional)",
    val password: String = "Password",
    val confirmPassword: String = "Confirm Password",
    val createAndContinue: String = "Create Account & Continue",
    val loginBtn: String = "Login with Mobile & Password",
    val firebaseSyncToggle: String = "Firebase Auth / Firestore Config",
    val matchedCompanies: String = "Matched Companies",
    val matchedSub: String = "Companies linked to this account:",
    val createCompany: String = "Create New Company",
    val companyName: String = "Company Name",
    val location: String = "Location",
    val createOpen: String = "Create & Open",
    val home: String = "Dashboard",
    val attendance: String = "Attendance",
    val dailyHazri: String = "Daily Attendance",
    val staffList: String = "Staff List",
    val myAttendance: String = "My Attendance & Advance",
    val reports: String = "Reports",
    val locations: String = "Locations (Geo-Fence)",
    val manageWork: String = "Manage Work",
    val broadcast: String = "Broadcast",
    val myApprovals: String = "Approvals",
    val adminsMods: String = "Admins & Moderators",
    val auditLogs: String = "Audit Logs",
    val settings: String = "Settings",
    val devConsole: String = "Developer Console",
    val switchCompany: String = "Switch Company",
    val testRole: String = "Role View",
    val summaryTitle: String = "Plant Attendance Summary",
    val mySummaryTitle: String = "My Attendance Summary",
    val insideSite: String = "Inside Site",
    val outsideSite: String = "Outside Site",
    val addStaff: String = "Add Staff",
    val saveStaff: String = "Save Staff",
    val salaryBased: String = "Salary Based",
    val dailyWage: String = "Daily Wage",
    val contract: String = "Contract",
    val baseRate: String = "Base Salary / Rate (₹)",
    val dutyHours: String = "Duty Hours",
    val attendanceTemplate: String = "Attendance Template",
    val noTemplate: String = "Custom / No Template",
    val attendanceTemplates: String = "Named Attendance Templates",
    val templateName: String = "Template Name",
    val saveTemplate: String = "Save Template",
    val updateTemplate: String = "Update Template",
    val autoPresent: String = "Auto Present",
    val autoAbsent: String = "Auto Absent",
    val selfieBased: String = "Selfie Based",
    val selfieRequired: String = "Selfie Required",
    val captureSelfie: String = "Capture Selfie",
    val uploadPhoto: String = "Upload Photo",
    val retakeSelfie: String = "Retake",
    val confirmSelfieHazri: String = "Confirm Selfie & Mark P",
    val locationBased: String = "Location Based",
    val trackInOut: String = "Track In / Out",
    val allowPreviousDays: String = "Allow Previous Days",
    val language: String = "Language",
    val themeMode: String = "Theme Mode",
    val day: String = "Day",
    val night: String = "Night",
    val device: String = "System",
    val markedBy: String = "Marked by",
    val doubleNoteReq: String = "Note is required for Double (D) attendance",
    val saveHazriNote: String = "Save Attendance & Note",
    val salarySlip: String = "Salary Slip",
    val advance: String = "Advance",
    val loan: String = "Loan",
    val netPayable: String = "Net Payable",
    val simulateEnter: String = "Simulate Enter (Auto P)",
    val simulateExit: String = "Simulate Exit (Time)",
    val overrideReason: String = "Override Reason (Logged)",
    val exportJson: String = "Export JSON",
    val restoreJson: String = "Restore JSON",
    val allUsersDirs: String = "All Users & Companies Directory",
    val inspect: String = "Inspect",
    val copyDiscord: String = "Copy Discord Link",
    val discordCopied: String = "Discord link copied"
)

fun copyForLanguage(langId: String): AppCopy {
    val base = AppCopy()
    return when (langId) {
        "hi_latn" -> base.copy(
            createAccount = "Account Banayein",
            fullName = "Poora Naam",
            home = "Home",
            dailyHazri = "Daily Hazri",
            myAttendance = "Meri Hazri & Advance",
            addStaff = "Staff Jodein",
            saveStaff = "Staff Save Karein",
            captureSelfie = "Selfie Lein",
            retakeSelfie = "Dobara Lein",
            confirmSelfieHazri = "Selfie Confirm & P Lagayein",
            saveTemplate = "Template Save Karein",
            language = "Bhasha (Language)",
            markedBy = "Lagaya gaya by",
            discordCopied = "Discord link copy ho gaya"
        )
        "hi" -> base.copy(
            builtBy = "PK द्वारा निर्मित ऐप",
            createAccount = "खाता बनाएं",
            loginTab = "लॉगिन",
            fullName = "पूरा नाम",
            mobileNo = "मोबाइल नंबर",
            emailOptional = "ईमेल (वैकल्पिक)",
            password = "पासवर्ड",
            confirmPassword = "पासवर्ड की पुष्टि करें",
            home = "डैशबोर्ड",
            attendance = "हाज़िरी",
            dailyHazri = "दैनिक हाज़िरी",
            staffList = "स्टाफ़ सूची",
            myAttendance = "मेरी हाज़िरी और एडवांस",
            reports = "रिपोर्ट्स",
            locations = "लोकेशन (जियो-फ़ेंस)",
            manageWork = "कार्य प्रबंधन",
            broadcast = "ब्रॉडकास्ट",
            myApprovals = "अनुमोदन",
            adminsMods = "एडमिन और मॉडरेटर",
            auditLogs = "ऑडिट लॉग्स",
            settings = "सेटिंग्स",
            devConsole = "डेवलपर कंसोल",
            addStaff = "स्टाफ़ जोड़ें",
            saveStaff = "स्टाफ़ सहेजें",
            selfieBased = "सेल्फ़ी आधारित",
            selfieRequired = "सेल्फ़ी अनिवार्य",
            captureSelfie = "सेल्फ़ी लें",
            uploadPhoto = "फ़ोटो अपलोड करें",
            retakeSelfie = "दोबारा लें",
            confirmSelfieHazri = "सेल्फ़ी पुष्टि और P दर्ज करें",
            attendanceTemplates = "हाज़िरी टेम्पलेट्स",
            saveTemplate = "टेम्पलेट सहेजें",
            language = "भाषा",
            markedBy = "द्वारा दर्ज",
            netPayable = "कुल देय",
            discordCopied = "डिस्कॉर्ड लिंक कॉपी हो गया"
        )
        "pa" -> base.copy(home = "ਡੈਸ਼ਬੋਰਡ", attendance = "ਹਾਜ਼ਰੀ", settings = "ਸੈਟਿੰਗਾਂ", language = "ਭਾਸ਼ਾ")
        "mr" -> base.copy(home = "डॅशबोर्ड", attendance = "हजेरी", settings = "सेटिंग्ज", language = "भाषा")
        "gu" -> base.copy(home = "ડેશબોર્ડ", attendance = "હાજરી", settings = "સેટિંગ્સ", language = "ભાષા")
        "ta" -> base.copy(home = "முகப்பு", attendance = "வருகை", settings = "அமைப்புகள்", language = "மொழி")
        "te" -> base.copy(home = "డ్యాష్‌బోర్డ్", attendance = "హాజరు", settings = "సెట్టింగ్‌లు", language = "భాష")
        "bn" -> base.copy(home = "ড্যাশবোর্ড", attendance = "হাজিরা", settings = "সেটিংস", language = "ভাষা")
        "kn" -> base.copy(home = "ಡ್ಯಾಶ್‌ಬೋರ್ಡ್", attendance = "ಹಾಜರಾತಿ", settings = "ಸೆಟ್ಟಿಂಗ್‌ಗಳು", language = "ಭಾಷೆ")
        "ur" -> base.copy(home = "ڈیش بورڈ", attendance = "حاضری", settings = "ترتیبات", language = "زبان")
        "ar" -> base.copy(home = "لوحة التحكم", attendance = "الحضور", settings = "الإعدادات", language = "اللغة")
        else -> base
    }
}

fun languageOptionFor(langId: String): LanguageOption =
    APP_LANGUAGES.find { it.id == langId } ?: APP_LANGUAGES.first()
