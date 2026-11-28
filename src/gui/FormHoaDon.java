package gui;

import java.time.format.DateTimeFormatter;
import java.text.*;
import javax.swing.table.*;
import javax.swing.border.*;

import java.awt.event.ComponentEvent;
import java.awt.event.ComponentAdapter;

import entity.HoaDon;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

// ===== GUI: DANH SÁCH VÀ FORM HÓA ĐƠN =====

/** Danh sách và biểu mẫu sử dụng dữ liệu SQL Server thực tế. */
public final class FormHoaDon extends JPanel {
    // ===== THÀNH PHẦN GIAO DIỆN =====
    private static final String[] CAC_COT = new String[] { "maHoaDon", "maGiamGia", "maKhachHang",
            "maNhanVien", "maPSC", "VIN", "ngayLap", "tienPhuTung", "tienCong", "dichVuKhac", "thueVAT",
            "giamGia", "trangThaiThanhToan", "maPhuongThuc" };

    @java.io.Serial
    private static final long serialVersionUID = 1L;

    private final String tableName;
    private final VaiTro role;
    private final String employeeId;
    private transient dao.HoaDonDAO dao;
    private final JTable tblTable;
    private final DefaultTableModel model;
    private final JTextField txtSearch;
    private final JLabel lblCount;
    private final String[] fields;
    private final String[] displayFields;
    private final BoLocTrangThai statusFilters;
    private transient javax.swing.Timer henTimKiem;
    private transient boolean dangTruyVan;
    private transient int lanTai;

    // ===== PHƯƠNG THỨC: readObject(java.io.ObjectInputStream) — Khôi phục trạng thái đối tượng sau khi đọc từ luồng lưu. =====
    @java.io.Serial
    private void readObject(java.io.ObjectInputStream input)
            throws java.io.IOException, ClassNotFoundException {
        input.defaultReadObject();
        dao = new dao.HoaDonDAO();
        caiDatTimKiem();
    }
    // ===== KHỞI TẠO VÀ XỬ LÝ GIAO DIỆN =====

    // ===== KHỞI TẠO ĐỐI TƯỢNG: FormHoaDon(String) — Khởi tạo đối tượng và thiết lập trạng thái ban đầu. =====
    public FormHoaDon(String page) {
        this(page, null, null);
    }

    // ===== KHỞI TẠO ĐỐI TƯỢNG: FormHoaDon(String, String) — Khởi tạo đối tượng và thiết lập trạng thái ban đầu. =====
    public FormHoaDon(String page, String employeeId) {
        this(page, null, employeeId);
    }

