# Glance stores action callbacks by class name and creates them by reflection.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
# Keep readable stack traces for crash reports.
-keepattributes SourceFile,LineNumberTable
