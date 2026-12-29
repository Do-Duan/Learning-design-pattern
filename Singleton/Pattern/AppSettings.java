public final class AppSettings {
    private String theme = "light";

    private AppSettings() {}

    // Khởi tạo khi getInstance() được gọi lần đầu.
    private static class Holder {
        private static final AppSettings INSTANCE = new AppSettings();
    }

    public static AppSettings getInstance() {
        return Holder.INSTANCE;
    }

    public synchronized String getTheme() {
        return theme;
    }

    public synchronized void setTheme(String theme) {
        this.theme = theme;
    }

    public static void main(String[] args) {
        AppSettings settings = getInstance();
        settings.setTheme("dark");
        AppSettings other = getInstance();
        System.out.println(settings == other); // true
        System.out.println(other.getTheme()); // dark
    }
}
