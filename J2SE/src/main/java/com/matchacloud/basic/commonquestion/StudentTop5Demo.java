package com.matchacloud.basic.commonquestion;

import com.matchacloud.basic.base.polymorphism.Student;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 场景：10w条学生，取总分最高前5
 * 如果直接排序，时间复杂度比较高，空间占用也大
 * <p>
 * 解决方案：借助小顶堆 PriorityQueue
 * 1.维护一个大小 = 5 的小顶堆，堆顶是当前 5 个最高分里面分数最小的
 * 2.遍历全部数据，堆不足 5 个直接入堆
 * 3.当前学生总分 > 堆顶分数，弹出堆顶，加入当前学生
 * 4.遍历完成后，堆里面就是总分最高 5 个
 */
public class StudentTop5Demo {

    public static void main(String[] args) {
        List<Student> studentList = build10WStudent(); //模拟10w数据

        //小顶堆：比较器 升序，堆顶是堆内分数最小
        PriorityQueue<Student> minHeap = new PriorityQueue<>(Comparator.comparingInt(Student::getScoreTotal));

        for (Student stu : studentList) {
            minHeap.offer(stu);
            if (minHeap.size() > 5) {
                minHeap.poll(); //超过5个，把堆内分数最小的删掉
            }
        }

        // 堆内是top5，但堆内部是小顶堆结构，输出需要反转，从高到底
        List<Student> top5 = minHeap.stream()
                .sorted((o1, o2) -> Integer.compare(o2.getScoreTotal(), o1.getScoreTotal()))
                .collect(Collectors.toList());

        top5.forEach(System.out::println);
    }


    //模拟构造10万条数据
    private static List<Student> build10WStudent() {
        List<Student> list = new ArrayList<>(100000);
        Random random = new Random();
        for (long i = 0; i < 100_000; i++) {
            Student s = new Student("大肥羊学校");
            s.setId(i);
            s.setName("学生" + i);
            s.setScoreTotal(random.nextInt(750)); //总分0~749
            list.add(s);
        }
        return list;
    }
}
