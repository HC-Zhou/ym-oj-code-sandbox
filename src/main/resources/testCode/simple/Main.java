import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        // 创建 Scanner 对象用于从标准输入读取数据
        Scanner scanner = new Scanner(System.in);

        // 从系统输入读取两个整数
        int a = scanner.nextInt();
        int b = scanner.nextInt();

        // 输出较大的那个数
        System.out.println(Math.max(a, b));

        // 关闭 scanner（良好习惯）
        scanner.close();
    }
}