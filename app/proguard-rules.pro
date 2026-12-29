# Keep data models and ViewModel constructor for Compose reflection
-keep class com.pocketguard.antivirus.model.** { *; }
-keep class com.pocketguard.antivirus.ui.PocketGuardViewModel {
    public <init>(android.app.Application);
}
