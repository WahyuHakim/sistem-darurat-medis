# MedDrop Command Center (SistemDaruratMedis)

Aplikasi web lokal berbasis **Java murni** (`com.sun.net.httpserver.HttpServer`, tanpa Maven/Gradle dan tanpa library eksternal) untuk pencarian stok darah BDRS / UTD PMI, validasi rantai dingin (`1.0–8.0 °C`), dan distribusi darurat antar rumah sakit.

## Struktur Folder (4 Pilar OOP)

```text
SistemDaruratMedis/
├── src/
│   ├── App.java                          # Titik masuk server (port 8080) & data awal
│   └── meddrop/
│       ├── abstraction/                  # Pilar 1: Abstraction
│       │   ├── PasokanBiologis.java      # Abstract class kontrak pasokan biologis
│       │   └── LayananLogistik.java      # Interface kontrak layanan distribusi
│       ├── encapsulation/                # Pilar 2: Encapsulation
│       │   ├── AkunPetugas.java          # Akun petugas (hash SHA-256 + manajemen sesi)
│       │   ├── PermintaanIGD.java        # Validasi data permintaan IGD (atribut private)
│       │   └── ValidasiRantaiDingin.java # Aturan rentang suhu aman 1.0–8.0 °C
│       ├── inheritance/                  # Pilar 3: Inheritance
│       │   ├── KantungDarah.java         # Subclass PasokanBiologis (golongan, rhesus, volume)
│       │   └── SerumAntiBisa.java        # Subclass PasokanBiologis (toksin, nama, dosis)
│       ├── polymorphism/                 # Pilar 4: Polymorphism
│       │   └── SmartDispatchService.java # Overriding cekKompatibilitas/kendaraan & overloading prosesPermintaan
│       ├── util/
│       │   ├── JsonHelper.java           # Parser & writer JSON tanpa library luar
│       │   └── SuratJalanGenerator.java  # Cetak & simpan SuratJalan_<ID>.txt
│       └── server/
│           └── MedDropServer.java        # HTTP server file statis & REST API (/api/*)
└── web/                                  # Antarmuka web (index.html, styles.css, app.js, assets/)
```

## Compile & Run (PowerShell)

```powershell
if (Test-Path bin) { Remove-Item -Recurse -Force bin }; javac -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp bin App
```

> Catatan: Jika `javac`/`java` belum ada di PATH Windows, gunakan path JDK lengkap `C:\Program Files\Apache NetBeans\jdk\bin\javac.exe` dan `C:\Program Files\Apache NetBeans\jdk\bin\java.exe` (atau jalankan Build `Ctrl+Shift+B` dan task **Run MedDrop Server** di VS Code).
