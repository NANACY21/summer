# Arthas实现原理以及Java探针技术
## 一、什么是Java探针Java Agent
Java Agent也就是Java探针，是JDK提供的运行时字节码增强技术。可以不修改业务源码，不重启应用服务，加载到正在运行的Java进程内部，实现字节码修改，方法拦截，运行状态采集等能力。

Agent存在两种加载时机。
第一种是启动时加载，通过JVM启动参数-javaagent指定agent jar包，在JVM启动阶段就完成agent加载。
第二种是动态Attach加载，从JDK1.6开始提供，服务已经启动运行之后，动态把agent注入到已经运行的JVM进程中，这是Arthas最核心依赖的能力。

核心的几个API。
第一，com.sun.tools.attach.VirtualMachine，属于Attach API，作用是建立和目标JVM进程的连接，通知目标JVM加载agent jar。
第二，java.lang.instrument.Instrumentation，探针的核心对象，可以实现类重定义，类重转换，获取JVM已经加载的全部类等能力。
premain方法对应启动时加载的agent，JVM启动阶段被调用。
agentmain方法对应动态Attach注入的agent，Arthas就是走这个入口。
第三，ClassFileTransformer，字节码转换器，回调接收类加载或者类重转换事件，在这里可以修改类的字节码。

注意，Attach API来自tools包，不属于Java官方标准API，JDK9模块化之后有改动，仅支持HotSpot虚拟机。

## 二、Arthas整体组成
Arthas分为三个组件。
第一是arthas‑boot，也就是客户端，我们执行as.sh或者as.bat脚本就会启动这个模块，负责用户交互。
第二是arthas‑agent.jar，就是Java探针本身，依靠Attach API注入目标JVM进程。
第三是arthas‑core，实现监控、字节码增强的核心业务逻辑，运行在目标业务的JVM进程内部。

## 三、完整执行流程
1 用户执行as.sh加上目标进程pid。
2 脚本启动arthas‑boot，调用VirtualMachine的attach方法连接目标Java进程。
3 通过Attach机制，通知目标JVM加载arthas‑agent.jar，触发agentmain方法执行。
4 agent拿到Instrumentation实例，将arthas‑core加载进目标JVM。
5 在目标JVM内部启动telnet或者http服务，客户端建立socket连接，接收用户输入的watch trace jad这类命令。
6 执行命令的时候，依靠ASM字节码框架，调用Instrumentation的retransformClasses方法，在运行时对目标类做字节码增强。
7 业务代码调用被增强的方法时，会执行Arthas植入的埋点逻辑，采集入参返回值异常耗时等数据，数据通过socket回传给客户端展示。
8 执行stop命令的时候，撤销字节码增强，恢复原始的class字节码，释放占用的资源。

重点，Arthas的核心逻辑和业务代码跑在同一个JVM进程，能够直接读取JVM内部状态，同时也会占用业务进程的CPU和内存。

## 四、动态Attach注入底层原理
调用VirtualMachine.attach(pid)底层依赖HotSpot的Attach Listener线程。
Linux环境下目标JVM会生成一个隐藏的本地socket文件，文件名格式是.java_pid加进程id。Attach Listener线程持续监听这个socket。
arthas‑boot进程通过这个socket向目标JVM发送指令，让目标JVM加载指定agent包。目标JVM内部会新开线程执行agentmain，完成探针注入。
JDK8默认开启Attach Listener，部分容器环境需要特殊配置，否则会出现attach失败。

## 五、watch和trace命令字节码增强原理
Arthas使用ASM库操作字节码，实现ClassFileTransformer接口。
举例子执行watch命令监控某个类的某个方法。
1 定位JVM中已经加载完成的目标类。
2 ASM读取原始class字节码，修改目标方法，在方法入口，正常返回，抛出异常这几个位置插入采集埋点代码。
3 调用instrumentation的retransformClasses，JVM原地替换内存中这个类的字节码。
4 后续新发起的方法调用，就会执行植入的埋点，收集调用现场信息。已经压在线程栈中正在执行的旧方法，不受字节码替换影响。
5 stop命令执行时，再次调用重转换接口，还原回原始字节码，移除埋点。

这里存在JVM硬性限制，retransformClasses只允许修改方法内部的字节码逻辑，不能新增字段，也不能新增方法。

## 六、常用命令底层实现
jad命令，从Instrumentation拿到JVM内存里已经加载类的原始字节数组，再做反编译输出源码文本。
tt命令，对方法做字节码增强之后，在内存开辟环形队列，保存每一次方法调用的现场，包含入参返回值异常时间。
ognl能力，直接在目标JVM进程内执行OGNL表达式读取对象，不需要做对象序列化。

