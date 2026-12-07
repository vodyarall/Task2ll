package ru.task2;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.*;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Практическая работа №2. Решения всех 95 заданий.
 *
 * Задания 1–45 — основы Java и ООП.
 * Задания 46–95 — практическая логика мобильного приложения.
 *
 * Все примеры реализованы на чистой Java 21 без Android SDK:
 * это позволяет запускать и проверять их как обычное консольное приложение.
 */
public final class Task2Solutions {
    private Task2Solutions() {}

    // ---------------------------------------------------------------------
    // ТЕМА 1. Базовый синтаксис, примитивные типы и операторы (01–05)
    // ---------------------------------------------------------------------

    /** 01. Перевод dp в px. */
    public static int dpToPx(float dp, float density) {
        if (dp < 0 || density <= 0) throw new IllegalArgumentException("dp >= 0, density > 0");
        return Math.round(dp * density);
    }

    /** 02. Разбор длительности из миллисекунд на полные часы, минуты и секунды. */
    public static DurationParts timestampParts(long millis) {
        if (millis < 0) throw new IllegalArgumentException("Время не может быть отрицательным");
        long seconds = millis / 1_000;
        return new DurationParts(seconds / 3_600, (seconds % 3_600) / 60, seconds % 60);
    }

    public record DurationParts(long hours, long minutes, long seconds) {}

    /** 03. Приблизительное время работы батареи в часах. */
    public static double batteryHours(double capacityMah, double radioMa, double displayMa) {
        if (capacityMah <= 0 || radioMa < 0 || displayMa < 0 || radioMa + displayMa <= 0)
            throw new IllegalArgumentException("Некорректные значения батареи или потребления");
        return capacityMah / (radioMa + displayMa);
    }

    /** 04. Проверка допустимого диапазона широты и долготы. */
    public static boolean isValidCoordinates(double latitude, double longitude) {
        return Double.isFinite(latitude) && Double.isFinite(longitude)
                && latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180;
    }

    /** 05. Установка, снятие и проверка флагов разрешений. */
    public static int setPermission(int flags, int permission) { return flags | permission; }
    public static int clearPermission(int flags, int permission) { return flags & ~permission; }
    public static boolean hasPermission(int flags, int permission) { return (flags & permission) != 0; }

    public static final int CAMERA = 1, LOCATION = 2, STORAGE = 4;

    // ---------------------------------------------------------------------
    // ТЕМА 2. Управляющие конструкции и ветвления (06–10)
    // ---------------------------------------------------------------------

    /** 06. Определение ориентации окна. */
    public static String orientation(int width, int height) {
        if (width < 0 || height < 0) throw new IllegalArgumentException("Размеры не могут быть отрицательными");
        if (width == height) return "SQUARE";
        return width > height ? "LANDSCAPE" : "PORTRAIT";
    }

    /** 07. Категория HTTP-статуса. */
    public static String httpCategory(int code) {
        return switch (code / 100) {
            case 1 -> "Информационный";
            case 2 -> "Успешный";
            case 3 -> "Перенаправление";
            case 4 -> "Ошибка клиента";
            case 5 -> "Ошибка сервера";
            default -> "Неизвестный статус";
        };
    }

    /** 08. Пять экспоненциальных задержек в миллисекундах (без реального ожидания). */
    public static List<Long> retryBackoffMillis() {
        List<Long> delays = new ArrayList<>();
        for (int attempt = 0; attempt < 5; attempt++) delays.add(1_000L << attempt);
        return List.copyOf(delays);
    }

    /** 09. Пропуск ошибочных ID и остановка на маркере конца сессии. */
    public static List<Integer> validMessageIds(int[] ids) {
        List<Integer> result = new ArrayList<>();
        for (int id : ids) {
            if (id == -1) continue;
            if (id == 0) break;
            result.add(id);
        }
        return result;
    }

    /** 10. Проверка PIN с максимум тремя попытками; ответ содержит число использованных попыток. */
    public static PinResult checkPin(List<String> enteredPins, String expectedPin) {
        if (expectedPin == null || !expectedPin.matches("\\d{4}"))
            throw new IllegalArgumentException("Ожидаемый PIN должен состоять из 4 цифр");
        int attempts = Math.min(3, enteredPins.size());
        for (int i = 0; i < attempts; i++) {
            if (expectedPin.equals(enteredPins.get(i))) return new PinResult(true, i + 1);
        }
        return new PinResult(false, attempts);
    }
    public record PinResult(boolean accepted, int attemptsUsed) {}

    // ---------------------------------------------------------------------
    // ТЕМА 3. Массивы, строки и форматирование (11–15)
    // ---------------------------------------------------------------------

