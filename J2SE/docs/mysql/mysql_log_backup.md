# MySQL日志&备份 -187


## 日志
日志会降低数据库性能，占空间

### 事务redo日志
保证事务持久化

### 事务undo日志
保证数据一致性、原子性、能回滚

### 慢查询日志

### 通用查询日志
1. 通用查询日志（General Query Log）用于记录所有外部客户端与 MySQL 的交互行为
   1. 客户端建立连接信息（登录用户、客户端地址、连接时间）
   2. 客户端发送给 MySQL 的每一条 SQL 语句（无论执行成功 / 失败）
2. 作用：数据异常、误删、未知操作溯源，临时还原完整操作链路定位问题
3. 限制：不记录 MySQL 服务启停、不自动记录连接断开时间；开启会大幅增加磁盘 IO，生产环境禁止长期启用
4. 使用：
   1. `show variables like '%general%'` 查看是否开启
   2. `show variables like 'log_output';` 查看日志输出模式：文件、表数据
   3. `set global general_log = on;` 临时开启通用日志（重启失效）
   4. general_log = 1
      general_log_file = /var/lib/mysql/general.log
      log_output = FILE 永久配置 my.cnf/my.ini 参数
   
### 错误日志

### 二进制日志 bin log

###### bin log概述
1. Binlog（二进制日志，旧版废弃名称 update log）是 MySQL 用于记录数据库数据 / 元数据变更的日志，
   支持三种存储格式：STATEMENT、ROW、MIXED
2. 记录内容：所有会修改数据库元数据或业务数据的操作，包含 DDL、DML、DCL、事务提交回滚等变更事件
3. 过滤内容：纯只读查询（SELECT、SHOW、DESC 等）不会写入 binlog
4. 文件生成机制：MySQL 重启、手动执行 FLUSH BINARY LOGS、日志达到 max_binlog_size 上限时，
   都会自动生成全新的二进制日志文件
5. 核心用途：主从复制、数据误删恢复、增量备份
   
###### bin log相关命令
1. `show variables like '%log_bin%';` 查看 binlog 全局配置变量
   可查看 binlog 开关、日志存储路径前缀、索引文件路径等
2. `show binary logs;` <=> `show master logs;` 查看本机全部二进制日志文件列表
3. `flush logs;` <=> `flush binary logs;` 切换生成新的二进制日志文件
   关闭当前写入的 binlog，创建新文件；该命令不会主动触发 binlog 缓冲区刷盘操作
4. `show binlog events in 'atguigu-bin.000002' from 468 limit 1,3;` 解析查看单个 binlog 内部事件
   from 指定起始 position，limit 偏移量,条数；仅适合小日志文件快速查看
5. `purge binary logs to 'atguigu-bin.000003';` 删除xxx之前所有日志，保留该文件
   `purge binary logs BEFORE '2026-07-05 00:00:00';` 删除指定时间前的日志
   `reset master;` 重置清空全部binlog（慎用，主从环境禁止）

###### bin log记录与持久化完整流程
1. 写入 binlog 事务缓存
   事务执行产生数据变更事件时，先写入当前事务独占的 binlog 内存缓存；事务数据超缓存阈值则暂存磁盘临时文件
2. 提交时写入操作系统文件缓存
   事务 commit 提交，将缓存内所有 binlog 事件追加写入 binlog 文件对应的 OS 页缓存，此时数据仅在内存，未持久化到物理磁盘
3. 根据 sync_binlog 参数触发真实刷盘持久化
   由sync_binlog配置控制何时调用 fsync，将 OS 缓存中的 binlog 数据强制写入磁盘硬件，完成真正持久化

###### bin log用于
1. 主从服务器之间的数据同步比如主从复制
2. 服务器遇到故障时数据的无损失恢复

###### bin log格式设置方式
bin log格式类型：1.STATEMENT 格式，2.ROW 格式 3.MIXED 格式
1. 全局设置 `SET GLOBAL binlog_format = 'ROW';`
2. 会话设置 `SET SESSION binlog_format = 'ROW';`
3. 查看bin log格式 `SHOW VARIABLES LIKE 'binlog_format';`

### 中继日志 relay log
`show variables like '%relay_log%';` 查看中继日志相关参数
`show slave status\G` 查看从库复制状态（包含中继日志文件、读取位置、执行位置）
中继日志仅存在于承担从库角色的 MySQL 实例中（级联复制的中间节点也属于从库，同样存在中继日志，纯主库无）
主从复制分为两步：
1. 从库 IO 线程连接主库，持续拉取主库二进制 binlog 的变更事件，原样写入从库本地磁盘文件，该文件即为中继日志
2. 从库 SQL 线程读取本地中继日志，解析日志内的数据变更事件，在从库本地执行对应的更新操作，最终实现主从数据同步

