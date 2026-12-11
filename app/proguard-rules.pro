# Release shrinking is the app owner's decision; this file only pins what reflection needs.
-keep class app.hydra.engine.python.** { *; }
-keepclassmembers class * implements app.hydra.engine.python.BridgeCallback { *; }
-keepattributes *Annotation*
