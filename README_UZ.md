# Mening Omborim — 0.1.0

Android uchun o'zbek tilidagi, oflayn ombor ilovasi.

## Hozirgi holat
- Bosh sahifa maketi.
- SQLite ichki ma'lumotlar bazasi.
- Ishchilar, materiallar va harakatlar uchun boshlang'ich jadvallar.
- Android INTERNET ruxsati yo'q.
- GitHub Actions orqali APK yig'ish workflow'i.

## APK yaratish (telefon orqali)
1. ZIP faylni oching.
2. GitHub'da yangi, bo'sh repository yarating: `MeningOmborim`.
3. ZIP ichidagi barcha fayl va papkalarni repository'ga yuklang.
4. `Actions` bo'limini oching.
5. `Android APK yaratish` workflow'ini tanlab `Run workflow` bosing.
6. Yig'ilish tugagach, `Artifacts` ichidan `mening-omborim-debug-apk` faylini yuklab oling.
7. ZIP ichidagi `app-debug.apk` faylini Android telefoningizga o'rnating.

## Muhim
Bu dastlabki skelet. Ishchilarni qo'shish, materiallarni boshqarish, topshirish/qaytarish, imzo, PDF va zaxira nusxasi keyingi bosqichlarda qo'shiladi.
APK'ni kundalik ishda ishlatishdan oldin zaxiralash/tiklash va ma'lumotlar saqlanishi sinovdan o'tkazilishi shart.
