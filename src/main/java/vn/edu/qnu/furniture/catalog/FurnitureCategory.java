package vn.edu.qnu.furniture.catalog;

/**
 * Danh muc san pham noi that (khop class-glossary.md muc 3 & analysis-class.puml).
 */
public enum FurnitureCategory {
    CHAIR("Ghế"),
    TABLE("Bàn"),
    SHELF("Kệ"),
    LAMP("Đèn trang trí");

    private final String displayName;

    FurnitureCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