    // ===== KHỞI TẠO ĐỐI TƯỢNG: FormHoaDon(String, VaiTro, String) — Khởi tạo đối tượng và thiết lập trạng thái ban đầu. =====
    public FormHoaDon(String page, VaiTro role, String employeeId) {
        this.role = role;
        this.employeeId = employeeId;
        setLayout(new BorderLayout(0, 18));
        setBackground(GiaoDien.BG);
        setBorder(new EmptyBorder(26, 26, 26, 26));

        tableName = "HoaDon";

        dao = new dao.HoaDonDAO();

        fields = CAC_COT;
        displayFields = new String[] { "maHoaDon", "khachHangHienThi", "maPSC", "ngayLap", "tongThanhToan",
                "trangThaiThanhToan" };

        JPanel pnlHeading = new JPanel(new GridLayout(2, 1, 0, 5));
        pnlHeading.setOpaque(false);

        JLabel lblPath = GiaoDien.label("THINKING AUTO/" + page.toUpperCase(), 11, true, GiaoDien.TEAL);
        JLabel lblTitle = GiaoDien.label(page, 26, true, GiaoDien.NAV);

        for (JLabel lblLabel : new JLabel[] { lblPath, lblTitle }) {
            lblLabel.setHorizontalAlignment(SwingConstants.CENTER);
            pnlHeading.add(lblLabel);
        }
        add(pnlHeading, BorderLayout.NORTH);

        JPanel pnlCard = GiaoDien.card(new BorderLayout(0, 14));
        JPanel pnlToolbar = new JPanel(new BorderLayout(12, 0));
        pnlToolbar.setOpaque(false);

        txtSearch = GiaoDien.field("Tìm theo mã, tên hoặc thuộc tính...");
        txtSearch.setToolTipText("Nhập nội dung cần tìm trong bảng");

        JPanel pnlInput = new JPanel(new BorderLayout(8, 0));
        pnlInput.setOpaque(false);

        JLabel lblSearchLabel = GiaoDien.label("Tìm kiếm", 12, true, GiaoDien.TEAL);
        lblSearchLabel.setIcon(BieuTuong.get("Tìm kiếm", 16, GiaoDien.TEAL));
        lblSearchLabel.setIconTextGap(6);

        pnlInput.add(lblSearchLabel, BorderLayout.WEST);
        pnlInput.add(txtSearch, BorderLayout.CENTER);
        pnlToolbar.add(pnlInput, BorderLayout.CENTER);

        JButton btnAdd = GiaoDien.button("Thêm mới", GiaoDien.TEAL, Color.WHITE);
        boolean canAdd = false;

        btnAdd.setEnabled(canAdd);
        btnAdd.addActionListener(e -> edit(false));

        {
            JButton btnCreateInvoice = GiaoDien.button("Lập hóa đơn", GiaoDien.TEAL, Color.WHITE);
            btnCreateInvoice.addActionListener(e -> {
                HopThoaiLapHoaDon.show(this);
                load();
            });
            pnlToolbar.add(btnCreateInvoice, BorderLayout.EAST);
        }

        pnlCard.add(pnlToolbar, BorderLayout.NORTH);

        model = new DefaultTableModel(new String[] { "Mã hóa đơn", "Khách hàng", "Mã phiếu sửa chữa",
                "Ngày lập", "Tổng thanh toán", "Trạng thái thanh toán" }, 0) {
            // ===== PHƯƠNG THỨC: isCellEditable(int, int) — Kiểm tra ô bảng có cho phép chỉnh sửa không. =====
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        tblTable = GiaoDien.table(model);
        tblTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        {
            int totalColumn = Arrays.asList(displayFields).indexOf("tongThanhToan");
            TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model) {
                // ===== PHƯƠNG THỨC: toggleSortOrder(int) — Đổi chiều sắp xếp của cột bảng. =====
                @Override
                public void toggleSortOrder(int column) {
                    if (column != totalColumn) {
                        super.toggleSortOrder(column);
                        return;
                    }

                    List<? extends SortKey> keys = getSortKeys();
                    boolean currentlyAscending = !keys.isEmpty() && keys.get(0).getColumn() == column
                            && keys.get(0).getSortOrder() == SortOrder.ASCENDING;
                    setSortKeys(List.of(new SortKey(column,
                            currentlyAscending ? SortOrder.DESCENDING : SortOrder.ASCENDING)));
                }
            };
            sorter.setComparator(totalColumn, (left, right) -> {
                java.math.BigDecimal first = left == null ? java.math.BigDecimal.ZERO
                        : (java.math.BigDecimal) left;
                java.math.BigDecimal second = right == null ? java.math.BigDecimal.ZERO
                        : (java.math.BigDecimal) right;
                return first.compareTo(second);
            });
            tblTable.setRowSorter(sorter);
        }

        statusFilters = new BoLocTrangThai(tblTable);
        statusFilters.onChange(() -> {
            updateCount();
        });
        statusFilters.setBorder(new EmptyBorder(6, 0, 0, 0));
        pnlToolbar.add(statusFilters, BorderLayout.SOUTH);

        tblTable.setRowHeight(40);
        tblTable.getTableHeader().setResizingAllowed(true);

        JScrollPane scrScroll = new JScrollPane(tblTable);
        scrScroll.setPreferredSize(new Dimension(850, 440));
        BoCucBang.install(tblTable, scrScroll);
        pnlCard.add(scrScroll, BorderLayout.CENTER);

        JPanel pnlActions = new JPanel(new BorderLayout(0, 4));
        pnlActions.setOpaque(false);

        lblCount = GiaoDien.label("Đang tải dữ liệu...", 12, false, GiaoDien.MUTED);
        pnlActions.add(lblCount, BorderLayout.WEST);

        JPanel pnlButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlButtons.setOpaque(false);

        JButton btnRefresh = GiaoDien.button("Làm mới", GiaoDien.CREAM, GiaoDien.NAV);
        JButton btnEdit = GiaoDien.button("Chỉnh sửa", GiaoDien.TEAL, Color.WHITE);
        JButton btnDelete = GiaoDien.button("Xóa", GiaoDien.ORANGE, Color.WHITE);

        final boolean canEdit = false;
        btnEdit.setEnabled(false);
        btnDelete.setEnabled(false);

        btnRefresh.addActionListener(e -> load());
        btnEdit.addActionListener(e -> edit(true));
        btnDelete.addActionListener(e -> hideRecord());

        pnlButtons.add(btnRefresh);

        {
            JButton btnDetails = GiaoDien.button("Chi tiết hóa đơn", GiaoDien.CREAM, GiaoDien.NAV);
            btnDetails.addActionListener(e -> openDocument());
            pnlButtons.add(btnDetails);
        }

        tblTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selected = tblTable.getSelectedRow();
                if (selected < 0) {
                    btnEdit.setEnabled(false);
                } else {
                    btnEdit.setEnabled(canEdit);
                }
            }
        });

        for (Component comp : pnlButtons.getComponents()) {
            if (comp instanceof JButton btnAction) {
                Dimension pref = btnAction.getPreferredSize();
                btnAction.setPreferredSize(new Dimension(Math.max(pref.width + 14, 100), 38));
            }
        }

        JScrollPane scrActions = new JScrollPane(pnlButtons, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrActions.setBorder(null);
        scrActions.setOpaque(false);
        scrActions.getViewport().setOpaque(false);
        scrActions.setPreferredSize(new Dimension(850, 42));

        pnlActions.add(scrActions, BorderLayout.SOUTH);
        pnlCard.add(pnlActions, BorderLayout.SOUTH);
        add(pnlCard, BorderLayout.CENTER);

        tblTable.addMouseListener(new java.awt.event.MouseAdapter() {
            // ===== PHƯƠNG THỨC: mouseClicked(java.awt.event.MouseEvent) — Xử lý khi người dùng nhấp chuột. =====
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2 && tblTable.rowAtPoint(event.getPoint()) >= 0) {
                    {
                        openDocument();
                    }
                }
            }
        });

        caiDatTimKiem();

        // Khởi tạo các lựa chọn lọc cố định theo quy định nghiệp vụ và trạng thái mặc định

        load();
    }

    private void caiDatTimKiem() {
        henTimKiem = new javax.swing.Timer(300, e -> timKiem());
        henTimKiem.setRepeats(false);
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                lenLichTimKiem();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                lenLichTimKiem();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                lenLichTimKiem();
            }
        });
    }

    private void lenLichTimKiem() {
        lanTai++;
        henTimKiem.restart();
    }

    private void load() {
        lanTai++;
        henTimKiem.stop();
        timKiem();
    }

    private void timKiem() {
        if (dangTruyVan)
            return;
        dangTruyVan = true;
        int yeuCau = lanTai;
        String tuKhoa = txtSearch.getText().strip();
        lblCount.setText("Đang tải dữ liệu…");

        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() throws SQLException {
                var rows = dao.getAll();
                if (tuKhoa.isEmpty()) {
                    rows.removeIf(row -> !BoLocTrangThai.trongBaMuoiNgay(tableName, row));
                }
                for (Map<String, Object> row : rows) {
                    HoaDon hoaDon = new HoaDon();
                    hoaDon.setTienPhuTung((java.math.BigDecimal) row.get("tienPhuTung"));
                    hoaDon.setTienCong((java.math.BigDecimal) row.get("tienCong"));
                    hoaDon.setDichVuKhac((java.math.BigDecimal) row.get("dichVuKhac"));
                    hoaDon.setThueVAT((java.math.BigDecimal) row.get("thueVAT"));
                    hoaDon.setGiamGia((java.math.BigDecimal) row.get("giamGia"));
                    row.put("tongThanhToan", hoaDon.tongThanhToan());
                }
                if (!tuKhoa.isEmpty()) {
                    var tieuChi = Arrays.stream(displayFields).map(cot -> Map.of(cot, tuKhoa)).toList();
                    rows.removeIf(row -> tieuChi.stream()
                            .noneMatch(dieuKien -> ManHinhTimKiem.khopDieuKien(row, dieuKien)));
                }
                return rows.stream()
                        .map(row -> Arrays.stream(displayFields).map(row::get).toArray())
                        .toList();
            }

            @Override
            protected void done() {
                dangTruyVan = false;
                if (yeuCau != lanTai) {
                    if (!henTimKiem.isRunning())
                        timKiem();
                    return;
                }
                try {
                    List<Object[]> ketQua = get();
                    model.setRowCount(0);
                    ketQua.forEach(model::addRow);
                    statusFilters.refresh();
                } catch (ExecutionException ex) {
                    lblCount.setText("Không tải được dữ liệu");
                    if (isShowing()) {
                        JOptionPane.showMessageDialog(FormHoaDon.this, ex.getCause().getMessage(),
                                "Lỗi cơ sở dữ liệu", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    lblCount.setText("Đã dừng tải dữ liệu");
                }
            }
        }.execute();
    }

    // ===== PHƯƠNG THỨC: updateCount() — Cập nhật số lượng. =====
    private void updateCount() {
        lblCount.setText("Hiển thị: " + tblTable.getRowCount() + " / " + model.getRowCount() + " bản ghi");
    }

    // ===== PHƯƠNG THỨC: edit(boolean) — Mở biểu mẫu để chỉnh sửa dữ liệu. =====
    private void edit(boolean existing) {

        if (existing) {
            Map<String, Object> record = requireSelectedRecord("chỉnh sửa");
            if (record == null)
                return;

            TrinhSuaHoaDon.show(this, tableName, record, role, employeeId);
            load();
        } else {
            Map<String, Object> record = null;
            if (employeeId != null) {
                record = new LinkedHashMap<>();
                record.put("maNhanVien", employeeId);
            }
            TrinhSuaHoaDon.show(this, tableName, record, role, employeeId);
            load();
        }

    }

    // ===== PHƯƠNG THỨC: currentRecord() — Lấy bản ghi đang được chọn. =====
    private Map<String, Object> currentRecord() {
        int selected = tblTable.getSelectedRow();
        if (selected < 0)
            return null;

        int row = tblTable.convertRowIndexToModel(selected);
        Map<String, Object> record = new LinkedHashMap<>();

        for (String field : fields) {
            int column = Arrays.asList(displayFields).indexOf(field);
            if (column >= 0) {
                record.put(field, model.getValueAt(row, column));
            }
        }
        return record;
    }

    // ===== PHƯƠNG THỨC: requireSelectedRecord(String) — Kiểm tra và lấy bản ghi đang được chọn. =====
    private Map<String, Object> requireSelectedRecord(String actionDesc) {
        Map<String, Object> record = currentRecord();
        if (record == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng chọn một bản ghi" + (actionDesc == null ? "." : " để " + actionDesc + "."),
                    "Chưa chọn bản ghi", JOptionPane.WARNING_MESSAGE);
        }
        return record;
    }

    // ===== PHƯƠNG THỨC: openDocument() — Mở cửa sổ chi tiết của chứng từ đã chọn. =====
    private void openDocument() {
        {
            int selected = tblTable.getSelectedRow();
            if (selected < 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn hóa đơn.");
                return;
            }

            String invoice = String.valueOf(model.getValueAt(tblTable.convertRowIndexToModel(selected), 0));

            JDialog winInvoice = new JDialog(SwingUtilities.getWindowAncestor(this),
                    "Chi tiết hóa đơn " + invoice, Dialog.ModalityType.APPLICATION_MODAL);

            JScrollPane scrInvoice = new JScrollPane(new ManHinhHoaDon(invoice));
            scrInvoice.getVerticalScrollBar().setUnitIncrement(20);
            scrInvoice.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            scrInvoice.setPreferredSize(
                    new Dimension(Math.min(1050, screen.width - 100), Math.min(740, screen.height - 140)));

            winInvoice.setContentPane(scrInvoice);
            winInvoice.pack();
            winInvoice.setLocationRelativeTo(null);
            winInvoice.setVisible(true);
            load();
        }

    }

    // ===== PHƯƠNG THỨC: hideRecord() — Ẩn bản ghi đã chọn khỏi danh sách. =====
    private void hideRecord() {
        int row = tblTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một bản ghi để xóa.", "Chưa chọn bản ghi",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (JOptionPane.showConfirmDialog(this,
                "Bạn chắc chắn muốn xoá dòng này" + " ra khỏi danh sách hiển thị?", "Xác nhận",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            dao.softDelete(model.getValueAt(tblTable.convertRowIndexToModel(row), 0).toString());
            load();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi SQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===== PHƯƠNG THỨC: getStatusFilterCombo() — Lấy trạng thái bộ lọc combo. =====
    public JComboBox<String> getStatusFilterCombo() {
        String statusField = "trangThai";
        int column = Arrays.asList(displayFields).indexOf(statusField);
        return column >= 0 ? statusFilters.getFilter(column) : null;
    }

    // ===== PHƯƠNG THỨC: getTable() — Lấy bảng. =====
    public JTable getTable() {
        return tblTable;
    }

    private static final class BoCucBang {

        // ===== PHƯƠNG THỨC: install(JTable, JScrollPane) — Đăng ký bộ điều chỉnh độ rộng cột cho bảng. =====
        public static void install(JTable tblTable, JScrollPane scrScroll) {
            if (Boolean.TRUE.equals(tblTable.getClientProperty("tableLayout.installed")))
                return;
            tblTable.putClientProperty("tableLayout.installed", Boolean.TRUE);
            scrScroll.getViewport().addComponentListener(new ComponentAdapter() {
                // ===== PHƯƠNG THỨC: componentResized(ComponentEvent) — Cập nhật bố cục khi kích thước thành phần thay đổi. =====
                @Override
                public void componentResized(ComponentEvent event) {
                    SwingUtilities.invokeLater(() -> fit(tblTable, scrScroll));
                }
            });
            tblTable.getModel()
                    .addTableModelListener(e -> SwingUtilities.invokeLater(() -> fit(tblTable, scrScroll)));
            SwingUtilities.invokeLater(() -> fit(tblTable, scrScroll));
        }

        // ===== PHƯƠNG THỨC: fit(JTable, JScrollPane) — Điều chỉnh độ rộng cột theo vùng hiển thị của bảng. =====
        public static void fit(JTable tblTable, JScrollPane scrScroll) {
            int columns = tblTable.getColumnCount();
            int available = scrScroll.getViewport().getWidth();
            if (columns == 0 || available <= 0)
                return;
            int[] widths = new int[columns];
            Object fixedProperty = tblTable.getClientProperty("tableLayout.fixedWidths");
            java.util.Map<?, ?> fixed = fixedProperty instanceof java.util.Map<?, ?> map ? map
                    : java.util.Map.of();
            int total = 0;
            for (int col = 0; col < columns; col++) {
                TableColumn column = tblTable.getColumnModel().getColumn(col);
                int width = Math.max(90, tblTable.getFontMetrics(tblTable.getFont())
                        .stringWidth(String.valueOf(column.getHeaderValue())) + 28);
                int limit = Math.min(tblTable.getRowCount(), 120);
                for (int row = 0; row < limit; row++) {
                    Component rendered = tblTable.prepareRenderer(tblTable.getCellRenderer(row, col), row,
                            col);
                    width = Math.max(width, rendered.getPreferredSize().width + 8);
                }
                widths[col] = Math.min(width,
                        DinhDangBang.contentAlignment(tblTable, col) == javax.swing.SwingConstants.LEFT ? 320
                                : 210);
                if (fixed.get(column.getModelIndex()) instanceof Number fixedWidth)
                    widths[col] = fixedWidth.intValue();
                total += widths[col];
            }
            if (total < available) {
                int spare = available - total;
                int flexible = 0, last = -1;
                for (int i = 0; i < columns; i++)
                    if (!fixed.containsKey(tblTable.convertColumnIndexToModel(i))) {
                        flexible++;
                        last = i;
                    }
                if (flexible > 0) {
                    int each = spare / flexible;
                    for (int i = 0; i < columns; i++)
                        if (!fixed.containsKey(tblTable.convertColumnIndexToModel(i)))
                            widths[i] += each;
                    widths[last] += spare - each * flexible;
                }
            }
            tblTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            for (int i = 0; i < columns; i++) {
                tblTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
                tblTable.getColumnModel().getColumn(i).setWidth(widths[i]);
            }
            tblTable.revalidate();
        }
    }

    private static final class GiaoDien {

        private static final Color NAV = new Color(0x13272E);
        private static final Color TEAL = new Color(0x487674);
        private static final Color CREAM = new Color(0xE8C69B);
        private static final Color ORANGE = new Color(0xCB6330);
        private static final Color BG = new Color(0xF4F7F6);
        private static final Color WHITE = Color.WHITE;
        private static final Color TEXT = new Color(0x21383C);
        private static final Color MUTED = new Color(0x718387);
        private static final Color LINE = new Color(0xE4EBE9);

        // ===== PHƯƠNG THỨC: font(int, boolean) — Tạo phông chữ theo cỡ và kiểu chữ. =====
        public static Font font(int size, boolean bold) {
            return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
        }

        // ===== PHƯƠNG THỨC: rounded(Color, int) — Tạo đường viền bo góc cho thành phần. =====
        public static JPanel rounded(Color c, int r) {
            return new JPanel() {
                // ===== PHƯƠNG THỨC: paintComponent(Graphics) — Vẽ nội dung và trạng thái hiện tại của thành phần. =====
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D q = (Graphics2D) g.create();
                    q.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    q.setColor(c);
                    q.fillRoundRect(0, 0, getWidth(), getHeight(), r, r);
                    q.dispose();
                }
            };
        }

        // ===== PHƯƠNG THỨC: button(String, Color, Color) — Tạo nút giao diện theo kiểu chỉ định. =====
        public static JButton button(String s, Color bg, Color fg) {
            JButton btnB = new JButton(s) {
                // ===== PHƯƠNG THỨC: paintComponent(Graphics) — Vẽ nội dung và trạng thái hiện tại của thành phần. =====
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D q = (Graphics2D) g.create();
                    q.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    q.setColor(getModel().isRollover() ? bg.brighter() : bg);
                    q.fillRoundRect(0, 0, getWidth(), getHeight(), 13, 13);
                    q.dispose();
                    super.paintComponent(g);
                }
            };
            btnB.setForeground(fg);
            BieuTuong.apply(btnB, s, fg);
            btnB.setContentAreaFilled(false);
            btnB.setBorder(BorderFactory.createEmptyBorder(10, 17, 10, 17));
            btnB.setFocusPainted(false);
            btnB.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return btnB;
        }

        // ===== PHƯƠNG THỨC: label(String, int, boolean, Color) — Tạo nhãn giao diện. =====
        public static JLabel label(String s, int size, boolean bold, Color c) {
            JLabel lblL = new JLabel(s);
            lblL.setFont(font(size, bold));
            lblL.setForeground(c);
            return lblL;
        }

        // ===== PHƯƠNG THỨC: field(String) — Tạo thành phần nhập liệu cho một trường. =====
        public static JTextField field(String hint) {
	            JTextField txtT = new JTextField() {
					private static final long serialVersionUID = 1L;
	
					@Override
	                protected void paintComponent(Graphics g) {
			            // Vẽ ô nhập liệu bình thường.
						super.paintComponent(g);
	                    // ô chưa nhập chữ thì hiện gợi ý
	                    if (getText().isEmpty() && hint != null && !hint.isEmpty()) {
	                        Graphics2D g2 = (Graphics2D) g.create();
	                        g2.setFont(getFont());
	                        // xám nhạt
	                        g2.setColor(new Color(0x9AA7A9));
	                        // xác định vị trí chữ trong ô
	                        Insets insets = getInsets();
	                        int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2
	                                + g2.getFontMetrics().getAscent();
	
	                        g2.drawString(hint, insets.left, y);
	                        g2.dispose();
	                    }
	                }
	            };
	
	            txtT.setFont(font(13, false));
	            txtT.setForeground(TEXT);
	            txtT.setBorder(
	                new CompoundBorder(
	                    new LineBorder(LINE, 1, true),
	                    new EmptyBorder(10, 12, 10, 12)
	                )
	            );
	
	            return txtT;
	        }

        // ===== PHƯƠNG THỨC: table(DefaultTableModel) — Lấy bảng dữ liệu tương ứng với màn hình. =====
        public static JTable table(DefaultTableModel m) {
            JTable tblT = new JTable(m) {
                private final TableCellRenderer cells = new DinhDangBang();

                // ===== PHƯƠNG THỨC: getCellRenderer(int, int) — Lấy ô renderer. =====
                @Override
                public TableCellRenderer getCellRenderer(int row, int column) {
                    return cells;
                }

                // ===== PHƯƠNG THỨC: createDefaultColumnsFromModel() — Tạo các cột mặc định theo mô hình bảng. =====
                @Override
                public void createDefaultColumnsFromModel() {
                    super.createDefaultColumnsFromModel();
                    for (int i = 0; i < getColumnModel().getColumnCount(); i++) {
                        TableColumn column = getColumnModel().getColumn(i);
                        column.setHeaderValue(nhanCot(getModel().getColumnName(column.getModelIndex())));
                    }
                }
            };
            tblT.setRowHeight(40);
            tblT.setShowGrid(false);
            tblT.setIntercellSpacing(new Dimension(0, 0));
            tblT.setSelectionBackground(new Color(0xE3F1EF));
            tblT.setSelectionForeground(TEXT);
            tblT.setForeground(TEXT);
            tblT.setFont(font(12, false));
            tblT.setFillsViewportHeight(true);
            tblT.getTableHeader().setBackground(new Color(0xEDF3F1));
            tblT.getTableHeader().setForeground(TEAL);
            tblT.getTableHeader().setPreferredSize(new Dimension(0, 43));
            tblT.getTableHeader().setReorderingAllowed(false);
            DinhDangBang.header(tblT);
            tblT.setDefaultEditor(Object.class, null);
            return tblT;
        }

        // ===== PHƯƠNG THỨC: card(LayoutManager) — Tạo khung giao diện dạng thẻ. =====
        public static JPanel card(LayoutManager l) {
            JPanel pnlP = rounded(WHITE, 18);
            pnlP.setLayout(l);
            pnlP.setBorder(new EmptyBorder(20, 22, 20, 22));
            pnlP.setOpaque(false);
            return pnlP;
        }
    }

    private static final class DinhDangBang extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;
        private final NumberFormat numbers = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

        // ===== KHỞI TẠO ĐỐI TƯỢNG: DinhDangBang() — Khởi tạo đối tượng và thiết lập trạng thái ban đầu. =====
        DinhDangBang() {
            numbers.setMaximumFractionDigits(2);
            putClientProperty("html.disable", Boolean.TRUE);
        }

        // ===== PHƯƠNG THỨC: name(JTable, int) — Lấy tên hiển thị của đối tượng. =====
        static String name(JTable table, int column) {
            String name = table.getModel().getColumnName(table.convertColumnIndexToModel(column));
            return Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('đ', 'd')
                    .replace('Đ', 'D').toLowerCase(Locale.ROOT);
        }

        // ===== PHƯƠNG THỨC: alignment(JTable, int) — Căn chỉnh nội dung trong cột bảng. =====
        static int alignment(JTable table, int column) {
            return SwingConstants.CENTER;
        }

        // ===== PHƯƠNG THỨC: isMoneyColumn(JTable, int) — Kiểm tra money cột. =====
        static boolean isMoneyColumn(JTable table, int column) {
            String name = name(table, column);
            if (name.startsWith("ma "))
                return false;
            return name.startsWith("tong ") || name.startsWith("don gia") || name.equals("thanh tien")
                    || name.contains("chi phi") || name.equals("muc giam") || name.equals("tien phu tung")
                    || name.equals("tien cong") || name.equals("dich vu khac") || name.contains("thue")
                    || name.equals("giam gia");
        }

        // ===== PHƯƠNG THỨC: contentAlignment(JTable, int) — Căn chỉnh nội dung hiển thị trong ô bảng. =====
        static int contentAlignment(JTable table, int column) {
            String name = name(table, column);
            if (name.startsWith("ma ") || name.equals("ma") || name.equals("stt") || name.contains("ngay")
                    || name.contains("thoi gian") || name.contains("gioi tinh") || name.contains("trang thai")
                    || name.contains("ket qua kiem tra") || name.contains("nghiem thu")
                    || name.contains("bien so") || name.contains("vin") || name.contains("nam san xuat")
                    || name.contains("odo"))
                return SwingConstants.CENTER;
            if (isMoneyColumn(table, column) || name.startsWith("tong ") || name.contains("tien")
                    || name.contains("gia") || name.contains("so luong") || name.equals("sl")
                    || name.contains("diem") || name.contains("thue") || name.contains("so km")
                    || name.contains("thoi han"))
                return SwingConstants.RIGHT;
            return SwingConstants.LEFT;
        }

        // ===== PHƯƠNG THỨC: getTableCellRendererComponent(JTable, Object, boolean, boolean, int, int) — Lấy bảng ô renderer thành phần. =====
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            String text;
            if (value == null)
                text = "—";
            else if (value instanceof java.sql.Date date)
                text = date.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            else if (value instanceof java.sql.Timestamp date)
                text = date.toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            else if (value instanceof java.util.Date date)
                text = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(date);
            else if (value instanceof Boolean flag)
                text = name(table, column).contains("gioi tinh") ? (flag ? "Nam" : "Nữ")
                        : (flag ? "Có" : "Không");
            else if (value instanceof Number number
                    && contentAlignment(table, column) == SwingConstants.RIGHT)
                text = numbers.format(number);
            else
                text = value.toString();
            boolean money = value != null && isMoneyColumn(table, column);
            setText(text);
            setToolTipText(value == null ? null : text);
            setHorizontalAlignment(money ? SwingConstants.RIGHT : alignment(table, column));
            setVerticalAlignment(SwingConstants.CENTER);
            setFont(table.getFont());
            setForeground(selected ? table.getSelectionForeground() : GiaoDien.TEXT);
            setBackground(selected ? table.getSelectionBackground()
                    : row % 2 == 0 ? GiaoDien.WHITE : new Color(0xF5F8F7));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, GiaoDien.LINE),
                    BorderFactory.createEmptyBorder(5, 10, 5, money ? 16 : 10)));
            return this;
        }

        // ===== PHƯƠNG THỨC: header(JTable) — Thiết lập tiêu đề và cách hiển thị cột bảng. =====
        static void header(JTable table) {
            JTableHeader header = table.getTableHeader();
            TableCellRenderer original = header.getDefaultRenderer();
            header.setDefaultRenderer((tbl, value, selected, focus, row, column) -> {
                Component component = original.getTableCellRendererComponent(tbl, value, selected, focus, row,
                        column);
                if (component instanceof JLabel label) {
                    label.setHorizontalAlignment(alignment(tbl, column));
                    label.setVerticalAlignment(SwingConstants.CENTER);
                    label.setFont(GiaoDien.font(12, true));
                    label.setForeground(GiaoDien.TEAL);
                    label.setBackground(new Color(0xEDF3F1));
                    label.setOpaque(true);
                    label.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 1, GiaoDien.LINE),
                            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
                    label.setToolTipText(String.valueOf(value));
                }
                return component;
            });
        }
    }

    // ===== PHƯƠNG THỨC: nhanCot(String) — Tạo tiêu đề hiển thị cho cột bảng. =====
    private static String nhanCot(String field) {
        return switch (field) {
        case "khachHangHienThi" -> "Khách hàng";
        case "tongThanhToan" -> "Tổng thanh toán";
        case "maNhanVien" -> "Mã nhân viên";
        case "maKhachHang" -> "Mã khách hàng";
        case "VIN" -> "Số khung (VIN)";
        case "maPhuongThuc" -> "Mã phương thức thanh toán";
        case "maGiamGia" -> "Mã giảm giá";
        case "ngayLap" -> "Ngày lập";
        case "maPSC" -> "Mã phiếu sửa chữa";
        case "maHoaDon" -> "Mã hóa đơn";
        case "tienPhuTung" -> "Tiền phụ tùng";
        case "tienCong" -> "Tiền công";
        case "dichVuKhac" -> "Dịch vụ khác";
        case "thueVAT" -> "Thuế VAT";
        case "giamGia" -> "Giảm giá";
        case "trangThaiThanhToan" -> "Trạng thái thanh toán";
        default -> field;
        };
    }
}
