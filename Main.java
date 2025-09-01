import java.io.*;
import java.math.BigInteger;
import java.nio.file.*;
import java.util.*;
import javax.json.*;

public class Main {

    // Read JSON file
    static JsonObject readTestCase(String path) throws Exception {
        try (InputStream is = new FileInputStream(path);
             JsonReader reader = Json.createReader(is)) {
            return reader.readObject();
        }
    }

    // Decode y values from base
    static List<long[]> decodeYValues(JsonObject data) {
        List<long[]> points = new ArrayList<>();
        for (String key : data.keySet()) {
            if (key.equals("keys")) continue;
            JsonObject obj = data.getJsonObject(key);
            int base = Integer.parseInt(obj.getString("base"));
            String val = obj.getString("value");
            BigInteger y = new BigInteger(val, base);
            points.add(new long[]{Long.parseLong(key), y.longValue()});
        }
        return points;
    }

    // Lagrange interpolation constant term (at x=0)
    static double findConstantTerm(List<long[]> points) {
        double constant = 0.0;
        for (int i = 0; i < points.size(); i++) {
            long xi = points.get(i)[0], yi = points.get(i)[1];
            double li = 1.0;
            for (int j = 0; j < points.size(); j++) {
                if (i != j) {
                    long xj = points.get(j)[0];
                    li *= (0.0 - xj) / (double)(xi - xj);
                }
            }
            constant += yi * li;
        }
        return constant;
    }

    public static void main(String[] args) throws Exception {
        JsonObject data = readTestCase("test_case.json");
        JsonObject keys = data.getJsonObject("keys");
        int n = keys.getInt("n");
        int k = keys.getInt("k");
        List<long[]> points = decodeYValues(data);
        double c = findConstantTerm(points);
        System.out.println("n=" + n + " k=" + k);
        System.out.println("Constant term c = " + c);
    }
}
