package com.matchacloud.summerstarter.student.service;

import com.matchacloud.summerstarter.student.domain.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * spring事务处理，有操作日志，有问题可以重执行日志，这是spring对事务管理的支持
 * <p>
 * 事务分类
 * 1.编程式事务 需要写代码实现
 * 2.声明式事务 基于注解 或 基于xml
 * 注意:在使用声明式事务管理时，确保你的类被 Spring 容器管理，即类上有 @Component 或者 @Service 等注解，或者类是通过 @Bean 方法创建的。此外还需要在配置文件中配置事务管理器。
 * <p>
 * 事务注解:
 * 在服务层的方法上使用 @Transactional 注解来声明事务：
 * 1.利用aop机制使该Java方法内的所有db操作在一个事务里
 * 2.方法执行前开启事务，方法执行成功后提交事务，方法抛出异常则回滚事务
 * 3.可以让开启事务提交回滚事务的代码从业务代码中剥离
 * <p>
 * Transactional注解的属性含义：
 * propagation：指定事务传播行为 多个声明事务的方法相互调用的时候如何处理
 * isolation：指定事务隔离级别
 * readOnly：指定事务是否为只读
 * timeout：指定事务超时时间
 * rollbackFor：指定需要进行回滚的异常类型
 * noRollbackFor：不需要进行回滚的异常类型
 * <p>
 * 事务传播行为：
 * 1.事务传播行为主要是针对一个事务方法调用另一个事务方法的场景所采取的处理措施，但并不局限于此
 * 2.关注事务传播行为使用场景
 * <p>
 * springboot事务管理器:
 * 1.Spring Boot 事务管理器是 Spring Boot 框架中用于管理数据库事务的核心组件
 * 2.作用：1.进行database事务操作。2.资源管理：负责管理数据库连接等资源，在事务开始时获取连接，在事务结束时释放连接，确保资源的正确使用和回收
 * 3.主要实现类：DataSourceTransactionManager
 * 4.使用方式：1.@Transactional注解。2.编程式事务管理：通过在代码中手动获取事务管理器，手动开始事务、提交事务或回滚事务
 * <p>
 * springboot 事务注解什么时候会失效:
 * 1.注解应用在非 public 方法上 这是因为 Spring AOP 基于代理模式，代理对象只能拦截 public 方法
 * 2.当一个带有 @Transactional 注解的方法被同一个类中的另一个方法调用时，事务注解会失效。因为 Spring AOP 是基于代理模式实现的，同一类中的方法调用不会经过代理对象，从而不会触发事务管理
 * 3.@Transactional 注解默认只对 RuntimeException 及其子类和 Error 进行回滚。如果抛出的异常不是这些类型，事务将不会回滚
 * 一个事务方法执行抛异常了正常会回滚事务
 * 可以通过 rollbackFor 属性指定需要回滚的异常类型来解决这个问题
 * 4.数据库不支持事务 mysql只有 InnoDB 存储引擎支持事务
 * 5.aop配置错误 因为事务注解基于aop 如果手动配置了aop确保配置正确
 * 6.在多线程环境下，@Transactional 注解可能会失效。因为事务是与线程绑定的，不同的线程有不同的事务上下文。
 * 如果在一个线程中开启了事务，在另一个线程中进行数据库操作，这些操作不会参与到该事务中
 */
@Service
public class UserService {

    //@Autowired
    //private UserMapper userMapper;

    /**
     * 默认，如果当前存在事务，则加入该事务(db操作加入到已有事务中 不再新建事务)；如果当前没有事务，则创建一个新的事务。
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void required() {
        User user = new User();
        //int insert = userMapper.insert(user);
//        if (insert != 1) {
//            throw new RuntimeException("save fail");
//        }
    }

    /**
     * 无论当前是否存在事务，都会创建一个新的事务。如果当前存在事务，则将当前事务挂起 当前事务会暂停执行 新事务ok后 恢复执行
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requiresNew() {

    }

    /**
     * 如果当前存在事务，则在嵌套事务内执行；如果当前没有事务，则创建一个新的事务。
     * 嵌套事务是外部事务的一部分(外部事务的子事务)，外部事务回滚时，嵌套事务也会回滚，但嵌套事务回滚不会影响外部事务
     */
    @Transactional(propagation = Propagation.NESTED)
    public void nested() {

    }

    /**
     * 如果当前存在事务，则在当前事务中运行，否则以非事务方式运行
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public void supports() {

    }

    /**
     * 以非事务方式运行，如果当前存在事务，则挂起当前事务
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void notSupported() {

    }

    /**
     * 必须在当前存在事务中运行，否则抛出异常(必须是已有事务 并且加入到已有事务 否则报错)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void mandatory() {

    }

    /**
     * 以非事务方式运行，如果当前存在事务，则抛出异常
     */
    @Transactional(propagation = Propagation.NEVER)
    public void never() {

    }

    /**
     * Transactional注解不指定 propagation 属性时，默认的事务传播行为是 Propagation.REQUIRED
     */
    @Transactional
    public void call() {
        required();
    }

    /**
     * 使用数据库默认的隔离级别
     */
    @Transactional(isolation = Isolation.DEFAULT)
    public void isolationDefault() {

    }

    /**
     * 指定隔离级别：读未提交
     */
    @Transactional(isolation = Isolation.READ_UNCOMMITTED)
    public void isolationRuc() {

    }

    /**
     * 指定隔离级别：读已提交
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void isolationRc() {

    }

    /**
     * 指定隔离级别：可重复读
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void isolationRr() {

    }

    /**
     * 指定隔离级别：串行化
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void isolationS() {

    }
}
