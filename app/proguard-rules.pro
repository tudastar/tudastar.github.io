# Tudástár R8/ProGuard szabályok
# Az app nem használ reflexiót; a Compose, a Navigation és az org.json (Android beépített) saját szabályokkal érkezik.

# Az adatbázisban és a mentett állapotban név szerint tárolt enumokat (Category, QuizKind, GameType,
# ExamPhase, ThemeMode) valueOf-fal olvassuk vissza: a nevük nem változhat.
-keepclassmembers enum com.example.tudastar.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepnames enum com.example.tudastar.** { *; }
