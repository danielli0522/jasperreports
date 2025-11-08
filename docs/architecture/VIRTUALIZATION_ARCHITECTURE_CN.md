# JasperReports 磁盘虚拟化技术深度分析

## 一、技术概述

JasperReports 磁盘虚拟化技术是一套完整的内存管理解决方案，旨在解决大报表生成过程中的内存溢出问题。通过将报表页面和元素数据序列化到磁盘，系统可以处理任意大小的报表，而不受 JVM 堆内存限制。

### 1.1 核心设计理念

- **透明虚拟化**：对使用者透明，无需修改报表模板
- **LRU 缓存策略**：最近最少使用算法，智能淘汰不活跃对象
- **多级存储**：内存缓存 → 磁盘缓存 → 垃圾回收
- **高效序列化**：优化的序列化机制，支持多种数据类型
- **线程安全**：完整的锁机制，支持并发访问

### 1.2 适用场景

- 大数据量报表（数万至百万条记录）
- 复杂报表（包含大量图表、图片）
- 内存受限环境
- 长时间运行的报表服务器

---

## 二、核心架构设计

### 2.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────────┐
│                        应用层 (Application Layer)                     │
│  ┌──────────────┐     ┌──────────────┐     ┌──────────────┐        │
│  │ Report Fill  │────▶│ JasperPrint  │────▶│   Exporter   │        │
│  └──────────────┘     └──────────────┘     └──────────────┘        │
└─────────────────────────────────────────────────────────────────────┘
                                ▲
                                │ 参数传递
                                │ REPORT_VIRTUALIZER
                                ▼
┌─────────────────────────────────────────────────────────────────────┐
│                      虚拟化管理层 (Virtualization Layer)               │
│                                                                       │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    JRVirtualizationContext                    │  │
│  │  • 虚拟化上下文管理                                              │  │
│  │  • 缓存 Renderer 和 Template                                  │  │
│  │  • 管理子上下文 (SubContexts)                                   │  │
│  │  • 锁管理 (ReentrantLock)                                      │  │
│  └──────────────────────────────────────────────────────────────┘  │
│                                ▲                                     │
│                                │                                     │
│  ┌────────────────────────────┴─────────────────────────────────┐  │
│  │                       JRVirtualizer                           │  │
│  │  ┌────────────────────────────────────────────────────────┐  │  │
│  │  │          JRAbstractLRUVirtualizer (抽象基类)            │  │  │
│  │  │  • LRU 缓存 (pagedIn Cache)                            │  │  │
│  │  │  • 虚拟化池 (pagedOut Map)                              │  │  │
│  │  │  • 淘汰算法 (evict/pageOut/pageIn)                      │  │  │
│  │  └────────────────────────────────────────────────────────┘  │  │
│  │                         ▲         ▲         ▲                 │  │
│  │                         │         │         │                 │  │
│  │    ┌────────────────────┼─────────┼─────────┼────────┐       │  │
│  │    │                    │         │         │        │       │  │
│  │  ┌─▼──────────┐  ┌──────▼──┐  ┌──▼────────┐  ┌─────▼────┐  │  │
│  │  │  JRFile    │  │ JRSwap  │  │  JRGzip   │  │  Store   │  │  │
│  │  │Virtualizer │  │  File   │  │Virtualizer│  │Virtualizer│  │  │
│  │  └────────────┘  │Virtualizer  └───────────┘  └──────────┘  │  │
│  │                  └─────────┘                                 │  │
│  └───────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
                                ▲
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────────┐
│                      虚拟化对象层 (Virtualizable Objects)              │
│                                                                       │
│  ┌──────────────────────┐         ┌───────────────────────────┐    │
│  │  JRVirtualPrintPage  │◀────────│  VirtualizableElementList │    │
│  │  • 虚拟化页面         │         │  • 元素列表                 │    │
│  │  implements          │         │  • 块管理                   │    │
│  │  JRVirtualizable     │         └───────────────────────────┘    │
│  └──────────────────────┘                      ▲                    │
│                                                 │                    │
│                              ┌──────────────────┴──────────────┐    │
│                              │                                  │    │
│                        ┌─────▼──────┐              ┌───────────▼──┐ │
│                        │ Elements   │              │ Elements     │ │
│                        │   Block    │              │  BlockList   │ │
│                        │ (单个块)    │              │ (多个块)      │ │
│                        └────────────┘              └──────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
                                ▲
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────────┐
│                      存储层 (Storage Layer)                          │
│                                                                       │
│  ┌──────────────────┐       ┌────────────────────────────────┐     │
│  │  JRSwapFile      │       │   VirtualizationSerializer     │     │
│  │  • 块分配         │       │   • 优化的序列化                │     │
│  │  • RandomAccessFile│      │   • 类型序列化器               │     │
│  │  • LongQueue     │       │   • 引用池                     │     │
│  └──────────────────┘       └────────────────────────────────┘     │
│                                                                       │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │               文件系统 (File System)                          │   │
│  │  • virt{UID} (文件虚拟化器)                                    │   │
│  │  • swap_{hashCode}_{timestamp} (交换文件虚拟化器)             │   │
│  └─────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

### 2.2 核心接口关系图

