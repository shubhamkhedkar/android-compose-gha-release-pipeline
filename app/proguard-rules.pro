# R8 rules for Rentwise. Compose, AndroidX and Kotlin ship their own consumer
# rules, so nothing app-specific needs to be kept today. Keep stack traces
# readable in Play Console by retaining line numbers (mapping.txt is uploaded
# alongside the bundle by the release workflow).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
