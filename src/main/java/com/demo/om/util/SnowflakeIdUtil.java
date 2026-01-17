package com.demo.om.util;

/**
 * 雪花算法ID生成器
 */
public class SnowflakeIdUtil {

    // 起始时间戳 (2024-01-01 00:00:00)
    private static final long START_TIMESTAMP = 1704067200000L;

    // 机器ID位数
    private static final long WORKER_ID_BITS = 5L;
    // 数据中心ID位数
    private static final long DATA_CENTER_ID_BITS = 5L;
    // 序列号位数
    private static final long SEQUENCE_BITS = 12L;

    // 最大机器ID
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    // 最大数据中心ID
    private static final long MAX_DATA_CENTER_ID = ~(-1L << DATA_CENTER_ID_BITS);

    // 各部分左移位数
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long DATA_CENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATA_CENTER_ID_BITS;

    // 序列号掩码
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    private final long workerId;
    private final long dataCenterId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    /**
     * 构造函数
     * @param workerId 机器ID (0-31)
     * @param dataCenterId 数据中心ID (0-31)
     */
    public SnowflakeIdUtil(long workerId, long dataCenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException("Worker ID must be between 0 and " + MAX_WORKER_ID);
        }
        if (dataCenterId > MAX_DATA_CENTER_ID || dataCenterId < 0) {
            throw new IllegalArgumentException("Data Center ID must be between 0 and " + MAX_DATA_CENTER_ID);
        }
        this.workerId = workerId;
        this.dataCenterId = dataCenterId;
    }

    /**
     * 生成下一个ID
     *
     * 为什么需要 synchronized：
     * 1. sequence 和 lastTimestamp 是共享可变状态，多线程并发访问会导致竞态条件
     * 2. 保证原子性：sequence++ 必须是原子操作，否则会丢失更新
     * 3. 保证可见性：线程A修改的值必须对线程B可见
     * 4. 保证有序性：防止指令重排序导致逻辑错误
     *
     * 不加锁的后果：
     * - 多个线程可能读到相同的 sequence，生成重复ID
     * - 线程A的更新可能被线程B覆盖（Lost Update）
     * - 时钟回拨检查可能失效
     *
     * 性能说明：
     * - synchronized 虽然有性能开销，但雪花算法本身非常快（微秒级）
     * - 使用单例模式，所有线程共享一个实例，锁竞争可控
     * - 实际生产环境中，ID生成的性能瓶颈通常不在这里
     *
     * @return 雪花算法生成的唯一ID
     */
    public synchronized long nextId() {
        long currentTimestamp = System.currentTimeMillis();

        // 时钟回拨检查
        if (currentTimestamp < lastTimestamp) {
            throw new RuntimeException("Clock moved backwards. Refusing to generate ID for "
                    + (lastTimestamp - currentTimestamp) + " milliseconds");
        }

        // 同一毫秒内，序列号递增
        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            // 序列号溢出，等待下一毫秒
            if (sequence == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            // 不同毫秒，序列号重置
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        // 组装ID
        return ((currentTimestamp - START_TIMESTAMP) << TIMESTAMP_SHIFT)
                | (dataCenterId << DATA_CENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 等待下一毫秒
     */
    private long waitNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }

    /**
     * 静态内部类实现单例（线程安全且懒加载）
     * 利用类加载机制保证线程安全，只有在首次调用时才会加载
     *
     * WorkerId 和 DataCenterId 的获取策略（按优先级）：
     * 1. 系统属性：-Dsnowflake.workerId=1 -Dsnowflake.dataCenterId=1
     * 2. 环境变量：SNOWFLAKE_WORKER_ID, SNOWFLAKE_DATA_CENTER_ID
     * 3. 自动生成：基于本机IP地址或MAC地址的哈希值
     * 4. 默认值：workerId=1, dataCenterId=1（仅用于单机开发环境）
     */
    private static class SingletonHolder {
        private static final SnowflakeIdUtil INSTANCE = createInstance();

        private static SnowflakeIdUtil createInstance() {
            long workerId = getWorkerId();
            long dataCenterId = getDataCenterId();

            System.out.println("[SnowflakeIdGenerator] 初始化成功 - WorkerId: " + workerId + ", DataCenterId: " + dataCenterId);

            return new SnowflakeIdUtil(workerId, dataCenterId);
        }

        /**
         * 获取 WorkerId
         * 优先级：系统属性 > 环境变量 > 自动生成 > 默认值
         */
        private static long getWorkerId() {
            // 1. 从系统属性获取（-Dsnowflake.workerId=1）
            String workerIdStr = System.getProperty("snowflake.workerId");
            if (workerIdStr != null && !workerIdStr.isEmpty()) {
                try {
                    long workerId = Long.parseLong(workerIdStr);
                    if (workerId >= 0 && workerId <= MAX_WORKER_ID) {
                        return workerId;
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            // 2. 从环境变量获取
            String workerIdEnv = System.getenv("SNOWFLAKE_WORKER_ID");
            if (workerIdEnv != null && !workerIdEnv.isEmpty()) {
                try {
                    long workerId = Long.parseLong(workerIdEnv);
                    if (workerId >= 0 && workerId <= MAX_WORKER_ID) {
                        return workerId;
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            // 3. 自动生成：基于本机标识（IP或MAC地址）
            try {
                return generateWorkerIdFromHost();
            } catch (Exception e) {
                System.err.println("[SnowflakeIdGenerator] 自动生成 WorkerId 失败: " + e.getMessage());
            }

            // 4. 默认值（仅适用于开发环境）
            System.out.println("[SnowflakeIdGenerator] 使用默认 WorkerId=1（建议生产环境配置）");
            return 1L;
        }

        /**
         * 获取 DataCenterId
         * 优先级：系统属性 > 环境变量 > 自动生成 > 默认值
         */
        private static long getDataCenterId() {
            // 1. 从系统属性获取（-Dsnowflake.dataCenterId=1）
            String dataCenterIdStr = System.getProperty("snowflake.dataCenterId");
            if (dataCenterIdStr != null && !dataCenterIdStr.isEmpty()) {
                try {
                    long dataCenterId = Long.parseLong(dataCenterIdStr);
                    if (dataCenterId >= 0 && dataCenterId <= MAX_DATA_CENTER_ID) {
                        return dataCenterId;
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            // 2. 从环境变量获取
            String dataCenterIdEnv = System.getenv("SNOWFLAKE_DATA_CENTER_ID");
            if (dataCenterIdEnv != null && !dataCenterIdEnv.isEmpty()) {
                try {
                    long dataCenterId = Long.parseLong(dataCenterIdEnv);
                    if (dataCenterId >= 0 && dataCenterId <= MAX_DATA_CENTER_ID) {
                        return dataCenterId;
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            // 3. 自动生成：基于本机标识
            try {
                return generateDataCenterIdFromHost();
            } catch (Exception e) {
                System.err.println("[SnowflakeIdGenerator] 自动生成 DataCenterId 失败: " + e.getMessage());
            }

            // 4. 默认值（仅适用于开发环境）
            System.out.println("[SnowflakeIdGenerator] 使用默认 DataCenterId=1（建议生产环境配置）");
            return 1L;
        }

        /**
         * 基于本机网络信息自动生成 WorkerId
         * 使用 IP 地址的哈希值
         */
        private static long generateWorkerIdFromHost() {
            try {
                java.net.InetAddress ip = java.net.InetAddress.getLocalHost();
                byte[] ipBytes = ip.getAddress();
                // 使用 IP 地址的后两个字节生成 WorkerId
                long workerId = ((ipBytes[ipBytes.length - 2] & 0xFF) << 8) | (ipBytes[ipBytes.length - 1] & 0xFF);
                return workerId & MAX_WORKER_ID; // 确保在有效范围内
            } catch (Exception e) {
                throw new RuntimeException("无法获取本机IP地址", e);
            }
        }

        /**
         * 基于本机网络信息自动生成 DataCenterId
         * 使用 MAC 地址的哈希值
         */
        private static long generateDataCenterIdFromHost() {
            try {
                java.net.InetAddress ip = java.net.InetAddress.getLocalHost();
                java.net.NetworkInterface network = java.net.NetworkInterface.getByInetAddress(ip);

                if (network != null) {
                    byte[] mac = network.getHardwareAddress();
                    if (mac != null) {
                        // 使用 MAC 地址的后两个字节生成 DataCenterId
                        long dataCenterId = ((mac[mac.length - 2] & 0xFF) << 8) | (mac[mac.length - 1] & 0xFF);
                        return dataCenterId & MAX_DATA_CENTER_ID; // 确保在有效范围内
                    }
                }

                // 如果无法获取 MAC 地址，使用 hostname 的哈希值
                String hostname = ip.getHostName();
                return Math.abs(hostname.hashCode()) & MAX_DATA_CENTER_ID;
            } catch (Exception e) {
                throw new RuntimeException("无法生成 DataCenterId", e);
            }
        }
    }

    /**
     * 获取单例实例
     */
    public static SnowflakeIdUtil getInstance() {
        return SingletonHolder.INSTANCE;
    }

    /**
     * 生成ID的静态方法
     */
    public static long generateId() {
        return getInstance().nextId();
    }
}