```
┌────────────────────┐
│   JRVirtualizer    │ (接口)
├────────────────────┤
│ + registerObject() │
│ + deregisterObject()│
│ + touch()          │
│ + requestData()    │
│ + clearData()      │
│ + virtualizeData() │
│ + cleanup()        │
└────────────────────┘
         ▲
         │ implements
         │
┌────────┴────────────────────┐
│ JRAbstractLRUVirtualizer    │ (抽象类)
├─────────────────────────────┤
│ # pagedIn: Cache            │ ◄────┐
│ # pagedOut: ReferenceMap    │      │ 管理
│ # serializer                │      │
│ # lastObjectRef             │      │
├─────────────────────────────┤      │
│ + evict()                   │      │
│ # pageOut()  [abstract]     │      │
│ # pageIn()   [abstract]     │      │
│ # dispose()  [abstract]     │      │
└─────────────────────────────┘      │
         ▲                            │
         │ extends                    │
         │                            │
    ┌────┴────┬─────────────┬────────┴──────┐
    │         │             │                │
┌───▼────┐ ┌──▼───────┐ ┌──▼────────┐ ┌────▼──────┐
│JRFile  │ │JRSwapFile│ │JRGzip     │ │Store      │
│Virtual │ │Virtual   │ │Virtualizer│ │Virtualizer│
│izer    │ │izer      │ └───────────┘ └───────────┘
└────────┘ └──────────┘


┌────────────────────┐
│  JRVirtualizable   │ (接口)
├────────────────────┤
│ + getUID()         │
│ + ensureVirtData() │
│ + getVirtualData() │
│ + setVirtualData() │
│ + removeVirtData() │
│ + beforeExternal() │
│ + afterExternal()  │
│ + afterInternal()  │
│ + getContext()     │
└────────────────────┘
         ▲
         │ implements
         │
┌────────┴───────────────────┐
│   JRVirtualPrintPage       │
├────────────────────────────┤
│ - elements: Virtualizable  │
│             ElementList    │
├────────────────────────────┤
│ + getElements()            │
│ + addElement()             │
│ + dispose()                │
└────────────────────────────┘
         │
         │ contains
         ▼
┌────────────────────────────┐
│ VirtualizableElementList   │
├────────────────────────────┤
│ - store: ElementStore      │◄──────┐
│ - virtualizationContext    │       │
├────────────────────────────┤       │
│ + add()                    │       │
│ + get()                    │       │
│ + createBlockList()        │       │
└────────────────────────────┘       │
         │                            │
         │ uses                       │
         ▼                            │
┌────────────────────────────┐       │
│     ElementStore           │◄──────┘
├────────────────────────────┤  (接口)
│ + add()                    │
│ + get()                    │
│ + size()                   │
└────────────────────────────┘
         ▲
         │ implements
    ┌────┴─────────────┐
    │                  │
┌───▼──────────┐  ┌───▼───────────┐
│ ElementsBlock│  │ElementsBlockList
│ (单个块)      │  │ (块列表)       │
└──────────────┘  └────────────────┘
```

---

## 三、核心组件详解

### 3.1 JRVirtualizer 接口

**职责**：定义虚拟化器的核心操作契约

**关键方法**：

| 方法 | 说明 | 调用时机 |
|------|------|----------|
| `registerObject()` | 注册可虚拟化对象 | 对象创建时 |
| `deregisterObject()` | 注销对象 | 对象不再使用时 |
| `touch()` | 标记对象为最近使用 | 对象访问时 |
| `requestData()` | 请求加载虚拟化数据 | 对象需要数据时 |
| `clearData()` | 清除虚拟化数据 | 不再需要数据时 |
| `virtualizeData()` | 将对象数据虚拟化 | 内存不足时 |
| `cleanup()` | 清理资源 | 虚拟化器销毁时 |

**源码位置**：[JRVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/JRVirtualizer.java)

### 3.2 JRAbstractLRUVirtualizer 抽象基类

**职责**：实现 LRU 缓存策略和虚拟化生命周期管理

**核心数据结构**：

```java
// 内存中的缓存（LRU 顺序）
protected final Cache pagedIn;
// maxSize: 最大缓存对象数
// LinkedHashMap: 保持访问顺序
// WeakReference: 允许 GC 回收

// 已虚拟化的对象映射
protected final ReferenceMap<String, Object> pagedOut;
// key: 对象 UID
// value: 弱引用到对象

// 最后访问的对象优化
protected volatile WeakReference<JRVirtualizable> lastObjectRef;
protected ReferenceMap<JRVirtualizationContext, Object> lastObjectMap;
```

**LRU 缓存实现**：

```java
protected class Cache {
    private final int maxSize;  // 最大缓存大小
    private final ReferenceQueue<JRVirtualizable> refQueue;  // 引用队列
    private final LinkedHashMap<String, CacheReference> map;  // LRU 映射

    // 获取淘汰候选
    public List<JRVirtualizable> evictionCandidates() {
        if (map.size() <= maxSize) return emptyList();

        int candidateCount = map.size() - maxSize;
        List<JRVirtualizable> candidates = new ArrayList<>();

        // 按 LRU 顺序遍历
        Iterator<Entry<String, CacheReference>> mapIterator = map.entrySet().iterator();
        while (candidates.size() < candidateCount && mapIterator.hasNext()) {
            Entry<String, CacheReference> entry = mapIterator.next();
            JRVirtualizable value = getMapValue(entry.getValue());

            if (value != null && isEvictable(value)) {
                candidates.add(value);
            }
        }
        return candidates;
    }
}
```

**淘汰流程**：

```java
protected void evict() {
    // 1. 获取淘汰候选列表
    List<JRVirtualizable> candidates;
    synchronized (this) {
        candidates = pagedIn.evictionCandidates();
    }

    // 2. 逐个处理候选对象
    for (JRVirtualizable o : candidates) {
        String uid = o.getUID();

        // 3. 尝试锁定对象上下文
        if (o.getContext().tryLock()) {
            try {
                boolean evictable;
                synchronized (this) {
                    // 4. 再次检查是否可淘汰（双重检查）
                    evictable = pagedIn.contains(uid) && isEvictable(o);
                    if (evictable) {
                        pagedIn.remove(uid);
                    }
                }

                // 5. 执行虚拟化
                if (evictable && !o.getContext().isDisposed()) {
                    virtualizeData(o);
                }
            } finally {
                o.getContext().unlock();
            }
        }
    }
}
```

**源码位置**：[JRAbstractLRUVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRAbstractLRUVirtualizer.java:1-753)

### 3.3 JRFileVirtualizer 文件虚拟化器

**特点**：
- 每个虚拟化对象对应一个独立文件
- 文件名格式：`virt{UID}`
- 适合少量大对象的场景

**核心实现**：

```java
@Override
protected void pageOut(JRVirtualizable o) throws IOException {
    // 1. 生成文件名
    String filename = makeFilename(o);  // "virt" + o.getUID()
    File file = new File(directory, filename);

    // 2. 创建文件
    if (file.createNewFile()) {
        boolean deleteOnExit = JRPropertiesUtil.getInstance(jasperReportsContext)
            .getBooleanProperty(PROPERTY_TEMP_FILES_SET_DELETE_ON_EXIT);
        if (deleteOnExit) {
            file.deleteOnExit();
        }

        // 3. 序列化写入
        try (BufferedOutputStream bufferedOut =
                new BufferedOutputStream(new FileOutputStream(file))) {
            writeData(o, bufferedOut);
        }
    } else if (!isReadOnly(o)) {
        throw new IllegalStateException("文件已存在: " + filename);
    }
}

@Override
protected void pageIn(JRVirtualizable o) throws IOException {
    // 1. 定位文件
    String filename = makeFilename(o);
    File file = new File(directory, filename);

    // 2. 反序列化读取
    try (BufferedInputStream bufferedIn =
            new BufferedInputStream(new FileInputStream(file))) {
        readData(o, bufferedIn);
    }

    // 3. 删除文件（非只读模式）
    if (!isReadOnly(o)) {
        file.delete();
    }
}
```

