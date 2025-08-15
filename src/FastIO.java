import java.io.*;
import java.io.BufferedReader;
import java.nio.*;
import java.nio.channels.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.math.BigInteger;

/**
 * Ultra-optimized FastIO for USACO competitions
 * Features: Async I/O, Variable-size arrays, Mathematical utilities,
 * Memory optimization, Thread safety, Error recovery, Manual parsing, Buffer pooling
 */
public class FastIO implements AutoCloseable {
    // Legacy components for backward compatibility
    private final BufferedReader br;
    private StringTokenizer st;
    private final PrintWriter pw;
    private final ExecutorService executor;
    private volatile CompletableFuture<String> nextLineFuture;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Object lock = new Object();
    private final boolean asyncEnabled;
    
    // NIO components for optimized I/O
    private static final int INPUT_BUFFER_SIZE = 65536;
    private static final int OUTPUT_BUFFER_SIZE = 65536;
    private final ReadableByteChannel inputChannel;
    private final WritableByteChannel outputChannel;
    private final ByteBuffer inputBuffer;
    private final ByteBuffer outputBuffer;
    private boolean inputEOF = false;
    private final boolean useNIO;
    
    // Buffer pooling for reduced garbage collection
    private static final Queue<StringBuilder> stringBuilderPool = new ConcurrentLinkedQueue<>();
    private static final Queue<char[]> charBufferPool = new ConcurrentLinkedQueue<>();
    private static final int MAX_POOL_SIZE = 16;
    private static final int CHAR_BUFFER_SIZE = 8192;
    // USACO-specific constants
    public static final int INF = (int) 1e9;
    public static final long LINF = (long) 1e18;
    public static final double EPS = 1e-9;
    public static final int MOD = 1000000007;
    public static final int MOD2 = 998244353;

    public FastIO() {
        this(System.in, System.out, false, true); // Use NIO by default for best performance
    }

    public FastIO(InputStream in, OutputStream out) {
        this(in, out, false, true); // Use NIO by default for best performance
    }
    
    public FastIO(InputStream in, OutputStream out, boolean enableAsync) {
        this(in, out, enableAsync, !enableAsync); // Use NIO when async is disabled
    }
    
