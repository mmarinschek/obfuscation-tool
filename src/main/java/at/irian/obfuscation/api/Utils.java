package at.irian.obfuscation.api;

public class Utils {

    /**
     * Splits a string into a specified number of roughly equal parts.
     * @param input The input string to be split.
     * @param numParts The number of parts to split the string into.
     * @return An array of strings, each containing roughly one part of the input.
     */
    public static String[] splitIntoParts(String input, int numParts) {
        if (numParts <= 0) {
            throw new IllegalArgumentException("Number of parts must be greater than zero");
        }

        int length = input.length();
        String[] parts = new String[numParts];
        int partSize = length / numParts;
        int remainder = length % numParts;  // Handle cases where length is not divisible by numParts

        int currentIndex = 0;
        for (int i = 0; i < numParts; i++) {
            int additionalChar = (i < remainder) ? 1 : 0;  // Distribute remainder among the first parts
            int nextIndex = currentIndex + partSize + additionalChar;
            parts[i] = input.substring(currentIndex, nextIndex);
            currentIndex = nextIndex;
        }

        return parts;
    }
}