**源码位置**：[JRFileVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRFileVirtualizer.java:1-203)

### 3.4 JRSwapFileVirtualizer 交换文件虚拟化器

**特点**：
- 所有对象共享单个交换文件
- 使用固定大小的块分配策略
- 支持数据压缩
- 适合大量小对象的场景

**JRSwapFile 核心机制**：

```java
public class JRSwapFile {
    private final int blockSize;          // 块大小（字节）
    private final int minGrowCount;       // 最小增长块数
    private final LongQueue freeBlocks;   // 空闲块队列
    private final RandomAccessFile file;  // 随机访问文件

    // 写入数据
    public SwapHandle write(byte[] data) throws IOException {
        // 1. 计算需要的块数
        int blockCount = (data.length - 1) / blockSize + 1;

        // 2. 预留空闲块
        long[] offsets = reserveFreeBlocks(blockCount);

        // 3. 写入各个块
        int lastBlockSize = (data.length - 1) % blockSize + 1;
        SwapHandle handle = new SwapHandle(offsets, lastBlockSize);

        for (int i = 0; i < blockCount; ++i) {
            int dataSize = i < blockCount - 1 ? blockSize : lastBlockSize;
            int dataOffset = i * blockSize;
            write(data, dataSize, dataOffset, offsets[i]);
        }

        return handle;
    }

    // 预留空闲块
    protected synchronized long[] reserveFreeBlocks(int blockCount) throws IOException {
        // 1. 检查是否需要扩展文件
        int growCount = blockCount - freeBlocks.size();
        if (growCount > 0) {
            if (growCount < minGrowCount) {
                growCount = minGrowCount;
            }

            // 2. 扩展文件大小
            long length = file.length();
            long newLength = length + growCount * blockSize;
            file.setLength(newLength);

            // 3. 将新块加入空闲队列
            for (int i = 0; i < growCount; ++i) {
                freeBlocks.addLast(length + i * blockSize);
            }
        }

        // 4. 分配块
        long[] offsets = new long[blockCount];
        for (int i = 0; i < blockCount; i++) {
            offsets[i] = freeBlocks.popFirst();
        }
        return offsets;
    }

    // 读取数据
    public byte[] read(SwapHandle handle, boolean free) throws IOException {
        long[] offsets = handle.getOffsets();
        int totalLength = (offsets.length - 1) * blockSize + handle.getLastSize();
        byte[] data = new byte[totalLength];

        // 读取各个块
        for (int i = 0; i < offsets.length; ++i) {
            int dataOffset = i * blockSize;
            int dataLength = i < offsets.length - 1 ? blockSize : handle.getLastSize();
            read(data, dataOffset, dataLength, offsets[i]);
        }

        // 可选：释放块
        if (free) {
            freeBlocks(offsets);
        }

        return data;
    }
}
```

**块分配示意图**：

```
交换文件布局：
┌─────────────────────────────────────────────────────────────┐
│ Block 0  │ Block 1  │ Block 2  │ Block 3  │ Block 4  │ ... │
│ (4096 B) │ (4096 B) │ (4096 B) │ (4096 B) │ (4096 B) │     │
└─────────────────────────────────────────────────────────────┘
    ▲           ▲           ▲
    │           │           │
    │           │           └─ 对象 C (1 块)
    │           └───────────── 对象 B (1 块)
    └─────────────────────── 对象 A (1 块)

空闲块队列：
freeBlocks = [offset3, offset4, ...]
```

**源码位置**：
- [JRSwapFileVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRSwapFileVirtualizer.java:1-82)
- [JRSwapFile.java](../core/src/main/java/net/sf/jasperreports/engine/util/JRSwapFile.java:1-424)

### 3.5 JRVirtualizationContext 虚拟化上下文

**职责**：
- 管理虚拟化共享数据（Renderer、Template）
- 提供锁机制保证线程安全
- 管理子上下文和虚拟化监听器
- 序列化优化（ID 引用机制）

**核心功能**：

```java
public class JRVirtualizationContext {
    // 上下文标识
    private UUID id;
    private boolean root;
    private transient JRVirtualizer virtualizer;

    // 共享缓存
    private Map<String, Renderable> cachedRenderers;        // 图片渲染器缓存
    private Map<String, JRTemplateElement> cachedTemplates; // 模板缓存

    // 子上下文管理
    private Map<UUID, JRVirtualizationContext> subContexts;

    // 虚拟化列表管理
    private transient Map<PrintElementId, VirtualizableElementList> virtualizableLists;

    // 锁机制
    private transient ReentrantLock lock;

    // 模式标志
    private volatile boolean readOnly;    // 只读模式
    private volatile boolean disposed;    // 已释放标志

    // 虚拟化监听器
    private transient List<VirtualizationListener<VirtualElementsData>> listeners;
}
```

**序列化优化机制**：

```java
// 序列化时：将实际对象替换为 ID 占位符
public Object replaceSerializedObject(Object obj) {
    if (obj instanceof JRTemplateElement) {
        JRTemplateElement template = (JRTemplateElement) obj;
        String templateId = template.getId();
        if (hasCachedTemplate(templateId)) {
            // 只保存 ID，不保存完整对象
            return new JRIdHolderTemplateElement(templateId);
        }
    } else if (obj instanceof Renderable) {
        Renderable renderer = (Renderable) obj;
        if (hasCachedRenderer(renderer.getId())) {
            // 只保存 ID 引用
            return new JRIdHolderRenderer(renderer);
        }
    }
    return obj;
}

// 反序列化时：从缓存恢复实际对象
public Object resolveSerializedObject(Object obj) {
    if (obj instanceof JRIdHolderTemplateElement) {
        JRIdHolderTemplateElement template = (JRIdHolderTemplateElement) obj;
        JRTemplateElement cachedTemplate = getCachedTemplate(template.getId());
        if (cachedTemplate == null) {
            throw new JRRuntimeException("模板未在上下文中找到: " + template.getId());
        }
        return cachedTemplate;
    } else if (obj instanceof JRIdHolderRenderer) {
        JRIdHolderRenderer renderer = (JRIdHolderRenderer) obj;
        Renderable cachedRenderer = getCachedRenderer(renderer.getId());
        if (cachedRenderer == null) {
            throw new JRRuntimeException("渲染器未在上下文中找到: " + renderer.getId());
        }
        return cachedRenderer;
    }
    return obj;
}
```

