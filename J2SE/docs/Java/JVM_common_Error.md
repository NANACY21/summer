# Java 6种常见内存溢出、栈溢出异常说明
## 1. java.lang.OutOfMemoryError: Java heap space
**触发场景**：堆内存不足。对象不断创建，GC无法回收，对象存活占用堆空间耗尽；比如集合无限add对象、大对象一次性加载。
**发生位置**：Java堆（Heap），所有new出来的对象存放区域。
**排查方向**：看堆dump快照，确认是内存泄漏还是堆内存设置过小；检查大对象、集合未释放引用。
**解决手段**：调大‑Xmx堆最大内存；修复代码释放无用对象引用；避免一次性加载超大数据。

## 2. java.lang.OutOfMemoryError: Metaspace
**触发场景**：元空间内存耗尽。大量动态生成类、频繁反射、CGLIB动态代理、大量JSP动态编译，类元信息持续占满元空间。
**发生位置**：元空间 Metaspace（JDK8+，取代永久代PermGen），存储类信息、方法字节码、常量。
**排查方向**：查看加载类数量，是否存在动态类无限生成。
**解决手段**：调大‑XX:MaxMetaspaceSize；修复重复生成类的代码逻辑。

## 3. java.lang.OutOfMemoryError: Direct buffer memory
**触发场景**：直接内存溢出。NIO使用DirectByteBuffer分配堆外直接内存，堆外内存没有及时释放，超出限制。
**发生位置**：操作系统堆外直接内存，不在Java堆内。
**排查方向**：NIO相关组件，Netty等框架，是否没有正确释放直接缓冲区。
**解决手段**：‑XX:MaxDirectMemorySize调整上限；确保DirectBuffer正确回收，手动调用clean释放。

## 4. java.lang.OutOfMemoryError: GC overhead limit exceeded
**触发场景**：GC耗费极高CPU时间，但是回收效果很差。GC花费98%以上CPU，回收后只释放不到2%堆内存，JVM直接抛出该异常，避免程序无限卡死。
**发生位置**：Java堆。一般不是堆完全占满，是GC反复回收收效甚微。
**排查方向**：大概率内存泄漏，对象没法回收，GC疯狂反复执行。
**解决手段**：优先定位内存泄漏；临时调大堆只是治标。

## 5. java.lang.StackOverflowError
**触发场景**：栈深度超限。无限递归、循环递归调用，方法调用层级太深；局部变量多也会加剧。
**发生位置**：Java虚拟机栈，每个线程私有栈，存储方法栈帧。
**排查方向**：检查递归逻辑，循环调用链路。
**解决手段**：修复递归终止条件；必要时调大‑Xss线程栈大小。

## 6. java.lang.OutOfMemoryError: unable to create new native thread
**触发场景**：无法创建新本地线程。线程数量达到系统上限；每个线程占用栈内存，大量线程耗尽系统内存，操作系统拒绝创建新线程。
**发生位置**：操作系统层面，每个Java线程对应一个操作系统线程。
**排查方向**：程序疯狂新建线程，线程没有正常销毁。
**解决手段**：复用线程池，不要手动无限new Thread；调操作系统线程数限制；减小‑Xss降低每个线程内存开销。

---

### 快速区分小提示
- 带`StackOverflowError`：**栈溢出**，几乎都是递归死循环。
- 其余都是`OutOfMemoryError`内存溢出，后缀不同代表耗尽的内存区域不一样。
- heap space 堆；Metaspace元空间；Direct buffer堆外直接内存；GC overhead GC效率异常；unable to create new native thread 线程数量超限。

