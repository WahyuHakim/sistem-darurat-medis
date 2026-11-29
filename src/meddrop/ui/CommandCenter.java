package meddrop.ui;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;

import meddrop.core.KantungDarah;
import meddrop.core.PasokanBiologis;
import meddrop.core.SerumAntiBisa;
import meddrop.ui.MedicalStickers.IconKind;
import meddrop.ui.MedicalStickers.StickerBadge;
import meddrop.ui.MedicalStickers.StickerTableRenderer;
import meddrop.util.AlarmSystem;
import meddrop.util.CetakResi;

/**
 * Pusat Komando Distribusi Medis Darurat (Swing UI + 4 Pilar OOP).
 */
public class CommandCenter extends JFrame {

    private static final String OPSI_UNKNOWN = "Belum Diketahui (Protokol O-)";

    // POLYMORPHISM: Koleksi bertipe superclass menampung KantungDarah & SerumAntiBisa
    private final List<PasokanBiologis> daftarStok = new ArrayList<>();
    private final List<PasokanBiologis> daftarTampil = new ArrayList<>();
    private PasokanBiologis pasokanTerpilih;

    // Header & Banner SOS
    private JPanel headerPanel;
    private JPanel sosAlertBanner;
    private JLabel lblSosDetail;
    private StickerBadge badgeStatusHeader;

    // Panel Stok & Filter
    private JTextField txtCari;
    private JComboBox<String> cmbFilterStatus;
    private StickerBadge badgeReadyCount;
    private StickerBadge badgeRusakCount;
    private StickerBadge badgeKirimCount;
    private JTable tabelStok;
    private DefaultTableModel tableModel;

    // Panel Detail Pasokan Terpilih
    private StickerBadge badgeDetailId;
    private JLabel lblDetailUnit;
    private JLabel lblDetailKontak;
    private JLabel lblDetailSpec;
    private JTextArea txtDetailKirim;
    private JButton btnKonfirmasiTerima;

    // Panel Form Permintaan IGD & Log
    private JTextField txtRsPemohon;
    private JComboBox<String> cmbKebutuhan;
    private JCheckBox chkDaruratGolDarah;
    private JTextField txtPasienSOS;
    private JTextArea areaLogRadar;

    public CommandCenter() {
        inisialisasiDataStok();
        setupTampilanGUI();
        terapkanFilter();
        if (!daftarTampil.isEmpty()) {
            tabelStok.setRowSelectionInterval(0, 0);
        }
    }

    private void inisialisasiDataStok() {
        daftarStok.add(new KantungDarah("BLD-101", "UTD PMI Kota Pusat", "0811-2201-101 (Kurir 24J)", 4.2, "A", "+"));
        daftarStok.add(new KantungDarah("BLD-102", "BDRS RSUD Cut Meutia", "0812-3302-102 (BDRS)", 11.5, "AB", "-"));
        daftarStok.add(new KantungDarah("BLD-103", "BDRS RSUD Harapan Kita", "0813-4403-103 (BDRS)", 3.8, "AB", "-"));
        daftarStok.add(new KantungDarah("BLD-104", "UTD PMI Pusat Jakarta", "0811-5504-104 (IGD Link)", 2.5, "O", "-"));
        daftarStok.add(new KantungDarah("BLD-105", "BDRS RSUD Dr. Soetomo", "0812-6605-105 (BDRS)", 4.6, "B", "+"));
        daftarStok.add(new KantungDarah("BLD-106", "UTD PMI Kota Bandung", "0815-7706-106 (Kurir 24J)", 3.1, "A", "-"));
        daftarStok.add(new KantungDarah("BLD-107", "BDRS RSUD Dr. Sardjito", "0813-8807-107 (BDRS)", 5.2, "B", "-"));
        daftarStok.add(new KantungDarah("BLD-108", "BDRS RSUD Tarakan", "0811-1008-108 (BDRS)", 4.0, "AB", "+"));
        daftarStok.add(new KantungDarah("BLD-109", "UTD PMI Kota Surabaya", "0816-1109-109 (Kurir 24J)", 3.5, "O", "+"));
        daftarStok.add(new SerumAntiBisa("SRM-201", "BDRS & Farmasi Dinkes", "0811-2021-201 (Apt. Jaga)", 5.0, "Neurotoksin"));
        daftarStok.add(new SerumAntiBisa("SRM-202", "BDRS RSUD Pasar Minggu", "0812-2022-202 (BDRS)", 0.4, "Hemotoksin"));
        daftarStok.add(new SerumAntiBisa("SRM-203", "BDRS RSUP Dr. Kariadi", "0813-2023-203 (Farmasi)", 4.5, "Hemotoksin"));
    }

