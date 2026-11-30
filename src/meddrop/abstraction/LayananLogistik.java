package meddrop.abstraction;

import meddrop.encapsulation.PermintaanIGD;

/**
 * Kontrak layanan distribusi logistik medis (abstraksi lewat interface).
 */
public interface LayananLogistik {

    /** Mode REGULER (otomatis). */
    Hasil prosesPermintaan(String rsTujuan, String kebutuhan);

    /** Mode REGULER dengan unit/ID pasokan pilihan pengguna. */
    Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String idPasokanPilihan);

    /** Mode DARURAT SOS / Code Red (otomatis). */
    Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String infoPasienKritis, boolean daruratGolDarah);

    /** Mode DARURAT SOS / Code Red dengan unit/ID pasokan pilihan pengguna. */
    Hasil prosesPermintaan(String rsTujuan, String kebutuhan, String infoPasienKritis,
                           boolean daruratGolDarah, String idPasokanPilihan);

    /** Pengajuan e-Blangko lengkap. */
    Hasil prosesPermintaan(PermintaanIGD permintaan);

    /** Pengajuan e-Blangko lengkap dengan unit/ID pasokan pilihan pengguna. */
    Hasil prosesPermintaan(PermintaanIGD permintaan, String idPasokanPilihan);

    Hasil setujuiPermintaan(String idPermintaan);

    Hasil setujuiPermintaan(String idPermintaan, String unitPetugas);

    Hasil tolakPermintaan(String idPermintaan, String alasan);

    Hasil tolakPermintaan(String idPermintaan, String alasan, String unitPetugas);

    Hasil konfirmasiPenerimaan(String idPasokanAtauPermintaan, double suhuSaatTiba);

    /** Hasil operasi logistik; kode: OK, TIDAK_ADA_STOK, TIDAK_DITEMUKAN, STATUS_TIDAK_VALID, INPUT_TIDAK_VALID, AKSES_DITOLAK. */
    final class Hasil {
        private final boolean berhasil;
        private final String kode;
        private final String pesan;
        private final PasokanBiologis pasokan;
        private final PermintaanIGD permintaan;
        private final String suratJalan;

        private Hasil(boolean berhasil, String kode, String pesan, PasokanBiologis pasokan,
                      PermintaanIGD permintaan, String suratJalan) {
            this.berhasil = berhasil;
            this.kode = kode;
            this.pesan = pesan;
            this.pasokan = pasokan;
            this.permintaan = permintaan;
            this.suratJalan = suratJalan;
        }

        public static Hasil sukses(String pesan, PasokanBiologis pasokan, String suratJalan) {
            return new Hasil(true, "OK", pesan, pasokan, null, suratJalan);
        }

        public static Hasil sukses(String pesan, PasokanBiologis pasokan, PermintaanIGD permintaan, String suratJalan) {
            return new Hasil(true, "OK", pesan, pasokan, permintaan, suratJalan);
        }

        public static Hasil gagal(String kode, String pesan) {
            return new Hasil(false, kode, pesan, null, null, null);
        }

        public boolean isBerhasil() { return berhasil; }
        public String getKode() { return kode; }
        public String getPesan() { return pesan; }
        public PasokanBiologis getPasokan() { return pasokan; }
        public PermintaanIGD getPermintaan() { return permintaan; }
        public String getSuratJalan() { return suratJalan; }
    }
}