**锁机制**：

```java
// 可中断锁定
public void lock() {
    try {
        lock.lockInterruptibly();
    } catch (InterruptedException e) {
        throw new JRRuntimeException("虚拟化器锁定被中断", e);
    }
}

// 尝试锁定（不阻塞）
public boolean tryLock() {
    return lock.tryLock();
}

// 释放锁
public void unlock() {
    lock.unlock();
}
```

**源码位置**：[JRVirtualizationContext.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRVirtualizationContext.java:1-767)

### 3.6 VirtualizableElementList 虚拟化元素列表

**职责**：
- 将页面元素分块管理
- 支持单块和多块两种模式
- 自动切换存储策略

**存储策略**：

```java
// 初始：单个块（ElementsBlock）
┌─────────────────────────────┐
│     ElementsBlock           │
│  [e1, e2, e3, ..., eN]     │  N ≤ pageElementSize (默认 2000)
└─────────────────────────────┘

// 溢出后：块列表（ElementsBlockList）
┌──────────────────────────────────────────────────────┐
│              ElementsBlockList                        │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────┐ │
│  │ Block 0      │  │ Block 1      │  │ Block 2    │ │
│  │ [e1...e2000] │  │[e2001...e4000]  │[e4001...]  │ │
│  └──────────────┘  └──────────────┘  └────────────┘ │
└──────────────────────────────────────────────────────┘
```

**核心实现**：

```java
public class VirtualizableElementList extends AbstractList<JRPrintElement> {
    protected final JRVirtualizationContext virtualizationContext;
    protected ElementStore store;  // 可能是 ElementsBlock 或 ElementsBlockList

    // 添加元素
    @Override
    public synchronized boolean add(JRPrintElement element) {
        // 1. 缓存模板到上下文
        cacheInContext(element);

        // 2. 尝试添加到当前存储
        if (!store.add(element)) {
            // 3. 单块溢出，创建块列表
            createBlockList();

            // 4. 重新添加（块列表永不溢出）
            store.add(element);
        }
        return true;
    }

    // 创建块列表
    private void createBlockList() {
        ElementsBlockList blockList = new ElementsBlockList((ElementsBlock) store);
        blockList.addBlock();  // 添加新块
        store = blockList;     // 切换存储
    }

    // 获取元素
    @Override
    public synchronized JRPrintElement get(int index) {
        return store.get(index);
    }
}
```

**源码位置**：[VirtualizableElementList.java](../core/src/main/java/net/sf/jasperreports/engine/base/VirtualizableElementList.java:1-204)

---

## 四、核心时序图

### 4.1 对象注册与淘汰时序

```
┌──────┐          ┌──────────┐         ┌─────────────┐         ┌──────────┐
│ User │          │  Filler  │         │ Virtualizer │         │  Disk    │
└──┬───┘          └────┬─────┘         └──────┬──────┘         └────┬─────┘
   │                   │                       │                     │
   │ fillReport()      │                       │                     │
   ├──────────────────>│                       │                     │
   │                   │                       │                     │
   │                   │ 1. 创建页面对象        │                     │
   │                   ├──────────────┐        │                     │
   │                   │              │        │                     │
   │                   │<─────────────┘        │                     │
   │                   │                       │                     │
   │                   │ 2. registerObject(o)  │                     │
   │                   ├──────────────────────>│                     │
   │                   │                       │                     │
   │                   │                       │ 3. pagedIn.put(uid, o)
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 4. 检查缓存大小      │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │ size > maxSize?    │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 5. evict()          │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │ 获取淘汰候选  │      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 6. virtualizeData(victim)
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │ beforeExtern()│     │
   │                   │                       │ pageOut()    │      │
   │                   │                       │ afterExtern()│      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 7. write to disk    │
   │                   │                       ├────────────────────>│
   │                   │                       │                     │
   │                   │                       │ 8. removeVirtualData()
   │                   │                       ├──────────────┐      │
   │                   │                       │   GC 可回收   │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 9. pagedOut.put(uid)│
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │  ok                   │                     │
   │                   │<──────────────────────┤                     │
   │                   │                       │                     │
```

### 4.2 数据请求与加载时序

```
┌──────┐          ┌──────────┐         ┌─────────────┐         ┌──────────┐
│ User │          │ Exporter │         │ Virtualizer │         │  Disk    │
└──┬───┘          └────┬─────┘         └──────┬──────┘         └────┬─────┘
   │                   │                       │                     │
   │ export()          │                       │                     │
   ├──────────────────>│                       │                     │
   │                   │                       │                     │
   │                   │ 1. 访问页面数据        │                     │
   │                   ├──────────┐            │                     │
   │                   │          │            │                     │
   │                   │  getElements()        │                     │
   │                   │          │            │                     │
   │                   │<─────────┘            │                     │
   │                   │                       │                     │
   │                   │ 2. ensureVirtualData()│                     │
   │                   ├──────────────────────>│                     │
   │                   │                       │                     │
   │                   │                       │ 3. 检查是否已虚拟化   │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │ isPagedOut(uid)?   │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 4. requestData(o)   │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │ lock context │      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 5. pageIn(o)        │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 6. read from disk   │
   │                   │                       ├────────────────────>│
   │                   │                       │                     │
   │                   │                       │ 7. data bytes       │
   │                   │                       │<────────────────────┤
   │                   │                       │                     │
   │                   │                       │ 8. readData(o, in)  │
   │                   │                       ├──────────────┐      │
   │                   │                       │ deserialize  │      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 9. setVirtualData() │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 10. pagedOut.remove()│
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 11. pagedIn.put()   │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 12. afterInternalization()
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │                       │ 13. unlock context  │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
   │                   │                       │                     │
   │                   │  data available       │                     │
   │                   │<──────────────────────┤                     │
   │                   │                       │                     │
   │                   │                       │ 14. evict() 触发     │
   │                   │                       ├──────────────┐      │
   │                   │                       │              │      │
   │                   │                       │<─────────────┘      │
```

