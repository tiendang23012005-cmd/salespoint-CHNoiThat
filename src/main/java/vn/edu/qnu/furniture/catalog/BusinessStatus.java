package vn.edu.qnu.furniture.catalog;

/**
 * Trang thai kinh doanh cua san pham (khop class-glossary.md muc 3 & analysis-class.puml).
 * Xoa mem theo GD-09 bang gia tri DISCONTINUED.
 */
public enum BusinessStatus {
    ACTIVE("Đang kinh doanh"),
    DISCONTINUED("Ngừng kinh doanh");

    private final String displayName;

    BusinessStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
