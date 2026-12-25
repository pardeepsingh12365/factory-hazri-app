export interface LanguageOption {
  id: string;
  label: string;
  native: string;
  rtl?: boolean;
}

export const APP_LANGUAGES: LanguageOption[] = [
  { id: 'en', label: 'English', native: 'English' },
  { id: 'hi_latn', label: 'Hinglish', native: 'Hinglish' },
  { id: 'hi', label: 'Hindi', native: 'हिन्दी' },
  { id: 'pa', label: 'Punjabi', native: 'ਪੰਜਾਬੀ' },
  { id: 'mr', label: 'Marathi', native: 'मराठी' },
  { id: 'gu', label: 'Gujarati', native: 'ગુજરાતી' },
  { id: 'ta', label: 'Tamil', native: 'தமிழ்' },
  { id: 'te', label: 'Telugu', native: 'తెలుగు' },
  { id: 'bn', label: 'Bengali', native: 'বাংলা' },
  { id: 'kn', label: 'Kannada', native: 'ಕನ್ನಡ' },
  { id: 'ur', label: 'Urdu', native: 'اردو', rtl: true },
  { id: 'ar', label: 'Arabic', native: 'العربية', rtl: true },
];

export interface WebCopy {
  home: string;
  attendance: string;
  staff: string;
  reports: string;
  settings: string;
  language: string;
  appearance: string;
  signOut: string;
  companies: string;
  netPayable: string;
  dailyHazri: string;
  salaryAdv: string;
  profileInfo: string;
  history: string;
  calendarView: string;
  listView: string;
  sendReportWebhook: string;
  discordSupport: string;
  discordWebhook: string;
}

const BASE_COPY: WebCopy = {
  home: 'Dashboard',
  attendance: 'Attendance',
  staff: 'Staff List',
  reports: 'Reports',
  settings: 'Settings',
  language: 'Language',
  appearance: 'Appearance',
  signOut: 'Sign Out',
  companies: 'Companies',
  netPayable: 'Net Payable',
  dailyHazri: 'Daily Hazri',
  salaryAdv: 'Salary & Adv',
  profileInfo: 'Profile Info',
  history: 'History',
  calendarView: 'Calendar',
  listView: 'List',
  sendReportWebhook: '-> webhook',
  discordSupport: 'Discord Support',
  discordWebhook: 'Discord Webhook',
};

export function copyForLanguage(langId: string): WebCopy {
  switch (langId) {
    case 'hi_latn':
      return {
        ...BASE_COPY,
        home: 'Home',
        attendance: 'Daily Hazri',
        staff: 'Staff List',
        language: 'Bhasha (Language)',
        signOut: 'Sign Out',
      };
    case 'hi':
      return {
        ...BASE_COPY,
        home: 'डैशबोर्ड',
        attendance: 'हाज़िरी',
        staff: 'स्टाफ़ सूची',
        reports: 'रिपोर्ट्स',
        settings: 'सेटिंग्स',
        language: 'भाषा',
        appearance: 'थीम',
        signOut: 'लॉग आउट',
        companies: 'कंपनियाँ',
        netPayable: 'कुल देय',
        dailyHazri: 'दैनिक हाज़िरी',
        calendarView: 'कैलेंडर',
        listView: 'सूची',
      };
    case 'pa':
      return { ...BASE_COPY, home: 'ਡੈਸ਼ਬੋਰਡ', attendance: 'ਹਾਜ਼ਰੀ', settings: 'ਸੈਟਿੰਗਾਂ', language: 'ਭਾਸ਼ਾ' };
    case 'mr':
      return { ...BASE_COPY, home: 'डॅशबोर्ड', attendance: 'हजेरी', settings: 'सेटिंग्ज', language: 'भाषा' };
    case 'gu':
      return { ...BASE_COPY, home: 'ડેશબોર્ડ', attendance: 'હાજરી', settings: 'સેટિંગ્સ', language: 'ભાષા' };
    case 'ta':
      return { ...BASE_COPY, home: 'முகப்பு', attendance: 'வருகை', settings: 'அமைப்புகள்', language: 'மொழி' };
    case 'te':
      return { ...BASE_COPY, home: 'డ్యాష్‌బోర్డ్', attendance: 'హాజరు', settings: 'సెట్టింగ్‌లు', language: 'భాష' };
    case 'bn':
      return { ...BASE_COPY, home: 'ড্যাশবোর্ড', attendance: 'হাজিরা', settings: 'সেটিংস', language: 'ভাষা' };
    case 'kn':
      return { ...BASE_COPY, home: 'ಡ್ಯಾಶ್‌ಬೋರ್ಡ್', attendance: 'ಹಾಜರಾತಿ', settings: 'ಸೆಟ್ಟಿಂಗ್‌ಗಳು', language: 'ಭಾಷೆ' };
    case 'ur':
      return { ...BASE_COPY, home: 'ڈیش بورڈ', attendance: 'حاضری', settings: 'ترتیبات', language: 'زبان' };
    case 'ar':
      return { ...BASE_COPY, home: 'لوحة التحكم', attendance: 'الحضور', settings: 'الإعدادات', language: 'اللغة' };
    default:
      return BASE_COPY;
  }
}

export function languageOptionFor(langId: string): LanguageOption {
  return APP_LANGUAGES.find((l) => l.id === langId) || APP_LANGUAGES[0];
}
