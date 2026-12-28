# Gate Access

Aplicație Android personală pentru verificarea compatibilității brelocului de acces al porții.

## Prima versiune
- Verifică disponibilitatea NFC pe telefon.
- Scanează taguri NFC de 13,56 MHz și afișează UID-ul și tehnologiile raportate de Android.
- Explică limita hardware: telefonul nu poate citi RFID de 125 kHz.
- Nu copiază credentiale și nu trimite comenzi către poartă.

## Construire APK
GitHub Actions construiește automat APK-ul la fiecare push pe `main`. Deschide fila **Actions**, selectează **Build Android APK**, apoi descarcă artefactul `gate-access-debug-apk`.

## Limitări
Un tag de 125 kHz necesită un cititor extern compatibil. Pentru deschiderea porții va trebui identificat controlerul și configurată o integrare autorizată, compatibilă cu acesta.
