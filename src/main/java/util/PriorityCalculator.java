
package util;

public class PriorityCalculator {

    public static String calculatePriority(
            String category, String description) {

        String text = "";

        if (description != null) {
            text = description.toLowerCase();
        }

        // Critical situations
        if (text.contains("unconscious")
                || text.contains("not breathing")
                || text.contains("heavy bleeding")
                || text.contains("trapped")
                || text.contains("multiple injuries")) {
            return "Critical";
        }

        // High-priority emergencies
        if ("Fire".equals(category)
                || "Road Accident".equals(category)
                || "Disaster".equals(category)) {
            return "High";
        }

        if ("Medical".equals(category)
                && (text.contains("chest pain")
                || text.contains("severe")
                || text.contains("difficulty breathing"))) {
            return "High";
        }

        // Medium-priority emergencies
        if ("Medical".equals(category)
                || "Police".equals(category)) {
            return "Medium";
        }

        return "Low";
    }
}