### 4.3 完整报表填充虚拟化时序

```
┌──────┐    ┌──────────┐   ┌─────────────┐   ┌──────────┐   ┌──────────┐
│ User │    │  Filler  │   │Virtualization│   │Virtualizer   │  Disk    │
│      │    │          │   │  Context    │   │          │   │          │
└──┬───┘    └────┬─────┘   └──────┬──────┘   └────┬─────┘   └────┬─────┘
   │             │                 │                │              │
   │ 1. 设置参数  │                 │                │              │
   ├────────────>│                 │                │              │
   │             │                 │                │              │
   │  parameters.put(REPORT_VIRTUALIZER, virtualizer)              │
   │             │                 │                │              │
   │             │                 │                │              │
   │ 2. fillReport()              │                │              │
   ├────────────>│                 │                │              │
   │             │                 │                │              │
   │             │ 3. 创建虚拟化上下文│                │              │
   │             ├────────────────>│                │              │
   │             │                 │                │              │
   │             │ 4. 设置 virtualizer              │              │
   │             ├────────────────>│                │              │
   │             │                 ├───────────────>│              │
   │             │                 │                │              │
   │             │ 5. 创建虚拟页面   │                │              │
   │             ├────────────────>│                │              │
   │             │                 │                │              │
   │             │                 │ 6. new JRVirtualPrintPage()   │
   │             │                 ├─────────┐      │              │
   │             │                 │         │      │              │
   │             │                 │<────────┘      │              │
   │             │                 │                │              │
   │             │ 7. 填充数据循环  │                │              │
   │             ├─────────────────┼────────────────┼─────────┐    │
   │             │                 │                │         │    │
   │             │ foreach record: │                │         │    │
   │             │   - evaluateExpr│                │         │    │
   │             │   - createElem  │                │         │    │
   │             │   - addElement()│                │         │    │
   │             │                 │                │         │    │
   │             │<────────────────┼────────────────┼─────────┘    │
   │             │                 │                │              │
   │             │   addElement()  │                │              │
   │             ├────────────────>│                │              │
   │             │                 │                │              │
   │             │                 │ 8. cacheTemplate()            │
   │             │                 ├─────────┐      │              │
   │             │                 │         │      │              │
   │             │                 │<────────┘      │              │
   │             │                 │                │              │
   │             │                 │ 9. store.add() │              │
   │             │                 ├─────────┐      │              │
   │             │                 │         │      │              │
   │             │                 │<────────┘      │              │
   │             │                 │                │              │
   │             │                 │ 10. 块满触发虚拟化│             │
   │             │                 │                │              │
   │             │                 │ registerObject()              │
   │             │                 ├───────────────>│              │
   │             │                 │                │              │
   │             │                 │                │ 11. evict()  │
   │             │                 │                ├─────────┐    │
   │             │                 │                │         │    │
   │             │                 │                │<────────┘    │
   │             │                 │                │              │
   │             │                 │                │ virtualizeData()
   │             │                 │                ├────────────> │
   │             │                 │                │              │
   │             │                 │                │ write blocks │
   │             │                 │                │              │
   │             │                 │                │<────────────┤│
   │             │                 │                │              │
   │             │                 │  ok            │              │
   │             │                 │<───────────────┤              │
   │             │                 │                │              │
   │             │  ok             │                │              │
   │             │<────────────────┤                │              │
   │             │                 │                │              │
   │ 12. JasperPrint (完成)       │                │              │
   │<────────────┤                 │                │              │
   │             │                 │                │              │
   │             │                 │                │              │
   │ 13. export()│                 │                │              │
   ├────────────>│                 │                │              │
   │             │                 │                │              │
   │             │ 14. getPages()  │                │              │
   │             ├────────────────>│                │              │
   │             │                 │                │              │
   │             │                 │ requestData()  │              │
   │             │                 ├───────────────>│              │
   │             │                 │                │              │
   │             │                 │                │ pageIn()     │
   │             │                 │                ├────────────> │
   │             │                 │                │              │
   │             │                 │                │ read blocks  │
   │             │                 │                │<────────────┤│
   │             │                 │                │              │
   │             │                 │   data         │              │
   │             │                 │<───────────────┤              │
   │             │                 │                │              │
   │             │  page data      │                │              │
   │             │<────────────────┤                │              │
   │             │                 │                │              │
   │  exported   │                 │                │              │
   │<────────────┤                 │                │              │
   │             │                 │                │              │
   │             │                 │                │              │
   │ 15. cleanup()                │                │              │
   ├────────────>│                 │                │              │
   │             │                 │                │              │
   │             ├────────────────>│                │              │
   │             │                 ├───────────────>│              │
   │             │                 │                │              │
   │             │                 │                │ dispose()    │
   │             │                 │                ├────────────> │
   │             │                 │                │              │
   │             │                 │                │ delete files │
   │             │                 │                │              │
   │             │                 │                │<────────────┤│
```

---

## 五、序列化机制详解

### 5.1 序列化架构

```
┌────────────────────────────────────────────────────────────────┐
│                    序列化层架构                                  │
├────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌────────────────────┐           ┌────────────────────────┐   │
│  │ LocalVirtualization│◀─────────│  Virtualization        │   │
│  │    Serializer      │           │  Serializer (接口)     │   │
│  └────────────────────┘           └────────────────────────┘   │
│           │                                                     │
│           │ uses                                                │
│           ▼                                                     │
│  ┌────────────────────────────────────────────────────────┐   │
│  │            SerializerRegistry                           │   │
│  │  • 管理类型序列化器                                       │   │
│  │  • 注册/查找序列化器                                      │   │
│  └────────────────────────────────────────────────────────┘   │
│           │                                                     │
│           │ delegates to                                        │
│           ▼                                                     │
│  ┌────────────────────────────────────────────────────────┐   │
│  │            类型序列化器 (30+ 个)                          │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌─────────────┐  │   │
│  │  │   Integer    │  │   String     │  │  BigDecimal │  │   │
│  │  │  Serializer  │  │  Serializer  │  │  Serializer │  │   │
│  │  └──────────────┘  └──────────────┘  └─────────────┘  │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌─────────────┐  │   │
│  │  │   Boolean    │  │   Date       │  │   UUID      │  │   │
│  │  │  Serializer  │  │  Serializer  │  │  Serializer │  │   │
│  │  └──────────────┘  └──────────────┘  └─────────────┘  │   │
│  │  ...                                                    │   │
│  └────────────────────────────────────────────────────────┘   │
│                                                                 │
│  ┌────────────────────────────────────────────────────────┐   │
│  │            优化特性                                       │   │
│  │  • 字符串池 (String Pool)                                │   │
│  │  • 引用复用 (Reference Reuse)                            │   │
│  │  • 类型标记 (Type Markers)                               │   │
│  │  • Null 优化                                             │   │
│  └────────────────────────────────────────────────────────┘   │
└────────────────────────────────────────────────────────────────┘
```

