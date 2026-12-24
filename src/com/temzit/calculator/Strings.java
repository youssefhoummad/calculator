package com.temzit.calculator;

import java.util.HashMap;
import java.util.Map;

/** UI strings. Arabic text is the key and the Arabic value; English is looked up here. Pure Java, unit tested. */
final class Strings {
    private Strings() {}

    static final Map<String, String> EN = new HashMap<>();

    private static void p(String ar, String en) {
        if (EN.put(ar, en) != null) throw new IllegalStateException("duplicate key " + ar);
    }

    static {
        p("المحول", "Converter");
        p("الحاسبة", "Calculator");
        p("السجل", "History");
        p("نسخ النتيجة", "Copy result");
        p("تم نسخ النتيجة", "Result copied");
        p("الحاسبة العائمة", "Floating calculator");
        p("اضغط لإغلاق الحاسبة العائمة", "Tap to close the floating calculator");
        p("فتح التطبيق", "Open app");
        p("إغلاق", "Close");
        p("الحاسبة العائمة تحتاج إذن", "Permission needed");
        p("لعرض حاسبة صغيرة فوق التطبيقات الأخرى، اسمح لهذا التطبيق بالعرض فوق التطبيقات الأخرى. ستفتح الإعدادات الآن.", "To show a small calculator over other apps, allow this app to display over other apps. Settings will open now.");
        p("فتح الإعدادات", "Open settings");
        p("تخطي", "Skip");
        p("التالي", "Next");
        p("ابدأ", "Get started");
        p("حاسبة بسيطة وسريعة", "A simple, fast calculator");
        p("حاسبة أساسية وعلمية مع سجل لعملياتك. تعمل بدون إنترنت.", "Basic and scientific modes, with a history of your calculations. Works fully offline.");
        p("محول شامل", "A complete converter");
        p("الطول والكتلة والمساحة والوقت والبيانات والحجم والسرعة والحرارة، إضافة إلى التاريخ والخصم والمالية ونظام الأرقام وكتلة الجسم.", "Length, mass, area, time, data, volume, speed and temperature, plus dates, discounts, finance, number systems and BMI.");
        p("حاسبة عائمة", "Floating mini calculator");
        p("افتح حاسبة صغيرة فوق أي تطبيق من الزر في أعلى الشاشة. يطلب التطبيق إذن العرض فوق التطبيقات عند أول استخدام فقط.", "Open a small calculator over any app from the button at the top. The app asks for the display-over-apps permission only the first time you use it.");
        p("خطأ", "Error");
        p("لا يمكن القسمة على صفر", "Cannot divide by zero");
        p("صيغة غير صالحة", "Invalid format");
        p("مسح كل السجل؟", "Clear all history?");
        p("مسح", "Clear");
        p("إلغاء", "Cancel");
        p("إضافة ملاحظة", "Add a note");
        p("اكتب ملاحظتك", "Write your note");
        p("ملاحظة", "Note");
        p("حفظ", "Save");
        p("حذف الملاحظة", "Delete note");
        p("نسخ", "Copy");
        p("استعمال النتيجة", "Use the result");
        p("حذف", "Delete");
        p("تم النسخ", "Copied");
        p("تم الحذف", "Deleted");
        p("محدّد", "selected");
        p("حذف العنصر المحدد؟", "Delete the selected entry?");
        p("حذف %d عناصر؟", "Delete %d entries?");
        // bill split
        p("قسم الفاتورة", "Bill split");
        p("مشارك", "people");
        p("لا توجد فواتير", "No bills yet");
        p("فاتورة جديدة", "New bill");
        p("حذف الفاتورة؟", "Delete this bill?");
        p("أرشفة", "Archive");
        p("إعادة التسمية", "Rename");
        p("المؤرشفة", "Archived");
        p("استعادة", "Restore");
        p("اسم جديد", "New name");
        p("تمت الأرشفة", "Archived");
        p("تمت الاستعادة", "Restored");
        p("حذف %d فواتير؟", "Delete %d bills?");
        p("لا توجد فواتير مؤرشفة", "No archived bills");
        p("المشاركون", "Participants");
        p("إضافة مشارك", "Add a participant");
        p("لا يوجد مشاركون", "No participants yet");
        p("المصاريف", "Expenses");
        p("إضافة مصروف", "Add an expense");
        p("لا توجد مصاريف", "No expenses yet");
        p("دفعها", "paid by");
        p("حصص محددة", "custom shares");
        p("بالتساوي بين", "split equally between");
        p("بعد استثناء", "excluding");
        p("الملخص", "Summary");
        p("المجموع", "Total");
        p("دفع", "paid");
        p("حصته", "share");
        p("الرصيد", "balance");
        p("العملة", "Currency");
        p("التاريخ", "Date");
        p("التسوية", "Settlement");
        p("يدفع لـ", "pays");
        p("الحساب متوازن", "All settled");
        p("التقرير", "Report");
        p("مشاركة", "Share");
        p("نسخ التقرير", "Copy report");
        p("تم نسخ التقرير", "Report copied");
        p("حذف المشارك؟", "Delete this participant?");
        p("لا يمكن حذف مشارك له مصاريف", "A participant with expenses cannot be deleted");
        p("حذف المصروف؟", "Delete this expense?");
        p("أضف مشاركاً أولاً", "Add a participant first");
        p("العنوان", "Title");
        p("المبلغ", "Amount");
        p("من دفع؟", "Paid by");
        p("طريقة التقسيم", "Split");
        p("بالتساوي", "Equally");
        p("حصص يدوية", "Manual shares");
        p("استثناء", "Exclude");
        p("الباقي", "Left");
        p("مستثنى", "Excluded");
        p("مشمول", "Included");
        p("تعديل المصروف", "Edit expense");
        p("حذف المصروف", "Delete expense");
        p("أدخل عنوان المصروف", "Enter the expense title");
        p("أدخل مبلغاً صحيحاً", "Enter a valid amount");
        p("المبلغ لا يطابق الحصص", "The shares do not add up to the amount");
        p("فاتورة", "Bill");
        p("اسم الفاتورة", "Bill name");
        p("إنشاء", "Create");
        p("إضافة", "Add");
        p("اسم المشارك", "Participant name");
        p("السلعة", "Item");
        p("من دفع", "Paid by");
        p("الاسم", "Name");
        p("حاسبة · قسم الفاتورة", "Calculator · Bill split");
        p("الدفع", "Payment");
        p("سعيد", "Saeed");
        p("أنس", "Anas");
        p("إبراهيم", "Ibrahim");
        p("رشيد", "Rachid");
        p("خالد", "Khalid");
        p("بوراس", "Bouras");
        p("الفحم", "Coal");
        p("اللحم", "Meat");
        p("الكفتة", "Kefta");
        p("البنزين", "Petrol");
        p("تعديل المشارك", "Edit participant");
        p("الإعدادات", "Settings");
        p("المظهر", "Appearance");
        p("فاتح", "Light");
        p("داكن", "Dark");
        p("تلقائي", "Automatic");
        p("العملة الافتراضية", "Default currency");
        p("إدارة البيانات", "Data");
        p("حذف كل الفواتير", "Delete all bills");
        p("حذف كل الفواتير؟", "Delete all bills?");
        p("حذف السجل", "Delete the history");
        p("الخصوصية", "Privacy");
        p("رحلة", "Trip");
        p("يوسف", "Youssef");
        p("سارة", "Sara");
        p("أمين", "Amin");
        p("عشاء", "Dinner");
        p("سيارة أجرة", "Taxi");
        p("متحف", "Museum");
        p("عدد المصاريف", "Expenses");
        p("المساهمات", "Contributions");
        p("كل شيء يُحفظ في قاعدة بيانات على جهازك فقط. التطبيق لا يستعمل الإنترنت ولا يرسل أي بيانات، ولا يقرأ حسابك ولا جهات اتصالك.",
                "Everything is kept in a database on your phone only. The app does not use the internet, sends nothing, and does not read your account or your contacts.");
        p("لا يوجد سجل", "No history");
        p("اللغة", "Language");
        p("لغة النظام", "System language");
        // converter categories
        p("الطول", "Length");
        p("الكتلة", "Mass");
        p("المساحة", "Area");
        p("الوقت", "Time");
        p("مالية", "Finance");
        p("البيانات", "Data");
        p("الخصم", "Discount");
        p("الحجم", "Volume");
        p("نظام الأرقام", "Number system");
        p("السرعة", "Speed");
        p("درجة الحرارة", "Temperature");
        p("كتلة الجسم", "BMI");
        p("مؤشر كتلة الجسم", "Body mass index");
        // length
        p("متر", "Meter");
        p("كيلومتر", "Kilometer");
        p("سنتيمتر", "Centimeter");
        p("ملليمتر", "Millimeter");
        p("ميل", "Mile");
        p("ياردة", "Yard");
        p("قدم", "Foot");
        p("بوصة", "Inch");
        p("ميل بحري", "Nautical mile");
        // mass
        p("كيلوغرام", "Kilogram");
        p("غرام", "Gram");
        p("ملّيغرام", "Milligram");
        p("طن", "Metric ton");
        p("رطل", "Pound");
        p("أونصة", "Ounce");
        p("ستون", "Stone");
        // area
        p("متر مربع", "Square meter");
        p("كيلومتر مربع", "Square kilometer");
        p("هكتار", "Hectare");
        p("سنتيمتر مربع", "Square centimeter");
        p("فدان", "Acre");
        p("قدم مربع", "Square foot");
        p("بوصة مربعة", "Square inch");
        p("ياردة مربعة", "Square yard");
        p("ميل مربع", "Square mile");
        // time
        p("ثانية", "Second");
        p("ملي ثانية", "Millisecond");
        p("دقيقة", "Minute");
        p("ساعة", "Hour");
        p("يوم", "Day");
        p("أسبوع", "Week");
        p("شهر", "Month");
        p("سنة", "Year");
        // data
        p("بت", "Bit");
        p("بايت", "Byte");
        p("كيلوبايت", "Kilobyte");
        p("ميغابايت", "Megabyte");
        p("غيغابايت", "Gigabyte");
        p("تيرابايت", "Terabyte");
        // speed
        p("متر/ثانية", "Meter/second");
        p("كيلومتر/ساعة", "Kilometer/hour");
        p("ميل/ساعة", "Mile/hour");
        p("عقدة", "Knot");
        p("قدم/ثانية", "Foot/second");
        // volume
        p("لتر", "Liter");
        p("ملّيلتر", "Milliliter");
        p("متر مكعب", "Cubic meter");
        p("غالون أمريكي", "US gallon");
        p("كوب", "Cup");
        p("ملعقة كبيرة", "Tablespoon");
        p("ملعقة صغيرة", "Teaspoon");
        p("قدم مكعب", "Cubic foot");
        p("بوصة مكعبة", "Cubic inch");
        p("باينت أمريكي", "US pint");
        // temperature
        p("مئوية", "Celsius");
        p("فهرنهايت", "Fahrenheit");
        p("كلفن", "Kelvin");
        // discount
        p("السعر الأصلي", "Original price");
        p("نسبة الخصم %", "Discount %");
        p("السعر بعد الخصم", "Price after discount");
        p("قيمة التوفير", "You save");
        // number systems
        p("ثنائي", "Binary");
        p("ثماني", "Octal");
        p("عشري", "Decimal");
        p("سداسي عشري", "Hexadecimal");
        // finance
        p("الأساسي", "Principal");
        p("أدخل القيمة", "Enter amount");
        p("الاستثمار", "Investment");
        p("القرض", "Loan");
        p("سعر الفائدة (%)", "Interest rate (%)");
        p(" سنة و ", " yr ");
        p(" شهر", " mo");
        p("المدة", "Term");
        p("القسط الشهري", "Monthly payment");
        p("إجمالي المبلغ", "Total amount");
        p("إجمالي الفائدة", "Total interest");
        p("القيمة النهائية", "Final value");
        p("إجمالي الأرباح", "Total earnings");
        p("أشهر", "Months");
        p("سنوات", "Years");
        p("موافق", "OK");
        // BMI
        p("الجنس: ", "Gender: ");
        p("ذكر", "Male");
        p("أنثى", "Female");
        p("العمر", "Age");
        p("أدخل العمر", "Enter age");
        p("الطول (سم)", "Height (cm)");
        p("أدخل الطول", "Enter height");
        p("الوزن (كجم)", "Weight (kg)");
        p("أدخل الوزن", "Enter weight");
        p("أدخل الطول والوزن", "Enter height and weight");
        p("نقص في الوزن", "Underweight");
        p("وزن طبيعي", "Normal weight");
        p("زيادة في الوزن", "Overweight");
        p("سمنة", "Obese");
        p("التصنيف", "Category");
        p("الوزن الصحي", "Healthy weight");
        p("%.1f - %.1f كجم", "%.1f - %.1f kg");
        p("التصنيف أعلاه للبالغين، ويختلف لمن هم أقل من 20 سنة.", "The category above is for adults and differs for people under 20.");
        p("حول مؤشر كتلة الجسم (BMI)", "About body mass index (BMI)");
        p("هو عبارة عن وزن الشخص بالكيلوغرام مقسوم على مربع طوله بالأمتار. يعتبر مؤشر كتلة الجسم (BMI) طريقة سهلة لفحص فئة الوزن.",
                "BMI is a person's weight in kilograms divided by the square of their height in meters. It is a simple way to check a weight category.");
        p("احسب", "Calculate");
        // dates
        p("يناير", "January");
        p("فبراير", "February");
        p("مارس", "March");
        p("أبريل", "April");
        p("مايو", "May");
        p("يونيو", "June");
        p("يوليو", "July");
        p("أغسطس", "August");
        p("سبتمبر", "September");
        p("أكتوبر", "October");
        p("نوفمبر", "November");
        p("ديسمبر", "December");
        p("من", "From");
        p("إلى", "To");
        p("الفرق", "Difference");
        p("أيام", "Days");
        p("المجموع: ", "Total: ");
        p(" يوم", " days");
        p("يوم واحد", "1 day");
    }

    static boolean hasArabic(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    /** Translate an Arabic source string. Strings with no entry (numbers, symbols) pass through. */
    static String tr(String ar, boolean arabic) {
        if (arabic || ar == null) return ar;
        String e = EN.get(ar);
        return e != null ? e : ar;
    }

    static String[] trAll(String[] ar, boolean arabic) {
        String[] o = new String[ar.length];
        for (int i = 0; i < ar.length; i++) o[i] = tr(ar[i], arabic);
        return o;
    }

    /** "1 yr 6 mo" / "1 سنة و 6 شهر". */
    static String term(int y, int m, boolean arabic) {
        return arabic ? y + " سنة و " + m + " شهر" : y + " yr " + m + " mo";
    }

    /** "Total: 1 day" / "المجموع: 1 يوم". */
    static String totalDays(String grouped, long days, boolean arabic) {
        if (arabic) return "المجموع: " + grouped + " يوم";
        return "Total: " + grouped + (days == 1 ? " day" : " days");
    }

    /** "30 November 2026" / "30 نوفمبر 2026". */
    static String date(int day, int month1to12, int year, boolean arabic) {
        String[] ar = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
        String name = ar[month1to12 - 1];
        return day + " " + tr(name, arabic) + " " + year;
    }
}
