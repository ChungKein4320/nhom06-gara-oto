package gui;

import java.awt.Component;
import java.util.Map;

// ===== GUI: FORM CHỈNH SỬA PHIẾU DÙNG CHUNG =====

/** Chỉ điều hướng đến trình sửa phiếu riêng; không có mã biểu mẫu dùng chung. */
final class TrinhSuaPhieu {
    // ===== THÀNH PHẦN GIAO DIỆN =====
    // ===== PHƯƠNG THỨC: show(Component, String, Map<String,Object>, VaiTro, String) — Hiển thị nghiệp vụ tương ứng. =====
    static void show(Component parent, String table, Map<String, Object> header, VaiTro role,
            String employeeId) {
        switch (table) {
        case "PhieuTiepNhan" -> TrinhSuaPhieuTiepNhan.show(parent, table, header, role, employeeId);
        case "PhieuKiemTra" -> TrinhSuaPhieuKiemTra.show(parent, table, header, role, employeeId);
        case "PhieuBaoGia" -> TrinhSuaPhieuBaoGia.show(parent, table, header, role, employeeId);
        case "PhieuSuaChua" -> TrinhSuaPhieuSuaChua.show(parent, table, header, role, employeeId);
        case "YeuCauNhapKho" -> TrinhSuaYeuCauNhapKho.show(parent, table, header, role, employeeId);
        case "PhieuNhapKho" -> TrinhSuaPhieuNhapKho.show(parent, table, header, role, employeeId);
        default -> throw new IllegalArgumentException("Không có chi tiết cho " + table);
        }
    }

    // ===== PHƯƠNG THỨC: show(Component, String, Map<String,Object>, java.util.List<Map<String,Object>>, VaiTro, String) — Hiển thị nghiệp vụ tương ứng. =====
    static void show(Component parent, String table, Map<String, Object> header,
            java.util.List<Map<String, Object>> lines, VaiTro role, String employeeId) {
        switch (table) {
        case "PhieuTiepNhan" -> TrinhSuaPhieuTiepNhan.show(parent, table, header, lines, role, employeeId);
        case "PhieuKiemTra" -> TrinhSuaPhieuKiemTra.show(parent, table, header, lines, role, employeeId);
        case "PhieuBaoGia" -> TrinhSuaPhieuBaoGia.show(parent, table, header, lines, role, employeeId);
        case "PhieuSuaChua" -> TrinhSuaPhieuSuaChua.show(parent, table, header, lines, role, employeeId);
        case "YeuCauNhapKho" -> TrinhSuaYeuCauNhapKho.show(parent, table, header, lines, role, employeeId);
        case "PhieuNhapKho" -> TrinhSuaPhieuNhapKho.show(parent, table, header, lines, role, employeeId);
        default -> throw new IllegalArgumentException("Không có chi tiết cho " + table);
        }
    }
    

}
