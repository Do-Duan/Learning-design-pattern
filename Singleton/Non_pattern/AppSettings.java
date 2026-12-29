public class AppSettings {
    private String theme = "light";

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public static void main(String[] args) {
        // Mỗi nơi tự tạo một đối tượng nên trạng thái có thể khác nhau.
        AppSettings settings = new AppSettings();
        AppSettings other = new AppSettings();
        settings.setTheme("dark");
        System.out.println(settings == other); // false
        System.out.println(other.getTheme()); // light
    }
}
