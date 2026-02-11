import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameAvailabilityService {

    // Stores username -> userId
    private final ConcurrentHashMap<String, String> usernameMap;

    // Tracks attempt frequency
    private final ConcurrentHashMap<String, AtomicInteger> attemptCount;

    // Tracks most attempted username
    private volatile String mostAttemptedUsername;
    private final AtomicInteger maxAttempts;

    public UsernameAvailabilityService() {
        usernameMap = new ConcurrentHashMap<>();
        attemptCount = new ConcurrentHashMap<>();
        maxAttempts = new AtomicInteger(0);
    }

    // Register a user (simulate existing users)
    public void registerUser(String username, String userId) {
        usernameMap.put(username, userId);
    }

    // Check availability in O(1)
    public boolean checkAvailability(String username) {

        // Update frequency
        int currentCount = attemptCount
                .computeIfAbsent(username, k -> new AtomicInteger(0))
                .incrementAndGet();

        // Update most attempted (lock-free)
        updateMostAttempted(username, currentCount);

        // Check existence
        return !usernameMap.containsKey(username);
    }

    private void updateMostAttempted(String username, int count) {
        while (true) {
            int currentMax = maxAttempts.get();
            if (count <= currentMax) break;

            if (maxAttempts.compareAndSet(currentMax, count)) {
                mostAttemptedUsername = username;
                break;
            }
        }
    }

    // Suggest alternatives
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        if (!usernameMap.containsKey(username)) {
            suggestions.add(username);
            return suggestions;
        }

        int i = 1;
        while (suggestions.size() < 5) {
            String candidate = username + i;
            if (!usernameMap.containsKey(candidate)) {
                suggestions.add(candidate);
            }
            i++;
        }

        // Try replacing underscore with dot
        String alt = username.replace("_", ".");
        if (!usernameMap.containsKey(alt)) {
            suggestions.add(alt);
        }

        return suggestions;
    }

    public String getMostAttempted() {
        return mostAttemptedUsername;
    }

    public int getMostAttemptCount() {
        return maxAttempts.get();
    }

    // Demo
    public static void main(String[] args) {

        UsernameAvailabilityService service = new UsernameAvailabilityService();

        // Simulate existing users
        service.registerUser("john_doe", "101");
        service.registerUser("admin", "1");

        System.out.println(service.checkAvailability("john_doe"));     // false
        System.out.println(service.checkAvailability("jane_smith"));   // true

        System.out.println(service.suggestAlternatives("john_doe"));
        System.out.println("Most attempted: " +
                service.getMostAttempted() +
                " (" + service.getMostAttemptCount() + ")");
    }
}