    /** 11. Нормализация поискового запроса. */
    public static String normalizeQuery(String query) {
        if (query == null) return "";
        return query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /** 12. Разворот массива на месте, без второго массива. */
    public static void reverseInPlace(String[] frames) {
        Objects.requireNonNull(frames);
        for (int left = 0, right = frames.length - 1; left < right; left++, right--) {
            String tmp = frames[left]; frames[left] = frames[right]; frames[right] = tmp;
        }
    }

    /** 13. Маскирование номера карты. */
    public static String maskCard(String card) {
        if (card == null || !card.matches("\\d{16}"))
            throw new IllegalArgumentException("Номер карты должен содержать 16 цифр");
        return "**** **** **** " + card.substring(12);
    }

    /** 14. Максимальная абсолютная разность соседних показаний датчика. */
    public static double maxAdjacentDifference(double[] values) {
        if (values == null || values.length < 2) return 0;
        double max = 0;
        for (int i = 1; i < values.length; i++) max = Math.max(max, Math.abs(values[i] - values[i - 1]));
        return max;
    }

    /** 15. Сборка строки GET-параметров с URL-кодированием значений. */
    public static String buildQuery(String[] keys, String[] values) {
        if (keys == null || values == null || keys.length != values.length)
            throw new IllegalArgumentException("Массивы ключей и значений должны иметь одинаковую длину");
        StringBuilder out = new StringBuilder("?");
        for (int i = 0; i < keys.length; i++) {
            if (i > 0) out.append('&');
            out.append(URLEncoderCompat.encode(keys[i])).append('=').append(URLEncoderCompat.encode(values[i]));
        }
        return out.toString();
    }

    private static final class URLEncoderCompat {
        static String encode(String value) {
            return java.net.URLEncoder.encode(Objects.requireNonNull(value), StandardCharsets.UTF_8);
        }
    }

    // ---------------------------------------------------------------------
    // ТЕМА 4. Методы и модульность (16–20)
    // ---------------------------------------------------------------------

    /** 16. Перегруженный валидатор email. */
    public static boolean isValidEmail(String email) { return isValidEmail(email, false); }
    public static boolean isValidEmail(String email, boolean checkDomain) {
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) return false;
        if (!checkDomain) return true;
        String domain = email.substring(email.lastIndexOf('@') + 1);
        return domain.contains(".") && !domain.startsWith(".") && !domain.endsWith(".");
    }

    /** 17. Форматирование суммы и символа валюты. */
    public static String formatCurrency(double amount, String symbol) {
        if (!Double.isFinite(amount) || symbol == null || symbol.isBlank())
            throw new IllegalArgumentException("Некорректная сумма или валюта");
        return String.format(Locale.US, "%s%.2f", symbol, amount);
    }

    /** 18. Суммарный размер кэша в мегабайтах. */
    public static double calculateCache(long... fileSizesInBytes) {
        long total = 0;
        for (long size : fileSizesInBytes) {
            if (size < 0) throw new IllegalArgumentException("Размер файла не может быть отрицательным");
            total = Math.addExact(total, size);
        }
        return total / (1024.0 * 1024.0);
    }

    /** 19. Рекурсивный подсчёт элементов вложенных папок. */
    public static int countNestedItems(List<?> tree) {
        if (tree == null) return 0;
        int count = 0;
        for (Object item : tree) {
            count++;
            if (item instanceof List<?> nested) count += countNestedItems(nested);
        }
        return count;
    }

    /** 20. Сравнение версий вида 1.12.0 и 1.9.4. */
    public static int compareVersions(String v1, String v2) {
        String[] a = v1.split("\\."), b = v2.split("\\.");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int x = i < a.length ? Integer.parseInt(a[i]) : 0;
            int y = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }

    // ---------------------------------------------------------------------
    // ТЕМА 5. Классы, объекты, инкапсуляция (21–25)
    // ---------------------------------------------------------------------

    /** 21. Модель настроек экрана с проверкой громкости. */
    public static final class SettingsModel {
        private boolean darkMode;
        private int volumeLevel;
        private String appLanguage;
        public SettingsModel(boolean darkMode, int volumeLevel, String appLanguage) {
            this.darkMode = darkMode; setVolumeLevel(volumeLevel); setAppLanguage(appLanguage);
        }
        public boolean isDarkMode() { return darkMode; }
        public void setDarkMode(boolean value) { darkMode = value; }
        public int getVolumeLevel() { return volumeLevel; }
        public void setVolumeLevel(int value) {
            if (value < 0 || value > 100) throw new IllegalArgumentException("Громкость должна быть от 0 до 100");
            volumeLevel = value;
        }
        public String getAppLanguage() { return appLanguage; }
        public void setAppLanguage(String value) {
            if (value == null || value.isBlank()) throw new IllegalArgumentException("Язык не указан");
            appLanguage = value;
        }
    }

    /** 22. DTO товара корзины. */
    public record CartItem(String id, String title, double price, int count) {
        public CartItem {
            Objects.requireNonNull(id); Objects.requireNonNull(title);
            if (price < 0 || count < 0) throw new IllegalArgumentException("Цена и количество не могут быть отрицательными");
        }
        public double totalPrice() { return price * count; }
    }

    /** 23. Счётчик непрочитанных уведомлений. */
    public static final class BadgeCounter {
        private int count;
        public BadgeCounter(int initial) { setCount(initial); }
        public int getCount() { return count; }
        public void setCount(int value) {
            if (value < 0) throw new IllegalArgumentException("Счётчик не может быть отрицательным");
            count = value;
        }
        public void increment() { count++; }
        public void decrement() { if (count > 0) count--; }
    }

    /** 24. Контроль бездействия сессии (15 минут). Время задаётся в миллисекундах. */
    public static final class SessionTracker {
        public static final long TIMEOUT_MS = 15 * 60 * 1_000L;
        private final long loginTime;
        private long lastActivity;
        public SessionTracker(long now) { loginTime = now; lastActivity = now; }
        public void markActivity(long now) {
            if (now < lastActivity) throw new IllegalArgumentException("Время не может идти назад");
            lastActivity = now;
        }
        public long loginTime() { return loginTime; }
        public long lastActivity() { return lastActivity; }
        public boolean isExpired(long now) { return now - lastActivity >= TIMEOUT_MS; }
    }

    /** 25. Неизменяемая географическая точка. */
    public record GeoPoint(double latitude, double longitude) {
        public GeoPoint {
            if (!isValidCoordinates(latitude, longitude)) throw new IllegalArgumentException("Координаты вне диапазона");
        }
    }

    // ---------------------------------------------------------------------
    // ТЕМА 6. Наследование и полиморфизм (26–30)
    // ---------------------------------------------------------------------

