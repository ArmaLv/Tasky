# Keep Room entities and generated code (handled by Room's own rules).
# Keep Hilt generated components.
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
