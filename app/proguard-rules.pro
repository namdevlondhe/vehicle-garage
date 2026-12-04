# kotlinx.serialization: keep the generated serializers of the network DTOs and navigation routes.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class dev.namdev.garage.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.namdev.garage.**$$serializer { *; }

# Retrofit interfaces are created by reflection; their suspend functions need generic signatures.
-keepattributes Signature, Exceptions
-keep,allowobfuscation,allowshrinking interface dev.namdev.garage.core.network.VpicApi
-keep,allowobfuscation,allowshrinking interface dev.namdev.garage.core.network.RecallsApi
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
