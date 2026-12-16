# Gson tworzy obiekty DTO przez refleksję, więc R8 nie może zmieniać ich nazw ani usuwać pól.
-keepattributes Signature, *Annotation*, Record, InnerClasses
-keep class pl.warstwa.app.data.remote.dto.** { *; }
