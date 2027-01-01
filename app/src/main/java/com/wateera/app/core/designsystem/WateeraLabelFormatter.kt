package com.wateera.app.core.designsystem

object WateeraLabelFormatter {
    fun formatPriority(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "URGENT" -> if (isArabic) "عاجلة" else "Urgent"
        "HIGH" -> if (isArabic) "عالية" else "High"
        "MEDIUM" -> if (isArabic) "متوسطة" else "Medium"
        "LOW" -> if (isArabic) "منخفضة" else "Low"
        else -> code
    }

    fun formatStatus(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "INBOX" -> if (isArabic) "صندوق الوارد" else "Inbox"
        "NEXT" -> if (isArabic) "التالي" else "Next"
        "SCHEDULED" -> if (isArabic) "مجدولة" else "Scheduled"
        "IN_PROGRESS" -> if (isArabic) "قيد التنفيذ" else "In Progress"
        "COMPLETED" -> if (isArabic) "مكتملة" else "Completed"
        else -> code
    }

    fun formatRecurrence(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "NONE", "" -> if (isArabic) "بدون تكرار" else "None"
        "DAILY" -> if (isArabic) "يومي" else "Daily"
        "WEEKDAYS" -> if (isArabic) "أيام العمل" else "Weekdays"
        "WEEKLY" -> if (isArabic) "أسبوعي" else "Weekly"
        "MONTHLY" -> if (isArabic) "شهري" else "Monthly"
        else -> code
    }

    fun formatLifeArea(code: String, isArabic: Boolean): String = when (code.lowercase()) {
        "all" -> if (isArabic) "الكل" else "All"
        "work" -> if (isArabic) "العمل" else "Work"
        "personal" -> if (isArabic) "شخصي" else "Personal"
        "health" -> if (isArabic) "الصحة" else "Health"
        "learning" -> if (isArabic) "التعلم" else "Learning"
        "home" -> if (isArabic) "المنزل" else "Home"
        "finance" -> if (isArabic) "المالية" else "Finance"
        "relationships" -> if (isArabic) "العلاقات" else "Relationships"
        "focus" -> if (isArabic) "تركيز" else "Focus"
        "google calendar" -> if (isArabic) "تقويم Google" else "Google Calendar"
        else -> code
    }

    fun formatResourceStatus(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "ALL" -> if (isArabic) "الكل" else "All"
        "TO_READ" -> if (isArabic) "للقراءة" else "To Read"
        "IN_PROGRESS" -> if (isArabic) "قيد المتابعة" else "In Progress"
        "COMPLETED" -> if (isArabic) "مكتمل" else "Completed"
        "REFERENCE" -> if (isArabic) "مرجع" else "Reference"
        else -> code
    }

    fun formatResourceType(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "ARTICLE" -> if (isArabic) "مقال" else "Article"
        "VIDEO" -> if (isArabic) "فيديو" else "Video"
        "BOOK" -> if (isArabic) "كتاب" else "Book"
        "COURSE" -> if (isArabic) "دورة" else "Course"
        "LINK" -> if (isArabic) "رابط" else "Link"
        else -> code
    }

    fun formatThemeMode(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "LIGHT" -> if (isArabic) "فاتح" else "Light"
        "DARK" -> if (isArabic) "داكن" else "Dark"
        "SYSTEM" -> if (isArabic) "تلقائي" else "System"
        else -> code
    }

    fun formatSearchType(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "ALL" -> if (isArabic) "الكل" else "All"
        "TASK" -> if (isArabic) "مهمة" else "Task"
        "EVENT" -> if (isArabic) "موعد" else "Event"
        "HABIT" -> if (isArabic) "عادة" else "Habit"
        "PROJECT" -> if (isArabic) "مشروع" else "Project"
        "GOAL" -> if (isArabic) "هدف" else "Goal"
        "ROUTINE" -> if (isArabic) "روتين" else "Routine"
        "NOTE" -> if (isArabic) "ملاحظة" else "Note"
        "RESOURCE" -> if (isArabic) "مرجع" else "Resource"
        "FINANCE" -> if (isArabic) "مالية" else "Finance"
        else -> code
    }

    fun formatModuleType(code: String, isArabic: Boolean): String = when (code.uppercase()) {
        "TASK" -> if (isArabic) "مهمة" else "Task"
        "HABIT" -> if (isArabic) "عادة" else "Habit"
        "EVENT" -> if (isArabic) "موعد" else "Event"
        "NOTE" -> if (isArabic) "ملاحظة" else "Note"
        "PROJECT" -> if (isArabic) "مشروع" else "Project"
        "GOAL" -> if (isArabic) "هدف" else "Goal"
        "ROUTINE" -> if (isArabic) "روتين" else "Routine"
        "RESOURCE" -> if (isArabic) "مرجع" else "Resource"
        else -> code
    }
}
