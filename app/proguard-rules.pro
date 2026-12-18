# Batch 1.4.75 — aturan R8 rilis LagFix. SEMUA baris datar (tanpa kondisi/percabangan); tambah aturan hanya bila ada bukti.

# Tanpa obfuscation: log/crash/diagnostik app memuat nama kelas & jejak tumpukan mentah yang dibaca langsung (tanpa mapping.txt).
# Yang tetap bekerja: shrink kode, shrink resource, optimasi.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# Shizuku: `Shizuku.newProcess` private & dipanggil lewat refleksi (FstrimExecutor.sh, SilentInstaller.spawn, LogcatSnapshot.shizukuProcess).
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# WorkManager membuat TrimWorker lewat refleksi (nama kelas dari database kerja) -> konstruktor wajib ada.
-keep class com.lagfix.fstrim.TrimWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
