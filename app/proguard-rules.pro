# Reglas de R8 para el APK de release.

# Los modelos JSON (Gson usa reflexión): si R8 renombrara sus campos, las respuestas del servidor
# dejarían de leerse sin ningún aviso. Se conservan tal cual.
-keep class cl.mastermartini.app.data.remote.** { *; }

# Retrofit lee los tipos genéricos (List<RecipeDto>, etc.) y las anotaciones en tiempo de ejecución
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses,EnclosingMethod

# Retrofit + funciones suspend
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# Avisos de librerías que R8 puede ignorar
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
