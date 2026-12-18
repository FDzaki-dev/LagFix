#!/usr/bin/env bash
# Stale Run Guard BERBATAS WAKTU (Batch 1.4.62). Run 136151170773 (2026-12-18): `git ls-remote` tanpa batas waktu menunggu
# "SSL connection timeout" 301 dtk dari total 481 dtk run (63%), padahal kompilasi hanya ~145 dtk. Kini tiap percobaan
# dibatasi `timeout`, diulang beberapa kali, lalu FAIL-OPEN (peringatan, build lanjut) bila server tak terjangkau.
#
# Env: GITHUB_SHA (wajib); GUARD_ATTEMPTS (default 3), GUARD_TIMEOUT detik per percobaan (10), GUARD_PAUSE detik (3).
# Keluar 0 = lanjut build (SHA sama / tak bisa diverifikasi); 1 = run usang (main sudah maju).
set -u
: "${GITHUB_SHA:?GITHUB_SHA wajib diisi}"
attempts="${GUARD_ATTEMPTS:-3}"
per_try="${GUARD_TIMEOUT:-10}"
pause="${GUARD_PAUSE:-3}"

remote=""
for ((i = 1; i <= attempts; i++)); do
  remote="$(timeout "$per_try" git ls-remote origin refs/heads/main 2>/dev/null | cut -f1)"
  if [ -n "$remote" ]; then break; fi
  echo "Cek SHA remote main: percobaan $i/$attempts gagal atau lewat ${per_try} dtk"
  if [ "$i" -lt "$attempts" ]; then sleep "$pause"; fi
done

if [ -z "$remote" ]; then
  echo "::warning::Tidak bisa ambil SHA remote main setelah $attempts percobaan (network/repo issue?) - guard dilewati, lanjut build."
elif [ "$GITHUB_SHA" != "$remote" ]; then
  echo "::error::Stale run terdeteksi - GITHUB_SHA ($GITHUB_SHA) sudah bukan HEAD main lagi (HEAD sekarang: $remote). Run ini dibatalkan supaya tidak publish rilis untuk commit yang sudah usang."
  exit 1
else
  echo "OK - GITHUB_SHA sama dengan HEAD main ($GITHUB_SHA)."
fi