    public abstract static class BaseScreen {
        private final String name;
        protected BaseScreen(String name) { this.name = Objects.requireNonNull(name); }
        public String name() { return name; }
        public void onOpen() { System.out.println("Открыт экран: " + name); }
        public void onClose() { System.out.println("Закрыт экран: " + name); }
    }
    public static final class LoginScreen extends BaseScreen { public LoginScreen() { super("Login"); } }
    public static final class HomeScreen extends BaseScreen { public HomeScreen() { super("Home"); } }
    public static final class SettingsScreenScreen extends BaseScreen { public SettingsScreenScreen() { super("Settings"); } }

    /** 27. Полиморфные события аналитики. */
    public abstract static class AnalyticsEvent { public abstract String describe(); }
    public static final class ClickEvent extends AnalyticsEvent {
        private final String target;
        public ClickEvent(String target) { this.target = Objects.requireNonNull(target); }
        @Override public String describe() { return "Нажатие: " + target; }
    }
    public static final class PurchaseEvent extends AnalyticsEvent {
        private final double amount;
        public PurchaseEvent(double amount) { this.amount = amount; }
        @Override public String describe() { return "Покупка на сумму: " + amount; }
    }
    public static final class ScreenViewEvent extends AnalyticsEvent {
        private final String screen;
        public ScreenViewEvent(String screen) { this.screen = Objects.requireNonNull(screen); }
        @Override public String describe() { return "Просмотр экрана: " + screen; }
    }
    public static String logAnalytics(AnalyticsEvent event) { return Objects.requireNonNull(event).describe(); }

    /** 28. Модели сенсоров с полиморфным чтением данных. */
    public abstract static class DeviceSensor { public abstract double readData(); }
    public static final class GyroscopeSensor extends DeviceSensor {
        private final double rotation; public GyroscopeSensor(double rotation) { this.rotation = rotation; }
        @Override public double readData() { return rotation; }
    }
    public static final class LightSensor extends DeviceSensor {
        private final double lux; public LightSensor(double lux) { this.lux = lux; }
        @Override public double readData() { return lux; }
    }

    /** 29. Вызов render для каждого UI-компонента независимо от типа. */
    public abstract static class UiComponent { private final int id; protected UiComponent(int id) { this.id = id; } public int id() { return id; } public abstract String render(); }
    public record ButtonComponent(int componentId, String text) implements Renderable {
        public String render() { return "Кнопка[" + componentId + "]: " + text; }
    }
    public record ImageComponent(int componentId, String url) implements Renderable {
        public String render() { return "Изображение[" + componentId + "]: " + url; }
    }
    public static List<String> drawScreen(List<? extends Renderable> components) {
        return components.stream().map(Renderable::render).toList();
    }
    public interface Renderable { String render(); }

    /** 30. Тарифы подписки. */
    public abstract static class Subscription {
        protected final double monthlyPrice;
        protected Subscription(double monthlyPrice) {
            if (monthlyPrice < 0) throw new IllegalArgumentException("Цена не может быть отрицательной");
            this.monthlyPrice = monthlyPrice;
        }
        public abstract double priceForMonths(int months);
    }
    public static final class MonthlySubscription extends Subscription {
        public MonthlySubscription(double price) { super(price); }
        @Override public double priceForMonths(int months) { return monthlyPrice * checkedMonths(months); }
    }
    public static final class FamilySubscription extends Subscription {
        private final int users;
        public FamilySubscription(double price, int users) { super(price); if (users < 1) throw new IllegalArgumentException(); this.users = users; }
        @Override public double priceForMonths(int months) { return monthlyPrice * users * checkedMonths(months); }
    }
    public static final class AnnualDiscountSubscription extends Subscription {
        public AnnualDiscountSubscription(double price) { super(price); }
        @Override public double priceForMonths(int months) {
            int m = checkedMonths(months);
            int years = m / 12, rest = m % 12;
            return years * monthlyPrice * 12 * 0.8 + rest * monthlyPrice;
        }
    }
    private static int checkedMonths(int months) { if (months < 0) throw new IllegalArgumentException(); return months; }

    // ---------------------------------------------------------------------
    // ТЕМА 7. Абстрактные классы и интерфейсы (31–35)
    // ---------------------------------------------------------------------

    public interface KeyValueStorage { void save(String key, String value); String get(String key); void clear(); }
    /** 31. Простое хранилище в памяти. */
    public static final class MemoryStorage implements KeyValueStorage {
        private final Map<String, String> values = new HashMap<>();
        public void save(String key, String value) { values.put(Objects.requireNonNull(key), value); }
        public String get(String key) { return values.get(key); }
        public void clear() { values.clear(); }
    }

    /** 32. Колбэк загрузки изображения. */
    public interface ImageLoadCallback { void onSuccess(String bitmapRef); void onError(Throwable error); }

    /** 33. Слушатель прогресса фоновой задачи. */
    public interface BackgroundTaskListener { default void onProgress(int percentage) { if (percentage < 0 || percentage > 100) throw new IllegalArgumentException(); } }

    /** 34. MediaFile реализует два независимых интерфейса. */
    public interface Playable { void play(); void stop(); }
    public interface Shareable { String shareViaBluetooth(); }
    public static final class MediaFile implements Playable, Shareable {
        private final String filename;
        public MediaFile(String filename) { this.filename = Objects.requireNonNull(filename); }
        public void play() { System.out.println("Воспроизведение " + filename); }
        public void stop() { System.out.println("Остановлено " + filename); }
        public String shareViaBluetooth() { return "Подготовлен файл для Bluetooth: " + filename; }
    }