    private void setupTampilanGUI() {
        setTitle("MedDrop Command Center - Sistem Distribusi Darah & Serum Darurat");
        setSize(1280, 800);
        setMinimumSize(new Dimension(1120, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(MedicalStickers.BG_CANVAS);
        setContentPane(root);

        root.add(buatHeaderContainer(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(12, 12));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(6, 14, 14, 14));

        JPanel centerGrid = new JPanel(new GridBagLayout());
        centerGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.63;
        gbc.insets = new Insets(0, 0, 0, 12);
        centerGrid.add(buatPanelStok(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.37;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerGrid.add(buatPanelForm(), gbc);

        body.add(centerGrid, BorderLayout.CENTER);
        body.add(buatPanelLog(), BorderLayout.SOUTH);
        root.add(body, BorderLayout.CENTER);
    }

    private JPanel buatHeaderContainer() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        headerPanel = new JPanel(new BorderLayout(16, 6));
        headerPanel.setBackground(MedicalStickers.HEADER_NORMAL);
        headerPanel.setBorder(new EmptyBorder(10, 18, 10, 18));

        // Kiri: Logo + Judul + Deretan Stiker Medis
        JPanel leftWrap = new JPanel(new BorderLayout(12, 4));
        leftWrap.setOpaque(false);
        leftWrap.add(MedicalStickers.buatLogoMedis(), BorderLayout.WEST);

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("MEDDROP COMMAND CENTER");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Distribusi Terpusat BDRS / UTD PMI & Serum Anti-Bisa Darurat");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(203, 213, 225));
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel stickerStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        stickerStrip.setOpaque(false);
        stickerStrip.setBorder(new EmptyBorder(5, 0, 0, 0));
        stickerStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
        stickerStrip.add(new StickerBadge("MED-READY", IconKind.CROSS,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD));
        stickerStrip.add(new StickerBadge("BDRS / UTD", IconKind.SHIELD,
                MedicalStickers.BLUE_BG, MedicalStickers.BLUE_FG, MedicalStickers.BLUE_BD));
        stickerStrip.add(new StickerBadge("COLD-CHAIN 1-8°C", IconKind.COLD,
                new Color(224, 242, 254), new Color(3, 105, 161), new Color(56, 189, 248)));
        stickerStrip.add(new StickerBadge("BLOOD / SERUM", IconKind.DROP,
                MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD));

        titleBox.add(lblTitle);
        titleBox.add(lblSub);
        titleBox.add(stickerStrip);
        leftWrap.add(titleBox, BorderLayout.CENTER);

        // Kanan: Badge Status + Tombol Reset Tampilan/Darurat
        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        GridBagConstraints rg = new GridBagConstraints();
        rg.gridx = 0;
        rg.anchor = GridBagConstraints.EAST;
        rg.insets = new Insets(2, 0, 4, 0);

        badgeStatusHeader = new StickerBadge("STATUS: STANDBY NORMAL", IconKind.CROSS,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD);
        rightWrap.add(badgeStatusHeader, rg);

        rg.gridy = 1;
        rg.insets = new Insets(2, 0, 0, 0);
        JButton btnResetHeader = MedicalStickers.buatTombol("Reset Tampilan / Darurat",
                new Color(51, 65, 85), Color.WHITE);
        btnResetHeader.addActionListener(e -> resetTampilanDarurat());
        rightWrap.add(btnResetHeader, rg);

        headerPanel.add(leftWrap, BorderLayout.CENTER);
        headerPanel.add(rightWrap, BorderLayout.EAST);

        // Banner SOS terpisah agar teks tidak pernah bertabrakan dengan header
        sosAlertBanner = new JPanel(new BorderLayout(12, 0));
        sosAlertBanner.setBackground(MedicalStickers.SOS_BANNER_BG);
        sosAlertBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, MedicalStickers.SOS_BANNER_BORDER),
                new EmptyBorder(8, 18, 8, 18)));
        sosAlertBanner.setVisible(false);

        JPanel sosLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        sosLeft.setOpaque(false);
        sosLeft.add(new StickerBadge("SOS URGENT", IconKind.ALERT,
                MedicalStickers.ACCENT_RED, Color.WHITE, MedicalStickers.HEADER_SOS));
        lblSosDetail = new JLabel("MODE CODE RED AKTIF");
        lblSosDetail.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSosDetail.setForeground(MedicalStickers.HEADER_SOS);
        sosLeft.add(lblSosDetail);

        JButton btnTutupSOS = MedicalStickers.buatTombol("Matikan Mode SOS",
                MedicalStickers.ACCENT_RED, Color.WHITE);
        btnTutupSOS.addActionListener(e -> resetTampilanDarurat());

        sosAlertBanner.add(sosLeft, BorderLayout.CENTER);
        sosAlertBanner.add(btnTutupSOS, BorderLayout.EAST);

        container.add(headerPanel);
        container.add(sosAlertBanner);
        return container;
    }