### 5.2 类型序列化器示例

#### Integer 序列化器

```java
public class IntegerSerializer {
    // 写入整数
    public void write(Integer value, VirtualizationOutput out) throws IOException {
        if (value == null) {
            out.writeByte(SerializationConstants.OBJECT_NULL);
        } else {
            int intValue = value;
            if (intValue >= Byte.MIN_VALUE && intValue <= Byte.MAX_VALUE) {
                // 小整数优化：1 字节类型 + 1 字节值 = 2 字节
                out.writeByte(SerializationConstants.OBJECT_TYPE_BYTE);
                out.writeByte((byte) intValue);
            } else if (intValue >= Short.MIN_VALUE && intValue <= Short.MAX_VALUE) {
                // 短整数优化：1 字节类型 + 2 字节值 = 3 字节
                out.writeByte(SerializationConstants.OBJECT_TYPE_SHORT);
                out.writeShort((short) intValue);
            } else {
                // 完整整数：1 字节类型 + 4 字节值 = 5 字节
                out.writeByte(SerializationConstants.OBJECT_TYPE_INT);
                out.writeInt(intValue);
            }
        }
    }

    // 读取整数
    public Integer read(VirtualizationInput in) throws IOException {
        byte typeValue = in.readByte();
        switch (typeValue) {
            case SerializationConstants.OBJECT_NULL:
                return null;
            case SerializationConstants.OBJECT_TYPE_BYTE:
                return (int) in.readByte();
            case SerializationConstants.OBJECT_TYPE_SHORT:
                return (int) in.readShort();
            case SerializationConstants.OBJECT_TYPE_INT:
                return in.readInt();
            default:
                throw new JRRuntimeException("未知的整数类型: " + typeValue);
        }
    }
}
```

#### String 序列化器（带字符串池）

```java
public class StringSerializer {
    private final Map<String, Integer> stringPool = new HashMap<>();  // 字符串 -> ID
    private final List<String> strings = new ArrayList<>();           // ID -> 字符串

    // 写入字符串
    public void write(String value, VirtualizationOutput out) throws IOException {
        if (value == null) {
            out.writeByte(SerializationConstants.OBJECT_NULL);
        } else {
            Integer poolId = stringPool.get(value);
            if (poolId != null) {
                // 字符串已在池中，写入引用：1 字节类型 + 变长 ID
                out.writeByte(SerializationConstants.OBJECT_TYPE_STRING_REFERENCE);
                out.writeIntCompressed(poolId);
            } else {
                // 新字符串，加入池并写入完整数据
                int id = strings.size();
                strings.add(value);
                stringPool.put(value, id);

                out.writeByte(SerializationConstants.OBJECT_TYPE_STRING);
                out.writeIntCompressed(id);
                out.writeUTF(value);
            }
        }
    }

    // 读取字符串
    public String read(VirtualizationInput in) throws IOException {
        byte typeValue = in.readByte();
        switch (typeValue) {
            case SerializationConstants.OBJECT_NULL:
                return null;
            case SerializationConstants.OBJECT_TYPE_STRING_REFERENCE:
                // 从池中读取
                int refId = in.readIntCompressed();
                return strings.get(refId);
            case SerializationConstants.OBJECT_TYPE_STRING:
                // 读取新字符串并加入池
                int id = in.readIntCompressed();
                String value = in.readUTF();
                strings.add(value);
                return value;
            default:
                throw new JRRuntimeException("未知的字符串类型: " + typeValue);
        }
    }
}
```

### 5.3 序列化格式示例

```
对象序列化格式：
┌─────────────────────────────────────────────────────────────┐
│  对象类型标记 (1 byte)                                        │
├─────────────────────────────────────────────────────────────┤
│  字段数量 (variable int)                                      │
├─────────────────────────────────────────────────────────────┤
│  字段 1:                                                      │
│    - 字段类型标记 (1 byte)                                    │
│    - 字段值 (variable)                                        │
├─────────────────────────────────────────────────────────────┤
│  字段 2:                                                      │
│    - 字段类型标记 (1 byte)                                    │
│    - 字段值 (variable)                                        │
├─────────────────────────────────────────────────────────────┤
│  ...                                                          │
└─────────────────────────────────────────────────────────────┘

示例：序列化 JRPrintText 对象
┌────────────────────────────────────────────────────────────┐
│ 0x10 (JRPrintText 类型标记)                                 │
├────────────────────────────────────────────────────────────┤
│ 0x08 (8 个字段)                                             │
├────────────────────────────────────────────────────────────┤
│ text: 0x20 (String) + 0x05 (pool ref) + 0x00 (id=0)       │
├────────────────────────────────────────────────────────────┤
│ x: 0x02 (int) + 0x00 0x00 0x00 0x0A (10)                  │
├────────────────────────────────────────────────────────────┤
│ y: 0x02 (int) + 0x00 0x00 0x00 0x14 (20)                  │
├────────────────────────────────────────────────────────────┤
│ width: 0x02 (int) + 0x00 0x00 0x00 0x64 (100)             │
├────────────────────────────────────────────────────────────┤
│ height: 0x02 (int) + 0x00 0x00 0x00 0x1E (30)             │
├────────────────────────────────────────────────────────────┤
│ template: 0x21 (template ref) + 0x03 (id=3)               │
├────────────────────────────────────────────────────────────┤
│ ...                                                         │
└────────────────────────────────────────────────────────────┘
```

---

