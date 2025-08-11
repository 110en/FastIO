import java.io.*;
import java.util.*;

/**
 * Example demonstrating FastIO manual byte-based parsing performance improvements
 * 
 * This example shows how to use the new fast parsing methods and compares
 * their performance against traditional parsing methods.
 */
public class ManualParsingDemo {
    
    public static void main(String[] args) {
        System.out.println("FastIO Manual Byte-Based Parsing Demo");
        System.out.println("====================================");
        
        // Demo 1: Basic usage of fast parsing methods
        demonstrateBasicUsage();
        
        // Demo 2: Performance comparison
        demonstratePerformanceImprovement();
        
        // Demo 3: Real-world competitive programming example
        demonstrateCompetitiveProgrammingUsage();
    }
    
    /**
     * Demonstrates basic usage of fast parsing methods
     */
    private static void demonstrateBasicUsage() {
        System.out.println("\n1. Basic Usage Demo");
        System.out.println("-------------------");
        
        // Create sample input
        String input = "5\n1 2 3 4 5\n123456789012345\nhello world test";
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), 
                                   new ByteArrayOutputStream())) {
            
            // Read array size using fast integer parsing
            int n = io.fastNextInt();
            System.out.println("Array size: " + n);
            
            // Read integer array using fast parsing
            int[] arr = io.fastNextIntArray(n);
            System.out.println("Integer array: " + Arrays.toString(arr));
            
            // Read a large long value
            long largeValue = io.fastNextLong();
            System.out.println("Large value: " + largeValue);
            
            // Read strings
            String[] words = io.fastNextStringArray(3);
            System.out.println("Words: " + Arrays.toString(words));
            
        } catch (Exception e) {
            System.err.println("Error in basic usage demo: " + e.getMessage());
        }
    }
    
    /**
     * Demonstrates performance improvements with different dataset sizes
     */
    private static void demonstratePerformanceImprovement() {
        System.out.println("\n2. Performance Improvement Demo");
        System.out.println("-------------------------------");
        
        // Test with different dataset sizes
        int[] sizes = {1000, 10000, 50000};
        
        for (int size : sizes) {
            System.out.println("\nTesting with " + size + " integers:");
            
            // Generate test data
            int[] testData = generateRandomInts(size);
            
            // Test traditional parsing
            long traditionalTime = measureTraditionalIntParsing(testData);
            
            // Test fast parsing
            long fastTime = measureFastIntParsing(testData);
            
            // Calculate and display results
            double speedup = (double) traditionalTime / fastTime;
            System.out.printf("  Traditional: %d ms\n", traditionalTime / 1_000_000);
            System.out.printf("  Fast:        %d ms\n", fastTime / 1_000_000);
            System.out.printf("  Speedup:     %.2fx\n", speedup);
        }
        
        // Test long parsing
        System.out.println("\nTesting long parsing performance:");
        long[] longTestData = generateRandomLongs(10000);
        FastIO.PerformanceTest.compareLongParsingPerformance(longTestData);
    }
    
    /**
     * Demonstrates usage in a competitive programming context
     */
    private static void demonstrateCompetitiveProgrammingUsage() {
        System.out.println("\n3. Competitive Programming Usage Demo");
        System.out.println("------------------------------------");
        
        // Simulate a competitive programming problem:
        // Given N integers, find the sum of all positive numbers
        String problemInput = "10\n-5 3 -2 8 0 -1 4 7 -3 6";
        
        System.out.println("Problem: Find sum of positive numbers");
        System.out.println("Input: " + problemInput.replace("\n", " "));
        
        try (FastIO io = new FastIO(new ByteArrayInputStream(problemInput.getBytes()), 
                                   new ByteArrayOutputStream())) {
            
            // Read input using fast parsing
            int n = io.fastNextInt();
            int[] numbers = io.fastNextIntArray(n);
            
            // Solve the problem
            long positiveSum = 0;
            for (int num : numbers) {
                if (num > 0) {
                    positiveSum += num;
                }
            }
            
            System.out.println("Sum of positive numbers: " + positiveSum);
            
        } catch (Exception e) {
            System.err.println("Error in competitive programming demo: " + e.getMessage());
        }
    }
    
    /**
     * Generates an array of random integers for testing
     */
    private static int[] generateRandomInts(int size) {
        Random random = new Random(42); // Fixed seed for consistency
        int[] data = new int[size];
        for (int i = 0; i < size; i++) {
            data[i] = random.nextInt(Integer.MAX_VALUE) * (random.nextBoolean() ? 1 : -1);
        }
        return data;
    }
    
    /**
     * Generates an array of random longs for testing
     */
    private static long[] generateRandomLongs(int size) {
        Random random = new Random(42); // Fixed seed for consistency
        long[] data = new long[size];
        for (int i = 0; i < size; i++) {
            data[i] = random.nextLong();
        }
        return data;
    }
    
    /**
     * Measures time for traditional integer parsing
     */
    private static long measureTraditionalIntParsing(int[] testData) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < testData.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(testData[i]);
        }
        String input = sb.toString();
        
        long startTime = System.nanoTime();
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), 
                                   new ByteArrayOutputStream())) {
            int[] result = io.nextIntArray(testData.length);
        } catch (Exception e) {
            System.err.println("Error in traditional parsing: " + e.getMessage());
        }
        return System.nanoTime() - startTime;
    }
    
    /**
     * Measures time for fast integer parsing
     */
    private static long measureFastIntParsing(int[] testData) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < testData.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(testData[i]);
        }
        String input = sb.toString();
        
        long startTime = System.nanoTime();
        try (FastIO io = new FastIO(new ByteArrayInputStream(input.getBytes()), 
                                   new ByteArrayOutputStream())) {
            int[] result = io.fastNextIntArray(testData.length);
        } catch (Exception e) {
            System.err.println("Error in fast parsing: " + e.getMessage());
        }
        return System.nanoTime() - startTime;
    }
}