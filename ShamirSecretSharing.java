import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ShamirSecretSharing {
    
    public static void main(String[] args) {
        try {
            // Test Case 1
            String testCase1 = "{ \"keys\": { \"n\": 4, \"k\": 3 }, \"1\": { \"base\": \"10\", \"value\": \"4\" }, \"2\": { \"base\": \"2\", \"value\": \"111\" }, \"3\": { \"base\": \"10\", \"value\": \"12\" }, \"6\": { \"base\": \"4\", \"value\": \"213\" } }";
            
            // Test Case 2
            String testCase2 = "{ \"keys\": { \"n\": 10, \"k\": 7 }, \"1\": { \"base\": \"6\", \"value\": \"13444211440455345511\" }, \"2\": { \"base\": \"15\", \"value\": \"aed7015a346d635\" }, \"3\": { \"base\": \"15\", \"value\": \"6aeeb69631c227c\" }, \"4\": { \"base\": \"16\", \"value\": \"e1b5e05623d881f\" }, \"5\": { \"base\": \"8\", \"value\": \"316034514573652620673\" }, \"6\": { \"base\": \"3\", \"value\": \"2122212201122002221120200210011020220200\" }, \"7\": { \"base\": \"3\", \"value\": \"20120221122211000100210021102001201112121\" }, \"8\": { \"base\": \"6\", \"value\": \"20220554335330240002224253\" }, \"9\": { \"base\": \"12\", \"value\": \"45153788322a1255483\" }, \"10\": { \"base\": \"7\", \"value\": \"1101613130313526312514143\" } }";
            
            System.out.println("Test Case 1:");
            solveTestCase(testCase1);
            
            System.out.println("Test Case 2:");
            solveTestCase(testCase2);
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    // Simple JSON parser for our specific format
    public static Map<String, Object> parseJSON(String json) {
        Map<String, Object> result = new HashMap<>();
        
        // Remove outer braces and whitespace
        json = json.trim().substring(1, json.length() - 1).trim();
        
        // Parse keys section
        Pattern keysPattern = Pattern.compile("\"keys\"\\s*:\\s*\\{\\s*\"n\"\\s*:\\s*(\\d+)\\s*,\\s*\"k\"\\s*:\\s*(\\d+)\\s*\\}");
        Matcher keysMatcher = keysPattern.matcher(json);
        if (keysMatcher.find()) {
            Map<String, Integer> keys = new HashMap<>();
            keys.put("n", Integer.parseInt(keysMatcher.group(1)));
            keys.put("k", Integer.parseInt(keysMatcher.group(2)));
            result.put("keys", keys);
        }
        
        // Parse point entries
        Pattern pointPattern = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\"\\s*,\\s*\"value\"\\s*:\\s*\"([^\"]+)\"\\s*\\}");
        Matcher pointMatcher = pointPattern.matcher(json);
        
        while (pointMatcher.find()) {
            String pointId = pointMatcher.group(1);
            Map<String, String> point = new HashMap<>();
            point.put("base", pointMatcher.group(2));
            point.put("value", pointMatcher.group(3));
            result.put(pointId, point);
        }
        
        return result;
    }
    
    public static void solveTestCase(String jsonInput) {
        try {
            Map<String, Object> jsonObj = parseJSON(jsonInput);
            @SuppressWarnings("unchecked")
            Map<String, Integer> keys = (Map<String, Integer>) jsonObj.get("keys");
            
            int n = keys.get("n");
            int k = keys.get("k");
            
            // Parse points
            List<Point> points = new ArrayList<>();
            
            for (Map.Entry<String, Object> entry : jsonObj.entrySet()) {
                String key = entry.getKey();
                if (!key.equals("keys")) {
                    int x = Integer.parseInt(key);
                    @SuppressWarnings("unchecked")
                    Map<String, String> point = (Map<String, String>) entry.getValue();
                    int base = Integer.parseInt(point.get("base"));
                    String value = point.get("value");
                    
                    BigInteger y = convertToDecimal(value, base);
                    points.add(new Point(x, y));
                }
            }
            
            // Sort points by x coordinate
            points.sort(Comparator.comparing(p -> p.x));
            
            // Find a prime larger than all values
            BigInteger prime = findSuitablePrime(points, k);
            
            // Use first k points for interpolation
            List<Point> selectedPoints = points.subList(0, k);
            
            // Perform Lagrange interpolation modulo prime
            BigInteger secret = lagrangeInterpolationModPrime(selectedPoints, BigInteger.ZERO, prime);
            
            System.out.println(secret);
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    // Find a suitable prime larger than all values
    private static BigInteger findSuitablePrime(List<Point> points, int k) {
        // Find the maximum possible value (secret + coefficients could be larger than individual points)
        BigInteger maxValue = BigInteger.ZERO;
        for (Point p : points) {
            if (p.y.compareTo(maxValue) > 0) {
                maxValue = p.y;
            }
        }
        
        // We need a prime larger than the maximum possible coefficient
        // A safe choice is a prime larger than (k * maxValue)
        BigInteger candidate = maxValue.multiply(BigInteger.valueOf(k * 2L)).nextProbablePrime();
        
        // Make sure it's large enough
        while (candidate.compareTo(maxValue) <= 0) {
            candidate = candidate.nextProbablePrime();
        }
        
        return candidate;
    }
    
    // Convert number from given base to decimal
    public static BigInteger convertToDecimal(String value, int base) {
        try {
            return new BigInteger(value, base);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid value '" + value + "' for base " + base);
        }
    }
    
    // Lagrange interpolation modulo prime
    public static BigInteger lagrangeInterpolationModPrime(List<Point> points, BigInteger x, BigInteger prime) {
        BigInteger result = BigInteger.ZERO;
        int k = points.size();
        
        for (int i = 0; i < k; i++) {
            Point currentPoint = points.get(i);
            BigInteger xi = BigInteger.valueOf(currentPoint.x);
            BigInteger yi = currentPoint.y.mod(prime);
            
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;
            
            for (int j = 0; j < k; j++) {
                if (i != j) {
                    Point otherPoint = points.get(j);
                    BigInteger xj = BigInteger.valueOf(otherPoint.x);
                    
                    // numerator = (x - xj) mod prime
                    BigInteger termNum = x.subtract(xj).mod(prime);
                    numerator = numerator.multiply(termNum).mod(prime);
                    
                    // denominator = (xi - xj) mod prime
                    BigInteger termDen = xi.subtract(xj).mod(prime);
                    denominator = denominator.multiply(termDen).mod(prime);
                }
            }
            
            // term = yi * numerator * denominator^{-1} mod prime
            BigInteger denomInv = denominator.modInverse(prime);
            BigInteger term = yi.multiply(numerator).mod(prime);
            term = term.multiply(denomInv).mod(prime);
            
            result = result.add(term).mod(prime);
        }
        
        return result;
    }
    
    // Helper class to represent a point
    static class Point {
        int x;
        BigInteger y;
        
        Point(int x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
        
        @Override
        public String toString() {
            return "(" + x + ", " + y + ")";
        }
    }
}