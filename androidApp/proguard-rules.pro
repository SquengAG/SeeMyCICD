# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Line numbers, so that a crash's stack trace in Play Console, deobfuscated with the mapping
# file, points at the line. The source file names stay hidden.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