    /** 35. Функциональный интерфейс и пример проверки через лямбду. */
    @FunctionalInterface public interface PredicateValidator<T> { boolean validate(T data); }
    public static <T> boolean validateValue(T value, PredicateValidator<T> validator) { return validator.validate(value); }

    // ---------------------------------------------------------------------
    // ТЕМА 8. Коллекции и Generics (36–40)
    // ---------------------------------------------------------------------

    /** 36. Удаление дубликатов с сохранением порядка. */
    public static <T> LinkedHashSet<T> uniqueInOrder(Collection<T> values) { return new LinkedHashSet<>(values); }

    /** 37. FIFO-очередь обработки сетевых запросов. */
    public static List<String> processQueue(Collection<String> requests) {
        Queue<String> queue = new ArrayDeque<>(requests);
        List<String> processed = new ArrayList<>();
        while (!queue.isEmpty()) processed.add(queue.remove());
        return processed;
    }

    /** 38. Обобщённая модель ответа API. */
    public record ApiResponse<T>(int statusCode, T data, String errorMessage) {
        public boolean isSuccessful() { return statusCode >= 200 && statusCode < 300; }
    }

    public record Product(String name, double price, double rating) {}
    /** 39. Сортировка сначала по цене, затем по рейтингу. */
    public static List<Product> sortProducts(List<Product> products) {
        return products.stream().sorted(Comparator.comparingDouble(Product::price)
                .thenComparing(Comparator.comparingDouble(Product::rating).reversed())).toList();
    }