### bin log与redo log对比&区别
1. 归属层
   1. redo log InnoDB 存储引擎层
   2. bin log MySQL Server 层，引擎无关
2. 日志类型
   1. redo log 物理逻辑日志（记录数据页修改）
   2. bin log 逻辑日志（记录数据变更逻辑 / SQL）
3. 核心作用
   1. redo log 单机崩溃恢复，保障事务持久性
   2. bin log 主从复制、增量备份、时间点恢复
4. 写入时机（内存）
   1. redo log SQL 执行即写入 redo buffer 内存
   2. bin log 事务执行期间写入 binlog cache 内存
5. 磁盘落盘时机
   1. redo log 由 innodb_flush_log_at_trx_commit 控制
   2. bin log 事务 COMMIT 时才整体写入磁盘文件

### 两阶段提交标准正确流程
目的：保证同一事务的 redo log 和 binlog 同时存在 / 同时不存在，日志一致
1. Prepare 阶段：事务全部 SQL 执行完成，将完整 redo 日志刷盘并标记 PREPARE
2. Server 层落 binlog：把当前事务全部 binlog 一次性写入磁盘
3. Commit 阶段：binlog 写入成功后，再向 redo log 写入 COMMIT 标记，事务结束


## 备份

### 主主复制&主从复制

###### 主从复制概述
1. 这样同样可以提升数据库的并发处理能力 也是数据库调优方案之一  
2. 主从复制的作用：读写分离提升并发性能 机制：3个线程

###### 配置主从复制具体实操
1. `背景`
   1. 有2个数据库实例进程 `p1`、`p2` 分别在主机 `host1`、`host2` 上  
   2. p1新建库 `newDb1`，p2也新建库 `newDb1` p1原有库A、B、C，p2也原有库A、B、C。总之让p1和p2数据一致。
   3. 环境：2台Linux虚拟主机，OS版本均为`centos6.5`，对应2个不同的ip地址，这2台虚拟主机均安装`mysql5.6`
2. `开始构建主从复制如下步骤`
   1. 切换用户，service iptables stop以暂时关闭防火墙，chkconfig --level 2345 iptables off以永久关防火墙，ifconfig以看ip地址。
      使2个操作系统下的mysql里没有任何数据，自己不创建任何库，自带的库不用管。  
      令主机host1为主数据库服务器，主机host2为从数据库服务器(谁为主无所谓)。  
      一般Linux下mysql配置文件在/etc/my.cnf。find / -name my.cnf以查找所有名为my.cnf的文件。vim /etc/my.cnf以打开mysql配置文件，在配置文件中加log-bin=mysql-bin，表示已开启二进制日志，必须开启主服务器二进制日志，因为数据的同步实质为其他的mysql数据库服务器将这个数据变更的二进制日志在本机上再执行一遍，配置文件中保证每台主机的server-id不重复。
   2. 在master数据库服务器中：  
      进入mysql。  
      GRANT REPLICATION SLAVE ON *.* TO '主库用户名'@'从库ip地址' IDENTIFIED BY '主库密码';`创建一个slave主机中可以登录的mysql用户`  
      FLUSH PRIVILEGES;  
      退出mysql。  
      service mysql stop;  
      service mysql start;
   3. 在master数据库服务器中：  
      进入mysql
      show master status;  
      停止服务再启动服务。
   4. 在slave数据库服务器中：
      进入mysql。  
      CHANGE MASTER TO MASTER_HOST='主库ip地址',MASTER_USER='主库用户名',MASTER_PASSWORD='主库密码',  
      MASTER_LOG_FILE='mysql-bin.000011',MASTER_LOG_POS=417;  
      (在CHANGE MASTER TO之前stop slave;reset slave;)  
      START SLAVE;  
      SHOW SLAVE STATUS\G  
      (养成习惯：改配置文件先停掉服务)

###### 至此ok开始测试主从复制
1. 进入主mysql，show databases，进入从mysql，show databases  
2. 进入主MySQL，建库，新库名test，再进入从MySQL，看有没有该新库test  
3. 关机后，操作第4步，重启slave数据库服务器以重新开启主从复制。

###### 主从复制的问题
1. 数据一致性问题
2. 数据延迟问题 读操作时从库还没同步成功

### 数据库备份与恢复
1. 逻辑备份数据
2. 逻辑恢复数据
3. 物理备份数据
4. 物理恢复数据
5. 表数据的导出与导入
6. 数据库迁移