## 六、性能优化策略

### 6.1 内存优化

#### 1. LRU 缓存大小配置

```java
// 根据报表页面复杂度调整
JRFileVirtualizer virtualizer = new JRFileVirtualizer(2, "tmp");
// maxSize = 2: 内存中最多保留 2 个虚拟化对象

// 计算公式：
// maxSize = 可用内存 / 平均页面大小
// 示例：512MB 可用内存，平均页面 10MB
// maxSize ≈ 512 / 10 = 50
```

#### 2. 虚拟页面大小调整

```java
// 默认：每 2000 个元素一个虚拟块
// 对于元素密集的报表，减小块大小
parameters.put(JRVirtualPrintPage.PROPERTY_VIRTUAL_PAGE_ELEMENT_SIZE, 1000);

// 对于元素稀疏的报表，增大块大小
parameters.put(JRVirtualPrintPage.PROPERTY_VIRTUAL_PAGE_ELEMENT_SIZE, 5000);
```

#### 3. 对象复用

```java
// 缓存 Template 和 Renderer 以减少重复对象
virtualizationContext.cacheTemplate(template);
virtualizationContext.cacheRenderer(renderer);

// 序列化时只保存 ID 引用，不保存完整对象
```

### 6.2 I/O 优化

#### 1. 选择合适的虚拟化器

```java
// 场景 1：少量大对象（如大页面）
JRFileVirtualizer virtualizer = new JRFileVirtualizer(2, "tmp");
// 优点：简单、可靠
// 缺点：大量文件

// 场景 2：大量小对象（如复杂明细）
JRSwapFile swapFile = new JRSwapFile("tmp", 4096, 100);
JRSwapFileVirtualizer virtualizer = new JRSwapFileVirtualizer(10, swapFile);
// 优点：单个文件、块复用
// 缺点：文件可能很大

// 场景 3：数据可压缩
JRGzipVirtualizer virtualizer = new JRGzipVirtualizer(5);
// 优点：压缩比高、无磁盘 I/O
// 缺点：CPU 开销
```

#### 2. 交换文件参数调优

```java
// 块大小 (blockSize)
// 小块：适合小对象，减少空间浪费
// 大块：适合大对象，减少块分配开销
JRSwapFile swapFile = new JRSwapFile("tmp",
    4096,   // blockSize: 4KB
    100     // minGrowCount: 每次至少增长 100 块
);

// 增长策略
// minGrowCount 小：节省空间，频繁扩展文件
// minGrowCount 大：减少扩展次数，预分配更多空间
```

#### 3. 启用数据压缩

```java
JRSwapFile swapFile = new JRSwapFile("tmp", 4096, 100);
JRSwapFileVirtualizer virtualizer = new JRSwapFileVirtualizer(
    10,
    swapFile,
    true,
    StreamCompression.GZIP  // 启用 GZIP 压缩
);

// 压缩比：通常 3:1 到 10:1
// CPU 开销：中等
// 适用场景：文本密集型报表
```

### 6.3 并发优化

#### 1. 锁粒度控制

```java
// 虚拟化上下文使用公平锁
ReentrantLock lock = new ReentrantLock(true);

// 淘汰时使用 tryLock 避免阻塞
if (o.getContext().tryLock()) {
    try {
        virtualizeData(o);
    } finally {
        o.getContext().unlock();
    }
}
```

#### 2. 避免锁竞争

```java
// lastObject 优化：减少 touch() 调用
protected volatile WeakReference<JRVirtualizable> lastObjectRef;

public void touch(JRVirtualizable o) {
    if (lastObject() != o) {  // 快速路径：无需锁
        synchronized (this) {
            // 慢速路径：需要更新 LRU
            JRVirtualizable internalObject = pagedIn.get(o.getUID());
            setLastObject(internalObject);
        }
    }
}
```

---

## 七、最佳实践

### 7.1 基本使用

```java
// 1. 创建虚拟化器
JRFileVirtualizer virtualizer = new JRFileVirtualizer(2, "tmp");

try {
    // 2. 设置参数
    Map<String, Object> parameters = new HashMap<>();
    parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

    // 3. 填充报表
    JasperPrint jasperPrint = JasperFillManager.fillReport(
        jasperReport,
        parameters,
        dataSource
    );

    // 4. 设置只读模式（导出前）
    virtualizer.setReadOnly(true);

    // 5. 导出报表
    JasperExportManager.exportReportToPdfFile(jasperPrint, "output.pdf");

} finally {
    // 6. 清理资源
    virtualizer.cleanup();
}
```

### 7.2 子报表虚拟化

```java
// 主报表和子报表共享虚拟化器
JRFileVirtualizer virtualizer = new JRFileVirtualizer(5, "tmp");

Map<String, Object> parameters = new HashMap<>();
parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

// 子报表会自动使用主报表的虚拟化器
// 注意：JRFillSubreport.java:756 会移除子报表的 REPORT_VIRTUALIZER 参数
// 这是为了防止子报表创建新的虚拟化器
```

### 7.3 Web 应用集成

```java
@WebServlet("/report")
public class ReportServlet extends HttpServlet {

    // 使用线程池和共享虚拟化器
    private final ExecutorService executor = Executors.newFixedThreadPool(10);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // 每个请求使用独立的虚拟化器
        JRSwapFile swapFile = new JRSwapFile("tmp", 4096, 100);
        JRSwapFileVirtualizer virtualizer = new JRSwapFileVirtualizer(5, swapFile);

        try {
            Map<String, Object> parameters = new HashMap<>();
            parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

            // 异步填充
            Future<JasperPrint> future = executor.submit(() ->
                JasperFillManager.fillReport(jasperReport, parameters, dataSource)
            );

            JasperPrint jasperPrint = future.get(300, TimeUnit.SECONDS);
            virtualizer.setReadOnly(true);

            // 导出到响应
            resp.setContentType("application/pdf");
            JasperExportManager.exportReportToPdfStream(jasperPrint, resp.getOutputStream());

        } catch (TimeoutException e) {
            throw new ServletException("报表生成超时", e);
        } finally {
            virtualizer.cleanup();
        }
    }
}
```

### 7.4 监控与调试

