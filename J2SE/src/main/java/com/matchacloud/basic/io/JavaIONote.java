package com.matchacloud.basic.io;

import java.io.*;

/**
 * Java IO 笔记
 * <p>
 * 数据传输：
 * 1.主机之间的数据传输(网络)
 * 2.计算机内存/外存之间的数据传输
 * <p>
 * 流 是指 数据集合
 * <p>
 * 流按数据流向分类：
 * 1.输入流(InputStream/Reader) 用于外存数据读取到内存。数据是流向内存的，例如外存数据、网络中的文件与内存建立的连接，数据流向内存。
 * 2.输出流(OutputStream/Writer) 用于内存数据写入外存
 * <p>
 * 流按处理数据的单位分类：
 * 1.字节流(InputStream/OutputStream) 以字节为单位处理数据
 * 2.字符流(Reader/Writer) 以字符为单位处理数据
 * <p>
 * 字节流基类：InputStream OutputStream
 * <p>
 * 常见字节流：FileInputStream FileOutputStream BufferedInputStream BufferedOutputStream
 * <p>
 * 字符流基类：Reader Writer
 * <p>
 * 常见字符流：FileReader FileWriter BufferedReader BufferedWriter
 * <p>
 * 序列化&反序列化
 * 将对象转换为字节流(序列化)并在需要时将字节流恢复为对象(反序列化)。
 * 实现 Serializable 接口的类的对象可以被序列化
 */
public class JavaIONote {

    /**
     * 用于文件的字节输入
     */
    FileInputStream fis;

    /**
     * 用于文件的字节输出
     * 当创建一个 FileOutputStream 对象时，
     * 就是在程序和外存中的某个文件之间建立了一个连接 有一个数据传输通道
     * FileOutputStream 对象本身不存储数据
     * 当调用 FileOutputStream 的 write() 时，数据会从程序的内存中流出，经过 FileOutputStream 这个通道，最终到达外部文件进行存储
     */
    FileOutputStream fos;

    /**
     * 带缓冲的字节流
     */
    BufferedInputStream bis;

    /**
     * 带缓冲的字节流
     */
    BufferedOutputStream bos;

    /**
     * 用于文件的字符输入
     */
    FileReader fr;

    /**
     * 用于文件的字符输出
     */
    FileWriter fw;

    /**
     * 带缓冲的字符流，同样可以提高读写效率
     * BufferedReader 提供了 readLine() 方便读取一行文本
     */
    BufferedReader br;

    /**
     * 带缓冲的字符流，同样可以提高读写效率
     */
    BufferedWriter bw;
}