import java.io.*;
import java.util.*;

/**
 * Comprehensive tests for FastIO manual byte-based parsing routines
 * Tests both functionality and performance improvements over traditional methods
 */
public class FastIOManualParsingTests {
    
    public static void main(String[] args) {
        System.out.println("FastIO Manual Byte-Based Parsing Tests");
        System.out.println("=====================================");
        
        try {
            testBasicIntegerParsing();
            testBasicLongParsing();
            testBasicStringParsing();
            testArrayParsing();
            testEdgeCases();
            verifyConsistency();
            testPerformanceComparison();
            
            System.out.println("\n✓ All tests passed!");
            
        } catch (Exception e) {
            System.err.println("✗ Test failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    private static void testBasicIntegerParsing() throws Exception {
        System.out.println("\n1. Testing Basic Integer Parsing...");
        
        // Test positive integers
        String input = "123 456 789 0 1000000";
        int[] expected = {123, 456, 789, 0, 1000000};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expected.length; i++) {
                int result = io.fastNextInt();
                if (result != expected[i]) {
                    throw new RuntimeException("Expected " + expected[i] + " but got " + result);
                }
            }
        }
        
        // Test negative integers
        input = "-123 -456 -789 -0 -1000000";
        int[] expectedNeg = {-123, -456, -789, 0, -1000000};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedNeg.length; i++) {
                int result = io.fastNextInt();
                if (result != expectedNeg[i]) {
                    throw new RuntimeException("Expected " + expectedNeg[i] + " but got " + result);
                }
            }
        }
        
        // Test mixed positive and negative
        input = "42 -17 0 100 -999";
        int[] expectedMixed = {42, -17, 0, 100, -999};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedMixed.length; i++) {
                int result = io.fastNextInt();
                if (result != expectedMixed[i]) {
                    throw new RuntimeException("Expected " + expectedMixed[i] + " but got " + result);
                }
            }
        }
        
        System.out.println("  ✓ Basic integer parsing works correctly");
    }
    
    private static void testBasicLongParsing() throws Exception {
        System.out.println("\n2. Testing Basic Long Parsing...");
        
        // Test positive longs
        String input = "123456789012345 9223372036854775807 0 1";
        long[] expected = {123456789012345L, 9223372036854775807L, 0L, 1L};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expected.length; i++) {
                long result = io.fastNextLong();
                if (result != expected[i]) {
                    throw new RuntimeException("Expected " + expected[i] + " but got " + result);
                }
            }
        }
        
        // Test negative longs
        input = "-123456789012345 -9223372036854775808 -1";
        long[] expectedNeg = {-123456789012345L, -9223372036854775808L, -1L};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedNeg.length; i++) {
                long result = io.fastNextLong();
                if (result != expectedNeg[i]) {
                    throw new RuntimeException("Expected " + expectedNeg[i] + " but got " + result);
                }
            }
        }
        
        System.out.println("  ✓ Basic long parsing works correctly");
    }
    
    private static void testBasicStringParsing() throws Exception {
        System.out.println("\n3. Testing Basic String Parsing...");
        
        String input = "hello world test123 FastIO competitive_programming";
        String[] expected = {"hello", "world", "test123", "FastIO", "competitive_programming"};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expected.length; i++) {
                String result = io.fastNext();
                if (!result.equals(expected[i])) {
                    throw new RuntimeException("Expected '" + expected[i] + "' but got '" + result + "'");
                }
            }
        }
        
        System.out.println("  ✓ Basic string parsing works correctly");
    }
    
    private static void testArrayParsing() throws Exception {
        System.out.println("\n4. Testing Array Parsing...");
        
        // Test integer arrays
        String input = "1 2 3 4 5";
        int[] expectedInts = {1, 2, 3, 4, 5};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            int[] result = io.fastNextIntArray(expectedInts.length);
            if (!Arrays.equals(result, expectedInts)) {
                throw new RuntimeException("Integer array mismatch");
            }
        }
        
        // Test long arrays
        input = "1000000000000 2000000000000 3000000000000";
        long[] expectedLongs = {1000000000000L, 2000000000000L, 3000000000000L};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            long[] result = io.fastNextLongArray(expectedLongs.length);
            if (!Arrays.equals(result, expectedLongs)) {
                throw new RuntimeException("Long array mismatch");
            }
        }
        
        // Test string arrays
        input = "apple banana cherry";
        String[] expectedStrings = {"apple", "banana", "cherry"};
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            String[] result = io.fastNextStringArray(expectedStrings.length);
            if (!Arrays.equals(result, expectedStrings)) {
                throw new RuntimeException("String array mismatch");
            }
        }
        
        System.out.println("  ✓ Array parsing works correctly");
    }
    
    private static void testEdgeCases() throws Exception {
        System.out.println("\n5. Testing Edge Cases...");
        
        // Test integers with leading plus sign
        String input = "+123 +456";
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            if (io.fastNextInt() != 123) throw new RuntimeException("Plus sign handling failed");
            if (io.fastNextInt() != 456) throw new RuntimeException("Plus sign handling failed");
        }
        
        // Test longs with leading plus sign
        input = "+9223372036854775807";
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            if (io.fastNextLong() != 9223372036854775807L) throw new RuntimeException("Plus sign handling failed for long");
        }
        
        // Test mixed whitespace separators
        input = "1\t2\n3\r\n4   5";
        int[] expected = {1, 2, 3, 4, 5};
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expected.length; i++) {
                int result = io.fastNextInt();
                if (result != expected[i]) {
                    throw new RuntimeException("Whitespace handling failed: expected " + expected[i] + " got " + result);
                }
            }
        }
        
        // Test empty string handling
        input = "word1    word2";  // Multiple spaces
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), new ByteArrayOutputStream())) {
            if (!"word1".equals(io.fastNext())) throw new RuntimeException("String parsing failed");
            if (!"word2".equals(io.fastNext())) throw new RuntimeException("String parsing failed");
        }
        
        System.out.println("  ✓ Edge cases handled correctly");
    }
    
    /**
     * Verifies that fast parsing methods produce the same results as traditional methods
     */
    private static void verifyConsistency() throws Exception {
        System.out.println("\n6. Verifying Consistency with Traditional Methods...");
        
        // Test integer parsing consistency
        String intData = "-123 456 -789 0 2147483647 -2147483648";
        int[] expectedInts = {-123, 456, -789, 0, 2147483647, -2147483648};
        
        // Test with traditional parsing
        int[] traditionalInts = new int[expectedInts.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(intData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedInts.length; i++) {
                traditionalInts[i] = io.nextInt();
            }
        }
        
        // Test with fast parsing
        int[] fastInts = new int[expectedInts.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(intData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedInts.length; i++) {
                fastInts[i] = io.fastNextInt();
            }
        }
        
        // Compare results
        for (int i = 0; i < expectedInts.length; i++) {
            if (traditionalInts[i] != fastInts[i] || traditionalInts[i] != expectedInts[i]) {
                throw new RuntimeException("Integer parsing inconsistency at index " + i + 
                    ": expected=" + expectedInts[i] + 
                    ", traditional=" + traditionalInts[i] + 
                    ", fast=" + fastInts[i]);
            }
        }
        
        // Test long parsing consistency
        String longData = "9223372036854775807 -9223372036854775808 1000000000000";
        long[] expectedLongs = {9223372036854775807L, -9223372036854775808L, 1000000000000L};
        
        // Test with traditional parsing
        long[] traditionalLongs = new long[expectedLongs.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(longData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedLongs.length; i++) {
                traditionalLongs[i] = io.nextLong();
            }
        }
        
        // Test with fast parsing
        long[] fastLongs = new long[expectedLongs.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(longData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedLongs.length; i++) {
                fastLongs[i] = io.fastNextLong();
            }
        }
        
        // Compare results
        for (int i = 0; i < expectedLongs.length; i++) {
            if (traditionalLongs[i] != fastLongs[i] || traditionalLongs[i] != expectedLongs[i]) {
                throw new RuntimeException("Long parsing inconsistency at index " + i + 
                    ": expected=" + expectedLongs[i] + 
                    ", traditional=" + traditionalLongs[i] + 
                    ", fast=" + fastLongs[i]);
            }
        }
        
        // Test string parsing consistency
        String stringData = "hello world test FastIO";
        String[] expectedStrings = {"hello", "world", "test", "FastIO"};
        
        // Test with traditional parsing
        String[] traditionalStrings = new String[expectedStrings.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(stringData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedStrings.length; i++) {
                traditionalStrings[i] = io.next();
            }
        }
        
        // Test with fast parsing
        String[] fastStrings = new String[expectedStrings.length];
        try (FastIO io = new FastIO(new ByteArrayInputStream(stringData.getBytes()), new ByteArrayOutputStream())) {
            for (int i = 0; i < expectedStrings.length; i++) {
                fastStrings[i] = io.fastNext();
            }
        }
        
        // Compare results
        for (int i = 0; i < expectedStrings.length; i++) {
            if (!traditionalStrings[i].equals(fastStrings[i]) || !traditionalStrings[i].equals(expectedStrings[i])) {
                throw new RuntimeException("String parsing inconsistency at index " + i + 
                    ": expected='" + expectedStrings[i] + 
                    "', traditional='" + traditionalStrings[i] + 
                    "', fast='" + fastStrings[i] + "'");
            }
        }
        
        System.out.println("  ✓ All parsing methods produce consistent results");
    }
    
    private static void testPerformanceComparison() throws Exception {
        System.out.println("\n7. Testing Performance Comparison...");
        
        // Generate test data
        int[] testInts = new int[50000];  // Smaller dataset for faster testing
        long[] testLongs = new long[50000];
        Random random = new Random(42); // Fixed seed for reproducible tests
        
        for (int i = 0; i < testInts.length; i++) {
            testInts[i] = random.nextInt(Integer.MAX_VALUE) * (random.nextBoolean() ? 1 : -1);
            testLongs[i] = random.nextLong();
        }
        
        System.out.println("  Comparing integer parsing performance...");
        FastIO.PerformanceTest.compareParsingPerformance(testInts);
        
        System.out.println("  Comparing long parsing performance...");
        FastIO.PerformanceTest.compareLongParsingPerformance(testLongs);
        
        System.out.println("  ✓ Performance comparison completed");
    }
}