## 七、两种Agent模式说明
premain模式，入口premain，在JVM启动阶段加载，Arthas不使用该模式。
agentmain模式，入口agentmain，进程运行之后动态注入，是Arthas的核心模式。

## 八、Java Agent探针技术优缺点
优点
第一，不需要改动业务源码，大部分场景不需要重启服务，适合线上问题排查。
第二，运行时字节码修改，除诊断工具之外，APM链路追踪工具也大量使用这套技术。

缺点与风险
第一，探针和业务共用同一个JVM，如果增强逻辑存在bug，会直接造成业务进程CPU飙升，OOM，死锁等问题。
第二，受JVM重转换限制，无法新增字段和方法。
第三，字节码处理出错会生成非法字节码，触发VerifyError，严重会导致JVM崩溃。
第四，JDK版本差异，容器环境，安全管理器配置都会影响Attach功能可用性。

使用该技术的常见组件，Arthas线上诊断工具，SkyWalking Agent，Pinpoint Agent链路追踪探针。

## 九、手写最小Agent完整示例
### DemoAgent.java
```java
import java.lang.instrument.Instrumentation;

/**
 * 动态Attach模式Agent入口类
 */
public class DemoAgent {

    /**
     * 动态attach注入时执行，arthas使用该入口
     * @param args agent启动参数
     * @param inst JVM提供的instrumentation实例
     */
    public static void agentmain(String args, Instrumentation inst) {
        System.out.println("agent已经注入目标JVM");
        //注册字节码转换器，第二个参数true代表支持重转换
        inst.addTransformer(new DemoTransformer(), true);
    }

    /**
     * JVM启动时加载agent的入口，arthas不使用
     * @param args agent启动参数
     * @param inst JVM提供的instrumentation实例
     */
    public static void premain(String args, Instrumentation inst) {
        System.out.println("premain agent启动");
        inst.addTransformer(new DemoTransformer(), true);
    }
}
```

### DemoTransformer.java
```java
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;

/**
 * 字节码转换器，拦截类加载与重转换事件
 */
public class DemoTransformer implements ClassFileTransformer {

    @Override
    public byte[] transform(ClassLoader loader,
                            String className,
                            Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain,
                            byte[] classfileBuffer) throws IllegalClassFormatException {
        // className是斜杠分隔，例如com/demo/Test
        // classfileBuffer为原始class字节数组
        // 此处可以引入ASM库，修改字节码，返回修改后的byte数组
        // 当前示例不做修改，直接返回原始字节
        return classfileBuffer;
    }
}
```

### MANIFEST.MF
打包时资源目录下META-INF/MANIFEST.MF，内容如下
```
Agent-Class: DemoAgent
Premain-Class: DemoAgent
Can‑Retransform‑Classes: true
Can‑Redefine‑Classes: true
```

### 客户端Attach测试代码（模拟arthas‑boot attach逻辑）
```java
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.util.List;

/**
 * 模拟arthas-boot，动态attach到目标Java进程，加载agent jar
 */
public class AttachClient {
    public static void main(String[] args) throws Exception {
        //目标Java进程pid
        String targetPid = "12345";
        //agent jar包绝对路径
        String agentJarPath = "/xxx/demo-agent.jar";

        List<VirtualMachineDescriptor> list = VirtualMachine.list();
        for(VirtualMachineDescriptor vmd : list){
            System.out.println("pid:" + vmd.id() + ", displayName:" + vmd.displayName());
        }

        //attach连接目标进程
        VirtualMachine vm = VirtualMachine.attach(targetPid);
        //加载agent，触发agentmain
        vm.loadAgent(agentJarPath);
        vm.detach();
    }
}
```

## 十、Arthas常见问题以及根源
第一，watch trace看不到输出，大概率类重转换没有生效，或者线程栈还在执行旧版本字节码，新调用才会生效。
第二，必须执行stop命令，如果不执行，埋点字节码不会自动清除，会持续带来性能损耗。
第三，docker容器attach失败，常见原因为proc文件系统没有挂载，或者镜像缺少完整JDK，只有JRE环境。

补充说明：AttachClient代码依赖tools.jar，JDK9及以上模块化环境需要配置模块，否则编译运行报错。实际生产不会手写这部分，Arthas已经封装好as.sh脚本完成attach动作。

如果你需要，我可以补充一段简单的ASM修改方法字节码示例。