```java
// 启用调试日志
log4j.logger.net.sf.jasperreports.engine.fill.JRAbstractLRUVirtualizer=DEBUG
log4j.logger.net.sf.jasperreports.engine.fill.JRVirtualizationContext=DEBUG

// 关键日志输出：
// - "created list ... for page ..." - 页面列表创建
// - "registering ... with context ..." - 对象注册
// - "registered object ... with id ..." - 对象注册完成
// - "LRU eviction candidate: ..." - 淘汰候选
// - "evicting ..." - 开始淘汰
// - "externalizing ..." - 序列化写出
// - "internalizing ..." - 反序列化读入
// - "Growing swap file ... with ... blocks" - 交换文件扩展
```

### 7.5 故障排查

#### 问题 1：OutOfMemoryError

```
原因：
1. maxSize 设置过大
2. 虚拟页面大小过大
3. 对象复用不足（大量重复的 Template/Renderer）

解决方案：
- 减小 maxSize
- 减小 PROPERTY_VIRTUAL_PAGE_ELEMENT_SIZE
- 确保正确缓存 Template 和 Renderer
- 考虑使用 JRGzipVirtualizer 进行内存压缩
```

#### 问题 2：磁盘空间不足

```
原因：
1. 报表过大，交换文件增长过快
2. 临时文件未清理

解决方案：
- 使用流式导出，分批生成
- 监控临时目录大小
- 确保调用 cleanup()
- 配置 deleteOnExit 属性
```

#### 问题 3：性能慢

```
原因：
1. 频繁的 page-in/page-out
2. maxSize 太小
3. 磁盘 I/O 慢

解决方案：
- 增大 maxSize
- 使用 SSD 存储临时文件
- 启用数据压缩减少 I/O
- 使用 JRGzipVirtualizer（无磁盘 I/O）
```

---

## 八、技术亮点总结

### 8.1 设计亮点

1. **透明虚拟化**
   - 对报表模板完全透明
   - 仅需设置一个参数即可启用
   - 无需修改现有代码

2. **灵活的存储策略**
   - 文件虚拟化器：简单可靠
   - 交换文件虚拟化器：高效复用
   - Gzip 虚拟化器：内存压缩

3. **智能缓存管理**
   - LRU 淘汰策略
   - lastObject 快速路径优化
   - 弱引用支持 GC

4. **优化的序列化**
   - 30+ 类型专用序列化器
   - 字符串池减少重复
   - 压缩整数编码
   - ID 引用机制

5. **完整的生命周期管理**
   - 注册/注销机制
   - 虚拟化生命周期钩子
   - 资源自动清理

6. **线程安全设计**
   - 公平锁机制
   - tryLock 避免死锁
   - 双重检查模式

### 8.2 性能特性

| 特性 | 说明 | 效果 |
|------|------|------|
| LRU 缓存 | 最近使用的对象保留在内存 | 减少 I/O |
| 块分配 | 固定大小块复用 | 减少磁盘碎片 |
| 数据压缩 | GZIP 压缩 | 3-10 倍空间节省 |
| 对象池 | Template/Renderer 复用 | 减少序列化开销 |
| 字符串池 | 字符串去重 | 节省空间和时间 |
| 惰性加载 | 按需加载数据 | 降低启动内存 |

### 8.3 适用场景对比

| 虚拟化器 | 适用场景 | 优点 | 缺点 |
|---------|---------|------|------|
| JRFileVirtualizer | 中小型报表 | 简单可靠 | 大量文件 |
| JRSwapFileVirtualizer | 大型报表 | 单文件，高效 | 文件可能很大 |
| JRGzipVirtualizer | 可压缩数据 | 无磁盘I/O | CPU 开销高 |
| StoreVirtualizer | 自定义存储 | 灵活可扩展 | 需自行实现 |

---

## 九、源码位置索引

### 核心接口
- [JRVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/JRVirtualizer.java)
- [JRVirtualizable.java](../core/src/main/java/net/sf/jasperreports/engine/JRVirtualizable.java)
- [JRVirtualizationHelper.java](../core/src/main/java/net/sf/jasperreports/engine/JRVirtualizationHelper.java)

### 虚拟化器实现
- [JRAbstractLRUVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRAbstractLRUVirtualizer.java)
- [JRFileVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRFileVirtualizer.java)
- [JRSwapFileVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRSwapFileVirtualizer.java)
- [JRGzipVirtualizer.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRGzipVirtualizer.java)

### 虚拟化上下文
- [JRVirtualizationContext.java](../core/src/main/java/net/sf/jasperreports/engine/fill/JRVirtualizationContext.java)

### 虚拟化对象
- [JRVirtualPrintPage.java](../core/src/main/java/net/sf/jasperreports/engine/base/JRVirtualPrintPage.java)
- [VirtualizableElementList.java](../core/src/main/java/net/sf/jasperreports/engine/base/VirtualizableElementList.java)
- [ElementsBlock.java](../core/src/main/java/net/sf/jasperreports/engine/base/ElementsBlock.java)

### 存储层
- [JRSwapFile.java](../core/src/main/java/net/sf/jasperreports/engine/util/JRSwapFile.java)
- [SwapFileVirtualizerStore.java](../core/src/main/java/net/sf/jasperreports/engine/util/SwapFileVirtualizerStore.java)

### 序列化包
- [virtualization/](../core/src/main/java/net/sf/jasperreports/engine/virtualization/) - 30+ 序列化器

### 示例代码
- [VirtualizerApp.java](../demo/samples/virtualizer/src/VirtualizerApp.java)

### 测试代码
- [tests/src/test/java/net/sf/jasperreports/virtualization/](../tests/src/test/java/net/sf/jasperreports/virtualization/)

---

## 十、参考资料

### 官方文档
- JasperReports 官方文档：https://community.jaspersoft.com/documentation
- 虚拟化配置指南：JasperReports Ultimate Guide - Chapter: Virtualization

### 相关技术
- Java 弱引用：WeakReference, ReferenceQueue
- LRU 缓存：LinkedHashMap with access order
- Java 序列化：ObjectInputStream, ObjectOutputStream
- RandomAccessFile：块分配文件管理

### 性能调优
- JVM 堆内存配置：-Xmx, -Xms
- GC 调优：G1GC, ZGC for large heap
- I/O 性能：SSD vs HDD, Buffer size

---

**文档版本**：v1.0
**生成日期**：2025-11-07
**基于源码版本**：JasperReports master (2025-01-XX)
**作者**：JasperReports 技术分析团队