    public FastIO(InputStream in, OutputStream out, boolean enableAsync, boolean useNIO) {
        this.asyncEnabled = enableAsync;
        this.useNIO = useNIO;
        
        if (useNIO) {
            // Initialize NIO components for optimal performance
            this.inputChannel = Channels.newChannel(in);
            this.outputChannel = Channels.newChannel(out);
            this.inputBuffer = ByteBuffer.allocateDirect(INPUT_BUFFER_SIZE);
            this.outputBuffer = ByteBuffer.allocateDirect(OUTPUT_BUFFER_SIZE);
            this.inputBuffer.limit(0); // Start with empty input buffer
            
            // Legacy components set to null when using NIO
            this.br = null;
            this.pw = null;
        } else {
            // Legacy BufferedReader/PrintWriter mode
            this.br = new BufferedReader(new InputStreamReader(in), 524288);
            this.pw = new PrintWriter(new BufferedOutputStream(out, 262144), false);
            
            // NIO components set to null when using legacy mode
            this.inputChannel = null;
            this.outputChannel = null;
            this.inputBuffer = null;
            this.outputBuffer = null;
        }
        
        if (enableAsync && !useNIO) {
            this.executor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "FastIO-Reader");
                t.setDaemon(true);
                t.setPriority(Thread.MAX_PRIORITY);
                return t;
            });
            safePrefetchNextLine();
        } else {
            this.executor = null;
        }
    }

    // Constructor for file-based input/output (useful for testing)
    public FastIO(String inputFile) throws IOException {
        this(new FileInputStream(inputFile), System.out, false, true); // Use NIO for file input
    }

    public FastIO(String inputFile, String outputFile) throws IOException {
        this(new FileInputStream(inputFile), new FileOutputStream(outputFile), false, true);
    }

    private void safePrefetchNextLine() {
        if (closed.get() || !asyncEnabled)
            return;

        synchronized (lock) {
            if (nextLineFuture == null || nextLineFuture.isDone()) {
                nextLineFuture = CompletableFuture.supplyAsync(() -> {
                    if (closed.get())
                        return null;
                    try {
                        // Read multiple lines ahead for better buffering
                        return br.readLine();
                    } catch (IOException e) {
                        if (!closed.get()) {
                            throw new UncheckedIOException("Failed to read line", e);
                        }
                        return null;
                    }
                }, executor);
            }
        }
    }

    // Buffer pooling methods to reduce GC overhead
    private static StringBuilder borrowStringBuilder() {
        StringBuilder sb = stringBuilderPool.poll();
        if (sb == null) {
            sb = new StringBuilder(256);
        } else {
            sb.setLength(0);
        }
        return sb;
    }
    
    private static void returnStringBuilder(StringBuilder sb) {
        if (stringBuilderPool.size() < MAX_POOL_SIZE) {
            stringBuilderPool.offer(sb);
        }
    }
    
    private static char[] borrowCharBuffer() {
        char[] buffer = charBufferPool.poll();
        return buffer != null ? buffer : new char[CHAR_BUFFER_SIZE];
    }
    
    private static void returnCharBuffer(char[] buffer) {
        if (charBufferPool.size() < MAX_POOL_SIZE) {
            charBufferPool.offer(buffer);
        }
    }

    // NIO helper methods for optimized I/O
    private void ensureInput() throws IOException {
        if (inputBuffer.remaining() == 0 && !inputEOF) {
            fillInputBuffer();
        }
    }
    
    private void fillInputBuffer() throws IOException {
        inputBuffer.clear();
        int bytesRead = inputChannel.read(inputBuffer);
        if (bytesRead == -1) {
            inputEOF = true;
            inputBuffer.limit(0);
        } else {
            inputBuffer.flip();
        }
    }
    
    private int readByte() throws IOException {
        ensureInput();
        if (inputBuffer.remaining() == 0) {
            return -1;
        }
        return inputBuffer.get() & 0xFF;
    }
    
    private void skipWhitespace() throws IOException {
        int b;
        while ((b = readByte()) != -1 && (b <= 32)) {
            // Skip whitespace (space, tab, newline, etc.)
        }
        if (b != -1) {
            // Put back the non-whitespace byte
            inputBuffer.position(inputBuffer.position() - 1);
        }
    }

    // Optimized string tokenization to reduce overhead (legacy mode only)
    private void ensureTokenizer() {
        if (useNIO) {
            throw new UnsupportedOperationException("ensureTokenizer should not be called in NIO mode");
        }
        while (st == null || !st.hasMoreElements()) {
            try {
                String line = nextLine();
                if (line == null) {
                    throw new NoSuchElementException("No more input available");
                }
                st = new StringTokenizer(line, " \t\n\r\f", false);
                if (!st.hasMoreTokens()) {
                    // Empty line, continue to next line
                    st = null;
                    continue;
                }
            } catch (UncheckedIOException e) {
                throw new RuntimeException("Failed to read next token", e);
            }
        }
    }

    // Basic input methods - support both NIO and legacy modes
    public String next() {
        if (useNIO) {
            try {
                skipWhitespace();
                StringBuilder sb = new StringBuilder();
                int b;
                while ((b = readByte()) != -1 && b > 32) {
                    sb.append((char) b);
                }
                if (sb.length() == 0) {
                    throw new NoSuchElementException("No more input available");
                }
                return sb.toString();
            } catch (IOException e) {
                throw new UncheckedIOException("Error reading next token", e);
            }
        } else {
            ensureTokenizer();
            return st.nextToken();
        }
    }

    public String nextLine() {
        if (closed.get()) {
            throw new IllegalStateException("FastIO is closed");
        }
        
        if (useNIO) {
            try {
                StringBuilder sb = new StringBuilder();
                int b;
                while ((b = readByte()) != -1) {
                    if (b == '\n') {
                        break;
                    } else if (b != '\r') {
                        sb.append((char) b);
                    }
                }
                return sb.toString();
            } catch (IOException e) {
                throw new UncheckedIOException("Error reading next line", e);
            }
        } else {
            try {
                String result;
                if (!asyncEnabled) {
                    result = br.readLine();
                } else {
                    synchronized (lock) {
                        if (nextLineFuture == null) {
                            result = br.readLine();
                        } else {
                            try {
                                result = nextLineFuture.get(1, TimeUnit.SECONDS);
                            } catch (TimeoutException e) {
                                // Fallback to direct read if async times out
                                result = br.readLine();
                            }
                            safePrefetchNextLine();
                        }
                    }
                }
                return result;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new UncheckedIOException("Read operation interrupted", new IOException(e));
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (cause instanceof UncheckedIOException) {
                    throw (UncheckedIOException) cause;
                }
                throw new UncheckedIOException("Async read failed", new IOException(cause));
            } catch (IOException e) {
                throw new UncheckedIOException("IO error during read", e);
            }
        }
    }

    // Optimized parsing methods - use NIO byte-level parsing when available
    public int nextInt() {
        if (useNIO) {
            try {
                skipWhitespace();
                int result = 0;
                boolean negative = false;
                int b = readByte();
                
                if (b == -1) {
                    throw new NoSuchElementException("No more input available");
                }
                
                if (b == '-') {
                    negative = true;
                    b = readByte();
                }
                
                if (b < '0' || b > '9') {
                    throw new NumberFormatException("Invalid integer format");
                }
                
                do {
                    result = result * 10 + (b - '0');
                    b = readByte();
                } while (b >= '0' && b <= '9');
                
                // Put back the non-digit byte
                if (b != -1) {
                    inputBuffer.position(inputBuffer.position() - 1);
                }
                
                return negative ? -result : result;
            } catch (IOException e) {
                throw new UncheckedIOException("Error reading integer", e);
            }
        } else {
            String token = next();
            return parseIntFast(token);
        }
    }

    public long nextLong() {
        if (useNIO) {
            try {
                skipWhitespace();
                long result = 0;
                boolean negative = false;
                int b = readByte();
                
                if (b == -1) {
                    throw new NoSuchElementException("No more input available");
                }
                
                if (b == '-') {
                    negative = true;
                    b = readByte();
                }
                
                if (b < '0' || b > '9') {
                    throw new NumberFormatException("Invalid long format");
                }
                
                do {
                    result = result * 10 + (b - '0');
                    b = readByte();
                } while (b >= '0' && b <= '9');
                
                // Put back the non-digit byte
                if (b != -1) {
                    inputBuffer.position(inputBuffer.position() - 1);
                }
                
                return negative ? -result : result;
            } catch (IOException e) {
                throw new UncheckedIOException("Error reading long", e);
            }
        } else {
            String token = next();
            return parseLongFast(token);
        }
    }

    // Fast integer parsing - avoids Integer.parseInt overhead
    private static int parseIntFast(String s) {
        if (s == null || s.isEmpty()) {
            throw new NumberFormatException("Cannot parse empty string");
        }
        
        int result = 0;
        boolean negative = false;
        int start = 0;
        
        if (s.charAt(0) == '-') {
            negative = true;
            start = 1;
        } else if (s.charAt(0) == '+') {
            start = 1;
        }
        
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                throw new NumberFormatException("Invalid character in number: " + c);
            }
            result = result * 10 + (c - '0');
        }
        
        return negative ? -result : result;
    }

    // Fast long parsing - avoids Long.parseLong overhead
    private static long parseLongFast(String s) {
        if (s == null || s.isEmpty()) {
            throw new NumberFormatException("Cannot parse empty string");
        }
        
        long result = 0;
        boolean negative = false;
        int start = 0;
        
        if (s.charAt(0) == '-') {
            negative = true;
            start = 1;
        } else if (s.charAt(0) == '+') {
            start = 1;
        }
        
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                throw new NumberFormatException("Invalid character in number: " + c);
            }
            result = result * 10 + (c - '0');
        }
        
        return negative ? -result : result;
    }

    public double nextDouble() {
        return Double.parseDouble(next());
    }

    public BigInteger nextBigInteger() {
        return new BigInteger(next());
    }

    public char nextChar() {
        return next().charAt(0);
    }

    // Enhanced array reading methods - handles variable sizes with optimizations
    public int[] nextIntArray(int n) {
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            arr[i] = nextInt();
        }
        return arr;
    }
    
    // Optimized batch integer reading for better performance
    public int[] nextIntArrayFast(int n) {
        int[] arr = new int[n];
        StringBuilder sb = borrowStringBuilder();
        try {
            for (int i = 0; i < n; i++) {
                String token = next();
                arr[i] = parseIntFast(token);
            }
            return arr;
        } finally {
            returnStringBuilder(sb);
        }
    }

    public long[] nextLongArray(int n) {
        long[] arr = new long[n];
        for (int i = 0; i < n; i++) {
            arr[i] = nextLong();
        }
        return arr;
    }

    public double[] nextDoubleArray(int n) {
        double[] arr = new double[n];
        for (int i = 0; i < n; i++) {
            arr[i] = nextDouble();
        }
        return arr;
    }

    public String[] nextStringArray(int n) {
        String[] arr = new String[n];
        for (int i = 0; i < n; i++) {
            arr[i] = next();
        }
        return arr;
    }

    // Variable-size array reading - reads until end of input or line
    public List<Integer> nextIntList() {
        List<Integer> list = new ArrayList<>();
        String line = nextLine();
        if (line != null && !line.trim().isEmpty()) {
            StringTokenizer tokens = new StringTokenizer(line);
            while (tokens.hasMoreTokens()) {
                list.add(Integer.parseInt(tokens.nextToken()));
            }
        }
        return list;
    }

    public List<Long> nextLongList() {
        List<Long> list = new ArrayList<>();
        String line = nextLine();
        if (line != null && !line.trim().isEmpty()) {
            StringTokenizer tokens = new StringTokenizer(line);
            while (tokens.hasMoreTokens()) {
                list.add(Long.parseLong(tokens.nextToken()));
            }
        }
        return list;
    }

    public List<String> nextStringList() {
        List<String> list = new ArrayList<>();
        String line = nextLine();
        if (line != null && !line.trim().isEmpty()) {
            StringTokenizer tokens = new StringTokenizer(line);
            while (tokens.hasMoreTokens()) {
                list.add(tokens.nextToken());
            }
        }
        return list;
    }

    // USACO-style array reading without requiring dimensions
    // Arrays are separated by newlines, matrices are always last parameter

    /**
     * Reads all remaining integers from current line as an array
     * Perfect for when array size is not predetermined
     */
    public int[] readIntArray() {
        List<Integer> list = nextIntList();
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Reads all remaining longs from current line as an array
     */
    public long[] readLongArray() {
        List<Long> list = nextLongList();
        return list.stream().mapToLong(Long::longValue).toArray();
    }

    /**
     * Reads all remaining doubles from current line as an array
     */
    public double[] readDoubleArray() {
        List<Double> list = new ArrayList<>();
        String line = nextLine();
        if (line != null && !line.trim().isEmpty()) {
            StringTokenizer tokens = new StringTokenizer(line);
            while (tokens.hasMoreTokens()) {
                list.add(Double.parseDouble(tokens.nextToken()));
            }
        }
        return list.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /**
     * Reads all remaining strings from current line as an array
     */
    public String[] readStringArray() {
        List<String> list = nextStringList();
        return list.toArray(new String[0]);
    }

    /**
     * Reads a 2D matrix until end of input (no dimensions required)
     * Perfect for USACO where matrix is always the last parameter
     */
    public int[][] readIntMatrix() {
        List<int[]> rows = new ArrayList<>();

        try {
            while (hasNext()) {
                String line = nextLine();
                if (line == null || line.trim().isEmpty()) {
                    break;
                }

                // Parse the line into integers
                StringTokenizer tokens = new StringTokenizer(line);
                List<Integer> rowData = new ArrayList<>();
                while (tokens.hasMoreTokens()) {
                    rowData.add(Integer.parseInt(tokens.nextToken()));
                }

                if (!rowData.isEmpty()) {
                    int[] row = rowData.stream().mapToInt(Integer::intValue).toArray();
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            // End of input reached or parsing error
        }

        return rows.toArray(new int[0][]);
    }

    /**
     * Reads a 2D matrix of longs until end of input
     */
    public long[][] readLongMatrix() {
        List<long[]> rows = new ArrayList<>();

        try {
            while (hasNext()) {
                String line = nextLine();
                if (line == null || line.trim().isEmpty()) {
                    break;
                }

                StringTokenizer tokens = new StringTokenizer(line);
                List<Long> rowData = new ArrayList<>();
                while (tokens.hasMoreTokens()) {
                    rowData.add(Long.parseLong(tokens.nextToken()));
                }

                if (!rowData.isEmpty()) {
                    long[] row = rowData.stream().mapToLong(Long::longValue).toArray();
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            // End of input reached
        }

        return rows.toArray(new long[0][]);
    }

    /**
     * Reads a character matrix until end of input
     * Each line becomes a row of characters
     */
    public char[][] readCharMatrix() {
        List<char[]> rows = new ArrayList<>();

        try {
            while (hasNext()) {
                String line = nextLine();
                if (line == null) {
                    break;
                }
                rows.add(line.toCharArray());
            }
        } catch (Exception e) {
            // End of input reached
        }

        return rows.toArray(new char[0][]);
    }

    /**
     * Reads a string matrix until end of input
     */
    public String[][] readStringMatrix() {
        List<String[]> rows = new ArrayList<>();

        try {
            while (hasNext()) {
                String line = nextLine();
                if (line == null || line.trim().isEmpty()) {
                    break;
                }

                StringTokenizer tokens = new StringTokenizer(line);
                List<String> rowData = new ArrayList<>();
                while (tokens.hasMoreTokens()) {
                    rowData.add(tokens.nextToken());
                }

                if (!rowData.isEmpty()) {
                    rows.add(rowData.toArray(new String[0]));
                }
            }
        } catch (Exception e) {
            // End of input reached
        }

        return rows.toArray(new String[0][]);
    }

    /**
     * Reads exactly n lines as a matrix (when you know the number of rows)
     */
    public int[][] readIntMatrix(int rows) {
        int[][] matrix = new int[rows][];
        for (int i = 0; i < rows; i++) {
            matrix[i] = readIntArray();
        }
        return matrix;
    }

    /**
     * Reads exactly n lines as a long matrix
     */
    public long[][] readLongMatrix(int rows) {
        long[][] matrix = new long[rows][];
        for (int i = 0; i < rows; i++) {
            matrix[i] = readLongArray();
        }
        return matrix;
    }

    /**
     * Reads exactly n lines as a character matrix
     */
    public char[][] readCharMatrix(int rows) {
        char[][] matrix = new char[rows][];
        for (int i = 0; i < rows; i++) {
            String line = nextLine();
            matrix[i] = line != null ? line.toCharArray() : new char[0];
        }
        return matrix;
    }

    // 2D Array methods
    public int[][] nextInt2DArray(int rows, int cols) {
        int[][] arr = new int[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                arr[i][j] = nextInt();
            }
        }
        return arr;
    }

    public long[][] nextLong2DArray(int rows, int cols) {
        long[][] arr = new long[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                arr[i][j] = nextLong();
            }
        }
        return arr;
    }

    public char[][] nextChar2DArray(int rows, int cols) {
        char[][] arr = new char[rows][cols];
        for (int i = 0; i < rows; i++) {
            String line = nextLine();
            for (int j = 0; j < cols && j < line.length(); j++) {
                arr[i][j] = line.charAt(j);
            }
        }
        return arr;
    }

    // Variable-size 2D arrays (common in USACO)
    public List<List<Integer>> nextInt2DList(int rows) {
        List<List<Integer>> list = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            list.add(nextIntList());
        }
        return list;
    }

    // Graph input helpers
    public List<List<Integer>> readAdjacencyList(int n, int m) {
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            adj.add(new ArrayList<>());
        }
        for (int i = 0; i < m; i++) {
            int u = nextInt();
            int v = nextInt();
            adj.get(u).add(v);
            adj.get(v).add(u);
        }
        return adj;
    }

    public List<List<int[]>> readWeightedAdjacencyList(int n, int m) {
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            adj.add(new ArrayList<>());
        }
        for (int i = 0; i < m; i++) {
            int u = nextInt();
            int v = nextInt();
            int w = nextInt();
            adj.get(u).add(new int[] { v, w });
            adj.get(v).add(new int[] { u, w });
        }
        return adj;
    }

    // Async methods for large inputs
    public CompletableFuture<int[]> nextIntArrayAsync(int n) {
        return CompletableFuture.supplyAsync(() -> nextIntArray(n), executor)
                .orTimeout(0, TimeUnit.SECONDS);
    }

    public CompletableFuture<long[]> nextLongArrayAsync(int n) {
        return CompletableFuture.supplyAsync(() -> nextLongArray(n), executor)
                .orTimeout(0, TimeUnit.SECONDS);
    }

    // п
    public CompletableFuture<int[][]> nextInt2DArrayAsync(int rows, int cols) {
        return CompletableFuture.supplyAsync(() -> nextInt2DArray(rows, cols), executor)
                .orTimeout(0, TimeUnit.SECONDS);
    }

    // Mathematical utility methods
    public static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    public static long gcd(long a, long b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    public static int lcm(int a, int b) {
        return a / gcd(a, b) * b;
    }

    public static long lcm(long a, long b) {
        return a / gcd(a, b) * b;
    }

    public static long modPow(long base, long exp, long mod) {
        long result = 1;
        base %= mod;
        while (exp > 0) {
            if ((exp & 1) == 1) {
                result = (result * base) % mod;
            }
            base = (base * base) % mod;
            exp >>= 1;
        }
        return result;
    }

    public static long modInv(long a, long mod) {
        return modPow(a, mod - 2, mod);
    }

    // Fast integer log base 2 (optimized for competitive programming)
    public static int log2(int x) {
        return 31 - Integer.numberOfLeadingZeros(x);
    }

    public static int log2(long x) {
        return 63 - Long.numberOfLeadingZeros(x);
    }

    // Check if power of 2
    public static boolean isPowerOfTwo(int x) {
        return x > 0 && (x & (x - 1)) == 0;
    }

    public static boolean isPowerOfTwo(long x) {
        return x > 0 && (x & (x - 1)) == 0;
    }

    // NIO output helper methods
    private void ensureOutputSpace(int n) throws IOException {
        if (outputBuffer.remaining() < n) {
            flush();
        }
    }
    
    private void writeByte(byte b) throws IOException {
        ensureOutputSpace(1);
        outputBuffer.put(b);
    }
    
    private void writeBytes(byte[] bytes) throws IOException {
        int offset = 0;
        while (offset < bytes.length) {
            int available = outputBuffer.remaining();
            if (available == 0) {
                flush();
                available = outputBuffer.remaining();
            }
            int toCopy = Math.min(available, bytes.length - offset);
            outputBuffer.put(bytes, offset, toCopy);
            offset += toCopy;
        }
    }
    
    private void writeString(String s) throws IOException {
        writeBytes(s.getBytes());
    }

    // Output methods - support both NIO and legacy modes
    public void print(Object obj) {
        if (!closed.get()) {
            if (useNIO) {
                try {
                    writeString(String.valueOf(obj));
                } catch (IOException e) {
                    throw new UncheckedIOException("Error writing output", e);
                }
            } else {
                pw.print(obj);
            }
        }
    }

    public void println(Object obj) {
        if (!closed.get()) {
            if (useNIO) {
                try {
                    writeString(String.valueOf(obj));
                    writeByte((byte) '\n');
                } catch (IOException e) {
                    throw new UncheckedIOException("Error writing output", e);
                }
            } else {
                pw.println(obj);
            }
        }
    }

    public void println() {
        if (!closed.get()) {
            if (useNIO) {
                try {
                    writeByte((byte) '\n');
                } catch (IOException e) {
                    throw new UncheckedIOException("Error writing output", e);
                }
            } else {
                pw.println();
            }
        }
    }

    public void printf(String format, Object... args) {
        if (!closed.get()) {
            if (useNIO) {
                try {
                    writeString(String.format(format, args));
                } catch (IOException e) {
                    throw new UncheckedIOException("Error writing output", e);
                }
            } else {
                pw.printf(format, args);
            }
        }
    }

    // Array printing methods
    public void printArray(int[] arr) {
        printArray(arr, " ");
    }

    public void printArray(int[] arr, String delimiter) {
        if (closed.get() || arr == null)
            return;
        for (int i = 0; i < arr.length; i++) {
            if (i > 0)
                print(delimiter);
            print(arr[i]);
        }
        println();
    }

    public void printArray(long[] arr) {
        printArray(arr, " ");
    }

    public void printArray(long[] arr, String delimiter) {
        if (closed.get() || arr == null)
            return;
        for (int i = 0; i < arr.length; i++) {
            if (i > 0)
                print(delimiter);
            print(arr[i]);
        }
        println();
    }

    public void print2DArray(int[][] arr) {
        if (closed.get() || arr == null)
            return;
        for (int[] row : arr) {
            printArray(row);
        }
    }

    public void print2DArray(long[][] arr) {
        if (closed.get() || arr == null)
            return;
        for (long[] row : arr) {
            printArray(row);
        }
    }

    public void print2DArray(char[][] arr) {
        if (closed.get() || arr == null)
            return;
        for (char[] row : arr) {
            println(new String(row));
        }
    }

    // List printing methods
    public void printList(List<?> list) {
        printList(list, " ");
    }

    public void printList(List<?> list, String delimiter) {
        if (closed.get() || list == null)
            return;
        for (int i = 0; i < list.size(); i++) {
            if (i > 0)
                print(delimiter);
            print(list.get(i));
        }
        println();
    }

    public void flush() {
        if (!closed.get()) {
            if (useNIO) {
                try {
                    outputBuffer.flip();
                    while (outputBuffer.hasRemaining()) {
                        outputChannel.write(outputBuffer);
                    }
                    outputBuffer.clear();
                } catch (IOException e) {
                    throw new UncheckedIOException("Error flushing output", e);
                }
            } else {
                pw.flush();
            }
        }
    }

    // Check if more input is available (enhanced for matrix reading)
    public boolean hasNext() {
        if (closed.get())
            return false;

        if (useNIO) {
            try {
                ensureInput();
                if (inputEOF && inputBuffer.remaining() == 0) {
                    return false;
                }
                // Look for non-whitespace characters
                int currentPos = inputBuffer.position();
                boolean foundNonWhitespace = false;
                
                while (inputBuffer.remaining() > 0 || !inputEOF) {
                    if (inputBuffer.remaining() == 0) {
                        fillInputBuffer();
                        if (inputEOF && inputBuffer.remaining() == 0) {
                            break;
                        }
                    }
                    
                    int b = inputBuffer.get() & 0xFF;
                    if (b > 32) { // Found non-whitespace
                        foundNonWhitespace = true;
                        break;
                    }
                }
                
                // Reset position to where we started
                inputBuffer.position(currentPos);
                return foundNonWhitespace;
            } catch (IOException e) {
                return false;
            }
        } else {
            try {
                synchronized (lock) {
                    // Check if we have a tokenizer with more tokens
                    if (st != null && st.hasMoreTokens()) {
                        return true;
                    }

                    // Check if BufferedReader has more data
                    if (br.ready()) {
                        return true;
                    }

                    // Check if async future has data
                    if (nextLineFuture != null && !nextLineFuture.isDone()) {
                        return true;
                    }

                    // Try to peek ahead by attempting to read a line
                    try {
                        br.mark(1024); // Mark current position
                        String peekLine = br.readLine();
                        if (peekLine != null) {
                            br.reset(); // Reset to marked position
                            return true;
                        }
                    } catch (IOException e) {
                        // If mark/reset fails, fall back to basic check
                        try {
                            br.reset(); // Try to reset anyway
                        } catch (IOException ignored) {
                        }
                    }

                    return false;
                }
            } catch (IOException e) {
                System.out.println(e);
                return false;
            }
        }
    }

    // Debug methods for competitive programming
    public void debug(Object... objects) {
        if (!closed.get()) {
            print("DEBUG: ");
            for (int i = 0; i < objects.length; i++) {
                if (i > 0)
                    print(", ");
                print(objects[i]);
            }
            println();
            flush();
        }
    }

    public void debugArray(int[] arr) {
        debug("Array: " + Arrays.toString(arr));
    }

    public void debugArray(long[] arr) {
        debug("Array: " + Arrays.toString(arr));
    }

    public void debug2DArray(int[][] arr) {
        if (!closed.get()) {
            println("DEBUG 2D Array:");
            print2DArray(arr);
            flush();
        }
    }

    // Proper resource cleanup
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            try {
                if (asyncEnabled) {
                    synchronized (lock) {
                        if (nextLineFuture != null && !nextLineFuture.isDone()) {
                            nextLineFuture.cancel(true);
                        }
                    }

                    if (executor != null) {
                        executor.shutdown();
                        try {
                            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                                executor.shutdownNow();
                                if (!executor.awaitTermination(1, TimeUnit.SECONDS)) {
                                    System.err.println("FastIO executor did not terminate cleanly");
                                }
                            }
                        } catch (InterruptedException e) {
                            executor.shutdownNow();
                            Thread.currentThread().interrupt();
                        }
                    }
                }

                try {
                    if (useNIO) {
                        flush(); // Ensure all output is written
                        try {
                            inputChannel.close();
                        } catch (IOException e) {
                            System.err.println("Error closing input channel: " + e.getMessage());
                        }
                        try {
                            outputChannel.close();
                        } catch (IOException e) {
                            System.err.println("Error closing output channel: " + e.getMessage());
                        }
                    } else {
                        try {
                            br.close();
                        } catch (IOException e) {
                            System.err.println("Error closing BufferedReader: " + e.getMessage());
                        }
                        pw.close();
                    }
                } catch (Exception e) {
                    System.err.println("Error during FastIO cleanup: " + e.getMessage());
                }

            } catch (Exception e) {
                System.err.println("Error during FastIO cleanup: " + e.getMessage());
            }
        }
    }
}
