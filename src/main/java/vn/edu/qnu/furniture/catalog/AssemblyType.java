package vn.edu.qnu.furniture.catalog;

/**
 * Hinh thuc lap rap cua san pham noi that (khop class-glossary.md muc 3 & analysis-class.puml).
 * Chi phuc vu hien thi tu van theo GD-08.
 */
public enum AssemblyType {
    PRE_ASSEMBLED("Lắp sẵn"),
    SELF_ASSEMBLY("Cần lắp ráp");

    private final String displayName;

    AssemblyType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
