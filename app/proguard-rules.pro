# 1. Modelos propios de UNIVPE (Firestore, Room, Gson, Retrofit, Chatbot, Meetup)
-keep class com.market.univpe.**.data.models.** { *; }
-keep class com.market.univpe.**.data.model.** { *; }
-keep class com.market.univpe.**.domain.models.** { *; }
-keep class com.market.univpe.**.domain.model.** { *; }
-keep class com.market.univpe.**.domain.meetup.** { *; }
-keep class com.market.univpe.**.dto.** { *; }

# 2. Interfaces de Servicios Retrofit (Chatbot Groq API & Vision AI Cloud Run)
-keep interface com.market.univpe.**.remote.** { *; }

# 3. Gson y TypeToken (parseo de DTOs, respuestas JSON de IA y Chatbot)
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# 4. Retrofit y OkHttp
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# 5. Google Maps y Servicios de Ubicación GPS
-keep class com.google.android.gms.maps.** { *; }
-keep class com.google.android.gms.location.** { *; }
-dontwarn com.google.android.gms.maps.**
-dontwarn com.google.android.gms.location.**

# 6. Firebase Cloud Messaging (FCM) y Servicio de Notificaciones Push
-keep class com.market.univpe.feature.notifications.service.** { *; }
-keep class * extends com.google.firebase.messaging.FirebaseMessagingService

# 7. Hilt + WorkManager (Workers en segundo plano y fábricas @HiltWorker)
-keep class com.market.univpe.**.workers.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.hilt.work.WorkerAssistedFactory { *; }
-keepclassmembers class * {
    @dagger.assisted.AssistedInject <init>(...);
}

# Proteger InputMerger de WorkManager (evita NoSuchMethodException en OverwritingInputMerger.<init>)
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