    /** 40. LRU-кэш с ограничением количества элементов. */
    public static final class LruCache<K, V> extends LinkedHashMap<K, V> {
        private final int capacity;
        public LruCache(int capacity) {
            super(capacity, 0.75f, true);
            if (capacity < 1) throw new IllegalArgumentException("Ёмкость должна быть положительной");
            this.capacity = capacity;
        }
        @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) { return size() > capacity; }
    }

    // ---------------------------------------------------------------------
    // ТЕМА 9. Исключения и безопасность выполнения (41–45)
    // ---------------------------------------------------------------------

    /** 41. Проверяемое исключение отсутствия сети. */
    public static final class NoInternetException extends Exception {
        public NoInternetException(String message) { super(message); }
    }
    public static String simulateRequest(boolean hasConnection) throws NoInternetException {
        if (!hasConnection) throw new NoInternetException("Нет подключения к интернету");
        return "Запрос выполнен";
    }

    /** 42. Чтение файла с try-with-resources. */
    public static String readConfig(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) result.append(line).append(System.lineSeparator());
            return result.toString();
        }
    }

    /** 43. Проверка возраста с пользовательским unchecked-исключением. */
    public static final class InvalidUserDataException extends RuntimeException {
        public InvalidUserDataException(String message) { super(message); }
    }
    public static int parseAge(String ageStr) {
        try {
            int age = Integer.parseInt(ageStr);
            if (age < 0 || age > 130) throw new InvalidUserDataException("Возраст должен быть от 0 до 130");
            return age;
        } catch (NumberFormatException e) {
            throw new InvalidUserDataException("Возраст должен быть целым числом");
        }
    }

    /** 44. Раздельная обработка типичных ошибок индексации и null. */
    public static String safeListRead(List<String> values, int index) {
        try { return values.get(index); }
        catch (NullPointerException e) { return "Список не задан"; }
        catch (IndexOutOfBoundsException e) { return "Индекс вне диапазона"; }
        catch (Exception e) { return "Неизвестная ошибка"; }
    }

    /** 45. Безопасное получение строкового значения из Map по ключу. */
    public static String safeGet(Map<String, ?> bundle, String key, String defaultValue) {
        try {
            Object value = bundle.get(key);
            return value instanceof String s ? s : defaultValue;
        } catch (RuntimeException error) { return defaultValue; }
    }

    // =====================================================================
    // 50 СМЕШАННЫХ ПРАКТИЧЕСКИХ ЗАДАНИЙ (46–95)
    // =====================================================================

    // Блок 1. Авторизация, безопасность и валидация ввода

    /** 46. Надёжность пароля: длина, верхний регистр, цифра и спецсимвол. */
    public static boolean isStrongPassword(String password) {
        return password != null && password.length() >= 8
                && password.matches("(?s).*\\p{Lu}.*")
                && password.matches("(?s).*\\d.*")
                && password.matches("(?s).*[!@#$%^&*].*");
    }

    /** 47. Нормализация телефона к E.164 для российского номера (+7XXXXXXXXXX). */
    public static String normalizeRussianPhone(String input) {
        if (input == null) throw new IllegalArgumentException("Телефон не задан");
        String digits = input.replaceAll("\\D", "");
        if (digits.length() == 11 && digits.startsWith("8")) digits = "7" + digits.substring(1);
        if (digits.length() == 10) digits = "7" + digits;
        if (digits.length() != 11 || !digits.startsWith("7")) throw new IllegalArgumentException("Ожидается российский номер");
        return "+" + digits;
    }

    private static final Random SECURE_RANDOM = new java.security.SecureRandom();
    /** 48. Генерация шестизначного OTP. В реальном приложении доставку кода выполняет сервер. */
    public static String generateOtp() { return String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000)); }

    /** 49. Проверка срока JWT по Unix-времени в секундах. */
    public static boolean isJwtActive(long expirationEpochSeconds, long nowEpochSeconds) {
        return expirationEpochSeconds > nowEpochSeconds;
    }

    /** 50. Маскирование адреса электронной почты. */
    public static String maskEmail(String email) {
        if (!isValidEmail(email)) throw new IllegalArgumentException("Некорректный email");
        int at = email.indexOf('@');
        String local = email.substring(0, at);
        if (local.length() <= 2) return local.charAt(0) + "*" + email.substring(at);
        return local.charAt(0) + "*".repeat(local.length() - 2) + local.charAt(local.length() - 1) + email.substring(at);
    }

    /** 51. Ограничение входа после пяти ошибок на 60 секунд. */
    public static final class LoginThrottler {
        private int failedAttempts;
        private long blockedUntil;
        public boolean isBlocked(long nowMillis) { return nowMillis < blockedUntil; }
        public void recordFailure(long nowMillis) {
            if (isBlocked(nowMillis)) return;
            failedAttempts++;
            if (failedAttempts >= 5) { blockedUntil = nowMillis + 60_000; failedAttempts = 0; }
        }
        public void recordSuccess() { failedAttempts = 0; blockedUntil = 0; }
        public long remainingBlockMillis(long nowMillis) { return Math.max(0, blockedUntil - nowMillis); }
    }

    /** 52. Обратимый шифр перестановкой: разворот строки (учебный пример, НЕ криптография). */
    public static String reverseCipher(String text) { return new StringBuilder(Objects.requireNonNull(text)).reverse().toString(); }

    /** 53. Проверка готовности биометрии по флагам устройства и разрешения. */
    public static boolean isBiometricReady(boolean hardwarePresent, boolean enrolled, boolean permissionGranted) {
        return hardwarePresent && enrolled && permissionGranted;
    }

    /** 54. Тайм-аут неактивности UI — три минуты. */
    public static boolean shouldResetScreen(long lastActivityMillis, long nowMillis) {
        return nowMillis - lastActivityMillis > 3 * 60_000L;
    }

    /** 55. Формат промокода ABCD-1234. */
    public static boolean isValidPromoCode(String code) {
        return code != null && code.matches("[A-Z]{4}-\\d{4}");
    }

    // Блок 2. Списки, каталоги и кэш

    public record NewsItem(long id, String title, String body) {}
    public record ListChanges(List<Long> changedIds, List<Long> deletedIds) {}
    /** 56. Сравнение списков новостей по ID и содержимому. */
    public static ListChanges diffNews(List<NewsItem> oldItems, List<NewsItem> newItems) {
        Map<Long, NewsItem> oldMap = new LinkedHashMap<>(), newMap = new LinkedHashMap<>();
        oldItems.forEach(n -> oldMap.put(n.id(), n)); newItems.forEach(n -> newMap.put(n.id(), n));
        List<Long> changed = new ArrayList<>(), deleted = new ArrayList<>();
        for (NewsItem item : newItems) if (oldMap.containsKey(item.id()) && !oldMap.get(item.id()).equals(item)) changed.add(item.id());
        for (Long id : oldMap.keySet()) if (!newMap.containsKey(id)) deleted.add(id);
        return new ListChanges(List.copyOf(changed), List.copyOf(deleted));
    }

    /** 57. Пагинация новостей с размером страницы 20. */
    public static <T> List<T> paginate(List<T> items, int page, int pageSize) {
        if (page < 0 || pageSize <= 0) throw new IllegalArgumentException("page >= 0, pageSize > 0");
        long fromLong = (long) page * pageSize;
        if (fromLong >= items.size()) return List.of();
        int from = (int) fromLong, to = Math.min(items.size(), from + pageSize);
        return List.copyOf(items.subList(from, to));
    }
    public static <T> List<T> paginate(List<T> items, int page) { return paginate(items, page, 20); }

    /** 58. Группировка контактов по первой букве. */
    public static Map<Character, List<String>> groupContacts(List<String> names) {
        Map<Character, List<String>> grouped = new TreeMap<>();
        for (String name : names) {
            if (name == null || name.isBlank()) continue;
            char key = Character.toUpperCase(name.trim().charAt(0));
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(name);
        }
        return grouped;
    }

    public record CatalogProduct(String name, String sku) {}
    /** 59. Поиск товара по имени или артикулу без учёта регистра. */
    public static List<CatalogProduct> filterCatalog(List<CatalogProduct> products, String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
        return products.stream().filter(p -> p.name().toLowerCase(Locale.ROOT).contains(q)
                || p.sku().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    /** 60. Следующий баннер в циклической карусели. */
    public static <T> T nextBanner(List<T> banners, int currentIndex) {
        if (banners == null || banners.isEmpty()) throw new IllegalArgumentException("Список баннеров пуст");
        return banners.get(Math.floorMod(currentIndex + 1, banners.size()));
    }

    public record PricedItem(String category, double price) {}
    /** 61. Корзина со скидкой для указанной категории. */
    public static double cartTotalWithCategoryDiscount(List<PricedItem> items, String discountedCategory, double discountPercent) {
        if (discountPercent < 0 || discountPercent > 100) throw new IllegalArgumentException("Скидка должна быть 0–100%");
        return items.stream().mapToDouble(i -> i.price() * (Objects.equals(i.category(), discountedCategory)
                ? 1 - discountPercent / 100.0 : 1)).sum();
    }

    /** 62. Undo-буфер удаления: элемент можно восстановить до подтверждения. */
    public static final class UndoBuffer<T> {
        private T pending;
        private long deadline;
        public void stage(T item, long nowMillis, long undoWindowMillis) {
            pending = item; deadline = nowMillis + undoWindowMillis;
        }
        public Optional<T> undo(long nowMillis) {
            if (pending == null || nowMillis > deadline) return Optional.empty();
            T restored = pending; pending = null; return Optional.of(restored);
        }
        public Optional<T> commitIfExpired(long nowMillis) {
            if (pending == null || nowMillis <= deadline) return Optional.empty();
            T removed = pending; pending = null; return Optional.of(removed);
        }
    }

    public record ChatDialog(String id, long lastMessageTime) {}
    /** 63. Сортировка диалогов от новых сообщений к старым. */
    public static List<ChatDialog> sortChats(List<ChatDialog> chats) {
        return chats.stream().sorted(Comparator.comparingLong(ChatDialog::lastMessageTime).reversed()).toList();
    }

    public record FileFingerprint(String name, long size) {}
    /** 64. Поиск повторов по паре имя + размер. */
    public static Map<FileFingerprint, List<String>> findDuplicateFiles(List<FileFingerprint> files) {
        Map<FileFingerprint, List<String>> grouped = new LinkedHashMap<>();
        for (FileFingerprint f : files) grouped.computeIfAbsent(f, k -> new ArrayList<>()).add(f.name());
        grouped.entrySet().removeIf(e -> e.getValue().size() < 2);
        return grouped;
    }

    /** 65. FIFO-кэш картинок с лимитом 100 MiB. */
    public static final class ImageFifoCache {
        private static final long LIMIT = 100L * 1024 * 1024;
        private final LinkedHashMap<String, Long> files = new LinkedHashMap<>();
        private long totalBytes;
        public List<String> add(String name, long sizeBytes) {
            if (sizeBytes < 0) throw new IllegalArgumentException();
            List<String> evicted = new ArrayList<>();
            Long old = files.remove(name); if (old != null) totalBytes -= old;
            files.put(name, sizeBytes); totalBytes += sizeBytes;
            while (totalBytes > LIMIT && !files.isEmpty()) {
                var first = files.entrySet().iterator().next();
                totalBytes -= first.getValue(); evicted.add(first.getKey()); files.remove(first.getKey());
            }
            return evicted;
        }
        public long totalBytes() { return totalBytes; }
        public List<String> names() { return List.copyOf(files.keySet()); }
    }

    // Блок 3. Сеть, парсинг данных и офлайн-синхронизация

    /** 66. Разбор параметров deep link. */
    public static Map<String, String> parseDeepLink(String url) {
        int q = url.indexOf('?');
        if (q < 0 || q == url.length() - 1) return Map.of();
        Map<String, String> params = new LinkedHashMap<>();
        for (String pair : url.substring(q + 1).split("&")) {
            String[] kv = pair.split("=", 2);
            params.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return params;
    }

    /** 67. Retry: до трёх повторов при SocketTimeoutException. */
    public static <T> T retryOnTimeout(CallableWithTimeout<T> call) throws Exception {
        SocketTimeoutException last = null;
        for (int attempt = 0; attempt <= 3; attempt++) {
            try { return call.call(); }
            catch (SocketTimeoutException e) { last = e; if (attempt == 3) throw last; }
        }
        throw last;
    }
    @FunctionalInterface public interface CallableWithTimeout<T> { T call() throws Exception; }

    public record OfflineAction(String type, String payload) {}
    /** 68. Очередь действий, накопленных офлайн, с пакетной отправкой через callback. */
    public static final class OfflineActionQueue {
        private final Queue<OfflineAction> queue = new ArrayDeque<>();
        public void enqueue(OfflineAction action) { queue.add(action); }
        public int size() { return queue.size(); }
        public List<OfflineAction> flush(Consumer<List<OfflineAction>> sender) {
            List<OfflineAction> batch = new ArrayList<>(queue);
            if (!batch.isEmpty()) sender.accept(List.copyOf(batch));
            queue.clear(); return batch;
        }
    }

    public record VersionedNote(String content, long version) {}
    public record ConflictResult(boolean updateLocal, boolean uploadLocal, VersionedNote selected) {}
    /** 69. Выбор более новой версии заметки. */
    public static ConflictResult resolveNoteConflict(VersionedNote local, VersionedNote server) {
        if (server.version() > local.version()) return new ConflictResult(true, false, server);
        return new ConflictResult(false, true, local);
    }

    public record DownloadSpeed(double kilobytesPerSecond, double megabitsPerSecond) {}
    /** 70. Скорость передачи данных. */
    public static DownloadSpeed downloadSpeed(long bytes, long elapsedMillis) {
        if (bytes < 0 || elapsedMillis <= 0) throw new IllegalArgumentException();
        double bytesPerSecond = bytes * 1000.0 / elapsedMillis;
        return new DownloadSpeed(bytesPerSecond / 1024.0, bytesPerSecond * 8 / 1_000_000.0);
    }

    /** 71. Извлечение номера страницы из HTTP Link header. */
    public static OptionalInt nextPageFromLink(String linkHeader) {
        if (linkHeader == null) return OptionalInt.empty();
        Matcher m = Pattern.compile("<[^>]*[?&]page=(\\d+)[^>]*>\\s*;\\s*rel=\"next\"").matcher(linkHeader);
        return m.find() ? OptionalInt.of(Integer.parseInt(m.group(1))) : OptionalInt.empty();
    }

    /** 72. ETag: совпадение означает 304 и отсутствие тела. */
    public static int etagStatus(String requestEtag, String storedEtag) {
        return Objects.equals(requestEtag, storedEtag) ? 304 : 200;
    }

    /** 73. Человекочитаемый размер байтов. */
    public static String formatBytes(long bytes) {
        if (bytes < 0) throw new IllegalArgumentException();
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        return String.format(Locale.US, "%.1f MB", kb / 1024.0);
    }

    /** 74. Слушатель обновлений котировок — контракт имитации WebSocket. */
    public interface QuoteListener { void onQuote(String currencyPair, double rate); }
    public static void emitQuote(QuoteListener listener, String pair, double rate) {
        if (rate <= 0) throw new IllegalArgumentException("Курс должен быть положительным");
        listener.onQuote(pair, rate);
    }

    /** 75. Проверка обязательных полей профиля. */
    public static boolean hasRequiredProfileFields(Map<String, ?> profile, String... requiredFields) {
        if (profile == null) return false;
        for (String field : requiredFields) if (profile.get(field) == null) return false;
        return true;
    }

    // Блок 4. Состояние экрана и UI-архитектура

    public sealed interface UiState permits Loading, Success, Empty, Error {}
    public record Loading() implements UiState {}
    public record Success<T>(T data) implements UiState {}
    public record Empty() implements UiState {}
    public record Error(String message) implements UiState {}
    /** 76. Примеры состояний UI представлены типами UiState выше. */
    public static UiState stateForItems(List<?> items) {
        if (items == null) return new Error("Список не получен");
        return items.isEmpty() ? new Empty() : new Success<>(List.copyOf(items));
    }

    /** 77. Дебаунсер кликов: пропускает клик не чаще одного раза за 500 мс. */
    public static final class ClickDebouncer {
        private long lastAccepted = Long.MIN_VALUE;
        public boolean tryClick(long nowMillis) {
            if (lastAccepted != Long.MIN_VALUE && nowMillis - lastAccepted < 500) return false;
            lastAccepted = nowMillis; return true;
        }
    }

    /** 78. Стек навигации. */
    public static final class NavigationStack<T> {
        private final Deque<T> stack = new ArrayDeque<>();
        public void push(T screen) { stack.push(Objects.requireNonNull(screen)); }
        public Optional<T> pop() { return stack.isEmpty() ? Optional.empty() : Optional.of(stack.pop()); }
        public void popToRoot() { if (stack.size() > 1) { T root = stack.peekLast(); stack.clear(); stack.push(root); } }
        public Optional<T> current() { return Optional.ofNullable(stack.peek()); }
        public int size() { return stack.size(); }
    }

    /** 79. Палитра темы. */
    public record ThemePalette(String background, String text, String accent) {}
    public static ThemePalette themePalette(boolean dark) {
        return dark ? new ThemePalette("#121212", "#FFFFFF", "#BB86FC")
                : new ThemePalette("#FFFFFF", "#212121", "#6200EE");
    }

    /** 80. Процент заполнения профиля по пяти полям. */
    public static int profileCompletion(boolean avatar, boolean bio, boolean phone, boolean email, boolean city) {
        int filled = (avatar ? 1 : 0) + (bio ? 1 : 0) + (phone ? 1 : 0) + (email ? 1 : 0) + (city ? 1 : 0);
        return filled * 20;
    }

    /** 81. Выбор чёрного или белого текста по яркости YIQ. */
    public static String contrastTextColor(int red, int green, int blue) {
        if (red < 0 || red > 255 || green < 0 || green > 255 || blue < 0 || blue > 255)
            throw new IllegalArgumentException("RGB должен быть в диапазоне 0..255");
        double yiq = (red * 299 + green * 587 + blue * 114) / 1000.0;
        return yiq >= 128 ? "#000000" : "#FFFFFF";
    }

    /** 82. Сокращение счётчика лайков. */
    public static String formatLikes(long count) {
        if (count < 0) throw new IllegalArgumentException();
        if (count < 1_000) return Long.toString(count);
        if (count < 1_000_000) return new DecimalFormat("0.#").format(count / 1_000.0).replace(',', '.') + "K";
        return new DecimalFormat("0.#").format(count / 1_000_000.0).replace(',', '.') + "M";
    }

    /** 83. Очередь системных диалогов, чтобы окна не перекрывались. */
    public static final class DialogQueue<T> {
        private final Queue<T> queue = new ArrayDeque<>();
        private boolean showing;
        public void enqueue(T dialog) { queue.add(dialog); }
        public Optional<T> showNext() {
            if (showing || queue.isEmpty()) return Optional.empty();
            showing = true; return Optional.of(queue.remove());
        }
        public void onDismiss() { showing = false; }
        public boolean isShowing() { return showing; }
    }

    /** 84. Условия доступности кнопки оплаты. */
    public static boolean canPay(boolean cartNotEmpty, boolean paymentSelected, boolean addressConfirmed) {
        return cartNotEmpty && paymentSelected && addressConfirmed;
    }

    /** 85. Перевод сетевых ошибок в подсказки. */
    public static String userFriendlyNetworkError(Throwable error) {
        if (error instanceof TimeoutException || error instanceof SocketTimeoutException)
            return "Сервер долго не отвечает. Проверьте соединение и попробуйте ещё раз.";
        if (error instanceof java.net.UnknownHostException)
            return "Не удалось найти сервер. Проверьте подключение к интернету.";
        return "Произошла ошибка. Попробуйте позже.";
    }

    // Блок 5. Аппаратные функции, геолокация и фоновые задачи

    /** 86. Расстояние между GPS-точками по формуле Haversine, метры. */
    public static double haversineMeters(GeoPoint a, GeoPoint b) {
        double earthRadius = 6_371_000;
        double lat1 = Math.toRadians(a.latitude()), lat2 = Math.toRadians(b.latitude());
        double dLat = Math.toRadians(b.latitude() - a.latitude());
        double dLon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * earthRadius * Math.asin(Math.sqrt(h));
    }

    /** 87. Проверка геозоны. */
    public static boolean isInsideGeofence(GeoPoint point, GeoPoint center, double radiusMeters) {
        if (radiusMeters < 0) throw new IllegalArgumentException();
        return haversineMeters(point, center) <= radiusMeters;
    }

    /** 88. Интервал GPS в зависимости от заряда батареи. */
    public static long locationIntervalMillis(int batteryPercent) {
        if (batteryPercent < 0 || batteryPercent > 100) throw new IllegalArgumentException();
        if (batteryPercent > 50) return 5_000;
        if (batteryPercent >= 15) return 30_000;
        return 300_000;
    }

    /** 89. Простейшее обнаружение свободного падения/резкого ускорения по модулю вектора. */
    public static boolean detectAccelerationEvent(double x, double y, double z, double threshold) {
        if (threshold < 0) throw new IllegalArgumentException();
        double magnitude = Math.sqrt(x * x + y * y + z * z);
        return magnitude < 2.0 || magnitude > threshold;
    }

    /** 90. Подсчёт шагов по локальным максимумам выше порога. */
    public static int countSteps(double[] verticalAcceleration, double threshold) {
        if (verticalAcceleration == null || verticalAcceleration.length < 3) return 0;
        int steps = 0;
        for (int i = 1; i < verticalAcceleration.length - 1; i++) {
            if (verticalAcceleration[i] > threshold
                    && verticalAcceleration[i] > verticalAcceleration[i - 1]
                    && verticalAcceleration[i] >= verticalAcceleration[i + 1]) steps++;
        }
        return steps;
    }

    /** 91. Преобразование освещённости в яркость по логарифмической шкале. */
    public static int brightnessFromLux(double lux) {
        if (lux < 0) throw new IllegalArgumentException();
        double normalized = Math.log1p(lux) / Math.log1p(10_000);
        return (int) Math.round(Math.max(0, Math.min(1, normalized)) * 100);
    }

    /** 92. Условия тяжёлой фоновой синхронизации. */
    public static boolean canStartHeavySync(boolean onWifi, boolean charging) { return onWifi && charging; }

    /** 93. Раздельный мониторинг Wi-Fi и мобильного трафика с предупреждением на 5 GiB. */
    public static final class DataUsageMonitor {
        public static final long WARNING_LIMIT = 5L * 1024 * 1024 * 1024;
        private long mobileBytes, wifiBytes;
        public void addMobile(long bytes) { if (bytes < 0) throw new IllegalArgumentException(); mobileBytes += bytes; }
        public void addWifi(long bytes) { if (bytes < 0) throw new IllegalArgumentException(); wifiBytes += bytes; }
        public long mobileBytes() { return mobileBytes; }
        public long wifiBytes() { return wifiBytes; }
        public boolean mobileLimitReached() { return mobileBytes >= WARNING_LIMIT; }
    }

    public enum PlayerState { IDLE, INITIALIZED, PREPARED, PLAYING, PAUSED, STOPPED }
    /** 94. Аудиоплеер с проверкой переходов состояния. */
    public static final class AudioPlayer {
        private PlayerState state = PlayerState.IDLE;
        public PlayerState state() { return state; }
        public void initialize() { require(PlayerState.IDLE, PlayerState.STOPPED); state = PlayerState.INITIALIZED; }
        public void prepare() { require(PlayerState.INITIALIZED); state = PlayerState.PREPARED; }
        public void play() { require(PlayerState.PREPARED, PlayerState.PAUSED); state = PlayerState.PLAYING; }
        public void pause() { require(PlayerState.PLAYING); state = PlayerState.PAUSED; }
        public void stop() { require(PlayerState.PLAYING, PlayerState.PAUSED, PlayerState.PREPARED); state = PlayerState.STOPPED; }
        private void require(PlayerState... allowed) {
            for (PlayerState candidate : allowed) if (state == candidate) return;
            throw new IllegalStateException("Недопустимый переход из состояния " + state);
        }
    }

    public record CrashReport(String stackTrace, String androidVersion, String deviceModel, long freeStorageBytes) {}
    /** 95. Формирование отчёта о сбое без привязки к Android SDK. */
    public static String formatCrashReport(Throwable error, String androidVersion, String deviceModel, long freeStorageBytes) {
        if (freeStorageBytes < 0) throw new IllegalArgumentException();
        StringWriterBuffer trace = new StringWriterBuffer();
        error.printStackTrace(trace);
        return "=== ОТЧЁТ О СБОЕ ===\n"
                + "Android: " + androidVersion + "\n"
                + "Устройство: " + deviceModel + "\n"
                + "Свободное место: " + formatBytes(freeStorageBytes) + "\n"
                + "Стек ошибки:\n" + trace + "\n";
    }

    private static final class StringWriterBuffer extends java.io.PrintWriter {
        private final java.io.StringWriter writer;
        StringWriterBuffer() { this(new java.io.StringWriter()); }
        private StringWriterBuffer(java.io.StringWriter writer) { super(writer); this.writer = writer; }
        @Override public String toString() { flush(); return writer.toString(); }
    }

    /** Демонстрационная точка входа: запускает несколько безопасных примеров. */
    public static void main(String[] args) {
        System.out.println("Практическая работа №2 — Java 21");
        System.out.println("01. 24 dp при density=2: " + dpToPx(24, 2));
        System.out.println("07. HTTP 404: " + httpCategory(404));
        System.out.println("20. Сравнение 1.12.0 и 1.9.4: " + compareVersions("1.12.0", "1.9.4"));
        System.out.println("47. Телефон: " + normalizeRussianPhone("8 (999) 000-11-22"));
        System.out.println("73. Размер: " + formatBytes(1_572_864));
        System.out.println("86. Расстояние: " + Math.round(haversineMeters(
                new GeoPoint(55.751244, 37.618423), new GeoPoint(59.934280, 30.335099))) + " м");
        System.out.println("Все 95 решений доступны как методы Task2Solutions.");
    }
}
