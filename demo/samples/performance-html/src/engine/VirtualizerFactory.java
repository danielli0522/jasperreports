package engine;

import net.sf.jasperreports.engine.fill.JRFileVirtualizer;
import net.sf.jasperreports.engine.fill.JRGzipVirtualizer;
import net.sf.jasperreports.engine.util.JRSwapFile;
import net.sf.jasperreports.engine.fill.JRSwapFileVirtualizer;
import net.sf.jasperreports.engine.JRVirtualizer;

import java.io.File;

/**
 * 虚拟化器工厂类
 *
 * 根据配置创建不同类型的虚拟化器
 */
public class VirtualizerFactory {

    /**
     * 虚拟化器类型枚举
     */
    public enum VirtualizerType {
        NONE,   // 无虚拟化
        FILE,   // 文件虚拟化
        SWAP,   // 交换文件虚拟化
        GZIP    // 压缩虚拟化
    }

    // 默认临时目录
    private static final String DEFAULT_TEMP_DIR = "output/tmp";

    /**
     * 创建虚拟化器
     *
     * @param type 虚拟化器类型
     * @return 虚拟化器实例，如果类型为NONE则返回null
     */
    public static JRVirtualizer createVirtualizer(VirtualizerType type) {
        if (type == null || type == VirtualizerType.NONE) {
            return null;
        }

        // 确保临时目录存在
        File tempDir = new File(DEFAULT_TEMP_DIR);
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }

        switch (type) {
            case FILE:
                return createFileVirtualizer();

            case SWAP:
                return createSwapFileVirtualizer();

            case GZIP:
                return createGzipVirtualizer();

            default:
                return null;
        }
    }

    /**
     * 创建文件虚拟化器
     *
     * 特点：每页独立文件
     * 适用场景：中等数据量（10K-50K）
     */
    private static JRFileVirtualizer createFileVirtualizer() {
        // 内存中保留2页
        int maxSize = 2;

        JRFileVirtualizer virtualizer = new JRFileVirtualizer(maxSize, DEFAULT_TEMP_DIR);

        System.out.println("[虚拟化] 创建文件虚拟化器: maxSize=" + maxSize +
                         ", tempDir=" + DEFAULT_TEMP_DIR);

        return virtualizer;
    }

    /**
     * 创建交换文件虚拟化器
     *
     * 特点：共享单一交换文件
     * 适用场景：大数据量（50K-100K）并发场景
     */
    private static JRSwapFileVirtualizer createSwapFileVirtualizer() {
        // 内存中保留3页
        int maxSize = 3;

        // 创建100MB初始交换文件
        int initSize = 100 * 1024 * 1024;  // 100MB
        int blockSize = 1024;               // 1KB

        try {
            File swapFileDir = new File(DEFAULT_TEMP_DIR);
            if (!swapFileDir.exists()) {
                swapFileDir.mkdirs();
            }

            JRSwapFile swapFile = new JRSwapFile(
                DEFAULT_TEMP_DIR,
                initSize,
                blockSize
            );

            JRSwapFileVirtualizer virtualizer = new JRSwapFileVirtualizer(
                maxSize,
                swapFile,
                true  // cleanup on exit
            );

            System.out.println("[虚拟化] 创建交换文件虚拟化器: maxSize=" + maxSize +
                             ", initSize=" + formatMemory(initSize));

            return virtualizer;

        } catch (Exception e) {
            System.err.println("[错误] 创建交换文件虚拟化器失败: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 创建压缩虚拟化器
     *
     * 特点：内存压缩不写文件
     * 适用场景：SSD硬盘或IO受限环境
     */
    private static JRGzipVirtualizer createGzipVirtualizer() {
        // 内存中保留5页
        int maxSize = 5;

        JRGzipVirtualizer virtualizer = new JRGzipVirtualizer(maxSize);

        System.out.println("[虚拟化] 创建压缩虚拟化器: maxSize=" + maxSize);

        return virtualizer;
    }

    /**
     * 清理虚拟化器
     *
     * @param virtualizer 虚拟化器实例
     */
    public static void cleanup(JRVirtualizer virtualizer) {
        if (virtualizer != null) {
            try {
                virtualizer.cleanup();
                System.out.println("[虚拟化] 清理完成");
            } catch (Exception e) {
                System.err.println("[警告] 清理虚拟化器时出错: " + e.getMessage());
            }
        }
    }

    /**
     * 格式化内存大小
     */
    private static String formatMemory(long bytes) {
        double mb = bytes / (1024.0 * 1024.0);
        if (mb < 1024) {
            return String.format("%.1f MB", mb);
        } else {
            return String.format("%.2f GB", mb / 1024.0);
        }
    }

    /**
     * 获取虚拟化器描述
     */
    public static String getDescription(VirtualizerType type) {
        if (type == null) {
            return "无虚拟化";
        }

        switch (type) {
            case NONE:
                return "无虚拟化 - 全部保存在内存中";
            case FILE:
                return "文件虚拟化 - 每页独立文件，内存保留2页";
            case SWAP:
                return "交换文件虚拟化 - 共享交换文件，内存保留3页";
            case GZIP:
                return "压缩虚拟化 - 内存压缩，保留5页";
            default:
                return "未知";
        }
    }
}
