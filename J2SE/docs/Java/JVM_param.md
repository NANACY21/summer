# JVM参数&JVM分析工具&JVM命令


## JVM参数

###### 通用
1. `-XX:+PrintCommandLineFlags` 打印 JVM 生效的所有命令行参数

###### GC(垃圾回收)日志(JDK8)
1. `-XX:+PrintGCDetails` 打印GC详细信息
2. `-XX:+PrintGCDateStamps` 打印标准日期时间戳
3. `-Xloggc:/data/logs/gc0703.log` GC日志输出到指定文件，不打印控制台
4. `-XX:+UseGCLogFileRotation` GC日志滚动分割，防止单个文件过大
5. `-XX:NumberOfGCLogFiles=10` GC日志最多保留10个文件
6. `-XX:GCLogFileSize=100M` 单个GC日志文件最大100M

###### GC日志(JDK9+)
1. `-Xlog:gc*:file=gc-%t.log::filesize=100M,filecount=5:time,uptime,level,tags` 打印GC详细信息

###### 内存空间
1. `-XX:MetaspaceSize=64m` 元空间初始阈值 不是启动直接分配 64M，是占用达到该值时触发第一次 Full GC回收类元数据
2. `-XX:MaxMetaspaceSize=256m` 元空间最大大小
3. `-Xms128m` 堆初始大小
4. `-Xmx512m` 堆最大大小
5. `-XX:ThreadStackSize=512k` 每个线程的虚拟机栈大小
6. `-XX:+UseAdaptiveSizePolicy` 开启后，JVM 会自动动态调整新生代 Eden、Survivor、老年代的内存比例
   1. 根据程序 GC 运行数据、对象分配速度、回收效率自动计算最优分区大小
   2. 动态调整 Survivor 区容量、晋升阈值等
   3. 无需手动写 -XX:NewRatio、-XX:SurvivorRatio 固定比例

###### 堆快照(程序运行过程堆栈信息的文件 即dump文件)
1. `-XX:+HeapDumpOnOutOfMemoryError`
   `-XX:HeapDumpPath=heap/heapdump.hprof` OOM时触发生成堆快照文件

###### 类信息
1. `-XX: +TraceClassLoading` 打印加载的类
2. `-XX: +TraceClassUnloading` 打印卸载的类

###### JVM参数中的加减号
1. -XX:+XXX -> 开启功能 -XX:-XXX -> 关闭功能
2. 代表是布尔型 JVM 参数
3. 带等号的参数不是 +/- 开关
4. 示例：
   1. `-XX:+PrintGCDetails`：+ 开启，打印详细 GC 日志
   2. `-XX:-PrintGCDetails`：- 关闭，不打印详细 GC 日志（默认关闭）

###### JVM参数使用方式
1. `作为启动参数`
    1. 示例1：java -XX:+PrintGCDetails -XX:+PrintGCDateStamps -Xloggc:/data/logs/gc0703.log -XX:+UseGCLogFileRotation -XX:NumberOfGCLogFiles=10 -XX:GCLogFileSize=100M -jar your-project.jar
    2. 示例2：java -Xlog:gc*:file=gc-%t.log::filesize=100M,filecount=5:time,uptime,level,tags -jar business.jar
    3. 也常写入启动脚本start.sh中
    4. `本地启动` IDEA Edit Configurations VM options：
       -XX:+PrintGCDetails
       -XX:+PrintGCDateStamps
       -Xloggc:/data/logs/gc0703.log
       -Xms512m
       -Xmx1024m


## JVM分析工具
用于jvm监控

1. `Java VisualVM` jdk自带程序 在bin目录下 启动 打开dump文件 即可使用该程序分析dump文件  
   dump文件显示内容：
   1. 类总数：7,341
   2. 实例总数：1,002,912
   3. 类加裁器：40
   4. 垃圾回收根节点：2,710
   5. 等待结束的暂挂对象数：0
2. `jmeter` 压力测试工具
3. `Prometheus`
4. `Grafana`
5. `jconsole` JDK 自带可视化监控工具
   运行jconsole选择当前正在运行的JVM 查看垃圾回收器


## JVM命令
`JVM命令`用于jvm监控与分析 JVM 的运行状态，分析内存使用、垃圾回收情况、线程状态等

1. `jstat -gc` 各区域内存使用量/GC次数/GC耗时快照
2. `jps -l` 展示当前运行的jvm进程列表 打印进程PID
3. `jinfo`
   1. `jinfo -flags 进程PID` 展示进程的所有jvm参数 (这些参数里标明当前用的垃圾回收器)
   2. `jinfo -flag ThreadStackSize 进程PID` 查看jvm参数-虚拟机栈大小
4. `jmap`
   1. `jmap -heap pid` 查看堆整体配置与使用（最常用）
      适用场景：快速确认堆大小、分代分配是否合理，是否老年代占满
   2. `jmap -dump:format=b,file= <filename.hprof> <pid>` 创建堆快照
5. `javac .java` 编译Java文件
6. `jstack`
   1. `jstack 进程PID` 打印 JVM 所有线程栈快照
      用于排查：死锁、线程阻塞、CPU 飙升、线程池耗尽、死循环、递归栈溢出、线程泄露