    private JPanel buatPanelStok() {
        JPanel card = buatKartuPutih();
        card.setLayout(new BorderLayout(0, 8));

        // Judul & Summary Badges
        JPanel topBar = new JPanel(new BorderLayout(8, 6));
        topBar.setOpaque(false);

        JLabel lblJudul = new JLabel("STOK JARINGAN BDRS & UTD PMI");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblJudul.setForeground(MedicalStickers.TEXT_PRIMARY);
        lblJudul.setBorder(new EmptyBorder(0, 0, 0, 8));

        JPanel countBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        countBar.setOpaque(false);
        badgeReadyCount = new StickerBadge("Ready Aman: 0", IconKind.CROSS,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD);
        badgeRusakCount = new StickerBadge("Ditolak Suhu: 0", IconKind.ALERT,
                MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD);
        badgeKirimCount = new StickerBadge("Dalam Kirim: 0", IconKind.SHIELD,
                MedicalStickers.AMBER_BG, MedicalStickers.AMBER_FG, MedicalStickers.AMBER_BD);
        countBar.add(badgeReadyCount);
        countBar.add(badgeRusakCount);
        countBar.add(badgeKirimCount);

        JPanel titleRow = new JPanel(new BorderLayout(8, 4));
        titleRow.setOpaque(false);
        titleRow.add(lblJudul, BorderLayout.WEST);
        titleRow.add(countBar, BorderLayout.EAST);

        // Bar Pencarian & Filter Instan
        JPanel filterBar = new JPanel(new GridBagLayout());
        filterBar.setBackground(MedicalStickers.BG_SUBTLE);
        filterBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MedicalStickers.BORDER_CLINICAL),
                new EmptyBorder(6, 8, 6, 8)));

        GridBagConstraints fg = new GridBagConstraints();
        fg.gridy = 0;
        fg.insets = new Insets(0, 4, 0, 4);
        fg.fill = GridBagConstraints.HORIZONTAL;

        JLabel lblCari = new JLabel("Cari Unit/Gol/Serum:");
        lblCari.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCari.setForeground(MedicalStickers.TEXT_MUTED);
        fg.gridx = 0;
        fg.weightx = 0;
        filterBar.add(lblCari, fg);

        txtCari = new JTextField();
        txtCari.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtCari.setToolTipText("Ketik golongan darah (A+, O-), serum (Neurotoksin), atau nama BDRS/PMI");
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { terapkanFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { terapkanFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { terapkanFilter(); }
        });
        fg.gridx = 1;
        fg.weightx = 1.0;
        filterBar.add(txtCari, fg);

        String[] filterOpsi = {"Semua Unit", "READY & Suhu Aman", "Ditolak (Suhu Rusak)", "Dalam Kirim / Diterima"};
        cmbFilterStatus = new JComboBox<>(filterOpsi);
        cmbFilterStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbFilterStatus.addActionListener(e -> terapkanFilter());
        fg.gridx = 2;
        fg.weightx = 0;
        filterBar.add(cmbFilterStatus, fg);

        JButton btnResetFilter = MedicalStickers.buatTombol("Reset", MedicalStickers.ACCENT_SLATE, Color.WHITE);
        btnResetFilter.setBorder(new EmptyBorder(5, 10, 5, 10));
        btnResetFilter.addActionListener(e -> {
            txtCari.setText("");
            cmbFilterStatus.setSelectedIndex(0);
            terapkanFilter();
        });
        fg.gridx = 3;
        filterBar.add(btnResetFilter, fg);

        topBar.add(titleRow, BorderLayout.NORTH);
        topBar.add(filterBar, BorderLayout.SOUTH);
        card.add(topBar, BorderLayout.NORTH);

        // Tabel Stok
        String[] kolom = {"ID", "Unit Pengirim", "Pasokan Medis", "Suhu", "Rantai Dingin", "Status Logistik"};
        tableModel = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelStok = new JTable(tableModel);
        tabelStok.setRowHeight(30);
        tabelStok.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelStok.setShowGrid(false);
        tabelStok.setIntercellSpacing(new Dimension(0, 0));
        tabelStok.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabelStok.getTableHeader().setBackground(MedicalStickers.BG_SUBTLE);
        tabelStok.getTableHeader().setForeground(MedicalStickers.TEXT_PRIMARY);
        tabelStok.getTableHeader().setReorderingAllowed(false);

        StickerTableRenderer renderer = new StickerTableRenderer();
        for (int i = 0; i < tabelStok.getColumnCount(); i++) {
            tabelStok.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        aturLebarKolomTabel();

        tabelStok.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tabelStok.getSelectedRow();
                if (row >= 0 && row < daftarTampil.size()) {
                    tampilkanDetailPasokan(daftarTampil.get(row));
                }
            }
        });

        JScrollPane scrollTabel = new JScrollPane(tabelStok);
        scrollTabel.setBorder(BorderFactory.createLineBorder(MedicalStickers.BORDER_CLINICAL));
        scrollTabel.getViewport().setBackground(MedicalStickers.BG_CARD);
        card.add(scrollTabel, BorderLayout.CENTER);

        // Card Detail Pasokan Terpilih
        card.add(buatPanelDetail(), BorderLayout.SOUTH);
        return card;
    }

    private void aturLebarKolomTabel() {
        TableColumnModel cm = tabelStok.getColumnModel();
        int[] widths = {62, 165, 175, 58, 114, 122};
        for (int i = 0; i < widths.length; i++) {
            cm.getColumn(i).setPreferredWidth(widths[i]);
            cm.getColumn(i).setMinWidth(widths[i] - 6);
        }
    }

    private JPanel buatPanelDetail() {
        JPanel detail = new JPanel(new BorderLayout(10, 8));
        detail.setBackground(MedicalStickers.BG_SUBTLE);
        detail.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MedicalStickers.BORDER_CLINICAL),
                new EmptyBorder(10, 12, 10, 12)));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);

        JPanel leftHead = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftHead.setOpaque(false);
        JLabel lblJudul = new JLabel("DETAIL PASOKAN TERPILIH");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblJudul.setForeground(MedicalStickers.TEXT_PRIMARY);
        badgeDetailId = new StickerBadge("PILIH BARIS", IconKind.NONE,
                MedicalStickers.BLUE_BG, MedicalStickers.BLUE_FG, MedicalStickers.BLUE_BD);
        leftHead.add(lblJudul);
        leftHead.add(badgeDetailId);

        btnKonfirmasiTerima = MedicalStickers.buatTombol("Konfirmasi Diterima IGD",
                MedicalStickers.ACCENT_TEAL, Color.WHITE);
        btnKonfirmasiTerima.setEnabled(false);
        btnKonfirmasiTerima.setBackground(new Color(226, 232, 240));
        btnKonfirmasiTerima.addActionListener(e -> konfirmasiDiterimaIGD());

        head.add(leftHead, BorderLayout.WEST);
        head.add(btnKonfirmasiTerima, BorderLayout.EAST);

        JPanel infoWrap = new JPanel(new GridBagLayout());
        infoWrap.setOpaque(false);
        GridBagConstraints ig = new GridBagConstraints();
        ig.fill = GridBagConstraints.HORIZONTAL;
        ig.weightx = 1.0;

        JPanel row1 = new JPanel(new GridLayout(1, 2, 14, 0));
        row1.setOpaque(false);
        lblDetailUnit = buatLabelDetail("Unit Pengirim : -");
        lblDetailKontak = buatLabelDetail("Kontak Unit   : -");
        row1.add(lblDetailUnit);
        row1.add(lblDetailKontak);

        ig.gridx = 0;
        ig.gridy = 0;
        ig.insets = new Insets(0, 0, 4, 0);
        infoWrap.add(row1, ig);

        lblDetailSpec = buatLabelDetail("Spesifikasi   : -");
        ig.gridy = 1;
        infoWrap.add(lblDetailSpec, ig);

        txtDetailKirim = new JTextArea("Status Kirim  : -");
        txtDetailKirim.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtDetailKirim.setForeground(MedicalStickers.TEXT_PRIMARY);
        txtDetailKirim.setOpaque(false);
        txtDetailKirim.setEditable(false);
        txtDetailKirim.setFocusable(false);
        txtDetailKirim.setLineWrap(true);
        txtDetailKirim.setWrapStyleWord(true);
        txtDetailKirim.setBorder(null);
        ig.gridy = 2;
        ig.insets = new Insets(0, 0, 0, 0);
        infoWrap.add(txtDetailKirim, ig);

        detail.add(head, BorderLayout.NORTH);
        detail.add(infoWrap, BorderLayout.CENTER);
        return detail;
    }

    private JLabel buatLabelDetail(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(MedicalStickers.TEXT_PRIMARY);
        return lbl;
    }

    private JPanel buatPanelForm() {
        JPanel card = buatKartuPutih();
        card.setLayout(new BorderLayout(0, 8));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        JLabel lblJudul = new JLabel("FORMULIR PERMINTAAN IGD");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblJudul.setForeground(MedicalStickers.TEXT_PRIMARY);
        lblJudul.setBorder(new EmptyBorder(0, 0, 0, 8));
        head.add(lblJudul, BorderLayout.WEST);
        head.add(new StickerBadge("SMART DISPATCH", IconKind.CROSS,
                MedicalStickers.BLUE_BG, MedicalStickers.BLUE_FG, MedicalStickers.BLUE_BD), BorderLayout.EAST);

        JPanel form = new JPanel(new GridBagLayout()) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                if (getParent() != null) {
                    d.width = Math.max(200, getParent().getWidth());
                }
                return d;
            }
        };
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        txtRsPemohon = new JTextField("IGD RSUD Kota");
        txtRsPemohon.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        String[] opsiKebutuhan = {
                "AB-", "A+", "A-", "B+", "B-", "AB+", "O+", "O-",
                OPSI_UNKNOWN, "Neurotoksin", "Hemotoksin"
        };
        cmbKebutuhan = new JComboBox<>(opsiKebutuhan);
        cmbKebutuhan.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        chkDaruratGolDarah = new JCheckBox("Gol. darah belum diketahui (arahkan stok darurat O-)");
        chkDaruratGolDarah.setOpaque(false);
        chkDaruratGolDarah.setFont(new Font("Segoe UI", Font.BOLD, 11));
        chkDaruratGolDarah.setForeground(MedicalStickers.RED_FG);
        chkDaruratGolDarah.addActionListener(e -> {
            if (chkDaruratGolDarah.isSelected()) {
                cmbKebutuhan.setSelectedItem(OPSI_UNKNOWN);
            } else if (OPSI_UNKNOWN.equals(cmbKebutuhan.getSelectedItem())) {
                cmbKebutuhan.setSelectedIndex(0);
            }
        });
        cmbKebutuhan.addActionListener(e -> {
            chkDaruratGolDarah.setSelected(OPSI_UNKNOWN.equals(cmbKebutuhan.getSelectedItem()));
        });

        txtPasienSOS = new JTextField();
        txtPasienSOS.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtPasienSOS.setToolTipText("Diisi nama/kondisi pasien kritis saat menekan tombol Darurat SOS");

        int row = 0;
        row = tambahFieldForm(form, g, row, "Rumah Sakit / IGD Pemohon", txtRsPemohon);
        row = tambahFieldForm(form, g, row, "Kebutuhan Darah / Serum Anti-Bisa", cmbKebutuhan);

        g.gridy = row++;
        g.insets = new Insets(0, 0, 6, 0);
        form.add(chkDaruratGolDarah, g);

        row = tambahFieldForm(form, g, row, "Nama / Info Pasien Kritis (Khusus SOS)", txtPasienSOS);

        // Stiker protokol klinis di form (BoxLayout agar tetap 1 baris rapi)
        JPanel protoStrip = new JPanel();
        protoStrip.setLayout(new BoxLayout(protoStrip, BoxLayout.X_AXIS));
        protoStrip.setOpaque(false);
        protoStrip.add(new StickerBadge("SUHU 1-8°C", IconKind.COLD,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD));
        protoStrip.add(Box.createHorizontalStrut(6));
        protoStrip.add(new StickerBadge("DARURAT O-", IconKind.DROP,
                MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD));
        protoStrip.add(Box.createHorizontalStrut(6));
        protoStrip.add(new StickerBadge("AUTO-RESI", IconKind.SHIELD,
                MedicalStickers.BLUE_BG, MedicalStickers.BLUE_FG, MedicalStickers.BLUE_BD));
        protoStrip.add(Box.createHorizontalGlue());
        g.gridy = row++;
        g.insets = new Insets(2, 0, 8, 0);
        form.add(protoStrip, g);

        // Tombol aksi
        JButton btnReguler = MedicalStickers.buatTombol("KIRIM PERMINTAAN REGULER",
                MedicalStickers.ACCENT_BLUE, Color.WHITE);
        btnReguler.setBorder(new EmptyBorder(8, 12, 8, 12));
        btnReguler.addActionListener(e -> {
            String rs = txtRsPemohon.getText().trim();
            String keb = String.valueOf(cmbKebutuhan.getSelectedItem());
            prosesPermintaan(rs, keb);
        });

        JButton btnSOS = MedicalStickers.buatTombol("SINYAL DARURAT SOS (CODE RED)",
                MedicalStickers.ACCENT_RED, Color.WHITE);
        btnSOS.setBorder(new EmptyBorder(8, 12, 8, 12));
        btnSOS.addActionListener(e -> {
            String rs = txtRsPemohon.getText().trim();
            String keb = String.valueOf(cmbKebutuhan.getSelectedItem());
            String pasien = txtPasienSOS.getText().trim();
            if (pasien.isEmpty()) {
                pasien = "Pasien Kritis Tanpa Identitas";
            }
            boolean daruratGol = chkDaruratGolDarah.isSelected() || OPSI_UNKNOWN.equals(keb);
            prosesPermintaan(rs, keb, pasien, daruratGol);
        });

        JButton btnReset = MedicalStickers.buatTombol("Reset Tampilan & Mode Darurat",
                MedicalStickers.ACCENT_SLATE, Color.WHITE);
        btnReset.setBorder(new EmptyBorder(8, 12, 8, 12));
        btnReset.addActionListener(e -> resetTampilanDarurat());

        g.insets = new Insets(3, 0, 3, 0);
        g.gridy = row++;
        form.add(btnReguler, g);
        g.gridy = row++;
        form.add(btnSOS, g);
        g.gridy = row++;
        form.add(btnReset, g);

        g.gridy = row;
        g.weighty = 1.0;
        form.add(Box.createVerticalGlue(), g);

        JScrollPane scrollForm = new JScrollPane(form);
        scrollForm.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollForm.setBorder(null);
        scrollForm.getViewport().setBackground(MedicalStickers.BG_CARD);

        card.add(head, BorderLayout.NORTH);
        card.add(scrollForm, BorderLayout.CENTER);
        return card;
    }

    private int tambahFieldForm(JPanel form, GridBagConstraints g, int row, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(MedicalStickers.TEXT_MUTED);
        g.gridy = row++;
        g.insets = new Insets(2, 0, 2, 0);
        form.add(lbl, g);

        field.setPreferredSize(new Dimension(200, 28));
        g.gridy = row++;
        g.insets = new Insets(0, 0, 6, 0);
        form.add(field, g);
        return row;
    }

    private JPanel buatPanelLog() {
        JPanel card = buatKartuPutih();
        card.setLayout(new BorderLayout(0, 6));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JLabel lbl = new JLabel("LOG RADAR VALIDASI OOP & SMART DISPATCH");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(MedicalStickers.TEXT_PRIMARY);
        lbl.setBorder(new EmptyBorder(0, 0, 0, 8));

        JButton btnClear = MedicalStickers.buatTombol("Bersihkan Log", MedicalStickers.ACCENT_SLATE, Color.WHITE);
        btnClear.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnClear.addActionListener(e -> areaLogRadar.setText(">> Log radar dibersihkan.\n"));

        head.add(lbl, BorderLayout.WEST);
        head.add(btnClear, BorderLayout.EAST);

        areaLogRadar = new JTextArea(5, 50);
        areaLogRadar.setEditable(false);
        areaLogRadar.setBackground(MedicalStickers.HEADER_NORMAL);
        areaLogRadar.setForeground(new Color(226, 232, 240));
        areaLogRadar.setFont(new Font("Consolas", Font.PLAIN, 12));
        areaLogRadar.setBorder(new EmptyBorder(8, 10, 8, 10));
        areaLogRadar.setText(">> Sistem MedDrop siap. Klik baris tabel untuk melihat detail unit BDRS/UTD PMI.\n");

        JScrollPane scroll = new JScrollPane(areaLogRadar);
        scroll.setBorder(BorderFactory.createLineBorder(MedicalStickers.BORDER_CLINICAL));

        card.add(head, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel buatKartuPutih() {
        JPanel card = new JPanel();
        card.setBackground(MedicalStickers.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(MedicalStickers.BORDER_CLINICAL),
                new EmptyBorder(12, 14, 12, 14)));
        return card;
    }

    private void terapkanFilter() {
        String kata = txtCari == null ? "" : txtCari.getText().trim().toLowerCase();
        String modeFilter = cmbFilterStatus == null ? "Semua Unit" : String.valueOf(cmbFilterStatus.getSelectedItem());

        daftarTampil.clear();
        int ready = 0;
        int rusak = 0;
        int kirim = 0;

        for (PasokanBiologis item : daftarStok) {
            if (!item.isLayakPakai()) {
                rusak++;
            } else if (PasokanBiologis.STATUS_PENGIRIMAN.equals(item.getStatusLogistik())) {
                kirim++;
            } else if (item.siapDikirim()) {
                ready++;
            }

            boolean cocokCari = kata.isEmpty()
                    || item.getIdPasokan().toLowerCase().contains(kata)
                    || item.getUnitPengirim().toLowerCase().contains(kata)
                    || item.getKontakPengirim().toLowerCase().contains(kata)
                    || item.getInfoSpesifik().toLowerCase().contains(kata)
                    || item.getStatusLogistik().toLowerCase().contains(kata);

            boolean cocokStatus = switch (modeFilter) {
                case "READY & Suhu Aman" -> item.siapDikirim();
                case "Ditolak (Suhu Rusak)" -> !item.isLayakPakai();
                case "Dalam Kirim / Diterima" -> !PasokanBiologis.STATUS_TERSEDIA.equals(item.getStatusLogistik());
                default -> true;
            };

            if (cocokCari && cocokStatus) {
                daftarTampil.add(item);
            }
        }

        badgeReadyCount.setStyle("Ready Aman: " + ready, IconKind.CROSS,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD);
        badgeRusakCount.setStyle("Ditolak Suhu: " + rusak, IconKind.ALERT,
                MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD);
        badgeKirimCount.setStyle("Dalam Kirim: " + kirim, IconKind.SHIELD,
                MedicalStickers.AMBER_BG, MedicalStickers.AMBER_FG, MedicalStickers.AMBER_BD);

        muatUlangTabel();
    }

    private void muatUlangTabel() {
        tableModel.setRowCount(0);
        int selectedIndex = -1;
        for (int i = 0; i < daftarTampil.size(); i++) {
            PasokanBiologis item = daftarTampil.get(i);
            String statusSuhu = item.isLayakPakai() ? "AMAN" : "RUSAK";
            tableModel.addRow(new Object[]{
                    item.getIdPasokan(),
                    item.getUnitPengirim(),
                    item.getInfoSpesifik(),
                    item.getSuhuPenyimpanan() + " °C",
                    statusSuhu,
                    item.getStatusLogistik()
            });
            if (item == pasokanTerpilih) {
                selectedIndex = i;
            }
        }
        if (selectedIndex >= 0) {
            tabelStok.setRowSelectionInterval(selectedIndex, selectedIndex);
            tampilkanDetailPasokan(pasokanTerpilih);
        } else if (daftarTampil.isEmpty()) {
            tampilkanDetailPasokan(null);
        }
    }

    private void tampilkanDetailPasokan(PasokanBiologis item) {
        this.pasokanTerpilih = item;
        if (item == null) {
            badgeDetailId.setStyle("TIDAK ADA DATA", IconKind.NONE,
                    MedicalStickers.BLUE_BG, MedicalStickers.BLUE_FG, MedicalStickers.BLUE_BD);
            lblDetailUnit.setText("Unit Pengirim : -");
            lblDetailKontak.setText("Kontak Unit   : -");
            lblDetailSpec.setText("Spesifikasi   : -");
            txtDetailKirim.setText("Status Kirim  : -");
            btnKonfirmasiTerima.setEnabled(false);
            btnKonfirmasiTerima.setBackground(new Color(226, 232, 240));
            return;
        }

        if (!item.isLayakPakai()) {
            badgeDetailId.setStyle(item.getIdPasokan() + " (DIBLOKIR)", IconKind.ALERT,
                    MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD);
        } else {
            badgeDetailId.setStyle(item.getIdPasokan(), IconKind.CROSS,
                    MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD);
        }

        String kondisiSuhu = item.isLayakPakai() ? "Aman 1-8°C" : "RUSAK / DI LUAR BATAS";
        lblDetailUnit.setText("Unit Pengirim : " + item.getUnitPengirim());
        lblDetailKontak.setText("Kontak Unit   : " + item.getKontakPengirim());
        lblDetailSpec.setText("Spesifikasi   : " + item.getInfoSpesifik() + " | Suhu: " + item.getSuhuPenyimpanan() + " °C (" + kondisiSuhu + ")");

        if (PasokanBiologis.STATUS_TERSEDIA.equals(item.getStatusLogistik())) {
            txtDetailKirim.setText("Status Kirim  : " + item.getStatusLogistik());
        } else {
            txtDetailKirim.setText("Status Kirim  : " + item.getStatusLogistik()
                    + " -> " + item.getRsTujuanAktif() + " | Armada: " + item.getArmadaAktif());
        }

        boolean bisaKonfirmasi = PasokanBiologis.STATUS_PENGIRIMAN.equals(item.getStatusLogistik());
        btnKonfirmasiTerima.setEnabled(bisaKonfirmasi);
        btnKonfirmasiTerima.setBackground(bisaKonfirmasi ? MedicalStickers.ACCENT_TEAL : new Color(226, 232, 240));
    }

    // =========================================================================
    // PILAR 4: POLYMORPHISM - METHOD OVERLOADING
    // =========================================================================

    // OVERLOAD 1: Jalur Distribusi Reguler (2 Parameter)
    public void prosesPermintaan(String rsTujuan, String kebutuhan) {
        String tujuan = (rsTujuan == null || rsTujuan.isBlank()) ? "IGD RSUD Tujuan" : rsTujuan.trim();
        areaLogRadar.setText(">> [MODE REGULER] Memproses permintaan rutin dari " + tujuan + "...\n");
        jalankanSimulasiDispatch(tujuan, kebutuhan, false, "-", OPSI_UNKNOWN.equals(kebutuhan));
    }

    // OVERLOAD 2: Jalur Darurat SOS / Code Red (4 Parameter)
    public void prosesPermintaan(String rsTujuan, String kebutuhan, String infoPasienKritis, boolean daruratGolDarah) {
        String tujuan = (rsTujuan == null || rsTujuan.isBlank()) ? "IGD RSUD Tujuan" : rsTujuan.trim();
        headerPanel.setBackground(MedicalStickers.HEADER_SOS);
        badgeStatusHeader.setStyle("SOS CODE RED AKTIF", IconKind.ALERT,
                MedicalStickers.RED_BG, MedicalStickers.RED_FG, MedicalStickers.RED_BD);
        lblSosDetail.setText("DARURAT CODE RED | Pasien: " + infoPasienKritis.toUpperCase()
                + (daruratGolDarah ? " | Protokol Darurat O-" : " | Target: " + kebutuhan));
        sosAlertBanner.setVisible(true);

        AlarmSystem.bunyikanSirineSOS();
        areaLogRadar.setText(">> [SINYAL SOS CODE RED] Pasien: " + infoPasienKritis + " | RS: " + tujuan + "\n");
        jalankanSimulasiDispatch(tujuan, kebutuhan, true, infoPasienKritis, daruratGolDarah);
    }

    private void jalankanSimulasiDispatch(String rsTujuan, String kebutuhan, boolean isSOS,
                                          String infoPasien, boolean daruratGolDarah) {
        new Thread(() -> {
            try {
                String targetCari = (daruratGolDarah || OPSI_UNKNOWN.equals(kebutuhan)) ? "O-" : kebutuhan;
                if (daruratGolDarah || OPSI_UNKNOWN.equals(kebutuhan)) {
                    tulisLog(">> [PROTOKOL O-] Golongan darah belum diketahui -> mengarahkan ke stok darurat O-.");
                }
                tulisLog(">> Memindai jaringan BDRS & UTD PMI untuk kebutuhan: [" + targetCari + "]...");
                Thread.sleep(250);

                PasokanBiologis pasokanCocok = null;
                synchronized (daftarStok) {
                    // Tahap 1: Cari kecocokan persis yang layak pakai & TERSEDIA
                    for (PasokanBiologis item : daftarStok) {
                        boolean relevan = apakahRelevan(item, targetCari);
                        if (!item.isLayakPakai() && relevan) {
                            tulisLog("   [DITOLAK ENKAPSULASI] " + item.getIdPasokan() + " (" + item.getUnitPengirim()
                                    + ") suhu " + item.getSuhuPenyimpanan() + "°C di luar 1.0-8.0°C! Diblokir.");
                            continue;
                        }
                        if (item.isLayakPakai() && !PasokanBiologis.STATUS_TERSEDIA.equals(item.getStatusLogistik()) && relevan) {
                            tulisLog("   [CEGAH KIRIM GANDA] " + item.getIdPasokan() + " berstatus " + item.getStatusLogistik() + ".");
                            continue;
                        }
                        if (item.siapDikirim() && cocokUtama(item, targetCari)) {
                            pasokanCocok = item;
                            break;
                        }
                    }

                    // Tahap 2: Fallback Polymorphism ke donor universal O- saat darurat darah
                    if (pasokanCocok == null && (isSOS || daruratGolDarah) && isTargetDarah(targetCari)) {
                        for (PasokanBiologis item : daftarStok) {
                            if (item.siapDikirim() && item.cekKompatibilitas(targetCari)) {
                                tulisLog(">> [DONOR UNIVERSAL O-] Stok persis habis; mengaktifkan O- darurat.");
                                pasokanCocok = item;
                                break;
                            }
                        }
                    }

                    if (pasokanCocok != null) {
                        String armada = pasokanCocok.tentukanKendaraan(isSOS);
                        if (pasokanCocok.tandaiDikirim(rsTujuan, armada)) {
                            String fileResi = CetakResi.buatSuratJalan(pasokanCocok, rsTujuan, armada, isSOS, infoPasien);
                            final PasokanBiologis finalItem = pasokanCocok;
                            tulisLog(">> [MATCH FOUND] " + finalItem.getIdPasokan() + " - " + finalItem.getInfoSpesifik());
                            tulisLog("   Unit & Kontak : " + finalItem.getUnitPengirim() + " | " + finalItem.getKontakPengirim());
                            tulisLog("   Smart Dispatch: " + armada);
                            tulisLog("   Status Baru   : " + finalItem.getStatusLogistik() + " | Resi: " + fileResi);
                            SwingUtilities.invokeLater(() -> {
                                pasokanTerpilih = finalItem;
                                terapkanFilter();
                            });
                        }
                    } else {
                        tulisLog(">> [PERINGATAN] Tidak ada stok aman & TERSEDIA untuk " + targetCari
                                + (isSOS ? "." : " (aktifkan mode SOS / Protokol O- jika darurat)."));
                    }
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }, "MedDrop-Dispatch").start();
    }

    private boolean apakahRelevan(PasokanBiologis item, String target) {
        if (item instanceof KantungDarah kd) {
            return kd.getKodeDarahLengkap().equalsIgnoreCase(target);
        }
        if (item instanceof SerumAntiBisa srm) {
            return srm.getJenisToksin().equalsIgnoreCase(target);
        }
        return false;
    }

    private boolean cocokUtama(PasokanBiologis item, String target) {
        if (item instanceof KantungDarah kd) {
            return kd.cocokPersis(target);
        }
        return item.cekKompatibilitas(target);
    }

    private boolean isTargetDarah(String target) {
        return target != null && (target.matches("^(A|B|AB|O)[+-]$") || target.contains("O-"));
    }

    private void konfirmasiDiterimaIGD() {
        if (pasokanTerpilih != null && pasokanTerpilih.tandaiDiterimaIGD()) {
            String resi = CetakResi.catatPenerimaanIGD(pasokanTerpilih);
            tulisLog(">> [DITERIMA IGD] " + pasokanTerpilih.getIdPasokan() + " tiba di "
                    + pasokanTerpilih.getRsTujuanAktif() + " dari " + pasokanTerpilih.getUnitPengirim()
                    + " (" + pasokanTerpilih.getKontakPengirim() + "). Resi diperbarui: " + resi);
            terapkanFilter();
        }
    }

    private void resetTampilanDarurat() {
        headerPanel.setBackground(MedicalStickers.HEADER_NORMAL);
        sosAlertBanner.setVisible(false);
        badgeStatusHeader.setStyle("STATUS: STANDBY NORMAL", IconKind.CROSS,
                MedicalStickers.READY_BG, MedicalStickers.READY_FG, MedicalStickers.READY_BD);
        chkDaruratGolDarah.setSelected(false);
        txtPasienSOS.setText("");
        tulisLog(">> [RESET] Tampilan dan mode darurat dikembalikan ke Standby Normal.");
    }

    private void tulisLog(String pesan) {
        SwingUtilities.invokeLater(() -> {
            areaLogRadar.append(pesan + "\n");
            areaLogRadar.setCaretPosition(areaLogRadar.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CommandCenter().setVisible(true));
    }
}
