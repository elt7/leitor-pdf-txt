# Keep the viewer entry point and lightweight helpers used via reflection-free XML inflation.
-keep class com.elt7.leitor.ViewerActivity { *; }

# PdfRenderer / print adapter names used by the framework.
-keep class com.elt7.leitor.pdf.PdfPrintAdapter { *; }

-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**
